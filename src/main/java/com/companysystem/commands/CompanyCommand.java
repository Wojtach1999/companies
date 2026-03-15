package com.companysystem.commands;

import com.companysystem.CompanySystem;
import com.companysystem.model.Company;
import com.companysystem.model.CompanyInvite;
import com.companysystem.model.Employee;
import com.companysystem.model.Role;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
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
 * Main company command handler
 */
public class CompanyCommand implements CommandExecutor {

    private final CompanySystem plugin;

    public CompanyCommand(CompanySystem plugin) {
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

        if (args.length == 0) {
            handleHelp(player, new String[]{"help", "1"});
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "create" -> handleCreate(player, args);
            case "delete" -> handleDelete(player);
            case "info" -> handleInfo(player);
            case "list" -> handleList(player);
            case "employees" -> handleEmployees(player);
            case "deposit" -> handleDeposit(player, args);
            case "withdraw" -> handleWithdraw(player, args);
            case "invite" -> handleInvite(player, args);
            case "accept" -> handleAccept(player);
            case "decline" -> handleDecline(player);
            case "leave" -> handleLeave(player);
            case "role" -> handleRole(player, args);
            case "setrole" -> handleSetRole(player, args);
            case "fire" -> handleFire(player, args);
            case "invoice" -> handleInvoice(player, args);
            case "stats" -> handleStats(player);
            case "invoices" -> handleInvoices(player, args);
            case "help" -> handleHelp(player, args);
            default -> sendHelp(player);
        }

        return true;
    }

    private void handleCreate(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company create <name>"));
            return;
        }

        // Check if player already has a company
        if (plugin.getCompanyData().isPlayerInCompany(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("already-in-company")));
            return;
        }

        String name = args[1];

        // Validate name length
        int minLength = plugin.getConfigManager().getMinNameLength();
        int maxLength = plugin.getConfigManager().getMaxNameLength();

        if (name.length() < minLength || name.length() > maxLength) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("company-name-invalid")));
            return;
        }

        // Check if company name exists
        if (plugin.getCompanyData().companyExists(name)) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("company-name-exists")));
            return;
        }

        // Check and deduct creation cost
        double cost = plugin.getConfigManager().getCreateCost();
        if (cost > 0) {
            if (!plugin.getEconomy().hasEnough(player.getUniqueId(), cost)) {
                player.sendMessage(plugin.getConfigManager().formatMessage(
                        plugin.getConfigManager().getMessage("insufficient-funds")));
                return;
            }
            plugin.getEconomy().withdraw(player.getUniqueId(), cost);
        }

        // Create company
        if (plugin.getCompanyData().createCompany(name, player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("company-created")));
        } else {
            // Refund if creation failed
            if (cost > 0) {
                plugin.getEconomy().deposit(player.getUniqueId(), cost);
            }
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cFailed to create company!"));
        }
    }

    private void handleDelete(Player player) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (!company.isOwner(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-owner")));
            return;
        }

        // Return remaining balance to owner
        if (company.getBalance() > 0) {
            plugin.getEconomy().deposit(player.getUniqueId(), company.getBalance());
        }

        plugin.getCompanyData().deleteCompany(company.getId());

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("company-deleted")));
    }

    private void handleInfo(Player player) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        sendCompanyInfo(player, company);
    }

    private void sendCompanyInfo(Player player, Company company) {
        String ownerName = Bukkit.getOfflinePlayer(company.getOwner()).getName();
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("company-info")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("info-name", Map.of("name", company.getName()))));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("info-owner", Map.of("owner", ownerName))));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("info-balance", Map.of("balance", plugin.getEconomy().format(company.getBalance())))));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("info-employees", Map.of("count", String.valueOf(company.getEmployees().size())))));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("info-roles", Map.of("count", String.valueOf(company.getRoles().size())))));
    }

    private void handleList(Player player) {
        var companies = plugin.getCompanyData().getAllCompanies();

        if (companies.isEmpty()) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("company-not-found")));
            return;
        }

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("company-list-title")));
        for (Company company : companies) {
            String ownerName = Bukkit.getOfflinePlayer(company.getOwner()).getName();
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("company-list-format",
                            Map.of("name", company.getName(), "owner", ownerName))));
        }
    }

    private void handleEmployees(Player player) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (company.getEmployees().isEmpty()) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("employee-not-found")));
            return;
        }

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("employees-title")));
        for (Map.Entry<UUID, Employee> entry : company.getEmployees().entrySet()) {
            String name = Bukkit.getOfflinePlayer(entry.getKey()).getName();
            String role = entry.getValue().getRole();
            Role roleObj = company.getRole(role);
            String salary = roleObj != null ? plugin.getEconomy().format(roleObj.getSalary()) : "0";
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("employees-format",
                            Map.of("name", name, "role", role, "salary", salary))));
        }
    }

    private void handleDeposit(Player player, String[] args) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (!company.isOwner(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-owner")));
            return;
        }

        if (args.length < 2) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company deposit <amount>"));
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invalid-amount")));
            return;
        }

        if (amount <= 0) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invalid-amount")));
            return;
        }

        if (!plugin.getEconomy().hasEnough(player.getUniqueId(), amount)) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("insufficient-funds")));
            return;
        }

        plugin.getEconomy().withdraw(player.getUniqueId(), amount);
        company.deposit(amount);
        plugin.getCompanyData().save();

        if (plugin.getConfigManager().isLogTransactions()) {
            plugin.log("[DEPOSIT] " + player.getName() + " deposited " +
                    plugin.getEconomy().format(amount) + " to " + company.getName());
        }

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("deposit-success",
                        Map.of("amount", plugin.getEconomy().format(amount)))));
    }

    private void handleWithdraw(Player player, String[] args) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (!company.isOwner(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-owner")));
            return;
        }

        if (args.length < 2) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company withdraw <amount>"));
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invalid-amount")));
            return;
        }

        if (amount <= 0) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invalid-amount")));
            return;
        }

        if (!company.withdraw(amount)) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("insufficient-funds")));
            return;
        }

        plugin.getEconomy().deposit(player.getUniqueId(), amount);
        plugin.getCompanyData().save();

        if (plugin.getConfigManager().isLogTransactions()) {
            plugin.log("[WITHDRAW] " + player.getName() + " withdrew " +
                    plugin.getEconomy().format(amount) + " from " + company.getName());
        }

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("withdraw-success",
                        Map.of("amount", plugin.getEconomy().format(amount)))));
    }

    private void handleInvite(Player player, String[] args) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (!company.isOwner(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-owner")));
            return;
        }

        if (args.length < 2) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company invite <player>"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("player-not-found")));
            return;
        }

        // Check if target is already in a company
        if (plugin.getCompanyData().isPlayerInCompany(target.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cThis player is already in a company!"));
            return;
        }

        // Check if there's already an invite
        if (plugin.getCompanyData().hasInvite(target.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cThis player already has a pending invite!"));
            return;
        }

        plugin.getCompanyData().createInvite(company.getId(), target.getUniqueId());

        // Notify target
        target.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("invite-received",
                        Map.of("company", company.getName()))));

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("invite-sent",
                        Map.of("player", target.getName()))));
    }

    private void handleAccept(Player player) {
        if (plugin.getCompanyData().isPlayerInCompany(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("already-in-company")));
            return;
        }

        CompanyInvite invite = plugin.getCompanyData().getInvite(player.getUniqueId());
        if (invite == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("no-invites")));
            return;
        }

        Company company = plugin.getCompanyData().getCompany(invite.getCompanyId());
        if (company == null) {
            plugin.getCompanyData().removeInvite(player.getUniqueId());
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("company-not-found")));
            return;
        }

        // Add employee to company
        plugin.getCompanyData().addEmployeeToCompany(company, player.getUniqueId(), "Employee");
        plugin.getCompanyData().removeInvite(player.getUniqueId());

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("invite-accepted")));

        // Notify owner
        Player owner = Bukkit.getPlayer(company.getOwner());
        if (owner != null) {
            owner.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("employee-hired",
                            Map.of("player", player.getName()))));
        }
    }

    private void handleDecline(Player player) {
        if (!plugin.getCompanyData().hasInvite(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("no-invites")));
            return;
        }

        plugin.getCompanyData().removeInvite(player.getUniqueId());

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("invite-declined")));
    }

    private void handleLeave(Player player) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (company.isOwner(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cOwner cannot leave! Delete the company instead."));
            return;
        }

        plugin.getCompanyData().removeEmployeeFromCompany(company, player.getUniqueId());

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("left-company")));

        // Notify owner
        Player owner = Bukkit.getPlayer(company.getOwner());
        if (owner != null) {
            owner.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("employee-left",
                            Map.of("player", player.getName()))));
        }
    }

    private void handleFire(Player player, String[] args) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (!company.isOwner(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-owner")));
            return;
        }

        if (args.length < 2) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company fire <player>"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("player-not-found")));
            return;
        }

        Employee employee = company.getEmployee(target.getUniqueId());
        if (employee == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("employee-not-found")));
            return;
        }

        plugin.getCompanyData().removeEmployeeFromCompany(company, target.getUniqueId());

        target.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("employee-fired",
                        Map.of("player", target.getName()))));

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("employee-fired",
                        Map.of("player", target.getName()))));
    }

    private void handleRole(Player player, String[] args) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (!company.isOwner(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-owner")));
            return;
        }

        if (args.length < 2) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company role <create|delete|rename|setsalary|list> [args]"));
            return;
        }

        String action = args[1].toLowerCase();

        switch (action) {
            case "create" -> handleRoleCreate(player, company, args);
            case "delete" -> handleRoleDelete(player, company, args);
            case "rename" -> handleRoleRename(player, company, args);
            case "setsalary" -> handleRoleSetSalary(player, company, args);
            case "list" -> handleRoleList(player, company);
            default -> player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUnknown role command!"));
        }
    }

    private void handleRoleCreate(Player player, Company company, String[] args) {
        if (args.length < 3) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company role create <name> [salary]"));
            return;
        }

        String name = args[2];
        double salary = 0.0;

        if (args.length >= 4) {
            try {
                salary = Double.parseDouble(args[3]);
            } catch (NumberFormatException e) {
                player.sendMessage(plugin.getConfigManager().formatMessage(
                        plugin.getConfigManager().getMessage("invalid-amount")));
                return;
            }
        }

        if (company.hasRole(name)) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("role-already-exists")));
            return;
        }

        company.addRole(new Role(name, salary));
        plugin.getCompanyData().save();

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("role-created")));
    }

    private void handleRoleDelete(Player player, Company company, String[] args) {
        if (args.length < 3) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company role delete <name>"));
            return;
        }

        String name = args[2];

        if (!company.hasRole(name)) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("role-not-found")));
            return;
        }

        // Check if any employee has this role
        for (Employee employee : company.getEmployees().values()) {
            if (employee.getRole().equals(name)) {
                player.sendMessage(plugin.getConfigManager().formatMessage(
                        "&cCannot delete role that is assigned to employees!"));
                return;
            }
        }

        company.removeRole(name);
        plugin.getCompanyData().save();

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("role-deleted")));
    }

    private void handleRoleRename(Player player, Company company, String[] args) {
        if (args.length < 4) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company role rename <old> <new>"));
            return;
        }

        String oldName = args[2];
        String newName = args[3];

        if (!company.hasRole(oldName)) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("role-not-found")));
            return;
        }

        if (company.hasRole(newName)) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("role-already-exists")));
            return;
        }

        Role role = company.getRole(oldName);
        double salary = role.getSalary();

        company.removeRole(oldName);
        company.addRole(new Role(newName, salary));

        // Update employees with old role
        for (Employee employee : company.getEmployees().values()) {
            if (employee.getRole().equals(oldName)) {
                employee.setRole(newName);
            }
        }

        plugin.getCompanyData().save();

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("role-renamed")));
    }

    private void handleRoleSetSalary(Player player, Company company, String[] args) {
        if (args.length < 4) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company role setsalary <name> <amount>"));
            return;
        }

        String name = args[2];
        double salary;

        try {
            salary = Double.parseDouble(args[3]);
        } catch (NumberFormatException e) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invalid-amount")));
            return;
        }

        if (salary < 0) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cSalary cannot be negative!"));
            return;
        }

        if (!company.hasRole(name)) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("role-not-found")));
            return;
        }

        Role role = company.getRole(name);
        role.setSalary(salary);
        plugin.getCompanyData().save();

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("role-salary-updated")));
    }

    private void handleRoleList(Player player, Company company) {
        if (company.getRoles().isEmpty()) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("role-not-found")));
            return;
        }

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("roles-title")));
        for (Role role : company.getRoles().values()) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("roles-format",
                            Map.of("name", role.getName(), "salary", plugin.getEconomy().format(role.getSalary())))));
        }
    }

    private void handleSetRole(Player player, String[] args) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (!company.isOwner(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-owner")));
            return;
        }

        if (args.length < 3) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company setrole <player> <role>"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("player-not-found")));
            return;
        }

        Employee employee = company.getEmployee(target.getUniqueId());
        if (employee == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("employee-not-found")));
            return;
        }

        String roleName = args[2];
        if (!company.hasRole(roleName)) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("role-not-found")));
            return;
        }

        employee.setRole(roleName);
        plugin.getCompanyData().save();

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("role-assigned",
                        Map.of("player", target.getName()))));
    }

    private void handleInvoice(Player player, String[] args) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (args.length < 3) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company invoice <amount> <text>"));
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invalid-amount")));
            return;
        }

        if (amount <= 0) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("invalid-amount")));
            return;
        }

        // Build description from remaining args
        StringBuilder descBuilder = new StringBuilder();
        for (int i = 2; i < args.length; i++) {
            if (i > 2) descBuilder.append(" ");
            descBuilder.append(args[i]);
        }
        String description = descBuilder.toString();

        // Create written book
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();

        // Set title and author
        meta.setTitle(plugin.getConfigManager().formatInvoiceText(
                plugin.getConfigManager().getInvoiceTitle()));
        meta.setAuthor(company.getName());

        // Get translated invoice text
        String line1 = plugin.getConfigManager().getMessage("invoice-book-line1");
        String titleText = plugin.getConfigManager().getMessage("invoice-book-title");
        String statusText = plugin.getConfigManager().getMessage("invoice-book-status");
        String companyLabel = plugin.getConfigManager().getMessage("invoice-book-company");
        String amountLabel = plugin.getConfigManager().getMessage("invoice-book-amount");
        String forLabel = plugin.getConfigManager().getMessage("invoice-book-for");
        String madeByLabel = plugin.getConfigManager().getMessage("invoice-book-made-by");

        // Create page with invoice info (darker colors for readability)
        StringBuilder page1 = new StringBuilder();
        page1.append(plugin.getConfigManager().formatInvoiceText("&0" + line1 + "\n"));
        page1.append(plugin.getConfigManager().formatInvoiceText("&c" + titleText + "\n"));
        page1.append(plugin.getConfigManager().formatInvoiceText("&0" + line1 + "\n\n"));
        page1.append(plugin.getConfigManager().formatInvoiceText(statusText + "\n\n"));
        page1.append(plugin.getConfigManager().formatInvoiceText("&8" + companyLabel + " &3" + company.getName() + "\n"));
        page1.append(plugin.getConfigManager().formatInvoiceText("&8" + amountLabel + " &c" + plugin.getEconomy().format(amount) + "\n\n"));
        page1.append(plugin.getConfigManager().formatInvoiceText("&8" + forLabel + " &7" + description + "\n\n"));
        page1.append(plugin.getConfigManager().formatInvoiceText("&8" + madeByLabel + " &3" + player.getName()));

        List<String> pages = new ArrayList<>();
        pages.add(page1.toString());
        meta.setPages(pages);

        // Set lore with data (for identification)
        List<String> lore = new ArrayList<>();
        lore.add(plugin.getConfigManager().formatInvoiceText("&c" + titleText));
        lore.add(plugin.getConfigManager().formatInvoiceText("&cAMOUNT:" + amount));
        lore.add(plugin.getConfigManager().formatInvoiceText("&cCOMPANY:" + company.getName()));
        lore.add(plugin.getConfigManager().formatInvoiceText("&cCOMPANYID:" + company.getId().toString()));
        lore.add(plugin.getConfigManager().formatInvoiceText("&cDESCRIPTION:" + description));
        lore.add(plugin.getConfigManager().formatInvoiceText("&cCREATOR:" + player.getName()));
        lore.add(plugin.getConfigManager().formatInvoiceText("&cPAID:false"));
        lore.add(plugin.getConfigManager().formatInvoiceText("&cTIME:" + System.currentTimeMillis()));
        meta.setLore(lore);

        book.setItemMeta(meta);

        // Give book to player
        player.getInventory().addItem(book);

        // Record invoice created
        plugin.getCompanyData().recordInvoiceCreated(company.getId());

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("invoice-created-message",
                        Map.of("amount", plugin.getEconomy().format(amount)))));
    }

    private void handleStats(Player player) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (!company.isOwner(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-owner")));
            return;
        }

        // Get stats from company data
        Map<String, Object> stats = plugin.getCompanyData().getCompanyStats(company.getId());

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("stats-title")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("stats-company", Map.of("company", company.getName()))));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("stats-total-invoices", Map.of("count", String.valueOf(stats.getOrDefault("totalInvoices", 0))))));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("stats-total-earned", Map.of("amount", plugin.getEconomy().format((double) stats.getOrDefault("totalEarned", 0.0))))));
        player.sendMessage(plugin.getConfigManager().formatMessage("&7"));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("stats-earnings-by-player")));

        @SuppressWarnings("unchecked")
        List<Map.Entry<String, Double>> topEarners = (List<Map.Entry<String, Double>>) stats.getOrDefault("topEarners", new ArrayList<>());
        int rank = 1;
        for (Map.Entry<String, Double> entry : topEarners) {
            if (rank > 5) break;
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("stats-rank-format",
                            Map.of("rank", String.valueOf(rank), "player", entry.getKey(), "amount", plugin.getEconomy().format(entry.getValue())))));
            rank++;
        }

        player.sendMessage(plugin.getConfigManager().formatMessage("&7"));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("stats-recent-invoices", Map.of("count", String.valueOf(stats.getOrDefault("recentInvoices", 0))))));
    }

    private void handleInvoices(Player player, String[] args) {
        Company company = plugin.getCompanyData().getPlayerCompany(player.getUniqueId());

        if (company == null) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-in-company")));
            return;
        }

        if (!company.isOwner(player.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("not-owner")));
            return;
        }

        if (args.length < 2) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    "&cUsage: /company invoices <player>"));
            return;
        }

        String playerName = args[1];
        org.bukkit.OfflinePlayer target = plugin.getServer().getOfflinePlayer(playerName);

        // Get stats for this company's earnings
        Map<String, Object> stats = plugin.getCompanyData().getCompanyStats(company.getId());

        @SuppressWarnings("unchecked")
        Map<String, Double> earningsHistory = (Map<String, Double>) stats.getOrDefault("earningsHistory", new java.util.HashMap<>());

        Double earnings = earningsHistory.getOrDefault(playerName, 0.0);

        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("player-invoices-title")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("player-invoices-player", Map.of("player", playerName))));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("player-invoices-total", Map.of("amount", plugin.getEconomy().format(earnings)))));

        // Also check if player is in company
        if (company.hasEmployee(target.getUniqueId())) {
            Employee emp = company.getEmployee(target.getUniqueId());
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("player-invoices-role", Map.of("role", emp.getRole()))));
        } else if (company.isOwner(target.getUniqueId())) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("player-invoices-owner")));
        } else {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("player-invoices-not-in-company")));
        }
    }

    private void handleHelp(Player player, String[] args) {
        int page = 1;
        if (args.length > 1) {
            try {
                page = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                page = 1;
            }
        }

        // Define help pages using translations
        String[][] pages = {
            // Page 1 - Basic commands
            {
                plugin.getConfigManager().getMessage("help-page-1-title"),
                plugin.getConfigManager().getMessage("help-help"),
                plugin.getConfigManager().getMessage("help-create"),
                plugin.getConfigManager().getMessage("help-delete"),
                plugin.getConfigManager().getMessage("help-info"),
                plugin.getConfigManager().getMessage("help-list"),
                plugin.getConfigManager().getMessage("help-employees")
            },
            // Page 2 - Money commands
            {
                plugin.getConfigManager().getMessage("help-page-2-title"),
                plugin.getConfigManager().getMessage("help-deposit"),
                plugin.getConfigManager().getMessage("help-withdraw"),
                plugin.getConfigManager().getMessage("help-invite"),
                plugin.getConfigManager().getMessage("help-accept"),
                plugin.getConfigManager().getMessage("help-decline"),
                plugin.getConfigManager().getMessage("help-leave"),
                plugin.getConfigManager().getMessage("help-fire")
            },
            // Page 3 - Role & Invoice commands
            {
                plugin.getConfigManager().getMessage("help-page-3-title"),
                plugin.getConfigManager().getMessage("help-role-create"),
                plugin.getConfigManager().getMessage("help-role-delete"),
                plugin.getConfigManager().getMessage("help-role-rename"),
                plugin.getConfigManager().getMessage("help-role-setsalary"),
                plugin.getConfigManager().getMessage("help-role-list"),
                plugin.getConfigManager().getMessage("help-setrole"),
                plugin.getConfigManager().getMessage("help-invoice"),
                plugin.getConfigManager().getMessage("help-stats"),
                plugin.getConfigManager().getMessage("help-ipay")
            }
        };

        if (page < 1) page = 1;
        if (page > pages.length) page = pages.length;

        for (String line : pages[page - 1]) {
            player.sendMessage(plugin.getConfigManager().formatMessage(line));
        }

        // Show page indicator if there's more than 1 page
        if (pages.length > 1) {
            player.sendMessage(plugin.getConfigManager().formatMessage(
                    plugin.getConfigManager().getMessage("help-page-indicator", Map.of("max", String.valueOf(pages.length)))));
        }
    }

    private void sendHelp(Player player) {
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-commands-title")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-create")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-delete")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-info")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-list")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-employees")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-deposit")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-withdraw")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-invite")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-accept")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-decline")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-leave")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-fire")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-role-create")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-role-delete")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-role-rename")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-role-setsalary")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-role-list")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-setrole")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-invoice")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-stats")));
        player.sendMessage(plugin.getConfigManager().formatMessage(
                plugin.getConfigManager().getMessage("help-ipay")));
    }
}
