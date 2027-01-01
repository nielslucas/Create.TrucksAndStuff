package net.forshen.createtrucksandstuff.fitting.client;

import java.util.List;
import net.forshen.createtrucksandstuff.fitting.FittingTableMenu;
import net.forshen.createtrucksandstuff.ui.Box;
import net.forshen.createtrucksandstuff.ui.CreateStyle;
import net.forshen.createtrucksandstuff.ui.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Fitting Table's menu in Create's Stock Keeper look: item, grid of results, chosen result, inventory. */
public class FittingTableScreen extends AbstractContainerScreen<FittingTableMenu> {
    private static final int WIDTH = 244;
    private static final int HEIGHT = 212;
    private static final int FOOTER_HEIGHT = 22;
    private static final int SLOT_SIZE = FittingTableMenu.SLOT_SIZE;
    private static final int CHOICES_X = 55;
    private static final int CHOICES_Y = 34;
    private static final int COLUMNS = 7;
    private static final int ROWS = 3;
    private static final int CHOICES_WIDTH = COLUMNS * SLOT_SIZE;
    private static final int CHOICES_HEIGHT = ROWS * SLOT_SIZE;
    private static final int NAME_Y = 97;
    // the result's frame is this much wider than a normal slot on every side
    private static final int RESULT_MARGIN = 4;
    private static final int ARROW_WIDTH = 8;
    // the results look like the Stonecutter's, tan buttons on a dark ground, in the Stock Keeper's own browns
    private static final int GROUND = 0xFF553A1F;
    private static final int GROUND_DARK_EDGE = 0xFF3E2812;
    private static final int GROUND_LIGHT_EDGE = 0xFF70522E;
    private static final int BUTTON = 0xFFB59370;
    private static final int BUTTON_HOVER = 0xFFCDBCA8;
    private static final int BUTTON_LIGHT_EDGE = 0xFFEDD8BB;
    private static final int BUTTON_DARK_EDGE = 0xFF8C5D4B;
    private static final int TOO_FEW_HAZE = 0xA0B59370;
    private static final int NOTHING = -1;

    private int firstRow;

    public FittingTableScreen(FittingTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);

        imageWidth = WIDTH;
        imageHeight = HEIGHT;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        firstRow = Mth.clamp(firstRow, 0, hiddenRows());
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);

        int hovered = choiceAt(mouseX, mouseY);

        if (hovered == NOTHING || !menu.getCarried().isEmpty()) {
            return;
        }

        graphics.renderTooltip(font, menu.results().get(hovered), mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Box panel = new Box(leftPos, topPos, imageWidth, imageHeight);

        CreateStyle.panel(graphics, panel, FOOTER_HEIGHT);
        CreateStyle.title(graphics, font, title, panel);

        for (Slot slot : menu.slots) {
            int margin = slot.container == menu.slots.get(1).container ? RESULT_MARGIN + 1 : 1;
            int size = 16 + 2 * margin;

            CreateStyle.pane(graphics, new Box(leftPos + slot.x - margin, topPos + slot.y - margin, size, size));
        }

        renderArrow(graphics, FittingTableMenu.INPUT_X - 1 + SLOT_SIZE, CHOICES_X);
        renderArrow(graphics, CHOICES_X + CHOICES_WIDTH, FittingTableMenu.RESULT_X - RESULT_MARGIN - 1);
        renderChoices(graphics, mouseX, mouseY);
    }

    // the title is on the banner, and the inventory needs no name
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    // a small arrow in the middle of the gap between two parts of the row
    private void renderArrow(GuiGraphics graphics, int gapStart, int gapEnd) {
        int x = leftPos + (gapStart + gapEnd - ARROW_WIDTH) / 2;
        int y = topPos + CHOICES_Y + CHOICES_HEIGHT / 2;

        graphics.fill(x, y - 1, x + ARROW_WIDTH - 1, y + 1, CreateStyle.CREAM);

        for (int column = 0; column < 4; column++) {
            int right = x + ARROW_WIDTH - column;

            graphics.fill(right - 1, y - 1 - column, right, y + 1 + column, CreateStyle.CREAM);
        }
    }

    private void renderChoices(GuiGraphics graphics, int mouseX, int mouseY) {
        List<ItemStack> results = menu.results();
        int x = leftPos + CHOICES_X;
        int y = topPos + CHOICES_Y;
        int hovered = choiceAt(mouseX, mouseY);
        int named = hovered == NOTHING ? menu.chosenResult() : hovered;

        // one pixel around the buttons, so its edge stays in view behind a full row
        renderFramed(graphics, new Box(x - 1, y - 1, CHOICES_WIDTH + 2, CHOICES_HEIGHT + 2), GROUND, GROUND_DARK_EDGE,
            GROUND_LIGHT_EDGE);

        for (int place = 0; place < COLUMNS * ROWS; place++) {
            int choice = firstRow * COLUMNS + place;

            if (choice >= results.size()) {
                break;
            }

            renderChoice(graphics, results.get(choice), x + place % COLUMNS * SLOT_SIZE,
                y + place / COLUMNS * SLOT_SIZE, choice, choice == hovered);
        }

        renderScrollBar(graphics, results.size());

        if (named < 0 || named >= results.size()) {
            return;
        }

        String name = Text.fit(font, nameAndPrice(results.get(named), menu.ingredientCount(named)),
            WIDTH - 2 * CreateStyle.WOOD_INSET);

        CreateStyle.shadowedText(graphics, font, name, leftPos + (WIDTH - font.width(name)) / 2, topPos + NAME_Y,
            menu.hasEnoughFor(named) ? CreateStyle.LIGHT_TEXT : CreateStyle.WOOD_ERROR);
    }

    private static String nameAndPrice(ItemStack result, int price) {
        if (price == 1) {
            return result.getHoverName().getString();
        }

        return Component.translatable("create_trucksandstuff.fitting.price", result.getHoverName(), price).getString();
    }

    private void renderChoice(GuiGraphics graphics, ItemStack result, int x, int y, int choice, boolean hovered) {
        boolean chosen = choice == menu.chosenResult();
        int fill = hovered ? BUTTON_HOVER : BUTTON;

        renderFramed(graphics, new Box(x, y, SLOT_SIZE, SLOT_SIZE), chosen ? CreateStyle.ROW_CHOSEN : fill,
            BUTTON_LIGHT_EDGE, BUTTON_DARK_EDGE);
        graphics.renderItem(result, x + 1, y + 1);
        graphics.renderItemDecorations(font, result, x + 1, y + 1);

        if (menu.hasEnoughFor(choice)) {
            return;
        }

        // too few items in the table: a grey haze over the result, above the item's own depth
        graphics.fill(RenderType.guiOverlay(), x + 1, y + 1, x + SLOT_SIZE - 1, y + SLOT_SIZE - 1, TOO_FEW_HAZE);
    }

    /** A filled box with a one pixel edge: one colour at the top and left, another at the bottom and right. */
    private static void renderFramed(GuiGraphics graphics, Box box, int fill, int topLeft, int bottomRight) {
        graphics.fill(box.x(), box.y(), box.right(), box.bottom(), bottomRight);
        graphics.fill(box.x(), box.y(), box.right() - 1, box.bottom() - 1, topLeft);
        graphics.fill(box.x() + 1, box.y() + 1, box.right() - 1, box.bottom() - 1, fill);
    }

    // only a data pack can give an item more results than fit: a thin bar below them shows which rows are in view
    private void renderScrollBar(GuiGraphics graphics, int results) {
        int rows = rowsFor(results);

        if (rows <= ROWS) {
            return;
        }

        int x = leftPos + CHOICES_X;
        int y = topPos + CHOICES_Y + CHOICES_HEIGHT + 2;

        graphics.fill(x, y, x + CHOICES_WIDTH, y + 2, CreateStyle.PANE_DARK_EDGE);
        graphics.fill(x + firstRow * CHOICES_WIDTH / rows, y,
            x + (firstRow + ROWS) * CHOICES_WIDTH / rows, y + 2, CreateStyle.CREAM);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int choice = choiceAt(mouseX, mouseY);

        if (choice == NOTHING || !menu.clickMenuButton(minecraft.player, choice)) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, choice);

        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        firstRow = Mth.clamp(firstRow - (int) Math.signum(scrollY), 0, hiddenRows());

        return true;
    }

    private int hiddenRows() {
        return Math.max(0, rowsFor(menu.results().size()) - ROWS);
    }

    private static int rowsFor(int results) {
        return Mth.positiveCeilDiv(results, COLUMNS);
    }

    private int choiceAt(double mouseX, double mouseY) {
        Box choices = new Box(leftPos + CHOICES_X, topPos + CHOICES_Y, CHOICES_WIDTH, CHOICES_HEIGHT);

        if (!choices.contains(mouseX, mouseY)) {
            return NOTHING;
        }

        int column = (int) (mouseX - choices.x()) / SLOT_SIZE;
        int row = firstRow + (int) (mouseY - choices.y()) / SLOT_SIZE;
        int choice = row * COLUMNS + column;

        return choice < menu.results().size() ? choice : NOTHING;
    }
}
