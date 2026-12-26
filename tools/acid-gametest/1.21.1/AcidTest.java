package dev.riftgun.acid;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder
@PrefixGameTestTemplate(false)
public class AcidTest {
    static void setSolarTime(net.minecraft.server.level.ServerLevel level, long ticks) {
        level.getServer().overworld().setDayTime(ticks);
    }

    // NeoForge FakePlayer ignores damage. Mirror GameTestHelper's mock in the tested dimension.
    static net.minecraft.world.entity.player.Player survivalPlayer(net.minecraft.server.level.ServerLevel level) {
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "sun-test");
        return new net.minecraft.world.entity.player.Player(level, net.minecraft.core.BlockPos.ZERO, 0.0F, profile) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
    }

    @GameTest(template = "bastion/mobs/empty", timeoutTicks = 150)
    public static void acid(GameTestHelper helper) {
        var refill = new SprayerRefillRecipe(net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
        AcidScenario.refill(refill, input -> refill.assemble(input, helper.getLevel().registryAccess()), helper.getLevel());
        ScorchedScenario.run(helper, level -> net.minecraft.world.entity.EntityType.COW.create(level));
        AcidScenario.run(helper, type -> (LivingEntity) type.create(helper.getLevel()));
    }
}
