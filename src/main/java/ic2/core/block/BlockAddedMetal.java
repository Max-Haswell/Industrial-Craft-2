package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.item.block.ItemBlockAdded;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.world.IBlockAccess;

/**
 * Simple metal storage block added by this build (content ported from
 * IC2 2.8.222). Upstream blocks register through the fixed InternalName
 * enum, so added blocks register themselves by name here.
 */
public class BlockAddedMetal extends Block
{
	private final String iconPath;

	public BlockAddedMetal(String name, String iconPath)
	{
		super(Material.iron);
		this.iconPath = iconPath;
		this.setBlockName(name);
		this.setHardness(5.0F);
		this.setResistance(10.0F);
		this.setStepSound(Block.soundTypeMetal);
		this.setCreativeTab(IC2.tabIC2);
		GameRegistry.registerBlock(this, ItemBlockAdded.class, name);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister reg)
	{
		this.blockIcon = reg.registerIcon("ic2:" + this.iconPath);
	}

	@Override
	public boolean isBeaconBase(IBlockAccess worldObj, int x, int y, int z, int beaconX, int beaconY, int beaconZ)
	{
		return true;
	}
}
