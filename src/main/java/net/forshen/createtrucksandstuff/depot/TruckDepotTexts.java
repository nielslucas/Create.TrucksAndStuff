package net.forshen.createtrucksandstuff.depot;

import java.util.Set;

/**
 * The Truck Depot opens Create's own station screens, whose texts talk about trains, bogeys and Train Casing. These
 * are the texts the depot says in its own words instead; Create's other station texts (schedules, map colour) stay.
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
        "station.train_not_aligned_1");

    /** The name a truck gets when it is assembled at a depot, like Create's "Unnamed Train". */
    public static final String UNNAMED_TRUCK = "create_trucksandstuff.truck.unnamed";

    /** Said when a Truck Casing puts an axle on road track, like Create's "Bogey created". */
    public static final String AXLE_CREATED = "create_trucksandstuff.truck_assembly.axle_created";

    /** Put before a replaced Create key to get the depot's own translation key for it. */
    public static final String PREFIX = "create_trucksandstuff.depot.";

    private TruckDepotTexts() {
    }
}
