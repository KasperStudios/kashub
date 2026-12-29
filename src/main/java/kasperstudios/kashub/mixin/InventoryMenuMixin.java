package kasperstudios.kashub.mixin;

import kasperstudios.kashub.core.IImplantInventoryAccess;
import kasperstudios.kashub.inventory.ImplantSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the dedicated Neural Implant slot to the player's inventory menu.
 */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void kashub$addImplantSlot(net.minecraft.world.entity.player.Inventory inventory, boolean active,
                                       Player player, CallbackInfo ci) {
        if (player instanceof IImplantInventoryAccess access) {
            ((AbstractContainerMenuAccessor) this).kashub$addSlot(
                    new ImplantSlot(access.kashub$getImplantInventory(), 0, 77, 44));
        }
    }
}
