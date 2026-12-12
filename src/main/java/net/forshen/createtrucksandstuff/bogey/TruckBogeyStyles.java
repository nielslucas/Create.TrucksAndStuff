package net.forshen.createtrucksandstuff.bogey;

import com.simibubi.create.content.trains.bogey.BogeySizes;
import com.simibubi.create.content.trains.bogey.BogeyStyle;
import java.util.List;
import java.util.function.Supplier;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;

/**
 * Front axle (also driven, for a 4x4), and rear sets of one to four axles with twin tyres (rear, tandem, tridem,
 * quad): styles of the one truck bogey block, in a cycle group of their own, so Create's wrench switches between them
 * and never to Create's rail bogey.
 */
public final class TruckBogeyStyles {
    private static final ResourceLocation CYCLE_GROUP = id("truck");
    // twin-tyre axles in a set stand this far apart (in blocks): 4 px between the tyres, and the frame pieces meet
    private static final float AXLE_SPACING = 24 / 16f;

    // the renderer suppliers only run on the client, so the client classes are never loaded on a server
    public static final BogeyStyle FRONT = frontStyle("truck_front", false);
    // the front axle of a 4x4: with a differential for the drive shaft of a truck frame
    public static final BogeyStyle FRONT_DRIVEN = frontStyle("truck_front_driven", true);

    public static final BogeyStyle REAR = twinTyreStyle("truck_rear", 1);
    public static final BogeyStyle TANDEM = twinTyreStyle("truck_tandem", 2);
    public static final BogeyStyle TRIDEM = twinTyreStyle("truck_tridem", 3);
    public static final BogeyStyle QUAD = twinTyreStyle("truck_quad", 4);

    // the wrench order; Create keeps a cycle group in a HashMap, so its own order is random
    public static final List<BogeyStyle> CYCLE = List.of(FRONT, FRONT_DRIVEN, REAR, TANDEM, TRIDEM, QUAD);

    private TruckBogeyStyles() {
    }

    /** Loads this class: building a style registers it with Create. */
    public static void init() {
    }

    private static BogeyStyle frontStyle(String name, boolean driven) {
        return style(name, () -> () -> new BogeyStyle.SizeRenderer(
            new TruckBogeyRenderer(TruckBogeyPartials.FRONT_FRAME, TruckBogeyPartials.FRONT_WHEELS, driven, 0),
            (context, partialTick, inContraption) -> new TruckBogeyVisual(context, TruckBogeyPartials.FRONT_FRAME,
                TruckBogeyPartials.FRONT_WHEELS, driven, 0)));
    }

    // every rear axle is driven
    private static BogeyStyle twinTyreStyle(String name, int axleCount) {
        float[] axleOffsets = axleOffsets(axleCount);

        return style(name, () -> () -> new BogeyStyle.SizeRenderer(
            new TruckBogeyRenderer(TruckBogeyPartials.REAR_FRAME, TruckBogeyPartials.REAR_WHEELS, true, axleOffsets),
            (context, partialTick, inContraption) -> new TruckBogeyVisual(context, TruckBogeyPartials.REAR_FRAME,
                TruckBogeyPartials.REAR_WHEELS, true, axleOffsets)));
    }

    /** Axles evenly spaced around the bogey centre, in blocks along the direction of travel. */
    static float[] axleOffsets(int axleCount) {
        float[] axleOffsets = new float[axleCount];

        for (int axleIndex = 0; axleIndex < axleCount; axleIndex++) {
            axleOffsets[axleIndex] = (axleIndex - (axleCount - 1) / 2f) * AXLE_SPACING;
        }

        return axleOffsets;
    }

    private static BogeyStyle style(String name, Supplier<Supplier<? extends BogeyStyle.SizeRenderer>> renderer) {
        return new BogeyStyle.Builder(id(name), CYCLE_GROUP)
            .displayName(Component.translatable(CreateTrucksAndStuff.MOD_ID + ".bogey.style." + name))
            .soundEvent(TruckBogeys.TRUCK_RUMBLE)
            .contactParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()))
            .smokeParticle(ParticleTypes.SMOKE)
            .size(BogeySizes.SMALL, TruckBogeys.TRUCK_BOGEY, renderer)
            .build();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, path);
    }
}
