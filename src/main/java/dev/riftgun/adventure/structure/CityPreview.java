package dev.riftgun.adventure.structure;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.riftgun.scorched.worldgen.settlement.*;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import static net.minecraft.commands.Commands.*;

/** Test cities are inspected only. Work in loaded terrain and never take permanent chunk tickets. */
public final class CityPreview extends BuildJobs.Job {
    private final ChamberPiece piece;
    private final BlockPos min,max;
    private final int width,tiles;
    private static final int SIDE=8;
    private int tile;
    private final CityFinishes finishes=new CityFinishes();

    private CityPreview(ServerPlayer player,ChamberPlan plan,boolean force) {
        super(player);
        var origin=player.blockPosition().above(7);
        piece=new ChamberPiece(origin,plan,plan.height+3);
        int r=plan.radius;
        min=origin.offset(-r,-6,-r);
        max=origin.offset(r,plan.height+20,r);
        width=2*r+1;
        tiles=(width+SIDE-1)/SIDE;
        if(level.isOutsideBuildHeight(min) || level.isOutsideBuildHeight(max)
                || !level.getWorldBorder().isWithinBounds(min) || !level.getWorldBorder().isWithinBounds(max))
            throw new BuildError("command.riftgun.editor.city_bounds");
        if (!level.hasChunksAt(min,max)) throw new BuildError("command.riftgun.editor.load_range");
        if (force) cursor=volume();
    }

    private int volume() { return width*width*(max.getY()-min.getY()+1); }

    @Override boolean advance(long until) {
        int volume=volume();
        var pos=new BlockPos.MutableBlockPos();
        if (cursor<volume && !level.hasChunksAt(min,max)) throw new BuildError("command.riftgun.editor.city_unloaded");
        while (cursor<volume && System.nanoTime()<until) {
            int i=cursor++;
            pos.set(min.getX()+i%width,min.getY()+i/width/width,min.getZ()+i/width%width);
            if (!level.getBlockState(pos).isAir())
                throw new BuildError("command.riftgun.editor.city_occupied", pos.toShortString());
        }
        if(cursor<volume) return false;
        if (!level.hasChunksAt(min,max)) throw new BuildError("command.riftgun.editor.city_partial");
        int x=min.getX()+tile%tiles*SIDE, z=min.getZ()+tile/tiles*SIDE;
        var bounds=new BoundingBox(x,min.getY(),z,Math.min(x+SIDE-1,max.getX()),max.getY(),Math.min(z+SIDE-1,max.getZ()));
        piece.generate(level,bounds,finishes);
        tile++;
        if (tile==tiles*tiles) finishes.finish(level);
        cursor=volume+tile;
        if (tile%20==1 || tile==tiles*tiles)
            player.sendSystemMessage(Component.translatable("command.riftgun.editor.city_preview", tile*100/(tiles*tiles), piece.origin().toShortString()));
        return tile==tiles*tiles;
    }

    private static RequiredArgumentBuilder<CommandSourceStack,String> choice(String name,Enum<?>[] values) {
        return argument(name,StringArgumentType.word()).suggests((c,b)->SharedSuggestionProvider.suggest(
            Arrays.stream(values).map(v->v.name().toLowerCase(Locale.ROOT)),b));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        var seed=argument("seed",LongArgumentType.longArg()).executes(c->start(c,false))
            .then(literal("force").executes(c->start(c,true)));
        var layout=choice("layout",CityPlan.Layout.values()).then(seed);
        var state=choice("state",ChamberPlan.State.values()).then(layout);
        return literal("scorched/city").then(choice("size",ChamberPlan.Size.values()).then(state));
    }

    private static int start(CommandContext<CommandSourceStack> c,boolean force) throws CommandSyntaxException {
        var player=c.getSource().getPlayerOrException();
        try {
            var size=ChamberPlan.Size.valueOf(StringArgumentType.getString(c,"size").toUpperCase(Locale.ROOT));
            var state=ChamberPlan.State.valueOf(StringArgumentType.getString(c,"state").toUpperCase(Locale.ROOT));
            var layout=CityPlan.Layout.valueOf(StringArgumentType.getString(c,"layout").toUpperCase(Locale.ROOT));
            var plan=new ChamberPlan(LongArgumentType.getLong(c,"seed"),size,state,layout);
            BuildJobs.enqueue(new CityPreview(player,plan,force));
            return 1;
        } catch (IllegalArgumentException ex) {
            c.getSource().sendFailure(BuildError.describe(ex));
            return 0;
        }
    }
}
