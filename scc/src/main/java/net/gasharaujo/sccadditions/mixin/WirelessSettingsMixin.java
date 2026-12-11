package net.gasharaujo.sccadditions.mixin;

import de.scc.calculator.client.SccSettingsScreen;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.gasharaujo.sccadditions.RecipeGraphics;
import net.gasharaujo.sccadditions.WirelessModifier;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = SccSettingsScreen.class, remap = false)
abstract class WirelessSettingsMixin {
    @Shadow @Final private List<Object> rows;
    @Unique private final Map<Object, WirelessModifier> sccAdditions$modifierRows = new IdentityHashMap<>();

    @Inject(method = "build", at = @At("TAIL"))
    private void sccAdditions$addModifiers(CallbackInfo info) {
        // The F7 screen owns layout, scrolling, tooltips and clicks for its private row type.
        var added = new ArrayList<>();
        var modifiers = new IdentityHashMap<Object, WirelessModifier>();
        try {
            Class<?> rowType = rows.getFirst().getClass();
            var row = rowType.getDeclaredConstructor(int.class, Component.class, Supplier.class, Consumer.class,
                String.class, Supplier.class);
            row.setAccessible(true);
            Supplier<Boolean> active = () -> true;
            added.add(row.newInstance(0, Component.translatable("gash_scc_additions.wireless.modifiers"), null, null, null, active));
            for (WirelessModifier modifier : WirelessModifier.values()) {
                Supplier<Boolean> get = modifier::selected;
                Consumer<Boolean> set = modifier::setSelected;
                var checkbox = row.newInstance(2, modifier.label(), get, set, null, active);
                added.add(checkbox);
                modifiers.put(checkbox, modifier);
            }
        } catch (ReflectiveOperationException exception) {
            org.slf4j.LoggerFactory.getLogger("gash_scc_additions").warn("Could not add wireless controls to SCC settings", exception);
            return;
        }
        sccAdditions$modifierRows.clear();
        sccAdditions$modifierRows.putAll(modifiers);
        rows.addAll(0, added);
    }

    @Inject(method = "drawSwitch", at = @At("HEAD"), cancellable = true)
    private void sccAdditions$drawCheckbox(@Coerce Object graphics, @Coerce Object row, int x, int y, boolean active,
            float delta, CallbackInfo info) {
        WirelessModifier modifier = sccAdditions$modifierRows.get(row);
        if (modifier == null) return;
        RecipeGraphics.checkbox(graphics, x + 12, y, modifier.selected());
        info.cancel();
    }
}
