package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.machine.MachineTankBlockEntity;
import net.forshen.createtrucksandstuff.waterjet.CuttingTableBlockEntity;
import net.forshen.createtrucksandstuff.waterjet.WaterjetBlockEntity;
import net.forshen.createtrucksandstuff.waterjet.Waterjets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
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
    private static final int BELT_LENGTH = 2;
    // from the middle of the first belt block to the edge of the table
    private static final int BELT_TICKS = 22;
    private static final int TANK_FILLS = 8;
    private static final int WATER_PER_FILL = 750;

    private WaterjetScenes() {
    }

    static void cutting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos waterjet = util.grid().at(2, 3, 2);
        BlockPos tank = waterjet.above();
        BlockPos table = util.grid().at(2, 1, 2);
        BlockPos pump = util.grid().at(2, 4, 3);
        BlockPos waterSource = util.grid().at(2, 1, 4);
        Vec3 waterjetSide = util.vector().blockSurface(waterjet, Direction.WEST);
        Vec3 tableTop = util.vector().topOf(table);
        Vec3 tableSide = util.vector().blockSurface(table, Direction.WEST);
        Vec3 filterSlot = util.vector().of(2.5, 1.7, 2);

        scene.title("waterjet/cutting", "Cutting Steel with the Waterjet");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().setBlock(tank, looseTank(), false);
        fill(scene, waterSource, Fluids.WATER);
        scene.idle(10);
        scene.world().showSection(util.select().position(table), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(waterjet), Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(70)
            .text("The Waterjet cuts the items on a Cutting Table beneath it")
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
            .text("A Fluid Tank on top becomes one with it and holds the water it needs")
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
        turnMachineGears(scene, util);
        scene.world().propagatePipeChange(pump);
        scene.effects().indicateSuccess(waterjet);
        scene.overlay().showText(70)
            .text("Use a Mechanical Pump to fill it from the top or the sides")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(pump, Direction.WEST));

        for (int fill = 0; fill < TANK_FILLS; fill++) {
            scene.idle(10);
            scene.world().modifyBlockEntity(tank, MachineTankBlockEntity.class, waterjetTank -> waterjetTank.tank()
                .getPrimaryHandler().fill(new FluidStack(Fluids.WATER, WATER_PER_FILL), FluidAction.EXECUTE));
        }

        scene.overlay().showText(60)
            .text("A Cogwheel next to the Waterjet powers it")
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(waterjet.east(), Direction.NORTH));
        scene.idle(70);

        ItemStack steelBlock = TruckDepots.STEEL_BLOCK.light().toStack();
        ItemStack fullBlock = TruckFrames.TRUCK_FENDER_FULL_BLOCK.light().toStack();

        scene.overlay().showText(80)
            .text("Throw the items on the table, or bring them with a funnel")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(tableSide);
        scene.idle(20);
        scene.overlay().showControls(tableTop, Pointing.RIGHT, 30).withItem(steelBlock);
        scene.idle(10);
        layDown(scene, table, 0, steelBlock);
        scene.idle(60);

        scene.overlay().showText(80)
            .text("Put the part you want to cut in the filter")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(filterSlot);
        scene.overlay().showFilterSlotInput(filterSlot, Direction.NORTH, 80);
        scene.idle(20);
        scene.overlay().showControls(filterSlot, Pointing.DOWN, 40).rightClick().withItem(fullBlock);
        scene.idle(10);
        scene.world().setFilterData(util.select().position(table), CuttingTableBlockEntity.class, fullBlock);
        scene.idle(60);

        scene.world().modifyBlockEntity(waterjet, WaterjetBlockEntity.class,
            machine -> machine.playCut(steelBlock, CUT_PROGRESS));
        scene.idle(CUT_TICKS);
        finishOnTable(scene, table, fullBlock, TruckDepots.STEEL_BEAM.light().toStack());
        scene.idle(10);
        scene.overlay().showControls(tableTop, Pointing.RIGHT, 60).withItem(fullBlock);
        scene.overlay().showText(80)
            .text("The finished part stays on the table until you, a funnel or a belt takes it")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(tableSide);
        scene.idle(90);

        scene.overlay().showText(70)
            .text("Without a filter, the Waterjet cuts a random part it can make")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(filterSlot);
        scene.idle(80);
        scene.markAsFinished();
    }

    static void belts(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos waterjet = util.grid().at(2, 3, 2);
        BlockPos table = util.grid().at(2, 1, 2);
        BlockPos beltIn = util.grid().at(4, 1, 2);
        BlockPos beltOut = util.grid().at(1, 1, 2);
        ItemStack steelBlock = TruckDepots.STEEL_BLOCK.light().toStack();
        ItemStack halfBlock = TruckFrames.TRUCK_FENDER_HALF_BLOCK.light().toStack();
        // one from each of the two cuts
        ItemStack beams = TruckDepots.STEEL_BEAM.light().toStack(2);

        scene.title("waterjet/belts", "Using the Waterjet between Belts");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().modifyBlockEntity(waterjet.above(), MachineTankBlockEntity.class, tank -> tank.tank()
            .getPrimaryHandler().fill(new FluidStack(Fluids.WATER, TANK_FILLS * WATER_PER_FILL), FluidAction.EXECUTE));
        scene.world().setFilterData(util.select().position(table), CuttingTableBlockEntity.class, halfBlock);
        layBelt(scene, beltIn);
        layBelt(scene, beltOut);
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
            .text("A belt that runs into the Cutting Table brings its items")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(beltIn.west()));
        scene.idle(30);
        scene.world().createItemOnBelt(beltIn, Direction.UP, steelBlock);
        scene.idle(BELT_TICKS);
        scene.world().removeItemsFromBelt(beltIn.west());
        layDown(scene, table, 0, steelBlock);
        scene.idle(40);

        scene.overlay().showText(110)
            .text("Several cuts in one go take as much time and water as the separate cuts together")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(waterjet, Direction.WEST));
        scene.world().modifyBlockEntity(waterjet, WaterjetBlockEntity.class,
            machine -> machine.playCut(steelBlock, LONG_CUT_PROGRESS));
        scene.idle(LONG_CUT_TICKS);

        scene.overlay().showText(80)
            .text("A belt that runs away from the table takes the finished parts along")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(beltOut));
        finishOnTable(scene, table, halfBlock, beams);
        scene.idle(5);
        finishOnTable(scene, table, beams);
        scene.world().createItemOnBelt(beltOut, Direction.EAST, halfBlock);
        scene.idle(15);
        finishOnTable(scene, table);
        scene.world().createItemOnBelt(beltOut, Direction.EAST, beams);
        scene.idle(70);
        scene.markAsFinished();
    }

    /** Puts a stack in one of the table's slots for items that are still to be worked on. */
    static void layDown(CreateSceneBuilder scene, BlockPos table, int slot, ItemStack stack) {
        scene.world().modifyBlockEntity(table, BasinBlockEntity.class,
            holder -> holder.getInputInventory().setStackInSlot(slot, stack.copy()));
    }

    /** Leaves only these parts on the table. */
    static void finishOnTable(CreateSceneBuilder scene, BlockPos table, ItemStack... parts) {
        scene.world().modifyBlockEntity(table, BasinBlockEntity.class, holder -> {
            for (int slot = 0; slot < holder.getInputInventory().getSlots(); slot++) {
                holder.getInputInventory().setStackInSlot(slot, ItemStack.EMPTY);
            }

            for (int slot = 0; slot < holder.getOutputInventory().getSlots(); slot++) {
                holder.getOutputInventory().setStackInSlot(slot, slot < parts.length ? parts[slot].copy() : ItemStack.EMPTY);
            }
        });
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

    // the directions are those of the real machine; the Welder stands among the same gears
    static void turnMachineGears(CreateSceneBuilder scene, SceneBuildingUtil util) {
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
        scene.world().setKineticSpeed(util.select().position(1, 1, 5), -SPEED);
        scene.world().setKineticSpeed(upright, -SPEED);
        scene.world().setKineticSpeed(util.select().position(2, 3, 2), SPEED);
    }

    static BlockState looseTank() {
        return AllBlocks.FLUID_TANK.getDefaultState()
            .setValue(FluidTankBlock.TOP, true)
            .setValue(FluidTankBlock.BOTTOM, true)
            .setValue(FluidTankBlock.SHAPE, FluidTankBlock.Shape.WINDOW);
    }

    static void fill(CreateSceneBuilder scene, BlockPos position, Fluid fluid) {
        scene.world().modifyBlockEntity(position, FluidTankBlockEntity.class, tank -> tank.getTankInventory()
            .fill(new FluidStack(fluid, tank.getTankInventory().getCapacity()), FluidAction.EXECUTE));
    }
}
