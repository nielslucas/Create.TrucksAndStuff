package net.forshen.mixincheck;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

/** The mud blocks as the game sees them: this needs the registries, which the unit tests do not have. */
final class MudCheck {
    private MudCheck() {
    }

    static List<MixinCheck.Result> checkAll() {
        BlockState softMud = mud("soft_mud");
        BlockState deepMud = mud("deep_mud");
        BlockState air = Blocks.AIR.defaultBlockState();

        return List.of(
            result("water does not wash Soft Mud away", softMud.blocksMotion()),
            result("water does not wash Deep Mud away", deepMud.blocksMotion()),
            result("you stand halfway in Soft Mud", standingHeight(softMud, air) == 0.5),
            result("you sink through Deep Mud", standingHeight(deepMud, air) == 0),
            result("Deep Mud under Deep Mud is solid", standingHeight(deepMud, deepMud) == 1),
            result("Soft Mud under Deep Mud is solid", standingHeight(softMud, deepMud) == 1),
            result("you sink through Deep Mud under Soft Mud", standingHeight(deepMud, softMud) == 0));
    }

    private static BlockState mud(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create_trucksandstuff", name))
            .defaultBlockState();
    }

    private static MixinCheck.Result result(String rule, boolean holds) {
        return new MixinCheck.Result("mud", rule, holds ? null : "does not hold");
    }

    /** How high you stand in a block that has another one on top. */
    private static double standingHeight(BlockState state, BlockState above) {
        BlockGetter level = new TwoBlocks(state, above);

        return Math.max(0, state.getCollisionShape(level, BlockPos.ZERO).max(Direction.Axis.Y));
    }

    private record TwoBlocks(BlockState lower, BlockState upper) implements BlockGetter {
        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos position) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos position) {
            return position.getY() == 0 ? lower : upper;
        }

        @Override
        public FluidState getFluidState(BlockPos position) {
            return getBlockState(position).getFluidState();
        }

        @Override
        public int getHeight() {
            return 2;
        }

        @Override
        public int getMinBuildHeight() {
            return 0;
        }
    }
}
