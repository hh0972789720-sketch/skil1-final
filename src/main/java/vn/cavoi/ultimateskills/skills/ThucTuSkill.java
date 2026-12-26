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
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 3. Thuc Tu:
 * - Redstone & Lapis xuat hien sau nguoi choi va tien lai gan nhau.
 * - 4 khoi thach anh tim tu nang luong phia truoc, kinh tim bao quanh.
 * - Sau 3 giay ban ra QUA CAU NANG LUONG TIM (khong phai tia sang) bay xa 30 block (vung tac dong 8x8 block).
 * - Khong ai co the pha block khi ky nang dang kich hoat.
 */
public final class ThucTuSkill {
    private static final SkillType TYPE = SkillType.THUC_TU;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public ThucTuSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        World world = caster.getWorld();
        double chargeSeconds = config.getDouble(TYPE, "charge-seconds", 3.0);
        double orbRange = config.getDouble(TYPE, "beam-range", 30.0);
        double orbSpeed = Math.max(0.5, config.getDouble(TYPE, "orb-speed", 3.6));
        double impactSize = config.getDouble(TYPE, "impact-size", 8.0);
        int amethystCount = Math.max(4, config.getInt(TYPE, "amethyst-count", 4));
        double damage = config.getDouble(TYPE, "damage", 24.0);
        double knockback = config.getDouble(TYPE, "knockback-strength", 1.8);
        double density = config.getDouble(TYPE, "particle-density", 1.3);
        float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        int travelTicks = Math.max(10, (int) Math.ceil(orbRange / orbSpeed));
        double shieldRadius = config.getDouble(TYPE, "unbreakable-shield-radius", 10.0);
        long shieldDurationMs = (long) ((chargeSeconds * 1000.0) + (travelTicks * 50.0) + 1500.0);

        // Dang ky khu vuc bat kha xam pham (khong ai pha duoc block khi Thuc Tu dang kich hoat)
        UUID shieldToken = protection.registerProtectedSphere(
                caster.getLocation(),
                shieldRadius,
                shieldDurationMs
        );

        List<BlockDisplay> displays = new ArrayList<>();

        BlockDisplay redstoneDisplay = spawnBlockDisplay(world, caster.getLocation(), Material.REDSTONE_BLOCK, 0.85f);
        BlockDisplay lapisDisplay = spawnBlockDisplay(world, caster.getLocation(), Material.LAPIS_BLOCK, 0.85f);
        BlockDisplay purpleGlassOuter = spawnBlockDisplay(world, caster.getLocation(), Material.PURPLE_STAINED_GLASS, 1.95f);
        BlockDisplay magentaGlassInner = spawnBlockDisplay(world, caster.getLocation(), Material.MAGENTA_STAINED_GLASS, 1.45f);
        displays.add(redstoneDisplay);
        displays.add(lapisDisplay);
        displays.add(purpleGlassOuter);
        displays.add(magentaGlassInner);

        List<BlockDisplay> amethystDisplays = new ArrayList<>(amethystCount);
        for (int i = 0; i < amethystCount; i++) {
            BlockDisplay amethyst = spawnBlockDisplay(world, caster.getLocation(), Material.AMETHYST_BLOCK, 0.55f);
            amethystDisplays.add(amethyst);
            displays.add(amethyst);
        }
        trackedDisplays.addAll(displays);

        int chargeTicks = Math.max(20, (int) (chargeSeconds * 20));
        Particle.DustOptions redDust = new Particle.DustOptions(Color.fromRGB(239, 68, 68), 1.3f);
        Particle.DustOptions blueDust = new Particle.DustOptions(Color.fromRGB(59, 130, 246), 1.3f);
        Particle.DustOptions purpleDust = new Particle.DustOptions(Color.fromRGB(168, 85, 247), 1.9f);
        Particle.DustOptions coreDust = new Particle.DustOptions(Color.fromRGB(245, 208, 254), 2.1f);

        world.playSound(caster.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, volume, 1.25f);

        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                if (!caster.isOnline() || caster.isDead()) {
                    cleanupAll();
                    cancel();
                    return;
                }

                tick++;
                double progress = Math.min(1.0, (double) tick / chargeTicks);

                Location eye = caster.getEyeLocation();
                Vector forward = eye.getDirection().normalize();
                Vector right = forward.clone().crossProduct(new Vector(0, 1, 0)).normalize();
                if (right.lengthSquared() < 0.01) {
                    right = new Vector(1, 0, 0);
                }
                Vector up = right.clone().crossProduct(forward).normalize();

                Location backCenter = eye.clone().add(forward.clone().multiply(-1.7)).add(0, -0.15, 0);
                double lateralOffset = (1.0 - progress) * 2.1;
                Location redLoc = backCenter.clone().add(right.clone().multiply(-lateralOffset));
                Location lapisLoc = backCenter.clone().add(right.clone().multiply(lateralOffset));

                redstoneDisplay.teleport(redLoc);
                lapisDisplay.teleport(lapisLoc);
                world.spawnParticle(Particle.DUST, redLoc, 2, 0.15, 0.15, 0.15, redDust);
                world.spawnParticle(Particle.DUST, lapisLoc, 2, 0.15, 0.15, 0.15, blueDust);

                Location frontCore = eye.clone().add(forward.clone().multiply(2.8));
                float shellScale = (float) (1.2 + progress * 1.35);
                purpleGlassOuter.setTransformation(new Transformation(
                        new Vector3f(-shellScale / 2f, -shellScale / 2f, -shellScale / 2f),
                        new AxisAngle4f((float) (tick * 0.12), 1f, 1f, 0f),
                        new Vector3f(shellScale, shellScale, shellScale),
                        new AxisAngle4f(0f, 0f, 1f, 0f)
                ));
                purpleGlassOuter.teleport(frontCore);

                float innerScale = shellScale * 0.76f;
                magentaGlassInner.setTransformation(new Transformation(
                        new Vector3f(-innerScale / 2f, -innerScale / 2f, -innerScale / 2f),
                        new AxisAngle4f((float) (-tick * 0.18), 0f, 1f, 1f),
                        new Vector3f(innerScale, innerScale, innerScale),
                        new AxisAngle4f(0f, 0f, 1f, 0f)
                ));
                magentaGlassInner.teleport(frontCore);

                double orbitR = 1.65 - progress * 0.9;
                for (int i = 0; i < amethystDisplays.size(); i++) {
                    double angle = (Math.PI * 2.0 * i) / amethystDisplays.size() + tick * 0.22;
                    Location aLoc = frontCore.clone()
                            .add(right.clone().multiply(Math.cos(angle) * orbitR))
                            .add(up.clone().multiply(Math.sin(angle) * orbitR));
                    amethystDisplays.get(i).teleport(aLoc);
                    if (tick % 2 == 0) {
                        world.spawnParticle(Particle.DUST, aLoc, 1, 0.1, 0.1, 0.1, purpleDust);
                    }
                }

                if (tick % 10 == 0) {
                    world.playSound(frontCore, Sound.BLOCK_AMETHYST_BLOCK_CHIME, volume, 0.7f + (float) progress * 0.9f);
                }

                if (tick >= chargeTicks) {
                    // Go bo Redstone, Lapis va cac khoi thach anh ve tinh de hop nhat thanh qua cau nang luong
                    removeDisplay(redstoneDisplay);
                    removeDisplay(lapisDisplay);
                    for (BlockDisplay am : amethystDisplays) {
                        removeDisplay(am);
                    }
                    // Phong qua cau nang luong tim bay ve phia truoc
                    launchEnergyOrb(
                            world,
                            caster,
                            frontCore,
                            forward,
                            orbRange,
                            orbSpeed,
                            impactSize,
                            damage,
                            knockback,
                            density,
                            volume,
                            purpleDust,
                            coreDust,
                            purpleGlassOuter,
                            magentaGlassInner,
                            shieldToken,
                            trackedDisplays
                    );
                    cancel();
                }
            }

            private void removeDisplay(BlockDisplay bd) {
                if (bd.isValid()) {
                    bd.remove();
                }
                trackedDisplays.remove(bd);
            }

            private void cleanupAll() {
                protection.unregisterProtectedSphere(shieldToken);
                for (BlockDisplay bd : displays) {
                    removeDisplay(bd);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private void launchEnergyOrb(
            World world,
            Player caster,
            Location origin,
            Vector dir,
            double range,
            double orbSpeed,
            double impactSize,
            double damage,
            double knockback,
            double density,
            float volume,
            Particle.DustOptions purpleDust,
            Particle.DustOptions coreDust,
            BlockDisplay purpleGlassOuter,
            BlockDisplay magentaGlassInner,
            UUID casterShieldToken,
            List<Entity> trackedDisplays
    ) {
        double halfImpact = impactSize / 2.0;
        double visualOrbRadius = Math.max(1.6, Math.min(3.2, halfImpact * 0.55));
        Set<UUID> hitEntities = new HashSet<>();
        Vector normalizedDir = dir.clone().normalize();
        Location orbCenter = origin.clone();

        // Lop loi tim sang ben trong qua cau
        BlockDisplay coreBlock = spawnBlockDisplay(world, orbCenter, Material.AMETHYST_BLOCK, (float) (visualOrbRadius * 0.72));
        BlockDisplay haloGlass = spawnBlockDisplay(world, orbCenter, Material.PURPLE_STAINED_GLASS, (float) (visualOrbRadius * 1.45));
        trackedDisplays.add(coreBlock);
        trackedDisplays.add(haloGlass);

        // Vung bao ve theo duong bay qua cau (khong ai pha duoc block quanh qua cau)
        UUID flightShieldToken = protection.registerProtectedSphere(
                origin.clone().add(normalizedDir.clone().multiply(range * 0.5)),
                Math.max(10.0, range * 0.5 + halfImpact + 2.0),
                (long) (Math.ceil(range / orbSpeed) * 50L + 1500L)
        );

        world.playSound(origin, Sound.ENTITY_WARDEN_SONIC_BOOM, volume, 0.85f);
        world.playSound(origin, Sound.ENTITY_GENERIC_EXPLODE, volume * 0.85f, 1.15f);

        new BukkitRunnable() {
            double traveled = 0.0;
            int flyTick = 0;

            @Override
            public void run() {
                if (!caster.isOnline() || caster.isDead()) {
                    finishOrb(false);
                    return;
                }

                flyTick++;
                double stepDist = Math.min(orbSpeed, Math.max(0.1, range - traveled));
                int subSteps = Math.max(1, (int) Math.ceil(stepDist / 1.2));
                double subLen = stepDist / subSteps;

                for (int s = 0; s < subSteps; s++) {
                    traveled += subLen;
                    orbCenter.add(normalizedDir.clone().multiply(subLen));

                    if (!protection.canUseSkillAt(caster, orbCenter)) {
                        finishOrb(true);
                        return;
                    }

                    // Vet hat nhe doc theo duong bay sieu nhanh
                    world.spawnParticle(
                            Particle.DRAGON_BREATH,
                            orbCenter,
                            Math.max(2, (int) (3 * density)),
                            visualOrbRadius * 0.45,
                            visualOrbRadius * 0.45,
                            visualOrbRadius * 0.45,
                            0.02
                    );

                    // Gay sat thuong va day lui moi ke dich cham vao vung qua cau (khong bi xuyen qua o toc do cao)
                    for (Entity entity : world.getNearbyEntities(orbCenter, halfImpact, halfImpact, halfImpact)) {
                        if (!(entity instanceof LivingEntity living)) continue;
                        if (hitEntities.contains(living.getUniqueId())) continue;
                        if (!protection.canDamageEntity(caster, living)) continue;

                        hitEntities.add(living.getUniqueId());
                        living.damage(damage, caster);
                        living.setVelocity(normalizedDir.clone().multiply(knockback).setY(0.5));
                    }
                }

                // Xoay cuc nhanh va nhip dap cho 4 lop khoi tao thanh qua cau nang luong khong lo
                float pulse = 1.0f + (float) Math.sin(flyTick * 1.1) * 0.1f;
                float outerScale = (float) (visualOrbRadius * 1.55) * pulse;
                float midScale = (float) (visualOrbRadius * 1.15) * pulse;
                float innerScale = (float) (visualOrbRadius * 0.75) * pulse;
                float haloScale = (float) (visualOrbRadius * 1.85) * pulse;

                purpleGlassOuter.setTransformation(new Transformation(
                        new Vector3f(-outerScale / 2f, -outerScale / 2f, -outerScale / 2f),
                        new AxisAngle4f(flyTick * 0.52f, 1f, 0.7f, 0.2f),
                        new Vector3f(outerScale, outerScale, outerScale),
                        new AxisAngle4f(0f, 0f, 1f, 0f)
                ));
                magentaGlassInner.setTransformation(new Transformation(
                        new Vector3f(-midScale / 2f, -midScale / 2f, -midScale / 2f),
                        new AxisAngle4f(-flyTick * 0.65f, 0.2f, 1f, 0.8f),
                        new Vector3f(midScale, midScale, midScale),
                        new AxisAngle4f(0f, 0f, 1f, 0f)
                ));
                coreBlock.setTransformation(new Transformation(
                        new Vector3f(-innerScale / 2f, -innerScale / 2f, -innerScale / 2f),
                        new AxisAngle4f(flyTick * 0.8f, 0.5f, 0.5f, 1f),
                        new Vector3f(innerScale, innerScale, innerScale),
                        new AxisAngle4f(0f, 0f, 1f, 0f)
                ));
                haloGlass.setTransformation(new Transformation(
                        new Vector3f(-haloScale / 2f, -haloScale / 2f, -haloScale / 2f),
                        new AxisAngle4f(-flyTick * 0.35f, 0.8f, 0.3f, 0.9f),
                        new Vector3f(haloScale, haloScale, haloScale),
                        new AxisAngle4f(0f, 0f, 1f, 0f)
                ));

                purpleGlassOuter.teleport(orbCenter);
                magentaGlassInner.teleport(orbCenter);
                coreBlock.teleport(orbCenter);
                haloGlass.teleport(orbCenter);

                // Vo hat hinh qua cau (Fibonacci sphere) bao quanh qua cau dang bay
                spawnParticleSphere(world, orbCenter, visualOrbRadius * 1.15, Math.max(12, (int) (18 * density)), purpleDust, coreDust);
                world.spawnParticle(
                        Particle.REVERSE_PORTAL,
                        orbCenter,
                        Math.max(5, (int) (9 * density)),
                        visualOrbRadius * 0.65,
                        visualOrbRadius * 0.65,
                        visualOrbRadius * 0.65,
                        0.06
                );

                if (traveled >= range) {
                    finishOrb(true);
                }
            }

            private void finishOrb(boolean explode) {
                if (explode) {
                    world.playSound(orbCenter, Sound.ENTITY_GENERIC_EXPLODE, volume * 1.15f, 0.72f);
                    world.spawnParticle(Particle.EXPLOSION_EMITTER, orbCenter, 1, 0, 0, 0, 0);
                    spawnParticleSphere(world, orbCenter, halfImpact * 0.9, Math.max(24, (int) (36 * density)), purpleDust, coreDust);
                    world.spawnParticle(
                            Particle.DRAGON_BREATH,
                            orbCenter,
                            Math.max(18, (int) (28 * density)),
                            halfImpact * 0.5,
                            halfImpact * 0.5,
                            halfImpact * 0.5,
                            0.12
                    );
                }

                protection.unregisterProtectedSphere(casterShieldToken);
                protection.unregisterProtectedSphere(flightShieldToken);

                removeEntity(purpleGlassOuter);
                removeEntity(magentaGlassInner);
                removeEntity(coreBlock);
                removeEntity(haloGlass);
                cancel();
            }

            private void removeEntity(BlockDisplay bd) {
                if (bd.isValid()) {
                    bd.remove();
                }
                trackedDisplays.remove(bd);
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void spawnParticleSphere(
            World world,
            Location center,
            double radius,
            int points,
            Particle.DustOptions outerDust,
            Particle.DustOptions coreDust
    ) {
        double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));
        for (int i = 0; i < points; i++) {
            double y = 1.0 - (i / (double) Math.max(1, points - 1)) * 2.0;
            double rAtY = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double theta = goldenAngle * i;
            double x = Math.cos(theta) * rAtY * radius;
            double z = Math.sin(theta) * rAtY * radius;
            Location pt = center.clone().add(x, y * radius, z);
            world.spawnParticle(Particle.DUST, pt, 1, 0, 0, 0, i % 3 == 0 ? coreDust : outerDust);
        }
    }

    private BlockDisplay spawnBlockDisplay(World world, Location loc, Material material, float scale) {
        return world.spawn(loc, BlockDisplay.class, entity -> {
            entity.setBlock(material.createBlockData());
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setPersistent(false);
            entity.setTransformation(new Transformation(
                    new Vector3f(-scale / 2f, -scale / 2f, -scale / 2f),
                    new AxisAngle4f(0f, 0f, 1f, 0f),
                    new Vector3f(scale, scale, scale),
                    new AxisAngle4f(0f, 0f, 1f, 0f)
            ));
        });
    }
}
