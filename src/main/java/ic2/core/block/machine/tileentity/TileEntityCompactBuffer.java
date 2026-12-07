package ic2.core.block.machine.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IHasGui;
import ic2.core.block.TileEntityInventory;
import ic2.core.block.invslot.InvSlot;
import ic2.core.block.invslot.InvSlotUpgrade;
import ic2.core.block.machine.container.ContainerCompactBuffer;
import ic2.core.block.machine.gui.GuiCompactBuffer;
import ic2.core.upgrade.IUpgradableBlock;
import ic2.core.upgrade.IUpgradeItem;
import ic2.core.upgrade.UpgradableProperty;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/**
 * Compact item buffer similar to IndustrialCraft 2.8.222's item_buffer_2:
 * a passive 3x3 buffer whose four upgrade slots do the work (ejector and
 * pulling upgrades are ticked exactly like in the classic item buffer).
 */
public class TileEntityCompactBuffer extends TileEntityInventory implements IHasGui, IUpgradableBlock {

    public final InvSlot buffer = new InvSlot(this, "buffer", 1, InvSlot.Access.IO, 9, InvSlot.InvSide.ANY);
    public final InvSlotUpgrade upgradeSlot = new InvSlotUpgrade(this, "upgrade", 2, 4);

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        for (int i = 0; i < this.upgradeSlot.size(); i++) {
            ItemStack stack = this.upgradeSlot.get(i);
            if (stack != null && stack.getItem() instanceof IUpgradeItem) {
                if (((IUpgradeItem) stack.getItem()).onTick(stack, this)) {
                    this.markDirty();
                }
            }
        }
    }

    @Override
    public String getInventoryName() {
        // See TileEntityTankAdded: titles live in the "ic2." namespace.
        String unlocalized = this.getBlockType() != null
                ? this.getBlockType().getUnlocalizedName() : null;
        return "ic2." + (unlocalized != null && unlocalized.startsWith("tile.")
                ? unlocalized.substring("tile.".length()) : "item_buffer_2");
    }

    // IUpgradableBlock (passive: consumes no energy itself)
    public double getEnergy() {
        return 0.0;
    }

    public boolean useEnergy(double amount) {
        return false;
    }

    public Set<UpgradableProperty> getUpgradableProperties() {
        return EnumSet.of(UpgradableProperty.ItemConsuming, UpgradableProperty.ItemProducing);
    }

    public ContainerCompactBuffer getGuiContainer(EntityPlayer player) {
        return new ContainerCompactBuffer(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiCompactBuffer(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
