package net.forshen.createtrucksandstuff.engine;

import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The server tells players near a truck that its engine starts, before it leaves. */
public record EngineStartPayload(UUID truck) implements CustomPacketPayload {
    public static final Type<EngineStartPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "engine_start"));

    public static final StreamCodec<ByteBuf, EngineStartPayload> STREAM_CODEC =
        UUIDUtil.STREAM_CODEC.map(EngineStartPayload::new, EngineStartPayload::truck);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
