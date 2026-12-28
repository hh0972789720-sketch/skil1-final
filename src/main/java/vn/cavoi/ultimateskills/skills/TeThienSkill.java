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
 * 6. Te Thien (Gay Nhu Y Kim Co Bong):
 * - Cau truc CHINH XAC 88 block:
 *   + 12 block GOLD_BLOCK o duoi (3x2x2)
 *   + 16x4 = 64 block STRIPPED_SPRUCE_LOG o giua (2x2x16)
 *   + 12 block GOLD_BLOCK o tren (3x2x2)
 * - Uu tien khoa nguoi choi gan nhat trong target-range (mac dinh 30 block),
 *   sau do quai/LivingEntity gan nhat, hoac vi tri dang nhin.
 * - Dam cheo & cam cheo (~37 do) vao muc tieu (khong roi thang dung tu tren troi),
 *   no bung song xung kich va manh vo vang/magma/van sam.
 */
public final class TeThienSkill {
    private static final SkillType TYPE = SkillType.TE_THIEN;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    private record StaffBlock(BlockDisplay display, double ox, double oy, double oz) {}

    public TeThienSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final double targetRange = config.getDouble(TYPE, "target-range", 30.0);
        final double damageRadius = config.getDouble(TYPE, "damage-radius", 6.0);
        final double starMult = config.getActiveStarMultiplier(caster.getUniqueId());
        final double damage = config.getDouble(TYPE, "damage", 22.0) * starMult;
        final double spawnHeight = config.getDouble(TYPE, "spawn-height", 28.0);
        final double fallSpeed = Math.max(8.0, config.getDouble(TYPE, "fall-speed", 42.0));
        final float staffScale = (float) Math.max(0.5, config.getDouble(TYPE, "staff-scale", 1.0));
        final double knockbackPower = config.getDouble(TYPE, "knockback-power", 1.1);
        final int slowTicks = Math.max(0, config.getInt(TYPE, "slow-ticks", 60));

        // Uu tien khoa Player gan nhat -> LivingEntity gan nhat -> block dang nhin
        LivingEntity lockedTarget = findNearestTarget(caster, targetRange);
        final Location impactLoc;
        if (lockedTarget != null) {
            impactLoc = lockedTarget.getLocation().clone();
        } else {
            var lookedBlock = caster.getTargetBlockExact((int) Math.ceil(targetRange));
            if (lookedBlock != null) {
                impactLoc = lookedBlock.getLocation().add(0.5, 1.0, 0.5);
            } else {
                Vector dir = caster.getEyeLocation().getDirection().normalize();
                impactLoc = caster.getEyeLocation().add(dir.multiply(Math.min(14.0, targetRange)));
                impactLoc.setY(Math.max(world.getMinHeight() + 1, world.getHighestBlockYAt(impactLoc) + 1.0));
            }
        }

        // Goc nghieng cheo ~37 do ngang tam nhin nguoi thi trien de than gay noi bat
        Vector toTarget = impactLoc.toVector().subtract(caster.getLocation().toVector());
        toTarget.setY(0);
        if (toTarget.lengthSquared() < 0.01) {
            toTarget = caster.getEyeLocation().getDirection().setY(0);
        }
        if (toTarget.lengthSquared() < 0.01) {
            toTarget = new Vector(0, 0, 1);
        }
        toTarget.normalize();
        // Rotate quanh truc ngang toTarget de gay nghieng sang ben dep mat
        final float tiltRad = (float) Math.toRadians(37.0);
        final Quaternionf staffQuat = new Quaternionf().rotateAxis(
                tiltRad,
                (float) toTarget.getX(),
                0f,
                (float) toTarget.getZ()
        );
        final Vector3f upRotated = new Vector3f(0f, 1f, 0f).rotate(staffQuat).normalize();
        final Vector axisDir = new Vector(upRotated.x, upRotated.y, upRotated.z);

        // Chôn nhẹ gốc nghiêng ~0.58 block xuống đất để đầu vàng cắm chắc chắn, không lơ lửng
        final Location plantPivot = impactLoc.clone().add(0, -0.58 * staffScale, 0);
        final double lungeDist = Math.max(12.0, spawnHeight * 0.72);
        final Location startPivot = plantPivot.clone().add(axisDir.clone().multiply(lungeDist));

        final BlockData goldData = Material.GOLD_BLOCK.createBlockData();
        final BlockData spruceData = Material.STRIPPED_SPRUCE_LOG.createBlockData();

        // Trieu hoi cay gay gom CHINH XAC: 12 GOLD duoi (3x2x2) + 16x4 (64) STRIPPED_SPRUCE giua + 12 GOLD tren (3x2x2) = 88 khoi
        final List<StaffBlock> staffBlocks = new ArrayList<>(88);
        for (int dy = 0; dy < 22; dy++) {
            final boolean isGoldCap = dy < 3 || dy >= 19;
            final BlockData data = isGoldCap ? goldData : spruceData;
            final Quaternionf blockRot = new Quaternionf(staffQuat);
            for (int dx = 0; dx < 2; dx++) {
                for (int dz = 0; dz < 2; dz++) {
                    Vector3f offset = new Vector3f(
                            (float) ((dx - 1.0) * staffScale),
                            (float) (dy * staffScale),
                            (float) ((dz - 1.0) * staffScale)
                    ).rotate(staffQuat);
                    final double ox = offset.x;
                    final double oy = offset.y;
                    final double oz = offset.z;
                    Location spawnPos = new Location(
                            world,
                            startPivot.getX() + ox,
                            startPivot.getY() + oy,
                            startPivot.getZ() + oz
                    );
                    BlockDisplay bd = world.spawn(spawnPos, BlockDisplay.class, entity -> {
                        entity.setBlock(data);
                        entity.setGlowing(isGoldCap);
                        if (isGoldCap) {
                            entity.setGlowColorOverride(Color.fromRGB(250, 204, 21));
                        }
                        entity.setBrightness(new Display.Brightness(15, 15));
                        entity.setTeleportDuration(1);
                        entity.setViewRange(2.5f);
                        entity.setTransformation(new Transformation(
                                new Vector3f(0f, 0f, 0f),
                                blockRot,
                                new Vector3f(staffScale, staffScale, staffScale),
                                new Quaternionf()
                        ));
                    });
                    trackedDisplays.add(bd);
                    staffBlocks.add(new StaffBlock(bd, ox, oy, oz));
                }
            }
        }

        world.playSound(impactLoc, Sound.ITEM_TRIDENT_THUNDER, 1.4f, 0.65f);
        world.playSound(caster.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 1.2f);

        final double speedPerTick = fallSpeed / 20.0;
        final int holdAfterImpactTicks = 28; // Giu gay cam nguyen ven ~1.4 giay
        final int shrinkTicks = 36;          // Sau do nho dan ~1.8 giay roi moi bien mat
        final int lingerTicks = holdAfterImpactTicks + shrinkTicks;

        // Danh sach manh vo no (BlockDisplay bay theo parabol, khong pha block map)
        final List<BlockDisplay> debrisList = new ArrayList<>();
        final List<Vector> debrisVel = new ArrayList<>();

        new BukkitRunnable() {
            double remainingDist = lungeDist;
            int waitTicks = 12; // Tu luc canh bao 0.6s
            int afterImpactTicks = 0;
            boolean impacted = false;

            @Override
            public void run() {
                if (!plugin.isEnabled()) {
                    cleanup();
                    cancel();
                    return;
                }

                // Giai doan 1: Vong canh bao vang + xoay lua duoi chan muc tieu
                if (waitTicks > 0) {
                    waitTicks--;
                    drawCircle(world, impactLoc, damageRadius, Particle.DUST,
                            new Particle.DustOptions(Color.fromRGB(250, 204, 21), 1.8f), 0.15);
                    drawCircle(world, impactLoc, damageRadius * 0.55, Particle.FLAME, null, 0.25);
                    if (waitTicks == 0) {
                        world.playSound(impactLoc, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.6f, 0.45f);
                        world.playSound(impactLoc, Sound.ENTITY_BLAZE_SHOOT, 1.2f, 0.5f);
                    }
                    return;
                }

                // Giai doan 2: Gay Te Thien dam cheo doc theo than gay vao mat dat
                if (!impacted) {
                    remainingDist -= speedPerTick;
                    if (remainingDist <= 0.0) {
                        remainingDist = 0.0;
                        impacted = true;
                    }

                    double px = plantPivot.getX() + axisDir.getX() * remainingDist;
                    double py = plantPivot.getY() + axisDir.getY() * remainingDist;
                    double pz = plantPivot.getZ() + axisDir.getZ() * remainingDist;

                    for (StaffBlock sb : staffBlocks) {
                        if (sb.display.isValid()) {
                            sb.display.teleport(new Location(world, px + sb.ox, py + sb.oy, pz + sb.oz));
                        }
                    }

                    world.spawnParticle(Particle.FLAME,
                            px + axisDir.getX() * 1.4,
                            Math.max(impactLoc.getY() + 0.2, py + axisDir.getY() * 1.4),
                            pz + axisDir.getZ() * 1.4,
                            24, 0.9, 1.0, 0.9, 0.08);
                    world.spawnParticle(Particle.LAVA,
                            px + axisDir.getX() * 1.0,
                            Math.max(impactLoc.getY() + 0.2, py + axisDir.getY() * 1.0),
                            pz + axisDir.getZ() * 1.0,
                            8, 0.7, 0.7, 0.7, 0.0);
                    world.spawnParticle(Particle.DUST,
                            px + axisDir.getX() * 1.8,
                            Math.max(impactLoc.getY() + 0.3, py + axisDir.getY() * 1.8),
                            pz + axisDir.getZ() * 1.8,
                            14, 0.9, 0.9, 0.9, 0.0,
                            new Particle.DustOptions(Color.fromRGB(250, 204, 21), 2.1f));

                    if (impacted) {
                        onImpact(caster, world, impactLoc, damageRadius, damage, knockbackPower, slowTicks,
                                debrisList, debrisVel, trackedDisplays);
                    }
                    return;
                }

                // Giai doan 3: Song xung kich lan toa lien tuc + manh vo bay & thu hoi
                afterImpactTicks++;

                // 3 song xung kich no bung trong 16 tick dau
                if (afterImpactTicks <= 16) {
                    double prog = afterImpactTicks / 16.0;
                    double r1 = 1.2 + prog * (damageRadius * 2.1);
                    drawCircle(world, impactLoc, r1, Particle.DUST,
                            new Particle.DustOptions(Color.fromRGB(254, 240, 138), 2.4f), 0.25);
                    if (afterImpactTicks >= 2 && afterImpactTicks <= 14) {
                        double r2 = 0.8 + ((afterImpactTicks - 2) / 12.0) * (damageRadius * 1.65);
                        drawCircle(world, impactLoc, r2, Particle.DUST,
                                new Particle.DustOptions(Color.fromRGB(249, 115, 22), 2.2f), 0.5);
                        drawCircle(world, impactLoc, r2 * 0.85, Particle.FLAME, null, 0.35);
                    }
                    // Cot lua & khoi bung len nhu vu no lon
                    if (afterImpactTicks <= 8) {
                        world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE,
                                impactLoc.getX(), impactLoc.getY() + afterImpactTicks * 0.9, impactLoc.getZ(),
                                8, 1.4, 0.7, 1.4, 0.03);
                        world.spawnParticle(Particle.FLAME,
                                impactLoc.getX(), impactLoc.getY() + afterImpactTicks * 1.1, impactLoc.getZ(),
                                18, 1.8, 1.0, 1.8, 0.14);
                    }
                }

                // Cap nhat vat ly cho manh vo no vang len troi
                for (int i = 0; i < debrisList.size(); i++) {
                    BlockDisplay d = debrisList.get(i);
                    if (!d.isValid()) continue;
                    Vector v = debrisVel.get(i);
                    v.setY(v.getY() - 0.085); // trong luc
                    Location next = d.getLocation().add(v);
                    if (next.getY() < impactLoc.getY()) {
                        next.setY(impactLoc.getY());
                        v.multiply(0.45);
                        v.setY(Math.abs(v.getY()) * 0.3);
                    }
                    d.teleport(next);
                    // Thu nho dan cac manh vo khi cay gay bat dau tan bien
                    if (afterImpactTicks > holdAfterImpactTicks) {
                        float sp = Math.min(1f, (float) (afterImpactTicks - holdAfterImpactTicks) / shrinkTicks);
                        float ds = Math.max(0.02f, 0.48f * (1f - sp));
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

                // Giai doan 4: Cay gay KHONG bien mat dot ngot -> NHO DAN ve goc roi moi bien mat
                if (afterImpactTicks > holdAfterImpactTicks) {
                    float sp = Math.min(1f, (float) (afterImpactTicks - holdAfterImpactTicks) / shrinkTicks);
                    float shrinkFactor = Math.max(0.02f, 1.0f - (sp * sp));
                    float blockScale = staffScale * shrinkFactor;
                    for (StaffBlock sb : staffBlocks) {
                        if (!sb.display.isValid()) continue;
                        sb.display.setInterpolationDuration(1);
                        sb.display.setInterpolationDelay(0);
                        sb.display.setTransformation(new Transformation(
                                new Vector3f(0f, 0f, 0f),
                                new Quaternionf(staffQuat),
                                new Vector3f(blockScale, blockScale, blockScale),
                                new Quaternionf()
                        ));
                        sb.display.teleport(new Location(
                                world,
                                plantPivot.getX() + sb.ox * shrinkFactor,
                                plantPivot.getY() + sb.oy * shrinkFactor,
                                plantPivot.getZ() + sb.oz * shrinkFactor
                        ));
                    }
                    if (afterImpactTicks % 3 == 0) {
                        world.spawnParticle(
                                Particle.DUST,
                                impactLoc.clone().add(0, 0.6 + 2.5 * shrinkFactor, 0),
                                6,
                                0.5 * shrinkFactor + 0.15,
                                1.2 * shrinkFactor + 0.15,
                                0.5 * shrinkFactor + 0.15,
                                0,
                                new Particle.DustOptions(Color.fromRGB(250, 204, 21), 1.4f)
                        );
                        world.spawnParticle(Particle.END_ROD, impactLoc.clone().add(0, 0.5, 0), 3, 0.4, 0.6 * shrinkFactor, 0.4, 0.03);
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

    private LivingEntity findNearestTarget(Player caster, double range) {
        LivingEntity nearestPlayer = null;
        double bestPlayerDist = Double.MAX_VALUE;
        LivingEntity nearestMob = null;
        double bestMobDist = Double.MAX_VALUE;
        Location origin = caster.getLocation();

        for (Entity entity : caster.getNearbyEntities(range, range, range)) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (living.equals(caster) || !living.isValid() || living.isDead()) continue;
            if (!protection.canDamageEntity(caster, living)) continue;

            double distSq = living.getLocation().distanceSquared(origin);
            if (living instanceof Player) {
                if (distSq < bestPlayerDist) {
                    bestPlayerDist = distSq;
                    nearestPlayer = living;
                }
            } else {
                if (distSq < bestMobDist) {
                    bestMobDist = distSq;
                    nearestMob = living;
                }
            }
        }
        return nearestPlayer != null ? nearestPlayer : nearestMob;
    }

    private void onImpact(
            Player caster,
            World world,
            Location impactLoc,
            double radius,
            double damage,
            double knockbackPower,
            int slowTicks,
            List<BlockDisplay> debrisList,
            List<Vector> debrisVel,
            List<Entity> trackedDisplays
    ) {
        // Am thanh bung no da lop cuc manh
        world.playSound(impactLoc, Sound.ENTITY_GENERIC_EXPLODE, 2.5f, 0.55f);
        world.playSound(impactLoc, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 1.15f);
        world.playSound(impactLoc, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 2.2f, 0.72f);
        world.playSound(impactLoc, Sound.BLOCK_ANVIL_LAND, 2.0f, 0.45f);
        world.playSound(impactLoc, Sound.ITEM_TRIDENT_THUNDER, 2.0f, 0.55f);
        world.playSound(impactLoc, Sound.ENTITY_WITHER_BREAK_BLOCK, 1.8f, 0.7f);

        // Anh chop vang trang (Paper 1.21.11 yeu cau Color data cho Particle.FLASH)
        spawnFlash(world, impactLoc.clone().add(0, 1.2, 0), 3, Color.fromRGB(254, 240, 138));
        spawnFlash(world, impactLoc.clone().add(0, 2.0, 0), 2, Color.fromRGB(255, 255, 255));

        // Cum vu no trung tam + 6 vu no ve tinh xung quanh
        world.spawnParticle(Particle.EXPLOSION_EMITTER, impactLoc.clone().add(0, 0.8, 0), 4, 0.9, 0.4, 0.9, 0);
        world.spawnParticle(Particle.SONIC_BOOM, impactLoc.clone().add(0, 1.4, 0), 3, 0.6, 0.4, 0.6, 0);
        for (int i = 0; i < 6; i++) {
            double ang = (Math.PI * 2 * i) / 6.0;
            Location subBlast = impactLoc.clone().add(
                    Math.cos(ang) * (radius * 0.6),
                    0.5,
                    Math.sin(ang) * (radius * 0.6)
            );
            world.spawnParticle(Particle.EXPLOSION_EMITTER, subBlast, 1, 0.2, 0.2, 0.2, 0);
        }

        // Mua lua, dung nham & bui vang go
        world.spawnParticle(Particle.FLAME, impactLoc.clone().add(0, 0.8, 0), 140, radius * 0.5, 1.0, radius * 0.5, 0.28);
        world.spawnParticle(Particle.LAVA, impactLoc.clone().add(0, 1.0, 0), 45, radius * 0.4, 0.8, radius * 0.4, 0.0);
        world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, impactLoc.clone().add(0, 1.2, 0), 35, radius * 0.45, 0.9, radius * 0.45, 0.06);
        world.spawnParticle(Particle.DUST, impactLoc.clone().add(0, 1.0, 0), 90, radius * 0.55, 0.9, radius * 0.55, 0,
                new Particle.DustOptions(Color.fromRGB(250, 204, 21), 2.5f));
        world.spawnParticle(Particle.DUST, impactLoc.clone().add(0, 0.9, 0), 70, radius * 0.5, 0.8, radius * 0.5, 0,
                new Particle.DustOptions(Color.fromRGB(249, 115, 22), 2.3f));
        world.spawnParticle(Particle.DUST, impactLoc.clone().add(0, 0.7, 0), 40, radius * 0.45, 0.6, radius * 0.45, 0,
                new Particle.DustOptions(Color.fromRGB(133, 77, 14), 2.1f));

        // 8 tia lua ban cheo ra ngoai tu mieng ho
        for (int i = 0; i < 8; i++) {
            double ang = (Math.PI * 2 * i) / 8.0;
            for (int step = 1; step <= 6; step++) {
                double d = step * (radius * 0.24);
                world.spawnParticle(Particle.FLAME,
                        impactLoc.getX() + Math.cos(ang) * d,
                        impactLoc.getY() + 0.3 + step * 0.55,
                        impactLoc.getZ() + Math.sin(ang) * d,
                        4, 0.12, 0.12, 0.12, 0.04);
            }
        }

        // 16 manh vo vang / magma / go van sam bay tung len troi (chi hieu ung, khong pha dia hinh)
        Material[] debrisMats = {
                Material.GOLD_BLOCK,
                Material.MAGMA_BLOCK,
                Material.STRIPPED_SPRUCE_LOG,
                Material.GLOWSTONE
        };
        for (int i = 0; i < 16; i++) {
            double ang = (Math.PI * 2 * i) / 16.0 + (Math.random() - 0.5) * 0.25;
            double hSpeed = 0.28 + Math.random() * 0.42;
            double vSpeed = 0.52 + Math.random() * 0.55;
            final BlockData matData = debrisMats[i % debrisMats.length].createBlockData();
            final float s = 0.38f + (float) (Math.random() * 0.34f);
            BlockDisplay debris = world.spawn(impactLoc.clone().add(0, 0.5, 0), BlockDisplay.class, entity -> {
                entity.setBlock(matData);
                entity.setGlowing(true);
                entity.setGlowColorOverride(Color.fromRGB(251, 146, 60));
                entity.setBrightness(new Display.Brightness(15, 15));
                entity.setTeleportDuration(1);
                entity.setTransformation(new Transformation(
                        new Vector3f(-s / 2f, -s / 2f, -s / 2f),
                        new Quaternionf().rotateXYZ((float) Math.random(), (float) Math.random(), (float) Math.random()),
                        new Vector3f(s, s, s),
                        new Quaternionf()
                ));
            });
            trackedDisplays.add(debris);
            debrisList.add(debris);
            debrisVel.add(new Vector(Math.cos(ang) * hSpeed, vSpeed, Math.sin(ang) * hSpeed));
        }

        double radiusSq = radius * radius;
        for (Entity entity : world.getNearbyEntities(impactLoc, radius, radius + 2.5, radius)) {
            if (!(entity instanceof LivingEntity target)) continue;
            if (target.equals(caster) || !target.isValid() || target.isDead()) continue;
            if (target.getLocation().distanceSquared(impactLoc) > radiusSq + 1.5) continue;
            if (!protection.canDamageEntity(caster, target)) continue;

            target.damage(damage, caster);
            Vector push = target.getLocation().toVector().subtract(impactLoc.toVector());
            push.setY(0);
            if (push.lengthSquared() < 0.01) {
                push = new Vector(0, 0, 1);
            } else {
                push.normalize();
            }
            push.multiply(knockbackPower * 1.35).setY(0.85);
            target.setVelocity(push);
            target.setFireTicks(Math.max(target.getFireTicks(), 40));

            if (slowTicks > 0) {
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, slowTicks, 2, false, true, true));
            }
        }
    }

    private void spawnFlash(World world, Location loc, int count, Color color) {
        if (Particle.FLASH.getDataType() == Color.class) {
            world.spawnParticle(Particle.FLASH, loc, count, 0.2, 0.2, 0.2, 0.0, color);
        } else {
            world.spawnParticle(Particle.FLASH, loc, count, 0.2, 0.2, 0.2, 0.0);
        }
    }

    private void drawCircle(
            World world,
            Location center,
            double radius,
            Particle particle,
            Particle.DustOptions options,
            double yOffset
    ) {
        int points = 32;
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2 * i) / points;
            double x = center.getX() + Math.cos(angle) * radius;
            double z = center.getZ() + Math.sin(angle) * radius;
            if (options != null) {
                world.spawnParticle(particle, x, center.getY() + yOffset, z, 1, 0, 0, 0, 0, options);
            } else {
                world.spawnParticle(particle, x, center.getY() + yOffset, z, 1, 0, 0, 0, 0.02);
            }
        }
    }
}
