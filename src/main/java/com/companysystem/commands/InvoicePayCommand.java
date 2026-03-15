package com.companysystem.commands;

import com.companysystem.CompanySystem;
import com.companysystem.model.Company;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Handle /ipay command to pay for invoice in hand
 */
public class InvoicePayCommand implements CommandExecutor {

    private final CompanySystem plugin;

    public InvoicePayCommand(CompanySystem plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("must-be-player")));
            return true;
        }

        Player player = (Player) sender;

        // Get item in hand
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType() != Material.WRITTEN_BOOK) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invoice-no-item")));
            return true;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasLore()) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invoice-invalid")));
            return true;
        }

        // Check if it's an invoice
        if (!meta.getLore().get(0).contains("INVOICE")) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invoice-invalid")));
            return true;
        }

        // Parse invoice data
        double amount = 0;
        String companyName = null;
        String companyIdStr = null;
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
            } else if (cleanLine.startsWith("COMPANYID:")) {
                companyIdStr = cleanLine.replace("COMPANYID:", "");
            } else if (cleanLine.startsWith("DESCRIPTION:")) {
                description = cleanLine.replace("DESCRIPTION:", "");
            } else if (cleanLine.startsWith("CREATOR:")) {
                creatorName = cleanLine.replace("CREATOR:", "");
            } else if (cleanLine.startsWith("PAID:")) {
                paid = Boolean.parseBoolean(cleanLine.replace("PAID:", ""));
            }
        }

        if (amount <= 0 || companyIdStr == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invoice-invalid-data")));
            return true;
        }

        if (paid) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invoice-already-paid")));
            return true;
        }

        // Check if player has enough money
        if (!plugin.getEconomy().hasEnough(player.getUniqueId(), amount)) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("insufficient-funds")));
            return true;
        }

        // Process payment
        try {
            UUID companyId = UUID.fromString(companyIdStr);
            Company company = plugin.getCompanyData().getCompany(companyId);

            if (company == null) {
                player.sendMessage(plugin.getConfigManager().formatMessage(
                        plugin.getConfigManager().getMessage("company-not-found")));
                return true;
            }

            // Withdraw from player
            plugin.getEconomy().withdraw(player.getUniqueId(), amount);

            // Deposit to company
            company.deposit(amount);

            // Record stats
            plugin.getCompanyData().recordPayment(companyId, amount, player.getName());

            // Update book to paid version with all info in pages
            BookMeta bookMeta = (BookMeta) item.getItemMeta();

            // Create page with paid info (start directly from Company)
            StringBuilder page1 = new StringBuilder();
            page1.append(plugin.getConfigManager().formatInvoiceText("&8Company: &3" + companyName + "\n"));
            page1.append(plugin.getConfigManager().formatInvoiceText("&8Amount: &c" + plugin.getEconomy().format(amount) + "\n\n"));
            page1.append(plugin.getConfigManager().formatInvoiceText("&8For: &7" + description + "\n\n"));
            page1.append(plugin.getConfigManager().formatInvoiceText("&8Made by: &3" + creatorName + "\n"));
            page1.append(plugin.getConfigManager().formatInvoiceText("&8Paid by: &3" + player.getName() + "\n"));

            // Get current time
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String timeStr = sdf.format(new java.util.Date());
            page1.append(plugin.getConfigManager().formatInvoiceText("&8Time: &3" + timeStr));

            List<String> pages = new ArrayList<>();
            pages.add(page1.toString());
            bookMeta.setPages(pages);

            // Update lore
            List<String> newLore = new ArrayList<>();
            newLore.add(plugin.getConfigManager().formatInvoiceText("&aPAID"));
            newLore.add(plugin.getConfigManager().formatInvoiceText("&aAMOUNT:" + amount));
            newLore.add(plugin.getConfigManager().formatInvoiceText("&aCOMPANY:" + companyName));
            newLore.add(plugin.getConfigManager().formatInvoiceText("&aDESCRIPTION:" + description));
            newLore.add(plugin.getConfigManager().formatInvoiceText("&aPAIDBY:" + player.getName()));
            newLore.add(plugin.getConfigManager().formatInvoiceText("&aTIME:" + System.currentTimeMillis()));
            bookMeta.setLore(newLore);

            // Set new title
            bookMeta.setTitle(plugin.getConfigManager().formatInvoiceText("&a&lPAID"));

            item.setItemMeta(bookMeta);

            // Notify player
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invoice-paid",
                            Map.of("amount", plugin.getEconomy().format(amount), "company", companyName))));

            // Notify company owner
            Player owner = plugin.getServer().getPlayer(company.getOwner());
            if (owner != null) {
                owner.sendMessage(plugin.getConfigManager().formatMessage(
                        plugin.getConfigManager().getMessage("invoice-payment-received",
                                Map.of("player", player.getName(), "amount", plugin.getEconomy().format(amount), "description", description))));
            }

            // Log transaction
            if (plugin.getConfigManager().isLogTransactions()) {
                plugin.log("[INVOICE] " + player.getName() + " paid " +
                        plugin.getEconomy().format(amount) + " to " + companyName + " for: " + description);
            }

            plugin.getCompanyData().save();

        } catch (IllegalArgumentException e) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invoice-invalid")));
        }

        return true;
    }
}
