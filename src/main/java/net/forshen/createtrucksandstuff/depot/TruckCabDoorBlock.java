package net.forshen.createtrucksandstuff.depot;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.part.WrenchTurn;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A steel cab door with a window: a vanilla door, opened by hand, that is 2 px thick instead of 3 px so it lies flush
 * with the Truck Body Panels. It sounds like an iron door. A wrench moves its hinges to the other side.
 */
public class TruckCabDoorBlock extends DoorBlock implements IWrenchable {
    public static final MapCodec<TruckCabDoorBlock> CODEC = simpleCodec(TruckCabDoorBlock::new);
    public static final BlockSetType TRUCK_STEEL = BlockSetType.register(new BlockSetType(
        CreateTrucksAndStuff.MOD_ID + ":truck_steel",
        true,
        true,
        false,
        BlockSetType.PressurePlateSensitivity.MOBS,
        SoundType.NETHERITE_BLOCK,
        SoundEvents.IRON_DOOR_CLOSE,
        SoundEvents.IRON_DOOR_OPEN,
        SoundEvents.IRON_TRAPDOOR_CLOSE,
        SoundEvents.IRON_TRAPDOOR_OPEN,
        SoundEvents.METAL_PRESSURE_PLATE_CLICK_OFF,
        SoundEvents.METAL_PRESSURE_PLATE_CLICK_ON,
        SoundEvents.STONE_BUTTON_CLICK_OFF,
        SoundEvents.STONE_BUTTON_CLICK_ON));
    // vanilla's door shapes, 2 px thick: named by the side of the block they lie against
    private static final VoxelShape NORTH_SIDE = Block.box(0, 0, 0, 16, 16, 2);
    private static final VoxelShape SOUTH_SIDE = Block.box(0, 0, 14, 16, 16, 16);
    private static final VoxelShape WEST_SIDE = Block.box(0, 0, 0, 2, 16, 16);
    private static final VoxelShape EAST_SIDE = Block.box(14, 0, 0, 16, 16, 16);

    public TruckCabDoorBlock(BlockBehaviour.Properties properties) {
        super(TRUCK_STEEL, properties);
    }

    @Override
    public MapCodec<? extends DoorBlock> codec() {
        return CODEC;
    }

// the door would open on any click; a wrench has to get past that to reach onWrenched
@Override
protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos position,
    Player player, InteractionHand hand, BlockHitResult hit) {
    if (AllItems.WRENCH.isIn(stack) && player.mayBuild()) {
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    return super.useItemOn(stack, state, level, position, player, hand, hit);
}

// vanilla always hinges a door on the side with a full block, wherever you click, so the wrench picks the other side.
// The other half of the door follows by itself (DoorBlock.updateShape)
@Override
public InteractionResult onWrenched(BlockState state, UseOnContext context) {
    return WrenchTurn.apply(context, state.cycle(HINGE));
}

// only the bottom half drops the door, so the wrench always picks up that half; the top half goes with it
@Override
public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
    BlockPos bottom = context.getClickedPos().below();
    BlockState bottomState = context.getLevel().getBlockState(bottom);

    if (state.getValue(HALF) == DoubleBlockHalf.LOWER || !bottomState.is(this)) {
        return IWrenchable.super.onSneakWrenched(state, context);
    }

    BlockHitResult bottomHit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), bottom, context.isInside());

    return IWrenchable.super.onSneakWrenched(bottomState,
        new UseOnContext(context.getLevel(), context.getPlayer(), context.getHand(), context.getItemInHand(), bottomHit));
}

// like a body panel the door needs nothing under it (on a fuel tank, a fender, in the air); the top half still
    // needs the bottom half
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos position) {
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER) {
            return true;
        }

        return super.canSurvive(state, level, position);
    }

    // vanilla counts every door that opens by hand as a wooden door, tag or not: zombies and vindicators would break it
    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos position, Entity entity) {
        if (entity instanceof Zombie || entity instanceof Vindicator) {
            return false;
        }

        return super.canEntityDestroy(state, level, position, entity);
    }

    // the same choice as DoorBlock.getShape: vanilla's SOUTH_AABB (z 0-3) lies against the north side, and so on
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        boolean closed = !state.getValue(OPEN);
        boolean rightHinge = state.getValue(HINGE) == DoorHingeSide.RIGHT;

        return switch (state.getValue(FACING)) {
            case SOUTH -> closed ? NORTH_SIDE : rightHinge ? WEST_SIDE : EAST_SIDE;
            case WEST -> closed ? EAST_SIDE : rightHinge ? NORTH_SIDE : SOUTH_SIDE;
            case NORTH -> closed ? SOUTH_SIDE : rightHinge ? EAST_SIDE : WEST_SIDE;
            default -> closed ? WEST_SIDE : rightHinge ? SOUTH_SIDE : NORTH_SIDE;
        };
    }
}
