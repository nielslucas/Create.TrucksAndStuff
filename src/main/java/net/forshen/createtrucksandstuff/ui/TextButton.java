package net.forshen.createtrucksandstuff.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** A grey metal button with dark text, 16 high, for dialogs; {@link #red()} makes the red Delete look. */
public class TextButton extends AbstractButton {
    public static final int HEIGHT = 16;
    private static final int PADDING = 8;

    private final Runnable onPress;
    private boolean red;

    public TextButton(int x, int y, int width, Component message, Runnable onPress) {
        super(x, y, width, HEIGHT, message);
        this.onPress = onPress;
    }

    /** The width that fits {@code message} with the mockup's 8 px on each side. */
    public static int widthFor(Font font, Component message) {
        return font.width(message) + 2 * PADDING;
    }

    /** Red with light text, for a button that destroys something. */
    public TextButton red() {
        red = true;

        return this;
    }

    @Override
    public void onPress() {
        onPress.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        boolean hover = active && isHovered();
        int textColor;

        if (red) {
            CreateStyle.bevel(graphics, x, y, width, height, hover ? CreateStyle.RED_HOVER : CreateStyle.RED,
                    CreateStyle.RED_LIGHT, CreateStyle.RED_DARK);
            textColor = active ? CreateStyle.LIGHT_TEXT : CreateStyle.BUTTON_TEXT_INACTIVE;
        } else {
            CreateStyle.bevel(graphics, x, y, width, height, hover ? CreateStyle.METAL_HOVER : CreateStyle.METAL,
                    CreateStyle.METAL_LIGHT, CreateStyle.METAL_DARK);
            textColor = active ? CreateStyle.BUTTON_TEXT : CreateStyle.BUTTON_TEXT_INACTIVE;
        }

        Font font = Minecraft.getInstance().font;
        String text = Text.fit(font, getMessage().getString(), width - 4);

        graphics.drawString(font, text, x + (width - font.width(text) + 1) / 2, y + (height - 8) / 2, textColor, false);

        if (isFocused()) {
            CreateStyle.focusRing(graphics, x, y, width, height);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
