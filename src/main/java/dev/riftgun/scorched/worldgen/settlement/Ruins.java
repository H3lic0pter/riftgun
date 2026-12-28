package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.scorched.CityContent;
import dev.riftgun.scorched.Residents;
import dev.riftgun.scorched.fluid.GlowJuice;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import static net.minecraft.world.level.block.Blocks.*;

final class Ruins {
    private final WorldGenLevel level;
    private final BlockPos origin;
    private final DigKind kind;
    private final int radius,surface;
    private final long seed;
    private final BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();

    Ruins(WorldGenLevel level,BlockPos origin,DigKind kind,long seed,int radius,int surface) {
        this.level=level;
        this.origin=origin;
        this.kind=kind;
        this.radius=radius;
        this.surface=surface;
        this.seed=seed;
    }

    private void put(int y,Block block) { put(y,block.defaultBlockState()); }
    ScorchedPieces sample;
    boolean templated;
    private void put(int y,BlockState state) {
        pos.setY(origin.getY()+y);
        if (sample!=null) sample.put(pos.immutable(),state);
        else level.setBlock(pos,state,2);
    }
    private void vine(int y,boolean end,boolean fruit) {
        var state=end ? CAVE_VINES.defaultBlockState().setValue(BlockStateProperties.AGE_25,25) : CAVE_VINES_PLANT.defaultBlockState();
        put(y,state.setValue(BlockStateProperties.BERRIES,fruit));
    }

    static int ceiling(int x,int z) {
        double dome=1-(x*x+z*z)/441.0;
        return dome<=0 ? -12 : 6+(int)(14*Math.sqrt(dome));
    }

    // The recess is contiguous for all six possible water budgets. Each source sits
    // one block below the dry basin floor so removing one cannot drain into a cave.
    static boolean remnant(int x,int z,long seed) {
        if (Math.abs(x)>1 || Math.abs(z)>1) return false;
        int rank=switch((z+1)*3+x+1) {
            case 4,5,7,8 -> 0;
            case 3 -> 5;
            case 6 -> 6;
            case 1 -> 7;
            case 2 -> 8;
            default -> 9;
        };
        return rank<=4+Math.floorMod(seed,6);
    }

    static void stock(WorldGenLevel level,BlockPos at,String name,long seed) {
        if (level.getBlockEntity(at) instanceof net.minecraft.world.RandomizableContainer cabinet) {
            //? if >=1.21.11 {
            /*var id=net.minecraft.resources.Identifier.parse(dev.riftgun.adventure.structure.ScorchedLibrary.cabinetTable(name));
            *///?} else {
            var id=net.minecraft.resources.ResourceLocation.parse(dev.riftgun.adventure.structure.ScorchedLibrary.cabinetTable(name));
            //?}
            cabinet.setLootTable(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.LOOT_TABLE,id),seed^at.asLong());
        }
    }

    private void cabinet(String name) {
        put(1,CityContent.CABINET.get());
        if (sample!=null) sample.loot(pos.immutable(),name);
        else stock(level,pos.immutable(),name,seed);
    }

    private void reservoir(int x,int z,Random rng) {
        int roof=ceiling(x,z);
        double d=Math.hypot(x,z);
        // Build a complete solid envelope, even where a pre-existing spring crosses the shell.
        for(int y=-11;y<=26;y++) {
            if(y>0 && y<roof) put(y,CAVE_AIR);
            else if (d<7 && y>=-4 && y<=0) {
                int bottom=d<4.5 ? -3 : d<5.6 ? -2 : -1;
                if (y>bottom) put(y,CAVE_AIR);
                else if (y==-3 && x==0 && z==0) put(y,dev.riftgun.scorched.relic.Relics.MIRROR.get()
                    .defaultBlockState().setValue(BlockStateProperties.WATERLOGGED,true));
                else if (y==-3 && remnant(x,z,seed)) put(y,WATER);
                else if (y==-3 && Math.abs(x)==3 && Math.abs(z)==3) put(y,SHROOMLIGHT);
                else put(y,y==bottom && rng.nextInt(4)==0 ? CRACKED_STONE_BRICKS : STONE_BRICKS);
            }
            else if(d<8.2 && y>=-4 && y<=0)
                put(y,y==0 && (x+z)%3==0 ? CHISELED_STONE_BRICKS : y==-1 ? MOSSY_STONE_BRICKS : STONE_BRICKS);
            else if(y==0 && roof>0) put(y,d<10 ? CLAY : rng.nextBoolean() ? MOSS_BLOCK : GRASS_BLOCK);
            else if(y==roof && roof>0) put(y,rng.nextBoolean()?MOSS_BLOCK:MOSSY_COBBLESTONE);
            else {
                var s=sample!=null ? AIR.defaultBlockState() : level.getBlockState(pos.setY(origin.getY()+y));
                if(!s.isSolid() || !s.getFluidState().isEmpty() || s.is(GRAVEL) || s.is(SAND)) put(y,STONE);
            }
        }
        if(roof<=0) return;
        if(x==-5 && z==0) {
            put(-1,CityContent.CABINET.get());
            if (sample!=null) sample.loot(pos.immutable(),"pool");
            else stock(level,pos.immutable(),"pool",seed);
        }
        if(d>=8.2 && d<10 && rng.nextInt(3)==0) {
            if(rng.nextBoolean()) put(1,BIG_DRIPLEAF);
            else {
                put(1,SMALL_DRIPLEAF);
                put(2,SMALL_DRIPLEAF.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER));
            }
        } else if(d>=10) {
            int roll=rng.nextInt(20);
            if(roll<=2) put(1,FERN);
            else if(roll<8) put(1,MOSS_CARPET);
            else if(roll==8) put(1,AZALEA);
            else if(roll==9) put(1,FLOWERING_AZALEA);
            else if(roll==10) {
                put(1,TALL_GRASS);
                put(2,TALL_GRASS.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER));
            } else if(roll==11) put(1,BROWN_MUSHROOM);
        }
        int roll=rng.nextInt(100);
        if(roll<85) {
            int length=1+rng.nextInt(Math.min(roof-5,10));
            for(int j=1;j<=length;j++) vine(roof-j,j==length,j==length || rng.nextInt(4)==0);
        } else if(roll<90) put(roof-1,SPORE_BLOSSOM);
        else put(roof-1,GLOW_LICHEN.defaultBlockState().setValue(BlockStateProperties.UP,true));
    }

    void column(int x,int z) {
        pos.set(origin.getX()+x,origin.getY(),origin.getZ()+z);
        var rng=new Random(seed ^ x*341873128712L ^ z*132897987541L);
        if(kind==DigKind.RESERVOIR) { reservoir(x,z,rng); return; }
        int a=Math.abs(x), b=Math.abs(z), r=Math.max(a,b);
        if(r>radius) return;
        int h=kind.height-1;
        boolean wall=r==radius || kind==DigKind.UNFINISHED && x>radius/2+rng.nextInt(4);
        if(!wall) {
            put(0,kind==DigKind.UNFINISHED ? STONE : rng.nextInt(4)==0 ? CRACKED_STONE_BRICKS : STONE_BRICKS);
            for(int y=1;y<h;y++) put(y,CAVE_AIR);
            put(h,STONE_BRICKS);
            if(a==radius-2 && z%5==0) for(int y=1;y<h;y++) put(y,y==h-1?CHISELED_STONE_BRICKS:POLISHED_ANDESITE);
            if(templated) {
                if (kind==DigKind.CAMP && activeCamp(seed) && (x==-2 || x==0) && z==-2) worker();
            } else if(kind==DigKind.CRYPT) {
                if(a>=4 && a<=7 && z%4==0) {
                    put(1,a==7 ? CHISELED_STONE_BRICKS : STONE_BRICKS);
                    put(2,STONE_BRICK_SLAB);
                }
                if(a==9 && (z==-8 || z==8)) {
                    int index=(x<0 ? 0 : 1)+(z<0 ? 0 : 2);
                    if(index<2+Math.floorMod(seed,3)) cabinet(index==0 ? "crypt_cache" : "crypt");
                }
            } else if(kind==DigKind.CAMP && activeCamp(seed)) {
                camp(x,z);
            } else if(kind==DigKind.CAMP || kind==DigKind.REFUGE) {
                if(x==-3 && (z==-2 || z==-1)) put(1,CityContent.BED.get().defaultBlockState()
                    .setValue(BedBlock.FACING,Direction.NORTH).setValue(BedBlock.PART,z==-2?BedPart.HEAD:BedPart.FOOT));
                if(x==3 && z==-2) cabinet(kind==DigKind.CAMP ? "deserted_camp" : "refuge");
                if(a==2 && z==0) vine(h-1,true,true);
            } else unfinished(x,z,rng);
        }
        // Square maintenance stair, the missing last steps of older ruins are buried in sand.
        int dz=z-radius+3;
        if(Math.max(a,Math.abs(dz))>2) return;
        int top=surface-origin.getY();
        int t=dz==2 ? 2-x : x==-2 ? 6-dz : dz==-2 ? 10+x : 14+dz;
        for(int y=1;y<=top+1;y++) {
            if(a<2 && Math.abs(dz)<2) put(y,STONE_BRICKS);
            else if(kind!=DigKind.CAMP && y>top-3) put(y,SANDSTONE);
            else if((y-t)%16==0) {
                Direction up=dz==2 ? Direction.WEST : x==-2 ? Direction.NORTH : dz==-2 ? Direction.EAST : Direction.SOUTH;
                put(y,STONE_BRICK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,up));
            }
            else put(y,CAVE_AIR);
        }
    }

    public static boolean activeCamp(long seed) { return Math.floorMod(seed,10)<7; }

    private void worker() {
        var worker=Residents.create(level.getLevel(),false);
        worker.setPos(pos.getX()+.5,origin.getY()+1,pos.getZ()+.5);
        worker.setPersistenceRequired();
        level.addFreshEntity(worker);
    }

    private void camp(int x,int z) {
        int count=2+Math.floorMod(seed>>>8,4);
        int slot=x+2;
        if(slot>=0 && slot<count && (z==-4 || z==-3)) {
            put(1,CityContent.BED.get().defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH)
                .setValue(BedBlock.PART,z==-4 ? BedPart.HEAD : BedPart.FOOT));
        }
        if(sample==null && slot>=0 && slot<count && z==-2) worker();
        if(x==-4 && z>=-2 && z<-2+count) put(1,CityContent.SORTER.get());
        if(x==4 && z==-2) cabinet("camp");
        if(x==3 && z>=0 && z<=2) put(0,GlowJuice.BLOCK.get());
        if(Math.abs(x)==3 && z==-1) {
            put(0,OCHRE_FROGLIGHT);
            vine(4,false,true);
            vine(3,true,true);
        }
    }

    private void unfinished(int x,int z,Random rng) {
        // Leave veins in the original rock. The work face has three unfinished benches.
        if (x>=5) {
            for(int y=1;y<=Math.min(8,(x-3)/2);y++) put(y,STONE);
        } else if (Math.abs(z)==4 && x<=2) {
            put(0,STONE_BRICKS);
            if (x%3!=0) put(1,STONE_BRICK_SLAB);
        } else if (x<-4 && Math.abs(z)<17) {
            int u=Math.floorMod(x+20,8),v=Math.floorMod(z+16,8);
            if ((u==0 || v==0) && !(u==0 && v==4)) {
                int height=u==0 && v==0 ? 4+rng.nextInt(5) : 1+rng.nextInt(3);
                for(int y=1;y<=height;y++) put(y,rng.nextInt(5)==0?CRACKED_STONE_BRICKS:STONE_BRICKS);
            }
        } else if (rng.nextInt(55)==0) put(1,GRAVEL);
        // A few surviving work lights mark the channel and the face of the quarry.
        if ((x==-2 || x==4) && Math.floorMod(z,8)==0) {
            for(int y=10;y>=5;y--) vine(y,y==5,y==5 || y==9);
        }
    }

    void tunnel(int x,int z,int[] q) {
        boolean alongX=q[1]==q[3];
        int cross=Math.abs(alongX ? z-q[1] : x-q[0]);
        int along=alongX ? x : z;
        int start=alongX ? q[0] : q[1], end=alongX ? q[2] : q[3];
        int distance=Math.abs(along-start);
        boolean narrow=kind==DigKind.MINE_BRANCH || kind==DigKind.MINE_STAIRS;
        int width=narrow ? 1 : 2;
        if(cross>width || along<Math.min(start,end) || along>Math.max(start,end)) return;
        int h=narrow ? 3:4;
        boolean slopeX=Math.abs(q[7]-q[5])<270;
        int delta=slopeX ? q[6]-q[4] : q[7]-q[5];
        int run=slopeX ? x-q[4] : z-q[5];
        double fraction=delta==0 ? 0 : Math.clamp((Math.abs(run)-110.0)/(Math.abs(delta)-220),0,1);
        int floor=q[8]+(int)Math.round((q[9]-q[8])*fraction);
        if(kind==DigKind.MINE_STAIRS) floor-=Math.min(8,Math.max(0,distance-3));
        pos.set(x,floor,z);
        int y=floor-origin.getY();
        var rng=new Random(seed ^ x*341873128712L ^ z*132897987541L);
        boolean link=kind.passage();
        // Only the two outer ends touch a city. The inside ends meet at a bend.
        boolean gate=link && alongX && ((along==start && q[1]==q[5] && Math.abs(start-q[4])<100)
            || (along==end && q[3]==q[7] && Math.abs(end-q[6])<100));
        boolean frame=gate || distance%7==3 && (kind==DigKind.PASSAGE || kind==DigKind.MINE || rng.nextInt(5)!=0);
        Block floorBlock=rng.nextInt(5)==0 ? GRAVEL : STONE;
        // Paint the bend as a landing so either segment can be generated last.
        boolean landing=distance<=width || Math.abs(along-end)<=width;
        put(y,link && (cross==0 || landing) ? YELLOW_TERRACOTTA : floorBlock);
        if(kind==DigKind.MINE_STAIRS && distance>=3 && distance<11)
            put(y,STONE_BRICK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
        for(int j=1;j<=h;j++) {
            if(gate && cross==width) put(y+j,j==2 ? OCHRE_FROGLIGHT : CHISELED_STONE_BRICKS);
            else if(frame && (j==h || cross==width)) put(y+j,j==h?STONE_BRICKS:POLISHED_ANDESITE);
            else put(y+j,CAVE_AIR);
        }
        if((kind==DigKind.PASSAGE || kind==DigKind.WORN_PASSAGE) && cross==1 && !landing && distance%14==10)
            put(y,OCHRE_FROGLIGHT);
        if(frame && cross==0 && kind!=DigKind.BLOCKED_PASSAGE && distance%(kind==DigKind.WORN_PASSAGE ? 35 : 14)==3) vine(y+h-1,true,true);
        if(kind==DigKind.DAMAGED_PASSAGE && distance%79<3 || kind==DigKind.BLOCKED_PASSAGE && distance%13<5)
            for(int j=1;j<=1+rng.nextInt(h);j++) put(y+j,rng.nextBoolean()?COBBLESTONE:GRAVEL);
        if(kind==DigKind.BLOCKED_PASSAGE && rng.nextInt(8)==0) put(y+2,COBWEB);
        if(kind==DigKind.MINE && along==end && z==q[1]+width) {
            put(y+1,CityContent.CABINET.get());
            if(sample!=null) sample.loot(pos.immutable(),"mine");
            else stock(level,pos.immutable(),"mine",seed);
        }
    }
}
