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
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        test(event, "structures", dev.riftgun.adventure.structure.StructureChecks::run);
        test(event, "analyzer", dev.riftgun.adventure.AdventureTest::analyzer);
        test(event, "origin_island", dev.riftgun.adventure.AdventureTest::originIsland);
        test(event, "geology", dev.riftgun.geology.GeologyChecks::coast);
        test(event, "acid_core", helper -> {
            CoreChecks.run(helper.getLevel());
            helper.succeed();
        });
        test(event, "acid_test", AcidTest::run);
    }

    private static void test(RegisterGameTestsEvent event, String name, java.util.function.Consumer<GameTestHelper> action) {
        var id = Identifier.fromNamespaceAndPath("riftgun", name);
        var env = event.registerEnvironment(id);
        event.registerTest(id, data -> new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id), data) {
            @Override
            public void run(GameTestHelper helper) {
                action.accept(helper);
            }
        }, new TestData<>(env, Identifier.parse("minecraft:empty"), 150, 0, true, Rotation.NONE, false, 1, 1, true, 2));
    }
    private static void run(GameTestHelper helper) {
        var refill = new SprayerRefillRecipe();
        AcidScenario.refill(refill, refill::assemble, helper.getLevel());
        dev.riftgun.flora.FloraChecks.run(helper.getLevel());
        AcidScenario.run(helper, type -> (LivingEntity) type.create(helper.getLevel(), EntitySpawnReason.COMMAND),
            dev.riftgun.flora.Flora.SOIL.get(), dev.riftgun.geology.Geology.ROCK.get(), 34);
    }
}
