package ic2.core.block.machine.container;

import ic2.core.ContainerBase;
import ic2.core.block.machine.tileentity.TileEntityIndustrialWorkbenchAdded;
import ic2.core.slot.SlotInvSlot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryCraftResult;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;

/**
 * Industrial workbench container: persistent grid/storage/tool slots
 * from the tile entity plus a vanilla-style crafting result. Recipe
 * matching runs on a mirrored InventoryCrafting; if the plain grid does
 * not match, the hammer/cutter tool slots are tried as a virtual extra
 * ingredient (the tool is damaged on craft instead of consumed).
 */
public class ContainerIndustrialWorkbench extends ContainerBase<TileEntityIndustrialWorkbenchAdded> {

    public final TileEntityIndustrialWorkbenchAdded tile;
    private final InventoryCrafting matrix = new InventoryCrafting(this, 3, 3);
    private final InventoryCraftResult result = new InventoryCraftResult();
    private int lastHash = Integer.MIN_VALUE;
    private int usedToolSlot = -1; // 0 = hammer, 1 = cutter, -1 = none
    private int virtualCell = -1;

    public ContainerIndustrialWorkbench(EntityPlayer player, TileEntityIndustrialWorkbenchAdded tile) {
        super(tile);
        this.tile = tile;

        this.addSlotToContainer(new SlotWorkbenchResult(this.result, 0, 124, 35));
        for (int index = 0; index < 9; index++) {
            this.addSlotToContainer(new SlotInvSlot(tile.craftingGrid, index,
                    30 + (index % 3) * 18, 17 + (index / 3) * 18));
        }
        this.addSlotToContainer(new SlotInvSlot(tile.toolHammer, 0, 152, 17));
        this.addSlotToContainer(new SlotInvSlot(tile.toolCutter, 0, 152, 35));
        for (int index = 0; index < 18; index++) {
            this.addSlotToContainer(new SlotInvSlot(tile.craftingStorage, index,
                    8 + (index % 9) * 18, 98 + (index / 9) * 18));
        }
        this.addPlayerInventorySlots(player, 232);
        refreshResult();
    }

    private int gridHash() {
        int hash = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = this.tile.craftingGrid.get(i);
            hash = hash * 31 + (stack == null ? 0
                    : stack.getItem().getIdFromItem(stack.getItem()) * 31 + stack.getItemDamage() + stack.stackSize * 7);
        }
        ItemStack hammer = this.tile.toolHammer.get();
        ItemStack cutter = this.tile.toolCutter.get();
        hash = hash * 31 + (hammer == null ? 0 : 11);
        hash = hash * 31 + (cutter == null ? 0 : 13);
        return hash;
    }

    public void refreshResult() {
        for (int i = 0; i < 9; i++) {
            this.matrix.setInventorySlotContents(i, this.tile.craftingGrid.get(i));
        }
        this.usedToolSlot = -1;
        this.virtualCell = -1;
        ItemStack found = CraftingManager.getInstance().findMatchingRecipe(this.matrix, this.tile.getWorldObj());
        if (found == null) {
            // Try the tool slots as a virtual ingredient in each empty cell.
            outer:
            for (int tool = 0; tool < 2; tool++) {
                ItemStack toolStack = tool == 0 ? this.tile.toolHammer.get() : this.tile.toolCutter.get();
                if (toolStack == null) {
                    continue;
                }
                for (int cell = 0; cell < 9; cell++) {
                    if (this.matrix.getStackInSlot(cell) != null) {
                        continue;
                    }
                    this.matrix.setInventorySlotContents(cell, toolStack);
                    found = CraftingManager.getInstance().findMatchingRecipe(this.matrix, this.tile.getWorldObj());
                    this.matrix.setInventorySlotContents(cell, null);
                    if (found != null) {
                        this.usedToolSlot = tool;
                        this.virtualCell = cell;
                        break outer;
                    }
                }
            }
        }
        this.result.setInventorySlotContents(0, found);
        this.lastHash = gridHash();
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (gridHash() != this.lastHash) {
            refreshResult();
        }
    }

    @Override
    public void onCraftMatrixChanged(IInventory inventory) {
        // The matrix is a mirror; the real state lives in the tile entity.
    }

    private void consumeMatrix(EntityPlayer player) {
        for (int i = 0; i < 9; i++) {
            if (i == this.virtualCell) {
                continue;
            }
            ItemStack stack = this.tile.craftingGrid.get(i);
            if (stack == null) {
                continue;
            }
            if (stack.getItem().hasContainerItem(stack)) {
                // Vanilla SlotCrafting semantics: consume ONE item and
                // return ONE container item. The old code replaced the
                // whole grid stack with a single container item, so a
                // stacked ingredient (e.g. 10 water buckets) lost the
                // other 9 items and their container returns.
                ItemStack container = stack.getItem().getContainerItem(stack);
                ItemStack rest = stack.copy();
                rest.stackSize--;
                if (rest.stackSize <= 0) {
                    this.tile.craftingGrid.put(i, container);
                } else {
                    this.tile.craftingGrid.put(i, rest);
                    if (container != null && !player.inventory.addItemStackToInventory(container)) {
                        player.dropPlayerItemWithRandomChoice(container, false);
                    }
                }
            } else {
                ItemStack rest = stack.copy();
                rest.stackSize--;
                this.tile.craftingGrid.put(i, rest.stackSize <= 0 ? null : rest);
            }
        }
        if (this.usedToolSlot >= 0) {
            ItemStack tool = this.usedToolSlot == 0
                    ? this.tile.toolHammer.get() : this.tile.toolCutter.get();
            if (tool != null && tool.isItemStackDamageable()) {
                tool.damageItem(1, player);
                if (tool.stackSize <= 0) {
                    if (this.usedToolSlot == 0) {
                        this.tile.toolHammer.put(null);
                    } else {
                        this.tile.toolCutter.put(null);
                    }
                }
            }
        }
        this.tile.rebalance();
        refreshResult();
    }

    private class SlotWorkbenchResult extends Slot {

        SlotWorkbenchResult(IInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return false;
        }

        @Override
        public void onPickupFromSlot(EntityPlayer player, ItemStack stack) {
            consumeMatrix(player);
            super.onPickupFromSlot(player, stack);
        }
    }
}
