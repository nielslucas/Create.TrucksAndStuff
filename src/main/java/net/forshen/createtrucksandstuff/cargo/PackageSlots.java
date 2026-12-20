package net.forshen.createtrucksandstuff.cargo;

import com.simibubi.create.content.logistics.box.PackageItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/** The 27 slots of a Cargo Pallet: one Create package in each, nothing else. */
public class PackageSlots extends ItemStackHandler {
    public static final int SLOTS = CratePlan.PACKAGES_PER_PALLET;

    // what runs after a slot changed: the block entity saves and tells the client, the mounted storage syncs
    Runnable onChange = () -> {};

    public PackageSlots() {
        super(SLOTS);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return PackageItem.isPackage(stack);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChange.run();
    }

    public int count() {
        int count = 0;

        for (int slot = 0; slot < getSlots(); slot++) {
            if (!getStackInSlot(slot).isEmpty()) {
                count++;
            }
        }

        return count;
    }
}
