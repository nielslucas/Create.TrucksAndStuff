package net.forshen.createtrucksandstuff.cargo.client;

import com.simibubi.create.AllItems;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBox;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import java.util.List;
import net.createmod.catnip.outliner.Outliner;
import net.forshen.createtrucksandstuff.cargo.CargoGroup;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Cell;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Side;
import net.forshen.createtrucksandstuff.cargo.CargoPalletBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * With a wrench in hand, shows on a Cargo Pallet the edge a click links or unlinks, like Create's Mechanical Crafter:
 * white corners on the seam to the neighbouring pallet and a tip saying what the click does.
 */
public final class CargoPalletEdgeIndicator {
    private static final String OUTLINE_SLOT = "create_trucksandstuff_cargo_pallet_edge";
    private static final String TITLE = "create_trucksandstuff.cargo_pallet.edge.title";
    private static final String CLICK_TO_CONNECT = "create_trucksandstuff.cargo_pallet.edge.click_to_connect";
    private static final String CLICK_TO_DISCONNECT = "create_trucksandstuff.cargo_pallet.edge.click_to_disconnect";
    private static final String CANNOT_CONNECT = "create_trucksandstuff.cargo_pallet.cannot_connect";
    // just off the face, so the corners don't flicker into it
    private static final double FACE_GAP = 0.01;
    // the plate's top, and how far above it the click shape of a lowered pallet reaches
    private static final double PLATE_TOP = 2 / 16.0;
    private static final double LOWERED_PLATE_TOP = -10 / 16.0;
    private static final double CLICK_SHAPE_ABOVE_PLATE = 3 / 16.0;

    private CargoPalletEdgeIndicator() {
    }

    public static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Player player = minecraft.player;

        if (level == null || player == null || player.isShiftKeyDown() || !AllItems.WRENCH.isIn(player.getMainHandItem())) {
            return;
        }

        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }

        BlockPos position = hit.getBlockPos();
        BlockState state = level.getBlockState(position);

        if (!(state.getBlock() instanceof CargoPalletBlock)) {
            return;
        }

        Direction face = hit.getDirection();
        Side side = CargoPalletBlock.clickedSide(face, hit.getLocation(), position);
        BlockState neighbour = level.getBlockState(position.relative(CargoPalletBlock.direction(side)));

        if (!(neighbour.getBlock() instanceof CargoPalletBlock)) {
            return;
        }

        boolean linked = state.getValue(CargoPalletBlock.property(side))
            && neighbour.getValue(CargoPalletBlock.property(side.opposite()));
        boolean canLink = linked
            || CargoGroup.canLink(new Cell(position.getX(), position.getZ()), side, CargoPalletBlock.links(level, position.getY()));
        Vec3 offset = cornersOffset(face, side, hit.getLocation().subtract(Vec3.atLowerCornerOf(position)), state);
        ValueBox box = new ValueBox(CommonComponents.EMPTY, new AABB(position), position)
            .passive(!canLink)
            .transform(new FixedTransform(offset))
            .wideOutline();

        Outliner.getInstance().showOutline(OUTLINE_SLOT, box).highlightFace(face);

        MutableComponent action = Component.translatable(linked ? CLICK_TO_DISCONNECT : canLink ? CLICK_TO_CONNECT : CANNOT_CONNECT);

        CreateClient.VALUE_SETTINGS_HANDLER.showHoverTip(List.of(Component.translatable(TITLE), action));
    }

    // on a side face the corners sit on that face; on the top they sit on the seam toward the side, at the height clicked
    private static Vec3 cornersOffset(Direction face, Side side, Vec3 localHit, BlockState state) {
        if (face.getAxis().isHorizontal()) {
            return new Vec3(0.5 + face.getStepX() * (0.5 + FACE_GAP), localHit.y, 0.5 + face.getStepZ() * (0.5 + FACE_GAP));
        }

        Direction edge = CargoPalletBlock.direction(side);
        double plateTop = state.getValue(CargoPalletBlock.LOWERED) ? LOWERED_PLATE_TOP : PLATE_TOP;
        double surface = localHit.y - plateTop < CLICK_SHAPE_ABOVE_PLATE ? plateTop : localHit.y;
        double height = surface + face.getStepY() * FACE_GAP;

        return new Vec3(0.5 + edge.getStepX() * 0.5, height, 0.5 + edge.getStepZ() * 0.5);
    }

    // the corners at a fixed spot in the block, turned toward the face looked at
    private static final class FixedTransform extends ValueBoxTransform.Sided {
        private final Vec3 offset;

        FixedTransform(Vec3 offset) {
            this.offset = offset;
        }

        @Override
        protected Vec3 getSouthLocation() {
            return Vec3.ZERO;
        }

        @Override
        public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
            return offset;
        }
    }
}
