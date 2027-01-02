package net.forshen.mixincheck;

import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackShape;
import java.util.List;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.ground.RutProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

/** The mud blocks as the game sees them: this needs the registries, which the unit tests do not have. */
final class MudCheck {
    private MudCheck() {
    }

    static List<MixinCheck.Result> checkAll() {
        BlockState softMud = mud("soft_mud");
        BlockState deepMud = mud("deep_mud");
        BlockState softSlab = mud("soft_mud_slab");
        BlockState deepSlab = mud("deep_mud_slab");
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        return List.of(
            result("water does not wash Soft Mud away", softMud.blocksMotion()),
            result("water does not wash Deep Mud away", deepMud.blocksMotion()),
            result("you stand halfway in Soft Mud", standingHeight(softMud, air) == 0.5),
            result("you sink through Deep Mud", standingHeight(deepMud, air) == 0),
            result("Deep Mud under Deep Mud is solid", standingHeight(deepMud, deepMud) == 1),
            result("Soft Mud under Deep Mud is solid", standingHeight(softMud, deepMud) == 1),
            result("you sink through Deep Mud under Soft Mud", standingHeight(deepMud, softMud) == 0),
            result("water does not wash a mud slab away", softSlab.blocksMotion() && deepSlab.blocksMotion()),
            result("you stand halfway in a Soft Mud Slab", standingHeight(softSlab, air) == 0.25),
            result("you sink through a Deep Mud Slab", standingHeight(deepSlab, air) == 0),
            result("Deep Mud under a Deep Mud Slab is solid", standingHeight(deepMud, deepSlab) == 1),
            result("two Deep Mud Slabs are like Deep Mud", standingHeight(doubled(deepSlab), air) == 0),
            result("a truck sinks through a Soft Mud Slab", sinkDepth(dirt, softSlab, 3) == 0.5),
            result("a truck stops under a Deep Mud Slab on firm ground", sinkDepth(dirt, deepSlab, 3) == 0.5),
            result("a truck sinks on into Deep Mud under a slab", sinkDepth(deepMud, deepSlab, 3) == 0.75),
            result("two Deep Mud Slabs are as deep as Deep Mud", sinkDepth(doubled(deepSlab), air, 2) == 0.75),
            result("mud under a slab does not count", sinkDepth(deepMud, deepSlab, 2) == 0),
            result("mud under a Dirt Slab does not count", sinkDepth(softMud, mud("dirt_slab"), 2) == 0),
            result("mud under a road counts", sinkDepth(softMud, mud("dirt_wheel_ruts"), 2) == 0.5),
            result("mud under a steep road does not count", sinkDepth(softMud, steepRoad(), 2) == 0),
            result("you stand halfway in Soft Sand", standingHeight(mud("soft_sand"), air) == 0.5),
            result("you sink through Deep Sand", standingHeight(mud("deep_sand"), air) == 0),
            result("a truck sinks into Soft Sand", sinkDepth(mud("soft_sand"), air, 2) == 0.5),
            result("a truck sinks deeper into Deep Sand", sinkDepth(mud("deep_sand"), air, 2) == 0.75),
            result("a truck sinks through a Soft Sand Slab", sinkDepth(dirt, mud("soft_sand_slab"), 3) == 0.5),
            result("a Deep Sand Slab on Deep Sand is as deep", sinkDepth(mud("deep_sand"), mud("deep_sand_slab"), 3) == 0.75),
            result("sand ruts in sand", profile(mud("soft_sand")) == RutProfile.SAND),
            result("sand ruts in a slab of sand", profile(mud("deep_sand_slab")) == RutProfile.SAND),
            result("you stand halfway in Soft Snow", standingHeight(mud("soft_snow"), air) == 0.5),
            result("you sink through Deep Snow", standingHeight(mud("deep_snow"), air) == 0),
            result("a truck sinks into Soft Snow", sinkDepth(mud("soft_snow"), air, 2) == 0.5),
            result("a truck sinks deeper into Deep Snow", sinkDepth(mud("deep_snow"), air, 2) == 0.75),
            result("a truck sinks through a Soft Snow Slab", sinkDepth(dirt, mud("soft_snow_slab"), 3) == 0.5),
            result("a Deep Snow Slab on Deep Snow is as deep", sinkDepth(mud("deep_snow"), mud("deep_snow_slab"), 3) == 0.75),
            result("snow ruts in snow", profile(mud("soft_snow")) == RutProfile.SNOW),
            result("snow ruts in a slab of snow", profile(mud("deep_snow_slab")) == RutProfile.SNOW),
            result("Minecraft's Snow Block stays firm", sinkDepth(Blocks.SNOW_BLOCK.defaultBlockState(), air, 2) == 0),
            result("mud ruts in mud", profile(softMud) == RutProfile.MUD),
            result("Minecraft's sand stays firm", sinkDepth(Blocks.SAND.defaultBlockState(), air, 2) == 0),
            result("you walk on top of Soft Dirt", standingHeight(mud("soft_dirt"), air) == 1),
            result("you walk on top of a Soft Grass Slab", standingHeight(mud("soft_grass_slab"), air) == 0.5),
            result("a truck sinks a little into Soft Dirt", sinkDepth(mud("soft_dirt"), air, 2) == 0.125),
            result("a truck sinks as little into a Soft Grass Slab", sinkDepth(dirt, mud("soft_grass_slab"), 3) == 0.125),
            result("Minecraft's dirt stays firm", sinkDepth(dirt, air, 2) == 0),
            result("a slab's top is not at the top of its block", sinkDepth(dirt, softSlab, 4) == 0));
    }

    private static BlockState mud(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create_trucksandstuff", name))
            .defaultBlockState();
    }

    private static BlockState doubled(BlockState slab) {
        return slab.setValue(SlabBlock.TYPE, SlabType.DOUBLE);
    }

    private static BlockState steepRoad() {
        return mud("dirt_wheel_ruts").setValue(TrackBlock.SHAPE, TrackShape.AN);
    }

    /** How deep a truck sinks into the mud whose top is at this height, in half blocks. */
    private static double sinkDepth(BlockState lower, BlockState upper, int halfY) {
        return RoadGround.sinkDepth(new TwoBlocks(lower, upper), 0, halfY, 0);
    }

    private static RutProfile profile(BlockState state) {
        return RoadGround.rutProfile(state);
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
