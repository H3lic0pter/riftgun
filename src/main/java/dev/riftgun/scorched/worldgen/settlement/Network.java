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
    private static final int LINK_LIMIT=800;
    private static final int LOOP_BEND=125;
    private static final int CLEARANCE=180;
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

    // Defaults are used only by offline planners. Worldgen reads the live datapack registry.
    private final Grid city,water,ruin,camp;

    public Network(long seed) { this(seed,null); }
    public Network(long seed,net.minecraft.core.RegistryAccess access) {
        this.seed=seed;
        city=grid(access,"scorched_settlements",CITY_SPACING,CITY_SEPARATION,CITY_SALT);
        water=grid(access,"sealed_reservoir",192,64,79135269);
        ruin=grid(access,"buried_ruin",RUIN_SPACING,RUIN_SEPARATION,RUIN_SALT);
        camp=grid(access,"survey_camp",CAMP_SPACING,CAMP_SEPARATION,CAMP_SALT);
    }

    private record Grid(int spacing,java.util.function.BiFunction<Integer,Integer,Point> at) {
        int region(int block) { return Math.floorDiv(block,spacing*16); }
        Point point(int x,int z) { return at.apply(x,z); }
        boolean near(Point p,int range) {
            for (int i=region(p.x-range);i<=region(p.x+range);i++)
                for (int j=region(p.z-range);j<=region(p.z+range);j++)
                    if (p.near(point(i,j),range)) return true;
            return false;
        }
    }
    private Grid grid(net.minecraft.core.RegistryAccess access,String id,int spacing,int separation,int salt) {
        if (access==null) return new Grid(spacing,(x,z)->candidate(seed,x,z,spacing,separation,salt));
        var spread=placement(access,id);
        return new Grid(spread.spacing(),(x,z)->{
            var p=spread.getPotentialStructureChunk(seed,x*spread.spacing(),z*spread.spacing());
            return new Point(p.getMiddleBlockX(),p.getMiddleBlockZ());
        });
    }

    private static net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement
            placement(net.minecraft.core.RegistryAccess access,String id) {
        var registry=net.minecraft.core.registries.Registries.STRUCTURE_SET;
        //? if <1.21.11 {
        var key=net.minecraft.resources.ResourceKey.create(registry,net.minecraft.resources.ResourceLocation.parse("riftgun:"+id));
        var set=access.registryOrThrow(registry).getOrThrow(key);
        //?} else {
        /*var key=net.minecraft.resources.ResourceKey.create(registry,net.minecraft.resources.Identifier.parse("riftgun:"+id));
        var set=access.lookupOrThrow(registry).getOrThrow(key).value();
        *///?}
        if (!(set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement spread))
            throw new IllegalArgumentException("riftgun:"+id+" requires a random_spread placement");
        return spread;
    }

    public static void validate(net.minecraft.core.RegistryAccess access) {
        for (var id:List.of("survey_camp","sealed_reservoir","buried_ruin")) placement(access,id);
        var city=placement(access,"scorched_settlements");
        // A large chamber reaches 104 blocks from its centre on either side.
        if ((city.separation()+1)*16<=208)
            throw new IllegalArgumentException("riftgun:scorched_settlements requires separation >= 13 to avoid overlapping chambers");
        for (var id:List.of("stone_passage","settlement_mine")) {
            var grid=placement(access,id);
            if (grid.spacing()!=grid.separation()+1)
                throw new IllegalArgumentException("riftgun:"+id+" requires separation = spacing - 1 for contiguous tunnels");
        }
    }

    static int cell(net.minecraft.core.RegistryAccess access,int kind) {
        return 16*placement(access,kind==3?"stone_passage":"settlement_mine").spacing();
    }

    public boolean campNear(Point p,int range) { return camp.near(p,range); }

    public long layout(Point pos) { return layout(seed,pos); }

    public static long layout(long seed,Point pos) {
        Random r=new Random(seed);
        return new Random((pos.x>>4)*r.nextLong() ^ (pos.z>>4)*r.nextLong() ^ seed).nextLong();
    }

    public boolean waterNear(Point p,int radius) {
        return water.near(p,radius+28);
    }

    public boolean clear(Point p,int half,boolean camp) {
        if(waterNear(p,half)) return false;
        if(camp && ruin.near(p,half+34)) return false;
        for(Node n:around(p,half+CLEARANCE-1)) if(p.near(n.pos,half+CLEARANCE-1)) return false;
        var corner=new Point(p.x-half,p.z-half);
        return routes(corner,half*2).isEmpty() && mines(corner,half*2).isEmpty();
    }

    private final class Node {
        final Point pos;
        final long id;
        private ChamberPlan plan;
        private List<Node> choices;
        Node(Point region) {
            pos=city.point(region.x,region.z);
            id=layout(pos);
        }
        ChamberPlan plan() { if(plan==null) plan=new ChamberPlan(id); return plan; }
        boolean attempts() { return Math.floorMod(id,10)==0; }
        Node preferred() {
            if(!attempts()) return null;
            Node best=null;
            long dist=(long)LINK_LIMIT*LINK_LIMIT+1;
            for(Node n:around(pos,LINK_LIMIT)) {
                long d=pos.distance2(n.pos);
                if(n!=this && d<dist) { best=n; dist=d; }
            }
            return best;
        }
        boolean accepts(Node other) {
            if(choices==null) {
                choices=new ArrayList<>();
                Node own=preferred();
                for(Node n:around(pos,LINK_LIMIT)) if(n==own || n.preferred()==this) choices.add(n);
                choices.sort(Comparator.comparingLong(n->pos.distance2(n.pos)));
            }
            int i=choices.indexOf(other);
            return i>=0 && (i==0 || i==1 && plan().size==ChamberPlan.Size.LARGE);
        }
    }

    private List<Node> around(Point p,int radius) {
        var list=new ArrayList<Node>(9);
        for(int i=city.region(p.x-radius);i<=city.region(p.x+radius);i++)
            for(int j=city.region(p.z-radius);j<=city.region(p.z+radius);j++) {
                var node=nodes.computeIfAbsent(new Point(i,j),Node::new);
                if (node.pos.near(p,radius)) list.add(node);
            }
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
        for(Node n:around(new Point(min.x+width/2,min.z+width/2),200+(width+1)/2)) {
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
        for(Node n:around(new Point(min.x+width/2,min.z+width/2),LINK_LIMIT+LOOP_BEND+3+(width+1)/2)) {
            Node b=n.preferred();
            if(b==null || !n.accepts(b) || !b.accepts(n) || b.preferred()==n && n.id>b.id) continue;
            Node left=n.pos.x<b.pos.x ? n:b, right=left==n ? b:n;
            if(waterNear(left.pos,181) || waterNear(right.pos,181)) continue;
            int x1=left.pos.x+left.plan().city.ring+left.plan.city.half+1;
            boolean loop=right.pos.x-left.pos.x<270;
            int x2=right.pos.x+(loop ? 1:-1)*(right.plan().city.ring+right.plan.city.half+1);
            int bend=loop ? right.pos.x+LOOP_BEND : (left.pos.x+right.pos.x)/2;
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
            for(Node neighbor:around(c,LINK_LIMIT+CLEARANCE)) {
                if(neighbor!=left && neighbor!=right && path.stream().anyMatch(r->r.hits(neighbor.pos,0,CLEARANCE))) {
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
