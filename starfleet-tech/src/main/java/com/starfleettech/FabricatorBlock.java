package com.starfleettech;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Right-click: cycle through the blueprints you have unlocked.
 * Sneak + right-click: build the selected one (needs materials, and power for most).
 */
public class FabricatorBlock extends FacingBlock implements PowerNode {
    private static final String SELECTION_KEY = "fabricator_selection";

    public FabricatorBlock(Properties properties) {
        super(properties);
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
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }

        List<Blueprints.Blueprint> unlocked = Blueprints.unlockedFor(player);
        if (unlocked.isEmpty()) {
            return InteractionResult.CONSUME;
        }
        int selected = Math.floorMod(PlayerData.getInt(player, SELECTION_KEY), unlocked.size());

        if (!player.isShiftKeyDown()) {
            selected = (selected + 1) % unlocked.size();
            PlayerData.putInt(player, SELECTION_KEY, selected);
            describe(player, unlocked.get(selected), unlocked.size());
        } else {
            fabricate(serverLevel, pos, serverPlayer, unlocked.get(selected));
        }
        return InteractionResult.CONSUME;
    }

    private static void describe(Player player, Blueprints.Blueprint blueprint, int unlockedCount) {
        StringBuilder costs = new StringBuilder();
        for (Blueprints.Cost cost : blueprint.costs()) {
            if (costs.length() > 0) {
                costs.append(", ");
            }
            costs.append(cost.count()).append(" ").append(nameOf(cost.item().get()));
        }
        say(player, "Blueprint: " + blueprint.name() + "  (" + unlockedCount + " unlocked)", ChatFormatting.AQUA);
        say(player, "  Needs: " + costs + (blueprint.energy() > 0 ? "  + " + blueprint.energy() + " energy" : ""),
                ChatFormatting.GRAY);
        say(player, "  Sneak + right-click to build.", ChatFormatting.GRAY);
    }

    private void fabricate(ServerLevel level, BlockPos pos, ServerPlayer player, Blueprints.Blueprint blueprint) {
        StringBuilder missing = new StringBuilder();
        for (Blueprints.Cost cost : blueprint.costs()) {
            int have = count(player, cost.item().get().asItem());
            if (have < cost.count()) {
                if (missing.length() > 0) {
                    missing.append(", ");
                }
                missing.append(cost.count() - have).append(" more ").append(nameOf(cost.item().get()));
            }
        }
        if (missing.length() > 0) {
            say(player, "Missing materials: " + missing, ChatFormatting.RED);
            return;
        }
        if (blueprint.energy() > 0 && !PowerNet.draw(level, pos, blueprint.energy())) {
            say(player, "Not enough power (" + blueprint.energy() + " needed). Connect a fueled Fusion Reactor "
                    + "through Power Conduits so everything touches.", ChatFormatting.RED);
            return;
        }

        for (Blueprints.Cost cost : blueprint.costs()) {
            remove(player, cost.item().get().asItem(), cost.count());
        }
        ItemStack output = new ItemStack(blueprint.output().get(), blueprint.outputCount());
        Missions.giveOrDrop(player, output);
        level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.8f, 1.2f);
        say(player, "Fabricated " + blueprint.outputCount() + " x " + blueprint.name() + ".", ChatFormatting.GREEN);
        Missions.onFabricate(player, blueprint.id());
    }

    private static int count(Player player, Item item) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void remove(Player player, Item item, int amount) {
        int remaining = amount;
        for (ItemStack stack : player.getInventory().items) {
            if (remaining <= 0) {
                break;
            }
            if (stack.is(item)) {
                int taken = Math.min(remaining, stack.getCount());
                stack.shrink(taken);
                remaining -= taken;
            }
        }
    }

    private static String nameOf(ItemLike item) {
        return item.asItem().getDescription().getString();
    }

    private static void say(Player player, String text, ChatFormatting color) {
        player.sendSystemMessage(Component.literal("[Fabricator] " + text).withStyle(color));
    }
}
