package vn.cavoi.ultimateskills.skills;

import vn.cavoi.ultimateskills.CaVoiUltimateSkills;
import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.manager.ProtectionManager;
import vn.cavoi.ultimateskills.model.SkillType;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Ky nang 7: Te Thien 2 (/skill tethien2)
 * - Cau tao chinh xac giong Te Thien (88 block):
 *   + 12 block GOLD_BLOCK o duoi (3x2x2)
 *   + 16x4 = 64 block STRIPPED_SPRUCE_LOG o giua (2x2x16)
 *   + 12 block GOLD_BLOCK o tren (3x2x2)
 * - Xuat hien thang dung ngay truoc mat nguoi su dung, lon dan len den trang thai hoan chinh.
 * - Khi hoan chinh se khoa & DO XUONG DAM THANG vao nguoi choi chi dinh (uu tien tam ngam),
 *   tao vu no chan dong cuc lon (khong pha block dia hinh).
 */
public final class TeThien2Skill {
    private static final SkillType TYPE = SkillType.TE_THIEN_2;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    private record StaffBlock(BlockDisplay display, int dx, int dy, int dz, boolean isGold) {}

    public TeThien2Skill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final double targetRange = config.getDouble(TYPE, "target-range", 32.0);
        final double damageRadius = config.getDouble(TYPE, "damage-radius", 6.5);
        final double starMult = config.getActiveStarMultiplier(caster.getUniqueId());
        final double damage = config.getDouble(TYPE, "damage", 25.0) * starMult;
        final double growSeconds = Math.max(0.6, config.getDouble(TYPE, "grow-seconds", 1.6));
        final double fallSpeed = Math.max(12.0, config.getDouble(TYPE, "fall-speed", 46.0));
        final float staffScale = (float) Math.max(0.5, config.getDouble(TYPE, "staff-scale", 1.0));
        final double knockbackPower = config.getDouble(TYPE, "knockback-power", 1.35);
        final int slowTicks = Math.max(0, config.getInt(TYPE, "slow-ticks", 60));

        // Uu tien nguoi choi dang duoc chi dinh (ngam thang tam) -> Player gan nhat -> LivingEntity -> block dang nhin
        final LivingEntity designated = findDesignatedTarget(caster, targetRange);
        final Location fallbackImpact;
        if (designated != null) {
            fallbackImpact = designated.getLocation().clone();
        } else {
            var lookedBlock = caster.getTargetBlockExact((int) Math.ceil(targetRange));
            if (lookedBlock != null) {
                fallbackImpact = lookedBlock.getLocation().add(0.5, 1.0, 0.5);
            } else {
                Vector dir = caster.getEyeLocation().getDirection().normalize();
                fallbackImpact = caster.getEyeLocation().add(dir.multiply(Math.min(18.0, targetRange)));
                fallbackImpact.setY(Math.max(world.getMinHeight() + 1, world.getHighestBlockYAt(fallbackImpact) + 1.0));
            }
        }

        // Xuat hien ngay TRUOC MAT nguoi choi theo huong muc tieu / tam nhin
        final double frontOffset = Math.max(1.2, config.getDouble(TYPE, "spawn-front-offset", 2.4));
        Vector forwardDir = fallbackImpact.toVector().subtract(caster.getLocation().toVector()).setY(0);
        if (forwardDir.lengthSquared() < 0.01) {
            forwardDir = caster.getEyeLocation().getDirection().setY(0);
        }
        if (forwardDir.lengthSquared() < 0.01) {
            forwardDir = new Vector(0, 0, 1);
        }
        forwardDir.normalize();
        final Location baseOrigin = caster.getLocation().clone().add(forwardDir.multiply(frontOffset)).add(0, -0.15, 0);
        final BlockData goldData = Material.GOLD_BLOCK.createBlockData();
        final BlockData spruceData = Material.STRIPPED_SPRUCE_LOG.createBlockData();

        // Spawn chinh xac 88 khoi BlockDisplay: 12 vang duoi (3x2x2) + 64 van sam cao vo + 12 vang tren (3x2x2)
        final float initialScale = 0.06f * staffScale;
        final List<StaffBlock> staffBlocks = new ArrayList<>(88);
        for (int dy = 0; dy < 22; dy++) {
            final boolean isGold = dy < 3 || dy >= 19;
            final BlockData data = isGold ? goldData : spruceData;
            for (int dx = 0; dx < 2; dx++) {
                for (int dz = 0; dz < 2; dz++) {
                    Location spawnLoc = baseOrigin.clone().add(
                            (dx - 1.0) * initialScale,
                            dy * initialScale,
                            (dz - 1.0) * initialScale
                    );
                    BlockDisplay bd = world.spawn(spawnLoc, BlockDisplay.class, entity -> {
                        entity.setBlock(data);
                        entity.setGlowing(isGold);
                        if (isGold) {
                            entity.setGlowColorOverride(Color.fromRGB(250, 204, 21));
                        }
                        entity.setBrightness(new Display.Brightness(15, 15));
                        entity.setTeleportDuration(1);
                        entity.setViewRange(3.0f);
                        entity.setTransformation(new Transformation(
                                new Vector3f(0f, 0f, 0f),
                                new Quaternionf(),
                                new Vector3f(initialScale, initialScale, initialScale),
                                new Quaternionf()
                        ));
                    });
                    trackedDisplays.add(bd);
                    staffBlocks.add(new StaffBlock(bd, dx, dy, dz, isGold));
                }
            }
        }

        world.playSound(baseOrigin, Sound.ENTITY_WITHER_SPAWN, 1.15f, 0.72f);
        world.playSound(baseOrigin, Sound.BLOCK_BEACON_ACTIVATE, 1.3f, 0.85f);

        final int growTicks = Math.max(12, (int) Math.round(growSeconds * 20.0));
        final int holdTicks = 6; // Dung 0.3s trang thai hoan chinh truoc khi do
        final int fallTicks = Math.max(6, (int) Math.round(22.0 / (fallSpeed / 20.0)));
        final int holdAfterImpactTicks = 24; // Giu gay nam tren muc tieu ~1.2 giay
        final int shrinkTicks = 34;          // Sau do nho dan ~1.7 giay roi moi bien mat
        final int lingerTicks = holdAfterImpactTicks + shrinkTicks;
        final double staffLength = 22.0 * staffScale;

        final List<BlockDisplay> debrisList = new ArrayList<>();
        final List<Vector> debrisVel = new ArrayList<>();

        new BukkitRunnable() {
            int tick = 0;
            Location lockedTargetLoc = fallbackImpact.clone();
            Vector toTarget = new Vector(0, 0, 1);
            Vector3f hingeAxis = new Vector3f(1f, 0f, 0f);
            double horizDist = 16.0;
            boolean locked = false;
            boolean impacted = false;
            int afterImpactTicks = 0;

            @Override
            public void run() {
                if (!plugin.isEnabled()) {
                    cleanup();
                    cancel();
                    return;
                }

                tick++;

                // Giai doan 1: Gay xuat hien ngay duoi chan nguoi dung & lon dan len troi
                if (tick <= growTicks) {
                    double p = (double) tick / growTicks;
                    double ease = 1.0 - Math.pow(1.0 - p, 2.6);
                    float curScale = (float) (initialScale + (staffScale - initialScale) * ease);

                    if (designated != null && designated.isValid() && !designated.isDead()
                            && designated.getWorld().equals(world)) {
                        lockedTargetLoc = designated.getLocation().clone();
                    }

                    updateStaffPose(world, baseOrigin, staffBlocks, curScale, new Quaternionf());

                    double curHeight = 22.0 * curScale;
                    drawCircle(world, baseOrigin.clone().add(0, 0.15, 0), 1.4 + ease * 2.2, Particle.DUST,
                            new Particle.DustOptions(Color.fromRGB(250, 204, 21), 1.9f), 0.12);
                    double ringY = (tick * 0.55) % Math.max(2.0, curHeight);
                    drawCircle(world, baseOrigin.clone().add(0, ringY, 0), 1.8 * Math.max(0.5, curScale), Particle.END_ROD, null, 0.05);
                    drawCircle(world, lockedTargetLoc, damageRadius, Particle.DUST,
                            new Particle.DustOptions(Color.fromRGB(249, 115, 22), 1.8f), 0.18);
                    drawBeam(world, baseOrigin.clone().add(0, Math.min(curHeight, curHeight * 0.85), 0),
                            lockedTargetLoc.clone().add(0, 1.2, 0), Particle.DUST,
                            new Particle.DustOptions(Color.fromRGB(254, 240, 138), 1.2f), 1.1);

                    if (tick % 6 == 0) {
                        world.playSound(baseOrigin, Sound.ENTITY_WARDEN_HEARTBEAT, 1.0f, 0.8f + (float) p * 0.8f);
                    }
                    return;
                }

                // Chot vi tri muc tieu chi dinh & truc do khi vua dat trang thai hoan chinh
                if (!locked) {
                    locked = true;
                    if (designated != null && designated.isValid() && !designated.isDead()
                            && designated.getWorld().equals(world)) {
                        lockedTargetLoc = designated.getLocation().clone();
                    }
                    Vector diff = lockedTargetLoc.toVector().subtract(baseOrigin.toVector()).setY(0);
                    horizDist = diff.length();
                    if (horizDist < 0.1) {
                        diff = caster.getEyeLocation().getDirection().setY(0);
                        horizDist = 12.0;
                    }
                    toTarget = diff.normalize();
                    // Truc ban le vuong goc voi toTarget de xoay (0,1,0) do thang ve phia toTarget
                    hingeAxis = new Vector3f((float) toTarget.getZ(), 0f, (float) -toTarget.getX()).normalize();

                    spawnFlash(world, baseOrigin.clone().add(0, staffLength * 0.65, 0), 2, Color.fromRGB(254, 240, 138));
                    world.playSound(baseOrigin, Sound.ITEM_TRIDENT_THUNDER, 1.5f, 0.65f);
                    world.playSound(lockedTargetLoc, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.25f, 0.9f);
                }

                // Giai doan 2: Dung ngan nhip tai trang thai hoan chinh & rung nhe
                if (tick <= growTicks + holdTicks) {
                    float shake = (float) Math.sin(tick * 2.2) * 0.025f;
                    Quaternionf q = new Quaternionf().rotateAxis(shake, hingeAxis);
                    updateStaffPose(world, baseOrigin, staffBlocks, staffScale, q);
                    drawCircle(world, lockedTargetLoc, damageRadius, Particle.DUST,
                            new Particle.DustOptions(Color.fromRGB(239, 68, 68), 2.1f), 0.18);
                    drawBeam(world, baseOrigin.clone().add(0, staffLength * 0.95, 0),
                            lockedTargetLoc.clone().add(0, 1.2, 0), Particle.FLAME, null, 0.85);
                    if (tick == growTicks + holdTicks) {
                        world.playSound(baseOrigin, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.6f, 0.4f);
                        world.playSound(baseOrigin, Sound.ENTITY_BLAZE_SHOOT, 1.3f, 0.45f);
                    }
                    return;
                }

                // Giai doan 3: Do sap & dam thang xuong nguoi choi chi dinh
                if (!impacted) {
                    int fTick = tick - (growTicks + holdTicks);
                    double p = Math.min(1.0, (double) fTick / fallTicks);
                    double ease = p * p * p; // Roi gia toc cuc manh
                    float angle = (float) (ease * (Math.PI / 2.0 - 0.02));
                    Quaternionf rot = new Quaternionf().rotateAxis(angle, hingeAxis);

                    // Neu muc tieu xa hon chieu dai gay thi lao nhe toi de dau vang trung dich 100%
                    double extraSlide = Math.max(0.0, horizDist - (staffLength - 1.2)) * ease;
                    Location curPivot = baseOrigin.clone()
                            .add(toTarget.clone().multiply(extraSlide))
                            .add(0, 0.45 * ease * staffScale, 0);

                    updateStaffPose(world, curPivot, staffBlocks, staffScale, rot);

                    Vector3f tipLocal = new Vector3f(0f, (float) staffLength, 0f).rotate(rot);
                    Location tipLoc = curPivot.clone().add(tipLocal.x, tipLocal.y, tipLocal.z);
                    world.spawnParticle(Particle.FLAME, tipLoc, 28, 0.9, 0.9, 0.9, 0.1);
                    world.spawnParticle(Particle.LAVA, tipLoc, 10, 0.7, 0.7, 0.7, 0.0);

                    if (p >= 1.0) {
                        impacted = true;
                        triggerMassiveImpact(caster, world, lockedTargetLoc, toTarget, damageRadius, damage,
                                knockbackPower, slowTicks, debrisList, debrisVel, trackedDisplays);
                    }
                    return;
                }

                // Giai doan 4: Hieu ung du chan sau khi dap & don sach an toan
                afterImpactTicks++;
                if (afterImpactTicks <= 16) {
                    double prog = afterImpactTicks / 16.0;
                    double r1 = 1.4 + prog * (damageRadius * 2.1);
                    drawCircle(world, lockedTargetLoc, r1, Particle.DUST,
                            new Particle.DustOptions(Color.fromRGB(254, 240, 138), 2.5f), 0.22);
                    if (afterImpactTicks >= 2 && afterImpactTicks <= 14) {
                        double r2 = 1.0 + ((afterImpactTicks - 2) / 12.0) * (damageRadius * 1.75);
                        drawCircle(world, lockedTargetLoc, r2, Particle.DUST,
                                new Particle.DustOptions(Color.fromRGB(234, 88, 12), 2.4f), 0.45);
                        drawCircle(world, lockedTargetLoc, r2 * 0.82, Particle.FLAME, null, 0.3);
                    }
                }

                for (int i = 0; i < debrisList.size(); i++) {
                    BlockDisplay d = debrisList.get(i);
                    if (!d.isValid()) continue;
                    Vector v = debrisVel.get(i);
                    v.setY(v.getY() - 0.085);
                    Location next = d.getLocation().add(v);
                    if (next.getY() < lockedTargetLoc.getY()) {
                        next.setY(lockedTargetLoc.getY());
                        v.multiply(0.42);
                        v.setY(Math.abs(v.getY()) * 0.34);
                    }
                    d.teleport(next);
                    if (afterImpactTicks > holdAfterImpactTicks) {
                        float sp = Math.min(1f, (float) (afterImpactTicks - holdAfterImpactTicks) / shrinkTicks);
                        float ds = Math.max(0.02f, 0.5f * (1f - sp));
                        Transformation curT = d.getTransformation();
                        d.setInterpolationDuration(1);
                        d.setTransformation(new Transformation(
                                new Vector3f(-ds / 2f, -ds / 2f, -ds / 2f),
                                curT.getLeftRotation(),
                                new Vector3f(ds, ds, ds),
                                curT.getRightRotation()
                        ));
                    }
                }

                // Gay Te Thien 2 KHONG bien mat dot ngot -> nho dan roi moi tan bien
                if (afterImpactTicks > holdAfterImpactTicks) {
                    float sp = Math.min(1f, (float) (afterImpactTicks - holdAfterImpactTicks) / shrinkTicks);
                    float shrinkFactor = Math.max(0.02f, 1.0f - (sp * sp));
                    float curScale = staffScale * shrinkFactor;
                    double fullSlide = Math.max(0.0, horizDist - (staffLength - 1.2));
                    Location restPivot = baseOrigin.clone()
                            .add(toTarget.clone().multiply(fullSlide))
                            .add(0, 0.45 * staffScale * shrinkFactor, 0);
                    Quaternionf restRot = new Quaternionf().rotateAxis((float) (Math.PI / 2.0 - 0.02), hingeAxis);
                    updateStaffPose(world, restPivot, staffBlocks, curScale, restRot);
                    if (afterImpactTicks % 3 == 0) {
                        world.spawnParticle(
                                Particle.DUST,
                                lockedTargetLoc.clone().add(0, 0.5, 0),
                                6,
                                1.2 * shrinkFactor + 0.15,
                                0.35,
                                1.2 * shrinkFactor + 0.15,
                                0,
                                new Particle.DustOptions(Color.fromRGB(250, 204, 21), 1.4f)
                        );
                        world.spawnParticle(Particle.END_ROD, lockedTargetLoc.clone().add(0, 0.4, 0), 3, 0.6 * shrinkFactor + 0.1, 0.25, 0.6 * shrinkFactor + 0.1, 0.02);
                    }
                }

                if (afterImpactTicks >= lingerTicks) {
                    cleanup();
                    cancel();
                }
            }

            private void cleanup() {
                for (StaffBlock sb : staffBlocks) {
                    if (sb.display.isValid()) {
                        sb.display.remove();
                    }
                    trackedDisplays.remove(sb.display);
                }
                staffBlocks.clear();
                for (BlockDisplay d : debrisList) {
                    if (d.isValid()) {
                        d.remove();
                    }
                    trackedDisplays.remove(d);
                }
                debrisList.clear();
                debrisVel.clear();
            }
        }.runTaskTimer(plugin, 0L, 1L);

        return true;
    }

    private void updateStaffPose(
            World world,
            Location pivot,
            List<StaffBlock> blocks,
            float scale,
            Quaternionf rot
    ) {
        Vector3f tmp = new Vector3f();
        for (StaffBlock sb : blocks) {
            if (!sb.display.isValid()) continue;
            tmp.set(
                    (float) ((sb.dx - 1.0) * scale),
                    (float) (sb.dy * scale),
                    (float) ((sb.dz - 1.0) * scale)
            ).rotate(rot);
            sb.display.teleport(new Location(
                    world,
                    pivot.getX() + tmp.x,
                    pivot.getY() + tmp.y,
                    pivot.getZ() + tmp.z
            ));
            sb.display.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new Quaternionf(rot),
                    new Vector3f(scale, scale, scale),
                    new Quaternionf()
            ));
        }
    }

    private void triggerMassiveImpact(
            Player caster,
            World world,
            Location impactLoc,
            Vector dirFromCaster,
            double radius,
            double damage,
            double knockbackPower,
            int slowTicks,
            List<BlockDisplay> debrisList,
            List<Vector> debrisVel,
            List<Entity> trackedDisplays
    ) {
        world.playSound(impactLoc, Sound.ENTITY_GENERIC_EXPLODE, 2.2f, 0.5f);
        world.playSound(impactLoc, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.8f, 0.6f);
        world.playSound(impactLoc, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2.0f, 0.55f);
        world.playSound(impactLoc, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.8f, 0.65f);

        spawnFlash(world, impactLoc.clone().add(0, 1.2, 0), 3, Color.fromRGB(254, 240, 138));
        spawnFlash(world, impactLoc.clone().add(0, 2.2, 0), 2, Color.fromRGB(255, 255, 255));
        world.spawnParticle(Particle.EXPLOSION_EMITTER, impactLoc.clone().add(0, 0.8, 0), 5, 1.6, 0.5, 1.6, 0);
        world.spawnParticle(Particle.SONIC_BOOM, impactLoc.clone().add(0, 1.1, 0), 2, 0.4, 0.2, 0.4, 0);
        world.spawnParticle(Particle.FLAME, impactLoc.clone().add(0, 0.9, 0), 180, radius * 0.6, 1.6, radius * 0.6, 0.34);
        world.spawnParticle(Particle.LAVA, impactLoc.clone().add(0, 1.0, 0), 60, radius * 0.5, 1.1, radius * 0.5, 0.0);
        world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, impactLoc.clone().add(0, 1.3, 0), 42, radius * 0.55, 1.3, radius * 0.55, 0.08);

        BlockData[] debrisMats = new BlockData[] {
                Material.GOLD_BLOCK.createBlockData(),
                Material.STRIPPED_SPRUCE_LOG.createBlockData(),
                Material.MAGMA_BLOCK.createBlockData()
        };
        for (int i = 0; i < 18; i++) {
            double ang = (Math.PI * 2.0 * i) / 18.0 + (Math.random() - 0.5) * 0.25;
            double spd = 0.35 + Math.random() * 0.55;
            BlockData mat = debrisMats[i % debrisMats.length];
            float size = 0.4f + (float) Math.random() * 0.35f;
            BlockDisplay bd = world.spawn(impactLoc.clone().add(Math.cos(ang) * 0.6, 0.5, Math.sin(ang) * 0.6),
                    BlockDisplay.class, entity -> {
                        entity.setBlock(mat);
                        entity.setGlowing(true);
                        entity.setGlowColorOverride(Color.fromRGB(251, 146, 60));
                        entity.setBrightness(new Display.Brightness(15, 15));
                        entity.setTeleportDuration(1);
                        entity.setTransformation(new Transformation(
                                new Vector3f(0f, 0f, 0f),
                                new Quaternionf().rotateXYZ((float) Math.random(), (float) Math.random(), 0f),
                                new Vector3f(size, size, size),
                                new Quaternionf()
                        ));
                    });
            trackedDisplays.add(bd);
            debrisList.add(bd);
            debrisVel.add(new Vector(Math.cos(ang) * spd, 0.45 + Math.random() * 0.55, Math.sin(ang) * spd));
        }

        double radiusSq = radius * radius;
        for (Entity entity : world.getNearbyEntities(impactLoc, radius, radius + 3.0, radius)) {
            if (!(entity instanceof LivingEntity target)) continue;
            if (target.equals(caster) || !target.isValid() || target.isDead()) continue;
            if (target.getLocation().distanceSquared(impactLoc) > radiusSq + 1.5) continue;
            if (!protection.canDamageEntity(caster, target)) continue;

            target.damage(damage, caster);
            Vector push = target.getLocation().toVector().subtract(impactLoc.toVector()).setY(0);
            if (push.lengthSquared() < 0.01) push = dirFromCaster.clone();
            else push.normalize();
            target.setVelocity(push.multiply(knockbackPower).setY(0.75));
            if (slowTicks > 0) {
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, slowTicks, 2, false, true));
            }
        }
    }

    private LivingEntity findDesignatedTarget(Player caster, double range) {
        Location eye = caster.getEyeLocation();
        Vector look = eye.getDirection().normalize();

        LivingEntity aimedPlayer = null;
        double bestAimedPlayerDot = 0.90;
        LivingEntity nearestPlayer = null;
        double bestPlayerDist = Double.MAX_VALUE;

        LivingEntity aimedMob = null;
        double bestAimedMobDot = 0.90;
        LivingEntity nearestMob = null;
        double bestMobDist = Double.MAX_VALUE;

        for (Entity entity : caster.getNearbyEntities(range, range, range)) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (living.equals(caster) || !living.isValid() || living.isDead()) continue;
            if (!protection.canDamageEntity(caster, living)) continue;

            Vector to = living.getEyeLocation().toVector().subtract(eye.toVector());
            double distSq = to.lengthSquared();
            if (distSq > range * range || distSq < 0.01) continue;
            double dot = to.normalize().dot(look);

            if (living instanceof Player) {
                if (dot > bestAimedPlayerDot) {
                    bestAimedPlayerDot = dot;
                    aimedPlayer = living;
                }
                if (distSq < bestPlayerDist) {
                    bestPlayerDist = distSq;
                    nearestPlayer = living;
                }
            } else {
                if (dot > bestAimedMobDot) {
                    bestAimedMobDot = dot;
                    aimedMob = living;
                }
                if (distSq < bestMobDist) {
                    bestMobDist = distSq;
                    nearestMob = living;
                }
            }
        }

        if (aimedPlayer != null) return aimedPlayer;
        if (nearestPlayer != null) return nearestPlayer;
        if (aimedMob != null) return aimedMob;
        return nearestMob;
    }

    private void drawBeam(World world, Location from, Location to, Particle particle, Object data, double step) {
        Vector diff = to.toVector().subtract(from.toVector());
        double len = diff.length();
        if (len < 0.1) return;
        Vector dir = diff.normalize();
        for (double d = 0; d <= len; d += step) {
            Location pt = from.clone().add(dir.clone().multiply(d));
            if (data != null) {
                world.spawnParticle(particle, pt, 1, 0, 0, 0, 0, data);
            } else {
                world.spawnParticle(particle, pt, 1, 0, 0, 0, 0.01);
            }
        }
    }

    private void spawnFlash(World world, Location loc, int count, Color color) {
        if (Particle.FLASH.getDataType() == Color.class) {
            world.spawnParticle(Particle.FLASH, loc, count, 0.35, 0.35, 0.35, 0.0, color);
        } else {
            world.spawnParticle(Particle.END_ROD, loc, count * 6, 0.4, 0.4, 0.4, 0.15);
        }
    }

    private void drawCircle(World world, Location center, double radius, Particle particle, Object data, double yOffset) {
        int points = Math.max(20, (int) (radius * 7.5));
        for (int i = 0; i < points; i++) {
            double ang = (Math.PI * 2.0 * i) / points;
            double x = center.getX() + Math.cos(ang) * radius;
            double z = center.getZ() + Math.sin(ang) * radius;
            if (data != null) {
                world.spawnParticle(particle, x, center.getY() + yOffset, z, 1, 0, 0, 0, 0, data);
            } else {
                world.spawnParticle(particle, x, center.getY() + yOffset, z, 1, 0, 0, 0, 0.02);
            }
        }
    }
}
