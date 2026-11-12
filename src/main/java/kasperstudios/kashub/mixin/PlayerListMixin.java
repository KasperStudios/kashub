package kasperstudios.kashub.mixin;

import kasperstudios.kashub.core.events.EventManager;
import kasperstudios.kashub.util.ScriptLogger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

/**
 * Fires {@code onPlayerJoin} from the player-info update packet.
 * <p>
 * The client gets no "player X joined the world" callback, only entry creation in the tab list.
 * This fires only for entries that did not exist before, otherwise the tab-list refresh packets
 * would report every player as joining on each update.
 * <p>
 * {@code onPlayerLeave} fires from the tab-list removal packet.
 */
@Mixin(ClientPacketListener.class)
public class PlayerListMixin {

    /**
     * The local player's own join never reaches handlePlayerInfoUpdate the way a script can use it:
     * the client already knows itself, and the ADD_PLAYER entry for self arrives during login. This
     * hook fires it explicitly so a script subscribed before entering a world sees its own join.
     */
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void kashub$onSelfJoin(net.minecraft.network.protocol.game.ClientboundLoginPacket packet,
                                   CallbackInfo ci) {
        try {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null) return;

            Map<String, Object> data = new HashMap<>();
            data.put("player", client.player.getGameProfile().getName());
            data.put("uuid", client.player.getUUID().toString());
            data.put("is_self", true);
            EventManager.getInstance().fireEvent("onPlayerJoin", data);
        } catch (Throwable t) {
            ScriptLogger.getInstance().error("onPlayerJoin(self) hook failed: " + t);
        }
    }

    @Inject(method = "handlePlayerInfoUpdate", at = @At("TAIL"))
    private void kashub$onPlayerInfoUpdate(ClientboundPlayerInfoUpdatePacket packet, CallbackInfo ci) {
        try {
            ClientPacketListener self = (ClientPacketListener) (Object) this;
            Minecraft client = Minecraft.getInstance();
            if (client.player == null) return;

            // EnumSet<Action> in 1.21 - ADD_PLAYER means the entry is new, not refreshed.
            boolean addsPlayers = packet.actions()
                    .contains(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER);
            if (!addsPlayers) return;

            for (ClientboundPlayerInfoUpdatePacket.Entry entry : packet.newEntries()) {
                // Self is already reported by the handleLogin hook above; firing here too makes
                // every script see its own join twice.
                if (client.player.getUUID().equals(entry.profileId())) continue;

                Map<String, Object> data = new HashMap<>();
                String name = entry.profile() != null ? entry.profile().getName() : String.valueOf(entry.profileId());
                data.put("player", name);
                data.put("uuid", entry.profileId().toString());
                data.put("is_self", false);
                EventManager.getInstance().fireEvent("onPlayerJoin", data);
            }
        } catch (Throwable t) {
            ScriptLogger.getInstance().error("onPlayerJoin hook failed: " + t);
        }
    }

    /**
     * Leaving the world never produces a tab-list removal for the local player: the client just
     * drops the level and closes the connection. handlePlayerInfoRemove therefore only covers other
     * players, and close() is what actually signals "we left".
     * <p>
     * The player reference is captured at HEAD because by the time close() returns the client has
     * already torn down its player and level.
     */
    private static volatile String kashub$leavingUuid = "";
    private static volatile String kashub$leavingName = "";

    @Inject(method = "close", at = @At("HEAD"))
    private void kashub$captureSelf(CallbackInfo ci) {
        try {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null) {
                kashub$leavingUuid = client.player.getUUID().toString();
                kashub$leavingName = client.player.getGameProfile().getName();
            } else {
                kashub$leavingUuid = "";
                kashub$leavingName = "";
            }
        } catch (Throwable t) {
            kashub$leavingUuid = "";
            kashub$leavingName = "";
        }
    }

    @Inject(method = "close", at = @At("TAIL"))
    private void kashub$onSelfLeave(CallbackInfo ci) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("uuid", kashub$leavingUuid);
            data.put("player", kashub$leavingName);
            data.put("is_self", true);
            EventManager.getInstance().fireEvent("onPlayerLeave", data);
        } catch (Throwable t) {
            ScriptLogger.getInstance().error("onPlayerLeave(self) hook failed: " + t);
        }
    }

    @Inject(method = "handlePlayerInfoRemove", at = @At("TAIL"))
    private void kashub$onPlayerInfoRemove(
            net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket packet, CallbackInfo ci) {
        try {
            Minecraft client = Minecraft.getInstance();
            for (java.util.UUID id : packet.profileIds()) {
                Map<String, Object> data = new HashMap<>();
                data.put("uuid", id.toString());
                data.put("is_self", client.player != null && client.player.getUUID().equals(id));
                EventManager.getInstance().fireEvent("onPlayerLeave", data);
            }
        } catch (Throwable t) {
            ScriptLogger.getInstance().error("onPlayerLeave hook failed: " + t);
        }
    }

    /**
     * Fires {@code onInventoryChange} when the server pushes a slot or whole-container update.
     * <p>
     * A per-tick comparison of the inventory would need a full copy of every slot, and would report
     * changes the server never confirmed. These two packets are the authoritative "your inventory
     * just changed" signal. Container id 0 is the player's own inventory; other ids are the chest or
     * crafting table the player has open, which are reported with that id so a script can ignore them.
     */
    @Inject(method = "handleContainerSetSlot", at = @At("TAIL"))
    private void kashub$onContainerSetSlot(ClientboundContainerSetSlotPacket packet, CallbackInfo ci) {
        try {
            Map<String, Object> data = new HashMap<>();
            ItemStack stack = packet.getItem();
            data.put("slot", packet.getSlot());
            data.put("container_id", packet.getContainerId());
            data.put("own_inventory", packet.getContainerId() == 0);
            data.put("item", stack.isEmpty() ? "Air" : stack.getHoverName().getString());
            data.put("count", stack.getCount());
            EventManager.getInstance().fireEvent("onInventoryChange", data);
        } catch (Throwable t) {
            ScriptLogger.getInstance().error("onInventoryChange(slot) hook failed: " + t);
        }
    }

    @Inject(method = "handleContainerContent", at = @At("TAIL"))
    private void kashub$onContainerContent(ClientboundContainerSetContentPacket packet, CallbackInfo ci) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("slot", -1);
            data.put("container_id", packet.getContainerId());
            data.put("own_inventory", packet.getContainerId() == 0);
            data.put("item", "");
            data.put("count", packet.getItems().size());
            EventManager.getInstance().fireEvent("onInventoryChange", data);
        } catch (Throwable t) {
            ScriptLogger.getInstance().error("onInventoryChange(content) hook failed: " + t);
        }
    }
}
