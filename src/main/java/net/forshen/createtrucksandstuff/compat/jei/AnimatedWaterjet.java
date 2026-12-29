package net.forshen.createtrucksandstuff.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.forshen.createtrucksandstuff.machine.HeadStroke;
import net.forshen.createtrucksandstuff.waterjet.Waterjets;
import net.forshen.createtrucksandstuff.waterjet.client.WaterjetPartials;
import net.minecraft.client.gui.GuiGraphics;

/** The Waterjet above its table, with a turning cogwheel and a head that goes down and back up, for its page. */
class AnimatedWaterjet extends AnimatedKinetics {
    private static final int SCALE = 17;
    private static final double HEAD_REACH = 2 / 16.0;
    private static final double HEAD_DROP = 5 / 16.0;
    private static final int TICKS_PER_CUT = 80;

    @Override
    public void draw(GuiGraphics graphics, int offsetX, int offsetY) {
        PoseStack poseStack = graphics.pose();

        poseStack.pushPose();
        poseStack.translate(offsetX, offsetY, 200);
        poseStack.mulPose(Axis.XP.rotationDegrees(-15.5F));
        poseStack.mulPose(Axis.YP.rotationDegrees(22.5F));

        float share = AnimationTickHolder.getRenderTime() % TICKS_PER_CUT / TICKS_PER_CUT;
        double slide = HeadStroke.slide(share) * HEAD_REACH;

        blockElement(cogwheel()).rotateBlock(0, getCurrentAngle() * 2, 0).scale(SCALE).render(graphics);
        blockElement(Waterjets.WATERJET.get().defaultBlockState()).scale(SCALE).render(graphics);
        blockElement(Waterjets.WATERJET_TANK.get().defaultBlockState()).atLocal(0, -1, 0).scale(SCALE).render(graphics);
        blockElement(WaterjetPartials.CARRIAGE).atLocal(slide, 0, 0).scale(SCALE).render(graphics);
        // down is positive on a screen
        blockElement(WaterjetPartials.NOZZLE).atLocal(slide, HeadStroke.drop(share) * HEAD_DROP, 0).scale(SCALE)
            .render(graphics);
        blockElement(Waterjets.CUTTING_TABLE.get().defaultBlockState()).atLocal(0, 2, 0).scale(SCALE).render(graphics);

        poseStack.popPose();
    }
}
