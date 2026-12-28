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
        var survey=SiteSurvey.city(context);
        if (survey==null) return Optional.empty();
        survey.advance(Long.MAX_VALUE);
        var center=survey.center();
        if (center==null) return Optional.empty();
        var plan=survey.plan();
        int x=center.getX(),z=center.getZ()-plan.city.ring-5;
        int surface=context.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,
            context.heightAccessor(),context.randomState());
        int rise=dev.riftgun.scorched.OriginTerrain.surface(x,z,surface)-center.getY();
        return Optional.of(new GenerationStub(center,pieces->pieces.addPiece(new ChamberPiece(center,plan,rise))));
    }
}
