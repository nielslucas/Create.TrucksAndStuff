package net.forshen.createtrucksandstuff.frame;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/** The truck frame's drive shaft, drawn apart from the block so that it can spin. */
public final class TruckFramePartials {
    public static final PartialModel DRIVE_SHAFT =
        PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/truck_frame/drive_shaft"));
    public static final PartialModel INDUSTRIAL_DRIVE_SHAFT = PartialModel.of(
        ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/industrial_truck_frame/drive_shaft"));

    private TruckFramePartials() {
    }

    /** The drive shaft that belongs to this frame: dark in an Industrial frame. */
    public static PartialModel driveShaft(BlockState state) {
        return state.is(TruckFrames.INDUSTRIAL_TRUCK_FRAME.get()) ? INDUSTRIAL_DRIVE_SHAFT : DRIVE_SHAFT;
    }

    /** Loads this class, so Flywheel knows the model before Minecraft bakes it. */
    public static void init() {
    }
}
