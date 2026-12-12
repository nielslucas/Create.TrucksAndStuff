package net.forshen.createtrucksandstuff.ui;

import net.minecraft.client.gui.Font;

/** Small text helpers shared by the browser and the save prompt. */
public final class Text {

    private static final String ELLIPSIS = "…";

    private Text() {
    }

    /** Cuts text to the width, ending in an ellipsis when it had to cut. */
    public static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) {
            return text;
        }

        return font.plainSubstrByWidth(text, Math.max(0, width - font.width(ELLIPSIS))) + ELLIPSIS;
    }
}
