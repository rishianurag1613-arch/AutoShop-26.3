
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

    // Delays: 20 ticks = approximately 1 second.
    private static final int SHOP_WAIT = 35;
    private static final int MENU_WAIT = 15;
    private static final int BUY_WAIT = 30;
    private static final int DROP_WAIT = 25;

    // Assumed BananaSMP shop slots.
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
    private static int dropSlot = 9;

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
        dropSlot = 9;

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

            // Open shop.
            case 0 -> {
                client.getConnection().sendCommand("shop");
                step = 1;
                timer = SHOP_WAIT;
            }

            // Open Mob Drops.
            case 1 -> clickSlot(client, MOB_DROPS_SLOT, MENU_WAIT);

            // Select Bones.
            case 2 -> clickSlot(client, BONE_SLOT, MENU_WAIT);

            // Buy More.
            case 3 -> clickSlot(client, BUY_MORE_SLOT, BUY_WAIT);

            // Buy Full Stack.
            case 4 -> clickSlot(client, FULL_STACK_SLOT, BUY_WAIT);

            // Close shop.
            case 5 -> {
                client.player.closeContainer();
                step = 6;
                timer = MENU_WAIT;
            }

            // Start dropping bones.
            case 6 -> {
                dropSlot = 9;
                step = 7;
                timer = DROP_WAIT;
            }

            // Drop one bone stack per action.
            case 7 -> {
                if (dropOneBoneStack(client)) {
                    timer = DROP_WAIT;
                } else {
                    step = 0;
                    timer = SHOP_WAIT;
                }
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

    // Drops one complete bone stack, then remembers where to continue.
    private static boolean dropOneBoneStack(Minecraft client) {

        AbstractContainerMenu inventory = client.player.inventoryMenu;

        for (int slot = dropSlot;
             slot <= 44 && slot < inventory.slots.size();
             slot++) {

            if (inventory.getSlot(slot).hasItem()
                    && inventory.getSlot(slot).getItem().getItem() == Items.BONE) {

                client.gameMode.handleContainerInput(
                        inventory.containerId,
                        slot,
                        1,
                        ContainerInput.THROW,
                        client.player);

                dropSlot = slot + 1;
                return true;
            }
        }

        return false;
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
