package net.gasharaujo.sccadditions.mixin;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

public final class OptionalMixins implements IMixinConfigPlugin {
    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        if (!present(target)) return false;
        if (mixin.endsWith("WirelessStockMixin")) return present("de.scc.calculator.network.WirelessAccess");
        return !(mixin.endsWith("JeiRuntimeMixin") || mixin.endsWith("JeiTransferMixin")
                || mixin.endsWith("SccClientEventsMixin"))
            || present("mezz.jei.api.runtime.IJeiRuntime");
    }

    private static boolean present(String name) {
        try {
            MixinService.getService().getBytecodeProvider().getClassNode(name, true);
            return true;
        } catch (ClassNotFoundException | IOException missing) {
            return false;
        }
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> own, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String name, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String name, ClassNode node, String mixin, IMixinInfo info) {}
}
