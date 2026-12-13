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

    public static final DeferredBlock<TruckExhaustPipeBlock> TRUCK_EXHAUST_PIPE = BLOCKS.register("truck_exhaust_pipe",
        () -> new TruckExhaustPipeBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> TRUCK_EXHAUST_PIPE_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_EXHAUST_PIPE);

    private TruckExhausts() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(TruckExhausts::onCommonSetup);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> MovementBehaviour.REGISTRY.register(TRUCK_EXHAUST_PIPE.get(), new TruckExhaustPipeMovement()));
    }
}
