package net.forshen.createtrucksandstuff.exhaust;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import net.forshen.createtrucksandstuff.part.TruckPart;
import net.forshen.createtrucksandstuff.part.TruckPartRegister;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

/** The truck exhaust pipe: a stack behind the cab that smokes while the truck drives. */
public final class TruckExhausts {
    public static final TruckPartRegister PARTS = new TruckPartRegister();

    public static final TruckPart<TruckExhaustPipeBlock> TRUCK_EXHAUST_PIPE = PARTS.register("truck_exhaust_pipe",
        () -> new TruckExhaustPipeBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops()));

    private TruckExhausts() {
    }

    public static void register(IEventBus modEventBus) {
        PARTS.register(modEventBus);
        modEventBus.addListener(TruckExhausts::onCommonSetup);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (DeferredBlock<TruckExhaustPipeBlock> pipe : TRUCK_EXHAUST_PIPE.blocks()) {
                MovementBehaviour.REGISTRY.register(pipe.get(), new TruckExhaustPipeMovement());
            }
        });
    }
}
