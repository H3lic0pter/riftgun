package dev.riftgun.geology;

import dev.riftgun.acid.AcidContent;
import dev.riftgun.acid.CorrosiveSea;
import dev.riftgun.flora.Flora;
import java.util.Arrays;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder
@PrefixGameTestTemplate(false)
public class GeologyChecks {
    @GameTest(template = "bastion/mobs/empty")
    public static void coast(GameTestHelper helper) {
        var sea = helper.getLevel().getServer().getLevel(CorrosiveSea.KEY);
        checkBlocks(sea);
        checkNoise(sea);
        var density = sea.getChunkSource().randomState().router().finalDensity();
        Random random = new Random(32841);
        int samples = 0;
        int[] counts = new int[8];
        for (int i=0; i<30000 && samples<32; i++) {
            int x=random.nextInt(4000)*16-31992, z=random.nextInt(4000)*16-31992;
            double a=density.compute(new DensityFunction.SinglePointContext(x,64,z));
            if (Math.abs(a) > 0.025) continue;
            scan(sea, x, z, counts);
            samples++;
        }
        System.out.println("Coast totals "+Arrays.toString(counts));
        check(samples==32 && counts[0]>100 && counts[1]>100, "Missing shoreline");
        check(counts[2]>0 && counts[3]>0 && counts[4]>0 && counts[5]>0, "Missing beach or weathering");
        check(counts[6]>0 && counts[7]>0, "Missing deposits");
        helper.succeed();
    }

    private static void checkBlocks(ServerLevel sea) {
        var p=new BlockPos(0,80,0);
        for (var item: Geology.items()) {
            var state = Block.byItem(item).defaultBlockState();
            boolean gravel = state.is(Geology.GRAVEL.get());
            check(state.is(gravel ? BlockTags.MINEABLE_WITH_SHOVEL : BlockTags.MINEABLE_WITH_PICKAXE), "Tool "+item);
            check(state.requiresCorrectToolForDrops()!=gravel, "Harvest "+item);
            check((state.getBlock() instanceof FallingBlock)==gravel, "Gravity "+item);
            check(state.getLightEmission(sea,p)==(state.is(Geology.CRYSTAL.get())?4:0), "Light "+item);
            var tool = (gravel ? Items.WOODEN_SHOVEL : Items.WOODEN_PICKAXE).getDefaultInstance();
            var loot=Block.getDrops(state,sea,p,null,null,tool);
            check(loot.size()==1 && loot.getFirst().is(item) && loot.getFirst().getCount()==1, "Drops "+item);
        }
    }

    private static void checkNoise(ServerLevel sea) {
        var noise=new SimplexNoise(RandomSource.create(sea.getSeed() ^ 0x42b78ab9245L));
        Random random=new Random(463123);
        int[] counts=new int[4];
        int beaches=0;
        for(int i=0;i<100000;i++) {
            double sample=noise.getValue(random.nextDouble()*8000-4000,random.nextDouble()*8000-4000);
            counts[AcidGeologyFeature.bed(sample).ordinal()]++;
            if (sample>0.225) beaches++;
        }
        System.out.println("Geozone "+Arrays.toString(counts)+" eligible beach rolls "+beaches);
        int[] expected={60000,25000,12000,3000};
        for (int i=0;i<4;i++) check(Math.abs(counts[i]-expected[i])<1200,"Bed proportion "+i);
        check(Math.abs(beaches-35000)<1200,"Beach noise");
    }

    private static void scan(ServerLevel sea, int x, int z, int[] counts) {
        var chunk=sea.getChunk(x>>4,z>>4);
        var p=new BlockPos.MutableBlockPos();
        for (int a=x-8;a<x+8;a++) for (int b=z-8;b<z+8;b++) {
            boolean land=chunk.getBlockState(p.set(a,64,b)).isSolid();
            counts[land?0:1]++;
            check(chunk.getBlockState(p.set(a,30,b)).is(AcidContent.BLOCK.get()), "Channel "+p);
            check(chunk.getBlockState(p.set(a,5,b)).is(Geology.ROCK.get()), "Substrate "+p);
            if (!land) check(chunk.getBlockState(p.set(a,63,b)).is(AcidContent.BLOCK.get()), "Sea level "+p);
            for(int y=6;y<=105;y++) {
                var state = chunk.getBlockState(p.set(a,y,b));
                if(state.isAir())continue;
                if(state.is(Flora.SPROUT.get()) || state.is(Flora.FLOWER.get()) || state.is(Flora.MUSHROOM.get()))
                    check(chunk.getBlockState(p.set(a,y-1,b)).is(Flora.SOIL.get()), "Unsupported plant "+p);
                check(!state.is(Blocks.STONE), "Vanilla stone "+p);
                if (state.is(Geology.GRAVEL.get())) {
                    check(chunk.getBlockState(p.set(a,y-1,b)).isSolid(), "Unsupported gravel "+p);
                    if (y==64 && (a&15)>0 && (a&15)<15 && (b&15)>0 && (b&15)<15) {
                        for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL)
                            if (chunk.getBlockState(p.set(a,y,b).move(side)).isAir())
                                check(chunk.getBlockState(p.set(a,63,b)).is(Geology.GRAVEL.get()), "Exposed beach lip "+p);
                    }
                    if(y>=64)counts[2]++;
                    if(!land && y>=60)counts[3]++;
                }
                if(state.is(Geology.POROUS.get()) && y>=64)counts[4]++;
                if(state.is(Geology.POROUS.get()) && y>=36 && y<=60)counts[5]++;
                if(state.is(Geology.SULFUR.get()))counts[6]++;
                if (state.is(Geology.CRYSTAL.get())) {
                    check(y>=8 && y<=24 && chunk.getBlockState(p.set(a,y+1,b)).is(AcidContent.BLOCK.get()),
                        "Crystal outside exposed seabed at "+a+" "+y+" "+b);
                    counts[7]++;
                }
            }
        }
    }

    private static void check(boolean value, String message) {
        if(!value)throw new IllegalStateException(message);
    }
}
