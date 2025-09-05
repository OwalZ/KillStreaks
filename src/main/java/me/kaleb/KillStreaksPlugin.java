package me.kaleb;

import org.bukkit.*;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

public final class KillStreaksPlugin extends JavaPlugin implements Listener, TabCompleter {

    private final Map<UUID, Integer> currentStreak = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> bestStreak = new ConcurrentHashMap<>();

    private File highScoresFile;
    private FileConfiguration highScoresCfg;

    private String prefix;
    private boolean perKillVisuals;
    private List<Integer> thresholds = new ArrayList<>();
    private int autoSaveSeconds = 120;
    private boolean resetOnDeath = true;

    private BukkitTask autoSaveTask;
    private BukkitTask quickSaveTask;
    private final AtomicBoolean quickSaveScheduled = new AtomicBoolean(false);

    @Override
    public void onEnable() {
        // Config defaults
        saveDefaultConfig();
        reloadLocalConfig();

        // Prepare data folder and load highscores
        initStorage();
        loadHighScores();
        // Register events
        getServer().getPluginManager().registerEvents(this, this);
        // Register command
        if (getCommand("killstreaks") != null) {
            getCommand("killstreaks").setExecutor(this);
            getCommand("killstreaks").setTabCompleter(this);
        } else {
            getLogger().warning("Command 'killstreaks' not found in plugin.yml");
        }
        // Start periodic async autosave
        startAutoSaveTask();
        getLogger().info("KillStreaksPlugin enabled.");
    }

    @Override
    public void onDisable() {
        cancelAutoSaves();
        saveHighScores();
        getLogger().info("KillStreaksPlugin disabled.");
    }

    private void reloadLocalConfig() {
        reloadConfig();
        FileConfiguration cfg = getConfig();
        this.prefix = ChatColor.translateAlternateColorCodes('&', cfg.getString("settings.prefix", "&6[KillStreaks]&r "));
        this.perKillVisuals = cfg.getBoolean("settings.perKillVisuals", true);
        this.autoSaveSeconds = Math.max(10, cfg.getInt("settings.autoSaveSeconds", 120));
        this.resetOnDeath = cfg.getBoolean("settings.resetOnDeath", true);
        // Load thresholds: prefer keys under rewards, or fallback to settings.thresholds
        Set<Integer> keys = new TreeSet<>();
        if (cfg.isConfigurationSection("rewards")) {
            for (String k : cfg.getConfigurationSection("rewards").getKeys(false)) {
                try { keys.add(Integer.parseInt(k)); } catch (NumberFormatException ignored) {}
            }
        }
        if (keys.isEmpty()) {
            keys.addAll(cfg.getIntegerList("settings.thresholds"));
        }
        if (keys.isEmpty()) {
            keys.addAll(Arrays.asList(3,5,7,10,15,20));
        }
        this.thresholds = new ArrayList<>(keys);
        Collections.sort(this.thresholds);
        // If task already running and interval changed, reschedule
        restartAutoSaveTaskIfRunning();
    }

    private void initStorage() {
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        highScoresFile = new File(getDataFolder(), "highscores.yml");
        if (!highScoresFile.exists()) {
            try {
                highScoresFile.createNewFile();
            } catch (IOException e) {
                getLogger().warning("Failed to create highscores.yml: " + e.getMessage());
            }
        }
        highScoresCfg = YamlConfiguration.loadConfiguration(highScoresFile);
    }

    private void loadHighScores() {
        bestStreak.clear();
        if (highScoresCfg == null) return;
        for (String key : highScoresCfg.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                int val = highScoresCfg.getInt(key, 0);
                bestStreak.put(uuid, val);
            } catch (IllegalArgumentException ignored) {
                // skip invalid keys
            }
        }
    }

    private void saveHighScores() {
        // Snapshot to avoid concurrent modifications
        Map<UUID, Integer> snapshot = new HashMap<>(bestStreak);
        if (highScoresCfg == null) {
            initStorage();
        }
        FileConfiguration cfg = new YamlConfiguration();
        for (Map.Entry<UUID, Integer> e : snapshot.entrySet()) {
            cfg.set(e.getKey().toString(), e.getValue());
        }
        try {
            cfg.save(highScoresFile);
        } catch (IOException e) {
            getLogger().warning("Failed to save highscores.yml: " + e.getMessage());
        }
    }

    private void saveHighScoresAsync() {
        // Debounce quick saves to avoid spamming disk writes
        if (quickSaveScheduled.compareAndSet(false, true)) {
            if (quickSaveTask != null) quickSaveTask.cancel();
            quickSaveTask = getServer().getScheduler().runTaskLaterAsynchronously(this, () -> {
                try {
                    saveHighScores();
                } finally {
                    quickSaveScheduled.set(false);
                }
            }, 40L); // ~2 seconds
        }
    }

    private void startAutoSaveTask() {
        cancelAutoSaves();
        autoSaveTask = getServer().getScheduler().runTaskTimerAsynchronously(this, this::saveHighScores, autoSaveSeconds * 20L, autoSaveSeconds * 20L);
    }

    private void restartAutoSaveTaskIfRunning() {
        if (autoSaveTask != null && !autoSaveTask.isCancelled()) {
            startAutoSaveTask();
        }
    }

    private void cancelAutoSaves() {
        if (autoSaveTask != null) {
            autoSaveTask.cancel();
            autoSaveTask = null;
        }
        if (quickSaveTask != null) {
            quickSaveTask.cancel();
            quickSaveTask = null;
        }
        quickSaveScheduled.set(false);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        // Reset victim's streak based on config
        if (resetOnDeath) {
            resetStreak(victim);
        }

        // Only count PvP kills with a valid killer that's not the victim
        if (killer == null || killer.getUniqueId().equals(victim.getUniqueId())) {
            return;
        }

        int newStreak = currentStreak.getOrDefault(killer.getUniqueId(), 0) + 1;
        currentStreak.put(killer.getUniqueId(), newStreak);

        // Update personal best
        int prevBest = bestStreak.getOrDefault(killer.getUniqueId(), 0);
        if (newStreak > prevBest) {
            bestStreak.put(killer.getUniqueId(), newStreak);
            // schedule a quick async save (debounced)
            saveHighScoresAsync();
        }

        // Show action bar: current streak + remaining to next reward
        showStreakActionBar(killer, newStreak);

        // Optional: small visual on each kill
        if (perKillVisuals) {
            killVisuals(killer);
        }

        // Apply rewards if hitting a threshold
        if (thresholds.contains(newStreak)) {
            handleThreshold(killer, newStreak);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        resetStreak(event.getPlayer());
    }

    private void resetStreak(Player p) {
        currentStreak.remove(p.getUniqueId());
    }

    private int getCurrentStreak(Player p) {
        return currentStreak.getOrDefault(p.getUniqueId(), 0);
    }

    private int getBestStreak(Player p) {
        return bestStreak.getOrDefault(p.getUniqueId(), 0);
    }

    private void killVisuals(Player p) {
        // Particles burst and sound
        Location loc = p.getLocation().add(0, 1, 0);
        World w = p.getWorld();
        w.spawnParticle(Particle.CRIT, loc, 30, 0.5, 0.5, 0.5, 0.02);
        // Subtle explosion visual without damage
        w.spawnParticle(Particle.POOF, loc, 8, 0.3, 0.3, 0.3, 0.01);
        w.playSound(loc, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.5f);
        w.playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 0.3f, 1.2f);
    }

    private void handleThreshold(Player p, int streak) {
        // Title for every important streak
        sendEpicTitle(p, streak);

        // Chat announcement
        String msg = getConfig().getString("rewards." + streak + ".message", null);
        if (msg != null && !msg.isEmpty()) {
            broadcast(msg.replace("%player%", p.getName()));
        }

        // Rewards by config
        FileConfiguration cfg = getConfig();
        String base = "rewards." + streak + ".";

        // Speed effect
        if (cfg.isConfigurationSection(base + "speed")) {
            int amp = Math.max(0, cfg.getInt(base + "speed.amplifier", 1) - 1);
            int dur = Math.max(1, cfg.getInt(base + "speed.duration", 10));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, dur * 20, amp, true, true));
        }
        // Strength effect
        if (cfg.isConfigurationSection(base + "strength")) {
            int amp = Math.max(0, cfg.getInt(base + "strength.amplifier", 1) - 1);
            int dur = Math.max(1, cfg.getInt(base + "strength.duration", 15));
            p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, dur * 20, amp, true, true));
        }
        // Fireworks count
        if (cfg.contains(base + "fireworks")) {
            int count = Math.max(1, cfg.getInt(base + "fireworks", 2));
            spawnFireworks(p, count);
        }
        // Give generic item
        if (cfg.isConfigurationSection(base + "giveItem")) {
            String typeStr = cfg.getString(base + "giveItem.type", "GOLDEN_APPLE");
            int amount = Math.max(1, cfg.getInt(base + "giveItem.amount", 1));
            Material mat = Material.matchMaterial(typeStr);
            if (mat != null) {
                giveItemOrDrop(p, new ItemStack(mat, amount));
            }
        }
        // Give special named item
        if (cfg.isConfigurationSection(base + "specialItem")) {
            String typeStr = cfg.getString(base + "specialItem.type", "IRON_SWORD");
            String name = ChatColor.translateAlternateColorCodes('&', cfg.getString(base + "specialItem.name", "Blade of Fury"));
            int amount = Math.max(1, cfg.getInt(base + "specialItem.amount", 1));
            Material mat = Material.matchMaterial(typeStr);
            if (mat != null) {
                ItemStack item = new ItemStack(mat, amount);
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(ChatColor.RED + name);
                    item.setItemMeta(meta);
                }
                giveItemOrDrop(p, item);
            }
        }
        // Particle rain around player
        if (cfg.isConfigurationSection(base + "particleRain") || cfg.contains(base + "particleRain")) {
            int seconds = Math.max(1, cfg.getInt(base + "particleRain.durationSeconds", 5));
            particleRainAround(p, seconds * 20);
        }
    }

    private void sendEpicTitle(Player p, int streak) {
        String title = getConfig().getString("rewards." + streak + ".title", "");
        if (title == null) title = "";
        String subtitle = ChatColor.GOLD + "Racha: " + ChatColor.YELLOW + streak + " kills";
        // 10 ticks fade in, 40 stay, 10 fade out
        p.sendTitle(title, subtitle, 10, 40, 10);
    }

    private void broadcast(String msg) {
        Bukkit.getServer().broadcastMessage(prefix + ChatColor.RESET + msg);
    }

    private void giveItemOrDrop(Player p, ItemStack item) {
        HashMap<Integer, ItemStack> leftover = p.getInventory().addItem(item);
        if (!leftover.isEmpty()) {
            leftover.values().forEach(st -> p.getWorld().dropItemNaturally(p.getLocation(), st));
        }
    }

    private void spawnFireworks(Player p, int count) {
        for (int i = 0; i < count; i++) {
            Location loc = p.getLocation().add(0, 1, 0);
            Firework fw = p.getWorld().spawn(loc, Firework.class, entity -> {
                FireworkMeta meta = entity.getFireworkMeta();
                meta.setPower(1);
                meta.addEffect(FireworkEffect.builder()
                        .with(FireworkEffect.Type.BALL_LARGE)
                        .withColor(Color.RED, Color.ORANGE, Color.YELLOW)
                        .withFade(Color.WHITE)
                        .flicker(true)
                        .trail(true)
                        .build());
                entity.setFireworkMeta(meta);
            });
            // Let them detonate shortly after
            new BukkitRunnable() {
                @Override
                public void run() {
                    fw.detonate();
                }
            }.runTaskLater(this, 20L + (i * 10L));
        }
    }

    private void particleRainAround(Player p, int durationTicks) {
        new BukkitRunnable() {
            int ticks = 0;
            @Override
            public void run() {
                if (!p.isOnline() || ticks >= durationTicks) {
                    cancel();
                    return;
                }
                Location base = p.getLocation().add(0, 1, 0);
                World w = p.getWorld();
                // Circle of particles
                for (double deg = 0; deg < 360; deg += 20) {
                    double rad = Math.toRadians(deg);
                    double x = Math.cos(rad) * 1.5;
                    double z = Math.sin(rad) * 1.5;
                    w.spawnParticle(Particle.WITCH, base.clone().add(x, 0, z), 2, 0.1, 0.3, 0.1, 0.0);
                    w.spawnParticle(Particle.CRIT, base.clone().add(x, 0.5, z), 1, 0.05, 0.05, 0.05, 0.0);
                }
                // Occasional lightning effect (visual only)
                if (ticks % 40 == 0) {
                    w.strikeLightningEffect(base);
                }
                ticks += 10;
            }
        }.runTaskTimer(this, 0L, 10L);
    }

    // Command handling (includes reload)
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("killstreaks")) return false;

        if (args.length == 0) {
            if (sender instanceof Player player) {
                sendStreakInfo(sender, player, false);
            } else {
                sender.sendMessage(prefix + ChatColor.RED + "Uso: /killstreaks [jugador|top|reset|reload]");
            }
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "top" -> {
                if (!sender.hasPermission("killstreaks.top")) {
                    sender.sendMessage(prefix + ChatColor.RED + "No tienes permiso.");
                    return true;
                }
                int n = 10;
                if (args.length >= 2) {
                    try { n = Math.max(1, Integer.parseInt(args[1])); } catch (NumberFormatException ignored) {}
                }
                showTop(sender, n);
                return true;
            }
            case "reset" -> {
                if (!sender.hasPermission("killstreaks.reset")) {
                    sender.sendMessage(prefix + ChatColor.RED + "No tienes permiso.");
                    return true;
                }
                if (args.length >= 2) {
                    Player target = Bukkit.getPlayerExact(args[1]);
                    if (target == null) {
                        sender.sendMessage(prefix + ChatColor.RED + "Jugador no encontrado: " + args[1]);
                        return true;
                    }
                    currentStreak.remove(target.getUniqueId());
                    sender.sendMessage(prefix + ChatColor.YELLOW + "Racha actual reiniciada para " + target.getName());
                } else if (sender instanceof Player player) {
                    currentStreak.remove(player.getUniqueId());
                    sender.sendMessage(prefix + ChatColor.YELLOW + "Tu racha actual ha sido reiniciada.");
                } else {
                    sender.sendMessage(prefix + ChatColor.RED + "Uso: /killstreaks reset [jugador]");
                }
                return true;
            }
            case "reload" -> {
                if (!sender.hasPermission("killstreaks.reload")) {
                    sender.sendMessage(prefix + ChatColor.RED + "No tienes permiso.");
                    return true;
                }
                reloadLocalConfig();
                sender.sendMessage(prefix + ChatColor.GREEN + "Configuración recargada.");
                return true;
            }
            default -> {
                if (!sender.hasPermission("killstreaks.view.others")) {
                    sender.sendMessage(prefix + ChatColor.RED + "No tienes permiso.");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null) {
                    sender.sendMessage(prefix + ChatColor.RED + "Jugador no encontrado: " + args[0]);
                    return true;
                }
                sendStreakInfo(sender, target, true);
                return true;
            }
        }
    }

    private void showTop(CommandSender sender, int n) {
        if (bestStreak.isEmpty()) {
            sender.sendMessage(prefix + ChatColor.GRAY + "No hay datos aún.");
            return;
        }
        // Snapshot for consistent view
        Map<UUID, Integer> snapshot = new HashMap<>(bestStreak);
        List<Map.Entry<UUID, Integer>> top = snapshot.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(n)
                .collect(Collectors.toList());
        sender.sendMessage(prefix + ChatColor.GOLD + "Top " + n + " mejores rachas:");
        int i = 1;
        for (Map.Entry<UUID, Integer> e : top) {
            OfflinePlayer op = Bukkit.getOfflinePlayer(e.getKey());
            String name = op != null && op.getName() != null ? op.getName() : e.getKey().toString().substring(0, 8);
            sender.sendMessage(ChatColor.YELLOW + String.valueOf(i) + ". " + ChatColor.AQUA + name + ChatColor.GRAY + " - " + ChatColor.GREEN + e.getValue());
            i++;
        }
    }

    private void sendStreakInfo(CommandSender viewer, Player target, boolean isOther) {
        int cur = getCurrentStreak(target);
        int best = getBestStreak(target);
        String who = isOther ? (ChatColor.YELLOW + target.getName() + ChatColor.RESET) : (ChatColor.YELLOW + "Tu" + ChatColor.RESET);
        viewer.sendMessage(prefix + who + " racha actual: " + ChatColor.AQUA + cur);
        viewer.sendMessage(prefix + who + " mejor racha: " + ChatColor.GREEN + best);
        Optional<Integer> next = thresholds.stream().filter(t -> t > cur).min(Integer::compareTo);
        next.ifPresent(n -> viewer.sendMessage(prefix + "Siguiente recompensa en: " + ChatColor.GOLD + n + ChatColor.RESET + " kills"));
    }

    private void showStreakActionBar(Player p, int streak) {
        Optional<Integer> next = thresholds.stream().filter(t -> t > streak).min(Integer::compareTo);
        String remainingStr = next.map(n -> (n - streak) + " kills").orElse("—");
        String text = ChatColor.GREEN + "Has asesinado " + ChatColor.YELLOW + streak + ChatColor.GRAY + " | "
                + ChatColor.GOLD + "Siguiente recompensa en: " + ChatColor.AQUA + remainingStr;
        p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(text));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!command.getName().equalsIgnoreCase("killstreaks")) return Collections.emptyList();
        if (args.length == 1) {
            List<String> base = new ArrayList<>();
            base.add("top");
            if (sender.hasPermission("killstreaks.reset")) base.add("reset");
            if (sender.hasPermission("killstreaks.reload")) base.add("reload");
            if (sender.hasPermission("killstreaks.view.others")) {
                for (Player pl : Bukkit.getOnlinePlayers()) base.add(pl.getName());
            }
            String pref = args[0].toLowerCase(Locale.ROOT);
            base.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(pref));
            Collections.sort(base);
            return base;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("top")) {
            return Arrays.asList("5", "10", "20");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("reset") && sender.hasPermission("killstreaks.reset")) {
            String pref = args[1].toLowerCase(Locale.ROOT);
            List<String> names = new ArrayList<>();
            for (Player pl : Bukkit.getOnlinePlayers()) {
                String n = pl.getName();
                if (n.toLowerCase(Locale.ROOT).startsWith(pref)) names.add(n);
            }
            Collections.sort(names);
            return names;
        }
        return Collections.emptyList();
    }
}
