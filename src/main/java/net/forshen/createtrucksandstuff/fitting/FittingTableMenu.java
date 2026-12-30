package net.forshen.createtrucksandstuff.fitting;

import com.simibubi.create.AllSoundEvents;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** One kind of item in, a choice of results, one result out. Works like the vanilla Stonecutter's menu. */
public class FittingTableMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 24;
    public static final int INPUT_Y = 53;
    public static final int RESULT_X = 182;
    public static final int RESULT_Y = 53;
    public static final int INVENTORY_X = 33;
    public static final int INVENTORY_Y = 111;
    public static final int HOTBAR_Y = 169;
    public static final int SLOT_SIZE = 18;

    private static final int INPUT_SLOT = 0;
    private static final int RESULT_SLOT = 1;
    private static final int INVENTORY_START = 2;
    private static final int HOTBAR_START = 29;
    private static final int HOTBAR_END = 38;
    private static final int NOTHING_CHOSEN = -1;

    private final ContainerLevelAccess access;
    private final Level level;
    private final DataSlot chosen = DataSlot.standalone();
    private final ResultContainer resultContainer = new ResultContainer();
    private final Container inputContainer = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };
    private List<RecipeHolder<FittingRecipe>> recipes = List.of();
    private ItemStack lastInput = ItemStack.EMPTY;

    // the client's side: the server sends it what it needs to know
    FittingTableMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, ContainerLevelAccess.NULL);
    }

    FittingTableMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(FittingTables.MENU.get(), containerId);

        this.access = access;
        level = inventory.player.level();
        chosen.set(NOTHING_CHOSEN);

        addSlot(new Slot(inputContainer, 0, INPUT_X, INPUT_Y));
        addSlot(new FittedSlot());

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, INVENTORY_X + column * SLOT_SIZE,
                    INVENTORY_Y + row * SLOT_SIZE));
            }
        }

        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * SLOT_SIZE, HOTBAR_Y));
        }

        addDataSlot(chosen);
    }

    /** What the item in the table can become, in the order of {@link #clickMenuButton}. */
    public List<ItemStack> results() {
        return recipes.stream().map(holder -> holder.value().getResultItem(level.registryAccess())).toList();
    }

    /** How many of the item in the table a result uses up. */
    public int ingredientCount(int result) {
        return recipes.get(result).value().ingredientCount;
    }

    public boolean hasEnoughFor(int result) {
        return inputContainer.getItem(0).getCount() >= ingredientCount(result);
    }

    /** The place in {@link #results} the player chose, or -1. */
    public int chosenResult() {
        return chosen.get();
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, FittingTables.FITTING_TABLE.get());
    }

    @Override
    public boolean clickMenuButton(Player player, int result) {
        if (result < 0 || result >= recipes.size()) {
            return false;
        }

        chosen.set(result);
        fillResultSlot();

        return true;
    }

    @Override
    public void slotsChanged(Container container) {
        ItemStack input = inputContainer.getItem(0);

        // the same item, but perhaps more or fewer of it
        if (input.is(lastInput.getItem())) {
            fillResultSlot();

            return;
        }

        lastInput = input.copy();
        recipes = input.isEmpty() ? List.of()
            : level.getRecipeManager()
                .getRecipesFor(FittingTables.RECIPE_TYPE.get(), new SingleRecipeInput(input), level);
        chosen.set(NOTHING_CHOSEN);
        fillResultSlot();
    }

    private void fillResultSlot() {
        int result = chosen.get();
        boolean canMake = result >= 0 && result < recipes.size() && hasEnoughFor(result);

        resultContainer.setItem(0, canMake ? results().get(result).copy() : ItemStack.EMPTY);
        broadcastChanges();
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != resultContainer && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);

        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();

        if (!moveToOtherSide(stack, slotIndex)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        }

        slot.setChanged();

        if (stack.getCount() == before.getCount()) {
            return ItemStack.EMPTY;
        }

        slot.onTake(player, before.copy());

        // a result that did not fit whole: what is left of it falls at the player's feet, as it is paid for
        if (slotIndex == RESULT_SLOT) {
            player.drop(stack, false);
        }

        broadcastChanges();

        return before;
    }

    private boolean moveToOtherSide(ItemStack stack, int slotIndex) {
        if (slotIndex == RESULT_SLOT) {
            return moveItemStackTo(stack, INVENTORY_START, HOTBAR_END, true);
        }

        if (slotIndex == INPUT_SLOT) {
            return moveItemStackTo(stack, INVENTORY_START, HOTBAR_END, false);
        }

        if (canBeFitted(stack)) {
            return moveItemStackTo(stack, INPUT_SLOT, INPUT_SLOT + 1, false);
        }

        if (slotIndex < HOTBAR_START) {
            return moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false);
        }

        return moveItemStackTo(stack, INVENTORY_START, HOTBAR_START, false);
    }

    private boolean canBeFitted(ItemStack stack) {
        return level.getRecipeManager()
            .getRecipeFor(FittingTables.RECIPE_TYPE.get(), new SingleRecipeInput(stack), level)
            .isPresent();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        resultContainer.removeItemNoUpdate(0);
        access.execute((tableLevel, position) -> clearContainer(player, inputContainer));
    }

    /** Holds the chosen result; taking it uses up its price from the table. */
    private class FittedSlot extends Slot {
        private long lastSoundTime;

        FittedSlot() {
            super(resultContainer, 0, RESULT_X, RESULT_Y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            stack.onCraftedBy(player.level(), player, stack.getCount());
            inputContainer.removeItem(0, ingredientCount(chosen.get()));
            fillResultSlot();
            access.execute((tableLevel, position) -> {
                // shift-click takes many results in one tick
                if (lastSoundTime == tableLevel.getGameTime()) {
                    return;
                }

                lastSoundTime = tableLevel.getGameTime();
                AllSoundEvents.WRENCH_ROTATE.playOnServer(tableLevel, position);
            });
            super.onTake(player, stack);
        }
    }
}
