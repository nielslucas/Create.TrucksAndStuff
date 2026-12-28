package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen;
import net.forshen.createtrucksandstuff.waterjet.CuttingOrder;
import net.forshen.createtrucksandstuff.waterjet.WaterjetCuttingRecipe;
import net.forshen.createtrucksandstuff.welder.WeldingOrder;
import net.forshen.createtrucksandstuff.welder.WeldingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A weld or cut ordered at a Stock Keeper goes along in the package; Create only sends crafting recipes. */
@Mixin(value = StockKeeperRequestScreen.class, remap = false)
public abstract class StockKeeperMachineMixin {
    @ModifyExpressionValue(method = "sendIt", at = @At(value = "FIELD",
        target = "Lcom/simibubi/create/content/logistics/stockTicker/CraftableBigItemStack;recipe:Lnet/minecraft/world/item/crafting/Recipe;"))
    private Recipe<?> createTrucksAndStuff$sendMachineOrder(Recipe<?> recipe) {
        return switch (recipe) {
            case WeldingRecipe weld -> new WeldingOrder(weld);
            case WaterjetCuttingRecipe cut -> new CuttingOrder(cut);
            case null, default -> recipe;
        };
    }
}
