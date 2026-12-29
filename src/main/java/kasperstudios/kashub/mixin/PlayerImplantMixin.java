package kasperstudios.kashub.mixin;

import kasperstudios.kashub.core.IImplantData;
import kasperstudios.kashub.core.IImplantInventoryAccess;
import kasperstudios.kashub.core.content.NeuroImplantItem;
import kasperstudios.kashub.inventory.ImplantInventory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives every Player a persistent single-slot implant inventory and implant tier.
 * Persisted in player NBT as "KashubImplantItem" + "KashubImplantTier".
 */
@Mixin(Player.class)
public abstract class PlayerImplantMixin implements IImplantData, IImplantInventoryAccess {
    @Unique
    private int kashub$implantTier = 0;

    @Unique
    private ImplantInventory kashub$implantInv;

    @Override
    public int getImplantTier() {
        return kashub$implantTier;
    }

    @Override
    public void setImplantTier(int tier) {
        this.kashub$implantTier = tier;
    }

    @Override
    public Container kashub$getImplantInventory() {
        if (kashub$implantInv == null) {
            kashub$implantInv = new ImplantInventory((Player) (Object) this);
        }
        return kashub$implantInv;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void kashub$readImplant(CompoundTag tag, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        int savedTier = tag.getInt("KashubImplantTier");

        ItemStack saved = ItemStack.EMPTY;
        if (tag.contains("KashubImplantItem") && self.level() != null) {
            try {
                saved = ItemStack.parseOptional(self.level().registryAccess(), tag.getCompound("KashubImplantItem"));
            } catch (Exception ignored) {
                saved = ItemStack.EMPTY;
            }
        }

        ImplantInventory inv = (ImplantInventory) kashub$getImplantInventory();
        inv.loadRawStack(saved);

        if (!saved.isEmpty() && saved.getItem() instanceof NeuroImplantItem implant) {
            kashub$implantTier = implant.getTier();
        } else {
            kashub$implantTier = savedTier;
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void kashub$writeImplant(CompoundTag tag, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        tag.putInt("KashubImplantTier", kashub$implantTier);

        ImplantInventory inv = (ImplantInventory) kashub$getImplantInventory();
        ItemStack stack = inv.getRawStack();
        if (!stack.isEmpty() && self.level() != null) {
            try {
                tag.put("KashubImplantItem", stack.save(self.level().registryAccess()));
            } catch (Exception ignored) {
            }
        }
    }
}
