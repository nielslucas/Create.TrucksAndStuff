package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.simibubi.create.foundation.ponder.element.BeltItemElement;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.waterjet.WaterjetBlockEntity;
import net.forshen.createtrucksandstuff.waterjet.WaterjetTankBlockEntity;
import net.forshen.createtrucksandstuff.waterjet.Waterjets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** No recipe runs in a ponder: the scenes play each cut and put its part down themselves. */
final class WaterjetScenes {
    private static final float SPEED = 32;
    // how long a cut and three cuts in one go last at that speed
    private static final int CUT_PROGRESS = 240;
    private static final int CUT_TICKS = 60;
    private static final int LONG_CUT_PROGRESS = 480;
    private static final int LONG_CUT_TICKS = 120;
    private static final int BELT_LENGTH = 5;
    // from the middle of the first belt block to the middle below the Waterjet
    private static final int BELT_TICKS = 31;
    private static final int TANK_FILLS = 8;
    private static final int WATER_PER_FILL = 750;

    private WaterjetScenes() {
    }

    static void cutting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos waterjet = util.grid().at(2, 3, 2);
        BlockPos tank = waterjet.above();
        BlockPos depot = util.grid().at(2, 1, 2);
        BlockPos pump = util.grid().at(2, 4, 3);
        BlockPos waterSource = util.grid().at(2, 1, 4);
        Vec3 waterjetSide = util.vector().blockSurface(waterjet, Direction.WEST);
        Vec3 depotTop = util.vector().topOf(depot);

        scene.title("waterjet/cutting", "Cutting Steel with the Waterjet");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().setBlock(tank, looseTank(), false);
        fill(scene, waterSource);
        scene.idle(10);
        scene.world().showSection(util.select().position(depot), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(waterjet), Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(70)
            .text("The Waterjet cuts steel parts beneath it with a jet of water")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(waterjetSide);
        scene.idle(80);

        scene.world().showSection(util.select().position(tank), Direction.DOWN);
        scene.idle(15);
        scene.world().setBlock(tank, Waterjets.WATERJET_TANK.get().defaultBlockState(), false);
        scene.effects().indicateSuccess(tank);
        scene.idle(5);
        scene.overlay().showText(70)
            .text("A Fluid Tank on top becomes one with it and holds the water")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(tank, Direction.WEST));
        scene.idle(80);

        scene.world().showSection(util.select().fromTo(2, 1, 4, 2, 4, 4), Direction.NORTH);
        scene.idle(5);
        scene.world().showSection(util.select().position(pump), Direction.NORTH);
        scene.idle(5);
        scene.world().showSection(util.select().position(4, 0, 5), Direction.UP);
        scene.world().showSection(util.select().fromTo(3, 1, 3, 3, 4, 5), Direction.WEST);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(3, 1, 2, 3, 3, 2), Direction.WEST);
        scene.idle(10);
        turnCuttingGears(scene, util);
        scene.world().propagatePipeChange(pump);
        scene.effects().indicateSuccess(waterjet);
        scene.overlay().showText(70)
            .text("Use a Mechanical Pump to fill it from the top or the sides")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(pump, Direction.WEST));

        for (int fill = 0; fill < TANK_FILLS; fill++) {
            scene.idle(10);
            scene.world().modifyBlockEntity(tank, WaterjetTankBlockEntity.class, waterjetTank -> waterjetTank.tank()
                .getPrimaryHandler().fill(new FluidStack(Fluids.WATER, WATER_PER_FILL), FluidAction.EXECUTE));
        }

        scene.overlay().showText(60)
            .text("A Cogwheel next to the Waterjet powers it")
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(waterjet.east(), Direction.NORTH));
        scene.idle(70);

        ItemStack casing = TruckDepots.TRUCK_CASING.light().toStack();
        ItemStack fullBlock = TruckFrames.TRUCK_FENDER_FULL_BLOCK.light().toStack();
        ItemStack halfBlock = TruckFrames.TRUCK_FENDER_HALF_BLOCK.light().toStack();
        ItemStack fender = TruckFrames.TRUCK_FENDER.light().toStack();

        scene.overlay().showText(60)
            .text("Put a Truck Casing on a Depot below it")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(depot, Direction.WEST));
        scene.idle(20);
        scene.overlay().showControls(depotTop, Pointing.RIGHT, 30).rightClick().withItem(casing);
        scene.idle(10);
        scene.world().createItemOnBeltLike(depot, Direction.NORTH, casing);
        scene.idle(20);
        cut(scene, waterjet, depot, casing, fullBlock);
        scene.overlay().showControls(depotTop, Pointing.RIGHT, 60).withItem(fullBlock);
        scene.overlay().showText(70)
            .text("Each cut makes the next part, one step closer to a Truck Fender")
            .attachKeyFrame()
            .independent(20);
        scene.idle(80);

        scene.overlay().showText(70)
            .text("Take the part off and put it back to cut it one step further")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(depot, Direction.WEST));
        putBack(scene, depot, depotTop, fullBlock);
        cut(scene, waterjet, depot, fullBlock, halfBlock);
        scene.overlay().showControls(depotTop, Pointing.RIGHT, 30).withItem(halfBlock);
        scene.idle(40);
        putBack(scene, depot, depotTop, halfBlock);
        cut(scene, waterjet, depot, halfBlock, fender);
        scene.overlay().showControls(depotTop, Pointing.RIGHT, 60).withItem(fender);
        scene.idle(70);
        scene.markAsFinished();
    }

    static void filter(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos waterjet = util.grid().at(2, 3, 2);
        BlockPos beltStart = util.grid().at(4, 1, 2);
        Vec3 waterjetSide = util.vector().blockSurface(waterjet, Direction.WEST);
        Vec3 belowWaterjet = util.vector().topOf(2, 1, 2);
        Vec3 filterSlot = util.vector().of(2.5, 3.8, 2);
        ItemStack casing = TruckDepots.TRUCK_CASING.light().toStack();
        ItemStack fullBlock = TruckFrames.TRUCK_FENDER_FULL_BLOCK.light().toStack();
        ItemStack fender = TruckFrames.TRUCK_FENDER.light().toStack();

        scene.title("waterjet/filter", "Using the Waterjet above a Belt");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().modifyBlockEntity(waterjet.above(), WaterjetTankBlockEntity.class, tank -> tank.tank()
            .getPrimaryHandler().fill(new FluidStack(Fluids.WATER, TANK_FILLS * WATER_PER_FILL), FluidAction.EXECUTE));
        layBelt(scene, beltStart);
        turnBeltGears(scene, util);
        scene.idle(10);
        scene.world().showSection(util.select().position(3, 0, 5), Direction.UP);
        scene.world().showSection(util.select().fromTo(0, 1, 2, 4, 1, 5), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(2, 2, 3, 2, 3, 3), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(waterjet, waterjet.above()), Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(70)
            .text("Above a belt, the Waterjet stops each part and cuts it one step")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(waterjetSide);
        scene.idle(30);
        cutOnBelt(scene, waterjet, beltStart, casing, fullBlock, CUT_PROGRESS, CUT_TICKS);
        scene.overlay().showControls(belowWaterjet, Pointing.RIGHT, 30).withItem(fullBlock);
        scene.idle(60);

        scene.overlay().showText(80)
            .text("Put a part in the filter to cut straight to that part")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(filterSlot);
        scene.overlay().showFilterSlotInput(filterSlot, Direction.NORTH, 80);
        scene.idle(20);
        scene.overlay().showControls(filterSlot, Pointing.DOWN, 40).rightClick().withItem(fender);
        scene.idle(10);
        scene.world().setFilterData(util.select().position(waterjet), WaterjetBlockEntity.class, fender);
        scene.idle(60);
        scene.overlay().showText(110)
            .text("This takes as much time and water as the separate cuts together")
            .placeNearTarget()
            .pointAt(waterjetSide);
        cutOnBelt(scene, waterjet, beltStart, casing, fender, LONG_CUT_PROGRESS, LONG_CUT_TICKS);
        scene.overlay().showControls(belowWaterjet, Pointing.RIGHT, 40).withItem(fender);
        scene.idle(60);

        scene.overlay().showText(90)
            .text("Without a filter, three Waterjets in a row also turn a Truck Casing into a Truck Fender")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(100);
        scene.markAsFinished();
    }

    // a belt only works out its own length on a server
    private static void layBelt(CreateSceneBuilder scene, BlockPos beltStart) {
        for (int segment = 0; segment < BELT_LENGTH; segment++) {
            int index = segment;

            scene.world().modifyBlockEntity(beltStart.west(segment), BeltBlockEntity.class, belt -> {
                belt.setController(beltStart);
                belt.beltLength = BELT_LENGTH;
                belt.index = index;
            });
        }
    }

    // the directions are those of the real machine
    private static void turnCuttingGears(CreateSceneBuilder scene, SceneBuildingUtil util) {
        scene.world().setKineticSpeed(util.select().position(4, 0, 5), SPEED / 2);
        scene.world().setKineticSpeed(util.select().fromTo(3, 1, 2, 3, 1, 5), -SPEED);
        scene.world().setKineticSpeed(util.select().fromTo(3, 2, 2, 3, 2, 3), SPEED);
        scene.world().setKineticSpeed(util.select().position(3, 3, 2), SPEED);
        scene.world().setKineticSpeed(util.select().position(3, 3, 3), -SPEED);
        scene.world().setKineticSpeed(util.select().position(3, 4, 3), SPEED);
        scene.world().setKineticSpeed(util.select().position(2, 3, 2), -SPEED);
        scene.world().setKineticSpeed(util.select().position(2, 4, 3), -SPEED);
    }

    private static void turnBeltGears(CreateSceneBuilder scene, SceneBuildingUtil util) {
        Selection upright = util.select().fromTo(2, 2, 3, 2, 3, 3);

        scene.world().setKineticSpeed(util.select().position(3, 0, 5), -SPEED / 2);
        scene.world().setKineticSpeed(util.select().layer(1), SPEED);
        scene.world().setKineticSpeed(upright, -SPEED);
        scene.world().setKineticSpeed(util.select().position(2, 3, 2), SPEED);
    }

    private static BlockState looseTank() {
        return AllBlocks.FLUID_TANK.getDefaultState()
            .setValue(FluidTankBlock.TOP, true)
            .setValue(FluidTankBlock.BOTTOM, true)
            .setValue(FluidTankBlock.SHAPE, FluidTankBlock.Shape.WINDOW);
    }

    private static void fill(CreateSceneBuilder scene, BlockPos position) {
        scene.world().modifyBlockEntity(position, FluidTankBlockEntity.class, tank -> tank.getTankInventory()
            .fill(new FluidStack(Fluids.WATER, tank.getTankInventory().getCapacity()), FluidAction.EXECUTE));
    }

    private static void cut(CreateSceneBuilder scene, BlockPos waterjet, BlockPos depot, ItemStack item, ItemStack part) {
        scene.world().modifyBlockEntity(waterjet, WaterjetBlockEntity.class,
            machine -> machine.playCut(item, CUT_PROGRESS));
        scene.idle(CUT_TICKS);
        scene.world().removeItemsFromBelt(depot);
        scene.world().createItemOnBeltLike(depot, Direction.UP, part);
        scene.idle(10);
    }

    private static void putBack(CreateSceneBuilder scene, BlockPos depot, Vec3 depotTop, ItemStack part) {
        scene.world().removeItemsFromBelt(depot);
        scene.idle(15);
        scene.overlay().showControls(depotTop, Pointing.RIGHT, 20).rightClick().withItem(part);
        scene.idle(10);
        scene.world().createItemOnBeltLike(depot, Direction.NORTH, part);
        scene.idle(20);
    }

    private static void cutOnBelt(CreateSceneBuilder scene, BlockPos waterjet, BlockPos beltStart, ItemStack item,
                                  ItemStack part, int progress, int ticks) {
        ElementLink<BeltItemElement> onBelt = scene.world().createItemOnBelt(beltStart, Direction.UP, item);

        scene.idle(BELT_TICKS);
        scene.world().stallBeltItem(onBelt, true);
        scene.world().modifyBlockEntity(waterjet, WaterjetBlockEntity.class, machine -> machine.playCut(item, progress));
        scene.idle(ticks);
        scene.world().changeBeltItemTo(onBelt, part);
        scene.world().stallBeltItem(onBelt, false);
    }
}
