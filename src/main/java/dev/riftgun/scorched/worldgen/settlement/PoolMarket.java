package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.scorched.CityContent;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static net.minecraft.world.level.block.Blocks.*;

/** Low, open-fronted stone shops. Their two-block promenade meets the foot of the north stairs. */
final class PoolMarket {
    private final StoneCity city;
    private final ChamberPlan p;

    PoolMarket(StoneCity city) {
        this.city=city;
        p=city.p;
    }

    void build() {
        int r=p.pool;
        for(int side:new int[]{-1,1}) {
            for(int lane=1;lane<=2;lane++) {
                for(int i=side<0 ? 1 : 0;i<=r+2;i++) path(side*i,-r-lane);
                for(int z=-r;z<=r;z++) {
                    int x=side*(r+lane);
                    if(z==0) {
                        // Clear the channel with a half-step instead of replacing its fluid.
                        city.put(x,1,z,STONE_BRICK_SLAB);
                        for(int h=2;h<=3;h++) city.put(x,h,z,CAVE_AIR);
                    } else path(x,z);
                }
            }
        }
        for(var shop:p.city.shops) {
            int x=city.origin.getX(),z=city.origin.getZ();
            if(!city.bounds.intersects(x+Math.min(0,shop.x())-10,z+Math.min(0,shop.z())-8,
                    x+Math.max(0,shop.x())+10,z+Math.max(0,shop.z())+8)) continue;
            int[] ground=shop.groundProfile(p);
            approach(shop,ground);
            buildShop(shop,ground[ground.length-1]);
            for(var stall:p.city.stalls) if(stall.onLane(shop))
                buildShop(stall,ground[Math.abs(stall.z())]);
        }
    }

    void buildShop(CityPlan.Shop shop,int base) {
        int x=city.origin.getX()+shop.x(),z=city.origin.getZ()+shop.z();
        int beds=city.city.market.beds(shop);
        int reach=shop.depth()+(beds>0 ? MarketPlan.DEPTH : 0);
        if(!city.bounds.intersects(x-reach,z-reach,x+reach,z+reach)) return;
        var ruin=p.city.occupied ? null : new RuinDamage(p,shop.x(),shop.z(),shop.half(),shop.depth(),true,false);
        for(int u=-shop.half();u<=shop.half();u++)
            for(int v=0;v<=shop.depth();v++) stall(shop,u,v,base,ruin);
        if (city.sample==null) Decorations.shop(city,shop,base,ruin);
        if (beds>0) quarters(shop,base,beds);
    }

    static Direction back(CityPlan.Shop s) {
        return s.dx()>0 ? Direction.EAST : s.dx()<0 ? Direction.WEST : s.dz()>0 ? Direction.SOUTH : Direction.NORTH;
    }

    static Direction across(CityPlan.Shop s) {
        return s.dz()>0 ? Direction.EAST : s.dz()<0 ? Direction.WEST : s.dx()>0 ? Direction.SOUTH : Direction.NORTH;
    }

    private void quarters(CityPlan.Shop s,int base,int beds) {
        var back=back(s);
        for (int u=-2;u<=2;u++) for (int v=1;v<=MarketPlan.DEPTH;v++) {
            int x=s.x(u,s.depth()+v),z=s.z(u,s.depth()+v);
            if (!city.bounds.isInside(city.origin.offset(x,base,z))) continue;
            city.pave(x,base,z,5);
            boolean wall=Math.abs(u)==2 || v==MarketPlan.DEPTH;
            if (wall) for (int h=1;h<=3;h++) {
                boolean window=h==2 && (v==2 || v==MarketPlan.DEPTH && u==0);
                city.put(x,base+h,z,window ? IRON_BARS : h==3 ? city.trim : city.stone);
            }
            city.put(x,base+4,z,wall ? city.trim : u==0 && v==2 ? OCHRE_FROGLIGHT : city.stone);
        }
        // Clearing the head space after placing the foot invalidates the foot on a live level.
        for (int u:new int[]{-1,1}) for (int v=2;v<=3;v++) {
            int x=s.x(u,s.depth()+v),z=s.z(u,s.depth()+v);
            if (beds==1 && u==1) {
                if (v==3) {
                    city.put(x,base+1,z,city.trim);
                    city.put(x,base+2,z,POTTED_FERN);
                }
                continue;
            }
            city.put(x,base+1,z,CityContent.BED.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING,back)
                .setValue(BlockStateProperties.BED_PART,v==3 ?
                    net.minecraft.world.level.block.state.properties.BedPart.HEAD :
                    net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        }
        for (int u=-1;u<=1;u++) {
            int x=s.x(u,s.depth()), z=s.z(u,s.depth());
            boolean passage=u==s.passage();
            boolean lowWindow=s.use()==CityPlan.Use.MARKET || s.use()==CityPlan.Use.STORE;
            var jamb=s.use()==CityPlan.Use.MASON || s.use()==CityPlan.Use.FARM && s.dx()==0 ? city.trim : city.stone;
            city.put(x,base+1,z,passage ? CAVE_AIR : jamb);
            city.put(x,base+2,z,passage ? CAVE_AIR : lowWindow ? IRON_BARS : jamb);
        }
        for (int i=0;i<beds;i++)
            city.spawn(s.x(0,s.depth()+1+i),base+1,s.z(0,s.depth()+1+i),2);
    }

    private void approach(CityPlan.Shop shop,int[] ground) {
        int side=Integer.signum(shop.x()), bank=shop.dz();
        int stop=Math.abs(shop.z());
        for(int i=p.pool+3;i<Math.abs(shop.x());i++) path(side*i,bank*2);
        for(int b=2;b<stop;b++) {
            int y=ground[b];
            for(int u=-1;u<=1;u++) {
                int x=shop.x()+u,z=bank*b;
                if(!city.bounds.isInside(city.origin.offset(x,y,z))) continue;
                city.pave(x,y,z,3);
                if(y>ground[b-1]) city.put(x,y,z,STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING,bank<0 ? Direction.NORTH : Direction.SOUTH));
                else if(u!=0 && p.city.occupied && b%5==2) city.put(x,y,z,OCHRE_FROGLIGHT);
            }
        }
    }

    private void path(int x,int z) {
        if(!city.bounds.isInside(city.origin.offset(x,0,z))) return;
        if(p.state==ChamberPlan.State.ABANDONED && Math.hypot(x,z)<p.pool+4) return;
        city.pave(x,0,z,3);
        int n=Math.abs(x)+Math.abs(z);
        if(p.city.occupied && n%6==0) city.put(x,0,z,OCHRE_FROGLIGHT);
        else if(n%2==0) city.put(x,0,z,p.city.occupied ? city.trim : MOSSY_STONE_BRICKS);
    }

    private void berries(int x,int base,int z) {
        city.put(x,base+1,z,CityContent.FARM.get());
        city.put(x,base+3,z,city.trim);
        city.put(x,base+2,z,CAVE_VINES.defaultBlockState().setValue(BlockStateProperties.AGE_25,25)
            .setValue(BlockStateProperties.BERRIES,true));
    }

    private void stall(CityPlan.Shop s,int u,int v,int base,RuinDamage ruin) {
        int x=s.x(u,v), z=s.z(u,v);
        if(!city.bounds.isInside(city.origin.offset(x,0,z))) return;
        boolean side=Math.abs(u)==s.half(), end=v==s.depth();
        int h=s.half()==1 || s.use()==CityPlan.Use.MARKET || s.use()==CityPlan.Use.STORE ? 4 : 5;
        boolean dead=p.state==ChamberPlan.State.DEAD;
        boolean active=p.city.occupied && (!p.city.declining || s.use()==CityPlan.Use.MINE);
        double wear=p.sample(x,z,850);
        city.pave(x,base,z,h+2);
        if(ruin!=null && ruin.column(u,v)>=0) {
            city.rubble(x,base,z,ruin.column(u,v));
            return;
        }
        Block brick=active ? city.stone : dead ? CRACKED_STONE_BRICKS : MOSSY_STONE_BRICKS;
        if(side && (v==0 || end)) {
            for(int y=1;y<h;y++) city.put(x,base+y,z,y==1 || y==h-1 ? CHISELED_STONE_BRICKS : city.trim);
        } else if(end) {
            for(int y=1;y<h;y++) city.put(x,base+y,z,brick);
            if(active) {
                city.put(x,base+2,z,IRON_BARS);
                if(h>4) city.put(x,base+3,z,IRON_BARS);
            }
        } else if(side || v==0) {
            city.put(x,base+h-1,z,city.trim);
        }
        city.put(x,base+h,z,side || end || v==0 ? city.trim : brick);
        if(!side && v>0 && !end) {
            if(active && s.use()==CityPlan.Use.FARM) {
                city.put(x,base+h+1,z,MOSS_BLOCK);
                if(u!=0 && v%2==1) city.put(x,base+h+2,z,FERN);
            } else city.put(x,base+h+1,z,STONE_BRICK_SLAB);
        }
        if(!active) {
            if(!dead && wear>.55 && v>0 && !end && !side) city.put(x,base+1,z,MOSS_CARPET);
            return;
        }
        if(u==0 && v==1) city.put(x,base+h,z,OCHRE_FROGLIGHT);
        if(v==0 && !side && u==0)
            city.put(x,base+h-1,z,switch(s.use()) {
                case FARM -> GREEN_TERRACOTTA;
                case STORE -> RED_TERRACOTTA;
                case MINE -> CYAN_TERRACOTTA;
                case MASON -> POLISHED_ANDESITE;
                case FORGE -> ORANGE_TERRACOTTA;
                default -> CHISELED_STONE_BRICKS;
            });
        if(v==1 && Math.abs(u)==1 && !side && s.depth()>2)
            city.put(x,base+h-1,z,CAVE_VINES.defaultBlockState().setValue(BlockStateProperties.AGE_25,25)
                .setValue(BlockStateProperties.BERRIES,true));
        // Keep both aisles around the press open. Each table needs a supported mature vine.
        boolean farm=s.dx()==0 && s.use()==CityPlan.Use.FARM;
        if (farm && s.half()==1 && !end) {
            if (side) berries(x,base,z);
            else if (v==1) city.put(x,base+1,z,CityContent.PRESS.get());
            return;
        }
        if (farm && v>0 && !end) {
            if (side && v>=2) {
                berries(x,base,z);
            } else if (u==0 && v==s.depth()/2) city.put(x,base+1,z,CityContent.PRESS.get());
            if (!side || v!=1) return;
        }
        if(v==s.depth()/2 && city.city.market.beds(s)>0) {
            // In live-in shops the workbench and cabinet flank the walkway.
            if (u==-s.half()) {
                var station=switch(s.use()) {
                    case MINE -> CityContent.SORTER.get();
                    case MASON -> STONECUTTER;
                    case FORGE -> BLAST_FURNACE;
                    default -> AIR;
                };
                if (station!=AIR) {
                    var state=station.defaultBlockState();
                    if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
                        state=state.setValue(BlockStateProperties.HORIZONTAL_FACING,
                            s.dx()!=0 ? back(s) : back(s).getOpposite());
                    city.put(x,base+1,z,state);
                }
            }
            return;
        }
        if(v==s.depth()/2 && (!side || s.use()==CityPlan.Use.MASON)) {
            var counter=switch(s.use()) {
                case STORE -> AIR;
                case FARM -> u==0 ? CityContent.FARM.get() : AIR;
                case MASON -> u==0 ? STONECUTTER : SMOOTH_STONE_SLAB;
                case MINE -> u==0 ? CityContent.SORTER.get() : SMOOTH_STONE_SLAB;
                case FORGE -> u==0 ? BLAST_FURNACE : SMOOTH_STONE_SLAB;
                default -> SMOOTH_STONE_SLAB;
            };
            if (counter!=AIR) {
                var state=counter.defaultBlockState();
                if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
                    state=state.setValue(BlockStateProperties.HORIZONTAL_FACING,back(s).getOpposite());
                city.put(x,base+1,z,state);
            }
            if(!side && (s.use()==CityPlan.Use.FARM || u!=0))
                city.put(x,base+h-1,z,CAVE_VINES.defaultBlockState().setValue(BlockStateProperties.AGE_25,25)
                    .setValue(BlockStateProperties.BERRIES,true));
        }
        if(side && v==1 && s.half()>1 && !(s.use()==CityPlan.Use.MASON && s.depth()==2)) {
            city.put(x,base+1,z,city.stone);
            city.put(x,base+2,z,s.use()==CityPlan.Use.FARM ? POTTED_FERN : FLOWER_POT);
        }
    }
}
