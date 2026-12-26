package dev.riftgun.acid;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

@EventBusSubscriber(modid = "riftgun")
public class AcidTest {
    static void setSolarTime(net.minecraft.server.level.ServerLevel level, long ticks) {
        level.clockManager().setTotalTicks(level.dimensionType().defaultClock().orElseThrow(), ticks);
    }

    // NeoForge FakePlayer ignores damage. Mirror GameTestHelper's mock in the tested dimension.
    static net.minecraft.world.entity.player.Player survivalPlayer(net.minecraft.server.level.ServerLevel level) {
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "sun-test");
        return new net.minecraft.world.entity.player.Player(level, profile) {
            @Override public net.minecraft.world.level.GameType gameMode() { return net.minecraft.world.level.GameType.SURVIVAL; }
            @Override public boolean isClientAuthoritative() { return false; }
        };
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        var id = Identifier.parse("riftgun:acid_test");
        var env = event.registerEnvironment(id);
        event.registerTest(id, data -> new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id), data) {
            @Override
            public void run(GameTestHelper helper) {
                var refill = new SprayerRefillRecipe();
                AcidScenario.refill(refill, input -> refill.assemble(input), helper.getLevel());
                ScorchedScenario.run(helper, level -> net.minecraft.world.entity.EntityType.COW.create(level, EntitySpawnReason.COMMAND));
                AcidScenario.run(helper, type -> (LivingEntity) type.create(helper.getLevel(), EntitySpawnReason.COMMAND));
            }
        }, new TestData<>(env, Identifier.parse("minecraft:empty"), 150, 0, true, Rotation.NONE, false, 1, 1, true, 2));
    }
}
