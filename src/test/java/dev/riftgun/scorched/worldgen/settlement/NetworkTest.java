package dev.riftgun.scorched.worldgen.settlement;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NetworkTest {
    @Test void mineBranchesAreNotIntercityRoutes() {
        var network=new Network(345903);
        var corner=new Network.Point(192,192);
        var mines=network.mines(corner,200);
        var links=network.routes(corner,200);
        assertFalse(mines.isEmpty());
        assertFalse(links.isEmpty());
        assertTrue(mines.stream().allMatch(r->r.condition()>=4 && r.from().equals(r.to())));
        assertTrue(links.stream().allMatch(r->r.condition()<4 && !r.from().equals(r.to())));
    }

    @Test void independentCellsAgreeOnEveryCrossing() {
        var network = new Network(345903);
        Set<Network.Route> routes=new HashSet<>();
        Map<Network.Point,Set<Long>> ends=new HashMap<>();
        int attempts=0;
        int[] condition=new int[4];
        for(int i=-16;i<16;i++) for(int j=-16;j<16;j++) {
            var p=Network.candidate(345903,i,j,Network.CITY_SPACING,Network.CITY_SEPARATION,Network.CITY_SALT);
            if(Math.floorMod(network.layout(p),10)==0) attempts++;
            for(var route:network.routes(p,1+180)) if(route.condition()<4 && routes.add(route)) {
                assertTrue(route.from().distance2(route.to())<=640000);
                for(var end:List.of(route.from(),route.to()))
                    ends.computeIfAbsent(end,k->new HashSet<>()).add(route.id());
            }
        }
        for(var entry:ends.entrySet()) {
            var plan=new ChamberPlan(network.layout(entry.getKey()));
            assertTrue(entry.getValue().size()<=(plan.size==ChamberPlan.Size.LARGE?2:1));
        }
        assertTrue(attempts>=65 && attempts<=145);
        assertTrue(ends.size()>50);
        int checked=0;
        for(var route:routes) {
            var a=route.a();
            var b=route.b();
            int steps=Math.max(Math.abs(a.x()-b.x()),Math.abs(a.z()-b.z()));
            for(int s=steps;s>=0;s-=48) {
                int x=a.x()+s*Integer.signum(b.x()-a.x()),z=a.z()+s*Integer.signum(b.z()-a.z());
                var corner=new Network.Point(Math.floorDiv(x,96)*96,Math.floorDiv(z,96)*96);
                assertTrue(new Network(345903).routes(corner,95).contains(route),route::toString);
                checked++;
            }
        }
        for(int i=0;i<10000;i++) condition[Network.condition(i)]++;
        assertArrayEquals(new int[]{5000,3500,1000,500},condition);
        System.out.println("Network attempts="+attempts+" participating="+ends.size()+" samples="+checked);
    }
}
