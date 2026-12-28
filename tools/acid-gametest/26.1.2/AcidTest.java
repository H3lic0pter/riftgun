package dev.riftgun.acid;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

@EventBusSubscriber(modid = "riftgun")
public class AcidTest {
    static final boolean CROP_IS_JOB = false;
    static void checkOffices(net.minecraft.server.level.ServerLevel level,
            dev.riftgun.scorched.worldgen.settlement.ChamberPiece piece, net.minecraft.core.BlockPos origin) {
        var city=piece.plan().city;
        int desks=0;
        for(var plot:city.plots) {
            var desk=origin.offset(plot.x(0,5),city.roadHeight(plot.z())+1,plot.z(0,5));
            if(level.getBlockState(desk).is(dev.riftgun.scorched.CityContent.WATER_DESK.get())) {
                ScorchedScenario.check(plot.dx()!=0,"Office off wing");
                desks++;
            }
        }
        ScorchedScenario.check(desks==(city.declining ? 0 : piece.plan().size.ordinal()==2 ? 2 : 1),"Desk count "+desks);
    }
    static NearestVisibleLivingEntities visibleTarget(net.minecraft.server.level.ServerLevel level,
            Villager giver, Villager other) {
        return new NearestVisibleLivingEntities(level, giver, java.util.List.of(other));
    }

    static LivingEntity zombie(net.minecraft.server.level.ServerLevel level) {
        return net.minecraft.world.entity.EntityType.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
    }

    static boolean monstersBurn(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos) {
        return level.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.MONSTERS_BURN, pos);
    }

    static void setSolarTime(net.minecraft.server.level.ServerLevel level, long ticks) {
        level.clockManager().setTotalTicks(level.dimensionType().defaultClock().orElseThrow(), ticks);
        level.environmentAttributes().invalidateTickCache();
        level.updateSkyBrightness();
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
        test(event, "structures", dev.riftgun.adventure.structure.StructureChecks::run);
        test(event, "analyzer", dev.riftgun.adventure.AdventureTest::analyzer);
        test(event, "origin_island", dev.riftgun.adventure.AdventureTest::originIsland);
        test(event, "geology", dev.riftgun.geology.GeologyChecks::coast);
        test(event, "acid_core", helper -> {
            CoreChecks.run(helper.getLevel());
            helper.succeed();
        });
        test(event, "charts", dev.riftgun.adventure.structure.ChartTest::charts);
        test(event, "relics", dev.riftgun.scorched.relic.RelicTest::relics);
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
        ScorchedScenario.run(helper, level -> net.minecraft.world.entity.EntityType.COW.create(level, EntitySpawnReason.COMMAND));
        var scorched=helper.getLevel().getServer().getLevel(dev.riftgun.scorched.ScorchedWorld.KEY);
        dev.riftgun.scorched.RuinChecks.run(scorched,survivalPlayer(scorched));
        scorched.setChunkForced(0,0,true);
        helper.runAfterDelay(5,()->{
            try {
                dev.riftgun.scorched.CivilizationChecks.run(scorched);
            } finally {
                scorched.setChunkForced(0,0,false);
            }
        });
        var refill = new SprayerRefillRecipe();
        AcidScenario.refill(refill, refill::assemble, helper.getLevel());
        dev.riftgun.flora.FloraChecks.run(helper.getLevel());
        AcidScenario.run(helper, type -> (LivingEntity) type.create(helper.getLevel(), EntitySpawnReason.COMMAND),
            dev.riftgun.flora.Flora.SOIL.get(), dev.riftgun.geology.Geology.ROCK.get(), 34);
    }
}
