package com.companysystem.model;

import java.util.UUID;

/**
 * Represents a company invite
 */
public class CompanyInvite {

    private UUID companyId;
    private UUID playerId;
    private long timestamp;

    public CompanyInvite(UUID companyId, UUID playerId) {
        this.companyId = companyId;
        this.playerId = playerId;
        this.timestamp = System.currentTimeMillis();
    }

    // Getters and Setters
    public UUID getCompanyId() {
        return companyId;
    }

    public void setCompanyId(UUID companyId) {
        this.companyId = companyId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public void setPlayerId(UUID playerId) {
        this.playerId = playerId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
