package net.forshen.createtrucksandstuff.cargo;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Side;
import net.forshen.createtrucksandstuff.frame.TruckSteelDeckCornerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Truck Steel Deck Corner in the bottom half of its block with a Cargo Pallet on its plate, cut along the same
 * diagonal. It holds packages and belongs to its group, but the group draws no crates over it, so nothing hangs over the
 * cut. It has no item: a Cargo Pallet used on the corner turns the corner into it.
 */
public class PalletDeckCornerBlock extends TruckSteelDeckCornerBlock implements EntityBlock, CargoPalletHolder, PalletDeck {
    private static final int PALLET_TOP = 6;

    private final Supplier<? extends Block> deck;
    // the plate's stepped strips, reaching up to the pallet's top
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public PalletDeckCornerBlock(Properties properties, Supplier<? extends Block> deck) {
        super(properties);
        this.deck = deck;
        registerDefaultState(CargoPalletLogic.unlinked(defaultBlockState()));

        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape plate = super.getShape(defaultBlockState().setValue(FACING, facing), null, null, null);
            VoxelShape shape = Shapes.empty();

            for (AABB strip : plate.toAabbs()) {
                shape = Shapes.or(shape, Shapes.box(strip.minX, strip.minY, strip.minZ, strip.maxX, PALLET_TOP / 16.0, strip.maxZ));
            }

            shapes.put(facing, shape);
        }
    }

    @Override
    public Block deck() {
        return deck.get();
    }

    @Override
    public BlockState deckState(BlockState twin) {
        return deck().defaultBlockState().setValue(FACING, twin.getValue(FACING)).setValue(HALF, twin.getValue(HALF));
    }

    @Override
    public BlockState twinState(BlockState deck) {
        return defaultBlockState().setValue(FACING, deck.getValue(FACING)).setValue(HALF, deck.getValue(HALF));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);

        for (Side side : Side.values()) {
            builder.add(CargoPalletLogic.linked(side));
        }
    }

    @Override
    public int palletTop(BlockState state) {
        return PALLET_TOP;
    }

    @Override
    public boolean holdsCrates(BlockState state) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return CargoPalletLogic.rotateLinks(super.rotate(state, rotation), state, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return CargoPalletLogic.mirrorLinks(super.mirror(state, mirror), state, mirror);
    }

    // the wrench links it like any pallet instead of turning it
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return CargoPalletLogic.wrenchLink(state, context);
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        return CargoPalletItem.takeOff(state, context);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos position, BlockState state) {
        return new ItemStack(deck());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos position, BlockState state) {
        return new CargoPalletBlockEntity(position, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos position,
        Player player, InteractionHand hand, BlockHitResult hit) {
        return CargoPalletLogic.addPackage(stack, level, position);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
        BlockHitResult hit) {
        return CargoPalletLogic.takePackage(level, position, player);
    }

    // Create removes the block entity first when it takes the deck onto a contraption, so this only drops when mined
    // or when the pallet is taken off
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos position, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            CargoPalletLogic.dropPackages(level, position);
        }

        super.onRemove(state, level, position, newState, movedByPiston);
    }
}
