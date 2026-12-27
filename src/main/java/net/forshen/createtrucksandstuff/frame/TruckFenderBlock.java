package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A truck fender over the tyres, placed beside the truck frame. Like a fence it joins its neighbours: fenders in a row
 * along their axis make one long fender. The Truck Fender stays inside its block: one with a fender on one side only is
 * the end of the row and curves down from that fender past the tyre, the others are a flat plate. The Half Block and
 * Full Block shape their open ends inside the block itself.
 */
public class TruckFenderBlock extends JoinedRowBlock {
    public static final MapCodec<TruckFenderBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.BOOL.fieldOf("end_pieces").forGetter(block -> block.endPieces), propertiesCodec())
        .apply(instance, (endPieces, properties) -> new TruckFenderBlock(properties, endPieces)));

    private static final VoxelShape PLATE_Z = box(1, 14, 0, 15, 16, 16);
    private static final VoxelShape PLATE_X = box(0, 14, 1, 16, 16, 15);
    // an end piece: the slope and leg in the half next to the fender it joins
    private static final VoxelShape END_JOINED_NORTH = box(1, 0, 0, 15, 16, 9);
    private static final VoxelShape END_JOINED_SOUTH = box(1, 0, 7, 15, 16, 16);
    private static final VoxelShape END_JOINED_EAST = box(7, 0, 1, 16, 16, 15);
    private static final VoxelShape END_JOINED_WEST = box(0, 0, 1, 9, 16, 15);

    /** Whether a fender joined on one side only is a sloped end piece (the Truck Fender) instead of a plate. */
    private final boolean endPieces;

    public TruckFenderBlock(Properties properties, boolean endPieces) {
        super(properties);
        this.endPieces = endPieces;
    }

    @Override
    protected MapCodec<TruckFenderBlock> codec() {
        return CODEC;
    }

    private boolean isEndPiece(BlockState state) {
        return endPieces && state.getValue(JOINED_NORTH) != state.getValue(JOINED_SOUTH);
    }

    // an end piece only fills the half next to the fender it joins, so the nearest side would nearly always be that
    // fender's: its open end goes first
    @Override
    public List<Direction> growSides(BlockState state, BlockPos position, Vec3 hit) {
        if (!isEndPiece(state)) {
            return super.growSides(state, position, hit);
        }

        Direction modelNorth = AxisEnds.modelNorth(state.getValue(AXIS));
        Direction openEnd = state.getValue(JOINED_NORTH) ? modelNorth.getOpposite() : modelNorth;

        return List.of(openEnd, openEnd.getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        boolean axisX = state.getValue(AXIS) == Direction.Axis.X;
        boolean joinedNorth = state.getValue(JOINED_NORTH);

        if (!isEndPiece(state)) {
            return axisX ? PLATE_X : PLATE_Z;
        }

        if (axisX) {
            return joinedNorth ? END_JOINED_EAST : END_JOINED_WEST;
        }

        return joinedNorth ? END_JOINED_NORTH : END_JOINED_SOUTH;
    }
}
