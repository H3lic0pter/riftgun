package dev.riftgun.scorched.worldgen.settlement;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static net.minecraft.world.level.block.Blocks.*;

/** Three-wide flights from the north bank to the ring, routed around existing galleries. */
final class MarketStairs {
    private final StoneCity city;
    private final CityPlan plan;
    private final int edge;

    MarketStairs(StoneCity city) {
        this.city=city;
        plan=city.city;
        edge=plan.ring-plan.half;
    }

    static int end(CityPlan c) {
        return c.stairWidth==9 ? (c.deck+3)/2+5 : c.deck+5;
    }

    static boolean exit(CityPlan c,int x,int z) {
        if (c.innerStairs()) return -z==c.ring-c.half && Math.abs(x)>=c.half+4 && Math.abs(x)<=c.half+6;
        int start=c.stairWidth==9 ? 2 : c.deck+3;
        return c.stairWidth!=0 && Math.abs(x)==c.ring-c.half && -z>=start && -z<start+3;
    }

    void build() {
        if (plan.stairWidth==0) return;
        if (plan.innerStairs()) {
            for (int side:new int[]{-1,1}) {
                for (int x=4;x<plan.half+8;x++) tile(side*x,city.p.pool+2,0,null,false);
                for (int u=0;u<5;u++) for (int b=city.p.pool+3;b<edge;b++) {
                    int y=Math.max(0,plan.deck+1+b-edge);
                    tile(side*(plan.half+3+u),b,y,y>0 ? Direction.NORTH : null,u==0 || u==4);
                }
            }
            return;
        }
        boolean folded=plan.stairWidth==9;
        int top=end(plan);
        int split=(plan.deck+3)/2;
        for (int side:new int[]{-1,1}) {
            int x0=edge-plan.stairWidth;
            for (int x=city.p.pool+3;x<x0;x++) {
                tile(side*x,2,0,null,false);
            }
            for (int x=x0;x<edge;x++) for (int b=2;b<=top;b++) {
                int u=x-x0;
                boolean inner=!folded || u<4;
                boolean landing=folded && b>split+2;
                boolean outside=u==plan.stairWidth-1;
                boolean rail=u==0 && b>2 || folded && u==4 && !landing || outside && (folded ? b>4 : b<=plan.deck+2);
                int y;
                Direction facing=null;
                if (landing) y=split;
                else if (inner) {
                    y=Math.min(plan.deck,b-2);
                    if (b>2 && b<=plan.deck+2) facing=Direction.NORTH;
                } else {
                    y=Math.min(plan.deck,2*split+3-b);
                    if (b>=2*split+3-plan.deck) facing=Direction.SOUTH;
                }
                tile(side*x,b,y,facing,rail);
                if (b==top) tile(side*x,b+1,y,null,true);
                if (folded && b==2 && u>=4) tile(side*x,1,y,null,true);
            }
        }
    }

    private void tile(int x,int b,int y,Direction facing,boolean rail) {
        if (!city.bounds.isInside(city.origin.offset(x,y,-b))) return;
        city.pave(x,y,-b,4);
        if (rail) {
            city.put(x,y,-b,b%4==0 ? OCHRE_FROGLIGHT : city.trim);
            city.put(x,y+1,-b,STONE_BRICK_WALL);
        } else if (facing!=null)
            city.put(x,y,-b,STONE_BRICK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,facing));
        else if ((b+Math.abs(x))%6==0) city.put(x,y,-b,OCHRE_FROGLIGHT);
    }
}
