package com.ikorex.avalancha;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;

/** Escena de eliminación: hielo, bola gigante, estallido y alma. */
public class Hielo extends Entity {
    private static final EntityDataAccessor<Optional<UUID>> DUENO =
            SynchedEntityData.defineId(Hielo.class, EntityDataSerializers.OPTIONAL_UUID);

    public Hielo(EntityType<?> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    public void dueno(UUID id) {
        entityData.set(DUENO, Optional.of(id));
    }

    public Optional<UUID> dueno() {
        return entityData.get(DUENO);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= Juego.TICKS_ESCENA) discard();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(DUENO, Optional.empty()); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
}
