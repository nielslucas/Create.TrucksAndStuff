import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Writes the block models, item model and blockstate of the truck flatbed and the truck steel deck (the flatbed with a
 * steel top). Run from the repository root:
 * {@code java art/TruckFlatbedModels.java}.
 *
 * <p>The flatbed is a plate 4 pixels thick, in the bottom or the top of its block. Its models are drawn with the planks
 * along z and turned 90 degrees for an x axis. A plate is cut into a 14 by 14 deck, four 1 pixel edge strips and four
 * corner columns. Every strip and corner has an open model (steel rim on top, side beam with the reflector stripe) and a
 * joined model (planks on top, running on into the next flatbed), so neighbouring flatbeds make one floor.
 */
public final class TruckFlatbedModels {
    private static final String MOD = "create_trucksandstuff";
    private static final Path ASSETS = Path.of("src/main/resources/assets", MOD);
    private static final String[] HALVES = {"bottom", "top"};
    private static final String[] AXES = {"z", "x"};

    /** A horizontal side of the model, with the strip of the plate along it. */
    private enum Side {
        NORTH(1, 0, 15, 1),
        EAST(15, 1, 16, 15),
        SOUTH(1, 15, 15, 16),
        WEST(0, 1, 1, 15);

        final int fromX;
        final int fromZ;
        final int toX;
        final int toZ;

        Side(int fromX, int fromZ, int toX, int toZ) {
            this.fromX = fromX;
            this.fromZ = fromZ;
            this.toX = toX;
            this.toZ = toZ;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        boolean runsAlongZ() {
            return this == EAST || this == WEST;
        }

        /** The world side this model side faces once the model is turned 90 degrees for an x axis. */
        Side inWorld(String axis) {
            return axis.equals("z") ? this : values()[(ordinal() + 1) % 4];
        }
    }

    /** A corner column of the plate, between two sides. */
    private enum Corner {
        NORTH_WEST(Side.NORTH, Side.WEST, 0, 0),
        NORTH_EAST(Side.NORTH, Side.EAST, 15, 0),
        SOUTH_EAST(Side.SOUTH, Side.EAST, 15, 15),
        SOUTH_WEST(Side.SOUTH, Side.WEST, 0, 15);

        final Side first;
        final Side second;
        final int x;
        final int z;

        Corner(Side first, Side second, int x, int z) {
            this.first = first;
            this.second = second;
            this.x = x;
            this.z = z;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private TruckFlatbedModels() {
    }

    public static void main(String[] arguments) throws IOException {
        writePart("truck_flatbed", "truck_flatbed_top");
        writePart("truck_steel_deck", "truck_steel_deck_top");
    }

    /** One floor block: its id names the model folder, item model and blockstate; only the top texture differs. */
    private static void writePart(String id, String topTexture) throws IOException {
        List<String> lonePlate = new ArrayList<>();

        lonePlate.add(deck("bottom"));

        for (String half : HALVES) {
            write("models/block/" + id + "/" + half + "/deck.json", model(topTexture, List.of(deck(half))));

            for (Side side : Side.values()) {
                write("models/block/" + id + "/" + half + "/edge_" + side.id() + "_open.json",
                    model(topTexture, List.of(edge(half, side, true))));
                write("models/block/" + id + "/" + half + "/edge_" + side.id() + "_joined.json",
                    model(topTexture, List.of(edge(half, side, false))));
            }

            for (Corner corner : Corner.values()) {
                write("models/block/" + id + "/" + half + "/corner_" + corner.id() + "_open.json",
                    model(topTexture, List.of(corner(half, corner, true))));
                write("models/block/" + id + "/" + half + "/corner_" + corner.id() + "_joined.json",
                    model(topTexture, List.of(corner(half, corner, false))));
            }
        }

        for (Side side : Side.values()) {
            lonePlate.add(edge("bottom", side, true));
        }

        for (Corner corner : Corner.values()) {
            lonePlate.add(corner("bottom", corner, true));
        }

        write("models/item/" + id + ".json", model(topTexture, lonePlate));
        write("blockstates/" + id + ".json", blockstate(id));
    }

    private static String deck(String half) {
        int bottom = bottomY(half);
        String faces = String.join(", ",
            face("up", "top", 1, 1, 15, 15, 0, half.equals("top") ? "up" : null),
            face("down", "bottom", 1, 1, 15, 15, 0, half.equals("bottom") ? "down" : null));

        return element(1, bottom, 1, 15, bottom + 4, 15, faces);
    }

    private static String edge(String half, Side side, boolean open) {
        int bottom = bottomY(half);
        List<String> faces = new ArrayList<>();

        faces.add(topFace(half, side.fromX, side.fromZ, side.toX, side.toZ, open, side.runsAlongZ()));
        faces.add(bottomFace(half, side.fromX, side.fromZ, side.toX, side.toZ));
        faces.add(beamFace(side, side.fromX, side.fromZ, side.toX, side.toZ));

        return element(side.fromX, bottom, side.fromZ, side.toX, bottom + 4, side.toZ, String.join(", ", faces));
    }

    private static String corner(String half, Corner corner, boolean open) {
        int bottom = bottomY(half);
        int toX = corner.x + 1;
        int toZ = corner.z + 1;
        List<String> faces = new ArrayList<>();

        faces.add(topFace(half, corner.x, corner.z, toX, toZ, open, false));
        faces.add(bottomFace(half, corner.x, corner.z, toX, toZ));
        faces.add(beamFace(corner.first, corner.x, corner.z, toX, toZ));
        faces.add(beamFace(corner.second, corner.x, corner.z, toX, toZ));

        return element(corner.x, bottom, corner.z, toX, bottom + 4, toZ, String.join(", ", faces));
    }

    /** Planks where the floor runs on, else the steel top edge of the side beam (the side texture's first row). */
    private static String topFace(String half, int fromX, int fromZ, int toX, int toZ, boolean open, boolean alongZ) {
        String cullface = half.equals("top") ? "up" : null;

        if (!open) {
            return face("up", "top", fromX, fromZ, toX, toZ, 0, cullface);
        }

        if (alongZ) {
            return face("up", "side", fromZ, 0, toZ, 4, 90, cullface);
        }

        return face("up", "side", fromX, 0, toX, 4, 0, cullface);
    }

    private static String bottomFace(String half, int fromX, int fromZ, int toX, int toZ) {
        return face("down", "bottom", fromX, fromZ, toX, toZ, 0, half.equals("bottom") ? "down" : null);
    }

    /** The side beam, its full height on the 4 pixel tall side texture; u runs with the block so the stripe tiles. */
    private static String beamFace(Side side, int fromX, int fromZ, int toX, int toZ) {
        return switch (side) {
            case NORTH -> face("north", "side", 16 - toX, 0, 16 - fromX, 16, 0, "north");
            case SOUTH -> face("south", "side", fromX, 0, toX, 16, 0, "south");
            case WEST -> face("west", "side", fromZ, 0, toZ, 16, 0, "west");
            case EAST -> face("east", "side", 16 - toZ, 0, 16 - fromZ, 16, 0, "east");
        };
    }

    private static int bottomY(String half) {
        return half.equals("top") ? 12 : 0;
    }

    private static String face(String direction, String texture, int fromU, int fromV, int toU, int toV, int rotation,
        String cullface) {
        StringBuilder face = new StringBuilder();

        face.append('"').append(direction).append("\": {\"uv\": [").append(fromU).append(", ").append(fromV)
            .append(", ").append(toU).append(", ").append(toV).append("], \"texture\": \"#").append(texture).append('"');

        if (rotation != 0) {
            face.append(", \"rotation\": ").append(rotation);
        }

        if (cullface != null) {
            face.append(", \"cullface\": \"").append(cullface).append('"');
        }

        return face.append('}').toString();
    }

    private static String element(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, String faces) {
        return "    {\"from\": [" + fromX + ", " + fromY + ", " + fromZ + "], \"to\": [" + toX + ", " + toY + ", " + toZ
            + "], \"faces\": {" + faces + "}}";
    }

    private static String model(String topTexture, List<String> elements) {
        return "{\n"
            + "  \"parent\": \"block/block\",\n"
            + "  \"textures\": {\n"
            + "    \"top\": \"" + MOD + ":block/" + topTexture + "\",\n"
            + "    \"side\": \"" + MOD + ":block/truck_flatbed_side\",\n"
            + "    \"bottom\": \"" + MOD + ":block/truck_flatbed_bottom\",\n"
            + "    \"particle\": \"" + MOD + ":block/" + topTexture + "\"\n"
            + "  },\n"
            + "  \"elements\": [\n"
            + String.join(",\n", elements) + "\n"
            + "  ]\n"
            + "}\n";
    }

    private static String blockstate(String id) {
        List<String> parts = new ArrayList<>();

        for (String half : HALVES) {
            for (String axis : AXES) {
                String folder = MOD + ":block/" + id + "/" + half + "/";
                String state = "\"half\": \"" + half + "\", \"axis\": \"" + axis + "\"";
                String turn = axis.equals("x") ? ", \"y\": 90" : "";

                parts.add(part("{" + state + "}", folder + "deck", turn));

                for (Side side : Side.values()) {
                    String world = side.inWorld(axis).id();

                    parts.add(part("{" + state + ", \"" + world + "\": \"false\"}",
                        folder + "edge_" + side.id() + "_open", turn));
                    parts.add(part("{" + state + ", \"" + world + "\": \"true\"}",
                        folder + "edge_" + side.id() + "_joined", turn));
                }

                for (Corner corner : Corner.values()) {
                    String first = corner.first.inWorld(axis).id();
                    String second = corner.second.inWorld(axis).id();
                    String open = "{\"OR\": [{" + state + ", \"" + first + "\": \"false\"}, {" + state + ", \"" + second
                        + "\": \"false\"}]}";
                    String joined = "{" + state + ", \"" + first + "\": \"true\", \"" + second + "\": \"true\"}";

                    parts.add(part(open, folder + "corner_" + corner.id() + "_open", turn));
                    parts.add(part(joined, folder + "corner_" + corner.id() + "_joined", turn));
                }
            }
        }

        return "{\n  \"multipart\": [\n" + String.join(",\n", parts) + "\n  ]\n}\n";
    }

    private static String part(String when, String model, String turn) {
        return "    {\"when\": " + when + ", \"apply\": {\"model\": \"" + model + "\"" + turn + "}}";
    }

    private static void write(String path, String text) throws IOException {
        Path file = ASSETS.resolve(path);

        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }
}
