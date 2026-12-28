package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.processing.AssemblyOperatorBlockItem;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.machine.MachineTankBlock;
import net.forshen.createtrucksandstuff.machine.MachineTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Waterjet, the machine that cuts steel. */
public final class Waterjets {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateTrucksAndStuff.MOD_ID);
    // per RPM, the same as Create's Mechanical Press
    private static final double STRESS_IMPACT = 8;

    public static final DeferredBlock<WaterjetBlock> WATERJET =
        BLOCKS.registerBlock("waterjet", WaterjetBlock::new, properties());
    // no item: a Fluid Tank turns into it above a Waterjet
    public static final DeferredBlock<MachineTankBlock> WATERJET_TANK =
        BLOCKS.registerBlock("waterjet_tank", Waterjets::createTank, properties());
    // on a belt or Depot it places itself one block higher, like Create's Mechanical Press
    public static final DeferredItem<AssemblyOperatorBlockItem> WATERJET_ITEM = ITEMS.registerItem("waterjet",
        properties -> new AssemblyOperatorBlockItem(WATERJET.get(), properties));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WaterjetBlockEntity>> WATERJET_ENTITY =
        BLOCK_ENTITY_TYPES.register("waterjet", () -> BlockEntityType.Builder.of(Waterjets::createEntity,
            WATERJET.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineTankBlockEntity>>
        WATERJET_TANK_ENTITY = BLOCK_ENTITY_TYPES.register("waterjet_tank",
            () -> BlockEntityType.Builder.of(Waterjets::createTankEntity, WATERJET_TANK.get()).build(null));

    private Waterjets() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        WaterjetRecipes.register(modEventBus);
        modEventBus.addListener((RegisterCapabilitiesEvent event) ->
            MachineTankBlockEntity.registerCapabilities(event, WATERJET_TANK_ENTITY.get()));
        modEventBus.addListener(Waterjets::onCommonSetup);
    }

    private static WaterjetBlockEntity createEntity(BlockPos position,
                                                    BlockState state) {
        return new WaterjetBlockEntity(WATERJET_ENTITY.get(), position, state);
    }

    private static MachineTankBlock createTank(BlockBehaviour.Properties properties) {
        return new MachineTankBlock(properties, FluidTags.WATER, WATERJET, () -> WATERJET_TANK_ENTITY.get());
    }

    private static MachineTankBlockEntity createTankEntity(BlockPos position, BlockState state) {
        return new MachineTankBlockEntity(WATERJET_TANK_ENTITY.get(), position, state);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(WATERJET.get(), () -> STRESS_IMPACT);
            WATERJET_TANK.get().moveWithMachine();
            UnpackingHandler.REGISTRY.register(AllBlocks.DEPOT.get(), DepotUnpacker.INSTANCE);
        });
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(1.5F, 6.0F)
            .sound(SoundType.COPPER)
            .noOcclusion();
    }
}
