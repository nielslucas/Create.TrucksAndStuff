package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.ArrayList;
import java.util.Collection;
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
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A bull bar: a chrome tube frame in front of the grille. It places, joins, turns and mirrors like the grille, so bull
 * bars next to each other make one frame with tubes only around the outside. The wrench switches the whole bar between
 * tall and low, with or without the thick bumper bar along its bottom.
 */
public class TruckBullBarBlock extends TruckGrilleBlock implements IWrenchable {
    public static final MapCodec<TruckBullBarBlock> CODEC = simpleCodec(TruckBullBarBlock::new);
    /** Only the lower half has tubes. */
    public static final BooleanProperty LOW = BooleanProperty.create("low");
    /** The thick bumper bar along the bottom of the bottom row. */
    public static final BooleanProperty BUMPER = BooleanProperty.create("bumper");
    /** How many bull bars one wrench click switches at most. */
    private static final int GROUP_LIMIT = 256;

    // the tubes at the back of the block, right in front of the grille, and the deeper bumper bar
    private static final Map<Direction, VoxelShape> TALL_SHAPES = turnedShapes(0, 0, 12, 16, 16, 14);
    private static final Map<Direction, VoxelShape> LOW_SHAPES = turnedShapes(0, 0, 12, 16, 8, 14);
    private static final Map<Direction, VoxelShape> BUMPER_SHAPES = turnedShapes(0, 0, 9, 16, 4, 15);

    public TruckBullBarBlock(Properties properties) {
        super(properties);
        registerDefaultState(withStyle(defaultBlockState(), BullBarStyle.STANDARD));
    }

    @Override
    protected MapCodec<TruckBullBarBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LOW, BUMPER);
    }

    public static BullBarStyle style(BlockState state) {
        return new BullBarStyle(state.getValue(LOW), state.getValue(BUMPER));
    }

    public static BlockState withStyle(BlockState state, BullBarStyle style) {
        return state.setValue(LOW, style.low()).setValue(BUMPER, style.bumper());
    }

    /** Placed like the grille, and in the style of the bar it joins, so a bar made wider keeps its look. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        BlockPos position = context.getClickedPos();
        LevelReader level = context.getLevel();

        for (BlockPos neighbour : joinedNeighbours(state, position)) {
            BlockState neighbourState = level.getBlockState(neighbour);

            if (neighbourState.getBlock() instanceof TruckBullBarBlock) {
                return withStyle(state, style(neighbourState));
            }
        }

        return state;
    }

    /** Switches the whole bar to the next style. Sneak-wrench picks it up, Create's default. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        BullBarStyle next = style(state).next();

        for (BlockPos member : BullBarGroup.connected(position, bullBar -> joinedBullBars(level, bullBar), GROUP_LIMIT)) {
            level.setBlock(member, withStyle(level.getBlockState(member), next), UPDATE_ALL);
        }

        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    /** The bull bars this one joins, by its own sides. */
    private static Collection<BlockPos> joinedBullBars(BlockGetter level, BlockPos position) {
        BlockState state = level.getBlockState(position);

        if (!(state.getBlock() instanceof TruckBullBarBlock)) {
            return List.of();
        }

        return joinedNeighbours(state, position).stream()
            .filter(neighbour -> level.getBlockState(neighbour).getBlock() instanceof TruckBullBarBlock)
            .toList();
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
