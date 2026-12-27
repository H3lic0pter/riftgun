package dev.riftgun.scorched;

import dev.riftgun.scorched.worldgen.settlement.ChamberPiece;
import dev.riftgun.scorched.worldgen.settlement.ChamberPlan.State;
import dev.riftgun.scorched.worldgen.settlement.SettlementStructure;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber(modid="riftgun")
public final class RuinSpawns {
    // NaturalSpawner checks that the selected entry is still in the list by identity.
    private static final List<SpawnerData> WILD=List.of(
        new SpawnerData(EntityType.SPIDER,35,1,3), new SpawnerData(EntityType.ZOMBIE,30,1,3),
        new SpawnerData(EntityType.SKELETON,15,1,3), new SpawnerData(EntityType.CREEPER,10,1,2),
        new SpawnerData(EntityType.WITCH,8,1,1), new SpawnerData(EntityType.ENDERMAN,2,1,1));
    private static final List<SpawnerData> DEAD=List.of(
        new SpawnerData(EntityType.SPIDER,15,1,3), new SpawnerData(EntityType.ZOMBIE,10,1,3),
        new SpawnerData(EntityType.HUSK,35,1,3), new SpawnerData(EntityType.SKELETON,30,1,3),
        new SpawnerData(EntityType.CREEPER,5,1,2), new SpawnerData(EntityType.WITCH,3,1,1),
        new SpawnerData(EntityType.ENDERMAN,2,1,1));

    public static State state(ServerLevel level,BlockPos pos) {
        if (!level.dimension().equals(ScorchedWorld.KEY) || !level.hasChunkAt(pos)) return null;
        for (var start:level.structureManager().startsForStructure(new ChunkPos(pos),s->s instanceof SettlementStructure))
            for (var piece:start.getPieces())
                if (piece instanceof ChamberPiece city && city.containsInterior(pos)) return city.plan().state;
        return null;
    }

    @SubscribeEvent
    public static void monsters(LevelEvent.PotentialSpawns event) {
        if (event.getMobCategory()!=MobCategory.MONSTER || !(event.getLevel() instanceof ServerLevel level)) return;
        var state=state(level,event.getPos());
        if (state!=State.DEAD && state!=State.ABANDONED) return;
        List.copyOf(event.getSpawnerDataList()).forEach(event::removeSpawnerData);
        (state==State.DEAD ? DEAD : WILD).forEach(event::addSpawnerData);
    }
}
