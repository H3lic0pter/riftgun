package dev.riftgun.acid;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder
@PrefixGameTestTemplate(false)
public class AcidTest {
    @GameTest(template = "bastion/mobs/empty")
    public static void acidCore(GameTestHelper helper) {
        CoreChecks.run(helper.getLevel());
        helper.succeed();
    }

    @GameTest(template = "bastion/mobs/empty", timeoutTicks = 150)
    public static void acid(GameTestHelper helper) {
        var refill = new SprayerRefillRecipe(net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
        AcidScenario.refill(refill, input -> refill.assemble(input, helper.getLevel().registryAccess()), helper.getLevel());
        dev.riftgun.flora.FloraChecks.run(helper.getLevel());
        AcidScenario.run(helper, type -> (LivingEntity) type.create(helper.getLevel()),
            dev.riftgun.flora.Flora.SOIL.get(), dev.riftgun.geology.Geology.ROCK.get(), 34);
    }
}
