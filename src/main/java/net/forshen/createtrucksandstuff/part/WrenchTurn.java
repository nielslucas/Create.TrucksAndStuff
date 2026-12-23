package net.forshen.createtrucksandstuff.part;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** What a wrench click on a truck part does once the part has chosen its next state. */
public final class WrenchTurn {
    private WrenchTurn() {
    }

    /** Puts the next state in place of the clicked block, with the wrench sound. */
    public static InteractionResult apply(UseOnContext context, BlockState next) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();

        level.setBlock(position, next, Block.UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }
}
