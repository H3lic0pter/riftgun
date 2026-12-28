package dev.riftgun.scorched.relic;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.sky.SolarCycle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.Vec3;

public final class LastNight extends Item {
    public static final int COOLDOWN_TICKS=15*20;

    // Daytime changes when the bottle is used. Game time keeps ticking across dimensions.
    public static int remaining(ItemStack stack,Level level) {
        return Math.clamp(stack.getOrDefault(Relics.NIGHT_READY_AT.get(),0L)-level.getGameTime(),0,COOLDOWN_TICKS);
    }

    LastNight(net.minecraft.resources.Identifier id) { super(new Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM,id)).rarity(net.minecraft.world.item.Rarity.EPIC).stacksTo(1).fireResistant().component(Relics.EMPTY.get(),false)); }

    public static boolean empty(ItemStack stack) { return stack.getOrDefault(Relics.EMPTY.get(),false); }
    static void setEmpty(ItemStack stack,boolean empty) {
        if (empty) {
            stack.set(Relics.EMPTY.get(),true);
            stack.set(DataComponents.ITEM_NAME,Component.translatable("item.riftgun.empty_night"));
            stack.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(java.util.List.of(1f),java.util.List.of(),java.util.List.of(),java.util.List.of()));
        } else {
            stack.set(Relics.EMPTY.get(),false);
            stack.remove(DataComponents.CUSTOM_MODEL_DATA);
            stack.set(DataComponents.ITEM_NAME,Component.translatable("item.riftgun.last_night"));
        }
    }

    @Override public int getUseDuration(ItemStack stack,LivingEntity entity) { return empty(stack)?100:50; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.BOW; }

    static boolean mayChange(ServerPlayer p) {
        return p.level().getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ADVANCE_TIME) && switch(Relics.ACCESS.get()) {
            case ALL -> true;
            case OPERATORS -> p.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
            case SCORCHED_ONLY -> false;
        };
    }
    private static String invalid(ServerPlayer p,boolean capture) {
        var level=p.level();
        if (!capture && level.dimension()==ScorchedWorld.KEY)
            return SolarCycle.eclipse(NightSky.time(level)) ? "message.riftgun.night.already" : null;
        if (level.dimension()!=Level.OVERWORLD) return capture?"message.riftgun.night.capture_only":"message.riftgun.night.nowhere";
        long t=Math.floorMod(level.getDefaultClockTime(),24000);
        if (!capture) {
            if (!mayChange(p)) return "message.riftgun.night.disabled";
            return t>=13000 && t<23000 ? "message.riftgun.night.already" : null;
        }
        if (t<18000 || t>=23000) return "message.riftgun.night.midnight";
        if (level.isRaining() || p.getXRot()>-30 || !level.canSeeSky(BlockPos.containing(p.getEyePosition()))) return "message.riftgun.night.sky";
        return null;
    }
    private static boolean valid(ServerPlayer p,ItemStack stack) {
        if (remaining(stack,p.level())>0) return false;
        String reason=invalid(p,empty(stack));
        if (reason==null) return true;
        p.sendSystemMessage(Component.translatable(reason),true);
        return false;
    }
    @Override public InteractionResult use(Level level,Player p,InteractionHand hand) {
        ItemStack stack=p.getItemInHand(hand);
        if (remaining(stack,level)>0 || p instanceof ServerPlayer server && !valid(server,stack)) return InteractionResult.FAIL;
        p.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
    @Override public void onUseTick(Level level,LivingEntity entity,ItemStack stack,int remaining) {
        if (!(entity instanceof ServerPlayer p)) return;
        if (!valid(p,stack)) { p.stopUsingItem(); return; }
        var at=p.getEyePosition().add(p.getLookAngle().scale(.65));
        if (remaining%10==0) level.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,
            .55f,1.7f-remaining*.01f);
        if (remaining%3!=0) return;
        Vec3 v=new Vec3(level.getRandom().nextGaussian(),level.getRandom().nextDouble(),level.getRandom().nextGaussian()).normalize();
        var point=empty(stack)?at.add(v.scale(1.5)):at;
        var dir=v.scale(empty(stack)?-.11:.08);
        p.level().sendParticles(ParticleTypes.END_ROD,point.x,point.y,point.z,0,dir.x,dir.y,dir.z,1);
    }
    @Override public ItemStack finishUsingItem(ItemStack stack,Level world,LivingEntity entity) {
        if (!(entity instanceof ServerPlayer p) || !valid(p,stack)) return stack;
        ServerLevel level=p.level();
        boolean capture=empty(stack);
        long now=level.getDefaultClockTime();
        if (capture) {
            if (mayChange(p)) {
                NightSky.advance(level,now+24000-Math.floorMod(now,24000),"message.riftgun.night.dawn");
            }
            RelicEvents.award(p,"capture");
        } else if (level.dimension()==ScorchedWorld.KEY) {
            NightSky.eclipse(p);
            RelicEvents.award(p,"eclipse");
            NightSky.announce(level,"message.riftgun.night.eclipse");
        } else {
            NightSky.advance(level,now+Math.floorMod(13000-now,24000),"message.riftgun.night.night");
        }
        setEmpty(stack,!capture);
        stack.set(Relics.NIGHT_READY_AT.get(),level.getGameTime()+COOLDOWN_TICKS);
        if (capture) RelicEvents.award(p,"bottle");
        level.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_RESONATE,SoundSource.PLAYERS,1,1);
        level.sendParticles(ParticleTypes.END_ROD,p.getX(),p.getEyeY(),p.getZ(),42,.35,.4,.35,.14);
        return stack;
    }
}
