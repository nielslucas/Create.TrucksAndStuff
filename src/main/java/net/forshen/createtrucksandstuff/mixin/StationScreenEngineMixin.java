package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.station.AbstractStationScreen;
import com.simibubi.create.content.trains.station.StationScreen;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.widget.Label;
import com.simibubi.create.foundation.gui.widget.ScrollInput;
import com.simibubi.create.foundation.gui.widget.SelectionScrollInput;
import java.util.Arrays;
import java.util.Locale;
import net.forshen.createtrucksandstuff.depot.SetDepotEnginePayload;
import net.forshen.createtrucksandstuff.depot.TruckDepotBlockEntity;
import net.forshen.createtrucksandstuff.engine.DepotEngineMode;
import net.forshen.createtrucksandstuff.exhaust.TruckExhausts;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Truck Depot's screen gets a second setting next to Create's door setting: what waiting trucks do with their engine. */
@Mixin(value = StationScreen.class, remap = false)
public abstract class StationScreenEngineMixin extends AbstractStationScreen {
    // Create's door setting in the station texture: icon slot, arrow and box. Ours is the same, a bit less wide.
    @Unique
    private static final int createTrucksAndStuff$DOOR_X = 15;
    @Unique
    private static final int createTrucksAndStuff$DOOR_END_X = 90;
    @Unique
    private static final int createTrucksAndStuff$ROW_Y = 102;
    @Unique
    private static final int createTrucksAndStuff$ROW_HEIGHT = 20;
    @Unique
    private static final int createTrucksAndStuff$LEFT_WIDTH = 41;
    @Unique
    private static final int createTrucksAndStuff$RIGHT_WIDTH = 24;
    @Unique
    private static final int createTrucksAndStuff$ENGINE_X = 93;

    @Unique
    private DepotEngineMode createTrucksAndStuff$engineMode;

    private StationScreenEngineMixin() {
        super(null, null);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void createTrucksAndStuff$addEngineSetting(CallbackInfo callback) {
        if (!(blockEntity instanceof TruckDepotBlockEntity depot)) {
            return;
        }

        // resizing the window runs init again: keep what was chosen
        if (createTrucksAndStuff$engineMode == null) {
            createTrucksAndStuff$engineMode = depot.engineMode();
        }

        int x = guiLeft + createTrucksAndStuff$ENGINE_X + 20;
        int y = guiTop + createTrucksAndStuff$ROW_Y;
        Label label = new Label(x + 4, y + 6, Component.empty()).withShadow();
        ScrollInput input = new SelectionScrollInput(x, y, 44, 16)
            .forOptions(Arrays.stream(DepotEngineMode.values())
                .map(mode -> createTrucksAndStuff$text(mode, ""))
                .toList())
            .titled(Component.translatable("create_trucksandstuff.depot.engine"))
            .calling(index -> {
                createTrucksAndStuff$engineMode = DepotEngineMode.values()[index];
                label.text = createTrucksAndStuff$text(createTrucksAndStuff$engineMode, ".short");
            })
            .addHint(Component.translatable("create_trucksandstuff.depot.engine.hint"))
            .setState(createTrucksAndStuff$engineMode.ordinal());

        input.onChanged();
        addRenderableWidget(input);
        addRenderableWidget(label);
    }

    @Inject(method = "renderWindow", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/trains/station/AbstractStationScreen;renderWindow(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
        shift = At.Shift.AFTER))
    private void createTrucksAndStuff$drawEngineSetting(GuiGraphics graphics, int mouseX, int mouseY,
        float partialTicks, CallbackInfo callback) {
        if (!(blockEntity instanceof TruckDepotBlockEntity)) {
            return;
        }

        AllGuiTextures texture = AllGuiTextures.STATION;
        int x = guiLeft + createTrucksAndStuff$ENGINE_X;
        int y = guiTop + createTrucksAndStuff$ROW_Y;
        int textureY = texture.getStartY() + createTrucksAndStuff$ROW_Y;

        graphics.blit(texture.location, x, y, texture.getStartX() + createTrucksAndStuff$DOOR_X, textureY,
            createTrucksAndStuff$LEFT_WIDTH, createTrucksAndStuff$ROW_HEIGHT);
        graphics.blit(texture.location, x + createTrucksAndStuff$LEFT_WIDTH, y,
            texture.getStartX() + createTrucksAndStuff$DOOR_END_X - createTrucksAndStuff$RIGHT_WIDTH, textureY,
            createTrucksAndStuff$RIGHT_WIDTH, createTrucksAndStuff$ROW_HEIGHT);
        // the pipe stands right of the middle in its own icon
        graphics.renderItem(new ItemStack(TruckExhausts.TRUCK_EXHAUST_PIPE.light()), x - 3, y + 1);
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void createTrucksAndStuff$saveEngineSetting(CallbackInfo callback) {
        if (!(blockEntity instanceof TruckDepotBlockEntity depot) || createTrucksAndStuff$engineMode == null
            || createTrucksAndStuff$engineMode == depot.engineMode()) {
            return;
        }

        PacketDistributor.sendToServer(new SetDepotEnginePayload(depot.getBlockPos(), createTrucksAndStuff$engineMode));
    }

    @Unique
    private static MutableComponent createTrucksAndStuff$text(DepotEngineMode mode, String suffix) {
        return Component.translatable(
            "create_trucksandstuff.depot.engine." + mode.name().toLowerCase(Locale.ROOT) + suffix);
    }
}
