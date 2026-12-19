package net.forshen.createtrucksandstuff.cargo.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.createmod.catnip.render.CachedBuffers;
import net.forshen.createtrucksandstuff.cargo.CargoGroup;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Cell;
import net.forshen.createtrucksandstuff.cargo.CargoPalletBlock;
import net.forshen.createtrucksandstuff.cargo.CargoPalletBlockEntity;
import net.forshen.createtrucksandstuff.cargo.CratePlan;
import net.forshen.createtrucksandstuff.cargo.CratePlan.Crate;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Draws a group of Cargo Pallets' load from its origin pallet (lowest x and z): the crates of {@link CratePlan} for the
 * packages of all its pallets, and two orange straps over the top and down the long sides once it is full. Works the
 * same in the world and on a contraption, where the pallets' counts come from their synced storage.
 */
public final class CargoPalletRenderer implements BlockEntityRenderer<CargoPalletBlockEntity> {
    private static final float PIXEL = 1f / 16f;
    private static final float PALLET_TOP = 2 * PIXEL;
    private static final float LOWERED_OFFSET = -12 * PIXEL;
    private static final float CRATE_MODEL_HEIGHT = 8;
    private static final float CRATE_INSET = PIXEL;
    private static final float STRAP_WIDTH = PIXEL;
    private static final float STRAP_THICKNESS = 0.3f * PIXEL;
    // the three wood tones, as tints over the crate textures
    private static final int[][] TONES = {{255, 255, 255}, {236, 220, 196}, {214, 190, 156}};

    public CargoPalletRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CargoPalletBlockEntity pallet, float partialTicks, PoseStack poseStack, MultiBufferSource buffer,
        int light, int overlay) {
        Level level = pallet.getLevel();
        BlockPos position = pallet.getBlockPos();
        Cell cell = new Cell(position.getX(), position.getZ());

        if (level == null) {
            return;
        }

        CargoGroup group = CargoGroup.of(cell, CargoPalletBlock.links(level, position.getY()));

        if (!group.isOrigin(cell)) {
            return;
        }

        int count = 0;

        for (Cell member : group.cells()) {
            if (level.getBlockEntity(new BlockPos(member.x(), position.getY(), member.z())) instanceof CargoPalletBlockEntity memberPallet) {
                count += memberPallet.clientCount();
            }
        }

        List<Crate> plan = CratePlan.plan(group.width(), group.depth());
        List<Crate> visible = CratePlan.visible(plan, count, group.pallets());
        BlockState state = pallet.getBlockState();
        VertexConsumer consumer = buffer.getBuffer(RenderType.cutoutMipped());

        poseStack.pushPose();

        // a lowered pallet lies on the deck in the block below: its load goes down with it
        if (state.getValue(CargoPalletBlock.LOWERED)) {
            poseStack.translate(0, LOWERED_OFFSET, 0);
        }

        for (Crate crate : visible) {
            drawCrate(crate, state, poseStack, consumer, light);
        }

        if (CratePlan.full(count, group.pallets())) {
            drawStraps(plan, group, state, poseStack, consumer, light);
        }

        poseStack.popPose();
    }

    // the model runs along x one block to the west; a crate along z is turned a quarter, x onto z
    private static void drawCrate(Crate crate, BlockState state, PoseStack poseStack, VertexConsumer consumer, int light) {
        int[] tone = TONES[crate.tone()];
        float bottom = PALLET_TOP + crate.bottom() * PIXEL;
        float scaleY = crate.height() / CRATE_MODEL_HEIGHT;

        if (crate.alongX()) {
            CachedBuffers.partial(CargoPalletPartials.CRATES.get(crate.length() - 1), state)
                .translate(crate.x() + 1, bottom, crate.z())
                .scale(1, scaleY, 1)
                .color(tone[0], tone[1], tone[2], 255)
                .light(light)
                .renderInto(poseStack, consumer);

            return;
        }

        CachedBuffers.partial(CargoPalletPartials.CRATES.get(crate.length() - 1), state)
            .translate(crate.x() + 1, bottom, crate.z() + 1)
            .rotateYDegrees(-90)
            .scale(1, scaleY, 1)
            .color(tone[0], tone[1], tone[2], 255)
            .light(light)
            .renderInto(poseStack, consumer);
    }

    // two straps across the short side, at 0.3 and 0.7 of the long side (off the joints between crates): over each top
    // crate they cross, and down the outer faces of the first and last row
    private static void drawStraps(List<Crate> plan, CargoGroup group, BlockState state, PoseStack poseStack,
        VertexConsumer consumer, int light) {
        boolean alongX = group.width() >= group.depth();
        int longSize = alongX ? group.width() : group.depth();
        int shortSize = alongX ? group.depth() : group.width();

        for (float strapLine : new float[] {longSize * 0.3f, longSize * 0.7f}) {
            for (Crate crate : plan) {
                int longStart = alongX ? crate.x() : crate.z();
                int shortRow = alongX ? crate.z() : crate.x();

                if (crate.layer() != 1 || strapLine <= longStart || strapLine >= longStart + crate.length()) {
                    continue;
                }

                float top = PALLET_TOP + (crate.bottom() + crate.height()) * PIXEL;
                float longFrom = strapLine - STRAP_WIDTH / 2;
                float longTo = strapLine + STRAP_WIDTH / 2;

                drawBox(alongX, longFrom, shortRow + CRATE_INSET, top, longTo, shortRow + 1 - CRATE_INSET, top + STRAP_THICKNESS,
                    state, poseStack, consumer, light);

                if (shortRow == 0) {
                    drawBox(alongX, longFrom, CRATE_INSET - STRAP_THICKNESS, PALLET_TOP, longTo, CRATE_INSET,
                        top + STRAP_THICKNESS, state, poseStack, consumer, light);
                }

                if (shortRow != shortSize - 1) {
                    continue;
                }

                drawBox(alongX, longFrom, shortSize - CRATE_INSET, PALLET_TOP, longTo, shortSize - CRATE_INSET + STRAP_THICKNESS,
                    top + STRAP_THICKNESS, state, poseStack, consumer, light);
            }
        }
    }

    // a strap piece, given along and across the group's long side
    private static void drawBox(boolean alongX, float longFrom, float shortFrom, float bottom, float longTo, float shortTo,
        float top, BlockState state, PoseStack poseStack, VertexConsumer consumer, int light) {
        float fromX = alongX ? longFrom : shortFrom;
        float fromZ = alongX ? shortFrom : longFrom;
        float sizeX = alongX ? longTo - longFrom : shortTo - shortFrom;
        float sizeZ = alongX ? shortTo - shortFrom : longTo - longFrom;

        CachedBuffers.partial(CargoPalletPartials.STRAP, state)
            .translate(fromX, bottom, fromZ)
            .scale(sizeX * 16, (top - bottom) * 16, sizeZ * 16)
            .light(light)
            .renderInto(poseStack, consumer);
    }

    // the whole group's load is drawn from this pallet, so it stays in view as long as any of the group is
    @Override
    public AABB getRenderBoundingBox(CargoPalletBlockEntity pallet) {
        BlockPos position = pallet.getBlockPos();

        return new AABB(position.getX(), position.getY(), position.getZ(), position.getX() + CargoGroup.MAX_SIZE,
            position.getY() + 2, position.getZ() + CargoGroup.MAX_SIZE);
    }
}
