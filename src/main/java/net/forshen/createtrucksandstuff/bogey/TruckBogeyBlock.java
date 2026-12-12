package net.forshen.createtrucksandstuff.bogey;

import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import com.simibubi.create.content.trains.bogey.BogeySizes;
import com.simibubi.create.content.trains.bogey.BogeyStyle;
import com.simibubi.create.content.trains.track.TrackMaterial;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The truck bogey: one axle under a truck, front or rear by its style. It drives only on road track.
 * It is left out of Create's rail-bogey rotate cycle on purpose, so the wrench never turns it into a rail bogey.
 */
public final class TruckBogeyBlock extends AbstractBogeyBlock<TruckBogeyBlockEntity> {
    public TruckBogeyBlock(Properties properties) {
        super(properties, BogeySizes.SMALL);
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
    }

    @Override
    public TrackMaterial.TrackType getTrackType(BogeyStyle style) {
        return RoadTracks.ROAD;
    }

    @Override
    public double getWheelPointSpacing() {
        return 2;
    }

    @Override
    public double getWheelRadius() {
        return 10 / 16d;
    }

    @Override
    protected Vec3 getConnectorAnchorOffset() {
        return new Vec3(0, 7 / 32f, 1);
    }

    // the wrench steps through the styles in a fixed order: front, rear, tandem, tridem, quad
    @Override
    public BogeyStyle getNextStyle(BogeyStyle style) {
        int index = TruckBogeyStyles.CYCLE.indexOf(style);

        if (index < 0) {
            return super.getNextStyle(style);
        }

        return TruckBogeyStyles.CYCLE.get((index + 1) % TruckBogeyStyles.CYCLE.size());
    }

    @Override
    public BogeyStyle getDefaultStyle() {
        return TruckBogeyStyles.FRONT;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return TruckDepots.TRUCK_CASING_ITEM.toStack();
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, BlockEntity blockEntity) {
        return new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, TruckDepots.TRUCK_CASING_ITEM.toStack());
    }

    @Override
    public Class<TruckBogeyBlockEntity> getBlockEntityClass() {
        return TruckBogeyBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends TruckBogeyBlockEntity> getBlockEntityType() {
        return TruckBogeys.TRUCK_BOGEY_ENTITY.get();
    }
}
