package com.companysystem.commands;

import com.companysystem.CompanySystem;
import com.companysystem.model.Company;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Map;

/**
 * Admin commands for company management
 */
public class CompanyAdminCommand implements CommandExecutor {

    private final CompanySystem plugin;

    public CompanyAdminCommand(CompanySystem plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("companysystem.admin")) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("no-permission")));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "list" -> handleList(sender);
            case "delete" -> handleDelete(sender, args);
            case "setowner" -> handleSetOwner(sender, args);
            case "setbalance" -> handleSetBalance(sender, args);
            case "info" -> handleInfo(sender, args);
            case "reload" -> handleReload(sender);
            default -> sendHelp(sender);
        }

        return true;
    }

    private void handleList(CommandSender sender) {
        Collection<Company> companies = plugin.getCompanyData().getAllCompanies();

        if (companies.isEmpty()) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cNo companies exist!"));
            return;
        }

        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("admin-company-list")));
        for (Company company : companies) {
            String ownerName = Bukkit.getOfflinePlayer(company.getOwner()).getName();
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("company-list-format",
                            Map.of("name", company.getName(), "owner", ownerName))));
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("admin-info-owner", Map.of("owner", ownerName))));
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("admin-info-balance", Map.of("balance", plugin.getEconomy().format(company.getBalance())))));
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("admin-info-employees", Map.of("count", String.valueOf(company.getEmployees().size())))));
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("admin-info-roles", Map.of("count", String.valueOf(company.getRoles().size())))));
            sender.sendMessage("");
        }
    }

    private void handleDelete(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /companyadmin delete <company>"));
            return;
        }

        String companyName = args[1];
        Company company = plugin.getCompanyData().getCompanyByName(companyName);

        if (company == null) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("company-not-found")));
            return;
        }

        // Return balance to owner
        if (company.getBalance() > 0) {
            plugin.getEconomy().deposit(company.getOwner(), company.getBalance());
        }

        plugin.getCompanyData().deleteCompany(company.getId());

        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("company-deleted")));
    }

    private void handleSetOwner(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /companyadmin setowner <company> <player>"));
            return;
        }

        String companyName = args[1];
        String playerName = args[2];

        Company company = plugin.getCompanyData().getCompanyByName(companyName);
        if (company == null) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("company-not-found")));
            return;
        }

        // Find player
        Player newOwner = Bukkit.getPlayer(playerName);
        if (newOwner == null) {
            // Try offline player
            var offlinePlayer = Bukkit.getOfflinePlayer(playerName);
            if (!offlinePlayer.hasPlayedBefore()) {
                sender.sendMessage(plugin.getConfigManager().formatMessage(
                        plugin.getConfigManager().getMessage("player-not-found")));
                return;
            }

            // Remove old owner from company mapping
            plugin.getCompanyData().getPlayerCompanies().remove(company.getOwner());
            company.setOwner(offlinePlayer.getUniqueId());
            plugin.getCompanyData().getPlayerCompanies().put(offlinePlayer.getUniqueId(), company.getId());
        } else {
            // Remove old owner from company mapping
            plugin.getCompanyData().getPlayerCompanies().remove(company.getOwner());
            company.setOwner(newOwner.getUniqueId());
            plugin.getCompanyData().getPlayerCompanies().put(newOwner.getUniqueId(), company.getId());
        }

        plugin.getCompanyData().save();

        sender.sendMessage(plugin.getConfigManager().formatMessage(
                "&aOwner changed successfully!"));
    }

    private void handleSetBalance(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /companyadmin setbalance <company> <amount>"));
            return;
        }

        String companyName = args[1];
        double amount;

        try {
            amount = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invalid-amount")));
            return;
        }

        Company company = plugin.getCompanyData().getCompanyByName(companyName);
        if (company == null) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("company-not-found")));
            return;
        }

        company.setBalance(amount);
        plugin.getCompanyData().save();

        sender.sendMessage(plugin.getConfigManager().formatMessage(
                "&aBalance set to " + plugin.getEconomy().format(amount)));
    }

    private void handleInfo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /companyadmin info <company>"));
            return;
        }

        String companyName = args[1];
        Company company = plugin.getCompanyData().getCompanyByName(companyName);

        if (company == null) {
            sender.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("company-not-found")));
            return;
        }

        String ownerName = Bukkit.getOfflinePlayer(company.getOwner()).getName();

        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("admin-company-info")));
        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("admin-info-id", Map.of("id", company.getId().toString()))));
        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("admin-info-name", Map.of("name", company.getName()))));
        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("admin-info-owner", Map.of("owner", ownerName))));
        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("admin-info-balance", Map.of("balance", plugin.getEconomy().format(company.getBalance())))));
        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("admin-info-employees", Map.of("count", String.valueOf(company.getEmployees().size())))));
        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("admin-info-roles", Map.of("count", String.valueOf(company.getRoles().size())))));
        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("admin-info-created", Map.of("date", String.valueOf(company.getCreatedAt())))));
    }

    private void handleReload(CommandSender sender) {
        plugin.getConfigManager().reload();
        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("config-reloaded")));
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("admin-company-list")));
        sender.sendMessage(plugin.getConfigManager().formatMessage("&7/companyadmin list - List all companies"));
        sender.sendMessage(plugin.getConfigManager().formatMessage("&7/companyadmin delete <company> - Delete company"));
        sender.sendMessage(plugin.getConfigManager().formatMessage("&7/companyadmin setowner <company> <player> - Set owner"));
        sender.sendMessage(plugin.getConfigManager().formatMessage("&7/companyadmin setbalance <company> <amount> - Set balance"));
        sender.sendMessage(plugin.getConfigManager().formatMessage("&7/companyadmin info <company> - Company info"));
        sender.sendMessage(plugin.getConfigManager().formatMessage("&7/companyadmin reload - Reload config"));
    }
}
