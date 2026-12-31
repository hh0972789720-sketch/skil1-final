package dev.daynightguard;

import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerJoinEvent;\nimport org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

public class CycleManager implements Listener {

    public enum Phase { DAY, NIGHT }

    private final DayNightGuardPlugin plugin;
    private BukkitTask loopTask;
    private BossBar bossBar;

    private Phase currentPhase = Phase.DAY;
    private long elapsedTicks = 0;
    private boolean paused = false;

    // Config values
    private int dayMinutes = 20;
    private int nightMinutes = 20;
    private long dayDurationTicks = 20L * 60L * 20L;
    private long nightDurationTicks = 20L * 60L * 20L;
    private boolean preventSleepSkip = true;
    private boolean dropItemsAtNight = true;
    private boolean keepItemsAtDay = true;
    private boolean keepExpWithItems = true;
    private boolean syncGameRule = true;
    private boolean enableBossBar = true;
    private String notifyChannel = "BOTH";
    private List<String> worldNames = List.of("world");

    private static final long TICK_STEP = 20L; // Chạy mỗi 1 giây (20 ticks)

    public CycleManager(DayNightGuardPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadConfigAndStart() {
        stopTask();
        FileConfiguration cfg = plugin.getConfig();

        dayMinutes = Math.max(1, cfg.getInt("cycle.day-minutes", 20));
        nightMinutes = Math.max(1, cfg.getInt("cycle.night-minutes", 20));
        dayDurationTicks = dayMinutes * 60L * 20L;
        nightDurationTicks = nightMinutes * 60L * 20L;
        preventSleepSkip = cfg.getBoolean("cycle.prevent-sleep-skip", true);
        worldNames = cfg.getStringList("cycle.worlds");
        if (worldNames == null || worldNames.isEmpty()) {
            worldNames = List.of("world");
        }

        dropItemsAtNight = cfg.getBoolean("rules.drop-items-at-night", true);
        keepItemsAtDay = cfg.getBoolean("rules.keep-items-at-day", true);
        keepExpWithItems = cfg.getBoolean("rules.keep-exp-with-items", true);
        syncGameRule = cfg.getBoolean("rules.sync-gamerule", true);

        notifyChannel = cfg.getString("notifications.channel", "BOTH").toUpperCase(Locale.ROOT);
        enableBossBar = cfg.getBoolean("bossbar.enabled", true);

        String startStr = cfg.getString("cycle.start-phase", "DAY").toUpperCase(Locale.ROOT);
        Phase initialPhase = startStr.equals("NIGHT") ? Phase.NIGHT : Phase.DAY;

        // Tắt chu kì ngày/đêm mặc định để plugin tự điều khiển chính xác 20p sáng / 20p tối
        for (World world : getManagedWorlds()) {
            world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        }

        setupBossBar();
        setPhase(initialPhase, true);

        loopTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, TICK_STEP, TICK_STEP);
    }

    public void reloadConfigOnly() {
        plugin.reloadConfig();
        FileConfiguration cfg = plugin.getConfig();
        dayMinutes = Math.max(1, cfg.getInt("cycle.day-minutes", 20));
        nightMinutes = Math.max(1, cfg.getInt("cycle.night-minutes", 20));
        dayDurationTicks = dayMinutes * 60L * 20L;
        nightDurationTicks = nightMinutes * 60L * 20L;
        preventSleepSkip = cfg.getBoolean("cycle.prevent-sleep-skip", true);
        worldNames = cfg.getStringList("cycle.worlds");
        if (worldNames == null || worldNames.isEmpty()) worldNames = List.of("world");
        dropItemsAtNight = cfg.getBoolean("rules.drop-items-at-night", true);
        keepItemsAtDay = cfg.getBoolean("rules.keep-items-at-day", true);
        keepExpWithItems = cfg.getBoolean("rules.keep-exp-with-items", true);
        syncGameRule = cfg.getBoolean("rules.sync-gamerule", true);
        notifyChannel = cfg.getString("notifications.channel", "BOTH").toUpperCase(Locale.ROOT);
        enableBossBar = cfg.getBoolean("bossbar.enabled", true);

        for (World world : getManagedWorlds()) {
            world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        }
        applyGameRuleForPhase(currentPhase);
        setupBossBar();
        updateBossBar();
    }

    private void tick() {
        if (!paused) {
            elapsedTicks += TICK_STEP;
            long duration = getCurrentDurationTicks();
            if (elapsedTicks >= duration) {
                setPhase(currentPhase == Phase.DAY ? Phase.NIGHT : Phase.DAY, true);
            } else {
                syncWorldTime();
            }
        }
        updateBossBar();
    }

    public void setPhase(Phase newPhase, boolean announce) {
        this.currentPhase = newPhase;
        this.elapsedTicks = 0L;
        syncWorldTime();
        applyGameRuleForPhase(newPhase);
        updateBossBar();
        if (announce) {
            broadcastPhase(newPhase);
        }
    }

    private void syncWorldTime() {
        long duration = Math.max(20L, getCurrentDurationTicks());
        double progress = Math.min(1.0, Math.max(0.0, (double) elapsedTicks / (double) duration));
        long mcTime;
        if (currentPhase == Phase.DAY) {
            // Bình minh (1000) -> Hoàng hôn (12500)
            mcTime = 1000L + Math.round(progress * 11500.0);
        } else {
            // Đêm xuống (13500) -> Gần sáng (23000)
            mcTime = 13500L + Math.round(progress * 9500.0);
        }
        for (World world : getManagedWorlds()) {
            world.setTime(mcTime);
        }
    }

    private void applyGameRuleForPhase(Phase phase) {
        if (!syncGameRule) return;
        boolean keepInv = isKeepInventoryActive(phase);
        for (World world : getManagedWorlds()) {
            world.setGameRule(GameRule.KEEP_INVENTORY, keepInv);
        }
    }

    private void broadcastPhase(Phase phase) {
        FileConfiguration cfg = plugin.getConfig();
        String key = phase == Phase.NIGHT ? "night" : "day";

        String titleRaw = cfg.getString("notifications." + key + ".title",
                phase == Phase.NIGHT ? "&c&lTRỜI ĐÃ TỐI NGUY HIỂM" : "&e&lNGUY HIỂM ĐÃ QUA AN TOÀN");
        String subtitleRaw = cfg.getString("notifications." + key + ".subtitle", "");
        String chatRaw = cfg.getString("notifications." + key + ".chat",
                phase == Phase.NIGHT ? "&cTrời đã tối nguy hiểm!" : "&eNguy hiểm đã qua an toàn!");
        String soundName = cfg.getString("notifications." + key + ".sound", "");

        int fadeIn = Math.max(0, cfg.getInt("notifications.title-timing.fade-in", 10));
        int stay = Math.max(10, cfg.getInt("notifications.title-timing.stay", 60));
        int fadeOut = Math.max(0, cfg.getInt("notifications.title-timing.fade-out", 20));

        Title.Times times = Title.Times.times(
                Duration.ofMillis(fadeIn * 50L),
                Duration.ofMillis(stay * 50L),
                Duration.ofMillis(fadeOut * 50L)
        );
        Title title = Title.title(ColorUtil.color(titleRaw), ColorUtil.color(subtitleRaw), times);

        Sound sound = null;
        if (soundName != null && !soundName.isBlank()) {
            try {
                sound = Sound.valueOf(soundName.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {}
        }

        boolean sendTitle = notifyChannel.equals("BOTH") || notifyChannel.equals("TITLE");
        boolean sendChat = notifyChannel.equals("BOTH") || notifyChannel.equals("CHAT");

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (sendTitle) {
                player.showTitle(title);
            }
            if (sendChat && !chatRaw.isBlank()) {
                player.sendMessage(ColorUtil.color(chatRaw));
            }
            if (sound != null) {
                player.playSound(player.getLocation(), sound, 0.8f, phase == Phase.NIGHT ? 0.85f : 1.15f);
            }
        }
    }

    private void setupBossBar() {
        if (bossBar != null) {
            bossBar.removeAll();
            bossBar = null;
        }
        if (!enableBossBar) return;
        bossBar = Bukkit.createBossBar("", BarColor.YELLOW, BarStyle.SOLID);
        for (Player player : Bukkit.getOnlinePlayers()) {
            bossBar.addPlayer(player);
        }
    }

    private void updateBossBar() {
        if (!enableBossBar || bossBar == null) return;
        long remainingSec = getRemainingSeconds();
        String formattedTime = formatTime(remainingSec);
        long duration = Math.max(20L, getCurrentDurationTicks());
        double progress = 1.0 - Math.min(1.0, Math.max(0.0, (double) elapsedTicks / (double) duration));

        String template = currentPhase == Phase.NIGHT
                ? plugin.getConfig().getString("bossbar.night-text", "&c☾ Ban tối &7| Còn: &f{time}")
                : plugin.getConfig().getString("bossbar.day-text", "&e☀ Ban sáng &7| Còn: &f{time}");
        String text = template.replace("{time}", formattedTime).replace("&", "§");
        bossBar.setTitle(text);
        bossBar.setColor(currentPhase == Phase.NIGHT ? BarColor.RED : BarColor.YELLOW);
        bossBar.setProgress(Math.max(0.0, Math.min(1.0, progress)));
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        World world = event.getWorld();
        if (!isManagedWorld(world)) return;
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.KEEP_INVENTORY, isKeepInventoryActive(currentPhase));
        long duration = Math.max(20L, getCurrentDurationTicks());
        double progress = Math.min(1.0, Math.max(0.0, (double) elapsedTicks / (double) duration));
        long mcTime = currentPhase == Phase.DAY
                ? 1000L + Math.round(progress * 11500.0)
                : 13500L + Math.round(progress * 9500.0);
        world.setTime(mcTime);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (enableBossBar && bossBar != null) {
            bossBar.addPlayer(event.getPlayer());
        }
    }

    @EventHandler
    public void onBedEnter(PlayerBedEnterEvent event) {
        if (!preventSleepSkip) return;
        if (isManagedWorld(event.getPlayer().getWorld()) && currentPhase == Phase.NIGHT) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ColorUtil.color("&cKhông thể ngủ để bỏ qua ban tối! Còn &f"
                    + formatTime(getRemainingSeconds()) + " &cđến khi trời sáng."));
        }
    }

    public boolean isManagedWorld(World world) {
        if (world == null) return false;
        String name = world.getName();
        for (String w : worldNames) {
            if (w.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    public List<World> getManagedWorlds() {
        return Bukkit.getWorlds().stream().filter(this::isManagedWorld).toList();
    }

    public boolean isKeepInventoryActive(Phase phase) {
        if (phase == Phase.NIGHT) {
            return !dropItemsAtNight;
        }
        return keepItemsAtDay;
    }

    public boolean isKeepInventoryNow() {
        return isKeepInventoryActive(currentPhase);
    }

    public boolean isKeepExpWithItems() {
        return keepExpWithItems;
    }

    public Phase getCurrentPhase() {
        return currentPhase;
    }

    public long getCurrentDurationTicks() {
        return currentPhase == Phase.NIGHT ? nightDurationTicks : dayDurationTicks;
    }

    public long getRemainingSeconds() {
        return Math.max(0L, (getCurrentDurationTicks() - elapsedTicks) / 20L);
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public int getDayMinutes() {
        return dayMinutes;
    }

    public int getNightMinutes() {
        return nightMinutes;
    }

    public String formatTime(long totalSeconds) {
        long min = totalSeconds / 60L;
        long sec = totalSeconds % 60L;
        return String.format("%02d:%02d", min, sec);
    }

    private void stopTask() {
        if (loopTask != null) {
            loopTask.cancel();
            loopTask = null;
        }
    }

    public void shutdown() {
        stopTask();
        if (bossBar != null) {
            bossBar.removeAll();
            bossBar = null;
        }
    }
}
