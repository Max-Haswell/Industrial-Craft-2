package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.audio.PositionSpec;
import ic2.core.block.transport.TileEntityFluidPipeAdded;
import java.util.List;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * Fluid pipe block (2.8.222 port): metadata encodes type*4+size
 * (bronze/steel x tiny/small/medium/large). Rendered as a core box
 * with arms towards connected fluid handlers, thickness per size.
 */
public class BlockFluidPipe extends BlockContainer {

    public static final String[] TYPES = {"bronze", "steel"};
    public static final String[] SIZES = {"tiny", "small", "medium", "large"};
    public static final float[] THICKNESS = {0.25F, 0.375F, 0.5F, 0.625F};

    private IIcon[] sizeIcons = new IIcon[4];
    private IIcon sideIcon;

    public BlockFluidPipe() {
        super(Material.iron);
        this.setBlockName("fluid_pipe");
        this.setHardness(1.5F);
        this.setResistance(5.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockFluidPipe.class, "fluid_pipe");
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityFluidPipeAdded();
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z,
                                EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityFluidPipeAdded) {
            int meta = stack.getItemDamage() & 7;
            ((TileEntityFluidPipeAdded) te).setVariant(meta / 4, meta % 4);
        }
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        for (int i = 0; i < 4; i++) {
            this.sizeIcons[i] = register.registerIcon("ic2:transport/pipe_" + SIZES[i]);
        }
        this.sideIcon = register.registerIcon("ic2:transport/pipe_side");
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side < 2 ? this.sizeIcons[meta % 4] : this.sideIcon;
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        TileEntity te = world.getTileEntity(x, y, z);
        int size = te instanceof TileEntityFluidPipeAdded
                ? ((TileEntityFluidPipeAdded) te).pipeSize : 2;
        return side < 2 ? this.sizeIcons[size] : this.sideIcon;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return true;
    }

    private boolean connects(IBlockAccess world, int x, int y, int z, ForgeDirection dir) {
        TileEntity te = world.getTileEntity(x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ);
        return te instanceof IFluidHandler;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        int size = te instanceof TileEntityFluidPipeAdded
                ? ((TileEntityFluidPipeAdded) te).pipeSize : 2;
        float t = THICKNESS[size] / 2.0F;
        float minX = 0.5F - t, minY = 0.5F - t, minZ = 0.5F - t;
        float maxX = 0.5F + t, maxY = 0.5F + t, maxZ = 0.5F + t;
        if (connects(world, x, y, z, ForgeDirection.WEST)) minX = 0.0F;
        if (connects(world, x, y, z, ForgeDirection.EAST)) maxX = 1.0F;
        if (connects(world, x, y, z, ForgeDirection.DOWN)) minY = 0.0F;
        if (connects(world, x, y, z, ForgeDirection.UP)) maxY = 1.0F;
        if (connects(world, x, y, z, ForgeDirection.NORTH)) minZ = 0.0F;
        if (connects(world, x, y, z, ForgeDirection.SOUTH)) maxZ = 1.0F;
        this.setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        this.setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < 8; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z,
                                    net.minecraft.entity.player.EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityFluidPipeAdded && player.isSneaking()
                && player.getHeldItem() == null) {
            TileEntityFluidPipeAdded pipe = (TileEntityFluidPipeAdded) te;
            ItemStack cover = pipe.getCover(side);
            if (cover != null) {
                if (!world.isRemote) {
                    pipe.setCover(side, null);
                    if (!player.capabilities.isCreativeMode) {
                        ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, cover);
                    }
                } else {
                    // Prying a cover off (queue point 40): in 2.8.222 the
                    // crowbar does this job and plays Crowbar.ogg; 1.7.10
                    // has no crowbar item, our covers come off with a
                    // sneak-click, so the pry sound belongs to this action.
                    IC2.audioManager.playOnce(player, PositionSpec.Hand,
                            "Tools/Crowbar.ogg", true, IC2.audioManager.getDefaultVolume());
                }
                return true;
            }
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityFluidPipeAdded && !world.isRemote) {
            // Pipe contents are lost on break (upstream behaves alike),
            // but attached pump covers drop.
            TileEntityFluidPipeAdded pipe = (TileEntityFluidPipeAdded) te;
            for (int i = 0; i < 6; i++) {
                if (pipe.covers[i] != null) {
                    ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, pipe.covers[i]);
                }
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
