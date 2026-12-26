package dev.riftgun.platform;

import dev.riftgun.acid.*;
import dev.riftgun.flora.Flora;
import dev.riftgun.module.PortalEntityTags;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Server-only discoveries that vanilla item, dimension and kill criteria cannot express. */
@EventBusSubscriber(modid="riftgun")
public final class AcidProgress {
    private AcidProgress() {}
    private static final String PROTECTED="riftgun:protected_corrosion_x";

    private static void grant(ServerPlayer player,String name) {
        var entry=player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath("riftgun","acid/"+name));
        if (entry!=null) player.getAdvancements().award(entry,"get");
    }

    // Existing saves can resume in the sea without a dimension change.
    @SubscribeEvent public static void login(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().dimension()!=CorrosiveSea.KEY) return;
        for (String path:new String[]{"root","acid/sea"}) {
            var entry=player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath("riftgun",path));
            if (entry!=null) player.getAdvancements().award(entry,"sea");
        }
    }

    @SubscribeEvent public static void explore(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive()) return;
        if ((player.tickCount+player.getId())%10!=0) return;
        var world=player.serverLevel();
        if (world.dimension()!=CorrosiveSea.KEY) return;
        BlockPos pos=player.blockPosition();
        var here=world.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
        if (here==null) return;
        var feet=here.getBlockState(pos);
        var below=here.getBlockState(pos.below());
        if (below.is(Flora.SOIL.get()) || below.is(Flora.CAP.get()) || feet.is(Flora.MUSHROOM.get())
                || feet.is(Flora.SPROUT.get()) || feet.is(Flora.FLOWER.get())) grant(player,"flora");

        // Only inspect loaded references. StructureManager's general queries can request chunks.
        for (var ref:here.getAllReferences().entrySet()) {
            var structure=ref.getKey();
            if (!(structure instanceof AcidPlatform || structure instanceof AcidLabyrinth)) continue;
            for (var it=ref.getValue().iterator();it.hasNext();) {
                long key=it.nextLong();
                var chunk=world.getChunkSource().getChunkNow(ChunkPos.getX(key),ChunkPos.getZ(key));
                if (chunk==null) continue;
                var start=chunk.getStartForStructure(structure);
                if (start==null || !start.isValid() || !start.getBoundingBox().isInside(pos)) continue;
                if (structure instanceof AcidPlatform) {
                    if (pos.getY()>=63) grant(player,"platform");
                } else if (start.getPieces().getFirst() instanceof AcidLabyrinth.Piece maze && maze.inside(pos)) {
                    LabyrinthVisits.get(world).enter(key);
                    grant(player,"labyrinth");
                }
            }
        }
    }

    @SubscribeEvent public static void encounter(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof AcidSilverfish && event.getNewAboutToBeSetTarget() instanceof ServerPlayer player)
            grant(player,"silverfish");
    }

    public static void applied(LivingEntity target,int level,UUID sprayer) {
        if (target instanceof ServerPlayer player && level==10 && CorrosionEffect.hasCore(player)) {
            coreEquipped(player);
            grant(player,"inversion");
        }
        if (sprayer==null) return;
        if (sprayer.equals(target.getUUID()) && target instanceof ServerPlayer player) grant(player,"self");
        if (target.getType()==EntityType.WITHER || target.getType()==EntityType.ENDER_DRAGON
                || target.getType().is(PortalEntityTags.BOSSES)) {
            var player=((ServerLevel)target.level()).getServer().getPlayerList().getPlayer(sprayer);
            if (player!=null) grant(player,"boss");
        }
    }

    public static void coreEquipped(ServerPlayer player) {
        player.getPersistentData().putBoolean(PROTECTED,true);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void expired(MobEffectEvent.Expired event) {
        var effect=event.getEffectInstance();
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive() && effect!=null
                && effect.is(AcidContent.CORROSION) && effect.getAmplifier()==9
                && !player.getPersistentData().getBoolean(PROTECTED) && !CorrosionEffect.hasCore(player))
            grant(player,"survive");
    }

    public static void finish(ServerPlayer player) {
        player.getPersistentData().remove(PROTECTED);
    }
}
