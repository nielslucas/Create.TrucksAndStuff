package net.forshen.createtrucksandstuff.cargo;

import com.simibubi.create.api.contraption.storage.item.MountedItemStorageType;
import com.simibubi.create.api.registry.CreateRegistries;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Cargo Pallet: holds packages and shows them as crates, on a truck, a train or the ground. On a deck in the bottom
 * half of its block it goes into the deck, which turns into its twin "with Cargo Pallet".
 */
public final class CargoPallets {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<MountedItemStorageType<?>> STORAGE_TYPES =
        DeferredRegister.create(CreateRegistries.MOUNTED_ITEM_STORAGE_TYPE, CreateTrucksAndStuff.MOD_ID);

    public static final DeferredBlock<CargoPalletBlock> CARGO_PALLET = BLOCKS.register("cargo_pallet",
        () -> new CargoPalletBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD)
            .strength(2.0F)
            .sound(SoundType.WOOD)
            .noOcclusion()));

    public static final DeferredItem<CargoPalletItem> CARGO_PALLET_ITEM =
        ITEMS.register("cargo_pallet", () -> new CargoPalletItem(CARGO_PALLET.get(), new Item.Properties()));

    // a deck in the bottom half with a Cargo Pallet in it; no items: a Cargo Pallet used on the deck makes one
    public static final DeferredBlock<PalletFlatbedBlock> TRUCK_FLATBED_WITH_CARGO_PALLET =
        registerFlatbedTwin("truck_flatbed", TruckFrames.flatbedProperties(), TruckFrames.TRUCK_FLATBED.light());
    public static final DeferredBlock<PalletFlatbedBlock> INDUSTRIAL_TRUCK_FLATBED_WITH_CARGO_PALLET =
        registerFlatbedTwin("industrial_truck_flatbed", TruckFrames.flatbedProperties(), TruckFrames.TRUCK_FLATBED.industrial());
    public static final DeferredBlock<PalletFlatbedBlock> TRUCK_STEEL_DECK_WITH_CARGO_PALLET =
        registerFlatbedTwin("truck_steel_deck", TruckFrames.metalProperties(), TruckFrames.TRUCK_STEEL_DECK.light());
    public static final DeferredBlock<PalletFlatbedBlock> INDUSTRIAL_TRUCK_STEEL_DECK_WITH_CARGO_PALLET =
        registerFlatbedTwin("industrial_truck_steel_deck", TruckFrames.metalProperties(), TruckFrames.TRUCK_STEEL_DECK.industrial());
    public static final DeferredBlock<PalletDeckCornerBlock> TRUCK_STEEL_DECK_CORNER_WITH_CARGO_PALLET =
        registerCornerTwin("truck_steel_deck_corner", TruckFrames.TRUCK_STEEL_DECK_CORNER.light());
    public static final DeferredBlock<PalletDeckCornerBlock> INDUSTRIAL_TRUCK_STEEL_DECK_CORNER_WITH_CARGO_PALLET =
        registerCornerTwin("industrial_truck_steel_deck_corner", TruckFrames.TRUCK_STEEL_DECK_CORNER.industrial());
    private static final List<DeferredBlock<? extends Block>> TWINS = List.of(TRUCK_FLATBED_WITH_CARGO_PALLET,
        INDUSTRIAL_TRUCK_FLATBED_WITH_CARGO_PALLET, TRUCK_STEEL_DECK_WITH_CARGO_PALLET, INDUSTRIAL_TRUCK_STEEL_DECK_WITH_CARGO_PALLET,
        TRUCK_STEEL_DECK_CORNER_WITH_CARGO_PALLET, INDUSTRIAL_TRUCK_STEEL_DECK_CORNER_WITH_CARGO_PALLET);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CargoPalletBlockEntity>> CARGO_PALLET_ENTITY =
        BLOCK_ENTITY_TYPES.register("cargo_pallet", () -> BlockEntityType.Builder.of(CargoPalletBlockEntity::new,
            Stream.concat(Stream.of(CARGO_PALLET.get()), TWINS.stream().map(DeferredBlock::get)).toArray(Block[]::new)).build(null));

    // how the pallet keeps its packages on a contraption
    public static final DeferredHolder<MountedItemStorageType<?>, CargoPalletMountedStorage.Type> CARGO_PALLET_STORAGE =
        STORAGE_TYPES.register("cargo_pallet", CargoPalletMountedStorage.Type::new);

    private CargoPallets() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        STORAGE_TYPES.register(modEventBus);
        modEventBus.addListener(CargoPalletBlockEntity::registerCapabilities);
        modEventBus.addListener(CargoPallets::onCommonSetup);
    }

    private static DeferredBlock<PalletFlatbedBlock> registerFlatbedTwin(String deckId, BlockBehaviour.Properties properties,
        Supplier<? extends Block> deck) {
        return BLOCKS.register(deckId + "_with_cargo_pallet", () -> new PalletFlatbedBlock(properties, deck));
    }

    private static DeferredBlock<PalletDeckCornerBlock> registerCornerTwin(String deckId, Supplier<? extends Block> deck) {
        return BLOCKS.register(deckId + "_with_cargo_pallet", () -> new PalletDeckCornerBlock(TruckFrames.metalProperties(), deck));
    }

    /** The twin a Cargo Pallet turns {@code deck} into, if it has one. */
    public static Optional<Block> twinOf(Block deck) {
        return TWINS.stream()
            .map(twin -> (Block) twin.get())
            .filter(twin -> twin instanceof PalletDeck palletDeck && palletDeck.deck() == deck)
            .findFirst();
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            MountedItemStorageType.REGISTRY.register(CARGO_PALLET.get(), CARGO_PALLET_STORAGE.get());

            for (DeferredBlock<? extends Block> twin : TWINS) {
                MountedItemStorageType.REGISTRY.register(twin.get(), CARGO_PALLET_STORAGE.get());
            }
        });
    }
}
