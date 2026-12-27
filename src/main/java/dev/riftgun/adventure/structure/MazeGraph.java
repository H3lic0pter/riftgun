package dev.riftgun.adventure.structure;

import java.util.*;

/** Pure deterministic topology. A node is an open 3x4x3 space, on a five-block pitch. */
final class MazeGraph {
    static final int SIDE=7, FLOOR=SIDE*SIDE, COUNT=4*FLOOR, START=SIDE/2;
    static final int[] STEP={1,-1,SIDE,-SIDE,FLOOR,-FLOOR};
    static final List<String> TYPES=List.of("core","treasure","pillars","shaft","rubble","shrine","nest");
    record Room(String type,int node,int size,int floors,int gate,int outside) {}
    final List<Room> rooms=new ArrayList<>();
    final int[] exits=new int[COUNT];
    final boolean[] reserved=new boolean[COUNT];
    final Random random;
    final int[] dist=new int[COUNT], parent=new int[COUNT];
    int entrance, changes;
    static int x(int n) { return n%SIDE; }
    static int z(int n) { return n%FLOOR/SIDE; }
    static int floor(int n) { return n/FLOOR; }
    static int node(int x,int z,int y) { return y*FLOOR+z*SIDE+x; }

    static MazeGraph create(long seed) {
        for (int i=0;i<8;i++) {
            var g=new MazeGraph(seed+0x9e3779b97f4a7c15L*i);
            if (g.generate()) return g;
        }
        // This seed must succeed on its first attempt, without the retry wrapper.
        var safe=new MazeGraph(1L);
        if (!safe.generate()) throw new IllegalStateException("Invalid fallback layout");
        return safe;
    }

    private MazeGraph(long seed) { random=new Random(seed); }

    private static boolean adjacent(int a,int b) {
        return b>=0 && b<COUNT && Math.abs(x(a)-x(b))+Math.abs(z(a)-z(b))+Math.abs(floor(a)-floor(b))==1;
    }

    private void link(int a,int d) {
        exits[a]|=1<<d;
        exits[a+STEP[d]]|=1<<(d^1);
    }

    private boolean free(int n,int size,int levels) {
        if (x(n)+size>SIDE || z(n)+size>SIDE || floor(n)+levels>4) return false;
        for (int j=0;j<levels;j++) for (int k=0;k<size;k++) for (int i=0;i<size;i++) {
            int p=n+node(i,k,j);
            if (reserved[p] || x(p)==START && z(p)<2 && floor(p)<2) return false;
        }
        return true;
    }

    private void reserve(int n,int size,int levels) {
        for (int j=0;j<levels;j++) for (int k=0;k<size;k++) for (int i=0;i<size;i++)
            reserved[n+node(i,k,j)]=true;
    }

    private boolean room(String type) {
        int h=type.equals("shaft")?2:1;
        for (int i=0;i<80;i++) {
            int n=random.nextInt(COUNT);
            if (free(n,2,h)) {
                reserve(n,2,h);
                rooms.add(new Room(type,n,2,h,-1,-1));
                return true;
            }
        }
        return false;
    }

    private boolean generate() {
        // Keep two double-height sites isolated until shortest path lengths are known.
        int a=node(0,random.nextInt(SIDE-2),1+random.nextInt(2));
        int b=node(SIDE-3,random.nextInt(SIDE-2),1+random.nextInt(2));
        reserve(a,3,2);
        reserve(b,3,2);
        for (int i=2+random.nextInt(3);i>0;i--) if (!room("treasure")) return false;
        for (String type:TYPES.subList(2,TYPES.size())) if (type.equals("shaft") || random.nextInt(4)!=0)
            if (!room(type)) return false;

        int[] stack=new int[COUNT], choices=new int[12];
        boolean[] visited=reserved.clone();
        stack[0]=START;
        visited[START]=true;
        for (int top=0;top>=0;) {
            int n=stack[top],count=0;
            for (int d=0;d<6;d++) {
                int j=n+STEP[d];
                if (!adjacent(n,j) || visited[j]) continue;
                choices[count++]=d;
                if (d<4) choices[count++]=d;
            }
            if (count==0) { top--; continue; }
            int d=choices[random.nextInt(count)];
            link(n,d);
            stack[++top]=n+STEP[d];
            visited[stack[top]]=true;
        }
        for (boolean ok:visited) if (!ok) return false;
        List<Integer> extra=new ArrayList<>();
        for (int n=0;n<COUNT;n++) for (int d=0;d<6;d+=2) {
            int j=n+STEP[d];
            if (!reserved[n] && adjacent(n,j) && !reserved[j] && (exits[n]&(1<<d))==0) extra.add(n*6+d);
        }
        Collections.shuffle(extra,random);
        int loops=extra.size()*(10+random.nextInt(6))/100;
        for (int i=0;i<loops;i++) {
            int e=extra.get(i);
            link(e/6,e%6);
        }
        // A shaft connects both stories. Count it in the path search before choosing the altar.
        for (int i=0;i<rooms.size();i++) {
            Room r=rooms.get(i);
            var gates=gates(r.node,r.size);
            if (r.floors==2) gates.removeIf(g->reserved[g/6+STEP[g%6]+FLOOR]);
            if (gates.isEmpty()) return false;
            int g=gates.get(random.nextInt(gates.size()));
            rooms.set(i,new Room(r.type,r.node,r.size,r.floors,g/6,g/6+STEP[g%6]));
            if (r.floors==2) {
                int p=g/6;
                link(p,g%6);
                link(p,4);
                link(p+FLOOR,g%6);
            }
        }
        Arrays.fill(dist,-1);
        int head=0,tail=1;
        stack[0]=START;
        dist[START]=0;
        while (head<tail) {
            int n=stack[head++];
            for (int d=0;d<6;d++) if ((exits[n]&(1<<d))!=0) {
                int j=n+STEP[d];
                if (dist[j]>=0) continue;
                parent[j]=n;
                dist[j]=dist[n]+1;
                stack[tail++]=j;
            }
        }
        var candidates=gates(a,3);
        candidates.addAll(gates(b,3));
        candidates.sort(Comparator.comparingInt(g->-dist[g/6+STEP[g%6]]));
        if (candidates.isEmpty()) return false;
        int choice=candidates.get(random.nextInt(Math.max(1,candidates.size()/5)));
        int gate=choice/6;
        entrance=gate+STEP[choice%6];
        for (int p=entrance;p!=START;p=parent[p]) {
            if (dist[p]<1) return false;
            if (floor(p)!=floor(parent[p])) changes++;
        }
        if (changes<3) return false;
        int core=x(gate)<START?a:b;
        rooms.add(new Room("core",core,3,2,gate,entrance));
        // Use the unused site as a connected, empty gallery.
        int other=core==a?b:a;
        var unused=gates(other,3);
        if (unused.isEmpty()) return false;
        int g=unused.get(0);
        rooms.add(new Room("gallery",other,3,2,g/6,g/6+STEP[g%6]));
        return true;
    }

    private List<Integer> gates(int n,int size) {
        var list=new ArrayList<Integer>();
        for (int i=0;i<size;i++) for (int j=0;j<size;j++) for (int d=0;d<4;d++) {
            int p=n+node(i,j,0), q=p+STEP[d];
            if (adjacent(p,q) && !reserved[q]) list.add(p*6+d);
        }
        return list;
    }
}
