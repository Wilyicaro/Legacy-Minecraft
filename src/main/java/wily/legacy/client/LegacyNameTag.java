package wily.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4fc;
import wily.factoryapi.base.client.FactoryRenderStateExtension;
import wily.factoryapi.util.ColorUtil;
import wily.legacy.Legacy4JClient;
import wily.legacy.entity.LegacyPlayerInfo;

import java.util.UUID;
import java.util.function.Consumer;

public record LegacyNameTag(int color, float thickness) {
    public static final ThreadLocal<LegacyNameTag> CURRENT = new ThreadLocal<>();

    public static LegacyNameTag forEntity(EntityRenderState state) {
        int color = 0xFF000000;
        if (state instanceof AvatarRenderState avatar) {
            Minecraft minecraft = Minecraft.getInstance();
            UUID uuid = FactoryRenderStateExtension.Accessor.of(avatar).getExtension(LegacyLivingEntityRenderState.class).uuid;
            if (uuid != null && minecraft.getConnection() != null
                    && minecraft.getConnection().getPlayerInfo(uuid) instanceof LegacyPlayerInfo info && info.getIdentifierIndex() != 0) {
                float[] playerColor = Legacy4JClient.getVisualPlayerColor(info);
                color = ColorUtil.colorFromFloat(playerColor[0], playerColor[1], playerColor[2], 1.0F);
            }
        }
        return new LegacyNameTag(color, Math.max(0.1F, (float) Math.sqrt(state.distanceToCameraSq) / 16.0F));
    }

    public void submitOutline(Consumer<TextFeatureRenderer.Submit> output, Matrix4fc pose, float x, float y, Font.DisplayMode displayMode) {
        float left = x - 1.1F;
        float top = y - 1.1F;
        float right = -x + 1.0F;
        float bottom = y + 9.0F;
        submitBackground(output, pose, left, top, right, top + thickness, displayMode);
        submitBackground(output, pose, left, bottom - thickness, right, bottom, displayMode);
        submitBackground(output, pose, left, top + thickness, left + thickness, bottom - thickness, displayMode);
        submitBackground(output, pose, right - thickness, top + thickness, right, bottom - thickness, displayMode);
    }

    private void submitBackground(Consumer<TextFeatureRenderer.Submit> output, Matrix4fc pose, float x0, float y0, float x1, float y1, Font.DisplayMode displayMode) {
        output.accept(new TextFeatureRenderer.Submit(pose, displayMode, LightCoordsUtil.FULL_BRIGHT,
                new TextFeatureRenderer.Content.StandaloneBackground(x0, y0, x1, y1, color)));
    }
}
