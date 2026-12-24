package net.mcreator.spudz.procedures;

import net.mcreator.spudz.SpudzMod;
import net.mcreator.spudz.SpudzPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

public class SpudzSpawnProcedure implements Listener {
    public SpudzSpawnProcedure() {
        SpudzPlugin.init(SpudzMod.plugin);
    }

    public static void execute() {
        SpudzPlugin.init(SpudzMod.plugin);
        if (SpudzPlugin.SPUDZ_MERCHANT == null) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("spudz.spudz.use") || player.hasPermission("spudz.spud.use") || player.isOp()) {
                SpudzPlugin.SPUDZ_MERCHANT.spawnForAdmin(player);
                break;
            }
        }
    }
}