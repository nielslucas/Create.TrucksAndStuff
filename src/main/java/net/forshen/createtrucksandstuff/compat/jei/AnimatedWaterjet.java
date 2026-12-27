package net.forshen.createtrucksandstuff.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.forshen.createtrucksandstuff.waterjet.Waterjets;
import net.forshen.createtrucksandstuff.waterjet.client.WaterjetPartials;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;

/** The Waterjet with a turning shaft and a sliding head, for its recipe page. */
class AnimatedWaterjet extends AnimatedKinetics {
    private static final int SCALE = 24;
    private static final double HEAD_REACH = 3 / 16.0;
    private static final double HEAD_SPEED = 0.15;

    @Override
    public void draw(GuiGraphics graphics, int offsetX, int offsetY) {
        PoseStack poseStack = graphics.pose();

        poseStack.pushPose();
        poseStack.translate(offsetX, offsetY, 200);
        poseStack.mulPose(Axis.XP.rotationDegrees(-15.5F));
        poseStack.mulPose(Axis.YP.rotationDegrees(22.5F));

        // the machine stands in its default direction: the shaft along north and south
        blockElement(shaft(Direction.Axis.Z)).rotateBlock(0, 0, getCurrentAngle()).scale(SCALE).render(graphics);
        blockElement(Waterjets.WATERJET.get().defaultBlockState()).scale(SCALE).render(graphics);
        blockElement(WaterjetPartials.HEAD)
            .atLocal(0, 0, Math.sin(AnimationTickHolder.getRenderTime() * HEAD_SPEED) * HEAD_REACH)
            .scale(SCALE)
            .render(graphics);

        poseStack.popPose();
    }
}
