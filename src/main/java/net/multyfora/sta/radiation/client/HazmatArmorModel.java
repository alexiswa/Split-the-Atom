package net.multyfora.sta.radiation.client;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import net.multyfora.sta.SplittheAtom;
import net.multyfora.sta.StaClientConfig;
import net.multyfora.sta.radiation.NetheriteHazmat;
import net.multyfora.sta.radiation.RadiationRegistry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;

import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public final class HazmatArmorModel {

    public static final ModelLayerLocation OUTER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, "hazmat"), "outer");
    public static final ModelLayerLocation INNER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, "hazmat"), "inner");

    private static final ModelLayerLocation NETHERITE_OUTER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, NetheriteHazmat.MATERIAL), "outer");
    private static final ResourceLocation NETHERITE_TEXTURE =
            NETHERITE_OUTER.getModel().withPath(path -> "textures/models/armor/" + path + "_layer_1.png");

    @Nullable
    private static SuitModel outer;
    @Nullable
    private static SuitModel netheriteOuter;
    @Nullable
    private static SuitModel inner;
    @Nullable
    private static SuitModel firstPerson;
    @Nullable
    private static SuitModel netheriteFirstPerson;

    public static final IClientItemExtensions EXTENSIONS = extensions(false);
    public static final IClientItemExtensions NETHERITE_EXTENSIONS = extensions(true);

    private static IClientItemExtensions extensions(boolean netherite) {
        return new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                    HumanoidModel<?> original) {
                HumanoidModel<?> model = slot == EquipmentSlot.LEGS ? inner : netherite ? netheriteOuter : outer;
                return model == null ? original : model;
            }
        };
    }

    private static final class SuitModel extends HumanoidModel<LivingEntity> {
        final HumanoidModel<LivingEntity> trim;

        SuitModel(ModelPart root, ModelPart trimRoot) {
            super(root);
            trim = new HumanoidModel<>(trimRoot);
        }
    }

    public static Model trimModel(Model model) {
        if (model instanceof SuitModel suit) {
            ClientHooks.copyModelProperties(suit, suit.trim);
            return suit.trim;
        }
        return model;
    }

    private HazmatArmorModel() {
    }

    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(OUTER, () -> outerLayer(false));
        event.registerLayerDefinition(NETHERITE_OUTER, () -> outerLayer(true));
        event.registerLayerDefinition(INNER, HazmatArmorModel::innerLayer);
    }

    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        outer = outerModel(event, false);
        inner = new SuitModel(event.getEntityModels().bakeLayer(INNER), HazmatTrim.inner());
        firstPerson = outerModel(event, false);
        netheriteOuter = outerModel(event, true);
        netheriteFirstPerson = outerModel(event, true);
    }

    private static SuitModel outerModel(EntityRenderersEvent.AddLayers event, boolean netherite) {
        ModelPart root = event.getEntityModels().bakeLayer(netherite ? NETHERITE_OUTER : OUTER);
        return new SuitModel(root, HazmatTrim.outer(netherite));
    }

    public static void onRenderArm(RenderArmEvent event) {
        if (renderSleeve(event.getPlayer(), event.getArm(), event.getPoseStack(), event.getMultiBufferSource(),
                event.getPackedLight())) {
            event.setCanceled(true);
        }
    }

    static boolean renderSleeve(AbstractClientPlayer player, HumanoidArm arm, PoseStack pose,
            MultiBufferSource buffer, int light) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean netherite = chest.is(NetheriteHazmat.SUIT.get());
        SuitModel model = netherite ? netheriteFirstPerson : firstPerson;
        if (model == null || !StaClientConfig.HAZMAT_FIRST_PERSON.get()
                || (!netherite && !chest.is(RadiationRegistry.HAZMAT_SUIT.get()))) {
            return false;
        }
        ModelPart sleeve = arm == HumanoidArm.LEFT ? model.leftArm : model.rightArm;
        ResourceLocation texture = netherite ? NETHERITE_TEXTURE : RadiationRegistry.HAZMAT.value().layers().getFirst().texture(false);
        ArmorTrim trim = chest.get(DataComponents.TRIM);
        RenderType type = trim == null ? RenderType.entityCutoutNoCull(texture) : RenderType.armorCutoutNoCull(texture);
        sleeve.render(pose, buffer.getBuffer(type), light, OverlayTexture.NO_OVERLAY);
        if (trim != null && chest.getItem() instanceof ArmorItem armor) {
            var atlas = Minecraft.getInstance().getModelManager().getAtlas(Sheets.ARMOR_TRIMS_SHEET);
            var sprite = atlas.getSprite(trim.outerTexture(armor.getMaterial()));
            var consumer = buffer.getBuffer(Sheets.armorTrimsSheet(trim.pattern().value().decal()));
            ModelPart overlay = arm == HumanoidArm.LEFT ? model.trim.leftArm : model.trim.rightArm;
            overlay.copyFrom(sleeve);
            overlay.render(pose, sprite.wrap(consumer), light, OverlayTexture.NO_OVERLAY);
        }
        return true;
    }

    private static LayerDefinition outerLayer(boolean netherite) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeListBuilder hood = CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -9, -5, 10, 10, 10)
                .texOffs(0, 39).addBox(-4, -7, -6, 8, 5, 1)
                .texOffs(18, 39).addBox(-4, -2, -7, 3, 3, 2)
                .texOffs(18, 39).mirror().addBox(1, -2, -7, 3, 3, 2);
        if (netherite) {
            hood.mirror(false).texOffs(20, 46).addBox(-5, -8, -6, 10, 1, 1);
        }
        root.addOrReplaceChild("head", hood, PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        CubeListBuilder body = CubeListBuilder.create().texOffs(0, 20).addBox(-4.5F, -0.5F, -3, 9, 13, 6);
        if (netherite) {
            body.texOffs(32, 34).addBox(-1.5F, 3.5F, -4, 3, 3, 1);
        } else {
            body.texOffs(32, 34).addBox(-3, 2, 3, 6, 8, 3)
                    .texOffs(50, 34).addBox(-1, 1, 3, 2, 1, 2);
        }
        root.addOrReplaceChild("body", body, PartPose.ZERO);
        for (boolean left : new boolean[] {false, true}) {
            int side = left ? 1 : -1;
            root.addOrReplaceChild(left ? "left_arm" : "right_arm", sleeve(left, netherite), PartPose.offset(side * 5, 2, 0));
            root.addOrReplaceChild(left ? "left_leg" : "right_leg", CubeListBuilder.create().mirror(left)
                    .texOffs(32, 20).addBox(-2.5F + side * 0.25F, 6.5F, -2.5F, 5, 6, 5, new CubeDeformation(0.15F)),
                    PartPose.offset(side * 1.9F, 12, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static CubeListBuilder sleeve(boolean left, boolean netherite) {
        float x = left ? -1.375F : -3.625F;
        CubeListBuilder arm = CubeListBuilder.create().mirror(left)
                .texOffs(40, 0).addBox(x, -2.5F, -2.5F, 5, 13, 5)
                .texOffs(0, 46).addBox(x, 5.5F, -2.5F, 5, 2, 5, new CubeDeformation(0.15F, 0, 0.15F));
        if (netherite) {
            arm.texOffs(0, 54).addBox(x - 0.5F, -2.75F, -3, 6, 3, 6, new CubeDeformation(0.04F));
        }
        return arm;
    }

    private static LayerDefinition innerLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(20, 0)
                .addBox(-4.5F, 8.5F, -2.5F, 9, 4, 5, new CubeDeformation(-0.1F)), PartPose.ZERO);
        for (boolean left : new boolean[] {false, true}) {
            int side = left ? 1 : -1;
            root.addOrReplaceChild(left ? "left_arm" : "right_arm", CubeListBuilder.create(), PartPose.offset(side * 5, 2, 0));
            root.addOrReplaceChild(left ? "left_leg" : "right_leg", CubeListBuilder.create().mirror(left)
                    .texOffs(0, 0).addBox(-2.5F + side * 0.125F, -0.5F, -2.5F, 5, 13, 5),
                    PartPose.offset(side * 1.9F, 12, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }
}
