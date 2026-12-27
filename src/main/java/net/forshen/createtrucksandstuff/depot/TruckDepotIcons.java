package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TrainIconType;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import net.createmod.catnip.gui.element.ScreenElement;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.engine.TruckEngines;
import net.minecraft.resources.ResourceLocation;

/**
 * Client only: the truck icons that take the place of Create's trains in the station screens. Drawn in
 * art/truck_depot_icons.pxl.
 */
public final class TruckDepotIcons {
    private static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID,
        "textures/gui/truck_depot_icons.png");
    private static final int BUTTON_ICON_Y = 16;
    private static final int BUTTON_ICON_WIDTH = 24;
    private static final int BUTTON_ICON_HEIGHT = 16;

    private static final ScreenElement NEW_TRUCK = buttonIcon(0);
    private static final ScreenElement DISASSEMBLE_TRUCK = buttonIcon(1);
    private static final ScreenElement ASSEMBLE_TRUCK = buttonIcon(2);
    private static final TrainIconType TRUCK = new TruckIcon();

    private TruckDepotIcons() {
    }

    /** The truck version of a train icon on a button; any other icon stays as it is. */
    public static ScreenElement forButton(ScreenElement icon) {
        if (icon == AllGuiTextures.I_NEW_TRAIN) {
            return NEW_TRUCK;
        }

        if (icon == AllGuiTextures.I_DISASSEMBLE_TRAIN) {
            return DISASSEMBLE_TRUCK;
        }

        return icon == AllGuiTextures.I_ASSEMBLE_TRAIN ? ASSEMBLE_TRUCK : icon;
    }

    /** The truck icon for a truck; a train keeps its own. */
    public static TrainIconType forTrain(Train train, TrainIconType icon) {
        return TruckEngines.isTruck(train) ? TRUCK : icon;
    }

    private static ScreenElement buttonIcon(int column) {
        return (graphics, x, y) -> graphics.blit(SHEET, x, y, column * BUTTON_ICON_WIDTH, BUTTON_ICON_Y,
            BUTTON_ICON_WIDTH, BUTTON_ICON_HEIGHT);
    }

    /** A tractor with trailers. It is not in Create's registry, so it is never saved and trains cannot choose it. */
    private static final class TruckIcon extends TrainIconType {
        private static final int LONG_TRAILER_SPACING = 9;

        private TruckIcon() {
            super(ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "truck"), SHEET, 0, 0);
        }

        @Override
        public int getIconWidth(int lengthOrEngine) {
            return isShortTrailer(lengthOrEngine) ? 13 : 19;
        }

        @Override
        public int getIconOffset(int lengthOrEngine) {
            if (lengthOrEngine < 0) {
                return 0;
            }

            // on one axle: a trailer that rests on a Truck Saddle
            if (lengthOrEngine == 0) {
                return 20;
            }

            return isShortTrailer(lengthOrEngine) ? 40 : 54;
        }

        private static boolean isShortTrailer(int lengthOrEngine) {
            return lengthOrEngine > 0 && lengthOrEngine < LONG_TRAILER_SPACING;
        }
    }
}
