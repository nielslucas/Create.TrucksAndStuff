package net.forshen.createtrucksandstuff.part;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers truck parts, each in the light and the Industrial look. The creative tab shows the parts in the order they
 * are registered in.
 */
public final class TruckPartRegister {
    private final DeferredRegister.Blocks blocks = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private final DeferredRegister.Items items = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);
    private final List<TruckPart<?>> parts = new ArrayList<>();

    /** The part with a plain block item. The block supplier is called once for each look. */
    public <B extends Block> TruckPart<B> register(String id, Supplier<B> block) {
        return register(id, block, registeredBlock -> new BlockItem(registeredBlock, new Item.Properties()));
    }

    /** The part with an item of its own kind. Both functions are called once for each look. */
    public <B extends Block> TruckPart<B> register(String id, Supplier<B> block, Function<B, BlockItem> item) {
        Looks<DeferredBlock<B>> partBlocks = registerBlocks(id, block);
        DeferredBlock<B> light = partBlocks.light();
        DeferredBlock<B> industrial = partBlocks.industrial();
        TruckPart<B> part = new TruckPart<>(light, industrial, registerItem(light, item), registerItem(industrial, item));

        parts.add(part);

        return part;
    }

    private <B extends Block> DeferredItem<BlockItem> registerItem(DeferredBlock<B> block, Function<B, BlockItem> item) {
        return items.register(block.getId().getPath(), () -> item.apply(block.get()));
    }

    /** Only the blocks, without items: for a block that another part turns into. */
    public <B extends Block> Looks<DeferredBlock<B>> registerBlocks(String id, Supplier<B> block) {
        return Looks.of(id, name -> blocks.register(name, block));
    }

    /** The parts in the order they were registered in. */
    public List<TruckPart<?>> parts() {
        return Collections.unmodifiableList(parts);
    }

    public void register(IEventBus modEventBus) {
        blocks.register(modEventBus);
        items.register(modEventBus);
    }
}
