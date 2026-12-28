package dev.riftgun.adventure.structure;

import dev.riftgun.acid.CorrosiveSea;
import dev.riftgun.scorched.ScorchedWorld;
import java.util.*;
import dev.riftgun.lifecycle.BackgroundBudget;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.maps.*;

// Persist only unfinished work. Resolve map data lazily within the tick budget after restart.
public final class AdventureCharts extends SavedData {
    private static final long DRAW_NANOS=2_000_000;
    private static final long SEARCH_NANOS=1_000_000;

    public static void tick(net.minecraft.server.MinecraftServer server) {
        var sea=server.getLevel(CorrosiveSea.KEY);
        var desert=server.getLevel(ScorchedWorld.KEY);
        if (desert!=null) {
            BackgroundBudget.run(SEARCH_NANOS,0,until->ChartRequests.tick(desert,until));
            //? if <1.21.11 {
            BackgroundBudget.run(SEARCH_NANOS,0,until->dev.riftgun.scorched.TradeMaps.tick(desert,until));
            //?}
        }
        boolean swap=(server.getTickCount()&1)!=0;
        paint(swap?sea:desert);
        paint(swap?desert:sea);
    }

    private static void paint(ServerLevel level) {
        if (level!=null) BackgroundBudget.run(DRAW_NANOS,0,until->get(level).draw(level,until));
    }

    public static void stop() {
        LabyrinthMap.stop();
        ScorchedMap.stop();
        //? if <1.21.11 {
        dev.riftgun.scorched.TradeMaps.stop();
        //?}
    }

    //? if <1.21.11 {
    private static final Factory<AdventureCharts> FACTORY=new Factory<>(AdventureCharts::new,AdventureCharts::load);
    //?} else {
    /*private static final net.minecraft.world.level.saveddata.SavedDataType<AdventureCharts> TYPE =
        new net.minecraft.world.level.saveddata.SavedDataType<>(net.minecraft.resources.Identifier.parse("riftgun:labyrinth_charts"),
            AdventureCharts::new, CompoundTag.CODEC.xmap(AdventureCharts::load, AdventureCharts::save), null);
    *///?}
    private final ArrayDeque<MapId> pending=new ArrayDeque<>();
    final ChartRequests requests=new ChartRequests();
    private record Tile(int x,int z,byte scale) {}
    // SavedData is scoped to one dimension. Never copy a player's live exploration into the cache.
    private final LinkedHashMap<Tile,byte[]> tiles=new LinkedHashMap<>(64,.75f,true);
    private byte[] drawing;
    private int cursor;
    // Only complete rows are persisted. A restart resamples at most one partial row.
    private int column;
    private net.minecraft.world.level.biome.Climate.Sampler preview;

    static AdventureCharts get(ServerLevel level) {
        //? if <1.21.11 {
        return level.getDataStorage().computeIfAbsent(FACTORY,"riftgun_labyrinth_charts");
        //?} else {
        /*return level.getDataStorage().computeIfAbsent(TYPE);
        *///?}
    }

    //? if <1.21.11 {
    static AdventureCharts load(CompoundTag tag,HolderLookup.Provider registries) {
    //?} else {
    /*static AdventureCharts load(CompoundTag tag) {
    *///?}
        var charts=new AdventureCharts();
        //? if <1.21.11 {
        byte[] prefix=tag.getByteArray("Terrain");
        for (int id:tag.getIntArray("Maps")) charts.pending.add(new MapId(id));
        if (!charts.pending.isEmpty()) charts.cursor=Math.clamp(tag.getInt("Row"),0,127);
        //?} else {
        /*byte[] prefix=tag.getByteArray("Terrain").orElseGet(()->new byte[0]);
        for (int id:tag.getIntArray("Maps").orElseGet(() -> new int[0])) charts.pending.add(new MapId(id));
        if (!charts.pending.isEmpty()) charts.cursor=Math.clamp(tag.getIntOr("Row", 0),0,127);
        *///?}
        if (charts.cursor>0 && prefix.length==128*charts.cursor)
            charts.drawing=Arrays.copyOf(prefix,128*128);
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
        if (drawing!=null && cursor>0) tag.putByteArray("Terrain",Arrays.copyOf(drawing,cursor*128));
        return tag;
    }

    boolean enqueue(MapId id) {
        if (pending.contains(id)) return true;
        if (pending.size()>=256) return false;
        pending.add(id);
        setDirty();
        return true;
    }

    void draw(ServerLevel level) {
        draw(level,System.nanoTime()+DRAW_NANOS);
    }

    void draw(ServerLevel level,long until) {
        if (pending.isEmpty() || System.nanoTime()>=until) return;
        do {
            var data=level.getMapData(pending.getFirst());
            if (data!=null && data.dimension.equals(level.dimension()) && data.scale==2) {
                var key=new Tile(data.centerX,data.centerZ,data.scale);
                var tile=tiles.get(key);
                // Legacy saves have no terrain prefix. Rebuild those rows without reading explored pixels.
                if (drawing==null && tile==null) {
                    drawing=new byte[128*128];
                    cursor=0;
                }
                do {
                    if (tile==null) {
                        column=row(level,data,drawing,cursor,column,until);
                        if (column<128) break;
                        column=0;
                    }
                    var pixels=tile==null?drawing:tile;
                    for (int x=0;x<128;x++) {
                        int i=cursor*128+x;
                        if (data.colors[i]==0) data.setColor(x,cursor,pixels[i]);
                    }
                    cursor++;
                } while (cursor<128 && System.nanoTime()<until);
                if (cursor<128) break;
                if (tile==null) {
                    tiles.put(key,drawing);
                    if (tiles.size()>128) tiles.pollFirstEntry();
                }
            }
            drawing=null;
            column=0;
            pending.removeFirst();
            cursor=0;
        } while (!pending.isEmpty() && System.nanoTime()<until);
        setDirty();
    }

    private int row(ServerLevel level,MapItemSavedData data,byte[] pixels,int z,int start,long until) {
        var source=level.getChunkSource();
        var biomes=source.getGenerator().getBiomeSource();
        if (preview==null) preview=dev.riftgun.scorched.OriginBiomes.previewSampler(biomes,source.randomState().sampler());
        // Scale 2 maps have exactly one quart per pixel. Sampling the generator avoids loading map chunks.
        for (int x=start;x<128;x++) {
            if (x!=start && (x&15)==0 && System.nanoTime()>=until) return x;
            var biome=biomes.getNoiseBiome((data.centerX>>2)+x-64,0,(data.centerZ>>2)+z-64,preview);
            boolean sea=biome.is(BiomeTags.WATER_ON_MAP_OUTLINES);
            var color=sea?MapColor.COLOR_CYAN:MapColor.COLOR_BROWN;
            if (level.dimension()==ScorchedWorld.KEY) {
                //? if <1.21.11 {
                String id=biome.unwrapKey().map(k->k.location().getPath()).orElse("");
                //?} else {
                /*String id=biome.unwrapKey().map(k->k.identifier().getPath()).orElse("");
                *///?}
                color=switch (id) {
                    case "dry_deep_ocean" -> MapColor.TERRACOTTA_BROWN;
                    case "dry_ocean" -> MapColor.TERRACOTTA_ORANGE;
                    case "dry_river" -> MapColor.COLOR_BROWN;
                    case "scorched_badlands","scorched_spires" -> MapColor.TERRACOTTA_RED;
                    default -> MapColor.SAND;
                };
            }
            pixels[z*128+x]=color.getPackedId(sea && (z&3)==0?MapColor.Brightness.LOW:MapColor.Brightness.NORMAL);
        }
        return 128;
    }
}
