/*
 *	MCreator note:
 *
 *	If you lock base mod element files, you can edit this file and the proxy files
 *	and they won't get overwritten. If you change your mod package or modid, you
 *	need to apply these changes to this file MANUALLY.
 *
 *
 *	If you do not lock base mod element files in Workspace settings, this file
 *	will be REGENERATED on each build.
 *
 */
package net.mcreator.spudz;

import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.Server;

import net.mcreator.spudz.init.SpudzModProcedures;
import net.mcreator.spudz.init.SpudzModCommands;

public class SpudzMod extends JavaPlugin {
	public static JavaPlugin plugin;
	public static Server server;

	@Override
	public void onEnable() {
		plugin = this;
		server = this.getServer();
		SpudzModCommands.register(this);
		SpudzModProcedures.register(this);
	}

	@Override
	public void onDisable() {
	}
}