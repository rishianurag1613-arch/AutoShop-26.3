
private static int dropSlot = 9;

private static boolean dropOneBoneStack(Minecraft client) {
    AbstractContainerMenu inventory = client.player.inventoryMenu;

    for (int slot = dropSlot; slot <= 44; slot++) {
        if (inventory.getSlot(slot).hasItem()
                && inventory.getSlot(slot).getItem().getItem() == Items.BONE) {

            client.gameMode.handleContainerInput(
                    inventory.containerId,
                    slot,
                    1,
                    ContainerInput.THROW,
                    client.player
            );

            dropSlot = slot + 1;
            return true;
        }
    }

    dropSlot = 9;
    return false;
}
