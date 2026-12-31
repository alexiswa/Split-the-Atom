package net.multyfora.sta.piston;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;

import net.multyfora.sta.SplittheAtom;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

public class SmartPistonRenderer extends ShaftRenderer<SmartPistonBlockEntity> {

    public static final PartialModel HEAD = PartialModel.of(ResourceLocation.fromNamespaceAndPath("sta", "block/smart_piston_head"));
    public static final PartialModel ROD = PartialModel.of(ResourceLocation.fromNamespaceAndPath("sta", "block/smart_piston_extension"));

    private static final float SLEEVE_LENGTH = 12f / 16;
    private static final float HEAD_HEIGHT = 4f / 16;
    private static final float WIDTH_STEP = (1f / 16) / 8;

    private static final class SleeveUV extends SpriteShiftEntry {
        private final float sideU;
        private final float endU;
        private final float endV;
        private final float endThresholdV;
        private float scale;

        SleeveUV(TextureAtlasSprite sprite) {
            sideU = sprite.getU(34f / 64);
            endU = sprite.getU(16f / 64);
            endV = sprite.getV(50f / 64);
            endThresholdV = sprite.getV(32f / 64);
        }

        @Override
        public float getTargetU(float u) {
            float center = u < (sideU + endU) / 2 ? endU : sideU;
            return center + (u - center) * scale;
        }

        @Override
        public float getTargetV(float v) {
            return v > endThresholdV ? endV + (v - endV) * scale : v;
        }
    }

    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(SplittheAtom.SMART_PISTON_ENTITY.get())
                .factory(SingleAxisRotatingVisual::shaft)
                .skipVanillaRender(be -> false)
                .apply());
    }

    public SmartPistonRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(SmartPistonBlockEntity be, float partialTicks, PoseStack poses, MultiBufferSource buffer,
            int light, int overlay) {
        super.renderSafe(be, partialTicks, poses, buffer, light, overlay);
        poses.pushPose();
        poses.translate(.5, .5, .5);
        poses.mulPose(be.facing().getOpposite().getRotation());
        poses.translate(-.5, -.5, -.5);
        var vertices = buffer.getBuffer(RenderType.cutout());
        if (!be.extended()) {
            CachedBuffers.partial(HEAD, be.getBlockState()).light(light).renderInto(poses, vertices);
        } else {
            float length = be.extension(partialTicks);
            var uv = new SleeveUV(ROD.get().getParticleIcon(ModelData.EMPTY));
            var sleeve = CachedBuffers.partial(ROD, be.getBlockState());
            for (int i = 0; i * SLEEVE_LENGTH < length; i++) {
                float tip = Math.min(length, (i + 1) * SLEEVE_LENGTH);
                uv.scale = 1 - (i + 1) * WIDTH_STEP;
                poses.pushPose();
                poses.translate(.5, HEAD_HEIGHT - tip, .5);
                poses.scale(uv.scale, 1, uv.scale);
                poses.translate(-.5, 0, -.5);
                sleeve.shiftUV(uv).light(light).renderInto(poses, vertices);
                poses.popPose();
            }
        }
        poses.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(SmartPistonBlockEntity be) {
        return new AABB(be.getBlockPos()).expandTowards(Vec3.atLowerCornerOf(be.facing().getNormal())
                .scale(be.extension(1)));
    }
}
