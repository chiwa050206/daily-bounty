package com.example.dailybounty.config;

import java.util.ArrayList;
import java.util.List;

/**
 * Number of tasks selected when a new daily or weekly period begins.
 */
public final class SelectionSettings {
    public int dailyCount = 5;
    public int weeklyCount = 2;
    public List<CategorySlot> dailySlots = new ArrayList<>();
    public List<CategorySlot> weeklySlots = new ArrayList<>();
}
