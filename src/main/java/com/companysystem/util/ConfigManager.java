package com.companysystem.util;

import com.companysystem.CompanySystem;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages plugin configuration
 */
public class ConfigManager {

    private final CompanySystem plugin;
    private FileConfiguration config;

    // Company settings
    private int minNameLength;
    private int maxNameLength;
    private double createCost;

    // Payroll settings
    private long payrollIntervalTicks;
    private boolean payrollEnabled;
    private List<String> paydayTimes;
    private boolean useFixedTimes;

    // Messages
    private String prefix;
    private Map<String, String> messages;

    // Logging
    private boolean logTransactions;
    private boolean logPayroll;

    // Invoice settings
    private String invoiceTitle;
    private String invoiceUnpaidText;
    private String invoicePaidText;
    private List<String> invoiceLore;

    public ConfigManager(CompanySystem plugin) {
        this.plugin = plugin;
        this.messages = new HashMap<>();
    }

    public void loadConfig() {
        // Create default config if not exists
        File configFile = new File(plugin.getDataFolder(), "config.yml");
        if (!configFile.exists()) {
            plugin.saveDefaultConfig();
        }

        // Create default lang file if not exists - do this FIRST before loading
        File langFile = new File(plugin.getDataFolder(), "lang.yml");
        if (!langFile.exists()) {
            // Try to save from resources
            plugin.saveResource("lang.yml", false);
            // If still doesn't exist, create manually from hardcoded defaults
            if (!langFile.exists()) {
                createDefaultLangFile(langFile);
            }
        }

        // Load language file FIRST (before config uses messages)
        loadLanguage();

        // Load configuration
        config = YamlConfiguration.loadConfiguration(configFile);

        // Load settings
        loadSettings();
    }

    private void createDefaultLangFile(File langFile) {
        // Create default lang file with all messages
        String defaultLang = """
            # Language file - translations for all messages
            # Use & for color codes

            # Prefix
            prefix: "&8[&bCompany&8] "

            # General messages
            no-permission: "&cYou don't have permission!"
            player-not-found: "&cPlayer not found!"
            must-be-player: "&cThis command must be run as a player!"
            not-company-owner: "&cYou are not the owner of a company!"
            not-in-company: "&cYou are not in a company!"
            already-in-company: "&cYou are already in a company!"
            company-not-found: "&cCompany not found!"
            company-name-exists: "&cA company with this name already exists!"
            company-name-invalid: "&cInvalid company name!"
            not-owner: "&cOnly the owner can do this!"
            invalid-amount: "&cInvalid amount!"
            employee-not-found: "&cEmployee not found!"
            role-not-found: "&cRole not found!"
            role-already-exists: "&cRole already exists!"
            insufficient-funds: "&cInsufficient funds!"

            # Company commands
            company-created: "&aCompany created successfully!"
            company-deleted: "&aCompany deleted successfully!"
            company-info: "&aCompany Info:"
            employees-list: "&aEmployees:"
            roles-list: "&aRoles:"
            company-created-cost: "&aCompany created! Cost: %amount%"

            # Employee management
            invite-sent: "&aInvite sent to %player%"
            invite-received: "&aYou received an invite from %company%"
            invite-accepted: "&aYou accepted the invite!"
            invite-declined: "&cYou declined the invite!"
            no-invites: "&cYou have no pending invites!"
            left-company: "&aYou left the company!"
            employee-hired: "&a%player% joined your company!"
            employee-fired: "&c%player% was fired from your company!"
            employee-left: "&c%player% left your company!"
            cannot-fire-owner: "&cYou cannot fire yourself!"

            # Role commands
            role-created: "&aRole created successfully!"
            role-deleted: "&aRole deleted successfully!"
            role-renamed: "&aRole renamed successfully!"
            role-salary-updated: "&aRole salary updated!"
            role-salary-negative: "&cSalary cannot be negative!"
            role-assigned: "&aRole assigned to %player%"

            # Money commands
            deposit-success: "&aDeposited %amount% to company!"
            withdraw-success: "&aWithdrawn %amount% from company!"
            company-insufficient-funds: "&cCompany has insufficient funds for payroll!"

            # Payroll
            payroll-received: "&aYou received your salary: %amount%"

            # Invoice
            invoice-created: "&aInvoice created! Price: %amount%"
            invoice-paid: "&aInvoice paid! %amount% to %company%"
            invoice-already-paid: "&cThis invoice has already been paid!"
            invoice-invalid: "&cInvalid invoice!"
            invoice-no-item: "&cYou must hold an invoice in your hand!"
            invoice-payment-received: "&aPlayer %player% paid %amount% for: %description%"

            # Stats
            stats-title: "&a=== Company Stats ==="
            stats-company: "&7Company: &b%company%"
            stats-total-invoices: "&7Total Invoices: &b%count%"
            stats-total-earned: "&7Total Earned: &b%amount%"
            stats-earnings-by-player: "&7&lEarnings by Player:"
            stats-rank-format: "&7%rank%. &b%player% &7- %amount%"
            stats-recent-invoices: "&7Recent Invoices: &b%count%"

            # Player invoices
            player-invoices-title: "&a=== Player Invoices ==="
            player-invoices-player: "&7Player: &b%player%"
            player-invoices-total: "&7Total Paid: &b%amount%"
            player-invoices-role: "&7Role: &b%role%"
            player-invoices-owner: "&7Role: &cOwner"
            player-invoices-not-in-company: "&7Role: &cNot in company"

            # Help pages
            help-page-1-title: "&a--- Company Help (1/3) ---"
            help-page-2-title: "&a--- Company Help (2/3) ---"
            help-page-3-title: "&a--- Company Help (3/3) ---"
            help-page-indicator: "&7Use /company help <1-%max%> for more"

            # Admin
            config-reloaded: "&aConfiguration reloaded!"

            # Invoice book text
            invoice-book-title: "INVOICE"
            invoice-book-line1: "=========="
            invoice-book-status: "Status: &4UNPAID"
            invoice-book-company: "Company:"
            invoice-book-amount: "Amount:"
            invoice-book-for: "For:"
            invoice-book-made-by: "Made by:"
            invoice-created-message: "&aInvoice created! Price: %amount%"
            """;

        try {
            java.nio.file.Files.write(langFile.toPath(), defaultLang.getBytes());
        } catch (IOException e) {
            plugin.getLogger().warning("Could not create default lang.yml: " + e.getMessage());
        }
    }

    private void loadSettings() {
        // Company settings
        minNameLength = config.getInt("company.min-name-length", 3);
        maxNameLength = config.getInt("company.max-name-length", 20);
        createCost = config.getDouble("create-cost", 1000.0);

        // Payroll settings
        payrollIntervalTicks = config.getLong("payroll.interval-ticks", 6000);
        payrollEnabled = config.getBoolean("payroll.enabled", true);
        paydayTimes = config.getStringList("payroll.payday-times");
        if (paydayTimes == null) {
            paydayTimes = new ArrayList<>();
            paydayTimes.add("00:00");
            paydayTimes.add("12:00");
        }
        useFixedTimes = config.getBoolean("payroll.use-fixed-times", false);

        // Messages are loaded from lang.yml in loadLanguage(), don't override here

        // Logging
        logTransactions = config.getBoolean("logging.log-transactions", true);
        logPayroll = config.getBoolean("logging.log-payroll", true);

        // Invoice settings
        invoiceTitle = config.getString("invoice.title", "&b&lINVOICE");
        invoiceUnpaidText = config.getString("invoice.unpaid-text", "&cNezaplaceno");
        invoicePaidText = config.getString("invoice.paid-text", "&aZaplaceno: %player%");
        invoiceLore = config.getStringList("invoice.lore");
        if (invoiceLore == null) {
            invoiceLore = new ArrayList<>();
            invoiceLore.add("&7Cena: &c%amount%");
            invoiceLore.add("&7Popis: &f%description%");
            invoiceLore.add("&7Firma: &b%company%");
            invoiceLore.add("");
            invoiceLore.add("&7Klikni pravym tlacitkem pro zaplaceni");
        }

        // Debug: verify messages are still loaded after loadSettings
        plugin.getLogger().info("After loadSettings - message count: " + messages.size() + ", help-page-1-title: " + getMessage("help-page-1-title"));
    }

    private void loadMessages() {
        messages.clear();
        if (config.isConfigurationSection("messages")) {
            for (String key : config.getConfigurationSection("messages").getKeys(false)) {
                if (!key.equals("prefix")) {
                    messages.put(key, config.getString("messages." + key, ""));
                }
            }
        }
    }

    private void loadLanguage() {
        File langFile = new File(plugin.getDataFolder(), "lang.yml");
        if (!langFile.exists()) {
            plugin.getLogger().warning("lang.yml not found, using default messages");
            return;
        }

        try {
            YamlConfiguration lang = YamlConfiguration.loadConfiguration(langFile);

            // Debug: list all keys
            plugin.getLogger().info("=== Loading lang.yml ===");
            plugin.getLogger().info("File exists: " + langFile.exists());
            plugin.getLogger().info("All keys: " + lang.getKeys(false));
            plugin.getLogger().info("=======================");

            // Load prefix
            prefix = lang.getString("prefix", "&8[&bCompany&8] ");

            // Load all messages - getKeys(false) gets only root level keys
            messages.clear();
            for (String key : lang.getKeys(false)) {
                if (!key.equals("prefix")) {
                    String value = lang.getString(key, "");
                    messages.put(key, value);
                    if (key.contains("help-page")) {
                        plugin.getLogger().info("Loaded key: " + key + " = " + value);
                    }
                }
            }

            plugin.getLogger().info("Loaded " + messages.size() + " language messages from lang.yml");

            // Debug: check specific key
            plugin.getLogger().info("Testing getMessage('help-page-1-title'): " + getMessage("help-page-1-title"));
        } catch (Exception e) {
            plugin.getLogger().warning("Error loading lang.yml: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public String getMessage(String key) {
        return messages.getOrDefault(key, "&cMessage not found: " + key);
    }

    public String getMessage(String key, Map<String, String> placeholders) {
        String msg = getMessage(key);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            msg = msg.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return msg;
    }

    public String getPrefix() {
        return prefix;
    }

    public String formatMessage(String message) {
        return org.bukkit.ChatColor.translateAlternateColorCodes('&', getPrefix() + message);
    }

    // Getters
    public int getMinNameLength() {
        return minNameLength;
    }

    public int getMaxNameLength() {
        return maxNameLength;
    }

    public double getCreateCost() {
        return createCost;
    }

    public long getPayrollIntervalTicks() {
        return payrollIntervalTicks;
    }

    public boolean isPayrollEnabled() {
        return payrollEnabled;
    }

    public List<String> getPaydayTimes() {
        return paydayTimes;
    }

    public boolean isUseFixedTimes() {
        return useFixedTimes;
    }

    public boolean isLogTransactions() {
        return logTransactions;
    }

    public boolean isLogPayroll() {
        return logPayroll;
    }

    // Invoice getters
    public String getInvoiceTitle() {
        return invoiceTitle;
    }

    public String getInvoiceUnpaidText() {
        return invoiceUnpaidText;
    }

    public String getInvoicePaidText() {
        return invoicePaidText;
    }

    public List<String> getInvoiceLore() {
        return invoiceLore;
    }

    public String formatInvoiceText(String text) {
        return org.bukkit.ChatColor.translateAlternateColorCodes('&', text);
    }

    public void reload() {
        loadConfig();
    }
}
