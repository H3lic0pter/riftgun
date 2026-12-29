package dev.riftgun.acid;

import dev.riftgun.core.config.RiftConfigs;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Server thread only. Vanilla effects own persistence. No entity is retained by its exposure. */
public final class CorrosionController {
    private static final Map<LivingEntity, Contact> CONTACTS = new WeakHashMap<>();
    private static final Map<ServerLevel, LinkedHashSet<LivingEntity>> QUEUES = new WeakHashMap<>();
    private static final int RENEWAL = 20;
    private record Mist(long until, java.util.UUID owner) {}
    private static final Map<LivingEntity, Mist> MIST = new WeakHashMap<>();

    static long coveredUntil(LivingEntity target) {
        var old = MIST.get(target);
        return old == null ? Long.MIN_VALUE : old.until();
    }

    public static void eatStew(net.minecraft.server.level.ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || CorrosionPolicy.forType(player.getType()).cap() == 0) return;
        var active = player.getEffect(AcidContent.CORROSION);
        int duration = 3 * 60 * 20;
        if (active != null && (active.isInfiniteDuration() || active.getDuration() >= duration)) return;
        // Refresh the actual tier. Adding tier I to a stronger effect would queue a hidden fallback.
        int amplifier = active == null ? 0 : active.getAmplifier();
        player.addEffect(new MobEffectInstance(AcidContent.CORROSION, duration, amplifier));
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    public static void mist(LivingEntity target, long until, java.util.UUID owner) {
        var old = MIST.get(target);
        if (old == null || old.until() <= until) MIST.put(target, new Mist(until, owner));
    }

    // Keep this snapshot local to the actual effect change. Equipment updates,
    // reloading saved attributes and swapping a core never enter this path.
    public record CoreGain(float current, float previousMax) {
        public void apply(LivingEntity player) {
            float gain = player.getMaxHealth() - previousMax;
            if (gain > 0 && player.isAlive()) player.setHealth(current + gain);
        }
    }

    public static CoreGain beforeChange(LivingEntity entity, MobEffectInstance effect, boolean added) {
        if (!(effect.getEffect().value() instanceof CorrosionEffect corrosion)
                || !(entity instanceof Player) || !(entity.level() instanceof ServerLevel)) return null;
        // On End return the attribute map is prepared before inventory transfer.
        // Keep that inversion while the vanilla copy replays its effects.
        if (added && CorrosionEffect.isInverted(entity.getAttributes())
                && CorrosionEffect.coreLevel(entity.getAttribute(Attributes.MAX_HEALTH)) > 0) return null;
        boolean core = CorrosionEffect.hasCore(entity);
        CorrosionEffect.setInverted(entity.getAttributes(), core);
        if (!core || !entity.isAlive()) return null;

        var health = entity.getAttribute(Attributes.MAX_HEALTH);
        var marker = health.getModifier(CorrosionEffect.ID);
        if (added) {
            // A transfer may already have installed the saved modifier.
            if (marker != null) return null;
        } else {
            int previous = CorrosionEffect.previousLevel(health);
            if (previous == 0 || previous >= effect.getAmplifier() + 1) return null;
            if (marker.amount() != 0) {
                // A same-tick pickup only gets the delta above the inverted old level.
                corrosion.addAttributeModifiers(entity.getAttributes(), previous - 1);
            }
        }
        return new CoreGain(entity.getHealth(), entity.getMaxHealth());
    }

    private static final class Contact {
        final CorrosionRules.Exposure exposure;
        int level;
        long deadline = Long.MIN_VALUE;
        boolean immersed;
        boolean pendingGain;
        java.util.UUID sprayer;

        Contact(LivingEntity entity, MobEffectInstance effect) {
            level = effect == null ? 1 : effect.getAmplifier() + 1;
            // Recompute the time baseline just once after loading an existing effect.
            var health = entity.getAttribute(Attributes.MAX_HEALTH);
            var modifier = health.getModifier(CorrosionEffect.ID);
            if (modifier != null) health.removeModifier(CorrosionEffect.ID);
            exposure = new CorrosionRules.Exposure(entity.getMaxHealth());
            if (modifier != null) health.addPermanentModifier(modifier);
        }
    }

    public static boolean inAcid(net.minecraft.world.entity.Entity entity) {
        //? if >=1.21.11 {
        /*return entity.getFluidHeight(AcidContent.TYPE.get()) > 0;
        *///?} else {
        return entity.getFluidTypeHeight(AcidContent.TYPE.get()) > 0;
        //?}
    }

    // Dragon parts have no independent base tick or fluid tracker. Attribute contact to the parent.
    private static boolean touchesAcidPart(LivingEntity entity, ServerLevel world) {
        if (!(entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon)) return false;
        for (var part : dragon.getSubEntities()) {
            var box = part.getBoundingBox().deflate(0.001);
            for (var pos : net.minecraft.core.BlockPos.betweenClosed(
                    net.minecraft.core.BlockPos.containing(box.minX, box.minY, box.minZ),
                    net.minecraft.core.BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
                if (!world.hasChunkAt(pos)) continue;
                var fluid = world.getFluidState(pos);
                if (fluid.getType().isSame(AcidContent.SOURCE.get())
                        && pos.getY() + fluid.getHeight(world, pos) > box.minY) return true;
            }
        }
        return false;
    }

    public static void observe(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel world) || !entity.isAlive()) return;
        long now = world.getGameTime();
        Mist cloud = MIST.get(entity);
        boolean mist = cloud != null && cloud.until() > now;
        if (cloud != null && !mist) MIST.remove(entity);
        boolean liquid = inAcid(entity) || touchesAcidPart(entity, world);
        boolean wet = liquid || mist;
        var effect = entity.getEffect(AcidContent.CORROSION);
        if (!wet && effect == null && !CONTACTS.containsKey(entity)) return;
        var policy = CorrosionPolicy.forType(entity.getType());
        if (policy.cap() == 0 || entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            CONTACTS.remove(entity);
            if (effect != null) entity.removeEffect(AcidContent.CORROSION);
            return;
        }

        boolean core = CorrosionEffect.hasCore(entity);
        if (entity instanceof Player) {
            boolean changed = CorrosionEffect.setInverted(entity.getAttributes(), core);
            if (changed && core && effect != null && effect.getAmplifier() == 9
                    && entity instanceof net.minecraft.server.level.ServerPlayer player)
                dev.riftgun.adventure.progression.AcidProgress.coreEquipped(player);
            var marker = entity.getAttribute(Attributes.MAX_HEALTH).getModifier(CorrosionEffect.ID);
            if (effect != null && (changed || marker == null || (marker.amount() == 0) != core)) {
                AcidContent.CORROSION.get().addAttributeModifiers(entity.getAttributes(), effect.getAmplifier());
                if (entity.getHealth() > entity.getMaxHealth()) entity.setHealth(entity.getMaxHealth());
            }
        }
        Contact contact = CONTACTS.get(entity);
        if (contact == null) {
            if (!wet && effect.getAmplifier() < policy.cap()) return;
            contact = new Contact(entity, effect);
            CONTACTS.put(entity, contact);
        }
        if (effect != null) contact.level = Math.max(contact.level, effect.getAmplifier() + 1);
        contact.level = Math.min(contact.level, policy.cap());
        boolean exited = contact.immersed && !wet;
        contact.immersed = wet;
        if (wet) {
            contact.deadline = Math.max(contact.deadline, now + (liquid ? CorrosionRules.DURATION : 600));
            contact.level = contact.exposure.advance(now, contact.level, policy.speed() * (mist ? 2 : 1), policy.cap(), core);
        }
        if (effect != null && !exited && effect.getAmplifier() + 1 == contact.level
                && (!wet || effect.isInfiniteDuration() || effect.getDuration() > contact.deadline - now - RENEWAL)) return;
        // A renewal can sit in the queue before a real gain. Lock only the first gain's source.
        if (!contact.pendingGain && (effect == null || effect.getAmplifier() + 1 < contact.level)) {
            contact.pendingGain = true;
            contact.sprayer = mist ? cloud.owner() : null;
        }
        if (entity instanceof Player) apply(entity, contact, now);
        else QUEUES.computeIfAbsent(world, ignored -> new LinkedHashSet<>()).add(entity);
    }

    public static void flush(ServerLevel world) {
        MistBatch.scheduled(world);
        var queue = QUEUES.get(world);
        if (queue == null) return;
        int budget = RiftConfigs.server().corrosion().budget();
        while (!queue.isEmpty() && budget-- > 0) {
            LivingEntity entity = queue.removeFirst();
            var contact = CONTACTS.get(entity);
            if (contact != null && entity.level() == world && entity.isAlive()) {
                apply(entity, contact, world.getGameTime());
            }
        }
        if (queue.isEmpty()) QUEUES.remove(world);
    }

    private static void apply(LivingEntity entity, Contact contact, long now) {
        var active = entity.getEffect(AcidContent.CORROSION);
        int remaining = active == null ? 0 : active.getDuration();
        if (contact.deadline > now) remaining = Math.max(remaining, (int) (contact.deadline - now));
        if (active != null && active.isInfiniteDuration()) remaining = -1;
        if (remaining == 0) {
            CONTACTS.remove(entity);
            return;
        }
        var sprayer = contact.sprayer;
        contact.pendingGain = false;
        contact.sprayer = null;
        if (active != null && active.getAmplifier() + 1 == contact.level && active.getDuration() == remaining) return;
        // Both vanilla bosses override addEffect to reject ordinary potions.
        var next = new MobEffectInstance(AcidContent.CORROSION, remaining, contact.level - 1);
        entity.forceAddEffect(next, null);
        if ((active == null || active.getAmplifier() < next.getAmplifier()) && entity.getEffect(AcidContent.CORROSION) == next)
            dev.riftgun.adventure.progression.AcidProgress.applied(entity, contact.level, sprayer);
        if (entity.getHealth() > entity.getMaxHealth()) entity.setHealth(entity.getMaxHealth());
    }

    public static void finish(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel)) return;
        CONTACTS.remove(entity);
        if (entity instanceof net.minecraft.server.level.ServerPlayer player) dev.riftgun.adventure.progression.AcidProgress.finish(player);
        CorrosionEffect.setInverted(entity.getAttributes(), false);
        if (entity instanceof Player || !entity.isAlive()) return;
        var health = entity.getAttribute(Attributes.MAX_HEALTH);
        if (health.getModifier(CorrosionEffect.ID) == null) return;
        float reduced = entity.getMaxHealth();
        float current = entity.getHealth();
        health.removeModifier(CorrosionEffect.ID);
        entity.setHealth(CorrosionRules.restore(current, reduced, entity.getMaxHealth()));
    }

    public static void leave(net.minecraft.world.entity.Entity entity) {
        if (!(entity.level() instanceof ServerLevel world) || !(entity instanceof LivingEntity living)) return;
        MIST.remove(living);
        CONTACTS.remove(living);
        var queue = QUEUES.get(world);
        if (queue != null) queue.remove(living);
    }

    public static void unload(ServerLevel level) {
        MistBatch.unload(level);
        QUEUES.remove(level);
    }

    public static void clear() {
        MistBatch.clear();
        MIST.clear();
        CONTACTS.clear();
        QUEUES.clear();
        CorrosionPolicy.invalidate();
    }

    private CorrosionController() {}
}
