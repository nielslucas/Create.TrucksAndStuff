package net.forshen.createtrucksandstuff.fixedaxle;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Train;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The server works out the track sizes of every road network; players get them, also of trucks far away. */
public final class NetworkSizesSync {
    private static final String PROTOCOL_VERSION = "1";
    private static final int TICKS_BETWEEN_LOOKS = 10;

    private static NetworkSizes networks = new NetworkSizes();
    private static Map<UUID, SortedSet<Double>> onServer = Map.of();

    private static volatile Map<UUID, SortedSet<Double>> onClient = Map.of();
    private static volatile int clientVersion;

    private NetworkSizesSync() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(NetworkSizesSync::tick);
        NeoForge.EVENT_BUS.addListener(NetworkSizesSync::greet);
        NeoForge.EVENT_BUS.addListener(NetworkSizesSync::forget);
    }

    public static void registerPayload(RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION).playToClient(NetworkSizesPayload.TYPE, NetworkSizesPayload.STREAM_CODEC,
            NetworkSizesSync::receive);
    }

    /** The track sizes that have lines on a road network. */
    public static SortedSet<Double> onClient(UUID network) {
        return onClient.getOrDefault(network, Collections.emptySortedSet());
    }

    /** Another number after every change. */
    public static int clientVersion() {
        return clientVersion;
    }

    public static void clearClient() {
        onClient = Map.of();
        clientVersion++;
    }

    private static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % TICKS_BETWEEN_LOOKS != 0) {
            return;
        }

        List<NetworkSizes.Truck> trucks = new ArrayList<>();

        for (Train train : Create.RAILWAYS.trains.values()) {
            TrackSizes.remember(train);
            trucks.add(truck(train));
        }

        Map<UUID, SortedSet<Double>> sizes = networks.update(trucks);

        if (sizes.equals(onServer)) {
            return;
        }

        onServer = sizes;
        PacketDistributor.sendToAllPlayers(payload());
    }

    private static NetworkSizes.Truck truck(Train train) {
        Set<Double> sizes = new HashSet<>();

        for (Carriage carriage : train.carriages) {
            TrackSizes.of(carriage.leadingBogey()).ifPresent(sizes::add);
            TrackSizes.of(carriage.trailingBogey()).ifPresent(sizes::add);
        }

        return new NetworkSizes.Truck(train.id, train.graph == null ? null : train.graph.id, train.derailed, sizes);
    }

    private static void greet(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, payload());
        }
    }

    private static void forget(ServerStoppedEvent event) {
        networks = new NetworkSizes();
        onServer = Map.of();
    }

    private static NetworkSizesPayload payload() {
        Map<UUID, List<Double>> sizes = new HashMap<>();

        onServer.forEach((network, networkSizes) -> sizes.put(network, List.copyOf(networkSizes)));

        return new NetworkSizesPayload(sizes);
    }

    private static void receive(NetworkSizesPayload payload, IPayloadContext context) {
        Map<UUID, SortedSet<Double>> sizes = new HashMap<>();

        payload.sizes().forEach((network, networkSizes) -> sizes.put(network, new TreeSet<>(networkSizes)));
        context.enqueueWork(() -> {
            onClient = sizes;
            clientVersion++;
        });
    }
}
