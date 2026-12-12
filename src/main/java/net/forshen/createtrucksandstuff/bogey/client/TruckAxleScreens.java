package net.forshen.createtrucksandstuff.bogey.client;

import net.forshen.createtrucksandstuff.bogey.AxleAttributes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Opens the axle screen. Only called on the client, so the server never loads a screen class. */
public final class TruckAxleScreens {
    private TruckAxleScreens() {
    }

    public static void open(BlockPos position, AxleAttributes current) {
        Minecraft.getInstance().setScreen(new TruckAxleScreen(position, current));
    }
}
