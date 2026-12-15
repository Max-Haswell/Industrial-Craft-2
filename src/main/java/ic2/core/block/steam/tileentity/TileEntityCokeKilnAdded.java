package ic2.core.block.steam.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IHasGui;
import ic2.core.block.TileEntityInventory;
import ic2.core.block.invslot.InvSlotOutput;
import ic2.core.block.steam.container.ContainerCokeKiln;
import ic2.core.block.steam.gui.GuiCokeKiln;
import ic2.core.init.AddedContent;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Coke kiln controller (2.8.222 port). Multiblock layout, relative to the
 * controller and its facing: a 3x3 base one block below and centered one
 * block behind the controller (8 refractory bricks with a coke kiln grate
 * in the center), and a 3x3 wall at controller height on the same center
 * (refractory bricks with a coke kiln hatch in the center; the front-center
 * cell is the controller itself).
 *
 * Recipes mirror the upstream DynamicRecipeManager registrations:
 * coal -&gt; coal coke + 500 mB creosote, logWood -&gt; charcoal + 250 mB
 * creosote, both over 1800 ticks. Input sits in the hatch, item output in
 * the controller, creosote in the grate tank (64000 mB).
 */
public class TileEntityCokeKilnAdded extends TileEntityInventory implements IHasGui {

    public static final int OPERATION_LENGTH = 1800;

    public final InvSlotOutput outputSlot = new InvSlotOutput(this, "output", 1, 1);
    public int progress;
    public boolean formed;

    private int updateTicker;

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        int previousProgress = this.progress;
        if (++this.updateTicker % 20 == 0 || this.progress > 0) {
            boolean wasFormed = this.formed;
            this.formed = hasValidStructure();
            if (this.formed != wasFormed) {
                this.markDirty();
            }
        }

        boolean active = false;
        if (this.formed) {
            TileEntityCokeKilnHatchAdded hatch = findHatch();
            TileEntityCokeKilnGrateAdded grate = findGrate();
            if (hatch != null && grate != null) {
                Recipe recipe = findRecipe(hatch.inventory.get());
                if (recipe != null
                        && this.outputSlot.canAdd(recipe.output)
                        && grate.tank.fill(new FluidStack(AddedContent.creosote, recipe.creosote), false) == recipe.creosote) {
                    active = true;
                    if (++this.progress >= OPERATION_LENGTH) {
                        this.progress = 0;
                        finishWork(hatch, grate, recipe);
                    }
                } else if (this.progress != 0) {
                    this.progress = 0;
                }
            }
        } else if (this.progress != 0) {
            this.progress = 0;
        }

        if (this.progress != previousProgress) {
            this.markDirty();
        }
        if (active != this.getActive()) {
            this.setActive(active);
        }
    }

    private void finishWork(TileEntityCokeKilnHatchAdded hatch,
                            TileEntityCokeKilnGrateAdded grate, Recipe recipe) {
        ItemStack input = hatch.inventory.get();
        if (input != null) {
            input.stackSize--;
            hatch.inventory.put(input.stackSize <= 0 ? null : input);
            hatch.markDirty();
        }
        this.outputSlot.add(recipe.output.copy());
        grate.tank.fill(new FluidStack(AddedContent.creosote, recipe.creosote), true);
    }

    private static class Recipe {
        final ItemStack output;
        final int creosote;

        Recipe(ItemStack output, int creosote) {
            this.output = output;
            this.creosote = creosote;
        }
    }

    private Recipe findRecipe(ItemStack input) {
        if (input == null) {
            return null;
        }
        if (input.getItem() == Items.coal && input.getItemDamage() == 0) {
            return new Recipe(new ItemStack(AddedContent.coalCoke), 500);
        }
        for (int id : OreDictionary.getOreIDs(input)) {
            if ("logWood".equals(OreDictionary.getOreName(id))) {
                return new Recipe(new ItemStack(Items.coal, 1, 1), 250);
            }
        }
        return null;
    }

    private int[] behindCenter(int dy) {
        int facing = this.getFacing();
        int fx = 0;
        int fz = 0;
        switch (facing) {
            case 2: fz = -1; break;
            case 3: fz = 1; break;
            case 4: fx = -1; break;
            case 5: fx = 1; break;
            default: fz = 1; break;
        }
        return new int[]{this.xCoord - fx, this.yCoord + dy, this.zCoord - fz, fx, fz};
    }

    public boolean hasValidStructure() {
        if (this.worldObj == null) {
            return false;
        }
        // Base layer (y-1): bricks ring, grate in the center.
        int[] base = behindCenter(-1);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = base[0] + dx;
                int y = base[1];
                int z = base[2] + dz;
                if (dx == 0 && dz == 0) {
                    if (!(this.worldObj.getTileEntity(x, y, z) instanceof TileEntityCokeKilnGrateAdded)) {
                        return false;
                    }
                } else if (this.worldObj.getBlock(x, y, z) != AddedContent.refractoryBricks) {
                    return false;
                }
            }
        }
        // Wall layer (controller height): bricks ring, hatch in the center,
        // the controller occupies the front-center cell.
        int[] wall = behindCenter(0);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = wall[0] + dx;
                int y = wall[1];
                int z = wall[2] + dz;
                if (dx == 0 && dz == 0) {
                    if (!(this.worldObj.getTileEntity(x, y, z) instanceof TileEntityCokeKilnHatchAdded)) {
                        return false;
                    }
                } else if (x == this.xCoord && y == this.yCoord && z == this.zCoord) {
                    // the controller itself
                } else if (this.worldObj.getBlock(x, y, z) != AddedContent.refractoryBricks) {
                    return false;
                }
            }
        }
        return true;
    }

    private TileEntity findPart(int dy, Class<?> type) {
        int[] center = behindCenter(dy);
        TileEntity te = this.worldObj.getTileEntity(center[0], center[1], center[2]);
        return type.isInstance(te) ? te : null;
    }

    private TileEntityCokeKilnHatchAdded findHatch() {
        return (TileEntityCokeKilnHatchAdded) findPart(0, TileEntityCokeKilnHatchAdded.class);
    }

    private TileEntityCokeKilnGrateAdded findGrate() {
        return (TileEntityCokeKilnGrateAdded) findPart(-1, TileEntityCokeKilnGrateAdded.class);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        // Clamp like the tank contents (audit round 8): a tampered
        // NBT value near Integer.MAX_VALUE would overflow on ++ and
        // stall the kiln effectively forever.
        this.progress = Math.max(0, Math.min(OPERATION_LENGTH, tag.getInteger("progress")));
        this.formed = tag.getBoolean("formed");
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("progress", this.progress);
        tag.setBoolean("formed", this.formed);
    }

    @Override
    public String getInventoryName() {
        return "ic2.coke_kiln";
    }

    public float getProgressFraction() {
        return (float) this.progress / OPERATION_LENGTH;
    }

    public ContainerCokeKiln getGuiContainer(EntityPlayer player) {
        return new ContainerCokeKiln(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiCokeKiln(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
