package net.forshen.createtrucksandstuff.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.forshen.createtrucksandstuff.machine.HeadStroke;
import net.forshen.createtrucksandstuff.welder.Welders;
import net.forshen.createtrucksandstuff.welder.client.WelderPartials;
import net.minecraft.client.gui.GuiGraphics;

/** The Welder above its table, with a turning cogwheel and a torch that goes down and back up, for its recipe page. */
class AnimatedWelder extends AnimatedKinetics {
    private static final int SCALE = 17;
    private static final double HEAD_DROP = 9 / 16.0;
    private static final int TICKS_PER_WELD = 80;

    @Override
    public void draw(GuiGraphics graphics, int offsetX, int offsetY) {
        PoseStack poseStack = graphics.pose();

        poseStack.pushPose();
        poseStack.translate(offsetX, offsetY, 200);
        poseStack.mulPose(Axis.XP.rotationDegrees(-15.5F));
        poseStack.mulPose(Axis.YP.rotationDegrees(22.5F));

        float share = AnimationTickHolder.getRenderTime() % TICKS_PER_WELD / TICKS_PER_WELD;

        blockElement(cogwheel()).rotateBlock(0, getCurrentAngle() * 2, 0).scale(SCALE).render(graphics);
        blockElement(Welders.WELDER.get().defaultBlockState()).scale(SCALE).render(graphics);
        blockElement(Welders.WELDER_TANK.get().defaultBlockState()).atLocal(0, -1, 0).scale(SCALE).render(graphics);
        // down is positive on a screen
        blockElement(WelderPartials.TORCH).atLocal(0, HeadStroke.drop(share) * HEAD_DROP, 0).scale(SCALE)
            .render(graphics);
        blockElement(Welders.WELDING_TABLE.get().defaultBlockState()).atLocal(0, 2, 0).scale(SCALE).render(graphics);

        poseStack.popPose();
    }
}
