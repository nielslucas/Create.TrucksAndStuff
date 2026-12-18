package net.forshen.createtrucksandstuff.steering;

import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsInteractionBehaviour;
import java.util.List;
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

/** The truck steering wheel: Create's Train Controls for a truck, with a wheel that follows the front axle. */
public final class TruckSteeringWheels {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);

    public static final DeferredBlock<TruckSteeringWheelBlock> TRUCK_STEERING_WHEEL =
        registerSteeringWheel("truck_steering_wheel");
    public static final DeferredItem<BlockItem> TRUCK_STEERING_WHEEL_ITEM =
        ITEMS.registerSimpleBlockItem(TRUCK_STEERING_WHEEL);
    public static final DeferredBlock<TruckSteeringWheelBlock> INDUSTRIAL_TRUCK_STEERING_WHEEL =
        registerSteeringWheel("industrial_truck_steering_wheel");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_STEERING_WHEEL_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_STEERING_WHEEL);

    private TruckSteeringWheels() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(TruckSteeringWheels::onCommonSetup);
    }

    // Create attaches its controls behaviours to its own block only
    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (DeferredBlock<TruckSteeringWheelBlock> wheel : List.of(TRUCK_STEERING_WHEEL, INDUSTRIAL_TRUCK_STEERING_WHEEL)) {
                MovingInteractionBehaviour.REGISTRY.register(wheel.get(), new ControlsInteractionBehaviour());
                MovementBehaviour.REGISTRY.register(wheel.get(), new TruckSteeringWheelMovement());
            }
        });
    }

    private static DeferredBlock<TruckSteeringWheelBlock> registerSteeringWheel(String id) {
        return BLOCKS.register(id, () -> new TruckSteeringWheelBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(5.0F, 6.0F)
            .sound(SoundType.NETHERITE_BLOCK)
            .requiresCorrectToolForDrops()
            .noOcclusion()));
    }
}
