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
 * 7. Thien Thach Gioi (Mua Thien Thach):
 * - Trieu hoi nhieu qua thien thach (mac dinh 6 qua, tuy chinh meteor-count: 3..12)
 *   ghep tu khoi MAGMA_BLOCK (19 block xoay cho qua thuong, 57 block cho qua cuoi khong lo).
 * - Lao cheo lien tiep tu tren troi xuong vung muc tieu voi vet lua & dung nham.
 * - Moi qua deu phat no, qua cuoi tao vu no nui lua khong lo (khong pha huy dia hinh).
 */
public final class ThienThachGioiSkill {
    private static final SkillType TYPE = SkillType.THIEN_THACH_GIOI;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    private record MeteorCube(BlockDisplay display, float lx, float ly, float lz) {}

    private static final class ActiveMeteor {
        final List<MeteorCube> cubes;
        final Location startCenter;
        final Location impactLoc;
        final Vector stepUnit;
        final double totalDist;
        final float scale;
        final boolean finale;
        double traveled = 0.0;
        float spinAngle;
        boolean exploded = false;

        ActiveMeteor(
                List<MeteorCube> cubes,
                Location startCenter,
                Location impactLoc,
                float scale,
                boolean finale,
                float spinAngle
        ) {
            this.cubes = cubes;
            this.startCenter = startCenter;
            this.impactLoc = impactLoc;
            Vector diff = impactLoc.toVector().subtract(startCenter.toVector());
            this.totalDist = diff.length();
            this.stepUnit = diff.normalize();
            this.scale = scale;
            this.finale = finale;
            this.spinAngle = spinAngle;
        }
    }

    public ThienThachGioiSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final double targetRange = config.getDouble(TYPE, "target-range", 32.0);
        final double damageRadius = config.getDouble(TYPE, "damage-radius", 8.0);
        final double starMult = config.getActiveStarMultiplier(caster.getUniqueId());
        final double damage = config.getDouble(TYPE, "damage", 26.0) * starMult;
        final double spawnHeight = config.getDouble(TYPE, "spawn-height", 30.0);
        final double fallSpeed = Math.max(8.0, config.getDouble(TYPE, "fall-speed", 38.0));
        final float meteorScale = (float) Math.max(0.5, config.getDouble(TYPE, "meteor-scale", 1.0));
        final int meteorCount = Math.max(3, Math.min(12, config.getInt(TYPE, "meteor-count", 6)));
        final int igniteTicks = Math.max(0, config.getInt(TYPE, "ignite-ticks", 80));

        // Uu tien khoa Player -> LivingEntity -> block dang nhin
        LivingEntity lockedTarget = findNearestTarget(caster, targetRange);
        final Location baseImpact;
        if (lockedTarget != null) {
            baseImpact = lockedTarget.getLocation().clone();
        } else {
            var lookedBlock = caster.getTargetBlockExact((int) Math.ceil(targetRange));
            if (lookedBlock != null) {
                baseImpact = lookedBlock.getLocation().add(0.5, 1.0, 0.5);
            } else {
                Vector dir = caster.getEyeLocation().getDirection().normalize();
                baseImpact = caster.getEyeLocation().add(dir.multiply(Math.min(16.0, targetRange)));
                baseImpact.setY(Math.max(world.getMinHeight() + 1, world.getHighestBlockYAt(baseImpact) + 1.0));
            }
        }

        // Huong bay cheo tu tren cao xuong vung muc tieu
        Vector horiz = baseImpact.toVector().subtract(caster.getLocation().toVector()).setY(0);
        if (horiz.lengthSquared() < 0.01) {
            horiz = new Vector(1, 0, 0);
        }
        horiz.normalize();
        final Vector sideDir = new Vector(-horiz.getZ(), 0, horiz.getX());
        final double speedPerTick = fallSpeed / 20.0;

        final Material meteorMat = config.getMaterial(TYPE, "meteor-block", Material.MAGMA_BLOCK);
        final BlockData magmaData = meteorMat.createBlockData();

        world.playSound(baseImpact, Sound.ENTITY_WITHER_SPAWN, 1.4f, 0.65f);
        world.playSound(baseImpact, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.2f, 0.85f);

        final List<ActiveMeteor> activeMeteors = new ArrayList<>();
        final List<BlockDisplay> debrisList = new ArrayList<>();
        final List<Vector> debrisVel = new ArrayList<>();
        final int spawnInterval = 5; // 1 qua moi 0.25 giay
        final int lingerTicks = 56;

        new BukkitRunnable() {
            int tick = 0;
            int spawned = 0;
            int finaleImpactTick = -1;

            @Override
            public void run() {
                if (!plugin.isEnabled()) {
                    cleanup();
                    cancel();
                    return;
                }

                tick++;

                // Vong canh bao dung nham trong suot qua trinh mua thien thach
                if (spawned < meteorCount && tick % 2 == 0) {
                    drawCircle(world, baseImpact, damageRadius, Particle.DUST,
                            new Particle.DustOptions(Color.fromRGB(249, 115, 22), 2.0f), 0.15);
                }

                // Trieu hoi lien tiep tung qua thien thach MAGMA_BLOCK
                if (spawned < meteorCount && (tick == 1 || (tick - 1) % spawnInterval == 0)) {
                    boolean isFinale = (spawned == meteorCount - 1);
                    double spread = isFinale ? 0.0 : damageRadius * 0.68;
                    double ang = Math.random() * Math.PI * 2;
                    double dist = isFinale ? 0.0 : (0.2 + Math.random() * 0.8) * spread;
                    Location target = (spawned == 0 || isFinale)
                            ? baseImpact.clone()
                            : baseImpact.clone().add(Math.cos(ang) * dist, 0, Math.sin(ang) * dist);
                    Location start = target.clone()
                            .add(sideDir.clone().multiply(spawnHeight * (isFinale ? 0.5 : 0.4 + Math.random() * 0.22)))
                            .add(0, spawnHeight + (isFinale ? 4.0 : Math.random() * 6.0), 0);

                    float scale = isFinale ? meteorScale : meteorScale * 0.68f;
                    int rSqLimit = isFinale ? 5 : 2;
                    List<MeteorCube> cubes = spawnMeteorCubes(world, start, magmaData, rSqLimit, scale, trackedDisplays);
                    activeMeteors.add(new ActiveMeteor(cubes, start, target, scale, isFinale, (float) (Math.random() * 6.28)));
                    world.playSound(start, Sound.ENTITY_BLAZE_SHOOT, 1.3f, isFinale ? 0.4f : 0.7f);
                    spawned++;
                }

                // Cap nhat chuyen dong cho tat ca qua thien thach dang roi
                for (ActiveMeteor m : activeMeteors) {
                    if (m.exploded) continue;
                    m.traveled += speedPerTick;
                    m.spinAngle += 0.24f;
                    if (m.traveled >= m.totalDist) {
                        m.traveled = m.totalDist;
                        m.exploded = true;
                    }
                    Location cur = m.startCenter.clone().add(m.stepUnit.clone().multiply(m.traveled));
                    updateMeteor(world, m, cur);

                    world.spawnParticle(Particle.FLAME, cur, m.finale ? 36 : 16,
                            m.finale ? 1.5 : 0.85, m.finale ? 1.5 : 0.85, m.finale ? 1.5 : 0.85, 0.12);
                    world.spawnParticle(Particle.LAVA, cur, m.finale ? 12 : 5, 0.9, 0.9, 0.9, 0.0);
                    world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, cur, m.finale ? 8 : 3, 1.0, 1.0, 1.0, 0.03);

                    if (m.exploded) {
                        removeMeteorCubes(m, trackedDisplays);
                        if (m.finale) {
                            finaleImpactTick = tick;
                            triggerExplosion(caster, world, m.impactLoc, damageRadius, damage, igniteTicks,
                                    debrisList, debrisVel, trackedDisplays);
                        } else {
                            triggerMiniExplosion(caster, world, m.impactLoc, Math.max(3.5, damageRadius * 0.52),
                                    damage * 0.55, igniteTicks);
                        }
                    }
                }

                // Song xung kich & cot khoi sau qua thien thach cuoi cung
                if (finaleImpactTick > 0) {
                    int after = tick - finaleImpactTick;
                    if (after <= 18) {
                        double prog = after / 18.0;
                        double r1 = 1.4 + prog * (damageRadius * 2.0);
                        drawCircle(world, baseImpact, r1, Particle.DUST,
                                new Particle.DustOptions(Color.fromRGB(254, 240, 138), 2.5f), 0.22);
                        if (after >= 2 && after <= 16) {
                            double r2 = 1.0 + ((after - 2) / 14.0) * (damageRadius * 1.65);
                            drawCircle(world, baseImpact, r2, Particle.DUST,
                                    new Particle.DustOptions(Color.fromRGB(234, 88, 12), 2.4f), 0.48);
                            drawCircle(world, baseImpact, r2 * 0.85, Particle.FLAME, null, 0.35);
                        }
                        if (after <= 10) {
                            world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE,
                                    baseImpact.getX(), baseImpact.getY() + after * 1.05, baseImpact.getZ(),
                                    12, 1.8, 0.8, 1.8, 0.04);
                            world.spawnParticle(Particle.FLAME,
                                    baseImpact.getX(), baseImpact.getY() + after * 1.2, baseImpact.getZ(),
                                    24, 2.2, 1.1, 2.2, 0.16);
                        }
                    }

                    for (int i = 0; i < debrisList.size(); i++) {
                        BlockDisplay d = debrisList.get(i);
                        if (!d.isValid()) continue;
                        Vector v = debrisVel.get(i);
                        v.setY(v.getY() - 0.082);
                        Location next = d.getLocation().add(v);
                        if (next.getY() < baseImpact.getY()) {
                            next.setY(baseImpact.getY());
                            v.multiply(0.45);
                            v.setY(Math.abs(v.getY()) * 0.32);
                        }
                        d.teleport(next);
                    }

                    if (after >= lingerTicks) {
                        cleanup();
                        cancel();
                    }
                }
            }

            private void cleanup() {
                for (ActiveMeteor m : activeMeteors) {
                    removeMeteorCubes(m, trackedDisplays);
                }
                activeMeteors.clear();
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

    private List<MeteorCube> spawnMeteorCubes(
            World world,
            Location center,
            BlockData magmaData,
            int rSqLimit,
            float scale,
            List<Entity> trackedDisplays
    ) {
        int lim = rSqLimit >= 5 ? 2 : 1;
        List<MeteorCube> cubes = new ArrayList<>();
        for (int dx = -lim; dx <= lim; dx++) {
            for (int dy = -lim; dy <= lim; dy++) {
                for (int dz = -lim; dz <= lim; dz++) {
                    if (dx * dx + dy * dy + dz * dz > rSqLimit) continue;
                    final float lx = (dx - 0.5f) * scale;
                    final float ly = (dy - 0.5f) * scale;
                    final float lz = (dz - 0.5f) * scale;
                    BlockDisplay bd = world.spawn(center.clone().add(lx, ly, lz), BlockDisplay.class, entity -> {
                        entity.setBlock(magmaData);
                        entity.setGlowing(true);
                        entity.setGlowColorOverride(Color.fromRGB(249, 115, 22));
                        entity.setBrightness(new Display.Brightness(15, 15));
                        entity.setTeleportDuration(1);
                        entity.setViewRange(3.0f);
                        entity.setTransformation(new Transformation(
                                new Vector3f(0f, 0f, 0f),
                                new Quaternionf(),
                                new Vector3f(scale, scale, scale),
                                new Quaternionf()
                        ));
                    });
                    trackedDisplays.add(bd);
                    cubes.add(new MeteorCube(bd, lx, ly, lz));
                }
            }
        }
        return cubes;
    }

    private void updateMeteor(World world, ActiveMeteor m, Location center) {
        Quaternionf rot = new Quaternionf().rotateXYZ(m.spinAngle * 0.8f, m.spinAngle, m.spinAngle * 0.45f);
        Vector3f tmp = new Vector3f();
        for (MeteorCube mc : m.cubes) {
            if (!mc.display.isValid()) continue;
            tmp.set(mc.lx, mc.ly, mc.lz).rotate(rot);
            mc.display.teleport(new Location(
                    world,
                    center.getX() + tmp.x,
                    center.getY() + tmp.y,
                    center.getZ() + tmp.z
            ));
            mc.display.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new Quaternionf(rot),
                    new Vector3f(m.scale, m.scale, m.scale),
                    new Quaternionf()
            ));
        }
    }

    private void removeMeteorCubes(ActiveMeteor m, List<Entity> trackedDisplays) {
        for (MeteorCube mc : m.cubes) {
            if (mc.display.isValid()) {
                mc.display.remove();
            }
            trackedDisplays.remove(mc.display);
        }
        m.cubes.clear();
    }

    private void triggerMiniExplosion(
            Player caster,
            World world,
            Location loc,
            double radius,
            double damage,
            int igniteTicks
    ) {
        world.playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 1.7f, 0.85f);
        world.playSound(loc, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 1.3f, 1.1f);
        spawnFlash(world, loc.clone().add(0, 0.8, 0), 1, Color.fromRGB(251, 146, 60));
        world.spawnParticle(Particle.EXPLOSION_EMITTER, loc.clone().add(0, 0.5, 0), 1, 0.4, 0.2, 0.4, 0);
        world.spawnParticle(Particle.FLAME, loc.clone().add(0, 0.7, 0), 55, radius * 0.45, 0.7, radius * 0.45, 0.22);
        world.spawnParticle(Particle.LAVA, loc.clone().add(0, 0.8, 0), 18, radius * 0.35, 0.5, radius * 0.35, 0.0);
        drawCircle(world, loc, radius, Particle.DUST,
                new Particle.DustOptions(Color.fromRGB(249, 115, 22), 2.0f), 0.2);

        double radiusSq = radius * radius;
        for (Entity entity : world.getNearbyEntities(loc, radius, radius + 2.0, radius)) {
            if (!(entity instanceof LivingEntity target)) continue;
            if (target.equals(caster) || !target.isValid() || target.isDead()) continue;
            if (target.getLocation().distanceSquared(loc) > radiusSq + 1.0) continue;
            if (!protection.canDamageEntity(caster, target)) continue;

            target.damage(damage, caster);
            Vector push = target.getLocation().toVector().subtract(loc.toVector()).setY(0);
            if (push.lengthSquared() < 0.01) push = new Vector(0, 0, 1);
            else push.normalize();
            target.setVelocity(push.multiply(0.95).setY(0.55));
            if (igniteTicks > 0) {
                target.setFireTicks(Math.max(target.getFireTicks(), igniteTicks / 2));
            }
        }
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

    private void triggerExplosion(
            Player caster,
            World world,
            Location impactLoc,
            double radius,
            double damage,
            int igniteTicks,
            List<BlockDisplay> debrisList,
            List<Vector> debrisVel,
            List<Entity> trackedDisplays
    ) {
        world.playSound(impactLoc, Sound.ENTITY_GENERIC_EXPLODE, 2.8f, 0.5f);
        world.playSound(impactLoc, Sound.ENTITY_GENERIC_EXPLODE, 2.2f, 1.05f);
        world.playSound(impactLoc, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 2.4f, 0.65f);
        world.playSound(impactLoc, Sound.BLOCK_LAVA_EXTINGUISH, 1.8f, 0.7f);
        world.playSound(impactLoc, Sound.ENTITY_WITHER_BREAK_BLOCK, 2.0f, 0.6f);

        spawnFlash(world, impactLoc.clone().add(0, 1.4, 0), 3, Color.fromRGB(254, 240, 138));
        spawnFlash(world, impactLoc.clone().add(0, 2.4, 0), 2, Color.fromRGB(255, 255, 255));

        world.spawnParticle(Particle.EXPLOSION_EMITTER, impactLoc.clone().add(0, 0.8, 0), 5, 1.2, 0.5, 1.2, 0);
        world.spawnParticle(Particle.SONIC_BOOM, impactLoc.clone().add(0, 1.6, 0), 3, 0.8, 0.5, 0.8, 0);
        for (int i = 0; i < 8; i++) {
            double ang = (Math.PI * 2 * i) / 8.0;
            Location sub = impactLoc.clone().add(Math.cos(ang) * (radius * 0.62), 0.6, Math.sin(ang) * (radius * 0.62));
            world.spawnParticle(Particle.EXPLOSION_EMITTER, sub, 1, 0.25, 0.2, 0.25, 0);
        }

        world.spawnParticle(Particle.FLAME, impactLoc.clone().add(0, 1.0, 0), 180, radius * 0.55, 1.2, radius * 0.55, 0.32);
        world.spawnParticle(Particle.LAVA, impactLoc.clone().add(0, 1.2, 0), 60, radius * 0.45, 1.0, radius * 0.45, 0.0);
        world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, impactLoc.clone().add(0, 1.4, 0), 45, radius * 0.5, 1.0, radius * 0.5, 0.07);
        world.spawnParticle(Particle.DUST, impactLoc.clone().add(0, 1.0, 0), 100, radius * 0.6, 1.0, radius * 0.6, 0,
                new Particle.DustOptions(Color.fromRGB(249, 115, 22), 2.6f));
        world.spawnParticle(Particle.DUST, impactLoc.clone().add(0, 0.9, 0), 80, radius * 0.55, 0.8, radius * 0.55, 0,
                new Particle.DustOptions(Color.fromRGB(220, 38, 38), 2.4f));

        // 20 manh vo magma / netherrack / obsidian / glowstone bay tung len troi
        Material[] mats = {
                Material.MAGMA_BLOCK,
                Material.NETHERRACK,
                Material.OBSIDIAN,
                Material.GLOWSTONE
        };
        for (int i = 0; i < 20; i++) {
            double ang = (Math.PI * 2 * i) / 20.0 + (Math.random() - 0.5) * 0.25;
            double hSpeed = 0.3 + Math.random() * 0.48;
            double vSpeed = 0.58 + Math.random() * 0.58;
            final BlockData data = mats[i % mats.length].createBlockData();
            final float s = 0.42f + (float) (Math.random() * 0.38f);
            BlockDisplay debris = world.spawn(impactLoc.clone().add(0, 0.6, 0), BlockDisplay.class, entity -> {
                entity.setBlock(data);
                entity.setGlowing(true);
                entity.setGlowColorOverride(Color.fromRGB(234, 88, 12));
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
        for (Entity entity : world.getNearbyEntities(impactLoc, radius, radius + 3.0, radius)) {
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
            push.multiply(1.6).setY(0.95);
            target.setVelocity(push);

            if (igniteTicks > 0) {
                target.setFireTicks(Math.max(target.getFireTicks(), igniteTicks));
            }
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1, false, true, true));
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
