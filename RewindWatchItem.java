package com.chronorelics.item;

import com.chronorelics.util.RelicCooldowns;
import com.chronorelics.util.RelicFx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * First right-click: store an anchor (position, dimension, health, hunger) inside this ItemStack's NBT.
 * Second right-click within 15 seconds: teleport back and restore health and hunger.
 */
public class RewindWatchItem extends Item {
    public static final int ANCHOR_WINDOW_TICKS = 15 * 20;
    public static final int COOLDOWN_TICKS = 45 * 20;
    /** Short pause after placing an anchor so a double-click can't rewind to the same spot instantly. */
    private static final int SET_DEBOUNCE_TICKS = 10;
    private static final int MAX_LIFT_BLOCKS = 3;

    private static final String ANCHOR = "Anchor";
    private static final String X = "X", Y = "Y", Z = "Z", YAW = "Yaw", PITCH = "Pitch";
    private static final String DIM = "Dim", HEALTH = "Health", FOOD = "Food", SATURATION = "Saturation";
    private static final String EXPIRES = "Expires";

    public RewindWatchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.sidedSuccess(stack, true); // client: just swing the arm
        }
        if (RelicCooldowns.isBlocked(serverPlayer, stack, this, COOLDOWN_TICKS)) {
            return InteractionResultHolder.fail(stack);
        }

        CompoundTag root = stack.getTag();
        if (root != null && root.contains(ANCHOR, Tag.TAG_COMPOUND)) {
            CompoundTag anchor = root.getCompound(ANCHOR);
            if (serverLevel.getGameTime() <= anchor.getLong(EXPIRES)) {
                if (rewind(serverPlayer, serverLevel, anchor)) {
                    clearAnchor(stack);
                    RelicCooldowns.start(serverPlayer, stack, this, COOLDOWN_TICKS);
                }
                return InteractionResultHolder.sidedSuccess(stack, false);
            }
            clearAnchor(stack); // expired: fall through and place a fresh anchor
        }

        setAnchor(serverPlayer, serverLevel, stack);
        serverPlayer.getCooldowns().addCooldown(this, SET_DEBOUNCE_TICKS);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    private static void setAnchor(ServerPlayer player, ServerLevel level, ItemStack stack) {
        CompoundTag anchor = new CompoundTag();
        anchor.putDouble(X, player.getX());
        anchor.putDouble(Y, player.getY());
        anchor.putDouble(Z, player.getZ());
        anchor.putFloat(YAW, player.getYRot());
        anchor.putFloat(PITCH, player.getXRot());
        anchor.putString(DIM, level.dimension().location().toString());
        anchor.putFloat(HEALTH, player.getHealth());
        anchor.putInt(FOOD, player.getFoodData().getFoodLevel());
        anchor.putFloat(SATURATION, player.getFoodData().getSaturationLevel());
        anchor.putLong(EXPIRES, level.getGameTime() + ANCHOR_WINDOW_TICKS);
        stack.getOrCreateTag().put(ANCHOR, anchor);

        BlockPos pos = player.blockPosition();
        RelicFx.sound(level, pos, SoundEvents.COMPARATOR_CLICK, 1.0F, 1.2F);
        RelicFx.sound(level, pos, SoundEvents.BELL_BLOCK, 0.8F, 1.8F);
        RelicFx.ring(level, player.getX(), player.getY(), player.getZ(), 0.8, 20, ParticleTypes.END_ROD);
        player.displayClientMessage(Component.translatable("message.chronorelics.anchor_set"), true);
    }

    /** @return true if the player was actually sent back. */
    private static boolean rewind(ServerPlayer player, ServerLevel current, CompoundTag anchor) {
        ResourceLocation dimId = ResourceLocation.tryParse(anchor.getString(DIM));
        ServerLevel target = dimId == null ? null
                : current.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimId));
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.chronorelics.anchor_blocked"), true);
            return false;
        }

        double x = anchor.getDouble(X);
        double y = anchor.getDouble(Y);
        double z = anchor.getDouble(Z);

        // Make sure the destination is loaded, then find a spot that is not inside blocks (lift up to 3).
        target.getChunkAt(BlockPos.containing(x, y, z));
        EntityDimensions dims = player.getDimensions(player.getPose());
        double safeY = Double.NaN;
        for (int up = 0; up <= MAX_LIFT_BLOCKS; up++) {
            if (target.noCollision(player, dims.makeBoundingBox(x, y + up, z))) {
                safeY = y + up;
                break;
            }
        }
        if (Double.isNaN(safeY)) {
            player.displayClientMessage(Component.translatable("message.chronorelics.anchor_blocked"), true);
            return false;
        }

        RelicFx.burst(current, player.getX(), player.getY() + 1.0, player.getZ(), ParticleTypes.PORTAL, 50, 0.6, 0.8);
        RelicFx.sound(current, player.blockPosition(), SoundEvents.BELL_RESONATE, 1.0F, 0.6F);

        player.teleportTo(target, x, safeY, z, anchor.getFloat(YAW), anchor.getFloat(PITCH));
        player.fallDistance = 0.0F;
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;

        player.setHealth(Math.min(anchor.getFloat(HEALTH), player.getMaxHealth()));
        FoodData food = player.getFoodData();
        food.setFoodLevel(anchor.getInt(FOOD));
        food.setSaturation(anchor.getFloat(SATURATION));
        food.setExhaustion(0.0F);

        BlockPos dest = BlockPos.containing(x, safeY, z);
        RelicFx.burst(target, x, safeY + 1.0, z, ParticleTypes.PORTAL, 50, 0.6, 0.8);
        RelicFx.ring(target, x, safeY, z, 1.0, 24, ParticleTypes.END_ROD);
        RelicFx.sound(target, dest, SoundEvents.ENDERMAN_TELEPORT, 0.7F, 1.4F);
        RelicFx.sound(target, dest, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.5F);
        player.displayClientMessage(Component.translatable("message.chronorelics.rewound"), true);
        return true;
    }

    private static void clearAnchor(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return;
        }
        tag.remove(ANCHOR);
        if (tag.isEmpty()) {
            stack.setTag(null);
        }
    }

    /** Drops an expired anchor so the enchant glint turns off by itself. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide()) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ANCHOR, Tag.TAG_COMPOUND)) {
            return;
        }
        if (level.getGameTime() > tag.getCompound(ANCHOR).getLong(EXPIRES)) {
            clearAnchor(stack);
            if (entity instanceof Player player) {
                player.displayClientMessage(Component.translatable("message.chronorelics.anchor_faded"), true);
            }
        }
    }

    /** Glint while an anchor is armed. */
    @Override
    public boolean isFoil(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(ANCHOR, Tag.TAG_COMPOUND);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.chronorelics.rewind_watch.1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.chronorelics.rewind_watch.2").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }
}
