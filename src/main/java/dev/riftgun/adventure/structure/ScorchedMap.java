package dev.riftgun.adventure.structure;

import com.mojang.serialization.*;
import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.worldgen.settlement.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.saveddata.maps.*;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.*;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Predict starts from the same placement and terrain checks as worldgen, without chunk tickets. */
public record ScorchedMap(Target target) implements LootItemFunction {
    public enum Target {
        CITY("scorched_settlement",3), DEAD("scorched_settlement",12),
        RESERVOIR("sealed_reservoir",4), LIGHTHOUSE("lighthouse",4);
        final String structure;
        final int radius;
        Rarity rarity() {
            return switch (this) {
                case CITY, DEAD -> Rarity.UNCOMMON;
                case LIGHTHOUSE, RESERVOIR -> Rarity.RARE;
            };
        }
        Target(String structure,int radius) { this.structure=structure; this.radius=radius; }
    }
    static final MapCodec<ScorchedMap> CODEC=Codec.STRING.fieldOf("target").flatXmap(name->{
        for (var target:Target.values()) {
            if (target.name().equalsIgnoreCase(name)) return DataResult.success(new ScorchedMap(target));
        }
        return DataResult.error(()->"Unknown scorched map target "+name);
    },map->DataResult.success(map.target.name().toLowerCase(Locale.ROOT)));

    //? if <1.21.11 {
    @Override public LootItemFunctionType<?> getType() { return MapRegistration.SCORCHED.get(); }
    //?} else {
    /*@Override public MapCodec<? extends LootItemFunction> codec() { return CODEC; }
    *///?}

    @Override public ItemStack apply(ItemStack input,LootContext context) {
        //? if <1.21.11 {
        var origin=context.getParamOrNull(LootContextParams.ORIGIN);
        //?} else {
        /*var origin=context.getOptionalParameter(LootContextParams.ORIGIN);
        *///?}
        if (origin==null || context.getLevel().dimension()!=ScorchedWorld.KEY) return input;
        if (!structuresEnabled(context.getLevel())) return input;
        return ChartRequests.loot(context.getLevel(),BlockPos.containing(origin),target);
    }

    private static boolean structuresEnabled(ServerLevel level) {
        //? if <1.21.11 {
        return level.getServer().getWorldData().worldGenOptions().generateStructures();
        //?} else {
        /*return level.getServer().getWorldGenSettings().options().generateStructures();
        *///?}
    }

    private record Key(Target target,ChunkPos chunk) {}
    private static final Map<Object,Map<Key,Optional<BlockPos>>> CACHE=new WeakHashMap<>();
    static void stop() { CACHE.clear(); }

    public static final class Search {
        private final ServerLevel level;
        private final BlockPos origin;
        private final Target target;
        private final Holder<Structure> structure;
        private final List<RandomSpreadStructurePlacement> grids=new ArrayList<>();
        private final ArrayDeque<ChunkPos> candidates=new ArrayDeque<>();
        private final Map<Key,Optional<BlockPos>> cache;
        private int ring;
        private BlockPos result;
        private SiteSurvey survey;

        public Search(ServerLevel level,BlockPos origin,Target target) {
            this.level=level;
            this.origin=origin.immutable();
            this.target=target;
            cache=CACHE.computeIfAbsent(level.getServer().getResourceManager(),k->new LinkedHashMap<>(512,.75f,true));
            //? if <1.21.11 {
            var key=ResourceKey.create(Registries.STRUCTURE,ResourceLocation.parse("riftgun:"+target.structure));
            structure=level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(key).orElse(null);
            //?} else {
            /*var key=ResourceKey.create(Registries.STRUCTURE,Identifier.parse("riftgun:"+target.structure));
            structure=level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(key).orElse(null);
            *///?}
            if (structure!=null && structuresEnabled(level)) for (var grid:level.getChunkSource().getGeneratorState().getPlacementsForStructure(structure))
                if (grid instanceof RandomSpreadStructurePlacement spread) grids.add(spread);
        }

        private void expand() {
            var state=level.getChunkSource().getGeneratorState();
            var points=new ArrayList<ChunkPos>();
            for (var grid:grids) {
                for (int x=-ring;x<=ring;x++) for (int z=-ring;z<=ring;z++) {
                    if (Math.max(Math.abs(x),Math.abs(z))!=ring) continue;
                    var p=grid.getPotentialStructureChunk(level.getSeed(),(origin.getX()>>4)+x*grid.spacing(),
                        (origin.getZ()>>4)+z*grid.spacing());
                    if (!level.getWorldBorder().isWithinBounds(p)) continue;
                    if (target==Target.DEAD && ChamberPlan.stateFor(Network.layout(level.getSeed(),
                        new Network.Point(p.getMiddleBlockX(),p.getMiddleBlockZ())))!=ChamberPlan.State.DEAD) continue;
                    if (grid.isStructureChunk(state,p.getMiddleBlockX()>>4,p.getMiddleBlockZ()>>4)) points.add(p);
                }
            }
            points.sort(Comparator.comparingDouble(p->p.getMiddleBlockPosition(origin.getY()).distSqr(origin)));
            candidates.addAll(points);
            ring++;
        }

        private Structure.GenerationContext context(ChunkPos chunk) {
            var source=level.getChunkSource();
            var generator=source.getGenerator();
            return new Structure.GenerationContext(level.registryAccess(),generator,generator.getBiomeSource(),
                source.randomState(),level.getStructureManager(),level.getSeed(),chunk,level,structure.value().biomes()::contains);
        }

        private boolean probe(Key key,long deadline) {
            BlockPos marker=null;
            if (target==Target.RESERVOIR) {
                marker=structure.value().findValidGenerationPoint(context(key.chunk()))
                    .map(Structure.GenerationStub::position).orElse(null);
            } else {
                if (survey==null) {
                    var context=context(key.chunk());
                    survey=target==Target.LIGHTHOUSE?SiteSurvey.tower(context):SiteSurvey.city(context);
                }
                if (survey!=null) {
                    if (!survey.advance(deadline)) return false;
                    marker=survey.marker();
                }
            }
            cache.put(key,Optional.ofNullable(marker));
            if (cache.size()>512) cache.remove(cache.keySet().iterator().next());
            return true;
        }

        public boolean advance(long deadline) {
            if (grids.isEmpty() || result!=null) return true;
            do {
                if (candidates.isEmpty()) {
                    if (ring>target.radius) return true;
                    expand();
                    continue;
                }
                var key=new Key(target,candidates.getFirst());
                if (!cache.containsKey(key) && !probe(key,deadline)) return false;
                survey=null;
                candidates.removeFirst();
                var found=cache.get(key);
                if (found.isPresent() && level.getWorldBorder().isWithinBounds(found.get())) {
                    result=found.get();
                    return true;
                }
            } while (System.nanoTime()<deadline);
            return false;
        }

        public boolean unavailable() { return grids.isEmpty(); }
        BlockPos result() { return result; }
        public ItemStack create() { return create(true); }
        public ItemStack create(boolean draw) {
            return ScorchedMap.create(level,target,result,draw);
        }
    }
    static ItemStack create(ServerLevel level,Target target,BlockPos result,boolean draw) {
        if (result==null) return ItemStack.EMPTY;
        Holder<MapDecorationType> marker=MapDecorationTypes.DESERT_VILLAGE;
        if (target==Target.DEAD) marker=MapDecorationTypes.RED_X;
        //? if <1.21.11 {
        if (target==Target.LIGHTHOUSE || target==Target.RESERVOIR)
            marker=level.registryAccess().registryOrThrow(Registries.MAP_DECORATION_TYPE).getHolderOrThrow(
                ResourceKey.create(Registries.MAP_DECORATION_TYPE,ResourceLocation.parse("riftgun:"+target.name().toLowerCase(Locale.ROOT))));
        //?} else {
        /*if (target==Target.LIGHTHOUSE || target==Target.RESERVOIR)
            marker=level.registryAccess().lookupOrThrow(Registries.MAP_DECORATION_TYPE).getOrThrow(
                ResourceKey.create(Registries.MAP_DECORATION_TYPE,Identifier.parse("riftgun:"+target.name().toLowerCase(Locale.ROOT))));
        */        //?}
        var map=MapItem.create(level,result.getX(),result.getZ(),(byte)2,true,true);
        map.set(DataComponents.RARITY,target.rarity());
        MapItemSavedData.addTargetDecoration(map,result,"+",marker);
        if (target==Target.DEAD || target==Target.LIGHTHOUSE)
            map.set(DataComponents.ITEM_NAME,Component.translatable(target==Target.DEAD?
                "item.riftgun.dead_city_map":"item.riftgun.lighthouse_map"));
        ChartRequests.preview(level,map,draw);
        return map;
    }
}
