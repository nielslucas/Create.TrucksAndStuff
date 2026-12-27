package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.logistics.box.PackageStyles;
import com.simibubi.create.content.trains.station.StationBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import java.util.ArrayList;
import java.util.List;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Side;
import net.forshen.createtrucksandstuff.cargo.CargoPalletBlock;
import net.forshen.createtrucksandstuff.cargo.CargoPalletBlockEntity;
import net.forshen.createtrucksandstuff.cargo.CargoPalletLogic;
import net.forshen.createtrucksandstuff.cargo.CargoPallets;
import net.forshen.createtrucksandstuff.cargo.CratePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** A pallet draws its crates from the package count its client was told, so the scenes only set that count. */
final class CargoScenes {
    private static final int FULL = CratePlan.PACKAGES_PER_PALLET;
    private static final int GROUP_SIZE = 3;
    private static final BlockPos DEPOT = new BlockPos(12, 1, 3);
    private static final BlockPos DEPOT_ROAD = new BlockPos(12, 1, 6);
    private static final BlockPos POSTBOX = new BlockPos(9, 1, 3);
    private static final BlockPos FRONT_AXLE = new BlockPos(11, 2, 6);
    private static final BlockPos REAR_AXLE = new BlockPos(6, 2, 6);
    /** The north-west corner of the truck's floor. */
    private static final BlockPos TRUCK_FLOOR = new BlockPos(5, 3, 5);
    private static final int DRIVE_DISTANCE = 18;
    private static final int DRIVE_TICKS = 70;

    private CargoScenes() {
    }

    static void loading(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        ItemStack box = PackageStyles.getDefaultBox().copy();
        BlockPos pallet = util.grid().at(1, 2, 2);
        BlockPos beltStart = util.grid().at(4, 1, 2);
        BlockPos beltEnd = util.grid().at(2, 1, 2);
        BlockPos funnel = util.grid().at(2, 2, 2);
        Selection belt = util.select().fromTo(2, 1, 2, 4, 1, 4);
        Vec3 palletTop = util.vector().of(1.5, 2.2, 2.5);
        Vec3 crates = util.vector().of(1.5, 2.6, 2);

        scene.title("cargo/loading", "Loading a Cargo Pallet");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(util.select().position(pallet.below()), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(pallet), Direction.DOWN);
        scene.idle(20);

        scene.overlay().showText(80)
            .text("A Cargo Pallet holds 27 packages and shows them as wooden crates")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(palletTop);
        scene.idle(20);
        scene.overlay().showControls(palletTop, Pointing.DOWN, 40).rightClick().withItem(box);
        scene.idle(10);
        load(scene, List.of(pallet), 1);
        scene.idle(60);

        scene.overlay().showText(70)
            .text("Click it with an empty hand to take the last package off")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(crates);
        scene.idle(15);
        scene.overlay().showControls(util.vector().topOf(pallet), Pointing.DOWN, 35).rightClick();
        scene.idle(10);
        load(scene, List.of(pallet), 0);
        scene.idle(55);

        scene.world().setKineticSpeed(belt, 64);
        scene.world().showSection(belt, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(funnel), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
            .text("Funnels can load and unload it too")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(funnel));
        scene.idle(15);

        for (int delivered = 1; delivered <= 3; delivered++) {
            scene.world().createItemOnBelt(beltStart, Direction.EAST, box);
            scene.idle(20);
            scene.world().removeItemsFromBelt(beltEnd);
            scene.world().flapFunnel(funnel, false);
            load(scene, List.of(pallet), delivered);
            scene.idle(5);
        }

        scene.idle(10);
        scene.overlay().showText(90)
            .text("The crates show how full it is, and straps go around a full load")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(crates);
        scene.idle(10);
        fill(scene, List.of(pallet), 3, FULL, 1);
        scene.idle(45);

        scene.overlay().showText(80)
            .text("Only packages go on it, so put other items in a Packager first")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(90);
        scene.markAsFinished();
    }

    static void groups(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos corner = util.grid().at(1, 1, 1);
        List<BlockPos> bottom = square(corner);
        List<BlockPos> top = square(corner.above());
        BlockPos middleOfTop = corner.above().offset(1, 0, 1);
        Selection restOfTop = util.select().layer(2).substract(util.select().position(middleOfTop));
        ItemStack palletItem = CargoPallets.CARGO_PALLET_ITEM.toStack();
        Vec3 firstSeam = util.vector().of(3, 1.9, 1);
        Vec3 rowSeam = util.vector().of(2.5, 2, 2);
        Vec3 loadTop = util.vector().topOf(corner.offset(1, 0, 1));

        scene.title("cargo/groups", "Connecting and Stacking Cargo Pallets");
        scene.configureBasePlate(0, 0, 5);
        load(scene, bottom, bottom.size() * FULL);
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(20);

        scene.overlay().showText(80)
            .text("Click the side of a Cargo Pallet with the Wrench to connect it to the one next to it")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(firstSeam);
        scene.idle(15);
        scene.overlay().showControls(firstSeam, Pointing.DOWN, 40).rightClick().withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        link(scene, corner.east(), Side.EAST);
        scene.idle(65);

        scene.overlay().showText(70)
            .text("Connected pallets show their packages as one load")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(2.5, 1.7, 1));
        scene.idle(15);

        for (int row = 0; row < GROUP_SIZE; row++) {
            link(scene, corner.south(row), Side.EAST);
            link(scene, corner.offset(1, 0, row), Side.EAST);
            scene.idle(10);
        }

        scene.idle(35);
        scene.overlay().showText(80)
            .text("One click joins two whole groups, up to 3×3 pallets")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(rowSeam);
        scene.idle(15);
        scene.overlay().showControls(rowSeam, Pointing.DOWN, 45).rightClick().withItem(AllItems.WRENCH.asStack());

        for (int row = 0; row < GROUP_SIZE - 1; row++) {
            scene.idle(12);
            linkRows(scene, corner.south(row));
        }

        scene.idle(55);
        scene.overlay().showText(90)
            .text("Placed on top of a group, pallets fill the whole layer. Sneak to place just one")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(loadTop);
        scene.idle(15);
        scene.overlay().showControls(loadTop, Pointing.DOWN, 35).rightClick().withItem(palletItem);
        scene.idle(10);
        scene.world().showSection(util.select().position(middleOfTop), Direction.DOWN);
        scene.idle(3);
        scene.world().showSection(restOfTop, Direction.DOWN);
        scene.idle(30);
        fill(scene, top, 0, top.size() * FULL, 9);
        scene.idle(40);

        scene.overlay().showText(80)
            .text("Use the Wrench on a connection again to split the group there")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(90);
        scene.markAsFinished();
    }

    static void truck(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        List<BlockPos> bottom = square(TRUCK_FLOOR);
        List<BlockPos> top = square(TRUCK_FLOOR.above());
        List<BlockPos> pallets = new ArrayList<>(bottom);
        Selection topLayer = util.select().fromTo(5, 4, 5, 7, 4, 7);
        Selection truckBlocks = util.select().fromTo(5, 2, 5, 12, 5, 7).substract(topLayer);
        ItemStack palletItem = CargoPallets.CARGO_PALLET_ITEM.toStack();
        Vec3 floorTop = util.vector().of(6.5, 3.3, 6.5);
        Vec3 floorSide = util.vector().of(6.5, 3.3, 5);
        Vec3 loadSide = util.vector().of(6.5, 4, 5);
        Vec3 postboxTop = util.vector().topOf(POSTBOX);

        pallets.addAll(top);
        scene.title("cargo/truck", "Cargo Pallets on a Truck");
        scene.configureBasePlate(1, 0, 13);
        scene.scaleSceneView(0.65F);
        scene.setSceneOffsetY(-1);
        TruckScenes.aimDepot(scene, util, DEPOT, DEPOT_ROAD);
        scene.world().cycleBlockProperty(DEPOT, StationBlock.ASSEMBLING);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(0, 1, 6, 14, 1, 6), Direction.DOWN);
        scene.world().showSection(util.select().position(DEPOT), Direction.DOWN);
        scene.idle(5);

        ElementLink<WorldSectionElement> truck = scene.world().showIndependentSection(truckBlocks, Direction.DOWN);

        scene.idle(20);
        scene.overlay().showText(90)
            .text("Use a Cargo Pallet on a load floor in the bottom half of its block, and it goes into the floor")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(floorSide);
        scene.idle(15);
        scene.overlay().showControls(floorTop, Pointing.DOWN, 50).rightClick().withItem(palletItem);

        for (BlockPos position : bottom) {
            scene.idle(6);
            scene.world().modifyBlock(position,
                deck -> CargoPallets.twinOf(deck.getBlock()).orElseThrow().withPropertiesOf(deck), true);
        }

        scene.idle(35);
        scene.overlay().showText(60)
            .text("Sneak and use the Wrench to take it out again")
            .placeNearTarget()
            .pointAt(floorSide);
        scene.idle(70);

        scene.overlay().showText(70)
            .text("Here too, pallets connect and stack")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(floorSide);
        scene.idle(15);
        linkSquare(scene, TRUCK_FLOOR);
        scene.idle(15);
        scene.world().showSectionAndMerge(topLayer, Direction.DOWN, truck);
        scene.idle(50);

        scene.world().cycleBlockProperty(DEPOT, StationBlock.ASSEMBLING);
        scene.world().animateTrainStation(DEPOT, true);
        scene.effects().indicateSuccess(DEPOT);
        showPallets(scene, bottom, false);
        ride(scene, top);
        scene.idle(10);
        scene.overlay().showText(70)
            .text("On an assembled truck, empty pallets are not shown")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(floorSide);
        scene.idle(80);

        scene.world().showSection(util.select().position(POSTBOX), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
            .text("Click the Truck Depot with a Postbox and place it nearby")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(postboxTop);
        scene.overlay().showLine(PonderPalette.GREEN, util.vector().centerOf(DEPOT),
            util.vector().centerOf(POSTBOX), 70);
        scene.idle(90);

        scene.overlay().showText(90)
            .text("It loads its packages onto a truck that stops there, unless they are addressed to this Postbox")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(postboxTop);
        scene.idle(20);
        showPallets(scene, bottom, true);
        fill(scene, pallets, 0, pallets.size() * FULL, 9);
        scene.idle(40);

        scene.overlay().showText(70)
            .text("Stacked pallets ride as one tower of crates")
            .placeNearTarget()
            .pointAt(loadSide);
        scene.idle(80);

        scene.overlay().showText(90)
            .text("Where the truck stops next, a Postbox takes off the packages with its address")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(15);
        scene.world().animateTrainStation(DEPOT, false);
        scene.world().moveSection(truck, util.vector().of(DRIVE_DISTANCE, 0, 0), DRIVE_TICKS);
        scene.world().animateBogey(FRONT_AXLE, -DRIVE_DISTANCE, DRIVE_TICKS);
        scene.world().animateBogey(REAR_AXLE, -DRIVE_DISTANCE, DRIVE_TICKS);
        scene.idle(25);
        scene.world().hideIndependentSection(truck, null);
        scene.idle(60);
        scene.markAsFinished();
    }

    // the 3x3 pallets from their north-west corner
    private static List<BlockPos> square(BlockPos corner) {
        List<BlockPos> positions = new ArrayList<>();

        for (int row = 0; row < GROUP_SIZE; row++) {
            for (int column = 0; column < GROUP_SIZE; column++) {
                positions.add(corner.offset(column, 0, row));
            }
        }

        return positions;
    }

    // spreads the packages over the pallets, the first ones full first
    private static void load(CreateSceneBuilder scene, List<BlockPos> pallets, int packages) {
        int remaining = packages;

        for (BlockPos position : pallets) {
            int count = Math.min(remaining, FULL);

            scene.world().modifyBlockEntity(position, CargoPalletBlockEntity.class,
                pallet -> pallet.setClientCount(count));
            remaining -= count;
        }
    }

    private static void fill(CreateSceneBuilder scene, List<BlockPos> pallets, int from, int to, int step) {
        for (int packages = from; packages < to; packages += step) {
            load(scene, pallets, packages);
            scene.idle(2);
        }

        load(scene, pallets, to);
    }

    private static void link(CreateSceneBuilder scene, BlockPos pallet, Side side) {
        BlockPos neighbour = pallet.relative(CargoPalletLogic.direction(side));

        scene.world().modifyBlock(pallet, state -> state.setValue(CargoPalletLogic.linked(side), true), false);
        scene.world().modifyBlock(neighbour,
            state -> state.setValue(CargoPalletLogic.linked(side.opposite()), true), false);
    }

    // connects the row that starts here to the row south of it
    private static void linkRows(CreateSceneBuilder scene, BlockPos rowStart) {
        for (int column = 0; column < GROUP_SIZE; column++) {
            link(scene, rowStart.east(column), Side.SOUTH);
        }
    }

    private static void linkSquare(CreateSceneBuilder scene, BlockPos corner) {
        for (int row = 0; row < GROUP_SIZE; row++) {
            link(scene, corner.south(row), Side.EAST);
            link(scene, corner.offset(1, 0, row), Side.EAST);
        }

        for (int row = 0; row < GROUP_SIZE - 1; row++) {
            linkRows(scene, corner.south(row));
        }
    }

    private static void showPallets(CreateSceneBuilder scene, List<BlockPos> pallets, boolean shown) {
        for (BlockPos position : pallets) {
            scene.world().modifyBlock(position, state -> state.setValue(CargoPalletLogic.PALLET_HIDDEN, !shown), false);
        }
    }

    // on a truck, a pallet on top of another is drawn as crates only. A ponder does not tell a block entity its new
    // state
    private static void ride(CreateSceneBuilder scene, List<BlockPos> pallets) {
        for (BlockPos position : pallets) {
            scene.world().modifyBlock(position, state -> state.setValue(CargoPalletBlock.STACKED, true), false);
            scene.world().modifyBlockEntity(position, CargoPalletBlockEntity.class,
                pallet -> pallet.setBlockState(pallet.getBlockState().setValue(CargoPalletBlock.STACKED, true)));
        }
    }
}
