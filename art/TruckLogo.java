import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.TexturePaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Draws the mod logo: the Industrial Truck Steering Wheel on a round blueprint with a brass ring. Run from the
 * repository root:
 *
 *   java art/TruckLogo.java
 *
 * Writes art/logo_400.png (CurseForge) and src/main/resources/logo.png (the mod list, logoFile in
 * neoforge.mods.toml). art/logo_block.png is a render of the block model, seen from (0.50, 0.42, -0.80); make a new
 * one when the model or its texture changes.
 */
public final class TruckLogo {
    private static final File BLOCK = new File("art/logo_block.png");
    private static final List<File> OUTPUTS = List.of(new File("art/logo_400.png"), new File("src/main/resources/logo.png"));
    private static final int LOGO_SIZE = 400;
    // everything is drawn this many times larger, then averaged down for smooth edges
    private static final int OVERSAMPLING = 4;
    private static final int CANVAS_SIZE = LOGO_SIZE * OVERSAMPLING;
    private static final int CENTRE = CANVAS_SIZE / 2;
    // the measurements below are in canvas pixels
    private static final double RADIUS = 788;
    private static final double RING_WIDTH = 64;
    // how far the block reaches towards the ring
    private static final double BLOCK_REACH = 0.95;
    private static final int GRID_SPACING = 110;
    private static final int SHADOW_OFFSET = 44;
    private static final int SHADOW_COLOR = 0x4a0a1c30;
    private static final int CENTRE_SEARCH_STEPS = 20000;

    private TruckLogo() {
    }

    public static void main(String[] arguments) throws IOException {
        BufferedImage logo = scaleDown(drawLogo(ImageIO.read(BLOCK)));

        for (File output : OUTPUTS) {
            ImageIO.write(logo, "png", output);
        }
    }

    private static BufferedImage drawLogo(BufferedImage block) {
        BufferedImage inside = drawBlueprint();
        BufferedImage canvas = new BufferedImage(CANVAS_SIZE, CANVAS_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        double insideRadius = RADIUS - 4;

        drawBlock(inside, block);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setPaint(new TexturePaint(inside, new Rectangle(0, 0, CANVAS_SIZE, CANVAS_SIZE)));
        graphics.fill(new Ellipse2D.Double(CENTRE - insideRadius, CENTRE - insideRadius, 2 * insideRadius, 2 * insideRadius));
        drawRing(graphics, RADIUS, 20, new Color(0x2a2f37));
        drawRing(graphics, RADIUS - 18, 32, new Color(0xd9a94f));
        drawRing(graphics, RADIUS - 18, 12, new Color(0xf2cf72));
        drawRing(graphics, RADIUS - 48, 16, new Color(0x6e4a22));
        graphics.dispose();

        return canvas;
    }

    private static BufferedImage drawBlueprint() {
        BufferedImage blueprint = new BufferedImage(CANVAS_SIZE, CANVAS_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = blueprint.createGraphics();
        float[] stops = {0, 0.55f, 1};
        Color[] colors = {new Color(0x5fa9dc), new Color(0x3a80bb), new Color(0x1f5487)};

        graphics.setPaint(new RadialGradientPaint(new Point2D.Double(CENTRE, 700), 900, stops, colors));
        graphics.fillRect(0, 0, CANVAS_SIZE, CANVAS_SIZE);

        for (int line = -8; line <= 8; line++) {
            boolean isMainLine = line % 2 == 0;
            int thickness = isMainLine ? 10 : 6;
            int position = CENTRE + line * GRID_SPACING - thickness / 2;

            graphics.setColor(new Color(200, 230, 255, isMainLine ? 105 : 45));
            graphics.fillRect(position, 0, thickness, CANVAS_SIZE);
            graphics.fillRect(0, position, CANVAS_SIZE, thickness);
        }

        graphics.dispose();

        return blueprint;
    }

    private static void drawBlock(BufferedImage inside, BufferedImage block) {
        Circle circle = enclosingCircle(block);
        double scale = (RADIUS - RING_WIDTH) * BLOCK_REACH / circle.radius();
        AffineTransform placement = new AffineTransform(scale, 0, 0, scale,
            CENTRE - circle.x() * scale, CENTRE - circle.y() * scale);
        AffineTransform shadowPlacement = AffineTransform.getTranslateInstance(SHADOW_OFFSET, SHADOW_OFFSET);
        Graphics2D graphics = inside.createGraphics();

        shadowPlacement.concatenate(placement);
        graphics.drawImage(shadowOf(block), shadowPlacement, null);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(block, placement, null);
        graphics.dispose();
    }

    private static BufferedImage shadowOf(BufferedImage block) {
        BufferedImage shadow = new BufferedImage(block.getWidth(), block.getHeight(), BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < block.getHeight(); y++) {
            for (int x = 0; x < block.getWidth(); x++) {
                shadow.setRGB(x, y, isVisible(block, x, y) ? SHADOW_COLOR : 0);
            }
        }

        return shadow;
    }

    /** The smallest circle around the block: steps towards the farthest point, a little less each time. */
    private static Circle enclosingCircle(BufferedImage block) {
        List<Point2D> outline = outline(block);
        double centreX = block.getWidth() / 2.0;
        double centreY = block.getHeight() / 2.0;
        double radius = 0;

        for (int step = 1; step < CENTRE_SEARCH_STEPS; step++) {
            Point2D farthest = outline.get(0);

            radius = 0;

            for (Point2D point : outline) {
                double distance = Math.hypot(point.getX() - centreX, point.getY() - centreY);

                if (distance <= radius) {
                    continue;
                }

                radius = distance;
                farthest = point;
            }

            centreX += (farthest.getX() - centreX) / (step + 1);
            centreY += (farthest.getY() - centreY) / (step + 1);
        }

        return new Circle(centreX, centreY, radius);
    }

    /** The first and last visible pixel of every other row. */
    private static List<Point2D> outline(BufferedImage block) {
        List<Point2D> outline = new ArrayList<>();

        for (int y = 0; y < block.getHeight(); y += 2) {
            int first = -1;
            int last = -1;

            for (int x = 0; x < block.getWidth(); x++) {
                if (!isVisible(block, x, y)) {
                    continue;
                }

                first = first < 0 ? x : first;
                last = x;
            }

            if (first < 0) {
                continue;
            }

            outline.add(new Point2D.Double(first, y));
            outline.add(new Point2D.Double(last, y));
        }

        return outline;
    }

    private static boolean isVisible(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) >>> 24 > 0;
    }

    private static void drawRing(Graphics2D graphics, double outerRadius, double width, Color color) {
        double radius = outerRadius - width / 2;

        graphics.setColor(color);
        graphics.setStroke(new BasicStroke((float) width));
        graphics.draw(new Ellipse2D.Double(CENTRE - radius, CENTRE - radius, 2 * radius, 2 * radius));
    }

    private static BufferedImage scaleDown(BufferedImage canvas) {
        BufferedImage logo = new BufferedImage(LOGO_SIZE, LOGO_SIZE, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < LOGO_SIZE; y++) {
            for (int x = 0; x < LOGO_SIZE; x++) {
                logo.setRGB(x, y, averageColor(canvas, x * OVERSAMPLING, y * OVERSAMPLING));
            }
        }

        return logo;
    }

    /** The colours count by their alpha, so the transparent corners do not darken the edge of the ring. */
    private static int averageColor(BufferedImage canvas, int left, int top) {
        int alphaSum = 0;
        int redSum = 0;
        int greenSum = 0;
        int blueSum = 0;

        for (int y = top; y < top + OVERSAMPLING; y++) {
            for (int x = left; x < left + OVERSAMPLING; x++) {
                Color color = new Color(canvas.getRGB(x, y), true);

                alphaSum += color.getAlpha();
                redSum += color.getAlpha() * color.getRed();
                greenSum += color.getAlpha() * color.getGreen();
                blueSum += color.getAlpha() * color.getBlue();
            }
        }

        if (alphaSum == 0) {
            return 0;
        }

        int alpha = alphaSum / (OVERSAMPLING * OVERSAMPLING);

        return alpha << 24 | redSum / alphaSum << 16 | greenSum / alphaSum << 8 | blueSum / alphaSum;
    }

    private record Circle(double x, double y, double radius) {
    }
}
