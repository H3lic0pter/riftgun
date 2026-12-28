package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.scorched.OriginTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

/** Worldgen can finish immediately. Map searches yield between expensive noise columns. */
public final class SiteSurvey {
    private final GenerationContext context;
    private final int x,z;
    private final ChamberPlan plan;
    private int cursor,low=Integer.MAX_VALUE,high=Integer.MIN_VALUE;

    private SiteSurvey(GenerationContext context,int x,int z,ChamberPlan plan) {
        this.context=context;
        this.x=x;
        this.z=z;
        this.plan=plan;
    }
    public static SiteSurvey city(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(),z=c.chunkPos().getMiddleBlockZ();
        if (c.biomeSource().possibleBiomes().stream().noneMatch(c.validBiome())) return null;
        var plan=new ChamberPlan(c.random().nextLong());
        if (new Network(c.seed(),c.registryAccess()).waterNear(new Network.Point(x,z),181)) return null;
        return new SiteSurvey(c,x,z,plan);
    }
    public static SiteSurvey tower(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(),z=c.chunkPos().getMiddleBlockZ();
        if (Math.max(Math.abs(x),Math.abs(z))<276 || c.biomeSource().possibleBiomes().stream().noneMatch(c.validBiome()))
            return null;
        var point=new Network.Point(x,z);
        var network=new Network(c.seed(),c.registryAccess());
        if (network.campNear(point,30) || !network.clear(point,17,true)) return null;
        return new SiteSurvey(c,x,z,null);
    }

    static int floor(GenerationContext c,int x,int z,ChamberPlan plan) {
        var survey=new SiteSurvey(c,x,z,plan);
        survey.advance(Long.MAX_VALUE);
        return survey.floor();
    }
    public boolean advance(long deadline) {
        int side=plan==null?3:5;
        while (cursor<side*side) {
            if (deadline!=Long.MAX_VALUE && System.nanoTime()>=deadline) return false;
            int u=cursor/side-side/2,v=cursor%side-side/2;
            int px=x+(plan==null?u*12:u*plan.radius/2);
            int pz=z+(plan==null?v*12:v*plan.radius/2);
            int y=context.chunkGenerator().getFirstOccupiedHeight(px,pz,Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(),context.randomState());
            if (plan!=null) y=OriginTerrain.surface(px,pz,y);
            low=Math.min(low,y);
            high=Math.max(high,y);
            cursor++;
        }
        return true;
    }
    private int floor() {
        if (Math.abs(x)<=15 && Math.abs(z-plan.city.ring-7)<=26) return Integer.MIN_VALUE;
        return Math.min(10-plan.height/2,low-plan.height-19);
    }
    public BlockPos center() {
        if (plan==null) return high-low>13 || low<0 ? null : new BlockPos(x,high+6,z);
        int floor=floor();
        return floor< -46 ? null : new BlockPos(x,floor,z);
    }
    ChamberPlan plan() { return plan; }

    public BlockPos marker() {
        var at=center();
        // Vanilla Structure.findValidGenerationPoint samples the start biome at quart resolution.
        if (at==null || !context.validBiome().test(context.biomeSource().getNoiseBiome(
            x>>2,at.getY()>>2,z>>2,context.randomState().sampler()))) return null;
        return plan==null?at:entrance(at,plan);
    }
    static BlockPos entrance(BlockPos center,ChamberPlan plan) {
        return center.north(plan.city.ring+7);
    }
}
