package net.gasharaujo.sccadditions.mixin;

import de.scc.calculator.network.SccItemStore;
import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = SccItemStore.class, remap = false)
abstract class ItemStorageMixin {
    @Shadow private long stored;
    @Shadow private LongSupplier kindLimit;

    @Shadow public abstract int getSlots();
    @Shadow public abstract long room();
    @Shadow protected abstract ItemStack entry(int slot);
    @Shadow protected abstract ItemStack find(ItemStack stack);
    @Shadow protected abstract List<ItemStack> entriesOf(Item item);
    @Shadow protected abstract void addEntry(ItemStack stack);
    @Shadow protected abstract void touched();

    @Inject(method = "countOf", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$countSlots(ItemStack stack, CallbackInfoReturnable<Long> result) {
        result.setReturnValue(sccAdditions$countExact(stack));
    }

    @Inject(method = "insertAnywhere", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$insertAcrossSlots(ItemStack stack, boolean simulate,
                                                 CallbackInfoReturnable<ItemStack> result) {
        if (stack.isEmpty()) return;
        int accepted = sccAdditions$accepted(stack);
        ItemStack remainder = sccAdditions$remainder(stack, accepted);
        if (accepted > 0 && !simulate) {
            sccAdditions$pack(stack, accepted);
            touched();
        }
        result.setReturnValue(remainder);
    }

    @Inject(method = "insertItem", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$insertSlot(int slot, ItemStack stack, boolean simulate,
                                         CallbackInfoReturnable<ItemStack> result) {
        if (stack.isEmpty() || slot < 0 || slot >= getSlots()) return;
        ItemStack existing = entry(slot);
        if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) return;

        int accepted = Math.min(sccAdditions$accepted(stack), Integer.MAX_VALUE - existing.getCount());
        ItemStack remainder = sccAdditions$remainder(stack, accepted);
        if (accepted > 0 && !simulate) {
            if (existing.isEmpty()) addEntry(stack.copyWithCount(accepted));
            else existing.grow(accepted);
            stored += accepted;
            touched();
        }
        result.setReturnValue(remainder);
    }

    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$restoreSlots(ItemStack stack, int count, CallbackInfo info) {
        // Saved stock is restored even if the administrator has since lowered the capacity.
        if (count > 0) sccAdditions$pack(stack, count);
        info.cancel();
    }

    @Unique
    private long sccAdditions$countExact(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        long total = 0;
        for (ItemStack entry : entriesOf(stack.getItem())) {
            if (ItemStack.isSameItemSameComponents(entry, stack)) total += entry.getCount();
        }
        return total;
    }

    @Unique
    private int sccAdditions$accepted(ItemStack stack) {
        long available = room();
        long limit = kindLimit.getAsLong();
        if (limit > 0) available = Math.min(available, Math.max(0, limit - sccAdditions$countExact(stack)));
        return (int) Math.min(available, stack.getCount());
    }

    @Unique
    private void sccAdditions$pack(ItemStack stack, int count) {
        int remaining = count;
        ItemStack first = find(stack);
        if (first != null) {
            remaining -= sccAdditions$grow(first, remaining);
            if (remaining > 0) {
                for (ItemStack other : entriesOf(stack.getItem())) {
                    if (other != first && ItemStack.isSameItemSameComponents(other, stack)) {
                        remaining -= sccAdditions$grow(other, remaining);
                        if (remaining == 0) break;
                    }
                }
            }
        }
        if (remaining > 0) addEntry(stack.copyWithCount(remaining));
        stored += count;
    }

    @Unique
    private static int sccAdditions$grow(ItemStack stack, int requested) {
        int accepted = Math.min(requested, Integer.MAX_VALUE - stack.getCount());
        if (accepted > 0) stack.grow(accepted);
        return accepted;
    }

    @Unique
    private static ItemStack sccAdditions$remainder(ItemStack stack, int accepted) {
        if (accepted == 0) return stack;
        return accepted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - accepted);
    }
}
