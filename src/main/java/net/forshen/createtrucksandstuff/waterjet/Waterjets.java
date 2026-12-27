package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.processing.AssemblyOperatorBlockItem;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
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
    public static final DeferredBlock<WaterjetTankBlock> WATERJET_TANK =
        BLOCKS.registerBlock("waterjet_tank", WaterjetTankBlock::new, properties());
    // on a belt or Depot it places itself one block higher, like Create's Mechanical Press
    public static final DeferredItem<AssemblyOperatorBlockItem> WATERJET_ITEM = ITEMS.registerItem("waterjet",
        properties -> new AssemblyOperatorBlockItem(WATERJET.get(), properties));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WaterjetBlockEntity>> WATERJET_ENTITY =
        BLOCK_ENTITY_TYPES.register("waterjet", () -> BlockEntityType.Builder.of(Waterjets::createEntity,
            WATERJET.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WaterjetTankBlockEntity>>
        WATERJET_TANK_ENTITY = BLOCK_ENTITY_TYPES.register("waterjet_tank",
            () -> BlockEntityType.Builder.of(WaterjetTankBlockEntity::new, WATERJET_TANK.get()).build(null));

    private Waterjets() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        WaterjetRecipes.register(modEventBus);
        modEventBus.addListener(WaterjetTankBlockEntity::registerCapabilities);
        modEventBus.addListener(Waterjets::onCommonSetup);
    }

    private static WaterjetBlockEntity createEntity(BlockPos position,
                                                    BlockState state) {
        return new WaterjetBlockEntity(WATERJET_ENTITY.get(), position, state);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(WATERJET.get(), () -> STRESS_IMPACT);
            BlockMovementChecks.registerAttachedCheck((state, level, position, side) -> isOtherHalf(state, side)
                ? CheckResult.SUCCESS : CheckResult.PASS);
        });
    }

    // a contraption takes both halves along
    private static boolean isOtherHalf(BlockState state, Direction side) {
        return state.is(WATERJET) && side == Direction.UP || state.is(WATERJET_TANK) && side == Direction.DOWN;
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(1.5F, 6.0F)
            .sound(SoundType.COPPER)
            .noOcclusion();
    }
}
