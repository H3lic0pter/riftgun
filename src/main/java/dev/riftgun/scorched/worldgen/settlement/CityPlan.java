package dev.riftgun.scorched.worldgen.settlement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Each facade faces the ring. u runs along it, v points away from the plaza. */
public final class CityPlan {
    public enum Layout { RING, CANYON, TERRACES, PILLARS, TWIN }
    public enum Home { LIVED_IN, EMPTY, WORN, COLLAPSED }
    public enum Use { HOUSE, FARM, STORE, MASON, FORGE, MARKET, PRESS, MINE, HALL, SHRINE }
    public record Plot(int x, int z, int dx, int dz, Use use, int index) {
        public int x(int u, int v) { return x + u * dz + v * dx; }
        public int z(int u, int v) { return z - u * dx + v * dz; }
    }
    public final int ring, half, deck, homes, people, livedIn, bridge, pier, pierRadius;
    public final Layout layout;
    public final boolean declining;
    public final boolean damagedGuard;
    private final int damageStart, collapseStart, stairCount;
    public final List<Plot> plots;
    public record Shop(int x,int z,int dx,int dz,int half,int depth,Use use) {
        public int x(int u,int v) { return x+u*dz+v*dx; }
        public int z(int u,int v) { return z+u*dx+v*dz; }

        // Index by distance from the channel. Cut into existing ledges only:
        // no part of the shop, landing or approach needs a raised foundation.
        public int[] groundProfile(ChamberPlan plan) {
            int stop=Math.abs(z);
            int[] ground=new int[stop];
            int cap=stop-4;
            for(int u=-half;u<=half;u++) for(int v=0;v<=depth;v++) {
                var col=plan.column(x(u,v),z(u,v));
                if(col!=null) cap=Math.min(cap,Math.min(col.floor(),col.roof()-8));
            }
            // A later low spot limits all earlier steps. Keep the last tile
            // flat so the full doorway and the landing share the same floor.
            for(int b=stop-1;b>=3;b--) {
                for(int u=-1;u<=1;u++) {
                    var col=plan.column(x+u,b*dz);
                    if(col!=null) cap=Math.min(cap,col.floor());
                }
                ground[b]=Math.max(0,cap);
            }
            for(int b=3;b<stop;b++)
                ground[b]=Math.min(ground[b],ground[b-1]+(b==stop-1 ? 0 : 1));
            return ground;
        }
    }
    public final List<Shop> shops;
    // The lower promenade ends at the two banks. Side paths follow the
    // channels, then follow the ground to the outlying shops.
    boolean poolDistrict(int x,int z,int pool) {
        int a=Math.abs(x);
        if(z>=-pool-2 && z<=-pool-1 && a<=pool+2) return true;
        if(a>pool && a<=pool+2 && Math.abs(z)<=pool) return true;
        for(var s:shops) {
            int b=z*s.dz;
            if(b==2 && a>pool+2 && a<=Math.abs(s.x) && x*s.x>0) return true;
            if(b>=2 && b<Math.abs(s.z) && Math.abs(x-s.x)<=1) return true;
            if(b>=Math.abs(s.z) && b<=Math.abs(s.z)+s.depth && Math.abs(x-s.x)<=s.half) return true;
        }
        return false;
    }

    private Shop terrace(ChamberPlan p,int side,int bank,Use use) {
        int outer=ring-half-3;
        // Search from the outer ledge inward. Use a compact pavilion before
        // considering a position any closer to the centre.
        for(int width=2;width>=1;width--) {
            int depth=2*width;
            for(int b=outer-depth;b>=3;b--) {
                for(int a=outer-width;a-width>=half+3;a--) {
                    if(a-width<Math.max(half+5,ring/2)) continue;
                    if(a<p.pool+4 || Math.hypot(a-width,b)<p.pool+5) continue;
                    if(layout==Layout.CANYON && Math.abs(a-bridge)<=width+1) continue;
                    if(layout==Layout.PILLARS && b+depth>=pier-pierRadius-2) continue;
                    return new Shop(side*a,bank*b,0,bank,width,depth,use);
                }
            }
        }
        return null;
    }

    public final boolean occupied;

    CityPlan(ChamberPlan p) {
        int size = p.size.ordinal();
        layout=Layout.values()[(int)(p.sample(0,0,705)*Layout.values().length)];
        declining=p.state==ChamberPlan.State.DECLINING;
        damagedGuard=declining && p.sample(0,0,706)<.60;
        half = size == 2 ? 2 : 1;
        ring = Math.max(14, (int)(p.radius * .56));
        deck = Math.min((p.tiers - 1) * p.step, ring - half - p.pool - 3);
        stairCount=Math.min(3, 1+(ring-10)/8);
        bridge=(p.pool+ring-half)/2;
        pier=ring*2/3;
        pierRadius=Math.max(2,ring/10);
        occupied = p.state.ordinal() < 2;
        var stores=new ArrayList<Shop>();
        for(int side:new int[]{-1,1}) {
            var main=terrace(p,side,-1,side<0 ? Use.PRESS : Use.FARM);
            if(main!=null) stores.add(main);
            if(size>0 && layout!=Layout.TWIN) {
                var annex=terrace(p,side,1,side<0 ? Use.STORE : Use.MARKET);
                if(annex!=null) stores.add(annex);
            }
        }
        shops=List.copyOf(stores);
        var rng = new Random(p.seed ^ 0x75534dL);
        var sites = new ArrayList<Plot>();
        for (int t = 7; t <= ring - 4; t += 8) {
            for (int side : new int[]{-1,1}) for (int sign : new int[]{-1,1}) {
                int edge = side * (ring + half + 1);
                sites.add(new Plot(edge, t*sign, side, 0, null, 0));
                sites.add(new Plot(t*sign, edge, 0, side, null, 0));
            }
        }
        Collections.shuffle(sites, rng);
        // Preserve random order among equally suitable sites. Anchor the inhabited
        // block at one end of the northern street when the city is shrinking.
        if (declining) {
            int side=p.sample(0,0,701)<.5 ? -1 : 1;
            sites.sort(java.util.Comparator.comparingInt(a -> Math.abs(a.x-side*ring)+Math.abs(a.z+ring)));
        } else if (layout==Layout.TWIN) {
            sites.sort(java.util.Comparator.comparingInt(Plot::z));
        } else if (layout==Layout.CANYON) {
            sites.sort(java.util.Comparator.comparingInt(a -> Math.abs(a.dz)==1 ? 0 : 1));
        } else if (layout==Layout.TERRACES) {
            sites.sort(java.util.Comparator.comparingInt(a -> -a.z));
        }
        var uses = new ArrayList<>(List.of(Use.FARM, Use.STORE, Use.PRESS));
        if (size > 0) uses.addAll(List.of(Use.MASON, Use.FORGE, Use.MARKET, Use.MINE, Use.FARM));
        if (size == 2) uses.addAll(List.of(Use.HALL, Use.FARM, Use.MINE));
        if (size > 0 && sites.size() > uses.size() + (size == 1 ? 8 : 16)
                && rng.nextInt(size == 1 ? 10 : 2) == 0) uses.add(Use.SHRINE);
        int min = 4 << size;
        homes = Math.min(sites.size() - uses.size(), rng.nextInt(min, 2 * min + 1));
        int target = rng.nextInt(new int[]{6,12,30}[size], new int[]{13,26,61}[size]);
        // Stochastic rounding keeps small settlements represented in every category.
        double phase=p.sample(0,0,703);
        livedIn=declining ? (int)(homes*.40+phase) : occupied ? homes : 0;
        damageStart=(int)(homes*.75+phase);
        collapseStart=(int)(homes*.95+phase);
        people = !occupied ? 0 : declining ? Math.min(2*livedIn,target/3) : Math.min(homes*2-1, target);
        if (declining) {
            // Reserve the nearest non-residential sites for the working farm and shop.
            var farm=sites.remove(livedIn);
            var shop=sites.remove(livedIn);
            var press=sites.remove(livedIn);
            sites.add(homes,farm);
            sites.add(homes+1,shop);
            sites.add(homes+2,press);
        }
        var result = new ArrayList<Plot>();
        for (int i = 0; i < homes + uses.size(); i++) {
            Plot a = sites.get(i);
            result.add(new Plot(a.x, a.z, a.dx, a.dz, i < homes ? Use.HOUSE : uses.get(i-homes), i));
        }
        plots = List.copyOf(result);
    }


    public Home home(int index) {
        if (index<livedIn) return Home.LIVED_IN;
        if (index<damageStart) return Home.EMPTY;
        return index<collapseStart ? Home.WORN : Home.COLLAPSED;
    }

    public int roadHeight(int z) {
        if (layout!=Layout.TERRACES || z<=0) return deck;
        int height=deck;
        for (int i=0;i<stairCount;i++)
            height+=Math.clamp(z-(i==0 ? 0 : 8*i+2),0,i==0?3:1);
        return height;
    }

    public boolean crossing(int x,int z) {
        int a=Math.abs(x), b=Math.abs(z);
        if (layout==Layout.CANYON) return Math.abs(a-bridge)<=1 && b<=ring-half;
        if (layout!=Layout.PILLARS) return false;
        int orbit=Math.max(Math.abs(a-pier),Math.abs(b-pier));
        return (orbit>pierRadius && orbit<=pierRadius+2)
            || (a>pier+pierRadius && a<=ring-half && Math.abs(b-pier)<=1);
    }

    public boolean street(int x, int z) {
        int r = Math.max(Math.abs(x), Math.abs(z));
        return r >= ring-half && r <= ring+half && (z < 0 || Math.abs(x) > 4);
    }

    boolean reserved(int x, int z, int margin) {
        int r = Math.max(Math.abs(x), Math.abs(z));
        for(var shop:shops) {
            int b=z*shop.dz;
            if(Math.abs(x-shop.x)<=shop.half+margin && b>=2-margin
                    && b<=Math.abs(shop.z)+shop.depth+margin) return true;
        }
        return r >= ring-half-margin && r <= ring+half+7+margin;
    }
}
