package net.forshen.createtrucksandstuff.cargo;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.logistics.box.PackageItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.core.Direction;
import net.forshen.createtrucksandstuff.frame.TruckFlatbedBlock;
import net.forshen.createtrucksandstuff.frame.TruckSteelDeckCornerBlock;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Cell;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Side;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.forshen.createtrucksandstuff.cargo.CratePlan.Crate;

/**
 * A flat wooden pallet that holds 27 Create packages. A package in hand goes onto it, an empty hand takes the last one
 * off. The crates its group shows are drawn by its block entity renderer, so only the pallet itself has a shape.
 */
public class CargoPalletBlock extends Block implements EntityBlock, IWrenchable {
    public static final MapCodec<CargoPalletBlock> CODEC = simpleCodec(CargoPalletBlock::new);
    // on a deck in the bottom half of the block below the pallet is drawn 12 px down, onto the deck's plate
    public static final BooleanProperty LOWERED = BooleanProperty.create("lowered");
    private static final int PALLET_HEIGHT = 2;
    private static final int LOWERED_BOTTOM = -12;
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 2, 16);
    private static final VoxelShape LOWERED_SHAPE = box(0, -12, 0, 16, -10, 16);
    // reaches up to half a block below the pallet's own block: the server ignores a click further than that from the
    // block's centre, so a click on the plate itself (lower) would do nothing
    private static final VoxelShape LOWERED_CLICK_SHAPE = box(0, -12, 0, 16, -8, 16);
    private static final String CANNOT_CONNECT = "create_trucksandstuff.cargo_pallet.cannot_connect";

    public CargoPalletBlock(Properties properties) {
        super(properties);

        BlockState unlinked = stateDefinition.any().setValue(LOWERED, false);

        for (Side side : Side.values()) {
            unlinked = unlinked.setValue(property(side), false);
        }

        registerDefaultState(unlinked);
    }

    // linked toward that side: a group needs both pallets to be linked toward each other
    public static BooleanProperty property(Side side) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(direction(side));
    }

    /** The pallets around height {@code y} and the sides they are linked toward, for {@link CargoGroup}. */
    public static CargoGroup.Links links(BlockGetter level, int y) {
        return new CargoGroup.Links() {
            @Override
            public boolean isPallet(Cell cell) {
                return level.getBlockState(new BlockPos(cell.x(), y, cell.z())).getBlock() instanceof CargoPalletBlock;
            }

            @Override
            public boolean linked(Cell cell, Side side) {
                BlockState state = level.getBlockState(new BlockPos(cell.x(), y, cell.z()));

                return state.getBlock() instanceof CargoPalletBlock && state.getValue(property(side));
            }
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOWERED);

        for (Side side : Side.values()) {
            builder.add(property(side));
        }
    }

    // a truck turns its blocks with it, and the links with them
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;

        for (Side side : Side.values()) {
            turned = turned.setValue(property(side(rotation.rotate(direction(side)))), state.getValue(property(side)));
        }

        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state;

        for (Side side : Side.values()) {
            mirrored = mirrored.setValue(property(side(mirror.mirror(direction(side)))), state.getValue(property(side)));
        }

        return mirrored;
    }

    // a side face links toward that side, the top or bottom face toward the edge nearest the click; the wrench unlinks
    // two linked pallets, and links them when the linked pallets stay within 3×3
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        Side side = clickedSide(context);
        BlockPos neighbourPosition = position.relative(direction(side));
        BlockState neighbour = level.getBlockState(neighbourPosition);

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (neighbour.getBlock() instanceof CargoPalletBlock && state.getValue(property(side))
            && neighbour.getValue(property(side.opposite()))) {
            level.setBlock(position, state.setValue(property(side), false), Block.UPDATE_ALL);
            level.setBlock(neighbourPosition, neighbour.setValue(property(side.opposite()), false), Block.UPDATE_ALL);
            IWrenchable.playRotateSound(level, position);

            return InteractionResult.SUCCESS;
        }

        if (!CargoGroup.canLink(new Cell(position.getX(), position.getZ()), side, links(level, position.getY()))) {
            Player player = context.getPlayer();

            if (player != null) {
                player.displayClientMessage(Component.translatable(CANNOT_CONNECT), true);
            }

            return InteractionResult.FAIL;
        }

        level.setBlock(position, state.setValue(property(side), true), Block.UPDATE_ALL);
        level.setBlock(neighbourPosition, neighbour.setValue(property(side.opposite()), true), Block.UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    private static Side clickedSide(UseOnContext context) {
        return clickedSide(context.getClickedFace(), context.getClickLocation(), context.getClickedPos());
    }

    /** The side a wrench click on {@code face} at {@code location} links toward; the edge indicator shows the same. */
    public static Side clickedSide(Direction face, Vec3 location, BlockPos position) {
        if (face.getAxis().isHorizontal()) {
            return side(face);
        }

        double offsetX = location.x - position.getX() - 0.5;
        double offsetZ = location.z - position.getZ() - 0.5;

        if (Math.abs(offsetX) > Math.abs(offsetZ)) {
            return offsetX > 0 ? Side.EAST : Side.WEST;
        }

        return offsetZ > 0 ? Side.SOUTH : Side.NORTH;
    }

    public static Direction direction(Side side) {
        return switch (side) {
            case NORTH -> Direction.NORTH;
            case EAST -> Direction.EAST;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
        };
    }

    private static Side side(Direction direction) {
        return switch (direction) {
            case EAST -> Side.EAST;
            case SOUTH -> Side.SOUTH;
            case WEST -> Side.WEST;
            default -> Side.NORTH;
        };
    }

    @Override
    protected MapCodec<CargoPalletBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        boolean lowered = state.getValue(LOWERED);
        VoxelShape pallet = lowered ? LOWERED_CLICK_SHAPE : SHAPE;
        int crateTop = crateTop(level, position);

        if (crateTop == 0) {
            return pallet;
        }

        int bottom = lowered ? LOWERED_BOTTOM : 0;

        return Shapes.or(pallet, box(0, bottom, 0, 16, bottom + PALLET_HEIGHT + crateTop, 16));
    }

    // the top of the crates the group draws over this pallet, in pixels above its plate; 0 without crates, so the crates
    // can be clicked like the pallet itself
    private static int crateTop(BlockGetter level, BlockPos position) {
        CargoGroup group = CargoGroup.of(new Cell(position.getX(), position.getZ()), links(level, position.getY()));
        int count = 0;

        for (Cell member : group.cells()) {
            if (level.getBlockEntity(new BlockPos(member.x(), position.getY(), member.z())) instanceof CargoPalletBlockEntity memberPallet) {
                count += memberPallet.count();
            }
        }

        int localX = position.getX() - group.minX();
        int localZ = position.getZ() - group.minZ();
        int top = 0;

        for (Crate crate : CratePlan.visible(CratePlan.plan(group.width(), group.depth()), count, group.pallets())) {
            int along = crate.alongX() ? localX - crate.x() : localZ - crate.z();
            boolean onRow = crate.alongX() ? localZ == crate.z() : localX == crate.x();

            if (!onRow || along < 0 || along >= crate.length()) {
                continue;
            }

            top = Math.max(top, crate.bottom() + crate.height());
        }

        return top;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return state.getValue(LOWERED) ? LOWERED_SHAPE : SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos below = context.getClickedPos().below();

        return defaultBlockState().setValue(LOWERED, isBottomHalfDeck(context.getLevel().getBlockState(below)));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState, LevelAccessor level,
        BlockPos position, BlockPos neighbourPosition) {
        if (direction != Direction.DOWN) {
            return state;
        }

        return state.setValue(LOWERED, isBottomHalfDeck(neighbourState));
    }

    // a Truck Flatbed, Truck Steel Deck or Corner with its plate in the bottom of its block
    private static boolean isBottomHalfDeck(BlockState state) {
        if (state.getBlock() instanceof TruckFlatbedBlock) {
            return state.getValue(TruckFlatbedBlock.HALF) == Half.BOTTOM;
        }

        return state.getBlock() instanceof TruckSteelDeckCornerBlock && state.getValue(TruckSteelDeckCornerBlock.HALF) == Half.BOTTOM;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos position, BlockState state) {
        return new CargoPalletBlockEntity(position, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos position,
        Player player, InteractionHand hand, BlockHitResult hit) {
        if (!PackageItem.isPackage(stack) || !(level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }

        for (int slot = 0; slot < pallet.slots.getSlots(); slot++) {
            if (!pallet.slots.getStackInSlot(slot).isEmpty()) {
                continue;
            }

            pallet.slots.setStackInSlot(slot, stack.split(1));

            return ItemInteractionResult.SUCCESS;
        }

        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
        BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !(level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet)) {
            return InteractionResult.PASS;
        }

        // the client knows only the count, not the packages
        if (level.isClientSide) {
            return pallet.clientCount() > 0 ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }

        for (int slot = pallet.slots.getSlots() - 1; slot >= 0; slot--) {
            ItemStack stack = pallet.slots.getStackInSlot(slot);

            if (stack.isEmpty()) {
                continue;
            }

            pallet.slots.setStackInSlot(slot, ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(stack);

            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    // Create removes the block entity first when it takes a pallet onto a contraption, so this only drops when mined
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos position, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet) {
            NonNullList<ItemStack> packages = NonNullList.create();

            for (int slot = 0; slot < pallet.slots.getSlots(); slot++) {
                packages.add(pallet.slots.getStackInSlot(slot));
            }

            Containers.dropContents(level, position, packages);
        }

        super.onRemove(state, level, position, newState, movedByPiston);
    }
}
