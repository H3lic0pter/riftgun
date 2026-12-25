package dev.riftgun.network;

import dev.riftgun.acid.AcidContent;
import dev.riftgun.core.msg.Msg;
import dev.riftgun.fuel.PortalGunMode;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public record SprayerModePayload(boolean offhand) implements CustomPacketPayload {
    public static final Type<SprayerModePayload> TYPE = new Type<>(
        //? if >=1.21.11 {
        /*net.minecraft.resources.Identifier.fromNamespaceAndPath("riftgun", "sprayer_mode"));
        *///?} else {
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("riftgun", "sprayer_mode"));
        //?}
    public static final StreamCodec<RegistryFriendlyByteBuf, SprayerModePayload> CODEC =
        StreamCodec.composite(ByteBufCodecs.BOOL, SprayerModePayload::offhand, SprayerModePayload::new);

    @Override public Type<SprayerModePayload> type() { return TYPE; }

    public void toggle(ServerPlayer player) {
        var stack = player.getItemInHand(offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!player.isShiftKeyDown() || player.isSpectator() || !stack.is(AcidContent.SPRAYER.get())) return;
        if (player.getUseItem() == stack) player.stopUsingItem();
        boolean bucket = !PortalGunMode.bucketMode(stack);
        PortalGunMode.bucketMode(stack, bucket);
        Msg.displayClientMessage(player, Component.translatable(bucket
            ? "message.riftgun.sprayer.bucket" : "message.riftgun.sprayer.spray"), true);
    }
}
