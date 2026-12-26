package dev.riftgun.network;

import dev.riftgun.RiftGun;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BuildBoundsPayload(String dimension, BlockPos min, BlockPos max, boolean visible) implements CustomPacketPayload {
    public static final Type<BuildBoundsPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(RiftGun.MOD_ID,"build_bounds"));
    public static final StreamCodec<FriendlyByteBuf,BuildBoundsPayload> CODEC = StreamCodec.of(
        (buf,p) -> {
            buf.writeUtf(p.dimension);
            buf.writeBlockPos(p.min);
            buf.writeBlockPos(p.max);
            buf.writeBoolean(p.visible);
        },
        buf -> new BuildBoundsPayload(buf.readUtf(),buf.readBlockPos(),buf.readBlockPos(),buf.readBoolean()));

    @Override public Type<BuildBoundsPayload> type() { return TYPE; }
}
