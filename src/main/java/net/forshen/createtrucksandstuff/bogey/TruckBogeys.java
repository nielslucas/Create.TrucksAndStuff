package net.forshen.createtrucksandstuff.bogey;

import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The truck bogey block, its block entity and its wheel sound. No item: like Create's bogeys it is made by
 * using Railway Casing on road track at a station.
 */
public final class TruckBogeys {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUND_EVENTS =
        DeferredRegister.create(Registries.SOUND_EVENT, CreateTrucksAndStuff.MOD_ID);

    // the same properties as Create's own bogeys, with the colour of steel on a map
    public static final DeferredBlock<TruckBogeyBlock> TRUCK_BOGEY = BLOCKS.register("truck_bogey",
        () -> new TruckBogeyBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK)
            .mapColor(MapColor.METAL)
            .sound(SoundType.NETHERITE_BLOCK)
            .noOcclusion()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TruckBogeyBlockEntity>> TRUCK_BOGEY_ENTITY =
        BLOCK_ENTITY_TYPES.register("truck_bogey",
            () -> BlockEntityType.Builder.of(TruckBogeyBlockEntity::new, TRUCK_BOGEY.get()).build(null));

    public static final DeferredHolder<SoundEvent, SoundEvent> TRUCK_RUMBLE =
        SOUND_EVENTS.register("truck_rumble", SoundEvent::createVariableRangeEvent);

    private TruckBogeys() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        SOUND_EVENTS.register(modEventBus);
    }
}
