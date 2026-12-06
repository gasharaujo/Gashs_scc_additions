package net.gasharaujo.sccadditions.mixin;

import de.scc.calculator.calc.StackKey;
import de.scc.calculator.client.screen.NetworkTerminalScreen;
import de.scc.calculator.network.FluidBuckets;
import de.scc.calculator.network.SubstanceItem;
import net.gasharaujo.sccadditions.TerminalOrders;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(value = NetworkTerminalScreen.class, remap = false)
abstract class TerminalScreenMixin implements TerminalOrders {
    @Shadow protected abstract StackKey orderKey(StackKey key);
    @Shadow protected abstract void openOrder(StackKey key);

    @Override
    @Invoker("modalOpen")
    public abstract boolean sccAdditions$modalOpen();

    @Invoker("orderFluid")
    protected abstract void sccAdditions$transformationOrder(Fluid fluid);

    @Override
    public void sccAdditions$orderFluid(Fluid fluid) {
        StackKey key = SubstanceItem.fluidKey(BuiltInRegistries.FLUID.getKey(fluid).toString());
        if (key == null) return;
        StackKey craftable = orderKey(key);
        if (craftable != null) {
            openOrder(craftable);
        } else if (!FluidBuckets.filledBucket(fluid).isEmpty()) {
            sccAdditions$transformationOrder(fluid);
        } else {
            openOrder(key);
        }
    }
}
