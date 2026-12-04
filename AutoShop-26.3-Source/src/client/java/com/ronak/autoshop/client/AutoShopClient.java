package com.ronak.autoshop.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.resources.Identifier;

/**
 * Reimplementation of the original AutoShop 1.0.2 client workflow for MC 26.3.
 * The shop command and menu slot numbers are server-specific, matching the
 * original mod's assumptions: Mob Drops=20, Bones=10, Buy More=25, Full Stack=26.
 */
public final class AutoShopClient implements ClientModInitializer {
    private static final int SHOP_WAIT = 900;
    private static final int MENU_WAIT = 280;
    private static final int BUY_MORE_WAIT = 430;
    private static final int FULL_STACK_WAIT = 450;
    private static final int INVENTORY_WAIT = 200;

    private static final int MOB_DROPS_SLOT = 20;
    private static final int BONE_SLOT = 10;
    private static final int BUY_MORE_SLOT = 25;
    private static final int FULL_STACK_SLOT = 26;

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("autoshop", "main")
    );

    private static KeyMapping toggleKey;
    private static KeyMapping stopKey;
    private static boolean running;
    private static int timer;
    private static int step;

    @Override
    public void onInitializeClient() {
        // Minecraft 26.3 uses SDL keyboard scancodes and the KeyMapping API.
        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.autoshop.toggle",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_F6,
                CATEGORY
        ));
        stopKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.autoshop.stop",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_F8,
                CATEGORY
        ));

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
        if (client.player == null || client.getConnection() == null) {
            message(client, "AutoShop: join a world or server first.");
            return;
        }
        running = true;
        timer = 0;
        step = 0;
        message(client, "AutoShop: ON (F8 to stop)");
    }

    private static void stop(Minecraft client) {
        running = false;
        timer = 0;
        step = 0;
        message(client, "AutoShop: OFF");
    }

    private static void tick(Minecraft client) {
        if (!running) return;
        if (client.player == null || client.getConnection() == null || client.gameMode == null) {
            running = false;
            timer = 0;
            step = 0;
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
            case 1 -> clickShopSlot(client, MOB_DROPS_SLOT, "Mob Drops");
            case 2 -> clickShopSlot(client, BONE_SLOT, "Bones");
            case 3 -> clickShopSlot(client, BUY_MORE_SLOT, "Buy More");
            case 4 -> clickShopSlot(client, FULL_STACK_SLOT, "Full Stack");
            case 5 -> {
                client.player.closeContainer();
                step = 6;
                timer = INVENTORY_WAIT;
            }
            case 6 -> {
                sellInventory(client);
                step = 7;
                timer = INVENTORY_WAIT;
            }
            case 7 -> {
                client.player.closeContainer();
                step = 0;
            }
            default -> step = 0;
        }
    }

    private static void clickShopSlot(Minecraft client, int slot, String label) {
        AbstractContainerMenu menu = client.player.containerMenu;
        if (menu == client.player.inventoryMenu || slot < 0 || slot >= menu.slots.size()) {
            fail(client, label + " menu slot " + slot + " is unavailable. Check your server's shop layout.");
            return;
        }
        client.gameMode.handleInventoryMouseClick(
                menu.containerId, slot, 0, ClickType.PICKUP, client.player
        );
        step++;
        timer = (step == 4) ? BUY_MORE_WAIT : (step == 5 ? FULL_STACK_WAIT : MENU_WAIT);
    }

    private static void sellInventory(Minecraft client) {
        AbstractContainerMenu inventory = client.player.inventoryMenu;
        // Player inventory main storage + hotbar, matching the original 9..44 range.
        for (int slot = 9; slot <= 44 && slot < inventory.slots.size(); slot++) {
            if (inventory.getSlot(slot).hasItem()) {
                client.gameMode.handleInventoryMouseClick(
                        inventory.containerId, slot, 0, ClickType.QUICK_MOVE, client.player
                );
            }
        }
    }

    private static void fail(Minecraft client, String reason) {
        running = false;
        timer = 0;
        step = 0;
        message(client, "AutoShop stopped: " + reason);
    }

    private static void message(Minecraft client, String text) {
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal(text), false);
        }
    }
}
