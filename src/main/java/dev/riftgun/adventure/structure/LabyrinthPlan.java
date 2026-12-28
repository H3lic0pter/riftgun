package dev.riftgun.adventure.structure;

import dev.riftgun.adventure.entity.AcidDrowned;

import dev.riftgun.core.nbt.Nbt;
import dev.riftgun.acid.AcidContent;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import static dev.riftgun.adventure.structure.MazeGraph.*;

/** Coordinates are local to the unrotated 39x23x39 shell. Null cells above the roof preserve the terrain. */
final class LabyrinthPlan {
    static final String ID="acid_labyrinth", PREFIX="labyrinth/";
    static final int RADIUS=19, BODY=23, H=BODY+7, SPIRE_Z=4;
    private static final int W=2*RADIUS+1;
    static final BlockPos SIZE=new BlockPos(W,H,W), ANCHOR=new BlockPos(RADIUS,0,RADIUS);
    private final BlockState[] blocks=new BlockState[W*W*H];
    private final Map<Integer,CompoundTag> tags=new HashMap<>();
    private final BlockState brick=Industry.BRICK.get().defaultBlockState(), tile=Industry.TILE.get().defaultBlockState(),
        carved=Industry.CARVED.get().defaultBlockState(), glow=Industry.LIGHT.get().defaultBlockState(),
        acid=AcidContent.BLOCK.get().defaultBlockState();
    private final long seed;
    private final boolean edit;
    private final List<BlockPos> guards=new ArrayList<>();
    private final byte[] chance=new byte[W*W*H];

    private static int index(int x,int y,int z) { return (y*W+z)*W+x; }
    private static int cx(int n) { return 4+x(n)*5; }
    private static int cz(int n) { return 4+z(n)*5; }
    private static int cy(int n) { return 2+floor(n)*5; }

    private void box(int x,int y,int z,int width,int height,int depth,BlockState material) {
        for (int j=y;j<y+height;j++) for (int k=z;k<z+depth;k++)
            Arrays.fill(blocks,index(x,j,k),index(x,j,k)+width,material);
    }

    private void tunnel(int p,int q) {
        box(Math.min(cx(p),cx(q))-1,Math.min(cy(p),cy(q)),Math.min(cz(p),cz(q))-1,
            3+Math.abs(cx(p)-cx(q)),4+Math.abs(cy(p)-cy(q)),3+Math.abs(cz(p)-cz(q)),null);
    }

    LabyrinthPlan(MinecraftServer server,long seed,boolean edit,boolean drafts) throws IOException {
        this.seed=seed;
        this.edit=edit;
        MazeGraph graph=MazeGraph.create(seed);
        shell();
        for (int p=0;p<COUNT;p++) {
            if (!graph.reserved[p]) tunnel(p,p);
            for (int d=0;d<6;d+=2) if ((graph.exits[p]&(1<<d))!=0) tunnel(p,p+STEP[d]);
        }
        Map<String,BuildTemplate> templates=new HashMap<>();
        for (var room:graph.rooms) {
            int n=room.node(), x=cx(n)-1,y=cy(n),z=cz(n)-1,w=room.size()*5-2,h=room.floors()*5-1;
            tunnel(room.gate(),room.outside());
            box(x,y,z,w,h,w,null);
            if (room.type().equals("gallery")) {
                for (int i:new int[]{2,10}) for (int j:new int[]{2,10}) {
                    box(x+i,y,z+j,1,h,1,carved);
                    box(x+i,y+5,z+j,1,1,1,glow);
                }
                continue;
            }
            String name=PREFIX+room.type();
            var template=templates.get(name);
            if (template==null) {
                var path=drafts?BuildTemplate.file(server,name):null;
                template=path!=null && Files.isRegularFile(path)?BuildTemplate.read(path,name)
                    :BuildTemplate.room(server.getResourceManager(),name);
                if (path != null) validate(name,template);
                templates.put(name,template);
            }
            int rate=switch(room.type()){case "core" -> 30; case "nest" -> 50; default -> 15;};
            for(int i=x-1;i<=x+w;i++) for(int j=z-1;j<=z+w;j++) for(int k=y;k<y+h;k++) {
                int idx=index(i,k,j);
                chance[idx]=(byte)Math.max(chance[idx],rate);
            }
            for (var cell:template.cells()) {
                var p=cell.offset().offset(template.anchor()).offset(x,y,z);
                int idx=index(p.getX(),p.getY(),p.getZ());
                blocks[idx]=cell.state();
                if (cell.data()!=null) tags.put(idx,cell.data());
            }
        }
        // Raised entrance with a clear passage through the two inner wall courses.
        box(RADIUS-1,2,0,3,4,5,null);
        box(RADIUS-2,2,0,5,6,2,null);
        box(RADIUS-1,8,0,3,1,2,null);
        box(RADIUS,9,0,1,1,2,null);
        spire();
        corridors(graph);
        if (!edit) {
            chooseGuards(graph);
            var random=new Random(seed^0x436f72726f64654cL);
            for (int i=0;i<blocks.length;i++)
                if (blocks[i]==brick && random.nextInt(100)<chance[i]) blocks[i]=Industry.NEST.get().defaultBlockState();
        }
    }

    // The stepped pinnacle is centred four blocks back from the front wall.
    private void spire() {
        int[] widths={4,3,3,2,1,1,0};
        for (int j=0;j<widths.length;j++) {
            int r=widths[j];
            for (int dx=-r;dx<=r;dx++) for (int dz=-r;dz<=r;dz++) {
                int distance=Math.abs(dx)+Math.abs(dz);
                if (distance>r+1) continue;
                // Seat the entire footprint on the solid roof below the recessed trim.
                if (j==0) {
                    int foot=index(RADIUS+dx,BODY-1,SPIRE_Z+dz);
                    if (blocks[foot]==null) blocks[foot]=tile;
                }
                boolean ridge=dx==0 || dz==0;
                blocks[index(RADIUS+dx,BODY+j,SPIRE_Z+dz)]=ridge && distance==r ? glow :
                    (distance>=r || j==0 ? carved : tile);
            }
        }
        // Continue the centre line down the front to the arch.
        for (int y=14;y<BODY;y++) {
            box(RADIUS-1,y,0,3,1,1,carved);
            if ((y&1)==0) box(RADIUS,y,0,1,1,1,glow);
        }
    }

    private void chooseGuards(MazeGraph graph) {
        var random=new Random(seed^0x5BAA4D0DL);
        for (int layer=0;layer<COUNT/FLOOR;layer++) {
            int count=3+random.nextInt(3);
            var options=new ArrayList<BlockPos>();
            for (int n=layer*FLOOR;n<(layer+1)*FLOOR;n++) {
                if ((graph.exits[n]&48)!=0) continue; // Vertical shafts
                int x=cx(n),z=cz(n),y=cy(n);
                if (Math.hypot(x-RADIUS,z)<8 || blocks[index(x,y-1,z)]==null) continue;
                if (blocks[index(x,y,z)]!=null || blocks[index(x,y+1,z)]!=null) continue;
                options.add(new BlockPos(x-RADIUS,y,z-RADIUS));
            }
            Collections.shuffle(options,random);
            var selected=new ArrayList<BlockPos>();
            for (int distance:new int[]{8,5}) for (var pos:options) {
                if (selected.size()==count) break;
                if (selected.stream().noneMatch(other->pos.closerThan(other,distance))) selected.add(pos);
            }
            guards.addAll(selected);
        }
    }

    private void corridors(MazeGraph graph) {
        var rng=new Random(seed^0x43c0ffeeL);
        int total=6+rng.nextInt(5);
        var floors=new ArrayList<>(List.of(0,1,2,3));
        Collections.shuffle(floors,rng);
        for (int layer:floors) {
            int want=total/4+(floors.indexOf(layer)<total%4?1:0);
            var candidates=new ArrayList<Integer>();
            for (int p=layer*FLOOR;p<(layer+1)*FLOOR;p++)
                if (!graph.reserved[p] && p!=START) candidates.add(p);
            Collections.shuffle(candidates,rng);
            candidates.sort(Comparator.comparingInt(p->{
                int mask=graph.exits[p];
                int degree=Integer.bitCount(mask);
                int rank=degree==1?0:degree>=3?1:mask==3||mask==12?3:2;
                return rank+((mask&32)==0?0:4);
            }));
            var chosen=new ArrayList<Integer>();
            for (int spacing:new int[]{2,1}) for (int p:candidates) {
                if (chosen.size()>=want) break;
                if (chosen.stream().anyMatch(q->Math.abs(x(p)-x(q))+Math.abs(z(p)-z(q))<spacing)) continue;
                int start=rng.nextInt(4);
                for (int i=0;i<4;i++) {
                    Direction wall=Direction.from2DDataValue((start+i)%4);
                    int dx=wall.getStepX(),dz=wall.getStepZ(), y=cy(p);
                    int idx=index(cx(p)+dx,y,cz(p)+dz);
                    int behind=index(cx(p)+2*dx,y+1,cz(p)+2*dz);
                    if (blocks[behind]==null || blocks[idx]!=null || blocks[idx+W*W]!=null) continue;
                    blocks[idx]=Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,wall.getOpposite());
                    blocks[behind]=glow;
                    if (blocks[idx-W*W]==null) blocks[idx-W*W]=tile;
                    var data=new CompoundTag();
                    data.putString("id","minecraft:chest");
                    data.putString("LootTable",PlatformPlan.table("corridor"));
                    tags.put(idx,data);
                    chosen.add(p);
                    break;
                }
            }
        }
    }

    private void shell() {
        for (int y=0;y<BODY;y++) for (int z=0;z<W;z++) for (int x=0;x<W;x++) {
            int edge=Math.min(Math.min(x,W-1-x),Math.min(z,W-1-z));
            int u=(z<2||z>=W-2)?x:z;
            int i=index(x,y,z);
            chance[i]=(byte)(edge<3||y<2||y>=21?30:15);
            int story=Math.max(0,(y-2)/5);
            BlockState state=y%5==1||y==0?tile:brick;
            // Recessed diamond reliefs framed by buttresses. A denser trail on the
            // plinth guides swimmers from the rear corners to the front gate.
            int mirror=Math.min(u,W-1-u);
            int bay=Math.abs(mirror%10-5);
            int rhombus=bay*2+Math.abs(11-y);
            if (edge==0) {
                boolean support=mirror<3 || bay>=4;
                state=support||y<=1||y>=21?tile:null;
                if (support && (y==2 || y==19 || y==20 || bay==5)) state=carved;
                if (rhombus==8 || rhombus==9) state=carved;
                if (rhombus<=2) state=rhombus==0?glow:tile;
                if (y==3 || y==18) state=carved;
                int trail=z==0?Math.abs(x-RADIUS):z==W-1?3*RADIUS+mirror:RADIUS+z;
                if (y==3 && (trail<14?trail%2==0:trail<32?trail%4==0:trail<58?trail%6==0:trail%10==0))
                    state=glow;
            } else if (edge==1 && (rhombus==5 || rhombus==6)) state=carved;
            if (edge>=2 && y%5==3 && (x%5==2||z%5==2) &&
                    ((x*7+z*13)&15)<story+1) state=carved;
            if (edge>=2 && y%5==1 && y>1) {
                if (x%5==4 && z%5==4 && (x/5+z/5+story)%6==0) state=glow;
                else if ((x+story*z)%5==0) state=carved;
            }
            if (y==22) {
                int ring=Math.min(Math.abs(x-RADIUS),Math.abs(z-RADIUS));
                state=edge%7==0||ring==1?carved:tile;
                if (edge>1 && edge%7!=0 && ring>1) state=null;
                if (edge%7==0 && (Math.abs(x-RADIUS)+Math.abs(z-RADIUS))%11==0) state=glow;
            }
            if (z<=1) {
                int d=Math.abs(x-RADIUS);
                if (d<=6 && y>=1 && y<=14-d) state=tile;
                if (d<=4 && y>=2 && y<=11-d) state=carved;
                if ((d==3 && y>=2 && y<=7) || (d<=2 && y==10-d)) state=glow;
                if (d+y==14 && d<=6) state=carved;
                if (d==0 && y==12) state=glow;
            }
            blocks[i]=state;
        }
    }

    // Normalize drafts and data packs before either a standalone preview or full generation.
    // Unlike plain brick, carved brick cannot become a nest or receive a burrowing silverfish.
    static void protectCoreBacking(String name,List<BuildTemplate.Cell> cells) {
        if (!name.equals(PREFIX+"core")) return;
        for (var frame:cells) {
            if (!frame.state().is(Blocks.STRUCTURE_BLOCK) || frame.data()==null) continue;
            String marker=Nbt.getString(frame.data(), "metadata");
            if (!marker.startsWith("core:")) continue;
            Direction face=Direction.byName(marker.substring(5));
            if (face==null) continue;
            BlockPos back=frame.offset().relative(face.getOpposite());
            cells.replaceAll(c->c.offset().equals(back) && c.state().is(Industry.BRICK.get())
                ? new BuildTemplate.Cell(back,Industry.CARVED.get().defaultBlockState(),null) : c);
            return;
        }
    }

    static void validate(String name,BuildTemplate template) {
        if (!name.startsWith(PREFIX) || !TYPES.contains(name.substring(PREFIX.length()))) return;
        boolean core=name.equals(PREFIX+"core"),treasure=name.equals(PREFIX+"treasure");
        int w=core?13:8,h=core||name.equals(PREFIX+"shaft")?9:4;
        if (!template.size().equals(new BlockPos(w,h,w))) throw new BuildError("command.riftgun.editor.dimensions", name, w, h, w);
        int frames=0,chests=0;
        Map<BlockPos,BlockState> solid=new HashMap<>();
        BlockPos access=null;
        for (var c:template.cells()) {
            var p=c.offset().offset(template.anchor());
            if (p.getX()==0 || p.getZ()==0 || p.getX()==w-1 || p.getZ()==w-1)
                throw new BuildError("command.riftgun.editor.corridor", p.toShortString());
            if (c.state().is(Blocks.CHEST)) {
                chests++;
                access=p.above();
                if (c.data()==null || !"riftgun:chests/acid_labyrinth".equals(Nbt.getString(c.data(), "LootTable")))
                    throw new BuildError("command.riftgun.editor.treasure");
            }
            if (c.state().is(Blocks.STRUCTURE_BLOCK)) {
                if (c.state().getValue(StructureBlock.MODE)!=net.minecraft.world.level.block.state.properties.StructureMode.DATA
                        || c.data()==null || !Nbt.getString(c.data(), "metadata").matches("core:(north|east|south|west)"))
                    throw new BuildError("command.riftgun.editor.room_marker", p.toShortString());
                frames++;
            } else solid.put(p,c.state());
        }
        if (frames!=(core?1:0) || chests!=(treasure?1:0)) throw new BuildError("command.riftgun.editor.counts");
        for (var c:template.cells()) if (c.state().is(Blocks.STRUCTURE_BLOCK)) {
            var p=c.offset().offset(template.anchor());
            Direction d=Direction.byName(Nbt.getString(c.data(), "metadata").substring(5));
            var backing=solid.get(p.relative(d.getOpposite()));
            access=p.relative(d);
            if (backing==null || !backing.isSolid() || backing.is(Industry.NEST.get()))
                throw new BuildError("command.riftgun.editor.backing", p.toShortString());
        }
        // Every door opens on the clear perimeter. Certify access from it before accepting a draft.
        if (access!=null) {
            var open=new ArrayDeque<BlockPos>();
            var seen=new HashSet<BlockPos>();
            open.add(BlockPos.ZERO);
            seen.add(BlockPos.ZERO);
            while (!open.isEmpty()) {
                var p=open.remove();
                if (p.equals(access)) return;
                for (Direction d:Direction.values()) {
                    var q=p.relative(d);
                    if (BuildTemplate.inside(q,template.size()) && !solid.containsKey(q) && seen.add(q)) open.add(q);
                }
            }
            throw new BuildError("command.riftgun.editor.blocked", access.toShortString());
        }
    }

    private BuildTemplate.Cell cell(int x,int y,int z) {
        int i=index(x,y,z);
        return new BuildTemplate.Cell(new BlockPos(x-RADIUS,y,z-RADIUS),blocks[i]==null?acid:blocks[i],tags.get(i));
    }

    BuildTemplate template() {
        List<BuildTemplate.Cell> cells=new ArrayList<>(blocks.length);
        List<BuildTemplate.Cell> markers=new ArrayList<>();
        for (int y=0;y<H;y++) for (int z=0;z<W;z++) for (int x=0;x<W;x++) {
            var b=blocks[index(x,y,z)];
            if (b!=null) (b.is(Blocks.STRUCTURE_BLOCK)?markers:cells).add(cell(x,y,z));
        }
        if (!edit) for (int y=0;y<BODY;y++) for (int z=0;z<W;z++) for (int x=0;x<W;x++)
            if (blocks[index(x,y,z)]==null) cells.add(cell(x,y,z));
        cells.addAll(markers);
        return new BuildTemplate(SIZE,ANCHOR,cells,List.copyOf(guards));
    }

    void place(WorldGenLevel level,BoundingBox clip,BlockPos anchor,Rotation rotation) {
        var plan=new PlatformPlan(anchor,rotation,seed,false,false);
        Rotation inverse=Rotation.values()[(4-rotation.ordinal())%4];
        var pos=new BlockPos.MutableBlockPos();
        for (int x=clip.minX();x<=clip.maxX();x++) for (int z=clip.minZ();z<=clip.maxZ();z++) {
            var rel=new BlockPos(x-anchor.getX(),0,z-anchor.getZ()).rotate(inverse);
            int u=rel.getX()+RADIUS,v=rel.getZ()+RADIUS;
            if (u<0||u>=W||v<0||v>=W) continue;
            for (int y=0;y<H;y++) {
                pos.set(x,anchor.getY()+y,z);
                if (!clip.isInside(pos)) continue;
                int i=index(u,y,v);
                if (y>=BODY && blocks[i]==null) continue;
                if (tags.containsKey(i)) plan.placeCell(level,pos.immutable(),cell(u,y,v));
                else {
                    var state=blocks[i]==null?acid:blocks[i];
                    if (level.getBlockState(pos)!=state) level.setBlock(pos,state.rotate(rotation),PlatformPlan.FLAGS);
                }
            }
            for (int y=1;y<=20;y++) {
                pos.set(x,anchor.getY()-y,z);
                if (!clip.isInside(pos) || pos.getY()<=1) break;
                var existing=level.getBlockState(pos);
                if (!existing.isAir() && !(existing.getBlock() instanceof LiquidBlock)) break;
                level.setBlock(pos,tile,PlatformPlan.FLAGS);
            }
        }
        // Every chunk rebuilds the same list. Only the owning chunk emits the guard.
        for (var offset:guards) {
            var spawn=anchor.offset(offset.rotate(rotation));
            if (clip.isInside(spawn)) AcidDrowned.spawn(level,spawn);
        }
    }
}
