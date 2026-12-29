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
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Skill 15: Moc Don - Re Cay Troi Buoc
 * Khi kich hoat, toan bo nguoi choi va sinh vat dich trong vung vuong 20x20 block quanh nguoi dung
 * deu bi re cay co thu bao quanh (BlockDisplay khong pha dia hinh) va troi chat bat dong trong 10 giay.
 */
public final class ReCayTroiBuocSkill {
    private static final SkillType TYPE = SkillType.RE_CAY_TROI_BUOC;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    private static final class RootedTarget {
        final LivingEntity entity;
        final Location anchor;
        final List<BlockDisplay> cageParts = new ArrayList<>();
        final List<double[]> offsets = new ArrayList<>();

        RootedTarget(LivingEntity entity, Location anchor) {
            this.entity = entity;
            this.anchor = anchor;
        }
    }

    public ReCayTroiBuocSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final UUID casterId = caster.getUniqueId();
        final double starMult = config.getActiveStarMultiplier(casterId);
        final double areaSize = Math.max(6.0, config.getDouble(TYPE, "area-size", 20.0));
        final double half = areaSize / 2.0;
        final double verticalRange = Math.max(4.0, config.getDouble(TYPE, "vertical-range", 12.0));
        final double durationSec = Math.max(2.0, config.getDouble(TYPE, "root-duration-seconds", 10.0));
        final int durationTicks = Math.max(40, (int) Math.round(durationSec * 20.0));
        final double rootHeight = Math.max(1.6, config.getDouble(TYPE, "root-height", 2.6));
        final float rootScale = (float) Math.max(0.3, config.getDouble(TYPE, "root-scale", 0.55));
        final double squeezeInterval = Math.max(0.4, config.getDouble(TYPE, "tick-damage-interval", 1.0));
        final int squeezeEveryTicks = Math.max(8, (int) Math.round(squeezeInterval * 20.0));
        final double squeezeDamage = Math.max(0.0, config.getDouble(TYPE, "damage", 2.5)) * starMult;
        final double density = config.getDouble(TYPE, "particle-density", 1.25);
        final float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        final Location center = caster.getLocation().clone();
        final double cx = center.getX();
        final double cy = center.getY();
        final double cz = center.getZ();

        final Particle.DustOptions emeraldDust = new Particle.DustOptions(Color.fromRGB(34, 197, 94), 1.45f);
        final Particle.DustOptions leafDust = new Particle.DustOptions(Color.fromRGB(74, 222, 128), 1.25f);
        final Particle.DustOptions barkDust = new Particle.DustOptions(Color.fromRGB(92, 61, 46), 1.3f);

        // Tim tat ca nguoi choi / sinh vat dich nam trong hinh vuong 20x20 quanh nguoi dung
        final Set<UUID> seen = new HashSet<>();
        final List<RootedTarget> rooted = new ArrayList<>();
        for (Entity e : world.getNearbyEntities(center, half, verticalRange, half)) {
            if (!(e instanceof LivingEntity target)) continue;
            if (target.getUniqueId().equals(casterId) || target.isDead() || !target.isValid()) continue;
            if (!seen.add(target.getUniqueId())) continue;
            Location tLoc = target.getLocation();
            if (Math.abs(tLoc.getX() - cx) > half || Math.abs(tLoc.getZ() - cz) > half || Math.abs(tLoc.getY() - cy) > verticalRange) {
                continue;
            }
            if (!protection.canDamageEntity(caster, target)) continue;
            rooted.add(new RootedTarget(target, tLoc.clone()));
        }

        // Ve vien vung vuong 20x20 mau xanh luc bao duoi mat dat
        drawSquareBorder(world, center, half, emeraldDust);
        world.playSound(center, Sound.BLOCK_MANGROVE_ROOTS_PLACE, volume * 1.4f, 0.72f);
        world.playSound(center, Sound.BLOCK_ROOTED_DIRT_BREAK, volume * 1.3f, 0.8f);
        world.playSound(center, Sound.ENTITY_RAVAGER_ROAR, volume * 0.7f, 0.6f);

        if (rooted.isEmpty()) {
            caster.sendActionBar(config.formatRaw("&aRễ cây đã lan " + formatNum(areaSize) + "×" + formatNum(areaSize) + " block nhưng không có mục tiêu."));
            return true;
        }

        // Tao long re cay xoan oc quanh tung muc tieu bang BlockDisplay (khong pha block dia hinh)
        final Material[] palette = {
                Material.MANGROVE_ROOTS,
                Material.DARK_OAK_LOG,
                Material.MANGROVE_ROOTS,
                Material.MOSS_BLOCK,
                Material.OAK_LOG,
                Material.AZALEA_LEAVES
        };
        final int piecesPerTarget = 18;
        for (RootedTarget rt : rooted) {
            Location anchor = rt.anchor;
            for (int i = 0; i < piecesPerTarget; i++) {
                double frac = i / (double) (piecesPerTarget - 1);
                double ang = frac * Math.PI * 4.5 + (i % 2 == 0 ? 0.0 : 0.45);
                double radius = 0.78 + (1.0 - frac) * 0.25;
                double yOff = 0.12 + frac * rootHeight;
                final int pieceIndex = i;
                final Material mat = palette[pieceIndex % palette.length];
                Location spawnLoc = anchor.clone().add(Math.cos(ang) * radius, 0.0, Math.sin(ang) * radius);

                BlockDisplay bd = world.spawn(spawnLoc, BlockDisplay.class, d -> {
                    d.setBlock(mat.createBlockData());
                    d.setPersistent(false);
                    d.setGravity(false);
                    d.setShadowRadius(0f);
                    d.setTeleportDuration(2);
                    d.setInterpolationDelay(0);
                    d.setInterpolationDuration(3);
                    d.setTransformation(new Transformation(
                            new Vector3f(-rootScale * 0.5f, 0f, -rootScale * 0.5f),
                            new AxisAngle4f((float) ((pieceIndex % 3 - 1) * 0.3), (float) Math.cos(ang), 0.2f, (float) Math.sin(ang)),
                            new Vector3f(rootScale * 0.55f, rootScale * 0.1f, rootScale * 0.55f),
                            new AxisAngle4f(0f, 0f, 1f, 0f)
                    ));
                });
                rt.cageParts.add(bd);
                rt.offsets.add(new double[]{Math.cos(ang) * radius, yOff, Math.sin(ang) * radius, ang});
                trackedDisplays.add(bd);
            }

            // Khoa chan ngay lap tuc
            applyRootEffects(rt.entity, durationTicks);
            rt.entity.setVelocity(new Vector(0, 0, 0));
            if (rt.entity instanceof Player victim) {
                victim.sendActionBar(config.formatRaw("&a&l🌿 BỊ RỄ CÂY TRÓI CHẶT! &fKhông thể di chuyển trong &e" + formatNum(durationSec) + "s"));
            }
        }

        caster.sendActionBar(config.formatRaw("&a&l🌿 RỄ CÂY TRÓI BUỘC! &fĐã trói chặt &e" + rooted.size() + " &fmục tiêu trong &e" + formatNum(durationSec) + "s"));

        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                tick++;

                // Giai doan 1 (tick 1..12): Re cay vuon len bao quanh muc tieu
                if (tick <= 12) {
                    float grow = Math.min(1f, tick / 12f);
                    for (RootedTarget rt : rooted) {
                        for (int i = 0; i < rt.cageParts.size(); i++) {
                            BlockDisplay bd = rt.cageParts.get(i);
                            if (!bd.isValid()) continue;
                            double[] off = rt.offsets.get(i);
                            float partScaleY = rootScale * (0.15f + 0.9f * grow);
                            bd.teleport(rt.anchor.clone().add(off[0], off[1] * grow, off[2]));
                            bd.setInterpolationDelay(0);
                            bd.setInterpolationDuration(2);
                            bd.setTransformation(new Transformation(
                                    new Vector3f(-rootScale * 0.35f, 0f, -rootScale * 0.35f),
                                    new AxisAngle4f((float) ((pieceIndex % 3 - 1) * 0.3), (float) Math.cos(ang), 0.2f, (float) Math.sin(ang)),
                                    new Vector3f(rootScale * 0.62f, partScaleY, rootScale * 0.62f),
                                    new AxisAngle4f(0f, 0f, 1f, 0f)
                            ));
                        }
                    }
                }

                // Giu chat vi tri XZ va chan nhay cho tat ca muc tieu trong suot durationTicks
                boolean doSqueeze = (tick % squeezeEveryTicks == 0) && tick <= durationTicks;
                boolean doVisualPulse = (tick % 10 == 0) && tick <= durationTicks;
                boolean doCountdown = (tick % 20 == 0) && tick <= durationTicks;
                double leftSec = Math.max(0.0, (durationTicks - tick) / 20.0);

                for (RootedTarget rt : rooted) {
                    LivingEntity target = rt.entity;
                    if (!target.isValid() || target.isDead() || !target.getWorld().equals(world)) {
                        continue;
                    }
                    if (target instanceof Player p && !p.isOnline()) {
                        continue;
                    }

                    // Khoa cung vi tri XZ (giu nguyen yaw/pitch de nguoi choi van xoay cam duoc)
                    Location cur = target.getLocation();
                    double dx = cur.getX() - rt.anchor.getX();
                    double dz = cur.getZ() - rt.anchor.getZ();
                    double dy = cur.getY() - rt.anchor.getY();
                    if (dx * dx + dz * dz > 0.025 || dy > 0.28) {
                        Location locked = rt.anchor.clone();
                        locked.setYaw(cur.getYaw());
                        locked.setPitch(cur.getPitch());
                        target.teleport(locked);
                    }
                    Vector vel = target.getVelocity();
                    if (vel.getY() > 0.0 || vel.getX() != 0.0 || vel.getZ() != 0.0) {
                        target.setVelocity(new Vector(0, Math.min(0.0, vel.getY()), 0));
                    }

                    if (doSqueeze && squeezeDamage > 0.0) {
                        target.damage(squeezeDamage, caster);
                        world.playSound(rt.anchor, Sound.BLOCK_MANGROVE_ROOTS_BREAK, volume * 0.65f, 0.85f);
                        world.spawnParticle(Particle.DUST, rt.anchor.clone().add(0, 1.1, 0), Math.max(6, (int) (10 * density)), 0.55, 0.65, 0.55, emeraldDust);
                        world.spawnParticle(Particle.DUST, rt.anchor.clone().add(0, 0.6, 0), Math.max(4, (int) (6 * density)), 0.45, 0.4, 0.45, barkDust);
                    }
                    if (doVisualPulse) {
                        world.spawnParticle(Particle.DUST, rt.anchor.clone().add(0, 1.2, 0), Math.max(3, (int) (5 * density)), 0.7, 0.75, 0.7, leafDust);
                    }
                    if (doCountdown && target instanceof Player victim) {
                        victim.sendActionBar(config.formatRaw("&a&l🌿 ĐANG BỊ RỄ CÂY TRÓI CHẶT! &fCòn &e" + Math.ceil(leftSec) + "s"));
                    }
                }

                // Hien vien vuong 20x20 moi 2 giay de de quan sat pham vi
                if (tick % 40 == 0 && tick < durationTicks) {
                    drawSquareBorder(world, center, half, emeraldDust);
                }

                // Ket thuc: thu hoi & xoa sach toan bo BlockDisplay
                if (tick >= durationTicks) {
                    for (RootedTarget rt : rooted) {
                        for (BlockDisplay bd : rt.cageParts) {
                            if (bd != null && bd.isValid()) {
                                world.spawnParticle(Particle.DUST, bd.getLocation(), 2, 0.2, 0.2, 0.2, barkDust);
                                bd.remove();
                            }
                            trackedDisplays.remove(bd);
                        }
                        rt.cageParts.clear();
                        if (rt.entity.isValid() && !rt.entity.isDead()) {
                            rt.entity.removePotionEffect(PotionEffectType.SLOWNESS);
                            rt.entity.removePotionEffect(PotionEffectType.JUMP_BOOST);
                            rt.entity.removePotionEffect(PotionEffectType.MINING_FATIGUE);
                            if (rt.entity instanceof Player victim && victim.isOnline()) {
                                victim.sendActionBar(config.formatRaw("&aRễ cây đã tan biến — bạn đã được giải thoát!"));
                            }
                        }
                    }
                    world.playSound(center, Sound.BLOCK_MANGROVE_ROOTS_BREAK, volume * 1.1f, 1.0f);
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private void applyRootEffects(LivingEntity target, int durationTicks) {
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, durationTicks, 255, false, false, true));
        target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, durationTicks, 128, false, false, false));
        target.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, durationTicks, 3, false, false, true));
    }

    private void drawSquareBorder(World world, Location center, double half, Particle.DustOptions data) {
        double cx = center.getX();
        double cy = center.getY() + 0.2;
        double cz = center.getZ();
        double step = 0.9;
        for (double d = -half; d <= half; d += step) {
            world.spawnParticle(Particle.DUST, cx + d, cy, cz - half, 1, 0, 0, 0, 0, data);
            world.spawnParticle(Particle.DUST, cx + d, cy, cz + half, 1, 0, 0, 0, 0, data);
            world.spawnParticle(Particle.DUST, cx - half, cy, cz + d, 1, 0, 0, 0, 0, data);
            world.spawnParticle(Particle.DUST, cx + half, cy, cz + d, 1, 0, 0, 0, 0, data);
        }
    }

    private String formatNum(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.05) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.US, "%.1f", value);
    }
}
