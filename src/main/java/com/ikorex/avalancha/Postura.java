package com.ikorex.avalancha;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Postura de esquiador: agachado, brazos con bastones e inclinacion en las curvas. */
public final class Postura {
    /** El juego no reinicia estos giros por si solo: sin esto quedarian torcidos. */
    public static void limpiar(PlayerModel<?> m) {
        m.body.zRot = 0F;
        m.head.zRot = 0F;
    }

    public static void aplicar(PlayerModel<?> m, LivingEntity j, float edad) {
        if (!Esqui.lleva(j)) return;
        float[] pose = Esqui.pose(j.getId());
        float rapido = Mth.clamp((pose[0] - 0.1F) / 0.35F, 0F, 1F), giro = pose[1];

        // rodillas flexionadas y torso hacia delante
        m.body.xRot = 0.45F + rapido * 0.15F;
        m.body.y = 3.2F;
        m.head.y = 4.2F;
        m.rightLeg.y = m.leftLeg.y = 12.2F;
        m.rightLeg.z = m.leftLeg.z = 3.6F;
        m.rightLeg.xRot = m.leftLeg.xRot = -0.08F;
        m.rightLeg.yRot = m.leftLeg.yRot = 0F;
        m.rightArm.y = m.leftArm.y = 5.2F;

        // despacio se impulsa con los bastones; rapido los recoge hacia atras
        float impulso = (1F - rapido) * Mth.sin(edad * 0.45F) * 0.45F;
        float brazo = Mth.lerp(rapido, -0.75F + impulso, 0.35F);
        m.rightArm.xRot = m.leftArm.xRot = brazo;
        m.rightArm.yRot = m.leftArm.yRot = 0F;
        m.rightArm.zRot = 0.28F;
        m.leftArm.zRot = -0.28F;

        // en el aire: recoge las piernas y abre los brazos para equilibrarse
        float aire = pose[2];
        m.rightLeg.y = m.leftLeg.y = Mth.lerp(aire, 12.2F, 10.8F);
        m.rightArm.xRot = m.leftArm.xRot = Mth.lerp(aire, brazo, -0.35F);
        m.rightArm.zRot = Mth.lerp(aire, 0.28F, 1.0F);
        m.leftArm.zRot = -m.rightArm.zRot;

        // se inclina hacia el lado de la curva
        m.body.zRot = giro * 0.18F;
        m.head.zRot = giro * 0.10F;
        m.rightLeg.zRot = m.leftLeg.zRot = giro * 0.14F;
        m.rightArm.zRot += giro * 0.30F;
        m.leftArm.zRot += giro * 0.30F;

        // la ropa (segunda capa) sigue al cuerpo
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
    }
}
