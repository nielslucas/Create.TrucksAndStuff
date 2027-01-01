package net.forshen.mixincheck;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import org.slf4j.Logger;

/**
 * Only in the dev run of the Gradle task checkMixins: checks the mixins and the mud blocks of Trucks and Stuff, writes a
 * report and exits.
 */
@Mod("mixin_check")
public final class MixinCheckMod {
    private static final Logger LOGGER = LogUtils.getLogger();

    public MixinCheckMod(IEventBus modEventBus) {
        modEventBus.addListener(MixinCheckMod::check);
    }

    private static void check(GatherDataEvent event) {
        boolean allFit = false;

        try {
            List<MixinCheck.Result> results =
                new ArrayList<>(MixinCheck.checkAll("create_trucksandstuff.mixins.json"));

            results.addAll(MudCheck.checkAll());
            results.addAll(PavingCheck.checkAll());
            results.addAll(FixedAxleCheck.checkAll());
            allFit = report(results);
        } catch (IOException exception) {
            LOGGER.error("The mixin check broke off", exception);
        }

        System.exit(allFit ? 0 : 1);
    }

    private static boolean report(List<MixinCheck.Result> results) throws IOException {
        List<String> lines = results.stream().map(MixinCheckMod::line).toList();
        Set<String> mixins = results.stream().map(MixinCheck.Result::mixin).collect(Collectors.toSet());
        Set<String> failedMixins = results.stream().filter(result -> result.failure() != null)
            .map(MixinCheck.Result::mixin).collect(Collectors.toSet());
        Path report = Path.of(System.getProperty("mixin_check.report"));

        Files.createDirectories(report.getParent());
        Files.write(report, lines);
        lines.stream().filter(line -> line.startsWith("FAILED")).forEach(LOGGER::error);
        LOGGER.info("{} of {} mixins fit", mixins.size() - failedMixins.size(), mixins.size());

        return !results.isEmpty() && failedMixins.isEmpty();
    }

    private static String line(MixinCheck.Result result) {
        String names = result.mixin() + " -> " + result.target();

        return result.failure() == null ? "OK " + names : "FAILED " + names + ": " + result.failure();
    }
}
