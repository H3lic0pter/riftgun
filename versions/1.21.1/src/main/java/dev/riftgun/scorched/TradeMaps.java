package dev.riftgun.scorched;

import dev.riftgun.adventure.structure.ScorchedMap.Search;
import dev.riftgun.adventure.structure.ScorchedMap.Target;
import java.util.ArrayDeque;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

public final class TradeMaps {
    private TradeMaps() {}

    private static final String PENDING="riftgun:pending_trade_map";
    private static final ArrayDeque<TradeMapJob> QUEUE=new ArrayDeque<>();

    private static final class TradeMapJob {
        final ScorchedVillager vendor;
        final boolean city;
        Search search;

        TradeMapJob(ScorchedVillager vendor,boolean city) {
            this.vendor=vendor;
            this.city=city;
        }
        boolean step(ServerLevel level,long until) {
            if (vendor.isRemoved() || vendor.getServer()!=level.getServer()) return true;
            var tag=vendor.getPersistentData();
            var data=vendor.getVillagerData();
            if (data.getLevel()!=5 || data.getProfession()!=(city?CityContent.KEEPER:CityContent.MINER).get()) {
                tag.remove(PENDING);
                return true;
            }
            if (search==null) {
                search=new Search(level,vendor.level()==level?vendor.blockPosition():BlockPos.ZERO,city?Target.DEAD:Target.LIGHTHOUSE);
                if (search.unavailable()) {
                    tag.remove(PENDING);
                    return true;
                }
            }
            if (!search.advance(until)) return false;
            // Never mutate an open merchant menu. The persisted request resumes after close.
            if (vendor.isTrading()) return true;
            var map=search.create(false);
            if (map.isEmpty()) {
                vendor.retryChartAt=level.getGameTime()+1200;
                return true;
            }
            LocalTrades.addMap(vendor.getOffers(),map,city);
            tag.remove(PENDING);
            return true;
        }
    }
    static void request(ScorchedVillager v,boolean city) {
        v.getPersistentData().putString(PENDING,city?"city":"tower");
        v.retryChartAt=0;
        enqueue(v);
    }
    static void enqueue(ScorchedVillager v) {
        if (v.chartQueued || v.isTrading() || v.level().getGameTime()<v.retryChartAt || QUEUE.size()>=256) return;
        var tag=v.getPersistentData();
        if (tag.contains(PENDING)) {
            QUEUE.addLast(new TradeMapJob(v,tag.getString(PENDING).equals("city")));
            v.chartQueued=true;
        }
    }
    public static void stop() { QUEUE.clear(); }

    public static void tick(ServerLevel level,long until) {
        int count=QUEUE.size();
        while (count-->0 && System.nanoTime()<until) {
            var job=QUEUE.removeFirst();
            if (job.step(level,until)) job.vendor.chartQueued=false;
            else QUEUE.addLast(job);
        }
    }

    public static ItemStack deadCity(net.minecraft.server.level.ServerPlayer player) {
        var level=player.serverLevel().getServer().getLevel(ScorchedWorld.KEY);
        if (level==null) return ItemStack.EMPTY;
        var search=new Search(level,player.serverLevel()==level?player.blockPosition():BlockPos.ZERO,Target.DEAD);
        search.advance(Long.MAX_VALUE);
        return search.create();
    }
}
