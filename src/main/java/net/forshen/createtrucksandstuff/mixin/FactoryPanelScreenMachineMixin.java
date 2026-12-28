package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen;
import com.simibubi.create.foundation.gui.widget.IconButton;
import java.util.List;
import net.forshen.createtrucksandstuff.machine.MachineOrder;
import net.forshen.createtrucksandstuff.machine.client.MachineButtonIcon;
import net.forshen.createtrucksandstuff.waterjet.CuttingOrder;
import net.forshen.createtrucksandstuff.welder.WeldingOrder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A Factory Gauge for a welded or cut part gets a button for it where a crafted item gets Mechanical Crafting. */
@Mixin(value = FactoryPanelScreen.class, remap = false)
public abstract class FactoryPanelScreenMachineMixin {
    @Unique
    private static final String CREATE_TRUCKS_AND_STUFF$LANG = "create_trucksandstuff.gui.factory_panel.";

    @Shadow
    private IconButton activateCraftingButton;
    @Shadow
    private BigItemStack outputConfig;
    @Shadow
    private List<BigItemStack> inputConfig;
    @Shadow
    private CraftingRecipe availableCraftingRecipe;

    @Inject(method = "searchForCraftingRecipe", at = @At("RETURN"))
    private void createTrucksAndStuff$searchForMachineOrder(CallbackInfo callback) {
        if (availableCraftingRecipe != null && !(availableCraftingRecipe instanceof MachineOrder)) {
            return;
        }

        Level level = Minecraft.getInstance().level;
        List<ItemStack> inputs = inputConfig.stream().map(input -> input.stack).toList();

        availableCraftingRecipe = WeldingOrder.find(level, outputConfig.stack, inputs).<MachineOrder>map(weld -> weld)
            .or(() -> CuttingOrder.find(level, outputConfig.stack, inputs))
            .orElse(null);
    }

    // the Stock Keeper's screen lays out its recipes with this method too
    @Inject(method = "convertRecipeToPackageOrderContext", at = @At("HEAD"), cancellable = true)
    private static void createTrucksAndStuff$layOutMachineOrder(CraftingRecipe recipe, List<BigItemStack> inputs,
                                                        boolean respectAmounts,
                                                        CallbackInfoReturnable<List<BigItemStack>> callback) {
        if (recipe instanceof MachineOrder order) {
            callback.setReturnValue(order.pattern(Minecraft.getInstance().level, inputs, respectAmounts));
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void createTrucksAndStuff$machineButton(CallbackInfo callback) {
        if (activateCraftingButton == null || !(availableCraftingRecipe instanceof MachineOrder order)) {
            return;
        }

        activateCraftingButton.setIcon(new MachineButtonIcon(order.work));
        activateCraftingButton.setToolTip(
            Component.translatable(CREATE_TRUCKS_AND_STUFF$LANG + "activate_" + order.work));
    }

    // the first tooltip in this method: "Unpackage into connected mechanical crafters"
    @ModifyArg(method = "renderInputItem", index = 1, at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/gui/GuiGraphics;renderComponentTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;II)V"))
    private List<Component> createTrucksAndStuff$machineInput(List<Component> lines) {
        if (!(availableCraftingRecipe instanceof MachineOrder order)) {
            return lines;
        }

        return List.of(lines.getFirst(),
            Component.translatable(CREATE_TRUCKS_AND_STUFF$LANG + order.work + "_input")
                .withStyle(ChatFormatting.GRAY));
    }
}
