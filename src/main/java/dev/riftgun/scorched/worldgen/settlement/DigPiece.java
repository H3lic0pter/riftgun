package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

public final class DigPiece extends StructurePiece {
    private final DigKind kind;
    private final int surface, radius;
    private final long seed;
    private final int[] route;

    DigPiece(BlockPos center,DigKind kind,int surface,long seed) {
        this(center,kind.radius,kind,surface,seed);
    }

    private DigPiece(BlockPos center,int radius,DigKind kind,int surface,long seed) {
        super(Excavation.PIECE,0,new BoundingBox(center.getX()-radius-7,center.getY()-12,center.getZ()-radius-7,
            center.getX()+radius+7,kind==DigKind.RESERVOIR ? center.getY()+27 : surface+5,center.getZ()+radius+7));
        this.kind=kind;
        this.radius=radius;
        this.surface=surface;
        this.seed=seed;
        route=new int[0];
    }

    static DigPiece segment(Network.Point min,Network.Route r,int start,int end,int cell) {
        int x=Math.max(min.x(),Math.min(r.a().x(),r.b().x())-3);
        int z=Math.max(min.z(),Math.min(r.a().z(),r.b().z())-3);
        int maxX=Math.min(min.x()+cell-1,Math.max(r.a().x(),r.b().x())+3);
        int maxZ=Math.min(min.z()+cell-1,Math.max(r.a().z(),r.b().z())+3);
        if(x>maxX || z>maxZ) return null;
        return new DigPiece(new BoundingBox(x,Math.min(start,end)-10,z,maxX,Math.max(start,end)+6,maxZ),r,start,end);
    }

    private DigPiece(BoundingBox bounds,Network.Route r,int start,int end) {
        super(Excavation.PIECE,0,bounds);
        kind=DigKind.route(r.condition());
        radius=0;
        surface=0;
        seed=r.id();
        route=new int[]{r.a().x(),r.a().z(),r.b().x(),r.b().z(),r.from().x(),r.from().z(),r.to().x(),r.to().z(),start,end};
    }

    DigPiece(CompoundTag t) {
        super(Excavation.PIECE,t);
        //? if >=1.21.11 {
        /*kind=DigKind.saved(t.getIntOr("Kind",0));
        surface=t.getIntOr("Surface",0);
        radius=t.getIntOr("Radius",0);
        seed=t.getLongOr("Seed",0);
        route=t.getIntArray("Route").orElseThrow();
        *///?} else {
        kind=DigKind.saved(t.getInt("Kind"));
        surface=t.getInt("Surface");
        radius=t.getInt("Radius");
        seed=t.getLong("Seed");
        route=t.getIntArray("Route");
        //?}
    }

    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag t) {
        t.putInt("Kind",kind.savedId);
        t.putInt("Surface",surface);
        t.putInt("Radius",radius);
        t.putLong("Seed",seed);
        t.putIntArray("Route",route);
    }

    public boolean hasMapLoot() { return !kind.tunnel() && kind!=DigKind.RESERVOIR; }

    public BlockPos origin() { return new BlockPos(boundingBox.minX()+radius+7,boundingBox.minY()+12,boundingBox.minZ()+radius+7); }
    public boolean protects(BlockPos pos) {
        var d=pos.subtract(origin());
        if(kind==DigKind.CAMP && Ruins.activeCamp(seed)) return Math.max(Math.abs(d.getX()),Math.abs(d.getZ()))<radius
            && d.getY()>0 && d.getY()<5;
        if(kind!=DigKind.RESERVOIR) return false;
        return d.getY()>=-4 && d.getY()<Ruins.ceiling(d.getX(),d.getZ());
    }

    @Override public void postProcess(WorldGenLevel level,StructureManager structures,ChunkGenerator generator,
            RandomSource random,BoundingBox bounds,ChunkPos chunk,BlockPos reference) {
        if (!level.getLevel().dimension().equals(ScorchedWorld.KEY)) return;
        var ruins=new Ruins(level,origin(),kind,seed,radius,surface);
        var custom=!kind.tunnel() ? dev.riftgun.adventure.structure.ScorchedLibrary.pick(
            kind.template,"default",seed) : null;
        ruins.templated=custom!=null;
        for(int x=Math.max(bounds.minX(),boundingBox.minX());x<=Math.min(bounds.maxX(),boundingBox.maxX());x++)
            for(int z=Math.max(bounds.minZ(),boundingBox.minZ());z<=Math.min(bounds.maxZ(),boundingBox.maxZ());z++)
                if(kind.tunnel()) ruins.tunnel(x,z,route);
                else ruins.column(x-origin().getX(),z-origin().getZ());
        if (custom!=null) dev.riftgun.adventure.structure.ScorchedLibrary.applyDig(
            level,origin(),bounds,custom.template(),seed,kind,radius);
    }
}
