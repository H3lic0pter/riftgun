package dev.riftgun.adventure;

import dev.riftgun.config.ServerConfig;
import dev.riftgun.module.PortalGunModules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The two flags are permanent discoveries, never derived from an advancement or an equipped gun. */
public final class AdventureAccess {
    private static final String KEY = "riftgun:adventure_access";
    public static final String LOCKED = "message.riftgun.navigation_locked";

    public enum Scope {
        ENTRANCE(1), NAVIGATION(2), BOTH(3);

        final int mask;
        Scope(int mask) { this.mask = mask; }
    }

    private AdventureAccess() {}

    public static boolean has(ServerPlayer player, ResourceLocation id, Scope scope) {
        return has(player.getPersistentData(), id, scope);
    }

    static boolean has(CompoundTag data, ResourceLocation id, Scope scope) {
        int flags = data.getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY).getInt(id.toString());
        return (flags & scope.mask) == scope.mask;
    }

    static boolean update(CompoundTag data, ResourceLocation id, Scope scope, boolean unlock) {
        var saved = data.getCompound(Player.PERSISTED_NBT_TAG);
        var access = saved.getCompound(KEY);
        String key = id.toString();
        int previous = access.getInt(key);
        int flags = unlock ? previous | scope.mask : previous & ~scope.mask;
        if (previous == flags) return false;
        if (flags == 0) access.remove(key);
        else access.putInt(key, flags);
        saved.put(KEY, access);
        data.put(Player.PERSISTED_NBT_TAG, saved);
        return true;
    }

    static void reset(CompoundTag data) {
        data.getCompound(Player.PERSISTED_NBT_TAG).remove(KEY);
    }

    public static boolean canNavigate(ServerPlayer player, ItemStack gun, ResourceLocation id) {
        if (!AdventureDimensions.all().containsKey(id)) return true;
        var config = ServerConfig.VALUES;
        return !config.adventureRestrictions.get()
            || has(player, id, Scope.NAVIGATION)
            || config.adventureCreativeBypass.get() && player.isCreative()
            || config.adventureModuleBypass.get() && PortalGunModules.hasCreativeModule(PortalGunModules.load(gun));
    }

    public static void arrived(ServerPlayer player) {
        var id = player.level().dimension().location();
        if (AdventureDimensions.all().containsKey(id)
                && update(player.getPersistentData(), id, Scope.NAVIGATION, true)) {
            var label = Component.translatableWithFallback(id.toLanguageKey("dimension"), id.toString());
            player.displayClientMessage(Component.translatable("message.riftgun.navigation_unlocked", label), true);
        }
    }
}
