package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.storage.tileentity.TileEntityTankAdded;
import ic2.core.util.LiquidUtil;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

/**
 * Standalone tank block (one instance per tier), similar to IndustrialCraft
 * 2.8.222's tanks. Keeps its contents in the dropped stack via
 * {@link TileEntityTankAdded#adjustDrop}; right-clicking with a fluid
 * container fills or drains it.
 */
public class BlockTank extends BlockContainer {

    private final int capacity;
    private final int tintColor;
    private final boolean baseTextures;

    private IIcon sideIcon;
    private IIcon capIcon;

    public BlockTank(String name, int capacity, int tintColor, boolean baseTextures,
                     float hardness, float resistance) {
        super(Material.iron);
        this.capacity = capacity;
        this.tintColor = tintColor;
        this.baseTextures = baseTextures;
        this.setBlockName(name);
        this.setHardness(hardness);
        this.setResistance(resistance);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class, name);
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        switch (this.capacity) {
            case 24000: return new TileEntityTankAdded.Base();
            case 32000: return this.tintColor == 0xFF8000
                    ? new TileEntityTankAdded.Bronze()
                    : new TileEntityTankAdded.Iron();
            case 128000: return new TileEntityTankAdded.Steel();
            default: return new TileEntityTankAdded.Iridium();
        }
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        if (this.baseTextures) {
            this.sideIcon = register.registerIcon("ic2:machine/fluid/tank_side");
            this.capIcon = register.registerIcon("ic2:machine/fluid/tank_bottom");
        } else {
            this.sideIcon = register.registerIcon("ic2:storage/bronze_tank_side");
            this.capIcon = register.registerIcon("ic2:storage/bronze_tank_cap");
        }
    }

    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        return this.tintColor;
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side <= 1 ? this.capIcon : this.sideIcon;
    }

    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityTankAdded)) {
            return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
        }
        TileEntityTankAdded tank = (TileEntityTankAdded) te;
        if (!world.isRemote) {
            ItemStack held = player.getCurrentEquippedItem();
            if (held != null && interactWithContainer(tank, held, player)) {
                return true;
            }
            IC2.platform.launchGui(player, tank);
        }
        return true;
    }

    private boolean interactWithContainer(TileEntityTankAdded tank, ItemStack held, EntityPlayer player) {
        // Vanilla-style buckets go through the FluidContainerRegistry.
        FluidStack bucketFluid = net.minecraftforge.fluids.FluidContainerRegistry.getFluidForFilledItem(held);
        if (bucketFluid != null && bucketFluid.amount > 0) {
            if (tank.tank.fill(bucketFluid, false) == bucketFluid.amount) {
                // The check above is simulate-only; pour for real before
                // consuming the bucket, or the fluid simply vanishes.
                tank.tank.fill(bucketFluid, true);
                if (!player.capabilities.isCreativeMode) {
                    ItemStack empty = net.minecraftforge.fluids.FluidContainerRegistry.drainFluidContainer(held);
                    held.stackSize--;
                    if (held.stackSize <= 0) {
                        player.inventory.setInventorySlotContents(player.inventory.currentItem, empty);
                    } else if (empty != null && !player.inventory.addItemStackToInventory(empty)) {
                        player.dropPlayerItemWithRandomChoice(empty, false);
                    }
                }
                return true;
            }
            return false;
        }
        if (net.minecraftforge.fluids.FluidContainerRegistry.isEmptyContainer(held)) {
            FluidStack contents = tank.tank.getFluid();
            if (contents != null && contents.amount >= 1000) {
                ItemStack filled = net.minecraftforge.fluids.FluidContainerRegistry.fillFluidContainer(
                        new FluidStack(contents, 1000), held);
                if (filled != null) {
                    tank.tank.drain(1000, true);
                    if (!player.capabilities.isCreativeMode) {
                        held.stackSize--;
                        if (held.stackSize <= 0) {
                            player.inventory.setInventorySlotContents(player.inventory.currentItem, filled);
                        } else if (!player.inventory.addItemStackToInventory(filled)) {
                            player.dropPlayerItemWithRandomChoice(filled, false);
                        }
                    }
                    return true;
                }
            }
            return false;
        }
        // Fill the held container from the tank.
        FluidStack contents = tank.tank.getFluid();
        if (contents != null) {
            int filled = LiquidUtil.fillContainerStack(held, player, contents, true);
            if (filled > 0) {
                FluidStack drained = tank.tank.drain(filled, true);
                LiquidUtil.fillContainerStack(held, player, drained, false);
                return true;
            }
        }
        // Drain the held container into the tank.
        FluidStack offered = LiquidUtil.drainContainerStack(held, player, tank.tank.getCapacity() - tank.tank.getFluidAmount(), true);
        if (offered != null && offered.amount > 0) {
            int accepted = tank.tank.fill(offered, true);
            if (accepted > 0) {
                LiquidUtil.drainContainerStack(held, player, accepted, false);
                return true;
            }
        }
        return false;
    }

    public void onBlockPlacedBy(World world, int x, int y, int z,
                                EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTankAdded && placer instanceof EntityPlayer) {
            ((TileEntityTankAdded) te).onPlaced(stack, (EntityPlayer) placer);
        }
    }

    public ItemStack getPickBlock(net.minecraft.util.MovingObjectPosition target, World world,
                                  int x, int y, int z) {
        ItemStack stack = super.getPickBlock(target, world, x, y, z);
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTankAdded) {
            return ((TileEntityTankAdded) te).adjustDrop(stack, false);
        }
        return stack;
    }

    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        // Upgrade items spill; the fluid itself stays in the dropped tank.
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTankAdded) {
            TileEntityTankAdded tank = (TileEntityTankAdded) te;
            for (int i = 0; i < tank.upgradeSlot.size(); i++) {
                ItemStack stack = tank.upgradeSlot.get(i);
                if (stack != null) {
                    tank.upgradeSlot.put(i, null);
                    if (!world.isRemote) {
                        ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, stack);
                    }
                }
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        java.util.ArrayList<ItemStack> drops = getDrops(world, x, y, z, meta, 0);
        if (!drops.isEmpty()) {
            ItemStack drop = drops.get(0);
            if (te instanceof TileEntityTankAdded) {
                drop = ((TileEntityTankAdded) te).adjustDrop(drop, false);
            }
            this.dropBlockAsItem(world, x, y, z, drop);
        }
        world.setBlockToAir(x, y, z);
        onBlockHarvested(world, x, y, z, meta, player);
    }
}
