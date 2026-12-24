package net.mcreator.spudz.commands;

import org.bukkit.entity.Entity;
import org.bukkit.block.BlockFace;
import org.bukkit.World;

import net.mcreator.spudz.procedures.SpudzSpawnProcedure;

import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.tree.LiteralCommandNode;

public class Spudz {
	public static LiteralCommandNode<CommandSourceStack> register() {
		return Commands.literal("spudz").requires(s -> s.getSender().hasPermission("spudz.spudz.use")).executes(arguments -> {
			World world = arguments.getSource().getLocation().getWorld();
			double x = arguments.getSource().getLocation().x();
			double y = arguments.getSource().getLocation().y();
			double z = arguments.getSource().getLocation().z();
			Entity entity = arguments.getSource().getExecutor();
			BlockFace direction = BlockFace.DOWN;
			if (entity != null)
				direction = entity.getFacing();

			SpudzSpawnProcedure.execute();
			return 0;
		}).build();
	}
}