package dev.riftgun.adventure.structure;

import dev.riftgun.scorched.relic.*;
import java.io.IOException;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;

public final class LighthouseEditorChecks {
    public static void check(GameTestHelper helper) {
        String name="scorched/lighthouse";
        var draft=LighthousePlan.prepare(ScorchedLibrary.sample(name,true,0),false);
        ScorchedLibrary.validate(name,draft);
        helper.assertTrue(draft.cells().stream().filter(c->c.state().getBlock() instanceof SolarBlock)
            .allMatch(c->!c.state().getValue(SolarBlock.LIT) && dev.riftgun.core.nbt.Nbt.getBoolean(c.data(),"Draft")),"Editor must be inert");
        var path=BuildTemplate.folder(helper.getLevel().getServer()).resolve("test_lighthouse.nbt");
        try {
            draft.save(path,name);
            var restored=BuildTemplate.read(path,name);
            ScorchedLibrary.validate(name,restored);
            var live=LighthousePlan.prepare(restored,true);
            helper.assertTrue(live.cells().size()==draft.cells().size(),"Tower lost cells during round trip");
            helper.assertTrue(live.cells().stream().filter(c->c.state().is(Relics.LENS.get()))
                .allMatch(c->c.data().contains("CoreOffset") && c.state().getValue(SolarBlock.LIT)),"Disconnected lens");
            helper.assertTrue(live.cells().stream().filter(c->c.data()!=null && c.data().contains("LootTable")).count()==3,
                "Missing keeper, maintenance or lantern loot");
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        try {
            ScorchedLibrary.validate(name,new BuildTemplate(draft.size(),draft.anchor(),List.of()));
            throw new IllegalStateException("Empty tower allowed");
        } catch (IllegalArgumentException expected) {
            System.out.println("Lighthouse export round trip and device validation passed");
        }
    }
}
