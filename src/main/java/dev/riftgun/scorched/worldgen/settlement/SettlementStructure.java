package dev.riftgun.scorched.worldgen.settlement;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SettlementStructure extends Structure {
    private static final MapCodec<SettlementStructure> CODEC = simpleCodec(SettlementStructure::new);
    private static final StructureType<SettlementStructure> TYPE = () -> CODEC;
    static final StructurePieceType PIECE = (context, tag) -> new ChamberPiece(tag);

    public static void register(IEventBus bus) {
        var types = DeferredRegister.create(Registries.STRUCTURE_TYPE, "riftgun");
        var pieces = DeferredRegister.create(Registries.STRUCTURE_PIECE, "riftgun");
        types.register("scorched_settlement", () -> TYPE);
        pieces.register("scorched_chamber", () -> PIECE);
        types.register(bus);
        pieces.register(bus);
    }

    private SettlementStructure(StructureSettings settings) { super(settings); }

    @Override public StructureType<?> type() { return TYPE; }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
        var plan = new ChamberPlan(context.random().nextLong());
        // Query noise only. Never request another chunk while placing a start.
        int lowest = Integer.MAX_VALUE;
        for (int u = -2; u <= 2; u++) {
            for (int v = -2; v <= 2; v++) {
                int y = context.chunkGenerator().getFirstOccupiedHeight(x + u * plan.radius / 2,
                    z + v * plan.radius / 2, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                lowest = Math.min(lowest, y);
            }
        }
        int floor = Math.min(10 - plan.height / 2, lowest - plan.height - 19);
        if (floor < -46) return Optional.empty();
        var center = new BlockPos(x, floor, z);
        return Optional.of(new GenerationStub(center, pieces -> pieces.addPiece(new ChamberPiece(center, plan))));
    }
}
