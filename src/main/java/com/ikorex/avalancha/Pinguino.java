package com.ikorex.avalancha;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class Pinguino extends Entity {
    private static final EntityDataAccessor<Boolean> DESPIERTO =
            SynchedEntityData.defineId(Pinguino.class, EntityDataSerializers.BOOLEAN);
    private int despiertoTicks;
    public int cambio = -1000; // solo cliente: tick del último cambio de pose

    public Pinguino(EntityType<?> type, Level level) {
        super(type, level);
    }

    public boolean despierto() {
        return entityData.get(DESPIERTO);
    }

    public void despertar() {
        entityData.set(DESPIERTO, true);
        despiertoTicks = 140;
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 2.4, getZ(), 75, 1.2, 1.5, 1.2, 0.05);
            sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 6, getZ(), 10, 1.2, 0.4, 1.2, 0);
            playSound(SoundEvents.PARROT_AMBIENT, 1.5f, 0.7f);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        if (despiertoTicks > 0 && --despiertoTicks == 0) entityData.set(DESPIERTO, false);
        if (!despierto() && tickCount % 25 == 0)
            sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 4.2, getZ(), 8, 0.6, 0.9, 0.6, 0.01);
        if (!despierto() && tickCount % 80 == 0) {
            // el volumen topa en 1: se suma una segunda capa idéntica para que suene más fuerte
            var ronquido = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.FOX_SLEEP);
            long semilla = sl.random.nextLong();
            for (float volumen : new float[] {1f, 0.5f})
                sl.playSeededSound(null, getX(), getY(), getZ(), ronquido, getSoundSource(), volumen, 0.8f, semilla);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> clave) {
        super.onSyncedDataUpdated(clave);
        if (DESPIERTO.equals(clave) && level().isClientSide) cambio = tickCount;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp) Juego.hablar(sp, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public boolean isPickable() { return true; }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(DESPIERTO, false); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
}
