package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.machine.tileentity.TileEntityWeightedDistributor;
import ic2.core.block.machine.tileentity.TileEntityWeightedFluidDistributorAdded;
import ic2.core.block.machine.tileentity.TileEntityWeightedItemDistributorAdded;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

/**
 * Standalone weighted distributor block (2.8.222 port), item or fluid
 * variant. The front face uses the "in" texture, all others "out".
 */
public class BlockWeightedDistributor extends BlockContainer {

    private final boolean fluid;

    private IIcon inIcon;
    private IIcon outIcon;

    public BlockWeightedDistributor(boolean fluid) {
        super(Material.iron);
        this.fluid = fluid;
        String name = fluid ? "weighted_fluid_distributor" : "weighted_item_distributor";
        this.setBlockName(name);
        this.setHardness(1.0F);
        this.setResistance(15.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class, name);
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return this.fluid
                ? new TileEntityWeightedFluidDistributorAdded()
                : new TileEntityWeightedItemDistributorAdded();
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        String base = this.fluid
                ? "machine/fluid/weighted_fluid_distributor"
                : "machine/misc/weighted_item_distributor";
        this.inIcon = register.registerIcon("ic2:blocks/" + base + "_in");
        this.outIcon = register.registerIcon("ic2:blocks/" + base + "_out");
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 3 ? this.inIcon : this.outIcon;
    }

    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityWeightedDistributor) {
            if (!world.isRemote) {
                IC2.platform.launchGui(player, (TileEntityWeightedDistributor) te);
            }
            return true;
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityWeightedItemDistributorAdded) {
            dropSlot(world, x, y, z, ((TileEntityWeightedItemDistributorAdded) te).buffer);
        } else if (te instanceof TileEntityWeightedFluidDistributorAdded) {
            TileEntityWeightedFluidDistributorAdded fluid = (TileEntityWeightedFluidDistributorAdded) te;
            dropSlot(world, x, y, z, fluid.containerSlot);
            dropSlot(world, x, y, z, fluid.outputSlot);
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    private void dropSlot(World world, int x, int y, int z, ic2.core.block.invslot.InvSlot slot) {
        for (int i = 0; i < slot.size(); i++) {
            net.minecraft.item.ItemStack stack = slot.get(i);
            if (stack != null) {
                slot.put(i, null);
                if (!world.isRemote) {
                    ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, stack);
                }
            }
        }
    }
}
