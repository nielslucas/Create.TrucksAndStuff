package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A piece of steel deck with one corner cut off diagonally, for the front corners of a trailer's raised deck. Like the
 * deck it lies in the bottom or the top half of its block. The cut corner lies between {@link #FACING} and the side
 * clockwise of it (facing north: the north-east corner); the two straight sides meet the deck next to it, the cut edge
 * has the side beam with the reflector stripe.
 */
public class TruckSteelDeckCornerBlock extends Block implements IWrenchable, DeckJoint {
    public static final MapCodec<TruckSteelDeckCornerBlock> CODEC = simpleCodec(TruckSteelDeckCornerBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;

    private static final Map<Half, Map<Direction, VoxelShape>> SHAPES = new EnumMap<>(Half.class);

    static {
        for (Half half : Half.values()) {
            Map<Direction, VoxelShape> byFacing = new EnumMap<>(Direction.class);
            double bottom = half == Half.TOP ? 12 : 0;

            for (Direction facing : Direction.Plane.HORIZONTAL) {
                // drawn for north (the triangle with z >= x stays): four 4 px strips stepping along the cut
                byFacing.put(facing, DeckShapes.turned(quarterTurnsFromNorth(facing),
                    new double[] {0, bottom, 0, 4, bottom + 4, 16},
                    new double[] {4, bottom, 4, 8, bottom + 4, 16},
                    new double[] {8, bottom, 8, 12, bottom + 4, 16},
                    new double[] {12, bottom, 12, 16, bottom + 4, 16}));
            }

            SHAPES.put(half, byFacing);
        }
    }

    public TruckSteelDeckCornerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HALF, Half.BOTTOM));
    }

    private static int quarterTurnsFromNorth(Direction facing) {
        return Math.floorMod(facing.get2DDataValue() - Direction.NORTH.get2DDataValue(), 4);
    }

    @Override
    protected MapCodec<TruckSteelDeckCornerBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF);
    }

    /** The straight sides go against the decks next to it, the cut toward the open sides; see {@link CutCorner}. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos position = context.getClickedPos();
        Vec3 click = context.getClickLocation();
        Direction clickedFace = context.getClickedFace();
        Half half = TruckFlatbedBlock.placementHalf(context, position);
        Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        boolean[] decksBeside = new boolean[sides.length];

        for (int index = 0; index < sides.length; index++) {
            decksBeside[index] = isDeck(context.getLevel().getBlockState(position.relative(sides[index])), sides[index], half);
        }

        CutCorner.Corner corner = CutCorner.choose(click.x - position.getX(), click.z - position.getZ(),
            clickedFace.getStepX(), clickedFace.getStepZ(), decksBeside);

        return defaultBlockState().setValue(HALF, half).setValue(FACING, facingOfCutCorner(corner.east(), corner.south()));
    }

    // a deck at this height that this corner's straight side would run on into
    private static boolean isDeck(BlockState neighbourState, Direction side, Half half) {
        if (neighbourState.getBlock() instanceof DeckJoint joint) {
            return joint.meetsDeck(neighbourState, side.getOpposite(), half);
        }

        return neighbourState.getBlock() instanceof TruckFlatbedBlock && neighbourState.getValue(TruckFlatbedBlock.HALF) == half;
    }

    private static Direction facingOfCutCorner(boolean east, boolean south) {
        if (south) {
            return east ? Direction.EAST : Direction.SOUTH;
        }

        return east ? Direction.NORTH : Direction.WEST;
    }

    @Override
    public boolean meetsDeck(BlockState state, Direction side, Half half) {
        Direction facing = state.getValue(FACING);

        return half == state.getValue(HALF) && (side == facing.getOpposite() || side == facing.getCounterClockWise());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPES.get(state.getValue(HALF)).get(state.getValue(FACING));
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();

        level.setBlock(position, rotate(state, Rotation.CLOCKWISE_90), Block.UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /** The mirrored cut corner lies between the two mirrored sides; the facing is the one of them with the other clockwise. */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction first = mirror.mirror(state.getValue(FACING));
        Direction second = mirror.mirror(state.getValue(FACING).getClockWise());

        return state.setValue(FACING, first.getClockWise() == second ? first : second);
    }
}
