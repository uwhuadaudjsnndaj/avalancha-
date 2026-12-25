package com.ikorex.avalancha.mixin;

import com.ikorex.avalancha.Postura;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void avalancha$limpiar(LivingEntity j, float paso, float fuerza, float edad, float yaw, float pitch,
                                   CallbackInfo info) {
        Postura.limpiar((PlayerModel<?>) (Object) this);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void avalancha$esquiar(LivingEntity j, float paso, float fuerza, float edad, float yaw, float pitch,
                                   CallbackInfo info) {
        Postura.aplicar((PlayerModel<?>) (Object) this, j, edad);
    }
}
