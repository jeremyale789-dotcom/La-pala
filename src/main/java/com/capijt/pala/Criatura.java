package com.capijt.pala;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 0 topo, 1 larva, 2 escarabajo, 3 minero, 4 lámpara, 5 gólem. */
public class Criatura extends Monster {
    PalaBoss owner;
    boolean invocada;
    private int reloj;

    public Criatura(EntityType<? extends Monster> type, Level level) { super(type, level); }

    int tipo() {
        for (int i = 0; i < 6; i++) if (getType() == PalaMod.CRIATURAS.get(i).get()) return i;
        return 0;
    }

    static AttributeSupplier.Builder attributes(int t) {
        double[] vida = {24, 16, 40, 36, 28, 120}, vel = {0.32, 0.26, 0.28, 0.27, 0.2, 0.22}, dano = {4, 3, 6, 6, 2, 10};
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, vida[t]).add(Attributes.MOVEMENT_SPEED, vel[t])
                .add(Attributes.ATTACK_DAMAGE, dano[t]).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity o = getTarget();
        if (o == null) return;
        reloj++;
        double d = distanceTo(o);
        switch (tipo()) {
            case 0 -> { // Se entierra y sale bajo tus pies, lanzándote al aire
                if (reloj == 80) { setInvisible(true); aviso(o, 1.5, 0xFF8800); }
                if (reloj == 110) {
                    teleportTo(o.getX(), o.getY(), o.getZ());
                    setInvisible(false);
                    Efecto.crear(level(), 2, getX(), getY(), getZ(), 1.5, 15, 0x9A6A40);
                    golpe(o, 4);
                    o.push(0, 0.8, 0);
                    o.hurtMarked = true;
                    reloj = 0;
                }
            }
            case 1 -> { // Deja un charco que ralentiza
                if (reloj % 60 == 0) {
                    aviso(this, 2.5, 0x88AA44);
                    if (d < 2.8) o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                }
            }
            case 2 -> { // Embestida con caparazón
                if (reloj == 70) Efecto.crear(level(), 3, getX(), getY(), getZ(), 0.4, 20, 0x60FFF0);
                if (reloj >= 90) {
                    Vec3 v = o.position().subtract(position()).normalize().scale(1.1);
                    setDeltaMovement(v.x, 0.3, v.z);
                    reloj = 0;
                }
            }
            case 3 -> { // Gancho: te arrastra hacia él
                if (reloj >= 100 && d > 4 && d < 18 && hasLineOfSight(o)) {
                    Vec3 v = position().subtract(o.position()).normalize().scale(1.3);
                    o.setDeltaMovement(v.x, 0.4, v.z);
                    o.hurtMarked = true;
                    Efecto.crear(level(), 3, o.getX(), o.getY(), o.getZ(), 0.3, 12, 0xFFCC40);
                    reloj = 0;
                }
            }
            case 4 -> { // Cura aliados y ciega
                if (reloj % 80 == 0) {
                    for (Criatura c : level().getEntitiesOfClass(Criatura.class, getBoundingBox().inflate(9))) {
                        if (c == this) continue;
                        c.heal(8);
                        Efecto.crear(level(), 3, c.getX(), c.getY(), c.getZ(), 0.3, 15, 0x60FF70);
                    }
                    if (d < 10) o.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
                }
            }
            default -> { // Pisotón con púas
                if (reloj == 90) aviso(this, 6, 0xFF2000);
                if (reloj >= 115) {
                    Efecto.crear(level(), 1, getX(), getY(), getZ(), 6, 10, 0xFFFFFF);
                    Efecto.crear(level(), 2, getX(), getY(), getZ(), 4, 20, 0x808080);
                    if (d < 6 && o.onGround()) { golpe(o, 9); o.push(0, 0.6, 0); o.hurtMarked = true; }
                    reloj = 0;
                }
            }
        }
    }

    private void aviso(LivingEntity e, double r, int color) {
        Efecto.crear(level(), 0, e.getX(), e.getY(), e.getZ(), r, 30, color);
    }

    private void golpe(LivingEntity o, float n) { o.hurt(damageSources().mobAttack(this), n); }

    @Override
    public boolean hurt(DamageSource s, float n) {
        if (isInvisible()) return false;
        if (tipo() == 2 && reloj >= 70) n *= 0.2F; // caparazón brillante
        return super.hurt(s, n);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && invocada && (owner == null || !owner.isAlive())) discard();
    }

    @Override
    public boolean shouldBeSaved() { return !invocada && super.shouldBeSaved(); }
}
