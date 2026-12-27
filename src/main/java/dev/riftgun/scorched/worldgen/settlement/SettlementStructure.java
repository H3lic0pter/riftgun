package dev.riftgun.scorched.worldgen.settlement;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

public final class SettlementStructure extends Structure {
    private static final MapCodec<SettlementStructure> CODEC = simpleCodec(SettlementStructure::new);
    public static final StructureType<SettlementStructure> TYPE = () -> CODEC;
    public static final StructurePieceType PIECE = (context, tag) -> new ChamberPiece(tag);

    private SettlementStructure(StructureSettings settings) { super(settings); }

    @Override public StructureType<?> type() { return TYPE; }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
        if (context.biomeSource().possibleBiomes().stream().noneMatch(context.validBiome())) return Optional.empty();
        var plan = new ChamberPlan(context.random().nextLong());
        if (new Network(context.seed()).waterNear(new Network.Point(x,z),181)) return Optional.empty();
        int floor = floor(context, x, z, plan);
        if (floor < -46) return Optional.empty();
        int surface = context.chunkGenerator().getFirstOccupiedHeight(x, z - plan.city.ring - 5,
            Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
        surface=dev.riftgun.scorched.OriginTerrain.surface(x,z-plan.city.ring-5,surface);
        int rise=surface-floor;
        var center = new BlockPos(x, floor, z);
        return Optional.of(new GenerationStub(center, pieces -> pieces.addPiece(new ChamberPiece(center, plan, rise))));
    }

    static int floor(GenerationContext context, int x, int z, ChamberPlan plan) {
        // Query noise only. Never request another chunk while placing a start.
        // The shaft extends up to 14 blocks south. Mines use this same exclusion.
        if (Math.abs(x)<=15 && Math.abs(z-plan.city.ring-7)<=26) return Integer.MIN_VALUE;
        int lowest = Integer.MAX_VALUE;
        for (int u = -2; u <= 2; u++) {
            for (int v = -2; v <= 2; v++) {
                int y = context.chunkGenerator().getFirstOccupiedHeight(x + u * plan.radius / 2,
                    z + v * plan.radius / 2, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                lowest = Math.min(lowest, dev.riftgun.scorched.OriginTerrain.surface(x+u*plan.radius/2,z+v*plan.radius/2,y));
            }
        }
        return Math.min(10 - plan.height / 2, lowest - plan.height - 19);
    }
}
