import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes the crate and strap partial models a group of Cargo Pallets draws its load with. Run from the repository
 * root: {@code java art/CargoCrateModels.java}.
 *
 * <p>A crate is 8 px high (the renderer scales it to its spot's height), 1, 2 or 3 blocks long along x and 14 px deep,
 * 1 px in from every side. A long crate is one element per block so its UVs stay inside the textures: the first and
 * last block show a corner post at the crate's end, the blocks between show slats only. The strap is a 1 px cube the
 * renderer stretches over the crates.
 */
public final class CargoCrateModels {
    private static final String MOD = "create_trucksandstuff";
    private static final Path MODELS = Path.of("src/main/resources/assets", MOD, "models/block/cargo_pallet");
    private static final int HEIGHT = 8;
    private static final int INSET = 1;
    // models may reach -16..32 only: every crate is drawn one block to the west, the renderer moves it back
    public static final int SHIFT = -16;

    private CargoCrateModels() {
    }

    public static void main(String[] arguments) throws IOException {
        Files.createDirectories(MODELS);

        for (int length = 1; length <= 3; length++) {
            Files.writeString(MODELS.resolve("crate_" + length + ".json"), crate(length));
        }

        Files.writeString(MODELS.resolve("strap.json"), strap());
    }

    private static String crate(int length) {
        List<String> elements = new ArrayList<>();
        int end = 16 * length - INSET;

        for (int block = 0; block < length; block++) {
            int fromX = block == 0 ? INSET : 16 * block;
            int toX = block == length - 1 ? end : 16 * (block + 1);
            List<String> faces = new ArrayList<>();
            int topFromU = fromX - 16 * block;
            int topToU = toX - 16 * block;

            faces.add(face("up", topFromU, INSET, topToU, 16 - INSET, "#top"));
            faces.add(face("down", topFromU, INSET, topToU, 16 - INSET, "#top"));
            // seen from the south the crate's start (low x) is on the left, seen from the north on the right
            faces.add(sideFace("south", block, length, topFromU, topToU, false));
            faces.add(sideFace("north", block, length, topFromU, topToU, true));

            if (block == 0) {
                faces.add(face("west", INSET, 0, 16 - INSET, HEIGHT, "#single"));
            }

            if (block == length - 1) {
                faces.add(face("east", INSET, 0, 16 - INSET, HEIGHT, "#single"));
            }

            elements.add("    {\"from\": [" + (fromX + SHIFT) + ", 0, " + INSET + "], \"to\": [" + (toX + SHIFT) + ", " + HEIGHT + ", " + (16 - INSET)
                + "], \"faces\": {" + String.join(", ", faces) + "}}");
        }

        return "{\n"
            + "  \"textures\": {\n"
            + "    \"single\": \"" + MOD + ":block/cargo_crate_side\",\n"
            + "    \"end\": \"" + MOD + ":block/cargo_crate_side\",\n"
            + "    \"middle\": \"" + MOD + ":block/cargo_crate_middle\",\n"
            + "    \"top\": \"" + MOD + ":block/cargo_crate_top\",\n"
            + "    \"particle\": \"" + MOD + ":block/cargo_crate_top\"\n"
            + "  },\n"
            + "  \"elements\": [\n" + String.join(",\n", elements) + "\n  ]\n}\n";
    }

    // the side texture holds a crate with posts at both ends (rows 0-7) and a crate end with a post on the left
    // (rows 8-15); the middle texture slats only (rows 0-7)
    private static String sideFace(String name, int block, int length, int fromU, int toU, boolean mirrored) {
        if (length == 1) {
            return face(name, fromU, 0, toU, HEIGHT, "#single");
        }

        boolean start = block == 0;
        boolean last = block == length - 1;

        if (!start && !last) {
            return face(name, 0, 0, 16, HEIGHT, "#middle");
        }

        // the end texture has its post on the left: flip it where the post belongs on the right
        boolean postOnRight = start == mirrored;
        int width = toU - fromU;

        if (postOnRight) {
            return face(name, 16, HEIGHT, 16 - width, 16, "#end");
        }

        return face(name, 16 - width, HEIGHT, 16, 16, "#end");
    }

    private static String strap() {
        return "{\n"
            + "  \"textures\": {\n"
            + "    \"strap\": \"" + MOD + ":block/cargo_strap\",\n"
            + "    \"particle\": \"" + MOD + ":block/cargo_strap\"\n"
            + "  },\n"
            + "  \"elements\": [\n"
            + "    {\"from\": [0, 0, 0], \"to\": [1, 1, 1], \"faces\": {"
            + String.join(", ", face("up", 0, 0, 1, 1, "#strap"), face("down", 0, 0, 1, 1, "#strap"),
                face("north", 0, 0, 1, 1, "#strap"), face("south", 0, 0, 1, 1, "#strap"), face("east", 0, 0, 1, 1, "#strap"),
                face("west", 0, 0, 1, 1, "#strap"))
            + "}}\n"
            + "  ]\n}\n";
    }

    private static String face(String name, int fromU, int fromV, int toU, int toV, String texture) {
        return "\"" + name + "\": {\"uv\": [" + fromU + ", " + fromV + ", " + toU + ", " + toV + "], \"texture\": \"" + texture + "\"}";
    }
}
