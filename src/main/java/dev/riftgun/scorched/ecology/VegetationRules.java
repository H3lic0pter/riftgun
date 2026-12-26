package dev.riftgun.scorched.ecology;

import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;

@EventBusSubscriber(modid = "riftgun")
public final class VegetationRules {
    private VegetationRules() {}

    @SubscribeEvent
    public static void fertilize(BonemealEvent event) {
        if (!event.getLevel().dimension().equals(ScorchedWorld.KEY) || !event.isValidBonemealTarget()) return;
        var s = event.getState();
        if (!(s.getBlock() instanceof SaplingBlock) && !s.is(Blocks.BAMBOO) && !s.is(Blocks.BAMBOO_SAPLING)
                && !s.is(Blocks.AZALEA) && !s.is(Blocks.FLOWERING_AZALEA)
                && !s.is(Blocks.CRIMSON_FUNGUS) && !s.is(Blocks.WARPED_FUNGUS)) return;

        // A successful use keeps the normal hand animation and green level event, including dispensers.
        event.setSuccessful(true);
        if (event.getLevel().isClientSide()) return;
        event.getStack().shrink(1);
        var player = event.getPlayer();
        if (player == null) return;
        var message = Component.translatable("message.riftgun.scorched.no_growth");
        //? if >=1.21.11 {
        /*player.sendOverlayMessage(message);
        *///?} else {
        player.displayClientMessage(message, true);
        //?}
    }
}
