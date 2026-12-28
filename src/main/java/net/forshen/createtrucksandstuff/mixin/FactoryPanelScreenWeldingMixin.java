package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen;
import com.simibubi.create.foundation.gui.widget.IconButton;
import java.util.List;
import net.forshen.createtrucksandstuff.welder.WeldingOrder;
import net.forshen.createtrucksandstuff.welder.client.WeldingButtonIcon;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.CraftingRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A Factory Gauge for a welded part gets a welding button where one for a crafted item gets Mechanical Crafting. */
@Mixin(value = FactoryPanelScreen.class, remap = false)
public abstract class FactoryPanelScreenWeldingMixin {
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
    private void createTrucksAndStuff$searchForWeld(CallbackInfo callback) {
        if (availableCraftingRecipe != null && !(availableCraftingRecipe instanceof WeldingOrder)) {
            return;
        }

        availableCraftingRecipe = WeldingOrder.find(Minecraft.getInstance().level, outputConfig.stack,
            inputConfig.stream().map(input -> input.stack).toList()).orElse(null);
    }

    // the Stock Keeper's screen lays out its recipes with this method too
    @Inject(method = "convertRecipeToPackageOrderContext", at = @At("HEAD"), cancellable = true)
    private static void createTrucksAndStuff$layOutWeld(CraftingRecipe recipe, List<BigItemStack> inputs,
                                                        boolean respectAmounts,
                                                        CallbackInfoReturnable<List<BigItemStack>> callback) {
        if (recipe instanceof WeldingOrder order) {
            callback.setReturnValue(order.pattern(Minecraft.getInstance().level, inputs, respectAmounts));
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void createTrucksAndStuff$weldingButton(CallbackInfo callback) {
        if (activateCraftingButton == null || !(availableCraftingRecipe instanceof WeldingOrder)) {
            return;
        }

        activateCraftingButton.setIcon(new WeldingButtonIcon());
        activateCraftingButton.setToolTip(Component.translatable(CREATE_TRUCKS_AND_STUFF$LANG + "activate_welding"));
    }

    // the first tooltip in this method: "Unpackage into connected mechanical crafters"
    @ModifyArg(method = "renderInputItem", index = 1, at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/gui/GuiGraphics;renderComponentTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;II)V"))
    private List<Component> createTrucksAndStuff$weldingInput(List<Component> lines) {
        if (!(availableCraftingRecipe instanceof WeldingOrder)) {
            return lines;
        }

        return List.of(lines.getFirst(),
            Component.translatable(CREATE_TRUCKS_AND_STUFF$LANG + "welding_input").withStyle(ChatFormatting.GRAY));
    }
}
