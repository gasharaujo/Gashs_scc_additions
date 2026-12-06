package net.gasharaujo.sccadditions.mixin;

import de.scc.calculator.calc.StackKey;
import de.scc.calculator.client.screen.AmountMath;
import de.scc.calculator.client.screen.CustomRecipeScreen;
import de.scc.calculator.client.screen.ItemPickerScreen;
import de.scc.calculator.client.screen.SccContainerScreen;
import de.scc.calculator.client.screen.ViewerAreas;
import de.scc.calculator.compat.mekanism.MekChemicals;
import de.scc.calculator.network.CustomProcessingCalculatorBlockEntity;
import de.scc.calculator.network.CustomRecipe;
import de.scc.calculator.network.CustomRecipeMenu;
import de.scc.calculator.network.ItemFilter;
import de.scc.calculator.network.SubstanceItem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.gasharaujo.sccadditions.RecipeGraphics;
import net.gasharaujo.sccadditions.RecipeTags;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = CustomRecipeScreen.class, remap = false)
abstract class CustomRecipeScreenMixin extends SccContainerScreen<CustomRecipeMenu> {
    @Shadow @Final private StackKey[] inKey;
    @Shadow @Final private int[] inCount;
    @Shadow private boolean dirty;
    @Shadow private int editField;
    @Shadow private int editX;
    @Shadow private int editY;
    @Shadow private int editW;
    @Shadow private String typed;
    @Shadow private boolean typedPristine;
    @Shadow protected abstract void cancelEdit();
    @Shadow protected abstract int fieldAt(double x, double y);
    @Shadow protected abstract int in(int field);
    @Shadow protected abstract void commitEdit();

    @Unique private static final int sccAdditions$GAS_X = 168;
    @Unique private static final int sccAdditions$BASE_Y = 45;
    @Unique private static final int sccAdditions$GAS_FIELD = 22;
    @Unique private final CustomRecipe.In[] sccAdditions$gases = new CustomRecipe.In[2];

    protected CustomRecipeScreenMixin(CustomRecipeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Unique
    private boolean sccAdditions$gasSlots() {
        return MekChemicals.loaded() || sccAdditions$gases[0] != null || sccAdditions$gases[1] != null;
    }

    @Unique
    private Rect2i sccAdditions$area(int index) {
        return new Rect2i(leftPos + sccAdditions$GAS_X - 1, topPos + sccAdditions$BASE_Y + index * 18 - 1, 18, 18);
    }

    @Unique
    private int sccAdditions$hit(double x, double y) {
        if (!sccAdditions$gasSlots()) return -1;
        for (int index = 0; index < sccAdditions$gases.length; index++) {
            var area = sccAdditions$area(index);
            if (x >= area.getX() && x < area.getX() + 18 && y >= area.getY() && y < area.getY() + 18) return index;
        }
        return -1;
    }

    @ModifyConstant(method = {"fieldX", "renderBg"}, constant = @Constant(intValue = 168))
    private int sccAdditions$moveFluids(int x) {
        return sccAdditions$gasSlots() ? x - 20 : x;
    }

    @Inject(method = "resetDraft", at = @At("TAIL"))
    private void sccAdditions$reset(CallbackInfo info) {
        Arrays.fill(sccAdditions$gases, null);
    }

    @Redirect(method = "load", at = @At(value = "INVOKE",
        target = "Lde/scc/calculator/network/CustomProcessingCalculatorBlockEntity;recipe(I)Lde/scc/calculator/network/CustomRecipe;"))
    private CustomRecipe sccAdditions$load(CustomProcessingCalculatorBlockEntity calculator, int slot) {
        CustomRecipe recipe = calculator.recipe(slot);
        if (recipe == null) return null;
        var items = new ArrayList<CustomRecipe.In>();
        var routes = new ArrayList<CustomRecipe.Route>();
        int gas = 0;
        for (int index = 0; index < recipe.inputs().size(); index++) {
            var input = recipe.inputs().get(index);
            var route = recipe.options().route(index);
            if (gas < sccAdditions$gases.length && input.consumed() && route.isDefault()
                    && SubstanceItem.chemicalOf(input.item()) != null) {
                sccAdditions$gases[gas++] = input;
            } else {
                items.add(input);
                routes.add(route);
            }
        }
        return gas == 0 ? recipe : new CustomRecipe(recipe.outputs(), items, recipe.fluids(), recipe.reversed(),
            recipe.options().withRoutes(routes));
    }

    @Inject(method = "draft", at = @At("RETURN"), cancellable = true)
    private void sccAdditions$saveGases(CallbackInfoReturnable<CustomRecipe> result) {
        if (sccAdditions$gases[0] == null && sccAdditions$gases[1] == null) return;
        CustomRecipe recipe = result.getReturnValue();
        var inputs = new ArrayList<>(recipe.inputs());
        for (var gas : sccAdditions$gases) {
            if (gas != null) inputs.add(gas);
        }
        result.setReturnValue(new CustomRecipe(recipe.outputs(), inputs, recipe.fluids(), recipe.reversed(), recipe.options()));
    }

    @Inject(method = "sccGhostSlots", at = @At("RETURN"), cancellable = true)
    private void sccAdditions$ghosts(CallbackInfoReturnable<List<ViewerAreas.GhostSlot>> result) {
        if (!MekChemicals.loaded()) return;
        List<ViewerAreas.GhostSlot> slots = new ArrayList<>(result.getReturnValue().size() + 2);
        // The editor already accepts chemical outputs. Direct chemical inputs to their own column.
        var nativeSlots = result.getReturnValue();
        for (int index = 0; index < nativeSlots.size(); index++) {
            var slot = nativeSlots.get(index);
            slots.add(index < 4 ? slot : slot.withChemical(null));
        }
        for (int index = 0; index < sccAdditions$gases.length; index++) {
            int gas = index;
            slots.add(new ViewerAreas.GhostSlot(sccAdditions$area(gas), null)
                .withChemical(id -> sccAdditions$putGas(gas, SubstanceItem.chemicalKey(id), 1000)));
        }
        result.setReturnValue(slots);
    }

    @Inject(method = "takeFromJei", at = @At("TAIL"))
    private void sccAdditions$importGases(List<ItemStack> outputs, List<ItemStack> inputs, List<FluidStack> fluids,
                                        CallbackInfo info) {
        int gas = 0;
        for (ItemStack stack : inputs) {
            if (gas >= sccAdditions$gases.length) break;
            if (SubstanceItem.chemicalOf(stack) != null) {
                sccAdditions$putGas(gas++, StackKey.of(stack), stack.getCount());
            }
        }
        int moved = 0;
        for (int index = 0; index < inKey.length && moved < gas; index++) {
            if (SubstanceItem.chemicalOf(inKey[index]) != null) {
                inKey[index] = null;
                inCount[index] = 0;
                moved++;
            }
        }
    }

    @Unique
    private void sccAdditions$putGas(int slot, StackKey key, int amount) {
        if (SubstanceItem.chemicalOf(key) == null) return;
        sccAdditions$gases[slot] = new CustomRecipe.In(key, Math.clamp(amount, 1, CustomRecipe.MAX_MB), true);
        dirty = true;
    }

    @Inject(method = "sccMouseClicked", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$click(double x, double y, int button, CallbackInfoReturnable<Boolean> result) {
        int slot = sccAdditions$hit(x, y);
        if (slot >= 0) {
            if (editField >= 0 && x >= editX && x < editX + editW && y >= editY && y < editY + 14) {
                result.setReturnValue(true);
                return;
            }
            commitEdit();
            if (button == 2 && sccAdditions$gases[slot] != null) {
                editField = sccAdditions$GAS_FIELD + slot;
                typed = Integer.toString(sccAdditions$gases[slot].count());
                typedPristine = true;
            } else if (button == 1) {
                sccAdditions$gases[slot] = null;
                dirty = true;
            } else if (button == 0 && MekChemicals.loaded() && minecraft != null) {
                var carried = menu.getCarried();
                var chemical = MekChemicals.chemicalIn(carried);
                if (chemical != null) {
                    sccAdditions$putGas(slot, SubstanceItem.chemicalKey(chemical), 1000);
                } else {
                    minecraft.setScreen(new ItemPickerScreen((CustomRecipeScreen) (Object) this,
                        key -> sccAdditions$putGas(slot, key, 1000)).withSubstances());
                }
            }
            result.setReturnValue(true);
            return;
        }
        if (button != 2 || !RecipeGraphics.control() || editField >= 0) return;
        int field = fieldAt(x, y);
        if (field < 10 || field >= 19) return;
        int index = in(field);
        StackKey key = inKey[index];
        if (key == null || SubstanceItem.is(key)) return;
        List<String> tags = ItemFilter.tagsOf(key.item());
        if (tags.isEmpty()) return;
        int current = tags.indexOf(RecipeTags.tag(key));
        String next = current + 1 == tags.size() ? "" : tags.get(current + 1);
        inKey[index] = RecipeTags.withTag(key, next);
        dirty = true;
        result.setReturnValue(true);
    }

    @Inject(method = "sccMouseScrolled", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$scroll(double x, double y, double horizontal, double vertical,
                                     CallbackInfoReturnable<Boolean> result) {
        int slot = sccAdditions$hit(x, y);
        if (slot < 0 || vertical == 0) return;
        commitEdit();
        var gas = sccAdditions$gases[slot];
        if (gas != null) {
            int increment = RecipeGraphics.control() ? 1000 : RecipeGraphics.shift() ? 100 : 1;
            sccAdditions$putGas(slot, gas.item(), gas.count() + (vertical > 0 ? increment : -increment));
        }
        result.setReturnValue(true);
    }

    @Inject(method = "fieldX", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$editX(int field, CallbackInfoReturnable<Integer> result) {
        if (field >= sccAdditions$GAS_FIELD) result.setReturnValue(leftPos + sccAdditions$GAS_X);
    }

    @Inject(method = "fieldY", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$editY(int field, CallbackInfoReturnable<Integer> result) {
        if (field >= sccAdditions$GAS_FIELD) {
            result.setReturnValue(topPos + sccAdditions$BASE_Y + 18 * (field - sccAdditions$GAS_FIELD));
        }
    }

    @Inject(method = "editValue", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$editValue(CallbackInfoReturnable<Integer> result) {
        if (editField >= sccAdditions$GAS_FIELD) {
            var gas = sccAdditions$gases[editField - sccAdditions$GAS_FIELD];
            result.setReturnValue(gas == null ? 0 : gas.count());
        }
    }

    @Inject(method = "commitEdit", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$commitGas(CallbackInfo info) {
        if (editField < sccAdditions$GAS_FIELD) return;
        int slot = editField - sccAdditions$GAS_FIELD;
        long amount = AmountMath.eval(typed);
        cancelEdit();
        var gas = sccAdditions$gases[slot];
        if (gas != null && amount != Long.MIN_VALUE) {
            sccAdditions$putGas(slot, gas.item(), Math.clamp(amount, 1, CustomRecipe.MAX_MB));
        }
        info.cancel();
    }

    @Inject(method = "renderBg", at = @At("TAIL"))
    private void sccAdditions$renderGasSlots(@Coerce Object graphics, float partial, int mouseX, int mouseY,
                                             CallbackInfo info) {
        if (!sccAdditions$gasSlots()) return;
        for (int index = 0; index < sccAdditions$gases.length; index++) {
            var area = sccAdditions$area(index);
            RecipeGraphics.gasSlot(graphics, area.getX() + 1, area.getY() + 1);
        }
    }

    @Inject(method = "sccRender", at = @At(value = "INVOKE",
        target = "Lde/scc/calculator/client/screen/CustomRecipeScreen;labelBook()V"))
    private void sccAdditions$renderGasIcons(@Coerce Object graphics, int mouseX, int mouseY, float partial,
                                             CallbackInfo info) {
        for (int index = 0; index < sccAdditions$gases.length; index++) {
            var gas = sccAdditions$gases[index];
            if (gas != null) {
                var area = sccAdditions$area(index);
                RecipeGraphics.gasIcon(graphics, font, area.getX() + 1, area.getY() + 1, gas);
            }
        }
    }

    @Inject(method = "sccRender", at = @At("TAIL"))
    private void sccAdditions$gasTooltip(@Coerce Object graphics, int mouseX, int mouseY, float partial, CallbackInfo info) {
        if (!menu.getCarried().isEmpty() || editField >= 0) return;
        int slot = sccAdditions$hit(mouseX, mouseY);
        if (slot >= 0) RecipeGraphics.gasTooltip(graphics, font, mouseX, mouseY, sccAdditions$gases[slot]);
    }

    @Inject(method = "renderTooltips", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$tagTooltip(@Coerce Object graphics, int x, int y, CallbackInfo info) {
        if (!menu.getCarried().isEmpty() || editField >= 0) return;
        int field = fieldAt(x, y);
        if (field < 10 || field >= 19) return;
        StackKey key = inKey[in(field)];
        String tag = RecipeTags.tag(key);
        if (!tag.isEmpty()) {
            RecipeGraphics.tagTooltip(graphics, font, x, y, tag, inCount[in(field)]);
            info.cancel();
        }
    }
}
