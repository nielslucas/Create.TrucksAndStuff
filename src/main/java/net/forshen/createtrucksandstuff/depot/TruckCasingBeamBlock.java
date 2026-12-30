package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import net.forshen.createtrucksandstuff.part.WrenchTurn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A lying beam of truck casing, half as high and half as wide as a block. One block holds up to four, two in its lower
 * and two in its upper half: three make a stair, four a full block. The wrench turns a single beam to the next side.
 * <p>
 * Where two rows of beams meet, the beam in the corner takes a corner shape, the way the top of a stair does.
 */
public class TruckCasingBeamBlock extends Block implements IWrenchable, SimpleWaterloggedBlock, SpecialBlockItemRequirement {
    public static final EnumProperty<BeamLayer> BOTTOM = EnumProperty.create("bottom", BeamLayer.class);
    public static final EnumProperty<BeamLayer> TOP = EnumProperty.create("top", BeamLayer.class);
    private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    // half a beam: a point this far past the clicked face lies in the middle of the beam to place
    private static final double HALF_BEAM = 0.25;
    // one shape per combination of filled eighths
    private static final VoxelShape[] SHAPES = buildShapes();

    public TruckCasingBeamBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BOTTOM, BeamLayer.NORTH).setValue(TOP, BeamLayer.NONE)
            .setValue(WATERLOGGED, false));
    }

    /** The eighths of the block that its beams fill, see {@link BeamCells}. */
    static int cells(BlockState state) {
        return BeamCells.of(state.getValue(BOTTOM).cells, state.getValue(TOP).cells);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BOTTOM, TOP, WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPES[cells(state)];
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return !isFullBlock(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                     BlockPos position, BlockPos neighbourPosition) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(position, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return direction.getAxis().isHorizontal() ? withCorners(state, level, position) : state;
    }

    // another beam goes into this block when the spot it would take is free
    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(asItem())) {
            return false;
        }

        Vec3 spot = spotToFill(context);

        if (!isInsideBlock(spot)) {
            return false;
        }

        return !BeamCells.contains(cells(state), BeamCells.half(spot.x), BeamCells.half(spot.y), BeamCells.half(spot.z));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        BlockState current = level.getBlockState(position);
        Vec3 spot = spotToFill(context);
        EnumProperty<BeamLayer> half = halfAt(spot.y);
        BlockState before = current.is(this) ? current : defaultBlockState().setValue(BOTTOM, BeamLayer.NONE)
            .setValue(WATERLOGGED, level.getFluidState(position).getType() == Fluids.WATER);
        BeamLayer filled = before.getValue(half) == BeamLayer.NONE
            ? BeamLayer.of(sideFor(context, before, half, spot), StairsShape.STRAIGHT) : BeamLayer.FULL;
        BlockState placed = withCorners(before.setValue(half, filled), level, position);

        return isFullBlock(placed) ? placed.setValue(WATERLOGGED, false) : placed;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        // the clicked face belongs to the beam behind it
        double clickedHeight = context.getClickLocation().y - position.getY() - context.getClickedFace().getStepY() * HALF_BEAM;
        EnumProperty<BeamLayer> clickedHalf = halfAt(clickedHeight);
        EnumProperty<BeamLayer> half = state.getValue(clickedHalf).isSingle() ? clickedHalf : otherHalf(clickedHalf);
        BeamLayer beam = state.getValue(half);

        if (!beam.isSingle()) {
            return InteractionResult.PASS;
        }

        BlockState turned = state.setValue(half, BeamLayer.of(beam.side.getClockWise(), StairsShape.STRAIGHT));

        return WrenchTurn.apply(context, withCorners(turned, level, position));
    }

    // a truck turns its blocks with it, so the beams turn too
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BOTTOM, rotated(state.getValue(BOTTOM), rotation))
            .setValue(TOP, rotated(state.getValue(TOP), rotation));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(BOTTOM, mirrored(state.getValue(BOTTOM), mirror))
            .setValue(TOP, mirrored(state.getValue(TOP), mirror));
    }

    // the Schematicannon needs every beam in the block
    @Override
    public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
        int beams = state.getValue(BOTTOM).beams() + state.getValue(TOP).beams();

        return new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, new ItemStack(asItem(), beams));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos position, BlockState state, FluidState fluid) {
        return !isFullBlock(state) && SimpleWaterloggedBlock.super.placeLiquid(level, position, state, fluid);
    }

    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos position, BlockState state, Fluid fluid) {
        return !isFullBlock(state) && SimpleWaterloggedBlock.super.canPlaceLiquid(player, level, position, state, fluid);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.WATER && state.getFluidState().is(FluidTags.WATER);
    }

    private static boolean isFullBlock(BlockState state) {
        return cells(state) == BeamCells.FULL_BLOCK;
    }

    private static EnumProperty<BeamLayer> halfAt(double height) {
        return BeamCells.half(height) == 0 ? BOTTOM : TOP;
    }

    private static EnumProperty<BeamLayer> otherHalf(EnumProperty<BeamLayer> half) {
        return half == BOTTOM ? TOP : BOTTOM;
    }

    // the middle of the beam to place, seen from the block it goes into: outside 0 to 1 it belongs to the next block
    private static Vec3 spotToFill(BlockPlaceContext context) {
        return context.getClickLocation().subtract(Vec3.atLowerCornerOf(context.getClickedPos()))
            .add(Vec3.atLowerCornerOf(context.getClickedFace().getNormal()).scale(HALF_BEAM));
    }

    private static boolean isInsideBlock(Vec3 spot) {
        return Mth.clamp(spot.x, 0, 1) == spot.x && Mth.clamp(spot.y, 0, 1) == spot.y && Mth.clamp(spot.z, 0, 1) == spot.z;
    }

    // the side for the first beam in a half: along the beam it is stacked on or the row it is added to, else the side
    // nearest to the click
    private static Direction sideFor(BlockPlaceContext context, BlockState before, EnumProperty<BeamLayer> half, Vec3 spot) {
        BeamLayer stackedOn = before.getValue(otherHalf(half));

        if (stackedOn.isSingle()) {
            return sideAlong(stackedOn, spot);
        }

        Direction face = context.getClickedFace();
        Direction nearest = Direction.getNearest(spot.x - 0.5, 0, spot.z - 0.5);

        if (context.replacingClickedOnBlock()) {
            return nearest;
        }

        BlockState clicked = context.getLevel().getBlockState(context.getClickedPos().relative(face.getOpposite()));

        if (!(clicked.getBlock() instanceof TruckCasingBeamBlock)) {
            return nearest;
        }

        if (face.getAxis() == Direction.Axis.X) {
            return BeamCells.half(spot.z) == 0 ? Direction.NORTH : Direction.SOUTH;
        }

        if (face.getAxis() == Direction.Axis.Z) {
            return BeamCells.half(spot.x) == 0 ? Direction.WEST : Direction.EAST;
        }

        BeamLayer touching = clicked.getValue(otherHalf(half));

        return touching.isSingle() ? sideAlong(touching, spot) : nearest;
    }

    // the same side when the spot is right above or below the beam, else the other side of the block
    private static Direction sideAlong(BeamLayer beam, Vec3 spot) {
        boolean inLine = BeamCells.contains(beam.cells, BeamCells.half(spot.x), 0, BeamCells.half(spot.z));

        return inLine ? beam.side : beam.side.getOpposite();
    }

    private static BlockState withCorners(BlockState state, BlockGetter level, BlockPos position) {
        return state.setValue(BOTTOM, withCorner(state.getValue(BOTTOM), BOTTOM, level, position))
            .setValue(TOP, withCorner(state.getValue(TOP), TOP, level, position));
    }

    // StairBlock's rule, with the side a beam lies against as the stair's facing: a beam across the row on the closed
    // side makes an outer corner, one on the open side an inner corner
    private static BeamLayer withCorner(BeamLayer beam, EnumProperty<BeamLayer> half, BlockGetter level, BlockPos position) {
        if (!beam.isSingle()) {
            return beam;
        }

        Direction side = beam.side;
        Direction behindSide = sideAt(level, position.relative(side), half);

        if (isAcross(behindSide, side) && sideAt(level, position.relative(behindSide.getOpposite()), half) != side) {
            return BeamLayer.of(side, behindSide == side.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT);
        }

        Direction inFrontSide = sideAt(level, position.relative(side.getOpposite()), half);

        if (isAcross(inFrontSide, side) && sideAt(level, position.relative(inFrontSide), half) != side) {
            return BeamLayer.of(side, inFrontSide == side.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT);
        }

        return BeamLayer.of(side, StairsShape.STRAIGHT);
    }

    private static boolean isAcross(@Nullable Direction otherSide, Direction side) {
        return otherSide != null && otherSide.getAxis() != side.getAxis();
    }

    // the side of the single beam in that half of the block, if there is one
    @Nullable
    private static Direction sideAt(BlockGetter level, BlockPos position, EnumProperty<BeamLayer> half) {
        BlockState state = level.getBlockState(position);

        return state.getBlock() instanceof TruckCasingBeamBlock ? state.getValue(half).side : null;
    }

    private static BeamLayer rotated(BeamLayer beam, Rotation rotation) {
        return beam.isSingle() ? BeamLayer.of(rotation.rotate(beam.side), beam.shape) : beam;
    }

    // a mirror turns a left corner into a right one
    private static BeamLayer mirrored(BeamLayer beam, Mirror mirror) {
        if (!beam.isSingle() || mirror == Mirror.NONE) {
            return beam;
        }

        StairsShape shape = switch (beam.shape) {
            case STRAIGHT -> StairsShape.STRAIGHT;
            case INNER_LEFT -> StairsShape.INNER_RIGHT;
            case INNER_RIGHT -> StairsShape.INNER_LEFT;
            case OUTER_LEFT -> StairsShape.OUTER_RIGHT;
            case OUTER_RIGHT -> StairsShape.OUTER_LEFT;
        };

        return BeamLayer.of(mirror.mirror(beam.side), shape);
    }

    private static VoxelShape[] buildShapes() {
        VoxelShape[] shapes = new VoxelShape[BeamCells.FULL_BLOCK + 1];

        for (int cells = 0; cells < shapes.length; cells++) {
            shapes[cells] = buildShape(cells);
        }

        return shapes;
    }

    private static VoxelShape buildShape(int cells) {
        VoxelShape shape = Shapes.empty();

        for (int cell = 0; cell < 8; cell++) {
            int x = cell & 1;
            int z = cell >> 1 & 1;
            int y = cell >> 2;

            if (!BeamCells.contains(cells, x, y, z)) {
                continue;
            }

            shape = Shapes.or(shape, Block.box(x * 8, y * 8, z * 8, x * 8 + 8, y * 8 + 8, z * 8 + 8));
        }

        return shape.optimize();
    }
}
