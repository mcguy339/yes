package com.starfleettech;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Right-click: cycle the menu. Sneak + right-click: replicate the selected item
 * for 1 redstone dust (free in creative mode).
 */
public class ReplicatorBlock extends FacingBlock {
    private static final String KEY = "starfleet_tech_replicator_selection";

    public ReplicatorBlock(Properties properties) {
        super(properties);
    }

    private static Item[] menu() {
        return new Item[]{Items.BREAD, Items.COOKED_BEEF, Items.COOKED_COD,
                Items.BAKED_POTATO, Items.APPLE, Items.TORCH};
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        Item[] items = menu();
        int selected = Math.floorMod(player.getPersistentData().getInt(KEY), items.length);

        if (!player.isShiftKeyDown()) {
            selected = (selected + 1) % items.length;
            player.getPersistentData().putInt(KEY, selected);
            player.displayClientMessage(Component.literal("Replicator menu: "
                    + items[selected].getDescription().getString()
                    + "  (sneak + right-click to replicate, costs 1 redstone)")
                    .withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.CONSUME;
        }

        if (!player.getAbilities().instabuild && !takeRedstone(player)) {
            player.displayClientMessage(Component.literal("The replicator needs 1 redstone dust.")
                    .withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }

        ItemStack output = new ItemStack(items[selected]);
        if (!player.getInventory().add(output)) {
            player.drop(output, false);
        }
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.6f, 1.6f);
        return InteractionResult.CONSUME;
    }

    private static boolean takeRedstone(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(Items.REDSTONE)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }
}
