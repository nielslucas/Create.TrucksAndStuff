package net.forshen.createtrucksandstuff.hitch;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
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
import net.forshen.createtrucksandstuff.hitch.TrailerHitch.HitchBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the carriage whose Truck Saddle a trailer carriage rests on. The answer is cached per carriage once it is
 * known, until the carriage gets other neighbours: other mods can uncouple a train and couple it again. It is not
 * known while a carriage it depends on has no loaded entity.
 */
public final class TrailerLinks {
    /**
     * The cached answer holds no carriage: the tractor would keep its train, and so the trailer key, alive.
     * {@code tractorOffset} is the tractor's index in the train minus the trailer's.
     */
    private record CachedLink(int tractorOffset, boolean kingpinAhead, double saddleAhead) {
    }

    /** An answer, and the neighbours it holds for. */
    private record CachedAnswer(CachedLink link, Neighbours<Carriage> neighbours) {
    }

    /** The answer for a carriage that surely rests on no saddle. A real link never has offset 0. */
    private static final CachedLink NO_LINK = new CachedLink(0, false, 0);
    // client and server threads share it in single player
    private static final Map<Carriage, CachedAnswer> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private TrailerLinks() {
    }

    public static Optional<TrailerLink> find(Carriage trailer) {
        List<Carriage> carriages = trailer.train.carriages;
        int trailerIndex = carriages.indexOf(trailer);

        // taken off its train, and not on another one yet
        if (trailerIndex < 0) {
            return Optional.empty();
        }

        CachedAnswer cached = CACHE.get(trailer);

        if (cached != null && cached.neighbours().stillAround(carriages, trailerIndex)) {
            return toLink(trailer, cached.link());
        }

        Neighbours<Carriage> neighbours = Neighbours.of(carriages, trailerIndex);
        Optional<CachedLink> computed = compute(trailer);

        // client and server may both compute and put between get and put: harmless, same answer
        computed.ifPresent(link -> CACHE.put(trailer, new CachedAnswer(link, neighbours)));

        return computed.flatMap(link -> toLink(trailer, link));
    }

    /** Whether {@link #find} gave a sure answer; not while an entity it depends on is not loaded. */
    public static boolean isKnown(Carriage trailer) {
        List<Carriage> carriages = trailer.train.carriages;
        int trailerIndex = carriages.indexOf(trailer);
        CachedAnswer cached = CACHE.get(trailer);

        return trailerIndex >= 0 && cached != null && cached.neighbours().stillAround(carriages, trailerIndex);
    }

    /** Whether one of the two neighbouring carriages rests on the other's Truck Saddle. */
    public static boolean isSaddleCoupled(Carriage front, Carriage back) {
        boolean backIsTrailer = find(back).filter(link -> link.tractor() == front).isPresent();

        return backIsTrailer || find(front).filter(link -> link.tractor() == back).isPresent();
    }

    /**
     * Whether the tractor's anchors can be used to place the trailer. On the client a carriage's anchors only move in its
     * own entity tick, and Create keeps the last ones when that entity leaves the client, so without the tractor's entity
     * its anchors may be old. The server moves every carriage's anchors each train tick (Carriage.travel), entity or not. A
     * carriage without an entity here is only updated by the server.
     */
    public static boolean canFollow(Carriage trailer, TrailerLink link, ResourceKey<Level> dimension) {
        DimensionalCarriageEntity trailerDimensional = trailer.getDimensionalIfPresent(dimension);
        DimensionalCarriageEntity tractorDimensional = link.tractor().getDimensionalIfPresent(dimension);

        if (!hasAnchors(trailerDimensional) || !hasAnchors(tractorDimensional)) {
            return false;
        }

        CarriageContraptionEntity trailerEntity = trailerDimensional.entity.get();
        boolean isClient = trailerEntity != null && trailerEntity.level().isClientSide();

        return !isClient || tractorDimensional.entity.get() != null;
    }

    private static boolean hasAnchors(@Nullable DimensionalCarriageEntity dimensional) {
        return dimensional != null && dimensional.positionAnchor != null
            && dimensional.rotationAnchors.getFirst() != null && dimensional.rotationAnchors.getSecond() != null;
    }

    private static Optional<TrailerLink> toLink(Carriage trailer, CachedLink link) {
        if (link.equals(NO_LINK)) {
            return Optional.empty();
        }

        List<Carriage> carriages = trailer.train.carriages;
        int tractorIndex = carriages.indexOf(trailer) + link.tractorOffset();

        if (tractorIndex < 0 || tractorIndex >= carriages.size()) {
            return Optional.empty();
        }

        return Optional.of(new TrailerLink(carriages.get(tractorIndex), link.kingpinAhead(), link.saddleAhead()));
    }

    /**
     * The answer to cache: a link or {@link #NO_LINK}, or empty when it is not known yet. A link needs a Truck Kingpin of
     * the trailer right on top of a Truck Saddle of the neighbouring carriage on the kingpin's side.
     */
    private static Optional<CachedLink> compute(Carriage trailer) {
        if (trailer.isOnTwoBogeys()) {
            return Optional.of(NO_LINK);
        }

        CarriageContraption trailerContraption = contraptionOf(trailer);

        if (trailerContraption == null) {
            return Optional.empty();
        }

        List<HitchBlock> kingpins = hitchBlocks(trailerContraption, block -> block instanceof TruckKingpinBlock);

        for (boolean kingpinAhead : new boolean[] {true, false}) {
            Optional<CachedLink> link = linkTowards(trailer, kingpins, kingpinAhead);

            if (link.isEmpty() || !link.get().equals(NO_LINK)) {
                return link;
            }
        }

        return Optional.of(NO_LINK);
    }

    /** The link to the neighbour on one side of the trailer's axle or {@link #NO_LINK}, or empty when it is not known yet. */
    private static Optional<CachedLink> linkTowards(Carriage trailer, List<HitchBlock> kingpins, boolean kingpinAhead) {
        List<HitchBlock> sideKingpins = kingpins.stream()
            .filter(kingpin -> kingpin.ahead() > 0 == kingpinAhead)
            .toList();
        List<Carriage> carriages = trailer.train.carriages;
        int trailerIndex = carriages.indexOf(trailer);
        int tractorOffset = TrailerHitch.tractorOffset(kingpinAhead);
        int tractorIndex = trailerIndex + tractorOffset;

        if (sideKingpins.isEmpty() || tractorIndex < 0 || tractorIndex >= carriages.size()) {
            return Optional.of(NO_LINK);
        }

        CarriageContraption tractorContraption = contraptionOf(carriages.get(tractorIndex));

        if (tractorContraption == null) {
            return Optional.empty();
        }

        int frontIndex = Math.min(trailerIndex, tractorIndex);
        int gap = carriages.get(frontIndex).bogeySpacing + trailer.train.carriageSpacing.get(frontIndex);

        for (HitchBlock saddle : hitchBlocks(tractorContraption, block -> block instanceof TruckSaddleBlock)) {
            for (HitchBlock kingpin : sideKingpins) {
                if (TrailerHitch.linesUp(kingpin, saddle, kingpinAhead, gap)) {
                    return Optional.of(new CachedLink(tractorOffset, kingpinAhead, saddle.ahead()));
                }
            }
        }

        return Optional.of(NO_LINK);
    }

    @Nullable
    private static CarriageContraption contraptionOf(Carriage carriage) {
        CarriageContraptionEntity entity = carriage.anyAvailableEntity();

        if (entity == null) {
            return null;
        }

        Contraption contraption = entity.getContraption();

        return contraption instanceof CarriageContraption carriageContraption ? carriageContraption : null;
    }

    /**
     * Where each matching block is, measured from the leading bogey. Every carriage of a train is measured from a bogey
     * on the same track line, so the sideways coordinate and the height compare between carriages.
     */
    private static List<HitchBlock> hitchBlocks(CarriageContraption contraption, Predicate<Block> matches) {
        Direction front = contraption.getAssemblyDirection();
        Direction.Axis alongAxis = front.getAxis();
        Direction.Axis sidewaysAxis = front.getClockWise().getAxis();
        int axisStep = front.getAxisDirection().getStep();

        return contraption.getBlocks().entrySet().stream()
            .filter(entry -> matches.test(entry.getValue().state().getBlock()))
            .map(Map.Entry::getKey)
            .map((BlockPos position) -> new HitchBlock(TrailerHitch.ahead(position.get(alongAxis), axisStep),
                position.get(sidewaysAxis), position.getY()))
            .toList();
    }
}
