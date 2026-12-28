package net.forshen.createtrucksandstuff.welder.client;

import net.createmod.catnip.gui.element.ScreenElement;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The torch on the welding button of a Factory Gauge. Drawn in art/welding_button.pxl. */
public final class WeldingButtonIcon implements ScreenElement {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID,
        "textures/gui/welding_button.png");
    private static final int SIZE = 16;

    @Override
    public void render(GuiGraphics graphics, int x, int y) {
        graphics.blit(TEXTURE, x, y, 0, 0, SIZE, SIZE, SIZE, SIZE);
    }
}
