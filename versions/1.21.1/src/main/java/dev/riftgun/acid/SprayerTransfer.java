package dev.riftgun.acid;

import dev.riftgun.fuel.PortalGunComponents;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;

public final class SprayerTransfer {
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.FluidHandler.ITEM,
            (stack, ignored) -> new FluidHandlerItemStack(PortalGunComponents.FLUID, stack, SprayerFluids.CAPACITY) {
                @Override public boolean isFluidValid(int tank, FluidStack fluid) {
                    return canFillFluidType(fluid);
                }
                @Override public boolean canFillFluidType(FluidStack fluid) {
                    return !fluid.isEmpty() && fluid.getFluid() == AcidContent.SOURCE.get();
                }
            }, AcidContent.SPRAYER.get());
    }

    private SprayerTransfer() {}
}
