package ic2.core.block.machine.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.api.energy.tile.IHeatSource;
import ic2.core.IHasGui;
import ic2.core.Ic2Items;
import ic2.core.block.TileEntityInventory;
import ic2.core.block.machine.container.ContainerSteamRepressurizer;
import ic2.core.block.machine.gui.GuiSteamRepressurizer;
import ic2.core.item.ItemIC2FluidContainer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * Steam re-pressurizer (2.8.222 port): converts IC2 steam into standard
 * steam (the Forge-registered "steam" fluid other mods provide) using
 * heat drawn from adjacent heat sources. Rates mirror the upstream
 * config defaults: 10 mB IC2 steam -&gt; 16 mB standard steam, 10 mB
 * superheated steam -&gt; 32 mB, at 1 heat per 10 mB batch. When no
 * standard steam fluid is registered the machine stays idle.
 */
public class TileEntitySteamRepressurizerAdded extends TileEntityInventory implements IHasGui, IFluidHandler {

    public static final int TANK_CAPACITY = 10000;
    public static final int STEAM_PER_STEAM = 16;
    public static final int STEAM_PER_SUPER_STEAM = 32;
    private static final int HEAT_PER_BATCH = 1;
    private static final int MAX_HEAT_DRAW = 100;

    public final FluidTank input = new FluidTank(TANK_CAPACITY);
    public final FluidTank output = new FluidTank(TANK_CAPACITY);
    public int currentHeat;

    private static Fluid ic2Steam;
    private static Fluid ic2SuperheatedSteam;

    public static Fluid standardSteam() {
        return FluidRegistry.getFluid("steam");
    }

    public static boolean hasStandardSteam() {
        return standardSteam() != null;
    }

    private static Fluid ic2Steam() {
        if (ic2Steam == null) {
            ic2Steam = fluidOf(Ic2Items.steamCell);
        }
        return ic2Steam;
    }

    private static Fluid ic2SuperheatedSteam() {
        if (ic2SuperheatedSteam == null) {
            ic2SuperheatedSteam = fluidOf(Ic2Items.superheatedsteamCell);
        }
        return ic2SuperheatedSteam;
    }

    private static Fluid fluidOf(net.minecraft.item.ItemStack cell) {
        if (cell != null && cell.getItem() instanceof ItemIC2FluidContainer) {
            FluidStack stack = ((ItemIC2FluidContainer) cell.getItem()).getFluid(cell);
            if (stack != null) {
                return stack.getFluid();
            }
        }
        return null;
    }

    @Override
    public String getInventoryName() {
        return "ic2.steam_repressurizer";
    }

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        boolean active = false;
        if (hasStandardSteam()) {
            drawHeat();
            active = convert();
        }
        if (active != this.getActive()) {
            this.setActive(active);
        }
    }

    private void drawHeat() {
        if (this.currentHeat >= MAX_HEAT_DRAW) {
            return;
        }
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            TileEntity te = this.worldObj.getTileEntity(
                    this.xCoord + dir.offsetX, this.yCoord + dir.offsetY, this.zCoord + dir.offsetZ);
            if (te instanceof IHeatSource) {
                int want = MAX_HEAT_DRAW - this.currentHeat;
                int drawn = ((IHeatSource) te).requestHeat(dir.getOpposite(), want);
                this.currentHeat += drawn;
                if (this.currentHeat >= MAX_HEAT_DRAW) {
                    return;
                }
            }
        }
    }

    private boolean convert() {
        boolean worked = false;
        FluidStack in = this.input.getFluid();
        while (in != null && in.amount >= 10 && this.currentHeat >= HEAT_PER_BATCH) {
            int perBatch = in.getFluid() == ic2SuperheatedSteam() ? STEAM_PER_SUPER_STEAM : STEAM_PER_STEAM;
            FluidStack produced = new FluidStack(standardSteam(), perBatch);
            if (this.output.fill(produced, false) < perBatch) {
                break;
            }
            this.input.drain(10, true);
            this.output.fill(produced, true);
            this.currentHeat -= HEAT_PER_BATCH;
            worked = true;
            in = this.input.getFluid();
        }
        return worked;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("input")) {
            this.input.readFromNBT(tag.getCompoundTag("input"));
        }
        if (tag.hasKey("output")) {
            this.output.readFromNBT(tag.getCompoundTag("output"));
        }
        this.currentHeat = Math.max(0, Math.min(MAX_HEAT_DRAW, tag.getInteger("currentHeat")));
        clampTank(this.input);
        clampTank(this.output);
    }

    /** FluidTank.readFromNBT does not clamp to capacity; edited NBT must not create overfilled tanks. */
    private static void clampTank(FluidTank tank) {
        if (tank.getFluid() != null && tank.getFluid().amount > tank.getCapacity()) {
            tank.getFluid().amount = tank.getCapacity();
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagCompound in = new NBTTagCompound();
        this.input.writeToNBT(in);
        tag.setTag("input", in);
        NBTTagCompound out = new NBTTagCompound();
        this.output.writeToNBT(out);
        tag.setTag("output", out);
        tag.setInteger("currentHeat", this.currentHeat);
    }

    // IFluidHandler: input tank takes IC2 steam variants, output drains.
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (resource == null || resource.amount <= 0) {
            return 0;
        }
        Fluid fluid = resource.getFluid();
        if (fluid == ic2Steam() || fluid == ic2SuperheatedSteam()) {
            return this.input.fill(resource, doFill);
        }
        return 0;
    }

    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource == null || resource.amount <= 0) {
            return null;
        }
        if (resource.isFluidEqual(this.output.getFluid())) {
            return this.output.drain(resource.amount, doDrain);
        }
        if (resource.isFluidEqual(this.input.getFluid())) {
            return this.input.drain(resource.amount, doDrain);
        }
        return null;
    }

    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        if (maxDrain <= 0) return null;
        FluidStack ret = this.output.drain(maxDrain, doDrain);
        return ret != null ? ret : this.input.drain(maxDrain, doDrain);
    }

    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return fluid == ic2Steam() || fluid == ic2SuperheatedSteam();
    }

    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return true;
    }

    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[]{new FluidTankInfo(this.input), new FluidTankInfo(this.output)};
    }

    public ContainerSteamRepressurizer getGuiContainer(EntityPlayer player) {
        return new ContainerSteamRepressurizer(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiSteamRepressurizer(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
