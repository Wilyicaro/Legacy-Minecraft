package wily.legacy.client;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.MathHelper;
import wily.legacy.entity.PlayerIdentifiers;

public class LegacyNameTag {
    private static int color;

    public static void setEntity(Entity entity) {
        color = getColor(entity);
    }

    public static void clear() {
        color = 0;
    }

    private static int getColor(Entity entity) {
        if (!(entity instanceof EntityPlayer)) return 0;
        NetHandlerPlayClient connection = Minecraft.getMinecraft().getConnection();
        UUID id = entity.getUniqueID();
        if (connection == null || connection.getPlayerInfo(id) == null || PlayerIdentifiers.getIndex(id) == 0) return 0;
        return PlayerIdentifiers.getVisualColor(id);
    }

    public static float getThickness(float x, float y, float z) {
        return Math.max(0.1f, MathHelper.sqrt(x * x + y * y + z * z) / 16.0f);
    }

    public static BufferBuilder colorBackground(BufferBuilder buffer, float red, float green, float blue, float alpha, float x, float y, float z) {
        if (!LegacyOptions.displayNameTagBorder || getThickness(x, y, z) < 1.0f) return buffer.color(red, green, blue, alpha);
        return buffer.color(color >> 16 & 255, color >> 8 & 255, color & 255, 255);
    }

    public static void renderBorder(FontRenderer font, String text, float x, float y, float z, int verticalShift) {
        float thickness = getThickness(x, y, z);
        if (!LegacyOptions.displayNameTagBorder || thickness >= 1.0f) return;
        int halfWidth = font.getStringWidth(text) / 2;
        float left = -halfWidth - 1.1f;
        float right = halfWidth + 1.1f;
        float top = verticalShift - 1.1f;
        float bottom = verticalShift + 8.1f;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_COLOR);
        fill(buffer, left, top, right, top + thickness);
        fill(buffer, left, bottom - thickness, right, bottom);
        fill(buffer, left, top + thickness, left + thickness, bottom - thickness);
        fill(buffer, right - thickness, top + thickness, right, bottom - thickness);
        tessellator.draw();
    }

    private static void fill(BufferBuilder buffer, float x0, float y0, float x1, float y1) {
        int red = color >> 16 & 255;
        int green = color >> 8 & 255;
        int blue = color & 255;
        buffer.pos(x0, y0, 0.0).color(red, green, blue, 255).endVertex();
        buffer.pos(x0, y1, 0.0).color(red, green, blue, 255).endVertex();
        buffer.pos(x1, y1, 0.0).color(red, green, blue, 255).endVertex();
        buffer.pos(x1, y0, 0.0).color(red, green, blue, 255).endVertex();
    }
}
