package dev.riftgun.scorched.worldgen.settlement;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RuinDamageTest {
    @Test void footprintsAndHeights() {
        var seeds=new Random(814);
        int[] grades=new int[3], heights=new int[4];
        int buildings=0,shops=0;
        int samples=4000;
        for(int i=0;i<samples;i++) {
            var p=new ChamberPlan(seeds.nextLong());
            var house=new RuinDamage(p,7,20,3,6,false,false);
            var vault=new RuinDamage(p,7,20,3,6,false,true);
            var shop=new RuinDamage(p,9,10,2,4,true,false);
            grades[house.grade.ordinal()]++;
            assertNotEquals(RuinDamage.Grade.SEVERE,vault.grade);
            for(int u=-3;u<=3;u++) for(int v=0;v<=6;v++) {
                if(v==0 || u==0 || Math.abs(u)==1 && v<=5) {
                    assertTrue(house.column(u,v)<=0);
                    assertTrue(vault.column(u,v)<=0);
                }
                int height=house.column(u,v);
                if(height>0) {
                    buildings++;
                    heights[height]++;
                }
                if(Math.abs(u)<=2 && v<=4 && shop.column(u,v)>0) shops++;
            }
        }
        assertEquals(.4,grades[0]/(double)samples,.025);
        assertEquals(.45,grades[1]/(double)samples,.025);
        assertEquals(.15,grades[2]/(double)samples,.025);
        assertEquals(.12,buildings/(49.0*samples),.005);
        assertEquals(.10,shops/(25.0*samples),.005);
        assertEquals(.75,heights[1]/(double)buildings,.015);
        assertEquals(.20,heights[2]/(double)buildings,.015);
        assertEquals(.05,heights[3]/(double)buildings,.01);
    }

    @Test void onlyOuterLaneInDeadCities() {
        var seeds=new Random(931);
        int rubble=0,area=0;
        for(int i=0;i<10000;i++) {
            var p=new ChamberPlan(seeds.nextLong());
            var street=RuinDamage.street(p);
            if(p.state!=ChamberPlan.State.DEAD) {
                assertTrue(street.isEmpty());
                continue;
            }
            assertEquals(street,RuinDamage.street(p));
            var c=p.city;
            rubble+=street.size();
            area+=(8*c.ring-5)*2*c.half;
            for(var point:street) {
                int x=point.x(),z=point.z();
                assertEquals(c.ring+c.half,Math.max(Math.abs(x),Math.abs(z)));
                assertTrue(Math.min(Math.abs(x),Math.abs(z))>4);
                assertEquals(c.roadHeight(z-1),c.roadHeight(z+1));
                for(var plot:c.plots)
                    assertTrue(Math.abs(plot.x()-x)+Math.abs(plot.z()-z)>2);
                int dx=Math.abs(x)>Math.abs(z)?0:1, dz=1-dx;
                int length=1;
                for(int sign:new int[]{-1,1})
                    for(int n=sign;street.contains(new RuinDamage.Point(x+n*dx,z+n*dz));n+=sign) length++;
                assertTrue(length>=2 && length<=4);
            }
        }
        assertEquals(.08,rubble/(double)area,.004);
    }
}
