package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A bull bar: a chrome tube frame in front of the grille. It places, joins, turns and mirrors like the grille, so bull
 * bars next to each other make one frame with tubes only around the outside. The frame stands 2 px off the block behind
 * it, held by short struts on its corners when something stands there. The wrench switches one block at a time between
 * tall and low, with or without the thick bumper bar along its bottom.
 */
public class TruckBullBarBlock extends TruckGrilleBlock implements IWrenchable {
    public static final MapCodec<TruckBullBarBlock> CODEC = simpleCodec(TruckBullBarBlock::new);
    /** Only the lower half has tubes. */
    public static final BooleanProperty LOW = BooleanProperty.create("low");
    /** The thick bumper bar along the bottom of the bottom row. */
    public static final BooleanProperty BUMPER = BooleanProperty.create("bumper");
    /** What stands behind the bar: the struts on the frame's corners reach it. */
    public static final EnumProperty<BullBarMount> MOUNT = EnumProperty.create("mount", BullBarMount.class);

    // the tubes at the back of the block, 2 px off the block behind it, and the bumper bar that runs back to it
    private static final Map<Direction, VoxelShape> TALL_SHAPES = turnedShapes(0, 0, 12, 16, 16, 14);
    private static final Map<Direction, VoxelShape> LOW_SHAPES = turnedShapes(0, 0, 12, 16, 8, 14);
    private static final Map<Direction, VoxelShape> BUMPER_SHAPES = turnedShapes(0, 0, 9, 16, 4, 16);

    public TruckBullBarBlock(Properties properties) {
        super(properties);
        registerDefaultState(withStyle(defaultBlockState(), BullBarStyle.STANDARD).setValue(MOUNT, BullBarMount.NONE));
    }

    @Override
    protected MapCodec<TruckBullBarBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LOW, BUMPER, MOUNT);
    }

    public static BullBarStyle style(BlockState state) {
        return new BullBarStyle(state.getValue(LOW), state.getValue(BUMPER));
    }

    public static BlockState withStyle(BlockState state, BullBarStyle style) {
        return state.setValue(LOW, style.low()).setValue(BUMPER, style.bumper());
    }

    /**
     * Placed like the grille, with struts to what stands behind it, and in the style of the bar it joins, so a bar made
     * wider keeps its look.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState placed = super.getStateForPlacement(context);
        BlockPos position = context.getClickedPos();
        LevelReader level = context.getLevel();
        BlockState state = placed.setValue(MOUNT, mount(placed, level, position));

        for (BlockPos neighbour : joinedNeighbours(state, position)) {
            BlockState neighbourState = level.getBlockState(neighbour);

            if (neighbourState.getBlock() instanceof TruckBullBarBlock) {
                return withStyle(state, style(neighbourState));
            }
        }

        return state;
    }

    /** Switches this block, and only this one, to the next style. Sneak-wrench picks it up, Create's default. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();

        level.setBlock(position, withStyle(state, style(state).next()), UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    /** Joins like the grille; a block placed or taken away behind the bar adds or removes its struts. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
        LevelAccessor level, BlockPos position, BlockPos neighbourPosition) {
        BlockState updated = super.updateShape(state, direction, neighbourState, level, position, neighbourPosition);

        if (direction != state.getValue(FACING).getOpposite()) {
            return updated;
        }

        return updated.setValue(MOUNT, mount(updated, level, position));
    }

    /**
     * A Truck Grille panel looking the same way sits at the back of the block behind, so the struts run through to it;
     * any other block with a full face towards the bar gets short struts.
     */
    private static BullBarMount mount(BlockState state, BlockGetter level, BlockPos position) {
        Direction facing = state.getValue(FACING);
        BlockPos behind = position.relative(facing.getOpposite());
        BlockState behindState = level.getBlockState(behind);

        if (behindState.is(TruckFrames.TRUCK_GRILLE.get()) && behindState.getValue(FACING) == facing) {
            return BullBarMount.PANEL;
        }

        if (behindState.isFaceSturdy(level, behind, facing)) {
            return BullBarMount.BLOCK;
        }

        return BullBarMount.NONE;
    }

    /** The positions on the sides this block joins: below, left, right and above, in that order. */
    private static List<BlockPos> joinedNeighbours(BlockState state, BlockPos position) {
        GrilleSides sides = sides(state);
        Direction left = leftOf(state.getValue(FACING));
        List<BlockPos> neighbours = new ArrayList<>();

        if (sides.down()) {
            neighbours.add(position.below());
        }

        if (sides.left()) {
            neighbours.add(position.relative(left));
        }

        if (sides.right()) {
            neighbours.add(position.relative(left.getOpposite()));
        }

        if (sides.up()) {
            neighbours.add(position.above());
        }

        return neighbours;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        VoxelShape tubes = state.getValue(LOW) ? LOW_SHAPES.get(facing) : TALL_SHAPES.get(facing);

        if (!state.getValue(BUMPER) || state.getValue(DOWN)) {
            return tubes;
        }

        return Shapes.or(tubes, BUMPER_SHAPES.get(facing));
    }

    /**
     * A box drawn facing north, turned to each horizontal facing the way the blockstate turns the models (y 90 for
     * east, 180 for south, 270 for west).
     */
    private static Map<Direction, VoxelShape> turnedShapes(double fromX, double fromY, double fromZ, double toX,
        double toY, double toZ) {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

        shapes.put(Direction.NORTH, box(fromX, fromY, fromZ, toX, toY, toZ));
        shapes.put(Direction.EAST, box(16 - toZ, fromY, fromX, 16 - fromZ, toY, toX));
        shapes.put(Direction.SOUTH, box(16 - toX, fromY, 16 - toZ, 16 - fromX, toY, 16 - fromZ));
        shapes.put(Direction.WEST, box(fromZ, fromY, 16 - toX, toZ, toY, 16 - fromX));

        return shapes;
    }
}
