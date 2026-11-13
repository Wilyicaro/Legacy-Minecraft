package wily.legacy.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;

public final class LegacyTorchModel implements IBakedModel {
    private static final Map<TextureAtlasSprite, Map<EnumFacing, IBakedModel>> CACHE = new HashMap<>();
    public static final IResourceManagerReloadListener RELOAD_LISTENER = LegacyTorchModel::clear;

    private final TextureAtlasSprite sprite;
    private final List<BakedQuad> quads;

    private LegacyTorchModel(TextureAtlasSprite sprite, EnumFacing facing) {
        this.sprite = sprite;
        this.quads = bake(sprite, facing);
    }

    public static IBakedModel get(IBlockState state, IBakedModel model) {
        if (!LegacyOptions.legacyTorchModel || model == null || !(state.getBlock() instanceof BlockTorch) || !state.getPropertyKeys().contains(BlockTorch.FACING)) return model;
        EnumFacing facing = state.getValue(BlockTorch.FACING);
        if (facing.getAxis() == EnumFacing.Axis.Y) return model;
        TextureAtlasSprite sprite = model.getParticleTexture();
        synchronized (CACHE) {
            return CACHE.computeIfAbsent(sprite, s -> new EnumMap<>(EnumFacing.class)).computeIfAbsent(facing, f -> new LegacyTorchModel(sprite, f));
        }
    }

    private static void clear(IResourceManager resourceManager) {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
        return side == null ? quads : Collections.emptyList();
    }

    @Override
    public boolean isAmbientOcclusion() {
        return false;
    }

    @Override
    public boolean isGui3d() {
        return false;
    }

    @Override
    public boolean isBuiltInRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleTexture() {
        return sprite;
    }

    @Override
    public ItemCameraTransforms getItemCameraTransforms() {
        return ItemCameraTransforms.DEFAULT;
    }

    @Override
    public ItemOverrideList getOverrides() {
        return ItemOverrideList.NONE;
    }

    private static List<BakedQuad> bake(TextureAtlasSprite sprite, EnumFacing facing) {
        double x = 0.5;
        double z = 0.5;
        double xo = 0.0;
        double zo = 0.0;
        switch (facing) {
            case EAST:
                x = 0.4;
                xo = -0.4;
                break;
            case WEST:
                x = 0.6;
                xo = 0.4;
                break;
            case SOUTH:
                z = 0.4;
                zo = -0.4;
                break;
            case NORTH:
                z = 0.6;
                zo = 0.4;
                break;
            default:
                break;
        }
        double y = 0.2;
        double s = 0.0625;
        double top = 0.625;
        double minX = x - 0.5;
        double maxX = x + 0.5;
        double minZ = z - 0.5;
        double maxZ = z + 0.5;
        double topX = x + xo * (1.0 - top);
        double topZ = z + zo * (1.0 - top);
        List<BakedQuad> result = new ArrayList<>(6);
        add(result, sprite, new double[][]{
                {topX - s, y + top, topZ - s, 7, 6},
                {topX - s, y + top, topZ + s, 7, 8},
                {topX + s, y + top, topZ + s, 9, 8},
                {topX + s, y + top, topZ - s, 9, 6}});
        add(result, sprite, new double[][]{
                {x + s + xo, y, z - s + zo, 9, 13},
                {x + s + xo, y, z + s + zo, 9, 15},
                {x - s + xo, y, z + s + zo, 7, 15},
                {x - s + xo, y, z - s + zo, 7, 13}});
        add(result, sprite, new double[][]{
                {x - s, y + 1.0, minZ, 0, 0},
                {x - s + xo, y, minZ + zo, 0, 16},
                {x - s + xo, y, maxZ + zo, 16, 16},
                {x - s, y + 1.0, maxZ, 16, 0}});
        add(result, sprite, new double[][]{
                {x + s, y + 1.0, maxZ, 0, 0},
                {x + s + xo, y, maxZ + zo, 0, 16},
                {x + s + xo, y, minZ + zo, 16, 16},
                {x + s, y + 1.0, minZ, 16, 0}});
        add(result, sprite, new double[][]{
                {minX, y + 1.0, z + s, 0, 0},
                {minX + xo, y, z + s + zo, 0, 16},
                {maxX + xo, y, z + s + zo, 16, 16},
                {maxX, y + 1.0, z + s, 16, 0}});
        add(result, sprite, new double[][]{
                {maxX, y + 1.0, z - s, 0, 0},
                {maxX + xo, y, z - s + zo, 0, 16},
                {minX + xo, y, z - s + zo, 16, 16},
                {minX, y + 1.0, z - s, 16, 0}});
        return Collections.unmodifiableList(result);
    }

    private static void add(List<BakedQuad> quads, TextureAtlasSprite sprite, double[][] vertices) {
        Vec3d p0 = new Vec3d(vertices[0][0], vertices[0][1], vertices[0][2]);
        Vec3d normal = new Vec3d(vertices[1][0], vertices[1][1], vertices[1][2]).subtract(p0).crossProduct(new Vec3d(vertices[2][0], vertices[2][1], vertices[2][2]).subtract(p0)).normalize();
        EnumFacing face = normal.lengthSquared() <= 1.0E-7 ? EnumFacing.UP : EnumFacing.getFacingFromVector((float) normal.x, (float) normal.y, (float) normal.z);
        int packedNormal = ((byte) Math.round(normal.x * 127) & 0xFF) | (((byte) Math.round(normal.y * 127) & 0xFF) << 8) | (((byte) Math.round(normal.z * 127) & 0xFF) << 16);
        int[] data = new int[28];
        for (int i = 0; i < 4; i++) {
            double[] vertex = vertices[i];
            int offset = i * 7;
            data[offset] = Float.floatToRawIntBits((float) vertex[0]);
            data[offset + 1] = Float.floatToRawIntBits((float) vertex[1]);
            data[offset + 2] = Float.floatToRawIntBits((float) vertex[2]);
            data[offset + 3] = -1;
            data[offset + 4] = Float.floatToRawIntBits(sprite.getInterpolatedU(vertex[3]));
            data[offset + 5] = Float.floatToRawIntBits(sprite.getInterpolatedV(vertex[4]));
            data[offset + 6] = packedNormal;
        }
        quads.add(new BakedQuad(data, -1, face, sprite, false, DefaultVertexFormats.ITEM));
    }
}
