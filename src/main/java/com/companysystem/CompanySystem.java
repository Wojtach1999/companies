package com.companysystem;

import com.companysystem.commands.CompanyAdminCommand;
import com.companysystem.commands.CompanyCommand;
import com.companysystem.commands.CompanyTabCompleter;
import com.companysystem.commands.InvoicePayCommand;
import com.companysystem.data.CompanyData;
import com.companysystem.economy.VaultEconomy;
import com.companysystem.listeners.PlayerListener;
import com.companysystem.scheduler.PayrollScheduler;
import com.companysystem.util.ConfigManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Main plugin class for CompanySystem
 */
public final class CompanySystem extends JavaPlugin {

    private static CompanySystem instance;
    private ConfigManager configManager;
    private CompanyData companyData;
    private VaultEconomy economy;
    private PayrollScheduler payrollScheduler;
    private Logger logger;

    @Override
    public void onEnable() {
        instance = this;
        this.logger = getLogger();

        // Check for Vault
        if (!checkVault()) {
            severe("Vault or Economy provider not found! Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Create data directory
        File dataDir = new File(getDataFolder(), "data");
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }

        // Initialize config
        this.configManager = new ConfigManager(this);
        configManager.loadConfig();

        // Initialize data
        this.companyData = new CompanyData(this);
        companyData.load();

        // Initialize economy
        this.economy = new VaultEconomy(this);

        // Register commands
        registerCommands();

        // Register listeners
        registerListeners();

        // Start payroll scheduler
        if (configManager.isPayrollEnabled()) {
            this.payrollScheduler = new PayrollScheduler(this);
            payrollScheduler.start();
        }

        info("CompanySystem enabled successfully!");
    }

    @Override
    public void onDisable() {
        // Save all data
        if (companyData != null) {
            companyData.save();
        }

        // Stop scheduler
        if (payrollScheduler != null) {
            payrollScheduler.stop();
        }

        info("CompanySystem disabled!");
    }

    private boolean checkVault() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }

        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }

        return true;
    }

    private void registerCommands() {
        getCommand("company").setExecutor(new CompanyCommand(this));
        getCommand("company").setTabCompleter(new CompanyTabCompleter(this));
        getCommand("companyadmin").setExecutor(new CompanyAdminCommand(this));
        getCommand("ipay").setExecutor(new InvoicePayCommand(this));
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
    }

    private void severe(String message) {
        logger.log(Level.SEVERE, message);
    }

    private void info(String message) {
        logger.info(message);
    }

    public void log(String message) {
        info(message);
    }

    public void logWarning(String message) {
        logger.warning(message);
    }

    public void logError(String message, Throwable throwable) {
        logger.log(Level.SEVERE, message, throwable);
    }

    // Getters
    public static CompanySystem getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public CompanyData getCompanyData() {
        return companyData;
    }

    public VaultEconomy getEconomy() {
        return economy;
    }

    public PayrollScheduler getPayrollScheduler() {
        return payrollScheduler;
    }

    public Logger getPluginLogger() {
        return logger;
    }
}
