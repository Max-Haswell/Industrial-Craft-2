package ic2.core.block.reactor.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IHasGui;
import ic2.core.block.invslot.InvSlot;
import ic2.core.block.invslot.InvSlotUpgrade;
import ic2.core.block.machine.container.ContainerRci;
import ic2.core.block.machine.gui.GuiRci;
import ic2.core.block.machine.tileentity.TileEntityElectricMachine;
import ic2.core.upgrade.IUpgradableBlock;
import ic2.core.upgrade.IUpgradeItem;
import ic2.core.upgrade.UpgradableProperty;
import ic2.core.util.StackUtil;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

/**
 * Reactor coolant injector base (2.8.222 port): sits next to a nuclear
 * reactor and restores damaged condensators of one type inside it,
 * consuming one coolant-material item (redstone block for RSH, lapis
 * block for LZH) and 1000 EU per repair once a condensator is more
 * than 15% spent. Storage 48000 EU, tier 2.
 */
public abstract class TileEntityRciAdded extends TileEntityElectricMachine
        implements IHasGui, IUpgradableBlock {

    public static final double ENERGY_PER_OPERATION = 1000.0;

    public final ItemStack targetItem;
    public final ItemStack coolantItem;
    public final InvSlot inputSlot;
    public final InvSlotUpgrade upgradeSlot = new InvSlotUpgrade(this, "upgrade", 2, 1);

    private TileEntityNuclearReactorElectric reactor;
    private int ticker;

    protected TileEntityRciAdded(ItemStack targetItem, ItemStack coolantItem) {
        super(48000, 2, 0);
        this.targetItem = targetItem;
        this.coolantItem = coolantItem;
        final ItemStack filter = coolantItem;
        this.inputSlot = new InvSlot(this, "input", 1, InvSlot.Access.IO, 9, InvSlot.InvSide.ANY) {
            @Override
            public boolean accepts(ItemStack stack) {
                return stack != null && StackUtil.isStackEqual(filter, stack);
            }
        };
    }

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        for (int i = 0; i < this.upgradeSlot.size(); i++) {
            ItemStack stack = this.upgradeSlot.get(i);
            if (stack != null && stack.getItem() instanceof IUpgradeItem) {
                ((IUpgradeItem) stack.getItem()).onTick(stack, this);
            }
        }
        if (++this.ticker % 20 == 0 || this.reactor == null) {
            updateReactor();
        }

        boolean active = false;
        if (this.reactor != null && this.energy >= ENERGY_PER_OPERATION && hasCoolant()) {
            active = tryRepair();
        }
        if (active != this.getActive()) {
            this.setActive(active);
        }
    }

    private void updateReactor() {
        this.reactor = null;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) != 1) {
                        continue;
                    }
                    TileEntity te = this.worldObj.getTileEntity(
                            this.xCoord + dx, this.yCoord + dy, this.zCoord + dz);
                    if (te instanceof TileEntityNuclearReactorElectric) {
                        this.reactor = (TileEntityNuclearReactorElectric) te;
                        return;
                    }
                }
            }
        }
    }

    private boolean hasCoolant() {
        for (int i = 0; i < this.inputSlot.size(); i++) {
            if (this.inputSlot.get(i) != null) {
                return true;
            }
        }
        return false;
    }

    private boolean consumeCoolant() {
        for (int i = 0; i < this.inputSlot.size(); i++) {
            ItemStack stack = this.inputSlot.get(i);
            if (stack != null) {
                ItemStack rest = stack.copy();
                rest.stackSize--;
                this.inputSlot.put(i, rest.stackSize <= 0 ? null : rest);
                return true;
            }
        }
        return false;
    }

    private boolean tryRepair() {
        boolean didWork = false;
        for (int i = 0; i < this.reactor.reactorSlot.size(); i++) {
            ItemStack stack = this.reactor.reactorSlot.get(i);
            if (stack == null || this.targetItem == null
                    || stack.getItem() != this.targetItem.getItem()) {
                continue;
            }
            // No damage comparison here: the target stack is a fresh
            // condensator (damage 0) while damage IS the wear being
            // repaired, so requiring equal damage filtered out every
            // condensator that actually needed repair and the machine
            // never repaired anything. RSH and LZH condensators are
            // distinct items, so the item alone identifies the type.
            int max = stack.getMaxDamage();
            if (max <= 0 || stack.getItemDamage() * 100 <= max * 15) {
                continue;
            }
            if (this.energy < ENERGY_PER_OPERATION || !hasCoolant()) {
                break;
            }
            consumeCoolant();
            this.energy -= ENERGY_PER_OPERATION;
            stack.setItemDamage(0);
            this.reactor.reactorSlot.put(i, stack);
            didWork = true;
        }
        return didWork;
    }

    public int getEnergyStored() {
        return (int) this.energy;
    }

    // IUpgradableBlock
    public double getEnergy() {
        return this.energy;
    }

    public boolean useEnergy(double amount) {
        if (this.energy >= amount) {
            this.energy -= amount;
            return true;
        }
        return false;
    }

    public Set<UpgradableProperty> getUpgradableProperties() {
        return EnumSet.of(UpgradableProperty.ItemConsuming);
    }

    public ContainerRci getGuiContainer(EntityPlayer player) {
        return new ContainerRci(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiRci(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
