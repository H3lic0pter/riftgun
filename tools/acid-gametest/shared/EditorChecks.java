package dev.riftgun.adventure.structure;

import java.io.IOException;
import java.nio.file.Files;

public final class EditorChecks {
    private EditorChecks() {}

    public static void run() {
        for (String key : ScorchedLibrary.names()) {
            if (key.equals("scorched/city")) continue;
            var t = ScorchedLibrary.sample(key,true,12345L);
            if (t.cells().isEmpty()) throw new AssertionError("Empty sample "+key);
            for (var cell : t.cells())
                if (!BuildTemplate.inside(t.anchor().offset(cell.offset()),t.size()))
                    throw new AssertionError("Outside "+key+" "+cell.offset());
            if (key.equals(ScorchedLibrary.SHOW)) continue;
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
        System.out.println("Scorched editor samples passed");
    }
}
