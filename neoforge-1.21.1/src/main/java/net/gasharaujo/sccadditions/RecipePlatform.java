package net.gasharaujo.sccadditions;

import de.scc.calculator.calc.StackKey;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

public final class RecipePlatform {
    private RecipePlatform() {}

    static String tagValue(CompoundTag data) {
        return data.getString(RecipeTags.TAG_FIELD);
    }

    static List<StackKey> members(String name) {
        var id = ResourceLocation.tryParse(name);
        return id == null ? List.of() : BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, id))
            .stream().flatMap(tag -> tag.stream()).map(holder -> StackKey.of(holder.value())).toList();
    }

    static boolean inTag(StackKey key, String name) {
        var id = ResourceLocation.tryParse(name);
        return id != null && key.item().builtInRegistryHolder().is(TagKey.create(Registries.ITEM, id));
    }
}
