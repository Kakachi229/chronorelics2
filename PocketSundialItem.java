package com.chronorelics.item;

import com.chronorelics.util.RelicCooldowns;
import com.chronorelics.util.RelicFx;
import com.chronorelics.util.TimeFreeze;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.Tags;

import java.util.List;

/** Right-click: freezes every hostile (non-boss) mob within {@link #RADIUS} blocks for 5 seconds. */
public class PocketSundialItem extends Item {
    public static final int RADIUS = 8;
    public static final int FREEZE_TICKS = 5 * 20;
    public static final int COOLDOWN_TICKS = 30 * 20;

    public PocketSundialItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.sidedSuccess(stack, true); // client: just swing the arm
        }
        if (RelicCooldowns.isBlocked(player, stack, this, COOLDOWN_TICKS)) {
            return InteractionResultHolder.fail(stack);
        }

        int frozen = activate(serverLevel, player);
        RelicCooldowns.start(player, stack, this, COOLDOWN_TICKS);
        player.displayClientMessage(Component.translatable("message.chronorelics.sundial", frozen), true);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    private int activate(ServerLevel level, Player player) {
        double radiusSq = (double) RADIUS * RADIUS;
        AABB box = player.getBoundingBox().inflate(RADIUS);
        List<Mob> targets = level.getEntitiesOfClass(Mob.class, box, mob ->
                mob.isAlive()
                        && mob instanceof Enemy
                        && !mob.getType().is(Tags.EntityTypes.BOSSES)
                        && mob.distanceToSqr(player) <= radiusSq);

        for (Mob mob : targets) {
            TimeFreeze.freeze(mob, FREEZE_TICKS);
        }

        BlockPos pos = player.blockPosition();
        RelicFx.sound(level, pos, SoundEvents.BELL_RESONATE, 1.0F, 1.3F);
        RelicFx.sound(level, pos, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.6F);
        RelicFx.ring(level, player.getX(), player.getY(), player.getZ(), RADIUS, 72, ParticleTypes.END_ROD);
        RelicFx.burst(level, player.getX(), player.getY() + 1.0, player.getZ(), ParticleTypes.PORTAL, 40, 0.5, 0.6);
        return targets.size();
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.chronorelics.pocket_sundial.1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.chronorelics.pocket_sundial.2").withStyle(ChatFormatting.GRAY));
    }

    /** The stack's NBT changes on use (cooldown stamp); don't replay the "item swap" animation for that. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }
}
