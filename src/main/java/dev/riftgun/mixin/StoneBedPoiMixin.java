package dev.riftgun.mixin;

import dev.riftgun.scorched.CityContent;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PoiTypes.class)
abstract class StoneBedPoiMixin {
    // Vanilla HOME indexes only the head states of its sixteen beds.
    @ModifyVariable(method={"forState","hasPoi"}, at=@At("HEAD"), argsOnly=true)
    private static BlockState riftgun$bed(BlockState state) {
        return state.getBlock() instanceof net.minecraft.world.level.block.BedBlock && state.is(CityContent.BED.get())
            ? Blocks.WHITE_BED.withPropertiesOf(state) : state;
    }
}
