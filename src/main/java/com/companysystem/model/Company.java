package com.companysystem.model;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Represents a company in the game
 */
public class Company {

    private UUID id;
    private String name;
    private UUID owner;
    private double balance;
    private Map<UUID, Employee> employees;
    private Map<String, Role> roles;
    private long createdAt;

    public Company(String name, UUID owner) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.owner = owner;
        this.balance = 0.0;
        this.employees = new HashMap<>();
        this.roles = new HashMap<>();
        this.createdAt = System.currentTimeMillis();

        // Add default role
        this.roles.put("Employee", new Role("Employee", 0.0));
    }

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public UUID getOwner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }

    public Map<UUID, Employee> getEmployees() {
        return employees;
    }

    public void setEmployees(Map<UUID, Employee> employees) {
        this.employees = employees;
    }

    public Map<String, Role> getRoles() {
        return roles;
    }

    public void setRoles(Map<String, Role> roles) {
        this.roles = roles;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isOwner(UUID playerId) {
        return owner.equals(playerId);
    }

    public boolean hasEmployee(UUID playerId) {
        return employees.containsKey(playerId);
    }

    public boolean hasRole(String roleName) {
        return roles.containsKey(roleName);
    }

    public void addEmployee(Employee employee) {
        employees.put(employee.getPlayerId(), employee);
    }

    public void removeEmployee(UUID playerId) {
        employees.remove(playerId);
    }

    public Employee getEmployee(UUID playerId) {
        return employees.get(playerId);
    }

    public void addRole(Role role) {
        roles.put(role.getName(), role);
    }

    public void removeRole(String roleName) {
        roles.remove(roleName);
    }

    public Role getRole(String roleName) {
        return roles.get(roleName);
    }

    public void deposit(double amount) {
        this.balance += amount;
    }

    public boolean withdraw(double amount) {
        if (balance >= amount) {
            this.balance -= amount;
            return true;
        }
        return false;
    }
}
