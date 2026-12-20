package com.chronorelics.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Cooldowns that survive relogging.
 *
 * <p>The vanilla {@code ItemCooldowns} gives the grey overlay and blocks use on the client, but it is
 * not saved to disk. So the end time (an absolute game tick) is also stored in the ItemStack's own NBT.
 * No static maps, no per-player registries: the data lives and dies with the stack.
 */
public final class RelicCooldowns {
    private static final String KEY = "CooldownUntil";

    private RelicCooldowns() {}

    /** @return true (and tells the player) if the stack is still recharging. Call on the server only. */
    public static boolean isBlocked(Player player, ItemStack stack, Item item, int maxTicks) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(KEY)) {
            return false;
        }
        long remaining = tag.getLong(KEY) - player.level().getGameTime();
        if (remaining <= 0) {
            tag.remove(KEY);
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
            return false;
        }
        if (remaining > maxTicks) {
            // Impossible value (edited NBT, rolled-back world): discard instead of locking the item forever.
            tag.remove(KEY);
            return false;
        }
        // Restore the visual overlay after a relog.
        player.getCooldowns().addCooldown(item, (int) remaining);
        player.displayClientMessage(
                Component.translatable("message.chronorelics.cooldown", (remaining + 19) / 20), true);
        return true;
    }

    public static void start(Player player, ItemStack stack, Item item, int ticks) {
        stack.getOrCreateTag().putLong(KEY, player.level().getGameTime() + ticks);
        player.getCooldowns().addCooldown(item, ticks);
    }
}
