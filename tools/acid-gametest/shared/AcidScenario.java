package dev.riftgun.acid;

import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

final class AcidScenario {
    static void run(GameTestHelper helper, Function<EntityType<?>, LivingEntity> spawn) {
        run(helper, spawn, Blocks.DIRT, Blocks.STONE, 20);
    }

    static void run(GameTestHelper helper, Function<EntityType<?>, LivingEntity> spawn,
                    net.minecraft.world.level.block.Block surface, net.minecraft.world.level.block.Block substrate, float fullCoreHealth) {
        var world = helper.getLevel();
        dev.riftgun.service.SeaScenario.run(helper, surface, substrate);
        StressChecks.run(helper, spawn);
        var capped = spawn.apply(EntityType.COW);
        var health = capped.getAttribute(Attributes.MAX_HEALTH);
        health.setBaseValue(1000);
        var extra = new AttributeModifier(dev.riftgun.adventure.DimensionIds.parse("riftgun:test_bonus"),
            200, AttributeModifier.Operation.ADD_VALUE);
        health.addTransientModifier(extra);
        double cap = capped.getMaxHealth();
        for (int stage = 1; stage <= 10; stage++) {
            capped.forceAddEffect(new MobEffectInstance(AcidContent.CORROSION, 1200, stage - 1), null);
            if (capped.getMaxHealth() != CorrosionRules.limit(cap, stage))
                throw new AssertionError("Over-cap corrosion " + stage + ": " + capped.getMaxHealth());
            health.removeModifier(extra.id());
            if (capped.getMaxHealth() != CorrosionRules.limit(1000, stage))
                throw new AssertionError("Equipment change during corrosion " + stage);
            health.addTransientModifier(extra);
        }
        capped.removeEffect(AcidContent.CORROSION);
        if (capped.getMaxHealth() != cap) throw new AssertionError("Capped health not restored");
        capped.discard();
        for (var type : List.of(EntityType.COW, EntityType.WITHER, EntityType.ENDER_DRAGON)) {
            var entity = spawn.apply(type);
            float normal = entity.getMaxHealth();
            for (int level = 1; level <= 10; level++) {
                entity.forceAddEffect(new MobEffectInstance(AcidContent.CORROSION, 1200, level - 1), null);
                if (entity.getMaxHealth() != CorrosionRules.limit(normal, level)) {
                    throw new IllegalStateException(type + " level " + level + " HP " + entity.getMaxHealth());
                }
            }
            entity.setHealth(0.5f);
            entity.removeEffect(AcidContent.CORROSION);
            if (entity.getHealth() != normal / 2) throw new IllegalStateException("Bad recovery for " + type);
        }

        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(world);
        var sprayer = new net.minecraft.world.item.ItemStack(AcidContent.SPRAYER.get());
        var acid = AcidContent.BUCKET.get().getDefaultInstance();
        var empty = SprayerFluids.drainedCopy(acid);
        if (empty == null || !empty.is(net.minecraft.world.item.Items.BUCKET)
                || !acid.is(AcidContent.BUCKET.get())) throw new IllegalStateException("Container remainder");
        SprayerFluids.fill(sprayer);
        for (int i = 0; i < 25; i++) SprayerFluids.consume(sprayer, SprayerFluids.SHOT);
        if (SprayerFluids.amount(sprayer) != 0) throw new IllegalStateException("Capacity");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sprayer);
        player.setShiftKeyDown(true);
        new dev.riftgun.network.SprayerModePayload(false).toggle(player);
        if (!dev.riftgun.fuel.PortalGunMode.bucketMode(sprayer)) throw new IllegalStateException("Bucket mode");
        player.setShiftKeyDown(false);
        player.setHealth(20);
        player.forceAddEffect(new MobEffectInstance(AcidContent.CORROSION, 1200, 9), null);
        player.setHealth(1);
        player.getInventory().setItem(15, AcidContent.CORE.get().getDefaultInstance());
        CorrosionController.observe(player);
        if (player.getMaxHealth() != 34 || player.getHealth() != 1) throw new IllegalStateException("Core inversion");
        player.getInventory().setItem(15, net.minecraft.world.item.ItemStack.EMPTY);
        CorrosionController.observe(player);
        if (player.getMaxHealth() != 1) throw new IllegalStateException("Core removed");
        player.removeEffect(AcidContent.CORROSION);
        if (player.getMaxHealth() != 20 || player.getHealth() != 1) throw new IllegalStateException("Player healed");
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, AcidContent.CORE.get().getDefaultInstance());
        player.setHealth(20);
        player.forceAddEffect(new MobEffectInstance(AcidContent.CORROSION, 1200, 9), null);
        if (player.getMaxHealth() != 34 || player.getHealth() != fullCoreHealth) {
            throw new IllegalStateException("Initial inversion " + player.getHealth() + "/" + player.getMaxHealth());
        }
        player.removeEffect(AcidContent.CORROSION);
        if (player.getMaxHealth() != 20 || player.getHealth() != 20) throw new IllegalStateException("Core expiry");
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);

        // Random GameTest origins can straddle a chunk edge. Isolate the entire pad
        // from the structure cleanup area and explicitly tick its chunk.
        var anchor = helper.absolutePos(new BlockPos(0, 3, 0)).south(48);
        world.setChunkForced(anchor.getX() >> 4, anchor.getZ() >> 4, true);
        var pos = new BlockPos((anchor.getX() & ~15) + 8, anchor.getY(), (anchor.getZ() & ~15) + 8);
        startWhenTicking(helper, spawn, player, sprayer, pos, 0);
    }

    // Forced tickets do not synchronously make a new chunk entity-ticking.
    // Keep all gameplay timings relative to the actual spawn tick.
    private static void startWhenTicking(GameTestHelper helper, Function<EntityType<?>, LivingEntity> spawn,
            net.minecraft.server.level.ServerPlayer player, net.minecraft.world.item.ItemStack sprayer,
            BlockPos pos, int waited) {
        var world = helper.getLevel();
        if (!world.isPositionEntityTicking(pos)) {
            if (waited >= 28) {
                world.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, false);
                throw new AssertionError("test pad did not start ticking");
            }
            helper.runAfterDelay(1, () -> startWhenTicking(helper, spawn, player, sprayer, pos, waited + 1));
            return;
        }
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                world.setBlockAndUpdate(pos.offset(x, -1, z), Blocks.STONE.defaultBlockState());
                world.setBlockAndUpdate(pos.offset(x, 0, z), Blocks.AIR.defaultBlockState());
            }
        }
        world.setBlockAndUpdate(pos, AcidContent.BLOCK.get().defaultBlockState());
        if (!world.getFluidState(pos).isSource()) throw new IllegalStateException("Missing acid source");
        Mob cow = (Mob) spawn.apply(EntityType.COW);
        cow.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        cow.setNoAi(true);
        cow.setNoGravity(true);
        world.addFreshEntity(cow);
        player.setPos(pos.getX() + 3.5, pos.getY(), pos.getZ() - 3.5);
        player.setYRot(0);
        player.setXRot(0);
        var target = (Mob) spawn.apply(EntityType.COW);
        target.setPos(pos.getX() + 3.5, pos.getY(), pos.getZ() + 0.5);
        target.setNoAi(true);
        target.setNoGravity(true);
        world.addFreshEntity(target);
        player.setShiftKeyDown(true);
        new dev.riftgun.network.SprayerModePayload(false).toggle(player);
        player.setShiftKeyDown(false);
        SprayerFluids.fill(sprayer);
        for (int i = 0; i < 2; i++) {
            AcidContent.SPRAYER.get().use(world, player, net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        if (SprayerFluids.amount(sprayer) != 960) throw new IllegalStateException("Shot cooldown or cost");
        player.stopUsingItem();
        for (int i = 0; i < 2; i++) {
            if (!AcidMistEntity.spray(world, player)) throw new IllegalStateException("Mist spawn failed");
        }
        helper.runAfterDelay(32, () -> {
            var effect = target.getEffect(AcidContent.CORROSION);
            if (effect == null || effect.getAmplifier() != 1 || effect.getDuration() > 600) {
                throw new IllegalStateException("Overlapping mist must count once at 2x: " + effect);
            }
            target.discard();
            player.setXRot(90);
            if (!AcidMistEntity.spray(world, player)) throw new IllegalStateException("Self spray");
        });
        helper.runAfterDelay(45, () -> {
            boolean selfHit = world.getEntitiesOfClass(AcidMistEntity.class, player.getBoundingBox()).stream()
                .anyMatch(cloud -> cloud.getBoundingBox().intersects(player.getBoundingBox()));
            if (!selfHit) throw new IllegalStateException("Downward spray missed its user");
        });
        helper.runAfterDelay(5, () -> {
            if (cow.getMaxHealth() != 9) throw new IllegalStateException("Missing corrosion I at " + cow.position() + " age=" + cow.tickCount
                + " health=" + cow.getMaxHealth() + " fluid=" + world.getFluidState(pos) + " removed=" + cow.isRemoved());
        });
        helper.runAfterDelay(115, () -> {
            if (cow.getMaxHealth() != 8) throw new IllegalStateException("Expected corrosion III");
            if (world.getFluidState(pos.east(5)).isEmpty() || !world.getFluidState(pos.east(6)).isEmpty()) {
                throw new IllegalStateException("Acid must spread five blocks");
            }
            cow.discard();
            world.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, false);
            helper.succeed();
        });
    }

    static void refill(SprayerRefillRecipe recipe,
                       Function<net.minecraft.world.item.crafting.CraftingInput, net.minecraft.world.item.ItemStack> assemble,
                       net.minecraft.server.level.ServerLevel world) {
        var sprayer = AcidContent.SPRAYER.get().getDefaultInstance();
        dev.riftgun.fuel.PortalGunMode.bucketMode(sprayer, true);
        SprayerFluids.fill(sprayer);
        var bucket = AcidContent.BUCKET.get().getDefaultInstance();
        var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, List.of(sprayer, bucket));
        if (recipe.matches(input, world)) throw new IllegalStateException("Full sprayer accepted");
        SprayerFluids.consume(sprayer, 40);
        if (!recipe.matches(input, world)) throw new IllegalStateException("Refill rejected");
        var result = assemble.apply(input);
        if (!dev.riftgun.fuel.PortalGunMode.bucketMode(result) || SprayerFluids.amount(result) != 1000
                || SprayerFluids.amount(sprayer) != 960 || !recipe.getRemainingItems(input).get(1).is(net.minecraft.world.item.Items.BUCKET)) {
            throw new IllegalStateException("Bad refill transaction");
        }

        var handler = net.neoforged.neoforge.fluids.FluidUtil.getFluidHandler(sprayer.copy()).orElseThrow();
        var simulate = net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;
        var execute = net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
        var acid = new net.neoforged.neoforge.fluids.FluidStack(AcidContent.SOURCE.get(), 1000);
        if (handler.fill(acid, simulate) != 40 || handler.getFluidInTank(0).getAmount() != 960
                || handler.fill(acid, execute) != 40 || handler.drain(1000, execute).getAmount() != 1000
                || handler.fill(new net.neoforged.neoforge.fluids.FluidStack(
                    net.minecraft.world.level.material.Fluids.WATER, 1000), execute) != 0) {
            throw new IllegalStateException("Bad sprayer capability");
        }
    }

    private AcidScenario() {}
}
