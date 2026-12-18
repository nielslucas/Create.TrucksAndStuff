package net.forshen.createtrucksandstuff.track;

import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackMaterial;
import com.simibubi.create.content.trains.track.TrackShape;
import net.forshen.createtrucksandstuff.bogey.TruckBogeys;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.forshen.createtrucksandstuff.depot.TruckCasingPlacement;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Road track: Railway Casing at a station places a truck bogey here instead of Create's rail bogey. */
public final class RoadTrackBlock extends TrackBlock {
    public RoadTrackBlock(Properties properties, TrackMaterial material) {
        super(properties, material);
    }

    // Truck Casing, light or Industrial, places a truck axle at a station; anything else is Create's own handling
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!stack.is(TruckDepots.TRUCK_CASING_ITEM.get()) && !stack.is(TruckDepots.INDUSTRIAL_TRUCK_CASING_ITEM.get())) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }

        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }

        if (TruckCasingPlacement.tryPlace(level, player, hand, this, state, pos)) {
            return ItemInteractionResult.SUCCESS;
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    public BlockState getBogeyAnchor(BlockGetter world, BlockPos pos, BlockState state) {
        Direction.Axis axis = state.getValue(SHAPE) == TrackShape.XO ? Direction.Axis.X : Direction.Axis.Z;

        return TruckBogeys.TRUCK_BOGEY.get()
            .defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_AXIS, axis);
    }
}
