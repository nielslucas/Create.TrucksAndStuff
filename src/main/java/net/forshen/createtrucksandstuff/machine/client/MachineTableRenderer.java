package net.forshen.createtrucksandstuff.machine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.logistics.depot.DepotRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import java.util.List;
import java.util.Random;
import net.createmod.catnip.math.VecHelper;
import net.forshen.createtrucksandstuff.machine.TableLayout;
import net.forshen.createtrucksandstuff.machine.MachineTableBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;

/** Draws the items on the table, side by side and lying flat like on a Depot, and the filter on its sides. */
public class MachineTableRenderer extends SmartBlockEntityRenderer<MachineTableBlockEntity<?>> {
    private static final double TOP = 13 / 16.0;
    // the height at which a Depot draws its item, above the Depot's top
    private static final double ITEM_HEIGHT = 2 / 16.0;

    public MachineTableRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(MachineTableBlockEntity<?> table, float partialTicks, PoseStack poseStack,
                              MultiBufferSource buffer, int light, int overlay) {
        super.renderSafe(table, partialTicks, poseStack, buffer, light, overlay);

        List<ItemStack> items = table.itemsOnTop();

        if (items.isEmpty()) {
            return;
        }

        TableLayout layout = TableLayout.of(items.size());

        for (int index = 0; index < items.size(); index++) {
            TableLayout.Spot spot = layout.spot(index);

            poseStack.pushPose();
            poseStack.translate(0.5 + spot.x(), TOP, 0.5 + spot.z());
            poseStack.scale(layout.scale(), layout.scale(), layout.scale());
            poseStack.translate(0, ITEM_HEIGHT, 0);
            DepotRenderer.renderItem(poseStack, buffer, light, overlay, items.get(index), 0, new Random(index),
                VecHelper.getCenterOf(table.getBlockPos()), false);
            poseStack.popPose();
        }
    }
}
