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
 * 1 px in from every side. Its plank panels sit 1 px in from that outline; a frame stands out to it: bars along every
 * top and bottom edge, a post at each corner, a batten up the middle of every block's sides and over its lid, and one
 * up each end. The core and the bars along the crate are one element per block, so their UVs stay inside the textures.
 * The strap is a 1 px cube the renderer stretches over the crates.
 */
public final class CargoCrateModels {
    private static final String MOD = "create_trucksandstuff";
    private static final Path MODELS = Path.of("src/main/resources/assets", MOD, "models/block/cargo_pallet");
    private static final int HEIGHT = 8;
    private static final int INSET = 1;
    // the frame's bars, posts and battens are 1 px thick; the panels sit that far in
    private static final int FRAME = 1;
    // the battens are 2 px wide, across the middle of a block
    private static final int BATTEN_FROM = 7;
    private static final int BATTEN_TO = 9;
    // models may reach -16..32 only: every crate is drawn one block to the west, the renderer moves it back
    public static final int SHIFT = -16;

    // where each part reads cargo_crate_frame.png (see art/cargo_crate.pxl)
    private static final int[] POST_UV = {14, 4, 15, 12};
    private static final int[] SIDE_BATTEN_UV = {4, 4, 6, 10};
    private static final int[] SIDE_BATTEN_EDGE_UV = {5, 4, 6, 10};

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
        int outerFrom = INSET;
        int outerTo = 16 * length - INSET;
        int innerFrom = outerFrom + FRAME;
        int innerTo = outerTo - FRAME;
        int north = INSET;
        int south = 16 - INSET;
        int top = HEIGHT - FRAME;

        for (int block = 0; block < length; block++) {
            int fromX = block == 0 ? innerFrom : 16 * block;
            int toX = block == length - 1 ? innerTo : 16 * (block + 1);
            int fromU = fromX - 16 * block;
            int toU = toX - 16 * block;
            List<String> core = new ArrayList<>();

            core.add(face("up", fromU, north + FRAME, toU, south - FRAME, "#lid"));
            core.add(face("down", fromU, north + FRAME, toU, south - FRAME, "#lid"));
            core.add(face("north", fromU, 0, toU, top, "#panel"));
            core.add(face("south", fromU, 0, toU, top, "#panel"));

            if (block == 0) {
                core.add(face("west", north + FRAME, 0, south - FRAME, top, "#panel"));
            }

            if (block == length - 1) {
                core.add(face("east", north + FRAME, 0, south - FRAME, top, "#panel"));
            }

            elements.add(element(fromX, 0, north + FRAME, toX, top, south - FRAME, core));

            // the bars along the crate: the top ones show their inner side above the sunken lid
            elements.add(element(fromX, top, north, toX, HEIGHT, north + FRAME, List.of(
                face("up", fromU, 0, toU, 1, "#frame"), face("north", fromU, 0, toU, 1, "#frame"),
                face("south", fromU, 1, toU, 2, "#frame"), face("down", fromU, 1, toU, 2, "#frame"))));
            elements.add(element(fromX, top, south - FRAME, toX, HEIGHT, south, List.of(
                face("up", fromU, 0, toU, 1, "#frame"), face("south", fromU, 0, toU, 1, "#frame"),
                face("north", fromU, 1, toU, 2, "#frame"), face("down", fromU, 1, toU, 2, "#frame"))));
            elements.add(element(fromX, 0, north, toX, FRAME, north + FRAME, List.of(
                face("up", fromU, 0, toU, 1, "#frame"), face("north", fromU, 0, toU, 1, "#frame"),
                face("down", fromU, 1, toU, 2, "#frame"))));
            elements.add(element(fromX, 0, south - FRAME, toX, FRAME, south, List.of(
                face("up", fromU, 0, toU, 1, "#frame"), face("south", fromU, 0, toU, 1, "#frame"),
                face("down", fromU, 1, toU, 2, "#frame"))));

            int battenFrom = 16 * block + BATTEN_FROM;
            int battenTo = 16 * block + BATTEN_TO;

            elements.add(element(battenFrom, FRAME, north, battenTo, top, north + FRAME, List.of(
                face("north", SIDE_BATTEN_UV, "#frame"), face("west", SIDE_BATTEN_EDGE_UV, "#frame"),
                face("east", SIDE_BATTEN_EDGE_UV, "#frame"))));
            elements.add(element(battenFrom, FRAME, south - FRAME, battenTo, top, south, List.of(
                face("south", SIDE_BATTEN_UV, "#frame"), face("west", SIDE_BATTEN_EDGE_UV, "#frame"),
                face("east", SIDE_BATTEN_EDGE_UV, "#frame"))));
            elements.add(element(battenFrom, top, north + FRAME, battenTo, HEIGHT, south - FRAME, List.of(
                face("up", 0, 4, 2, 16, "#frame"), face("west", 2, 2, 14, 3, "#frame"),
                face("east", 2, 2, 14, 3, "#frame"))));
        }

        addEnd(elements, outerFrom, "west", "east", north, south, top);
        addEnd(elements, innerTo, "east", "west", north, south, top);

        return "{\n"
            + "  \"textures\": {\n"
            + "    \"panel\": \"" + MOD + ":block/cargo_crate_panel\",\n"
            + "    \"lid\": \"" + MOD + ":block/cargo_crate_lid\",\n"
            + "    \"frame\": \"" + MOD + ":block/cargo_crate_frame\",\n"
            + "    \"particle\": \"" + MOD + ":block/cargo_crate_lid\"\n"
            + "  },\n"
            + "  \"elements\": [\n" + String.join(",\n", elements) + "\n  ]\n}\n";
    }

    // one end of the crate, the frame column from x to x + 1: two corner posts, the bars across the end at the top and
    // bottom, and a batten up its middle
    private static void addEnd(List<String> elements, int x, String outside, String inside, int north, int south, int top) {
        int middleFrom = 8 - (BATTEN_TO - BATTEN_FROM) / 2;
        int middleTo = middleFrom + BATTEN_TO - BATTEN_FROM;

        for (int postZ : new int[] {north, south - FRAME}) {
            elements.add(element(x, 0, postZ, x + FRAME, HEIGHT, postZ + FRAME, List.of(
                face("north", POST_UV, "#frame"), face("south", POST_UV, "#frame"), face("west", POST_UV, "#frame"),
                face("east", POST_UV, "#frame"), face("up", 14, 4, 15, 5, "#frame"), face("down", 14, 4, 15, 5, "#frame"))));
        }

        elements.add(element(x, top, north + FRAME, x + FRAME, HEIGHT, south - FRAME, List.of(
            face("up", 2, 2, 14, 3, "#frame"), face(outside, 2, 2, 14, 3, "#frame"), face(inside, 2, 3, 14, 4, "#frame"),
            face("down", 2, 3, 14, 4, "#frame"))));
        elements.add(element(x, 0, north + FRAME, x + FRAME, FRAME, south - FRAME, List.of(
            face("up", 2, 2, 14, 3, "#frame"), face(outside, 2, 2, 14, 3, "#frame"), face("down", 2, 3, 14, 4, "#frame"))));
        elements.add(element(x, FRAME, middleFrom, x + FRAME, top, middleTo, List.of(
            face(outside, SIDE_BATTEN_UV, "#frame"), face("north", SIDE_BATTEN_EDGE_UV, "#frame"),
            face("south", SIDE_BATTEN_EDGE_UV, "#frame"))));
    }

    private static String element(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, List<String> faces) {
        return "    {\"from\": [" + (fromX + SHIFT) + ", " + fromY + ", " + fromZ + "], \"to\": [" + (toX + SHIFT) + ", " + toY
            + ", " + toZ + "], \"faces\": {" + String.join(", ", faces) + "}}";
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

    private static String face(String name, int[] uv, String texture) {
        return face(name, uv[0], uv[1], uv[2], uv[3], texture);
    }

    private static String face(String name, int fromU, int fromV, int toU, int toV, String texture) {
        return "\"" + name + "\": {\"uv\": [" + fromU + ", " + fromV + ", " + toU + ", " + toV + "], \"texture\": \"" + texture + "\"}";
    }
}
