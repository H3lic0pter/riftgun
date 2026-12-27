package dev.riftgun.adventure;

import dev.riftgun.core.nbt.Nbt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
//? if <1.21.11 {
import net.minecraft.resources.ResourceLocation;
//?} else {
/*import net.minecraft.resources.Identifier;
*///?}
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

    //? if <1.21.11 {
    public static boolean has(ServerPlayer player, ResourceLocation id, Scope scope) {
    //?} else {
    /*public static boolean has(ServerPlayer player, Identifier id, Scope scope) {
    *///?}
        return has(player.getPersistentData(), id, scope);
    }

    static CompoundTag flags(ServerPlayer player) {
        return Nbt.getCompound(Nbt.getCompound(player.getPersistentData(), Player.PERSISTED_NBT_TAG), KEY);
    }

    //? if <1.21.11 {
    static boolean has(CompoundTag data, ResourceLocation id, Scope scope) {
        int flags = data.getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY).getInt(id.toString());
    //?} else {
    /*static boolean has(CompoundTag data, Identifier id, Scope scope) {
        int flags = data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).getCompoundOrEmpty(KEY).getIntOr(id.toString(), 0);
    *///?}
        return (flags & scope.mask) == scope.mask;
    }

    //? if <1.21.11 {
    static boolean update(CompoundTag data, ResourceLocation id, Scope scope, boolean unlock) {
        var saved = data.getCompound(Player.PERSISTED_NBT_TAG);
        var access = saved.getCompound(KEY);
    //?} else {
    /*static boolean update(CompoundTag data, Identifier id, Scope scope, boolean unlock) {
        var saved = data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        var access = saved.getCompoundOrEmpty(KEY);
    *///?}
        String key = id.toString();
        int previous = Nbt.getInt(access, key);
        int flags = unlock ? previous | scope.mask : previous & ~scope.mask;
        if (previous == flags) return false;
        if (flags == 0) access.remove(key);
        else access.putInt(key, flags);
        saved.put(KEY, access);
        data.put(Player.PERSISTED_NBT_TAG, saved);
        return true;
    }

    static void reset(CompoundTag data) {
        Nbt.getCompound(data, Player.PERSISTED_NBT_TAG).remove(KEY);
    }

    //? if <1.21.11 {
    public static java.util.function.Predicate<ResourceLocation> navigationFilter(ServerPlayer player, ItemStack gun) {
    //?} else {
    /*public static java.util.function.Predicate<Identifier> navigationFilter(ServerPlayer player, ItemStack gun) {
    *///?}
        boolean bypass = AdventureDimensions.bypassRestrictions(player, gun);
        return id -> bypass || !AdventureDimensions.all().containsKey(id) || has(player, id, Scope.NAVIGATION);
    }

    //? if <1.21.11 {
    public static boolean canNavigate(ServerPlayer player, ItemStack gun, ResourceLocation id) {
    //?} else {
    /*public static boolean canNavigate(ServerPlayer player, ItemStack gun, Identifier id) {
    *///?}
        if (!AdventureDimensions.all().containsKey(id)) return true;
        return has(player, id, Scope.NAVIGATION) || AdventureDimensions.bypassRestrictions(player, gun);
    }

    public static void arrived(ServerPlayer player) {
        var id = DimensionIds.of(player.level().dimension());
        if (AdventureDimensions.all().containsKey(id)
                && update(player.getPersistentData(), id, Scope.NAVIGATION, true)) {
            var label = Component.translatableWithFallback(id.toLanguageKey("dimension"), id.toString());
            dev.riftgun.core.msg.Msg.displayClientMessage(player, Component.translatable("message.riftgun.navigation_unlocked", label), true);
        }
    }
}
