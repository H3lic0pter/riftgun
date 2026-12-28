package dev.riftgun.scorched.relic;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.sky.SolarCycle;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The eclipse uses monotonic game ticks, never the shared day clock. */
public final class NightSky extends SavedData {
    private static final Factory<NightSky> FACTORY=new Factory<>(NightSky::new,NightSky::load,null);
    private static final int DURATION=SolarCycle.DAWN-SolarCycle.DUSK;
    private static final long START=4*24000L+SolarCycle.DUSK;
    private long until;
    private UUID owner;

    private static NightSky load(CompoundTag t,HolderLookup.Provider provider) {
        NightSky sky=new NightSky();
        sky.until=t.getLong("Until");
        if (t.hasUUID("Owner")) sky.owner=t.getUUID("Owner");
        return sky;
    }
    @Override public CompoundTag save(CompoundTag t,HolderLookup.Provider provider) {
        t.putLong("Until",until);
        if (owner!=null) t.putUUID("Owner",owner);
        return t;
    }
    private static NightSky of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY,"riftgun_last_night");
    }
    public static boolean createdBy(ServerPlayer p) {
        if (p.level().dimension()!=ScorchedWorld.KEY) return false;
        var sky=of(p.serverLevel());
        return sky.until>p.level().getGameTime() && p.getUUID().equals(sky.owner);
    }
    public static long time(Level level) {
        if (level.dimension()!=ScorchedWorld.KEY) return level.getDayTime();
        long end=level instanceof ServerLevel world ? of(world).until : clientUntil;
        long remaining=end-level.getGameTime();
        return remaining>0 ? START+Math.max(0,DURATION-remaining) : level.getDayTime();
    }
    static void eclipse(ServerPlayer p) {
        ServerLevel level=p.serverLevel();
        var data=of(level);
        data.until=level.getGameTime()+DURATION;
        data.owner=p.getUUID();
        data.setDirty();
        send(level,new SkyChange(data.until,level.getDayTime(),true));
        level.updateSkyBrightness();
    }
    static void advance(ServerLevel level,long target) {
        long before=level.getDayTime();
        level.setDayTime(target);
        level.getServer().forceTimeSynchronization();
        send(level,new SkyChange(0,before,true));
    }
    static void sync(ServerPlayer p) {
        long end=p.level().dimension()==ScorchedWorld.KEY ? of(p.serverLevel()).until : 0;
        PacketDistributor.sendToPlayer(p,new SkyChange(end,0,false));
    }
    private static void send(ServerLevel level,SkyChange event) {
        for (var p:level.players()) PacketDistributor.sendToPlayer(p,event);
    }
    private record SkyChange(long end,long from,boolean animate) implements CustomPacketPayload {
        static final Type<SkyChange> TYPE=new Type<>(ResourceLocation.parse("riftgun:sky_change"));
        static final StreamCodec<FriendlyByteBuf,SkyChange> CODEC=StreamCodec.composite(
            ByteBufCodecs.VAR_LONG,SkyChange::end,ByteBufCodecs.VAR_LONG,SkyChange::from,
            ByteBufCodecs.BOOL,SkyChange::animate,SkyChange::new);
        public Type<SkyChange> type() { return TYPE; }
    }
    private static long clientUntil,from,transitionEnd;
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("3").playToClient(SkyChange.TYPE,SkyChange.CODEC,(msg,ctx)->ctx.enqueueWork(()->{
            clientUntil=msg.end();
            from=msg.from();
            transitionEnd=msg.animate()?ctx.player().level().getGameTime()+60:0;
        }));
    }
    public static boolean covered(Level level) {
        return level.dimension()==ScorchedWorld.KEY && clientUntil>level.getGameTime();
    }
    public static float transition(Level level) {
        float f=Math.clamp(1-(transitionEnd-level.getGameTime())/60f,0,1);
        return f*f*(3-2*f);
    }
    public static long priorTime(Level level) {
        return transitionEnd>level.getGameTime()?from:time(level);
    }
    public static float skyAngle(Level level,float vanilla) {
        boolean eclipse=covered(level);
        if (!eclipse && (level.dimension()!=Level.OVERWORLD || transitionEnd<=level.getGameTime())) return vanilla;
        float angle=level.dimensionType().timeOfDay(time(level));
        if (transitionEnd<=level.getGameTime()) return angle;
        float start=level.dimensionType().timeOfDay(from);
        float delta=angle-start;
        if (!eclipse && delta<0) delta+=1;
        if (eclipse) delta-=Math.round(delta);
        return start+delta*transition(level);
    }
}
