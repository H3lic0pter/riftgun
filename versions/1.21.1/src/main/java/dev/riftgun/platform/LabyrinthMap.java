package dev.riftgun.platform;

import com.mojang.serialization.MapCodec;
import dev.riftgun.acid.CorrosiveSea;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.*;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.*;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.*;

@EventBusSubscriber(modid="riftgun")
public final class LabyrinthMap implements LootItemFunction {
    private static final ResourceLocation ID=ResourceLocation.parse("riftgun:acid_labyrinth");
    private static final DeferredRegister<LootItemFunctionType<?>> FUNCTIONS=DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE,"riftgun");
    private static final DeferredRegister<MapDecorationType> SYMBOLS=DeferredRegister.create(Registries.MAP_DECORATION_TYPE,"riftgun");
    private static final DeferredHolder<MapDecorationType,MapDecorationType> SYMBOL=SYMBOLS.register("acid_labyrinth",()->new MapDecorationType(ID,true,0xb6f542,true,true));
    private static final java.util.function.Supplier<LootItemFunctionType<LabyrinthMap>> FUNCTION=FUNCTIONS.register(
        "labyrinth_map",()->new LootItemFunctionType<>(MapCodec.unit(LabyrinthMap::new)));

    static void register(IEventBus bus) { FUNCTIONS.register(bus); SYMBOLS.register(bus); }
    @Override public LootItemFunctionType<?> getType() { return FUNCTION.get(); }

    // The registry only runs this function on a server loot roll. No structure starts or chunk tickets are requested.
    private static final Map<Object,Map<ChunkPos,Optional<BlockPos>>> CACHE=new WeakHashMap<>();
    private static final ArrayDeque<Chart> PENDING=new ArrayDeque<>();

    static Optional<BlockPos> locate(ServerLevel level,BlockPos from) {
        if (!level.dimension().equals(CorrosiveSea.KEY) || !level.getServer().getWorldData().worldGenOptions().generateStructures())
            return Optional.empty();
        var holder=level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE,ID));
        var source=level.getChunkSource();
        var generator=source.getGenerator();
        var state=source.getGeneratorState();
        var points=new ArrayList<ChunkPos>();
        var start=new ChunkPos(from);
        for (var placement:state.getPlacementsForStructure(holder)) {
            if (!(placement instanceof RandomSpreadStructurePlacement spread)) continue;
            for (int x=-2;x<=2;x++) for (int z=-2;z<=2;z++) {
                var p=spread.getPotentialStructureChunk(level.getSeed(),start.x+x*spread.spacing(),start.z+z*spread.spacing());
                if (spread.isStructureChunk(state,p.x,p.z) && level.getWorldBorder().isWithinBounds(p)) points.add(p);
            }
        }
        points.sort(Comparator.comparingDouble(p->p.getMiddleBlockPosition(from.getY()).distSqr(from)));
        var cache=CACHE.computeIfAbsent(level.getServer().getResourceManager(),k->new LinkedHashMap<>(512,.75f,true));
        var visits=LabyrinthVisits.get(level);
        Optional<BlockPos> nearest=Optional.empty();
        for (var p:points) {
            var found=cache.computeIfAbsent(p,c->holder.value().findValidGenerationPoint(new Structure.GenerationContext(
                level.registryAccess(),generator,generator.getBiomeSource(),source.randomState(),level.getStructureManager(),
                level.getSeed(),c,level,holder.value().biomes()::contains)).map(stub->((AcidLabyrinth.Piece)stub.getPiecesBuilder().build().pieces().getFirst()).spire()));
            if (cache.size()>512) cache.remove(cache.keySet().iterator().next());
            if (found.isEmpty()) continue;
            if (!visits.contains(p.toLong())) return found;
            if (nearest.isEmpty()) nearest=found;
        }
        return nearest;
    }

    @Override public ItemStack apply(ItemStack input,LootContext context) {
        var level=context.getLevel();
        var origin=context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin==null) return ItemStack.EMPTY;
        var target=locate(level,BlockPos.containing(origin)).orElse(null);
        if (target==null) return ItemStack.EMPTY;
        var stack=MapItem.create(level,target.getX(),target.getZ(),(byte)2,true,true);
        MapItemSavedData.addTargetDecoration(stack,target,"labyrinth",SYMBOL);
        stack.set(DataComponents.ITEM_NAME,Component.translatable("item.riftgun.labyrinth_map"));
        PENDING.add(new Chart(level,Objects.requireNonNull(MapItem.getSavedData(stack,level))));
        return stack;
    }

    private static final class Chart {
        final ServerLevel level;
        final MapItemSavedData data;
        int cursor;
        Chart(ServerLevel level,MapItemSavedData data) { this.level=level; this.data=data; }

        void row() {
            var source=level.getChunkSource();
            var biomes=source.getGenerator().getBiomeSource();
            var sampler=source.randomState().sampler();
            // Scale 2 maps have exactly one quart per pixel. Sampling the generator avoids loading map chunks.
            int z=cursor++;
            for (int x=0;x<128;x++) {
                var biome=biomes.getNoiseBiome((data.centerX>>2)+x-64,0,(data.centerZ>>2)+z-64,sampler);
                boolean sea=biome.is(BiomeTags.WATER_ON_MAP_OUTLINES);
                var color=sea?MapColor.COLOR_CYAN:MapColor.COLOR_BROWN;
                if (data.colors[z*128+x]==0)
                    data.setColor(x,z,color.getPackedId(sea && (z&3)==0?MapColor.Brightness.LOW:MapColor.Brightness.NORMAL));
            }
        }
    }

    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        long until=System.nanoTime()+2_000_000;
        while (!PENDING.isEmpty() && System.nanoTime()<until) {
            Chart chart=PENDING.getFirst();
            chart.row();
            if (chart.cursor==128) PENDING.removeFirst();
        }
    }

    @SubscribeEvent public static void stop(ServerStoppedEvent event) { PENDING.clear(); CACHE.clear(); }
}
