
package com.ronak.autoshop.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;

public final class AutoShopClient implements ClientModInitializer {

    // Delays are measured in game ticks (20 ticks = 1 second).
    private static final int SHOP_WAIT = 20;
    private static final int MENU_WAIT = 6;
    private static final int BUY_WAIT = 10;

    // These are assumed BananaSMP menu slots.
    private static final int MOB_DROPS_SLOT = 20;
    private static final int BONE_SLOT = 10;
    private static final int BUY_MORE_SLOT = 25;
    private static final int FULL_STACK_SLOT = 26;

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(
                    Identifier.fromNamespaceAndPath("autoshop", "main"));

    private static KeyMapping toggleKey;
    private static KeyMapping stopKey;

    private static boolean running;
    private static int timer;
    private static int step;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.autoshop.toggle",
                        InputConstants.Type.KEYBOARD,
                        InputConstants.KEY_F6,
                        CATEGORY));

        stopKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.autoshop.stop",
                        InputConstants.Type.KEYBOARD,
                        InputConstants.KEY_F8,
                        CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.consumeClick()) {
                if (running) stop(client);
                else start(client);
            }

            while (stopKey.consumeClick()) {
                stop(client);
            }

            tick(client);
        });
    }

    private static void start(Minecraft client) {
        if (client.player == null || client.gameMode == null) {
            message(client, "Join a server first!");
            return;
        }

        running = true;
        step = 0;
        timer = 0;
        message(client, "AutoShop ON - F8 to stop");
    }

    private static void stop(Minecraft client) {
        running = false;
        step = 0;
        timer = 0;
        message(client, "AutoShop OFF");
    }

    private static void tick(Minecraft client) {
        if (!running) return;

        if (client.player == null ||
                client.gameMode == null ||
                client.getConnection() == null) {
            stop(client);
            return;
        }

        if (timer > 0) {
            timer--;
            return;
        }

        switch (step) {
            case 0 -> {
                client.getConnection().sendCommand("shop");
                step = 1;
                timer = SHOP_WAIT;
            }

            case 1 -> clickSlot(client, MOB_DROPS_SLOT, MENU_WAIT);
            case 2 -> clickSlot(client, BONE_SLOT, MENU_WAIT);
            case 3 -> clickSlot(client, BUY_MORE_SLOT, BUY_WAIT);
            case 4 -> clickSlot(client, FULL_STACK_SLOT, BUY_WAIT);

            case 5 -> {
                client.player.closeContainer();
                step = 6;
                timer = MENU_WAIT;
            }

            case 6 -> {
                dropBones(client);
                step = 7;
                timer = MENU_WAIT;
            }

            case 7 -> {
                client.player.closeContainer();
                step = 0;
                timer = MENU_WAIT;
            }

            default -> step = 0;
        }
    }

    private static void clickSlot(
            Minecraft client, int slot, int delay) {

        AbstractContainerMenu menu = client.player.containerMenu;

        if (menu == client.player.inventoryMenu ||
                slot < 0 || slot >= menu.slots.size()) {
            fail(client, "Shop slot " + slot + " unavailable");
            return;
        }

        client.gameMode.handleContainerInput(
                menu.containerId,
                slot,
                0,
                ContainerInput.PICKUP,
                client.player);

        step++;
        timer = delay;
    }

    private static void dropBones(Minecraft client) {
        AbstractContainerMenu inventory = client.player.inventoryMenu;

        // Player inventory slots 9-44 = up to 36 stacks.
        for (int slot = 9;
             slot <= 44 && slot < inventory.slots.size();
             slot++) {

            if (inventory.getSlot(slot).hasItem()
                    && inventory.getSlot(slot).getItem().getItem() == Items.BONE) {

                // Button 1 throws the entire stack.
                client.gameMode.handleContainerInput(
                        inventory.containerId,
                        slot,
                        1,
                        ContainerInput.THROW,
                        client.player);
            }
        }
    }

    private static void fail(Minecraft client, String reason) {
        running = false;
        step = 0;
        timer = 0;
        message(client, "AutoShop stopped: " + reason);
    }

    private static void message(Minecraft client, String text) {
        if (client.player != null) {
            client.player.sendSystemMessage(Component.literal(text));
        }
    }
}
