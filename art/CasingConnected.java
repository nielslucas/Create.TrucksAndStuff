import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Writes the 128 x 128 sheet Create's OMNIDIRECTIONAL connected textures read (8 x 8 tiles, the same kind of sheet as the
 * Train Casing) for a framed steel texture. Run from the repository root after rendering the texture's art/*.pxl:
 *
 *   java art/CasingConnected.java steel_block
 *   java art/CasingConnected.java industrial_steel_block
 *   java art/CasingConnected.java truck_casing steel_panel_inside
 *   java art/CasingConnected.java industrial_truck_casing industrial_steel_panel_inside
 *
 * The first name is the texture to read; the sheet gets the same name with _connected. Every tile is built from the
 * texture itself: the 4 px steel frame (rim, lip and the plate's shaded edge) stays on the sides without a neighbour and
 * the plate runs on over the others. Where two neighbours are there but the block between them is not, the frame turns
 * the corner. Contexts that share a tile must draw the same pixels, and the tile without neighbours must equal the
 * texture, else this stops.
 *
 * Without a second name the plate is the Steel Block's: a sheen, specks, and rivets along the frame. The second name is a
 * seamless texture to use as a smooth plate, without rivets.
 */
public final class CasingConnected {
    private static final Path FOLDER = Path.of("src/main/resources/assets/create_trucksandstuff/textures/block");
    private static final int TILE = 16;
    private static final int SHEET_TILES = 8;
    // the frame on each side: 2 px rim, 1 px lip, 1 px shaded plate edge
    private static final int FRAME = 4;
    // the plate's middle 8 x 8 (x and y 4 to 11) is copied from the texture; the frame repeats it every 8 px
    private static final int PLATE_START = 4;
    private static final int PLATE_END = 11;
    private static final int PLATE_SIZE = PLATE_END - PLATE_START + 1;

    private final BufferedImage single;
    // null for a riveted plate
    private final BufferedImage smoothPlate;
    private final int sheen;
    private final int plate;
    private final int[] plateSpecks;
    private final int rivet;
    private final int rivetShadow;
    private final int bottomEdge;

    private CasingConnected(BufferedImage single, BufferedImage smoothPlate) {
        this.single = single;
        this.smoothPlate = smoothPlate;
        sheen = single.getRGB(9, 6);
        plate = single.getRGB(5, 4);
        plateSpecks = new int[] {single.getRGB(7, 4), single.getRGB(6, 6)};
        rivet = single.getRGB(4, 4);
        rivetShadow = single.getRGB(4, 5);
        bottomEdge = single.getRGB(5, 12);
    }

    public static void main(String[] arguments) throws IOException {
        String name = arguments[0];
        BufferedImage smoothPlate = arguments.length > 1 ? read(arguments[1]) : null;
        BufferedImage sheet = new CasingConnected(read(name), smoothPlate).buildSheet();

        ImageIO.write(sheet, "png", FOLDER.resolve(name + "_connected.png").toFile());
    }

    private static BufferedImage read(String name) throws IOException {
        return ImageIO.read(FOLDER.resolve(name + ".png").toFile());
    }

    private BufferedImage buildSheet() {
        BufferedImage sheet = new BufferedImage(TILE * SHEET_TILES, TILE * SHEET_TILES, BufferedImage.TYPE_INT_ARGB);
        Map<Integer, int[]> tiles = new HashMap<>();

        for (int mask = 0; mask < 256; mask++) {
            Context context = new Context(mask);
            int index = textureIndex(context);
            int[] tile = drawTile(context);
            int[] earlier = tiles.putIfAbsent(index, tile);

            if (earlier != null && !Arrays.equals(earlier, tile)) {
                throw new IllegalStateException("two contexts draw tile " + index + " differently: " + context);
            }
        }

        int[] lone = tiles.get(0);

        for (int index = 0; index < TILE * TILE; index++) {
            if (lone[index] != single.getRGB(index % TILE, index / TILE)) {
                throw new IllegalStateException("the tile without neighbours differs from the texture at pixel "
                    + index % TILE + ", " + index / TILE);
            }
        }

        // tiles no context uses get the single block, so a stray lookup still looks like a casing
        for (int index = 0; index < SHEET_TILES * SHEET_TILES; index++) {
            int[] tile = tiles.getOrDefault(index, lone);

            sheet.setRGB(index % SHEET_TILES * TILE, index / SHEET_TILES * TILE, TILE, TILE, tile, 0, TILE);
        }

        return sheet;
    }

    private int[] drawTile(Context context) {
        int[] tile = new int[TILE * TILE];

        for (int y = 0; y < TILE; y++) {
            for (int x = 0; x < TILE; x++) {
                tile[y * TILE + x] = frameOrPlate(context, x, y);
            }
        }

        if (smoothPlate == null) {
            drawRivets(context, tile);
        }

        drawInnerCorners(context, tile);

        return tile;
    }

    private int frameOrPlate(Context context, int x, int y) {
        boolean inTop = y < FRAME && !context.up;
        boolean inBottom = y >= TILE - FRAME && !context.down;
        boolean inLeft = x < FRAME && !context.left;
        boolean inRight = x >= TILE - FRAME && !context.right;

        // an outer corner (or a frame side in its own place) is the single block's pixel as it is
        if ((inTop || inBottom) && (inLeft || inRight)) {
            return single.getRGB(x, y);
        }

        if (inTop || inBottom) {
            return horizontalFrame(x, y);
        }

        if (inLeft || inRight) {
            return verticalFrame(x, y);
        }

        return plate(x, y);
    }

    // the top or bottom frame at row y, its 8 px middle repeated along x
    private int horizontalFrame(int x, int y) {
        if (isSmoothPlateEdge(y)) {
            return plate(x, y);
        }

        int colour = single.getRGB(repeatPlate(x), y);

        // the bottom frame's plate edge holds the rivet shadows of the single block; the rivets bring their own
        return colour == rivetShadow && y == PLATE_END + 1 ? bottomEdge : colour;
    }

    // the left or right frame at column x, its 8 px middle repeated along y
    private int verticalFrame(int x, int y) {
        if (isSmoothPlateEdge(x)) {
            return plate(x, y);
        }

        return single.getRGB(x, repeatPlate(y));
    }

    // a smooth plate has no shaded edge along its bottom and right
    private boolean isSmoothPlateEdge(int coordinate) {
        return smoothPlate != null && coordinate == PLATE_END + 1;
    }

    private int plate(int x, int y) {
        if (smoothPlate != null) {
            return smoothPlate.getRGB(x, y);
        }

        boolean inMiddle = x >= PLATE_START && x <= PLATE_END && y >= PLATE_START && y <= PLATE_END;

        if (inMiddle && !isRivetPixel(x, y)) {
            return single.getRGB(x, y);
        }

        if (Math.floorMod(x + y + 1, TILE) < 3) {
            return sheen;
        }

        int speck = Math.floorMod(x * 7 + y * 13 + x * y, 11);

        return speck < plateSpecks.length ? plateSpecks[speck] : plate;
    }

    private static boolean isRivetPixel(int x, int y) {
        boolean rivetColumn = x == PLATE_START || x == PLATE_END;
        boolean rivetOrShadowRow = y == PLATE_START || y == PLATE_START + 1 || y == PLATE_END;

        return rivetColumn && rivetOrShadowRow;
    }

    private static int repeatPlate(int coordinate) {
        return PLATE_START + Math.floorMod(coordinate - PLATE_START, PLATE_SIZE);
    }

    // two rivets per side without a neighbour, each with a shadow pixel below
    private void drawRivets(Context context, int[] tile) {
        if (!context.up) {
            drawRivet(tile, PLATE_START, PLATE_START);
            drawRivet(tile, PLATE_END, PLATE_START);
        }

        if (!context.down) {
            drawRivet(tile, PLATE_START, PLATE_END);
            drawRivet(tile, PLATE_END, PLATE_END);
        }

        if (!context.left) {
            drawRivet(tile, PLATE_START, PLATE_START);
            drawRivet(tile, PLATE_START, PLATE_END);
        }

        if (!context.right) {
            drawRivet(tile, PLATE_END, PLATE_START);
            drawRivet(tile, PLATE_END, PLATE_END);
        }
    }

    private void drawRivet(int[] tile, int x, int y) {
        tile[y * TILE + x] = rivet;
        tile[(y + 1) * TILE + x] = rivetShadow;
    }

    /**
     * Where the neighbours on two sides are there but the block on the diagonal between them is not, the frames of
     * those two neighbours meet in this tile's corner: each corner pixel takes the frame's colour at its distance from
     * the missing diagonal block, from the horizontal frame on its horizontal leg and the vertical frame on the other.
     */
    private void drawInnerCorners(Context context, int[] tile) {
        if (context.up && context.left && !context.topLeft) {
            drawInnerCorner(tile, false, false);
        }

        if (context.up && context.right && !context.topRight) {
            drawInnerCorner(tile, true, false);
        }

        if (context.down && context.left && !context.bottomLeft) {
            drawInnerCorner(tile, false, true);
        }

        if (context.down && context.right && !context.bottomRight) {
            drawInnerCorner(tile, true, true);
        }
    }

    private void drawInnerCorner(int[] tile, boolean rightSide, boolean bottomSide) {
        for (int depthY = 0; depthY < FRAME; depthY++) {
            for (int depthX = 0; depthX < FRAME; depthX++) {
                int depth = Math.max(depthX, depthY);
                int x = rightSide ? TILE - 1 - depthX : depthX;
                int y = bottomSide ? TILE - 1 - depthY : depthY;
                int frameX = rightSide ? TILE - 1 - depth : depth;
                int frameY = bottomSide ? TILE - 1 - depth : depth;

                tile[y * TILE + x] = depthY == depth ? horizontalFrame(x, frameY) : verticalFrame(frameX, y);
            }
        }
    }

    // a copy of Create's AllCTTypes.OMNIDIRECTIONAL.getTextureIndex
    private static int textureIndex(Context context) {
        int tileX = 0;
        int tileY = 0;
        int borders = (context.up ? 0 : 1) + (context.down ? 0 : 1) + (context.left ? 0 : 1) + (context.right ? 0 : 1);

        tileX += context.up ? 1 : 0;
        tileX += context.down ? 2 : 0;
        tileY += context.left ? 1 : 0;
        tileY += context.right ? 2 : 0;

        if (borders == 0) {
            tileX += context.topRight ? 1 : 0;
            tileX += context.topLeft ? 2 : 0;
            tileY += context.bottomRight ? 2 : 0;
            tileY += context.bottomLeft ? 1 : 0;
        }

        if (borders == 1) {
            if (!context.right && (context.topLeft || context.bottomLeft)) {
                tileY = 4;
                tileX = -1 + (context.bottomLeft ? 1 : 0) + (context.topLeft ? 2 : 0);
            }

            if (!context.left && (context.topRight || context.bottomRight)) {
                tileY = 5;
                tileX = -1 + (context.bottomRight ? 1 : 0) + (context.topRight ? 2 : 0);
            }

            if (!context.down && (context.topLeft || context.topRight)) {
                tileY = 6;
                tileX = -1 + (context.topLeft ? 1 : 0) + (context.topRight ? 2 : 0);
            }

            if (!context.up && (context.bottomLeft || context.bottomRight)) {
                tileY = 7;
                tileX = -1 + (context.bottomLeft ? 1 : 0) + (context.bottomRight ? 2 : 0);
            }
        }

        boolean filledCorner = (context.up && context.left && context.topLeft)
            || (context.down && context.left && context.bottomLeft)
            || (context.up && context.right && context.topRight)
            || (context.down && context.right && context.bottomRight);

        if (borders == 2 && filledCorner) {
            tileX += 3;
        }

        return tileX + SHEET_TILES * tileY;
    }

    // which of the eight blocks around this face are the same casing; main tries all 256 combinations
    private record Context(boolean up, boolean down, boolean left, boolean right,
                           boolean topLeft, boolean topRight, boolean bottomLeft, boolean bottomRight) {
        Context(int mask) {
            this(bit(mask, 0), bit(mask, 1), bit(mask, 2), bit(mask, 3),
                bit(mask, 4), bit(mask, 5), bit(mask, 6), bit(mask, 7));
        }

        private static boolean bit(int mask, int index) {
            return (mask >> index & 1) == 1;
        }
    }
}
