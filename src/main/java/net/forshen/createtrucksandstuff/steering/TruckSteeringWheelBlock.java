package net.forshen.createtrucksandstuff.steering;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** The driver's seat controls of a truck. It is a Create Train Controls block with its own look. */
public final class TruckSteeringWheelBlock extends ControlsBlock {
    public static final MapCodec<TruckSteeringWheelBlock> CODEC = simpleCodec(TruckSteeringWheelBlock::new);

    public TruckSteeringWheelBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }
}
