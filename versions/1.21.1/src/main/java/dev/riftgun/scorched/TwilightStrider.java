package dev.riftgun.scorched;

import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid="riftgun")
public final class TwilightStrider {
    private static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("riftgun","twilight_strider");
    public static final ResourceKey<Enchantment> KEY=ResourceKey.create(Registries.ENCHANTMENT,ID);
    private static final WeakHashMap<Player,Bands> ACTIVE=new WeakHashMap<>();
    private static final double[][] SPEED={{.15,.08,0},{.30,.15,0}};
    private static final double[][] JUMP={{0,.16,.32},{0,.32,.65}};

    static final class Bands {
        int current=-1, pending=-1, ticks;
        int update(int light) {
            int next=light<=5 ? 0 : light<=10 ? 1 : 2;
            if (current<0) current=next;
            if (pending!=next) {
                pending=next;
                ticks=0;
            }
            if (current!=next && ++ticks>=10) current=next;
            return current;
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var boots=player.getItemBySlot(EquipmentSlot.FEET);
        var enchant=boots.isEmpty() ? null : player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(KEY).orElse(null);
        int rank=enchant==null ? 0 : Math.min(2,boots.getEnchantmentLevel(enchant));
        if (rank==0 && !ACTIVE.containsKey(player)) return;
        apply(player,rank,player.level().getMaxLocalRawBrightness(player.blockPosition()));
    }

    static void apply(Player player,int rank,int light) {
        int band=0;
        if (rank==0) ACTIVE.remove(player);
        else band=ACTIVE.computeIfAbsent(player,p->new Bands()).update(light);
        adjust(player,Attributes.MOVEMENT_SPEED,rank==0 ? 0 : SPEED[rank-1][band]);
        adjust(player,Attributes.JUMP_STRENGTH,rank==0 ? 0 : JUMP[rank-1][band]);
    }

    private static void adjust(Player player,Holder<Attribute> attribute,double amount) {
        var instance=player.getAttribute(attribute);
        if (instance==null) return;
        var old=instance.getModifier(ID);
        if (amount==0) {
            if (old!=null) instance.removeModifier(ID);
        } else if (old==null || old.amount()!=amount) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(ID,amount,AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }
}
