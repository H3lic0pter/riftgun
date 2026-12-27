package dev.riftgun.client;
import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.worldgen.settlement.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.placement.*;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
@EventBusSubscriber(modid="riftgun",value=Dist.CLIENT)
public class ScorchedCapture {
    static int ticks,stage;
    static boolean started, reload;
    static volatile boolean busy;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        if (++ticks>3300) {mc.stop();return;}
        mc.options.pauseOnLostFocus=false;
        if (ticks % 200 == 0) System.out.println("Scorched visual stage "+stage+" "+mc.screen);
        if(mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen && ticks>20)
            mc.setScreen(new TitleScreen());
        if(!started && mc.screen instanceof TitleScreen && mc.getOverlay()==null && ticks>30){
            started=true;
            mc.options.renderDistance().set(7);
            if (new java.io.File(mc.gameDirectory,"saves/districts-v2/level.dat").isFile()) {
                reload=true;
                mc.createWorldOpenFlows().openWorld("districts-v2",mc::stop);
                return;
            }
            mc.createWorldOpenFlows().createFreshLevel("districts-v2",
                 MinecraftServer.DEMO_SETTINGS.withGameType(GameType.SPECTATOR),
                 new WorldOptions(345903L,true,false),WorldPresets::createNormalWorldDimensions,mc.screen);
            return;
        }
        if(busy || mc.player==null || mc.screen!=null || mc.getSingleplayerServer()==null)return;
        mc.options.hideGui=true;
        if(stage==0 || (stage<12 && ticks>=(stage==1 || stage==2 ? 300 : 180))){
            if(stage!=0 && !reload) Screenshot.grab(mc.gameDirectory,"shot-"+stage+".png",mc.getMainRenderTarget(), message -> {});
            ticks=0;stage++;
            if(stage==12)return;
            busy=true;
            var server=mc.getSingleplayerServer();
            server.execute(()->{
                var level=server.getLevel(ScorchedWorld.KEY);
                var p=server.getPlayerList().getPlayers().getFirst();
                if (stage>1) {
                    var box=new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(90);
                    var residents=level.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class,box);
                    System.out.println("QA dwellers="+residents.size()+" homes="+residents.stream().filter(r->
                        r.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME)).count()
                        +" fluidQueue="+level.getFluidTicks().count()+" ms="+server.getAverageTickTimeNanos()/1e6);
                    if (reload) {
                        stage=12;
                        busy=false;
                        return;
                    }
                }
                server.overworld().setDayTime(6000L);
                int[] regions={0,2,1,27,31,4,0,24,9,0,0,0};
                int spacing=switch(stage) {
                    case 9 -> 192;
                    case 10 -> Network.CAMP_SPACING;
                    case 11 -> Network.RUIN_SPACING;
                    default -> Network.CITY_SPACING;
                };
                int separation=switch(stage) {
                    case 9 -> 64;
                    case 10 -> Network.CAMP_SEPARATION;
                    case 11 -> Network.RUIN_SEPARATION;
                    default -> Network.CITY_SEPARATION;
                };
                int salt=switch(stage) {
                    case 9 -> 79135269;
                    case 10 -> Network.CAMP_SALT;
                    case 11 -> Network.RUIN_SALT;
                    default -> Network.CITY_SALT;
                };
                var placement=new RandomSpreadStructurePlacement(spacing,separation,RandomSpreadType.LINEAR,salt);
                boolean found=false;
                for(int i=regions[stage];i<regions[stage]+60;i++){
                    var t=placement.getPotentialStructureChunk(level.getSeed(),i*spacing,0);
                    level.getChunkAt(new BlockPos(t.getMiddleBlockX(),0,t.getMiddleBlockZ()));
                    var starts=level.structureManager().startsForStructure(t,s->stage<=8 ? s instanceof SettlementStructure : s instanceof Excavation);
                    if(starts.isEmpty())continue;
                    var piece=starts.getFirst().getPieces().getFirst();
                    var o=piece instanceof ChamberPiece chamber ? chamber.origin() : ((DigPiece)piece).origin();
                    double x=.5,y=4,z=-10;
                    float yaw=0,pitch=12;
                    if (piece instanceof ChamberPiece chamber) {
                        var plan=chamber.plan();
                        var c=plan.city;
                        System.out.println("QA "+c.layout+" "+plan.state+" target="+c.people+" beds="+(2*c.livedIn));
                        y=c.deck+5;
                        z=-c.ring+4.5;
                        if(stage==2) { x=c.ring-4; z=1; yaw=90; pitch=15; }
                        if(stage==3) { x=-c.ring+5; yaw=-43; pitch=10; }
                        if(stage==4) { x=c.pier-1; z=-c.ring+3; yaw=20; }
                        if(stage==5 || stage==8) { x=8; y=c.deck+1; z=-plan.pool; yaw=27; pitch=2; }
                        if(stage==6) { y=c.deck+2; z=-c.ring+.5; yaw=c.plots.get(0).x()>0?-104:104; pitch=10; }
                    } else {
                        var dig=(DigPiece)piece;
                        if(stage==9) { if(!dig.protects(o))continue; z=-10; y=5; pitch=29; }
                        if(stage==10) { if(!dig.protects(o.above()))continue; x=-3; y=1; z=1; yaw=-130; }
                        if(stage==11) { if(piece.getBoundingBox().maxX()-o.getX()!=30)continue; x=-3; z=-18; y=7; pitch=19; }
                    }
                    System.out.println("QA stage "+stage+" center "+o+" eye "+(o.getX()+x)+" "+(o.getY()+y)+" "+(o.getZ()+z));
                    p.teleportTo(level,o.getX()+x,o.getY()+y,o.getZ()+z,yaw,pitch);
                    found=true;
                    break;
                }
                if(!found) throw new IllegalStateException("No fixture for "+stage);
                busy=false;
            });
        }
        if(stage==12 && ticks>25)mc.stop();
    }
}
