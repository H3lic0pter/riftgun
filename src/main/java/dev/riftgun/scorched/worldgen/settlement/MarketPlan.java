package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.scorched.worldgen.settlement.CityPlan.Layout;
import dev.riftgun.scorched.worldgen.settlement.CityPlan.Shop;
import dev.riftgun.scorched.worldgen.settlement.CityPlan.Use;
import java.util.LinkedHashMap;
import java.util.Map;

/** Plan both banks before placing a single chunk. The same resident must never spawn twice. */
public final class MarketPlan {
    static final int DEPTH = 4;
    private final Map<Shop,Integer> quarters;
    private final int firstMoved;
    public final int workers;

    static int stairWidth(CityPlan city, ChamberPlan plan) {
        if (!city.occupied || plan.size == ChamberPlan.Size.SMALL) return 0;
        if (city.layout==Layout.CANYON || city.layout==Layout.PILLARS) return 5;
        return city.deck>14 ? 9 : 5;
    }

    MarketPlan(CityPlan city, ChamberPlan plan) {
        var rooms = new LinkedHashMap<Shop,Integer>();
        int target = Math.round(city.people * 0.27f);
        if (city.declining) target = Math.min(2, target);
        // Allocate the first bed in each staffed shop before adding a second.
        var slots = new LinkedHashMap<Shop,Integer>();
        for (var shop : city.shops) {
            if (!city.occupied || city.declining && shop.use() != Use.MINE) continue;
            int jobs = shop.use() == Use.FARM || shop.use() == Use.MINE ? 1 : 0;
            for (var stall : city.stalls) if (stall.onLane(shop) && staffed(stall,city.declining)) jobs++;
            if (jobs > 0 && fits(city,plan,shop)) {
                slots.put(shop,Math.min(2,jobs));
                jobs -= slots.get(shop);
            }
            for (var stall : city.stalls) {
                if (jobs == 0) break;
                if (stall.onLane(shop) && (!city.declining || stall.use()==Use.MINE) && fits(city,plan,stall)) {
                    int capacity = Math.min(2,jobs);
                    slots.put(stall,capacity);
                    jobs -= capacity;
                }
            }
        }
        int count = 0;
        for (int pass=1; pass<=2; pass++) {
            for (var slot : slots.entrySet()) {
                if (count == target) break;
                if (slot.getValue() >= pass) {
                    rooms.put(slot.getKey(),pass);
                    count++;
                }
            }
        }
        quarters = Map.copyOf(rooms);
        workers = count;
        int index = city.people;
        while (count > 0) {
            index--;
            if (index % 7 != 5) count--;
        }
        firstMoved = index;
    }

    private static boolean staffed(Shop stall, boolean declining) {
        return stall.use() == Use.MINE || !declining && (stall.use() == Use.MASON || stall.use() == Use.FORGE);
    }

    private static boolean fits(CityPlan city, ChamberPlan plan, Shop shop) {
        if (shop.half() != 2 || shop.depth() < 3) return false;
        for (int v=shop.depth()+1; v<=shop.depth()+DEPTH; v++) for (int u=-2; u<=2; u++) {
            int x=shop.x(u,v), z=shop.z(u,v);
            if (Math.abs(z)>=city.ring-city.half-1 || Math.abs(x)>city.marketEdge(z)
                    || Math.abs(x)<Math.max(city.half+5,city.ring/2)
                    || Math.hypot(x,z)<plan.pool+5 || city.crossing(x,z)) return false;
        }
        return true;
    }

    public int beds(Shop s) { return quarters.getOrDefault(s,0); }

    boolean moved(int person) { return person>=firstMoved && person%7!=5; }

    boolean reserved(CityPlan city,int x,int z,int margin) {
        int a=Math.abs(x), edge=city.ring-city.half;
        if (city.innerStairs()) {
            if (a>=city.half+3-margin && a<city.half+3+city.stairWidth+margin
                    && z<=-2+margin && -z<edge+margin) return true;
        } else if (city.stairWidth>0 && a>=edge-city.stairWidth-margin && a<edge+margin
                && z<=-1+margin && -z<=MarketStairs.end(city)+1+margin) return true;
        for (var s:quarters.keySet()) {
            int v=(x-s.x())*s.dx()+(z-s.z())*s.dz();
            if (v>s.depth()-margin && v<=s.depth()+DEPTH+margin &&
                    Math.abs((x-s.x())*s.dz()-(z-s.z())*s.dx())<=2+margin) return true;
        }
        return false;
    }
}
