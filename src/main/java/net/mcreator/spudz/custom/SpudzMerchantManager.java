package net.mcreator.spudz.tracker;

import io.papermc.paper.event.player.PlayerTradeEvent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

public final class SpudzMerchantManager implements Listener {

    private static final int ONE_MINUTE_TICKS = 20 * 60;
    private static final int FIVE_MINUTES_TICKS = 20 * 60 * 5;

    private final JavaPlugin plugin;
    private final SpudTrackerManager tracker;
    private final NamespacedKey merchantKey;
    private final NamespacedKey ownerKey;
    private final NamespacedKey actionKey;

    public SpudzMerchantManager(JavaPlugin plugin, SpudTrackerManager tracker) {
        this.plugin = plugin;
        this.tracker = tracker;
        this.merchantKey = new NamespacedKey(plugin, "spudz_merchant");
        this.ownerKey = new NamespacedKey(plugin, "spudz_merchant_owner");
        this.actionKey = new NamespacedKey(plugin, "spud_effect_action");
    }

    public void spawnForAdmin(Player admin) {
        if (admin == null) return;
        if (!admin.hasPermission("spudz.spudz.use") && !admin.hasPermission("spudz.spud.use") && !admin.isOp()) {
            admin.sendMessage(ChatColor.RED + "You don't have permission to use /spudz.");
            return;
        }

        removeExistingMerchantsFor(admin);
        spawnSpudzVillager(admin);
        admin.sendMessage(ChatColor.GREEN + "Spawned the Spudz merchant.");
    }

    private void removeExistingMerchantsFor(Player admin) {
        String ownerId = admin.getUniqueId().toString();
        for (org.bukkit.World world : Bukkit.getWorlds()) {
            for (Villager villager : world.getEntitiesByClass(Villager.class)) {
                if (!villager.getPersistentDataContainer().has(merchantKey, PersistentDataType.BYTE)) {
                    continue;
                }
                String existingOwner = villager.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
                if (existingOwner == null || existingOwner.equals(ownerId)) {
                    villager.remove();
                }
            }
        }
    }

    private void spawnSpudzVillager(Player admin) {
        Location loc = admin.getLocation();
        Villager villager = (Villager) loc.getWorld().spawnEntity(loc, EntityType.VILLAGER);
        villager.setCustomName(ChatColor.GOLD + "Spudz Broker");
        villager.setCustomNameVisible(true);
        villager.setAI(false);
        villager.setInvulnerable(true);
        villager.setProfession(Villager.Profession.FARMER);
        villager.setVillagerType(Villager.Type.PLAINS);

        villager.getPersistentDataContainer().set(merchantKey, PersistentDataType.BYTE, (byte) 1);
        villager.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, admin.getUniqueId().toString());

        MerchantRecipe glowRecipe = createRecipe(
                new ItemStack(Material.POTATO, 10),
                createToken(ChatColor.YELLOW + "Pulse: Glow (1m)", "glow_1m")
        );

        MerchantRecipe slowRecipe = createRecipe(
                new ItemStack(Material.POTATO, 50),
                createToken(ChatColor.DARK_PURPLE + "Curse: Slowness (5m)", "slow_5m")
        );

        villager.setRecipes(List.of(glowRecipe, slowRecipe));
    }

    private MerchantRecipe createRecipe(ItemStack cost, ItemStack result) {
        MerchantRecipe recipe = new MerchantRecipe(result, Integer.MAX_VALUE);
        recipe.addIngredient(cost);
        recipe.setExperienceReward(false);
        return recipe;
    }

    private ItemStack createToken(String name, String actionId) {
        ItemStack token = new ItemStack(Material.PAPER);
        ItemMeta meta = token.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(List.of(ChatColor.GRAY + "Applies effect to current Spud holder"));
            meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, actionId);
            token.setItemMeta(meta);
        }
        return token;
    }

    @EventHandler
    public void onPlayerTrade(PlayerTradeEvent event) {
        if (!(event.getVillager() instanceof Villager villager)) return;
        if (!villager.getPersistentDataContainer().has(merchantKey, PersistentDataType.BYTE)) return;

        ItemStack result = event.getTrade().getResult();
        if (result == null || !result.hasItemMeta()) return;

        String action = result.getItemMeta().getPersistentDataContainer().get(actionKey, PersistentDataType.STRING);
        if (action == null) return;

        Player buyer = event.getPlayer();
        Player holder = tracker.getCurrentHolderPlayer();

        if (holder == null) {
            buyer.sendMessage(ChatColor.RED + "No online player is currently holding the Spud.");
            return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> buyer.getInventory().removeItem(stripAmount(result)));

        switch (action) {
            case "glow_1m" -> {
                holder.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, ONE_MINUTE_TICKS, 0, false, true, true));
                buyer.sendMessage(ChatColor.YELLOW + "Applied Glowing (1m) to " + holder.getName() + "!");
                holder.sendMessage(ChatColor.YELLOW + "You are now glowing for 1 minute!");
            }
            case "slow_5m" -> {
                holder.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, FIVE_MINUTES_TICKS, 1, false, true, true));
                buyer.sendMessage(ChatColor.DARK_PURPLE + "Applied Slowness (5m) to " + holder.getName() + "!");
                holder.sendMessage(ChatColor.RED + "You feel heavy... Slowness applied for 5 minutes!");
            }
            default -> {
            }
        }
    }

    private ItemStack stripAmount(ItemStack stack) {
        ItemStack copy = stack.clone();
        copy.setAmount(1);
        return copy;
    }
}