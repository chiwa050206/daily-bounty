package com.example.dailybounty.config;

import com.example.dailybounty.task.TaskType;
import com.example.dailybounty.task.TaskCategory;

import java.util.ArrayList;
import java.util.List;

/**
 * One task loaded from tasks.json.
 */
public final class TaskDefinition {
    public String id;
    public String title;
    public String description;
    public TaskType type;
    public TaskCategory category;
    public transient boolean categoryExplicit;
    public String target;
    public int amount;
    public String rewardPool;
    public Integer reputation;
    public List<RewardDefinition> rewards;

    public TaskDefinition() {
    }

    public TaskDefinition(String id, String title, String description, TaskType type,
                          String target, int amount, List<RewardDefinition> rewards) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.type = type;
        this.target = target;
        this.amount = amount;
        this.rewards = new ArrayList<>(rewards);
    }

    public TaskDefinition(String id, String title, String description, TaskType type,
                          String target, int amount, String rewardPool) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.type = type;
        this.target = target;
        this.amount = amount;
        this.rewardPool = rewardPool;
    }
}
