package dev.riftgun.adventure;

import dev.riftgun.core.nbt.Nbt;
import dev.riftgun.core.msg.Msg;
import dev.riftgun.RiftGun;
import dev.riftgun.data.Destination;
import dev.riftgun.data.PortalDataStore;
import dev.riftgun.data.PortalPlayerData;
import dev.riftgun.fuel.PortalGunComponents;
import dev.riftgun.service.PortalClientSync;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
//? if <1.21.11 {
import net.minecraft.resources.ResourceLocation;
//?} else {
/*import net.minecraft.resources.Identifier;
*///?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemLore;

public final class AdventureNotes {
    private static final String TYPE = "riftgun:entrance";
    private AdventureNotes() {}

    //? if <1.21.11 {
    public static Component label(ResourceLocation id) {
    //?} else {
    /*public static Component label(Identifier id) {
    *///?}
        return Component.translatableWithFallback(id.toLanguageKey("dimension"), id.toString());
    }

    //? if <1.21.11 {
    public static ItemStack create(ResourceLocation id) {
    //?} else {
    /*public static ItemStack create(Identifier id) {
    *///?}
        ItemStack note = new ItemStack(RiftGun.coordinateNote());
        CompoundTag payload = new CompoundTag();
        payload.putString("Type", TYPE);
        payload.putString("Dimension", id.toString());
        note.set(PortalGunComponents.COORDINATE_SNAPSHOT, payload);
        //? if <1.21.11 {
        note.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1));
        //?} else {
        /*note.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(1F), List.of(), List.of(), List.of()));
        *///?}
        note.set(DataComponents.RARITY, net.minecraft.world.item.Rarity.UNCOMMON);
        note.set(DataComponents.ITEM_NAME, Component.translatable("item.riftgun.entrance_note", label(id)));
        note.set(DataComponents.LORE, new ItemLore(List.of(
            Component.translatable("tooltip.riftgun.entrance_note", label(id)),
            Component.translatable("tooltip.riftgun.entrance_search"))));
        return note;
    }

    private static CompoundTag catalog(ServerPlayer player) {
        CompoundTag catalog = new CompoundTag();
        AdventureDimensions.all().forEach((id, def) -> {
            if (player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id)) == null) return;
            CompoundTag entry = new CompoundTag();
            entry.putString("Icon", def.icon().toString());
            entry.putBoolean("Explored", AdventureAccess.has(player, id, AdventureAccess.Scope.NAVIGATION));
            catalog.put(id.toString(), entry);
        });
        return catalog;
    }

    public static boolean special(ItemStack stack) {
        var tag = stack.get(PortalGunComponents.COORDINATE_SNAPSHOT);
        return tag != null && TYPE.equals(Nbt.getString(tag, "Type"));
    }

    public static boolean use(ServerPlayer player, ItemStack stack) {
        var tag = stack.get(PortalGunComponents.COORDINATE_SNAPSHOT);
        if (!special(stack)) return false;
        //? if <1.21.11 {
        var id = ResourceLocation.tryParse(tag.getString("Dimension"));
        //?} else {
        /*var id = Identifier.tryParse(tag.getStringOr("Dimension", ""));
        *///?}
        if (id == null || !AdventureDimensions.all().containsKey(id)
                || player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id)) == null) {
            Msg.displayClientMessage(player, Component.translatable("message.riftgun.dimension_unavailable"), true);
            return false;
        }
        if (!AdventureAccess.update(player.getPersistentData(), id, AdventureAccess.Scope.ENTRANCE, true)) {
            Msg.displayClientMessage(player, Component.translatable("message.riftgun.entrance_known", label(id)), true);
            return false;
        }
        var data = PortalDataStore.load(player);
        data.expandedGroups().add(PortalPlayerData.ADVENTURE_SECTION_ID);
        PortalDataStore.save(player, data);
        PortalClientSync.snapshot(player, false);
        Msg.displayClientMessage(player, Component.translatable("message.riftgun.entrance_unlocked", label(id)), true);
        //? if <1.21.11 {
        player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1);
        //?} else {
        /*player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
            net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.EXPERIENCE_ORB_PICKUP),
            SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), 0.6f, 1, player.getRandom().nextLong()));
        *///?}
        return true;
    }

    // Values never retain their player. Both the recipe reload and permission changes
    // invalidate this projection; pins are applied separately from player storage.
    private static final java.util.Map<ServerPlayer, View> VIEWS = new java.util.WeakHashMap<>();
    private record View(Object definitions, CompoundTag flags, List<Destination> entries, CompoundTag catalog) {}

    private static View view(ServerPlayer player) {
        var definitions = AdventureDimensions.all();
        var flags = AdventureAccess.flags(player);
        var cached = VIEWS.get(player);
        if (cached != null && cached.definitions() == definitions && cached.flags().equals(flags)) return cached;

        var entries = new java.util.ArrayList<Destination>();
        for (var def : definitions.values()) {
            var id = def.dimension();
            if (!AdventureAccess.has(player, id, AdventureAccess.Scope.ENTRANCE)) continue;
            var key = ResourceKey.create(Registries.DIMENSION, id);
            if (player.level().getServer().getLevel(key) == null) continue;
            var uuid = UUID.nameUUIDFromBytes((TYPE + "/" + id).getBytes(StandardCharsets.UTF_8));
            entries.add(new Destination(uuid, label(id).getString(), PortalPlayerData.ADVENTURE_SECTION_ID,
                key, 0, 0, 0, 0, 0, 0, false, true, null));
        }
        var result = new View(definitions, flags.copy(), List.copyOf(entries), catalog(player));
        VIEWS.put(player, result);
        return result;
    }

    public static List<Destination> entries(ServerPlayer player) {
        return view(player).entries();
    }

    private static final java.util.Map<ServerPlayer, View> SENT = new java.util.WeakHashMap<>();

    public static void appendCatalog(ServerPlayer player, CompoundTag packet) {
        var current = view(player);
        if (SENT.put(player, current) != current) packet.put("Adventure", current.catalog());
    }
}
