package net.forshen.createtrucksandstuff.bogey;

import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.nbt.CompoundTag;

/**
 * Reads and writes {@link AxleAttributes} in a bogey's data, next to Create's own keys. Create keeps that data with
 * the bogey block, carries it into an assembled carriage and back, and hands it to the renderer.
 */
public final class AxleAttributesData {
    private static final String AXLES_KEY = CreateTrucksAndStuff.MOD_ID + ":axles";
    private static final String TWIN_TYRES_KEY = CreateTrucksAndStuff.MOD_ID + ":twin_tyres";
    private static final String DRIVEN_KEY = CreateTrucksAndStuff.MOD_ID + ":driven";

    private AxleAttributesData() {
    }

    /** The attributes in the data; keys that are missing or out of range give the default axle. */
    public static AxleAttributes read(CompoundTag bogeyData) {
        return AxleAttributes.fromStored(bogeyData.getInt(AXLES_KEY), bogeyData.getBoolean(TWIN_TYRES_KEY),
            bogeyData.getBoolean(DRIVEN_KEY));
    }

    public static void write(CompoundTag bogeyData, AxleAttributes attributes) {
        bogeyData.putInt(AXLES_KEY, attributes.axles());
        bogeyData.putBoolean(TWIN_TYRES_KEY, attributes.twinTyres());
        bogeyData.putBoolean(DRIVEN_KEY, attributes.driven());
    }

    public static CompoundTag defaultData() {
        CompoundTag bogeyData = new CompoundTag();

        write(bogeyData, AxleAttributes.DEFAULT);

        return bogeyData;
    }
}
