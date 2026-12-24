package net.mcreator.spudz.init;

import org.bukkit.plugin.java.JavaPlugin;

import net.mcreator.spudz.commands.Start;
import net.mcreator.spudz.commands.Spudz;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;

public class SpudzModCommands {
	public static void register(JavaPlugin plugin) {
		plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands -> {
			commands.registrar().register(Spudz.register());
			commands.registrar().register(Start.register());
		});
	}
}