package ic2.core.block.machine.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.ContainerBase;
import ic2.core.IHasGui;
import ic2.core.block.invslot.InvSlot;
import ic2.core.block.invslot.InvSlotConsumableLiquid;
import ic2.core.block.invslot.InvSlotOutput;
import ic2.core.block.machine.container.ContainerFluidElectrolyzer;
import ic2.core.block.machine.gui.GuiFluidElectrolyzer;
import ic2.core.init.AddedContent;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;
import org.apache.commons.lang3.mutable.MutableObject;

/**
 * The 2.8.222 fluid electrolyzer, ported to the 2.2.828 machine API:
 * 40 mB of water are split into 26 mB hydrogen (drained from below) and
 * 13 mB oxygen (drained from above) over 200 ticks at 32 EU/t, exactly
 * the recipe 2.8.222 registers for its electrolyzer. The legacy
 * cell-based TileEntityElectrolyzer of blockMachine meta 10 is a
 * different, upstream class and stays untouched. One container slot
 * drains filled containers into the input tank and fills empty ones
 * from the output tanks, results move to the output slot.
 */
public class TileEntityFluidElectrolyzer extends TileEntityElectricMachine implements IHasGui, IFluidHandler
{
	public static final int INPUT_PER_OPERATION = 40;
	public static final int HYDROGEN_PER_OPERATION = 26;
	public static final int OXYGEN_PER_OPERATION = 13;
	public static final int ENERGY_PER_TICK = 32;
	public static final int OPERATION_LENGTH = 200;
	public static final int TANK_CAPACITY = 8000;
	public static final int MAX_ENERGY = 32000;

	public final FluidTank inputTank = new InputTank(TANK_CAPACITY);
	public final FluidTank hydrogenTank = new FluidTank(TANK_CAPACITY);
	public final FluidTank oxygenTank = new FluidTank(TANK_CAPACITY);
	public final InvSlotConsumableLiquid containerSlot = new InvSlotConsumableLiquid(this, "containerSlot", 1, InvSlot.Access.IO, 1, InvSlot.InvSide.ANY, InvSlotConsumableLiquid.OpType.Both);
	public final InvSlotOutput outputSlot = new InvSlotOutput(this, "output", 2, 1);
	public int progress = 0;

	public TileEntityFluidElectrolyzer()
	{
		super(MAX_ENERGY, 2, 0);
	}

	@Override
	protected void updateEntityServer()
	{
		super.updateEntityServer();
		boolean dirty = this.handleContainerTransfer();


		boolean newActive = false;
		if (this.canOperate())
		{
			if (this.energy >= ENERGY_PER_TICK)
			{
				this.energy -= ENERGY_PER_TICK;
				newActive = true;
				if (++this.progress >= OPERATION_LENGTH)
				{
					this.operate();
					this.progress = 0;
				}
				dirty = true;
			}
		}
		else
		{
			this.progress = 0;
		}


		this.setActive(newActive);
		if (dirty)
			this.markDirty();
	}

	private boolean handleContainerTransfer()
	{
		MutableObject<ItemStack> output = new MutableObject<ItemStack>();
		if (this.containerSlot.transferToTank(this.inputTank, output, true)
				&& (output.getValue() == null || this.outputSlot.canAdd(output.getValue())))
		{
			this.containerSlot.transferToTank(this.inputTank, output, false);
			if (output.getValue() != null)
				this.outputSlot.add(output.getValue());
			return true;
		}


		output.setValue(null);
		if (this.containerSlot.transferFromTank(this.hydrogenTank, output, true)
				&& (output.getValue() == null || this.outputSlot.canAdd(output.getValue())))
		{
			this.containerSlot.transferFromTank(this.hydrogenTank, output, false);
			if (output.getValue() != null)
				this.outputSlot.add(output.getValue());
			return true;
		}


		output.setValue(null);
		if (this.containerSlot.transferFromTank(this.oxygenTank, output, true)
				&& (output.getValue() == null || this.outputSlot.canAdd(output.getValue())))
		{
			this.containerSlot.transferFromTank(this.oxygenTank, output, false);
			if (output.getValue() != null)
				this.outputSlot.add(output.getValue());
			return true;
		}


		return false;
	}

	private boolean canOperate()
	{
		FluidStack input = this.inputTank.getFluid();
		return input != null && input.getFluid() == FluidRegistry.WATER && input.amount >= INPUT_PER_OPERATION
				&& AddedContent.hydrogen != null && AddedContent.oxygen != null
				&& this.hydrogenTank.fill(new FluidStack(AddedContent.hydrogen, HYDROGEN_PER_OPERATION), false) == HYDROGEN_PER_OPERATION
				&& this.oxygenTank.fill(new FluidStack(AddedContent.oxygen, OXYGEN_PER_OPERATION), false) == OXYGEN_PER_OPERATION;
	}

	private void operate()
	{
		this.inputTank.drain(INPUT_PER_OPERATION, true);
		this.hydrogenTank.fill(new FluidStack(AddedContent.hydrogen, HYDROGEN_PER_OPERATION), true);
		this.oxygenTank.fill(new FluidStack(AddedContent.oxygen, OXYGEN_PER_OPERATION), true);
	}

	public int getEnergyStored()
	{
		return (int) this.energy;
	}

	public float getChargeFraction()
	{
		return (float) (this.energy / MAX_ENERGY);
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		this.inputTank.readFromNBT(nbt.getCompoundTag("inputTank"));
		this.hydrogenTank.readFromNBT(nbt.getCompoundTag("hydrogenTank"));
		this.oxygenTank.readFromNBT(nbt.getCompoundTag("oxygenTank"));
		// Clamp like the tank contents (audit round 8): a tampered
		// NBT value near Integer.MAX_VALUE would overflow on ++ and
		// stall the machine effectively forever.
		this.progress = Math.max(0, Math.min(OPERATION_LENGTH, nbt.getInteger("progress")));
		clampTank(this.inputTank);
		clampTank(this.hydrogenTank);
		clampTank(this.oxygenTank);
	}

	/** FluidTank.readFromNBT does not clamp to capacity; edited NBT must not create overfilled tanks. */
	private static void clampTank(FluidTank tank)
	{
		if (tank.getFluid() != null && tank.getFluid().amount > tank.getCapacity())
			tank.getFluid().amount = tank.getCapacity();
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		nbt.setTag("inputTank", this.inputTank.writeToNBT(new NBTTagCompound()));
		nbt.setTag("hydrogenTank", this.hydrogenTank.writeToNBT(new NBTTagCompound()));
		nbt.setTag("oxygenTank", this.oxygenTank.writeToNBT(new NBTTagCompound()));
		nbt.setInteger("progress", this.progress);
	}

	@Override
	public String getInventoryName()
	{
		return "FluidElectrolyzer";
	}

	// IFluidHandler: water goes in from any side, hydrogen is drained
	// from below and oxygen from above (the 2.8.222 output sides); the
	// input tank is insert-only, like the 2.8.222 input tank.
	@Override
	public int fill(ForgeDirection from, FluidStack resource, boolean doFill)
	{
		if (resource == null || resource.amount <= 0 || resource.getFluid() != FluidRegistry.WATER)
			return 0;
		return this.inputTank.fill(resource, doFill);
	}

	@Override
	public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doFill)
	{
		if (resource == null || resource.amount <= 0)
			return null;
		if (resource.getFluid() == AddedContent.hydrogen)
			return this.hydrogenTank.drain(resource.amount, doFill);
		if (resource.getFluid() == AddedContent.oxygen)
			return this.oxygenTank.drain(resource.amount, doFill);
		return null;
	}

	@Override
	public FluidStack drain(ForgeDirection from, int maxDrain, boolean doFill)
	{
		if (maxDrain <= 0)
			return null;
		FluidTank tank;
		if (from == ForgeDirection.UP)
			tank = this.oxygenTank;
		else if (this.hydrogenTank.getFluidAmount() > 0 || from == ForgeDirection.DOWN)
			tank = this.hydrogenTank;
		else
			tank = this.oxygenTank;
		return tank.drain(maxDrain, doFill);
	}

	@Override
	public boolean canFill(ForgeDirection from, Fluid fluid)
	{
		return fluid == FluidRegistry.WATER;
	}

	@Override
	public boolean canDrain(ForgeDirection from, Fluid fluid)
	{
		return fluid == AddedContent.hydrogen || fluid == AddedContent.oxygen;
	}

	@Override
	public FluidTankInfo[] getTankInfo(ForgeDirection from)
	{
		return new FluidTankInfo[] { this.inputTank.getInfo(), this.hydrogenTank.getInfo(), this.oxygenTank.getInfo() };
	}

	@Override
	public ContainerBase<TileEntityFluidElectrolyzer> getGuiContainer(EntityPlayer entityPlayer)
	{
		return new ContainerFluidElectrolyzer(entityPlayer, this);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public GuiScreen getGui(EntityPlayer entityPlayer, boolean isAdmin)
	{
		return new GuiFluidElectrolyzer(new ContainerFluidElectrolyzer(entityPlayer, this));
	}

	@Override
	public void onGuiClosed(EntityPlayer entityPlayer)
	{
	}

	/** Input tank: only plain water may enter (distilled water is a different fluid here). */
	private static class InputTank extends FluidTank
	{
		InputTank(int capacity)
		{
			super(capacity);
		}

		@Override
		public int fill(FluidStack resource, boolean doFill)
		{
			if (resource == null || resource.amount <= 0 || resource.getFluid() != FluidRegistry.WATER)
				return 0;
			return super.fill(resource, doFill);
		}
	}
}
