package net.mcreator.spudz.procedures;

import net.mcreator.spudz.SpudzMod;
import net.mcreator.spudz.SpudzPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

public class SpudtrackStartProcedure implements Listener {
    public SpudtrackStartProcedure() {
        SpudzPlugin.init(SpudzMod.plugin);
    }

    public static void execute() {
        SpudzPlugin.init(SpudzMod.plugin);
        if (SpudzPlugin.SPUD_TRACKER == null) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("spudz.start.use") || player.hasPermission("spudz.spudtrack.use") || player.isOp()) {
                SpudzPlugin.SPUD_TRACKER.startForAdmin(player);
                break;
            }
        }
    }
}