package dev.daynightguard;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class SpecialDropManager {

    public record SpecialDropEntry(
            String id,
            String world,
            double x,
            double y,
            double z,
            long intervalSeconds,
            ItemStack item
    ) {}

    private final DayNightGuardPlugin plugin;
    private final File storageFile;
    private final Map<String, SpecialDropEntry> entries = new LinkedHashMap<>();
    private final Map<String, Long> remainingMap = new LinkedHashMap<>();
    private BukkitTask dropTask;

    private boolean enabled = true;
    private int intervalMinutes = 40;
    private long defaultIntervalSeconds = 40L * 60L;
    private String mode = "ALL";
    private boolean glow = true;
    private String broadcastMsg = "&6&l[VẬT PHẨM ĐẶC BIỆT] &eĐã rơi tại tọa độ &c({x}, {y}, {z}) &ethế giới &f{world}&e!";
    private String soundName = "ENTITY_ENDER_DRAGON_GROWL";

    public SpecialDropManager(DayNightGuardPlugin plugin) {
        this.plugin = plugin;
        this.storageFile = new File(plugin.getDataFolder(), "special-items.yml");
    }

    public void loadAndStart() {
        stopTask();
        readConfig();
        loadSavedEntries();
        dropTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickOneSecond, 20L, 20L);
    }

    public void reloadConfigOnly() {
        readConfig();
    }

    private void readConfig() {
        FileConfiguration cfg = plugin.getConfig();
        enabled = cfg.getBoolean("special-drop.enabled", true);
        intervalMinutes = Math.max(1, cfg.getInt("special-drop.interval-minutes", 40));
        defaultIntervalSeconds = intervalMinutes * 60L;
        mode = cfg.getString("special-drop.mode", "ALL").toUpperCase(Locale.ROOT);
        glow = cfg.getBoolean("special-drop.glow", true);
        broadcastMsg = cfg.getString("special-drop.broadcast",
                "&6&l[VẬT PHẨM ĐẶC BIỆT] &eĐã rơi tại tọa độ &c({x}, {y}, {z}) &ethế giới &f{world}&e!");
        soundName = cfg.getString("special-drop.sound", "ENTITY_ENDER_DRAGON_GROWL");
    }

    private void tickOneSecond() {
        if (!enabled || entries.isEmpty()) return;

        List<SpecialDropEntry> due = new ArrayList<>();
        for (SpecialDropEntry entry : new ArrayList<>(entries.values())) {
            long rem = remainingMap.getOrDefault(entry.id(), entry.intervalSeconds()) - 1L;
            if (rem <= 0L) {
                remainingMap.put(entry.id(), Math.max(1L, entry.intervalSeconds()));
                due.add(entry);
            } else {
                remainingMap.put(entry.id(), rem);
            }
        }

        if (due.isEmpty()) return;
        if (mode.equals("SINGLE")) {
            dropSingleEntry(due.get(due.size() - 1));
        } else if (mode.equals("RANDOM")) {
            dropSingleEntry(due.get(ThreadLocalRandom.current().nextInt(due.size())));
        } else {
            for (SpecialDropEntry entry : due) {
                dropSingleEntry(entry);
            }
        }
    }

    public int spawnScheduledDrops() {
        if (entries.isEmpty()) return 0;
        List<SpecialDropEntry> all = new ArrayList<>(entries.values());
        List<SpecialDropEntry> toDrop = new ArrayList<>();
        if (mode.equals("SINGLE")) {
            toDrop.add(all.get(all.size() - 1));
        } else if (mode.equals("RANDOM")) {
            toDrop.add(all.get(ThreadLocalRandom.current().nextInt(all.size())));
        } else {
            toDrop.addAll(all);
        }
        int spawned = 0;
        for (SpecialDropEntry entry : toDrop) {
            if (dropSingleEntry(entry)) spawned++;
        }
        return spawned;
    }

    public boolean spawnById(String id) {
        SpecialDropEntry entry = entries.get(id.toLowerCase(Locale.ROOT));
        if (entry == null) return false;
        return dropSingleEntry(entry);
    }

    private boolean dropSingleEntry(SpecialDropEntry entry) {
        World world = Bukkit.getWorld(entry.world());
        if (world == null) {
            plugin.getLogger().warning("Không tìm thấy thế giới '" + entry.world() + "' cho ID " + entry.id());
            return false;
        }
        // Đặt chính xác tại tâm block (x+0.5, y, z+0.5) với vận tốc = 0
        Location loc = new Location(world, Math.floor(entry.x()) + 0.5, entry.y(), Math.floor(entry.z()) + 0.5);
        loc.getChunk().load(true);

        Item dropped = world.dropItem(loc, entry.item().clone());
        dropped.teleport(loc);
        dropped.setVelocity(new Vector(0, 0, 0));
        dropped.setGlowing(glow);

        String formatted = broadcastMsg
                .replace("{id}", entry.id())
                .replace("{x}", formatCoord(entry.x()))
                .replace("{y}", formatCoord(entry.y()))
                .replace("{z}", formatCoord(entry.z()))
                .replace("{world}", world.getName());

        Sound sound = null;
        if (soundName != null && !soundName.isBlank()) {
            try {
                sound = Sound.valueOf(soundName.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {}
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!formatted.isBlank()) {
                player.sendMessage(ColorUtil.color(formatted));
            }
            if (sound != null) {
                player.playSound(player.getLocation(), sound, 0.8f, 1.0f);
            }
        }
        return true;
    }

    public void setEntry(String rawId, String world, double x, double y, double z, long intervalSec, ItemStack item) {
        String id = rawId.trim().toLowerCase(Locale.ROOT);
        long safeInterval = Math.max(1L, intervalSec);
        entries.put(id, new SpecialDropEntry(id, world, x, y, z, safeInterval, item.clone()));
        remainingMap.put(id, safeInterval);
        saveEntriesToFile();
    }

    public boolean removeEntry(String rawId) {
        String id = rawId.trim().toLowerCase(Locale.ROOT);
        SpecialDropEntry removed = entries.remove(id);
        remainingMap.remove(id);
        if (removed != null) {
            saveEntriesToFile();
            return true;
        }
        return false;
    }

    public void clearAll() {
        entries.clear();
        remainingMap.clear();
        saveEntriesToFile();
    }

    public SpecialDropEntry getEntry(String rawId) {
        return entries.get(rawId.trim().toLowerCase(Locale.ROOT));
    }

    public Collection<SpecialDropEntry> getAllEntries() {
        return entries.values();
    }

    public List<String> getIds() {
        return new ArrayList<>(entries.keySet());
    }

    private void loadSavedEntries() {
        entries.clear();
        remainingMap.clear();
        if (!storageFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(storageFile);
        ConfigurationSection sec = yml.getConfigurationSection("entries");
        if (sec == null) return;
        for (String key : sec.getKeys(false)) {
            ConfigurationSection e = sec.getConfigurationSection(key);
            if (e == null) continue;
            ItemStack stack = e.getItemStack("item");
            if (stack == null || stack.getType().isAir()) continue;
            String id = key.toLowerCase(Locale.ROOT);
            String world = e.getString("world", "world");
            double x = e.getDouble("x", 111.0);
            double y = e.getDouble("y", 111.0);
            double z = e.getDouble("z", 111.0);
            long entryInterval = e.contains("interval-seconds")
                    ? Math.max(1L, e.getLong("interval-seconds", defaultIntervalSeconds))
                    : defaultIntervalSeconds;
            entries.put(id, new SpecialDropEntry(id, world, x, y, z, entryInterval, stack));
            remainingMap.put(id, entryInterval);
        }
    }

    private void saveEntriesToFile() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        YamlConfiguration yml = new YamlConfiguration();
        for (SpecialDropEntry entry : entries.values()) {
            String path = "entries." + entry.id();
            yml.set(path + ".world", entry.world());
            yml.set(path + ".x", entry.x());
            yml.set(path + ".y", entry.y());
            yml.set(path + ".z", entry.z());
            yml.set(path + ".interval-seconds", entry.intervalSeconds());
            yml.set(path + ".item", entry.item());
        }
        try {
            yml.save(storageFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Không thể lưu special-items.yml: " + e.getMessage());
        }
    }

    /**
     * Chuyển chuỗi thời gian thành giây.
     * Hỗ trợ: "40" (mặc định 40 phút), "40p"/"40m", "30s", "1h"/"1g".
     * Trả về -1 nếu không hợp lệ.
     */
    public long parseDurationSeconds(String raw) {
        if (raw == null || raw.isBlank()) return -1L;
        String s = raw.trim().toLowerCase(Locale.ROOT);
        try {
            if (s.matches("^[0-9]+$")) {
                long mins = Long.parseLong(s);
                return mins > 0 ? mins * 60L : -1L;
            }
            if (s.endsWith("s")) {
                long secs = Long.parseLong(s.substring(0, s.length() - 1).trim());
                return secs > 0 ? secs : -1L;
            }
            if (s.endsWith("p") || s.endsWith("m")) {
                long mins = Long.parseLong(s.substring(0, s.length() - 1).trim());
                return mins > 0 ? mins * 60L : -1L;
            }
            if (s.endsWith("h") || s.endsWith("g")) {
                long hours = Long.parseLong(s.substring(0, s.length() - 1).trim());
                return hours > 0 ? hours * 3600L : -1L;
            }
        } catch (NumberFormatException ignored) {
            return -1L;
        }
        return -1L;
    }

    public String formatDuration(long totalSeconds) {
        long safe = Math.max(0L, totalSeconds);
        if (safe < 60L) return safe + " giây";
        long h = safe / 3600L;
        long m = (safe % 3600L) / 60L;
        long s = safe % 60L;
        StringBuilder sb = new StringBuilder();
        if (h > 0) sb.append(h).append(" giờ");
        if (m > 0) {
            if (!sb.isEmpty()) sb.append(" ");
            sb.append(m).append(" phút");
        }
        if (s > 0 && h == 0) {
            if (!sb.isEmpty()) sb.append(" ");
            sb.append(s).append(" giây");
        }
        return sb.toString();
    }

    public int getIntervalMinutes() { return intervalMinutes; }
    public long getDefaultIntervalSeconds() { return defaultIntervalSeconds; }
    public long getRemainingSeconds(String rawId) {
        String id = rawId.trim().toLowerCase(Locale.ROOT);
        SpecialDropEntry entry = entries.get(id);
        if (entry == null) return 0L;
        return Math.max(0L, remainingMap.getOrDefault(id, entry.intervalSeconds()));
    }
    public long getRemainingSeconds() {
        if (remainingMap.isEmpty()) return defaultIntervalSeconds;
        long min = Long.MAX_VALUE;
        for (long v : remainingMap.values()) {
            if (v < min) min = v;
        }
        return min == Long.MAX_VALUE ? defaultIntervalSeconds : Math.max(0L, min);
    }
    public String formatCoord(double v) { return v == Math.floor(v) ? String.valueOf((long) v) : String.valueOf(v); }
    public String formatTime(long totalSeconds) {
        long safe = Math.max(0L, totalSeconds);
        long h = safe / 3600L;
        long m = (safe % 3600L) / 60L;
        long s = safe % 60L;
        if (h > 0) return String.format("%d:%02d:%02d", h, m, s);
        return String.format("%02d:%02d", m, s);
    }

    private void stopTask() {
        if (dropTask != null) {
            dropTask.cancel();
            dropTask = null;
        }
    }

    public void shutdown() { stopTask(); }
}
