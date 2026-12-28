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
 * - Phia truoc gom CHINH XAC 24 khoi PURPLE_STAINED_GLASS (vo cau ngoai) + 8 khoi BUDDING_AMETHYST (loi trong).
 * - Khi su dung, cum 32 khoi bat dau nho truoc mat va TO DAN len den kich thuoc toi da roi MOI BAN RA thanh qua cau nang luong tim.
 * - Khong ai co the pha block khi ky nang dang kich hoat.
 */
public final class ThucTuSkill {
    private static final SkillType TYPE = SkillType.THUC_TU;
    private static final int GLASS_BLOCK_COUNT = 24;
    private static final int BUDDING_AMETHYST_COUNT = 8;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    private record OrbPart(BlockDisplay display, Vector3f unitOffset, float baseScale, boolean isAmethyst) {}

    public ThucTuSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        World world = caster.getWorld();
        double chargeSeconds = Math.max(1.0, config.getDouble(TYPE, "charge-seconds", 3.0));
        double orbRange = Math.max(8.0, config.getDouble(TYPE, "beam-range", 30.0));
        double orbSpeed = Math.max(0.5, config.getDouble(TYPE, "orb-speed", 3.6));
        double impactSize = Math.max(4.0, config.getDouble(TYPE, "impact-size", 8.0));
        final double starMult = config.getActiveStarMultiplier(caster.getUniqueId());
        double damage = config.getDouble(TYPE, "damage", 24.0) * starMult;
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

        List<BlockDisplay> allDisplays = new ArrayList<>(GLASS_BLOCK_COUNT + BUDDING_AMETHYST_COUNT + 2);
        BlockDisplay redstoneDisplay = spawnBlockDisplay(world, caster.getLocation(), Material.REDSTONE_BLOCK, 0.85f, false);
        BlockDisplay lapisDisplay = spawnBlockDisplay(world, caster.getLocation(), Material.LAPIS_BLOCK, 0.85f, false);
        allDisplays.add(redstoneDisplay);
        allDisplays.add(lapisDisplay);

        // Tao cum 24 khoi kinh mau tim (vo cau Fibonacci) + 8 khoi nu thach anh tim (loi lap phuong 8 dinh ben trong)
        List<OrbPart> orbParts = buildFrontOrbCluster(world, caster.getLocation(), allDisplays);
        trackedDisplays.addAll(allDisplays);

        int chargeTicks = Math.max(12, (int) Math.round(chargeSeconds * 20.0));
        Particle.DustOptions redDust = new Particle.DustOptions(Color.fromRGB(239, 68, 68), 1.3f);
        Particle.DustOptions blueDust = new Particle.DustOptions(Color.fromRGB(59, 130, 246), 1.3f);
        Particle.DustOptions purpleDust = new Particle.DustOptions(Color.fromRGB(168, 85, 247), 1.9f);
        Particle.DustOptions coreDust = new Particle.DustOptions(Color.fromRGB(245, 208, 254), 2.1f);

        // Kich thuoc toi da khi qua cau da tu du luc truoc khi ban
        final float maxOrbRadius = (float) Math.max(1.8, Math.min(3.2, impactSize * 0.28));

        world.playSound(caster.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, volume, 1.25f);

        new BukkitRunnable() {
            int tick = 0;
            boolean launched = false;
            Vector lastForward = safeNormalize(caster.getEyeLocation().getDirection(), new Vector(0, 0, 1));

            @Override
            public void run() {
                if (launched) {
                    cancel();
                    return;
                }
                if (!caster.isOnline() || caster.isDead() || !caster.getWorld().equals(world)) {
                    launched = true;
                    cleanupAll();
                    cancel();
                    return;
                }

                try {
                    tick++;
                    double progress = Math.min(1.0, (double) tick / chargeTicks);
                    double eased = 1.0 - Math.pow(1.0 - progress, 1.65);

                    Location eye = caster.getEyeLocation();
                    Vector forward = safeNormalize(eye.getDirection(), lastForward);
                    lastForward = forward.clone();

                    // Tinh vector right an toan TRUOC khi normalize (tranh NaN khi nhin thang len/xuong)
                    Vector rightRaw = forward.clone().crossProduct(new Vector(0, 1, 0));
                    Vector right = rightRaw.lengthSquared() < 1e-4 ? new Vector(1, 0, 0) : rightRaw.normalize();

                    Location backCenter = eye.clone().add(forward.clone().multiply(-1.7)).add(0, -0.15, 0);
                    double lateralOffset = (1.0 - progress) * 2.1;
                    Location redLoc = backCenter.clone().add(right.clone().multiply(-lateralOffset));
                    Location lapisLoc = backCenter.clone().add(right.clone().multiply(lateralOffset));

                    safeTeleport(redstoneDisplay, redLoc);
                    safeTeleport(lapisDisplay, lapisLoc);
                    world.spawnParticle(Particle.DUST, redLoc, 2, 0.15, 0.15, 0.15, redDust);
                    world.spawnParticle(Particle.DUST, lapisLoc, 2, 0.15, 0.15, 0.15, blueDust);

                    // Cum 2x2x2 nu thach anh tim (8 khoi) + 6 mat 2x2 kinh tim (24 khoi) = 32 khoi sat khit nhau
                    // Bat dau nho (0.18), TO DAN den 1.0 roi MOI ban ra!
                    float growthFactor = (float) (0.18 + eased * 0.82);
                    double frontDist = 2.1 + eased * 1.15;
                    Location frontCore = eye.clone().add(forward.clone().multiply(frontDist));
                    float spinAngle = (float) (tick * 0.22);

                    updateOrbCluster(orbParts, frontCore, maxOrbRadius * 0.42f * growthFactor, forward, spinAngle);

                    if (tick % 2 == 0) {
                        spawnParticleSphere(
                                world,
                                frontCore,
                                maxOrbRadius * growthFactor * 1.12,
                                Math.max(8, (int) (10 * density)),
                                purpleDust,
                                coreDust
                        );
                    }

                    if (tick % 4 == 0) {
                        int pct = (int) Math.round(eased * 100.0);
                        caster.sendActionBar(config.formatRaw(String.format("&d&lThức Tử &7phóng đại &f24 kính tím + 8 nụ thạch anh &e(%d%%)", pct)));
                    }

                    if (tick % 10 == 0) {
                        world.playSound(frontCore, Sound.BLOCK_AMETHYST_BLOCK_CHIME, volume, 0.68f + (float) eased * 0.95f);
                    }

                    // Chi khi LON DEN MUC NHAT DINH (tick >= chargeTicks) moi ban ra!
                    if (tick >= chargeTicks) {
                        launched = true;
                        cancel();

                        removeDisplay(redstoneDisplay);
                        removeDisplay(lapisDisplay);

                        // Dam bao van du cum 24 kinh tim + 8 nu thach anh tim neu co plugin khac don mat entity
                        List<OrbPart> aliveParts = ensureClusterAlive(world, frontCore, orbParts, trackedDisplays);

                        caster.sendActionBar(config.formatRaw("&5&lTHỨC TỬ! &dPhóng quả cầu 24 kính tím + 8 nụ thạch anh!"));

                        launchEnergyOrb(
                                world,
                                caster,
                                eye.clone().add(forward.clone().multiply(1.0)),
                                frontCore,
                                forward,
                                orbRange,
                                orbSpeed,
                                impactSize,
                                maxOrbRadius,
                                damage,
                                knockback,
                                density,
                                volume,
                                purpleDust,
                                coreDust,
                                aliveParts,
                                shieldToken,
                                trackedDisplays
                        );
                    }
                } catch (Throwable ex) {
                    launched = true;
                    plugin.getLogger().warning("[ThucTu] Loi khi tu luc/chuan bi ban: " + ex.getMessage());
                    cleanupAll();
                    cancel();
                }
            }

            private void safeTeleport(BlockDisplay bd, Location loc) {
                if (bd != null && bd.isValid() && loc.getWorld() != null
                        && Double.isFinite(loc.getX()) && Double.isFinite(loc.getY()) && Double.isFinite(loc.getZ())) {
                    bd.teleport(loc);
                }
            }

            private void removeDisplay(BlockDisplay bd) {
                if (bd != null && bd.isValid()) {
                    bd.remove();
                }
                trackedDisplays.remove(bd);
            }

            private void cleanupAll() {
                protection.unregisterProtectedSphere(shieldToken);
                for (BlockDisplay bd : allDisplays) {
                    removeDisplay(bd);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private List<OrbPart> buildFrontOrbCluster(World world, Location origin, List<BlockDisplay> trackOut) {
        List<OrbPart> parts = new ArrayList<>(GLASS_BLOCK_COUNT + BUDDING_AMETHYST_COUNT);

        // 1. Loi trong: 2x2x2 = 8 khoi BUDDING_AMETHYST nam o tam (±0.5, ±0.5, ±0.5)
        for (int ix = 0; ix < 2; ix++) {
            for (int iy = 0; iy < 2; iy++) {
                for (int iz = 0; iz < 2; iz++) {
                    Vector3f gridOffset = new Vector3f(ix - 0.5f, iy - 0.5f, iz - 0.5f);
                    BlockDisplay bd = spawnBlockDisplay(world, origin, Material.BUDDING_AMETHYST, 0.16f, true);
                    parts.add(new OrbPart(bd, gridOffset, 1.0f, true));
                    trackOut.add(bd);
                }
            }
        }

        // 2. Vo ngoai: 6 mat, moi mat 2x2 = 4 khoi PURPLE_STAINED_GLASS (tong 24 khoi) op sat mat loi
        float[] sides = {-1.5f, 1.5f};
        for (float side : sides) {
            for (int a = 0; a < 2; a++) {
                for (int b = 0; b < 2; b++) {
                    float fa = a - 0.5f;
                    float fb = b - 0.5f;
                    // Mat tren / duoi (±Y)
                    BlockDisplay capY = spawnBlockDisplay(world, origin, Material.PURPLE_STAINED_GLASS, 0.16f, false);
                    parts.add(new OrbPart(capY, new Vector3f(fa, side, fb), 1.0f, false));
                    trackOut.add(capY);
                    // Mat trai / phai (±X)
                    BlockDisplay capX = spawnBlockDisplay(world, origin, Material.PURPLE_STAINED_GLASS, 0.16f, false);
                    parts.add(new OrbPart(capX, new Vector3f(side, fa, fb), 1.0f, false));
                    trackOut.add(capX);
                    // Mat truoc / sau (±Z)
                    BlockDisplay capZ = spawnBlockDisplay(world, origin, Material.PURPLE_STAINED_GLASS, 0.16f, false);
                    parts.add(new OrbPart(capZ, new Vector3f(fa, fb, side), 1.0f, false));
                    trackOut.add(capZ);
                }
            }
        }
        return parts;
    }

    private List<OrbPart> ensureClusterAlive(World world, Location center, List<OrbPart> existing, List<Entity> trackedDisplays) {
        List<OrbPart> out = new ArrayList<>(existing.size());
        for (OrbPart part : existing) {
            if (part.display != null && part.display.isValid()) {
                out.add(part);
            } else {
                Material mat = part.isAmethyst ? Material.BUDDING_AMETHYST : Material.PURPLE_STAINED_GLASS;
                BlockDisplay replacement = spawnBlockDisplay(world, center, mat, part.baseScale, part.isAmethyst);
                trackedDisplays.add(replacement);
                out.add(new OrbPart(replacement, part.unitOffset, part.baseScale, part.isAmethyst));
            }
        }
        return out;
    }

    private void updateOrbCluster(
            List<OrbPart> parts,
            Location center,
            float blockUnit,
            Vector spinAxis,
            float spinAngle
    ) {
        Vector3f axis = new Vector3f((float) spinAxis.getX(), (float) spinAxis.getY(), (float) spinAxis.getZ());
        if (axis.lengthSquared() < 1e-4f) {
            axis.set(0f, 0f, 1f);
        } else {
            axis.normalize();
        }
        // Xoay CA KHOI 32 block nhu mot the thong nhat khong ho khe va khong lech tam
        org.joml.Quaternionf q = new org.joml.Quaternionf()
                .rotateAxis(spinAngle, axis)
                .rotateXYZ(spinAngle * 0.45f, spinAngle * 0.72f, spinAngle * 0.25f);
        float blockScale = Math.max(0.12f, blockUnit);
        // Dich chuyen tam cua khoi [0,1]^3 SAU khi xoay de moi block xoay quanh dung tam hinh hoc
        Vector3f halfRotated = new Vector3f(blockScale / 2f, blockScale / 2f, blockScale / 2f).rotate(q);
        Vector3f centeredTranslation = new Vector3f(-halfRotated.x, -halfRotated.y, -halfRotated.z);
        Vector3f posOffset = new Vector3f();

        for (OrbPart part : parts) {
            if (part.display == null || !part.display.isValid()) continue;
            posOffset.set(part.unitOffset).mul(blockScale).rotate(q);
            part.display.setTransformation(new Transformation(
                    new Vector3f(centeredTranslation),
                    new org.joml.Quaternionf(q),
                    new Vector3f(blockScale, blockScale, blockScale),
                    new org.joml.Quaternionf()
            ));
            Location target = new Location(
                    center.getWorld(),
                    center.getX() + posOffset.x,
                    center.getY() + posOffset.y,
                    center.getZ() + posOffset.z
            );
            part.display.teleport(target);
        }
    }

    private void launchEnergyOrb(
            World world,
            Player caster,
            Location hitStart,
            Location visualOrigin,
            Vector dir,
            double range,
            double orbSpeed,
            double impactSize,
            float maxOrbRadius,
            double damage,
            double knockback,
            double density,
            float volume,
            Particle.DustOptions purpleDust,
            Particle.DustOptions coreDust,
            List<OrbPart> orbParts,
            UUID casterShieldToken,
            List<Entity> trackedDisplays
    ) {
        double halfImpact = Math.max(2.5, impactSize / 2.0);
        Set<UUID> hitEntities = new HashSet<>();
        Vector normalizedDir = safeNormalize(dir, new Vector(0, 0, 1));
        Location orbCenter = visualOrigin.clone();

        // Vung bao ve theo duong bay qua cau (khong ai pha duoc block quanh qua cau)
        UUID flightShieldToken = protection.registerProtectedSphere(
                visualOrigin.clone().add(normalizedDir.clone().multiply(range * 0.5)),
                Math.max(10.0, range * 0.5 + halfImpact + 2.0),
                (long) (Math.ceil(range / orbSpeed) * 50L + 1500L)
        );

        try {
            world.playSound(visualOrigin, Sound.ENTITY_WARDEN_SONIC_BOOM, volume, 0.85f);
            world.playSound(visualOrigin, Sound.ENTITY_GENERIC_EXPLODE, volume * 0.85f, 1.15f);
        } catch (Throwable ignored) {}

        // Quet sat thuong ngay sat truoc mat nguoi choi (tranh bi truot muc tieu dung sat 0..2.4 block)
        damageEntitiesAround(world, caster, hitStart, halfImpact, normalizedDir, damage, knockback, hitEntities);
        damageEntitiesAround(world, caster, visualOrigin, halfImpact, normalizedDir, damage, knockback, hitEntities);

        new BukkitRunnable() {
            double traveled = 0.0;
            int flyTick = 0;
            boolean finished = false;

            @Override
            public void run() {
                if (finished) {
                    cancel();
                    return;
                }
                if (!caster.isOnline() || caster.isDead() || !caster.getWorld().equals(world)) {
                    finishOrb(false);
                    return;
                }

                try {
                    flyTick++;
                    double stepDist = Math.min(orbSpeed, Math.max(0.1, range - traveled));
                    int subSteps = Math.max(1, (int) Math.ceil(stepDist / 1.0));
                    double subLen = stepDist / subSteps;

                    for (int s = 0; s < subSteps; s++) {
                        traveled += subLen;
                        orbCenter.add(normalizedDir.clone().multiply(subLen));

                        // Vet hat nhe doc theo duong bay sieu nhanh (ho tro Paper 1.21.11 Float data)
                        spawnDragonBreath(
                                world,
                                orbCenter,
                                Math.max(2, (int) (3 * density)),
                                maxOrbRadius * 0.45,
                                maxOrbRadius * 0.45,
                                maxOrbRadius * 0.45,
                                0.02
                        );

                        // Gay sat thuong va day lui moi ke dich cham vao vung qua cau (khong bi xuyen qua o toc do cao)
                        damageEntitiesAround(world, caster, orbCenter, halfImpact, normalizedDir, damage, knockback, hitEntities);
                    }

                    // Xoay tron toc do cao va nhip dap cho khoi 32 block (2x2x2 nu thach anh + 6 mat 2x2 kinh tim) dang bay
                    float pulse = 1.0f + (float) Math.sin(flyTick * 1.1) * 0.06f;
                    updateOrbCluster(
                            orbParts,
                            orbCenter,
                            maxOrbRadius * 0.44f * pulse,
                            normalizedDir,
                            flyTick * 0.72f
                    );

                    // Vo hat hinh qua cau (Fibonacci sphere) bao quanh qua cau dang bay
                    spawnParticleSphere(world, orbCenter, maxOrbRadius * 1.15, Math.max(12, (int) (18 * density)), purpleDust, coreDust);
                    try {
                        world.spawnParticle(
                                Particle.REVERSE_PORTAL,
                                orbCenter,
                                Math.max(5, (int) (9 * density)),
                                maxOrbRadius * 0.65,
                                maxOrbRadius * 0.65,
                                maxOrbRadius * 0.65,
                                0.06
                        );
                    } catch (Throwable ignored) {}

                    if (traveled >= range) {
                        finishOrb(true);
                    }
                } catch (Throwable ex) {
                    plugin.getLogger().warning("[ThucTu] Loi khi qua cau dang bay: " + ex.getMessage());
                    finishOrb(false);
                }
            }

            private void finishOrb(boolean explode) {
                if (finished) return;
                finished = true;
                cancel();

                try {
                    if (explode) {
                        // Dam bao gay sat thuong AoE ngay tam vu no cuoi tam bay
                        damageEntitiesAround(world, caster, orbCenter, halfImpact * 1.15, normalizedDir, damage, knockback, hitEntities);
                        world.playSound(orbCenter, Sound.ENTITY_GENERIC_EXPLODE, volume * 1.15f, 0.72f);
                        world.spawnParticle(Particle.EXPLOSION_EMITTER, orbCenter, 1, 0, 0, 0, 0);
                        spawnParticleSphere(world, orbCenter, halfImpact * 0.9, Math.max(24, (int) (36 * density)), purpleDust, coreDust);
                        spawnDragonBreath(
                                world,
                                orbCenter,
                                Math.max(18, (int) (28 * density)),
                                halfImpact * 0.5,
                                halfImpact * 0.5,
                                halfImpact * 0.5,
                                0.12
                        );
                    }
                } catch (Throwable ignored) {}

                protection.unregisterProtectedSphere(casterShieldToken);
                protection.unregisterProtectedSphere(flightShieldToken);

                for (OrbPart part : orbParts) {
                    if (part.display != null && part.display.isValid()) {
                        part.display.remove();
                    }
                    trackedDisplays.remove(part.display);
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void damageEntitiesAround(
            World world,
            Player caster,
            Location center,
            double radius,
            Vector dir,
            double damage,
            double knockback,
            Set<UUID> hitEntities
    ) {
        for (Entity entity : world.getNearbyEntities(center, radius, radius, radius)) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (hitEntities.contains(living.getUniqueId())) continue;
            if (!protection.canDamageEntity(caster, living)) continue;

            hitEntities.add(living.getUniqueId());
            living.damage(damage, caster);
            living.setVelocity(dir.clone().multiply(knockback).setY(0.5));
        }
    }

    private Vector safeNormalize(Vector v, Vector fallback) {
        if (v == null) return fallback.clone();
        double lenSq = v.lengthSquared();
        if (!Double.isFinite(lenSq) || lenSq < 1e-6) {
            return fallback.clone();
        }
        return v.clone().normalize();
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

    private void spawnDragonBreath(World world, Location loc, int count, double ox, double oy, double oz, double extra) {
        try {
            if (Particle.DRAGON_BREATH.getDataType() == Float.class) {
                world.spawnParticle(Particle.DRAGON_BREATH, loc, count, ox, oy, oz, extra, 1.0f);
            } else {
                world.spawnParticle(Particle.DRAGON_BREATH, loc, count, ox, oy, oz, extra);
            }
        } catch (IllegalArgumentException ignored) {
            // Fallback an toan cho cac ban Paper cu/moi khac nhau
        }
    }

    private BlockDisplay spawnBlockDisplay(World world, Location loc, Material material, float scale, boolean glowing) {
        return world.spawn(loc, BlockDisplay.class, entity -> {
            entity.setBlock(material.createBlockData());
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setGlowing(glowing);
            if (glowing) {
                entity.setGlowColorOverride(Color.fromRGB(216, 180, 254));
            }
            entity.setInterpolationDuration(1);
            entity.setInterpolationDelay(0);
            entity.setTeleportDuration(1);
            entity.setViewRange(2.5f);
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
