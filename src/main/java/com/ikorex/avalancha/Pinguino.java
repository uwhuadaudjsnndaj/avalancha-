package com.ikorex.avalancha;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
        setCustomName(Component.literal("§b§lPingüino Dormilón"));
        setCustomNameVisible(true);
    }

    public boolean despierto() {
        return entityData.get(DESPIERTO);
    }

    public void despertar() {
        entityData.set(DESPIERTO, true);
        despiertoTicks = 140;
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.8, getZ(), 25, 0.4, 0.5, 0.4, 0.05);
            sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 2, getZ(), 6, 0.4, 0.2, 0.4, 0);
            playSound(SoundEvents.PARROT_AMBIENT, 1.5f, 0.7f);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        if (despiertoTicks > 0 && --despiertoTicks == 0) entityData.set(DESPIERTO, false);
        if (!despierto() && tickCount % 25 == 0)
            sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.4, getZ(), 4, 0.2, 0.3, 0.2, 0.01);
        if (!despierto() && tickCount % 80 == 0) playSound(SoundEvents.FOX_SLEEP, 1f, 0.8f);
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
