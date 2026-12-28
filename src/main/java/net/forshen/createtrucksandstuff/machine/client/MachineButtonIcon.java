package net.forshen.createtrucksandstuff.machine.client;

import net.createmod.catnip.gui.element.ScreenElement;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The icon on a machine's button in a Factory Gauge's screen. Drawn in art/machine_buttons.pxl. */
public final class MachineButtonIcon implements ScreenElement {
    private static final int SIZE = 16;

    private final ResourceLocation texture;

    public MachineButtonIcon(String work) {
        texture = ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID,
            "textures/gui/" + work + "_button.png");
    }

    @Override
    public void render(GuiGraphics graphics, int x, int y) {
        graphics.blit(texture, x, y, 0, 0, SIZE, SIZE, SIZE, SIZE);
    }
}
