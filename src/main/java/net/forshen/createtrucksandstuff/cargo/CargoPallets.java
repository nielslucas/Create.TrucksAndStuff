package net.forshen.createtrucksandstuff.cargo;

import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Cargo Pallet: holds packages and shows them as crates, on a truck, a train or the ground. */
public final class CargoPallets {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateTrucksAndStuff.MOD_ID);

    public static final DeferredBlock<CargoPalletBlock> CARGO_PALLET = BLOCKS.register("cargo_pallet",
        () -> new CargoPalletBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD)
            .strength(2.0F)
            .sound(SoundType.WOOD)
            .noOcclusion()));

    public static final DeferredItem<BlockItem> CARGO_PALLET_ITEM = ITEMS.registerSimpleBlockItem(CARGO_PALLET);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CargoPalletBlockEntity>> CARGO_PALLET_ENTITY =
        BLOCK_ENTITY_TYPES.register("cargo_pallet",
            () -> BlockEntityType.Builder.of(CargoPalletBlockEntity::new, CARGO_PALLET.get()).build(null));

    private CargoPallets() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(CargoPalletBlockEntity::registerCapabilities);
    }
}
