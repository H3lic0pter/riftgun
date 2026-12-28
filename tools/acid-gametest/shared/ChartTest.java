package dev.riftgun.adventure.structure;

import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.Rarity;

public final class ChartTest {
    public static void finish(net.minecraft.server.level.ServerLevel world,net.minecraft.world.item.ItemStack item) {
        ChartRequests.tick(world,Long.MAX_VALUE);
        ChartRequests.inventory(world,item);
    }

    public static void charts(GameTestHelper helper) {
        var level=helper.getLevel().getServer().getLevel(ScorchedWorld.KEY);
        var border=level.getWorldBorder();
        double width=border.getSize();
        try {
            border.setSize(32);
            var pos=new BlockPos(2700000,70,2700000);
            var failed=ChartRequests.loot(level,pos,ScorchedMap.Target.RESERVOIR);
            helper.assertTrue(!ChartRequests.missingTarget(failed),"Queued map marked as failed");
            finish(level,failed);
            helper.assertTrue(ChartRequests.missingTarget(failed),"Missing failure hint");
            helper.assertTrue(ChartRequests.missingTarget(ChartRequests.loot(level,pos,ScorchedMap.Target.RESERVOIR)),
                "Cached miss omitted failure hint");
        } finally {
            border.setSize(width);
        }
        var chunks=level.getChunkSource();
        int before=chunks.getLoadedChunksCount();
        var far=new BlockPos(881120,64,174450);
        var deferred=ChartRequests.loot(level,far,ScorchedMap.Target.CITY);
        helper.assertTrue(!deferred.has(DataComponents.MAP_ID),"Cold chest searched synchronously");
        var moved=deferred.copy();
        finish(level,moved);
        helper.assertTrue(moved.has(DataComponents.MAP_ID) && moved.has(DataComponents.MAP_DECORATIONS),"Lost request after moving");
        helper.assertTrue(deferred.getRarity()==Rarity.UNCOMMON && moved.getRarity()==Rarity.UNCOMMON,
            "Pending map changed rarity after resolving");
        var duplicate=ChartRequests.loot(level,far,ScorchedMap.Target.CITY);
        helper.assertTrue(duplicate.has(DataComponents.MAP_ID) && !duplicate.get(DataComponents.MAP_ID).equals(moved.get(DataComponents.MAP_ID)),
            "Region cache did not allocate independent IDs");
        var first=MapItem.getSavedData(moved,level);
        var second=MapItem.getSavedData(duplicate,level);
        first.setColor(0,0,(byte)1);
        var cache=new AdventureCharts();
        cache.enqueue(moved.get(DataComponents.MAP_ID));
        cache.enqueue(duplicate.get(DataComponents.MAP_ID));
        cache.draw(level,Long.MAX_VALUE);
        helper.assertTrue(first.colors[0]==1 && second.colors[0]!=1 && second.colors[0]!=0,"Player exploration leaked");
        for (int id=0;id<256;id++) helper.assertTrue(cache.enqueue(new net.minecraft.world.level.saveddata.maps.MapId(id)),"Early rejection");
        helper.assertTrue(!cache.enqueue(new net.minecraft.world.level.saveddata.maps.MapId(257)),"Unbounded preview queue");
        for (int i=0;i<7;i++) {
            var pos=new BlockPos(i*17000,70,-i*16000);
            for (var target:new ScorchedMap.Target[]{ScorchedMap.Target.DEAD,ScorchedMap.Target.LIGHTHOUSE}) {
                for (int repeat=0;repeat<2;repeat++) {
                    long start=System.nanoTime();
                    var search=new ScorchedMap.Search(level,pos,target);
                    int batches=0;
                    long peak=0;
                    boolean ready;
                    do {
                        long batch=System.nanoTime();
                        ready=search.advance(batch+1_000_000);
                        peak=Math.max(peak,System.nanoTime()-batch);
                        batches++;
                    } while (!ready && batches<1024);
                    helper.assertTrue(ready,"Chart did not finish");
                    var map=search.create();
                    long micros=(System.nanoTime()-start)/1000;
                    helper.assertTrue(map.has(DataComponents.MAP_ID) && map.has(DataComponents.MAP_DECORATIONS),"No "+target);
                    Rarity expected=switch(target) {
                        case CITY, DEAD -> Rarity.UNCOMMON;
                        case RESERVOIR, LIGHTHOUSE -> Rarity.RARE;
                    };
                    helper.assertTrue(map.getRarity()==expected,"Wrong map rarity for "+target);
                    var data=MapItem.getSavedData(map,level);
                    helper.assertTrue(data.colors[0]==0,"Preview generated synchronously");
                    System.out.println("Chart lookup "+target+" "+i+" "+repeat+" "+micros+" us in "+batches+" batches peak "+peak/1000+" us");
                    if (i==0 && repeat==0) {
                        var queue=new AdventureCharts();
                        queue.enqueue(map.get(DataComponents.MAP_ID));
                        int passes=0;
                        while (data.colors[16383]==0 && passes++<1024) queue.draw(level);
                        for (byte pixel:data.colors) helper.assertTrue(pixel!=0,"Missing terrain pixel");
                        System.out.println("Chart preview "+target+" 16384 pixels in "+passes+" batches");
                    }
                }
            }
        }
        helper.assertTrue(chunks.getLoadedChunksCount()==before,"Chart search loaded terrain");
        helper.succeed();
    }
}
