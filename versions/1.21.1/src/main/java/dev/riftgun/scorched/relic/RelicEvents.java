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
    // Key actions by their actual input, never by the nearest player or last action in a world.
    private record Action(long tick,java.util.UUID actor) {}
    private static final java.util.Map<ServerLevel,java.util.LinkedHashMap<BlockPos,Action>> INPUT=new java.util.WeakHashMap<>();
    private static void remember(ServerLevel world,BlockPos pos,Player player) {
        var actions=INPUT.computeIfAbsent(world,k->new java.util.LinkedHashMap<>());
        actions.remove(pos);
        actions.put(pos.immutable(),new Action(world.getGameTime(),player.getUUID()));
        if (actions.size()>128) actions.pollFirstEntry();
    }
    @SubscribeEvent public static void operate(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel() instanceof ServerLevel world && world.getBlockState(e.getPos()).isSignalSource())
            remember(world,e.getPos(),e.getEntity());
    }
    @SubscribeEvent public static void disconnect(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent e) {
        if (e.getLevel() instanceof ServerLevel world && e.getState().isSignalSource())
            remember(world,e.getPos(),e.getPlayer());
    }
    private record Step(BlockPos pos,int delay) {}
    static java.util.UUID operator(ServerLevel level,BlockPos from) {
        var actions=INPUT.get(level);
        if (actions==null || from==null) return null;
        long now=level.getGameTime();
        actions.values().removeIf(a->now-a.tick>40);
        if (actions.isEmpty()) return null;
        // Trace only the changed branch. A repeater's input is opposite its output.
        var queue=new java.util.ArrayDeque<Step>();
        var seen=new java.util.HashSet<BlockPos>();
        queue.add(new Step(from,0));
        java.util.UUID actor=null;
        while (!queue.isEmpty() && seen.size()<64) {
            var step=queue.removeFirst();
            var pos=step.pos();
            if (!seen.add(pos) || !level.hasChunkAt(pos)) continue;
            var input=actions.get(pos);
            if (input!=null && now-input.tick==step.delay()) {
                if (actor!=null && !actor.equals(input.actor)) return null;
                actor=input.actor;
                continue;
            }
            var state=level.getBlockState(pos);
            if (state.getBlock() instanceof net.minecraft.world.level.block.DiodeBlock) {
                int delay=state.hasProperty(net.minecraft.world.level.block.RepeaterBlock.DELAY)
                    ? state.getValue(net.minecraft.world.level.block.RepeaterBlock.DELAY)*2 : 2;
                queue.add(new Step(pos.relative(state.getValue(net.minecraft.world.level.block.DiodeBlock.FACING)),step.delay()+delay));
            } else if (state.is(net.minecraft.world.level.block.Blocks.REDSTONE_WIRE)) {
                for (var side:net.minecraft.core.Direction.Plane.HORIZONTAL)
                    queue.add(new Step(pos.relative(side),step.delay()));
            }
        }
        return actor;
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
