package dev.riftgun.adventure.structure;

import dev.riftgun.scorched.CityContent;
import dev.riftgun.scorched.relic.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.*;
import static net.minecraft.world.level.block.Blocks.*;
import net.minecraft.world.level.block.state.BlockState;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** Editable fallback template. Worldgen, draft preview and exported builds use identical device wiring. */
public final class LighthousePlan {
    public static final BlockPos SIZE=new BlockPos(31,42,29);
    private static final BlockPos ANCHOR=new BlockPos(15,0,14);
    private static final int AXIS=4;
    private final Map<BlockPos,BuildTemplate.Cell> cells=new LinkedHashMap<>();
    private static final class Standard { static final BuildTemplate VALUE=new LighthousePlan().build(); }
    public static BuildTemplate base() { return Standard.VALUE; }

    static BuildTemplate prepare(BuildTemplate template,boolean live) {
        var devices=template.cells().stream().filter(c->c.state().is(Relics.LENS.get()))
            .sorted(Comparator.comparingInt(c->c.offset().getY())).toList();
        var cores=template.cells().stream().filter(c->c.state().is(Relics.SUN.get())).toList();
        if (devices.size()!=3 || cores.size()!=1) throw new BuildError("command.riftgun.editor.tower_devices");
        var top=cores.getFirst().offset();
        int[] depths=new int[3];
        for (int i=0;i<devices.size();i++) {
            var at=devices.get(i).offset();
            depths[i]=top.getY()-at.getY();
            if (at.getX()!=top.getX() || at.getZ()!=top.getZ() || depths[i]<=0 || i>0 && depths[i]>=depths[i-1])
                throw new BuildError("command.riftgun.editor.tower_axis");
        }
        var result=new ArrayList<BuildTemplate.Cell>();
        for(var c:template.cells()) {
            if (c.state().is(Relics.LIGHT.get())) continue;
            if (!(c.state().getBlock() instanceof SolarBlock)) { result.add(c); continue; }
            boolean lens=c.state().is(Relics.LENS.get());
            var tag=new CompoundTag();
            tag.putString("id","riftgun:solar_device");
            if (!live) tag.putBoolean("Draft",true);
            if (lens && live) tag.putLong("CoreOffset",top.subtract(c.offset()).asLong());
            if (!lens && live) tag.putIntArray("LensDepths",depths);
            int lock=live?(lens?1<<devices.indexOf(c):7):0;
            var state=c.state().setValue(SolarBlock.LIT,live).setValue(SolarBlock.LOCK,lock);
            result.add(new BuildTemplate.Cell(c.offset(),state,tag));
        }
        return new BuildTemplate(SIZE,ANCHOR,List.copyOf(result));
    }
    private void put(int x,int y,int z,Block block) { put(x,y,z,block.defaultBlockState()); }
    private void put(int x,int y,int z,BlockState state) {
        var p=new BlockPos(x+AXIS,y,z);
        if (state.isAir()) cells.remove(p);
        else cells.put(p,new BuildTemplate.Cell(p,state,null));
    }
    private void cabinet(int x,int y,int z,String loot) {
        var pos=new BlockPos(x+AXIS,y,z);
        var tag=new CompoundTag();
        tag.putString("id","minecraft:barrel");
        tag.putString("LootTable",ScorchedLibrary.LOOT+loot);
        cells.put(pos,new BuildTemplate.Cell(pos,CityContent.CABINET.get().defaultBlockState(),tag));
    }
    private static int radius(int y) { return y<3?8:y<12?7:y<22?6:5; }
    private static boolean railing(int x,int z) {
        // Bridge the diagonal gaps in the seven-block rim so every bar connects.
        int squared=x*x+z*z;
        return squared>=43 && squared<=61;
    }
    private BuildTemplate build() {
        Random r=new Random(8273);
        for(int y=0;y<32;y++) {
            int radius=radius(y);
            boolean floor=y%8==0;
            for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) {
                int d=(int)Math.round(Math.hypot(x,z));
                if (d>radius) continue;
                if (d<radius) {
                    if (floor) put(x,y,z,d==radius-1?CUT_SANDSTONE:SMOOTH_SANDSTONE);
                    continue;
                }
                int side=Math.min(Math.abs(x),Math.abs(z));
                boolean hatch=side<=1 && y>=8 && y%8>=1 && y%8<=3;
                if (hatch || z>0 && Math.abs(x)<=1 && y>=1 && y<=3) continue;
                boolean stripe=(y>=5 && y<=7)||(y>=15 && y<=17)||(y>=25 && y<=27);
                Block wall=stripe?(r.nextInt(7)==0?RED_SANDSTONE:CUT_RED_SANDSTONE):
                    (r.nextInt(8)==0?SANDSTONE:SMOOTH_SANDSTONE);
                if(y==0 || y==2 || y==11 || y==21 || y==31) wall=CUT_SANDSTONE;
                if (side==0 && y%8>=5 && y%8<=6) wall=LIGHT_GRAY_STAINED_GLASS;
                put(x,y,z,wall);
            }
        }
        for(int layer=1;layer<=3;layer++) {
            int y=layer*8;
            put(0,y,0,layer==1?CHISELED_SANDSTONE:GLASS);
            put(0,y+1,0,Relics.LENS.get());
            for(int i=0;i<5-layer;i++) {
                int x=i%2==0?-2:2, z=i<2?-2:2;
                int height=layer==1?6:2+r.nextInt(3);
                for(int j=1;j<=height;j++) put(x,y+j,z,j==1?CUT_SANDSTONE:SMOOTH_SANDSTONE);
                put(x,y+height+1,z,CHISELED_SANDSTONE);
            }
            for(int sign:new int[]{-1,1}) {
                put(sign*radius(y+4),y+4,0,OXIDIZED_CUT_COPPER);
                put(0,y+4,sign*radius(y+4),OXIDIZED_CUT_COPPER);
            }
        }
        for(int x=-7;x<=7;x++) for(int z=-7;z<=7;z++) {
            int d=(int)Math.round(Math.hypot(x,z));
            if (d<=7) put(x,32,z,d==7?WEATHERED_CUT_COPPER:CUT_SANDSTONE);
            if (railing(x,z)) put(x,33,z,IRON_BARS.defaultBlockState()
                .setValue(NORTH,railing(x,z-1))
                .setValue(SOUTH,railing(x,z+1))
                .setValue(EAST,railing(x+1,z))
                .setValue(WEST,railing(x-1,z)));
            if (d==4) for(int y=33;y<=37;y++)
                if (z<=0 || x!=0 || y>34)
                    put(x,y,z,x==0||z==0||y==37?WEATHERED_CUT_COPPER:WHITE_STAINED_GLASS);
            if (d<=5) put(x,38,z,OXIDIZED_CUT_COPPER);
            if (d<=3) put(x,39,z,WEATHERED_CUT_COPPER);
            if (d<=1) put(x,40,z,CUT_COPPER);
        }
        put(0,41,0,LIGHTNING_ROD);
        put(0,35,0,Relics.SUN.get());
        put(0,32,0,GLASS);
        put(0,33,0,GLASS);
        cabinet(-2,33,-1,"lantern");
        cabinet(-5,1,2,"maintenance");
        put(-5,1,1,STONECUTTER);
        put(-5,1,0,ANVIL);
        put(0,7,0,OCHRE_FROGLIGHT);
        // Square spiral, one storey per eight steps. Preserve a three-block head clearance.
        for(int i=0;i<32;i++) {
            int k=i%24, side=k/6, step=k%6;
            int x=switch(side){case 0->-3+step; case 1->3; case 2->3-step; default->-3;};
            int z=switch(side){case 0->-3; case 1->-3+step; case 2->3; default->3-step;};
            Direction face=Direction.EAST;
            for(int turn=0;turn<side;turn++) face=face.getClockWise();
            put(x,i+1,z,SMOOTH_SANDSTONE_STAIRS.defaultBlockState().setValue(HORIZONTAL_FACING,face));
            for(int gap=2;gap<=4;gap++) put(x,i+gap,z,AIR);
        }
        house();
        return new BuildTemplate(SIZE,ANCHOR,List.copyOf(cells.values()));
    }
    private void house() {
        for(int x=-18;x<=-8;x++) for(int z=-4;z<=4;z++) {
            put(x,0,z,CUT_SANDSTONE);
            if(x==-18 || x==-8 || Math.abs(z)==4) for(int y=1;y<5;y++) {
                if(x==-13 && z==4 && y<=2) continue;
                boolean window=(y==2 || y==3) && (x==-16 || x==-10 || z==0);
                put(x,y,z,window?LIGHT_GRAY_STAINED_GLASS:y==4?CUT_RED_SANDSTONE:SMOOTH_SANDSTONE);
            }
            put(x,5,z,Math.abs(z)==4 || x==-18 || x==-8 ? WEATHERED_CUT_COPPER:CUT_SANDSTONE);
        }
        for(int i=0;i<=1;i++) put(-17,1,-2-i,CityContent.BED.get().defaultBlockState()
            .setValue(BedBlock.FACING,Direction.NORTH).setValue(BedBlock.PART,i==0?
                net.minecraft.world.level.block.state.properties.BedPart.FOOT:net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        cabinet(-15,1,-3,"keeper");
        put(-11,1,-3,FURNACE);
        put(-10,1,-3,CUT_SANDSTONE);
        put(-10,2,-3,FLOWER_POT);
        put(-16,1,2,RED_TERRACOTTA);
        put(-16,2,2,POTTED_CACTUS);
        put(-13,4,0,LANTERN.defaultBlockState().setValue(HANGING,true));
        put(-11,1,1,SMOOTH_SANDSTONE_STAIRS.defaultBlockState().setValue(HORIZONTAL_FACING,Direction.EAST));
        put(-11,1,2,CHISELED_SANDSTONE);
        put(-11,2,2,DECORATED_POT);
    }
}
