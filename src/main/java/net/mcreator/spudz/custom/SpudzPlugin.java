package net.mcreator.spudz;

import net.mcreator.spudz.tracker.SpudTrackerManager;
import net.mcreator.spudz.tracker.SpudzMerchantManager;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class SpudzPlugin {

    public static SpudTrackerManager SPUD_TRACKER;
    public static SpudzMerchantManager SPUDZ_MERCHANT;
    private static boolean initialized = false;

    public static void init(JavaPlugin plugin) {
        if (plugin == null || initialized) {
            return;
        }
        initialized = true;

        SPUD_TRACKER = new SpudTrackerManager(plugin);
        SPUDZ_MERCHANT = new SpudzMerchantManager(plugin, SPUD_TRACKER);

        Bukkit.getPluginManager().registerEvents(SPUD_TRACKER, plugin);
        Bukkit.getPluginManager().registerEvents(SPUDZ_MERCHANT, plugin);
        Bukkit.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onPluginDisable(PluginDisableEvent event) {
                if (event.getPlugin().equals(plugin)) {
                    shutdown();
                }
            }
        }, plugin);

        plugin.getLogger().info("[SPUDZ] Initialized SpudTrackerManager and SpudzMerchantManager.");
    }

    public static void shutdown() {
        if (SPUD_TRACKER != null) {
            SPUD_TRACKER.stopRepeatingTask();
        }
        SPUD_TRACKER = null;
        SPUDZ_MERCHANT = null;
        initialized = false;
    }
}