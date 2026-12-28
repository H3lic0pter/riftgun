package dev.riftgun.network;

import dev.riftgun.client.PortalClientPayloadHandler;
import dev.riftgun.client.compat.immersiveportal.ImmersivePortalCompat;
import dev.riftgun.compat.immersiveportal.ImmersivePortalServerCompat;
import dev.riftgun.core.network.NetworkTransport;
import dev.riftgun.core.network.RiftNetwork;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** NeoForge registration and packet-distribution adapter. */
public final class NeoForgeNetworkAdapter implements NetworkTransport {
    public static void register(RegisterPayloadHandlersEvent event) {
        NeoForgeNetworkAdapter adapter = new NeoForgeNetworkAdapter();
        RiftNetwork.install(adapter);
        var registrar = event.registrar(RiftNetwork.PROTOCOL);
        registrar.playToClient(BuildBoundsPayload.TYPE, BuildBoundsPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> dev.riftgun.client.render.BuildBoundsRenderer.accept(payload)));
        registrar.playToServer(SprayerModePayload.TYPE, SprayerModePayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) payload.toggle(player);
            }));
        registrar.playToServer(PortalRequestPayload.TYPE, PortalRequestPayload.STREAM_CODEC,
            (payload, context) -> {
                if (context.player() instanceof ServerPlayer player) {
                    PortalNetworking.handleRequest(player, payload);
                }
            });
        registrar.playToClient(PortalResponsePayload.TYPE, PortalResponsePayload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> PortalClientPayloadHandler.handle(payload.data())));
        registrar.playToServer(ImmersivePortalHelloPayload.TYPE, ImmersivePortalHelloPayload.STREAM_CODEC,
            (payload, context) -> {
                if (context.player() instanceof ServerPlayer player) {
                    context.enqueueWork(() -> ImmersivePortalServerCompat.handleSelection(
                        player, payload.selected()));
                }
            });
        registrar.playToClient(ImmersivePortalCapabilityPayload.TYPE,
            ImmersivePortalCapabilityPayload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() ->
                ImmersivePortalCompat.handleCapability(payload.supported())));
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }
}
