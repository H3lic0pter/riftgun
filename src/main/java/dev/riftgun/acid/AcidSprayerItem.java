package dev.riftgun.acid;

import dev.riftgun.fuel.PortalGunMode;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public final class AcidSprayerItem extends Item {
    public AcidSprayerItem(Properties properties) { super(properties); }

    @Override public boolean isBarVisible(ItemStack stack) { return true; }
    @Override public int getBarColor(ItemStack stack) { return 0xA9E526; }
    @Override public int getBarWidth(ItemStack stack) {
        int amount = SprayerFluids.amount(stack);
        return amount == 0 ? 0 : Math.clamp(Math.round(13F * amount / SprayerFluids.CAPACITY), 1, 13);
    }

    public static void tooltip(ItemStack stack, List<Component> lines, Component key) {
        int amount = SprayerFluids.amount(stack);
        lines.add(Component.translatable(PortalGunMode.bucketMode(stack)
                ? "message.riftgun.sprayer.bucket" : "message.riftgun.sprayer.spray").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.riftgun.sprayer.amount", amount).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.riftgun.sprayer.switch", key).withStyle(ChatFormatting.GRAY));
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return 72000; }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return PortalGunMode.bucketMode(context.getItemInHand()) && SprayerFluids.interact(context)
            ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    //? if >=1.21.11 {
    /*public InteractionResult use(Level level, Player player, InteractionHand hand) {
    *///?} else {
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    //?}
        var stack = player.getItemInHand(hand);
        if (PortalGunMode.bucketMode(stack)) {
            if (level instanceof ServerLevel server) bucket(server, player, stack);
        } else if (SprayerFluids.amount(stack) >= SprayerFluids.SHOT) {
            player.startUsingItem(hand);
            if (level instanceof ServerLevel server) fire(server, player, stack);
        }
        //? if >=1.21.11 {
        /*return InteractionResult.SUCCESS;
        *///?} else {
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        //?}
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(entity instanceof Player player) || !(level instanceof ServerLevel world)) return;
        if (PortalGunMode.bucketMode(stack) || SprayerFluids.amount(stack) < SprayerFluids.SHOT) {
            player.stopUsingItem();
        } else {
            fire(world, player, stack);
        }
    }

    private void fire(ServerLevel world, Player player, ItemStack stack) {
        //? if >=1.21.11 {
        /*if (player.getCooldowns().isOnCooldown(stack)) return;
        *///?} else {
        if (player.getCooldowns().isOnCooldown(this)) return;
        //?}
        if (!AcidMistEntity.spray(world, player)) return;
        SprayerFluids.consume(stack, SprayerFluids.SHOT);
        //? if >=1.21.11 {
        /*player.getCooldowns().addCooldown(stack, 20);
        *///?} else {
        player.getCooldowns().addCooldown(this, 20);
        //?}
        world.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.45F, 1.6F);
    }

    private void bucket(ServerLevel level, Player player, ItemStack stack) {
        boolean full = SprayerFluids.amount(stack) == SprayerFluids.CAPACITY;
        var hit = getPlayerPOVHitResult(level, player, full ? ClipContext.Fluid.NONE : ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) return;
        var pos = hit.getBlockPos();
        var target = full ? pos.relative(hit.getDirection()) : pos;
        if (!level.mayInteract(player, pos) || !level.mayInteract(player, target)
                || !player.mayUseItemAt(target, hit.getDirection(), stack)) return;
        if (full) {
            if (level.getFluidState(target).isEmpty()
                    && AcidContent.BUCKET.get().emptyContents(player, level, target, null)) {
                SprayerFluids.consume(stack, SprayerFluids.CAPACITY);
            }
        } else {
            var state = level.getBlockState(pos);
            if (!state.is(AcidContent.BLOCK.get()) || !state.getFluidState().isSource()) return;
            if (AcidContent.BLOCK.get().pickupBlock(player, level, pos, state).isEmpty()) return;
            SprayerFluids.fill(stack);
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1, 1);
        }
    }
}
