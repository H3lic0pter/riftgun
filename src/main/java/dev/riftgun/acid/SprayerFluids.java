package dev.riftgun.acid;

import dev.riftgun.fuel.PortalGunComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** World scooping and crafting replace the contents. Automation always transfers exact volumes. */
public final class SprayerFluids {
    public static final int CAPACITY = 1000;
    public static final int SHOT = 40;

    public static int amount(ItemStack stack) {
        return stack.getOrDefault(PortalGunComponents.FLUID, SimpleFluidContent.EMPTY).getAmount();
    }

    public static void fill(ItemStack stack) {
        stack.set(PortalGunComponents.FLUID, SimpleFluidContent.copyOf(new FluidStack(AcidContent.SOURCE.get(), CAPACITY)));
    }

    public static void consume(ItemStack stack, int amount) {
        var stored = stack.getOrDefault(PortalGunComponents.FLUID, SimpleFluidContent.EMPTY).copy();
        if (stored.getAmount() < amount) throw new IllegalStateException("Insufficient acid");
        stored.shrink(amount);
        if (stored.isEmpty()) stack.remove(PortalGunComponents.FLUID);
        else stack.set(PortalGunComponents.FLUID, SimpleFluidContent.copyOf(stored));
    }

    /** Null means unsupported or insufficient. Empty is a valid consumed container. */
    static ItemStack drainedCopy(ItemStack stack) {
        if (stack.isEmpty() || stack.is(AcidContent.SPRAYER.get())) return null;
        if (stack.is(AcidContent.BUCKET.get())) return new ItemStack(net.minecraft.world.item.Items.BUCKET);
        var handler = FluidUtil.getFluidHandler(stack.copyWithCount(1)).orElse(null);
        if (handler == null) return null;
        var requested = new FluidStack(AcidContent.SOURCE.get(), CAPACITY);
        if (handler.drain(requested, IFluidHandler.FluidAction.SIMULATE).getAmount() != CAPACITY) return null;
        if (handler.drain(requested, IFluidHandler.FluidAction.EXECUTE).getAmount() != CAPACITY) return null;
        return handler.getContainer();
    }

    static boolean interact(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var player = context.getPlayer();
        if (player == null || !level.mayInteract(player, pos)) return false;
        var sided = FluidUtil.getFluidHandler(level, pos, context.getClickedFace()).orElse(null);
        var other = FluidUtil.getFluidHandler(level, pos, null).orElse(null);
        if (sided == null && other == null) return false;
        if (level.isClientSide()) return true;
        var stack = context.getItemInHand();
        for (boolean extract : new boolean[]{true, false}) {
            for (var tank : new IFluidHandler[]{sided, other}) {
                if (tank == null) continue;
                var result = extract ? FluidUtil.tryFillContainer(stack, tank, CAPACITY, player, true)
                    : FluidUtil.tryEmptyContainer(stack, tank, CAPACITY, player, true);
                if (result.isSuccess()) {
                    player.setItemInHand(context.getHand(), result.getResult());
                    return true;
                }
            }
        }
        return true;
    }

    private SprayerFluids() {}
}
