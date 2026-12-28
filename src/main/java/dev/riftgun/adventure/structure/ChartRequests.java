package dev.riftgun.adventure.structure;

import dev.riftgun.adventure.structure.ScorchedMap.*;
import dev.riftgun.core.nbt.Nbt;
import dev.riftgun.scorched.ScorchedWorld;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;

/** Only the server thread touches searches. Items carry their request across inventories and restarts. */
public final class ChartRequests {
    private static final String REQUEST="riftgun:chart_target", ORIGIN="riftgun:chart_origin", DRAW="riftgun:chart_preview";
    private static final String MISSING="riftgun:chart_missing";
    private static final int MAX_JOBS=128;
    private record Region(Target target,int x,int z) {
        static Region at(Target target,BlockPos p) {
            return new Region(target,Math.floorDiv(p.getX()+32,64),Math.floorDiv(p.getZ()+32,64));
        }
    }
    private record Answer(BlockPos marker,long expires) {}
    private final LinkedHashMap<Region,Answer> answers=new LinkedHashMap<>(256,.75f,true);
    private final LinkedHashMap<Region,Search> jobs=new LinkedHashMap<>();
    private final LinkedHashSet<Region> priority=new LinkedHashSet<>();
    private Object resources;

    private static ChartRequests of(ServerLevel level) {
        var self=AdventureCharts.get(level).requests;
        var manager=level.getServer().getResourceManager();
        if (self.resources!=manager) {
            self.answers.clear();
            self.jobs.clear();
            self.priority.clear();
            self.resources=manager;
        }
        return self;
    }

    private Answer request(ServerLevel level,BlockPos pos,Target target,boolean urgent) {
        var region=Region.at(target,pos);
        var answer=answers.get(region);
        if (answer!=null && answer.expires>level.getGameTime()
                && (answer.marker==null || level.getWorldBorder().isWithinBounds(answer.marker))) return answer;
        answers.remove(region);
        var job=jobs.get(region);
        if (job==null) {
            if (jobs.size()>=MAX_JOBS) {
                if (!urgent || priority.size()==jobs.size()) return null;
                // Reclaim speculative work before rejecting a player-held map.
                for (var it=jobs.sequencedKeySet().reversed().iterator();it.hasNext();) {
                    if (!priority.contains(it.next())) { it.remove(); break; }
                }
            }
            job=new Search(level,pos,target);
            jobs.put(region,job);
        }
        if (urgent) priority.add(region);
        return null;
    }

    public static void loaded(ServerLevel level,net.minecraft.world.level.chunk.ChunkAccess chunk) {
        if (!level.getServer().isSameThread()) return;
        var pos=chunk.getPos().getMiddleBlockPosition(0);
        if (pos.getX()==8 && pos.getZ()==8) warm(level,BlockPos.ZERO,Target.CITY);
        for (var start:chunk.getAllStarts().values()) {
            if (!start.isValid()) continue;
            if (start.getStructure() instanceof dev.riftgun.scorched.worldgen.settlement.SettlementStructure)
                warm(level,pos,Target.RESERVOIR);
            if (start.getStructure() instanceof dev.riftgun.scorched.worldgen.settlement.Excavation
                    && start.getPieces().stream().anyMatch(p->p instanceof dev.riftgun.scorched.worldgen.settlement.DigPiece dig && dig.hasMapLoot())) {
                warm(level,pos,Target.LIGHTHOUSE);
                warm(level,pos,Target.RESERVOIR);
            }
        }
    }

    private static void warm(ServerLevel world,BlockPos pos,Target target) {
        if (world.dimension()==ScorchedWorld.KEY && world.getServer().isSameThread())
            of(world).request(world,pos,target,false);
    }

    static void tick(ServerLevel level,long until) {
        var self=of(level);
        while (!self.jobs.isEmpty() && System.nanoTime()<until) {
            var region=self.priority.isEmpty()?self.jobs.firstEntry().getKey():self.priority.getFirst();
            var job=self.jobs.get(region);
            if (!job.advance(until)) break;
            self.jobs.remove(region);
            self.priority.remove(region);
            self.answers.put(region,new Answer(job.result(),job.result()==null?level.getGameTime()+1200:Long.MAX_VALUE));
            if (self.answers.size()>512) self.answers.pollFirstEntry();
        }
    }

    static ItemStack loot(ServerLevel level,BlockPos pos,Target target) {
        var answer=of(level).request(level,pos,target,false);
        if (answer!=null && answer.marker!=null) return ScorchedMap.create(level,target,answer.marker,false);
        var item=new ItemStack(Items.FILLED_MAP);
        item.set(DataComponents.RARITY,target.rarity());
        CustomData.update(DataComponents.CUSTOM_DATA,item,t->{
            t.putString(REQUEST,target.name());
            t.putLong(ORIGIN,pos.asLong());
            if (answer!=null) t.putBoolean(MISSING,true);
        });
        return item;
    }

    public static boolean missingTarget(ItemStack stack) {
        if (!stack.is(Items.FILLED_MAP) || stack.has(DataComponents.MAP_ID)) return false;
        var data=stack.get(DataComponents.CUSTOM_DATA);
        return data!=null && data.contains(REQUEST) && data.contains(MISSING);
    }

    static void preview(ServerLevel level,ItemStack stack,boolean active) {
        if (active && AdventureCharts.get(level).enqueue(stack.get(DataComponents.MAP_ID))) return;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.putBoolean(DRAW,true));
    }

    public static void inventory(ServerLevel current,ItemStack stack) {
        var data=stack.get(DataComponents.CUSTOM_DATA);
        if (data==null) return;
        if (data.contains("riftgun:sea_preview") && stack.has(DataComponents.MAP_ID)) {
            var sea=current.getServer().getLevel(dev.riftgun.acid.CorrosiveSea.KEY);
            if (sea!=null && AdventureCharts.get(sea).enqueue(stack.get(DataComponents.MAP_ID)))
                CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.remove("riftgun:sea_preview"));
            return;
        }
        if (!data.contains(REQUEST) && !data.contains(DRAW)) return;
        var level=current.getServer().getLevel(ScorchedWorld.KEY);
        if (level==null) return;
        if (data.contains(REQUEST) && !stack.has(DataComponents.MAP_ID)) {
            var tag=data.copyTag();
            Target target;
            try { target=Target.valueOf(Nbt.getString(tag,REQUEST)); }
            catch (IllegalArgumentException invalid) { return; }
            var origin=BlockPos.of(Nbt.getLong(tag,ORIGIN));
            var answer=of(level).request(level,origin,target,true);
            // null means queued. Keep the last failure visible until a retry succeeds.
            if (answer==null) return;
            if (answer.marker==null) {
                if (!data.contains(MISSING)) CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.putBoolean(MISSING,true));
                return;
            }
            var map=ScorchedMap.create(level,target,answer.marker,true);
            stack.applyComponents(map.getComponentsPatch());
            tag.remove(MISSING);
            tag.remove(REQUEST);
            tag.remove(ORIGIN);
            if (map.has(DataComponents.CUSTOM_DATA)) tag.merge(map.get(DataComponents.CUSTOM_DATA).copyTag());
            if (tag.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
            else stack.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
        } else if (data.contains(DRAW) && stack.has(DataComponents.MAP_ID)
                && AdventureCharts.get(level).enqueue(stack.get(DataComponents.MAP_ID))) {
            CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.remove(DRAW));
        }
    }
}
