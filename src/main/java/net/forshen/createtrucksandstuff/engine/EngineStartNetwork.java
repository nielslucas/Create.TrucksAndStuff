package net.forshen.createtrucksandstuff.engine;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The client side of a truck that starts its engine before it leaves. */
public final class EngineStartNetwork {
    private static final String PROTOCOL_VERSION = "1";

    private EngineStartNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION).playToClient(EngineStartPayload.TYPE, EngineStartPayload.STREAM_CODEC,
            EngineStartNetwork::handle);
    }

    private static void handle(EngineStartPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> EngineStarts.CLIENT.report(payload.truck(), context.player().level().getGameTime()));
    }
}
