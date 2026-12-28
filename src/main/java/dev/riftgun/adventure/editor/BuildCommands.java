package dev.riftgun.adventure.editor;

import dev.riftgun.adventure.structure.BuildError;
import dev.riftgun.adventure.structure.BuildJobs;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.riftgun.RiftGun;
import dev.riftgun.adventure.DimensionIds;
import dev.riftgun.core.nbt.Nbt;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
//? if <1.21.11 {
import net.minecraft.Util;
import net.minecraft.commands.arguments.ResourceLocationArgument;
//?} else {
/*import net.minecraft.util.Util;
import net.minecraft.commands.arguments.IdentifierArgument;
*///?}
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class BuildCommands {
    private static final String MARKER="riftgun:build_marker";
    private static final int PREVIEW=1, BUILTIN=2, FORCE=4;

    private static boolean canEdit(ServerPlayer player) {
        //? if <1.21.11 {
        return player.hasPermissions(2);
        //?} else {
        /*return player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
        *///?}
    }

    private static boolean canRun(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player) || !player.isCreative()) return false;
        //? if <1.21.11 {
        return source.hasPermission(2);
        //?} else {
        /*return net.minecraft.commands.Commands.LEVEL_GAMEMASTERS.check(source.permissions());
        *///?}
    }

    private static net.minecraft.server.level.ServerLevel level(ServerPlayer player) {
        //? if <1.21.11 {
        return player.serverLevel();
        //?} else {
        /*return player.level();
        *///?}
    }

    static void login(ServerPlayer p) {
        if (canEdit(p)) {
            var area=BuildSelection.previous(p);
            if (area!=null) area.sync(p);
        }
    }

    @FunctionalInterface private interface Action {
        void apply(ServerPlayer p) throws CommandSyntaxException;
    }

    private static int run(CommandContext<CommandSourceStack> c,Action action) throws CommandSyntaxException {
        var p=c.getSource().getPlayerOrException();
        if (!p.isCreative() || !canEdit(p)) return 0;
        try {
            action.apply(p);
            return 1;
        } catch (IllegalArgumentException ex) {
            c.getSource().sendFailure(BuildError.describe(ex));
            return 0;
        }
    }

    private static String name(CommandContext<CommandSourceStack> c) {
        //? if <1.21.11 {
        var id=ResourceLocationArgument.getId(c,"name");
        //?} else {
        /*var id=IdentifierArgument.getId(c,"name");
        *///?}
        if (!id.getNamespace().equals("minecraft") && !id.getNamespace().equals(RiftGun.MOD_ID))
            throw new BuildError("command.riftgun.editor.namespace");
        return BuildJobs.name(id.getPath());
    }

    private static CompletableFuture<List<String>> listing;
    private static Path listedRoot;
    private static long refreshAt;

    public static synchronized void invalidateNames() {
        listing=null;
        listedRoot=null;
    }

    private static synchronized CompletableFuture<List<String>> names(CommandSourceStack source) {
        var root=BuildJobs.folder(source.getServer());
        long now=Util.getMillis();
        if (!root.equals(listedRoot) || listing==null || (listing.isDone() && now>=refreshAt)) {
            listedRoot=root;
            refreshAt=now+10_000;
            listing=CompletableFuture.supplyAsync(()->scanNames(root),Util.ioPool());
        }
        return listing;
    }

    private static List<String> scanNames(Path root) {
        var options=new ArrayList<>(List.of(BuildJobs.PLATFORM,BuildJobs.LABYRINTH));
        options.addAll(dev.riftgun.adventure.structure.ScorchedLibrary.names());
        for (String type:BuildJobs.ROOMS) options.add(BuildJobs.ROOM_PREFIX+type);
        if (Files.isDirectory(root)) try (var paths=Files.walk(root,8)) {
            paths.filter(p->p.getFileName().toString().endsWith(".nbt")).limit(512)
                .map(p->root.relativize(p).toString().replace('\\','/'))
                .forEach(s->options.add(s.substring(0,s.length()-4)));
        } catch (IOException | java.io.UncheckedIOException ignored) { }
        return options;
    }

    private static <B extends ArgumentBuilder<CommandSourceStack,B>> B spawn(B node,int flags,boolean at) {
        node.executes(c->run(c,p->BuildJobs.spawn(p,name(c),at ? BlockPosArgument.getBlockPos(c,"pos") : null,
            (flags&PREVIEW)!=0,(flags&BUILTIN)!=0,(flags&FORCE)!=0)));
        node.then(literal("seed").then(argument("seed",com.mojang.brigadier.arguments.LongArgumentType.longArg())
            .executes(c->run(c,p->BuildJobs.spawn(p,name(c),at ? BlockPosArgument.getBlockPos(c,"pos") : null,
                (flags&PREVIEW)!=0,(flags&BUILTIN)!=0,(flags&FORCE)!=0,
                com.mojang.brigadier.arguments.LongArgumentType.getLong(c,"seed"))))));
        if (!at) node.then(spawn(argument("pos",BlockPosArgument.blockPos()),flags,true));
        if ((flags&PREVIEW)==0) node.then(spawn(literal("preview"),flags|PREVIEW,at));
        if ((flags&BUILTIN)==0) node.then(spawn(literal("builtin"),flags|BUILTIN,at));
        if ((flags&FORCE)==0) node.then(spawn(literal("force"),flags|FORCE,at));
        return node;
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var debug=literal("debug").requires(BuildCommands::canRun);
        debug.then(dev.riftgun.adventure.AdventureCommands.tree());
        debug.then(literal("map").then(literal("dead_city").executes(c->{
            var source=c.getSource();
            var player=source.getPlayerOrException();
            if (player.getInventory().getFreeSlot()<0) {
                source.sendFailure(Component.translatable("command.riftgun.editor.inventory"));
                return 0;
            }
            var map=dev.riftgun.scorched.TradeMaps.deadCity(player);
            if (map.isEmpty()) {
                source.sendFailure(Component.translatable("command.riftgun.editor.missing_city"));
                return 0;
            }
            player.addItem(map);
            source.sendSuccess(()->Component.translatable("command.riftgun.editor.map_given"),false);
            return 1;
        })));
        debug.then(literal("spawn").then(dev.riftgun.adventure.structure.CityPreview.command()));
        debug.then(literal("status").executes(c->run(c,p->BuildJobs.control(p,false))));
        debug.then(literal("cancel").executes(c->run(c,p->BuildJobs.control(p,true))));
        debug.then(literal("clear").then(literal("force").executes(c->run(c,BuildJobs::clear))));
        for(String command:List.of("here","showcase")) {
            boolean here=command.equals("here");
            debug.then(literal("export").then(literal(command)
                .executes(c->run(c,p->BuildJobs.exportShowcase(p,here,false)))
                .then(literal("building").executes(c->run(c,p->BuildJobs.exportShowcase(p,here,true))))));
        }
        //? if <1.21.11 {
        var nameArgument=ResourceLocationArgument.id();
        //?} else {
        /*var nameArgument=IdentifierArgument.id();
        *///?}
        debug.then(literal("spawn").then(spawn(argument("name",nameArgument)
            .suggests((c,b)->names(c.getSource()).thenCompose(options->SharedSuggestionProvider.suggest(options,b))),0,false)));
        debug.then(literal("export").then(argument("name",nameArgument)
            .suggests((c,b)->names(c.getSource()).thenCompose(options->SharedSuggestionProvider.suggest(options,b)))
            .executes(c->run(c,p->{
                var a=BuildSelection.current(p);
                BuildJobs.export(p,new BuildSelection(name(c),a.dimension(),a.min(),a.max(),a.anchor(),a.visible()));
            }))
            .then(literal("building").executes(c->run(c,p->{
                var a=BuildSelection.current(p);
                BuildJobs.export(p,new BuildSelection(name(c),a.dimension(),a.min(),a.max(),a.anchor(),a.visible()),true);
            })))
            .then(argument("from",BlockPosArgument.blockPos()).then(argument("to",BlockPosArgument.blockPos())
                .executes(c->run(c,p->{
                    var from=BlockPosArgument.getBlockPos(c,"from");
                    var to=BlockPosArgument.getBlockPos(c,"to");
                    var prev=BuildSelection.previous(p);
                    boolean reuse=prev!=null && prev.name().equals(name(c)) &&
                        prev.dimension().equals(DimensionIds.of(p.level().dimension()).toString()) &&
                        net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(from,to).isInside(prev.anchor());
                    BuildJobs.export(p,BuildSelection.create(level(p),name(c),from,to,reuse ? prev.anchor() : null));
                }))))));
        debug.then(literal("bounds").executes(c->run(c,p->{
            var a=BuildSelection.current(p);
            var b=new BuildSelection(a.name(),a.dimension(),a.min(),a.max(),a.anchor(),!a.visible());
            b.remember(p);
            p.sendSystemMessage(Component.translatable(b.visible() ? "command.riftgun.editor.show" : "command.riftgun.editor.hide",
                b.name(), b.dimension(), b.min().toShortString(), b.max().toShortString()));
        })));
        var expand=literal("expand");
        for (Direction direction:Direction.values()) expand.then(literal(direction.getName())
            .then(argument("amount",IntegerArgumentType.integer(1,127)).executes(c->run(c,p->{
                BuildJobs.available(p);
                var a=BuildSelection.current(p).expand(direction,IntegerArgumentType.getInteger(c,"amount"));
                a.check(level(p));
                a.remember(p);
                p.sendSystemMessage(Component.translatable("command.riftgun.editor.expanded", a.size().toShortString()));
            }))));
        debug.then(expand);
        var loot=literal("loot");
        var markers=new ArrayList<>(List.of("sprayer","tool_frame","core"));
        for (String type:BuildJobs.lootChoices()) {
            if (!type.equals("clear") && !type.startsWith("scorched/")) markers.add("loot:"+type);
            loot.then(literal(type).executes(c->run(c,p->{
                if (!(p.pick(8,1,false) instanceof BlockHitResult hit) || hit.getType()!=HitResult.Type.BLOCK)
                    throw new BuildError("command.riftgun.editor.aim");
                markLoot(p,hit.getBlockPos(),type);
            })));
        }
        debug.then(loot);
        var marker=literal("marker");
        for (String type:markers) marker.then(literal(type).executes(c->run(c,p->{
            var stack=new ItemStack(Blocks.STRUCTURE_BLOCK);
            CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.putString(MARKER,type));
            stack.set(DataComponents.CUSTOM_NAME,Component.literal("DATA · "+type));
            if (!p.addItem(stack)) throw new BuildError("command.riftgun.editor.inventory");
            p.sendSystemMessage(Component.translatable("command.riftgun.editor.placement", type));
        })));
        debug.then(marker);
        dispatcher.register(literal("riftgun").then(debug));
    }

    private static void markLoot(ServerPlayer p, BlockPos pos, String type) {
        var level=level(p);
        var state=level.getBlockState(pos);
        if (!(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity first))
            throw new BuildError("command.riftgun.editor.target");
        var targets=new ArrayList<>(List.of(first));
        if (state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE)!=ChestType.SINGLE) {
            var other=pos.relative(ChestBlock.getConnectedDirection(state));
            if (!(level.getBlockEntity(other) instanceof RandomizableContainerBlockEntity second))
                throw new BuildError("command.riftgun.editor.double_missing");
            targets.add(state.getValue(ChestBlock.TYPE)==ChestType.RIGHT ? 0 : 1,second);
        }
        // Editor tags cannot roll when someone opens an empty design-time chest.
        for (var container:targets) {
            if (!type.equals("clear") && container.getLootTable()==null && !container.isEmpty())
                throw new BuildError("command.riftgun.editor.clear_items");
        }
        for (var container:targets) {
            container.setLootTable(null);
            container.getPersistentData().remove(BuildJobs.LOOT_TAG);
            if (container==targets.getFirst() && !type.equals("clear"))
                container.getPersistentData().putString(BuildJobs.LOOT_TAG,BuildJobs.table(type));
            container.setChanged();
        }
        p.sendSystemMessage(Component.translatable(targets.size()==2 ? "command.riftgun.editor.double_chest" : "command.riftgun.editor.container", type));
    }

    static String marker(ItemStack item) {
        if (!item.is(Blocks.STRUCTURE_BLOCK.asItem())) return "";
        return Nbt.getString(item.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag(),MARKER);
    }

    static void mark(ServerPlayer p, String type, BlockPos clicked, Direction face) {
        if (!p.isCreative() || !canEdit(p)) return;
        try {
            var level=level(p);
            if (type.startsWith("loot:")) {
                BuildJobs.table(type.substring(5));
                if (level.getBlockEntity(clicked) instanceof RandomizableContainerBlockEntity) {
                    markLoot(p,clicked,type.substring(5));
                    return;
                }
            } else if (!type.equals("sprayer") && !type.equals("tool_frame") && !type.equals("core")) return;
            if (!type.startsWith("loot:") && (face.getAxis().isVertical() ||
                !level.getBlockState(clicked).isFaceSturdy(level,clicked,face)))
                throw new BuildError("command.riftgun.editor.wall");
            var pos=clicked.relative(face);
            if (!level.mayInteract(p,pos) || level.isOutsideBuildHeight(pos) || !level.isEmptyBlock(pos))
                throw new BuildError("command.riftgun.editor.marker");
            var state=Blocks.STRUCTURE_BLOCK.defaultBlockState().setValue(StructureBlock.MODE,StructureMode.DATA);
            level.setBlock(pos,state,Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof StructureBlockEntity be) {
                be.setMetaData(type.startsWith("loot:") ? type : type+":"+face.getName());
                be.setChanged();
                level.sendBlockUpdated(pos,state,state,Block.UPDATE_CLIENTS);
            }
        } catch (IllegalArgumentException e) { p.sendSystemMessage(BuildError.describe(e)); }
    }

    private BuildCommands() {}
}
