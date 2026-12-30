import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Writes the Industrial twin of truck parts: blockstate, block models, item model, loot table and lang entries, copied
 * from the light part with its ids renamed. Run from the repository root:
 *
 *   java art/IndustrialAssets.java truck_casing truck_frame ...
 *
 * A name is renamed by putting "industrial_" in front of "truck_" or "steel_" (or "smooth_steel_"), except for the tyre,
 * the bogey, the glass texture and the steel materials, which have no Industrial twin. Re-running overwrites this tool's own files only; lang entries that
 * already exist are left alone. The textures of the Industrial parts come from art/industrial_truck_*.pxl.
 */
public final class IndustrialAssets {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path DATA = Path.of("src/main/resources/data/create_trucksandstuff");
    private static final Path LANG = ASSETS.resolve("lang/en_us.json");
    // models that belong to a part without starting with its id
    private static final Map<String, List<String>> EXTRA_MODEL_PREFIXES = Map.of("steel_glass_edge_pane", List.of("steel_glass_rim_"));
    // a name of ours that has a twin: not the tyre, the bogey, the steel materials and the glass texture (but the glass panes)
    private static final String TWIN = "((?:smooth_)?(?:truck_(?!tyre|bogey)|steel_(?=block|stairs|slab|beam|deck|panel|frame|glass_)))";
    private static final Pattern QUALIFIED = Pattern.compile("create_trucksandstuff:(block/|item/)?" + TWIN);
    private static final Pattern FILE_NAME = Pattern.compile("^" + TWIN);

    private IndustrialAssets() {
    }

    public static void main(String[] arguments) throws IOException {
        for (String id : arguments) {
            writeBlockstate(id);
            writeModels(id);
            copy(ASSETS.resolve("models/item/" + id + ".json"), ASSETS.resolve("models/item/" + industrial(id) + ".json"));
            copy(DATA.resolve("loot_table/blocks/" + id + ".json"), DATA.resolve("loot_table/blocks/" + industrial(id) + ".json"));
            writeLang(id);
            System.out.println("industrial twin of " + id + " written");
        }
    }

    static String industrial(String name) {
        Matcher matcher = FILE_NAME.matcher(name);

        return matcher.find() ? "industrial_" + name : name;
    }

    private static String rename(String text) {
        return QUALIFIED.matcher(text).replaceAll(match ->
            "create_trucksandstuff:" + (match.group(1) == null ? "" : match.group(1)) + "industrial_" + match.group(2));
    }

    private static void writeBlockstate(String id) throws IOException {
        copy(ASSETS.resolve("blockstates/" + id + ".json"), ASSETS.resolve("blockstates/" + industrial(id) + ".json"));
    }

    // the part's model file, its model folder, and every model whose name starts with the id (the edges of a panel)
    private static void writeModels(String id) throws IOException {
        Path folder = ASSETS.resolve("models/block");
        List<String> prefixes = new ArrayList<>(EXTRA_MODEL_PREFIXES.getOrDefault(id, List.of()));

        prefixes.add(id);

        try (Stream<Path> models = Files.list(folder)) {
            for (Path model : models.toList()) {
                String name = model.getFileName().toString();
                String baseName = name.endsWith(".json") ? name.substring(0, name.length() - ".json".length()) : name;

                if (prefixes.stream().noneMatch(prefix -> baseName.equals(prefix) || baseName.startsWith(prefix + "_")
                    || baseName.startsWith(prefix) && prefix.endsWith("_"))) {
                    continue;
                }

                if (baseName.startsWith("industrial_")) {
                    continue;
                }

                if (Files.isDirectory(model)) {
                    copyFolder(model, folder.resolve(industrial(name)));
                    continue;
                }

                copy(model, folder.resolve(industrial(name)));
            }
        }
    }

    private static void copyFolder(Path source, Path target) throws IOException {
        Files.createDirectories(target);

        try (Stream<Path> files = Files.list(source)) {
            for (Path file : files.toList()) {
                if (Files.isDirectory(file)) {
                    copyFolder(file, target.resolve(file.getFileName().toString()));
                    continue;
                }

                copy(file, target.resolve(file.getFileName().toString()));
            }
        }
    }

    private static void copy(Path source, Path target) throws IOException {
        if (!Files.exists(source)) {
            return;
        }

        Files.createDirectories(target.getParent());
        Files.writeString(target, rename(Files.readString(source)), StandardCharsets.UTF_8);
    }

    // block.<mod>.<id> becomes "Industrial <name>"; its tooltip keys keep their text
    private static void writeLang(String id) throws IOException {
        String keyStart = "block.create_trucksandstuff." + id;
        List<String> lines = new ArrayList<>(Files.readAllLines(LANG, StandardCharsets.UTF_8));
        Pattern entry = Pattern.compile("^(\\s*)\"(" + Pattern.quote(keyStart) + "(?:\\.[a-z0-9_.]+)?)\":\\s*\"(.*)\",?$");
        int lastLight = -1;
        List<String> additions = new ArrayList<>();

        for (int index = 0; index < lines.size(); index++) {
            Matcher matcher = entry.matcher(lines.get(index));

            if (!matcher.matches()) {
                continue;
            }

            lastLight = index;

            String key = matcher.group(2).replace("." + id, "." + industrial(id));
            String value = matcher.group(2).equals(keyStart) ? "Industrial " + matcher.group(3) : matcher.group(3);

            if (lines.stream().noneMatch(line -> line.contains("\"" + key + "\""))) {
                additions.add(matcher.group(1) + "\"" + key + "\": \"" + value + "\",");
            }
        }

        if (lastLight < 0) {
            throw new IllegalStateException("no lang entry for " + keyStart);
        }

        lines.addAll(lastLight + 1, additions);
        Files.write(LANG, lines, StandardCharsets.UTF_8);
    }
}
