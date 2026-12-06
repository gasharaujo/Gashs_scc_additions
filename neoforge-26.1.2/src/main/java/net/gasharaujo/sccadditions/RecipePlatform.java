package net.gasharaujo.sccadditions;

import de.scc.calculator.calc.StackKey;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;

public final class RecipePlatform {
    private RecipePlatform() {}

    static String tagValue(CompoundTag data) {
        return data.getStringOr(RecipeTags.TAG_FIELD, "");
    }

    static List<StackKey> members(String name) {
        var id = Identifier.tryParse(name);
        return id == null ? List.of() : java.util.stream.StreamSupport.stream(
            BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, id)).spliterator(), false).map(holder -> StackKey.of(holder.value())).toList();
    }

    static boolean inTag(StackKey key, String name) {
        var id = Identifier.tryParse(name);
        return id != null && key.item().builtInRegistryHolder().is(TagKey.create(Registries.ITEM, id));
    }
}
