package com.edotensei.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Corpo de um mob do Narutoto. O cliente desenha o proprio mob deitado no chao
 * (veja CorpseRenderer). Clicar com a seringa coleta o sangue.
 */
public class CorpseEntity extends Entity {
    private static final EntityDataAccessor<String> TYPE_ID = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.STRING);
    /** true = de bruços (cara no chão), false = de costas (cara para cima). */
    private static final EntityDataAccessor<Boolean> FACE_DOWN = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.BOOLEAN);
    /** true depois que o corpo terminou de cair (o cliente so anima a queda enquanto for false). */
    private static final EntityDataAccessor<Boolean> SETTLED = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.BOOLEAN);
    public static final int LIFETIME = 20 * 60 * 10;
    public static final int FALL_TICKS = 8;

    private boolean harvested;
    /** Bitmask dos olhos ja extraidos deste cadaver (bit 0 = esquerdo, bit 1 = direito). */
    private int extractedEyes;
    private int age;

    public CorpseEntity(EntityType<? extends CorpseEntity> type, Level level) {
        super(type, level);
    }

    public void setup(String entityTypeId, float yRot) {
        this.entityData.set(TYPE_ID, entityTypeId);
        this.entityData.set(FACE_DOWN, this.random.nextBoolean()); // sorteia: de bruços ou de costas
        this.setYRot(yRot);
        this.yRotO = yRot;
    }

    public String getEntityTypeId() {
        return this.entityData.get(TYPE_ID);
    }

    public boolean isFaceDown() {
        return this.entityData.get(FACE_DOWN);
    }

    public boolean isSettled() {
        return this.entityData.get(SETTLED);
    }

    public int getExtractedEyes() {
        return extractedEyes;
    }

    public void setExtractedEyes(int mask) {
        this.extractedEyes = mask;
    }

    public boolean isHarvested() {
        return harvested;
    }

    public void setHarvested(boolean harvested) {
        this.harvested = harvested;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(TYPE_ID, "");
        this.entityData.define(FACE_DOWN, true);
        this.entityData.define(SETTLED, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.onGround()) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.04D, 0.0D));
            this.move(MoverType.SELF, this.getDeltaMovement());
        } else {
            this.setDeltaMovement(Vec3.ZERO);
        }
        if (!level().isClientSide) {
            if (age >= FALL_TICKS && !isSettled()) this.entityData.set(SETTLED, true);
            if (++age >= LIFETIME) this.discard();
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(TYPE_ID, tag.getString("EntityType"));
        this.harvested = tag.getBoolean("Harvested");
        this.extractedEyes = tag.getInt("EyesExtracted");
        this.age = tag.getInt("Age");
        this.entityData.set(FACE_DOWN, !tag.contains("FaceDown") || tag.getBoolean("FaceDown"));
        this.entityData.set(SETTLED, tag.getInt("Age") >= FALL_TICKS);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("EntityType", getEntityTypeId());
        tag.putBoolean("Harvested", harvested);
        tag.putInt("EyesExtracted", extractedEyes);
        tag.putInt("Age", age);
        tag.putBoolean("FaceDown", isFaceDown());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
