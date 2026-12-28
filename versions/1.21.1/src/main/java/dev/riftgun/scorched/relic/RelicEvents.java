package dev.riftgun.scorched.relic;

import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid="riftgun")
public final class RelicEvents {
    // Only credit the player actually operating a nearby switch on this tick.
    private record Action(BlockPos pos,long tick,java.util.UUID actor) {}
    private static final java.util.Map<ServerLevel,Action> INPUT=new java.util.WeakHashMap<>();
    @SubscribeEvent public static void operate(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel() instanceof ServerLevel world && world.getBlockState(e.getPos()).isSignalSource())
            INPUT.put(world,new Action(e.getPos().immutable(),world.getGameTime(),e.getEntity().getUUID()));
    }
    @SubscribeEvent public static void disconnect(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent e) {
        if (e.getLevel() instanceof ServerLevel world && e.getState().isSignalSource())
            INPUT.put(world,new Action(e.getPos().immutable(),world.getGameTime(),e.getPlayer().getUUID()));
    }
    static java.util.UUID operator(ServerLevel level,BlockPos pos) {
        var input=INPUT.get(level);
        return input!=null && input.tick==level.getGameTime() && input.pos.closerThan(pos,8)?input.actor:null;
    }

    static void award(ServerPlayer p,String id) {
        var advancement=p.server.getAdvancements().get(ResourceLocation.parse("riftgun:scorched/"+id));
        if (advancement!=null) p.getAdvancements().award(advancement,"get");
    }
    public static void lit(ServerPlayer p,BlockPos at) {
        if (p.level().dimension()==Level.OVERWORLD && at.getY()<0) award(p,"dawn");
        if (NightSky.createdBy(p)) award(p,"align");
    }
    private static void enter(PlayerEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            NightSky.sync(p);
            if (p.level().dimension()==ScorchedWorld.KEY) award(p,"world");
        }
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { enter(e); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { enter(e); }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e) { enter(e); }

    @SubscribeEvent public static void burn(EntityTickEvent.Post event) {
        var mob=event.getEntity();
        if (!(mob.level() instanceof ServerLevel level) || (mob.tickCount+mob.getId())%10!=0
            || !(mob instanceof AbstractSkeleton || mob instanceof Phantom || mob instanceof Zombie && !(mob instanceof Husk))
            || mob.fireImmune() || mob.isInWaterRainOrBubble() || mob.isInPowderSnow || mob.wasInPowderSnow
            || mob.getFluidTypeHeight(dev.riftgun.acid.AcidContent.TYPE.get())>0) return;
        if (SolarField.lit(level,mob.getEyePosition())) mob.igniteForSeconds(8);
    }

    /** Intercept the vanilla water hit before BottleItem turns it into a potion. */
    public static InteractionResultHolder<ItemStack> bottle(Level level,Player p,InteractionHand hand) {
        Vec3 start=p.getEyePosition();
        var hit=level.clip(new ClipContext(start,start.add(p.getLookAngle().scale(p.blockInteractionRange())),
            ClipContext.Block.OUTLINE,ClipContext.Fluid.SOURCE_ONLY,p));
        if (hit.getType()!=HitResult.Type.BLOCK) return null;
        var at=hit.getBlockPos();
        // Older pools have a separate source above the mirror. New frames hold their own source.
        if (!level.getBlockState(at).is(Relics.MIRROR.get()) && level.getFluidState(at).is(FluidTags.WATER))
            at=at.below();
        if (!level.getBlockState(at).is(Relics.MIRROR.get()) || !level.mayInteract(p,at)) return null;
        ItemStack held=p.getItemInHand(hand);
        if (level instanceof ServerLevel server && level.setBlockAndUpdate(at,Relics.FADED.get().withPropertiesOf(level.getBlockState(at)))) {
            server.playSound(null,at,SoundEvents.AMETHYST_BLOCK_RESONATE,SoundSource.BLOCKS,1,.7f);
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,at.getX()+.5,at.getY()+1.5,at.getZ()+.5,24,.25,.4,.25,.06);
            held=ItemUtils.createFilledResult(held,p,new ItemStack(Relics.NIGHT.get()));
        }
        return InteractionResultHolder.sidedSuccess(held,level.isClientSide);
    }
}
