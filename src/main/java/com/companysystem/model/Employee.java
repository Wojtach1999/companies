package com.companysystem.model;

import java.util.UUID;

/**
 * Represents an employee in a company
 */
public class Employee {

    private UUID playerId;
    private String role;
    private long joinedAt;

    public Employee(UUID playerId, String role) {
        this.playerId = playerId;
        this.role = role;
        this.joinedAt = System.currentTimeMillis();
    }

    // Getters and Setters
    public UUID getPlayerId() {
        return playerId;
    }

    public void setPlayerId(UUID playerId) {
        this.playerId = playerId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public long getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(long joinedAt) {
        this.joinedAt = joinedAt;
    }
}
