package com.example.dailybounty.config;

import com.example.dailybounty.task.TaskCategory;

/**
 * One deterministic category quota in a schema v3 selection plan.
 */
public final class CategorySlot {
    public TaskCategory category;
    public int count;

    public CategorySlot() {
    }

    public CategorySlot(TaskCategory category, int count) {
        this.category = category;
        this.count = count;
    }
}
