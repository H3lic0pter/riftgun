package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.scorched.CityContent;
import dev.riftgun.scorched.Residents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
//? if >=1.21.11 {
/*import net.minecraft.world.entity.animal.golem.IronGolem;
*///?} else {
import net.minecraft.world.entity.animal.IronGolem;
//?}
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import static net.minecraft.world.level.block.Blocks.*;

final class StoneCity {
    final WorldGenLevel level;
    final BoundingBox bounds;
    final BlockPos origin;
    final ChamberPlan p;
    final CityPlan city;
    final Block stone, trim;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    StoneCity(WorldGenLevel level, BoundingBox bounds, BlockPos origin, ChamberPlan plan) {
        this.level = level;
        this.bounds = bounds;
        this.origin = origin;
        p = plan;
        city = p.city;
        int style = origin.getY() < -24 ? 1 : Math.floorMod(plan.seed, 5);
        stone = new Block[]{STONE_BRICKS, DEEPSLATE_BRICKS, STONE, STONE_BRICKS, TUFF_BRICKS}[style];
        trim = new Block[]{POLISHED_ANDESITE, POLISHED_DEEPSLATE, SMOOTH_SANDSTONE, RED_SANDSTONE, POLISHED_TUFF}[style];
    }

    ScorchedPieces sample;
    CityFinishes finishes;

    void put(int x, int y, int z, Block b) { put(x,y,z,b.defaultBlockState()); }
    void put(int x, int y, int z, BlockState state) {
        cursor.set(origin.getX()+x,origin.getY()+y,origin.getZ()+z);
        if (!bounds.isInside(cursor)) return;
        if (sample!=null) {
            sample.put(cursor.immutable(),state);
            return;
        }
        level.setBlock(cursor,state,Block.UPDATE_CLIENTS);
        if (state.is(IRON_BARS) || state.is(STONE_BRICK_WALL) || state.is(CityContent.BED.get()))
            track(cursor,state);
    }

    void track(BlockPos at,BlockState state) {
        if (finishes!=null) finishes.record(at,state);
        else if (!(level instanceof net.minecraft.server.level.ServerLevel) && !state.is(CityContent.BED.get()))
            level.getChunk(at).markPosForPostprocessing(at);
    }

    void pave(int x, int y, int z, int clear) {
        var c = p.column(x,z);
        int ground = c == null ? y : c.floor();
        for (int h = ground; h < y; h++) {
            int bay = Math.floorMod(Math.min(Math.abs(x),Math.abs(z)), 7);
            boolean pier = bay == 0 || h == y-1 || (bay == 1 || bay == 6) && h == y-2;
            put(x,h,z,pier ? trim : stone);
        }
        put(x,y,z,SMOOTH_STONE);
        for (int h = y+1; h <= Math.max(ground+3, y+clear); h++) put(x,h,z,CAVE_AIR);
    }

    private boolean railing(int x, int z) {
        int a=Math.abs(x), b=Math.abs(z);
        // Only break the inner railing at the stairs and the aqueduct.
        return city.street(x,z) && Math.max(a,b)==city.ring-city.half
            && !(z<0 && a<=city.half) && !city.crossing(x,z) && !MarketStairs.exit(city,x,z);
    }

    private BlockState railState(int x, int z, boolean lamp) {
        // Adjacent chunks may not exist yet, so connect using the common plan.
        boolean n=railing(x,z-1), s=railing(x,z+1), e=railing(x+1,z), w=railing(x-1,z);
        var side=lamp ? WallSide.TALL : WallSide.LOW;
        return STONE_BRICK_WALL.defaultBlockState()
            .setValue(BlockStateProperties.NORTH_WALL,n ? side : WallSide.NONE)
            .setValue(BlockStateProperties.SOUTH_WALL,s ? side : WallSide.NONE)
            .setValue(BlockStateProperties.EAST_WALL,e ? side : WallSide.NONE)
            .setValue(BlockStateProperties.WEST_WALL,w ? side : WallSide.NONE)
            .setValue(BlockStateProperties.UP,!(n && s || e && w));
    }

    void build(int surface) {
        int r = city.ring, w = city.half;
        var debris=p.details().debris();
        for (int x = bounds.minX()-origin.getX(); x <= bounds.maxX()-origin.getX(); x++) {
            for (int z = bounds.minZ()-origin.getZ(); z <= bounds.maxZ()-origin.getZ(); z++) {
                int a = Math.abs(x), b = Math.abs(z);
                int y = city.roadHeight(z);
                if (city.crossing(x,z) && !city.street(x,z)) gallery(x,z,y);
                if (city.layout==CityPlan.Layout.TWIN && b==p.pool+1 && z>0 && a==5) {
                    for(int k=0;k<=(p.tiers-1)*p.step+6;k++)
                        put(x,k,z,city.occupied && k%5==2 ? OCHRE_FROGLIGHT : trim);
                }
                if (city.street(x,z)) {
                    pave(x,y,z,4);
                    int along = Math.min(a,b);
                    if (city.occupied && Math.max(a,b)==r && (along%5==0 || along==r))
                        put(x,y,z,OCHRE_FROGLIGHT);
                    if (y>city.roadHeight(z-1)) put(x,y,z,STONE_BRICK_STAIRS.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
                    if (railing(x,z)) {
                        boolean lamp=along%6==3 && city.occupied;
                        put(x,y+1,z,railState(x,z,lamp));
                        if (lamp) {
                            put(x,y+2,z,OCHRE_FROGLIGHT);
                            put(x,y+3,z,STONE_BRICK_SLAB);
                        }
                    }
                }
                if (city.occupied && a==w+1 && z < -p.pool-2 && b<r-w && b%4==0
                        && !city.poolDistrict(x,z,p.pool)) {
                    int h = Math.clamp(b-(r-w-y-1),0,y);
                    for (int k=0;k<=h;k++) put(x,k,z,stone);
                    put(x,h+1,z,OCHRE_FROGLIGHT);
                }
                if (z < -p.pool && b < r-w && (a <= w || b <= p.pool+2 && a<=4)) {
                    int h = Math.clamp(b-(r-w-y-1),0,y);
                    pave(x,h,z,5);
                    if (h>0) put(x,h,z,STONE_BRICK_STAIRS.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
                }
                if (city.street(x,z) && p.state==ChamberPlan.State.ABANDONED && p.sample(x,z,244)<.45) {
                    put(x,y,z,MOSSY_STONE_BRICKS);
                    if (!railing(x,z) && p.sample(x,z,248)<.6) put(x,y+1,z,MOSS_CARPET);
                }
                if (p.state==ChamberPlan.State.ABANDONED && city.street(x,z)
                        && a==r && b>=4 && b<=r/2) {
                    put(x,y-1,z,MOSSY_STONE_BRICKS);
                    put(x,y,z,dev.riftgun.scorched.fluid.GlowJuice.BLOCK.get());
                }
                // Keep the street and its stair transitions walkable.
                if (city.street(x,z) && p.state==ChamberPlan.State.DEAD
                        && y==city.roadHeight(z-1) && p.sample(x,z,244)<.25)
                    put(x,y,z,CRACKED_STONE_BRICKS);
                if (Math.max(a,b)==r+w && debris.contains(new RuinDamage.Point(x,z))) {
                    if (w>1 && p.sample(x,z,862)<.35) {
                        Direction facing=a>b ? (x>0 ? Direction.EAST : Direction.WEST)
                            : (z>0 ? Direction.SOUTH : Direction.NORTH);
                        put(x,y+1,z,STONE_BRICK_STAIRS.defaultBlockState()
                            .setValue(BlockStateProperties.HORIZONTAL_FACING,facing));
                    } else put(x,y+1,z,p.sample(x,z,863)<.5 ? COBBLESTONE_SLAB : STONE_BRICK_SLAB);
                }
                if (a<=3 && z < -r-w && z > -r-4) {
                    pave(x,y,z,4);
                    if (a==3) put(x,y+1,z,STONE_BRICK_WALL.defaultBlockState()
                        .setValue(BlockStateProperties.NORTH_WALL,WallSide.LOW)
                        .setValue(BlockStateProperties.SOUTH_WALL,z < -r-w-1 ? WallSide.LOW : WallSide.NONE)
                        .setValue(BlockStateProperties.UP,z == -r-w-1));
                }
            }
        }
        new PoolMarket(this).build();
        new MarketStairs(this).build();
        if (city.occupied) put(3,1,-p.pool-2,BELL);
        var cabinets=p.details().cabinets();
        for (var site : city.plots) {
            if (!bounds.intersects(origin.getX()+site.x()-7,origin.getZ()+site.z()-7,
                    origin.getX()+site.x()+7,origin.getZ()+site.z()+7)) continue;
            plot(site,cabinets);
        }
        if (city.occupied) {
            int y=city.deck;
            int n = city.declining ? (city.damagedGuard ? 1 : 0) : 1+p.size.ordinal();
            if (city.declining && n==0) spawn(5,y+1,-r,1);
            for(int i=0;i<n;i++) {
                // Leave both the shaft landing and the central flight open.
                int guardX = i==0 ? -6 : i==1 ? 6 : -12;
                spawn(guardX,y+1,-r,0);
                spawn(guardX+1,y+1,-r,1);
            }
        }
        shaft(surface);
    }

    private void gallery(int x,int z,int y) {
        // Suspended spans retain the channels below. Clear any intersecting vines.
        int offset=Math.abs(Math.abs(x)-city.bridge);
        boolean canyon=city.layout==CityPlan.Layout.CANYON;
        var c=p.column(x,z);
        int ground=c==null ? 0 : c.floor();
        if (canyon && Math.abs(z)>p.pool+2) ground=0;
        if (canyon && Math.abs(z)<=p.pool+2) {
            int lip=Math.max(0,Math.abs(z)-p.pool+1);
            for(int k=2;k<y-lip;k++) put(x,k,z,CAVE_AIR);
            for(int k=y-lip;k<y;k++) put(x,k,z,trim);
        } else if (!canyon && Math.abs(x)==city.pier+city.pierRadius+1 && Math.abs(z)==city.pier)
            for(int k=0;k<y;k++) put(x,k,z,trim);
        put(x,y,z,city.occupied && (Math.abs(x)+Math.abs(z))%5==0 ? OCHRE_FROGLIGHT : stone);
        for(int k=y+1;k<=Math.max(y+4,ground+2);k++) put(x,k,z,CAVE_AIR);
        if (canyon && offset==1) put(x,y+1,z,STONE_BRICK_WALL.defaultBlockState()
            .setValue(BlockStateProperties.NORTH_WALL,WallSide.LOW)
            .setValue(BlockStateProperties.SOUTH_WALL,WallSide.LOW)
            .setValue(BlockStateProperties.UP,false));
    }

    void spawn(int x, int y, int z, int kind) {
        if (sample!=null) return;
        var pos=origin.offset(x,y,z);
        if (!bounds.isInside(pos) || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) return;
        Mob mob=switch(kind) {
            case 0 -> new IronGolem(EntityType.IRON_GOLEM,level.getLevel());
            //? if >=1.21.11 {
            /*case 1 -> new net.minecraft.world.entity.animal.feline.Cat(EntityType.CAT,level.getLevel());
            *///?} else {
            case 1 -> new net.minecraft.world.entity.animal.Cat(EntityType.CAT,level.getLevel());
            //?}
            default -> Residents.create(level.getLevel(),kind==3);
        };
        mob.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        if (kind==0 && city.damagedGuard)
            mob.setHealth(mob.getMaxHealth()*(float)(.3+.3*p.sample(0,0,707)));
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
    }

    void plot(CityPlan.Plot site,CabinetPlan cabinets) {
        boolean vault=cabinets.vaults().contains(site);
        building(site,vault);
        var custom=Decorations.plot(this,site,vault);
        if (custom==null) furnish(site);
        else custom.apply(site);
        salvage(site,cabinets,custom);
    }

    private void salvage(CityPlan.Plot site,CabinetPlan cabinets,Decorations custom) {
        int y=city.roadHeight(site.z())+1;
        if (!city.occupied && site.use()==CityPlan.Use.HOUSE) {
            if (p.state==ChamberPlan.State.ABANDONED) {
                put(site.x(-1,3),y-1,site.z(-1,3),MOSS_BLOCK);
                put(site.x(-1,3),y,site.z(-1,3),MOSS_CARPET);
                if (p.sample(site.x(),site.z(),181)<.45) put(site.x(-1,5),y+1,site.z(-1,5),COBWEB);
                if (p.sample(site.x(),site.z(),183)<.14) {
                    // Recess the remnant so the liquid cannot flood the street.
                    put(site.x(0,3),y-1,site.z(0,3),dev.riftgun.scorched.fluid.GlowJuice.BLOCK.get());
                    put(site.x(0,3),y-2,site.z(0,3),STONE_BRICKS);
                }
            } else if (p.sample(site.x(),site.z(),182)<.15) {
                put(site.x(-1,3),y,site.z(-1,3),BONE_BLOCK);
            }
        }
        boolean vault=cabinets.vaults().contains(site);
        if (!vault && !cabinets.ordinary().contains(site)) return;
        if (!city.occupied)
            put(site.x(),y-1,site.z(),vault ? EXPOSED_CUT_COPPER : CHISELED_STONE_BRICKS);
        if (custom!=null) {
            custom.rewards(site,cabinets,vault);
            return;
        }
        int depth=site.use()==CityPlan.Use.WATER ? 4 : 2;
        int x=site.x(1,depth),z=site.z(1,depth);
        if (!city.occupied) {
            // Clear left-over rubble, including unsupported stones above the cabinet.
            for (int k=1;k<=2;k++) put(x,y+k,z,CAVE_AIR);
        }
        String table=city.occupied ? "household" : p.state==ChamberPlan.State.DEAD ? "foundry"
            : site.equals(cabinets.ordinary().getFirst()) ? "overgrown_cache" : "overgrown";
        if (vault) {
            table=site.use()==CityPlan.Use.WATER && site.equals(cabinets.vaults().getFirst()) ? "vault_water" : "vault";
            cage(site.x(-1,3),y,site.z(-1,3));
        }
        var pos=origin.offset(x,y,z);
        if (!bounds.isInside(pos)) return;
        put(x,y,z,CityContent.cabinet(vault));
        Ruins.stock(level,pos,table,p.seed);
    }

    void cage(int sx,int y,int sz) {
        put(sx,y,sz,SPAWNER);
        if (bounds.isInside(cursor) && level.getBlockEntity(cursor.immutable()) instanceof
                net.minecraft.world.level.block.entity.SpawnerBlockEntity cage) {
            double roll=p.sample(sx,sz,184);
            cage.setEntityId(roll<.40 ? EntityType.HUSK : roll<.75 ? EntityType.SKELETON :
                roll<.90 ? EntityType.SPIDER : EntityType.ZOMBIE,net.minecraft.util.RandomSource.create(p.seed^cursor.asLong()));
        }
    }

    void furnish(CityPlan.Plot s) {
        int y=city.roadHeight(s.z())+1;
        if (s.use()==CityPlan.Use.HOUSE) {
            if (city.declining && city.home(s.index())!=CityPlan.Home.LIVED_IN) return;
            var facing=s.dx()==1 ? Direction.EAST : s.dx()==-1 ? Direction.WEST : s.dz()==1 ? Direction.SOUTH : Direction.NORTH;
            for (int u : new int[]{-1,1}) {
                if (!city.occupied && p.sample(s.x(),u,24)<.6) continue;
                for(int v=4;v<=5;v++) put(s.x(u,v),y,s.z(u,v),CityContent.BED.get().defaultBlockState()
                    .setValue(BedBlock.PART,v==5 ? BedPart.HEAD : BedPart.FOOT).setValue(BedBlock.FACING,facing));
                int person=s.index()+(u==1 ? city.livedIn : 0);
                if (person<city.people && !city.market.moved(person)) spawn(s.x(u,2),y,s.z(u,2),person%7==5 ? 3 : 2);
            }
            return;
        }
        // Keep job sites in the surviving block so workers stay near their beds.
        if (city.declining && s.index()>=city.homes+3) return;
        if (s.use()==CityPlan.Use.WATER) {
            for (int u:new int[]{-2,2}) {
                put(s.x(u,4),y,s.z(u,4),CUT_COPPER);
                put(s.x(u,4),y+1,s.z(u,4),BLUE_GLAZED_TERRACOTTA);
                put(s.x(u,4),y+2,s.z(u,4),COPPER_GRATE);
                if (city.occupied) put(s.x(u,5),y+2,s.z(u,5),OCHRE_FROGLIGHT);
            }
            put(s.x(-1,4),y,s.z(-1,4),CAULDRON);
            if (p.state==ChamberPlan.State.THRIVING)
                put(s.x(0,4),y,s.z(0,4),CityContent.WATER_DESK.get());
            return;
        }
        if (s.use()==CityPlan.Use.STORE && city.occupied && (city.declining || p.size==ChamberPlan.Size.SMALL)) {
            put(s.x(-2,4),y,s.z(-2,4),STONECUTTER);
            put(s.x(2,4),y,s.z(2,4),BLAST_FURNACE);
            return;
        }
        if (s.use()==CityPlan.Use.FARM) {
            if (city.occupied || p.state==ChamberPlan.State.DEAD && p.sample(s.x(),s.z(),191)<.45)
                put(s.x(-1,1),y,s.z(-1,1),CityContent.PRESS.get());
            for(int u:new int[]{-2,2}) for(int v=1;v<=5;v++) {
                int x=s.x(u,v),z=s.z(u,v);
                put(x,y,z,CityContent.FARM.get());
                put(x,y+2,z,trim);
                if (p.state!=ChamberPlan.State.DEAD) put(x,y+1,z,CAVE_VINES.defaultBlockState()
                    .setValue(BlockStateProperties.AGE_25,25).setValue(BlockStateProperties.BERRIES,true));
            }
            return;
        }
        Block job=switch(s.use()) {
            case MASON -> STONECUTTER;
            case FORGE -> BLAST_FURNACE;
            case MINE -> CityContent.SORTER.get();
            default -> null;
        };
        if (job!=null) for(int u=-2;u<=2;u+=2) put(s.x(u,4),y,s.z(u,4),job);
    }

    void rubble(int x,int y,int z,int height) {
        for(int k=1;k<=height;k++) {
            double roll=p.sample(x,z,870+k);
            Block block=p.state==ChamberPlan.State.DEAD
                ? roll<.4 ? COBBLESTONE : roll<.7 ? CRACKED_STONE_BRICKS : roll<.85 ? GRAVEL : TUFF
                : roll<.4 ? MOSSY_COBBLESTONE : roll<.7 ? MOSSY_STONE_BRICKS : roll<.85 ? MOSS_BLOCK : COBBLESTONE;
            put(x,y+k,z,block);
        }
    }

    void building(CityPlan.Plot site,boolean vault) {
        int y = city.roadHeight(site.z());
        boolean dead=p.state==ChamberPlan.State.DEAD;
        boolean home = site.use()==CityPlan.Use.HOUSE;
        var condition=city.declining && home ? city.home(site.index()) : CityPlan.Home.LIVED_IN;
        boolean maintained=condition==CityPlan.Home.LIVED_IN;
        boolean open = switch(site.use()) { case FARM, MARKET, SHRINE -> true; default -> false; };
        int h = open ? 6 : home ? 4 + site.index()%2 : 5;
        int w = home && site.index()%3==0 ? 2 : 3;
        var ruin=city.occupied ? null : new RuinDamage(p,site.x(),site.z(),w,6,false,vault);
        for (int u=-w;u<=w;u++) for (int v=0;v<=6;v++) {
            int x=site.x(u,v), z=site.z(u,v);
            if (!bounds.isInside(origin.offset(x,y,z))) continue;
            int a=Math.abs(u);
            pave(x,y,z,h+1);
            double damage=p.sample(x,z,108);
            boolean corner=a==w && (v==0 || v==6);
            boolean edge=a==w || v==0 || v==6;
            boolean collapsed=condition==CityPlan.Home.COLLAPSED && (v>=3 || damage<.22);
            if (collapsed) {
                for (int k=1;k<=1+(int)(p.sample(x,z,81)*3);k++) put(x,y+k,z,k==1 ? COBBLESTONE : CRACKED_STONE_BRICKS);
                continue;
            }
            if (ruin!=null && ruin.column(u,v)>=0) {
                rubble(x,y,z,ruin.column(u,v));
                continue;
            }
            for (int k=1;k<h;k++) {
                if (corner || v==0 && a==2) put(x,y+k,z,k==h-1 ? CHISELED_STONE_BRICKS : trim);
                else if (edge && !open && !(v==0 && (a==0 && k<=3 || a==1 && k<=2))) {
                    put(x,y+k,z,k==2 && (v==3 || v==6 && a==0) ? IRON_BARS : stone);
                } else if (v==0 && k==h-1 && (a!=0 || h>4)) put(x,y+k,z,stone);
            }
            put(x,y+h,z,edge ? trim : stone);
            if (ruin!=null && edge && !open && v>0 && !corner && damage<.18)
                put(x,y+1,z,dead ? CRACKED_STONE_BRICKS : MOSSY_STONE_BRICKS);
            if (vault && v==0 && a==2) {
                put(x,y+2,z,WEATHERED_CUT_COPPER);
                put(x,y+3,z,CHISELED_STONE_BRICKS);
            }
            if (corner || edge && (v+u)%3==0) put(x,y+h+1,z,STONE_BRICK_SLAB);
            if (v==0 && a==0) put(x,y+h,z,CHISELED_STONE_BRICKS);
            if (condition==CityPlan.Home.WORN && edge && v>0 && damage<.40) {
                put(x,y+1,z,MOSSY_STONE_BRICKS);
                put(x,y+2,z,damage<.12 ? CAVE_AIR : CRACKED_STONE_BRICKS);
                if (damage<.15) put(x,y+h,z,CAVE_AIR);
            }
            if (city.occupied && maintained) {
                if (v==0 && a==2) put(x,y+2,z,OCHRE_FROGLIGHT);
                if (v==3 && a==0) put(x,y+h,z,OCHRE_FROGLIGHT);
                if (!home && v==5 && a==0) put(x,y,z,OCHRE_FROGLIGHT);
            }
            if (v==0 && a==2 && p.state!=ChamberPlan.State.DEAD) {
                put(x,y+h+1,z,trim);
                if (site.index()%2==0) put(x,y+h+2,z,STONE_BRICK_SLAB);
            }
            if (p.state==ChamberPlan.State.ABANDONED && damage>.6) put(x,y+h+1,z,MOSS_CARPET);
            if (u==0 && v==4 && maintained && p.state!=ChamberPlan.State.DEAD)
                put(x,y+h-1,z,CAVE_VINES.defaultBlockState().setValue(BlockStateProperties.BERRIES,true)
                    .setValue(BlockStateProperties.AGE_25,25));
            if (p.state==ChamberPlan.State.ABANDONED && !edge && u!=0 && !(u==1 && (v==2 || v==4)) && damage>.65) {
                for(int k=1;k<h-1;k++) put(x,y+h-k,z,CAVE_VINES_PLANT.defaultBlockState()
                    .setValue(BlockStateProperties.BERRIES,k%2==0));
                put(x,y+2,z,CAVE_VINES.defaultBlockState().setValue(BlockStateProperties.BERRIES,true)
                    .setValue(BlockStateProperties.AGE_25,25));
            }
            if (site.use()==CityPlan.Use.SHRINE && !(!city.occupied && u==0 && v==1) && Math.max(a,Math.abs(v-3))==2) put(x,y+1,z,CHISELED_STONE_BRICKS);
            if (site.use()==CityPlan.Use.MARKET && a==2 && v>=2 && v<=4) put(x,y+1,z,SMOOTH_STONE_SLAB);
            if (v==5 && u==-1 && !home) put(x,y+1,z,FLOWER_POT);
        }
    }

    // A landing at the south edge joins each full turn. Four cardinal corners stay level.
    private void shaft(int surface) {
        int z0=-city.ring-7, base=city.deck;
        if (!bounds.intersects(origin.getX()-3,origin.getZ()+z0-3,origin.getX()+3,origin.getZ()+z0+14)) return;
        int top=base+12*Math.max(1,(surface-base+11)/12);
        for(int x=-3;x<=3;x++) for(int z=-3;z<=3;z++) {
            // z is local to the spiral. All writes must use the same offset as its gate.
            int shaftZ = z0 + z;
            int d=Math.max(Math.abs(x),Math.abs(z));
            for (int k=0;k<base;k++) put(x,k,shaftZ,stone);
            for(int y=base;y<=top+4;y++) {
                boolean door=z==3 && x==0 && (y>base && y<=base+2 || y>top && y<=top+3);
                Block b=y==base || y==top+4 || !door && (d==3 || d<2) ? stone : CAVE_AIR;
                if (p.state!=ChamberPlan.State.DEAD && d==1 && (x==0 || z==0) && (y-base)%5==3) b=OCHRE_FROGLIGHT;
                if (p.state!=ChamberPlan.State.DEAD && d==3 && z==3 && Math.abs(x)==2 && (y==base+2 || y==top+2))
                    b=OCHRE_FROGLIGHT;
                if (y==top && z==3) b=trim;
                put(x,y,shaftZ,b);
            }
            if(d!=2) continue;
            int side=z==2 ? 0 : x==2 ? 1 : z==-2 ? 2 : 3;
            int t=new int[]{x,-z,-x,z}[side];
            int index=Math.floorMod(side*4+t,16);
            boolean landing=Math.abs(t)==2;
            int rise=index-(index+2)/4;
            var facing=new Direction[]{Direction.EAST,Direction.NORTH,Direction.WEST,Direction.SOUTH}[side];
            for (int h=base+rise;h<=top;h+=12) {
                put(x,h,shaftZ,landing || h==base ? SMOOTH_STONE.defaultBlockState() : STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING,facing));
            }
            if (index==0) {
                for(int i=1;i<=top-surface;i++) {
                    for(int u=-1;u<=1;u++) {
                        put(u,top-i+1,z0+3+i,STONE_BRICK_STAIRS.defaultBlockState()
                            .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
                        for(int j=0;j<top-surface-i+1;j++) put(u,surface+j,z0+3+i,stone);
                        for(int j=2;j<=4;j++) put(u,top-i+j,z0+3+i,CAVE_AIR);
                    }
                }
            }
        }
        if(city.occupied) {
            for (int k=1;k<=2;k++) put(0,base+k,z0+3,IRON_DOOR.defaultBlockState()
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,k==1 ?
                    net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER :
                    net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
            for (int sign:new int[]{-1,1}) put(1,base+2,z0+3+sign,STONE_BUTTON.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING,sign>0 ? Direction.SOUTH : Direction.NORTH));
        } else for (int x=-1;x<=1;x++) put(x,top+1,z0+3,GRAVEL);
    }
}
