package net.forshen.createtrucksandstuff.bogey.client;

import net.forshen.createtrucksandstuff.bogey.AxleAttributes;
import net.forshen.createtrucksandstuff.bogey.AxleTopView;
import net.forshen.createtrucksandstuff.bogey.SetAxleAttributesPayload;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyBlock;
import net.forshen.createtrucksandstuff.ui.Box;
import net.forshen.createtrucksandstuff.ui.CreateStyle;
import net.forshen.createtrucksandstuff.ui.TextButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The wrench screen of a truck axle: one row per attribute (axles, tyres, tyre shape, driven, steering, suspension),
 * changed with the arrows or the scroll wheel, and a top view of the axle that follows. Every change goes to the server at once.
 */
public final class TruckAxleScreen extends Screen {
    private static final int WIDTH = 254;
    private static final int HEIGHT = 196;
    private static final int FOOTER_HEIGHT = 24;
    private static final int ROW_COUNT = 6;
    private static final int ROW_HEIGHT = 16;
    private static final int ROW_SPACING = 24;
    private static final int FIRST_ROW_Y = 28;
    private static final int LABEL_X = 18;
    private static final int LEFT_ARROW_X = 80;
    private static final int VALUE_WIDTH = 68;
    private static final int ARROW_WIDTH = 14;
    private static final int TOP_VIEW_WIDTH = 48;
    private static final int TOP_VIEW_HEIGHT = 60;
    private static final int INSET_PADDING = 2;
    private static final int INSET_X = 182;
    private static final int INSET_Y = 27;
    /** The player must stay this close (squared, in blocks) to the axle, like the server demands. */
    private static final double MAX_REACH_SQUARED = 8 * 8;

    private static final int INSET_FILL = 0xFF3A3A38;
    private static final int FRAME_COLOR = 0xFF8F8F86;
    private static final int TYRE_COLOR = 0xFF1E1E1C;
    private static final int DIFFERENTIAL_COLOR = 0xFFD9A441;

    private final BlockPos position;
    private AxleAttributes attributes;
    private Box panel;

    public TruckAxleScreen(BlockPos position, AxleAttributes attributes) {
        super(Component.translatable("create_trucksandstuff.gui.truck_axle.title"));
        this.position = position;
        this.attributes = attributes;
    }

    @Override
    protected void init() {
        panel = new Box((width - WIDTH) / 2, (height - HEIGHT) / 2, WIDTH, HEIGHT);

        for (int rowIndex = 0; rowIndex < ROW_COUNT; rowIndex++) {
            int rowIndexCopy = rowIndex;
            int rowY = rowY(rowIndex);

            addRenderableWidget(new TextButton(panel.x() + LEFT_ARROW_X, rowY, ARROW_WIDTH, Component.literal("<"),
                () -> change(rowIndexCopy, -1)));
            addRenderableWidget(new TextButton(panel.x() + LEFT_ARROW_X + ARROW_WIDTH + VALUE_WIDTH, rowY, ARROW_WIDTH,
                Component.literal(">"), () -> change(rowIndexCopy, 1)));
        }
    }

    private int rowY(int rowIndex) {
        return panel.y() + FIRST_ROW_Y + rowIndex * ROW_SPACING;
    }

    /**
     * Row 0 is the axle count, 1 the tyres, 2 their shape, 3 driven, 4 steering, 5 suspension; direction is -1
     * (left arrow, scroll down) or 1.
     */
    private void change(int rowIndex, int direction) {
        AxleAttributes changed = switch (rowIndex) {
            case 0 -> attributes.stepAxles(direction);
            case 1 -> attributes.withTwinTyres(direction > 0);
            case 2 -> attributes.withRoundTyres(direction > 0);
            case 3 -> attributes.withDriven(direction > 0);
            case 4 -> attributes.withSteering(direction > 0);
            default -> attributes.withIndependent(direction > 0);
        };

        if (changed.equals(attributes)) {
            return;
        }

        attributes = changed;
        PacketDistributor.sendToServer(new SetAxleAttributesPayload(position, attributes));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        for (int rowIndex = 0; rowIndex < ROW_COUNT; rowIndex++) {
            Box row = new Box(panel.x() + LABEL_X, rowY(rowIndex), LEFT_ARROW_X + 2 * ARROW_WIDTH + VALUE_WIDTH - LABEL_X,
                ROW_HEIGHT);

            if (!row.contains(mouseX, mouseY) || scrollY == 0) {
                continue;
            }

            change(rowIndex, scrollY > 0 ? 1 : -1);

            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // closes itself when the axle is gone or the player has walked away
    @Override
    public void tick() {
        if (minecraft == null || minecraft.level == null || minecraft.player == null) {
            return;
        }

        boolean axleGone = !(minecraft.level.getBlockState(position).getBlock() instanceof TruckBogeyBlock);
        boolean tooFar = minecraft.player.distanceToSqr(Vec3.atCenterOf(position)) > MAX_REACH_SQUARED;

        if (axleGone || tooFar) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        CreateStyle.panel(graphics, panel, FOOTER_HEIGHT);
        CreateStyle.title(graphics, font, title, panel);
        renderRow(graphics, 0, "axles", Integer.toString(attributes.axles()));
        renderRow(graphics, 1, "tyres", label(attributes.twinTyres() ? "twin" : "single"));
        renderRow(graphics, 2, "tyre_shape", label(attributes.roundTyres() ? "round" : "chunky"));
        renderRow(graphics, 3, "driven", label(attributes.driven() ? "yes" : "no"));
        renderRow(graphics, 4, "steering", label(attributes.steering() ? "steers" : "fixed"));
        renderRow(graphics, 5, "suspension", label(attributes.independent() ? "independent" : "rigid"));
        renderTopView(graphics);
    }

    private static String label(String key) {
        return Component.translatable("create_trucksandstuff.gui.truck_axle." + key).getString();
    }

    private void renderRow(GuiGraphics graphics, int rowIndex, String labelKey, String value) {
        int textY = rowY(rowIndex) + (ROW_HEIGHT - font.lineHeight) / 2 + 1;
        int valueCentreX = panel.x() + LEFT_ARROW_X + ARROW_WIDTH + VALUE_WIDTH / 2;

        CreateStyle.shadowedText(graphics, font, label(labelKey), panel.x() + LABEL_X, textY, CreateStyle.LIGHT_TEXT);
        CreateStyle.shadowedText(graphics, font, value, valueCentreX - font.width(value) / 2, textY,
            CreateStyle.CREAM);
    }

    private void renderTopView(GuiGraphics graphics) {
        Box inset = new Box(panel.x() + INSET_X, panel.y() + INSET_Y, TOP_VIEW_WIDTH + 2 * INSET_PADDING,
            TOP_VIEW_HEIGHT + 2 * INSET_PADDING);

        CreateStyle.pane(graphics, inset);
        graphics.fill(inset.x() + 1, inset.y() + 1, inset.right() - 1, inset.bottom() - 1, INSET_FILL);

        for (AxleTopView.Rect rect : AxleTopView.layout(attributes, TOP_VIEW_WIDTH, TOP_VIEW_HEIGHT)) {
            int left = inset.x() + INSET_PADDING + rect.x();
            int top = inset.y() + INSET_PADDING + rect.y();

            graphics.fill(left, top, left + rect.width(), top + rect.height(), colorOf(rect.part()));
        }
    }

    private static int colorOf(AxleTopView.Part part) {
        return switch (part) {
            case FRAME, AXLE -> FRAME_COLOR;
            case TYRE -> TYRE_COLOR;
            case DIFFERENTIAL -> DIFFERENTIAL_COLOR;
        };
    }
}
