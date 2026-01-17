package org.tekkabyte.forgeCrafting.station;

import org.bukkit.inventory.ItemStack;

public class Requirement {
    private final ItemStack item;
    private final int amount;

    public Requirement(ItemStack item, int amount) {
        this.item = item;
        this.amount = amount;
    }

    public ItemStack getItem() { return item; }
    public int getAmount() { return amount; }
}
