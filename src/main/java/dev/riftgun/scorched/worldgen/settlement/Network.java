package dev.riftgun.scorched.worldgen.settlement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** One short-lived planner per structure candidate. Coordinates in blocks unless named region. */
public final class Network {
    public static final int CELL=96;
    public static final int CITY_SPACING=40, CITY_SEPARATION=17, CITY_SALT=79135268;
    public static final int CAMP_SPACING=28, CAMP_SEPARATION=10, CAMP_SALT=79135270;
    public static final int RUIN_SPACING=56, RUIN_SEPARATION=18, RUIN_SALT=79135271;
    public record Point(int x,int z) {
        public long distance2(Point b) {
            long dx=x-b.x,dz=z-b.z;
            return dx*dx+dz*dz;
        }
        public boolean near(Point b,int range) {
            return Math.abs(x-b.x)<=range && Math.abs(z-b.z)<=range;
        }
    }

    public static Point candidate(long seed,int rx,int rz,int spacing,int separation,int salt) {
        Random random=new Random(seed+rx*341873128712L+rz*132897987541L+salt);
        return new Point((rx*spacing+random.nextInt(spacing-separation))*16+8,
            (rz*spacing+random.nextInt(spacing-separation))*16+8);
    }

    public record Route(Point a,Point b,int condition,long id,Point from,Point to) {
        boolean hits(Point min,int width,int margin) {
            return Math.min(a.x,b.x)<=min.x+width+margin && Math.max(a.x,b.x)>=min.x-margin
                && Math.min(a.z,b.z)<=min.z+width+margin && Math.max(a.z,b.z)>=min.z-margin;
        }
    }
    private final long seed;
    private final Map<Point,Node> nodes=new HashMap<>();

    public Network(long seed) { this.seed=seed; }

    public long layout(Point pos) {
        Random r=new Random(seed);
        return new Random((pos.x>>4)*r.nextLong() ^ (pos.z>>4)*r.nextLong() ^ seed).nextLong();
    }

    public boolean waterNear(Point p,int radius) {
        int x=Math.floorDiv(p.x,3072), z=Math.floorDiv(p.z,3072);
        for(int i=x-1;i<=x+1;i++) for(int j=z-1;j<=z+1;j++)
            if(p.near(candidate(seed,i,j,192,64,79135269),radius+28)) return true;
        return false;
    }

    public boolean clear(Point p,int half,boolean camp) {
        if(waterNear(p,half)) return false;
        if(camp) {
            int x=Math.floorDiv(p.x,RUIN_SPACING*16), z=Math.floorDiv(p.z,RUIN_SPACING*16);
            for(int i=x-1;i<=x+1;i++) for(int j=z-1;j<=z+1;j++)
                if(p.near(candidate(seed,i,j,RUIN_SPACING,RUIN_SEPARATION,RUIN_SALT),half+34)) return false;
        }
        for(Node n:around(p)) if(p.near(n.pos,half+179)) return false;
        var corner=new Point(p.x-half,p.z-half);
        return routes(corner,half*2).isEmpty() && mines(corner,half*2).isEmpty();
    }

    private final class Node {
        final Point pos;
        final long id;
        private ChamberPlan plan;
        private List<Node> choices;
        Node(Point region) {
            pos=candidate(seed,region.x,region.z,CITY_SPACING,CITY_SEPARATION,CITY_SALT);
            id=layout(pos);
        }
        ChamberPlan plan() { if(plan==null) plan=new ChamberPlan(id); return plan; }
        boolean attempts() { return Math.floorMod(id,10)==0; }
        Node preferred() {
            if(!attempts()) return null;
            Node best=null;
            long dist=800L*800+1;
            for(Node n:around(pos)) {
                long d=pos.distance2(n.pos);
                if(n!=this && d<dist) { best=n; dist=d; }
            }
            return best;
        }
        boolean accepts(Node other) {
            if(choices==null) {
                choices=new ArrayList<>();
                Node own=preferred();
                for(Node n:around(pos)) if(n==own || n.preferred()==this) choices.add(n);
                choices.sort(Comparator.comparingLong(n->pos.distance2(n.pos)));
            }
            int i=choices.indexOf(other);
            return i>=0 && (i==0 || i==1 && plan().size==ChamberPlan.Size.LARGE);
        }
    }

    private List<Node> around(Point p) {
        var list=new ArrayList<Node>(9);
        int x=Math.floorDiv(p.x,CITY_SPACING*16), z=Math.floorDiv(p.z,CITY_SPACING*16);
        for(int i=x-1;i<=x+1;i++) for(int j=z-1;j<=z+1;j++)
            list.add(nodes.computeIfAbsent(new Point(i,j),Node::new));
        return list;
    }

    public static int condition(long id) {
        int roll=Math.floorMod(id,100);
        return roll<50 ? 0 : roll<85 ? 1 : roll<95 ? 2 : 3;
    }

    private boolean sealed(Route r) {
        return waterNear(new Point((r.a.x+r.b.x)/2,(r.a.z+r.b.z)/2),
            (Math.abs(r.a.x-r.b.x)+Math.abs(r.a.z-r.b.z))/2+5);
    }

    public List<Route> mines(Point min,int width) {
        var result=new ArrayList<Route>();
        for(Node n:around(new Point(min.x+width/2,min.z+width/2))) {
            if(n.pos.near(min,width+200) && !waterNear(n.pos,181) && n.plan().size!=ChamberPlan.Size.SMALL) {
                int x=n.pos.x, z=n.pos.z, end=x+n.plan.radius+50;
                int start=x+n.plan.city.ring+n.plan.city.half+1;
                var junction=new Point(end-18,z);
                for(var r:List.of(
                    new Route(new Point(start,z),new Point(end,z),4,n.id,n.pos,n.pos),
                    new Route(junction,new Point(end-18,z+23),5,n.id,n.pos,n.pos),
                    new Route(new Point(end-9,z),new Point(end-9,z-16),6,n.id,n.pos,n.pos)))
                    if(r.hits(min,width,3)) result.add(r);
            }
        }
        return result;
    }

    /** Only inter-settlement links belong to the locatable stone_passage structure. */
    public List<Route> routes(Point min,int width) {
        var result=new ArrayList<Route>();
        for(Node n:around(new Point(min.x+width/2,min.z+width/2))) {
            Node b=n.preferred();
            if(b==null || !n.accepts(b) || !b.accepts(n) || b.preferred()==n && n.id>b.id) continue;
            Node left=n.pos.x<b.pos.x ? n:b, right=left==n ? b:n;
            if(waterNear(left.pos,181) || waterNear(right.pos,181)) continue;
            int x1=left.pos.x+left.plan().city.ring+left.plan.city.half+1;
            boolean loop=right.pos.x-left.pos.x<270;
            int x2=right.pos.x+(loop ? 1:-1)*(right.plan().city.ring+right.plan.city.half+1);
            int bend=loop ? right.pos.x+125 : (left.pos.x+right.pos.x)/2;
            var a=new Point(x1,left.pos.z);
            var c=new Point(bend,left.pos.z);
            var d=new Point(bend,right.pos.z);
            var e=new Point(x2,right.pos.z);
            long id=left.id ^ Long.rotateLeft(right.id,17);
            int state=condition(id);
            var path=List.of(new Route(a,c,state,id,left.pos,right.pos),
                new Route(c,d,state,id,left.pos,right.pos),new Route(d,e,state,id,left.pos,right.pos));
            if(path.stream().anyMatch(this::sealed)) continue;
            boolean conflict=false;
            for(Node neighbor:around(c)) {
                if(neighbor!=left && neighbor!=right && path.stream().anyMatch(r->r.hits(neighbor.pos,0,180))) {
                    conflict=true;
                    break;
                }
            }
            if(conflict) continue;
            for(var r:path) if(r.hits(min,width,3)) result.add(r);
        }
        return result;
    }
}
