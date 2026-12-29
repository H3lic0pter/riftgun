package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

public final class ChamberPiece extends StructurePiece {
    private static final int FOUNDATION = 6;
    private final ChamberPlan plan;
    private final int surface;

    public ChamberPiece(BlockPos origin, ChamberPlan plan, int surface) {
        super(SettlementStructure.PIECE, 0, new BoundingBox(
            origin.getX() - plan.radius, origin.getY() - FOUNDATION, origin.getZ() - plan.radius,
            origin.getX() + plan.radius, origin.getY() + plan.height + 1, origin.getZ() + plan.radius));
        this.plan = plan;
        this.surface = surface;
    }

    ChamberPiece(CompoundTag tag) {
        super(SettlementStructure.PIECE, tag);
        //? if >=1.21.11 {
        /*surface = tag.getIntOr("Surface", 0);
        plan = new ChamberPlan(tag.getLongOr("Layout", 0L));
        *///?} else {
        surface = tag.getInt("Surface");
        plan = new ChamberPlan(tag.getLong("Layout"));
        //?}
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putLong("Layout", plan.seed);
        tag.putInt("Surface", surface);
    }

    public ChamberPlan plan() { return plan; }

    @Override public BlockPos getLocatorPosition() {
        return SiteSurvey.entrance(origin(),plan).above(surface);
    }

    public boolean protects(BlockPos pos) {
        return plan.city.occupied && containsInterior(pos);
    }

    public boolean containsInterior(BlockPos pos) {
        if (surface == 0 || !boundingBox.isInside(pos)) return false;
        var local = pos.subtract(origin());
        int x = local.getX(), y = local.getY(), z = local.getZ();
        var c = plan.column(x,z);
        if (c != null && y>c.floor() && y<c.roof()) return true;
        if (y>0 && y<=(c==null ? plan.height : c.roof()-1) && plan.city.poolDistrict(x,z,plan.pool)) return true;
        int h=plan.city.roadHeight(z);
        if (y<=h || y>h+6) return false;
        if (plan.city.street(x,z) || plan.city.crossing(x,z)) return true;
        for (var a : plan.city.plots)
            if (Math.abs(x-a.x(0,3))<=3 && Math.abs(z-a.z(0,3))<=3) return true;
        return false;
    }

    public BlockPos origin() {
        var center = boundingBox.getCenter();
        return new BlockPos(center.getX(), boundingBox.minY() + FOUNDATION, center.getZ());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox bounds, ChunkPos chunk, BlockPos reference) {
        if (!level.getLevel().dimension().equals(ScorchedWorld.KEY)) return;
        generate(level,bounds,false);
    }

    public void generate(WorldGenLevel level,BoundingBox bounds,boolean preview) {
        var finishes=preview ? new CityFinishes() : null;
        generate(level,bounds,finishes);
        if (finishes!=null) finishes.finish(level);
    }

    public void generate(WorldGenLevel level,BoundingBox bounds,CityFinishes finishes) {
        boolean preview=finishes!=null;
        BlockPos origin = origin();
        var garden = new ChamberGarden(plan, origin.getY());
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = Math.max(bounds.minX(), boundingBox.minX()); x <= Math.min(bounds.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(bounds.minZ(), boundingBox.minZ()); z <= Math.min(bounds.maxZ(), boundingBox.maxZ()); z++) {
                int dx = x - origin.getX(), dz = z - origin.getZ();
                var column = plan.column(dx, dz);
                int base = origin.getY();
                // Seal exposed springs, including those immediately outside the excavation.
                for (int y = base - FOUNDATION; y <= base + plan.height + 1; y++) {
                    cursor.set(x, y, z);
                    if (!level.getFluidState(cursor).isEmpty())
                        level.setBlock(cursor, Blocks.STONE.defaultBlockState(), 2);
                }
                if (column == null) continue;
                int floor = base + column.floor();
                int roof = preview ? base + column.roof() : Math.min(base + column.roof(), level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 16);
                if (roof - floor < 5) continue;
                if (preview) {
                    for (int y=base-1;y<=floor;y++) level.setBlock(cursor.set(x,y,z),Blocks.STONE.defaultBlockState(),2);
                    level.setBlock(cursor.set(x,roof,z),Blocks.STONE.defaultBlockState(),2);
                }
                for (int y = floor + 1; y < roof; y++) {
                    level.setBlock(cursor.set(x, y, z), Blocks.CAVE_AIR.defaultBlockState(), 2);
                }
                garden.decorate(level, cursor, dx, dz, floor, roof);
            }
        }
        if (surface > 0) {
            var city=new StoneCity(level,bounds,origin,plan);
            city.finishes=finishes;
            city.build(surface);
        }
    }
}
