package dev.riftgun.adventure.structure;

import dev.riftgun.adventure.entity.AcidDrowned;
import dev.riftgun.adventure.editor.BuildCommands;
import dev.riftgun.adventure.editor.BuildSelection;
import dev.riftgun.scorched.worldgen.settlement.CityFinishes;
import dev.riftgun.scorched.worldgen.settlement.ScorchedPieces;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
//? if <1.21.11 {
import net.minecraft.Util;
//?} else {
/*import net.minecraft.util.Util;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/** Server-thread world access with a shared per-tick budget. File compression and disk IO run off-thread. */
public final class BuildJobs {

    public static final String PLATFORM = BuildTemplate.PLATFORM;
    public static final BlockPos DECK = BuildTemplate.DECK;
    public static final String LABYRINTH = LabyrinthPlan.ID;
    public static final String ROOM_PREFIX = LabyrinthPlan.PREFIX;
    public static final java.util.List<String> ROOMS = MazeGraph.TYPES;
    public static final String LOOT_TAG = PlatformPlan.LOOT_TAG;

    public static List<String> lootChoices() {
        var choices = new LinkedHashSet<>(PlatformPlan.TABLES);
        for (String id : ScorchedLibrary.TABLES) choices.add("scorched/" + id);
        // City aliases without dedicated tables resolve to household in PlatformPlan.table.
        for (String id : ScorchedPieces.CITY)
            choices.add("scorched/" + id);
        choices.add("clear");
        return List.copyOf(choices);
    }

    public static BlockPos defaultAnchor(String name, BlockPos size) {
        if (PLATFORM.equals(name)) return DECK;
        if (name.startsWith(ScorchedPieces.PREFIX))
            return ScorchedPieces.anchor(ScorchedLibrary.type(name), size);
        return new BlockPos(size.getX()/2, 0, size.getZ()/2);
    }

    public static String table(String type) { return PlatformPlan.table(type); }
    public static String name(String name) { return BuildTemplate.name(name); }
    public static Path folder(net.minecraft.server.MinecraftServer server) { return BuildTemplate.folder(server); }
    public static void validateSize(BlockPos size) { BuildTemplate.volume(size); }

    private static final ArrayDeque<Job> QUEUE = new ArrayDeque<>();
    private static final int MAX_STEPS = 8192;

    abstract static class Job {
        final ServerPlayer player;
        final ServerLevel level;
        BuildSelection area;
        int cursor;
        Job(ServerPlayer player) {
            this.player=player;
            //? if <1.21.11 {
            this.level=player.serverLevel();
            //?} else {
            /*this.level=player.level();
            *///?}
        }
        void checkPlayer() {
            //? if <1.21.11 {
            if (player.isRemoved() || player.serverLevel()!=level || !player.isCreative() || !player.hasPermissions(2))
            //?} else {
            /*if (player.isRemoved() || player.level()!=level || !player.isCreative() || !player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
            *///?}
                throw new BuildError("command.riftgun.editor.permission");
            if (area!=null) area.check(level);
        }
        BlockPos nextPosition(BlockPos size) {
            int n=cursor++;
            return area.min().offset(n%size.getX(),n/size.getX()/size.getZ(),n/size.getX()%size.getZ());
        }
        abstract boolean advance(long until);
    }

    public static void tick() {
        if (QUEUE.isEmpty()) return;
        Job job=QUEUE.getFirst();
        try {
            // Once the snapshot is handed to IO, completion belongs to the server.
            if (!(job instanceof Export export && export.write!=null)) job.checkPlayer();
            if (!job.advance(System.nanoTime()+3_000_000L)) return;
        } catch (RuntimeException ex) {
            Throwable cause=ex instanceof CompletionException ? ex.getCause() : ex;
            job.player.sendSystemMessage(Component.translatable("command.riftgun.editor.failed", BuildError.describe(cause)));
            if (!(cause instanceof IllegalArgumentException))
                LogUtils.getLogger().warn("RiftGun building editor",cause);
        }
        QUEUE.removeFirst();
    }

    public static void stop() { QUEUE.clear(); ScorchedLibrary.reset(); }

    static void enqueue(Job job) {
        available(job.player);
        QUEUE.add(job);
    }

    public static void control(ServerPlayer p,boolean cancel) {
        var own=QUEUE.stream().filter(j->j.player.getUUID().equals(p.getUUID())).toList();
        if (cancel && own.stream().anyMatch(j->j instanceof Export ex && ex.write!=null))
            throw new BuildError("command.riftgun.editor.writing");
        if (cancel) QUEUE.removeAll(own);
        p.sendSystemMessage(own.isEmpty() ? Component.translatable("command.riftgun.editor.idle")
            : cancel ? Component.translatable("command.riftgun.editor.cancelled")
            : Component.translatable("command.riftgun.editor.status",
                own.getFirst().getClass().getSimpleName(), own.getFirst().cursor, own.size()));
    }

    public static void clear(ServerPlayer p) {
        var a=BuildSelection.current(p);
        if (!a.name().startsWith("scorched/") || (!a.name().equals(ScorchedLibrary.SHOW)
                && !ScorchedPieces.CITY.contains(ScorchedLibrary.type(a.name()))))
            throw new BuildError("command.riftgun.editor.clear_scope");
        var expected=a.name().equals(ScorchedLibrary.SHOW) ? Showcase.SIZE :
            ScorchedPieces.size(ScorchedLibrary.type(a.name()));
        if(!a.size().equals(expected)) throw new BuildError("command.riftgun.editor.clear_expanded");
        enqueue(new Job(p) {
            { area=a; }
            @Override boolean advance(long until) {
                var size=area.size();
                int end=BuildTemplate.volume(size);
                while (cursor<end && System.nanoTime()<until) {
                    var pos=nextPosition(size);
                    if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity be) be.setLootTable(null);
                    if (level.getBlockEntity(pos) instanceof net.minecraft.world.Clearable be) be.clearContent();
                    level.setBlock(pos,Blocks.AIR.defaultBlockState(),PlatformPlan.FLAGS);
                }
                if(cursor==end) player.sendSystemMessage(Component.translatable("command.riftgun.editor.cleared", area.name()));
                return cursor==end;
            }
        });
    }

    public static void available(ServerPlayer p) {
        if (QUEUE.stream().anyMatch(j->j.player.getUUID().equals(p.getUUID())))
            throw new BuildError("command.riftgun.editor.busy");
    }

    public static void spawn(ServerPlayer p,String name,BlockPos position,boolean preview,boolean builtin,boolean force) {
        spawn(p,name,position,preview,builtin,force,null);
    }

    public static void spawn(ServerPlayer p,String name,BlockPos position,boolean preview,boolean builtin,boolean force,Long requestedSeed) {
        available(p);
        QUEUE.add(new Spawn(p,name,position,preview,builtin,force,requestedSeed));
        p.sendSystemMessage(Component.translatable("command.riftgun.editor.reading", name));
    }

    private static final class Spawn extends Job {
        final CompletableFuture<BuildTemplate> read;
        final BlockPos position;
        final String name;
        final boolean preview, force, draft;
        boolean cleared;
        final Rotation rotation;
        final long seed;
        BuildTemplate template;
        PlatformPlan plan;
        final CityFinishes finishes=new CityFinishes();
        boolean checked;

        Spawn(ServerPlayer player,String name,BlockPos position,boolean preview,boolean builtin,boolean force,Long requestedSeed) {
            super(player);
            this.name=name;
            this.position=position;
            this.preview=preview;
            this.force=force;
            //? if <1.21.11 {
            seed=requestedSeed!=null ? requestedSeed : level.random.nextLong();
            //?} else {
            /*seed=requestedSeed!=null ? requestedSeed : level.getRandom().nextLong();
            *///?}
            rotation=preview && !name.startsWith("scorched/") ? PlatformPlan.rotation(seed) : Rotation.NONE;
            var server=level.getServer();
            Path path=BuildTemplate.file(server,name);
            draft=!name.equals(LabyrinthPlan.ID) && !builtin && Files.isRegularFile(path);
            var resources=server.getResourceManager();
            read=CompletableFuture.supplyAsync(()->{
                try {
                    if (name.startsWith("scorched/")) return ScorchedLibrary.sample(name,builtin,seed);
                    if (name.equals(LabyrinthPlan.ID)) return new LabyrinthPlan(server,seed,!preview,!builtin).template();
                    return draft ? BuildTemplate.read(path,name) : BuildTemplate.builtin(resources,name); }
                catch (IOException ex) { throw new BuildError("command.riftgun.editor.read_failed", ex, name, BuildError.describe(ex)); }
            },Util.ioPool());
        }

        private void prepare() {
            template=read.join();
            if (name.equals("scorched/lighthouse") || name.startsWith("scorched/lighthouse/"))
                template=LighthousePlan.prepare(template,preview);
            LabyrinthPlan.validate(name,template);
            boolean platform=name.equals(BuildTemplate.PLATFORM);
            BlockPos start=position;
            if (start==null) {
                var direction=player.getDirection();
                // Account for an off-centre anchor after an asymmetric expand, including rotated previews.
                Direction local=rotation==Rotation.CLOCKWISE_90 ? direction.getCounterClockWise() :
                    rotation==Rotation.COUNTERCLOCKWISE_90 ? direction.getClockWise() : rotation.rotate(direction);
                int offset=local.getAxis().choose(template.anchor().getX(),0,template.anchor().getZ());
                int width=local.getAxis().choose(template.size().getX(),0,template.size().getZ());
                int reach=local.getAxisDirection()==Direction.AxisDirection.POSITIVE ? offset : width-1-offset;
                start=player.blockPosition().relative(direction,reach+6).below();
                if (!platform) start=start.above();
                //? if <1.21.11 {
                if (start.getY()-template.anchor().getY()<level.getMinBuildHeight())
                //?} else {
                /*if (start.getY()-template.anchor().getY()<level.getMinY())
                *///?}
                    start=start.atY(player.blockPosition().getY()+template.anchor().getY());
            }
            plan=new PlatformPlan(start,rotation,seed,!preview,platform);
            var low=plan.world(BlockPos.ZERO.subtract(template.anchor()));
            var high=plan.world(template.size().offset(-1,-1,-1).subtract(template.anchor()));
            area=BuildSelection.create(level,name,low,high,start);
            area.check(level);
            if (preview && platform && template.cells().stream().filter(c->c.state().is(Blocks.STRUCTURE_BLOCK) && c.data()!=null &&
                    //? if <1.21.11 {
                    c.data().getString("metadata").matches("sprayer(:(north|south|east|west))?")).count()!=1)
                    //?} else {
                    /*c.data().getStringOr("metadata", "").matches("sprayer(:(north|south|east|west))?")).count()!=1)
                    *///?}
                throw new BuildError("command.riftgun.editor.sprayer");
        }

        @Override boolean advance(long until) {
            if (!read.isDone()) return false;
            if (template==null) prepare();
            int budget=MAX_STEPS;
            BlockPos size=area.size();
            int volume=BuildTemplate.volume(size);
            if (!checked) {
                if (!force) {
                    while (cursor<volume && budget-->0 && System.nanoTime()<until) {
                        var p=nextPosition(size);
                        var state=level.getBlockState(p);
                        boolean fluid=state.getBlock() instanceof LiquidBlock;
                        if ((!state.isAir() && !fluid && !state.canBeReplaced()) || state.hasBlockEntity())
                            throw new BuildError("command.riftgun.editor.occupied", p.toShortString());
                    }
                    if (cursor<volume) return false;
                }
                var frames=level.getEntitiesOfClass(ItemFrame.class,AABB.encapsulatingFullBlocks(area.min(),area.max()));
                if (!frames.isEmpty() && !force) throw new BuildError("command.riftgun.editor.frames");
                frames.forEach(ItemFrame::discard);
                checked=true;
                cursor=0;
            }
            if (force && !cleared && name.startsWith("scorched/")) {
                while (cursor<volume && budget-->0 && System.nanoTime()<until) {
                    var pos=nextPosition(size);
                    if (level.getBlockState(pos).isAir()) continue;
                    var be=level.getBlockEntity(pos);
                    if (be instanceof RandomizableContainerBlockEntity c) c.setLootTable(null);
                    if (be instanceof net.minecraft.world.Clearable c) c.clearContent();
                    level.setBlock(pos,Blocks.AIR.defaultBlockState(),PlatformPlan.FLAGS);
                }
                if (cursor<volume) return false;
                cleared=true;
                cursor=0;
            }
            while (cursor<template.cells().size() && budget-->0 && System.nanoTime()<until) {
                var cell=template.cells().get(cursor++);
                var pos=plan.world(cell.offset());
                if (force && level.getBlockState(pos).hasBlockEntity()) {
                    var be=level.getBlockEntity(pos);
                    if (be instanceof RandomizableContainerBlockEntity c) c.setLootTable(null);
                    if (be instanceof net.minecraft.world.Clearable c) c.clearContent();
                    level.setBlock(pos,Blocks.AIR.defaultBlockState(),PlatformPlan.FLAGS);
                }
                plan.placeCell(level,pos,cell);
                if (cell.state().is(Blocks.IRON_BARS) && name.startsWith("scorched/"))
                    finishes.record(pos,cell.state());
            }
            if (cursor<template.cells().size()) return false;
            //? if <1.21.11 {
            plan.finish(level,new BoundingBox(area.min().getX(),level.getMinBuildHeight(),area.min().getZ(),
            //?} else {
            /*plan.finish(level,new BoundingBox(area.min().getX(),level.getMinY(),area.min().getZ(),
            *///?}
                area.max().getX(),area.max().getY(),area.max().getZ()));
            finishes.finish(level);
            if (preview) for (var offset:template.guards()) AcidDrowned.spawn(level,plan.world(offset));
            if (!preview) {
                area.remember(player);
                if (name.equals(ScorchedLibrary.SHOW)) Showcase.remember(player,level,area);
            }
            Component origin = name.equals(LabyrinthPlan.ID) || name.startsWith("scorched/")
                ? Component.literal(" - seed " + seed)
                : Component.translatable(draft ? "command.riftgun.editor.draft" : "command.riftgun.editor.builtin");
            player.sendSystemMessage(Component.translatable(preview ? "command.riftgun.editor.preview" : "command.riftgun.editor.edit",
                name, origin, area.anchor().toShortString(), area.min().toShortString(), area.max().toShortString()));
            return true;
        }
    }

    public static void exportShowcase(ServerPlayer p, boolean here, boolean whole) {
        available(p);
        var areas=Showcase.parts(p,(ServerLevel)p.level(),here);
        var tasks=new ArrayList<Job>();
        for(var part:areas) tasks.add(new Export(p,output(part,whole)));
        QUEUE.addAll(tasks);
        p.sendSystemMessage(Component.translatable("command.riftgun.editor.preparing", tasks.size()));
    }

    private static BuildSelection output(BuildSelection a,boolean whole) {
        if (!a.name().startsWith("scorched/")) return a;
        String id=ScorchedLibrary.type(a.name());
        if (!ScorchedPieces.CITY.contains(id)) return a;
        String name=a.name();
        if (!name.matches(".*/[0-9]+")) name+="/01";
        if (whole && !name.contains("/building/")) name=name.substring(0,name.lastIndexOf('/'))+"/building"+name.substring(name.lastIndexOf('/'));
        return new BuildSelection(name,a.dimension(),a.min(),a.max(),a.anchor(),a.visible());
    }

    public static void export(ServerPlayer p,BuildSelection area) { export(p,area,false); }
    public static void export(ServerPlayer p,BuildSelection area,boolean whole) {
        available(p);
        //? if <1.21.11 {
        area.check(p.serverLevel());
        //?} else {
        /*area.check(p.level());
        *///?}
        if (area.name().equals(LabyrinthPlan.ID)) throw new BuildError("command.riftgun.editor.labyrinth_export");
        if (area.name().equals(ScorchedLibrary.SHOW)) throw new BuildError("command.riftgun.editor.showcase_export");
        QUEUE.add(new Export(p,output(area,whole)));
        p.sendSystemMessage(Component.translatable("command.riftgun.editor.exporting", area.name()));
    }

    private static final class Export extends Job {
        final Path path;
        final List<BuildTemplate.Cell> cells=new ArrayList<>();
        CompletableFuture<Void> write;
        long initialHash;

        Export(ServerPlayer player,BuildSelection selection) {
            super(player);
            area=selection;
            path=BuildTemplate.file(level.getServer(),area.name());
        }

        @Override boolean advance(long until) {
            if (write!=null) {
                if (!write.isDone()) return false;
                write.join();
                if(area.name().startsWith("scorched/"))
                    ScorchedLibrary.saved(area.name(),new BuildTemplate(area.size(),area.anchor().subtract(area.min()),List.copyOf(cells)));
                BuildCommands.invalidateNames();
                if (player.isRemoved() || player.level()!=level) return true;
                if (area.name().startsWith("scorched/")) Showcase.saved(player,area,initialHash);
                if (!area.name().startsWith("scorched/")) area.remember(player);
                player.sendSystemMessage(Component.translatable("command.riftgun.editor.exported", area.size().toShortString(), cells.size(), path.toAbsolutePath().toString()));
                return true;
            }
            var size=area.size();
            int volume=BuildTemplate.volume(size);
            if(cursor==0 && area.name().startsWith("scorched/") && volume<=7*9*7)
                initialHash=Showcase.fingerprint(level,area);
            int budget=MAX_STEPS;
            while (cursor<volume && budget-->0 && System.nanoTime()<until) {
                var p=nextPosition(size);
                var state=level.getBlockState(p);
                if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) continue;
                var pos=p.subtract(area.anchor());
                if (area.name().equals(BuildTemplate.PLATFORM) && state.is(dev.riftgun.acid.AcidContent.BLOCK.get())
                    && (pos.getY()<=PlatformPlan.WATERLINE || !state.getFluidState().isSource())) continue;
                CompoundTag data=null;
                var be=state.hasBlockEntity() ? level.getBlockEntity(p) : null;
                if (be!=null) {
                    data=capture(be,level);
                }
                cells.add(new BuildTemplate.Cell(pos,state,data));
                BuildTemplate.checkCount(cells.size());
            }
            if (cursor<volume) return false;
            LabyrinthPlan.protectCoreBacking(area.name(),cells);
            var result=new BuildTemplate(size,area.anchor().subtract(area.min()),cells);
            if (area.name().startsWith("scorched/")) {
                ScorchedLibrary.validate(area.name(),result);
                ScorchedLibrary.warn(player,area.name(),result);
            }
            write=CompletableFuture.runAsync(()->{
                try {
                    LabyrinthPlan.validate(area.name(),result);
                    if (area.name().startsWith("scorched/")) ScorchedLibrary.checkCapacity(path,area.name());
                    result.save(path,area.name());
                }
                catch (IOException ex) { throw new CompletionException(ex); }
            },Util.ioPool());
            return false;
        }
    }

    static CompoundTag capture(net.minecraft.world.level.block.entity.BlockEntity be,ServerLevel level) {
        CompoundTag data;
        //? if <1.21.11 {
        data=be.saveWithId(level.registryAccess());
        String loot=be.getPersistentData().getString(PlatformPlan.LOOT_TAG);
        //?} else {
        /*data=be.saveWithFullMetadata(level.registryAccess());
        data.remove("x");
        data.remove("y");
        data.remove("z");
        String loot=be.getPersistentData().getStringOr(PlatformPlan.LOOT_TAG, "");
        *///?}
        if (!loot.isEmpty()) {
            data.remove("Items");
            data.putString("LootTable",loot);
        }
        data.remove("LootTableSeed");
        if (data.contains("NeoForgeData")) {
            //? if <1.21.11 {
            var tags=data.getCompound("NeoForgeData");
            //?} else {
            /*var tags=data.getCompoundOrEmpty("NeoForgeData");
            *///?}
            tags.remove(PlatformPlan.LOOT_TAG);
            if (tags.isEmpty()) data.remove("NeoForgeData");
        }
        return data;
    }

    private BuildJobs() {}
}
