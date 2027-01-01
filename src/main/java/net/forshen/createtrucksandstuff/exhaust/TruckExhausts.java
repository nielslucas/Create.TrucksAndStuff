package net.forshen.createtrucksandstuff.exhaust;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.part.TruckPart;
import net.forshen.createtrucksandstuff.part.TruckPartRegister;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The pieces of a truck's exhaust: a stack behind the cab that smokes while the truck drives. Each piece comes in steel,
 * light and Industrial, and in copper.
 */
public final class TruckExhausts {
    /** The steel pieces. */
    public static final TruckPartRegister PARTS = new TruckPartRegister();
    private static final DeferredRegister.Blocks COPPER_BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    /** The copper pieces, in the order of the creative tab. */
    public static final DeferredRegister.Items COPPER_ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);

    public static final TruckPart<TruckExhaustPipeBlock> TRUCK_EXHAUST_PIPE =
        register("truck_exhaust_pipe", () -> new TruckExhaustPipeBlock(properties()));
    /** The bend from the cab into the stack above it. */
    public static final TruckPart<TruckExhaustPipeBlock> TRUCK_EXHAUST_ELBOW =
        register("truck_exhaust_elbow", () -> new TruckExhaustPipeBlock(properties()));
    public static final TruckPart<TruckExhaustTipBlock> TRUCK_EXHAUST_TIP =
        register("truck_exhaust_tip", () -> new TruckExhaustTipBlock(properties()));
    public static final TruckPart<TruckHeatShieldBlock> TRUCK_EXHAUST_HEAT_SHIELD =
        register("truck_exhaust_heat_shield", () -> new TruckHeatShieldBlock(properties()));
    public static final TruckPart<ShieldedExhaustElbowBlock> SHIELDED_TRUCK_EXHAUST_ELBOW =
        register("shielded_truck_exhaust_elbow", () -> new ShieldedExhaustElbowBlock(properties()));
    public static final TruckPart<ShieldedExhaustTipBlock> SHIELDED_TRUCK_EXHAUST_TIP =
        register("shielded_truck_exhaust_tip", () -> new ShieldedExhaustTipBlock(properties()));

    private TruckExhausts() {
    }

    public static void register(IEventBus modEventBus) {
        PARTS.register(modEventBus);
        COPPER_BLOCKS.register(modEventBus);
        COPPER_ITEMS.register(modEventBus);
        modEventBus.addListener(TruckExhausts::onCommonSetup);
    }

    /** Registers the piece in steel, and its copper twin with "copper_" in front of the id. */
    private static <B extends Block> TruckPart<B> register(String id, Supplier<B> block) {
        DeferredBlock<B> copper = COPPER_BLOCKS.register("copper_" + id, block);

        COPPER_ITEMS.registerSimpleBlockItem(copper);

        return PARTS.register(id, block);
    }

    // the smoke comes out of the pieces with an opening
    private static void onCommonSetup(FMLCommonSetupEvent event) {
        Stream<Block> steel = PARTS.parts().stream().flatMap(part -> Stream.of(part.light().get(), part.industrial().get()));
        Stream<Block> copper = COPPER_BLOCKS.getEntries().stream().map(DeferredHolder::get);

        event.enqueueWork(() -> Stream.concat(steel, copper)
            .filter(block -> block.defaultBlockState().hasProperty(ExhaustOpening.OPENING))
            .forEach(block -> MovementBehaviour.REGISTRY.register(block, new TruckExhaustPipeMovement())));
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops();
    }
}
