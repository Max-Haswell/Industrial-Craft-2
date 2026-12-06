package ic2.core.block.machine.container;

import ic2.core.block.machine.tileentity.TileEntityFluidElectrolyzer;
import ic2.core.slot.SlotInvSlot;
import net.minecraft.entity.player.EntityPlayer;

import java.util.List;

/**
 * Container for the added fluid electrolyzer (2.8.222 port). Layout
 * matches GUIFluidElectrolyzer.png: discharge slot added by
 * ContainerElectricMachine at (8, 62), container slot at (62, 58),
 * processed-container output at (86, 58).
 */
public class ContainerFluidElectrolyzer extends ContainerElectricMachine<TileEntityFluidElectrolyzer>
{
	public final TileEntityFluidElectrolyzer base;

	public ContainerFluidElectrolyzer(EntityPlayer player, TileEntityFluidElectrolyzer base)
	{
		super(player, base, 166, 8, 62);
		this.base = base;
		this.addSlotToContainer(new SlotInvSlot(base.containerSlot, 0, 62, 58));
		this.addSlotToContainer(new SlotInvSlot(base.outputSlot, 0, 86, 58));
	}

	@Override
	public List<String> getNetworkedFields()
	{
		List<String> ret = super.getNetworkedFields();
		ret.add("energy");
		ret.add("progress");
		ret.add("inputTank");
		ret.add("hydrogenTank");
		ret.add("oxygenTank");
		return ret;
	}
}
