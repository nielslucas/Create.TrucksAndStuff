package net.forshen.createtrucksandstuff.engine;

import java.util.Set;

/**
 * Create tells the owner of a train what happens to it on the way, and helps to put a derailed one back. These are the
 * texts that name trains, tracks or stations, and that a truck gets in its own words.
 */
public final class TruckDrivingTexts {
    public static final String DERAILED_HINT = "hint.derailed_train";

    /** The Create text keys (without Create's "create." prefix) a truck has its own text for. */
    public static final Set<String> REPLACED_KEYS = Set.of(
        DERAILED_HINT,
        DERAILED_HINT + ".title",
        "train.cannot_relocate_moving",
        "train.relocate",
        "train.relocate.invalid",
        "train.relocate.too_far",
        "train.status",
        "train.status.back_on_track",
        "train.status.collision",
        "train.status.double_portal",
        "train.status.end_of_track",
        "train.status.no_match",
        "train.status.track_missing");

    /** Put before a replaced Create key to get the truck's own translation key for it. */
    public static final String PREFIX = "create_trucksandstuff.truck_driving.";

    private static final String CREATE_PREFIX = "create.";

    /** The whole translation key for a Create text on a truck: its own, or Create's when it has none. */
    public static String ownKey(String key) {
        return (REPLACED_KEYS.contains(key) ? PREFIX : CREATE_PREFIX) + key;
    }

    private TruckDrivingTexts() {
    }
}
