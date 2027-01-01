import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.WritableRaster;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Draws the item icons of the recipe book the way the inventory shows them. Made from the model-preview skill's tool:
 * renders Minecraft block models (JSON with elements) to a PNG contact sheet with several
 * views, and prints a report of what it found (bounds, overhang, invalid rotations, missing
 * textures, UVs out of range). Dependency-free: run with {@code java RecipeIcons.java}.
 *
 * <pre>
 * java RecipeIcons.java &lt;out.png&gt; [options] &lt;part&gt;...
 *   part:  path/to/model.json | ns:block/x | path/to/blockstate.json#prop=value,prop=value
 *          followed by optional modifiers, each starting with '+':
 *            +x90 +y180          blockstate-style rotation (multiples of 90) around the block centre
 *            +at0,16,0           offset in pixels (16 = one block), e.g. +at16,0,0 is the block to the east
 *   options:
 *     --views iso,iso_nw,below,north,east,south,west,up,down    (default: iso,iso_nw,below,north,south,east,west,up)
 *     --size N            panel size in pixels (default 300)
 *     --res DIR           extra resources root (folder that contains assets/); repeatable
 *     --jar GLOB|PATH     extra jar with assets (e.g. create-1.21.1-*.jar); repeatable
 *     --tint RRGGBB       colour for faces with a tintindex (default: untinted)
 *     --no-edges          do not outline element edges
 *     --no-block          do not draw the 16x16x16 block outline(s)
 * </pre>
 */
public class RecipeIcons {
	private static final double DEPTH_EPSILON = 0.06;

	private static final Map<String, double[]> VIEW_DIRECTIONS = new LinkedHashMap<>();

	private static final Map<String, String> VIEW_LABELS = new HashMap<>();

	static {
		addView("iso", 0.612, 0.5, 0.612, "iso from south-east, above");
		addView("iso_nw", -0.612, 0.5, -0.612, "iso from north-west, above");
		addView("iso_ne", 0.612, 0.5, -0.612, "iso from north-east, above");
		addView("iso_sw", -0.612, 0.5, 0.612, "iso from south-west, above");
		addView("below", 0.612, -0.5, 0.612, "iso from south-east, below");
		addView("below_nw", -0.612, -0.5, -0.612, "iso from north-west, below");
		addView("north", 0, 0, -1, "north side (west on the right)");
		addView("south", 0, 0, 1, "south side (east on the right)");
		addView("east", 1, 0, 0, "east side (south on the left)");
		addView("west", -1, 0, 0, "west side (north on the left)");
		addView("up", 0, 1, 0, "top (north up, east right)");
		addView("down", 0, -1, 0, "bottom (south up, east right)");
	}

	private static void addView(String name, double x, double y, double z, String label) {
		double length = Math.sqrt(x * x + y * y + z * z);

		VIEW_DIRECTIONS.put(name, new double[] {x / length, y / length, z / length});
		VIEW_LABELS.put(name, label);
	}

	private final List<Path> resourceRoots = new ArrayList<>();

	private final List<String> jarSpecs = new ArrayList<>();

	private final Map<String, ZipFile> openJars = new LinkedHashMap<>();

	private final Map<String, BufferedImage> textureCache = new HashMap<>();

	private final Set<String> report = new LinkedHashSet<>();

	private final List<Quad> quads = new ArrayList<>();

	private final List<double[]> blockOffsets = new ArrayList<>();

	private Integer tint;

	private static final int RENDER_SIZE = 384;
	private static final int ICON_SIZE = 96;
	private static final int SCENE_SIZE = 1600;

	/** java RecipeIcons.java <folder> <item id or texture:id>...: one PNG for each, and the names of all items. */
	public static void main(String[] arguments) throws Exception {
		Path folder = Path.of(arguments[0]);

		Files.createDirectories(folder);

		RecipeIcons names = new RecipeIcons();

		names.addDefaultResourceRoots(List.of());

		StringBuilder allNames = new StringBuilder("[");

		for (String namespace : List.of("minecraft", "create"))
			allNames.append(allNames.length() > 1 ? "," : "").append(names.readAsset(namespace + ":en_us", "lang", ".json"));

		Files.writeString(folder.resolve("names.json"), allNames.append("]"), StandardCharsets.UTF_8);

		for (int index = 1; index < arguments.length; index++) {
			String id = arguments[index];
			RecipeIcons icons = new RecipeIcons();

			if (id.endsWith(".struct")) {
				icons.tint = 0x91BD59;
				icons.addDefaultResourceRoots(List.of());
				icons.addStructure(Path.of(id));
				ImageIO.write(icons.scene(), "png",
					folder.resolve(Path.of(id).getFileName().toString().replace(".struct", ".png")).toFile());

				for (String line : icons.report) {
					if (line.startsWith("ERROR"))
						System.out.println(id + ": " + line);
				}

				continue;
			}

			icons.tint = id.startsWith("texture:") ? 0x3F76E4 : 0x91BD59;
			icons.addDefaultResourceRoots(List.of());
			ImageIO.write(icons.icon(id), "png", folder.resolve(id.replace(':', '_').replace('/', '_') + ".png").toFile());

			for (String line : icons.report) {
				if (line.startsWith("ERROR"))
					System.out.println(id + ": " + line);
			}
		}
	}

	@SuppressWarnings("unchecked")
	private BufferedImage icon(String id) throws IOException {
		if (id.startsWith("texture:")) {
			BufferedImage fluid = resolveTexture(id.substring(8), Map.of(), id);

			return id.contains("water") ? tinted(fluid) : fluid;
		}

		String model = id.replaceFirst(":", ":item/");
		Map<String, String> textures = new HashMap<>();
		Map<String, Object> current = loadModel(model);

		while (current != null) {
			if (current.get("textures") instanceof Map<?, ?> map)
				((Map<String, Object>) map).forEach((key, value) -> textures.putIfAbsent(key, String.valueOf(value)));

			current = current.get("elements") == null && current.get("parent") instanceof String parent
				&& !parent.startsWith("builtin/") ? loadModel(parent) : null;
		}

		if (textures.containsKey("layer0"))
			return resolveTexture(textures.get("layer0"), textures, id);

		addModel(model, 0, 0, new double[] {0, 0, 0}, false);

		if (quads.isEmpty())
			report.add("ERROR nothing to draw");

		Camera camera = new Camera(VIEW_DIRECTIONS.get(iconView(id, model)));
		// small parts may fill the icon, but no more than one and a half times their size in the inventory
		double scale = Math.min(fitScale(camera, RENDER_SIZE), RENDER_SIZE / 27.0 * 1.5);

		return shrink(renderPanel(camera, RENDER_SIZE, scale, false, false), RENDER_SIZE / ICON_SIZE);
	}

	/** The side the inventory shows, from the turn in the model's gui display. */
	@SuppressWarnings("unchecked")
	private String iconView(String id, String model) throws IOException {
		// a slope that goes up to the front would show only its edge
		if (id.endsWith("_step"))
			return "iso_sw";

		for (Map<String, Object> current = loadModel(model); current != null; ) {
			if (current.get("display") instanceof Map<?, ?> display && display.get("gui") instanceof Map<?, ?> gui
					&& gui.get("rotation") instanceof List<?> rotation) {
				return switch (Math.floorMod(((Number) rotation.get(1)).intValue(), 360)) {
					case 45 -> "iso_sw";
					case 135 -> "iso_nw";
					case 315 -> "iso";
					default -> "iso_ne";
				};
			}

			current = current.get("parent") instanceof String parent && !parent.startsWith("builtin/") ? loadModel(parent) : null;
		}

		return "iso_ne";
	}

	/** The blocks of a ponder schematic, seen from where a ponder shows them. */
	private BufferedImage scene() {
		Camera camera = new Camera(VIEW_DIRECTIONS.get("iso_nw"));
		BufferedImage image = shrink(renderPanel(camera, SCENE_SIZE, fitScale(camera, SCENE_SIZE), false, false), 2);
		int top = 0;
		int bottom = image.getHeight() - 1;

		while (isEmptyRow(image, top)) top++;
		while (isEmptyRow(image, bottom)) bottom--;

		return image.getSubimage(0, top, image.getWidth(), bottom - top + 1);
	}

	private static boolean isEmptyRow(BufferedImage image, int y) {
		for (int x = 0; x < image.getWidth(); x++) {
			if (image.getRGB(x, y) != 0)
				return false;
		}

		return true;
	}

	/** Reads a text spec of the mc-structure skill: a palette, and layers with one character for each block. */
	private void addStructure(Path spec) throws IOException {
		Map<Character, String> palette = new HashMap<>();
		int layer = -1;
		int row = 0;

		for (String line : Files.readAllLines(spec, StandardCharsets.UTF_8)) {
			if (line.startsWith("  ")) {
				palette.put(line.charAt(2), line.substring(4).trim());
				continue;
			}

			if (line.startsWith("layer ")) {
				layer = Integer.parseInt(line.substring(6).trim());
				row = 0;
				continue;
			}

			if (line.equals("end")) {
				layer = -1;
				continue;
			}

			if (layer < 0)
				continue;

			for (int column = 0; column < line.length(); column++) {
				if (line.charAt(column) != '.')
					addBlock(palette.get(line.charAt(column)), new double[] {column * 16, layer * 16, row * 16});
			}

			row++;
		}
	}

	private void addBlock(String state, double[] offset) throws IOException {
		int bracket = state.indexOf('[');
		String id = bracket < 0 ? state : state.substring(0, bracket);
		String properties = bracket < 0 ? "" : state.substring(bracket + 1, state.length() - 1);

		// the parts that the game draws with code
		if (id.equals("create:belt")) {
			String part = properties.replaceAll(".*part=(\\w+).*", "$1");

			for (String model : List.of(part, part + "_bottom"))
				addModel("create:block/belt/" + model, 0, turnFromSouth(properties), offset, false);

			// the pulley stands upright in its model, and lies across the belt
			if (!part.equals("middle"))
				addModel("create:block/belt_pulley", 90, turnFromSouth(properties) + 90, offset, false);

			return;
		}

		addBlockstate(id + "#" + properties, 0, 0, offset);

		switch (id) {
			case "create_trucksandstuff:waterjet" -> {
				addModel("create_trucksandstuff:block/waterjet/carriage", 0, 0, offset, false);
				addModel("create_trucksandstuff:block/waterjet/nozzle", 0, 0, offset, false);
				addModel("create:block/cogwheel_shaftless", 0, 0, offset, false);
			}
			case "create_trucksandstuff:welder" -> {
				addModel("create_trucksandstuff:block/welder/torch", 0, 0, offset, false);
				addModel("create:block/cogwheel_shaftless", 0, 0, offset, false);
			}
			case "create:gearbox" -> addGearboxShafts(properties, offset);
			case "create:fluid_pipe" -> {
				for (String side : List.of("north", "east", "south", "west", "up", "down")) {
					if (properties.contains(side + "=true"))
						addModel("create:block/fluid_pipe/connection/" + side, 0, 0, offset, false);
				}
			}
			case "create:mechanical_pump" -> addModel("create:block/mechanical_pump/cog", 90, 0, offset, false);
			case "create_trucksandstuff:truck_bogey" -> addAxle(offset);
			default -> { }
		}
	}

	/** How far a model that faces south turns for the facing in these properties. */
	private static int turnFromSouth(String properties) {
		return List.of("south", "west", "north", "east").indexOf(properties.replaceAll(".*facing=(\\w+).*", "$1")) * 90;
	}

	// half a shaft on each of the four sides around the gearbox's axis
	private void addGearboxShafts(String properties, double[] offset) throws IOException {
		String shaft = "create:block/shaft_half";

		if (!properties.contains("axis=y")) {
			addModel(shaft, 90, 0, offset, false);
			addModel(shaft, 270, 0, offset, false);
		}

		if (!properties.contains("axis=z")) {
			addModel(shaft, 0, 0, offset, false);
			addModel(shaft, 0, 180, offset, false);
		}

		if (!properties.contains("axis=x")) {
			addModel(shaft, 0, 90, offset, false);
			addModel(shaft, 0, 270, offset, false);
		}
	}

	// a single axle along x, as TruckBogeyRenderer places it: its models stand on the track block below the bogey
	private void addAxle(double[] offset) throws IOException {
		String models = "create_trucksandstuff:block/truck_bogey/";

		addModel(models + "front_frame", 0, 90, new double[] {offset[0], offset[1] - 16, offset[2]}, false);
		addModel(models + "chunky_front_wheel_left", 0, 90,
			new double[] {offset[0], offset[1] - 16 + 5.2, offset[2] - 2.5}, false);
		addModel(models + "chunky_front_wheel_right", 0, 90,
			new double[] {offset[0], offset[1] - 16 + 5.2, offset[2] + 2.5}, false);
	}

	private void addObj(String reference, Map<String, String> textures, int rotationX, int rotationY, double[] offset,
			int outerX, int outerY) throws IOException {
		String text = readAsset(reference, "", "");

		if (text == null) {
			report.add("ERROR obj not found: " + reference);
			return;
		}

		List<double[]> vertices = new ArrayList<>();
		List<double[]> coordinates = new ArrayList<>();
		Map<String, String> materials = new HashMap<>();
		String texture = null;

		for (String line : text.split("\\R")) {
			String[] words = line.trim().split("\\s+");

			switch (words[0]) {
				case "mtllib" -> readMaterials(reference, words[1], materials);
				case "usemtl" -> texture = materials.get(words[1]);
				case "v" -> vertices.add(new double[] {number(words[1]) * 16, number(words[2]) * 16, number(words[3]) * 16});
				case "vt" -> coordinates.add(new double[] {number(words[1]) * 16, 16 - number(words[2]) * 16});
				case "f" -> addObjFace(words, vertices, coordinates, resolveTexture(texture, textures, reference), rotationX,
					rotationY, offset, outerX, outerY);
				default -> { }
			}
		}
	}

	private void addObjFace(String[] words, List<double[]> vertices, List<double[]> coordinates, BufferedImage texture,
			int rotationX, int rotationY, double[] offset, int outerX, int outerY) {
		// a fan of triangles, each a quad whose last corner is doubled
		for (int second = 2; second < words.length - 1; second++) {
			String[] corners = {words[1], words[second], words[second + 1], words[second + 1]};
			Quad quad = new Quad();

			for (int corner = 0; corner < 4; corner++) {
				String[] indices = corners[corner].split("/");
				double[] position = transform(vertices.get(Integer.parseInt(indices[0]) - 1), Map.of(), rotationX, rotationY,
					outerX, outerY);

				quad.positions[corner] = new double[] {position[0] + offset[0], position[1] + offset[1], position[2] + offset[2]};
				quad.uvs[corner] = coordinates.get(Integer.parseInt(indices[1]) - 1);
			}

			double[] first = quad.positions[0];
			double[] normal = cross(minus(quad.positions[1], first), minus(quad.positions[2], first));

			if (dot(normal, normal) < 1e-12)
				continue;

			quad.normal = normalize(normal);
			quad.shade = true;
			quad.texture = texture;
			quads.add(quad);
		}
	}

	private void readMaterials(String reference, String file, Map<String, String> materials) throws IOException {
		String text = readAsset(reference.substring(0, reference.lastIndexOf('/') + 1) + file, "", "");
		String material = null;

		for (String line : text == null ? new String[0] : text.split("\\R")) {
			String[] words = line.trim().split("\\s+");

			if (words[0].equals("newmtl"))
				material = words[1];

			if (words[0].equals("map_Kd"))
				materials.put(material, words[1]);
		}
	}

	private static double number(String text) {
		return Double.parseDouble(text);
	}

	private static double[] minus(double[] a, double[] b) {
		return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
	}

	private BufferedImage tinted(BufferedImage image) {
		BufferedImage result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);

		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++)
				result.setRGB(x, y, 0xff000000 | multiply(image.getRGB(x, y), tint));
		}

		return result;
	}

	/** Averages blocks of pixels, so slanted edges come out smooth. */
	private static BufferedImage shrink(BufferedImage large, int step) {
		int width = large.getWidth() / step;
		int height = large.getHeight() / step;
		BufferedImage small = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				long alpha = 0, red = 0, green = 0, blue = 0;

				for (int index = 0; index < step * step; index++) {
					int color = large.getRGB(x * step + index % step, y * step + index / step);
					int part = color >>> 24;

					alpha += part;
					red += (long) part * (color >> 16 & 255);
					green += (long) part * (color >> 8 & 255);
					blue += (long) part * (color & 255);
				}

				if (alpha > 0)
					small.setRGB(x, y, (int) (alpha / (step * step) << 24 | red / alpha << 16 | green / alpha << 8 | blue / alpha));
			}
		}

		return small;
	}

	// ---------------------------------------------------------------- parts and models

	private void addDefaultResourceRoots(List<String> parts) {
		for (String part : parts) {
			File file = new File(stripModifiers(part).split("#")[0]);

			if (!file.isFile())
				continue;

			Path path = file.toPath().toAbsolutePath();

			for (Path folder = path.getParent(); folder != null; folder = folder.getParent()) {
				if (folder.getFileName() != null && folder.getFileName().toString().equals("assets")) {
					addRoot(folder.getParent());
					break;
				}
			}
		}

		for (String candidate : List.of("src/main/resources", "src/generated/resources"))
			addRoot(Path.of(candidate).toAbsolutePath());
	}

	private void addRoot(Path root) {
		if (Files.isDirectory(root) && !resourceRoots.contains(root))
			resourceRoots.add(root);
	}

	private static String stripModifiers(String part) {
		int plus = part.indexOf('+');

		return plus < 0 ? part : part.substring(0, plus);
	}

	private void addPart(String part) throws IOException {
		String[] pieces = part.split("\\+");
		String target = pieces[0];
		int rotationX = 0;
		int rotationY = 0;
		double[] offset = {0, 0, 0};

		for (int index = 1; index < pieces.length; index++) {
			String modifier = pieces[index];

			if (modifier.startsWith("at")) {
				String[] numbers = modifier.substring(2).split(",");
				offset = new double[] {Double.parseDouble(numbers[0]), Double.parseDouble(numbers[1]), Double.parseDouble(numbers[2])};
				continue;
			}

			if (modifier.startsWith("x")) {
				rotationX = Integer.parseInt(modifier.substring(1));
				continue;
			}

			if (modifier.startsWith("y")) {
				rotationY = Integer.parseInt(modifier.substring(1));
				continue;
			}

			throw fail("unknown modifier '+" + modifier + "' in " + part);
		}

		addBlockOffset(offset);

		if (target.contains("#")) {
			addBlockstate(target, rotationX, rotationY, offset);
			return;
		}

		addModel(target, rotationX, rotationY, offset, false);
	}

	private void addBlockOffset(double[] offset) {
		double[] block = {Math.floor(offset[0] / 16) * 16, Math.floor(offset[1] / 16) * 16, Math.floor(offset[2] / 16) * 16};

		for (double[] known : blockOffsets) {
			if (Arrays.equals(known, block))
				return;
		}

		blockOffsets.add(block);
	}

	@SuppressWarnings("unchecked")
	private void addBlockstate(String target, int rotationX, int rotationY, double[] offset) throws IOException {
		String[] split = target.split("#", 2);
		Map<String, String> properties = new LinkedHashMap<>();

		for (String pair : split[1].split(",")) {
			if (pair.isBlank())
				continue;

			String[] keyValue = pair.split("=", 2);
			properties.put(keyValue[0].trim(), keyValue[1].trim());
		}

		Map<String, Object> blockstate = (Map<String, Object>) Json.parse(readAsset(split[0], "blockstates", ".json"));
		Set<String> unknownProperties = new LinkedHashSet<>();
		int applied = 0;

		if (blockstate.containsKey("variants")) {
			for (var entry : ((Map<String, Object>) blockstate.get("variants")).entrySet()) {
				if (!variantMatches(entry.getKey(), properties, unknownProperties))
					continue;

				addApplied(entry.getValue(), rotationX, rotationY, offset);
				applied++;
				break;
			}
		}

		if (blockstate.containsKey("multipart")) {
			for (Object caseObject : (List<Object>) blockstate.get("multipart")) {
				Map<String, Object> multipartCase = (Map<String, Object>) caseObject;
				Object when = multipartCase.get("when");

				if (when != null && !conditionMatches((Map<String, Object>) when, properties, unknownProperties))
					continue;

				addApplied(multipartCase.get("apply"), rotationX, rotationY, offset);
				applied++;
			}
		}

		if (!unknownProperties.isEmpty())
			report.add("NOTE " + split[0] + ": properties not given, treated as not matching: " + unknownProperties);

		report.add("INFO " + target + ": " + applied + " model(s) applied");
	}

	private static boolean variantMatches(String key, Map<String, String> properties, Set<String> unknownProperties) {
		if (key.isEmpty() || key.equals("normal"))
			return true;

		for (String pair : key.split(",")) {
			String[] keyValue = pair.split("=", 2);
			String actual = properties.get(keyValue[0]);

			if (actual == null)
				unknownProperties.add(keyValue[0]);

			if (!keyValue[1].equals(actual))
				return false;
		}

		return true;
	}

	@SuppressWarnings("unchecked")
	private static boolean conditionMatches(Map<String, Object> condition, Map<String, String> properties, Set<String> unknownProperties) {
		if (condition.containsKey("OR")) {
			for (Object child : (List<Object>) condition.get("OR")) {
				if (conditionMatches((Map<String, Object>) child, properties, unknownProperties))
					return true;
			}

			return false;
		}

		if (condition.containsKey("AND")) {
			for (Object child : (List<Object>) condition.get("AND")) {
				if (!conditionMatches((Map<String, Object>) child, properties, unknownProperties))
					return false;
			}

			return true;
		}

		for (var entry : condition.entrySet()) {
			String actual = properties.get(entry.getKey());

			if (actual == null)
				unknownProperties.add(entry.getKey());

			if (actual == null || !Arrays.asList(String.valueOf(entry.getValue()).split("\\|")).contains(actual))
				return false;
		}

		return true;
	}

	@SuppressWarnings("unchecked")
	private void addApplied(Object apply, int rotationX, int rotationY, double[] offset) throws IOException {
		if (apply instanceof List<?> list)
			apply = list.get(0);

		Map<String, Object> model = (Map<String, Object>) apply;
		int modelX = model.containsKey("x") ? ((Number) model.get("x")).intValue() : 0;
		int modelY = model.containsKey("y") ? ((Number) model.get("y")).intValue() : 0;

		if (Boolean.TRUE.equals(model.get("uvlock")))
			report.add("NOTE uvlock is ignored by the preview (" + model.get("model") + ")");

		// The blockstate's own rotation first, then the rotation given on the command line.
		addModel((String) model.get("model"), modelX, modelY, offset, true, rotationX, rotationY);
	}

	private void addModel(String target, int rotationX, int rotationY, double[] offset, boolean fromBlockstate) throws IOException {
		addModel(target, rotationX, rotationY, offset, fromBlockstate, 0, 0);
	}

	@SuppressWarnings("unchecked")
	private void addModel(String target, int rotationX, int rotationY, double[] offset, boolean fromBlockstate, int outerX, int outerY) throws IOException {
		String name = target;
		Map<String, Object> model = target.endsWith(".json") && !target.contains(":") || new File(target).isFile()
			? (Map<String, Object>) Json.parse(Files.readString(Path.of(target), StandardCharsets.UTF_8))
			: loadModel(target);

		if (model == null) {
			report.add("ERROR model not found: " + target);
			return;
		}

		addModel(model, name, Map.of(), rotationX, rotationY, offset, outerX, outerY);
	}

	@SuppressWarnings("unchecked")
	private void addModel(Map<String, Object> model, String name, Map<String, String> outerTextures, int rotationX,
			int rotationY, double[] offset, int outerX, int outerY) throws IOException {
		Map<String, String> textures = new HashMap<>(outerTextures);
		List<Object> elements = null;

		// Walk the parent chain: the child's textures win, the first elements found win.
		for (Map<String, Object> current = model; current != null; ) {
			if (current.get("textures") instanceof Map<?, ?> map) {
				for (var entry : ((Map<String, Object>) map).entrySet())
					textures.putIfAbsent(entry.getKey(), String.valueOf(entry.getValue()));
			}

			if (current.get("model") instanceof String obj && obj.endsWith(".obj")) {
				addObj(obj, textures, rotationX, rotationY, offset, outerX, outerY);
				return;
			}

			if (current.get("children") instanceof Map<?, ?> children) {
				// the road holds its ruts in dirt and in mud, and the game picks by the ground: no scene lies on mud
				for (Object child : children.entrySet().stream().filter(entry -> !entry.getKey().equals("mud"))
						.map(Map.Entry::getValue).toList())
					addModel((Map<String, Object>) child, name, textures, rotationX, rotationY, offset, outerX, outerY);

				return;
			}

			if (elements == null && current.get("elements") instanceof List<?> list)
				elements = (List<Object>) list;

			if (!(current.get("parent") instanceof String parent))
				break;

			if (parent.startsWith("builtin/")) {
				report.add("NOTE " + name + " has a builtin parent (" + parent + "): not a JSON-element model");
				break;
			}

			Map<String, Object> next = loadModel(parent);

			if (next == null)
				report.add("ERROR parent model not found: " + parent + " (of " + name + ")");

			current = next;
		}

		if (elements == null) {
			report.add("NOTE " + name + " has no elements");
			return;
		}

		int elementIndex = 0;

		for (Object elementObject : elements)
			addElement((Map<String, Object>) elementObject, elementIndex++, name, textures, rotationX, rotationY, offset, outerX, outerY);
	}

	@SuppressWarnings("unchecked")
	private void addElement(Map<String, Object> element, int elementIndex, String modelName, Map<String, String> textures,
			int rotationX, int rotationY, double[] offset, int outerX, int outerY) throws IOException {
		double[] from = vector(element.get("from"));
		double[] to = vector(element.get("to"));
		String label = modelName + " element " + elementIndex + (element.get("name") != null ? " '" + element.get("name") + "'" : "");
		boolean shade = !Boolean.FALSE.equals(element.get("shade"));

		checkElement(label, from, to, element);

		Map<String, Object> faces = (Map<String, Object>) element.getOrDefault("faces", Map.of());

		for (var faceEntry : faces.entrySet()) {
			String side = faceEntry.getKey();
			Map<String, Object> face = (Map<String, Object>) faceEntry.getValue();
			double[][] corners = faceCorners(side, from, to);

			if (corners == null) {
				report.add("ERROR " + label + ": unknown face '" + side + "'");
				continue;
			}

			double[] uv = face.get("uv") instanceof List<?> ? vector(face.get("uv")) : defaultUv(side, from, to);
			int faceRotation = face.get("rotation") instanceof Number number ? number.intValue() : 0;
			double[] normal = faceNormal(side);
			Quad quad = new Quad();

			checkFace(label, side, from, to, uv, faceRotation);

			// uv corners in the order top-left, top-right, bottom-right, bottom-left
			double[][] uvCorners = {{uv[0], uv[1]}, {uv[2], uv[1]}, {uv[2], uv[3]}, {uv[0], uv[3]}};
			int steps = Math.floorMod(faceRotation / 90, 4);

			for (int corner = 0; corner < 4; corner++) {
				double[] position = transform(corners[corner], element, rotationX, rotationY, outerX, outerY);

				quad.positions[corner] = new double[] {position[0] + offset[0], position[1] + offset[1], position[2] + offset[2]};
				quad.uvs[corner] = uvCorners[(corner + 4 - steps) % 4];
			}

			quad.normal = transformNormal(normal, element, rotationX, rotationY, outerX, outerY);
			quad.shade = shade;
			quad.tinted = face.containsKey("tintindex");
			quad.texture = resolveTexture(String.valueOf(face.get("texture")), textures, label + " " + side);
			quads.add(quad);
		}
	}

	private void checkElement(String label, double[] from, double[] to, Map<String, Object> element) {
		for (int axis = 0; axis < 3; axis++) {
			if (from[axis] < -16 || to[axis] > 32 || from[axis] > 32 || to[axis] < -16)
				report.add("ERROR " + label + ": outside the allowed -16..32 range: from " + format(from) + " to " + format(to));

			if (from[axis] > to[axis])
				report.add("WARN " + label + ": 'from' is larger than 'to' on axis " + "xyz".charAt(axis));
		}

		boolean overhangs = false;

		for (int axis = 0; axis < 3; axis++)
			overhangs |= Math.min(from[axis], to[axis]) < 0 || Math.max(from[axis], to[axis]) > 16;

		if (overhangs)
			report.add("INFO " + label + ": reaches outside its own block (0..16): from " + format(from) + " to " + format(to));

		if (!(element.get("rotation") instanceof Map<?, ?> rotation))
			return;

		double angle = ((Number) rotation.get("angle")).doubleValue();

		if (!Set.of(-45.0, -22.5, 0.0, 22.5, 45.0).contains(angle))
			report.add("ERROR " + label + ": rotation angle " + angle + " is not one of -45, -22.5, 0, 22.5, 45");
	}

	private void checkFace(String label, String side, double[] from, double[] to, double[] uv, int faceRotation) {
		for (double value : uv) {
			if (value < 0 || value > 16) {
				report.add("WARN " + label + " " + side + ": uv " + format(uv) + " outside 0..16");
				break;
			}
		}

		if (faceRotation % 90 != 0)
			report.add("ERROR " + label + " " + side + ": face rotation " + faceRotation + " is not a multiple of 90");

		int flatAxis = switch (side) {
			case "north", "south" -> 2;
			case "east", "west" -> 0;
			default -> 1;
		};

		for (int axis = 0; axis < 3; axis++) {
			if (axis != flatAxis && from[axis] == to[axis])
				report.add("WARN " + label + " " + side + ": face has no area (element is flat along " + "xyz".charAt(axis) + ")");
		}
	}

	private static double[][] faceCorners(String side, double[] from, double[] to) {
		double x1 = from[0], y1 = from[1], z1 = from[2], x2 = to[0], y2 = to[1], z2 = to[2];

		return switch (side) {
			case "north" -> new double[][] {{x2, y2, z1}, {x1, y2, z1}, {x1, y1, z1}, {x2, y1, z1}};
			case "south" -> new double[][] {{x1, y2, z2}, {x2, y2, z2}, {x2, y1, z2}, {x1, y1, z2}};
			case "west" -> new double[][] {{x1, y2, z1}, {x1, y2, z2}, {x1, y1, z2}, {x1, y1, z1}};
			case "east" -> new double[][] {{x2, y2, z2}, {x2, y2, z1}, {x2, y1, z1}, {x2, y1, z2}};
			case "up" -> new double[][] {{x1, y2, z1}, {x2, y2, z1}, {x2, y2, z2}, {x1, y2, z2}};
			case "down" -> new double[][] {{x1, y1, z2}, {x2, y1, z2}, {x2, y1, z1}, {x1, y1, z1}};
			default -> null;
		};
	}

	private static double[] defaultUv(String side, double[] from, double[] to) {
		return switch (side) {
			case "down" -> new double[] {from[0], 16 - to[2], to[0], 16 - from[2]};
			case "up" -> new double[] {from[0], from[2], to[0], to[2]};
			case "north" -> new double[] {16 - to[0], 16 - to[1], 16 - from[0], 16 - from[1]};
			case "south" -> new double[] {from[0], 16 - to[1], to[0], 16 - from[1]};
			case "west" -> new double[] {from[2], 16 - to[1], to[2], 16 - from[1]};
			default -> new double[] {16 - to[2], 16 - to[1], 16 - from[2], 16 - from[1]};
		};
	}

	private static double[] faceNormal(String side) {
		return switch (side) {
			case "north" -> new double[] {0, 0, -1};
			case "south" -> new double[] {0, 0, 1};
			case "west" -> new double[] {-1, 0, 0};
			case "east" -> new double[] {1, 0, 0};
			case "up" -> new double[] {0, 1, 0};
			default -> new double[] {0, -1, 0};
		};
	}

	// ---------------------------------------------------------------- transforms

	@SuppressWarnings("unchecked")
	private static double[] transform(double[] point, Map<String, Object> element, int rotationX, int rotationY, int outerX, int outerY) {
		double[] result = point.clone();

		if (element.get("rotation") instanceof Map<?, ?> rotationMap) {
			Map<String, Object> rotation = (Map<String, Object>) rotationMap;
			double[] origin = vector(rotation.get("origin"));
			double angle = ((Number) rotation.get("angle")).doubleValue();
			String axis = String.valueOf(rotation.get("axis"));
			double[] relative = {result[0] - origin[0], result[1] - origin[1], result[2] - origin[2]};

			relative = rotateAxis(relative, axis, angle);

			if (Boolean.TRUE.equals(rotation.get("rescale")) && angle != 0) {
				double scale = 1 / Math.cos(Math.toRadians(Math.abs(angle)));

				for (int index = 0; index < 3; index++) {
					if (index != "xyz".indexOf(axis))
						relative[index] *= scale;
				}
			}

			result = new double[] {relative[0] + origin[0], relative[1] + origin[1], relative[2] + origin[2]};
		}

		result = rotateBlock(result, rotationX, rotationY, true);

		return rotateBlock(result, outerX, outerY, true);
	}

	@SuppressWarnings("unchecked")
	private static double[] transformNormal(double[] normal, Map<String, Object> element, int rotationX, int rotationY, int outerX, int outerY) {
		double[] result = normal.clone();

		if (element.get("rotation") instanceof Map<?, ?> rotationMap) {
			Map<String, Object> rotation = (Map<String, Object>) rotationMap;

			result = rotateAxis(result, String.valueOf(rotation.get("axis")), ((Number) rotation.get("angle")).doubleValue());
		}

		result = rotateBlock(result, rotationX, rotationY, false);

		return rotateBlock(result, outerX, outerY, false);
	}

	/** Right-handed rotation around a coordinate axis, as Minecraft's element rotation does it. */
	private static double[] rotateAxis(double[] vector, String axis, double degrees) {
		double radians = Math.toRadians(degrees);
		double cos = Math.cos(radians);
		double sin = Math.sin(radians);
		double x = vector[0], y = vector[1], z = vector[2];

		return switch (axis) {
			case "x" -> new double[] {x, y * cos - z * sin, y * sin + z * cos};
			case "y" -> new double[] {x * cos + z * sin, y, -x * sin + z * cos};
			default -> new double[] {x * cos - y * sin, x * sin + y * cos, z};
		};
	}

	/**
	 * Blockstate rotation around the block centre: first x (90 turns the top to the north),
	 * then y (90 turns the north side to the east).
	 */
	private static double[] rotateBlock(double[] vector, int rotationX, int rotationY, boolean isPoint) {
		double centre = isPoint ? 8 : 0;
		double x = vector[0] - centre, y = vector[1] - centre, z = vector[2] - centre;

		for (int turn = 0; turn < Math.floorMod(rotationX / 90, 4); turn++) {
			double newY = z;
			double newZ = -y;

			y = newY;
			z = newZ;
		}

		for (int turn = 0; turn < Math.floorMod(rotationY / 90, 4); turn++) {
			double newX = -z;
			double newZ = x;

			x = newX;
			z = newZ;
		}

		return new double[] {x + centre, y + centre, z + centre};
	}

	// ---------------------------------------------------------------- resources

	@SuppressWarnings("unchecked")
	private Map<String, Object> loadModel(String reference) throws IOException {
		String text = readAsset(reference, "models", ".json");

		return text == null ? null : (Map<String, Object>) Json.parse(text);
	}

	private BufferedImage resolveTexture(String reference, Map<String, String> textures, String where) throws IOException {
		String current = reference;

		for (int depth = 0; current.startsWith("#") && depth < 16; depth++) {
			String next = textures.get(current.substring(1));

			if (next == null) {
				report.add("ERROR " + where + ": texture variable " + current + " is not defined");
				return missingTexture();
			}

			current = next;
		}

		if (textureCache.containsKey(current))
			return textureCache.get(current);

		BufferedImage image = readTexture(current);

		if (image == null) {
			report.add("ERROR texture not found: " + current + " (used by " + where + ")");
			image = missingTexture();
		}

		if (image.getHeight() > image.getWidth() && image.getHeight() % image.getWidth() == 0) {
			report.add("NOTE " + current + " is animated: showing its first frame");
			image = image.getSubimage(0, 0, image.getWidth(), image.getWidth());
		}

		textureCache.put(current, image);

		return image;
	}

	private BufferedImage readTexture(String reference) throws IOException {
		String[] split = splitReference(reference);
		String relative = "assets/" + split[0] + "/textures/" + split[1] + ".png";

		for (Path root : resourceRoots) {
			Path file = root.resolve(relative);

			if (Files.isRegularFile(file))
				return normalize(ImageIO.read(file.toFile()));
		}

		for (ZipFile jar : jarsFor(split[0])) {
			ZipEntry entry = jar.getEntry(relative);

			if (entry == null)
				continue;

			try (InputStream in = jar.getInputStream(entry)) {
				return normalize(ImageIO.read(in));
			}
		}

		return null;
	}

	private String readAsset(String reference, String kind, String extension) throws IOException {
		String[] split = splitReference(reference);
		String relative = "assets/" + split[0] + (kind.isEmpty() ? "" : "/" + kind) + "/" + split[1] + extension;

		for (Path root : resourceRoots) {
			Path file = root.resolve(relative);

			if (Files.isRegularFile(file))
				return Files.readString(file, StandardCharsets.UTF_8);
		}

		for (ZipFile jar : jarsFor(split[0])) {
			ZipEntry entry = jar.getEntry(relative);

			if (entry == null)
				continue;

			try (InputStream in = jar.getInputStream(entry)) {
				return new String(in.readAllBytes(), StandardCharsets.UTF_8);
			}
		}

		return null;
	}

	private static String[] splitReference(String reference) {
		int colon = reference.indexOf(':');

		return colon < 0 ? new String[] {"minecraft", reference} : new String[] {reference.substring(0, colon), reference.substring(colon + 1)};
	}

	/** The vanilla client jar for 'minecraft', declared --jar files, and a guessed '<namespace>-*.jar' from the Gradle cache. */
	private List<ZipFile> jarsFor(String namespace) throws IOException {
		List<ZipFile> result = new ArrayList<>();

		if (namespace.equals("minecraft")) {
			File vanilla = locateVanilla();

			if (vanilla != null)
				result.add(openJar(vanilla));
		}

		for (String spec : jarSpecs) {
			File jar = locateJar(spec);

			if (jar != null)
				result.add(openJar(jar));
		}

		if (!namespace.equals("minecraft")) {
			File guessed = locateJar(namespace + "-*.jar");

			if (guessed != null)
				result.add(openJar(guessed));
		}

		return result;
	}

	private ZipFile openJar(File file) throws IOException {
		ZipFile jar = openJars.get(file.getPath());

		if (jar == null) {
			jar = new ZipFile(file);
			openJars.put(file.getPath(), jar);
		}

		return jar;
	}

	private static File locateVanilla() {
		String environment = System.getenv("MC_CLIENT_JAR");

		if (environment != null)
			return new File(environment);

		File folder = new File(System.getProperty("user.home"), ".gradle/caches/neoformruntime/artifacts");
		File[] jars = folder.listFiles((directory, name) -> name.matches("minecraft_.*_client\\.jar"));

		if (jars == null || jars.length == 0)
			return null;

		Arrays.sort(jars, Comparator.comparing(File::getName));

		return jars[jars.length - 1];
	}

	private static final Map<String, File> LOCATED = new HashMap<>();

	/** A path is used as-is; a file-name glob is searched in the Gradle cache (newest name wins, sources jars skipped). */
	private static File locateJar(String spec) throws IOException {
		File direct = new File(spec);

		if (direct.isFile())
			return direct;

		if (LOCATED.containsKey(spec))
			return LOCATED.get(spec);

		var matcher = FileSystems.getDefault().getPathMatcher("glob:" + spec);
		Path cache = Path.of(System.getProperty("user.home"), ".gradle", "caches", "modules-2", "files-2.1");
		File found = null;

		if (Files.isDirectory(cache)) {
			try (var walk = Files.walk(cache)) {
				found = walk.filter(path -> matcher.matches(path.getFileName()) && !path.getFileName().toString().contains("-sources"))
					.max(Comparator.comparing(path -> path.getFileName().toString()))
					.map(Path::toFile)
					.orElse(null);
			}
		}

		LOCATED.put(spec, found);

		return found;
	}

	private static BufferedImage missingTexture() {
		BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);

		image.setRGB(0, 0, 0xfff800f8);
		image.setRGB(1, 1, 0xfff800f8);
		image.setRGB(1, 0, 0xff000000);
		image.setRGB(0, 1, 0xff000000);

		return image;
	}

	/** Grayscale PNGs come back from ImageIO in a linear colour space; rebuild them from the raw samples. */
	private static BufferedImage normalize(BufferedImage image) {
		if (image == null || image.getColorModel().getColorSpace().getType() != ColorSpace.TYPE_GRAY)
			return image;

		WritableRaster raster = image.getRaster();
		ColorModel colorModel = image.getColorModel();
		int grayMax = (1 << colorModel.getComponentSize(0)) - 1;
		boolean hasAlpha = raster.getNumBands() > 1;
		int alphaMax = hasAlpha ? (1 << colorModel.getComponentSize(1)) - 1 : 1;
		BufferedImage out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);

		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				int value = raster.getSample(x, y, 0) * 255 / grayMax;
				int alpha = hasAlpha ? raster.getSample(x, y, 1) * 255 / alphaMax : 255;

				out.setRGB(x, y, (alpha << 24) | (value << 16) | (value << 8) | value);
			}
		}

		return out;
	}

	// ---------------------------------------------------------------- rendering

	private BufferedImage renderSheet(List<String> views, int size, boolean edges, boolean blockOutline) {
		int columns = Math.min(4, views.size());
		int rows = (views.size() + columns - 1) / columns;
		int labelHeight = 18;
		BufferedImage sheet = new BufferedImage(columns * size, rows * (size + labelHeight), BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = sheet.createGraphics();
		double scale = Double.MAX_VALUE;

		// One scale for every panel, so sizes can be compared between views.
		for (String view : views)
			scale = Math.min(scale, fitScale(new Camera(VIEW_DIRECTIONS.get(view)), size));

		graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

		for (int index = 0; index < views.size(); index++) {
			String view = views.get(index);
			int left = (index % columns) * size;
			int top = (index / columns) * (size + labelHeight);
			BufferedImage panel = renderPanel(new Camera(VIEW_DIRECTIONS.get(view)), size, scale, edges, blockOutline);

			graphics.drawImage(panel, left, top, null);
			graphics.setColor(new Color(0x30, 0x30, 0x30));
			graphics.fillRect(left, top + size, size, labelHeight);
			graphics.setColor(Color.WHITE);
			graphics.drawString(view + ": " + VIEW_LABELS.get(view), left + 4, top + size + 13);
			graphics.setColor(new Color(0x60, 0x60, 0x60));
			graphics.drawRect(left, top, size - 1, size + labelHeight - 1);
		}

		graphics.dispose();

		return sheet;
	}

	private double fitScale(Camera camera, int size) {
		double[] bounds = projectedBounds(camera);
		double width = Math.max(bounds[2] - bounds[0], 1);
		double height = Math.max(bounds[3] - bounds[1], 1);

		return (size - 24) / Math.max(width, height);
	}

	/** minX, minY, maxX, maxY on screen (in model pixels) of every quad and every block outline. */
	private double[] projectedBounds(Camera camera) {
		double[] bounds = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
		List<double[]> points = new ArrayList<>();

		for (Quad quad : quads)
			points.addAll(Arrays.asList(quad.positions));

		for (double[] block : blockOffsets) {
			for (int corner = 0; corner < 8; corner++)
				points.add(new double[] {block[0] + (corner & 1) * 16, block[1] + ((corner >> 1) & 1) * 16, block[2] + ((corner >> 2) & 1) * 16});
		}

		for (double[] point : points) {
			double screenX = camera.screenX(point);
			double screenY = camera.screenY(point);

			bounds[0] = Math.min(bounds[0], screenX);
			bounds[1] = Math.min(bounds[1], screenY);
			bounds[2] = Math.max(bounds[2], screenX);
			bounds[3] = Math.max(bounds[3], screenY);
		}

		return bounds;
	}

	private BufferedImage renderPanel(Camera camera, int size, double scale, boolean edges, boolean blockOutline) {
		BufferedImage panel = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		double[] depth = new double[size * size];
		double[] bounds = projectedBounds(camera);
		double centreX = (bounds[0] + bounds[2]) / 2;
		double centreY = (bounds[1] + bounds[3]) / 2;
		Projector projector = point -> new double[] {
			size / 2.0 + (camera.screenX(point) - centreX) * scale,
			size / 2.0 - (camera.screenY(point) - centreY) * scale,
			camera.depth(point)
		};

		Arrays.fill(depth, -Double.MAX_VALUE);

		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++)
				panel.setRGB(x, y, 0);
		}

		List<double[][]> visibleEdges = new ArrayList<>();

		for (int index = 0; index < quads.size() * 2; index++) {
			Quad quad = quads.get(index % quads.size());

			drawsGlass = index >= quads.size();

			if (dot(quad.normal, camera.toCamera) <= 1e-6)
				continue;

			double[][] screen = new double[4][];

			for (int corner = 0; corner < 4; corner++)
				screen[corner] = projector.project(quad.positions[corner]);

			drawTriangle(panel, depth, quad, screen, 0, 1, 2);
			drawTriangle(panel, depth, quad, screen, 0, 2, 3);

			for (int corner = 0; corner < 4; corner++)
				visibleEdges.add(new double[][] {screen[corner], screen[(corner + 1) % 4]});
		}

		if (edges) {
			for (double[][] edge : visibleEdges)
				drawDepthLine(panel, depth, edge[0], edge[1], 0x70000000);
		}

		if (blockOutline)
			drawBlockOutlines(panel, projector);

		return panel;
	}

	private boolean drawsGlass;

	private void drawTriangle(BufferedImage panel, double[] depth, Quad quad, double[][] screen, int first, int second, int third) {
		double[] a = screen[first], b = screen[second], c = screen[third];
		double area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);

		if (Math.abs(area) < 1e-9)
			return;

		int size = panel.getWidth();
		int minX = Math.max(0, (int) Math.floor(Math.min(a[0], Math.min(b[0], c[0]))));
		int maxX = Math.min(size - 1, (int) Math.ceil(Math.max(a[0], Math.max(b[0], c[0]))));
		int minY = Math.max(0, (int) Math.floor(Math.min(a[1], Math.min(b[1], c[1]))));
		int maxY = Math.min(size - 1, (int) Math.ceil(Math.max(a[1], Math.max(b[1], c[1]))));
		double brightness = quad.shade ? shadeFor(quad.normal) : 1;
		BufferedImage texture = quad.texture;

		for (int y = minY; y <= maxY; y++) {
			for (int x = minX; x <= maxX; x++) {
				double pixelX = x + 0.5, pixelY = y + 0.5;
				double weightA = ((b[0] - pixelX) * (c[1] - pixelY) - (b[1] - pixelY) * (c[0] - pixelX)) / area;
				double weightB = ((c[0] - pixelX) * (a[1] - pixelY) - (c[1] - pixelY) * (a[0] - pixelX)) / area;
				double weightC = 1 - weightA - weightB;

				if (weightA < -1e-9 || weightB < -1e-9 || weightC < -1e-9)
					continue;

				double pixelDepth = weightA * a[2] + weightB * b[2] + weightC * c[2];

				if (pixelDepth < depth[y * size + x] - 1e-9)
					continue;

				double u = weightA * quad.uvs[first][0] + weightB * quad.uvs[second][0] + weightC * quad.uvs[third][0];
				double v = weightA * quad.uvs[first][1] + weightB * quad.uvs[second][1] + weightC * quad.uvs[third][1];
				int textureX = clamp((int) Math.floor(u / 16 * texture.getWidth()), texture.getWidth() - 1);
				int textureY = clamp((int) Math.floor(v / 16 * texture.getHeight()), texture.getHeight() - 1);
				int color = texture.getRGB(textureX, textureY);
				int alpha = color >>> 24;

				if (alpha < 8 || alpha < 250 != drawsGlass)
					continue;

				if (quad.tinted && tint != null)
					color = multiply(color, tint);

				color = scaleColor(color, brightness);

				if (alpha < 250 && panel.getRGB(x, y) >>> 24 == 0) {
					// glass with nothing behind it stays see-through
					panel.setRGB(x, y, alpha << 24 | color & 0xffffff);
					continue;
				}

				if (alpha < 250)
					color = mix(panel.getRGB(x, y), color, alpha / 255.0);

				panel.setRGB(x, y, 0xff000000 | color);
				depth[y * size + x] = pixelDepth;
			}
		}
	}

	private static void drawDepthLine(BufferedImage panel, double[] depth, double[] start, double[] end, int argb) {
		int size = panel.getWidth();
		double length = Math.max(Math.abs(end[0] - start[0]), Math.abs(end[1] - start[1]));
		int steps = Math.max(1, (int) Math.ceil(length));

		for (int step = 0; step <= steps; step++) {
			double t = step / (double) steps;
			int x = (int) Math.floor(start[0] + (end[0] - start[0]) * t);
			int y = (int) Math.floor(start[1] + (end[1] - start[1]) * t);
			double pointDepth = start[2] + (end[2] - start[2]) * t;

			if (x < 0 || y < 0 || x >= size || y >= size)
				continue;

			if (pointDepth < depth[y * size + x] - DEPTH_EPSILON)
				continue;

			panel.setRGB(x, y, 0xff000000 | mix(panel.getRGB(x, y), argb & 0xffffff, (argb >>> 24) / 255.0));
		}
	}

	private void drawBlockOutlines(BufferedImage panel, Projector projector) {
		Graphics2D graphics = panel.createGraphics();
		int[][] edgeCorners = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setColor(new Color(0, 150, 255, 150));
		graphics.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] {4f, 3f}, 0f));

		for (double[] block : blockOffsets) {
			double[][] corners = new double[8][];

			for (int corner = 0; corner < 8; corner++)
				corners[corner] = projector.project(new double[] {block[0] + (corner & 1) * 16, block[1] + ((corner >> 1) & 1) * 16, block[2] + ((corner >> 2) & 1) * 16});

			for (int[] edge : edgeCorners) {
				double[] start = corners[edge[0]], end = corners[edge[1]];

				graphics.drawLine((int) Math.round(start[0]), (int) Math.round(start[1]), (int) Math.round(end[0]), (int) Math.round(end[1]));
			}
		}

		graphics.dispose();
	}

	/** Minecraft's directional shading: up 1.0, north/south 0.8, east/west 0.6, down 0.5. */
	private static double shadeFor(double[] normal) {
		double x = normal[0], y = normal[1], z = normal[2];

		return Math.min(x * x * 0.6 + y * y * ((3 + y) / 4) + z * z * 0.8, 1);
	}

	private void printBounds() {
		if (quads.isEmpty())
			return;

		double[] min = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
		double[] max = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};

		for (Quad quad : quads) {
			for (double[] position : quad.positions) {
				for (int axis = 0; axis < 3; axis++) {
					min[axis] = Math.min(min[axis], position[axis]);
					max[axis] = Math.max(max[axis], position[axis]);
				}
			}
		}

		System.out.println("bounds " + format(min) + " .. " + format(max) + " (" + quads.size() + " faces)");
	}

	// ---------------------------------------------------------------- small types and helpers

	private interface Projector {
		double[] project(double[] point);
	}

	private static final class Quad {
		final double[][] positions = new double[4][];

		final double[][] uvs = new double[4][];

		double[] normal;

		boolean shade;

		boolean tinted;

		BufferedImage texture;
	}

	private static final class Camera {
		final double[] toCamera;

		final double[] right;

		final double[] up;

		Camera(double[] toCamera) {
			this.toCamera = toCamera;

			double[] forward = {-toCamera[0], -toCamera[1], -toCamera[2]};
			double[] upHint = Math.abs(toCamera[1]) > 0.99 ? new double[] {0, 0, toCamera[1] > 0 ? -1 : 1} : new double[] {0, 1, 0};

			right = normalize(cross(forward, upHint));
			up = cross(right, forward);
		}

		double screenX(double[] point) {
			return dot(point, right);
		}

		double screenY(double[] point) {
			return dot(point, up);
		}

		double depth(double[] point) {
			return dot(point, toCamera);
		}
	}

	private static double dot(double[] a, double[] b) {
		return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
	}

	private static double[] cross(double[] a, double[] b) {
		return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
	}

	private static double[] normalize(double[] vector) {
		double length = Math.sqrt(dot(vector, vector));

		return new double[] {vector[0] / length, vector[1] / length, vector[2] / length};
	}

	@SuppressWarnings("unchecked")
	private static double[] vector(Object list) {
		List<Object> values = (List<Object>) list;
		double[] result = new double[values.size()];

		for (int index = 0; index < result.length; index++)
			result[index] = ((Number) values.get(index)).doubleValue();

		return result;
	}

	private static int clamp(int value, int max) {
		return Math.max(0, Math.min(max, value));
	}

	private static int multiply(int argb, int rgb) {
		int red = ((argb >> 16) & 0xff) * ((rgb >> 16) & 0xff) / 255;
		int green = ((argb >> 8) & 0xff) * ((rgb >> 8) & 0xff) / 255;
		int blue = (argb & 0xff) * (rgb & 0xff) / 255;

		return (argb & 0xff000000) | (red << 16) | (green << 8) | blue;
	}

	private static int scaleColor(int argb, double factor) {
		int red = (int) Math.round(((argb >> 16) & 0xff) * factor);
		int green = (int) Math.round(((argb >> 8) & 0xff) * factor);
		int blue = (int) Math.round((argb & 0xff) * factor);

		return (argb & 0xff000000) | (Math.min(255, red) << 16) | (Math.min(255, green) << 8) | Math.min(255, blue);
	}

	private static int mix(int under, int over, double amount) {
		int red = (int) Math.round(((under >> 16) & 0xff) * (1 - amount) + ((over >> 16) & 0xff) * amount);
		int green = (int) Math.round(((under >> 8) & 0xff) * (1 - amount) + ((over >> 8) & 0xff) * amount);
		int blue = (int) Math.round((under & 0xff) * (1 - amount) + (over & 0xff) * amount);

		return (red << 16) | (green << 8) | blue;
	}

	private static String format(double[] values) {
		StringBuilder builder = new StringBuilder("[");

		for (int index = 0; index < values.length; index++) {
			double value = Math.round(values[index] * 100) / 100.0;

			builder.append(index > 0 ? "," : "").append(value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value));
		}

		return builder.append("]").toString();
	}

	private static IllegalArgumentException fail(String message) {
		return new IllegalArgumentException(message);
	}

	/** Minimal JSON reader: objects become LinkedHashMap, arrays ArrayList, numbers Double. */
	private static final class Json {
		private final String text;

		private int position;

		private Json(String text) {
			this.text = text;
		}

		static Object parse(String text) {
			Json json = new Json(text);
			Object value = json.readValue();

			json.skipWhitespace();

			return value;
		}

		private Object readValue() {
			skipWhitespace();

			char character = text.charAt(position);

			return switch (character) {
				case '{' -> readObject();
				case '[' -> readArray();
				case '"' -> readString();
				case 't' -> readWord("true", Boolean.TRUE);
				case 'f' -> readWord("false", Boolean.FALSE);
				case 'n' -> readWord("null", null);
				default -> readNumber();
			};
		}

		private Map<String, Object> readObject() {
			Map<String, Object> result = new LinkedHashMap<>();

			position++;
			skipWhitespace();

			if (text.charAt(position) == '}') {
				position++;
				return result;
			}

			while (true) {
				skipWhitespace();

				String key = readString();

				skipWhitespace();
				expect(':');
				result.put(key, readValue());
				skipWhitespace();

				if (text.charAt(position) == ',') {
					position++;
					continue;
				}

				expect('}');

				return result;
			}
		}

		private List<Object> readArray() {
			List<Object> result = new ArrayList<>();

			position++;
			skipWhitespace();

			if (text.charAt(position) == ']') {
				position++;
				return result;
			}

			while (true) {
				result.add(readValue());
				skipWhitespace();

				if (text.charAt(position) == ',') {
					position++;
					continue;
				}

				expect(']');

				return result;
			}
		}

		private String readString() {
			expect('"');

			StringBuilder builder = new StringBuilder();

			while (text.charAt(position) != '"') {
				char character = text.charAt(position++);

				if (character != '\\') {
					builder.append(character);
					continue;
				}

				char escaped = text.charAt(position++);

				switch (escaped) {
					case 'n' -> builder.append('\n');
					case 't' -> builder.append('\t');
					case 'r' -> builder.append('\r');
					case 'b' -> builder.append('\b');
					case 'f' -> builder.append('\f');
					case 'u' -> {
						builder.append((char) Integer.parseInt(text.substring(position, position + 4), 16));
						position += 4;
					}
					default -> builder.append(escaped);
				}
			}

			position++;

			return builder.toString();
		}

		private Object readWord(String word, Object value) {
			if (!text.startsWith(word, position))
				throw fail("bad JSON at " + position);

			position += word.length();

			return value;
		}

		private Double readNumber() {
			int start = position;

			while (position < text.length() && "+-0123456789.eE".indexOf(text.charAt(position)) >= 0)
				position++;

			if (start == position)
				throw fail("bad JSON at " + position + ": '" + text.charAt(position) + "'");

			return Double.parseDouble(text.substring(start, position));
		}

		private void expect(char character) {
			if (text.charAt(position) != character)
				throw fail("bad JSON at " + position + ": expected '" + character + "' but found '" + text.charAt(position) + "'");

			position++;
		}

		private void skipWhitespace() {
			while (position < text.length()) {
				char character = text.charAt(position);

				if (Character.isWhitespace(character)) {
					position++;
					continue;
				}

				if (text.startsWith("//", position)) {
					while (position < text.length() && text.charAt(position) != '\n')
						position++;

					continue;
				}

				return;
			}
		}
	}
}
