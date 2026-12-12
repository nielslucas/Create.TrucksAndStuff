package net.forshen.createtrucksandstuff.bogey;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlockEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Keeps Create's wrench switching Create's rail bogey between small and large. Once our truck styles exist, Create's
 * bogey takes every wrench click for its style cycle and puts the wrench on cooldown, even when the style has nothing
 * to cycle to, so the wrench's own rotate action (which swaps the size) never runs. For such a bogey the block's
 * click is skipped, which is what Create did before any second style existed. The truck bogey is not skipped: its
 * block opens the axle screen.
 */
public final class RailBogeyWrench {
    private RailBogeyWrench() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RailBogeyWrench::onRightClickBlock);
    }

    /** True when the click should go straight to the wrench, past the bogey's style cycle. */
    static boolean skipsStyleCycle(boolean sneaking, boolean holdingWrench, boolean onBogey, boolean onTruckBogey,
                                    int stylesInCycleGroup) {
        return !sneaking && holdingWrench && onBogey && !onTruckBogey && stylesInCycleGroup <= 1;
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        boolean onBogey = event.getLevel().getBlockState(event.getPos()).getBlock() instanceof AbstractBogeyBlock<?>;
        boolean onTruckBogey = event.getLevel().getBlockState(event.getPos()).getBlock() instanceof TruckBogeyBlock;

        if (!onBogey || !(event.getLevel().getBlockEntity(event.getPos()) instanceof AbstractBogeyBlockEntity bogey)) {
            return;
        }

        boolean sneaking = event.getEntity().isShiftKeyDown();
        boolean holdingWrench = AllItems.WRENCH.isIn(event.getItemStack());
        int stylesInCycleGroup = bogey.getStyle().getCycleGroup().size();

        if (!skipsStyleCycle(sneaking, holdingWrench, true, onTruckBogey, stylesInCycleGroup)) {
            return;
        }

        event.setUseBlock(TriState.FALSE);
    }
}
