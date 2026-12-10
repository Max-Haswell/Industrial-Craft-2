package ic2.core.item.upgrade.container;

import ic2.core.ContainerBase;
import ic2.core.item.upgrade.HandHeldUpgradeFilter;
import java.util.Arrays;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/**
 * Filter configuration container. Button clicks arrive through
 * enchantItem (sendEnchantPacket) and edit the held upgrade's NBT.
 * Buttons: 0 mode, 1 property, 2 operator, 3 NBT mode, 10-13 value
 * -16/-1/+1/+16, 20-23 range min, 30-33 range max.
 */
public class ContainerUpgradeFilter extends ContainerBase<HandHeldUpgradeFilter> {

    public final HandHeldUpgradeFilter base;

    // Network-synced for the GUI.
    public int mode, property, op, nbtMode, value, min, max;

    public ContainerUpgradeFilter(EntityPlayer player, HandHeldUpgradeFilter base) {
        super(base);
        this.base = base;
        this.addSlotToContainer(new Slot(base, 0, 44, 17) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return true;
            }

            @Override
            public boolean canTakeStack(EntityPlayer player) {
                return false;
            }

            @Override
            public int getSlotStackLimit() {
                return 1;
            }

            @Override
            public void putStack(ItemStack stack) {
                super.putStack(stack == null ? null : stack.copy());
            }
        });
        this.addPlayerInventorySlots(player, 166);
        pull();
    }

    private void pull() {
        this.mode = this.base.mode;
        this.property = this.base.property;
        this.op = this.base.op;
        this.nbtMode = this.base.nbtMode;
        this.value = this.base.value;
        this.min = this.base.min;
        this.max = this.base.max;
    }

    private void push() {
        this.base.mode = this.mode;
        this.base.property = this.property;
        this.base.op = this.op;
        this.base.nbtMode = this.nbtMode;
        this.base.value = this.value;
        this.base.min = this.min;
        this.base.max = this.max;
        this.base.save();
    }

    /**
     * The filter slot is a pure ghost: it stores an NBT reference copy
     * of the clicked stack and must never move real items. Vanilla
     * Container.slotClick does not know that - placing into the slot
     * splits the cursor stack into it (silently eating one item), and
     * its take/swap branches juggle the fresh NBT-loaded copies that
     * HandHeldUpgradeFilter.getStackInSlot returns on every call.
     * Intercept every interaction with slot 0 instead: click with an
     * item sets the filter, click empty-handed clears it, the cursor
     * stack is never touched.
     */
    @Override
    public ItemStack slotClick(int slotId, int button, int mode, EntityPlayer player) {
        if (slotId == 0) {
            if (mode == 0) {
                ItemStack cursor = player.inventory.getItemStack();
                this.base.setFilter(cursor);
                this.base.save();
            }
            return null;
        }
        return super.slotClick(slotId, button, mode, player);
    }

    /** Shift-clicks must not route real stacks into or out of the ghost slot. */
    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        return null;
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int id) {
        switch (id) {
            case 0: this.mode = (this.mode + 1) % 3; break;
            case 1: this.property = (this.property + 1) % 5; break;
            case 2: this.op = (this.op + 1) % 4; break;
            case 3: this.nbtMode = (this.nbtMode + 1) % 3; break;
            case 10: this.value -= 16; break;
            case 11: this.value -= 1; break;
            case 12: this.value += 1; break;
            case 13: this.value += 16; break;
            case 20: this.min -= 16; break;
            case 21: this.min -= 1; break;
            case 22: this.min += 1; break;
            case 23: this.min += 16; break;
            case 30: this.max -= 16; break;
            case 31: this.max -= 1; break;
            case 32: this.max += 1; break;
            case 33: this.max += 16; break;
            default: return false;
        }
        if (this.value < 0) this.value = 0;
        if (this.min < 0) this.min = 0;
        if (this.max < this.min) this.max = this.min;
        push();
        return true;
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = new java.util.ArrayList<String>();
        ret.addAll(Arrays.asList("mode", "property", "op", "nbtMode", "value", "min", "max"));
        ret.addAll(super.getNetworkedFields());
        return ret;
    }
}
