package dev.riftgun.acid;

import dev.riftgun.fuel.PortalGunComponents;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.fluid.ItemAccessFluidHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public final class SprayerTransfer {
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.Fluid.ITEM,
            (stack, access) -> new ItemAccessFluidHandler(access, PortalGunComponents.FLUID.get(), SprayerFluids.CAPACITY) {
                @Override public boolean isValid(int index, FluidResource fluid) {
                    return super.isValid(index, fluid) && fluid.getFluid() == AcidContent.SOURCE.get();
                }
            }, AcidContent.SPRAYER.get());
    }

    private SprayerTransfer() {}
}
