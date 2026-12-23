package net.forshen.createtrucksandstuff.frame;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.part.Looks;
import net.forshen.createtrucksandstuff.part.PartModels;
import net.minecraft.world.level.block.state.BlockState;

/** The truck frame's drive shaft, drawn apart from the block so that it can spin. */
public final class TruckFramePartials {
    private static final Looks<PartialModel> DRIVE_SHAFT = PartModels.of("truck_frame", "drive_shaft");

    private TruckFramePartials() {
    }

    /** The drive shaft that belongs to this frame: dark in an Industrial frame. */
    public static PartialModel driveShaft(BlockState state) {
        return DRIVE_SHAFT.pick(TruckFrames.TRUCK_FRAME.isIndustrial(state));
    }

    /** Loads this class, so Flywheel knows the model before Minecraft bakes it. */
    public static void init() {
    }
}
