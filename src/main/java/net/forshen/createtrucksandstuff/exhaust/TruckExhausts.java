package net.forshen.createtrucksandstuff.exhaust;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The truck exhaust pipe: a stack behind the cab that smokes while the truck drives. */
public final class TruckExhausts {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);

    public static final DeferredBlock<TruckExhaustPipeBlock> TRUCK_EXHAUST_PIPE = registerExhaustPipe("truck_exhaust_pipe");
    public static final DeferredItem<BlockItem> TRUCK_EXHAUST_PIPE_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_EXHAUST_PIPE);
    public static final DeferredBlock<TruckExhaustPipeBlock> INDUSTRIAL_TRUCK_EXHAUST_PIPE =
        registerExhaustPipe("industrial_truck_exhaust_pipe");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_EXHAUST_PIPE_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_EXHAUST_PIPE);

    private TruckExhausts() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(TruckExhausts::onCommonSetup);
    }

    private static DeferredBlock<TruckExhaustPipeBlock> registerExhaustPipe(String id) {
        return BLOCKS.register(id, () -> new TruckExhaustPipeBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops()));
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            MovementBehaviour.REGISTRY.register(TRUCK_EXHAUST_PIPE.get(), new TruckExhaustPipeMovement());
            MovementBehaviour.REGISTRY.register(INDUSTRIAL_TRUCK_EXHAUST_PIPE.get(), new TruckExhaustPipeMovement());
        });
    }
}
