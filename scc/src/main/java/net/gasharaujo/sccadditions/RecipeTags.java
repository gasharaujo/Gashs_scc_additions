package net.gasharaujo.sccadditions;

import de.scc.calculator.calc.SccRecipe;
import de.scc.calculator.calc.StackKey;
import de.scc.calculator.network.CraftStep;
import de.scc.calculator.network.CustomRecipe;
import de.scc.calculator.network.SubstanceItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class RecipeTags {
    public static final String TAG_FIELD = "gash_scc_additions_tag";

    private RecipeTags() {}

    public static String tag(StackKey key) {
        if (key == null || SubstanceItem.is(key)) return "";
        CustomData data = key.display().get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : RecipePlatform.tagValue(data.copyTag());
    }

    public static StackKey withTag(StackKey key, String tag) {
        ItemStack stack = key.display().copy();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, data -> {
            if (tag.isEmpty()) data.remove(TAG_FIELD);
            else data.putString(TAG_FIELD, tag);
        });
        if (stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        }
        return StackKey.of(stack);
    }

    public static boolean hasTags(CustomRecipe recipe) {
        return recipe != null && recipe.inputs().stream().anyMatch(input -> !tag(input.item()).isEmpty());
    }

    public static SccRecipe expand(SccRecipe recipe) {
        List<SccRecipe.Input> ingredients = new ArrayList<>(recipe.inputs().size());
        boolean changed = false;
        for (SccRecipe.Input input : recipe.inputs()) {
            StackKey key = input.options().getFirst();
            String tag = tag(key);
            if (tag.isEmpty()) {
                ingredients.add(input);
                continue;
            }
            changed = true;
            var members = RecipePlatform.members(tag);
            // A missing tag remains an unavailable ingredient instead of making the slot free.
            ingredients.add(new SccRecipe.Input(members.isEmpty() ? input.options() : members,
                input.count(), input.consumed()));
        }
        return changed ? new SccRecipe(recipe.id(), recipe.typeId(), recipe.typeName(), recipe.output(),
            recipe.outputCount(), ingredients, recipe.fluids(), recipe.chance()) : recipe;
    }

    public static CustomRecipe bind(CustomRecipe recipe, CraftStep step) {
        if (!hasTags(recipe)) return recipe;
        var demands = new HashMap<StackKey, CraftStep.Ing>();
        for (CraftStep.Ing input : step.inputs()) {
            if (demands.put(input.item(), input) != null) return null;
        }
        var slots = new ArrayList<>(recipe.inputs());
        var choices = new ArrayList<Choice>();
        var used = new HashMap<StackKey, Amount>();
        for (int index = 0; index < slots.size(); index++) {
            CustomRecipe.In input = slots.get(index);
            String tag = tag(input.item());
            if (tag.isEmpty()) {
                if (!put(input, recipe.main().item(), demands, used)) return null;
                continue;
            }
            var options = demands.keySet().stream().filter(key -> RecipePlatform.inTag(key, tag))
                .sorted(Comparator.comparing(StackKey::encode)).toList();
            if (options.isEmpty()) return null;
            choices.add(new Choice(index, input, options));
        }
        choices.sort(Comparator.comparingInt(choice -> choice.keys().size()));
        if (!select(0, choices, slots, recipe.main().item(), demands, used, new int[]{100_000})) return null;
        return new CustomRecipe(recipe.outputs(), slots, recipe.fluids(), recipe.reversed(), recipe.options());
    }

    private static boolean select(int index, List<Choice> choices, List<CustomRecipe.In> slots,
                                  StackKey output, Map<StackKey, CraftStep.Ing> demands, Map<StackKey, Amount> used,
                                  int[] budget) {
        if (index == choices.size()) {
            return demands.entrySet().stream().allMatch(entry -> {
                var amount = used.get(entry.getKey());
                var demand = entry.getValue();
                return amount != null && Math.max(amount.consumed(), amount.kept()) == demand.count()
                    && (amount.consumed() > 0) == demand.consumed();
            });
        }
        Choice choice = choices.get(index);
        for (StackKey key : choice.keys()) {
            if (--budget[0] < 0) return false;
            var input = new CustomRecipe.In(key, choice.input().count(), choice.input().consumed());
            Amount previous = used.get(key);
            if (!put(input, output, demands, used)) continue;
            slots.set(choice.index(), input);
            if (select(index + 1, choices, slots, output, demands, used, budget)) return true;
            if (previous == null) used.remove(key);
            else used.put(key, previous);
        }
        return false;
    }

    private static boolean put(CustomRecipe.In input, StackKey output, Map<StackKey, CraftStep.Ing> demands,
                               Map<StackKey, Amount> used) {
        if (input.item().equals(output) || CustomRecipe.substanceInput(input)) return true;
        StackKey key = CustomRecipe.planKey(input.item());
        CraftStep.Ing demand = demands.get(key);
        if (demand == null || input.consumed() && !demand.consumed()) return false;
        Amount previous = used.getOrDefault(key, new Amount(0, 0));
        Amount next = input.consumed()
            ? new Amount(previous.consumed() + input.count(), previous.kept())
            : new Amount(previous.consumed(), Math.max(previous.kept(), input.count()));
        if (Math.max(next.consumed(), next.kept()) > demand.count()) return false;
        used.put(key, next);
        return true;
    }

    private record Amount(int consumed, int kept) {}
    private record Choice(int index, CustomRecipe.In input, List<StackKey> keys) {}
}
