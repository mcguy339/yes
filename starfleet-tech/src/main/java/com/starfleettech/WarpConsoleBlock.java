package com.starfleettech;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Right-click: cycle the destination. Sneak + right-click: engage warp.
 * The console must be part of a Valkyrien Skies ship that has at least one
 * Warp Core and one Impulse Engine. Players near the console travel with the ship.
 */
public class WarpConsoleBlock extends FacingBlock {
    private static final double ARRIVAL_CLEARANCE = 20.0;
    private static final double CARRY_RADIUS = 16.0;

    public WarpConsoleBlock(Properties properties) {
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

        if (player.isShiftKeyDown()) {
            engage(serverLevel, pos, serverPlayer);
        } else {
            int next = (WarpDestinations.getSelected(player) + 1) % WarpDestinations.LIST.size();
            WarpDestinations.setSelected(player, next);
            say(serverPlayer, "Warp destination: " + WarpDestinations.LIST.get(next).name()
                    + "  (sneak + right-click to engage)", ChatFormatting.AQUA);
        }
        return InteractionResult.CONSUME;
    }

    private void engage(ServerLevel level, BlockPos pos, ServerPlayer player) {
        if (!ShipBridge.isAvailable()) {
            say(player, "Warp drive offline: Valkyrien Skies and Vtil must both be installed.", ChatFormatting.RED);
            return;
        }

        WarpDestinations.Destination destination =
                WarpDestinations.LIST.get(WarpDestinations.getSelected(player));
        ServerLevel target = level.getServer().getLevel(
                ResourceKey.create(Registries.DIMENSION, destination.dimension()));
        if (target == null) {
            say(player, "Destination unavailable: " + destination.name()
                    + " (is the mod that adds it installed?)", ChatFormatting.RED);
            return;
        }
        if (target == level) {
            say(player, "You are already at " + destination.name() + ".", ChatFormatting.YELLOW);
            return;
        }

        Object ship;
        ShipBridge.ShipParts parts;
        try {
            ship = ShipBridge.getShipAt(level, pos);
            parts = ship == null ? null : ShipBridge.countParts(level, ship);
        } catch (ReflectiveOperationException | RuntimeException e) {
            StarfleetTech.LOGGER.error("Could not read the ship for the warp console", e);
            say(player, "Warp failed: could not read the ship (see the game log).", ChatFormatting.RED);
            return;
        }
        if (ship == null) {
            say(player, "This console must be built on a ship (assemble it with Valkyrien Skies first).",
                    ChatFormatting.RED);
            return;
        }
        if (parts.warpCores() < 1) {
            say(player, "The ship needs a Warp Core to go to warp.", ChatFormatting.RED);
            return;
        }
        if (parts.engines() < 1) {
            say(player, "The ship needs at least one Impulse Engine to go to warp.", ChatFormatting.RED);
            return;
        }

        if (!consumeFuel(player)) {
            say(player, "Not enough fuel: you need 1 Dilithium Crystal in your inventory.", ChatFormatting.RED);
            return;
        }

        try {
            ShipBridge.ShipState before = ShipBridge.getState(ship);
            Vec3 consoleWorld = ShipBridge.getWorldPos(level, pos);

            List<ServerPlayer> travelers = new ArrayList<>();
            for (ServerPlayer other : level.players()) {
                if (other.position().distanceTo(consoleWorld) <= CARRY_RADIUS) {
                    travelers.add(other);
                }
            }
            if (!travelers.contains(player)) {
                travelers.add(player);
            }

            List<Vec3> offsets = new ArrayList<>();
            for (ServerPlayer traveler : travelers) {
                offsets.add(traveler.position().subtract(
                        before.position().x(), before.position().y(), before.position().z()));
            }

            say(player, "Engaging warp to " + destination.name() + "...", ChatFormatting.GREEN);
            int landX = (int) Math.floor(before.position().x());
            int landZ = (int) Math.floor(before.position().z());
            target.getChunk(landX >> 4, landZ >> 4); // generate and load the landing area first
            int surface = target.getHeight(Heightmap.Types.MOTION_BLOCKING, landX, landZ);
            double arrivalY = surface > target.getMinBuildHeight() + 1 ? surface + ARRIVAL_CLEARANCE : 200.0;
            ShipBridge.WarpResult result = ShipBridge.warp(ship, target, arrivalY);
            for (ServerPlayer traveler : travelers) {
                Missions.onWarp(traveler, destination.dimension().toString());
            }

            for (int i = 0; i < travelers.size(); i++) {
                Vec3 offset = offsets.get(i);
                Vec3 arrival = new Vec3(
                        result.newPosition().x() + offset.x,
                        result.newPosition().y() + offset.y + 0.1,
                        result.newPosition().z() + offset.z);
                try {
                    ShipBridge.teleportEntity(travelers.get(i), target, arrival);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    StarfleetTech.LOGGER.error("Could not carry a player along with the ship", e);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            StarfleetTech.LOGGER.error("Warp failed", e);
            refundFuel(player);
            say(player, "Warp failed (see the game log). Your crystal was returned.", ChatFormatting.RED);
        }
    }

    private static boolean consumeFuel(ServerPlayer player) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        Item crystal = ModItems.DILITHIUM_CRYSTAL.get();
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(crystal)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static void refundFuel(ServerPlayer player) {
        if (player.getAbilities().instabuild) {
            return;
        }
        ItemStack crystal = new ItemStack(ModItems.DILITHIUM_CRYSTAL.get());
        if (!player.getInventory().add(crystal)) {
            player.drop(crystal, false);
        }
    }

    private static void say(ServerPlayer player, String text, ChatFormatting color) {
        player.sendSystemMessage(Component.literal("[Warp] " + text).withStyle(color));
    }
}
