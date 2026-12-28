package dev.riftgun.adventure.structure;

import static dev.riftgun.scorched.worldgen.settlement.ScorchedPieces.*;

import com.mojang.logging.LogUtils;
import dev.riftgun.core.nbt.Nbt;
import dev.riftgun.scorched.Sunlight;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.server.level.ServerPlayer;

/** Immutable worldgen snapshot. Only server lifecycle and completed exports publish changes. */
public final class ScorchedLibrary {
    private static volatile Map<String,BuildTemplate> builtin=Map.of();
    private static volatile Map<String,BuildTemplate> active=Map.of();
    private static final int LIMIT=512;
    public static final String SHOW=PREFIX+"showcase";
    static final String LOOT="riftgun:chests/scorched/";
    public static String cabinetTable(String name) {
        //? if <1.21.11 {
        return LOOT+name;
        //?} else {
        /*return "minecraft:chests/village/village_mason";
        *///?}
    }
    public static final List<String> TABLES=List.of(
        //? if <1.21.11 {
        "keeper","maintenance","lantern","pool",
        "household","foundry","overgrown","overgrown_cache",
        "vault","vault_water","unfinished","farm","store","mason","forge","market","water","mining","vault_small","vault_medium","vault_large","camp","crypt","crypt_cache","deserted_camp","refuge","mine",
        //?}
        "outpost");
    private ScorchedLibrary() {}

    public static List<String> names() {
        var list=new ArrayList<>(List.of(SHOW,ScorchedOutpost.NAME,PREFIX+"city"));
        //? if <1.21.11 {
        list.add(PREFIX+"lighthouse");
        //?}
        CITY.forEach(id->list.add(PREFIX+id));
        DIG.forEach(id->list.add(PREFIX+id));
        return list;
    }

    static String type(String path) { return path.substring(PREFIX.length()).split("/",2)[0]; }

    public static void reset() { builtin=active=Map.of(); variants=Map.of(); }

    public static void reload(MinecraftServer server) {
        var manager=server.getResourceManager();
        var next=new TreeMap<String,BuildTemplate>();
        for (var id:manager.listResources("structure/scorched",r->r.getNamespace().equals("riftgun")
                && r.getPath().endsWith(".nbt")).keySet()) {
            var path=id.getPath();
            String key=path.substring("structure/".length(),path.length()-4);
            if (next.size()>=LIMIT) {
                LogUtils.getLogger().warn("Built-in template limit {} exceeded, skipping {}",LIMIT,key);
                continue;
            }
            try {
                var value=BuildTemplate.builtin(manager,key);
                validate(key,value);
                next.put(key,value);
            } catch (IOException | RuntimeException ex) {
                LogUtils.getLogger().warn("Invalid built-in structure {}",key,ex);
            }
        }
        builtin=Collections.unmodifiableMap(new TreeMap<>(next));
        var folder=BuildTemplate.folder(server);
        var drafts=folder.resolve("scorched");
        if (Files.isDirectory(drafts,LinkOption.NOFOLLOW_LINKS)) try(var files=Files.walk(drafts,5)) {
            int count=0;
            for(var file:files.filter(ScorchedLibrary::draft).sorted().toList()) {
                if (++count>LIMIT) {
                    LogUtils.getLogger().warn("Draft limit {} exceeded, skipping {}",LIMIT,file);
                    continue;
                }
                var path=folder.relativize(file).toString().replace('\\','/');
                var key=path.substring(0,path.length()-4);
                try {
                    var value=BuildTemplate.read(BuildTemplate.file(server,key),key);
                    validate(key,value);
                    next.put(key,value);
                } catch (IOException | RuntimeException ex) {
                    LogUtils.getLogger().warn("Ignoring invalid structure draft {}",key,ex);
                }
            }
        } catch(IOException | java.io.UncheckedIOException ex) {
            LogUtils.getLogger().warn("Cannot read structure drafts",ex);
        }
        publish(next);
    }

    private static boolean draft(Path file) {
        return file.toString().endsWith(".nbt") && Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS);
    }

    // Exports are serialized by BuildJobs. Check external edits on the IO thread too.
    static void checkCapacity(Path path,String key) throws IOException {
        Path folder=path;
        for (int i=0;i<key.split("/").length-1;i++) folder=folder.getParent();
        if (!Files.isDirectory(folder)) return;
        try (var files=Files.walk(folder,5)) {
            var accepted=files.filter(ScorchedLibrary::draft).sorted().limit(LIMIT).toList();
            if (accepted.size()>=LIMIT && !accepted.contains(path))
                throw new IOException("灼境草稿数量已达上限 "+LIMIT+"，无法导出 "+key);
        }
    }

    static void saved(String key,BuildTemplate value) {
        var next=new TreeMap<>(active);
        next.put(key,value);
        publish(next);
    }

    public record Variant(BuildTemplate template,boolean whole,boolean specific) {}
    private static volatile Map<String,List<Variant>> variants=Map.of();
    private static void publish(TreeMap<String,BuildTemplate> next) {
        var all=new HashMap<String,Map<String,Variant>>();
        next.forEach((key,t)->{
            var parts=key.split("/");
            String id=parts[1];
            boolean state=parts.length>2 && parts[2].matches("thriving|declining|abandoned|dead");
            boolean whole=key.contains("/building/") || !CITY.contains(id);
            String number=parts[parts.length-1].matches("[0-9]+") ? parts[parts.length-1] : "01";
            String group=state?id+"/"+parts[2]:id;
            var groupMap=all.computeIfAbsent(group,k->new TreeMap<>());
            var v=new Variant(t,whole,state);
            if (whole) groupMap.put(number,v); else groupMap.putIfAbsent(number,v);
        });
        var grouped=new HashMap<String,List<Variant>>();
        all.forEach((k,v)->grouped.put(k,List.copyOf(v.values())));
        active=Collections.unmodifiableMap(next);
        variants=Map.copyOf(grouped);
    }

    public static Variant pick(String id,String state,long seed) {
        var index=variants;
        if (id.equals("survey_camp")) {
            var templates=active;
            var camp=activeCamp(seed) ? templates.getOrDefault(PREFIX+id,templates.get(PREFIX+id+"/01"))
                : templates.get(PREFIX+id+"/02");
            if (camp!=null) return new Variant(camp,true,true);
        }
        var list=index.getOrDefault(id+"/"+state,index.get(id));
        return list==null ? null : list.get(Math.floorMod(seed,list.size()));
    }

    public static boolean isStandard(String id,BuildTemplate t) {
        return builtin.get(PREFIX+id+"/01")==t;
    }

    static BuildTemplate sample(String name,boolean original,long seed) {
        if (name.equals(SHOW)) return Showcase.create(original,seed);
        String id=type(name);
        var map=original?builtin:active;
        var t=map.get(name);
        if (name.equals(PREFIX+id)) {
            if (t==null) t=map.get(name+"/building/01");
            if (t==null) t=map.get(name+"/01");
        }
        if (t!=null) return t;
        if (id.equals("outpost")) throw new IllegalArgumentException("前哨站模板不可用");
        return create(id,seed);
    }

    static void warn(ServerPlayer p,String key,BuildTemplate t) {
        String id=type(key);
        if (!CITY.contains(id)) return;
        Block expected=switch(id) {
            case "house","narrow_house" -> dev.riftgun.scorched.CityContent.BED.get();
            case "forge" -> Blocks.BLAST_FURNACE;
            case "mason" -> Blocks.STONECUTTER;
            case "farm" -> dev.riftgun.scorched.CityContent.PRESS.get();
            case "mine" -> dev.riftgun.scorched.CityContent.SORTER.get();
            //? if <1.21.11 {
            case "water" -> dev.riftgun.scorched.CityContent.WATER_DESK.get();
            //?}
            default -> null;
        };
        if (expected!=null && t.cells().stream().noneMatch(c->c.state().is(expected)))
            p.sendSystemMessage(net.minecraft.network.chat.Component.literal("缺少床或职业设施 · "+id));
        if(t.cells().stream().anyMatch(c->c.offset().getX()==0 && c.offset().getZ()==t.anchor().getZ()
                && c.offset().getY()==1 && c.state().isSolid()))
            p.sendSystemMessage(net.minecraft.network.chat.Component.literal("请检查正门是否被堵塞 · "+id));
    }

    static void validate(String key,BuildTemplate t) {
        String id=type(key);
        var size=size(id);
        if ((!CITY.contains(id) && !key.equals(PREFIX+id) && (id.equals("outpost") || !key.matches("scorched/[a-z_]+/[0-9]+")))
                || !key.matches("scorched/[a-z_]+(?:/(?:thriving|declining|abandoned|dead))?(?:/(?:building/)?[0-9]+)?")
                || !size.equals(t.size()) || !t.anchor().equals(new BlockPos(size.getX()/2,id.equals("sealed_reservoir")?11:
                    id.equals("stone_passage")||id.equals("settlement_mine")?2:0,size.getZ()/2)))
            throw new IllegalArgumentException("检查模板名称、中心锚点及尺寸 "+size.toShortString());
        //? if <1.21.11 {
        if (id.equals("lighthouse")) LighthousePlan.prepare(t,false);
        //?}
        var solid=new HashSet<BlockPos>();
        int loot=0;
        for (var c:t.cells()) {
            if (c.state().is(Blocks.STRUCTURE_BLOCK)) throw new IllegalArgumentException("请直接对容器设置战利品");
            if (Sunlight.shades(c.state())) solid.add(c.offset());
            if (c.data()==null) continue;
            String table=Nbt.getString(c.data(),"LootTable");
            if (!table.isEmpty()) {
                boolean known=table.startsWith(LOOT) && TABLES.contains(table.substring(LOOT.length()));
                //? if >=1.21.11 {
                /*known|=table.equals(cabinetTable("camp"));
                *///?}
                if (!known
                        || !(c.state().getBlock() instanceof BarrelBlock || c.state().getBlock() instanceof ChestBlock)
                        || id.equals("outpost")!=table.equals(LOOT+"outpost"))
                    throw new IllegalArgumentException("无效的灼境战利品标记 "+table);
                loot++;
            }
        }

        if (id.equals("outpost")) {
            if (loot!=1) throw new IllegalArgumentException("前哨站需要一个 scorched/outpost 补给柜");
            var occupied=new HashSet<BlockPos>();
            t.cells().forEach(c->occupied.add(c.offset()));
            for(int x=-3;x<=3;x++) for(int z=-3;z<=3;z++) {
                var pos=new BlockPos(x,0,z);
                if (solid.contains(pos) && !occupied.contains(pos.above()) && !occupied.contains(pos.above(2)))
                    for(int y=3;y<8;y++) if(solid.contains(pos.above(y))) return;
            }
            throw new IllegalArgumentException("中央区域没有可用的遮阳落点");
        }
    }

    /** Only replace the room. The stair column must keep its terrain-dependent height. */
    public static void applyDig(WorldGenLevel level,BlockPos origin,net.minecraft.world.level.levelgen.structure.BoundingBox bounds,
                                BuildTemplate t,long seed,int r) {
        boolean reservoir=t.anchor().getY()==11;
        for(int x=1-r;x<r;x++) for(int z=1-r;z<r;z++) {
            var base=origin.offset(x,0,z);
            if (!bounds.isInside(base) || (!reservoir && Math.max(Math.abs(x),Math.abs(z-r+3))<=2)) continue;
            int top=reservoir ? domeHeight(x,z) : t.size().getY()-1;
            for(int y=1;y<top;y++)
                level.setBlock(base.above(y),Blocks.CAVE_AIR.defaultBlockState(),PlatformPlan.FLAGS);
        }
        var plan=new PlatformPlan(origin,Rotation.NONE,seed,false,false);
        var burial=r==13 ? new Burial(seed) : null;
        //? if <1.21.11 {
        // Maps roll once per building, even when several rooms have marked cabinets.
        var firstCabinet=(r==6 || r==23) ? t.cells().stream()
            .filter(c->c.state().is(dev.riftgun.scorched.CityContent.CABINET.get()))
            .map(BuildTemplate.Cell::offset).findFirst().orElse(null) : null;
        //?}
        for(var cell:t.cells()) {
            var d=cell.offset();
            if (reservoir) {
                if (d.getY()<0 || d.getY()>=domeHeight(d.getX(),d.getZ())) continue;
            } else if (Math.max(Math.abs(d.getX()),Math.abs(d.getZ()-r+3))<=2
                    && !(r==6 && d.getZ()==1 && Math.abs(d.getX())<=1 && d.getY()<=2)) continue;
            var at=origin.offset(d);
            if (!bounds.isInside(at)) continue;
            if (burial!=null && burial.floor(level,at,d,seed)) continue;
            if (cell.state().is(dev.riftgun.scorched.CityContent.CABINET.get())) {
                String table=switch(r) {
                    case 6 -> activeCamp(seed)?"camp":"deserted_camp";
                    case 10 -> "refuge";
                    case 13 -> "crypt_cache";
                    case 23 -> "unfinished";
                    default -> null;
                };
                //? if <1.21.11 {
                if (firstCabinet!=null && !d.equals(firstCabinet)) table+="_supplies";
                //?}
                if (table!=null) cell=stocked(cell,table);
            }
            plan.placeCell(level,at,cell);
        }
    }

    private static BuildTemplate.Cell stocked(BuildTemplate.Cell c,String table) {
        var data=new net.minecraft.nbt.CompoundTag();
        data.putString("id","minecraft:barrel");
        data.putString("LootTable",cabinetTable(table));
        return new BuildTemplate.Cell(c.offset(),c.state(),data);
    }

    // Each chunk replays the same side and row draws. The removed entrance pair is excluded.
    private static final class Burial {
        final int left,right;
        Burial(long seed) {
            var rng=new Random(seed ^ 0x70bc544eeeL);
            int sides=rng.nextInt(4);
            left=sides==0 ? Integer.MIN_VALUE : (rng.nextInt(6)-3)*4;
            right=sides==1 ? Integer.MIN_VALUE : (rng.nextInt(6)-3)*4;
        }
        boolean floor(WorldGenLevel level,BlockPos at,BlockPos d,long seed) {
            int x=Math.abs(d.getX()),z=d.getZ();
            if(d.getY()!=0 || (x!=3 && x!=4) || z%4!=0 || z>8 || z< -12) return false;
            boolean chosen=z==(d.getX()<0?left:right);
            if (chosen && x==4) {
                var state=dev.riftgun.scorched.CityContent.CABINET.get().defaultBlockState()
                    .setValue(BarrelBlock.FACING,net.minecraft.core.Direction.UP);
                placeCell(level,at,Rotation.NONE,stocked(new BuildTemplate.Cell(d,state,null),"crypt"),seed);
            } else level.setBlock(at,(chosen?Blocks.SHROOMLIGHT:Blocks.STONE_BRICKS).defaultBlockState(),PlatformPlan.FLAGS);
            return true;
        }
    }

    private static int domeHeight(int x,int z) {
        return dev.riftgun.scorched.worldgen.settlement.ScorchedPieces.domeHeight(x,z);
    }

    public static void placeCell(WorldGenLevel level,BlockPos pos,Rotation rotation,BuildTemplate.Cell cell,long seed) {
        if (cell.data()==null) level.setBlock(pos,cell.state().rotate(rotation),PlatformPlan.FLAGS);
        else new PlatformPlan(pos,rotation,seed,false,false).placeCell(level,pos,cell);
    }
}
