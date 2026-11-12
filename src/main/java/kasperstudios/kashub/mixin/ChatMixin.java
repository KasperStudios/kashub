package kasperstudios.kashub.mixin;

import kasperstudios.kashub.core.events.EventManager;
import kasperstudios.kashub.util.ScriptLogger;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

/**
 * Fires {@code onChat} for all three chat packet kinds.
 * <p>
 * 1.21 splits chat across {@code handleSystemChat} (server messages, /say), {@code handlePlayerChat}
 * (signed player messages) and {@code handleDisguisedChat} (team/plugin messages). Hooking only the
 * system one missed everything a player actually types, which is the case scripts care about.
 * <p>
 * Without any hook the event was declared and listed as available yet could never fire:
 * {@link kasperstudios.kashub.events.ChatHandler} had the right idea but nothing ever instantiated
 * it or subscribed it to packets.
 */
@Mixin(ClientPacketListener.class)
public class ChatMixin {

    private static void kashub$fire(String message, String kind) {
        try {
            if (message == null || message.isEmpty()) return;
            Map<String, Object> data = new HashMap<>();
            data.put("message", message);
            data.put("kind", kind);
            EventManager.getInstance().fireEvent("onChat", data);
        } catch (Throwable t) {
            // An event hook must never break the client's packet handling.
            ScriptLogger.getInstance().error("onChat hook failed: " + t);
        }
    }

    @Inject(method = "handleSystemChat", at = @At("TAIL"))
    private void kashub$onSystemChat(ClientboundSystemChatPacket packet, CallbackInfo ci) {
        Component content = packet.content();
        kashub$fire(content == null ? null : content.getString(), "system");
    }

    @Inject(method = "handlePlayerChat", at = @At("TAIL"))
    private void kashub$onPlayerChat(ClientboundPlayerChatPacket packet, CallbackInfo ci) {
        Component unsigned = packet.unsignedContent();
        // Signed messages carry the text in the body unless the server rewrote it.
        String text = unsigned != null ? unsigned.getString() : packet.body().content();
        kashub$fire(text, "player");
    }

    @Inject(method = "handleDisguisedChat", at = @At("TAIL"))
    private void kashub$onDisguisedChat(ClientboundDisguisedChatPacket packet, CallbackInfo ci) {
        Component content = packet.message();
        kashub$fire(content == null ? null : content.getString(), "disguised");
    }
}
