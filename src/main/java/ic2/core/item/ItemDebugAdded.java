package ic2.core.item;

import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;
import ic2.core.block.machine.tileentity.TileEntityElectricMachine;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * Debug item (point 38 of the 2.8.222 port), adapted from upstream's
 * ItemDebug to the 1.7.10 API: sneak-right-click cycles the mode,
 * right-clicking a block inspects its tile entity (data, interfaces,
 * energy net role) or accelerates its ticking.
 */
public class ItemDebugAdded extends ItemAdded {

    public static final String[] MODES = {
            "TileData", "InterfacesFields", "EnergyNet", "Accelerate", "AccelerateX100"
    };

    public ItemDebugAdded() {
        super("itemDebug", "tool/debug_item");
        this.setMaxStackSize(1);
    }

    private static int getMode(ItemStack stack) {
        if (stack.getTagCompound() == null) {
            return 0;
        }
        return Math.min(Math.max(stack.getTagCompound().getInteger("debugMode"), 0), MODES.length - 1);
    }

    private static void cycleMode(EntityPlayer player, ItemStack stack) {
        if (stack.getTagCompound() == null) {
            stack.setTagCompound(new NBTTagCompound());
        }
        int mode = (getMode(stack) + 1) % MODES.length;
        stack.getTagCompound().setInteger("debugMode", mode);
        player.addChatMessage(new ChatComponentText("Debug Item Mode: " + MODES[mode]));
    }

    private static void say(EntityPlayer player, String text) {
        player.addChatMessage(new ChatComponentText(text));
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote && player.isSneaking()) {
            cycleMode(player, stack);
        }
        return stack;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world,
                             int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }
        if (player.isSneaking()) {
            cycleMode(player, stack);
            return true;
        }
        TileEntity te = world.getTileEntity(x, y, z);
        if (te == null) {
            say(player, "No tile entity at " + x + ", " + y + ", " + z + ".");
            return true;
        }
        String mode = MODES[getMode(stack)];
        switch (mode) {
            case "InterfacesFields": {
                Set<Class<?>> interfaces = new HashSet<Class<?>>();
                for (Class<?> c = te.getClass(); c != null; c = c.getSuperclass()) {
                    for (Class<?> i : c.getInterfaces()) {
                        interfaces.add(i);
                    }
                }
                say(player, te.getClass().getName() + " implements:");
                for (Class<?> i : interfaces) {
                    say(player, "  " + i.getName());
                }
                break;
            }
            case "EnergyNet": {
                boolean any = false;
                if (te instanceof IEnergySink) {
                    say(player, "Energy sink, tier " + ((IEnergySink) te).getSinkTier());
                    any = true;
                }
                if (te instanceof IEnergySource) {
                    IEnergySource source = (IEnergySource) te;
                    say(player, "Energy source, tier " + source.getSourceTier()
                            + ", offered " + source.getOfferedEnergy() + " EU");
                    any = true;
                }
                if (!any) {
                    say(player, te.getClass().getSimpleName() + " is not an energy tile.");
                }
                break;
            }
            case "Accelerate":
            case "AccelerateX100": {
                int ticks = "AccelerateX100".equals(mode) ? 100 : 10;
                try {
                    for (int i = 0; i < ticks; i++) {
                        te.updateEntity();
                    }
                    say(player, "Accelerated " + te.getClass().getSimpleName() + " by " + ticks + " ticks.");
                } catch (RuntimeException e) {
                    say(player, "Acceleration failed: " + e);
                }
                break;
            }
            default: { // TileData
                say(player, "[" + x + ", " + y + ", " + z + "] " + te.getClass().getName());
                if (te instanceof TileEntityElectricMachine) {
                    TileEntityElectricMachine machine = (TileEntityElectricMachine) te;
                    say(player, "  Energy: " + (int) machine.energy + " / " + machine.maxEnergy + " EU");
                }
                if (te instanceof IInventory) {
                    IInventory inv = (IInventory) te;
                    int filled = 0;
                    for (int i = 0; i < inv.getSizeInventory(); i++) {
                        if (inv.getStackInSlot(i) != null) {
                            filled++;
                        }
                    }
                    say(player, "  Inventory: " + filled + "/" + inv.getSizeInventory() + " slots filled");
                }
                if (te instanceof IFluidHandler) {
                    FluidTankInfo[] infos = ((IFluidHandler) te).getTankInfo(ForgeDirection.UNKNOWN);
                    if (infos != null) {
                        for (FluidTankInfo info : infos) {
                            say(player, "  Tank: " + (info.fluid == null ? "empty"
                                    : info.fluid.getFluid().getName() + " " + info.fluid.amount)
                                    + "/" + info.capacity + " mB");
                        }
                    }
                }
                break;
            }
        }
        return true;
    }
}
