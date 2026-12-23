package net.forshen.mixincheck;

import com.google.common.base.Throwables;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;
import org.spongepowered.asm.service.MixinService;
import org.spongepowered.asm.util.Annotations;

/** Loads every class the mixins of a config change, and checks that Mixin applied each mixin to it. */
final class MixinCheck {
    /** Failure is null when the mixin fits. */
    record Result(String mixin, String target, @Nullable String failure) {
    }

    private MixinCheck() {
    }

    static List<Result> checkAll(String configResource) throws IOException {
        List<Result> results = new ArrayList<>();

        for (String mixin : listedMixins(configResource)) {
            try {
                List<String> targets = targetsOf(mixin);

                if (targets.isEmpty()) {
                    results.add(new Result(mixin, "?", "no target found"));
                }

                for (String target : targets) {
                    results.add(new Result(mixin, target, failureOf(mixin, target)));
                }
            } catch (ClassNotFoundException | IOException exception) {
                results.add(new Result(mixin, "?", "cannot read the mixin: " + exception));
            }
        }

        return results;
    }

    private static List<String> listedMixins(String configResource) throws IOException {
        try (InputStream stream = MixinService.getService().getResourceAsStream(configResource)) {
            if (stream == null) {
                throw new IOException("Mixin config not found: " + configResource);
            }

            JsonObject config = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            String mixinPackage = config.get("package").getAsString();
            List<String> mixins = new ArrayList<>();

            for (String side : List.of("mixins", "client", "server")) {
                JsonArray names = config.has(side) ? config.getAsJsonArray(side) : new JsonArray();

                for (JsonElement name : names) {
                    mixins.add(mixinPackage + "." + name.getAsString());
                }
            }

            return mixins;
        }
    }

    /** Read from the bytecode: Mixin forbids loading a mixin class itself. */
    private static List<String> targetsOf(String mixin) throws ClassNotFoundException, IOException {
        AnnotationNode annotation = Annotations.getInvisible(
            MixinService.getService().getBytecodeProvider().getClassNode(mixin), Mixin.class);
        List<Type> classes = Annotations.getValue(annotation, "value", true);
        List<String> names = Annotations.getValue(annotation, "targets", true);
        List<String> targets = new ArrayList<>();

        classes.forEach(type -> targets.add(type.getClassName()));
        names.forEach(name -> targets.add(name.replace('/', '.')));

        return targets;
    }

    private static @Nullable String failureOf(String mixin, String target) {
        try {
            // not initialized: static code of a client class may need a window
            Class<?> loaded = Class.forName(target, false, MixinCheck.class.getClassLoader());

            return mergedMixins(loaded).contains(mixin) ? null : "not applied";
        } catch (Throwable throwable) {
            return Throwables.getRootCause(throwable).toString();
        }
    }

    /** Mixin marks every method it adds to a class with the mixin it came from. */
    private static Set<String> mergedMixins(Class<?> target) {
        Set<String> mixins = new HashSet<>();

        for (Method method : target.getDeclaredMethods()) {
            MixinMerged merged = method.getAnnotation(MixinMerged.class);

            if (merged != null) {
                mixins.add(merged.mixin());
            }
        }

        return mixins;
    }
}
