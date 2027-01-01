package net.forshen.createtrucksandstuff.fixedaxle;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.Train;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.bogey.AxleAttributesData;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyStyles;
import net.forshen.createtrucksandstuff.hitch.TrailerLink;
import net.forshen.createtrucksandstuff.hitch.TrailerLinks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

/** Measures the fixed axles of a truck. An axle without a size stays on the main ruts. */
public final class TrackSizes {
    /** In the bogey data, which Create saves and sends along with the train. */
    private static final String SIZE_KEY = CreateTrucksAndStuff.MOD_ID + ":track_size";

    private TrackSizes() {
    }

    /** The rounded size: what the axle drives with and what its ruts are made from. */
    public static OptionalDouble of(CarriageBogey bogey) {
        double size = measure(bogey);

        return size > 0 ? OptionalDouble.of(TrackSize.rounded(size)) : OptionalDouble.empty();
    }

    /** Keeps the sizes with the train, for when its carriages are not loaded. */
    public static void remember(Train train) {
        for (Carriage carriage : train.carriages) {
            for (CarriageBogey bogey : List.of(carriage.leadingBogey(), carriage.trailingBogey())) {
                remember(bogey);
            }
        }
    }

    private static void remember(CarriageBogey bogey) {
        double size = measure(bogey);

        if (size > 0) {
            bogey.bogeyData.putDouble(SIZE_KEY, size);

            return;
        }

        bogey.bogeyData.remove(SIZE_KEY);
    }

    /** The exact size, or 0 for an axle that stays on the main ruts. */
    private static double measure(CarriageBogey bogey) {
        if (!isFixed(bogey)) {
            return 0;
        }

        Carriage carriage = bogey.carriage;

        if (carriage.isOnTwoBogeys()) {
            return bogey == fixedBogey(carriage) ? carriage.bogeySpacing : 0;
        }

        Optional<TrailerLink> link = TrailerLinks.find(carriage);

        if (link.isPresent()) {
            return trailer(carriage, link.get());
        }

        CompoundTag data = bogey.bogeyData;
        boolean isRemembered = !TrailerLinks.isKnown(carriage) && data.contains(SIZE_KEY, Tag.TAG_DOUBLE);

        return isRemembered ? data.getDouble(SIZE_KEY) : 0;
    }

    private static double trailer(Carriage trailer, TrailerLink link) {
        Carriage tractor = link.tractor();
        List<Carriage> carriages = trailer.train.carriages;
        int trailerIndex = carriages.indexOf(trailer);
        int frontIndex = link.kingpinAhead() ? trailerIndex - 1 : trailerIndex;
        int gap = carriages.get(frontIndex).bogeySpacing + trailer.train.carriageSpacing.get(frontIndex);
        // both measured forwards from the tractor's leading axle
        double trailerAhead = link.kingpinAhead() ? -gap : gap;
        CarriageBogey fixed = fixedBogey(tractor);
        double fixedAhead = fixed == tractor.leadingBogey() ? 0 : -tractor.bogeySpacing;
        double tractorSize = fixed == null ? 0 : measure(fixed);

        return TrackSize.trailer(tractorSize, link.saddleAhead() - fixedAhead, link.saddleAhead() - trailerAhead);
    }

    /** The axle that cuts corners; with two fixed ones the front one keeps to the road. */
    @Nullable
    private static CarriageBogey fixedBogey(Carriage carriage) {
        if (isFixed(carriage.trailingBogey())) {
            return carriage.trailingBogey();
        }

        return isFixed(carriage.leadingBogey()) ? carriage.leadingBogey() : null;
    }

    private static boolean isFixed(CarriageBogey bogey) {
        return bogey.getStyle() == TruckBogeyStyles.TRUCK && !AxleAttributesData.read(bogey.bogeyData).steering();
    }
}
