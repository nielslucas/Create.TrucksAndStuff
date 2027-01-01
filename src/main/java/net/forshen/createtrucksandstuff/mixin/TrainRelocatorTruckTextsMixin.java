package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TrainRelocator;
import com.simibubi.create.foundation.item.TooltipHelper;
import com.simibubi.create.foundation.utility.CreateLang;
import java.util.List;
import net.createmod.catnip.lang.FontHelper;
import net.forshen.createtrucksandstuff.engine.TruckDrivingTexts;
import net.forshen.createtrucksandstuff.engine.TruckEngines;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Putting a truck back on the road with a Wrench talks about trucks and roads; for a train the texts stay Create's. */
@Mixin(value = TrainRelocator.class, remap = false)
public abstract class TrainRelocatorTruckTextsMixin {
    @WrapOperation(method = "clientTick", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/foundation/utility/CreateLang;translateDirect(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent createTrucksAndStuff$truckText(String key, Object[] arguments,
        Operation<MutableComponent> original, @Local Train relocating) {
        if (!TruckDrivingTexts.REPLACED_KEYS.contains(key) || !TruckEngines.isTruck(relocating)) {
            return original.call(key, arguments);
        }

        return Component.translatable(TruckDrivingTexts.ownKey(key), arguments);
    }

    /** Create's hint can only read Create's own lang keys, so a truck's hint is built here the same way. */
    @WrapOperation(method = "addToTooltip", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/foundation/item/TooltipHelper;addHint(Ljava/util/List;Ljava/lang/String;[Ljava/lang/Object;)V"))
    private static void createTrucksAndStuff$truckHint(List<Component> tooltip, String key, Object[] arguments,
        Operation<Void> original, @Local Train train) {
        if (!TruckEngines.isTruck(train)) {
            original.call(tooltip, key, arguments);

            return;
        }

        Component hint = Component.translatable(TruckDrivingTexts.ownKey(TruckDrivingTexts.DERAILED_HINT));

        CreateLang.builder()
            .add(Component.translatable(TruckDrivingTexts.ownKey(TruckDrivingTexts.DERAILED_HINT + ".title")))
            .style(ChatFormatting.GOLD)
            .forGoggles(tooltip);

        for (Component line : TooltipHelper.cutTextComponent(hint, FontHelper.Palette.GRAY_AND_WHITE)) {
            CreateLang.builder().add(line).forGoggles(tooltip);
        }
    }
}
