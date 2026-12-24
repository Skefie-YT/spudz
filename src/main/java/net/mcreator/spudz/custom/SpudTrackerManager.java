package net.mcreator.spudz.tracker;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SpudTrackerManager implements Listener {

    private static final long FIVE_MINUTES_TICKS = 20L * 60L * 5L; // 6000 ticks

    private final JavaPlugin plugin;
    private final NamespacedKey spudKey;
    private final BossBar spudBossBar;
    private final Map<UUID, Scoreboard> playerBoards = new HashMap<>();

    private UUID currentHolderId;
    private String lastKnownHolderName = "None";
    private BukkitTask coordTask;

    public SpudTrackerManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.spudKey = new NamespacedKey(plugin, "tracked_spud_id");
        this.spudBossBar = Bukkit.createBossBar("Spud Holder: None", BarColor.YELLOW, BarStyle.SOLID);
    }

    public UUID getCurrentHolderId() {
        return currentHolderId;
    }

    public Player getCurrentHolderPlayer() {
        if (currentHolderId == null) return null;
        Player holder = Bukkit.getPlayer(currentHolderId);
        return (holder != null && holder.isOnline()) ? holder : null;
    }

    public void startForAdmin(Player admin) {
        if (admin == null) return;
        if (!admin.hasPermission("spudz.start.use") && !admin.hasPermission("spudz.spudtrack.use") && !admin.isOp()) {
            admin.sendMessage(ChatColor.RED + "You don't have permission to use this.");
            return;
        }

        ItemStack spud = createTrackedSpud(admin);
        admin.getInventory().addItem(spud);

        setCurrentHolder(admin);
        startRepeatingTask();

        admin.sendMessage(ChatColor.GREEN + "Spud given to " + admin.getName() + ". Tracking updates on pickup and every 5 minutes.");
    }

    public void startRepeatingTask() {
        stopRepeatingTask();
        coordTask = Bukkit.getScheduler().runTaskTimer(
                plugin,
                this::refreshHolderLocation,
                FIVE_MINUTES_TICKS,
                FIVE_MINUTES_TICKS
        );
    }

    public void stopRepeatingTask() {
        if (coordTask != null) {
            coordTask.cancel();
            coordTask = null;
        }
        spudBossBar.removeAll();
    }

    private ItemStack createTrackedSpud(Player admin) {
        ItemStack item = new ItemStack(Material.POTATO);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.GOLD + "The Spud");
            meta.setLore(List.of(
                    ChatColor.GRAY + "Tracked hot-potato item",
                    ChatColor.DARK_GRAY + "Created by " + admin.getName()
            ));
            meta.getPersistentDataContainer().set(spudKey, PersistentDataType.STRING, UUID.randomUUID().toString());
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Item entityItem = event.getItem();
        if (!isTrackedSpud(entityItem.getItemStack())) return;

        Bukkit.getScheduler().runTask(plugin, () -> setCurrentHolder(player));
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        boolean involvesSpud = isTrackedSpud(event.getCurrentItem()) || isTrackedSpud(event.getCursor());
        if (!involvesSpud) return;

        Bukkit.getScheduler().runTask(plugin, () -> syncHolderFromOnlineInventories(player));
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!isTrackedSpud(event.getOldCursor())) return;

        Bukkit.getScheduler().runTask(plugin, () -> syncHolderFromOnlineInventories(player));
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (!isTrackedSpud(event.getItemDrop().getItemStack())) return;

        Bukkit.getScheduler().runTask(plugin, () -> {
            Player dropper = event.getPlayer();
            if (!playerHasSpud(dropper)) {
                syncHolderFromOnlineInventories(null);
            }
        });
    }

    @EventHandler
    public void onConsume(PlayerItemConsumeEvent event) {
        if (isTrackedSpud(event.getItem())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.RED + "You cannot eat the tracked spud!");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player quitPlayer = event.getPlayer();
        spudBossBar.removePlayer(quitPlayer);
        playerBoards.remove(quitPlayer.getUniqueId());
        if (quitPlayer.getUniqueId().equals(currentHolderId)) {
            lastKnownHolderName = quitPlayer.getName() + " (Offline)";
            spudBossBar.setTitle(ChatColor.RED + "Spud Holder: " + lastKnownHolderName);
        }
    }

    private void setCurrentHolder(Player holder) {
        this.currentHolderId = holder.getUniqueId();
        this.lastKnownHolderName = holder.getName();

        spudBossBar.setTitle(ChatColor.GOLD + "Spud Holder: " + ChatColor.WHITE + holder.getName());
        spudBossBar.setProgress(1.0);

        for (Player online : Bukkit.getOnlinePlayers()) {
            spudBossBar.addPlayer(online);
        }

        updateScoreboard(holder, holder.getLocation(), false);
    }

    private void syncHolderFromOnlineInventories(Player preferred) {
        if (preferred != null && playerHasSpud(preferred)) {
            setCurrentHolder(preferred);
            return;
        }
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (playerHasSpud(online)) {
                setCurrentHolder(online);
                return;
            }
        }
        currentHolderId = null;
        spudBossBar.setTitle(ChatColor.GRAY + "Spud Holder: On Ground / Unheld");
    }

    private void refreshHolderLocation() {
        if (currentHolderId == null) return;
        Player holder = Bukkit.getPlayer(currentHolderId);
        if (holder != null && holder.isOnline() && playerHasSpud(holder)) {
            updateScoreboard(holder, holder.getLocation(), true);
        } else {
            syncHolderFromOnlineInventories(null);
        }
    }

    private boolean playerHasSpud(Player player) {
        for (ItemStack stack : player.getInventory().getContents()) {
            if (isTrackedSpud(stack)) return true;
        }
        return isTrackedSpud(player.getItemOnCursor());
    }

    private boolean isTrackedSpud(ItemStack item) {
        if (item == null || item.getType() != Material.POTATO || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(spudKey, PersistentDataType.STRING);
    }

    private void updateScoreboard(Player holder, Location loc, boolean isScheduledTick) {
        Scoreboard board = playerBoards.computeIfAbsent(holder.getUniqueId(), id -> {
            Scoreboard created = Bukkit.getScoreboardManager().getNewScoreboard();
            Objective obj = created.registerNewObjective("spud_tracker", Criteria.DUMMY, ChatColor.GOLD + "Spud Tracker");
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);
            return created;
        });

        Objective obj = board.getObjective("spud_tracker");
        if (obj == null) return;

        for (String entry : board.getEntries()) {
            board.resetScores(entry);
        }

        String syncTag = isScheduledTick ? "5m sync" : "pickup";
        obj.getScore(ChatColor.YELLOW + "Holder: " + ChatColor.WHITE + holder.getName()).setScore(6);
        obj.getScore(ChatColor.GRAY + "World: " + ChatColor.AQUA + loc.getWorld().getName()).setScore(5);
        obj.getScore(ChatColor.RED + "X: " + ChatColor.WHITE + loc.getBlockX()).setScore(4);
        obj.getScore(ChatColor.GREEN + "Y: " + ChatColor.WHITE + loc.getBlockY()).setScore(3);
        obj.getScore(ChatColor.BLUE + "Z: " + ChatColor.WHITE + loc.getBlockZ()).setScore(2);
        obj.getScore(ChatColor.DARK_GRAY + "Update: " + syncTag).setScore(1);

        holder.setScoreboard(board);
    }
}