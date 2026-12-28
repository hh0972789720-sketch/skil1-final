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
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Skill 13: Long Kich (Trieu Van)
 * Bay vot len 4 khoi roi lao cheo tiep dat voi Long Thuong bac xanh.
 * - Neu dap TRUNG doi thu trong hit-radius: gay x2 SAT THUONG VAT LY + cot set rong + song xung kich.
 * - Neu dap HUT: KHONG tinh ne, KHONG co bat ky hieu ung phu nao (chi ha canh binh thuong).
 */
public final class LongKichSkill {
    private static final SkillType TYPE = SkillType.LONG_KICH;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public LongKichSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final UUID casterId = caster.getUniqueId();
        final double starMult = config.getActiveStarMultiplier(casterId);
        final double jumpHeight = Math.max(2.0, config.getDouble(TYPE, "jump-height", 4.0));
        final double dashDist = Math.max(2.5, config.getDouble(TYPE, "dash-distance", 6.5));
        final double hitRadius = Math.max(1.8, config.getDouble(TYPE, "hit-radius", 3.4));
        final double knockup = Math.max(0.0, config.getDouble(TYPE, "knockup-strength", 0.65));
        final double cfgDamage = Math.max(1.0, config.getDouble(TYPE, "damage", 14.0));
        final double density = config.getDouble(TYPE, "particle-density", 1.25);
        final float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        // Tinh sat thuong vat ly goc (lay max giua ATK hien tai cua nguoi choi va damage config)
        double atkVal = cfgDamage;
        AttributeInstance atkAttr = caster.getAttribute(Attribute.ATTACK_DAMAGE);
        if (atkAttr != null && atkAttr.getValue() > atkVal) {
            atkVal = atkAttr.getValue();
        }
        final double doubledPhysicalDamage = atkVal * 2.0 * starMult;

        Vector forward = caster.getLocation().getDirection().setY(0);
        if (forward.lengthSquared() < 1e-4) {
            forward = new Vector(0, 0, 1);
        }
        forward.normalize();
        final Vector fwd = forward.clone();

        final Location startLoc = caster.getLocation().clone();
        final double gravity = 0.08;
        final double vyInit = Math.sqrt(2.0 * gravity * jumpHeight) * 1.12;
        final double horizSpeed = dashDist / 16.0;

        caster.setFallDistance(0f);
        caster.setVelocity(fwd.clone().multiply(horizSpeed).setY(vyInit));

        world.playSound(startLoc, Sound.ENTITY_ENDER_DRAGON_FLAP, volume * 0.9f, 1.35f);
        world.playSound(startLoc, Sound.ENTITY_TRIDENT_THROW, volume, 1.15f);

        // Tao Long Thuong bac xanh bang BlockDisplay bay cung nguoi choi
        final List<BlockDisplay> spearParts = new ArrayList<>();
        spearParts.add(spawnSpearPart(world, startLoc, Material.IRON_BLOCK, 0.14f, 0.14f, 3.0f, trackedDisplays));
        spearParts.add(spawnSpearPart(world, startLoc, Material.QUARTZ_BLOCK, 0.24f, 0.24f, 1.0f, trackedDisplays));
        spearParts.add(spawnSpearPart(world, startLoc, Material.SEA_LANTERN, 0.72f, 0.16f, 0.32f, trackedDisplays));
        spearParts.add(spawnSpearPart(world, startLoc, Material.DIAMOND_BLOCK, 0.28f, 0.28f, 0.42f, trackedDisplays));
        final float[] localZs = {0.0f, 1.85f, 1.15f, -1.55f};

        final Particle.DustOptions azureDust = new Particle.DustOptions(Color.fromRGB(56, 189, 248), 1.45f);
        final Particle.DustOptions whiteDust = new Particle.DustOptions(Color.fromRGB(240, 249, 255), 1.25f);
        final float yawRad = (float) Math.atan2(-fwd.getX(), fwd.getZ());

        new BukkitRunnable() {
            int tick = 0;
            boolean slammedDown = false;
            boolean landed = false;

            @Override
            public void run() {
                tick++;
                if (!caster.isOnline() || caster.isDead() || !caster.getWorld().equals(world)) {
                    cleanupSpear(spearParts, trackedDisplays);
                    cancel();
                    return;
                }

                // Ngan sat thuong roi cua chinh cu nhay 4 khoi nay
                caster.setFallDistance(0f);

                if (tick <= 26) {
                    Location pLoc = caster.getLocation();
                    // Sau khi dat dinh (khoang 9 tick) bat dau dap nhanh cheo xuong dat
                    if (!slammedDown && tick >= 9) {
                        slammedDown = true;
                        caster.setVelocity(fwd.clone().multiply(horizSpeed * 1.15).setY(-1.05));
                    }

                    // Cap nhat huong Long Thuong theo quy dao bay -> cam xuong dat
                    float spearPitch = slammedDown ? 1.18f : -0.35f + (tick / 9f) * 1.1f;
                    Location anchor = pLoc.clone().add(0, 1.25, 0).add(fwd.clone().multiply(0.95));
                    updateSpearPose(spearParts, localZs, anchor, yawRad, spearPitch, 1.0f);

                    // Vet gio xanh bac theo nguoi choi
                    world.spawnParticle(Particle.DUST, pLoc.clone().add(0, 0.8, 0), Math.max(4, (int) (7 * density)), 0.25, 0.25, 0.25, azureDust);
                    world.spawnParticle(Particle.END_ROD, pLoc.clone().add(0, 0.6, 0), 2, 0.15, 0.15, 0.15, 0.02);

                    boolean touchingGround = tick >= 10 && (caster.isOnGround() || world.getBlockAt(pLoc.clone().add(0, -0.25, 0)).getType().isSolid());
                    if (touchingGround || tick >= 26) {
                        landed = true;
                    }
                }

                if (landed) {
                    Location impactLoc = caster.getLocation().clone();
                    impactLoc.setY(Math.floor(impactLoc.getY()));
                    Location hitCenter = impactLoc.clone().add(fwd.clone().multiply(1.15));

                    // Chi tinh nhung doi thu nam trong hitRadius khi tiep dat
                    Set<UUID> hitTargets = new HashSet<>();
                    List<LivingEntity> victims = new ArrayList<>();
                    for (Entity e : world.getNearbyEntities(hitCenter.clone().add(0, 1.0, 0), hitRadius, 2.8, hitRadius)) {
                        if (!(e instanceof LivingEntity target)) continue;
                        if (target.getUniqueId().equals(casterId) || target.isDead() || !target.isValid()) continue;
                        if (!hitTargets.add(target.getUniqueId())) continue;
                        if (!protection.canDamageEntity(caster, target)) continue;
                        victims.add(target);
                    }

                    if (victims.isEmpty()) {
                        // HUT MUC TIEU: Khong tinh ne, KHONG co bat ky hieu ung phu nao!
                        cleanupSpear(spearParts, trackedDisplays);
                        world.playSound(impactLoc, Sound.BLOCK_STONE_FALL, volume * 0.55f, 0.9f);
                        caster.sendActionBar(config.formatRaw("&7Long Kích hụt mục tiêu — không có hiệu ứng."));
                        cancel();
                        return;
                    }

                    // TRUNG MUC TIEU: Gay x2 sat thuong vat ly + cot set rong xanh trang!
                    for (LivingEntity target : victims) {
                        target.damage(doubledPhysicalDamage, caster);
                        if (knockup > 0) {
                            Vector kb = target.getLocation().toVector().subtract(impactLoc.toVector()).setY(0);
                            if (kb.lengthSquared() < 1e-4) kb = fwd.clone();
                            kb.normalize().multiply(0.32).setY(knockup);
                            target.setVelocity(kb);
                        }
                        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 2, false, false, true));
                    }

                    String dmgText = String.format(java.util.Locale.US, "%.1f", doubledPhysicalDamage);
                    caster.sendActionBar(config.formatRaw("&b&l⚡ LONG KÍCH ×2! &fTrúng &e" + victims.size() + " &fmục tiêu (&c" + dmgText + " ST vật lý&f)"));
                    world.playSound(hitCenter, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, volume * 1.1f, 1.35f);
                    world.playSound(hitCenter, Sound.ENTITY_TRIDENT_THUNDER, volume * 1.1f, 1.2f);
                    world.playSound(hitCenter, Sound.ENTITY_PLAYER_ATTACK_CRIT, volume * 1.2f, 0.85f);

                    // Cot set rong xanh trang & vong song xung kich
                    for (double y = 0.2; y <= 14.0; y += 0.55) {
                        Location p = hitCenter.clone().add(0, y, 0);
                        world.spawnParticle(Particle.DUST, p, 3, 0.28, 0.15, 0.28, y < 3.0 ? whiteDust : azureDust);
                        if (y % 1.6 < 0.55) {
                            world.spawnParticle(Particle.ELECTRIC_SPARK, p, 4, 0.45, 0.2, 0.45, 0.08);
                        }
                    }
                    world.spawnParticle(Particle.CRIT, hitCenter.clone().add(0, 1.2, 0), Math.max(24, (int) (36 * density)), 1.4, 0.8, 1.4, 0.35);
                    world.spawnParticle(Particle.ELECTRIC_SPARK, hitCenter.clone().add(0, 0.9, 0), Math.max(28, (int) (42 * density)), 1.6, 0.7, 1.6, 0.28);
                    world.spawnParticle(Particle.SWEEP_ATTACK, hitCenter.clone().add(0, 1.0, 0), 4, 1.0, 0.4, 1.0, 0.0);
                    drawCircle(world, hitCenter, hitRadius, Particle.DUST, azureDust, 0.2);
                    drawCircle(world, hitCenter, hitRadius * 0.65, Particle.DUST, whiteDust, 0.28);

                    // Cam thuong tren mat dat 0.8s roi tan bien
                    final Location plantedLoc = hitCenter.clone().add(0, 1.65, 0);
                    updateSpearPose(spearParts, localZs, plantedLoc, yawRad, 1.48f, 1.15f);
                    new BukkitRunnable() {
                        int fade = 0;

                        @Override
                        public void run() {
                            fade++;
                            if (fade > 16) {
                                cleanupSpear(spearParts, trackedDisplays);
                                cancel();
                                return;
                            }
                            float scale = Math.max(0.05f, 1.15f * (1f - fade / 17f));
                            updateSpearPose(spearParts, localZs, plantedLoc, yawRad, 1.48f, scale);
                        }
                    }.runTaskTimer(plugin, 1L, 1L);

                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private BlockDisplay spawnSpearPart(World world, Location loc, Material mat, float sx, float sy, float sz, List<Entity> tracked) {
        BlockDisplay d = world.spawn(loc, BlockDisplay.class, e -> {
            e.setBlock(mat.createBlockData());
            e.setBrightness(new Display.Brightness(15, 15));
            e.setPersistent(false);
            e.setTeleportDuration(1);
            e.setTransformation(new Transformation(
                    new Vector3f(-sx / 2f, -sy / 2f, -sz / 2f),
                    new Quaternionf(),
                    new Vector3f(sx, sy, sz),
                    new Quaternionf()
            ));
        });
        tracked.add(d);
        return d;
    }

    private void updateSpearPose(List<BlockDisplay> parts, float[] localZs, Location anchor, float yawRad, float pitchRad, float scale) {
        Quaternionf rot = new Quaternionf().rotateY(yawRad).rotateX(pitchRad);
        float[][] scales = {
                {0.14f, 0.14f, 3.0f},
                {0.24f, 0.24f, 1.0f},
                {0.72f, 0.16f, 0.32f},
                {0.28f, 0.28f, 0.42f}
        };
        for (int i = 0; i < parts.size(); i++) {
            BlockDisplay d = parts.get(i);
            if (!d.isValid()) continue;
            d.teleport(anchor);
            Vector3f offset = new Vector3f(0f, 0f, localZs[i] * scale);
            rot.transform(offset);
            Vector3f sc = new Vector3f(scales[i][0] * scale, scales[i][1] * scale, scales[i][2] * scale);
            Vector3f half = new Vector3f(-sc.x / 2f, -sc.y / 2f, -sc.z / 2f);
            rot.transform(half);
            offset.add(half);
            d.setInterpolationDuration(1);
            d.setInterpolationDelay(0);
            d.setTransformation(new Transformation(offset, new Quaternionf(rot), sc, new Quaternionf()));
        }
    }

    private void cleanupSpear(List<BlockDisplay> parts, List<Entity> tracked) {
        for (BlockDisplay d : parts) {
            if (d.isValid()) d.remove();
            tracked.remove(d);
        }
    }

    private void drawCircle(World world, Location center, double radius, Particle particle, Particle.DustOptions data, double yOff) {
        int pts = Math.max(18, (int) (radius * 10));
        for (int i = 0; i < pts; i++) {
            double ang = (Math.PI * 2.0 * i) / pts;
            world.spawnParticle(particle, center.getX() + Math.cos(ang) * radius, center.getY() + yOff, center.getZ() + Math.sin(ang) * radius, 1, 0, 0, 0, 0, data);
        }
    }
}
