package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.ITrackBlock;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import com.simibubi.create.foundation.utility.CreateLang;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Puts a truck axle on road track with a Truck Casing. Follows the casing half of Create's
 * {@code StationBlockEntity#trackClicked}, which only accepts Train Casing, for every station whose assembly area
 * holds the clicked track.
 */
public final class TruckCasingPlacement {
    private TruckCasingPlacement() {
    }

    /** Returns true when an axle was placed (and the casing used up). */
    public static boolean tryPlace(Level level, Player player, InteractionHand hand, ITrackBlock track,
                                   BlockState trackState, BlockPos trackPos) {
        for (Map.Entry<BlockPos, BoundingBox> entry : StationBlockEntity.assemblyAreas.get(level).entrySet()) {
            if (!entry.getValue().isInside(trackPos)) {
                continue;
            }

            if (!(level.getBlockEntity(entry.getKey()) instanceof StationBlockEntity station)) {
                continue;
            }

            if (place(level, player, hand, track, trackState, trackPos, station)) {
                return true;
            }
        }

        return false;
    }

    private static boolean place(Level level, Player player, InteractionHand hand, ITrackBlock track,
                                 BlockState trackState, BlockPos trackPos, StationBlockEntity station) {
        station.refreshAssemblyInfo();
        BoundingBox area = StationBlockEntity.assemblyAreas.get(level).get(station.getBlockPos());

        if (area == null || !area.isInside(trackPos)) {
            return false;
        }

        int bogeyOffset = trackPos.distManhattan(station.edgePoint.getGlobalPosition()) - 1;

        if (!station.isValidBogeyOffset(bogeyOffset)) {
            return false;
        }

        BlockPos targetPos = trackPos.offset(BlockPos.containing(track.getUpNormal(level, trackPos, trackState)));

        if (level.getBlockState(targetPos).getDestroySpeed(level, targetPos) == -1) {
            return false;
        }

        level.destroyBlock(targetPos, true);

        BlockState bogeyAnchor = ProperWaterloggedBlock.withWater(level,
            track.getBogeyAnchor(level, trackPos, trackState), trackPos);

        level.setBlock(targetPos, bogeyAnchor, Block.UPDATE_ALL);
        player.displayClientMessage(CreateLang.translateDirect("train_assembly.bogey_created"), true);

        SoundType soundType = bogeyAnchor.getBlock().getSoundType(trackState, level, trackPos, player);

        level.playSound(null, trackPos, soundType.getPlaceSound(), SoundSource.BLOCKS,
            (soundType.getVolume() + 1.0F) / 2.0F, soundType.getPitch() * 0.8F);

        if (player.isCreative()) {
            return true;
        }

        ItemStack casing = player.getItemInHand(hand);

        casing.shrink(1);

        if (casing.isEmpty()) {
            player.setItemInHand(hand, ItemStack.EMPTY);
        }

        return true;
    }
}
