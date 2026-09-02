/*
package wily.legacy.mixin.base.client;

import net.minecraft.client.renderer.SubmitNodeStorage;
//? if >=26.2 {
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
//?}
import org.spongepowered.asm.mixin.Mixin;
import wily.legacy.client.LegacyNameTag;

// TODO 26.3, broken since 26.2, 26.3 snapshot 8 broke it even more
//@Mixin(NameTagFeatureRenderer.Submit.class)
public class NameTagSubmitMixin implements LegacyNameTag {
    float[] nameTagColor = null;

    @Override
    public float[] getNameTagColor() {
        return nameTagColor;
    }

    @Override
    public void setNameTagColor(float[] color) {
        nameTagColor = color;
    }
}
*/