package net.forshen.createtrucksandstuff.cargo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;

/**
 * A Cargo Pallet's 27 package slots. The client only gets how many packages there are: that is all its renderer draws
 * from, and packages carry their whole contents. Which sides it is linked toward is in the block state, so a truck turns
 * the links with it.
 */
public class CargoPalletBlockEntity extends BlockEntity {
    private static final String ITEMS = "Items";
    static final String COUNT = "Count";
    /** Where a truck's front is, put into its update tag by {@code ContraptionPalletTowerMixin}; only on a carriage. */
    public static final String ASSEMBLY_DIRECTION = "AssemblyDirection";

    public final PackageSlots slots = new PackageSlots();
    // the package count the renderer shows: from the update tag in the world, from the synced storage on a contraption
    private int clientCount;
    // on a truck or train: its assembly direction, so a tower of stacked pallets draws front stack first; null elsewhere
    @Nullable
    public Direction assemblyDirection;

    public CargoPalletBlockEntity(BlockPos position, BlockState state) {
        super(CargoPallets.CARGO_PALLET_ENTITY.get(), position, state);
        slots.onChange = this::changed;
    }

    public int clientCount() {
        return clientCount;
    }

    /** The package count on this side: the stored packages on the server, the synced count on the client. */
    public int count() {
        return level != null && level.isClientSide ? clientCount : slots.count();
    }

    public void setClientCount(int count) {
        clientCount = count;
    }

    private void changed() {
        setChanged();

        if (level == null || level.isClientSide) {
            return;
        }

        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(ITEMS, slots.serializeNBT(registries));
        tag.putInt(COUNT, slots.count());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        if (tag.contains(ITEMS)) {
            slots.deserializeNBT(registries, tag.getCompound(ITEMS));
        }

        clientCount = tag.getInt(COUNT);
        assemblyDirection = Direction.byName(tag.getString(ASSEMBLY_DIRECTION));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();

        tag.putInt(COUNT, slots.count());

        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // funnels, hoppers and Mechanical Arms put packages in and take them out
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CargoPallets.CARGO_PALLET_ENTITY.get(),
            (blockEntity, context) -> blockEntity.slots);
    }
}
