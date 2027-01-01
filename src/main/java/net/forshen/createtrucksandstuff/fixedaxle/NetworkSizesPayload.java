package net.forshen.createtrucksandstuff.fixedaxle;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The track sizes of all road networks, for the players to draw the ruts from. */
public record NetworkSizesPayload(Map<UUID, List<Double>> sizes) implements CustomPacketPayload {
    public static final Type<NetworkSizesPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "network_sizes"));

    public static final StreamCodec<ByteBuf, NetworkSizesPayload> STREAM_CODEC =
        ByteBufCodecs.<ByteBuf, UUID, List<Double>, Map<UUID, List<Double>>>map(HashMap::new, UUIDUtil.STREAM_CODEC,
            ByteBufCodecs.DOUBLE.apply(ByteBufCodecs.list())).map(NetworkSizesPayload::new, NetworkSizesPayload::sizes);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
