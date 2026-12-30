package net.forshen.createtrucksandstuff.depot;

import java.util.Set;

/**
 * The Truck Depot opens Create's own station screens and gives Create's own messages when a truck can't be assembled,
 * whose texts talk about trains, bogeys and Train Casing. These are the texts the depot says in its own words instead;
 * Create's other station texts (schedules, map colour) stay.
 */
public final class TruckDepotTexts {
    /** The Create text keys (without Create's "create." prefix) the depot has its own text for. */
    public static final Set<String> REPLACED_KEYS = Set.of(
        "station.assemble_train",
        "station.assembly_title",
        "station.carriage_number",
        "station.create_train",
        "station.disassemble_train",
        "station.how_to",
        "station.how_to_1",
        "station.how_to_2",
        "station.idle",
        "station.more_bogeys",
        "station.no_assembly_curve",
        "station.no_assembly_curve_1",
        "station.no_assembly_diagonal",
        "station.no_assembly_diagonal_1",
        "station.no_bogeys",
        "station.one_bogey",
        "station.train_not_aligned",
        "station.train_not_aligned_1",
        "train_assembly.bogey_created",
        "train_assembly.bogeys_too_close",
        "train_assembly.frontmost_bogey_at_station",
        "train_assembly.no_bogeys",
        "train_assembly.no_controls",
        "train_assembly.not_connected_in_order",
        "train_assembly.nothing_attached",
        "train_assembly.requires_casing",
        "train_assembly.sideways_controls",
        "train_assembly.single_bogey_carriage",
        "train_assembly.too_many_bogeys");

    /** The name a truck gets when it is assembled at a depot, like Create's "Unnamed Train". */
    public static final String UNNAMED_TRUCK = "create_trucksandstuff.truck.unnamed";

    /** Put before a replaced Create key to get the depot's own translation key for it. */
    public static final String PREFIX = "create_trucksandstuff.depot.";

    /** Said when a Truck Casing puts an axle on road track, like Create's "Bogey created". */
    public static final String AXLE_CREATED = PREFIX + "train_assembly.bogey_created";

    private static final String CREATE_PREFIX = "create.";

    /** The depot's own translation key for a Create text, or the same key when the depot has no text of its own. */
    public static String ownKey(String key) {
        if (!key.startsWith(CREATE_PREFIX)) {
            return key;
        }

        String replacedKey = key.substring(CREATE_PREFIX.length());

        return REPLACED_KEYS.contains(replacedKey) ? PREFIX + replacedKey : key;
    }

    private TruckDepotTexts() {
    }
}
