package net.forshen.createtrucksandstuff.cargo;

import java.util.EnumSet;
import java.util.Set;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Side;
import net.minecraft.core.BlockPos;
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

/**
 * A Cargo Pallet's 27 package slots and the sides it is linked toward. The client only gets the links and how many
 * packages there are: that is all its renderer draws from, and packages carry their whole contents.
 */
public class CargoPalletBlockEntity extends BlockEntity {
    private static final String ITEMS = "Items";
    private static final String LINKS = "Links";
    private static final String COUNT = "Count";

    public final PackageSlots slots = new PackageSlots();
    private final Set<Side> links = EnumSet.noneOf(Side.class);
    // the package count the renderer shows: from the update tag in the world, from the synced storage on a contraption
    private int clientCount;

    public CargoPalletBlockEntity(BlockPos position, BlockState state) {
        super(CargoPallets.CARGO_PALLET_ENTITY.get(), position, state);
        slots.onChange = this::changed;
    }

    public boolean linked(Side side) {
        return links.contains(side);
    }

    public void setLinked(Side side, boolean linked) {
        if (linked) {
            links.add(side);
        }

        if (!linked) {
            links.remove(side);
        }

        changed();
    }

    public void clearLinks() {
        links.clear();
        changed();
    }

    public int clientCount() {
        return clientCount;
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
        writeLinksAndCount(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        if (tag.contains(ITEMS)) {
            slots.deserializeNBT(registries, tag.getCompound(ITEMS));
        }

        links.clear();

        for (Side side : Side.values()) {
            if ((tag.getByte(LINKS) & 1 << side.ordinal()) != 0) {
                links.add(side);
            }
        }

        clientCount = tag.getInt(COUNT);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();

        writeLinksAndCount(tag);

        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void writeLinksAndCount(CompoundTag tag) {
        int bits = 0;

        for (Side side : links) {
            bits |= 1 << side.ordinal();
        }

        tag.putByte(LINKS, (byte) bits);
        tag.putInt(COUNT, slots.count());
    }

    // funnels, hoppers and Mechanical Arms put packages in and take them out
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CargoPallets.CARGO_PALLET_ENTITY.get(),
            (blockEntity, context) -> blockEntity.slots);
    }
}
