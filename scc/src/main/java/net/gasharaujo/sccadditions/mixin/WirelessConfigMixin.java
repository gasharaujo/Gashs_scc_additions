package net.gasharaujo.sccadditions.mixin;

import com.google.gson.annotations.SerializedName;
import de.scc.calculator.SccConfig;
import net.gasharaujo.sccadditions.WirelessModifier;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(value = SccConfig.class, remap = false)
abstract class WirelessConfigMixin implements WirelessModifier.Config {
    @Unique @SerializedName("gashSccWithdrawalModifiers")
    private int sccAdditions$withdrawalModifiers = GLFW.GLFW_MOD_SHIFT;

    @Override
    public int sccAdditions$getModifiers() {
        return sccAdditions$withdrawalModifiers & (GLFW.GLFW_MOD_SHIFT | GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT);
    }

    @Override
    public void sccAdditions$setModifiers(int mask) {
        sccAdditions$withdrawalModifiers = mask;
    }
}
