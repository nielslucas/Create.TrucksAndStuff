package net.forshen.createtrucksandstuff.machine;

import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Holds the items for the machine two blocks above it. Works like Create's Basin, but takes no fluids. */
public class MachineTableBlock extends BasinBlock {
    /** The legs and the top; every table has something of its own below the top. */
    public static final VoxelShape FRAME = Shapes.or(box(0, 9, 0, 16, 13, 16), box(1, 0, 1, 4, 9, 4),
        box(12, 0, 1, 15, 9, 4), box(1, 0, 12, 4, 9, 15), box(12, 0, 12, 15, 9, 15));

    private final Supplier<? extends Block> machine;
    private final Supplier<? extends BlockEntityType<? extends BasinBlockEntity>> blockEntityType;
    private final VoxelShape shape;

    public MachineTableBlock(Properties properties, Supplier<? extends Block> machine,
                             Supplier<? extends BlockEntityType<? extends BasinBlockEntity>> blockEntityType,
                             VoxelShape shape) {
        super(properties);

        this.machine = machine;
        this.blockEntityType = blockEntityType;
        this.shape = shape;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos position) {
        return super.canSurvive(state, level, position) && !level.getBlockState(position.above()).is(machine.get());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return shape;
    }

    @Override
    public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos position) {
        return Shapes.empty();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos position,
                                        CollisionContext context) {
        return shape;
    }

    @Override
    public BlockEntityType<? extends BasinBlockEntity> getBlockEntityType() {
        return blockEntityType.get();
    }
}
