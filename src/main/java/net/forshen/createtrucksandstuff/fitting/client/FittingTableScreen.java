package net.forshen.createtrucksandstuff.fitting.client;

import java.util.List;
import net.forshen.createtrucksandstuff.fitting.FittingTableMenu;
import net.forshen.createtrucksandstuff.ui.Box;
import net.forshen.createtrucksandstuff.ui.CreateStyle;
import net.forshen.createtrucksandstuff.ui.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Fitting Table's menu in Create's Stock Keeper look: item, row of results, chosen result, inventory. */
public class FittingTableScreen extends AbstractContainerScreen<FittingTableMenu> {
    private static final int WIDTH = 208;
    private static final int HEIGHT = 176;
    private static final int FOOTER_HEIGHT = 22;
    private static final int SLOT_SIZE = FittingTableMenu.SLOT_SIZE;
    private static final int CHOICES_X = 55;
    private static final int CHOICES_Y = FittingTableMenu.INPUT_Y - 1;
    private static final int CHOICES_SHOWN = 5;
    private static final int CHOICES_WIDTH = CHOICES_SHOWN * SLOT_SIZE;
    private static final int NAME_Y = 61;
    // the result's frame is this much wider than a normal slot on every side
    private static final int RESULT_MARGIN = 4;
    private static final int ARROW_WIDTH = 8;
    private static final int NOTHING = -1;

    private int firstChoice;

    public FittingTableScreen(FittingTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);

        imageWidth = WIDTH;
        imageHeight = HEIGHT;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        firstChoice = Mth.clamp(firstChoice, 0, hiddenChoices());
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
        int y = topPos + CHOICES_Y + SLOT_SIZE / 2;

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

        CreateStyle.pane(graphics, new Box(x, y, CHOICES_WIDTH, SLOT_SIZE));

        for (int place = 0; place < Math.min(CHOICES_SHOWN, results.size()); place++) {
            int choice = firstChoice + place;

            renderChoice(graphics, results.get(choice), x + place * SLOT_SIZE, y, choice == menu.chosenResult(),
                choice == hovered);
        }

        renderScrollBar(graphics, results.size());

        if (named < 0 || named >= results.size()) {
            return;
        }

        String name = Text.fit(font, results.get(named).getHoverName().getString(), WIDTH - 2 * CreateStyle.WOOD_INSET);

        CreateStyle.shadowedText(graphics, font, name, leftPos + (WIDTH - font.width(name)) / 2, topPos + NAME_Y,
            CreateStyle.LIGHT_TEXT);
    }

    private void renderChoice(GuiGraphics graphics, ItemStack result, int x, int y, boolean chosen, boolean hovered) {
        int fill = hovered ? CreateStyle.METAL_HOVER : CreateStyle.METAL;

        CreateStyle.bevel(graphics, x, y, SLOT_SIZE, SLOT_SIZE, chosen ? CreateStyle.ROW_CHOSEN : fill,
            CreateStyle.METAL_LIGHT, CreateStyle.METAL_DARK);
        graphics.renderItem(result, x + 1, y + 1);
        graphics.renderItemDecorations(font, result, x + 1, y + 1);
    }

    // only a data pack can give an item more results than fit: a thin bar below them shows which part is in view
    private void renderScrollBar(GuiGraphics graphics, int results) {
        if (results <= CHOICES_SHOWN) {
            return;
        }

        int x = leftPos + CHOICES_X;
        int y = topPos + CHOICES_Y + SLOT_SIZE + 1;

        graphics.fill(x, y, x + CHOICES_WIDTH, y + 2, CreateStyle.PANE_DARK_EDGE);
        graphics.fill(x + firstChoice * CHOICES_WIDTH / results, y,
            x + (firstChoice + CHOICES_SHOWN) * CHOICES_WIDTH / results, y + 2, CreateStyle.CREAM);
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
        firstChoice = Mth.clamp(firstChoice - (int) Math.signum(scrollY), 0, hiddenChoices());

        return true;
    }

    private int hiddenChoices() {
        return Math.max(0, menu.results().size() - CHOICES_SHOWN);
    }

    private int choiceAt(double mouseX, double mouseY) {
        Box choices = new Box(leftPos + CHOICES_X, topPos + CHOICES_Y, CHOICES_WIDTH, SLOT_SIZE);

        if (!choices.contains(mouseX, mouseY)) {
            return NOTHING;
        }

        int choice = firstChoice + (int) (mouseX - choices.x()) / SLOT_SIZE;

        return choice < menu.results().size() ? choice : NOTHING;
    }
}
