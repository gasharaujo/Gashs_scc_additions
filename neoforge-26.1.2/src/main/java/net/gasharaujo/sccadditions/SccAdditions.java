package net.gasharaujo.sccadditions;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

@Mod("gash_scc_additions")
public final class SccAdditions {
    public SccAdditions(IEventBus modBus) {
        if (ModList.get().isLoaded("scc")) modBus.addListener(WirelessPackets::register);
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("gash_scc_additions", path);
    }
}
