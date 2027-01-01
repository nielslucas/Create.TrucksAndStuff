import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Writes the models of the Wheel Mud Ruts: the flat Wheel Dirt Ruts with a raised edge of mud along both sides of each
 * rut. The straight and diagonal meshes are made from the dirt ones, so both kinds of road line up. Run from the
 * repository root:
 *
 *   java art/MudRutsObj.java
 *
 * <p>The sides of the edges slope: the mesh of a bend leaves out upright faces. They are less steep than 45 degrees, so
 * the game gives them the light of a top face.
 */
public final class MudRutsObj {
    private static final Path TRACKS = Path.of("src/main/resources/assets/create_trucksandstuff/models/block/track");
    private static final Path DIRT = TRACKS.resolve("dirt_wheel_ruts");
    private static final Path MUD = TRACKS.resolve("mud_wheel_ruts");
    private static final double PIXEL = 1 / 16d;
    /** Across a rut: the pixel, and how many pixels the mud is raised there. */
    private static final double[][] PROFILE = {{0, 0}, {2, 1.5}, {4, 0}, {12, 0}, {14, 1.5}, {16, 0}};
    /** Keeps the texture coordinates just inside the sprite, as the dirt meshes do. */
    private static final double TEXTURE_INSET = 0.000625;
    private static final double SEGMENT_Y = -0.7875 * PIXEL;
    private static final double SLOPE_LIFT = 0.2 * PIXEL;
    /** The earth under a slope is 3 blocks wide: 1.95 px of each rut would hang beside it. */
    private static final double SLOPE_CUT = 1.95;
    /** From the side of the block to the near side of the rut right of the middle, in pixels. */
    private static final double RIGHT_RUT = 17.95;

    /** One corner of a rut seen from above: its place, and its texture coordinates. */
    private record Corner(double x, double y, double z, double across, double along) {
        Corner towards(Corner other, double part) {
            return new Corner(x + (other.x - x) * part, y + (other.y - y) * part, z + (other.z - z) * part,
                across + (other.across - across) * part, along + (other.along - along) * part);
        }

        Corner raised(double height) {
            return new Corner(x, y + height, z, across, along);
        }
    }

    /** A flat rut; the near side is where the texture starts, and each side runs along the road. */
    private record Rut(Corner nearStart, Corner nearEnd, Corner farEnd, Corner farStart) {
    }

    private MudRutsObj() {
    }

    public static void main(String[] arguments) throws IOException {
        Files.createDirectories(MUD);

        for (String shape : List.of("z_ortho", "x_ortho", "diag", "diag_2")) {
            writeMesh(shape, readRuts(DIRT.resolve(shape + ".obj")), 0, 16);
        }

        List<Rut> segment = List.of(rut(-8, SEGMENT_Y, SEGMENT_Y));

        writeMesh("segment_left", segment, 0, 16);
        writeMesh("segment_right", segment, 0, 16);
        Files.writeString(MUD.resolve("ascending_ruts.obj"), mesh(
            strips(rut(-RIGHT_RUT, SLOPE_LIFT, 1 + SLOPE_LIFT), SLOPE_CUT, 16),
            strips(rut(RIGHT_RUT, SLOPE_LIFT, 1 + SLOPE_LIFT), 0, 16 - SLOPE_CUT)));
        writeModels();
    }

    /** A rut along z that starts at the given pixel, with its height at both ends. */
    private static Rut rut(double fromPixel, double startY, double endY) {
        double near = fromPixel * PIXEL;

        return new Rut(new Corner(near, startY, 0, TEXTURE_INSET, TEXTURE_INSET),
            new Corner(near, endY, 1, TEXTURE_INSET, 1 - TEXTURE_INSET),
            new Corner(near + 1, endY, 1, 1 - TEXTURE_INSET, 1 - TEXTURE_INSET),
            new Corner(near + 1, startY, 0, 1 - TEXTURE_INSET, TEXTURE_INSET));
    }

    /** Reads a flat mesh of one face per rut, its corners in the order of {@link Rut}. */
    private static List<Rut> readRuts(Path file) throws IOException {
        List<Corner> corners = new ArrayList<>();
        double[][] texture = {{TEXTURE_INSET, TEXTURE_INSET}, {TEXTURE_INSET, 1 - TEXTURE_INSET},
            {1 - TEXTURE_INSET, 1 - TEXTURE_INSET}, {1 - TEXTURE_INSET, TEXTURE_INSET}};

        for (String line : Files.readAllLines(file)) {
            if (!line.startsWith("v ")) {
                continue;
            }

            String[] parts = line.split(" ");
            double[] coordinates = texture[corners.size() % 4];

            corners.add(new Corner(Double.parseDouble(parts[1]), Double.parseDouble(parts[2]),
                Double.parseDouble(parts[3]), coordinates[0], coordinates[1]));
        }

        List<Rut> ruts = new ArrayList<>();

        for (int index = 0; index < corners.size(); index += 4) {
            ruts.add(new Rut(corners.get(index), corners.get(index + 1), corners.get(index + 2),
                corners.get(index + 3)));
        }

        return ruts;
    }

    /** The rut from one pixel across it to another, cut lengthwise where the profile bends. */
    private static List<Rut> strips(Rut rut, double fromPixel, double toPixel) {
        List<Rut> strips = new ArrayList<>();

        for (int index = 0; index + 1 < PROFILE.length; index++) {
            double near = Math.max(PROFILE[index][0], fromPixel);
            double far = Math.min(PROFILE[index + 1][0], toPixel);

            if (near >= far) {
                continue;
            }

            strips.add(new Rut(across(rut.nearStart, rut.farStart, near), across(rut.nearEnd, rut.farEnd, near),
                across(rut.nearEnd, rut.farEnd, far), across(rut.nearStart, rut.farStart, far)));
        }

        return strips;
    }

    private static Corner across(Corner near, Corner far, double pixel) {
        int index = 0;

        while (pixel > PROFILE[index + 1][0]) {
            index++;
        }

        double[] from = PROFILE[index];
        double[] to = PROFILE[index + 1];
        double raised = from[1] + (to[1] - from[1]) * (pixel - from[0]) / (to[0] - from[0]);

        return near.towards(far, pixel / 16).raised(raised * PIXEL);
    }

    private static void writeMesh(String shape, List<Rut> ruts, double fromPixel, double toPixel) throws IOException {
        List<Rut> strips = new ArrayList<>();

        for (Rut rut : ruts) {
            strips.addAll(strips(rut, fromPixel, toPixel));
        }

        Files.writeString(MUD.resolve(shape + ".obj"), mesh(strips, List.of()));
        Files.writeString(MUD.resolve(shape + ".json"), meshModel(shape));
    }

    private static String mesh(List<Rut> first, List<Rut> second) {
        StringBuilder text = new StringBuilder("# Made by art/MudRutsObj.java.\nmtllib ruts.mtl\no ruts\n");
        int count = 0;

        for (Rut strip : Stream.concat(first.stream(), second.stream()).toList()) {
            List<Corner> corners = List.of(strip.nearStart, strip.nearEnd, strip.farEnd, strip.farStart);
            StringBuilder face = new StringBuilder("usemtl ruts\nf");

            count++;

            for (int index = 0; index < corners.size(); index++) {
                Corner corner = corners.get(index);
                int number = (count - 1) * 4 + index + 1;

                text.append(line("v", corner.x, corner.y, corner.z));
                text.append(line("vt", corner.across, corner.along));
                face.append(' ').append(number).append('/').append(number).append('/').append(count);
            }

            text.append(normal(strip)).append(face).append('\n');
        }

        return text.toString();
    }

    private static String normal(Rut strip) {
        double alongX = strip.nearEnd.x - strip.nearStart.x;
        double alongY = strip.nearEnd.y - strip.nearStart.y;
        double alongZ = strip.nearEnd.z - strip.nearStart.z;
        double acrossX = strip.farStart.x - strip.nearStart.x;
        double acrossY = strip.farStart.y - strip.nearStart.y;
        double acrossZ = strip.farStart.z - strip.nearStart.z;
        double x = alongY * acrossZ - alongZ * acrossY;
        double y = alongZ * acrossX - alongX * acrossZ;
        double z = alongX * acrossY - alongY * acrossX;
        double length = Math.sqrt(x * x + y * y + z * z);

        return line("vn", x / length, y / length, z / length);
    }

    private static String line(String kind, double... values) {
        StringBuilder text = new StringBuilder(kind);

        for (double value : values) {
            text.append(String.format(Locale.ROOT, " %.6f", value));
        }

        return text.append('\n').toString();
    }

    private static String meshModel(String shape) {
        return """
            {
              "loader": "neoforge:obj",
              "model": "create_trucksandstuff:models/block/track/mud_wheel_ruts/%s.obj",
              "ambientocclusion": false,
              "render_type": "minecraft:cutout_mipped",
              "textures": {
                "ruts": "create_trucksandstuff:block/mud_wheel_ruts",
                "particle": "create_trucksandstuff:block/mud_wheel_ruts"
              }
            }
            """.formatted(shape);
    }

    /** The slope lies on the same earth as the dirt one; the riser and the crossings are the dirt ones in mud. */
    private static void writeModels() throws IOException {
        Files.writeString(MUD.resolve("ruts.mtl"), "newmtl ruts\nmap_Kd #ruts\n");
        Files.writeString(MUD.resolve("ascending_ruts.json"), meshModel("ascending_ruts"));
        Files.writeString(MUD.resolve("ascending.json"), """
            {
              "loader": "neoforge:composite",
              "render_type": "minecraft:cutout_mipped",
              "textures": {
                "particle": "create_trucksandstuff:block/mud_wheel_ruts"
              },
              "children": {
                "fill": {"parent": "create_trucksandstuff:block/track/dirt_wheel_ruts/ascending_fill"},
                "ruts": {"parent": "create_trucksandstuff:block/track/mud_wheel_ruts/ascending_ruts"}
              }
            }
            """);

        for (String model : List.of("tie", "cross_ortho", "cross_diag", "cross_d1_xo", "cross_d1_zo", "cross_d2_xo",
            "cross_d2_zo")) {
            String dirt = Files.readString(DIRT.resolve(model + ".json"));

            Files.writeString(MUD.resolve(model + ".json"), dirt.replace("dirt_wheel_ruts", "mud_wheel_ruts"));
        }
    }
}
