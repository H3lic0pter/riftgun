package dev.riftgun.acid;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;

final class CoreChecks {
    static void run(ServerLevel world) {
        var profile = new GameProfile(UUID.randomUUID(), "CoreTest");
        var player = new FakePlayer(world, profile);
        player.getInventory().setItem(9, AcidContent.CORE.get().getDefaultInstance());
        player.setHealth(10);
        player.addEffect(corrosion(10));
        check(player, 24, 34, "Injured first application");

        var data = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
            net.minecraft.util.ProblemReporter.DISCARDING, world.registryAccess());
        player.saveWithoutId(data);
        var loaded = new FakePlayer(world, profile);
        loaded.load(net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING, world.registryAccess(), data.buildResult()));
        CorrosionController.observe(loaded);
        check(loaded, 24, 34, "Reload");
        var transferred = new FakePlayer(world, profile);
        transferred.restoreFrom(loaded, true);
        CorrosionController.observe(transferred);
        check(transferred, 24, 34, "End return");

        player.setHealth(15);
        player.forceAddEffect(corrosion(10), null);
        check(player, 15, 34, "Duration refresh");
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        var equipment = new AttributeModifier(Identifier.fromNamespaceAndPath("riftgun", "test_health"),
            20, AttributeModifier.Operation.ADD_VALUE);
        health.addTransientModifier(equipment);
        CorrosionController.observe(player);
        check(player, 15, 58, "Equipment");
        player.forceAddEffect(corrosion(5), null);
        check(player, 15, 45, "Downgrade");
        player.addEffect(corrosion(10));
        check(player, 28, 58, "Upgrade with equipment");
        health.removeModifier(equipment.id());
        player.forceAddEffect(corrosion(9), null);
        player.forceAddEffect(corrosion(10), null);
        check(player, 30, 34, "Upgrade above base health");
        player.setHealth(12);
        player.removeEffect(AcidContent.CORROSION);
        check(player, 12, 20, "Removal below base health");

        player.getInventory().setItem(9, ItemStack.EMPTY);
        player.forceAddEffect(corrosion(3), null);
        player.setHealth(7);
        player.getInventory().setItem(9, AcidContent.CORE.get().getDefaultInstance());
        CorrosionController.observe(player);
        check(player, 7, 23, "Mid-effect pickup");
        player.forceAddEffect(corrosion(4), null);
        check(player, 8, 24, "Upgrade after pickup");
        player.getInventory().setItem(9, ItemStack.EMPTY);
        CorrosionController.observe(player);
        player.getInventory().setItem(9, AcidContent.CORE.get().getDefaultInstance());
        player.addEffect(corrosion(7));
        check(player, 12, 28, "Pickup and upgrade within one tick");

        player.inventoryMenu.clicked(9, 0, ContainerInput.PICKUP, player);
        CorrosionController.observe(player);
        check(player, 12, 28, "Inventory cursor");
        player.inventoryMenu.clicked(9, 0, ContainerInput.PICKUP, player);
        var chest = ChestMenu.oneRow(1, player.getInventory());
        player.containerMenu = chest;
        chest.clicked(9, 0, ContainerInput.PICKUP, player);
        CorrosionController.observe(player);
        check(player, 12, 28, "Chest cursor");
        chest.clicked(0, 0, ContainerInput.PICKUP, player);
        CorrosionController.observe(player);
        check(player, 7, 7, "Stored in chest");
        chest.clicked(0, 0, ContainerInput.PICKUP, player);
        CorrosionController.observe(player);
        check(player, 7, 28, "Picked up from chest");
        chest.clicked(AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, 0, ContainerInput.PICKUP, player);
        CorrosionController.observe(player);
        check(player, 7, 7, "Dropped from cursor");
    }

    private static MobEffectInstance corrosion(int level) {
        return new MobEffectInstance(AcidContent.CORROSION, 1200, level - 1);
    }

    private static void check(FakePlayer player, float current, float limit, String action) {
        if (player.getHealth() != current || player.getMaxHealth() != limit) {
            throw new IllegalStateException(action + " expected " + current + "/" + limit
                + ", got " + player.getHealth() + "/" + player.getMaxHealth());
        }
    }

    private CoreChecks() {}
}
