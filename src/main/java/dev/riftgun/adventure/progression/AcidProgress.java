package dev.riftgun.adventure.progression;

import dev.riftgun.adventure.entity.AcidSilverfish;

import dev.riftgun.acid.*;
import dev.riftgun.flora.Flora;
import dev.riftgun.module.PortalEntityTags;
import java.util.UUID;
import net.minecraft.core.BlockPos;
//? if <1.21.11 {
import net.minecraft.resources.ResourceLocation;
//?} else {
/*import net.minecraft.resources.Identifier;
*///?}
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ChunkPos;

/** Server-only discoveries that vanilla item, dimension and kill criteria cannot express. */
public final class AcidProgress {
    private AcidProgress() {}
    private static final String PROTECTED="riftgun:protected_corrosion_x";

    private static void grant(ServerPlayer player,String name) {
        //? if <1.21.11 {
        var entry=player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath("riftgun","acid/"+name));
        //?} else {
        /*var entry=player.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("riftgun","acid/"+name));
        *///?}
        if (entry!=null && !player.getAdvancements().getOrStartProgress(entry).isDone()) player.getAdvancements().award(entry,"get");
    }

    // Existing saves can resume in the sea without a dimension change.
    public static void login(ServerPlayer player) {
        if (player.level().dimension()!=CorrosiveSea.KEY) return;
        //? if <1.21.11 {
        var entry=player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath("riftgun","acid/sea"));
        //?} else {
        /*var entry=player.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("riftgun","acid/sea"));
        *///?}
        if (entry!=null) player.getAdvancements().award(entry,"sea");
    }

    public static void explore(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return;
        if ((player.tickCount+player.getId())%10!=0) return;
        //? if <1.21.11 {
        var world=player.serverLevel();
        //?} else {
        /*var world=player.level();
        *///?}
        if (world.dimension()!=CorrosiveSea.KEY) return;
        BlockPos pos=player.blockPosition();
        var here=world.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
        if (here==null) return;
        //? if <1.21.11 {
        var flora = player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath("riftgun","acid/flora"));
        //?} else {
        /*var flora = player.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("riftgun","acid/flora"));
        *///?}
        if (flora != null && !player.getAdvancements().getOrStartProgress(flora).isDone()) {
            var feet=here.getBlockState(pos);
            var below=here.getBlockState(pos.below());
            if (below.is(Flora.SOIL.get()) || below.is(Flora.CAP.get()) || feet.is(Flora.MUSHROOM.get())
                || feet.is(Flora.SPROUT.get()) || feet.is(Flora.FLOWER.get())) player.getAdvancements().award(flora, "get");
        }

        var discovery = dev.riftgun.adventure.structure.StructureVisits.discover(world, here, pos);
        if (discovery != null) grant(player, discovery);
    }

    public static void encounter(LivingEntity mob, LivingEntity target) {
        if (mob instanceof AcidSilverfish && target instanceof ServerPlayer player)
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
                //? if <1.21.11 {
                || target.getType().is(PortalEntityTags.BOSSES)) {
                //?} else {
                /*|| target.getType().builtInRegistryHolder().is(PortalEntityTags.BOSSES)) {
                *///?}
            var player=((ServerLevel)target.level()).getServer().getPlayerList().getPlayer(sprayer);
            if (player!=null) grant(player,"boss");
        }
    }

    public static void coreEquipped(ServerPlayer player) {
        player.getPersistentData().putBoolean(PROTECTED,true);
    }

    public static void expired(ServerPlayer player, net.minecraft.world.effect.MobEffectInstance effect) {
        if (player.isAlive() && effect!=null
                && effect.is(AcidContent.CORROSION) && effect.getAmplifier()==9
                //? if <1.21.11 {
                && !player.getPersistentData().getBoolean(PROTECTED) && !CorrosionEffect.hasCore(player))
                //?} else {
                /*&& !player.getPersistentData().getBooleanOr(PROTECTED, false) && !CorrosionEffect.hasCore(player))
                *///?}
            grant(player,"survive");
    }

    public static void finish(ServerPlayer player) {
        player.getPersistentData().remove(PROTECTED);
    }
}
