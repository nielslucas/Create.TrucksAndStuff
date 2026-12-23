package net.forshen.createtrucksandstuff.steering;

import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsInteractionBehaviour;
import net.forshen.createtrucksandstuff.part.TruckPart;
import net.forshen.createtrucksandstuff.part.TruckPartRegister;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

/** The truck steering wheel: Create's Train Controls for a truck, with a wheel that follows the front axle. */
public final class TruckSteeringWheels {
    public static final TruckPartRegister PARTS = new TruckPartRegister();

    public static final TruckPart<TruckSteeringWheelBlock> TRUCK_STEERING_WHEEL = PARTS.register("truck_steering_wheel",
        () -> new TruckSteeringWheelBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(5.0F, 6.0F)
            .sound(SoundType.NETHERITE_BLOCK)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    private TruckSteeringWheels() {
    }

    public static void register(IEventBus modEventBus) {
        PARTS.register(modEventBus);
        modEventBus.addListener(TruckSteeringWheels::onCommonSetup);
    }

    // Create attaches its controls behaviours to its own block only
    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (DeferredBlock<TruckSteeringWheelBlock> wheel : TRUCK_STEERING_WHEEL.blocks()) {
                MovingInteractionBehaviour.REGISTRY.register(wheel.get(), new ControlsInteractionBehaviour());
                MovementBehaviour.REGISTRY.register(wheel.get(), new TruckSteeringWheelMovement());
            }
        });
    }
}
