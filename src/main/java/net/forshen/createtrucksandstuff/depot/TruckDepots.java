package net.forshen.createtrucksandstuff.depot;

import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The truck casing (puts truck axles on road track at a station) and the truck depot (a station for trucks). */
public final class TruckDepots {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);

    // like Create's casings: breakable by hand, no tool needed
    public static final DeferredBlock<Block> TRUCK_CASING = BLOCKS.register("truck_casing",
        () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(1.5F, 6.0F)
            .sound(SoundType.NETHERITE_BLOCK)));

    public static final DeferredItem<BlockItem> TRUCK_CASING_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_CASING);

    private TruckDepots() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }
}
