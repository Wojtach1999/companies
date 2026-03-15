package com.companysystem.data;

import com.companysystem.CompanySystem;
import com.companysystem.model.Company;
import com.companysystem.model.CompanyInvite;
import com.companysystem.model.Employee;
import com.companysystem.model.Role;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.bukkit.entity.Player;

import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages company data persistence
 */
public class CompanyData {

    private final CompanySystem plugin;
    private final Map<UUID, Company> companies;
    private final Map<String, UUID> companyNames;
    private final Map<UUID, UUID> playerCompanies;
    private final Map<UUID, CompanyInvite> invites;

    // Invoice stats: companyId -> stats map
    private final Map<UUID, Map<String, Object>> companyStats;

    private final File companiesFile;
    private final File invitesFile;
    private final File statsFile;

    private final Gson gson;

    public CompanyData(CompanySystem plugin) {
        this.plugin = plugin;
        this.companies = new ConcurrentHashMap<>();
        this.companyNames = new ConcurrentHashMap<>();
        this.playerCompanies = new ConcurrentHashMap<>();
        this.invites = new ConcurrentHashMap<>();
        this.companyStats = new ConcurrentHashMap<>();

        this.gson = new GsonBuilder().setPrettyPrinting().create();

        File dataDir = new File(plugin.getDataFolder(), "data");
        this.companiesFile = new File(dataDir, "companies.json");
        this.invitesFile = new File(dataDir, "invites.json");
        this.statsFile = new File(dataDir, "stats.json");
    }

    public void load() {
        loadCompanies();
        loadInvites();
        loadStats();
        plugin.log("Loaded " + companies.size() + " companies and " + invites.size() + " invites");
    }

    public void save() {
        saveCompanies();
        saveInvites();
        saveStats();
        plugin.log("Data saved successfully");
    }

    @SuppressWarnings("unchecked")
    private void loadStats() {
        if (!statsFile.exists()) {
            return;
        }

        try (Reader reader = new FileReader(statsFile)) {
            Type type = new TypeToken<Map<String, Map<String, Object>>>(){}.getType();
            Map<String, Map<String, Object>> data = gson.fromJson(reader, type);

            if (data != null) {
                for (Map.Entry<String, Map<String, Object>> entry : data.entrySet()) {
                    try {
                        UUID companyId = UUID.fromString(entry.getKey());
                        companyStats.put(companyId, entry.getValue());
                    } catch (IllegalArgumentException e) {
                        // Invalid UUID, skip
                    }
                }
            }
        } catch (IOException e) {
            plugin.logError("Failed to load stats", e);
        }
    }

    private void saveStats() {
        try {
            statsFile.getParentFile().mkdirs();

            Map<String, Map<String, Object>> data = new HashMap<>();
            for (Map.Entry<UUID, Map<String, Object>> entry : companyStats.entrySet()) {
                data.put(entry.getKey().toString(), entry.getValue());
            }

            try (Writer writer = new FileWriter(statsFile)) {
                gson.toJson(data, writer);
            }
        } catch (IOException e) {
            plugin.logError("Failed to save stats", e);
        }
    }

    /**
     * Get or create stats for a company
     */
    private Map<String, Object> getOrCreateStats(UUID companyId) {
        return companyStats.computeIfAbsent(companyId, k -> {
            Map<String, Object> stats = new HashMap<>();
            stats.put("totalInvoices", 0);
            stats.put("totalEarned", 0.0);
            stats.put("weeklyEarned", 0.0);
            stats.put("monthlyEarned", 0.0);
            stats.put("lastWeekReset", System.currentTimeMillis());
            stats.put("lastMonthReset", System.currentTimeMillis());
            stats.put("recentInvoices", 0);
            stats.put("earningsHistory", new HashMap<String, Double>());
            return stats;
        });
    }

    /**
     * Record an invoice created
     */
    public void recordInvoiceCreated(UUID companyId) {
        Map<String, Object> stats = getOrCreateStats(companyId);
        stats.put("totalInvoices", ((Number) stats.getOrDefault("totalInvoices", 0)).intValue() + 1);
        stats.put("recentInvoices", ((Number) stats.getOrDefault("recentInvoices", 0)).intValue() + 1);
    }

    /**
     * Record a payment received
     */
    public void recordPayment(UUID companyId, double amount, String payerName) {
        Map<String, Object> stats = getOrCreateStats(companyId);

        // Update totals
        double totalEarned = ((Number) stats.getOrDefault("totalEarned", 0.0)).doubleValue();
        stats.put("totalEarned", totalEarned + amount);

        // Update weekly
        long lastWeekReset = ((Number) stats.getOrDefault("lastWeekReset", 0L)).longValue();
        if (System.currentTimeMillis() - lastWeekReset > 7 * 24 * 60 * 60 * 1000) {
            stats.put("weeklyEarned", 0.0);
            stats.put("lastWeekReset", System.currentTimeMillis());
        }
        double weeklyEarned = ((Number) stats.getOrDefault("weeklyEarned", 0.0)).doubleValue();
        stats.put("weeklyEarned", weeklyEarned + amount);

        // Update monthly
        long lastMonthReset = ((Number) stats.getOrDefault("lastMonthReset", 0L)).longValue();
        if (System.currentTimeMillis() - lastMonthReset > 30 * 24 * 60 * 60 * 1000) {
            stats.put("monthlyEarned", 0.0);
            stats.put("lastMonthReset", System.currentTimeMillis());
        }
        double monthlyEarned = ((Number) stats.getOrDefault("monthlyEarned", 0.0)).doubleValue();
        stats.put("monthlyEarned", monthlyEarned + amount);

        // Track individual earnings
        @SuppressWarnings("unchecked")
        Map<String, Double> earningsHistory = (Map<String, Double>) stats.getOrDefault("earningsHistory", new HashMap<>());
        double currentEarnings = earningsHistory.getOrDefault(payerName, 0.0);
        earningsHistory.put(payerName, currentEarnings + amount);
        stats.put("earningsHistory", earningsHistory);
    }

    /**
     * Get company stats
     */
    public Map<String, Object> getCompanyStats(UUID companyId) {
        Map<String, Object> stats = getOrCreateStats(companyId);

        // Calculate top earners
        Map<String, Object> result = new HashMap<>(stats);

        @SuppressWarnings("unchecked")
        Map<String, Double> earningsHistory = (Map<String, Double>) stats.getOrDefault("earningsHistory", new HashMap<>());

        // Sort by value descending
        List<Map.Entry<String, Double>> sorted = new ArrayList<>(earningsHistory.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        result.put("topEarners", sorted.stream().limit(5).toList());

        return result;
    }

    @SuppressWarnings("unchecked")
    private void loadCompanies() {
        if (!companiesFile.exists()) {
            return;
        }

        try (Reader reader = new FileReader(companiesFile)) {
            Type type = new TypeToken<Map<String, Company>>(){}.getType();
            Map<String, Company> data = gson.fromJson(reader, type);

            if (data != null) {
                for (Company company : data.values()) {
                    companies.put(company.getId(), company);
                    companyNames.put(company.getName().toLowerCase(), company.getId());

                    // Map owner to company
                    playerCompanies.put(company.getOwner(), company.getId());

                    // Map employees to company
                    for (UUID employeeId : company.getEmployees().keySet()) {
                        playerCompanies.put(employeeId, company.getId());
                    }
                }
            }
        } catch (IOException e) {
            plugin.logError("Failed to load companies", e);
        }
    }

    private void saveCompanies() {
        try {
            companiesFile.getParentFile().mkdirs();

            Map<String, Company> data = new HashMap<>();
            for (Company company : companies.values()) {
                data.put(company.getId().toString(), company);
            }

            try (Writer writer = new FileWriter(companiesFile)) {
                gson.toJson(data, writer);
            }
        } catch (IOException e) {
            plugin.logError("Failed to save companies", e);
        }
    }

    @SuppressWarnings("unchecked")
    private void loadInvites() {
        if (!invitesFile.exists()) {
            return;
        }

        try (Reader reader = new FileReader(invitesFile)) {
            Type type = new TypeToken<Map<String, CompanyInvite>>(){}.getType();
            Map<String, CompanyInvite> data = gson.fromJson(reader, type);

            if (data != null) {
                for (CompanyInvite invite : data.values()) {
                    invites.put(invite.getPlayerId(), invite);
                }
            }
        } catch (IOException e) {
            plugin.logError("Failed to load invites", e);
        }
    }

    private void saveInvites() {
        try {
            invitesFile.getParentFile().mkdirs();

            Map<String, CompanyInvite> data = new HashMap<>();
            for (CompanyInvite invite : invites.values()) {
                data.put(invite.getPlayerId().toString(), invite);
            }

            try (Writer writer = new FileWriter(invitesFile)) {
                gson.toJson(data, writer);
            }
        } catch (IOException e) {
            plugin.logError("Failed to save invites", e);
        }
    }

    // Company operations
    public boolean createCompany(String name, UUID owner) {
        if (companyExists(name)) {
            return false;
        }

        Company company = new Company(name, owner);
        companies.put(company.getId(), company);
        companyNames.put(name.toLowerCase(), company.getId());
        playerCompanies.put(owner, company.getId());

        save();
        return true;
    }

    public boolean deleteCompany(UUID companyId) {
        Company company = companies.get(companyId);
        if (company == null) {
            return false;
        }

        // Remove all player mappings
        playerCompanies.remove(company.getOwner());
        for (UUID employeeId : company.getEmployees().keySet()) {
            playerCompanies.remove(employeeId);
        }

        companyNames.remove(company.getName().toLowerCase());
        companies.remove(companyId);

        // Remove any invites for this company
        invites.entrySet().removeIf(entry -> entry.getValue().getCompanyId().equals(companyId));

        save();
        return true;
    }

    public boolean deleteCompanyByName(String name) {
        UUID companyId = companyNames.get(name.toLowerCase());
        if (companyId == null) {
            return false;
        }
        return deleteCompany(companyId);
    }

    public Company getCompany(UUID id) {
        return companies.get(id);
    }

    public Company getCompanyByName(String name) {
        UUID id = companyNames.get(name.toLowerCase());
        if (id == null) {
            return null;
        }
        return companies.get(id);
    }

    public boolean companyExists(String name) {
        return companyNames.containsKey(name.toLowerCase());
    }

    public Collection<Company> getAllCompanies() {
        return companies.values();
    }

    public int getCompanyCount() {
        return companies.size();
    }

    // Player operations
    public UUID getPlayerCompanyId(UUID playerId) {
        return playerCompanies.get(playerId);
    }

    public Company getPlayerCompany(UUID playerId) {
        UUID companyId = playerCompanies.get(playerId);
        if (companyId == null) {
            return null;
        }
        return companies.get(companyId);
    }

    public boolean isPlayerInCompany(UUID playerId) {
        return playerCompanies.containsKey(playerId);
    }

    public void addEmployeeToCompany(Company company, UUID playerId, String role) {
        Employee employee = new Employee(playerId, role);
        company.addEmployee(employee);
        playerCompanies.put(playerId, company.getId());
        save();
    }

    public void removeEmployeeFromCompany(Company company, UUID playerId) {
        company.removeEmployee(playerId);
        playerCompanies.remove(playerId);
        save();
    }

    public boolean isPlayerInCompany(UUID playerId, UUID companyId) {
        UUID playerCompanyId = playerCompanies.get(playerId);
        return playerCompanyId != null && playerCompanyId.equals(companyId);
    }

    // Invite operations
    public void createInvite(UUID companyId, UUID playerId) {
        CompanyInvite invite = new CompanyInvite(companyId, playerId);
        invites.put(playerId, invite);
        save();
    }

    public void removeInvite(UUID playerId) {
        invites.remove(playerId);
        save();
    }

    public CompanyInvite getInvite(UUID playerId) {
        return invites.get(playerId);
    }

    public boolean hasInvite(UUID playerId) {
        return invites.containsKey(playerId);
    }

    public Collection<CompanyInvite> getAllInvites() {
        return invites.values();
    }

    /**
     * Get the player to company mapping
     */
    public Map<UUID, UUID> getPlayerCompanies() {
        return playerCompanies;
    }
}
