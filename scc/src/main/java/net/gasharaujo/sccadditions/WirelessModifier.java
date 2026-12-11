package net.gasharaujo.sccadditions;

import de.scc.calculator.SccConfig;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public enum WirelessModifier {
    SHIFT(GLFW.GLFW_MOD_SHIFT),
    CTRL(GLFW.GLFW_MOD_CONTROL),
    ALT(GLFW.GLFW_MOD_ALT);

    private final int bit;

    WirelessModifier(int bit) {
        this.bit = bit;
    }

    public Component label() {
        return Component.translatable("gash_scc_additions.wireless.modifier." + name().toLowerCase(Locale.ROOT));
    }

    public boolean selected() {
        return (config().sccAdditions$getModifiers() & bit) != 0;
    }

    public void setSelected(boolean selected) {
        var config = config();
        int mask = config.sccAdditions$getModifiers();
        config.sccAdditions$setModifiers(selected ? mask | bit : mask & ~bit);
    }

    static boolean matches(int pressed) {
        return config().sccAdditions$getModifiers() == pressed;
    }

    private static Config config() {
        return (Config) (Object) SccConfig.get();
    }

    public interface Config {
        int sccAdditions$getModifiers();
        void sccAdditions$setModifiers(int mask);
    }
}
