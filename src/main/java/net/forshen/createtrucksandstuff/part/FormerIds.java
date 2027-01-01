package net.forshen.createtrucksandstuff.part;

import java.util.List;
import java.util.Map;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The ids that blocks and items had before they were renamed. Worlds saved with a former id load the block or item under
 * its id of now. Every id stands for the light and the Industrial one.
 */
public final class FormerIds {
    // former id -> id of now
    private static final Map<String, String> RENAMED = Map.ofEntries(
        Map.entry("truck_casing_stairs", "steel_stairs"),
        Map.entry("truck_casing_stairs_connected", "steel_stairs_connected"),
        Map.entry("truck_casing_slab", "steel_slab"),
        Map.entry("truck_casing_slab_connected", "steel_slab_connected"),
        Map.entry("truck_casing_beam", "steel_beam"),
        Map.entry("truck_casing_beam_connected", "steel_beam_connected"),
        Map.entry("truck_body_panel", "steel_panel"),
        Map.entry("smooth_truck_body_panel", "smooth_steel_panel"),
        Map.entry("truck_glass_pane", "steel_glass_pane"),
        Map.entry("truck_glass_pane_connected", "steel_glass_pane_connected"),
        Map.entry("truck_glass_edge_pane", "steel_glass_edge_pane"),
        Map.entry("truck_glass_half_edge_pane", "steel_glass_half_edge_pane"),
        Map.entry("steel_pipe", "steel_fluid_pipe"),
        Map.entry("truck_steel_deck", "steel_deck"),
        Map.entry("truck_steel_deck_with_cargo_pallet", "steel_deck_with_cargo_pallet"),
        Map.entry("truck_steel_deck_corner", "steel_deck_corner"),
        Map.entry("truck_steel_deck_corner_with_cargo_pallet", "steel_deck_corner_with_cargo_pallet"),
        Map.entry("truck_steel_deck_step", "steel_deck_step"),
        Map.entry("truck_steel_deck_raised_step", "steel_deck_raised_step"));

    private FormerIds() {
    }

    public static void register(IEventBus modEventBus) {
        List<DeferredRegister<?>> registers = List.of(DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID),
            DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID));

        for (DeferredRegister<?> register : registers) {
            RENAMED.forEach((formerId, id) -> addAliases(register, formerId, id));
            register.register(modEventBus);
        }
    }

    private static void addAliases(DeferredRegister<?> register, String formerId, String id) {
        Looks<ResourceLocation> former = Looks.of(formerId, FormerIds::modResource);
        Looks<ResourceLocation> current = Looks.of(id, FormerIds::modResource);

        register.addAlias(former.light(), current.light());
        register.addAlias(former.industrial(), current.industrial());
    }

    private static ResourceLocation modResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, path);
    }
}
