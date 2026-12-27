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
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 4. Vo Luong Khong Su (Qua tai nhan thuc):
 * - Tao KHU VUC HINH QUA BONG 100% bang khoi SCULK (khong pha tron khoi khac).
 * - Bat kha xam pham (khong ai pha duoc block / no / piston) trong suot thoi gian kich hoat.
 * - KHONG chem giet vat ly truc tiep: ep doi thu mat toan bo kha nang phan xa & van dong
 *   (SLOWNESS 255, BLINDNESS, DARKNESS, NAUSEA, WEAKNESS 255, MINING_FATIGUE 255, khoa nhay).
 * - Nguoi kich hoat nhan Strength II + Night Vision trong 1 phut (1200 ticks = 60s).
 * - Tu tan bien va hoan tra nguyen trang moi khoi goc khi ket thuc.
 */
public final class VoLuongKhongSuSkill {
    private static final SkillType TYPE = SkillType.VO_LUONG_KHONG_SU;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;
    private final Map<Location, BlockData> activeSnapshots = new HashMap<>();

    public VoLuongKhongSuSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        Location center = caster.getLocation().getBlock().getLocation().add(0.5, 0.0, 0.5);
        World world = center.getWorld();
        if (world == null) {
            return false;
        }
        if (!protection.canUseSkillAt(caster, center)) {
            caster.sendMessage(config.formatMessage("protected-area", Map.of()));
            return false;
        }

        int fallbackRadius = Math.max(8, config.getInt(TYPE, "box-size", 30) / 2);
        int radius = Math.max(6, Math.min(24, config.getInt(TYPE, "sphere-radius", fallbackRadius)));
        int durationSeconds = Math.max(2, config.getInt(TYPE, "duration-seconds", 8));
        double waveIntervalSeconds = Math.max(0.5, config.getDouble(TYPE, "wave-interval-seconds", 1.5));
        double waveDamage = config.getDouble(TYPE, "wave-damage", 4.5);
        int strengthLevel = Math.max(1, config.getInt(TYPE, "strength-level", 2));
        int slownessAmp = Math.max(1, config.getInt(TYPE, "slowness-amplifier", 6));
        boolean restoreBlocks = config.getBoolean(TYPE, "restore-blocks-on-end", true);
        boolean unbreakable = config.getBoolean(TYPE, "unbreakable-while-active", true);
        double density = config.getDouble(TYPE, "particle-density", 1.1);
        float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        // Khong cho phep mo cung luc voi Phuc Ma Ngu Tru Tu hoac Vo Luong Khong Su khac
        final UUID domainToken = protection.tryAcquireDomain(caster, TYPE, (durationSeconds + 1L) * 1000L);
        if (domainToken == null) {
            ProtectionManager.ActiveDomain cur = protection.getActiveDomain();
            String owner = cur != null ? cur.ownerName() : "người chơi khác";
            String skillName = cur != null ? config.getSkillName(cur.skillType()) : "Lãnh Địa";
            String timeLeft = cur != null ? String.valueOf(cur.remainingSeconds()) : "?";
            caster.sendMessage(config.formatMessage("domain-active", Map.of(
                    "skill", skillName,
                    "owner", owner,
                    "time", timeLeft
            )));
            return false;
        }

        // Dang ky qua cau bat kha xam pham: khong ai co the pha block ben trong khi skill dang bat
        UUID shieldToken = unbreakable
                ? protection.registerProtectedSphere(center, radius + 1.5, (durationSeconds + 1L) * 1000L)
                : null;

        Map<Location, BlockData> localSnapshot = new HashMap<>();
        BlockData sculkData = Material.SCULK.createBlockData();

        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();
        double outerSq = radius * radius;
        double innerSq = (radius - 1.15) * (radius - 1.15);

        // Xay dung vo QUA CAU (hinh qua bong) rong ben trong + mat san phang 100% bang khoi SCULK
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int horizSq = dx * dx + dz * dz;
                if (horizSq > outerSq) continue;

                // San phang Sculk duoi chan nguoi choi
                int floorY = Math.max(world.getMinHeight(), cy - 1);
                if (floorY <= world.getMaxHeight() - 1) {
                    Location floorLoc = new Location(world, cx + dx, floorY, cz + dz);
                    if (protection.canModifyBlock(caster, floorLoc)) {
                        saveAndSet(floorLoc, sculkData, localSnapshot, restoreBlocks);
                    }
                }

                // Mai vom nua qua cau rong bang 100% khoi SCULK
                for (int dy = 0; dy <= radius; dy++) {
                    int distSq = horizSq + dy * dy;
                    if (distSq < innerSq || distSq > outerSq) continue;

                    int y = cy + dy;
                    if (y < world.getMinHeight() || y >= world.getMaxHeight()) continue;

                    Location shellLoc = new Location(world, cx + dx, y, cz + dz);
                    if (!protection.canModifyBlock(caster, shellLoc)) continue;

                    saveAndSet(shellLoc, sculkData, localSnapshot, restoreBlocks);
                }
            }
        }

        // Ban than nhan Suc Manh II + Nhin Trong Bong Toi trong 1 phut (1200 ticks = 60 giay)
        caster.addPotionEffect(new PotionEffect(
                PotionEffectType.STRENGTH,
                1200,
                Math.max(1, strengthLevel - 1),
                false,
                true,
                true
        ));
        caster.addPotionEffect(new PotionEffect(
                PotionEffectType.NIGHT_VISION,
                1200,
                0,
                false,
                false,
                true
        ));

        world.playSound(center, Sound.ENTITY_WARDEN_ROAR, volume, 0.72f);
        world.playSound(center, Sound.BLOCK_SCULK_SHRIEKER_SHRIEK, volume, 0.85f);

        int totalTicks = durationSeconds * 20;
        int waveTicks = Math.max(10, (int) (waveIntervalSeconds * 20));
        Particle.DustOptions sculkDust = new Particle.DustOptions(Color.fromRGB(20, 184, 166), 1.45f);
        double maxKeepDist = Math.max(2.0, radius - 1.6);
        Set<UUID> titledVictims = new HashSet<>();

        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                tick += 5;
                boolean isWave = (tick % waveTicks) < 5;

                for (Entity entity : world.getNearbyEntities(center.clone().add(0, radius * 0.4, 0), radius + 1.0, radius + 1.0, radius + 1.0)) {
                    if (!(entity instanceof LivingEntity living)) continue;
                    if (living.equals(caster)) continue;

                    Location eLoc = living.getLocation();
                    Vector offset = eLoc.toVector().subtract(center.toVector());
                    if (offset.length() > maxKeepDist) {
                        offset.normalize().multiply(maxKeepDist);
                        double clampedY = Math.max(cy, Math.min(cy + radius - 2.0, center.getY() + Math.max(0, offset.getY())));
                        Location pulled = new Location(world, center.getX() + offset.getX(), clampedY, center.getZ() + offset.getZ(), eLoc.getYaw(), eLoc.getPitch());
                        living.teleport(pulled);
                    }

                    // Qua tai nhan thuc: KHONG chem giet vat ly, ep mat toan bo phan xa va van dong
                    living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 255, false, false, false));
                    living.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 35, 1, false, false, false));
                    living.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 35, 1, false, false, false));
                    living.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 45, 1, false, false, false));
                    living.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 25, 255, false, false, false));
                    living.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 25, 255, false, false, false));
                    living.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 25, 128, false, false, false));
                    living.setVelocity(new Vector(0, Math.min(0, living.getVelocity().getY()), 0));

                    if (living instanceof Player victim) {
                        if (titledVictims.add(victim.getUniqueId())) {
                            victim.sendActionBar(config.formatRaw("&3&lVÔ LƯỢNG KHÔNG SỨ &8| &bQuá tải nhận thức vô hạn!"));
                        } else if (isWave) {
                            victim.sendActionBar(config.formatRaw("&b&oThông tin vô hạn lặp lại... bạn mất khả năng phản xạ & vận động!"));
                        }
                    }

                    if (isWave) {
                        world.spawnParticle(Particle.SCULK_SOUL, living.getLocation().add(0, 1.1, 0),
                                Math.max(4, (int) (8 * density)), 0.4, 0.55, 0.4, 0.04);
                        world.spawnParticle(Particle.REVERSE_PORTAL, living.getLocation().add(0, 1.4, 0),
                                Math.max(4, (int) (7 * density)), 0.35, 0.35, 0.35, 0.05);
                    }
                }

                if (isWave) {
                    world.playSound(center, Sound.ENTITY_WARDEN_HEARTBEAT, volume, 0.9f);
                    world.spawnParticle(Particle.DUST, center.clone().add(0, 0.6, 0),
                            Math.max(16, (int) (30 * density)), radius * 0.55, 0.35, radius * 0.55, sculkDust);
                }

                if (tick >= totalTicks) {
                    restoreSnapshot(localSnapshot);
                    protection.unregisterProtectedSphere(shieldToken);
                    protection.releaseDomain(domainToken);
                    world.playSound(center, Sound.BLOCK_SCULK_BREAK, volume, 0.75f);
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 5L);

        return true;
    }

    private void saveAndSet(Location loc, BlockData newData, Map<Location, BlockData> localSnapshot, boolean restoreBlocks) {
        Block block = loc.getBlock();
        if (restoreBlocks && !activeSnapshots.containsKey(loc)) {
            BlockData prev = block.getBlockData().clone();
            localSnapshot.put(loc, prev);
            activeSnapshots.put(loc, prev);
        }
        block.setBlockData(newData, false);
    }

    public void restoreSnapshot(Map<Location, BlockData> snapshot) {
        for (Map.Entry<Location, BlockData> entry : snapshot.entrySet()) {
            Location loc = entry.getKey();
            if (loc.getWorld() != null) {
                loc.getBlock().setBlockData(entry.getValue(), false);
            }
            activeSnapshots.remove(loc);
        }
        snapshot.clear();
    }

    public void restoreAllActiveDomains() {
        Map<Location, BlockData> copy = new HashMap<>(activeSnapshots);
        restoreSnapshot(copy);
        protection.clearActiveShields();
    }
}
