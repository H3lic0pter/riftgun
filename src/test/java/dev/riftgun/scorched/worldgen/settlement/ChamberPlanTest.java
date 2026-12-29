package dev.riftgun.scorched.worldgen.settlement;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChamberPlanTest {
    @Test void cabinetQuotasAndVaults() {
        var seeds=new Random(4611);
        for(int i=0;i<10000;i++) {
            var p=new ChamberPlan(seeds.nextLong());
            assertEquals(p.state,ChamberPlan.stateFor(p.seed));
            var stock=CabinetPlan.of(p);
            assertEquals(stock,CabinetPlan.of(p));
            int size=p.size.ordinal(),n=stock.ordinary().size(),v=stock.vaults().size();
            assertTrue(n>=new int[]{2,4,7}[size] && n<=new int[]{3,6,10}[size]);
            assertTrue(java.util.Collections.disjoint(stock.ordinary(),stock.vaults()));
            if (p.state!=ChamberPlan.State.DEAD) assertEquals(0,v);
            else {
                assertTrue(v>=(size==2 ? 2 : 1) && v<=1<<size);
                assertEquals(CityPlan.Use.WATER,stock.vaults().getFirst().use());
            }
        }
    }

    @Test void districtsAndVacancy() {
        var seeds=new Random(710);
        int[] states=new int[4], homes=new int[4];
        int guards=0, total=0;
        var combinations=new java.util.HashSet<String>();
        for(int i=0;i<20000;i++) {
            var p=new ChamberPlan(seeds.nextLong());
            var c=p.city;
            combinations.add(p.size+"/"+p.state+"/"+c.layout);
            states[p.state.ordinal()]++;
            if (p.state==ChamberPlan.State.THRIVING) {
                var offices=c.plots.stream().filter(plot->plot.use()==CityPlan.Use.WATER).toList();
                assertEquals(p.size==ChamberPlan.Size.LARGE ? 2 : 1,offices.size());
                assertTrue(offices.stream().allMatch(a->a.dx()!=0));
                assertEquals(offices.size(),offices.stream().map(CityPlan.Plot::dx).distinct().count());
            }
            assertTrue(c.people<=2*c.livedIn);
            assertEquals(p.state.ordinal()<2,c.people>0);
            if(!c.declining) continue;
            if(c.damagedGuard) guards++;
            for(int j=0;j<c.homes;j++) homes[c.home(j).ordinal()]++;
            total+=c.homes;
        }
        assertEquals(60,combinations.size());
        assertEquals(.60,(double)guards/states[1],.03);
        for(int i=0;i<4;i++) {
            assertEquals(new double[]{.70,.20,.07,.03}[i],states[i]/20000.,.012);
            assertEquals(new double[]{.40,.35,.20,.05}[i],(double)homes[i]/total,.012);
        }
    }

    @Test void remainingWaterAndCamps() {
        int active=0;
        var budgets=new java.util.HashSet<Integer>();
        for(int seed=-60;seed<60;seed++) {
            if(Ruins.activeCamp(seed)) active++;
            int count=0;
            for(int x=-6;x<=6;x++) for(int z=-6;z<=6;z++)
                if(Ruins.remnant(x,z,seed)) count++;
            assertTrue(count>=4 && count<=9);
            budgets.add(count);
        }
        assertEquals(6,budgets.size());
        assertEquals(84,active);
    }

    @Test void marketNeverBuildsAboveTheExistingGround() {
        var seeds=new Random(178);
        int flat=0, rising=0;
        for(int i=0;i<1000;i++) {
            var plan=new ChamberPlan(seeds.nextLong());
            for(var shop:plan.city.shops) {
                var path=shop.groundProfile(plan);
                int base=path[path.length-1];
                assertEquals(0,path[2]);
                assertEquals(base,path[path.length-2]);
                for(int b=2;b<path.length;b++) {
                    assertTrue(path[b]>=path[b-1] && path[b]<=path[b-1]+1);
                    for(int u=-1;u<=1;u++) {
                        var col=plan.column(shop.x()+u,shop.dz()*b);
                        if(col!=null) assertTrue(path[b]<=col.floor());
                    }
                }
                for(int u=-shop.half();u<=shop.half();u++) for(int v=0;v<=shop.depth();v++) {
                    var col=plan.column(shop.x(u,v),shop.z(u,v));
                    if(col!=null) assertTrue(base<=col.floor());
                }
                for(var stall:plan.city.stalls) if(stall.onLane(shop)) {
                    int b=Math.abs(stall.z());
                    assertEquals(path[b-1],path[b],"Steps in front of stall");
                    for(int u=-stall.half();u<=stall.half();u++) for(int v=0;v<=stall.depth();v++) {
                        var col=plan.column(stall.x(u,v),stall.z(u,v));
                        if(col!=null) assertTrue(path[b]<=col.floor());
                    }
                }
                if(base==0) flat++;
                else rising++;
            }
        }
        assertTrue(flat>0 && rising>0);
    }

    @Test void poolMarketKeepsChannelsAndAccessClear() {
        var seeds=new Random(947);
        for(int i=0;i<3000;i++) {
            var p=new ChamberPlan(seeds.nextLong());
            var c=p.city;
            if(c.shops.isEmpty()) {
                assertTrue(c.layout==CityPlan.Layout.CANYON || c.layout==CityPlan.Layout.PILLARS);
                assertTrue(c.ring<=22);
                continue;
            }
            assertTrue(c.shops.stream().anyMatch(s->s.use()==CityPlan.Use.MINE));
            assertTrue(c.shops.stream().anyMatch(s->s.use()==CityPlan.Use.FARM));
            var cells=new java.util.HashSet<Integer>();
            if(p.size==ChamberPlan.Size.LARGE) assertTrue(c.stalls.size()>=6);
            for(var stall:c.stalls)
                assertEquals(1,c.shops.stream().filter(stall::onLane).count());
            var buildings=new java.util.ArrayList<>(c.shops);
            buildings.addAll(c.stalls);
            for(var s:buildings) {
                assertTrue(c.poolDistrict(s.x()-s.dx(),s.z()-s.dz(),p.pool));
                for(int u=-s.half();u<=s.half();u++) for(int v=0;v<=s.depth();v++) {
                    int x=s.x(u,v), z=s.z(u,v);
                    assertTrue(cells.add(x*512+z));
                    for(var lane:c.shops)
                        assertFalse(Math.abs(lane.x()-x)<=1 && z*lane.dz()>=2 && z*lane.dz()<Math.abs(lane.z()));
                    assertTrue(Math.abs(x)>=Math.max(c.half+5,c.ring/2));
                    assertTrue(Math.hypot(x,z)>=p.pool+5);
                    assertTrue(Math.max(Math.abs(x),Math.abs(z))<=c.ring-c.half-3);
                    assertTrue(c.poolDistrict(x,z,p.pool));
                    assertTrue(Math.hypot(x,z)>p.pool && z!=0 && Math.abs(x)>c.half);
                    assertFalse(c.street(x,z) || c.crossing(x,z));
                }
            }
        }
    }

    @Test void marketQuartersKeepFamiliesAndRoutesIntact() {
        var seeds=new Random(2706);
        var populated=new java.util.HashSet<ChamberPlan.Size>();
        for(int i=0;i<3000;i++) {
            var p=new ChamberPlan(seeds.nextLong());
            var c=p.city;
            int moved=0, beds=0;
            for(int person=0;person<c.people;person++) if(c.market.moved(person)) {
                assertNotEquals(5,person%7);
                moved++;
            }
            var cells=new java.util.HashSet<Integer>();
            var buildings=new java.util.ArrayList<>(c.shops);
            buildings.addAll(c.stalls);
            for(var shop:buildings) {
                int count=c.market.beds(shop);
                beds+=count;
                if(count>0) {
                    assertTrue(c.occupied && count<=2);
                    if(c.declining) assertEquals(CityPlan.Use.MINE,shop.use());
                }
                int reach=shop.depth()+(count>0 ? MarketPlan.DEPTH : 0);
                for(int u=-shop.half();u<=shop.half();u++) for(int v=0;v<=reach;v++) {
                    int x=shop.x(u,v),z=shop.z(u,v);
                    assertTrue(cells.add(x*512+z));
                    assertFalse(c.street(x,z) || c.crossing(x,z));
                    assertTrue(c.poolDistrict(x,z,p.pool));
                }
            }
            assertEquals(moved,beds);
            assertEquals(beds,c.market.workers);
            if(beds>0 && !c.declining) populated.add(p.size);
            if(c.declining) assertTrue(beds<=2);
            assertEquals(c.occupied && p.size!=ChamberPlan.Size.SMALL,c.stairWidth>0);
            if(c.stairWidth==0) continue;
            int edge=c.ring-c.half, x0=c.innerStairs()?c.half+3:edge-c.stairWidth;
            for(int x=x0;x<x0+c.stairWidth;x++)
                for(int b=c.innerStairs()?p.pool+3:2;b<=(c.innerStairs()?edge-1:MarketStairs.end(c)+1);b++) {
                    assertFalse(c.crossing(x,-b) || c.street(x,-b));
                    assertFalse(cells.contains(x*512-b) || cells.contains(-x*512-b));
                }
        }
        assertEquals(3,populated.size());
    }

    @Test void plotsAndStreetCapacity() {
        Random seeds = new Random(902);
        for (int i=0;i<2000;i++) {
            var p = new ChamberPlan(seeds.nextLong());
            var c = p.city;
            assertTrue(c.homes >= (4 << p.size.ordinal()) && c.people < 2*c.homes);
            var cells = new java.util.HashSet<Integer>();
            for (var plot:c.plots) {
                assertTrue(c.street(plot.x(0,-1),plot.z(0,-1)));
                for(int u=-3;u<=3;u++) for(int v=0;v<=6;v++) {
                    int x=plot.x(u,v), z=plot.z(u,v);
                    assertTrue(cells.add(x*512+z));
                    assertFalse(c.street(x,z));
                    assertTrue(Math.max(Math.abs(x),Math.abs(z))<=p.radius);
                }
            }
        }
    }

    @Test void canopyCoverageAndClearance() {
        var seeds = new Random(473);
        int[] total = new int[4], covered = new int[4];
        for (int i = 0; i < 180; i++) {
            var plan = new ChamberPlan(seeds.nextLong());
            int state = plan.state.ordinal();
            for (int x = -plan.radius; x <= plan.radius; x++) for (int z = -plan.radius; z <= plan.radius; z++) {
                var c = plan.column(x, z);
                if (c == null) continue;
                int space = c.roof() - c.floor() - 4;
                int n = Canopy.length(plan, x, z, space);
                assertTrue(n >= 0 && n <= space);
                total[state]++;
                if (n > 0) covered[state]++;
            }
        }
        for (int i = 0; i < total.length; i++) {
            double fraction = (double) covered[i] / total[i];
            assertTrue(fraction >= new double[]{.45, .27, .65, .17}[i]);
            assertTrue(fraction <= new double[]{.65, .44, .9, .29}[i]);
        }
    }

    @Test void reproducibleTerracesAndClearCentralAxes() {
        Random seeds = new Random(473);
        int[] sizes = new int[3];
        for (int i = 0; i < 180; i++) {
            var plan = new ChamberPlan(seeds.nextLong());
            var restored = new ChamberPlan(plan.seed);
            int size = plan.size.ordinal();
            sizes[size]++;
            assertTrue(plan.pillarCount() >= new int[]{0, 2, 4}[size]);
            assertNull(plan.column(plan.radius + 1, 0));
            for (int x = -plan.radius; x <= plan.radius; x++) {
                for (int z = -plan.radius; z <= plan.radius; z += 3) {
                    var c = plan.column(x, z);
                    assertEquals(c, restored.column(x, z));
                    if (c != null) assertTrue(c.floor() >= 0 && c.roof() <= plan.height && c.roof() - c.floor() >= 5);
                }
                if (Math.abs(x) <= plan.radius * 0.65) {
                    assertNotNull(plan.column(x, 0));
                    assertNotNull(plan.column(0, x));
                }
            }
            assertEquals(0, plan.column(0, 0).floor());
        }
        for (int count : sizes) assertTrue(count > 0);
    }
}
