package vn.cavoi.ultimateskills.skills;

import vn.cavoi.ultimateskills.CaVoiUltimateSkills;
import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.manager.CooldownManager;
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
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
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
import java.util.Set;
import java.util.UUID;

/**
 * Skill 11: Hao Hoa (lay cam hung tu Florentino - nem hoa):
 * - Nem bong Tulip Hong (ItemDisplay) xoay tron toi da throw-range block voi vet canh hoa anh dao.
 * - Trung sinh vat/nguoi choi dau tien (hoac het tam / cham khoi dac): gay sat thuong, lam choang
 *   va roi ra 3 bong hoa phat sang xep thanh hinh tam giac deu xung quanh muc tieu.
 * - Chay nhat tung bong hoa: no canh hoa + am thanh chuong, tu dong luot ve phia ke dich,
 *   mua kiem chem cheo (SWEEP_ATTACK + canh hoa hong/vang), hoi mau, tang toc va dem combo 1/3 -> 3/3.
 * - Nhat du 3/3 bong hoa kich hoat don KET LIEU bung no anh dao hoang kim (+50% cam giac no luc).
 * - Khong pha huy dia hinh.
 */
public final class HaoHoaSkill {
    private static final SkillType TYPE = SkillType.HAO_HOA;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final CooldownManager cooldowns;
    private final ProtectionManager protection;

    public HaoHoaSkill(CaVoiUltimateSkills plugin, ConfigManager config, CooldownManager cooldowns, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.cooldowns = cooldowns;
        this.protection = protection;
    }

    private static Vector safeNormalize(Vector vec, Vector fallback) {
        if (vec == null || Double.isNaN(vec.getX()) || Double.isNaN(vec.getY()) || Double.isNaN(vec.getZ())
                || vec.lengthSquared() < 1e-4) {
            return fallback.clone();
        }
        return vec.clone().normalize();
    }

    private static final class FlowerPickup {
        final ItemDisplay display;
        final Location location;
        boolean picked = false;

        FlowerPickup(ItemDisplay display, Location location) {
            this.display = display;
            this.location = location;
        }
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final double throwRange = Math.max(6.0, config.getDouble(TYPE, "throw-range", 18.0));
        final double starMult = config.getActiveStarMultiplier(caster.getUniqueId());
        final double throwDamage = Math.max(0.0, config.getDouble(TYPE, "damage", 10.0) * starMult);
        final double flowerRadius = Math.max(2.0, config.getDouble(TYPE, "flower-radius", 3.8));
        final double flowerDurationSeconds = Math.max(2.5, config.getDouble(TYPE, "flower-duration-seconds", 6.0));
        final double slashDamage = Math.max(0.0, config.getDouble(TYPE, "slash-damage", 12.0) * starMult);
        final double stunSeconds = Math.max(0.3, config.getDouble(TYPE, "stun-seconds", 1.2));
        final double healPerFlower = Math.max(0.0, config.getDouble(TYPE, "heal-per-flower", 2.0));
        final double density = config.getDouble(TYPE, "particle-density", 1.25);
        final float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        final Particle.DustOptions pinkDust = new Particle.DustOptions(Color.fromRGB(244, 114, 182), 1.3f);
        final Particle.DustOptions lightPinkDust = new Particle.DustOptions(Color.fromRGB(251, 207, 232), 1.05f);
        final Particle.DustOptions goldDust = new Particle.DustOptions(Color.fromRGB(253, 224, 71), 1.4f);

        final Location start = caster.getEyeLocation().clone().add(0, -0.22, 0);
        final Vector dir = safeNormalize(caster.getLocation().getDirection(), new Vector(0, 0, 1));
        start.add(dir.clone().multiply(0.8));

        final ItemDisplay thrownFlower = world.spawn(start, ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.PINK_TULIP));
            d.setBrightness(new Display.Brightness(15, 15));
            d.setBillboard(Display.Billboard.FIXED);
            d.setInterpolationDuration(1);
            d.setInterpolationDelay(0);
            d.setViewRange(1.8f);
            d.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new AxisAngle4f(0f, 0f, 1f, 0f),
                    new Vector3f(1.25f, 1.25f, 1.25f),
                    new AxisAngle4f(0f, 1f, 0f, 0f)
            ));
        });
        trackedDisplays.add(thrownFlower);

        world.playSound(start, Sound.ENTITY_ARROW_SHOOT, volume * 0.9f, 1.45f);
        world.playSound(start, Sound.BLOCK_NOTE_BLOCK_CHIME, volume * 0.85f, 1.35f);
        caster.sendActionBar(config.formatRaw("&d&lHào Hoa &f· Đang ném hoa..."));

        final double speedPerTick = 1.55;
        final int maxTicks = Math.max(8, (int) Math.ceil(throwRange / speedPerTick));
        final UUID casterId = caster.getUniqueId();

        new BukkitRunnable() {
            int ticks = 0;
            boolean landed = false;
            Location current = start.clone();

            @Override
            public void run() {
                if (landed) {
                    cancel();
                    return;
                }
                try {
                    if (!caster.isOnline() || !world.equals(caster.getWorld()) || !thrownFlower.isValid()) {
                        landed = true;
                        cancel();
                        removeDisplay(thrownFlower, trackedDisplays);
                        return;
                    }

                    ticks++;
                    current.add(dir.clone().multiply(speedPerTick));

                    // Xoay bong hoa Tulip Hong muot ma tren khong
                    float spin = ticks * 0.65f;
                    thrownFlower.teleport(current);
                    thrownFlower.setTransformation(new Transformation(
                            new Vector3f(0f, 0f, 0f),
                            new AxisAngle4f(spin, 0f, 1f, 0f),
                            new Vector3f(1.28f, 1.28f, 1.28f),
                            new AxisAngle4f((float) (Math.PI * 0.35), 1f, 0f, 0f)
                    ));

                    // Vet canh hoa anh dao
                    world.spawnParticle(Particle.CHERRY_LEAVES, current, Math.max(2, (int) (3 * density)), 0.18, 0.18, 0.18, 0.04);
                    world.spawnParticle(Particle.DUST, current, Math.max(1, (int) (2 * density)), 0.12, 0.12, 0.12, pinkDust);

                    // Kiem tra trung sinh vat dau tien
                    LivingEntity hitTarget = null;
                    for (Entity e : world.getNearbyEntities(current, 1.45, 1.55, 1.45)) {
                        if (!(e instanceof LivingEntity target)) continue;
                        if (target.getUniqueId().equals(casterId)) continue;
                        if (target.isDead() || !target.isValid()) continue;
                        if (!protection.canDamageEntity(caster, target)) continue;
                        hitTarget = target;
                        break;
                    }

                    boolean hitBlock = current.getBlock().getType().isSolid();
                    if (hitTarget != null || hitBlock || ticks >= maxTicks) {
                        landed = true;
                        cancel();
                        removeDisplay(thrownFlower, trackedDisplays);

                        Location bloomCenter = (hitTarget != null ? hitTarget.getLocation() : current).clone();
                        if (hitTarget != null) {
                            applyInitialHitAndStun(caster, hitTarget, throwDamage, stunSeconds, pinkDust, goldDust, density, volume);
                            // CHI KHI BAN TRUNG MUC TIEU MOI ROI 3 BONG HOA CHO NHAT
                            spawnFlowerTriangle(
                                    caster, world, bloomCenter, hitTarget,
                                    flowerRadius, flowerDurationSeconds, slashDamage, healPerFlower,
                                    pinkDust, lightPinkDust, goldDust, density, volume, trackedDisplays
                            );
                        } else {
                            world.spawnParticle(Particle.CHERRY_LEAVES, bloomCenter, Math.max(10, (int) (18 * density)), 0.55, 0.45, 0.55, 0.08);
                            world.spawnParticle(Particle.DUST, bloomCenter, Math.max(8, (int) (14 * density)), 0.5, 0.4, 0.5, pinkDust);
                            world.playSound(bloomCenter, Sound.BLOCK_AMETHYST_BLOCK_CHIME, volume * 0.9f, 1.35f);
                            caster.sendActionBar(config.formatRaw("&7Ném hoa hụt mục tiêu — không rơi hoa."));
                        }
                    }
                } catch (Exception ex) {
                    landed = true;
                    cancel();
                    removeDisplay(thrownFlower, trackedDisplays);
                    plugin.getLogger().warning("[HaoHoa] Loi khi nem hoa: " + ex.getMessage());
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);

        return true;
    }

    private void applyInitialHitAndStun(
            Player caster,
            LivingEntity target,
            double damage,
            double stunSeconds,
            Particle.DustOptions pinkDust,
            Particle.DustOptions goldDust,
            double density,
            float volume
    ) {
        World world = target.getWorld();
        Location loc = target.getLocation().clone().add(0, 1.15, 0);

        if (damage > 0) {
            target.damage(damage, caster);
        }
        int stunTicks = Math.max(8, (int) Math.round(stunSeconds * 20.0));
        target.setVelocity(new Vector(0, 0, 0));
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, stunTicks, 255, false, false, true));
        target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, stunTicks, 1, false, false, true));
        target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, stunTicks, 128, false, false, false));
        target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, Math.min(20, stunTicks), 0, false, false, false));

        world.spawnParticle(Particle.CHERRY_LEAVES, loc, Math.max(16, (int) (26 * density)), 0.7, 0.7, 0.7, 0.12);
        world.spawnParticle(Particle.DUST, loc, Math.max(12, (int) (20 * density)), 0.55, 0.55, 0.55, pinkDust);
        world.spawnParticle(Particle.DUST, loc, Math.max(6, (int) (10 * density)), 0.45, 0.45, 0.45, goldDust);
        spawnFlash(world, loc, 1, Color.fromRGB(249, 168, 212));
        world.playSound(loc, Sound.BLOCK_AMETHYST_BLOCK_CHIME, volume * 1.1f, 1.55f);
        world.playSound(loc, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, volume * 0.9f, 1.3f);

        caster.sendActionBar(config.formatRaw("&d&lTrúng Hoa! &eChoáng " + stunSeconds + "s &f· Nhặt &d3 bông hoa&f để múa chém!"));
    }

    private void spawnFlowerTriangle(
            Player caster,
            World world,
            Location center,
            LivingEntity primaryTarget,
            double radius,
            double durationSeconds,
            double slashDamage,
            double healPerFlower,
            Particle.DustOptions pinkDust,
            Particle.DustOptions lightPinkDust,
            Particle.DustOptions goldDust,
            double density,
            float volume,
            List<Entity> trackedDisplays
    ) {
        final List<FlowerPickup> flowers = new ArrayList<>(3);
        double baseAngle = Math.atan2(
                caster.getLocation().getZ() - center.getZ(),
                caster.getLocation().getX() - center.getX()
        );
        for (int i = 0; i < 3; i++) {
            double ang = baseAngle + (i * Math.PI * 2.0) / 3.0;
            Location fLoc = new Location(
                    world,
                    center.getX() + Math.cos(ang) * radius,
                    findGroundY(world, center.getX() + Math.cos(ang) * radius, center.getY(), center.getZ() + Math.sin(ang) * radius) + 0.55,
                    center.getZ() + Math.sin(ang) * radius
            );
            ItemDisplay display = world.spawn(fLoc, ItemDisplay.class, d -> {
                d.setItemStack(new ItemStack(Material.PINK_TULIP));
                d.setBrightness(new Display.Brightness(15, 15));
                d.setGlowing(true);
                d.setBillboard(Display.Billboard.FIXED);
                d.setInterpolationDuration(2);
                d.setInterpolationDelay(0);
                d.setViewRange(1.8f);
                d.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new AxisAngle4f(0f, 0f, 1f, 0f),
                        new Vector3f(1.15f, 1.15f, 1.15f),
                        new AxisAngle4f(0f, 1f, 0f, 0f)
                ));
            });
            trackedDisplays.add(display);
            flowers.add(new FlowerPickup(display, fLoc));
            world.spawnParticle(Particle.CHERRY_LEAVES, fLoc, 8, 0.3, 0.3, 0.3, 0.05);
        }

        final int maxTicks = Math.max(40, (int) Math.round(durationSeconds * 20.0));
        final UUID casterId = caster.getUniqueId();
        final double pickupDistSq = 2.35 * 2.35;

        new BukkitRunnable() {
            int ticks = 0;
            int pickedCount = 0;
            boolean finished = false;

            @Override
            public void run() {
                if (finished) {
                    cancel();
                    return;
                }
                try {
                    ticks++;
                    if (!caster.isOnline() || !world.equals(caster.getWorld()) || ticks >= maxTicks || pickedCount >= 3) {
                        finished = true;
                        cancel();
                        for (FlowerPickup f : flowers) {
                            removeDisplay(f.display, trackedDisplays);
                        }
                        return;
                    }

                    Location playerLoc = caster.getLocation();
                    for (FlowerPickup f : flowers) {
                        if (f.picked) continue;
                        if (!f.display.isValid()) {
                            f.picked = true;
                            continue;
                        }

                        // Hieu ung hoa noi va xoay tron
                        double bobY = Math.sin(ticks * 0.22 + f.location.getX()) * 0.16;
                        Location showLoc = f.location.clone().add(0, bobY, 0);
                        f.display.teleport(showLoc);
                        f.display.setTransformation(new Transformation(
                                new Vector3f(0f, 0f, 0f),
                                new AxisAngle4f(ticks * 0.18f, 0f, 1f, 0f),
                                new Vector3f(1.18f, 1.18f, 1.18f),
                                new AxisAngle4f(0.18f, 0f, 0f, 1f)
                        ));

                        if (ticks % 3 == 0) {
                            drawCircle(world, f.location, 1.05, Particle.DUST, lightPinkDust, -0.35);
                            world.spawnParticle(Particle.CHERRY_LEAVES, showLoc.clone().add(0, 0.3, 0), Math.max(1, (int) (2 * density)), 0.28, 0.2, 0.28, 0.03);
                        }

                        // Kiem tra nguoi choi cham vao bong hoa
                        double dx = playerLoc.getX() - f.location.getX();
                        double dz = playerLoc.getZ() - f.location.getZ();
                        double dy = Math.abs(playerLoc.getY() - f.location.getY());
                        if ((dx * dx + dz * dz) <= pickupDistSq && dy <= 2.6) {
                            f.picked = true;
                            pickedCount++;
                            removeDisplay(f.display, trackedDisplays);
                            boolean isFinisher = (pickedCount >= 3);
                            performFlowerDashSlash(
                                    caster, world, f.location, primaryTarget, casterId,
                                    slashDamage, healPerFlower, pickedCount, isFinisher,
                                    pinkDust, goldDust, density, volume
                            );
                        }
                    }

                    if (pickedCount >= 3) {
                        finished = true;
                        cancel();
                        for (FlowerPickup f : flowers) {
                            removeDisplay(f.display, trackedDisplays);
                        }
                    }
                } catch (Exception ex) {
                    finished = true;
                    cancel();
                    for (FlowerPickup f : flowers) {
                        removeDisplay(f.display, trackedDisplays);
                    }
                    plugin.getLogger().warning("[HaoHoa] Loi vong hoa: " + ex.getMessage());
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void performFlowerDashSlash(
            Player caster,
            World world,
            Location pickupLoc,
            LivingEntity primaryTarget,
            UUID casterId,
            double slashDamage,
            double healPerFlower,
            int comboStep,
            boolean isFinisher,
            Particle.DustOptions pinkDust,
            Particle.DustOptions goldDust,
            double density,
            float volume
    ) {
        // Tim muc tieu gan nhat de tu dong luot toi chem
        LivingEntity slashTarget = null;
        if (primaryTarget != null && primaryTarget.isValid() && !primaryTarget.isDead()
                && primaryTarget.getWorld().equals(world)
                && primaryTarget.getLocation().distanceSquared(caster.getLocation()) <= 9.0 * 9.0
                && protection.canDamageEntity(caster, primaryTarget)) {
            slashTarget = primaryTarget;
        } else {
            double bestSq = 8.5 * 8.5;
            for (Entity e : world.getNearbyEntities(caster.getLocation(), 8.5, 4.5, 8.5)) {
                if (!(e instanceof LivingEntity le)) continue;
                if (le.getUniqueId().equals(casterId) || le.isDead() || !le.isValid()) continue;
                if (!protection.canDamageEntity(caster, le)) continue;
                double dSq = le.getLocation().distanceSquared(caster.getLocation());
                if (dSq < bestSq) {
                    bestSq = dSq;
                    slashTarget = le;
                }
            }
        }

        // Tu dong luot (dash) ve phia muc tieu hoac huong nhin
        Vector dashDir;
        if (slashTarget != null) {
            dashDir = safeNormalize(
                    slashTarget.getLocation().toVector().subtract(caster.getLocation().toVector()).setY(0),
                    caster.getLocation().getDirection().setY(0)
            );
        } else {
            dashDir = safeNormalize(caster.getLocation().getDirection().setY(0), new Vector(0, 0, 1));
        }
        caster.setVelocity(dashDir.multiply(isFinisher ? 1.15 : 0.95).setY(0.18));
        caster.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 1, false, false, true));

        // Hoi mau moi lan nhat hoa
        if (healPerFlower > 0) {
            AttributeInstance maxHpAttr = caster.getAttribute(Attribute.MAX_HEALTH);
            double maxHp = maxHpAttr != null ? maxHpAttr.getValue() : 20.0;
            caster.setHealth(Math.min(maxHp, caster.getHealth() + healPerFlower));
        }

        // Hieu ung no hoa tai diem nhat
        world.spawnParticle(Particle.CHERRY_LEAVES, pickupLoc, Math.max(14, (int) (22 * density)), 0.65, 0.55, 0.65, 0.14);
        world.spawnParticle(Particle.DUST, pickupLoc, Math.max(10, (int) (16 * density)), 0.5, 0.4, 0.5, isFinisher ? goldDust : pinkDust);
        world.playSound(pickupLoc, Sound.BLOCK_NOTE_BLOCK_CHIME, volume * 1.1f, 1.1f + comboStep * 0.22f);
        world.playSound(pickupLoc, Sound.ENTITY_PLAYER_ATTACK_SWEEP, volume * 1.15f, isFinisher ? 0.95f : 1.25f);

        // Quet kiem cheo & gay sat thuong AoE ngan quanh duong chem
        Location slashCenter = slashTarget != null
                ? slashTarget.getLocation().clone().add(0, 1.2, 0)
                : caster.getLocation().clone().add(dashDir.clone().multiply(2.0)).add(0, 1.2, 0);

        drawDiagonalSlash(world, slashCenter, dashDir, isFinisher, pinkDust, goldDust);
        world.spawnParticle(Particle.SWEEP_ATTACK, slashCenter, isFinisher ? 4 : 2, 0.55, 0.35, 0.55, 0.0);

        double actualDamage = isFinisher ? slashDamage * 1.5 : slashDamage;
        double hitRadius = isFinisher ? 4.4 : 3.2;
        Set<UUID> damaged = new HashSet<>();
        for (Entity e : world.getNearbyEntities(slashCenter, hitRadius, 3.0, hitRadius)) {
            if (!(e instanceof LivingEntity target)) continue;
            if (target.getUniqueId().equals(casterId) || target.isDead() || !target.isValid()) continue;
            if (!damaged.add(target.getUniqueId())) continue;
            if (!protection.canDamageEntity(caster, target)) continue;
            if (actualDamage > 0) {
                target.damage(actualDamage, caster);
            }
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, isFinisher ? 35 : 18, 1, false, false, true));
        }

        if (isFinisher) {
            double reduceSec = Math.max(0.0, config.getDouble(TYPE, "cooldown-reduce-on-full-combo", 3.0));
            if (reduceSec > 0) {
                cooldowns.reduceCooldown(casterId, TYPE, reduceSec);
            }
            String reduceText = Math.abs(reduceSec - Math.rint(reduceSec)) < 0.05
                    ? String.valueOf((long) Math.rint(reduceSec))
                    : String.format(java.util.Locale.US, "%.1f", reduceSec);
            spawnFlash(world, slashCenter, 2, Color.fromRGB(253, 224, 71));
            world.spawnParticle(Particle.CHERRY_LEAVES, slashCenter, Math.max(30, (int) (45 * density)), 1.6, 1.1, 1.6, 0.18);
            drawCircle(world, slashCenter, 4.2, Particle.DUST, goldDust, -0.95);
            drawCircle(world, slashCenter, 3.2, Particle.DUST, pinkDust, -0.85);
            world.playSound(slashCenter, Sound.ENTITY_PLAYER_LEVELUP, volume * 0.9f, 1.35f);
            caster.sendActionBar(config.formatRaw("&6&lKẾT LIỄU HOA 3/3! &d+" + healPerFlower + " HP &eChém bùng nổ &f(" + actualDamage + " HP) &a-" + reduceText + "s hồi chiêu"));
        } else {
            caster.sendActionBar(config.formatRaw("&d&lMúa Hoa " + comboStep + "/3 &f· Lướt chém &e" + actualDamage + " HP &f· &a+" + healPerFlower + " HP"));
        }
    }

    private void drawDiagonalSlash(
            World world,
            Location center,
            Vector forward,
            boolean isFinisher,
            Particle.DustOptions pinkDust,
            Particle.DustOptions goldDust
    ) {
        Vector right = safeNormalize(forward.clone().crossProduct(new Vector(0, 1, 0)), new Vector(1, 0, 0));
        double halfLen = isFinisher ? 2.6 : 1.9;
        int steps = isFinisher ? 18 : 12;
        for (int i = 0; i <= steps; i++) {
            double t = (i / (double) steps) * 2.0 - 1.0;
            Vector offset = right.clone().multiply(t * halfLen)
                    .add(forward.clone().multiply(Math.cos(t * Math.PI * 0.5) * 0.75))
                    .add(new Vector(0, t * (isFinisher ? 0.95 : 0.7), 0));
            Location p = center.clone().add(offset);
            try {
                world.spawnParticle(Particle.DUST, p, 1, 0.04, 0.04, 0.04, (isFinisher && i % 2 == 0) ? goldDust : pinkDust);
                if (i % 3 == 0) {
                    world.spawnParticle(Particle.CHERRY_LEAVES, p, 1, 0.05, 0.05, 0.05, 0.02);
                }
            } catch (IllegalArgumentException ignored) {}
        }
    }

    private double findGroundY(World world, double x, double approxY, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int startY = (int) Math.floor(approxY) + 2;
        for (int y = startY; y >= startY - 6; y--) {
            if (world.getBlockAt(bx, y, bz).getType().isSolid() && !world.getBlockAt(bx, y + 1, bz).getType().isSolid()) {
                return y + 1.0;
            }
        }
        return approxY;
    }

    private void removeDisplay(Entity entity, List<Entity> trackedDisplays) {
        if (entity != null && entity.isValid()) {
            entity.remove();
        }
        if (entity != null) {
            trackedDisplays.remove(entity);
        }
    }

    private void spawnFlash(World world, Location loc, int count, Color color) {
        try {
            if (Particle.FLASH.getDataType() == Color.class) {
                world.spawnParticle(Particle.FLASH, loc, count, 0.25, 0.25, 0.25, 0.0, color);
            } else {
                world.spawnParticle(Particle.END_ROD, loc, count * 6, 0.25, 0.25, 0.25, 0.12);
            }
        } catch (IllegalArgumentException ignored) {}
    }

    private void drawCircle(World world, Location center, double radius, Particle particle, Object data, double yOffset) {
        int points = Math.max(12, (int) (radius * 10));
        for (int i = 0; i < points; i++) {
            double ang = (Math.PI * 2.0 * i) / points;
            double x = center.getX() + Math.cos(ang) * radius;
            double z = center.getZ() + Math.sin(ang) * radius;
            try {
                if (data != null) {
                    world.spawnParticle(particle, x, center.getY() + yOffset, z, 1, 0, 0, 0, 0, data);
                } else {
                    world.spawnParticle(particle, x, center.getY() + yOffset, z, 1, 0, 0, 0, 0.01);
                }
            } catch (IllegalArgumentException ignored) {}
        }
    }
}
