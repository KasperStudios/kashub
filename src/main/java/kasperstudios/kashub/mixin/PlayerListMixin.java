package kasperstudios.kashub.mixin;

import kasperstudios.kashub.core.events.EventManager;
import kasperstudios.kashub.util.ScriptLogger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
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
                Map<String, Object> data = new HashMap<>();
                String name = entry.profile() != null ? entry.profile().getName() : String.valueOf(entry.profileId());
                data.put("player", name);
                data.put("uuid", entry.profileId().toString());
                data.put("is_self", client.player.getUUID().equals(entry.profileId()));
                EventManager.getInstance().fireEvent("onPlayerJoin", data);
            }
        } catch (Throwable t) {
            ScriptLogger.getInstance().error("onPlayerJoin hook failed: " + t);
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
}
