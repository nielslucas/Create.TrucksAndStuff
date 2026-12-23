package net.forshen.createtrucksandstuff.bogey;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import com.simibubi.create.content.trains.bogey.BogeySizes;
import com.simibubi.create.content.trains.bogey.BogeyStyle;
import com.simibubi.create.content.trains.track.TrackMaterial;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.forshen.createtrucksandstuff.bogey.client.TruckAxleScreens;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The truck bogey: an axle set under a truck, drawn from the attributes in its bogey data. It drives only on road track.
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
        return 13 / 16d;
    }

    @Override
    protected Vec3 getConnectorAnchorOffset() {
        return new Vec3(0, 7 / 32f, 1);
    }

    @Override
    public BogeyStyle getDefaultStyle() {
        return TruckBogeyStyles.TRUCK;
    }

    // the wrench opens the axle screen (client only); sneaking keeps Create's own wrench behaviour
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (player.isShiftKeyDown() || !AllItems.WRENCH.isIn(stack)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }

        if (!(level.getBlockEntity(pos) instanceof TruckBogeyBlockEntity bogey)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }

        if (level.isClientSide) {
            TruckAxleScreens.open(pos, AxleAttributesData.read(bogey.getBogeyData()));
        }

        return ItemInteractionResult.SUCCESS;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return TruckDepots.TRUCK_CASING.lightItem().toStack();
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, BlockEntity blockEntity) {
        return new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, TruckDepots.TRUCK_CASING.lightItem().toStack());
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
