package net.forshen.createtrucksandstuff.depot;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The server side of the engine setting in the depot screen. */
public final class DepotEngineNetwork {
    private static final String PROTOCOL_VERSION = "1";
    /** How far (squared, in blocks) a player may stand from the depot they set. */
    private static final double MAX_REACH_SQUARED = 20 * 20;

    private DepotEngineNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION).playToServer(SetDepotEnginePayload.TYPE,
            SetDepotEnginePayload.STREAM_CODEC, DepotEngineNetwork::handle);
    }

    private static void handle(SetDepotEnginePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> apply(payload, context.player()));
    }

    /** Changes nothing unless the player is near, may build, and there is a loaded Truck Depot. */
    private static void apply(SetDepotEnginePayload payload, Player player) {
        BlockPos position = payload.pos();

        if (player.isSpectator() || !player.mayBuild()
            || player.distanceToSqr(Vec3.atCenterOf(position)) > MAX_REACH_SQUARED) {
            return;
        }

        if (player.level().isLoaded(position)
            && player.level().getBlockEntity(position) instanceof TruckDepotBlockEntity depot) {
            depot.setEngineMode(payload.mode());
        }
    }
}
