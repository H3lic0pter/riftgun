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
            if (new java.io.File(mc.gameDirectory,"saves/city-verify/level.dat").isFile()) {
                reload=true;
                mc.createWorldOpenFlows().openWorld("city-verify",mc::stop);
                return;
            }
            mc.createWorldOpenFlows().createFreshLevel("city-verify",
                 MinecraftServer.DEMO_SETTINGS.withGameType(GameType.SPECTATOR),
                 new WorldOptions(345903L,true,false),WorldPresets::createNormalWorldDimensions,mc.screen);
            return;
        }
        if(busy || mc.player==null || mc.screen!=null || mc.getSingleplayerServer()==null)return;
        mc.options.hideGui=true;
        if(stage==0 || (stage<11 && ticks>=(stage==1 || stage==2 ? 325 : stage>=6 ? 160 : 55))){
            if(stage!=0 && !reload) Screenshot.grab(mc.gameDirectory,"shot-"+stage+".png",mc.getMainRenderTarget(),1, message -> {});
            ticks=0;stage++;
            if(stage==11)return;
            busy=true;
            var server=mc.getSingleplayerServer();
            server.execute(()->{
                var level=server.getLevel(ScorchedWorld.KEY);
                var p=server.getPlayerList().getPlayers().getFirst();
                if(stage==2 || stage==3 || stage==6 || stage==10) {
                    var residents=level.getEntitiesOfClass(net.minecraft.world.entity.npc.villager.Villager.class,
                        new net.minecraft.world.phys.AABB(-45,-50,380,110,30,530));
                    System.out.println("QA metrics stage="+stage+" residents="+residents.size()
                        +" working="+residents.stream().filter(r->r.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE)).count()
                        +" home="+residents.stream().filter(r->r.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME)).count()
                        +" asleep="+residents.stream().filter(r->r.isSleeping()).count()
                        +" mean_ms="+server.getAverageTickTimeNanos()/1e6+" chunks="+level.getChunkSource().getLoadedChunksCount()
                        +" pendingFluid="+level.getFluidTicks().count()+" heapMiB="+(Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory())/1048576);
                }
                if(reload && stage==2) {
                    int cabinets=0, loot=0;
                    for (int x:new int[]{8815,8833}) for(int z=156;z<=180;z+=4) {
                        var grave=new BlockPos(x,-7,z);
                        level.getChunkAt(grave);
                        if(level.getBlockEntity(grave) instanceof net.minecraft.world.Container box) {
                            cabinets++;
                            if (!box.isEmpty()) loot++;
                        }
                    }
                    System.out.println("QA tomb cabinets="+cabinets+" withLoot="+loot);
                    System.out.println("QA reload fruit="+level.getBlockState(new BlockPos(24,-18,456))
                        +" cabinet="+level.getBlockEntity(new BlockPos(50,-9,462))
                        +" reservoir="+level.getBlockState(new BlockPos(2008,-8,56)));
                    stage=11;
                    busy=false;
                    return;
                }
                long time=stage==2 ? 18000L : 6000L;
                level.clockManager().setTotalTicks(level.dimensionType().defaultClock().orElseThrow(),time);
                int spacing=stage==8?192:stage==10?34:48;
                int salt=stage==8?79135269:stage==10?79135271:79135268;
                var placement=new RandomSpreadStructurePlacement(spacing,spacing==192?64:spacing==34?12:17,RandomSpreadType.LINEAR,salt);
                var network=new Network(level.getSeed());
                for(int i=stage==10?16:0;i<300;i++){
                    var t=placement.getPotentialStructureChunk(level.getSeed(),i*spacing,0);
                    var point=new Network.Point(t.getMiddleBlockX(),t.getMiddleBlockZ());
                    var plan=new ChamberPlan(network.layout(point));
                    if(spacing==48 && (stage==6 ? plan.state.ordinal()!=2 : stage==7 ? plan.state.ordinal()!=3 :
                         plan.state.ordinal()!=0 || plan.size.ordinal()!=1))continue;

                    level.getChunkAt(new BlockPos(point.x(),0,point.z()));
                    var starts=level.structureManager().startsForStructure(t,s->spacing==48 ? s instanceof SettlementStructure : s instanceof Excavation);
                    if(starts.isEmpty())continue;
                    var piece=starts.getFirst().getPieces().getFirst();
                    var o=piece instanceof ChamberPiece chamber ? chamber.origin() : ((DigPiece)piece).origin();
                    if(spacing==34 && piece.getBoundingBox().maxX()-o.getX()!=20)continue;
                    double x=.5,y=plan.city.deck+1.01,z=-plan.city.ring+.5;
                    float yaw=0,pitch=12;
                    if(stage==1 || stage==6 || stage==7){y+=5;z+=3;}
                    if(stage==2){z=-plan.pool-1.5;y=2;pitch=-14;}
                    if(stage==3 || stage==4 || stage==5){
                        var a=stage==5?plan.city.plots.get(plan.city.homes):plan.city.plots.get(0);
                        int v=stage==4?1:-3;
                        x=a.x(0,v)+.5;z=a.z(0,v)+.5;
                        yaw=a.dx()==1?-90:a.dx()==-1?90:a.dz()==1?0:180;
                        pitch=stage==4?14:-7;
                    }
                    if(stage==8){z=-13;y=3;pitch=7;}
                    if(stage==9){x=plan.radius+7;z=.5;y=plan.city.deck+1.01;yaw=-90;pitch=0;}
                    if(stage==10){x=4.5;y=1;z=-6;pitch=10;yaw=-54;}
                    System.out.println("QA stage "+stage+" "+o+" "+plan.size+" "+plan.state+" actual "+(o.getX()+x)+" "+(o.getY()+y)+" "+(o.getZ()+z));
                    p.teleportTo(level,o.getX()+x,o.getY()+y,o.getZ()+z,java.util.Set.of(),yaw,pitch,true);break;
                }
                busy=false;
            });
        }
        if(stage==11 && ticks>25)mc.stop();
    }
}
