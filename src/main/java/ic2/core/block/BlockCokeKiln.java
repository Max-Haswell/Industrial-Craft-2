package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.steam.tileentity.TileEntityCokeKilnAdded;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Coke kiln controller block (2.8.222 port): refractory brick cube with
 * the kiln front texture on the facing side (active variant while the
 * kiln is working).
 */
public class BlockCokeKiln extends BlockContainer {

    private IIcon frontIcon;
    private IIcon frontActiveIcon;
    private IIcon bricksIcon;

    public BlockCokeKiln() {
        super(Material.rock);
        this.setBlockName("coke_kiln");
        this.setHardness(2.0F);
        this.setResistance(10.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class, "coke_kiln");
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityCokeKilnAdded();
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        this.frontIcon = register.registerIcon("ic2:blocks/steam/coke_kiln");
        this.frontActiveIcon = register.registerIcon("ic2:blocks/steam/coke_kiln_active");
        this.bricksIcon = register.registerIcon("ic2:blocks/steam/refractory_bricks");
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCokeKilnAdded) {
            TileEntityCokeKilnAdded kiln = (TileEntityCokeKilnAdded) te;
            if (side == kiln.getFacing()) {
                return kiln.getActive() ? this.frontActiveIcon : this.frontIcon;
            }
        }
        return this.bricksIcon;
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 3 ? this.frontIcon : this.bricksIcon;
    }

    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCokeKilnAdded) {
            if (!world.isRemote) {
                IC2.platform.launchGui(player, (TileEntityCokeKilnAdded) te);
            }
            return true;
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    public void onBlockPlacedBy(World world, int x, int y, int z,
                                EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCokeKilnAdded) {
            int l = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
            short facing = 2;
            switch (l) {
                case 0: facing = 2; break;
                case 1: facing = 5; break;
                case 2: facing = 3; break;
                case 3: facing = 4; break;
            }
            ((TileEntityCokeKilnAdded) te).setFacing(facing);
        }
    }

    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCokeKilnAdded) {
            TileEntityCokeKilnAdded kiln = (TileEntityCokeKilnAdded) te;
            for (int i = 0; i < kiln.outputSlot.size(); i++) {
                ItemStack stack = kiln.outputSlot.get(i);
                if (stack != null && !world.isRemote) {
                    ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, stack);
                }
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
