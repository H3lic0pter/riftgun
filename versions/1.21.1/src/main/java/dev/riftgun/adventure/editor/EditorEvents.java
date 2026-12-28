package dev.riftgun.adventure.editor;

import dev.riftgun.RiftGun;
import dev.riftgun.adventure.structure.BuildJobs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = RiftGun.MOD_ID)
public final class EditorEvents {
    private EditorEvents() {}

    @SubscribeEvent public static void tick(ServerTickEvent.Post event) { BuildJobs.tick(); }

    @SubscribeEvent public static void stop(ServerStoppedEvent event) {
        BuildJobs.stop();
        BuildCommands.invalidateNames();
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) BuildCommands.login(player);
    }

    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        BuildCommands.register(event.getDispatcher());
    }

    @SubscribeEvent public static void marker(PlayerInteractEvent.RightClickBlock event) {
        String type = BuildCommands.marker(event.getItemStack());
        if (type.isEmpty()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getEntity() instanceof ServerPlayer player)
            BuildCommands.mark(player, type, event.getPos(), event.getHitVec().getDirection());
    }
}
