package net.forshen.createtrucksandstuff.cargo;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.contraption.storage.SyncedMountedStorage;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorageType;
import com.simibubi.create.api.contraption.storage.item.WrapperMountedItemStorage;
import com.simibubi.create.content.contraptions.Contraption;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/**
 * A Cargo Pallet's packages while it rides on a truck or train, like Create's Depot: the train's Postbox exchange puts
 * packages in and takes them out, and every change is synced to the client, whose copy of the pallet then draws the new
 * load.
 */
public class CargoPalletMountedStorage extends WrapperMountedItemStorage<PackageSlots> implements SyncedMountedStorage {
    public static final MapCodec<CargoPalletMountedStorage> CODEC = ItemStack.OPTIONAL_CODEC.listOf()
        .xmap(CargoPalletMountedStorage::new, CargoPalletMountedStorage::stacks)
        .fieldOf("items");

    private boolean dirty;

    private CargoPalletMountedStorage(List<ItemStack> stacks) {
        super(CargoPallets.CARGO_PALLET_STORAGE.get(), new PackageSlots());

        for (int slot = 0; slot < Math.min(stacks.size(), wrapped.getSlots()); slot++) {
            wrapped.setStackInSlot(slot, stacks.get(slot));
        }

        wrapped.onChange = () -> dirty = true;
    }

    static CargoPalletMountedStorage of(CargoPalletBlockEntity pallet) {
        return new CargoPalletMountedStorage(copy(pallet.slots));
    }

    /**
     * A copy for the client, which only draws how many packages there are: every package without its contents, so a
     * truck full of them still fits in Create's sync packet.
     */
    public CargoPalletMountedStorage forClient() {
        List<ItemStack> stacks = new ArrayList<>();

        for (int slot = 0; slot < wrapped.getSlots(); slot++) {
            ItemStack stack = wrapped.getStackInSlot(slot);

            stacks.add(stack.isEmpty() ? ItemStack.EMPTY : new ItemStack(stack.getItem()));
        }

        return new CargoPalletMountedStorage(stacks);
    }

    int count() {
        return wrapped.count();
    }

    // the last package here into the first empty slot of the other pallet; nothing when there is none or no room
    void moveOneTo(CargoPalletMountedStorage other) {
        for (int slot = wrapped.getSlots() - 1; slot >= 0; slot--) {
            ItemStack stack = wrapped.getStackInSlot(slot);

            if (stack.isEmpty()) {
                continue;
            }

            if (ItemHandlerHelper.insertItem(other.wrapped, stack.copy(), false).isEmpty()) {
                wrapped.setStackInSlot(slot, ItemStack.EMPTY);
            }

            return;
        }
    }

    private List<ItemStack> stacks() {
        return copy(wrapped);
    }

    private static List<ItemStack> copy(PackageSlots slots) {
        List<ItemStack> stacks = new ArrayList<>();

        for (int slot = 0; slot < slots.getSlots(); slot++) {
            stacks.add(slots.getStackInSlot(slot).copy());
        }

        return stacks;
    }

    // every slot, the empty ones too: the placed block entity still holds what it had when it was assembled
    @Override
    public void unmount(Level level, BlockState state, BlockPos position, @Nullable BlockEntity blockEntity) {
        if (!(blockEntity instanceof CargoPalletBlockEntity pallet)) {
            return;
        }

        for (int slot = 0; slot < wrapped.getSlots(); slot++) {
            pallet.slots.setStackInSlot(slot, wrapped.getStackInSlot(slot).copy());
        }
    }

    // no hand interaction while it rides: the Postbox loads and unloads it
    @Override
    public boolean handleInteraction(ServerPlayer player, Contraption contraption, StructureBlockInfo info) {
        return false;
    }

    @Override
    public boolean isDirty() {
        return dirty;
    }

    @Override
    public void markClean() {
        dirty = false;
    }

    // the client builds its copy of the pallet lazily, and again after a block change, from the block data captured at
    // assembly: the count goes into that data too, or a train loaded out of sight would come back showing its old load
    @Override
    public void afterSync(Contraption contraption, BlockPos localPosition) {
        StructureBlockInfo info = contraption.getBlocks().get(localPosition);

        if (info != null && info.nbt() != null) {
            info.nbt().putInt(CargoPalletBlockEntity.COUNT, wrapped.count());
        }

        if (contraption.getBlockEntityClientSide(localPosition) instanceof CargoPalletBlockEntity pallet) {
            pallet.setClientCount(wrapped.count());
        }
    }

    /** Mounts every Cargo Pallet as this storage when a contraption is assembled. */
    public static final class Type extends MountedItemStorageType<CargoPalletMountedStorage> {
        public Type() {
            super(CargoPalletMountedStorage.CODEC);
        }

        @Override
        @Nullable
        public CargoPalletMountedStorage mount(Level level, BlockState state, BlockPos position, @Nullable BlockEntity blockEntity) {
            return blockEntity instanceof CargoPalletBlockEntity pallet ? of(pallet) : null;
        }
    }
}
