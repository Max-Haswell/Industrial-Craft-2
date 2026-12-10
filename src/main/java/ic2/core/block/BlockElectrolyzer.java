package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.IHasGui;
import ic2.core.block.machine.tileentity.TileEntityFluidElectrolyzer;
import ic2.core.item.block.ItemBlockAdded;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Block for the added fluid electrolyzer (2.8.222 port, queue point 12).
 * The upstream machines live inside BlockMultiID, whose metas come from
 * the fixed InternalName enum, so this machine is a standalone
 * BlockContainer with the 2.8.222 textures (sides/top/bottom plus the
 * active side variant). Not to be confused with the legacy cell-based
 * electrolyzer at blockMachine meta 10, which stays untouched.
 */
public class BlockElectrolyzer extends BlockContainer
{
	private IIcon iconSide;
	private IIcon iconSideActive;
	private IIcon iconTop;
	private IIcon iconBottom;

	public BlockElectrolyzer()
	{
		super(Material.iron);
		this.setBlockName("blockElectrolyzer");
		this.setHardness(3.0F);
		this.setResistance(10.0F);
		this.setStepSound(Block.soundTypeMetal);
		this.setCreativeTab(IC2.tabIC2);
		GameRegistry.registerBlock(this, ItemBlockAdded.class, "blockElectrolyzer");
	}

	@Override
	public TileEntity createNewTileEntity(World world, int meta)
	{
		return new TileEntityFluidElectrolyzer();
	}

	@Override
	public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer entityPlayer, int side, float xOffset, float yOffset, float zOffset)
	{
		TileEntity te = world.getTileEntity(x, y, z);
		return te instanceof IHasGui && (!IC2.platform.isSimulating() || IC2.platform.launchGui(entityPlayer, (IHasGui) te));
	}

	@Override
	public void breakBlock(World world, int x, int y, int z, Block block, int meta)
	{
		TileEntity te = world.getTileEntity(x, y, z);
		if (!world.isRemote && te instanceof TileEntityInventory)
		{
			TileEntityInventory inv = (TileEntityInventory) te;
			Random rand = world.rand;
			for (int i = 0; i < inv.getSizeInventory(); ++i)
			{
				ItemStack stack = inv.getStackInSlot(i);
				if (stack != null)
				{
					float ox = rand.nextFloat() * 0.8F + 0.1F;
					float oy = rand.nextFloat() * 0.8F + 0.1F;
					float oz = rand.nextFloat() * 0.8F + 0.1F;
					EntityItem entityItem = new EntityItem(world, x + ox, y + oy, z + oz, stack);
					entityItem.motionX = rand.nextGaussian() * 0.05D;
					entityItem.motionY = rand.nextGaussian() * 0.05D + 0.2D;
					entityItem.motionZ = rand.nextGaussian() * 0.05D;
					world.spawnEntityInWorld(entityItem);
				}
			}
		}


		super.breakBlock(world, x, y, z, block, meta);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister reg)
	{
		this.iconSide = reg.registerIcon("ic2:machine/electrolyzer_sides");
		this.iconSideActive = reg.registerIcon("ic2:machine/electrolyzer_sides_active");
		this.iconTop = reg.registerIcon("ic2:machine/electrolyzer_top");
		this.iconBottom = reg.registerIcon("ic2:machine/electrolyzer_bottom");
	}

	@Override
	@SideOnly(Side.CLIENT)
	public IIcon getIcon(int side, int meta)
	{
		return side == 0 ? this.iconBottom : side == 1 ? this.iconTop : this.iconSide;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side)
	{
		if (side > 1)
		{
			TileEntity te = world.getTileEntity(x, y, z);
			if (te instanceof TileEntityBlock && ((TileEntityBlock) te).getActive())
				return this.iconSideActive;
		}


		return this.getIcon(side, world.getBlockMetadata(x, y, z));
	}
}
