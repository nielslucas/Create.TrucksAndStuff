package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.SimpleBlockMovingInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/**
 * Opens and closes a Truck Cab Door on a moving truck: both halves together, like Create's DoorMovingInteraction, but
 * with the iron door sounds of the cab door instead of Create's wooden ones.
 */
public class TruckCabDoorMovingInteraction extends SimpleBlockMovingInteraction {
    @Override
    protected BlockState handle(Player player, Contraption contraption, BlockPos position, BlockState currentState) {
        BlockPos otherHalf = currentState.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? position.above() : position.below();
        StructureBlockInfo otherInfo = contraption.getBlocks().get(otherHalf);
        BlockState toggled = currentState.cycle(DoorBlock.OPEN);

        if (otherInfo != null && otherInfo.state().hasProperty(DoorBlock.OPEN)) {
            setContraptionBlockData(contraption.entity, otherHalf,
                new StructureBlockInfo(otherInfo.pos(), otherInfo.state().cycle(DoorBlock.OPEN), otherInfo.nbt()));
        }

        if (player == null) {
            return toggled;
        }

        float pitch = player.level().random.nextFloat() * 0.1F + 0.9F;

        playSound(player, toggled.getValue(DoorBlock.OPEN) ? TruckCabDoorBlock.TRUCK_STEEL.doorOpen()
            : TruckCabDoorBlock.TRUCK_STEEL.doorClose(), pitch);

        return toggled;
    }

    // an open door no longer blocks the way
    @Override
    protected boolean updateColliders() {
        return true;
    }
}
