package ic2.core.block.machine.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.api.recipe.RecipeOutput;
import ic2.core.ContainerBase;
import ic2.core.IC2;
import ic2.core.block.invslot.InvSlotConsumableSolidCanner;
import ic2.core.block.invslot.InvSlotProcessableSolidCanner;
import ic2.core.block.machine.container.ContainerSolidCanner;
import ic2.core.block.machine.gui.GuiSolidCanner;
import ic2.core.upgrade.UpgradableProperty;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Solid Canning Machine, patched over upstream 2.2.828 for tracker
 * issues #2230/#2309: upstream constructed the standard machine with
 * 4 output slots while the GUI (and the container) only ever exposes
 * the first one, so finished items (e.g. filled fuel rods) silently
 * piled up in the three hidden slots and looked deleted once the
 * visible slot was full. Upstream fixed this in the 1.12 branch by
 * using a single output slot but never merged it back; this class is
 * the byte-level reconstruction of the 828 original with only the
 * output slot count changed 4 -&gt; 1.
 */
public class TileEntitySolidCanner extends TileEntityStandardMachine
{
	public final InvSlotConsumableSolidCanner canInputSlot;

	public TileEntitySolidCanner()
	{
		super(2, 200, 1);
		this.inputSlot = new InvSlotProcessableSolidCanner(this, "input", 0, 1);
		this.canInputSlot = new InvSlotConsumableSolidCanner(this, "canInput", 1, 1);
	}

	@Override
	public RecipeOutput getOutput()
	{
		if (this.inputSlot.isEmpty())
			return null;

		RecipeOutput output = this.inputSlot.process();

		if (output == null)
			return null;

		if (!this.outputSlot.canAdd(output.items))
			return null;

		return output;
	}

	@Override
	public ContainerBase<TileEntitySolidCanner> getGuiContainer(EntityPlayer entityPlayer)
	{
		return new ContainerSolidCanner(entityPlayer, this);
	}

	@SideOnly(Side.CLIENT)
	@Override
	public GuiScreen getGui(EntityPlayer entityPlayer, boolean isAdmin)
	{
		return new GuiSolidCanner(new ContainerSolidCanner(entityPlayer, this));
	}

	@Override
	public void onUnloaded()
	{
		if (this.audioSource != null)
		{
			IC2.audioManager.removeSources(this);
			this.audioSource = null;
		}

		super.onUnloaded();
	}

	@Override
	public String getStartSoundFile()
	{
		return null;
	}

	@Override
	public String getInterruptSoundFile()
	{
		return null;
	}

	@Override
	public String getInventoryName()
	{
		return "Solid Canning Machine";
	}

	@Override
	public Set<UpgradableProperty> getUpgradableProperties()
	{
		return EnumSet.of(UpgradableProperty.Processing, UpgradableProperty.Transformer, UpgradableProperty.EnergyStorage, UpgradableProperty.ItemConsuming, UpgradableProperty.ItemProducing);
	}
}
