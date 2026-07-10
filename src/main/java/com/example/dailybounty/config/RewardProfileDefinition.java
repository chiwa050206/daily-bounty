package com.example.dailybounty.config;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Schema v3 reward-pool overrides for one named reward profile.
 */
public final class RewardProfileDefinition {
    public Map<String, RewardPoolDefinition> rewardPools = new LinkedHashMap<>();

    public RewardProfileDefinition() {
    }

    public RewardProfileDefinition(Map<String, RewardPoolDefinition> rewardPools) {
        this.rewardPools = new LinkedHashMap<>(rewardPools);
    }
}
