package dev.riftgun.adventure;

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
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemLore;

public final class AdventureNotes {
    private static final String TYPE = "riftgun:entrance";
    private AdventureNotes() {}

    public static Component label(Identifier id) {
        return Component.translatableWithFallback(id.toLanguageKey("dimension"), id.toString());
    }

    public static ItemStack create(Identifier id) {
        ItemStack note = new ItemStack(RiftGun.coordinateNote());
        CompoundTag payload = new CompoundTag();
        payload.putString("Type", TYPE);
        payload.putString("Dimension", id.toString());
        note.set(PortalGunComponents.COORDINATE_SNAPSHOT, payload);
        note.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(1F), List.of(), List.of(), List.of()));
        note.set(DataComponents.ITEM_NAME, Component.translatable("item.riftgun.entrance_note", label(id)));
        note.set(DataComponents.LORE, new ItemLore(List.of(
            Component.translatable("tooltip.riftgun.entrance_note", label(id)),
            Component.translatable("tooltip.riftgun.entrance_search"))));
        return note;
    }

    public static CompoundTag catalog(ServerPlayer player) {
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
        return tag != null && TYPE.equals(tag.getStringOr("Type", ""));
    }

    public static boolean use(ServerPlayer player, ItemStack stack) {
        var tag = stack.get(PortalGunComponents.COORDINATE_SNAPSHOT);
        if (!special(stack)) return false;
        var id = Identifier.tryParse(tag.getStringOr("Dimension", ""));
        if (id == null || !AdventureDimensions.all().containsKey(id)
                || player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id)) == null) {
            player.sendSystemMessage(Component.translatable("message.riftgun.dimension_unavailable"), true);
            return false;
        }
        if (!AdventureAccess.update(player.getPersistentData(), id, AdventureAccess.Scope.ENTRANCE, true)) {
            player.sendSystemMessage(Component.translatable("message.riftgun.entrance_known", label(id)), true);
            return false;
        }
        var data = PortalDataStore.load(player);
        data.expandedGroups().add(PortalPlayerData.ADVENTURE_SECTION_ID);
        PortalDataStore.save(player, data);
        PortalClientSync.snapshot(player, false);
        player.sendSystemMessage(Component.translatable("message.riftgun.entrance_unlocked", label(id)), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1);
        return true;
    }

    // Rebuild before each server operation. Only the pin and selection are reusable.
    public static void refresh(ServerPlayer player, PortalPlayerData data) {
        var old = data.destinations().stream().filter(Destination::adventure).toList();
        data.destinations().removeAll(old);
        for (var def : AdventureDimensions.all().values()) {
            var id = def.dimension();
            if (!AdventureAccess.has(player, id, AdventureAccess.Scope.ENTRANCE)) continue;
            var key = ResourceKey.create(Registries.DIMENSION, id);
            if (player.level().getServer().getLevel(key) == null) continue;
            var uuid = UUID.nameUUIDFromBytes((TYPE + "/" + id).getBytes(StandardCharsets.UTF_8));
            boolean pinned = old.stream().anyMatch(d -> d.id().equals(uuid) && d.pinned());
            data.destinations().add(new Destination(uuid, label(id).getString(), PortalPlayerData.ADVENTURE_SECTION_ID,
                key, 0, 0, 0, 0, 0, 0, pinned, true, null));
        }
        if (old.stream().anyMatch(d -> d.id().equals(data.selectedDestinationId())) &&
                data.destination(data.selectedDestinationId()).isEmpty()) data.selectedDestinationId(null);
        if (old.stream().anyMatch(d -> d.id().equals(data.lastViewedDestinationId())) &&
                data.destination(data.lastViewedDestinationId()).isEmpty()) data.lastViewedDestinationId(null);
    }
}
