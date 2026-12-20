package net.forshen.createtrucksandstuff.cargo;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.function.Supplier;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Side;
import net.forshen.createtrucksandstuff.frame.TruckFlatbedBlock;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Truck Flatbed or Truck Steel Deck in the bottom half of its block with a Cargo Pallet on its plate. It is still that
 * deck to its neighbours, and a Cargo Pallet to the pallets around it. It has no item: a Cargo Pallet used on the deck
 * turns the deck into it.
 */
public class PalletFlatbedBlock extends TruckFlatbedBlock implements EntityBlock, IWrenchable, CargoPalletHolder, PalletDeck {
    private static final int PALLET_TOP = 6;
    // the plate (0-4 px) and the pallet on it
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, PALLET_TOP, 16);

    private final Supplier<? extends Block> deck;

    public PalletFlatbedBlock(Properties properties, Supplier<? extends Block> deck) {
        super(properties);
        this.deck = deck;
        registerDefaultState(CargoPalletLogic.unlinked(defaultBlockState()));
    }

    @Override
    public Block deck() {
        return deck.get();
    }

    @Override
    public BlockState deckState(BlockState twin) {
        return deck().defaultBlockState()
            .setValue(HALF, twin.getValue(HALF))
            .setValue(AXIS, twin.getValue(AXIS))
            .setValue(NORTH, twin.getValue(NORTH))
            .setValue(EAST, twin.getValue(EAST))
            .setValue(SOUTH, twin.getValue(SOUTH))
            .setValue(WEST, twin.getValue(WEST));
    }

    @Override
    public BlockState twinState(BlockState deck) {
        return defaultBlockState()
            .setValue(HALF, deck.getValue(HALF))
            .setValue(AXIS, deck.getValue(AXIS))
            .setValue(NORTH, deck.getValue(NORTH))
            .setValue(EAST, deck.getValue(EAST))
            .setValue(SOUTH, deck.getValue(SOUTH))
            .setValue(WEST, deck.getValue(WEST));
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
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return CargoPalletLogic.rotateLinks(super.rotate(state, rotation), state, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return CargoPalletLogic.mirrorLinks(super.mirror(state, mirror), state, mirror);
    }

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
        return CargoPalletLogic.shape(SHAPE, level, position, PALLET_TOP);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPE;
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
