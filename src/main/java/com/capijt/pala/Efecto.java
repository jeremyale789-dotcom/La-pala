package com.capijt.pala;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Efecto visual con textura propia: 0 aviso, 1 onda, 2 púas, 3 pilar de luz. */
public class Efecto extends Entity {
    private static final EntityDataAccessor<Integer> TIPO = SynchedEntityData.defineId(Efecto.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURA = SynchedEntityData.defineId(Efecto.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(Efecto.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIO = SynchedEntityData.defineId(Efecto.class, EntityDataSerializers.FLOAT);

    public Efecto(EntityType<?> type, Level level) { super(type, level); noPhysics = true; }

    static void crear(Level l, int tipo, double x, double y, double z, double radio, int dura, int color) {
        Efecto e = PalaMod.EFECTO.get().create(l);
        if (e == null) return;
        e.entityData.set(TIPO, tipo);
        e.entityData.set(RADIO, (float) radio);
        e.entityData.set(DURA, dura);
        e.entityData.set(COLOR, color);
        e.moveTo(x, y, z, 0, 0);
        l.addFreshEntity(e);
    }

    public int tipo() { return entityData.get(TIPO); }
    public int color() { return entityData.get(COLOR); }
    public float radio() { return entityData.get(RADIO); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= entityData.get(DURA)) discard();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(TIPO, 0);
        b.define(DURA, 20);
        b.define(COLOR, 0xFFFFFF);
        b.define(RADIO, 1F);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public boolean shouldBeSaved() { return false; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity e) {
        return new ClientboundAddEntityPacket(this, e);
    }
}
