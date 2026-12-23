package net.forshen.createtrucksandstuff.bogey;

import io.netty.buffer.ByteBuf;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Reads and writes {@link AxleAttributes} in a packet and in a bogey's data, there next to Create's own keys. Create
 * keeps that data with the bogey block, carries it into an assembled carriage and back, and hands it to the renderer.
 */
public final class AxleAttributesData {
    private static final String AXLES_KEY = CreateTrucksAndStuff.MOD_ID + ":axles";
    private static final String TWIN_TYRES_KEY = CreateTrucksAndStuff.MOD_ID + ":twin_tyres";
    private static final String ROUND_TYRES_KEY = CreateTrucksAndStuff.MOD_ID + ":round_tyres";
    private static final String DRIVEN_KEY = CreateTrucksAndStuff.MOD_ID + ":driven";
    private static final String STEERING_KEY = CreateTrucksAndStuff.MOD_ID + ":steering";
    private static final String INDEPENDENT_KEY = CreateTrucksAndStuff.MOD_ID + ":independent";

    /** The attributes in a packet. They come out as sent, so the receiver still has to check them. */
    public static final StreamCodec<ByteBuf, AxleAttributes> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, AxleAttributes::axles,
        ByteBufCodecs.BOOL, AxleAttributes::twinTyres,
        ByteBufCodecs.BOOL, AxleAttributes::roundTyres,
        ByteBufCodecs.BOOL, AxleAttributes::driven,
        ByteBufCodecs.BOOL, AxleAttributes::steering,
        ByteBufCodecs.BOOL, AxleAttributes::independent,
        AxleAttributes::new);

    private AxleAttributesData() {
    }

    /**
     * The attributes in the data; keys that are missing or out of range give the default axle. A missing steering key,
     * from an axle saved before steering existed, reads as steering; a missing suspension key
     * reads as rigid, a missing tyre shape as chunky.
     */
    public static AxleAttributes read(CompoundTag bogeyData) {
        return AxleAttributes.fromStored(bogeyData.getInt(AXLES_KEY), bogeyData.getBoolean(TWIN_TYRES_KEY),
            bogeyData.getBoolean(ROUND_TYRES_KEY), bogeyData.getBoolean(DRIVEN_KEY), readSteering(bogeyData),
            bogeyData.getBoolean(INDEPENDENT_KEY));
    }

    private static boolean readSteering(CompoundTag bogeyData) {
        return bogeyData.contains(STEERING_KEY) ? bogeyData.getBoolean(STEERING_KEY) : AxleAttributes.DEFAULT.steering();
    }

    public static void write(CompoundTag bogeyData, AxleAttributes attributes) {
        bogeyData.putInt(AXLES_KEY, attributes.axles());
        bogeyData.putBoolean(TWIN_TYRES_KEY, attributes.twinTyres());
        bogeyData.putBoolean(ROUND_TYRES_KEY, attributes.roundTyres());
        bogeyData.putBoolean(DRIVEN_KEY, attributes.driven());
        bogeyData.putBoolean(STEERING_KEY, attributes.steering());
        bogeyData.putBoolean(INDEPENDENT_KEY, attributes.independent());
    }

    public static CompoundTag defaultData() {
        CompoundTag bogeyData = new CompoundTag();

        write(bogeyData, AxleAttributes.DEFAULT);

        return bogeyData;
    }
}
