package kasperstudios.kashub.mixin;

import kasperstudios.kashub.core.events.EventManager;
import kasperstudios.kashub.util.ScriptLogger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

/**
 * Fires {@code onBlockBreak}, {@code onBlockPlace} and {@code onAttack}.
 * <p>
 * All three were listed as implemented while nothing fired them. Hooks are placed on
 * {@link MultiPlayerGameMode} because that is where the client actually reports these actions to
 * the server, so the event reflects what really happened instead of what the player pressed.
 */
@Mixin(MultiPlayerGameMode.class)
public class InteractionMixin {

    /**
     * Block state captured at HEAD, because by the time destroyBlock returns the block is already
     * gone and getBlockState would report Air. Kept per-thread so the two injects cannot interleave
     * with another break on a different thread.
     */
    private static final ThreadLocal<BlockState> kashub$breaking = new ThreadLocal<>();

    @Inject(method = "destroyBlock", at = @At("HEAD"))
    private void kashub$captureBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        try {
            Minecraft client = Minecraft.getInstance();
            kashub$breaking.set(client.level != null ? client.level.getBlockState(pos) : null);
        } catch (Throwable t) {
            kashub$breaking.remove();
        }
    }

    /** destroyBlock fires once the server accepts the break, so it is the non-duplicating hook. */
    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void kashub$onBlockBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        BlockState state = kashub$breaking.get();
        kashub$breaking.remove();
        if (!Boolean.TRUE.equals(cir.getReturnValue())) return;
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("x", pos.getX());
            data.put("y", pos.getY());
            data.put("z", pos.getZ());

            // Use the state captured before the break; falling back to a live lookup only if the
            // HEAD inject did not run (it always should, but events must never throw).
            if (state == null) {
                Minecraft client = Minecraft.getInstance();
                if (client.level != null) state = client.level.getBlockState(pos);
            }
            if (state != null) {
                data.put("block", state.getBlock().getName().getString());
                data.put("block_id", net.minecraft.core.registries.BuiltInRegistries.BLOCK
                        .getKey(state.getBlock()).toString());
            }
            EventManager.getInstance().fireEvent("onBlockBreak", data);
        } catch (Throwable t) {
            ScriptLogger.getInstance().error("onBlockBreak hook failed: " + t);
        }
    }

    /** useItemOn returning SUCCESS is the signal that a block placement was actually accepted. */
    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void kashub$onBlockPlace(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                     CallbackInfoReturnable<net.minecraft.world.InteractionResult> cir) {
        try {
            net.minecraft.world.InteractionResult result = cir.getReturnValue();
            if (result == null || !result.consumesAction()) return;

            Map<String, Object> data = new HashMap<>();
            data.put("x", hit.getBlockPos().getX());
            data.put("y", hit.getBlockPos().getY());
            data.put("z", hit.getBlockPos().getZ());
            data.put("face", hit.getDirection().getName());
            data.put("hand", hand.name().toLowerCase());
            data.put("item", player.getItemInHand(hand).getHoverName().getString());
            EventManager.getInstance().fireEvent("onBlockPlace", data);
        } catch (Throwable t) {
            ScriptLogger.getInstance().error("onBlockPlace hook failed: " + t);
        }
    }

    /** attack covers both player and mob targets, so scripts can tell PvP from PvE. */
    @Inject(method = "attack", at = @At("TAIL"))
    private void kashub$onAttack(Player player, Entity target, CallbackInfo ci) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("target", target.getName().getString());
            data.put("target_type", target.getType().toString());
            data.put("is_player", target instanceof Player);
            data.put("x", target.getX());
            data.put("y", target.getY());
            data.put("z", target.getZ());
            EventManager.getInstance().fireEvent("onAttack", data);
        } catch (Throwable t) {
            ScriptLogger.getInstance().error("onAttack hook failed: " + t);
        }
    }

    /**
     * Item use in the air (right-click with nothing targeted). {@code useItemOn} handles the
     * "clicked a block" case and already reports onBlockPlace; this covers eating, throwing a pearl,
     * drawing a bow — anything that never sees a block face.
     */
    @Inject(method = "useItem", at = @At("RETURN"))
    private void kashub$onItemUse(Player player, InteractionHand hand,
                                  CallbackInfoReturnable<net.minecraft.world.InteractionResult> cir) {
        try {
            net.minecraft.world.InteractionResult result = cir.getReturnValue();
            if (result == null || !result.consumesAction()) return;

            Map<String, Object> data = new HashMap<>();
            data.put("item", player.getItemInHand(hand).getHoverName().getString());
            data.put("hand", hand.name().toLowerCase());
            data.put("position_x", player.getX());
            data.put("position_y", player.getY());
            data.put("position_z", player.getZ());
            EventManager.getInstance().fireEvent("onItemUse", data);
        } catch (Throwable t) {
            ScriptLogger.getInstance().error("onItemUse hook failed: " + t);
        }
    }
}
