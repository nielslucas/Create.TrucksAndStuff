package net.forshen.createtrucksandstuff.welder;

import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.processing.AssemblyOperatorBlockItem;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.machine.MachineTableBlock;
import net.forshen.createtrucksandstuff.machine.MachineTableBlockEntity;
import net.forshen.createtrucksandstuff.machine.MachineTableUnpacker;
import net.forshen.createtrucksandstuff.machine.MachineTankBlock;
import net.forshen.createtrucksandstuff.machine.MachineTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Welder, the machine that joins steel into parts, and the Welding Table below it. */
public final class Welders {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateTrucksAndStuff.MOD_ID);
    // per RPM, the same as the Waterjet
    private static final double STRESS_IMPACT = 8;

    public static final DeferredBlock<WelderBlock> WELDER =
        BLOCKS.registerBlock("welder", WelderBlock::new, properties());
    // no item: a Fluid Tank turns into it above a Welder
    public static final DeferredBlock<MachineTankBlock> WELDER_TANK =
        BLOCKS.registerBlock("welder_tank", Welders::createTank, properties().sound(SoundType.COPPER));
    public static final DeferredBlock<MachineTableBlock> WELDING_TABLE =
        BLOCKS.registerBlock("welding_table", Welders::createTable, properties());
    // on a Welding Table it places itself one block higher, like Create's Mechanical Mixer
    public static final DeferredItem<AssemblyOperatorBlockItem> WELDER_ITEM = ITEMS.registerItem("welder",
        properties -> new AssemblyOperatorBlockItem(WELDER.get(), properties));
    public static final DeferredItem<BlockItem> WELDING_TABLE_ITEM = ITEMS.registerSimpleBlockItem(WELDING_TABLE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WelderBlockEntity>> WELDER_ENTITY =
        BLOCK_ENTITY_TYPES.register("welder", () -> BlockEntityType.Builder.of(Welders::createEntity,
            WELDER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineTankBlockEntity>> WELDER_TANK_ENTITY =
        BLOCK_ENTITY_TYPES.register("welder_tank", () -> BlockEntityType.Builder.of(Welders::createTankEntity,
            WELDER_TANK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WeldingTableBlockEntity>>
        WELDING_TABLE_ENTITY = BLOCK_ENTITY_TYPES.register("welding_table",
            () -> BlockEntityType.Builder.of(Welders::createTableEntity, WELDING_TABLE.get()).build(null));

    private Welders() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        WeldingRecipes.register(modEventBus);
        modEventBus.addListener(Welders::registerCapabilities);
        modEventBus.addListener(Welders::onCommonSetup);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        MachineTankBlockEntity.registerCapabilities(event, WELDER_TANK_ENTITY.get());
        MachineTableBlockEntity.registerCapabilities(event, WELDING_TABLE_ENTITY.get());
    }

    private static WelderBlockEntity createEntity(BlockPos position, BlockState state) {
        return new WelderBlockEntity(WELDER_ENTITY.get(), position, state);
    }

    private static MachineTankBlock createTank(BlockBehaviour.Properties properties) {
        return new MachineTankBlock(properties, FluidTags.LAVA, WELDER, () -> WELDER_TANK_ENTITY.get());
    }

    private static MachineTankBlockEntity createTankEntity(BlockPos position, BlockState state) {
        return new MachineTankBlockEntity(WELDER_TANK_ENTITY.get(), position, state);
    }

    private static MachineTableBlock createTable(BlockBehaviour.Properties properties) {
        return new MachineTableBlock(properties, WELDER, () -> WELDING_TABLE_ENTITY.get(),
            Shapes.or(MachineTableBlock.FRAME, Block.box(2, 2.5, 2, 14, 4, 14)));
    }

    private static WeldingTableBlockEntity createTableEntity(BlockPos position, BlockState state) {
        return new WeldingTableBlockEntity(WELDING_TABLE_ENTITY.get(), position, state);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(WELDER.get(), () -> STRESS_IMPACT);
            WELDER_TANK.get().moveWithMachine();
            UnpackingHandler.REGISTRY.register(WELDING_TABLE.get(), MachineTableUnpacker.INSTANCE);
        });
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(1.5F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion();
    }
}
