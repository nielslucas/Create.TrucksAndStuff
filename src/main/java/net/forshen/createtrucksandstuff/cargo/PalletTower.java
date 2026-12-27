package net.forshen.createtrucksandstuff.cargo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Cell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * A tower of stacked Cargo Pallets on a truck or train: the groups of {@link CargoPalletBlock#STACKED} pallets and the
 * groups they stand on. Its packages are drawn as one load, handed out per group by {@link TowerFill}.
 */
public final class PalletTower {
    /** What is known about the pallets themselves, next to their blocks. */
    public interface Loads {
        /** The packages on the pallet at {@code position}; 0 without a pallet. */
        int count(BlockPos position);

        /** The assembly direction of the truck the pallet rides on; null off a truck. */
        @Nullable
        Direction assemblyDirection(BlockPos position);
    }

    // one group of the tower, at its block height
    private record Floor(int y, CargoGroup group) {
    }

    private PalletTower() {
    }

    /**
     * The package count {@code group} at height {@code y} draws: in a tower its share of the whole tower's packages,
     * else the packages of its own holders.
     */
    public static int count(BlockGetter level, CargoGroup group, int y) {
        return count(level, blockEntityLoads(level), new Floor(y, group));
    }

    /**
     * Whether anything lies on the group of the pallet at {@code position}: crates it draws, or packages on a Corner,
     * which show nowhere.
     */
    public static boolean loaded(BlockGetter level, Loads loads, BlockPos position) {
        Floor floor = groupAt(level, position);

        if (count(level, loads, floor) > 0) {
            return true;
        }

        return positions(floor).stream()
            .anyMatch(member -> !holdsCrates(level.getBlockState(member)) && loads.count(member) > 0);
    }

    private static Loads blockEntityLoads(BlockGetter level) {
        return new Loads() {
            @Override
            public int count(BlockPos position) {
                return level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet ? pallet.count() : 0;
            }

            @Override
            @Nullable
            public Direction assemblyDirection(BlockPos position) {
                return level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet ? pallet.assemblyDirection : null;
            }
        };
    }

    private static int count(BlockGetter level, Loads loads, Floor start) {
        if (!inTower(level, start)) {
            return ownCount(loads, start);
        }

        List<Floor> tower = sorted(collect(level, start));
        int total = 0;

        for (Floor member : tower) {
            for (BlockPos position : cratePositions(level, member)) {
                total += loads.count(position);
            }
        }

        return TowerFill.shown(fillGroups(level, tower, front(loads, tower)), total)[tower.indexOf(start)];
    }

    /**
     * Closes the gaps in a truck's load after its Postbox took packages out: packages move from the back and the top to
     * the front and the bottom, in the order the towers are drawn, so the pallets really hold what the truck shows. A
     * Corner keeps its own packages.
     */
    public static void settle(BlockGetter level, Map<BlockPos, CargoPalletMountedStorage> pallets, Direction front) {
        Set<Floor> found = new HashSet<>();
        int total = 0;

        for (Map.Entry<BlockPos, CargoPalletMountedStorage> entry : pallets.entrySet()) {
            if (!holdsCrates(level.getBlockState(entry.getKey()))) {
                continue;
            }

            found.add(groupAt(level, entry.getKey()));
            total += entry.getValue().count();
        }

        List<Floor> floors = sorted(found);
        int[] shown = TowerFill.shown(fillGroups(level, floors, front), total);
        List<CargoPalletMountedStorage> order = new ArrayList<>();
        List<Integer> targets = new ArrayList<>();

        for (int index = 0; index < shown.length; index++) {
            int remaining = shown[index];
            List<BlockPos> positions = new ArrayList<>(cratePositions(level, floors.get(index)));

            positions.sort(FrontFirstStorage.frontFirst(front.getOpposite()));

            for (BlockPos position : positions) {
                CargoPalletMountedStorage pallet = pallets.get(position);

                if (pallet == null) {
                    continue;
                }

                int target = Math.min(remaining, CratePlan.PACKAGES_PER_PALLET);

                order.add(pallet);
                targets.add(target);
                remaining -= target;
            }
        }

        int[] counts = order.stream().mapToInt(CargoPalletMountedStorage::count).toArray();

        for (TowerFill.Move move : TowerFill.moves(counts, targets.stream().mapToInt(Integer::intValue).toArray())) {
            order.get(move.from()).moveOneTo(order.get(move.to()));
        }
    }

    // always the same order, so groups that tie on front and height don't each come first
    private static List<Floor> sorted(Collection<Floor> floors) {
        return floors.stream()
            .sorted(Comparator.<Floor>comparingInt(floor -> floor.y)
                .thenComparingInt(floor -> floor.group.minX())
                .thenComparingInt(floor -> floor.group.minZ()))
            .toList();
    }

    private static List<TowerFill.Group> fillGroups(BlockGetter level, List<Floor> floors, @Nullable Direction front) {
        List<TowerFill.Group> groups = new ArrayList<>();

        for (Floor member : floors) {
            int capacity = cratePositions(level, member).size() * CratePlan.PACKAGES_PER_PALLET;

            groups.add(new TowerFill.Group(capacity, frontDistance(member, front), member.y, below(level, floors, member)));
        }

        return groups;
    }

    // a Corner's packages show nowhere, so they are left out of the tower
    private static List<BlockPos> cratePositions(BlockGetter level, Floor member) {
        return positions(member).stream().filter(position -> holdsCrates(level.getBlockState(position))).toList();
    }

    private static boolean holdsCrates(BlockState state) {
        return state.getBlock() instanceof CargoPalletHolder holder && holder.holdsCrates(state);
    }

    // a group is in a tower when it is stacked or a stacked pallet stands on it
    private static boolean inTower(BlockGetter level, Floor member) {
        for (BlockPos position : positions(member)) {
            if (stacked(level.getBlockState(position)) || stacked(level.getBlockState(position.above()))) {
                return true;
            }
        }

        return false;
    }

    private static int ownCount(Loads loads, Floor member) {
        int count = 0;

        for (BlockPos position : positions(member)) {
            count += loads.count(position);
        }

        return count;
    }

    // every group reachable down from a stacked group and up to a stacked group, starting at start
    private static List<Floor> collect(BlockGetter level, Floor start) {
        List<Floor> tower = new ArrayList<>();
        Deque<Floor> open = new ArrayDeque<>();

        tower.add(start);
        open.add(start);

        while (!open.isEmpty()) {
            Floor member = open.poll();

            for (BlockPos position : positions(member)) {
                Set<Floor> neighbours = new HashSet<>();

                if (stacked(level.getBlockState(position)) && level.getBlockState(position.below()).getBlock() instanceof CargoPalletHolder) {
                    neighbours.add(groupAt(level, position.below()));
                }

                if (stacked(level.getBlockState(position.above()))) {
                    neighbours.add(groupAt(level, position.above()));
                }

                for (Floor neighbour : neighbours) {
                    if (tower.contains(neighbour)) {
                        continue;
                    }

                    tower.add(neighbour);
                    open.add(neighbour);
                }
            }
        }

        return tower;
    }

    // the tower's groups this stacked group stands on; none for the bottom groups
    private static Set<Integer> below(BlockGetter level, List<Floor> tower, Floor member) {
        Set<Integer> below = new HashSet<>();

        for (BlockPos position : positions(member)) {
            if (!stacked(level.getBlockState(position))) {
                continue;
            }

            int index = tower.indexOf(groupAt(level, position.below()));

            if (index >= 0) {
                below.add(index);
            }
        }

        return below;
    }

    // the truck's front, from the assembly direction every pallet on it was given; null off a truck
    @Nullable
    private static Direction front(Loads loads, List<Floor> tower) {
        for (Floor member : tower) {
            for (BlockPos position : positions(member)) {
                Direction assemblyDirection = loads.assemblyDirection(position);

                if (assemblyDirection != null) {
                    return assemblyDirection.getOpposite();
                }
            }
        }

        return null;
    }

    // how far back the group's frontmost cell is, as FrontFirstStorage orders the storages; 0 without a front
    private static int frontDistance(Floor member, @Nullable Direction front) {
        if (front == null) {
            return 0;
        }

        int distance = Integer.MAX_VALUE;

        for (Cell cell : member.group.cells()) {
            distance = Math.min(distance, -(cell.x() * front.getStepX() + cell.z() * front.getStepZ()));
        }

        return distance;
    }

    private static Floor groupAt(BlockGetter level, BlockPos position) {
        Cell cell = new Cell(position.getX(), position.getZ());

        return new Floor(position.getY(), CargoGroup.of(cell, CargoPalletLogic.links(level, position.getY())));
    }

    private static List<BlockPos> positions(Floor member) {
        return member.group.cells().stream().map(cell -> new BlockPos(cell.x(), member.y, cell.z())).toList();
    }

    private static boolean stacked(BlockState state) {
        return state.getBlock() instanceof CargoPalletBlock && state.getValue(CargoPalletBlock.STACKED);
    }
}
