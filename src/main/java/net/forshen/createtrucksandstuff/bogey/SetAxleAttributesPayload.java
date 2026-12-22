package net.forshen.createtrucksandstuff.bogey;

import io.netty.buffer.ByteBuf;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The axle screen asks the server to give the truck axle at pos these attributes. */
public record SetAxleAttributesPayload(BlockPos pos, int axles, boolean twinTyres, boolean driven,
    boolean steering, boolean independent)
    implements CustomPacketPayload {
    public static final Type<SetAxleAttributesPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "set_axle_attributes"));

    public static final StreamCodec<ByteBuf, SetAxleAttributesPayload> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, SetAxleAttributesPayload::pos,
        ByteBufCodecs.VAR_INT, SetAxleAttributesPayload::axles,
        ByteBufCodecs.BOOL, SetAxleAttributesPayload::twinTyres,
        ByteBufCodecs.BOOL, SetAxleAttributesPayload::driven,
        ByteBufCodecs.BOOL, SetAxleAttributesPayload::steering,
        ByteBufCodecs.BOOL, SetAxleAttributesPayload::independent,
        SetAxleAttributesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
