package com.companysystem.listeners;

import com.companysystem.CompanySystem;
import com.companysystem.model.Company;
import com.companysystem.model.CompanyInvite;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Listeners for player events
 */
public class PlayerListener implements Listener {

    private final CompanySystem plugin;

    public PlayerListener(CompanySystem plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Check if player has pending invite
        if (plugin.getCompanyData().hasInvite(player.getUniqueId())) {
            CompanyInvite invite = plugin.getCompanyData().getInvite(player.getUniqueId());
            Company company = plugin.getCompanyData().getCompany(invite.getCompanyId());

            if (company != null) {
                // Send reminder about invite
                player.sendMessage(plugin.getConfigManager().formatMessage(
                        "&aYou have a pending invite from &b" + company.getName()));
                player.sendMessage(plugin.getConfigManager().formatMessage(
                        "&aUse &b/company accept &aor &b/company decline"));
            } else {
                // Company no longer exists, remove invite
                plugin.getCompanyData().removeInvite(player.getUniqueId());
            }
        }

        // Check if player is in a company and notify about balance
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());
        if (company != null && company.isOwner(player.getUniqueId())) {
            // Check if company has employees and might need funds for payroll
            if (!company.getEmployees().isEmpty() && company.getBalance() <= 0) {
                player.sendMessage(plugin.getConfigManager().formatMessage(
                        "&cYour company has no funds for payroll!"));
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // Remove any pending invites from this player
        if (plugin.getCompanyData().hasInvite(player.getUniqueId())) {
            plugin.getCompanyData().removeInvite(player.getUniqueId());
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        // Check if right click
        if (!event.getAction().name().contains("RIGHT")) {
            return;
        }

        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.WRITTEN_BOOK) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasLore()) {
            return;
        }

        // Check if it's an invoice
        if (!meta.getLore().get(0).contains("INVOICE")) {
            return;
        }

        Player player = event.getPlayer();
        event.setCancelled(true);

        // Parse invoice data from lore
        double amount = 0;
        String companyName = null;
        String description = null;
        String creatorName = null;
        boolean paid = false;

        for (String line : meta.getLore()) {
            String cleanLine = org.bukkit.ChatColor.stripColor(line);
            if (cleanLine.startsWith("AMOUNT:")) {
                try {
                    amount = Double.parseDouble(cleanLine.replace("AMOUNT:", ""));
                } catch (NumberFormatException e) {
                    // skip
                }
            } else if (cleanLine.startsWith("COMPANY:")) {
                companyName = cleanLine.replace("COMPANY:", "");
            } else if (cleanLine.startsWith("DESCRIPTION:")) {
                description = cleanLine.replace("DESCRIPTION:", "");
            } else if (cleanLine.startsWith("CREATOR:")) {
                creatorName = cleanLine.replace("CREATOR:", "");
            } else if (cleanLine.startsWith("PAID:")) {
                paid = Boolean.parseBoolean(cleanLine.replace("PAID:", ""));
            }
        }

        if (amount <= 0 || companyName == null) {
            return;
        }

        // Show invoice info in chat
        player.sendMessage(plugin.getConfigManager().formatMessage("&8=============================="));
        if (paid) {
            player.sendMessage(plugin.getConfigManager().formatMessage("&a&lINVOICE - PAID"));
        } else {
            player.sendMessage(plugin.getConfigManager().formatMessage("&c&lINVOICE - UNPAID"));
        }
        player.sendMessage(plugin.getConfigManager().formatMessage("&8=============================="));
        player.sendMessage(plugin.getConfigManager().formatMessage("&7Company: &b" + companyName));
        player.sendMessage(plugin.getConfigManager().formatMessage("&7Price: &c" + plugin.getEconomy().format(amount)));
        player.sendMessage(plugin.getConfigManager().formatMessage("&7For: &f" + (description != null ? description : "N/A")));
        if (creatorName != null) {
            player.sendMessage(plugin.getConfigManager().formatMessage("&7Created by: &b" + creatorName));
        }
        player.sendMessage(plugin.getConfigManager().formatMessage("&8=============================="));

        if (paid) {
            // Show who paid
            for (String line : meta.getLore()) {
                String cleanLine = org.bukkit.ChatColor.stripColor(line);
                if (cleanLine.startsWith("PAIDBY:")) {
                    String paidBy = cleanLine.replace("PAIDBY:", "");
                    player.sendMessage(plugin.getConfigManager().formatMessage("&aPaid by: &b" + paidBy));
                    break;
                }
            }
        } else {
            player.sendMessage(plugin.getConfigManager().formatMessage("&aTo pay, use: &b/ipay"));
        }
        player.sendMessage(plugin.getConfigManager().formatMessage("&8=============================="));
    }
}
