package dev.riftgun.adventure.structure;

import java.io.IOException;
import java.nio.file.Files;

public final class EditorChecks {
    private EditorChecks() {}

    public static void run() {
        var choices = BuildJobs.lootChoices();
        for (var id : dev.riftgun.scorched.worldgen.settlement.ScorchedPieces.CITY) {
            String command = "scorched/" + id;
            String table = ScorchedLibrary.TABLES.contains(id) ? id : "household";
            if (!choices.contains(command) || !BuildJobs.table(command).equals(ScorchedLibrary.cabinetTable(table)))
                throw new AssertionError("Missing or invalid loot alias " + command);
        }
        for (String key : ScorchedLibrary.names()) {
            if (key.equals("scorched/city")) continue;
            var t = ScorchedLibrary.sample(key,true,12345L);
            if (t.cells().isEmpty()) throw new AssertionError("Empty sample "+key);
            for (var cell : t.cells())
                if (!BuildTemplate.inside(t.anchor().offset(cell.offset()),t.size()))
                    throw new AssertionError("Outside "+key+" "+cell.offset());
            if (key.equals(ScorchedLibrary.SHOW)) continue;
            if (!BuildJobs.defaultAnchor(key,t.size()).equals(t.anchor()))
                throw new AssertionError("Manual export anchor " + key);
            ScorchedLibrary.validate(key,t);
            try {
                var dir=Files.createTempDirectory("riftgun-editor");
                var file=dir.resolve("test.nbt");
                try {
                    t.save(file,key);
                    var restored=BuildTemplate.read(file,key);
                    ScorchedLibrary.validate(key,restored);
                    if(restored.cells().size()!=t.cells().size()) throw new AssertionError("Lost blocks "+key);
                } finally {
                    Files.deleteIfExists(file);
                    Files.deleteIfExists(dir);
                }
            } catch (IOException e) {
                throw new AssertionError(key,e);
            }
        }
        try {
            var drafts=Files.createTempDirectory("riftgun-draft-capacity");
            try {
                for (int i=0;i<512;i++) Files.createFile(drafts.resolve(i+".nbt"));
                ScorchedLibrary.checkCapacity(drafts.resolve("1.nbt"),"scorched/1");
                try {
                    ScorchedLibrary.checkCapacity(drafts.resolve("513.nbt"),"scorched/513");
                    throw new AssertionError("Draft limit bypassed");
                } catch (IOException expected) {
                    if (!expected.getMessage().contains("513")) throw expected;
                }
            } finally {
                for (int i=0;i<512;i++) Files.deleteIfExists(drafts.resolve(i+".nbt"));
                Files.deleteIfExists(drafts);
            }
        } catch (IOException ex) { throw new AssertionError(ex); }
        System.out.println("Scorched editor samples passed");
    }
}
