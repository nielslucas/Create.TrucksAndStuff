import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Writes the slanted pieces of the truck steel deck as OBJ meshes, with their block models, item models and
 * blockstates. Run from the repository root:
 *
 *   java art/TruckSteelDeckObj.java
 *
 * The meshes go to models/block/steel_deck (shared by the light and the Industrial pieces, only the textures differ),
 * the models and blockstates of the light pieces next to the other block files; art/IndustrialAssets.java copies those
 * to the Industrial pieces.
 *
 * <p>The corner is drawn for facing north: the north-east corner is cut off, the triangle north-west, south-east,
 * south-west stays, a plate 4 px thick in the bottom or the top half. The step is drawn for facing south (downhill
 * toward +z): the top-half plate for z 0-4, then a 45 degree slope down to the bottom-half plate at z 16, 4 px thick
 * all the way. Its sides are separate meshes, drawn only where no other step is next to it.
 */
public final class TruckSteelDeckObj {
    private static final String MOD = "create_trucksandstuff";
    private static final Path ASSETS = Path.of("src/main/resources/assets", MOD);
    private static final Path MESHES = ASSETS.resolve("models/block/steel_deck");
    private static final double THICKNESS = 4;
    private static final double HALF_DIAGONAL = Math.sqrt(0.5);

    private TruckSteelDeckObj() {
    }

    public static void main(String[] arguments) throws IOException {
        Files.createDirectories(MESHES);
        writeMaterials();
        writeCorner("corner_bottom", 0);
        writeCorner("corner_top", 16 - THICKNESS);
        writeStepBody();
        writeStepSide("step_side_left", 16, 1);
        writeStepSide("step_side_right", 0, -1);

        writeObjModel("truck_steel_deck_corner/bottom", "corner_bottom");
        writeObjModel("truck_steel_deck_corner/top", "corner_top");
        writeObjModel("truck_steel_deck_step/body", "step_body");
        writeObjModel("truck_steel_deck_step/side_left", "step_side_left");
        writeObjModel("truck_steel_deck_step/side_right", "step_side_right");
        writeStepItemModel("truck_steel_deck_step");
        write("models/item/truck_steel_deck_corner.json",
            "{\n  \"parent\": \"" + MOD + ":block/truck_steel_deck_corner/bottom\"\n}\n");
        write("models/item/truck_steel_deck_step.json",
            "{\n  \"parent\": \"" + MOD + ":block/truck_steel_deck_step/item\"\n}\n");
        write("blockstates/truck_steel_deck_corner.json", cornerBlockstate());
        write("blockstates/truck_steel_deck_step.json", stepBlockstate("truck_steel_deck_step"));

        writeRaisedStepBody();
        writeRaisedStepSide("raised_step_side_left", 16, 1);
        writeRaisedStepSide("raised_step_side_right", 0, -1);
        writeObjModel("truck_steel_deck_raised_step/body", "raised_step_body");
        writeObjModel("truck_steel_deck_raised_step/side_left", "raised_step_side_left");
        writeObjModel("truck_steel_deck_raised_step/side_right", "raised_step_side_right");
        writeStepItemModel("truck_steel_deck_raised_step");
        // 20 px tall: drawn a little smaller and lower in the inventory, so it stays inside its slot
        write("models/item/truck_steel_deck_raised_step.json", "{\n"
            + "  \"parent\": \"" + MOD + ":block/truck_steel_deck_raised_step/item\",\n"
            + "  \"display\": {\n"
            + "    \"gui\": {\"rotation\": [30, 225, 0], \"translation\": [0, -0.85, 0], \"scale\": [0.5, 0.5, 0.5]}\n"
            + "  }\n"
            + "}\n");
        write("blockstates/truck_steel_deck_raised_step.json", stepBlockstate("truck_steel_deck_raised_step"));
    }

    /**
     * The raised step, drawn for facing south: from a bottom-half deck in the block above (y 16-20 at z 0) in one 45
     * degree slope down to the bottom-half plate at z 16 (y 0-4), 4 px thick all the way.
     */
    private static void writeRaisedStepBody() throws IOException {
        Obj obj = new Obj("raised_step_body");

        obj.material("top");
        obj.addQuad(new double[] {0, HALF_DIAGONAL, HALF_DIAGONAL},
            new Corner(0, 20, 0, 0, 0),
            new Corner(16, 20, 0, 1, 0),
            new Corner(16, 4, 16, 1, 1),
            new Corner(0, 4, 16, 0, 1));
        obj.material("bottom");
        obj.addQuad(new double[] {0, -HALF_DIAGONAL, -HALF_DIAGONAL},
            new Corner(0, 16, 0, 0, 0),
            new Corner(16, 16, 0, 1, 0),
            new Corner(16, 0, 16, 1, 1),
            new Corner(0, 0, 16, 0, 1));
        // the ends, against the decks in front and behind
        obj.addQuad(new double[] {0, 0, -1},
            new Corner(0, 20, 0, 0, 0),
            new Corner(16, 20, 0, 1, 0),
            new Corner(16, 16, 0, 1, 0.25),
            new Corner(0, 16, 0, 0, 0.25));
        obj.addQuad(new double[] {0, 0, 1},
            new Corner(0, 4, 16, 0, 0.75),
            new Corner(16, 4, 16, 1, 0.75),
            new Corner(16, 0, 16, 1, 1),
            new Corner(0, 0, 16, 0, 1));
        obj.write();
    }

    /** The raised step's side at x, the beam texture along the slope like {@link #writeStepSide}. */
    private static void writeRaisedStepSide(String name, double x, int facing) throws IOException {
        Obj obj = new Obj(name);

        obj.material("side");
        obj.addQuad(new double[] {facing, 0, 0},
            new Corner(x, 20, 0, 0, 0),
            new Corner(x, 4, 16, 1, 0),
            new Corner(x, 0, 16, 1, 1),
            new Corner(x, 16, 0, 0, 1));
        obj.write();
    }

    private static void writeMaterials() throws IOException {
        String materials = """
            # truck steel deck pieces: deck top, side beam with the reflector stripe, steel underside and ends
            newmtl top
            map_Kd #top

            newmtl side
            map_Kd #side

            newmtl bottom
            map_Kd #bottom
            """;

        Files.writeString(MESHES.resolve("steel_deck.mtl"), materials);
    }

    /** The triangle north-west (0, 0), south-east (16, 16), south-west (0, 16) as a plate from y bottom. */
    private static void writeCorner(String name, double bottom) throws IOException {
        double top = bottom + THICKNESS;
        Obj obj = new Obj(name);

        obj.material("top");
        obj.addQuad(new double[] {0, 1, 0}, flat(0, top, 0), flat(16, top, 16), flat(0, top, 16), flat(0, top, 16));
        obj.material("bottom");
        obj.addQuad(new double[] {0, -1, 0}, flat(0, bottom, 0), flat(16, bottom, 16), flat(0, bottom, 16),
            flat(0, bottom, 16));
        // the cut edge, the beam's stripe along the diagonal
        obj.material("side");
        obj.addQuad(new double[] {HALF_DIAGONAL, 0, -HALF_DIAGONAL},
            new Corner(0, top, 0, 0, 0),
            new Corner(16, top, 16, 1, 0),
            new Corner(16, bottom, 16, 1, 1),
            new Corner(0, bottom, 0, 0, 1));
        // the straight sides, against the deck next to it
        obj.material("bottom");
        obj.addQuad(new double[] {-1, 0, 0},
            new Corner(0, top, 0, 0, (16 - top) / 16),
            new Corner(0, top, 16, 1, (16 - top) / 16),
            new Corner(0, bottom, 16, 1, (16 - bottom) / 16),
            new Corner(0, bottom, 0, 0, (16 - bottom) / 16));
        obj.addQuad(new double[] {0, 0, 1},
            new Corner(0, top, 16, 0, (16 - top) / 16),
            new Corner(16, top, 16, 1, (16 - top) / 16),
            new Corner(16, bottom, 16, 1, (16 - bottom) / 16),
            new Corner(0, bottom, 16, 0, (16 - bottom) / 16));
        obj.write();
    }

    /** A point on a horizontal face, the texture laid on from above (u along x, v along z). */
    private static Corner flat(double x, double y, double z) {
        return new Corner(x, y, z, x / 16, z / 16);
    }

    private static void writeStepBody() throws IOException {
        Obj obj = new Obj("step_body");

        obj.material("top");
        obj.addQuad(new double[] {0, 1, 0}, flat(0, 16, 0), flat(16, 16, 0), flat(16, 16, 4), flat(0, 16, 4));
        obj.addQuad(new double[] {0, HALF_DIAGONAL, HALF_DIAGONAL},
            new Corner(0, 16, 4, 0, 4 / 16.0),
            new Corner(16, 16, 4, 1, 4 / 16.0),
            new Corner(16, 4, 16, 1, 1),
            new Corner(0, 4, 16, 0, 1));
        obj.material("bottom");
        obj.addQuad(new double[] {0, -1, 0}, flat(0, 12, 0), flat(16, 12, 0), flat(16, 12, 4), flat(0, 12, 4));
        obj.addQuad(new double[] {0, -HALF_DIAGONAL, -HALF_DIAGONAL},
            new Corner(0, 12, 4, 0, 4 / 16.0),
            new Corner(16, 12, 4, 1, 4 / 16.0),
            new Corner(16, 0, 16, 1, 1),
            new Corner(0, 0, 16, 0, 1));
        // the ends, against the decks in front and behind
        obj.addQuad(new double[] {0, 0, -1},
            new Corner(0, 16, 0, 0, 0),
            new Corner(16, 16, 0, 1, 0),
            new Corner(16, 12, 0, 1, 0.25),
            new Corner(0, 12, 0, 0, 0.25));
        obj.addQuad(new double[] {0, 0, 1},
            new Corner(0, 4, 16, 0, 0.75),
            new Corner(16, 4, 16, 1, 0.75),
            new Corner(16, 0, 16, 1, 1),
            new Corner(0, 0, 16, 0, 1));
        obj.write();
    }

    /**
     * The side at x, facing +x (1) or -x (-1): the beam texture (4 px tall) follows the profile, its top row along the
     * deck's top edge, u along z.
     */
    private static void writeStepSide(String name, double x, int facing) throws IOException {
        Obj obj = new Obj(name);
        double[] outward = {facing, 0, 0};

        obj.material("side");
        obj.addQuad(outward,
            new Corner(x, 16, 0, 0, 0),
            new Corner(x, 16, 4, 4 / 16.0, 0),
            new Corner(x, 12, 4, 4 / 16.0, 1),
            new Corner(x, 12, 0, 0, 1));
        obj.addQuad(outward,
            new Corner(x, 16, 4, 4 / 16.0, 0),
            new Corner(x, 4, 16, 1, 0),
            new Corner(x, 0, 16, 1, 1),
            new Corner(x, 12, 4, 4 / 16.0, 1));
        obj.write();
    }

    private static void writeObjModel(String model, String mesh) throws IOException {
        write("models/block/" + model + ".json", "{\n"
            + "  \"parent\": \"block/block\",\n"
            + "  \"loader\": \"neoforge:obj\",\n"
            + "  \"model\": \"" + MOD + ":models/block/steel_deck/" + mesh + ".obj\",\n"
            + "  \"flip_v\": true,\n"
            + textures() + "\n"
            + "}\n");
    }

    // the step's three meshes together, for the item
    private static void writeStepItemModel(String id) throws IOException {
        write("models/block/" + id + "/item.json", "{\n"
            + "  \"parent\": \"block/block\",\n"
            + "  \"loader\": \"neoforge:composite\",\n"
            + textures() + ",\n"
            + "  \"children\": {\n"
            + "    \"body\": {\"parent\": \"" + MOD + ":block/" + id + "/body\"},\n"
            + "    \"side_left\": {\"parent\": \"" + MOD + ":block/" + id + "/side_left\"},\n"
            + "    \"side_right\": {\"parent\": \"" + MOD + ":block/" + id + "/side_right\"}\n"
            + "  }\n"
            + "}\n");
    }

    private static String textures() {
        return "  \"textures\": {\n"
            + "    \"top\": \"" + MOD + ":block/truck_steel_deck_top\",\n"
            + "    \"side\": \"" + MOD + ":block/truck_flatbed_side\",\n"
            + "    \"bottom\": \"" + MOD + ":block/truck_flatbed_bottom\",\n"
            + "    \"particle\": \"" + MOD + ":block/truck_steel_deck_top\"\n"
            + "  }";
    }

    // drawn for north: the blockstate turns it clockwise for the other facings
    private static String cornerBlockstate() {
        List<String> variants = new ArrayList<>();
        String[] facings = {"north", "east", "south", "west"};

        for (int turn = 0; turn < facings.length; turn++) {
            for (String half : new String[] {"bottom", "top"}) {
                String rotation = turn == 0 ? "" : ", \"y\": " + 90 * turn;

                variants.add("    \"facing=" + facings[turn] + ",half=" + half + "\": {\"model\": \"" + MOD
                    + ":block/truck_steel_deck_corner/" + half + "\"" + rotation + "}");
            }
        }

        return "{\n  \"variants\": {\n" + String.join(",\n", variants) + "\n  }\n}\n";
    }

    // drawn for south (downhill +z): the blockstate turns it clockwise for the other facings
    private static String stepBlockstate(String id) {
        List<String> parts = new ArrayList<>();
        String[] facings = {"south", "west", "north", "east"};
        String folder = MOD + ":block/" + id + "/";

        for (int turn = 0; turn < facings.length; turn++) {
            String rotation = turn == 0 ? "" : ", \"y\": " + 90 * turn;
            String facing = "\"facing\": \"" + facings[turn] + "\"";

            parts.add("    {\"when\": {" + facing + "}, \"apply\": {\"model\": \"" + folder + "body\"" + rotation + "}}");
            parts.add("    {\"when\": {" + facing + ", \"left\": \"false\"}, \"apply\": {\"model\": \"" + folder
                + "side_left\"" + rotation + "}}");
            parts.add("    {\"when\": {" + facing + ", \"right\": \"false\"}, \"apply\": {\"model\": \"" + folder
                + "side_right\"" + rotation + "}}");
        }

        return "{\n  \"multipart\": [\n" + String.join(",\n", parts) + "\n  ]\n}\n";
    }

    private static void write(String path, String text) throws IOException {
        Path file = ASSETS.resolve(path);

        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    /** A quad corner in model pixels with its texture position (0..1, top left = 0, 0). */
    private record Corner(double x, double y, double z, double u, double v) {
    }

    private static final class Obj {
        final String name;
        final List<String> lines = new ArrayList<>();
        int vertexCount;
        int normalCount;

        Obj(String name) {
            this.name = name;
            lines.add("# Generated by art/TruckSteelDeckObj.java, do not edit.");
            lines.add("mtllib steel_deck.mtl");
            lines.add("o " + name);
        }

        void material(String material) {
            lines.add("usemtl " + material);
        }

        /** Adds a quad (a triangle repeats its last corner), turning it so its front side faces outward. */
        void addQuad(double[] outward, Corner... corners) {
            List<Corner> ordered = new ArrayList<>(List.of(corners));
            double[] normal = cross(subtract(ordered.get(1), ordered.get(0)), subtract(ordered.get(2), ordered.get(0)));

            if (dot(normal, outward) < 0) {
                ordered = ordered.reversed();
            }

            StringBuilder face = new StringBuilder("f");

            lines.add(format("vn %s %s %s", outward[0], outward[1], outward[2]));
            normalCount++;

            for (Corner corner : ordered) {
                // OBJ counts in blocks; the model sets flip_v, so the file stores 1 - v
                lines.add(format("v %s %s %s", corner.x / 16, corner.y / 16, corner.z / 16));
                lines.add(format("vt %s %s", corner.u, 1 - corner.v));
                vertexCount++;
                face.append(' ').append(vertexCount).append('/').append(vertexCount).append('/').append(normalCount);
            }

            lines.add(face.toString());
        }

        void write() throws IOException {
            Files.writeString(MESHES.resolve(name + ".obj"), String.join("\n", lines) + "\n");
        }

        private static double[] subtract(Corner first, Corner second) {
            return new double[] {first.x - second.x, first.y - second.y, first.z - second.z};
        }

        private static double[] cross(double[] first, double[] second) {
            return new double[] {
                first[1] * second[2] - first[2] * second[1],
                first[2] * second[0] - first[0] * second[2],
                first[0] * second[1] - first[1] * second[0]
            };
        }

        private static double dot(double[] first, double[] second) {
            return first[0] * second[0] + first[1] * second[1] + first[2] * second[2];
        }

        private static String format(String pattern, Object... numbers) {
            Object[] texts = new Object[numbers.length];

            for (int index = 0; index < numbers.length; index++) {
                texts[index] = String.format(Locale.ROOT, "%.6f", (Double) numbers[index]).replaceAll("0+$", "")
                    .replaceAll("\\.$", "");
            }

            return String.format(Locale.ROOT, pattern, texts);
        }
    }
}
