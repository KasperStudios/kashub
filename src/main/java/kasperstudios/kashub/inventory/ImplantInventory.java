package kasperstudios.kashub.inventory;

import com.kasperstudios.khwrapper.KHWrapper;
import kasperstudios.kashub.core.IImplantData;
import kasperstudios.kashub.core.content.NeuroImplantItem;
import kasperstudios.kashub.network.payload.NetworkingPayloads;
import kasperstudios.kashub.services.InjectionService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Single-slot implant inventory owned by a Player (see PlayerImplantMixin).
 * Placing/removing a Neuro-Implant updates the player's implant tier, triggers the injection
 * sequence on the server and syncs the new tier to the client.
 */
public class ImplantInventory implements Container {
    private final Player player;
    private ItemStack stack = ItemStack.EMPTY;

    public ImplantInventory(Player player) {
        this.player = player;
    }

    public ItemStack getRawStack() {
        return stack;
    }

    /** Loads an ItemStack without triggering tier/injection side effects (used from NBT load). */
    public void loadRawStack(ItemStack loaded) {
        this.stack = loaded == null ? ItemStack.EMPTY : loaded;
    }

    private void updateTier() {
        int newTier = stack.getItem() instanceof NeuroImplantItem implant ? implant.getTier() : 0;
        if (!(player instanceof IImplantData data)) return;
        int oldTier = data.getImplantTier();
        if (oldTier == newTier) return;

        data.setImplantTier(newTier);

        if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (newTier > 0) {
                InjectionService.getInstance().startInjection(serverPlayer, newTier);
            }
            KHWrapper.get().sendPacketToPlayer(serverPlayer, new NetworkingPayloads.ImplantSyncPayload(newTier));
        }
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return stack.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return stack;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = stack.copy();
        stack = ItemStack.EMPTY;
        updateTier();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack result = stack;
        stack = ItemStack.EMPTY;
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack itemStack) {
        this.stack = itemStack == null ? ItemStack.EMPTY : itemStack;
        updateTier();
    }

    @Override
    public void setChanged() {
        updateTier();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        stack = ItemStack.EMPTY;
        updateTier();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack itemStack) {
        return itemStack.getItem() instanceof NeuroImplantItem;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
