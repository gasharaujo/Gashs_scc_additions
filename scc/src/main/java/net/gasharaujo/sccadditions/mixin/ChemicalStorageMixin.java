package net.gasharaujo.sccadditions.mixin;

import de.scc.calculator.network.SccChemicalStore;
import java.util.List;
import java.util.Map;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = SccChemicalStore.class, remap = false)
abstract class ChemicalStorageMixin {
    @Shadow @Final private List<String> ids;
    @Shadow @Final private List<Long> amounts;
    @Shadow @Final private Runnable changed;

    @Shadow public abstract int tanks();
    @Shadow public abstract long extract(int tank, long amount, boolean simulate);
    @Shadow protected abstract long capacity();
    @Shadow protected abstract int maxTanks();

    @Inject(method = "insert", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$insertAcrossTanks(String chemical, long amount, boolean simulate,
                                                CallbackInfoReturnable<Long> result) {
        if (chemical == null || chemical.isEmpty() || amount <= 0) return;
        long capacity = capacity();
        if (capacity <= 0) {
            result.setReturnValue(0L);
            return;
        }
        long remaining = Math.min(amount, sccAdditions$roomFor(chemical));
        long requested = remaining;
        for (int tank = 0; tank < ids.size() && remaining > 0; tank++) {
            if (chemical.equals(ids.get(tank))) {
                long added = Math.min(remaining, Math.max(0, capacity - amounts.get(tank)));
                if (!simulate && added > 0) amounts.set(tank, amounts.get(tank) + added);
                remaining -= added;
            }
        }

        int free = maxTanks() - ids.size();
        if (remaining > 0 && free > 0) {
            if (simulate) {
                long emptyRoom = capacity > Long.MAX_VALUE / free ? Long.MAX_VALUE : capacity * free;
                remaining -= Math.min(remaining, emptyRoom);
            } else {
                for (int tank = 0; remaining > 0 && tank < free; tank++) {
                    long added = Math.min(remaining, capacity);
                    ids.add(chemical);
                    amounts.add(added);
                    remaining -= added;
                }
            }
        }

        long accepted = requested - remaining;
        if (!simulate && accepted > 0) changed.run();
        result.setReturnValue(accepted);
    }

    @Inject(method = "insertInto", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$insertTank(int tank, String chemical, long amount, boolean simulate,
                                         CallbackInfoReturnable<Long> result) {
        if (chemical == null || chemical.isEmpty() || amount <= 0 || tank < 0 || tank >= tanks()) return;
        boolean occupied = tank < ids.size();
        long present = occupied ? amounts.get(tank) : 0;
        if (occupied && !chemical.equals(ids.get(tank))) return;

        long accepted = Math.min(Math.min(amount, Math.max(0, capacity() - present)), sccAdditions$roomFor(chemical));
        if (accepted > 0 && !simulate) {
            if (occupied) amounts.set(tank, present + accepted);
            else {
                ids.add(chemical);
                amounts.add(accepted);
            }
            changed.run();
        }
        result.setReturnValue(accepted);
    }

    @Inject(method = "count", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$countTanks(String chemical, CallbackInfoReturnable<Long> result) {
        result.setReturnValue(sccAdditions$countChemical(chemical));
    }

    @Inject(method = "drain", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$drainTanks(String chemical, long amount, boolean simulate,
                                         CallbackInfoReturnable<Long> result) {
        if (chemical == null || amount <= 0) return;
        long remaining = amount;
        for (int tank = ids.size() - 1; tank >= 0 && remaining > 0; tank--) {
            if (chemical.equals(ids.get(tank))) remaining -= extract(tank, remaining, simulate);
        }
        result.setReturnValue(amount - remaining);
    }

    @Inject(method = "collect", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$collectTanks(Map<String, Long> contents, CallbackInfo info) {
        for (int tank = 0; tank < ids.size(); tank++) {
            contents.merge(ids.get(tank), amounts.get(tank), ChemicalStorageMixin::sccAdditions$saturatingSum);
        }
        info.cancel();
    }

    @Inject(method = "totalAmount", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$totalAmount(CallbackInfoReturnable<Long> result) {
        long total = 0;
        for (long amount : amounts) total = sccAdditions$saturatingSum(total, amount);
        result.setReturnValue(total);
    }

    @Redirect(method = "load", at = @At(value = "INVOKE",
        target = "Lde/scc/calculator/network/SccChemicalStore;indexOf(Ljava/lang/String;)I"))
    private int sccAdditions$restoreIndividualTanks(SccChemicalStore store, String chemical) {
        return -1;
    }

    @Unique
    private long sccAdditions$roomFor(String chemical) {
        return Long.MAX_VALUE - sccAdditions$countChemical(chemical);
    }

    @Unique
    private long sccAdditions$countChemical(String chemical) {
        long total = 0;
        for (int tank = 0; tank < ids.size(); tank++) {
            if (ids.get(tank).equals(chemical)) total = sccAdditions$saturatingSum(total, amounts.get(tank));
        }
        return total;
    }

    @Unique
    private static long sccAdditions$saturatingSum(long first, long second) {
        return second > Long.MAX_VALUE - first ? Long.MAX_VALUE : first + second;
    }
}
