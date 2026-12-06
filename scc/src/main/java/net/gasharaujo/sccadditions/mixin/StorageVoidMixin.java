package net.gasharaujo.sccadditions.mixin;

import de.scc.calculator.compat.mekanism.MekChemicals;
import de.scc.calculator.network.SccChemicalStore;
import de.scc.calculator.network.SccStorageBlockEntity;
import de.scc.calculator.network.StorageConnectorBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(value = SccStorageBlockEntity.class, remap = false)
abstract class StorageVoidMixin {
    @Shadow protected abstract SccChemicalStore chemicals();

    @Redirect(method = "insertChemicalVoiding", at = @At(value = "INVOKE",
        target = "Lde/scc/calculator/compat/mekanism/MekChemicals$Tanks;insert(Ljava/lang/String;JZ)J"))
    private long sccAdditions$respectChemicalLimit(MekChemicals.Tanks handler, String chemical,
                                                   long amount, boolean simulate) {
        return handler.insert(chemical, sccAdditions$allowedChemicalAmount(chemical, amount), simulate);
    }

    @Redirect(method = "insertChemicalVoiding", at = @At(value = "INVOKE",
        target = "Lde/scc/calculator/compat/mekanism/MekChemicals$Tanks;insertInto(ILjava/lang/String;JZ)J"))
    private long sccAdditions$respectChemicalSlotLimit(MekChemicals.Tanks handler, int slot, String chemical,
                                                       long amount, boolean simulate) {
        return handler.insertInto(slot, chemical, sccAdditions$allowedChemicalAmount(chemical, amount), simulate);
    }

    @Unique
    private long sccAdditions$allowedChemicalAmount(String chemical, long amount) {
        if (!((StorageConnectorBlockEntity) (Object) this).voidPerKind()) return amount;
        SccChemicalStore store = chemicals();
        return Math.min(amount, Math.max(0, store.perTankCapacity() - store.count(chemical)));
    }
}
