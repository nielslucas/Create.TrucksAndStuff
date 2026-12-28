package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.machine.MachineTankBlockEntity;
import net.forshen.createtrucksandstuff.material.TruckMaterials;
import net.forshen.createtrucksandstuff.welder.WelderBlockEntity;
import net.forshen.createtrucksandstuff.welder.Welders;
import net.forshen.createtrucksandstuff.welder.WeldingTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** No recipe runs in a ponder: the scene plays the weld and puts the part down itself. */
final class WelderScenes {
    // how long one weld lasts at the speed of the gears
    private static final int WELD_PROGRESS = 240;
    private static final int WELD_TICKS = 60;
    private static final int TANK_FILLS = 8;
    private static final int LAVA_PER_FILL = 750;

    private WelderScenes() {
    }

    static void welding(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos welder = util.grid().at(2, 3, 2);
        BlockPos tank = welder.above();
        BlockPos table = util.grid().at(2, 1, 2);
        BlockPos pump = util.grid().at(2, 4, 3);
        BlockPos lavaSource = util.grid().at(2, 1, 4);
        Vec3 tableTop = util.vector().topOf(table);
        Vec3 tableSide = util.vector().blockSurface(table, Direction.WEST);
        Vec3 filterSlot = util.vector().of(2.5, 1.7, 2);

        scene.title("welder/welding", "Welding Parts with the Welder");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().setBlock(tank, WaterjetScenes.looseTank(), false);
        WaterjetScenes.fill(scene, lavaSource, Fluids.LAVA);
        scene.idle(10);
        scene.world().showSection(util.select().position(table), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(welder), Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(70)
            .text("The Welder joins the parts on a Welding Table beneath it")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(welder, Direction.WEST));
        scene.idle(80);

        scene.world().showSection(util.select().position(tank), Direction.DOWN);
        scene.idle(15);
        scene.world().setBlock(tank, Welders.WELDER_TANK.get().defaultBlockState(), false);
        scene.effects().indicateSuccess(tank);
        scene.idle(5);
        scene.overlay().showText(70)
            .text("A Fluid Tank on top becomes one with it and holds the lava it needs")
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
        WaterjetScenes.turnMachineGears(scene, util);
        scene.world().propagatePipeChange(pump);
        scene.effects().indicateSuccess(welder);
        scene.overlay().showText(70)
            .text("A Cogwheel next to the Welder powers it, and a Mechanical Pump can fill its tank")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(pump, Direction.WEST));

        for (int fill = 0; fill < TANK_FILLS; fill++) {
            scene.idle(10);
            scene.world().modifyBlockEntity(tank, MachineTankBlockEntity.class, welderTank -> welderTank.tank()
                .getPrimaryHandler().fill(new FluidStack(Fluids.LAVA, LAVA_PER_FILL), FluidAction.EXECUTE));
        }

        ItemStack sheets = new ItemStack(TruckMaterials.STEEL_SHEET.get(), 3);
        ItemStack alloy = new ItemStack(AllItems.ANDESITE_ALLOY.get());
        ItemStack frames = TruckFrames.TRUCK_FRAME.light().toStack(2);

        scene.overlay().showText(80)
            .text("Throw the parts on the table, or bring them with a funnel")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(tableSide);
        scene.idle(10);
        scene.overlay().showControls(tableTop, Pointing.RIGHT, 25).withItem(sheets);
        scene.idle(10);
        layDown(scene, table, 0, sheets);
        scene.idle(25);
        scene.overlay().showControls(tableTop, Pointing.RIGHT, 25).withItem(alloy);
        scene.idle(10);
        layDown(scene, table, 1, alloy);
        scene.idle(35);

        scene.overlay().showText(80)
            .text("Put the item you want to make in the filter")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(filterSlot);
        scene.overlay().showFilterSlotInput(filterSlot, Direction.NORTH, 80);
        scene.idle(20);
        scene.overlay().showControls(filterSlot, Pointing.DOWN, 40).rightClick().withItem(frames.copyWithCount(1));
        scene.idle(10);
        scene.world().setFilterData(util.select().position(table), WeldingTableBlockEntity.class,
            frames.copyWithCount(1));
        scene.idle(60);

        scene.world().modifyBlockEntity(welder, WelderBlockEntity.class, machine -> machine.playWeld(WELD_PROGRESS));
        scene.idle(WELD_TICKS);
        scene.world().modifyBlockEntity(table, WeldingTableBlockEntity.class, WelderScenes::clearIngredients);
        scene.world().modifyBlockEntity(table, WeldingTableBlockEntity.class,
            welded -> welded.getOutputInventory().setStackInSlot(0, frames.copy()));
        scene.idle(10);
        scene.overlay().showControls(tableTop, Pointing.RIGHT, 60).withItem(frames);
        scene.overlay().showText(80)
            .text("The finished part stays on the table until you, a funnel or a belt takes it")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(tableSide);
        scene.idle(90);

        scene.overlay().showText(70)
            .text("Without a filter, nothing is welded")
            .colored(PonderPalette.RED)
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(filterSlot);
        scene.idle(80);
        scene.markAsFinished();
    }

    private static void layDown(CreateSceneBuilder scene, BlockPos table, int slot, ItemStack stack) {
        scene.world().modifyBlockEntity(table, WeldingTableBlockEntity.class,
            holder -> holder.getInputInventory().setStackInSlot(slot, stack.copy()));
    }

    private static void clearIngredients(WeldingTableBlockEntity table) {
        for (int slot = 0; slot < table.getInputInventory().getSlots(); slot++) {
            table.getInputInventory().setStackInSlot(slot, ItemStack.EMPTY);
        }
    }
}
