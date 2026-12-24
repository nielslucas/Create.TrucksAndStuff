package net.forshen.createtrucksandstuff.depot;

import io.netty.buffer.ByteBuf;
import net.createmod.catnip.codecs.stream.CatnipStreamCodecBuilders;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.engine.DepotEngineMode;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The depot screen asks the server to give the Truck Depot at pos this engine setting. */
public record SetDepotEnginePayload(BlockPos pos, DepotEngineMode mode) implements CustomPacketPayload {
    public static final Type<SetDepotEnginePayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "set_depot_engine"));

    public static final StreamCodec<ByteBuf, SetDepotEnginePayload> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, SetDepotEnginePayload::pos,
        CatnipStreamCodecBuilders.ofEnum(DepotEngineMode.class), SetDepotEnginePayload::mode,
        SetDepotEnginePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
