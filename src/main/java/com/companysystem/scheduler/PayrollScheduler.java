package com.companysystem.scheduler;

import com.companysystem.CompanySystem;
import com.companysystem.model.Company;
import com.companysystem.model.Employee;
import com.companysystem.model.Role;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Calendar;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Handles automatic payroll every 5 minutes
 */
public class PayrollScheduler {

    private final CompanySystem plugin;
    private BukkitRunnable task;
    private BukkitRunnable timeCheckTask;
    private boolean running = false;

    public PayrollScheduler(CompanySystem plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (running) {
            return;
        }

        if (plugin.getConfigManager().isUseFixedTimes()) {
            // Use fixed times
            List<String> paydayTimes = plugin.getConfigManager().getPaydayTimes();
            plugin.log("Payroll scheduler started! Fixed times: " + String.join(", ", paydayTimes));

            // Check every minute if it's time for payday
            timeCheckTask = new BukkitRunnable() {
                @Override
                public void run() {
                    checkPaydayTime();
                }
            };
            timeCheckTask.runTaskTimerAsynchronously(plugin, 20L, 20L * 60); // Check every minute

        } else {
            // Use interval
            long interval = plugin.getConfigManager().getPayrollIntervalTicks();

            task = new BukkitRunnable() {
                @Override
                public void run() {
                    processPayroll();
                }
            };

            task.runTaskTimerAsynchronously(plugin, interval, interval);
            plugin.log("Payroll scheduler started! Interval: " + (interval / 20 / 60) + " minutes");
        }

        running = true;
    }

    private void checkPaydayTime() {
        Calendar now = Calendar.getInstance();
        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);

        String currentTime = String.format("%02d:%02d", hour, minute);

        List<String> paydayTimes = plugin.getConfigManager().getPaydayTimes();
        if (paydayTimes.contains(currentTime)) {
            // Only process once per minute - use a simple flag in plugin data
            String lastPayday = (String) plugin.getServer().getWorlds().get(0).getGameRuleValue("lastPaydayCheck");
            if (lastPayday == null || !lastPayday.equals(currentTime)) {
                plugin.getServer().getWorlds().get(0).setGameRuleValue("lastPaydayCheck", currentTime);
                processPayroll();
            }
        }
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        if (timeCheckTask != null) {
            timeCheckTask.cancel();
            timeCheckTask = null;
        }
        running = false;
        plugin.log("Payroll scheduler stopped");
    }

    private void processPayroll() {
        Collection<Company> companies = plugin.getCompanyData().getAllCompanies();

        for (Company company : companies) {
            processCompanyPayroll(company);
        }
    }

    private void processCompanyPayroll(Company company) {
        Map<UUID, Employee> employees = company.getEmployees();

        for (Map.Entry<UUID, Employee> entry : employees.entrySet()) {
            UUID employeeId = entry.getKey();
            Employee employee = entry.getValue();

            // Check if employee is online
            if (!Bukkit.getPlayer(employeeId).isOnline()) {
                continue;
            }

            // Get role and salary
            String roleName = employee.getRole();
            Role role = company.getRole(roleName);

            if (role == null) {
                continue;
            }

            double salary = role.getSalary();

            if (salary <= 0) {
                continue;
            }

            // Try to pay employee
            if (company.withdraw(salary)) {
                boolean deposited = plugin.getEconomy().deposit(employeeId, salary);

                if (deposited) {
                    // Notify employee
                    notifyEmployee(employeeId, salary);

                    // Log transaction
                    if (plugin.getConfigManager().isLogPayroll()) {
                        String employeeName = Bukkit.getOfflinePlayer(employeeId).getName();
                        plugin.log("[PAYROLL] " + company.getName() + " paid " + employeeName +
                                " " + plugin.getEconomy().format(salary));
                    }
                } else {
                    // Refund to company if deposit fails
                    company.deposit(salary);
                }
            } else {
                // Notify owner about insufficient funds
                notifyOwnerInsufficientFunds(company);
            }
        }

        // Save changes
        plugin.getCompanyData().save();
    }

    private void notifyEmployee(UUID employeeId, double salary) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            org.bukkit.entity.Player player = Bukkit.getPlayer(employeeId);
            if (player != null) {
                String message = plugin.getConfigManager().formatMessage(
                        plugin.getConfigManager().getMessage("payroll-received",
                                java.util.Map.of("amount", plugin.getEconomy().format(salary)))
                );
                player.sendMessage(message);
            }
        });
    }

    private void notifyOwnerInsufficientFunds(Company company) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            org.bukkit.entity.Player owner = Bukkit.getPlayer(company.getOwner());
            if (owner != null) {
                String message = plugin.getConfigManager().formatMessage(
                        plugin.getConfigManager().getMessage("company-insufficient-funds")
                );
                owner.sendMessage(message);
            }
        });
    }

    public boolean isRunning() {
        return running;
    }
}
