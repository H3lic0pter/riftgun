package dev.riftgun.acid;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder
@PrefixGameTestTemplate(false)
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
    @GameTest(template = "bastion/mobs/empty",timeoutTicks=500)
    public static void charts(GameTestHelper helper) {
        dev.riftgun.adventure.structure.ChartTest.charts(helper);
    }

    @GameTest(template = "bastion/mobs/empty")
    public static void acidCore(GameTestHelper helper) {
        CoreChecks.run(helper.getLevel());
        helper.succeed();
    }

    static NearestVisibleLivingEntities visibleTarget(net.minecraft.server.level.ServerLevel level,
            Villager giver, Villager other) {
        return new NearestVisibleLivingEntities(giver, java.util.List.of(other));
    }

    static LivingEntity zombie(net.minecraft.server.level.ServerLevel level) {
        return net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
    }

    static boolean monstersBurn(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos) {
        return level.isDay();
    }

    static void setSolarTime(net.minecraft.server.level.ServerLevel level, long ticks) {
        level.getServer().overworld().setDayTime(ticks);
        level.updateSkyBrightness();
    }

    // NeoForge FakePlayer ignores damage. Mirror GameTestHelper's mock in the tested dimension.
    static net.minecraft.world.entity.player.Player survivalPlayer(net.minecraft.server.level.ServerLevel level) {
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "sun-test");
        return new net.minecraft.world.entity.player.Player(level, net.minecraft.core.BlockPos.ZERO, 0.0F, profile) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
    }

    private static void waterBudget(net.minecraft.server.level.ServerLevel level, boolean refill) {
        var center=new net.minecraft.core.BlockPos(112,-30,112);
        var water=net.minecraft.world.level.material.Fluids.WATER;
        for(int x=-2;x<=2;x++) for(int z=-1;z<=1;z++) for(int y=-1;y<=1;y++)
            level.setBlock(center.offset(x,y,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),2);
        for(int dx:new int[]{-1,1}) level.setBlock(center.offset(dx,0,0),water.getSource(false).createLegacyBlock(),2);
        var stream=water.getFlowing(7,false);
        level.setBlock(center,stream.createLegacyBlock(),2);
        water.tick(level,center,stream);
        if(level.getFluidState(center).isSource()!=refill) throw new IllegalStateException("Water conversion "+level.dimension());
    }

    @GameTest(template = "bastion/mobs/empty", timeoutTicks = 150)
    public static void acid(GameTestHelper helper) {
        var refill = new SprayerRefillRecipe(net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
        AcidScenario.refill(refill, input -> refill.assemble(input, helper.getLevel().registryAccess()), helper.getLevel());
        ScorchedScenario.run(helper, level -> net.minecraft.world.entity.EntityType.COW.create(level));
        waterBudget(helper.getLevel(), true);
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
        waterBudget(scorched, false);
        dev.riftgun.flora.FloraChecks.run(helper.getLevel());
        AcidScenario.run(helper, type -> (LivingEntity) type.create(helper.getLevel()),
            dev.riftgun.flora.Flora.SOIL.get(), dev.riftgun.geology.Geology.ROCK.get(), 34);
    }
}
