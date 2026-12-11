package ic2.core.block.machine.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.api.network.INetworkClientTileEntityEventListener;
import ic2.core.IHasGui;
import ic2.core.block.invslot.InvSlot;
import ic2.core.block.invslot.InvSlotOutput;
import ic2.core.block.invslot.InvSlotUpgrade;
import ic2.core.block.machine.container.ContainerBatchCrafter;
import ic2.core.block.machine.gui.GuiBatchCrafter;
import ic2.core.upgrade.IUpgradableBlock;
import ic2.core.upgrade.UpgradableProperty;
import ic2.core.util.StackUtil;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Batch crafter (2.8.222 port): an electric autocrafter. The top 3x3
 * grid holds the recipe template (never consumed), the ingredient row
 * below feeds it, and the machine repeatedly crafts the recipe into
 * the output slot, returning container items (buckets, cells) to the
 * containers output. Defaults: 20000 EU storage, tier 1, 200 ticks and
 * 1 EU/t per batch (upgradeable via overclockers like other machines).
 */
public class TileEntityBatchCrafterAdded extends TileEntityElectricMachine
        implements IHasGui, IUpgradableBlock, INetworkClientTileEntityEventListener {

    public static final int DEFAULT_ENERGY_CONSUME = 1;
    public static final int DEFAULT_OPERATION_LENGTH = 200;

    public final InvSlot craftingGrid = new InvSlot(this, "crafting", 1, InvSlot.Access.IO, 9, InvSlot.InvSide.ANY);
    public final InvSlot ingredients = new InvSlot(this, "ingredients", 2, InvSlot.Access.IO, 9, InvSlot.InvSide.ANY);
    public final InvSlotOutput craftingOutput = new InvSlotOutput(this, "output", 3, 2);
    public final InvSlotOutput containerOutput = new InvSlotOutput(this, "containersOut", 4, 1);
    public final InvSlotUpgrade upgradeSlot = new InvSlotUpgrade(this, "upgrade", 5, 4);

    public int progress;
    public float guiProgress;
    public ItemStack recipeOutput;

    private final InventoryCrafting matrix = new InventoryCrafting(new FakeContainer(), 3, 3);
    private int energyConsume = DEFAULT_ENERGY_CONSUME;
    private int operationLength = DEFAULT_OPERATION_LENGTH;
    private int ticker;

    public TileEntityBatchCrafterAdded() {
        super(20000, 1, 0);
    }

    private static class FakeContainer extends net.minecraft.inventory.Container {
        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return false;
        }
    }

    @Override
    public String getInventoryName() {
        return "ic2.batch_crafter";
    }

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        if (++this.ticker % 20 == 0) {
            updateRecipe();
            applyUpgradeRates();
            balanceIngredients();
        }

        boolean active = false;
        if (this.recipeOutput != null && canCraft()
                && this.craftingOutput.canAdd(this.recipeOutput)) {
            if (this.energy >= this.energyConsume) {
                this.energy -= this.energyConsume;
                active = true;
                if (++this.progress >= this.operationLength) {
                    this.progress = 0;
                    doCraft();
                }
            }
        } else if (this.progress != 0) {
            this.progress = 0;
        }
        this.guiProgress = this.operationLength > 0
                ? (float) this.progress / this.operationLength : 0.0F;
        if (active != this.getActive()) {
            this.setActive(active);
        }
    }

    private void applyUpgradeRates() {
        double time = this.upgradeSlot.processTimeMultiplier;
        double demand = this.upgradeSlot.energyDemandMultiplier;
        this.operationLength = Math.max(1, (int) (DEFAULT_OPERATION_LENGTH * time));
        this.energyConsume = Math.max(1, (int) Math.ceil(DEFAULT_ENERGY_CONSUME * demand));
    }

    private int lastTemplateHash;
    private boolean templateHashValid;

    protected void updateRecipe() {
        // findMatchingRecipe scans the whole global recipe list. The
        // template only changes through the GUI, so cache the result by a
        // signature of the ghost grid and only re-scan when it changes.
        // doCraft() still calls this right before consuming, which keeps
        // the stale-template protection with the new grid's own result.
        int hash = 1;
        for (int i = 0; i < 9; i++) {
            ItemStack ghost = this.craftingGrid.get(i);
            hash = 31 * hash + (ghost == null ? 0
                    : System.identityHashCode(ghost.getItem()) * 31 + ghost.getItemDamage()
                            + (ghost.stackTagCompound == null ? 0 : ghost.stackTagCompound.hashCode()));
            this.matrix.setInventorySlotContents(i, ghost == null ? null : StackUtil.copyWithSize(ghost, 1));
        }
        if (this.templateHashValid && hash == this.lastTemplateHash) {
            return;
        }
        this.lastTemplateHash = hash;
        this.templateHashValid = true;
        this.recipeOutput = null;
        if (this.worldObj != null) {
            // Only the result matters; ingredient availability is
            // validated directly in canCraft().
            this.recipeOutput = findTemplateResult();
        }
    }

    /** Recipe lookup hook; the UU assembly bench overrides this. */
    protected ItemStack findTemplateResult() {
        return CraftingManager.getInstance().findMatchingRecipe(this.matrix, this.worldObj);
    }

    private boolean canCraft() {
        for (int i = 0; i < 9; i++) {
            ItemStack ghost = this.craftingGrid.get(i);
            if (ghost == null) {
                continue;
            }
            if (countIngredient(ghost) < countGhost(ghost)) {
                return false;
            }
        }
        return true;
    }

    private int countGhost(ItemStack ghost) {
        int count = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = this.craftingGrid.get(i);
            if (stack != null && StackUtil.isStackEqual(ghost, stack)) {
                count++;
            }
        }
        return count;
    }

    private int countIngredient(ItemStack ghost) {
        int count = 0;
        for (int i = 0; i < this.ingredients.size(); i++) {
            ItemStack stack = this.ingredients.get(i);
            if (stack != null && StackUtil.isStackEqual(ghost, stack)) {
                count += stack.stackSize;
            }
        }
        return count;
    }

    private void doCraft() {
        // Recompute the result at craft time: updateRecipe() only runs
        // every 20 ticks, so with a stale recipeOutput a swapped-in
        // cheap template would consume cheap ingredients while still
        // producing the previous (expensive) result until the next
        // refresh - an item transmutation exploit.
        updateRecipe();
        if (this.recipeOutput == null || !this.craftingOutput.canAdd(this.recipeOutput)) {
            // The progress gate checked the output before the cycle ran;
            // if the recomputed result no longer fits, consume nothing
            // instead of letting InvSlot.add drop the overflow.
            return;
        }
        for (int i = 0; i < 9; i++) {
            ItemStack ghost = this.craftingGrid.get(i);
            if (ghost == null) {
                continue;
            }
            consumeIngredient(ghost);
        }
        this.craftingOutput.add(this.recipeOutput.copy());
    }

    private void consumeIngredient(ItemStack ghost) {
        for (int i = 0; i < this.ingredients.size(); i++) {
            ItemStack stack = this.ingredients.get(i);
            if (stack == null || !StackUtil.isStackEqual(ghost, stack)) {
                continue;
            }
            if (stack.getItem().hasContainerItem(stack)) {
                ItemStack container = stack.getItem().getContainerItem(stack);
                if (container != null && this.containerOutput.canAdd(container)) {
                    this.containerOutput.add(container);
                } else if (container != null) {
                    StackUtil.dropAsEntity(this.worldObj, this.xCoord, this.yCoord, this.zCoord, container);
                }
            }
            ItemStack rest = stack.copy();
            rest.stackSize--;
            this.ingredients.put(i, rest.stackSize <= 0 ? null : rest);
            return;
        }
    }

    /** Even out identical ingredient stacks for tidier automation. */
    private void balanceIngredients() {
        for (int i = 0; i < this.ingredients.size(); i++) {
            for (int j = i + 1; j < this.ingredients.size(); j++) {
                ItemStack a = this.ingredients.get(i);
                ItemStack b = this.ingredients.get(j);
                if (a != null && b != null && StackUtil.isStackEqual(a, b)
                        && Math.abs(a.stackSize - b.stackSize) > 1) {
                    int total = a.stackSize + b.stackSize;
                    a.stackSize = total / 2 + total % 2;
                    b.stackSize = total / 2;
                    this.markDirty();
                }
            }
        }
    }

    public float getGuiProgress() {
        return this.guiProgress;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        // Clamp like the tank contents (audit round 8): operationLength
        // never exceeds the default (upgrades only shorten it), and a
        // tampered value near Integer.MAX_VALUE would overflow on ++.
        this.progress = Math.max(0, Math.min(DEFAULT_OPERATION_LENGTH, tag.getInteger("progress")));
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("progress", this.progress);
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
        return EnumSet.of(UpgradableProperty.Processing, UpgradableProperty.Transformer,
                UpgradableProperty.EnergyStorage, UpgradableProperty.ItemProducing);
    }

    public void onNetworkEvent(EntityPlayer player, int event) {
        // Reserved for future GUI buttons (recipe reset upstream uses 0).
        if (event == 0) {
            this.progress = 0;
            updateRecipe();
        }
    }

    public int getEnergyStored() {
        return (int) this.energy;
    }

    public ContainerBatchCrafter getGuiContainer(EntityPlayer player) {
        return new ContainerBatchCrafter(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiBatchCrafter(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
