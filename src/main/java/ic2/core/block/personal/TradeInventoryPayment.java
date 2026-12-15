package ic2.core.block.personal;

import ic2.core.util.StackUtil;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

/** Exact, all-or-nothing payment from an inventory; simulation never mutates it. */
public final class TradeInventoryPayment {
    private TradeInventoryPayment() {
    }

    public static boolean consume(IInventory inventory, int slotLimit, ItemStack demand, boolean simulate) {
        if (inventory == null || demand == null || demand.stackSize <= 0 || slotLimit < 0) return false;
        int slots = Math.min(slotLimit, inventory.getSizeInventory());
        int remaining = demand.stackSize;
        for (int i = 0; i < slots && remaining > 0; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && stack.stackSize > 0 && StackUtil.isStackEqualStrict(demand, stack)) {
                remaining -= Math.min(remaining, stack.stackSize);
            }
        }
        if (remaining != 0) return false;
        if (simulate) return true;

        remaining = demand.stackSize;
        for (int i = 0; i < slots && remaining > 0; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && stack.stackSize > 0 && StackUtil.isStackEqualStrict(demand, stack)) {
                int take = Math.min(remaining, stack.stackSize);
                inventory.decrStackSize(i, take);
                remaining -= take;
            }
        }
        inventory.markDirty();
        return true;
    }
}
