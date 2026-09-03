package wily.legacy.skins.client.render.boxloader;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import wily.legacy.compat.cpm.CpmRenderCompat;
import wily.legacy.skins.client.render.RenderStateSkinIdAccess;
import wily.legacy.skins.skin.ClientSkinAssets;
import wily.legacy.skins.skin.SkinIdUtil;
import wily.legacy.util.LegacyItemUtil;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BoxAddonLayer extends RenderLayer {
    public BoxAddonLayer(RenderLayerParent parent) {
        super(parent);
    }

    private static boolean consoleskins$isInvisible(AvatarRenderState ars, RenderStateSkinIdAccess a) {
        if (ars.isInvisible) return true;
        UUID u = a.consoleskins$getEntityUuid();
        if (u == null) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return false;
        if (mc.level == null) return false;
        Player p = mc.level.getPlayerByUUID(u);
        return p != null && p.isInvisible();
    }

    private static void submitSlot(ModelPart limb, List<ModelPart> parts, PoseStack ps, SubmitNodeCollector collector, RenderType renderType, int light, int overlay, float partScale, int outlineColor) {
        if (parts == null || parts.isEmpty()) return;
        ps.pushPose();
        limb.translateAndRotate(ps);
        if (partScale != 1.0F) ps.scale(partScale, partScale, partScale);
        for (ModelPart p : parts) collector.submitModelPart(p, ps, renderType, light, overlay, null, /*? if <26.2 {*//*false, false,*//*?}*/ -1, /*? if <26.3 {*//*null,*//*?}*/ outlineColor);
        ps.popPose();
    }

    private static void submitChildSlot(ModelPart parent, ModelPart child, boolean childLike, List<ModelPart> parts, PoseStack ps, SubmitNodeCollector collector, RenderType renderType, int light, int overlay, float partScale, int outlineColor) {
        if (parts == null || parts.isEmpty()) return;
        ps.pushPose();
        if (childLike) parent.translateAndRotate(ps);
        child.translateAndRotate(ps);
        if (partScale != 1.0F) ps.scale(partScale, partScale, partScale);
        for (ModelPart p : parts) collector.submitModelPart(p, ps, renderType, light, overlay, null, /*? if <26.2 {*//*false, false,*//*?}*/ -1, /*? if <26.3 {*//*null,*//*?}*/ outlineColor);
        ps.popPose();
    }

    private static boolean isChildLike(ModelPart parent, ModelPart child) {
        float e = 1.0E-4F;
        if (Math.abs(child.x - parent.x) > e) return true;
        if (Math.abs(child.y - parent.y) > e) return true;
        if (Math.abs(child.z - parent.z) > e) return true;
        if (Math.abs(child.xRot - parent.xRot) > e) return true;
        if (Math.abs(child.yRot - parent.yRot) > e) return true;
        return Math.abs(child.zRot - parent.zRot) > e;
    }

    private static ModelPart snapshotPart(ModelPart part) {
        ModelPart snapshot = new ModelPart(List.of(), Map.of());
        if (part == null) return snapshot;
        snapshot.visible = part.visible;
        snapshot.x = part.x;
        snapshot.y = part.y;
        snapshot.z = part.z;
        snapshot.xRot = part.xRot;
        snapshot.yRot = part.yRot;
        snapshot.zRot = part.zRot;
        snapshot.xScale = part.xScale;
        snapshot.yScale = part.yScale;
        snapshot.zScale = part.zScale;
        return snapshot;
    }

    private static boolean hasItem(ItemStack item) {
        return item != null && !item.isEmpty();
    }

    private static int getArmorMask(AvatarRenderState state) {
        int mask = 0;
        if (hasItem(state.headEquipment)) mask |= ArmorSlot.HELMET.mask();
        if (hasItem(state.chestEquipment)) mask |= ArmorSlot.CHESTPLATE.mask();
        if (hasItem(state.legsEquipment)) mask |= ArmorSlot.LEGGINGS.mask();
        if (hasItem(state.feetEquipment)) mask |= ArmorSlot.BOOTS.mask();
        return mask;
    }

    private static boolean hasHeadItem(AvatarRenderState state) {
        return state.wornHeadType != null || !state.headItem.isEmpty() || LegacyItemUtil.isSkullItem(state.headEquipment);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight, EntityRenderState state, float partialTick, float ageInTicks) {
        if (!(state instanceof AvatarRenderState ars)) return;
        if (!(ars instanceof RenderStateSkinIdAccess a)) return;
        if (CpmRenderCompat.isCpmModelActive(ars)) return;
        if (consoleskins$isInvisible(ars, a)) return;
        String skinId = a.consoleskins$getSkinId();
        if (skinId == null || skinId.isBlank() || SkinIdUtil.AUTO_SELECT.equals(skinId)) return;
        ClientSkinAssets.ResolvedSkin resolved = ClientSkinAssets.resolveSkin(a);
        Identifier texture = resolved == null ? null : resolved.texture();
        if (texture == null) return;
        BuiltBoxModel built = resolved == null ? null : resolved.boxModel();
        if (built == null) return;
        Identifier boxTexture = resolved == null || resolved.boxTexture() == null ? texture : resolved.boxTexture();
        var parentModel = this.getParentModel();
        if (!(parentModel instanceof PlayerModel pm)) return;

        final BuiltBoxModel baked = built;
        final Identifier texFinal = boxTexture;
        final ModelPart head = snapshotPart(pm.head);
        final ModelPart hat = snapshotPart(pm.hat);
        final ModelPart body = snapshotPart(pm.body);
        final ModelPart jacket = snapshotPart(pm.jacket);
        final ModelPart rightArm = snapshotPart(pm.rightArm);
        final ModelPart leftArm = snapshotPart(pm.leftArm);
        final ModelPart rightSleeve = snapshotPart(pm.rightSleeve);
        final ModelPart leftSleeve = snapshotPart(pm.leftSleeve);
        final ModelPart rightLeg = snapshotPart(pm.rightLeg);
        final ModelPart leftLeg = snapshotPart(pm.leftLeg);
        final ModelPart rightPants = snapshotPart(pm.rightPants);
        final ModelPart leftPants = snapshotPart(pm.leftPants);
        final boolean hatChildLike = isChildLike(head, hat);
        final boolean jacketChildLike = isChildLike(body, jacket);
        final boolean rightSleeveChildLike = isChildLike(rightArm, rightSleeve);
        final boolean leftSleeveChildLike = isChildLike(leftArm, leftSleeve);
        final boolean rightPantsChildLike = isChildLike(rightLeg, rightPants);
        final boolean leftPantsChildLike = isChildLike(leftLeg, leftPants);
        final int armorMask = getArmorMask(ars);
        final boolean hideHead = hasHeadItem(ars);
        RenderType renderType = pm.renderType(texFinal);
        float partScale = baked.partScale();
        int overlay = LivingEntityRenderer.getOverlayCoords(ars, 0.0F);
        int outlineColor = ars.outlineColor;
        if (!hideHead) {
            submitSlot(head, baked.get(AttachSlot.HEAD, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
            submitChildSlot(head, hat, hatChildLike, baked.get(AttachSlot.HAT, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
        }
        submitSlot(body, baked.get(AttachSlot.BODY, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
        submitChildSlot(body, jacket, jacketChildLike, baked.get(AttachSlot.JACKET, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
        submitSlot(rightArm, baked.get(AttachSlot.RIGHT_ARM, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
        submitSlot(leftArm, baked.get(AttachSlot.LEFT_ARM, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
        submitChildSlot(rightArm, rightSleeve, rightSleeveChildLike, baked.get(AttachSlot.RIGHT_SLEEVE, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
        submitChildSlot(leftArm, leftSleeve, leftSleeveChildLike, baked.get(AttachSlot.LEFT_SLEEVE, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
        submitSlot(rightLeg, baked.get(AttachSlot.RIGHT_LEG, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
        submitSlot(leftLeg, baked.get(AttachSlot.LEFT_LEG, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
        submitChildSlot(rightLeg, rightPants, rightPantsChildLike, baked.get(AttachSlot.RIGHT_PANTS, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
        submitChildSlot(leftLeg, leftPants, leftPantsChildLike, baked.get(AttachSlot.LEFT_PANTS, armorMask), poseStack, collector, renderType, packedLight, overlay, partScale, outlineColor);
    }
}
