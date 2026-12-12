package net.forshen.createtrucksandstuff.bogey;

import com.simibubi.create.content.trains.bogey.AbstractBogeyBlockEntity;
import com.simibubi.create.content.trains.bogey.BogeyStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Keeps the truck bogey's style and axle attributes in its bogey data; Create stores and syncs it. */
public final class TruckBogeyBlockEntity extends AbstractBogeyBlockEntity {
    public TruckBogeyBlockEntity(BlockPos position, BlockState state) {
        super(TruckBogeys.TRUCK_BOGEY_ENTITY.get(), position, state);
    }

    @Override
    public BogeyStyle getDefaultStyle() {
        return TruckBogeyStyles.TRUCK;
    }

    // a quad axle set reaches almost 3 blocks to each side; Create's box already reaches 2, this adds the third
    @Override
    protected AABB createRenderBoundingBox() {
        return super.createRenderBoundingBox().inflate(1);
    }
}
