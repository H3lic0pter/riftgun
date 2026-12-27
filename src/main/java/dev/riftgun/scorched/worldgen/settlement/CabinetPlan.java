package dev.riftgun.scorched.worldgen.settlement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import static dev.riftgun.scorched.worldgen.settlement.CityPlan.Use.*;

/** One draw per settlement. Every chunk reconstructs the same cabinet and vault owners. */
record CabinetPlan(List<CityPlan.Plot> ordinary,List<CityPlan.Plot> vaults) {
    static CabinetPlan of(ChamberPlan plan) {
        var city=plan.city;
        var rng=new Random(plan.seed ^ 0x17a5b32dL);
        int size=plan.size.ordinal();
        int count=rng.nextInt(new int[]{2,4,7}[size],new int[]{4,7,11}[size]);
        var sites=new ArrayList<>(city.plots);
        Collections.shuffle(sites,rng);
        sites.sort(Comparator.comparingInt(site->{
            if (site.use()==STORE || site.use()==WATER) return 0;
            if (site.use()!=HOUSE) return 1;
            return city.declining && site.index()>=city.livedIn ? 3 : 2;
        }));
        var vaults=new ArrayList<CityPlan.Plot>();
        if (plan.state==ChamberPlan.State.DEAD) {
            // Only the first water office can contain the map, book and sealed water.
            vaults.add(city.plots.get(city.homes+2));
            int total=size==2 ? rng.nextInt(2,5) : 1+rng.nextInt(size+1);
            for (var plot:sites) {
                if (vaults.size()>=total) break;
                if (plot.use()==STORE || plot.use()==FORGE || plot.use()==MINE || plot.use()==MASON)
                    vaults.add(plot);
            }
            sites.removeAll(vaults);
        }
        return new CabinetPlan(List.copyOf(sites.subList(0,count)),List.copyOf(vaults));
    }
}
