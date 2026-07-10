package com.example.dailybounty.config;

import java.util.ArrayList;
import java.util.List;

/**
 * A named, fixed bundle of rewards used by root pools and schema v3 profiles.
 * Random reward choices are intentionally outside the current scope.
 */
public final class RewardPoolDefinition {
    public List<RewardDefinition> rewards = new ArrayList<>();

    public RewardPoolDefinition() {
    }

    public RewardPoolDefinition(List<RewardDefinition> rewards) {
        this.rewards = new ArrayList<>(rewards);
    }
}
