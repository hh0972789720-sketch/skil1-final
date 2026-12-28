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
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Camel;
import org.bukkit.entity.Display;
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
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * 10. Sa Mac Than Thu (Bijan - Lien Quan Mobile):
 * - Trieu hoi va cuoi Than Thu Sa Mac (Camel 2 cho ngoi, co the cho them 1 dong doi).
 * - Lai theo huong nhin cua nguoi choi, mien khong che (xoa SLOWNESS/BLINDNESS/NAUSEA).
 * - Dam vao tuong KHONG sao (khong no, khong dung lai, tu buoc len bac 1 block hoac luot qua tuong).
 * - CHI khi tong trung sinh vat / nguoi choi (tru caster & dong doi dang ngoi cung) moi NO TUNG chan dong,
 *   gay sat thuong lon, hat tung va giam giap (WEAKNESS + SLOWNESS + GLOWING), khong pha dia hinh.
 */
public final class SaMacThanThuSkill {
    private static final SkillType TYPE = SkillType.SA_MAC_THAN_THU;
    private static final Random RANDOM = new Random();

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public SaMacThanThuSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final double durationSeconds = Math.max(2.5, config.getDouble(TYPE, "duration-seconds", 7.0));
        final double rideSpeed = Math.max(0.35, config.getDouble(TYPE, "ride-speed", 0.72));
        final double explosionRadius = Math.max(3.5, config.getDouble(TYPE, "explosion-radius", 6.5));
        final double hitRadius = Math.max(1.8, config.getDouble(TYPE, "hit-radius", 2.6));
        final double starMult = config.getActiveStarMultiplier(caster.getUniqueId());
        final double damage = config.getDouble(TYPE, "damage", 28.0) * starMult;
        final double knockup = Math.max(0.4, config.getDouble(TYPE, "knockup-strength", 1.05));
        final double density = config.getDouble(TYPE, "particle-density", 1.35);
        final float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        // Neu nguoi choi dang cuoi thu/thuyen khac thi tu dong xuong truoc khi cuoi Than Thu
        if (caster.isInsideVehicle()) {
            caster.leaveVehicle();
        }

        Location spawnLoc = caster.getLocation().clone();
        spawnLoc.setPitch(0f);

        final Camel camel = world.spawn(spawnLoc, Camel.class, entity -> {
            entity.setAdult();
            entity.setTamed(true);
            entity.setOwner(caster);
            entity.setSitting(false);
            // Khong gan yen (saddle) de client khong ghi de luc lai tu dong tu server; van cho duoc 2 nguoi!
            entity.setInvulnerable(true);
            entity.setAI(true);
            entity.setAware(false);
            entity.setGravity(true);
            entity.setSilent(true);
            entity.setPersistent(false);
            entity.setRemoveWhenFarAway(false);
            entity.customName(config.formatRaw("&6&lThần Thú Sa Mạc"));
            entity.setCustomNameVisible(true);
        });
        trackedDisplays.add(camel);
        camel.addPassenger(caster);
        caster.setFallDistance(0f);

        world.playSound(spawnLoc, Sound.ENTITY_CAMEL_AMBIENT, volume * 1.3f, 0.85f);
        world.playSound(spawnLoc, Sound.ITEM_GOAT_HORN_SOUND_0, volume * 0.9f, 1.05f);

        final int maxTicks = Math.max(40, (int) Math.round(durationSeconds * 20.0));
        final Particle.DustOptions goldDust = new Particle.DustOptions(Color.fromRGB(251, 191, 36), 1.65f);
        final Particle.DustOptions sandDust = new Particle.DustOptions(Color.fromRGB(214, 180, 124), 1.85f);
        final BlockData sandData = Material.SANDSTONE.createBlockData();

        new BukkitRunnable() {
            int tick = 0;
            boolean finished = false;
            Vector lastDir = getHorizontalDir(caster.getLocation().getDirection(), new Vector(0, 0, 1));

            @Override
            public void run() {
                if (finished) {
                    cancel();
                    return;
                }
                if (!plugin.isEnabled() || !caster.isOnline() || caster.isDead() || !camel.isValid() || !caster.getWorld().equals(world)) {
                    dissolveNoExplosion();
                    return;
                }

                // Dam bao tu dong cuoi chac chan ngay trong nhung tick dau (tranh bi truot do packet chuot phai)
                if (tick < 6 && !camel.getPassengers().contains(caster)) {
                    if (caster.isInsideVehicle()) {
                        caster.leaveVehicle();
                    }
                    camel.setSitting(false);
                    camel.addPassenger(caster);
                }

                // Sau khi da on dinh ma nguoi choi chu dong bam Shift xuong thu thi huy chieu khong no
                if (tick > 10 && !camel.getPassengers().contains(caster)) {
                    dissolveNoExplosion();
                    return;
                }

                tick++;

                try {
                    // Mien khong che cho nguoi lai trong luc phong than thu
                    caster.removePotionEffect(PotionEffectType.SLOWNESS);
                    caster.removePotionEffect(PotionEffectType.BLINDNESS);
                    caster.removePotionEffect(PotionEffectType.NAUSEA);
                    caster.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 25, 1, false, false));

                    // Dieu khien theo huong nhin cua nguoi choi
                    Vector forward = getHorizontalDir(caster.getLocation().getDirection(), lastDir);
                    lastDir = forward.clone();

                    float yaw = (float) Math.toDegrees(Math.atan2(-forward.getX(), forward.getZ()));
                    camel.setRotation(yaw, 0f);

                    Location cur = camel.getLocation();
                    // Tu buoc len bac 1 block; neu la tuong cao thi van luot qua binh thuong, KHONG no, KHONG dung
                    Location footAhead = cur.clone().add(forward.getX() * 1.4, 0.2, forward.getZ() * 1.4);
                    Location headAhead = footAhead.clone().add(0, 1.2, 0);
                    Block footBlock = footAhead.getBlock();
                    Block headBlock = headAhead.getBlock();
                    double vy = camel.getVelocity().getY();
                    if (footBlock.getType().isSolid() && !headBlock.getType().isSolid()) {
                        vy = 0.44;
                    } else if (vy < -0.6) {
                        vy = -0.6;
                    }

                    camel.setVelocity(new Vector(forward.getX() * rideSpeed, vy, forward.getZ() * rideSpeed));
                    camel.setFallDistance(0f);

                    // Hieu ung bao cat vang cuon quanh than thu
                    Location trailLoc = cur.clone().add(-forward.getX() * 1.1, 0.55, -forward.getZ() * 1.1);
                    world.spawnParticle(Particle.DUST, trailLoc, Math.max(4, (int) (6 * density)), 0.75, 0.45, 0.75, goldDust);
                    world.spawnParticle(Particle.DUST, trailLoc, Math.max(4, (int) (5 * density)), 0.85, 0.35, 0.85, sandDust);
                    world.spawnParticle(Particle.BLOCK, trailLoc, Math.max(4, (int) (6 * density)), 0.65, 0.2, 0.65, 0.08, sandData);
                    if (tick % 6 == 0) {
                        world.playSound(cur, Sound.ENTITY_CAMEL_STEP_SAND, volume * 0.85f, 1.0f + RANDOM.nextFloat() * 0.2f);
                    }
                    if (tick % 4 == 0) {
                        double left = Math.max(0.0, (maxTicks - tick) / 20.0);
                        caster.sendActionBar(config.formatRaw(String.format("&6&lSa Mạc Thần Thú &e%.1fs &8| &fTự động lái · Xoay chuột bẻ lái", left)));
                    }

                    // Kiem tra va cham: CHI no khi tong trung sinh vat hoac nguoi choi (tru caster & dong doi tren lung)
                    Set<UUID> passengerIds = new HashSet<>();
                    passengerIds.add(caster.getUniqueId());
                    passengerIds.add(camel.getUniqueId());
                    for (Entity p : camel.getPassengers()) {
                        passengerIds.add(p.getUniqueId());
                    }

                    LivingEntity hitTarget = null;
                    Location hitCheck = cur.clone().add(forward.getX() * 1.0, 1.1, forward.getZ() * 1.0);
                    for (Entity entity : world.getNearbyEntities(hitCheck, hitRadius, 2.2, hitRadius)) {
                        if (!(entity instanceof LivingEntity living)) continue;
                        if (passengerIds.contains(living.getUniqueId())) continue;
                        if (!living.isValid() || living.isDead()) continue;
                        if (!protection.canDamageEntity(caster, living)) continue;
                        hitTarget = living;
                        break;
                    }

                    if (hitTarget != null) {
                        finished = true;
                        cancel();
                        Location impactLoc = hitTarget.getLocation().clone().add(0, 0.4, 0);
                        ejectAndRemoveCamel(passengerIds);
                        triggerImpactExplosion(caster, world, impactLoc, explosionRadius, damage, knockup, density, volume, passengerIds, trackedDisplays);
                        return;
                    }

                    if (tick >= maxTicks) {
                        dissolveNoExplosion();
                    }
                } catch (Throwable ex) {
                    plugin.getLogger().warning("[SaMacThanThu] Loi khi lai than thu: " + ex.getMessage());
                    dissolveNoExplosion();
                }
            }

            private void dissolveNoExplosion() {
                if (finished) return;
                finished = true;
                cancel();
                Location loc = camel.isValid() ? camel.getLocation().clone().add(0, 1.0, 0) : caster.getLocation();
                ejectAndRemoveCamel(null);
                try {
                    world.spawnParticle(Particle.DUST, loc, 28, 1.2, 0.9, 1.2, sandDust);
                    world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, loc, 14, 0.8, 0.6, 0.8, 0.04);
                    world.playSound(loc, Sound.BLOCK_SAND_BREAK, volume, 0.9f);
                } catch (Throwable ignored) {}
            }

            private void ejectAndRemoveCamel(Set<UUID> passengerIds) {
                if (camel.isValid()) {
                    for (Entity p : new ArrayList<>(camel.getPassengers())) {
                        if (passengerIds != null) {
                            passengerIds.add(p.getUniqueId());
                        }
                        camel.removePassenger(p);
                        p.setFallDistance(0f);
                    }
                    camel.remove();
                }
                trackedDisplays.remove(camel);
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private void triggerImpactExplosion(
            Player caster,
            World world,
            Location impactLoc,
            double radius,
            double damage,
            double knockup,
            double density,
            float volume,
            Set<UUID> immuneIds,
            List<Entity> trackedDisplays
    ) {
        // Sat thuong AoE + hat tung kieu Bijan + giam giap (khong gay hai cho caster/dong doi tren xe)
        for (Entity entity : world.getNearbyEntities(impactLoc, radius, radius * 0.75, radius)) {
            if (!(entity instanceof LivingEntity target)) continue;
            if (immuneIds.contains(target.getUniqueId())) continue;
            if (!target.isValid() || target.isDead()) continue;
            if (!protection.canDamageEntity(caster, target)) continue;

            double distSq = target.getLocation().distanceSquared(impactLoc);
            if (distSq > radius * radius) continue;

            target.damage(damage, caster);
            Vector push = target.getLocation().toVector().subtract(impactLoc.toVector()).setY(0);
            if (push.lengthSquared() < 1e-4) {
                push = new Vector(RANDOM.nextDouble() - 0.5, 0, RANDOM.nextDouble() - 0.5);
            }
            push.normalize().multiply(0.65).setY(knockup);
            target.setVelocity(push);
            target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 80, 1, false, true));
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1, false, true));
            target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 80, 0, false, false));
        }

        // Hieu ung no chan dong sa mac cuc hoanh trang (KHONG pha dia hinh)
        try {
            world.playSound(impactLoc, Sound.ENTITY_GENERIC_EXPLODE, volume * 1.8f, 0.72f);
            world.playSound(impactLoc, Sound.ENTITY_WARDEN_SONIC_BOOM, volume * 1.4f, 0.85f);
            world.playSound(impactLoc, Sound.ENTITY_IRON_GOLEM_DEATH, volume * 1.1f, 0.75f);

            world.spawnParticle(Particle.EXPLOSION_EMITTER, impactLoc.clone().add(0, 0.7, 0), 4, 1.1, 0.4, 1.1, 0);
            world.spawnParticle(Particle.SONIC_BOOM, impactLoc.clone().add(0, 1.1, 0), 2, 0.3, 0.2, 0.3, 0);
            spawnFlash(world, impactLoc.clone().add(0, 1.0, 0), 2, Color.fromRGB(251, 191, 36));
            world.spawnParticle(Particle.BLOCK, impactLoc.clone().add(0, 0.6, 0), Math.max(40, (int) (60 * density)),
                    radius * 0.45, 0.8, radius * 0.45, 0.25, Material.SANDSTONE.createBlockData());
            world.spawnParticle(Particle.DUST, impactLoc.clone().add(0, 0.8, 0), Math.max(50, (int) (75 * density)),
                    radius * 0.55, 1.1, radius * 0.55, 0, new Particle.DustOptions(Color.fromRGB(251, 191, 36), 2.3f));
            world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, impactLoc.clone().add(0, 0.9, 0), 32,
                    radius * 0.4, 0.9, radius * 0.4, 0.08);
        } catch (Throwable ignored) {}

        caster.sendActionBar(config.formatRaw("&6&lCHẤN ĐỘNG SA MẠC! &eĐã tông nổ mục tiêu!"));

        // Manh vo cat vang & sandstone bay ra ngoai + 3 vong song xung kich
        final List<BlockDisplay> debris = new ArrayList<>();
        final List<Vector> vels = new ArrayList<>();
        BlockData goldData = Material.GOLD_BLOCK.createBlockData();
        BlockData stoneData = Material.SANDSTONE.createBlockData();

        for (int i = 0; i < 16; i++) {
            double ang = (Math.PI * 2.0 * i) / 16.0 + RANDOM.nextDouble() * 0.25;
            double spd = 0.42 + RANDOM.nextDouble() * 0.45;
            Vector vel = new Vector(Math.cos(ang) * spd, 0.48 + RANDOM.nextDouble() * 0.48, Math.sin(ang) * spd);
            final BlockData data = (i % 3 == 0) ? goldData : stoneData;
            final float sc = (i % 3 == 0) ? 0.55f : 0.72f;
            BlockDisplay piece = world.spawn(impactLoc.clone().add(0, 0.8, 0), BlockDisplay.class, bd -> {
                bd.setBlock(data);
                bd.setBrightness(new Display.Brightness(15, 15));
                bd.setPersistent(false);
                bd.setTransformation(new Transformation(
                        new Vector3f(-sc / 2f, -sc / 2f, -sc / 2f),
                        new AxisAngle4f(0f, 0f, 1f, 0f),
                        new Vector3f(sc, sc, sc),
                        new AxisAngle4f(0f, 0f, 1f, 0f)
                ));
            });
            debris.add(piece);
            vels.add(vel);
            trackedDisplays.add(piece);
        }

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t <= 16) {
                    double p = t / 16.0;
                    drawCircle(world, impactLoc, 1.2 + p * radius * 1.65, Particle.DUST,
                            new Particle.DustOptions(Color.fromRGB(254, 240, 138), 2.3f), 0.18);
                    if (t >= 2 && t <= 14) {
                        double p2 = (t - 2) / 12.0;
                        drawCircle(world, impactLoc, 0.9 + p2 * radius * 1.35, Particle.DUST,
                                new Particle.DustOptions(Color.fromRGB(245, 158, 11), 2.2f), 0.35);
                    }
                    if (t >= 4 && t <= 15) {
                        double p3 = (t - 4) / 11.0;
                        drawCircle(world, impactLoc, 0.7 + p3 * radius * 1.1, Particle.DUST,
                                new Particle.DustOptions(Color.fromRGB(180, 83, 9), 2.1f), 0.52);
                    }
                }

                for (int i = 0; i < debris.size(); i++) {
                    BlockDisplay bd = debris.get(i);
                    if (!bd.isValid()) continue;
                    Vector v = vels.get(i);
                    v.setY(v.getY() - 0.06);
                    bd.teleport(bd.getLocation().add(v));
                }

                if (t >= 28) {
                    for (BlockDisplay bd : debris) {
                        if (bd.isValid()) bd.remove();
                        trackedDisplays.remove(bd);
                    }
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private Vector getHorizontalDir(Vector raw, Vector fallback) {
        if (raw == null) return fallback.clone();
        Vector flat = new Vector(raw.getX(), 0.0, raw.getZ());
        double lenSq = flat.lengthSquared();
        if (!Double.isFinite(lenSq) || lenSq < 1e-4) {
            return fallback.clone();
        }
        return flat.normalize();
    }

    private void spawnFlash(World world, Location loc, int count, Color color) {
        try {
            if (Particle.FLASH.getDataType() == Color.class) {
                world.spawnParticle(Particle.FLASH, loc, count, 0.35, 0.35, 0.35, 0.0, color);
            } else {
                world.spawnParticle(Particle.END_ROD, loc, count * 6, 0.35, 0.35, 0.35, 0.14);
            }
        } catch (IllegalArgumentException ignored) {}
    }

    private void drawCircle(World world, Location center, double radius, Particle particle, Object data, double yOffset) {
        int points = Math.max(18, (int) (radius * 6.5));
        for (int i = 0; i < points; i++) {
            double ang = (Math.PI * 2.0 * i) / points;
            double x = center.getX() + Math.cos(ang) * radius;
            double z = center.getZ() + Math.sin(ang) * radius;
            try {
                if (data != null) {
                    world.spawnParticle(particle, x, center.getY() + yOffset, z, 1, 0, 0, 0, 0, data);
                } else {
                    world.spawnParticle(particle, x, center.getY() + yOffset, z, 1, 0, 0, 0, 0.02);
                }
            } catch (IllegalArgumentException ignored) {}
        }
    }
}
