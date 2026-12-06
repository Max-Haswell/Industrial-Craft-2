package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.item.block.ItemBlockAdded;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;

/**
 * Fluid block for fluids added by this build (content ported from
 * IC2 2.8.222). Mirrors the upstream BlockIC2Fluid, which cannot be used
 * for new fluids because its constructor needs a value of the fixed
 * upstream InternalName enum. Icon scheme follows upstream: the fluid
 * icons live at "ic2:fluids/<fluid>_still" and "ic2:fluids/<fluid>_flow",
 * top/bottom faces show the still icon and sides the flowing one; gases
 * only have a still texture in 2.8.222 and use it for both.
 */
public class BlockAddedFluid extends BlockFluidClassic
{
	private final Fluid addedFluid;
	private final int color;
	private final boolean gaseous;
	private IIcon[] fluidIcon;

	public BlockAddedFluid(String name, Fluid fluid, Material material, int color, boolean gaseous)
	{
		super(fluid, material);
		this.addedFluid = fluid;
		this.color = color;
		this.gaseous = gaseous;
		this.setBlockName(name);
		this.setCreativeTab(IC2.tabIC2);
		GameRegistry.registerBlock(this, ItemBlockAdded.class, name);
	}

	@Override
	public String getUnlocalizedName()
	{
		return super.getUnlocalizedName().substring("tile.".length());
	}

	public Fluid getFluid()
	{
		return this.addedFluid;
	}

	public int getColor()
	{
		return this.color;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister reg)
	{
		String iconName = this.addedFluid.getName().substring("ic2".length());
		this.fluidIcon = new IIcon[2];
		this.fluidIcon[0] = reg.registerIcon(IC2.textureDomain + ":fluids/" + iconName + "_still");
		this.fluidIcon[1] = reg.registerIcon(IC2.textureDomain + ":fluids/" + iconName + (this.gaseous ? "_still" : "_flow"));
		this.addedFluid.setIcons(this.fluidIcon[0], this.fluidIcon[1]);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public IIcon getIcon(int side, int meta)
	{
		return side == 0 || side == 1 ? this.fluidIcon[0] : this.fluidIcon[1];
	}
}
