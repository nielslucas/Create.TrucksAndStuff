package net.forshen.createtrucksandstuff.bogey;

import com.simibubi.create.content.trains.bogey.BogeySizes;
import com.simibubi.create.content.trains.bogey.BogeyStyle;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;

/**
 * The one truck axle style. What the axle looks like (number of axles, tyres, driven) is in the bogey's data, see
 * {@link AxleAttributes}; the style is alone in its cycle group, so Create's wrench never turns it into a rail bogey.
 */
public final class TruckBogeyStyles {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "truck");

    // the renderer suppliers only run on the client, so the client classes are never loaded on a server
    public static final BogeyStyle TRUCK = new BogeyStyle.Builder(ID, ID)
        .displayName(Component.translatable(CreateTrucksAndStuff.MOD_ID + ".bogey.style.truck"))
        .soundEvent(TruckBogeys.TRUCK_RUMBLE)
        .contactParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()))
        .smokeParticle(ParticleTypes.SMOKE)
        .defaultData(AxleAttributesData.defaultData())
        .size(BogeySizes.SMALL, TruckBogeys.TRUCK_BOGEY, () -> () -> new BogeyStyle.SizeRenderer(
            new TruckBogeyRenderer(), (context, partialTick, inContraption) -> new TruckBogeyVisual(context)))
        .build();

    private TruckBogeyStyles() {
    }

    /** Loads this class: building a style registers it with Create. */
    public static void init() {
    }
}
