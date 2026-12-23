package com.ikorex.avalancha;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class BolaNieve extends Entity {
    private Vec3 rumbo = Vec3.ZERO;   // dirección horizontal por tick
    private Vec3 meta = null;
    private int atascada;
    // interpolación en el cliente
    private int pasos;
    private double lx, ly, lz;

    public BolaNieve(EntityType<?> type, Level level) {
        super(type, level);
    }

    public void lanzar(Vec3 destino, double velocidad) {
        meta = destino;
        rumbo = new Vec3(destino.x - getX(), 0, destino.z - getZ()).normalize().scale(velocidad);
        setYRot((float) Math.toDegrees(Math.atan2(-rumbo.x, rumbo.z)));
    }

    @Override public float maxUpStep() { return 1.5f; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (pasos > 0) {
                setPos(getX() + (lx - getX()) / pasos, getY() + (ly - getY()) / pasos, getZ() + (lz - getZ()) / pasos);
                pasos--;
            }
            return;
        }
        if (meta == null || tickCount > 1200) { discard(); return; }
        double vy = onGround() ? -0.08 : Math.max(getDeltaMovement().y - 0.06, -1.2);
        setDeltaMovement(rumbo.x, vy, rumbo.z);
        move(MoverType.SELF, getDeltaMovement());
        atascada = horizontalCollision ? atascada + 1 : 0;
        double dx = meta.x - getX(), dz = meta.z - getZ();
        ServerLevel sl = (ServerLevel) level();
        if (atascada > 10 || dx * dx + dz * dz < 4) {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 30, 1, 1, 1, 0.05);
            sl.sendParticles(ParticleTypes.ITEM_SNOWBALL, getX(), getY() + 1, getZ(), 80, 1.2, 1, 1.2, 0.2);
            playSound(SoundEvents.SNOW_BREAK, 2f, 0.5f);
            discard();
            return;
        }
        sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.3, getZ(), 6, 0.9, 0.2, 0.9, 0.02);
        if (tickCount % 8 == 0) playSound(SoundEvents.POWDER_SNOW_STEP, 1.5f, 0.5f);
        for (ServerPlayer p : sl.players()) {
            if (!Juego.participa(p) || p.invulnerableTime > 0 || !p.getBoundingBox().intersects(getBoundingBox())) continue;
            p.invulnerableTime = 30; // para que no lo golpee varias veces seguidas
            Vec3 empuje = rumbo.normalize().scale(1.4);
            p.setDeltaMovement(empuje.x, 0.7, empuje.z);
            p.hurtMarked = true;
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
            p.playNotifySound(SoundEvents.SNOW_BREAK, SoundSource.PLAYERS, 1.5f, 0.6f);
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lx = x; ly = y; lz = z;
        pasos = Math.max(steps, 3);
        setRot(yRot, xRot);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
}
