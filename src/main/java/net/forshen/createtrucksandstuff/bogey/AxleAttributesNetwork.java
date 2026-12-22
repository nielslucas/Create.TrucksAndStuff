package net.forshen.createtrucksandstuff.bogey;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The server side of the axle screen: checks a request and, when it holds, writes it into the axle's bogey data. */
public final class AxleAttributesNetwork {
    private static final String PROTOCOL_VERSION = "3";
    /** How far (squared, in blocks) a player may stand from the axle they set. */
    private static final double MAX_REACH_SQUARED = 8 * 8;

    private AxleAttributesNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION).playToServer(SetAxleAttributesPayload.TYPE,
            SetAxleAttributesPayload.STREAM_CODEC, AxleAttributesNetwork::handle);
    }

    private static void handle(SetAxleAttributesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> apply(payload, context.player()));
    }

    /** Changes nothing unless the player is near, the chunk is loaded, the block is a truck axle and the values are valid. */
    private static void apply(SetAxleAttributesPayload payload, Player player) {
        BlockPos position = payload.pos();

        if (player.distanceToSqr(Vec3.atCenterOf(position)) > MAX_REACH_SQUARED) {
            return;
        }

        if (!(player.level() instanceof ServerLevel level) || !level.isLoaded(position)) {
            return;
        }

        if (!(level.getBlockEntity(position) instanceof TruckBogeyBlockEntity bogey)) {
            return;
        }

        AxleAttributes attributes = AxleAttributes.fromRequest(payload.axles(), payload.twinTyres(), payload.driven(),
            payload.steering(), payload.independent())
            .orElse(null);

        if (attributes == null) {
            return;
        }

        CompoundTag data = bogey.getBogeyData();
        BlockState state = bogey.getBlockState();

        AxleAttributesData.write(data, attributes);
        bogey.setBogeyData(data);
        bogey.setChanged();
        level.sendBlockUpdated(position, state, state, Block.UPDATE_CLIENTS);
    }
}
