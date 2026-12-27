package dev.riftgun.adventure.structure;

import com.mojang.serialization.MapCodec;
import dev.riftgun.acid.CorrosiveSea;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.saveddata.SavedData;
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

public final class LabyrinthMap implements LootItemFunction {
    //? if <1.21.11 {
    @Override public LootItemFunctionType<?> getType() { return MapRegistration.FUNCTION.get(); }
    //?} else {
    /*@Override public MapCodec<? extends LootItemFunction> codec() { return MapRegistration.FUNCTION.get(); }
    *///?}

    // The registry only runs this function on a server loot roll. No structure starts or chunk tickets are requested.
    private static final Map<Object,Map<ChunkPos,Optional<BlockPos>>> CACHE=new WeakHashMap<>();

    private static long distance(BlockPos a,BlockPos b) {
        long dx=(long)a.getX()-b.getX(), dz=(long)a.getZ()-b.getZ();
        return dx*dx+dz*dz;
    }

    static Optional<BlockPos> locate(ServerLevel level,BlockPos from) {
        //? if <1.21.11 {
        if (!level.dimension().equals(CorrosiveSea.KEY) || !level.getServer().getWorldData().worldGenOptions().generateStructures())
        //?} else {
        /*if (!level.dimension().equals(CorrosiveSea.KEY) || !level.getServer().getWorldGenSettings().options().generateStructures())
        *///?}
            return Optional.empty();
        return locateCandidate(level, from);
    }

    static Optional<BlockPos> locateCandidate(ServerLevel level, BlockPos from) {
        //? if <1.21.11 {
        var holder=level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE,MapRegistration.ID));
        //?} else {
        /*var holder=level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE,MapRegistration.ID));
        *///?}
        var source=level.getChunkSource();
        var generator=source.getGenerator();
        var state=source.getGeneratorState();
        var points=new ArrayList<ChunkPos>();
        //? if <1.21.11 {
        var start=new ChunkPos(from);
        //?} else {
        /*var start=ChunkPos.containing(from);
        *///?}
        for (var placement:state.getPlacementsForStructure(holder)) {
            if (!(placement instanceof RandomSpreadStructurePlacement spread)) continue;
            for (int x=-2;x<=2;x++) for (int z=-2;z<=2;z++) {
                //? if <1.21.11 {
                var p=spread.getPotentialStructureChunk(level.getSeed(),start.x+x*spread.spacing(),start.z+z*spread.spacing());
                if (spread.isStructureChunk(state,p.x,p.z) && level.getWorldBorder().isWithinBounds(p)) points.add(p);
                //?} else {
                /*var p=spread.getPotentialStructureChunk(level.getSeed(),start.x()+x*spread.spacing(),start.z()+z*spread.spacing());
                if (spread.isStructureChunk(state,p.x(),p.z()) && level.getWorldBorder().isWithinBounds(p)) points.add(p);
                *///?}
            }
        }
        points.sort(Comparator.comparingDouble(p->p.getMiddleBlockPosition(from.getY()).distSqr(from)));
        var cache=CACHE.computeIfAbsent(level.getServer().getResourceManager(),k->new LinkedHashMap<>(512,.75f,true));
        var visits=LabyrinthVisits.get(level);
        Comparator<BlockPos> order=Comparator.comparingLong((BlockPos p)->distance(p,from))
            .thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ);
        BlockPos nearest=null,unvisited=null;
        for (var p:points) {
            // Chunk centres are a lower-bound filter only. A rotation can shift the spire toward us.
            if (unvisited!=null) {
                long bound=(long)Math.ceil(Math.sqrt(distance(unvisited,from)))
                    +Math.abs(LabyrinthPlan.RADIUS-LabyrinthPlan.SPIRE_Z);
                if (distance(p.getMiddleBlockPosition(0),from)>bound*bound) break;
            }
            var found=cache.computeIfAbsent(p,c->holder.value().findValidGenerationPoint(new Structure.GenerationContext(
                level.registryAccess(),generator,generator.getBiomeSource(),source.randomState(),level.getStructureManager(),
                level.getSeed(),c,level,holder.value().biomes()::contains)).map(stub->((AcidLabyrinth.Piece)stub.getPiecesBuilder().build().pieces().getFirst()).spire()));
            if (cache.size()>512) cache.remove(cache.keySet().iterator().next());
            if (found.isEmpty()) continue;
            BlockPos spire=found.get();
            if (nearest==null || order.compare(spire,nearest)<0) nearest=spire;
            //? if <1.21.11 {
            if (!visits.contains(p.toLong()) && (unvisited==null || order.compare(spire,unvisited)<0)) unvisited=spire;
            //?} else {
            /*if (!visits.contains(p.pack()) && (unvisited==null || order.compare(spire,unvisited)<0)) unvisited=spire;
            *///?}
        }
        return Optional.ofNullable(unvisited!=null?unvisited:nearest);
    }

    @Override public ItemStack apply(ItemStack input,LootContext context) {
        var level=context.getLevel();
        //? if <1.21.11 {
        var origin=context.getParamOrNull(LootContextParams.ORIGIN);
        //?} else {
        /*var origin=context.getOptionalParameter(LootContextParams.ORIGIN);
        *///?}
        if (origin==null) return ItemStack.EMPTY;
        long started = System.nanoTime();
        var target=locate(level,BlockPos.containing(origin)).orElse(null);
        report("locate", started);
        if (target==null) return ItemStack.EMPTY;
        var stack=MapItem.create(level,target.getX(),target.getZ(),(byte)2,true,true);
        MapItemSavedData.addTargetDecoration(stack,target,"labyrinth",MapRegistration.SYMBOL);
        stack.set(DataComponents.ITEM_NAME,Component.translatable("item.riftgun.labyrinth_map"));
        Charts.get(level).enqueue(Objects.requireNonNull(stack.get(DataComponents.MAP_ID)));
        return stack;
    }

    private static void report(String stage, long started) {
        var logger = com.mojang.logging.LogUtils.getLogger();
        if (logger.isDebugEnabled()) logger.debug("Labyrinth map {} took {} us", stage, (System.nanoTime()-started)/1000);
    }

    // Persist only unfinished work. Resolve map data lazily within the tick budget after restart.
    static final class Charts extends SavedData {
        //? if <1.21.11 {
        private static final Factory<Charts> FACTORY=new Factory<>(Charts::new,Charts::load);
        //?} else {
        /*private static final net.minecraft.world.level.saveddata.SavedDataType<Charts> TYPE =
            new net.minecraft.world.level.saveddata.SavedDataType<>(Identifier.parse("riftgun:labyrinth_charts"),
                Charts::new, CompoundTag.CODEC.xmap(Charts::load, Charts::save), null);
        *///?}
        private final ArrayDeque<MapId> pending=new ArrayDeque<>();
        private int cursor;

        static Charts get(ServerLevel level) {
            //? if <1.21.11 {
            return level.getDataStorage().computeIfAbsent(FACTORY,"riftgun_labyrinth_charts");
            //?} else {
            /*return level.getDataStorage().computeIfAbsent(TYPE);
            *///?}
        }

        //? if <1.21.11 {
        static Charts load(CompoundTag tag,HolderLookup.Provider registries) {
        //?} else {
        /*static Charts load(CompoundTag tag) {
        *///?}
            var charts=new Charts();
            //? if <1.21.11 {
            for (int id:tag.getIntArray("Maps")) charts.pending.add(new MapId(id));
            if (!charts.pending.isEmpty()) charts.cursor=Math.clamp(tag.getInt("Row"),0,127);
            //?} else {
            /*for (int id:tag.getIntArray("Maps").orElseGet(() -> new int[0])) charts.pending.add(new MapId(id));
            if (!charts.pending.isEmpty()) charts.cursor=Math.clamp(tag.getIntOr("Row", 0),0,127);
            *///?}
            return charts;
        }

        //? if <1.21.11 {
        @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider registries) {
        //?} else {
        /*private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
        *///?}
            tag.putIntArray("Maps",pending.stream().mapToInt(MapId::id).toArray());
            tag.putInt("Row",cursor);
            return tag;
        }

        void enqueue(MapId id) {
            pending.add(id);
            setDirty();
        }

        void draw(ServerLevel level) {
            if (pending.isEmpty()) return;
            long started=System.nanoTime();
            long until=started+2_000_000;
            do {
                var data=level.getMapData(pending.getFirst());
                if (data!=null && data.dimension.equals(CorrosiveSea.KEY) && data.scale==2) {
                    do {
                        row(level,data,cursor++);
                    } while (cursor<128 && System.nanoTime()<until);
                    if (cursor<128) break;
                }
                pending.removeFirst();
                cursor=0;
            } while (!pending.isEmpty() && System.nanoTime()<until);
            setDirty();
            report("draw batch", started);
        }

        private static void row(ServerLevel level,MapItemSavedData data,int z) {
            var source=level.getChunkSource();
            var biomes=source.getGenerator().getBiomeSource();
            var sampler=source.randomState().sampler();
            // Scale 2 maps have exactly one quart per pixel. Sampling the generator avoids loading map chunks.
            for (int x=0;x<128;x++) {
                var biome=biomes.getNoiseBiome((data.centerX>>2)+x-64,0,(data.centerZ>>2)+z-64,sampler);
                boolean sea=biome.is(BiomeTags.WATER_ON_MAP_OUTLINES);
                var color=sea?MapColor.COLOR_CYAN:MapColor.COLOR_BROWN;
                if (data.colors[z*128+x]==0)
                    data.setColor(x,z,color.getPackedId(sea && (z&3)==0?MapColor.Brightness.LOW:MapColor.Brightness.NORMAL));
            }
        }
    }

    public static void tick(net.minecraft.server.MinecraftServer server) {
        var level=server.getLevel(CorrosiveSea.KEY);
        if (level!=null) Charts.get(level).draw(level);
    }

    public static void stop() { CACHE.clear(); }
}
