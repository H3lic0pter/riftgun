package dev.riftgun.acid;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class CorrosionEffect extends MobEffect {
    //? if >=1.21.11 {
    /*public static final net.minecraft.resources.Identifier ID =
        net.minecraft.resources.Identifier.fromNamespaceAndPath("riftgun", "corrosion");
    *///?} else {
    public static final net.minecraft.resources.ResourceLocation ID =
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("riftgun", "corrosion");
    //?}

    // The attribute map has no owner pointer. Keep only live server-side inversions here.
    private static final java.util.Set<AttributeMap> INVERTED =
        java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static final java.util.List<AttributeModifier> LEVELS = java.util.stream.IntStream.rangeClosed(1, 10)
        .mapToObj(level -> new AttributeModifier(ID.withSuffix("_core_" + level), 0,
            AttributeModifier.Operation.ADD_VALUE)).toList();

    public static boolean hasCore(net.minecraft.world.entity.Entity entity) {
        if (!(entity instanceof net.minecraft.world.entity.player.Player player)) return false;
        if (player.getOffhandItem().is(AcidContent.CORE.get())) return true;
        // The cursor belongs to the player even when the open menu is a chest.
        if (player.containerMenu.getCarried().is(AcidContent.CORE.get())) return true;
        for (int slot = 0; slot < 36; slot++) {
            if (player.getInventory().getItem(slot).is(AcidContent.CORE.get())) return true;
        }
        return false;
    }

    public static boolean isInverted(AttributeMap map) { return INVERTED.contains(map); }

    public static boolean setInverted(AttributeMap map, boolean enabled) {
        return enabled ? INVERTED.add(map) : INVERTED.remove(map);
    }

    // Zero-valued, synchronized level markers let both sides calculate from the final
    // equipment-adjusted maximum without modifying base health or recursively querying it.
    public static int coreLevel(net.minecraft.world.entity.ai.attributes.AttributeInstance health) {
        for (int i = 0; i < LEVELS.size(); i++) {
            if (health.getModifier(LEVELS.get(i).id()) != null) return i + 1;
        }
        return 0;
    }

    public static boolean matchesLevel(net.minecraft.world.entity.LivingEntity entity, int amplifier) {
        var health = entity.getAttribute(Attributes.MAX_HEALTH);
        var marker = health.getModifier(ID);
        if (marker == null || amplifier < 0 || amplifier >= LEVELS.size()) return false;
        if (hasCore(entity)) return marker.amount() == 0 && health.getModifier(LEVELS.get(amplifier).id()) != null;
        return marker.amount() == CorrosionRules.remaining(amplifier + 1) / 100.0 - 1;
    }

    // addEffect mutates the instance before onEffectUpdated. The old modifier is
    // still installed here, even if the player just picked up a core this tick.
    static int previousLevel(net.minecraft.world.entity.ai.attributes.AttributeInstance health) {
        var modifier = health.getModifier(ID);
        if (modifier == null) return 0;
        if (modifier.amount() == 0) return coreLevel(health);
        for (int level = 1; level <= CorrosionRules.MAX_LEVEL; level++) {
            if (modifier.amount() == CorrosionRules.remaining(level) / 100.0 - 1) return level;
        }
        return 0;
    }

    public CorrosionEffect() {
        super(MobEffectCategory.HARMFUL, 0x99d428);
    }

    @Override
    public void addAttributeModifiers(AttributeMap map, int amplifier) {
        var health = map.getInstance(Attributes.MAX_HEALTH);
        if (health == null) return;
        removeAttributeModifiers(map);
        if (INVERTED.contains(map)) {
            health.addPermanentModifier(LEVELS.get(Math.clamp(amplifier, 0, 9)));
            health.addPermanentModifier(new AttributeModifier(ID, 0, AttributeModifier.Operation.ADD_VALUE));
            return;
        }
        double multiplier = CorrosionRules.remaining(amplifier + 1) / 100.0;
        health.addPermanentModifier(new AttributeModifier(ID, multiplier - 1,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    @Override
    public void removeAttributeModifiers(AttributeMap map) {
        var health = map.getInstance(Attributes.MAX_HEALTH);
        if (health == null) return;
        var marker = health.getModifier(ID);
        if (marker != null && marker.amount() == 0) {
            for (var level : LEVELS) health.removeModifier(level.id());
        }
        health.removeModifier(ID);
    }
}
