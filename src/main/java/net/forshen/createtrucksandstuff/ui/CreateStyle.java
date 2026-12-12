package net.forshen.createtrucksandstuff.ui;

import com.simibubi.create.foundation.gui.AllGuiTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/**
 * The Stock Keeper's look, drawn from Create's own {@code textures/gui/stock_keeper.png} so resource packs restyle
 * the book too: the cream banner with its ribbon ends, the wooden body in a stone frame, and the footer recess with
 * the hook and cream tag. Pieces are widened or narrowed by repeating columns that are identical in the texture,
 * never by scaling.
 *
 * <p>In the 256 px texture the window spans columns 16..239 (224 px): ribbon ends and hook 16..23, stone 24..31,
 * black line 32, wood 33..222, black line 223, stone 224..231, arrow tip and ribbon ends 232..239. A panel of any
 * width keeps those borders: its stone starts 8 px in from the panel's sides, its wood 17 px in.
 */
public final class CreateStyle {

    // Colours of Create 6.0.10's Stock Keeper (Global Constraints).
    public static final int TITLE = 0xFF714A40;
    public static final int LIGHT_TEXT = 0xFFF8F8EC;
    public static final int TEXT_SHADOW = 0xFF3E2812;
    public static final int DARK_TEXT = 0xFF4A2D31;
    public static final int PANE = 0xFF6C463B;
    public static final int PANE_DARK_EDGE = 0xFF4A2D31;
    public static final int PANE_LIGHT_EDGE = 0xFFA27C60;
    public static final int ROW_CHOSEN = 0xFFF8F8EC;
    public static final int ROW_CHOSEN_UNFOCUSED = 0xFFB59370;
    public static final int ROW_HOVER = 0x22F8F8EC;
    /** The row a dragged folder would drop into (with a light outline). */
    public static final int ROW_DROP = 0x47F8F8EC;
    /** Laid over the dragged row: the pane colour at 55%, so the row shows at the mockup's opacity .45. */
    public static final int ROW_DRAGGED = 0x8C6C463B;
    public static final int TAG_ERROR = 0xFFA02A2A;
    public static final int WOOD_ERROR = 0xFFFFA0A0;
    /** Cream text on the wood (hints, "In: ..."); the banner and tag edge colour. */
    public static final int CREAM = 0xFFEDD8BB;
    /** Dim notes in a pane: the mockup's cream at 80% over the pane colour. */
    public static final int DIM_TEXT = 0xFFD3BBA1;
    public static final int METAL = 0xFFADADAD;
    public static final int METAL_LIGHT = 0xFFCFCFCF;
    public static final int METAL_DARK = 0xFF7E7E7E;
    public static final int METAL_HOVER = 0xFFC4C4C4;
    public static final int BUTTON_TEXT = 0xFF252525;
    public static final int BUTTON_TEXT_INACTIVE = 0xFF6F6F6F;
    /** The red Delete button: fill, bevel, hover. */
    public static final int RED = 0xFFB8614F;
    public static final int RED_LIGHT = 0xFFD48A76;
    public static final int RED_DARK = 0xFF7A3A2E;
    public static final int RED_HOVER = 0xFFC87260;
    /** Black outlines around buttons and tags. */
    public static final int OUTLINE = 0xFF000000;

    public static final int BANNER_HEIGHT = 20;
    /** The wooden body repeats in slices of this height. */
    public static final int BODY_SLICE = 20;
    /** From a panel's side to its first wood pixel. */
    public static final int WOOD_INSET = 17;
    /** From the footer's top to the top of the recess (below the wood's black bottom line and its shading). */
    public static final int RECESS_TOP = 4;
    /** Stone below the recess, at the footer's bottom. */
    public static final int FOOTER_STONE = 17;
    /** The grey arrow ({@code ArrowButton}) is this high, as in the texture. */
    public static final int ARROW_HEIGHT = 20;
    /** The scroll bar thumb's width. */
    public static final int SCROLL_BAR_WIDTH = 5;

    /** The tag from {@link #footerTag}: its text starts this far right of the tag's x (past hook and hole). */
    public static final int TAG_TEXT_X = 24;
    public static final int TAG_TEXT_Y = 5;
    /** Keep the tag's text this far left of its right end. */
    public static final int TAG_TEXT_RIGHT = 8;
    /** Narrowest tag {@link #footerTag} draws well. */
    public static final int TAG_MIN_WIDTH = 40;

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("create", "textures/gui/stock_keeper.png");

    // Horizontal bands of the texture: left piece, repeated middle, right piece (see Band).
    private static final Band BANNER = new Band(16, 37, 26, 63, 219, 240);
    private static final Band BODY = new Band(16, 37, 182, 219, 219, 240);
    /** The row of speckled shading under the wood: only columns 37..45 are identical. */
    private static final Band FOOTER_TOP = new Band(16, 37, 9, 219, 219, 240);
    /** Stone at the bottom: streaky, so a whole streak (70..144) repeats; column 145 continues like column 70. */
    private static final Band BOTTOM = new Band(16, 70, 15, 145, 145, 240);
    private static final Band TAG = new Band(16, 40, 110, 150, 150, 156);
    private static final Band ARROW = new Band(160, 162, 70, 232, 232, 240);
    private static final Band ARROW_HOVER = new Band(55, 57, 70, 127, 127, 135);

    private static final int BANNER_TEXTURE_ROW = 0;
    private static final int BODY_TEXTURE_ROW = 48;
    private static final int FOOTER_TOP_TEXTURE_ROW = 80;
    private static final int RECESS_TEXTURE_ROW = 140;
    private static final int RECESS_ROWS = 3;
    private static final int BOTTOM_TEXTURE_ROW = 143;
    private static final int TAG_TEXTURE_ROW = 119;
    private static final int HOOK_TEXTURE_ROW = 114;
    private static final int HOOK_HEIGHT = 5;
    private static final int HOOK_WIDTH = 16;
    /** Stone column pieces (ribbon space included) at each side of the body. */
    private static final int SIDE_WIDTH = 16;
    private static final int RIGHT_SIDE_TEXTURE_COLUMN = 224;
    private static final int ARROW_TEXTURE_ROW = 119;
    private static final int ARROW_HOVER_TEXTURE_ROW = 200;

    private CreateStyle() {
    }

    /**
     * Banner, wooden body in its stone frame, and the footer recess with stone below; no title, tag or buttons.
     * {@code panel} is the whole window, banner ribbons included; any width from 200 up. The body fills what the
     * banner (20) and the footer leave; a body that is not a multiple of 20 ends in a cut slice. A footer is at least
     * 22 high; the browser's is 47.
     */
    public static void panel(GuiGraphics graphics, Box panel, int footerHeight) {
        int x = panel.x();
        int width = panel.width();
        int bodyTop = panel.y() + BANNER_HEIGHT;
        int footerY = panel.bottom() - footerHeight;

        band(graphics, BANNER, x, panel.y(), width, BANNER_TEXTURE_ROW, BANNER_HEIGHT);

        for (int y = bodyTop; y < footerY; y += BODY_SLICE) {
            band(graphics, BODY, x, y, width, BODY_TEXTURE_ROW, Math.min(BODY_SLICE, footerY - y));
        }

        footer(graphics, x, footerY, width, footerHeight);
    }

    /** The window's title centred on the banner, cut to fit. */
    public static void title(GuiGraphics graphics, Font font, Component title, Box panel) {
        String text = Text.fit(font, title.getString(), panel.width() - 2 * WOOD_INSET);

        graphics.drawString(font, text, panel.x() + (panel.width() - font.width(text)) / 2, panel.y() + 4, TITLE,
                false);
    }

    /**
     * The hook and the cream tag from the Stock Keeper's footer, its middle repeated to {@code width} (at least
     * {@link #TAG_MIN_WIDTH}). {@code x} is the hook's left (the panel's left side, where the hook hangs over the
     * stone), {@code y} the tag's top; the hook reaches 5 px above it and a shadow 2 px below the tag's 18 rows.
     */
    public static void footerTag(GuiGraphics graphics, int x, int y, int width) {
        graphics.blit(TEXTURE, x, y - HOOK_HEIGHT, TAG.leftStart(), HOOK_TEXTURE_ROW, HOOK_WIDTH, HOOK_HEIGHT);
        band(graphics, TAG, x, y, Math.max(TAG_MIN_WIDTH, width), TAG_TEXTURE_ROW, ARROW_HEIGHT);
    }

    /** Text with the Stock Keeper's brown shadow ({@link #TEXT_SHADOW}, 1 px right and down) instead of vanilla's grey one. */
    public static void shadowedText(GuiGraphics graphics, Font font, String text, int x, int y, int color) {
        graphics.drawString(font, text, x + 1, y + 1, TEXT_SHADOW, false);
        graphics.drawString(font, text, x, y, color, false);
    }

    public static void shadowedText(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y,
                                    int color) {
        graphics.drawString(font, text, x + 1, y + 1, TEXT_SHADOW, false);
        graphics.drawString(font, text, x, y, color, false);
    }

    /** A recessed pane: flat pane colour, dark inset top and left, light bottom and right. */
    public static void pane(GuiGraphics graphics, Box box) {
        int x = box.x();
        int y = box.y();
        int right = box.right();
        int bottom = box.bottom();

        graphics.fill(x, y, right, bottom, PANE);
        graphics.fill(x, bottom - 1, right, bottom, PANE_LIGHT_EDGE);
        graphics.fill(right - 1, y, right, bottom, PANE_LIGHT_EDGE);
        graphics.fill(x, y, right, y + 1, PANE_DARK_EDGE);
        graphics.fill(x, y, x + 1, bottom, PANE_DARK_EDGE);
    }

    /** A flat button face: black outline, light bevel top-left, dark bevel bottom-right. */
    public static void bevel(GuiGraphics graphics, int x, int y, int width, int height, int fill, int light, int dark) {
        graphics.fill(x, y, x + width, y + height, OUTLINE);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, dark);
        graphics.fill(x + 1, y + 1, x + width - 2, y + height - 2, light);
        graphics.fill(x + 2, y + 2, x + width - 2, y + height - 2, fill);
    }

    /** The cream ring around a widget the keyboard is on (only after keyboard use, like :focus-visible). */
    public static void focusRing(GuiGraphics graphics, int x, int y, int width, int height) {
        if (Minecraft.getInstance().getLastInputType().isKeyboard()) {
            graphics.renderOutline(x - 2, y - 2, width + 4, height + 4, LIGHT_TEXT);
        }
    }

    /** The grey arrow of the Stock Keeper footer, {@link #ARROW_HEIGHT} high, {@code width} wide (at least 10). */
    static void arrow(GuiGraphics graphics, int x, int y, int width, boolean hovered) {
        if (hovered) {
            band(graphics, ARROW_HOVER, x, y, width, ARROW_HOVER_TEXTURE_ROW, ARROW_HEIGHT);

            return;
        }

        band(graphics, ARROW, x, y, width, ARROW_TEXTURE_ROW, ARROW_HEIGHT);
    }

    /** Shading under the wood, the recess (stone sides from the body so they keep their streaks), stone below. */
    private static void footer(GuiGraphics graphics, int x, int y, int width, int height) {
        int recessTop = y + RECESS_TOP;
        int recessBottom = y + height - FOOTER_STONE;

        band(graphics, FOOTER_TOP, x, y, width, FOOTER_TOP_TEXTURE_ROW, RECESS_TOP);

        for (int rowY = recessTop; rowY < recessBottom; rowY += RECESS_ROWS) {
            band(graphics, BODY, x, rowY, width, RECESS_TEXTURE_ROW, Math.min(RECESS_ROWS, recessBottom - rowY));
        }

        for (int rowY = recessTop; rowY < recessBottom; rowY += BODY_SLICE) {
            int rows = Math.min(BODY_SLICE, recessBottom - rowY);

            graphics.blit(TEXTURE, x, rowY, BODY.leftStart(), BODY_TEXTURE_ROW, SIDE_WIDTH, rows);
            graphics.blit(TEXTURE, x + width - SIDE_WIDTH, rowY, RIGHT_SIDE_TEXTURE_COLUMN, BODY_TEXTURE_ROW,
                    SIDE_WIDTH, rows);
        }

        band(graphics, BOTTOM, x, recessBottom, width, BOTTOM_TEXTURE_ROW, FOOTER_STONE);
    }

    /**
     * Draws texture rows {@code textureRow..textureRow+height} of {@code band} at {@code width} wide: the left piece,
     * the middle, the right piece. The middle is first filled up with copies of the band's identical columns, then
     * with whole repeats.
     */
    private static void band(GuiGraphics graphics, Band band, int x, int y, int width, int textureRow, int height) {
        int left = band.middleStart() - band.leftStart();
        int right = band.end() - band.rightStart();
        int middle = Math.max(0, width - left - right);
        int chunk = band.middleEnd() - band.middleStart();
        int drawX = x + left;

        graphics.blit(TEXTURE, x, y, band.leftStart(), textureRow, left, height);

        for (int remainder = middle % chunk; remainder > 0; ) {
            int columns = Math.min(band.uniformColumns(), remainder);

            graphics.blit(TEXTURE, drawX, y, band.middleStart(), textureRow, columns, height);
            drawX += columns;
            remainder -= columns;
        }

        for (int repeats = middle / chunk; repeats > 0; repeats--) {
            graphics.blit(TEXTURE, drawX, y, band.middleStart(), textureRow, chunk, height);
            drawX += chunk;
        }

        graphics.blit(TEXTURE, drawX, y, band.rightStart(), textureRow, right, height);
    }

    /**
     * Texture columns of a horizontal band: {@code [leftStart, middleStart)} drawn at the left,
     * {@code [middleStart, middleEnd)} repeated in the middle, {@code [rightStart, end)} drawn at the right. Columns
     * {@code middleStart .. middleStart + uniformColumns - 1} are identical, so any number of them can be repeated
     * without a seam; column {@code middleEnd} (and {@code rightStart - 1}) continue like column {@code middleStart}.
     */
    record Band(int leftStart, int middleStart, int uniformColumns, int middleEnd, int rightStart, int end) {
    }
}
