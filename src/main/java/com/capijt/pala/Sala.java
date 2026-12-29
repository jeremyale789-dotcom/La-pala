package com.capijt.pala;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Controla una sala: cierra, genera criaturas y abre al vaciarla. */
public class Sala extends Entity {
    int numero;
    private boolean activa;
    private int vacia;
    private final List<UUID> mobs = new ArrayList<>();
    // Según la dificultad: cantidad base y extra por jugador
    private static final int[] BASE = {4, 4, 3, 2, 2, 1};
    private static final float[] EXTRA = {2, 2, 1, 1, 1, 0.5F};

    public Sala(EntityType<?> type, Level level) { super(type, level); noPhysics = true; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel l) || tickCount % 10 != 0) return;
        List<ServerPlayer> dentro = l.getPlayers(p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
                && Math.abs(p.getX() - getX()) < 14 && Math.abs(p.getZ() - getZ()) < 14 && Math.abs(p.getY() - getY()) < 12);
        if (!activa) {
            if (dentro.isEmpty()) return;
            activa = true;
            puertas(l, Blocks.CHISELED_DEEPSLATE);
            int jugadores = Math.max(1, l.getServer().getPlayerCount());
            generar(l, numero, jugadores);
            if (numero > 0) generar(l, numero - 1, jugadores);
            dentro.get(0).displayClientMessage(Component.literal("§cSala " + (numero + 1) + " de 6"), true);
            return;
        }
        vacia = dentro.isEmpty() ? vacia + 1 : 0;
        if (vacia > 20) { // todos murieron o salieron: se reinicia
            for (UUID u : mobs) { Entity e = l.getEntity(u); if (e != null) e.discard(); }
            mobs.clear();
            activa = false;
            vacia = 0;
            puertas(l, Blocks.AIR);
            return;
        }
        if (mobs.stream().map(l::getEntity).anyMatch(e -> e != null && e.isAlive())) return;
        puertas(l, Blocks.AIR);
        BlockPos p = blockPosition();
        l.setBlock(p, Blocks.CHEST.defaultBlockState(), 3);
        if (l.getBlockEntity(p) instanceof ChestBlockEntity cofre) {
            cofre.setItem(11, new ItemStack(Items.GOLDEN_APPLE, 3 + numero));
            cofre.setItem(13, new ItemStack(Items.COOKED_BEEF, 16));
            cofre.setItem(15, new ItemStack(Items.ARROW, 32));
            if (numero == 5) cofre.setItem(22, new ItemStack(Items.TOTEM_OF_UNDYING));
        }
        discard();
    }

    private void generar(ServerLevel l, int tipo, int jugadores) {
        int n = Math.min(14, BASE[tipo] + (int) (EXTRA[tipo] * (jugadores - 1)));
        for (int i = 0; i < n; i++) {
            Criatura m = PalaMod.CRIATURAS.get(tipo).get().create(l);
            if (m == null) continue;
            double x = getX(), z = getZ();
            for (int intento = 0; intento < 10; intento++) {
                x = getX() + random.nextInt(21) - 10;
                z = getZ() + random.nextInt(21) - 10;
                if (l.getBlockState(net.minecraft.core.BlockPos.containing(x, getY() + 0.5, z)).isAir()) break;
            }
            m.moveTo(x, getY() + 0.5, z, 0, 0);
            m.setPersistenceRequired();
            l.addFreshEntity(m);
            mobs.add(m.getUUID());
        }
    }

    private void puertas(ServerLevel l, Block b) {
        for (int z = -15; z <= 15; z += 30) for (int x = -2; x <= 2; x++) for (int y = 0; y <= 4; y++)
            l.setBlock(blockPosition().offset(x, y, z), b.defaultBlockState(), 3);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}
    @Override protected void readAdditionalSaveData(CompoundTag t) {
        numero = t.getInt("numero");
        activa = t.getBoolean("activa");
        for (int i = 0; i < t.getInt("n"); i++) mobs.add(t.getUUID("m" + i));
    }
    @Override protected void addAdditionalSaveData(CompoundTag t) {
        t.putInt("numero", numero);
        t.putBoolean("activa", activa);
        t.putInt("n", mobs.size());
        for (int i = 0; i < mobs.size(); i++) t.putUUID("m" + i, mobs.get(i));
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity e) {
        return new ClientboundAddEntityPacket(this, e);
    }
}
