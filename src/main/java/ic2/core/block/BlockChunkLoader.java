package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.machine.tileentity.TileEntityChunkLoaderAdded;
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

/**
 * Standalone chunk loader block (2.8.222 port). Machine-cube textures from
 * the 2.8.222 jar, with an active side variant driven by the tile entity's
 * networked active flag.
 */
public class BlockChunkLoader extends BlockContainer {

    private IIcon sideIcon;
    private IIcon sideActiveIcon;
    private IIcon topIcon;
    private IIcon bottomIcon;

    public BlockChunkLoader() {
        super(Material.iron);
        this.setBlockName("chunk_loader");
        this.setHardness(2.0F);
        this.setResistance(10.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class, "chunk_loader");
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityChunkLoaderAdded();
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        this.sideIcon = register.registerIcon("ic2:blocks/machine/chunk_loader_side");
        this.sideActiveIcon = register.registerIcon("ic2:blocks/machine/chunk_loader_side_active");
        this.topIcon = register.registerIcon("ic2:blocks/machine/chunk_loader_top");
        this.bottomIcon = register.registerIcon("ic2:blocks/machine/chunk_loader_bottom");
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        if (side == 1) return this.topIcon;
        if (side == 0) return this.bottomIcon;
        TileEntity te = world.getTileEntity(x, y, z);
        boolean active = te instanceof TileEntityChunkLoaderAdded
                && ((TileEntityChunkLoaderAdded) te).getActive();
        return active ? this.sideActiveIcon : this.sideIcon;
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side == 1) return this.topIcon;
        if (side == 0) return this.bottomIcon;
        return this.sideIcon;
    }

    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityChunkLoaderAdded) {
            if (!world.isRemote) {
                IC2.platform.launchGui(player, (TileEntityChunkLoaderAdded) te);
            }
            return true;
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    public void onBlockPlacedBy(World world, int x, int y, int z,
                                EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityChunkLoaderAdded && placer instanceof EntityPlayer) {
            ((TileEntityChunkLoaderAdded) te).onPlaced(stack, (EntityPlayer) placer);
        }
    }
}
