package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.adventure.structure.BuildError;
import dev.riftgun.adventure.structure.BuildTemplate;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Run the same local builders without a level. The canonical street is south (+Z). */
public final class ScorchedPieces {
    public static final List<String> CITY=List.of("house","narrow_house","farm","store","mason","forge",
        "market","water","mine","shrine","shop","stall");
    public static final List<String> DIG=DigKind.TEMPLATES;
    public static final String PREFIX="scorched/";
    private final Map<BlockPos,BuildTemplate.Cell> blocks=new LinkedHashMap<>();

    void put(BlockPos pos,BlockState state) {
        if (state.isAir()) blocks.remove(pos);
        else blocks.put(pos,new BuildTemplate.Cell(pos,state,null));
    }

    void loot(BlockPos pos,String name) {
        var data=new CompoundTag();
        data.putString("id","minecraft:barrel");
        data.putString("LootTable",dev.riftgun.adventure.structure.ScorchedLibrary.cabinetTable(name));
        blocks.put(pos,new BuildTemplate.Cell(pos,blocks.get(pos).state(),data));
    }

    public static boolean activeCamp(long seed) { return Ruins.activeCamp(seed); }

    public static int domeHeight(int x,int z) { return Ruins.ceiling(x,z); }

    public static BlockPos size(String id) {
        if (id.equals("lighthouse")) return dev.riftgun.adventure.structure.LighthousePlan.SIZE;
        if (id.equals("outpost")) return new BlockPos(19,8,19);
        if (id.equals("shop") || id.equals("stall")) return new BlockPos(5,8,5);
        if (CITY.contains(id)) return new BlockPos(id.equals("narrow_house")?5:7,9,7);
        var kind=DigKind.named(id);
        if (kind==null) throw new BuildError("command.riftgun.editor.building", id);
        return kind.size();
    }

    public static BlockPos anchor(String id, BlockPos size) {
        var kind=DigKind.named(id);
        int y=kind==null ? 0 : kind.anchorY;
        return new BlockPos(size.getX()/2, y, size.getZ()/2);
    }

    public static BuildTemplate create(String id,long seed) {
        if (id.equals("lighthouse")) return dev.riftgun.adventure.structure.LighthousePlan.base();
        var result=new ScorchedPieces();
        var size=size(id);
        var kind=DigKind.named(id);
        var anchor=anchor(id,size);
        if (kind!=null) {
            var dig=new Ruins(null,BlockPos.ZERO,kind,seed,kind.radius,size.getY()-2);
            dig.sample=result;
            int[] line={-16,0,16,0,-16,0,16,0,0,0};
            for(int x=-anchor.getX();x<=anchor.getX();x++)
                for(int z=-anchor.getZ();z<=anchor.getZ();z++)
                    if (kind.tunnel()) dig.tunnel(x,z,line); else dig.column(x,z);
        } else {
            var plan=new ChamberPlan(seed,ChamberPlan.Size.LARGE,ChamberPlan.State.THRIVING,CityPlan.Layout.RING);
            boolean shop=id.equals("shop") || id.equals("stall");
            var origin=new BlockPos(0,shop?0:-plan.city.deck,0);
            var city=new StoneCity(null,new BoundingBox(-20,-64,-20,20,64,20),origin,plan);
            city.sample=result;
            if (shop) {
                var use=id.equals("stall") ? CityPlan.Use.MARKET : CityPlan.Use.MASON;
                new PoolMarket(city).buildShop(new CityPlan.Shop(0,2,0,-1,2,4,use),0);
            } else {
                boolean narrow=id.equals("narrow_house");
                var site=new CityPlan.Plot(0,3,0,-1,narrow?CityPlan.Use.HOUSE:CityPlan.Use.valueOf(id.toUpperCase(Locale.ROOT)),narrow?0:2);
                city.building(site,false);
                city.furnish(site);
            }
        }
        var cells=result.blocks.values().stream().filter(cell->{
            var pos=anchor.offset(cell.offset());
            return pos.getX()>=0 && pos.getY()>=0 && pos.getZ()>=0
                && pos.getX()<size.getX() && pos.getY()<size.getY() && pos.getZ()<size.getZ();
        }).sorted(Comparator.comparingInt(cell->cell.offset().getY())).toList();
        return new BuildTemplate(size,anchor,cells);
    }
}
