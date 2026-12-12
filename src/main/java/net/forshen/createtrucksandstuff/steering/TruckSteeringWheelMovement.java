package net.forshen.createtrucksandstuff.steering;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsBlock;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsHandler;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import java.util.Collection;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.forshen.createtrucksandstuff.bogey.AxleAttributesData;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyStyles;
import net.forshen.createtrucksandstuff.bogey.TruckSteering;
import net.forshen.createtrucksandstuff.mixin.CarriageBogeyAccessor;
import net.forshen.createtrucksandstuff.steering.client.TruckSteeringWheelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Moves with the truck like Create's Train Controls: letting go of the block when the contraption stops. On a truck
 * it also moves the dashboard: the wheel follows the front steering axle, the lever follows W / S of the driver at
 * this block and the needle follows the speed.
 */
public final class TruckSteeringWheelMovement implements MovementBehaviour {
    private static final float CHASE_SPEED = 0.2f;
    private static final int FORWARD_KEY = 0;
    private static final int BACK_KEY = 1;

    /** Client-side positions of the moving parts of one steering wheel on one contraption, like Create's LeverAngles. */
    private static final class DashboardAngles {
        final LerpedFloat wheel = LerpedFloat.linear();
        final LerpedFloat lever = LerpedFloat.linear();
        final LerpedFloat needle = LerpedFloat.linear();
    }

    @Override
    public ItemStack canBeDisabledVia(MovementContext context) {
        return null;
    }

    @Override
    public void stopMoving(MovementContext context) {
        context.contraption.entity.stopControlling(context.localPos);
        MovementBehaviour.super.stopMoving(context);
    }

    @Override
    public void tick(MovementContext context) {
        MovementBehaviour.super.tick(context);

        if (!context.world.isClientSide) {
            return;
        }

        if (!(context.temporaryData instanceof DashboardAngles)) {
            context.temporaryData = new DashboardAngles();
        }

        DashboardAngles angles = (DashboardAngles) context.temporaryData;

        angles.wheel.tickChaser();
        angles.lever.tickChaser();
        angles.needle.tickChaser();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld,
        ContraptionMatrices matrices, MultiBufferSource buffer) {
        if (!(context.temporaryData instanceof DashboardAngles angles)) {
            return;
        }

        if (!(context.contraption.entity instanceof CarriageContraptionEntity entity)) {
            return;
        }

        Carriage carriage = entity.getCarriage();

        // without OPEN the block shows its full model, moving parts included
        if (carriage == null || !context.state.getValue(ControlsBlock.OPEN)) {
            return;
        }

        float partialTicks = AnimationTickHolder.getPartialTicks(context.world);
        Direction facing = context.state.getValue(ControlsBlock.FACING);
        Direction carriageDirection = entity.getInitialOrientation().getCounterClockWise();
        boolean facesAlongCarriage = facing.getAxis() == carriageDirection.getAxis();
        boolean inverted = facing != carriageDirection;
        SteeringWheelPose.Front front = SteeringWheelPose.front(facesAlongCarriage, inverted, carriage.isOnTwoBogeys());
        boolean driving = ControlsHandler.getContraption() == entity && ControlsHandler.getControlsPos() != null
            && ControlsHandler.getControlsPos().equals(context.localPos);
        Collection<Integer> pressed = ControlsHandler.currentlyPressed;

        angles.wheel.chase(wheelDegrees(entity, carriage, front, partialTicks), CHASE_SPEED, Chaser.EXP);
        angles.lever.chase(SteeringWheelPose.leverTarget(driving, pressed.contains(FORWARD_KEY),
            pressed.contains(BACK_KEY)), CHASE_SPEED, Chaser.EXP);
        angles.needle.chase(SteeringWheelPose.needleFraction(context.motion.length(), carriage.train.maxSpeed()),
            CHASE_SPEED, Chaser.EXP);
        TruckSteeringWheelRenderer.render(context, renderWorld, matrices, buffer, angles.wheel.getValue(partialTicks),
            angles.lever.getValue(partialTicks), angles.needle.getValue(partialTicks));
    }

    /** The wheel angle for the front bogey's steering, as the truck bogey renderer draws its front wheels. */
    @OnlyIn(Dist.CLIENT)
    private static float wheelDegrees(CarriageContraptionEntity entity, Carriage carriage,
        SteeringWheelPose.Front front, float partialTicks) {
        CarriageBogey bogey = switch (front) {
            case LEADING -> carriage.leadingBogey();
            case TRAILING -> carriage.trailingBogey();
            case NONE -> null;
        };

        if (bogey == null) {
            return 0f;
        }

        boolean frontAxleSteers = bogey.getStyle() == TruckBogeyStyles.TRUCK
            && AxleAttributesData.read(bogey.bogeyData).steering();
        float bogeyYaw = ((CarriageBogeyAccessor) bogey).createTrucksAndStuff$getYaw().getValue(partialTicks);
        float steeringAngle = TruckSteering.steeringAngle(bogeyYaw, entity.getViewYRot(partialTicks));

        return SteeringWheelPose.wheelDegrees(steeringAngle, frontAxleSteers);
    }
}
