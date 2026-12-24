package net.mcreator.spudz.init;

import org.bukkit.plugin.java.JavaPlugin;

import net.mcreator.spudz.procedures.SpudzSpawnProcedure;
import net.mcreator.spudz.procedures.SpudtrackStartProcedure;

public class SpudzModProcedures {
	public static void register(JavaPlugin plugin) {
		plugin.getServer().getPluginManager().registerEvents(new SpudtrackStartProcedure(), plugin);
		plugin.getServer().getPluginManager().registerEvents(new SpudzSpawnProcedure(), plugin);
	}
}