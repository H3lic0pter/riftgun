package dev.riftgun.scorched.relic;

import dev.riftgun.core.network.RiftNetwork;
import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.sky.SolarCycle;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.*;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The eclipse uses monotonic game ticks, never the shared day clock. */
public final class NightSky extends SavedData {
    static final SavedDataType<NightSky> FACTORY=new SavedDataType<>(Identifier.parse("riftgun:last_night"),NightSky::new,CompoundTag.CODEC.xmap(NightSky::load,NightSky::save),null);
    private static final int DURATION=SolarCycle.DAWN-SolarCycle.DUSK;
    private static final long START=4*24000L+SolarCycle.DUSK;
    private long until;
    private UUID owner;

    private static NightSky load(CompoundTag t) {
        NightSky sky=new NightSky();
        sky.until=t.getLongOr("Until",0);
        sky.owner=t.read("Owner",net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        return sky;
    }
    private CompoundTag save() {
        var t=new CompoundTag();
        t.putLong("Until",until);
        if (owner!=null) t.store("Owner",net.minecraft.core.UUIDUtil.CODEC,owner);
        return t;
    }
    private static NightSky of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY);
    }
    public static boolean createdBy(ServerPlayer p) {
        if (p.level().dimension()!=ScorchedWorld.KEY) return false;
        var sky=of(p.level());
        return sky.until>p.level().getGameTime() && p.getUUID().equals(sky.owner);
    }
    public static long time(Level level) {
        if (level.dimension()!=ScorchedWorld.KEY) return level.getDefaultClockTime();
        long end=level instanceof ServerLevel world ? of(world).until : clientUntil;
        long remaining=end-level.getGameTime();
        return remaining>0 ? START+Math.max(0,DURATION-remaining) : level.getDefaultClockTime();
    }
    static void eclipse(ServerPlayer p) {
        ServerLevel level=p.level();
        var data=of(level);
        data.until=level.getGameTime()+DURATION;
        data.owner=p.getUUID();
        data.setDirty();
        send(level,new SkyChange(data.until,level.getDefaultClockTime(),true));
        level.environmentAttributes().invalidateTickCache();
        level.updateSkyBrightness();
    }
    static void advance(ServerLevel level,long target,String message) {
        long before=level.getDefaultClockTime();
        var shared=new java.util.ArrayList<ServerLevel>();
        for (var world:level.getServer().getAllLevels()) {
            if (world.dimensionType().hasFixedTime() || world.getDefaultClockTime()!=before) continue;
            if (world.dimension()==ScorchedWorld.KEY && of(world).until>world.getGameTime()) continue;
            shared.add(world);
        }
        level.getServer().clockManager().setTotalTicks(level.dimensionType().defaultClock().orElseThrow(),target);
        var change=new SkyChange(0,before,true);
        for (var world:shared) {
            if (world.getDefaultClockTime()!=target) continue;
            send(world,change);
            announce(world,message);
            world.environmentAttributes().invalidateTickCache();
            world.updateSkyBrightness();
        }
    }
    static void announce(ServerLevel level,String message) {
        var text=net.minecraft.network.chat.Component.translatable(message).withStyle(net.minecraft.ChatFormatting.DARK_PURPLE);
        for (var player:level.players()) player.sendSystemMessage(text);
    }
    static void sync(ServerPlayer p) {
        long end=p.level().dimension()==ScorchedWorld.KEY ? of(p.level()).until : 0;
        PacketDistributor.sendToPlayer(p,new SkyChange(end,0,false));
    }
    private static void send(ServerLevel level,SkyChange event) {
        for (var p:level.players()) PacketDistributor.sendToPlayer(p,event);
    }
    private record SkyChange(long end,long from,boolean animate) implements CustomPacketPayload {
        static final Type<SkyChange> TYPE=new Type<>(Identifier.parse("riftgun:sky_change"));
        static final StreamCodec<FriendlyByteBuf,SkyChange> CODEC=StreamCodec.composite(
            ByteBufCodecs.VAR_LONG,SkyChange::end,ByteBufCodecs.VAR_LONG,SkyChange::from,
            ByteBufCodecs.BOOL,SkyChange::animate,SkyChange::new);
        public Type<SkyChange> type() { return TYPE; }
    }
    private static long clientUntil,from,transitionEnd;
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(RiftNetwork.PROTOCOL).playToClient(SkyChange.TYPE,SkyChange.CODEC,(msg,ctx)->ctx.enqueueWork(()->{
            clientUntil=msg.end();
            from=msg.from();
            var level=ctx.player().level();
            transitionEnd=msg.animate()?level.getGameTime()+60:0;
            level.environmentAttributes().invalidateTickCache();
        }));
    }
    public static boolean covered(Level level) {
        return level.dimension()==ScorchedWorld.KEY && clientUntil>level.getGameTime();
    }
    public static float transition(Level level) {
        float f=Math.clamp(1-(transitionEnd-level.getGameTime())/60f,0,1);
        return f*f*(3-2*f);
    }
    public static int visualColor(Level level, java.util.function.LongToIntFunction color) {
        int target=color.applyAsInt(time(level));
        if (!level.isClientSide() || transitionEnd<=level.getGameTime()) return target;
        return net.minecraft.util.ARGB.srgbLerp(transition(level),color.applyAsInt(from),target);
    }

    public static float visualLight(Level level) {
        float target=SolarCycle.factor(time(level));
        if (!level.isClientSide() || transitionEnd<=level.getGameTime()) return target;
        return net.minecraft.util.Mth.lerp(transition(level),SolarCycle.factor(from),target);
    }

    private static float angle(long time) {
        double t=net.minecraft.util.Mth.frac(time/24000.0-.25);
        return (float)((2*t+.5-Math.cos(t*Math.PI)/2)/3);
    }
    public static float skyAngle(Level level,float vanilla) {
        boolean eclipse=covered(level);
        if (!eclipse && (level.dimensionType().hasFixedTime() || transitionEnd<=level.getGameTime())) return vanilla;
        float angle=angle(time(level));
        if (transitionEnd<=level.getGameTime()) return angle;
        float start=angle(from);
        float delta=angle-start;
        if (!eclipse && delta<0) delta+=1;
        if (eclipse) delta-=Math.round(delta);
        return start+delta*transition(level);
    }
}
