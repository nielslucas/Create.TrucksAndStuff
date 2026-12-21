package net.forshen.createtrucksandstuff.cargo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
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
        Floor start = new Floor(y, group);

        if (!inTower(level, start)) {
            return ownCount(level, start);
        }

        // every group of the tower sees the same order, so groups that tie on front and height don't each come first
        List<Floor> tower = collect(level, start).stream()
            .sorted(Comparator.<Floor>comparingInt(floor -> floor.y)
                .thenComparingInt(floor -> floor.group.minX())
                .thenComparingInt(floor -> floor.group.minZ()))
            .toList();
        Direction front = front(level, tower);
        List<TowerFill.Group> groups = new ArrayList<>();
        int total = 0;

        for (Floor member : tower) {
            int capacity = 0;

            for (BlockPos position : positions(member)) {
                BlockState state = level.getBlockState(position);

                // a Corner's packages show nowhere, so they are left out of the tower
                if (!(state.getBlock() instanceof CargoPalletHolder holder) || !holder.holdsCrates(state)) {
                    continue;
                }

                capacity += CratePlan.PACKAGES_PER_PALLET;

                if (level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet) {
                    total += pallet.count();
                }
            }

            groups.add(new TowerFill.Group(capacity, frontDistance(member, front), member.y, below(level, tower, member)));
        }

        return TowerFill.shown(groups, total)[tower.indexOf(start)];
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

    private static int ownCount(BlockGetter level, Floor member) {
        int count = 0;

        for (BlockPos position : positions(member)) {
            if (level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet) {
                count += pallet.count();
            }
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
    private static Direction front(BlockGetter level, List<Floor> tower) {
        for (Floor member : tower) {
            for (BlockPos position : positions(member)) {
                if (level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet && pallet.assemblyDirection != null) {
                    return pallet.assemblyDirection.getOpposite();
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
