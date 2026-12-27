package dev.riftgun.adventure;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.riftgun.adventure.AdventureAccess.Scope;
import dev.riftgun.service.PortalClientSync;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class AdventureCommands {
    private AdventureCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> tree() {
        return literal("dimension").then(change(true)).then(change(false))
            .then(literal("list").then(argument("player", EntityArgument.player()).executes(context -> {
                var player = EntityArgument.getPlayer(context, "player");
                var ids = AdventureDimensions.all().keySet().stream().sorted().toList();
                context.getSource().sendSuccess(() -> Component.translatable(
                    "command.riftgun.adventure.list", player.getDisplayName(), ids.size()), false);
                for (var id : ids) {
                    context.getSource().sendSuccess(() -> Component.translatable("command.riftgun.adventure.entry",
                        id.toString(), AdventureAccess.has(player, id, Scope.ENTRANCE),
                        AdventureAccess.has(player, id, Scope.NAVIGATION)), false);
                }
                return ids.size();
            })))
            .then(literal("reset").then(argument("player", EntityArgument.player()).executes(context -> {
                var player = EntityArgument.getPlayer(context, "player");
                AdventureAccess.reset(player.getPersistentData());
                return changed(context, player);
            })));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> change(boolean unlock) {
        var dimension = argument("dimension", ResourceLocationArgument.id())
            .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(AdventureDimensions.all().keySet(), builder));
        for (Scope scope : Scope.values()) {
            dimension.then(literal(scope.name().toLowerCase(Locale.ROOT)).executes(context -> {
                var player = EntityArgument.getPlayer(context, "player");
                var id = ResourceLocationArgument.getId(context, "dimension");
                if (!AdventureDimensions.all().containsKey(id)) {
                    context.getSource().sendFailure(Component.translatable("message.riftgun.dimension_unavailable"));
                    return 0;
                }
                AdventureAccess.update(player.getPersistentData(), id, scope, unlock);
                return changed(context, player);
            }));
        }
        return literal(unlock ? "unlock" : "lock").then(argument("player", EntityArgument.player()).then(dimension));
    }

    private static int changed(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        dev.riftgun.service.RandomRiftManager.recheckNavigation(player);
        var data = dev.riftgun.data.PortalDataStore.load(player);
        dev.riftgun.data.PortalDataStore.save(player, data);
        PortalClientSync.snapshot(player, false);
        context.getSource().sendSuccess(() -> Component.translatable(
            "command.riftgun.adventure.updated", player.getDisplayName()), true);
        return 1;
    }
}
