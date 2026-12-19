package net.forshen.createtrucksandstuff.hitch;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.forshen.createtrucksandstuff.frame.TruckKingpinBlock;
import net.forshen.createtrucksandstuff.frame.TruckSaddleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;

/**
 * Finds the carriage whose Truck Saddle a trailer carriage rests on. The answer is cached per carriage once it is
 * known; it is not known while a carriage it depends on has no loaded entity.
 */
public final class TrailerLinks {
    /**
     * The cached answer holds no carriage: the tractor would keep its train, and so the trailer key, alive.
     * {@code tractorOffset} is the tractor's index in the train minus the trailer's.
     */
    private record CachedLink(int tractorOffset, boolean kingpinAhead, double saddleAhead) {
    }

    private static final Optional<CachedLink> NO_LINK = Optional.empty();
    // client and server threads share it in single player
    private static final Map<Carriage, Optional<CachedLink>> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private TrailerLinks() {
    }

    public static Optional<TrailerLink> find(Carriage trailer) {
        Optional<CachedLink> cached = CACHE.get(trailer);

        if (cached == null) {
            cached = compute(trailer);

            if (cached == null) {
                return Optional.empty();
            }

            CACHE.put(trailer, cached);
        }

        return cached.flatMap(link -> toLink(trailer, link));
    }

    /** Whether one of the two neighbouring carriages rests on the other's Truck Saddle. */
    public static boolean isSaddleCoupled(Carriage front, Carriage back) {
        boolean backIsTrailer = find(back).filter(link -> link.tractor() == front).isPresent();

        return backIsTrailer || find(front).filter(link -> link.tractor() == back).isPresent();
    }

    private static Optional<TrailerLink> toLink(Carriage trailer, CachedLink link) {
        List<Carriage> carriages = trailer.train.carriages;
        int tractorIndex = carriages.indexOf(trailer) + link.tractorOffset();

        if (tractorIndex < 0 || tractorIndex >= carriages.size()) {
            return Optional.empty();
        }

        return Optional.of(new TrailerLink(carriages.get(tractorIndex), link.kingpinAhead(), link.saddleAhead()));
    }

    /** The answer to cache, or null when it is not known yet. */
    private static Optional<CachedLink> compute(Carriage trailer) {
        if (trailer.isOnTwoBogeys()) {
            return NO_LINK;
        }

        CarriageContraption trailerContraption = contraptionOf(trailer);

        if (trailerContraption == null) {
            return null;
        }

        double[] kingpins = aheadOfBlocks(trailerContraption, block -> block instanceof TruckKingpinBlock);

        if (kingpins.length == 0) {
            return NO_LINK;
        }

        // with several kingpins, the one farthest from the bogey
        double kingpinAhead = 0;

        for (double ahead : kingpins) {
            kingpinAhead = Math.abs(ahead) > Math.abs(kingpinAhead) ? ahead : kingpinAhead;
        }

        boolean isKingpinAhead = kingpinAhead > 0;
        int tractorOffset = isKingpinAhead ? -1 : 1;
        List<Carriage> carriages = trailer.train.carriages;
        int tractorIndex = carriages.indexOf(trailer) + tractorOffset;

        if (tractorIndex < 0 || tractorIndex >= carriages.size()) {
            return NO_LINK;
        }

        CarriageContraption tractorContraption = contraptionOf(carriages.get(tractorIndex));

        if (tractorContraption == null) {
            return null;
        }

        double[] saddles = aheadOfBlocks(tractorContraption, block -> block instanceof TruckSaddleBlock);

        if (saddles.length == 0) {
            return NO_LINK;
        }

        // with several saddles, the one nearest the trailer
        double saddleAhead = isKingpinAhead ? Double.MAX_VALUE : -Double.MAX_VALUE;

        for (double ahead : saddles) {
            saddleAhead = isKingpinAhead ? Math.min(saddleAhead, ahead) : Math.max(saddleAhead, ahead);
        }

        return Optional.of(new CachedLink(tractorOffset, isKingpinAhead, saddleAhead));
    }

    private static CarriageContraption contraptionOf(Carriage carriage) {
        CarriageContraptionEntity entity = carriage.anyAvailableEntity();

        if (entity == null) {
            return null;
        }

        Contraption contraption = entity.getContraption();

        return contraption instanceof CarriageContraption carriageContraption ? carriageContraption : null;
    }

    /** How far ahead of the leading bogey each matching block is. */
    private static double[] aheadOfBlocks(CarriageContraption contraption, Predicate<Block> matches) {
        Direction front = contraption.getAssemblyDirection();
        Direction.Axis axis = front.getAxis();
        int axisStep = front.getAxisDirection().getStep();

        return contraption.getBlocks().entrySet().stream()
            .filter(entry -> matches.test(entry.getValue().state().getBlock()))
            .map(Map.Entry::getKey)
            .mapToDouble((BlockPos position) -> TrailerHitch.ahead(position.get(axis), axisStep))
            .toArray();
    }
}
