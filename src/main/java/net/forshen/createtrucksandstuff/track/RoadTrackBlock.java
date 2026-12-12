package net.forshen.createtrucksandstuff.track;

import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackMaterial;
import com.simibubi.create.content.trains.track.TrackShape;
import net.forshen.createtrucksandstuff.bogey.TruckBogeys;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Road track: Railway Casing at a station places a truck bogey here instead of Create's rail bogey. */
public final class RoadTrackBlock extends TrackBlock {
    public RoadTrackBlock(Properties properties, TrackMaterial material) {
        super(properties, material);
    }

    @Override
    public BlockState getBogeyAnchor(BlockGetter world, BlockPos pos, BlockState state) {
        Direction.Axis axis = state.getValue(SHAPE) == TrackShape.XO ? Direction.Axis.X : Direction.Axis.Z;

        return TruckBogeys.TRUCK_BOGEY.get()
            .defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_AXIS, axis);
    }
}
