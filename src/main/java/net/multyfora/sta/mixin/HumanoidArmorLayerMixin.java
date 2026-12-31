package net.multyfora.sta.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.multyfora.sta.radiation.client.HazmatArmorModel;

import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;

@Mixin(HumanoidArmorLayer.class)
public class HumanoidArmorLayerMixin {

    @ModifyVariable(method = "renderTrim(Lnet/minecraft/core/Holder;Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/item/armortrim/ArmorTrim;"
            + "Lnet/minecraft/client/model/Model;Z)V", at = @At("HEAD"), argsOnly = true, remap = false)
    private Model sta$hazmatTrim(Model model) {
        return HazmatArmorModel.trimModel(model);
    }
}
