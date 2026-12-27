package dev.riftgun.scorched.worldgen.settlement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Plan the whole footprint before clipping it to a chunk. */
final class RuinDamage {
    enum Grade { INTACT, PARTIAL, SEVERE }
    final Grade grade;
    private final int width;
    // -1 preserves the shell, zero leaves a gap, positive values are debris heights.
    private final byte[] columns;

    private record Cell(int index, double distance, boolean clear) {}

    RuinDamage(ChamberPlan p,int x,int z,int half,int depth,boolean shop,boolean vault) {
        width=2*half+1;
        columns=new byte[width*(depth+1)];
        java.util.Arrays.fill(columns,(byte)-1);
        var random=new Random(Double.doubleToLongBits(p.sample(x,z,861)));
        double roll=random.nextDouble();
        grade=roll<.40 ? Grade.INTACT : roll<.85 || vault ? Grade.PARTIAL : Grade.SEVERE;
        int wall=random.nextBoolean() ? half : -half;
        int breach=1+random.nextInt(depth);
        var cells=new ArrayList<Cell>();
        for(int v=1;v<=depth;v++) for(int u=-half;u<=half;u++) {
            // Reserve the aisle, cabinet, beds, spawner, workstations and farm rows.
            int a=Math.abs(u);
            boolean clear=u==0 || !shop && (a==1 && v<=5 || a==2 && half>2 && v<=5);
            double distance=Math.hypot(u-wall,v-breach)+random.nextDouble()*.75;
            cells.add(new Cell(index(u,v),distance,clear));
        }
        cells.sort(Comparator.comparingDouble(Cell::distance));
        // Weighted mean multiplier = 1. Vaults get only light rubble.
        double factor=switch(grade) {
            case INTACT -> .25;
            case PARTIAL -> vault ? .5 : 1.25;
            case SEVERE -> 2.25;
        };
        int piles=(int)(columns.length*(shop ? .10 : .12)*factor+random.nextDouble());
        int gaps=switch(grade) {
            case INTACT -> 0;
            case PARTIAL -> columns.length/4;
            case SEVERE -> columns.length*3/5;
        };
        for(var cell:cells) {
            if(gaps>0) {
                columns[cell.index]=0;
                gaps--;
            }
            if(piles>0 && !cell.clear) {
                double height=random.nextDouble();
                columns[cell.index]=(byte)(height<.75 ? 1 : height<.95 ? 2 : 3);
                piles--;
            }
        }
    }

    private int index(int u,int v) { return v*width+u+width/2; }
    int column(int u,int v) { return columns[index(u,v)]; }

    record Point(int x,int z) {}
    static Set<Point> street(ChamberPlan p) {
        if(p.state!=ChamberPlan.State.DEAD) return Set.of();
        CityPlan city=p.city;
        int edge=city.ring+city.half;
        var random=new Random(p.seed^0x65bc13L);
        var runs=new ArrayList<ArrayList<Point>>();
        var doors=new HashSet<Integer>();
        for(var plot:city.plots) {
            int along=Math.min(Math.abs(plot.x()),Math.abs(plot.z()));
            for(int i=-1;i<=1;i++) doors.add(along+i);
        }
        for(int side:new int[]{-edge,edge}) for(int sign:new int[]{-1,1}) for(int axis=0;axis<2;axis++) {
            var run=new ArrayList<Point>();
            for(int t=5;t<edge-1;t++) {
                int x=axis==0 ? side : sign*t;
                int z=axis==0 ? sign*t : side;
                if(doors.contains(t) || city.roadHeight(z-1)!=city.roadHeight(z+1)) {
                    if(run.size()>=2) runs.add(run);
                    run=new ArrayList<Point>();
                } else run.add(new Point(x,z));
            }
            if(run.size()>=2) runs.add(run);
        }
        Collections.shuffle(runs,random);
        // Exclude the inner railing and the nine-block south channel from the area.
        int remaining=Math.round(.08f*(8*city.ring+4-9)*2*city.half);
        var result=new HashSet<Point>();
        for(var run:runs) {
            if(remaining<2) break;
            int count=Math.min(remaining,random.nextInt(2,Math.min(4,run.size())+1));
            if(remaining-count==1 && count>2) count--;
            int start=random.nextInt(run.size()-count+1);
            result.addAll(run.subList(start,start+count));
            remaining-=count;
        }
        return result;
    }
}
