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
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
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
 * Skill 12: Quy Cao - "Kon!" (lay cam hung tu Fox Devil cua Aki Hayakawa - Chainsaw Man):
 * - Khoa muc tieu sinh vat/nguoi choi truoc tam nhin (hoac diem nhin tren mat dat).
 * - Vong an chu do sam no duoi chan muc tieu, dau Quy Cao trang-do khong lo (tai nhon, mat do ruc,
 *   ham tren/duoi gan rang nanh sac) lao tu mat dat len voi mieng ha rong.
 * - Ham sap lai ("Kon!"): gay sat thuong AoE * starMult, choang cung va chay mau (WITHER).
 * - Sau do thu nho dan roi bien mat sach se, khong pha huy dia hinh.
 */
public final class QuyCaoSkill {
    private static final SkillType TYPE = SkillType.QUY_CAO;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public QuyCaoSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    private static final class FoxPart {
        final BlockDisplay display;
        final Vector3f localPos;
        final Vector3f localScale;
        final float basePitch;
        final float baseYaw;
        final float baseRoll;
        final int jawGroup; // 0 = cranium/upper, -1 = lower jaw

        FoxPart(BlockDisplay display, Vector3f localPos, Vector3f localScale, float basePitch, float baseYaw, float baseRoll, int jawGroup) {
            this.display = display;
            this.localPos = localPos;
            this.localScale = localScale;
            this.basePitch = basePitch;
            this.baseYaw = baseYaw;
            this.baseRoll = baseRoll;
            this.jawGroup = jawGroup;
        }
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final UUID casterId = caster.getUniqueId();
        final double starMult = config.getActiveStarMultiplier(casterId);
        final double targetRange = Math.max(6.0, config.getDouble(TYPE, "target-range", 24.0));
        final double biteRadius = Math.max(2.5, config.getDouble(TYPE, "bite-radius", 4.5));
        final double headScale = Math.max(0.8, Math.min(3.5, config.getDouble(TYPE, "head-scale", 2.15)));
        final double stunSeconds = Math.max(0.2, config.getDouble(TYPE, "stun-seconds", 1.5));
        final double bleedSeconds = Math.max(0.5, config.getDouble(TYPE, "bleed-seconds", 4.0));
        final double damage = Math.max(0.0, config.getDouble(TYPE, "damage", 30.0) * starMult);
        final double density = config.getDouble(TYPE, "particle-density", 1.25);
        final float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        final Location targetLoc = resolveTargetLocation(caster, targetRange);
        final double groundY = findGroundY(world, targetLoc.getX(), targetLoc.getY(), targetLoc.getZ());
        final Location baseCenter = new Location(world, targetLoc.getX(), groundY, targetLoc.getZ());

        // Huong nhin tu nguoi thi trien toi muc tieu de tinh goc lao cheo tu mat dat
        Vector lookDir = baseCenter.toVector().subtract(caster.getLocation().toVector()).setY(0);
        if (lookDir.lengthSquared() < 1e-4) {
            lookDir = caster.getLocation().getDirection().setY(0);
        }
        if (lookDir.lengthSquared() < 1e-4) {
            lookDir = new Vector(0, 0, 1);
        }
        lookDir.normalize();
        final Vector rightDir = new Vector(-lookDir.getZ(), 0, lookDir.getX()).normalize();
        // Lao thang-cheo tu ben hong sat duoi chan muc tieu (goc nhin ngang cuc ngau)
        final Vector lungeDir = rightDir.clone().multiply(-0.95).add(lookDir.clone().multiply(-0.30)).normalize();
        final float facingYaw = (float) Math.atan2(lungeDir.getX(), lungeDir.getZ());
        final Location eruptCenter = baseCenter.clone().add(lungeDir.clone().multiply(-0.95 * headScale));
        eruptCenter.setY(findGroundY(world, eruptCenter.getX(), groundY, eruptCenter.getZ()));

        final Particle.DustOptions crimsonDust = new Particle.DustOptions(Color.fromRGB(220, 20, 42), 1.85f);
        final Particle.DustOptions darkBloodDust = new Particle.DustOptions(Color.fromRGB(110, 0, 18), 2.15f);
        final Particle.DustOptions brightBloodDust = new Particle.DustOptions(Color.fromRGB(255, 36, 62), 1.45f);
        final Particle.DustOptions darkDust = new Particle.DustOptions(Color.fromRGB(24, 12, 22), 1.45f);
        final Particle.DustOptions whiteDust = new Particle.DustOptions(Color.fromRGB(248, 250, 252), 1.25f);
        final org.bukkit.block.data.BlockData bloodBlockData = Material.REDSTONE_BLOCK.createBlockData();

        // Xay dung dau Quy Cao (BlockDisplay) tai baseCenter — bo phan duoi/co sau
        final List<FoxPart> parts = new ArrayList<>();
        // --- Phan dau tren & mom dai (jawGroup = 0) ---
        addPart(world, baseCenter, parts, trackedDisplays, Material.WHITE_CONCRETE, 0f, 1.38f, -0.35f, 2.45f, 1.62f, 2.35f, 0f, 0f, 0f, 0); // hop so
        addPart(world, baseCenter, parts, trackedDisplays, Material.QUARTZ_BLOCK, 0f, 1.18f, 1.55f, 1.62f, 1.04f, 2.95f, 0.05f, 0f, 0f, 0); // mom tren dai
        addPart(world, baseCenter, parts, trackedDisplays, Material.BONE_BLOCK, 0f, 1.16f, 3.15f, 1.08f, 0.68f, 1.15f, 0.07f, 0f, 0f, 0); // chot mui
        addPart(world, baseCenter, parts, trackedDisplays, Material.BLACK_CONCRETE, 0f, 1.24f, 3.72f, 0.60f, 0.46f, 0.48f, 0f, 0f, 0f, 0); // chop mui den
        // Vang do / hong ben trong mieng tren
        addPart(world, baseCenter, parts, trackedDisplays, Material.NETHER_WART_BLOCK, 0f, 0.56f, 1.45f, 1.48f, 0.28f, 2.95f, 0f, 0f, 0f, 0);
        // Ma do sam (dau an dac trung)
        for (float side : new float[]{-1f, 1f}) {
            addPart(world, baseCenter, parts, trackedDisplays, Material.RED_NETHER_BRICKS, side * 1.18f, 0.98f, 0.55f, 0.28f, 0.42f, 1.95f, 0f, side * 0.14f, 0f, 0);
            // Mat do ruc xech vao trong
            addPart(world, baseCenter, parts, trackedDisplays, Material.REDSTONE_BLOCK, side * 0.98f, 1.58f, 0.85f, 0.58f, 0.36f, 0.34f, 0.1f, side * 0.18f, -side * 0.28f, 0);
            // Long may den
            addPart(world, baseCenter, parts, trackedDisplays, Material.BLACK_CONCRETE, side * 0.96f, 1.82f, 0.85f, 0.70f, 0.16f, 0.42f, 0.1f, side * 0.18f, -side * 0.32f, 0);
            // Tai cao nhon (trang ngoai + do trong)
            addPart(world, baseCenter, parts, trackedDisplays, Material.WHITE_CONCRETE, side * 0.98f, 2.75f, -0.62f, 0.82f, 2.05f, 0.64f, -0.26f, side * 0.12f, -side * 0.18f, 0);
            addPart(world, baseCenter, parts, trackedDisplays, Material.WHITE_CONCRETE, side * 1.16f, 3.85f, -0.92f, 0.48f, 1.25f, 0.44f, -0.29f, side * 0.12f, -side * 0.2f, 0);
            addPart(world, baseCenter, parts, trackedDisplays, Material.REDSTONE_BLOCK, side * 0.98f, 2.75f, -0.32f, 0.44f, 1.6f, 0.18f, -0.26f, side * 0.12f, -side * 0.18f, 0);
            // Chum long bo 2 ben
            addPart(world, baseCenter, parts, trackedDisplays, Material.BONE_BLOCK, side * 1.56f, 1.12f, -0.82f, 0.78f, 0.76f, 1.35f, 0f, side * 0.35f, -side * 0.15f, 0);
        }
        // Rang nanh ham tren (6 cap trai dai theo mom dai)
        float[] upperFangX = {-0.68f, -0.58f, -0.34f, 0f, 0.34f, 0.58f, 0.68f};
        float[] upperFangZ = {0.95f, 1.78f, 2.52f, 3.12f, 2.52f, 1.78f, 0.95f};
        for (int i = 0; i < upperFangX.length; i++) {
            float fh = (i == 1 || i == 5) ? 0.86f : 0.52f;
            addPart(world, baseCenter, parts, trackedDisplays, Material.QUARTZ_BLOCK, upperFangX[i], 0.56f - fh * 0.45f, upperFangZ[i], 0.22f, fh, 0.24f, 0.08f, 0f, 0f, 0);
        }

        // --- Ham duoi dai co ban le dong mo (jawGroup = -1) ---
        addPart(world, baseCenter, parts, trackedDisplays, Material.WHITE_CONCRETE, 0f, -0.15f, 1.45f, 1.52f, 0.54f, 3.35f, 0f, 0f, 0f, -1);
        addPart(world, baseCenter, parts, trackedDisplays, Material.NETHER_WART_BLOCK, 0f, 0.12f, 1.38f, 1.30f, 0.22f, 3.05f, 0f, 0f, 0f, -1);
        for (int i = 0; i < upperFangX.length; i++) {
            float fh = (i == 1 || i == 5) ? 0.68f : 0.44f;
            addPart(world, baseCenter, parts, trackedDisplays, Material.QUARTZ_BLOCK, upperFangX[i] * 0.92f, 0.26f + fh * 0.45f, upperFangZ[i] - 0.15f, 0.2f, fh, 0.22f, -0.06f, 0f, 0f, -1);
        }

        // Phat am thanh & thong bao "Kon!"
        world.playSound(caster.getLocation(), Sound.ENTITY_FOX_AGGRO, volume * 1.25f, 0.65f);
        world.playSound(eruptCenter, Sound.ENTITY_RAVAGER_ROAR, volume * 1.25f, 1.05f);
        caster.sendActionBar(config.formatRaw("&c&l「KON!」 &fQuỷ Cáo lao lên cắn xéo từ bên cạnh chân!"));
        drawCircle(world, eruptCenter, biteRadius * 1.02, Particle.DUST, crimsonDust, 0.14);
        drawCircle(world, eruptCenter, biteRadius * 0.70, Particle.DUST, darkDust, 0.22);
        drawCircle(world, baseCenter, biteRadius * 0.56, Particle.DUST, darkBloodDust, 0.16);

        final int burstTicks = 9;      // 0.0 -> 0.45s: lao xéo từ bên cạnh dưới chân lên há miệng rộng
        final int biteTick = 13;       // 0.65s: hàm sập mạnh chéo lên trên ("Kon!") + MÁU BẮN TUNG TÓE
        final int holdEndTick = 30;    // 1.5s: giữ chặt trên mục tiêu kèm tia máu phụ
        final int totalTicks = 46;     // 2.3s: rút chéo xuống vòng tròn đỏ bên cạnh và biến mất

        final Vector3f pivot = new Vector3f(0f, 0.45f, -0.15f);
        final float startBack = (float) (2.35 * headScale);
        final float burstBack = (float) (1.20 * headScale);
        final float biteBack = (float) (0.62 * headScale);
        final float startY = (float) (-4.3 * headScale);
        final float burstY = (float) (-1.45 * headScale);
        final float biteY = (float) (-0.92 * headScale);
        final float startPitch = -1.42f;
        final float burstPitch = -1.18f; // lao xéo đứng lên từ bên cạnh chân
        final float bitePitch = -1.06f;  // sập hàm góc bên cạnh cực sắc nét

        new BukkitRunnable() {
            int tick = 0;
            boolean bitten = false;

            @Override
            public void run() {
                tick++;
                if (tick > totalTicks) {
                    cleanupParts(parts, trackedDisplays);
                    cancel();
                    return;
                }

                float scaleFactor = (float) headScale;
                float backDist;
                float liftY;
                float headPitch;
                float jawOpenRad;

                if (tick <= burstTicks) {
                    float p = tick / (float) burstTicks;
                    float ease = 1f - (1f - p) * (1f - p) * (1f - p);
                    scaleFactor *= (0.55f + 0.45f * ease);
                    backDist = startBack + (burstBack - startBack) * ease;
                    liftY = startY + (burstY - startY) * ease;
                    headPitch = startPitch + (burstPitch - startPitch) * ease;
                    jawOpenRad = 1.08f * ease;
                } else if (tick <= biteTick) {
                    float p = (tick - burstTicks) / (float) (biteTick - burstTicks);
                    float snap = p * p;
                    backDist = burstBack + (biteBack - burstBack) * snap;
                    liftY = burstY + (biteY - burstY) * snap;
                    headPitch = burstPitch + (bitePitch - burstPitch) * snap;
                    jawOpenRad = 1.08f * (1f - snap);
                } else if (tick <= holdEndTick) {
                    float p = (tick - biteTick) / (float) (holdEndTick - biteTick);
                    backDist = biteBack;
                    liftY = biteY + (float) Math.sin(p * Math.PI * 2.0) * 0.08f;
                    headPitch = bitePitch + (float) Math.sin(p * Math.PI * 2.0) * 0.02f;
                    jawOpenRad = 0.04f;
                } else {
                    float p = (tick - holdEndTick) / (float) (totalTicks - holdEndTick);
                    float ease = p * p;
                    scaleFactor = Math.max(0.02f, (float) headScale * (1f - ease));
                    backDist = biteBack + (startBack - biteBack) * ease;
                    liftY = biteY + (startY - biteY) * ease;
                    headPitch = bitePitch - 0.34f * ease;
                    jawOpenRad = 0.05f;
                }

                Vector3f worldOffset = new Vector3f(
                        (float) (-lungeDir.getX() * backDist),
                        liftY,
                        (float) (-lungeDir.getZ() * backDist)
                );
                updateFoxPose(parts, facingYaw, headPitch, jawOpenRad, scaleFactor, worldOffset, pivot);

                if (tick % 2 == 0) {
                    drawCircle(world, eruptCenter, biteRadius * 0.88, Particle.DUST, crimsonDust, 0.22);
                    world.spawnParticle(Particle.SMOKE, eruptCenter.clone().add(0, 0.6, 0), Math.max(8, (int) (14 * density)), 1.6, 0.8, 1.6, 0.05);
                }

                // Tia mau ban phu sau cu ngoam (ticks 14..24)
                if (tick > biteTick && tick <= biteTick + 11 && tick % 2 == 0) {
                    Location sprayLoc = baseCenter.clone().add(0, 1.35, 0);
                    world.spawnParticle(Particle.BLOCK, sprayLoc, Math.max(12, (int) (20 * density)), 0.95, 0.65, 0.95, 0.35, bloodBlockData);
                    world.spawnParticle(Particle.DUST, sprayLoc, Math.max(16, (int) (26 * density)), 1.65, 0.95, 1.65, darkBloodDust);
                    world.spawnParticle(Particle.DUST, sprayLoc, Math.max(12, (int) (20 * density)), 1.45, 0.85, 1.45, brightBloodDust);
                }

                if (!bitten && tick >= biteTick) {
                    bitten = true;
                    Location biteLoc = baseCenter.clone().add(0, 1.35, 0);
                    world.playSound(biteLoc, Sound.ENTITY_FOX_BITE, volume * 1.4f, 0.52f);
                    world.playSound(biteLoc, Sound.ENTITY_GENERIC_EXPLODE, volume * 1.2f, 1.1f);
                    world.playSound(biteLoc, Sound.ENTITY_PLAYER_ATTACK_CRIT, volume * 1.3f, 0.72f);

                    // --- HIEU UNG MAU BAN TUNG TOE ---
                    world.spawnParticle(Particle.BLOCK, biteLoc, Math.max(60, (int) (95 * density)), 1.15, 0.85, 1.15, 0.65, bloodBlockData);
                    world.spawnParticle(Particle.DUST, biteLoc, Math.max(45, (int) (75 * density)), 2.25, 1.55, 2.25, crimsonDust);
                    world.spawnParticle(Particle.DUST, biteLoc, Math.max(35, (int) (55 * density)), 2.1, 1.35, 2.1, darkBloodDust);
                    world.spawnParticle(Particle.DUST, biteLoc, Math.max(25, (int) (40 * density)), 1.9, 1.25, 1.9, brightBloodDust);
                    world.spawnParticle(Particle.DAMAGE_INDICATOR, biteLoc, Math.max(14, (int) (22 * density)), 1.35, 0.95, 1.35, 0.25);
                    world.spawnParticle(Particle.DUST, biteLoc, Math.max(12, (int) (18 * density)), 1.5, 1.0, 1.5, whiteDust);
                    world.spawnParticle(Particle.EXPLOSION, biteLoc, 2, 0.8, 0.6, 0.8, 0.05);
                    world.spawnParticle(Particle.SWEEP_ATTACK, biteLoc, 5, 1.25, 0.65, 1.25, 0.0);
                    // Vung mau ban loang ra xung quanh mat dat
                    drawCircle(world, baseCenter, biteRadius * 1.18, Particle.DUST, darkBloodDust, 0.12);
                    drawCircle(world, baseCenter, biteRadius * 0.78, Particle.DUST, crimsonDust, 0.14);
                    drawCircle(world, baseCenter, biteRadius * 0.45, Particle.DUST, brightBloodDust, 0.16);
                    // Cac giot mau ban theo hinh quat sang 2 ben ham
                    for (int i = 0; i < 16; i++) {
                        double ang = (Math.PI * 2.0 * i) / 16.0;
                        double r = 1.2 + (i % 3) * 1.15;
                        Location splat = baseCenter.clone().add(Math.cos(ang) * r, 0.14, Math.sin(ang) * r);
                        world.spawnParticle(Particle.BLOCK, splat, 6, 0.22, 0.12, 0.22, 0.18, bloodBlockData);
                    }

                    int stunTicks = Math.max(10, (int) Math.round(stunSeconds * 20.0));
                    int bleedTicks = Math.max(20, (int) Math.round(bleedSeconds * 20.0));

                    Set<UUID> hit = new HashSet<>();
                    for (Entity e : world.getNearbyEntities(biteLoc, biteRadius, 3.8, biteRadius)) {
                        if (!(e instanceof LivingEntity target)) continue;
                        if (target.getUniqueId().equals(casterId) || target.isDead() || !target.isValid()) continue;
                        if (!hit.add(target.getUniqueId())) continue;
                        if (!protection.canDamageEntity(caster, target)) continue;

                        if (damage > 0) {
                            target.damage(damage, caster);
                        }
                        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, stunTicks, 255, false, false, true));
                        target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, stunTicks, 128, false, false, true));
                        target.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, stunTicks, 255, false, false, true));
                        target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, stunTicks, 255, false, false, true));
                        target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, bleedTicks, 1, false, true, true));
                    }
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private void addPart(
            World world,
            Location base,
            List<FoxPart> parts,
            List<Entity> tracked,
            Material material,
            float lx, float ly, float lz,
            float sx, float sy, float sz,
            float pitch, float yaw, float roll,
            int jawGroup
    ) {
        BlockDisplay d = world.spawn(base, BlockDisplay.class, entity -> {
            entity.setBlock(material.createBlockData());
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setPersistent(false);
            entity.setTeleportDuration(1);
            entity.setTransformation(new Transformation(
                    new Vector3f(),
                    new Quaternionf(),
                    new Vector3f(0.01f, 0.01f, 0.01f),
                    new Quaternionf()
            ));
        });
        tracked.add(d);
        parts.add(new FoxPart(d, new Vector3f(lx, ly, lz), new Vector3f(sx, sy, sz), pitch, yaw, roll, jawGroup));
    }

    private void updateFoxPose(
            List<FoxPart> parts,
            float facingYaw,
            float headPitch,
            float jawOpenRad,
            float scaleFactor,
            Vector3f worldOffset,
            Vector3f pivot
    ) {
        Quaternionf rootRot = new Quaternionf().rotateY(facingYaw).rotateX(headPitch);
        Quaternionf jawRot = new Quaternionf().rotateX(jawOpenRad);

        for (FoxPart part : parts) {
            if (!part.display.isValid()) continue;

            Vector3f rel = new Vector3f(part.localPos);
            Quaternionf partLocalRot = new Quaternionf().rotateY(part.baseYaw).rotateX(part.basePitch).rotateZ(part.baseRoll);
            Quaternionf finalRot = new Quaternionf(rootRot);

            if (part.jawGroup == -1) {
                Vector3f shifted = new Vector3f(rel).sub(pivot);
                jawRot.transform(shifted);
                rel.set(shifted).add(pivot);
                finalRot.mul(jawRot);
            }
            finalRot.mul(partLocalRot);

            rel.mul(scaleFactor);
            rootRot.transform(rel);
            rel.add(worldOffset);

            Vector3f scaled = new Vector3f(part.localScale).mul(scaleFactor);
            Vector3f half = new Vector3f(-scaled.x / 2f, -scaled.y / 2f, -scaled.z / 2f);
            finalRot.transform(half);
            rel.add(half);

            part.display.setInterpolationDuration(1);
            part.display.setInterpolationDelay(0);
            part.display.setTransformation(new Transformation(rel, finalRot, scaled, new Quaternionf()));
        }
    }

    private Location resolveTargetLocation(Player caster, double range) {
        World world = caster.getWorld();
        Location eye = caster.getEyeLocation();
        Vector dir = eye.getDirection().normalize();

        RayTraceResult entityHit = world.rayTraceEntities(
                eye, dir, range, 1.8,
                e -> e instanceof LivingEntity le && !le.getUniqueId().equals(caster.getUniqueId()) && le.isValid() && !le.isDead()
        );
        if (entityHit != null && entityHit.getHitEntity() != null) {
            return entityHit.getHitEntity().getLocation().clone();
        }

        RayTraceResult blockHit = world.rayTraceBlocks(eye, dir, range);
        if (blockHit != null) {
            return blockHit.getHitPosition().toLocation(world);
        }

        return eye.clone().add(dir.multiply(Math.min(12.0, range)));
    }

    private double findGroundY(World world, double x, double approxY, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int startY = (int) Math.floor(approxY) + 3;
        for (int y = startY; y >= startY - 8; y--) {
            if (world.getBlockAt(bx, y, bz).getType().isSolid() && !world.getBlockAt(bx, y + 1, bz).getType().isSolid()) {
                return y + 1.0;
            }
        }
        return approxY;
    }

    private void cleanupParts(List<FoxPart> parts, List<Entity> tracked) {
        for (FoxPart p : parts) {
            if (p.display.isValid()) {
                p.display.remove();
            }
            tracked.remove(p.display);
        }
    }

    private void drawCircle(World world, Location center, double radius, Particle particle, Object data, double yOffset) {
        int points = Math.max(14, (int) (radius * 10));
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
