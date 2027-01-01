package net.forshen.createtrucksandstuff.pipe;

import com.simibubi.create.content.decoration.encasing.EncasingRegistry;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.part.Looks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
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

/** Create's Fluid Pipe in steel, with its glass form and the forms inside a Truck Casing. Only the pipe has an item. */
public final class SteelFluidPipes {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateTrucksAndStuff.MOD_ID);

    public static final DeferredBlock<SteelFluidPipeBlock> PIPE =
        BLOCKS.registerBlock("steel_fluid_pipe", SteelFluidPipeBlock::new, properties().forceSolidOff());
    public static final DeferredBlock<SteelGlassFluidPipeBlock> GLASS_PIPE =
        BLOCKS.registerBlock("glass_steel_fluid_pipe", SteelGlassFluidPipeBlock::new, properties().noOcclusion());
    public static final Looks<DeferredBlock<SteelEncasedPipeBlock>> ENCASED_PIPE = new Looks<>(
        registerEncased("encased_steel_fluid_pipe", false), registerEncased("industrial_encased_steel_fluid_pipe", true));
    public static final DeferredItem<BlockItem> PIPE_ITEM = ITEMS.registerSimpleBlockItem(PIPE);

    // the pipe and the encased pipes
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidPipeBlockEntity>> PIPE_ENTITY =
        BLOCK_ENTITY_TYPES.register("steel_fluid_pipe", () -> BlockEntityType.Builder.of(SteelFluidPipes::createEntity,
            PIPE.get(), ENCASED_PIPE.light().get(), ENCASED_PIPE.industrial().get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StraightPipeBlockEntity>> GLASS_PIPE_ENTITY =
        BLOCK_ENTITY_TYPES.register("glass_steel_fluid_pipe",
            () -> BlockEntityType.Builder.of(SteelFluidPipes::createGlassEntity, GLASS_PIPE.get()).build(null));

    private SteelFluidPipes() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(SteelFluidPipes::onCommonSetup);
    }

    private static DeferredBlock<SteelEncasedPipeBlock> registerEncased(String id, boolean industrial) {
        return BLOCKS.registerBlock(id, properties -> new SteelEncasedPipeBlock(properties,
            () -> TruckDepots.TRUCK_CASING.look(industrial).get()), properties().noOcclusion());
    }

    private static FluidPipeBlockEntity createEntity(BlockPos position, BlockState state) {
        return new FluidPipeBlockEntity(PIPE_ENTITY.get(), position, state);
    }

    private static StraightPipeBlockEntity createGlassEntity(BlockPos position, BlockState state) {
        return new StraightPipeBlockEntity(GLASS_PIPE_ENTITY.get(), position, state);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            EncasingRegistry.addVariant(PIPE.get(), ENCASED_PIPE.light().get());
            EncasingRegistry.addVariant(PIPE.get(), ENCASED_PIPE.industrial().get());
        });
    }

    // as hard as Create's Fluid Pipe
    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(3.0F, 6.0F)
            .requiresCorrectToolForDrops()
            .sound(SoundType.NETHERITE_BLOCK);
    }
}
