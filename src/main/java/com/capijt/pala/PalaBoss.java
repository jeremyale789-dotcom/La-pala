package com.capijt.pala;

import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;

public class PalaBoss extends Monster {
    public static final int NADA = 0, GOLPE = 1, ONDA = 2, EXCAVAR = 3, LLUVIA = 4, REMOLINO = 5,
            GRIETAS = 6, TOPOS = 7, BUMERAN = 8, FOSA = 9, TERREMOTO = 10, APARECER = 11, CAMBIO = 12, PIEDRA = 13;
    private static final String[] NOMBRES = {"", "Golpe de pala", "Onda de grava", "Excavación sorpresa",
            "Lluvia de piedras", "Remolino de pala", "Grietas explosivas", "Topos mineros", "Pala bumerán",
            "Fosa de arena", "¡TERREMOTO DEL YACIMIENTO!"};
    private static final int[] DURACION = {0, 55, 50, 100, 80, 70, 70, 40, 65, 100, 215, 80, 70, 60};
    private static final int[] RECARGA = {0, 100, 160, 280, 320, 240, 300, 600, 200, 400, 900};

    private static final EntityDataAccessor<Integer> HABILIDAD = SynchedEntityData.defineId(PalaBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIEMPO = SynchedEntityData.defineId(PalaBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FASE = SynchedEntityData.defineId(PalaBoss.class, EntityDataSerializers.INT);
    // Posición de la pala lanzada, relativa al jefe
    private static final EntityDataAccessor<Vector3f> LANZADA = SynchedEntityData.defineId(PalaBoss.class, EntityDataSerializers.VECTOR3);

    // Roca arrancada del suelo, relativa al jefe
    private static final EntityDataAccessor<Vector3f> ROCA_POS = SynchedEntityData.defineId(PalaBoss.class, EntityDataSerializers.VECTOR3);
    private UUID presa;
    private int recargaPiedra;

    private final ServerBossEvent barra = new ServerBossEvent(Component.literal("La Pala"),
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
    private final int[] enfriamiento = new int[11];
    private final List<Vec3> zonas = new ArrayList<>();
    private final Set<UUID> golpeados = new HashSet<>();
    private final List<Criatura> topos = new ArrayList<>();
    private final Set<UUID> participantes = new HashSet<>();
    private final Set<String> avisos = new HashSet<>();
    private Vec3 centro, marca = Vec3.ZERO, dir = Vec3.ZERO;
    private boolean iniciado;
    private int jugadores = 1, pausa = 40, combo = 0, sinJugadores = 0, musica = 0;

    public PalaBoss(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 500;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 300)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(HABILIDAD, 0);
        b.define(TIEMPO, 0);
        b.define(FASE, 1);
        b.define(LANZADA, new Vector3f());
        b.define(ROCA_POS, new Vector3f());
    }

    public int habilidad() { return entityData.get(HABILIDAD); }
    public int tiempo() { return entityData.get(TIEMPO); }
    public int fase() { return entityData.get(FASE); }
    public Vector3f lanzada() { return entityData.get(LANZADA); }
    public Vector3f roca() { return entityData.get(ROCA_POS); }
    public boolean isFighting() { return iniciado && isAlive(); }

    private int vidaTotal() { return 600 + 400 * (jugadores - 1); }
    private float dano(float base) { return 4 * base * (1 + 0.07F * (jugadores - 1)); }
    private double velocidad() {
        double f = fase() == 1 ? 1.0 : fase() == 2 ? 1.15 : 1.38;
        return f * (1 + 0.04 * (jugadores - 1));
    }

    // ---------- Bucle principal ----------
    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        if (centro == null) centro = position();
        List<ServerPlayer> vivos = level.getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isCreative()
                && Math.hypot(p.getX() - centro.x, p.getZ() - centro.z) < 45);

        if (!iniciado) {
            vivos.forEach(p -> fijarReaparicion(level, p));
            if (vivos.stream().anyMatch(p -> p.position().distanceTo(centro) < 28)) iniciar(level);
            return;
        }
        sinJugadores = vivos.isEmpty() ? sinJugadores + 1 : 0;
        if (sinJugadores > 200) { reiniciar(); return; }
        // Música de combate en bucle
        if (--musica <= 0) {
            sonido(SoundEvents.MUSIC_DISC_PIGSTEP.value(), 3F, 1F);
            musica = 2960;
        }
        barra.setProgress(getHealth() / getMaxHealth());
        encerrar(level, vivos);
        if (vivos.isEmpty()) return;
        if (tickCount % 20 == 0) for (ServerPlayer p : vivos)
            if (tocaRuna(level, p)) p.hurt(damageSources().magic(), fase() == 1 ? 6 : 12);

        ServerPlayer objetivo = vivos.stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(this))).get();
        for (int i = 1; i < enfriamiento.length; i++) if (enfriamiento[i] > 0) enfriamiento[i]--;

        float pct = getHealth() / getMaxHealth();
        int nueva = pct <= 0.3501F ? 3 : pct <= 0.7001F ? 2 : 1;
        if (nueva > fase()) cambiarFase(level, nueva);

        if (position().distanceTo(centro) > 36) teleportTo(centro.x, centro.y, centro.z);
        if (fase() > 1 && tickCount % 4 == 0)
            particulas(level, fase() == 3 ? ParticleTypes.FLAME : ParticleTypes.LAVA, position().add(0, 2, 0), fase() * 2, 0.8);

        int h = habilidad();
        if (recargaPiedra > 0) recargaPiedra--;
        if (h == NADA && recargaPiedra == 0) {
            for (ServerPlayer p : vivos) if (p.getY() - getY() > 6) {
                empezar(PIEDRA);
                presa = p.getUUID();
                recargaPiedra = 120;
                mirar(p.position());
                dir = p.position().subtract(position()).multiply(1, 0, 1).normalize();
                p.displayClientMessage(Component.literal("§4¡La Pala arranca una roca para ti!"), true);
                return;
            }
        }
        if (h == NADA) {
            mirar(objetivo.position());
            if (distanceTo(objetivo) > 3.5) getNavigation().moveTo(objetivo, velocidad());
            else getNavigation().stop();
            if (--pausa <= 0) elegir(level, objetivo, vivos);
            return;
        }
        getNavigation().stop();
        int t = tiempo();
        ejecutar(level, h, t, vivos);
        entityData.set(TIEMPO, t + 1);
        int fin = h == EXCAVAR && fase() == 1 ? 70 : h == BUMERAN && fase() == 3 ? 115 : DURACION[h];
        if (t + 1 >= fin) terminar(h);
    }

    private void iniciar(ServerLevel level) {
        iniciado = true;
        jugadores = Math.max(1, level.getServer().getPlayerCount());
        setHealth(getMaxHealth());
        barra.setName(Component.literal("La Pala (" + vidaTotal() + " HP)"));
        empezar(APARECER);
        titulo(level, "§6LA PALA");
        sonido(SoundEvents.WARDEN_ROAR, 2F, 0.6F);
    }

    private void reiniciar() {
        iniciado = false;
        pararMusica((ServerLevel) level());
        sinJugadores = 0;
        entityData.set(FASE, 1);
        setGlowingTag(false);
        terminar(habilidad());
        Arrays.fill(enfriamiento, 0);
        topos.forEach(Criatura::discard);
        participantes.clear();
        topos.clear();
        setHealth(getMaxHealth());
        barra.setProgress(1);
        teleportTo(centro.x, centro.y, centro.z);
    }

    private void cambiarFase(ServerLevel level, int nueva) {
        entityData.set(FASE, nueva);
        Efecto.crear(level, 3, getX(), getY(), getZ(), 2, 50, nueva == 2 ? 0xFF3010 : 0xC040FF);
        Efecto.crear(level, 1, getX(), getY(), getZ(), 30, 45, 0xFFFFFF);
        setGlowingTag(true);
        empezar(CAMBIO);
        combo = 0;
        barra.setColor(nueva == 2 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
        titulo(level, nueva == 2 ? "§cFase 2: Furia subterránea" : "§4Fase 3: Destructor del subsuelo");
        sonido(SoundEvents.WARDEN_ROAR, 3F, nueva == 2 ? 0.8F : 0.5F);
        particulas(level, ParticleTypes.EXPLOSION, position().add(0, 2, 0), 20, 2);
    }

    private void empezar(int h) {
        entityData.set(HABILIDAD, h);
        entityData.set(TIEMPO, 0);
        entityData.set(LANZADA, new Vector3f());
        entityData.set(ROCA_POS, new Vector3f());
        zonas.clear();
        golpeados.clear();
        avisos.clear();
    }

    private void terminar(int h) {
        empezar(NADA);
        // Encadena 1, 2 o 3 ataques según la fase; el definitivo nunca se encadena
        boolean encadenar = h >= GOLPE && h <= FOSA && ++combo < fase();
        if (!encadenar) combo = 0;
        pausa = encadenar ? 4 : 20;
    }

    private void elegir(ServerLevel level, ServerPlayer objetivo, List<ServerPlayer> vivos) {
        int max = fase() == 1 ? LLUVIA : fase() == 2 ? TOPOS : TERREMOTO;
        List<Integer> libres = new ArrayList<>();
        for (int i = 1; i <= max; i++) {
            if (enfriamiento[i] > 0 || (i == TERREMOTO && combo > 0)) continue;
            if ((i == GOLPE || i == REMOLINO) && distanceTo(objetivo) > 7) continue;
            libres.add(i);
        }
        // Si alguien se esconde, está muy alto o muy lejos, excava hasta él
        for (ServerPlayer p : vivos) {
            if (enfriamiento[EXCAVAR] == 0 && p.getY() - getY() <= 6 && !hasLineOfSight(p)) {
                usar(level, EXCAVAR, p, vivos);
                return;
            }
        }
        if (libres.isEmpty()) return;
        usar(level, libres.get(random.nextInt(libres.size())), vivos.get(random.nextInt(vivos.size())), vivos);
    }

    private void usar(ServerLevel level, int h, ServerPlayer p, List<ServerPlayer> vivos) {
        empezar(h);
        enfriamiento[h] = (int) (RECARGA[h] * (fase() == 1 ? 0.7 : fase() == 2 ? 0.55 : 0.4));
        mirar(p.position());
        marca = p.position();
        dir = p.position().subtract(position()).multiply(1, 0, 1).normalize();
        vivos.forEach(v -> v.displayClientMessage(Component.literal("§e" + NOMBRES[h]), true));
        switch (h) {
            case LLUVIA -> {
                vivos.forEach(v -> zonas.add(v.position()));
                for (int i = 0; i < 8 + fase() * 3; i++) zonas.add(alAzar(16));
            }
            case GRIETAS -> {
                vivos.forEach(v -> zonas.add(position().add(v.position().subtract(position()).multiply(1, 0, 1).normalize().scale(20))));
                for (int i = 0; i < 3 + fase() * 2; i++) zonas.add(alAzar(22));
            }
            case TERREMOTO -> {
                for (int i = 0; i < 8; i++) {
                    double radio = i < 4 ? 12 : 29;
                    zonas.add(centro.add(Math.cos(i * Math.PI / 2) * radio, 0, Math.sin(i * Math.PI / 2) * radio));
                }
                titulo(level, "§4¡Ve a las zonas verdes!");
                sonido(SoundEvents.WARDEN_SONIC_CHARGE, 3F, 0.5F);
            }
            default -> sonido(SoundEvents.EVOKER_PREPARE_ATTACK, 2F, 0.7F);
        }
    }

    // ---------- Las 10 habilidades ----------
    private void ejecutar(ServerLevel level, int h, int t, List<ServerPlayer> vivos) {
        switch (h) {
            case PIEDRA -> {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(presa);
                if (p == null || !p.isAlive() || p.level() != level) return;
                mirar(p.position());
                Vec3 suelo = dir.scale(3);
                if (t < 20) particulas(level, bloque(Blocks.STONE), position().add(suelo), 24, 0.8);
                if (t == 5) sonido(SoundEvents.STONE_BREAK, 4F, 0.4F);
                if (t >= 10 && t < 30) entityData.set(ROCA_POS, suelo.add(0, (t - 9) * 0.2, 0).toVector3f());
                if (t == 30) sonido(SoundEvents.BLAZE_SHOOT, 4F, 0.4F);
                if (t >= 30 && t < 50) {
                    double k = (t - 29) / 20.0;
                    Vec3 desde = suelo.add(0, 4.2, 0), hasta = p.position().add(0, 1, 0).subtract(position());
                    entityData.set(ROCA_POS, desde.lerp(hasta, k).add(0, Math.sin(k * Math.PI) * 2, 0).toVector3f());
                }
                if (t == 50) {
                    entityData.set(ROCA_POS, new Vector3f());
                    particulas(level, ParticleTypes.EXPLOSION, p.position(), 8, 1);
                    sonido(SoundEvents.GENERIC_EXPLODE.value(), 4F, 0.6F);
                    // Daño mortal: consume el tótem, sin importar armadura ni escudo
                    p.hurt(damageSources().indirectMagic(this, this), 1000);
                }
            }
            case GOLPE -> {
                if (t < 20 && t % 4 == 0) for (int i = 2; i <= 6; i += 2) anillo(level, position().add(dir.scale(i)), 1, rojo());
                if (t == 20) {
                    sonido(SoundEvents.ANVIL_LAND, 2F, 0.5F);
                    for (int i = 2; i <= 6; i += 2) pua(level, position().add(dir.scale(i)), 1.2);
                    particulas(level, bloque(Blocks.DIRT), position().add(dir.scale(3)), 80, 2);
                    for (ServerPlayer p : vivos) {
                        Vec3 v = p.position().subtract(position()).multiply(1, 0, 1);
                        if (v.length() < 6.5 && v.normalize().dot(dir) > 0.4) pegar(p, 7, 1.5);
                    }
                }
                if (t > 24 && t < 45 && t % 4 == 0) anillo(level, position(), 8, rojo());
                if (t == 45) {
                    Efecto.crear(level, 1, getX(), getY(), getZ(), 8, 14, 0xFFFFFF);
                    sonido(SoundEvents.GENERIC_EXPLODE.value(), 3F, 0.6F);
                    anillo(level, position(), 4, ParticleTypes.EXPLOSION);
                    anillo(level, position(), 8, bloque(Blocks.DIRT));
                    for (ServerPlayer p : vivos) if (cerca(p, position(), 8)) pegar(p, 6, 1.8);
                }
            }
            case ONDA -> {
                int lado = fase() == 1 ? 1 : 2; // 3 o 5 ondas
                if (t == 20) sonido(SoundEvents.GRAVEL_BREAK, 3F, 0.5F);
                for (int k = -lado; k <= lado; k++) {
                    Vec3 d = dir.yRot(k * 0.4F);
                    if (t < 20 && t % 4 == 0) for (int m = 1; m <= 24; m += 2) particulas(level, rojo(), position().add(d.scale(m)), 2, 0.2);
                    if (t >= 20 && t < 44) {
                        Vec3 o = position().add(d.scale(t - 19));
                        particulas(level, bloque(Blocks.GRAVEL), o.add(0, 0.5, 0), 25, 0.6);
                        if (t % 3 == 0) pua(level, o, 0.6);
                        if (t % 3 == 0) particulas(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, o, 2, 0.3);
                        for (ServerPlayer p : vivos) if (cerca(p, o, 1.5) && golpeados.add(p.getUUID())) pegar(p, 5, 0.8);
                    }
                }
            }
            case EXCAVAR -> {
                int veces = fase() == 1 ? 1 : 2;
                for (int n = 0; n < veces; n++) {
                    int u = t - n * 40; // 0 a 50 en cada salida
                    if (n == 1) u = t - 35;
                    int inicio = n == 0 ? 20 : 25, salida = 50;
                    if (n == 1 && u < 25) continue;
                    if (n == 0 && u < 20) particulas(level, bloque(Blocks.DIRT), position(), 30, 1);
                    if (u == inicio) marca = vivos.get(random.nextInt(vivos.size())).position();
                    if (u >= inicio && u < salida && u % 3 == 0) anillo(level, marca, 4, rojo());
                    if (u == salida) {
                        teleportTo(marca.x, marca.y, marca.z);
                        pua(level, marca, 3.5);
                        sonido(SoundEvents.ROOTED_DIRT_BREAK, 3F, 0.4F);
                        particulas(level, bloque(Blocks.DIRT), marca, 200, 2.5);
                        particulas(level, ParticleTypes.EXPLOSION, marca, 8, 2);
                        for (ServerPlayer p : vivos) if (cerca(p, marca, 4)) pegar(p, 8, 1.4);
                    }
                }
            }
            case LLUVIA -> {
                if (t == 40) { // segunda tanda, sobre la posición nueva
                    zonas.clear();
                    vivos.forEach(v -> zonas.add(v.position()));
                    for (int n = 0; n < 10 + fase() * 4; n++) zonas.add(alAzar(30));
                }
                int u = t % 40;
                for (Vec3 z : zonas) {
                    if (u < 30 && u % 5 == 0) anillo(level, z, 2.5, rojo());
                    if (u == 10) roca(level, z);
                    if (u == 30) pua(level, z, 1.5);
                    if (u == 30) particulas(level, ParticleTypes.EXPLOSION, z.add(0, 0.5, 0), 3, 0.8);
                }
                if (u == 30) {
                    sonido(SoundEvents.GENERIC_EXPLODE.value(), 3F, 0.8F);
                    for (ServerPlayer p : vivos) if (zonas.stream().anyMatch(z -> cerca(p, z, 2.5))) pegar(p, 6, 0.4);
                }
            }
            case REMOLINO -> {
                if (t < 20 && t % 4 == 0) anillo(level, position(), 6, rojo());
                if (t < 20 && t % 5 == 0) for (ServerPlayer p : vivos) if (cerca(p, position(), 14)) atraer(p, position(), 0.35);
                if (t >= 20 && t < 55) {
                    anillo(level, position().add(0, 1.5, 0), 4, ParticleTypes.CLOUD);
                    particulas(level, ParticleTypes.SWEEP_ATTACK, position().add(0, 1.5, 0), 4, 3);
                    if (t % 8 == 0) sonido(SoundEvents.PLAYER_ATTACK_SWEEP, 3F, 0.6F);
                    for (ServerPlayer p : vivos) if (cerca(p, position(), 6) && golpeados.add(p.getUUID())) pegar(p, 8, 1.8);
                }
            }
            case GRIETAS -> {
                for (Vec3 fin : zonas) {
                    if (t < 40 && t % 5 == 0) linea(level, fin, rojo());
                    if (t == 40) for (int m = 3; m <= 20; m += 3) pua(level, position().add(fin.subtract(position()).normalize().scale(m)), 0.7);
                    if (t == 40) linea(level, fin, ParticleTypes.EXPLOSION);
                }
                if (t == 40) {
                    sonido(SoundEvents.GENERIC_EXPLODE.value(), 3F, 0.7F);
                    for (ServerPlayer p : vivos) if (zonas.stream().anyMatch(f -> enLinea(p.position(), position(), f, 1.3))) pegar(p, 9, 0.5);
                }
            }
            case TOPOS -> {
                if (t == 20) {
                    topos.removeIf(x -> !x.isAlive());
                    for (int i = topos.size(); i < Math.min(10, 2 + jugadores); i++) {
                        Criatura topo = PalaMod.CRIATURAS.get(0).get().create(level);
                        if (topo == null) continue;
                        Vec3 p = position().add(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
                        topo.owner = this;
                        topo.invocada = true;
                        topo.moveTo(p.x, p.y, p.z, 0, 0);
                        topo.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(dano(3));
                        level.addFreshEntity(topo);
                        topos.add(topo);
                        particulas(level, bloque(Blocks.DIRT), p, 30, 0.5);
                    }
                    sonido(SoundEvents.SILVERFISH_AMBIENT, 3F, 0.5F);
                }
            }
            case BUMERAN -> {
                if (t == 65) { // fase 3: segundo lanzamiento
                    marca = vivos.get(random.nextInt(vivos.size())).position();
                    dir = marca.subtract(position()).multiply(1, 0, 1).normalize();
                    golpeados.clear();
                }
                int u = t < 65 ? t : t - 50;
                Vec3 fin = position().add(dir.scale(Math.min(24, marca.distanceTo(position()) + 6)));
                if (u < 20 && u % 4 == 0) linea(level, fin, rojo());
                if (u == 20) sonido(SoundEvents.BLAZE_SHOOT, 3F, 0.5F);
                if (u == 40) golpeados.clear();
                if (u >= 20 && u < 60) {
                    double k = u < 40 ? (u - 19) / 20.0 : (59 - u) / 20.0;
                    Vec3 rel = fin.subtract(position()).scale(k);
                    entityData.set(LANZADA, rel.toVector3f());
                    Vec3 o = position().add(rel);
                    particulas(level, ParticleTypes.FLAME, o.add(0, 2, 0), 20, 1);
                    for (ServerPlayer p : vivos) if (cerca(p, o, 2.5) && golpeados.add(p.getUUID())) pegar(p, 9, 1);
                }
                if (u == 60) entityData.set(LANZADA, new Vector3f());
            }
            case FOSA -> {
                if (t % 4 == 0 && t < 80) {
                    anillo(level, marca, 7, bloque(Blocks.SAND));
                    anillo(level, marca, 4, rojo());
                    particulas(level, bloque(Blocks.SAND), marca, 30, 3);
                }
                if (t % 20 == 0) sonido(SoundEvents.SAND_BREAK, 3F, 0.5F);
                if (t < 80 && t % 5 == 0) for (ServerPlayer p : vivos) if (cerca(p, marca, 7)) {
                    atraer(p, marca, 0.3);
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 0));
                }
                if (t == 80) {
                    sonido(SoundEvents.GENERIC_EXPLODE.value(), 3F, 0.5F);
                    particulas(level, ParticleTypes.EXPLOSION, marca.add(0, 0.5, 0), 20, 2.5);
                    pua(level, marca, 4);
                    for (ServerPlayer p : vivos) if (cerca(p, marca, 4)) pegar(p, 8, 1.2);
                }
            }
            case TERREMOTO -> {
                if (t < 80 && t % 4 == 0) {
                    for (Vec3 z : zonas) anillo(level, z, 4, ParticleTypes.HAPPY_VILLAGER);
                    for (int r = 6; r <= 24; r += 6) anillo(level, centro, r, ParticleTypes.END_ROD);
                }
                if (t == 80) {
                    sonido(SoundEvents.LIGHTNING_BOLT_THUNDER, 5F, 0.5F);
                    for (int n = 0; n < 14; n++) {
                        Vec3 q = alAzar(24);
                        if (zonas.stream().noneMatch(z -> cerca(q, z, 5))) roca(level, q);
                    }
                    vivos.forEach(v -> v.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0)));
                    for (int i = 0; i < 60; i++) {
                        Vec3 p = alAzar(24);
                        if (zonas.stream().noneMatch(z -> cerca(p, z, 4))) particulas(level, ParticleTypes.EXPLOSION, p, 1, 0);
                    }
                    for (ServerPlayer p : vivos) if (zonas.stream().noneMatch(z -> cerca(p, z, 4))) pegar(p, 10, 0.5);
                }
                // Tres ondas expansivas: hay que saltarlas
                for (int inicio = 100; inicio <= 160; inicio += 15) {
                    int edad = t - inicio;
                    if (edad == 0) sonido(SoundEvents.STONE_BREAK, 4F, 0.4F);
                    if (edad < 0 || edad > 52) continue;
                    double r = edad * 0.75;
                    if (edad == 0) Efecto.crear(level, 1, centro.x, centro.y, centro.z, 39, 52, 0xFFFFFF);
                    for (ServerPlayer p : vivos) {
                        double d = Math.hypot(p.getX() - centro.x, p.getZ() - centro.z);
                        if (p.onGround() && Math.abs(d - r) < 0.6) pegar(p, 5, 0.4);
                    }
                }
            }
            default -> {
                if (t % 3 == 0) {
                    particulas(level, bloque(Blocks.DIRT), position(), 40, 2);
                    anillo(level, position(), 1 + t % 30 / 5.0, ParticleTypes.FLAME);
                }
            }
        }
    }

    // ---------- Utilidades ----------
    private void atraer(ServerPlayer p, Vec3 c, double fuerza) {
        Vec3 v = c.subtract(p.position()).multiply(1, 0, 1).normalize().scale(fuerza);
        p.setDeltaMovement(v.x, p.getDeltaMovement().y, v.z);
        p.hurtMarked = true;
    }

    private void roca(ServerLevel l, Vec3 destino) {
        Roca r = PalaMod.ROCA.get().create(l);
        if (r == null) return;
        r.moveTo(destino.x, destino.y + 14, destino.z, 0, 0);
        l.addFreshEntity(r);
    }

    private void pararMusica(ServerLevel l) {
        musica = 0;
        for (ServerPlayer p : l.players())
            p.connection.send(new ClientboundStopSoundPacket(SoundEvents.MUSIC_DISC_PIGSTEP.value().getLocation(), SoundSource.HOSTILE));
    }

    private void pegar(ServerPlayer p, float base, double empuje) {
        if (p.hurt(damageSources().mobAttack(this), dano(base))) {
            p.knockback(empuje, getX() - p.getX(), getZ() - p.getZ());
            p.hurtMarked = true;
        }
    }

    private static boolean cerca(ServerPlayer p, Vec3 c, double r) { return cerca(p.position(), c, r); }
    private static boolean cerca(Vec3 p, Vec3 c, double r) {
        return Math.hypot(p.x - c.x, p.z - c.z) <= r && Math.abs(p.y - c.y) < 4;
    }

    private static boolean enLinea(Vec3 p, Vec3 a, Vec3 b, double ancho) {
        Vec3 ab = b.subtract(a).multiply(1, 0, 1), ap = p.subtract(a).multiply(1, 0, 1);
        double k = Math.max(0, Math.min(1, ap.dot(ab) / Math.max(0.001, ab.lengthSqr())));
        return ap.distanceTo(ab.scale(k)) <= ancho && Math.abs(p.y - a.y) < 4;
    }

    private Vec3 alAzar(double radio) {
        double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * radio;
        return centro.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    private void mirar(Vec3 v) {
        float yaw = (float) (Math.toDegrees(Math.atan2(v.z - getZ(), v.x - getX())) - 90);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private static ParticleOptions rojo() { return new DustParticleOptions(new Vector3f(1, 0.1F, 0), 2F); }
    private static ParticleOptions bloque(Block b) { return new BlockParticleOption(ParticleTypes.BLOCK, b.defaultBlockState()); }

    private void particulas(ServerLevel l, ParticleOptions tipo, Vec3 p, int n, double d) {
        l.sendParticles(tipo, p.x, p.y + 0.1, p.z, Math.max(1, n / 4), d, d / 4, d, 0.02);
    }

    // Los avisos son discos con textura propia (uno por sitio), no nubes de partículas
    private void anillo(ServerLevel l, Vec3 c, double r, ParticleOptions tipo) {
        if (tipo instanceof DustParticleOptions) aviso(l, c, r, 0xFF2000);
        else if (tipo == ParticleTypes.HAPPY_VILLAGER) aviso(l, c, r, 0x30FF50);
        else if (tipo != ParticleTypes.END_ROD)
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                particulas(l, tipo, c.add(Math.cos(a) * r, 0, Math.sin(a) * r), 1, 0);
            }
    }

    private void linea(ServerLevel l, Vec3 fin, ParticleOptions tipo) {
        Vec3 d = fin.subtract(position());
        int n = Math.max(1, (int) (d.length() / 2.5));
        for (int i = 1; i <= n; i++) aviso(l, position().add(d.scale(i / (double) n)), 1.2, 0xFF2000);
    }

    private void aviso(ServerLevel l, Vec3 c, double r, int color) {
        if (avisos.add(Math.round(c.x) + " " + Math.round(c.z) + " " + Math.round(r)))
            Efecto.crear(l, 0, c.x, c.y, c.z, r, habilidad() == TERREMOTO ? 80 : 40, color);
    }

    private void pua(ServerLevel l, Vec3 c, double r) {
        Efecto.crear(l, 2, c.x, c.y, c.z, r, 15, 0xFFFFFF);
    }

    private boolean tocaRuna(ServerLevel l, ServerPlayer p) {
        var pos = p.blockPosition();
        if (l.getBlockState(pos.below()).is(PalaMod.RUNA.get())) return true;
        for (var lado : net.minecraft.core.Direction.Plane.HORIZONTAL)
            if (l.getBlockState(pos.relative(lado)).is(PalaMod.RUNA.get())) return true;
        return false;
    }

    private void fijarReaparicion(ServerLevel l, ServerPlayer p) {
        var punto = net.minecraft.core.BlockPos.containing(centro.x, centro.y, centro.z + 31);
        if (!punto.equals(p.getRespawnPosition())) p.setRespawnPosition(l.dimension(), punto, 180F, true, false);
    }

    // Nadie sale de la arena hasta vencer al jefe (o morir)
    private void encerrar(ServerLevel l, List<ServerPlayer> vivos) {
        vivos.forEach(p -> {
            if (participantes.add(p.getUUID())) fijarReaparicion(l, p);
        });
        participantes.removeIf(u -> {
            ServerPlayer p = l.getServer().getPlayerList().getPlayer(u);
            if (p == null || !p.isAlive() || p.isCreative() || p.isSpectator()) return true;
            if (p.level() == l && Math.hypot(p.getX() - centro.x, p.getZ() - centro.z) > 38) {
                p.teleportTo(centro.x, centro.y + 1, centro.z + 20);
                p.displayClientMessage(Component.literal("§cNo puedes escapar"), true);
            }
            return false;
        });
    }

    private void sonido(SoundEvent s, float volumen, float tono) {
        level().playSound(null, getX(), getY(), getZ(), s, SoundSource.HOSTILE, volumen, tono);
    }

    private void titulo(ServerLevel l, String texto) {
        for (ServerPlayer p : l.players())
            if (p.distanceToSqr(this) < 4096) p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(texto)));
    }

    // ---------- Daño recibido ----------
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (!(source.getEntity() instanceof Player p) || !iniciado) return false;
        int h = habilidad();
        if (h == APARECER || h == CAMBIO || (h == EXCAVAR && (tiempo() < 50 || (fase() > 1 && tiempo() >= 60 && tiempo() < 85)))) return false;
        if (centro != null && Math.hypot(p.getX() - centro.x, p.getZ() - centro.z) > 45) return false;

        // La vida real es 300; el daño se reduce para simular la vida total (evita el límite de 1024)
        float real = amount * 300F / vidaTotal();
        // No se puede saltar una fase de un solo golpe
        if (fase() < 3) {
            float tope = getHealth() - getMaxHealth() * (fase() == 1 ? 0.7F : 0.35F);
            if (tope <= 0) return false;
            real = Math.min(real, tope);
        }
        invulnerableTime = 0; // varios jugadores pueden atacar a la vez
        return super.hurt(source, real);
    }

    // ---------- Derrota y recompensas ----------
    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel l)) return;
        barra.setProgress(0);
        if (deathTime % 5 == 0) {
            particulas(l, ParticleTypes.EXPLOSION, position().add(0, 2, 0), 3, 1.5);
            particulas(l, ParticleTypes.END_ROD, position().add(0, 2, 0), 30, 2);
            sonido(SoundEvents.ANVIL_LAND, 2F, 0.4F + deathTime / 100F);
        }
        if (deathTime >= 80) {
            sonido(SoundEvents.BEACON_DEACTIVATE, 3F, 0.5F);
            titulo(l, "§aLa Pala ha caído");
            pararMusica(l);
            barra.removeAllPlayers();
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recent) {
        spawnAtLocation(PalaMod.PALA_ITEM.get());
        for (int i = 0; i < 8; i++) spawnAtLocation(PalaMod.FRAGMENTO.get());
        for (int i = 0; i < 6; i++) spawnAtLocation(Items.DIAMOND);
        for (int i = 0; i < 2; i++) spawnAtLocation(Items.NETHERITE_SCRAP);
    }

    // ---------- Barra, guardado y protecciones ----------
    @Override
    public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); barra.addPlayer(p); }
    @Override
    public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); barra.removePlayer(p); }
    @Override
    public boolean removeWhenFarAway(double d) { return false; }
    @Override
    public boolean isPushable() { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("iniciado", iniciado);
        tag.putInt("jugadores", jugadores);
        tag.putInt("fase", fase());
        if (centro != null) {
            tag.putDouble("cx", centro.x);
            tag.putDouble("cy", centro.y);
            tag.putDouble("cz", centro.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        iniciado = tag.getBoolean("iniciado");
        jugadores = Math.max(1, tag.getInt("jugadores"));
        entityData.set(FASE, Math.max(1, tag.getInt("fase")));
        if (tag.contains("cx")) centro = new Vec3(tag.getDouble("cx"), tag.getDouble("cy"), tag.getDouble("cz"));
    }
}
