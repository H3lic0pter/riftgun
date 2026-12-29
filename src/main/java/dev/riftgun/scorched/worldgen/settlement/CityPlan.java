package dev.riftgun.scorched.worldgen.settlement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Each facade faces the ring. u runs along it, v points away from the plaza. */
public final class CityPlan {
    public enum Layout { RING, CANYON, TERRACES, PILLARS, TWIN }
    public enum Home { LIVED_IN, EMPTY, WORN, COLLAPSED }
    public enum Use { HOUSE, FARM, STORE, MASON, FORGE, MARKET, WATER, MINE, SHRINE }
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

        // Full storefronts have a central arch. Side stalls open beside the counter.
        public int passage() { return dx==0 ? 0 : 1; }

        public boolean onLane(Shop end) {
            return x-2*dx==end.x && Integer.signum(z)==end.dz;
        }

        private int floorLimit(ChamberPlan plan,int cap) {
            int reach=depth+(plan.city.market.beds(this)>0 ? MarketPlan.DEPTH : 0);
            for(int u=-half;u<=half;u++) for(int v=0;v<=reach;v++) {
                var col=plan.column(x(u,v),z(u,v));
                if(col!=null) cap=Math.min(cap,Math.min(col.floor(),col.roof()-8));
            }
            return cap;
        }

        // Index by distance from the channel. Cut into existing ledges only:
        // no part of the shop, landing or approach needs a raised foundation.
        public int[] groundProfile(ChamberPlan plan) {
            int stop=Math.abs(z);
            int[] ground=new int[stop];
            int cap=floorLimit(plan,stop-4);
            boolean[] landing=new boolean[stop];
            landing[stop-1]=true;
            java.util.Arrays.fill(ground,3,stop,cap);
            for(var stall:plan.city.stalls) if(stall.onLane(this)) {
                int b=Math.abs(stall.z);
                ground[b]=stall.floorLimit(plan,ground[b]);
                landing[b]=true;
            }
            // A later low spot limits all earlier steps. Keep the last tile
            // flat so the full doorway and the landing share the same floor.
            for(int b=stop-1;b>=3;b--) {
                cap=Math.min(cap,ground[b]);
                for(int u=-1;u<=1;u++) {
                    var col=plan.column(x+u,b*dz);
                    if(col!=null) cap=Math.min(cap,col.floor());
                }
                ground[b]=Math.max(0,cap);
            }
            for(int b=3;b<stop;b++)
                ground[b]=Math.min(ground[b],ground[b-1]+(landing[b] ? 0 : 1));
            return ground;
        }
    }
    public final List<Shop> shops, stalls;
    public final MarketPlan market;
    final int stairWidth;

    boolean innerStairs() {
        // The outer banks in these layouts already carry galleries and bridge supports.
        return stairWidth>0 && (layout==Layout.CANYON || layout==Layout.PILLARS);
    }

    int marketEdge(int bank) {
        return ring-half-Math.max(3, bank<0 && !innerStairs() ? stairWidth+1 : 3);
    }

    // Side stalls face the three-wide lane, leaving a gap between roofs.
    private void lineLane(ChamberPlan p,Shop end,List<Shop> result) {
        int side=Integer.signum(end.x);
        int inner=Math.max(half+5,ring/2);
        int outer=marketEdge(end.dz);
        int max=p.size.ordinal()+2;
        var uses=List.of(Use.MASON,Use.MARKET,Use.MINE,Use.STORE,Use.FORGE,Use.FARM);
        int style=(int)(p.sample(end.x,end.z,811)*uses.size());
        int count=0;
        for(int dir:new int[]{-side,side}) {
            int x=end.x+2*dir;
            int depth=Math.min(4,dir==side ? outer-Math.abs(x) : Math.abs(x)-inner);
            if(layout==Layout.CANYON)
                while(depth>=2 && Math.abs(Math.abs(x+dir*depth)-bridge)<=1) depth--;
            if(depth<2) continue;
            int edge=Math.abs(end.z)-2;
            while(edge>=5 && count<max) {
                int width=edge>=7 && count%2==0 ? 2 : 1;
                int b=edge-width;
                var stall=new Shop(x,end.dz*b,dir,0,width,depth,uses.get((style+count)%uses.size()));
                if(!fitsStall(p,stall,inner,outer)) break;
                result.add(stall);
                count++;
                edge=b-width-2;
            }
        }
    }

    private boolean fitsStall(ChamberPlan p,Shop stall,int inner,int outer) {
        for(int u=-stall.half;u<=stall.half;u++) for(int v=0;v<=stall.depth;v++) {
            int x=stall.x(u,v),z=stall.z(u,v);
            if(Math.abs(x)<inner || Math.abs(x)>outer || Math.hypot(x,z)<p.pool+5
                    || crossing(x,z)) return false;
        }
        return true;
    }

    // The lower promenade ends at the two banks. Side paths follow the
    // channels, then follow the ground to the outlying shops.
    boolean poolDistrict(int x,int z,int pool) {
        int a=Math.abs(x);
        if(market.reserved(this,x,z,0)) return true;
        if(z>=-pool-2 && z<=-pool-1 && a<=pool+2) return true;
        if(a>pool && a<=pool+2 && Math.abs(z)<=pool) return true;
        for(var s:stalls) {
            int v=(x-s.x)*s.dx;
            if(v>=0 && v<=s.depth && Math.abs(z-s.z)<=s.half) return true;
        }
        for(var s:shops) {
            int b=z*s.dz;
            if(b==2 && a>pool+2 && a<=Math.abs(s.x) && x*s.x>0) return true;
            if(b>=2 && b<Math.abs(s.z) && Math.abs(x-s.x)<=1) return true;
            if(b>=Math.abs(s.z) && b<=Math.abs(s.z)+s.depth && Math.abs(x-s.x)<=s.half) return true;
        }
        return false;
    }

    private Shop terrace(ChamberPlan p,int side,int bank,Use use) {
        int outer=marketEdge(bank);
        // Set back occupied storefronts to leave space for the rear quarters.
        int rear = occupied && (!declining || use==Use.MINE) ? MarketPlan.DEPTH : 0;
        // Search from the outer ledge inward. Use a compact pavilion before
        // considering a position any closer to the centre.
        for (int reserve=rear; reserve>=0; reserve-=MarketPlan.DEPTH)
        for(int width=2;width>=1;width--) {
            int depth=2*width;
            for(int b=ring-half-3-depth-Math.max(0,reserve-1);b>=3;b--) {
                int inset=outer-ring/2>=13 && layout!=Layout.CANYON && stairWidth==0 ? 5 : width;
                for(int a=outer-inset;a-width>=half+3;a--) {
                    if(a-width<Math.max(half+5,ring/2)) continue;
                    if(a<p.pool+4 || Math.hypot(a-width,b)<p.pool+5) continue;
                    if(reserve>0 && (width<2 || p.size==ChamberPlan.Size.LARGE && b<13)) break;
                    if(layout==Layout.CANYON && Math.abs(a-bridge)<=width+1) continue;
                    if(layout==Layout.PILLARS && b+depth+reserve>=pier-pierRadius-2) continue;
                    return new Shop(side*a,bank*b,0,bank,width,depth,use);
                }
            }
        }
        return null;
    }

    public final boolean occupied;

    CityPlan(ChamberPlan p,Layout forcedLayout) {
        int size = p.size.ordinal();
        layout=forcedLayout!=null ? forcedLayout : Layout.values()[(int)(p.sample(0,0,705)*Layout.values().length)];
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
        stairWidth=MarketPlan.stairWidth(this,p);
        var stores=new ArrayList<Shop>();
        for(int side:new int[]{-1,1}) {
            var main=terrace(p,side,-1,side<0 ? Use.MINE : Use.FARM);
            if(main!=null) stores.add(main);
            if(layout!=Layout.TWIN) {
                var annex=terrace(p,side,1,side<0 ? Use.STORE : Use.MARKET);
                if(annex!=null) stores.add(annex);
            }
        }
        shops=List.copyOf(stores);
        var frontage=new ArrayList<Shop>();
        for(var end:shops) lineLane(p,end,frontage);
        stalls=List.copyOf(frontage);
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
        var uses = new ArrayList<>(List.of(Use.FARM, Use.STORE, Use.WATER));
        if (size > 0) uses.addAll(List.of(Use.MASON, Use.FORGE, Use.MARKET, Use.MINE, Use.FARM));
        if (size == 2) uses.addAll(List.of(Use.WATER, Use.FARM, Use.MINE));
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
            var office=sites.remove(livedIn);
            sites.add(homes,farm);
            sites.add(homes+1,shop);
            sites.add(homes+2,office);
        }
        if (p.state==ChamberPlan.State.THRIVING) {
            int wing=rng.nextBoolean() ? 1 : -1;
            for (int i=0;i<uses.size();i++) if (uses.get(i)==Use.WATER) {
                for (int k=0;k<sites.size();k++) if (sites.get(k).dx()==wing) {
                    Collections.swap(sites,k,homes+i);
                    break;
                }
                wing=-wing;
            }
        }
        var result = new ArrayList<Plot>();
        for (int i = 0; i < homes + uses.size(); i++) {
            Plot a = sites.get(i);
            result.add(new Plot(a.x, a.z, a.dx, a.dz, i < homes ? Use.HOUSE : uses.get(i-homes), i));
        }
        plots = List.copyOf(result);
        market = new MarketPlan(this,p);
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
        if(market.reserved(this,x,z,margin)) return true;
        for(var s:stalls) {
            int v=(x-s.x)*s.dx;
            if(v>=-margin && v<=s.depth+margin && Math.abs(z-s.z)<=s.half+margin) return true;
        }
        for(var shop:shops) {
            int b=z*shop.dz;
            if(Math.abs(x-shop.x)<=shop.half+margin && b>=2-margin
                    && b<=Math.abs(shop.z)+shop.depth+margin) return true;
        }
        return r >= ring-half-margin && r <= ring+half+7+margin;
    }
}
