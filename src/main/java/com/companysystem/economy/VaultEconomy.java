package com.companysystem.economy;

import com.companysystem.CompanySystem;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * Wrapper for Vault economy operations
 */
public class VaultEconomy {

    private final CompanySystem plugin;
    private Economy economy;

    public VaultEconomy(CompanySystem plugin) {
        this.plugin = plugin;
        this.economy = plugin.getServer().getServicesManager().getRegistration(Economy.class).getProvider();
    }

    /**
     * Get player balance
     */
    public double getBalance(UUID playerId) {
        OfflinePlayer player = plugin.getServer().getOfflinePlayer(playerId);
        return economy.getBalance(player);
    }

    /**
     * Get player balance by name
     */
    public double getBalance(String playerName) {
        OfflinePlayer player = plugin.getServer().getOfflinePlayer(playerName);
        return economy.getBalance(player);
    }

    /**
     * Check if player has enough money
     */
    public boolean hasEnough(UUID playerId, double amount) {
        return getBalance(playerId) >= amount;
    }

    /**
     * Withdraw money from player
     */
    public boolean withdraw(UUID playerId, double amount) {
        OfflinePlayer player = plugin.getServer().getOfflinePlayer(playerId);
        EconomyResponse response = economy.withdrawPlayer(player, amount);
        return response.type == EconomyResponse.ResponseType.SUCCESS;
    }

    /**
     * Deposit money to player
     */
    public boolean deposit(UUID playerId, double amount) {
        OfflinePlayer player = plugin.getServer().getOfflinePlayer(playerId);
        EconomyResponse response = economy.depositPlayer(player, amount);
        return response.type == EconomyResponse.ResponseType.SUCCESS;
    }

    /**
     * Format money amount
     */
    public String format(double amount) {
        return economy.format(amount);
    }

    /**
     * Get economy name
     */
    public String getName() {
        return economy.getName();
    }

    /**
     * Check if economy is enabled
     */
    public boolean isEnabled() {
        return economy.isEnabled();
    }

    /**
     * Get list of all registered currencies
     */
    public String getCurrency() {
        return economy.currencyNameSingular();
    }

    /**
     * Get currency plural
     */
    public String getCurrencyPlural() {
        return economy.currencyNamePlural();
    }
}
