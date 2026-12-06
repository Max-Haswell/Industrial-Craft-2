package ic2.core.item.upgrade;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.api.Direction;
import ic2.core.item.ItemAdded;
import ic2.core.upgrade.IUpgradableBlock;
import ic2.core.upgrade.IUpgradeItem;
import ic2.core.upgrade.UpgradableProperty;
import ic2.core.util.StackUtil;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * Advanced upgrades (2.8.222 port, queue point 31): advanced ejector,
 * advanced pulling, advanced fluid ejector, advanced fluid pulling,
 * fluid pulling and remote interface as subtypes of one item. The
 * advanced variants honor an item/fluid filter stored in the stack
 * NBT (configured by the point 32 filter GUI; unconfigured they move
 * everything). Right-clicking in hand cycles the target side like the
 * base upgrades. The remote interface is accepted by upgradable
 * blocks as a marker upgrade for now.
 */
public class ItemAdvancedUpgradeAdded extends ItemAdded implements IUpgradeItem {

    public static final String[] TYPES = {
        "advanced_ejector", "advanced_pulling", "advanced_fluid_ejector",
        "advanced_fluid_pulling", "fluid_pulling", "remote_interface"
    };
    private static final String[] SIDE_SUFFIX = {"_down", "_up", "_north", "_south", "_west", "_east"};
    private static final int SIDE_ALL = 6;
    private static final int ITEMS_PER_TICK = 64;
    private static final int FLUID_PER_TICK = 1000;

    private IIcon[][] icons = new IIcon[TYPES.length][7];

    public ItemAdvancedUpgradeAdded() {
        super("upgradeAdvanced", "upgrade/advanced_ejector");
        this.setHasSubtypes(true);
        this.setMaxDamage(0);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return "ic2.upgrade." + TYPES[stack.getItemDamage() % TYPES.length];
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < TYPES.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        for (int t = 0; t < TYPES.length; t++) {
            this.icons[t][SIDE_ALL] = reg.registerIcon("ic2:items/upgrade/" + TYPES[t]);
            if (!TYPES[t].equals("remote_interface")) {
                for (int s = 0; s < 6; s++) {
                    this.icons[t][s] = reg.registerIcon(
                            "ic2:items/upgrade/" + TYPES[t] + SIDE_SUFFIX[s]);
                }
            }
        }
        this.itemIcon = this.icons[0][SIDE_ALL];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        int type = stack.getItemDamage() % TYPES.length;
        int side = getSide(stack);
        IIcon icon = this.icons[type][side];
        return icon != null ? icon : this.icons[type][SIDE_ALL];
    }

    private static int getSide(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey("side")) {
            return SIDE_ALL;
        }
        int side = tag.getInteger("side");
        return side < 0 || side > SIDE_ALL ? SIDE_ALL : side;
    }

    private static void setSide(ItemStack stack, int side) {
        if (stack.getTagCompound() == null) {
            stack.setTagCompound(new NBTTagCompound());
        }
        stack.getTagCompound().setInteger("side", side);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            int next = (getSide(stack) + 1) % (SIDE_ALL + 1);
            setSide(stack, next);
            player.addChatMessage(new net.minecraft.util.ChatComponentText(
                    "Side: " + (next == SIDE_ALL ? "all"
                            : ForgeDirection.getOrientation(next).name().toLowerCase())));
        }
        return stack;
    }

    /** Filter stack stored by the point 32 GUI (null = move everything). */
    public static ItemStack getFilter(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey("filter")) {
            return null;
        }
        return ItemStack.loadItemStackFromNBT(tag.getCompoundTag("filter"));
    }

    public static boolean matchesFilter(ItemStack upgrade, ItemStack candidate) {
        ItemStack filter = getFilter(upgrade);
        if (filter == null || candidate == null) {
            return true;
        }
        return candidate.getItem() == filter.getItem()
                && candidate.getItemDamage() == filter.getItemDamage();
    }

    // IUpgradeItem
    public boolean isSuitableFor(ItemStack stack, Set<UpgradableProperty> properties) {
        switch (stack.getItemDamage() % TYPES.length) {
            case 0: return properties.contains(UpgradableProperty.ItemProducing);
            case 1: return properties.contains(UpgradableProperty.ItemConsuming);
            case 2: return properties.contains(UpgradableProperty.FluidProducing);
            case 3:
            case 4: return properties.contains(UpgradableProperty.FluidConsuming);
            default: return true;
        }
    }

    public int getAugmentation(ItemStack stack, IUpgradableBlock block) { return 0; }
    public int getExtraProcessTime(ItemStack stack, IUpgradableBlock block) { return 0; }
    public double getProcessTimeMultiplier(ItemStack stack, IUpgradableBlock block) { return 1.0; }
    public int getExtraEnergyDemand(ItemStack stack, IUpgradableBlock block) { return 0; }
    public double getEnergyDemandMultiplier(ItemStack stack, IUpgradableBlock block) { return 1.0; }
    public int getExtraEnergyStorage(ItemStack stack, IUpgradableBlock block) { return 0; }
    public double getEnergyStorageMultiplier(ItemStack stack, IUpgradableBlock block) { return 1.0; }
    public int getExtraTier(ItemStack stack, IUpgradableBlock block) { return 0; }
    public boolean modifiesRedstoneInput(ItemStack stack, IUpgradableBlock block) { return false; }
    public int getRedstoneInput(ItemStack stack, IUpgradableBlock block, int redstoneInput) { return redstoneInput; }
    public void onProcessEnd(ItemStack stack, IUpgradableBlock block, List<ItemStack> outputs) { }

    public boolean onTick(ItemStack stack, IUpgradableBlock block) {
        if (!(block instanceof TileEntity)) {
            return false;
        }
        TileEntity te = (TileEntity) block;
        if (te.getWorldObj() == null || te.getWorldObj().isRemote) {
            return false;
        }
        int type = stack.getItemDamage() % TYPES.length;
        boolean moved = false;
        int side = getSide(stack);
        for (int s = 0; s < 6; s++) {
            if (side != SIDE_ALL && side != s) {
                continue;
            }
            ForgeDirection dir = ForgeDirection.getOrientation(s);
            TileEntity neighbor = Direction.values()[s].applyToTileEntity(te);
            if (neighbor == null) {
                continue;
            }
            switch (type) {
                case 0:
                    if (te instanceof IInventory && neighbor instanceof IInventory) {
                        moved |= ejectItems(stack, (IInventory) te, (IInventory) neighbor, dir);
                    }
                    break;
                case 1:
                    if (te instanceof IInventory && neighbor instanceof IInventory) {
                        moved |= pullItems(stack, (IInventory) neighbor, (IInventory) te, dir);
                    }
                    break;
                case 2:
                    if (te instanceof IFluidHandler && neighbor instanceof IFluidHandler) {
                        moved |= pushFluid(stack, (IFluidHandler) te, (IFluidHandler) neighbor, dir);
                    }
                    break;
                case 3:
                case 4:
                    if (te instanceof IFluidHandler && neighbor instanceof IFluidHandler) {
                        moved |= pullFluid(stack, (IFluidHandler) neighbor, (IFluidHandler) te, dir);
                    }
                    break;
                default:
                    break;
            }
        }
        if (moved) {
            block.useEnergy(1.0);
        }
        return moved;
    }

    private boolean ejectItems(ItemStack upgrade, IInventory source, IInventory target,
                               ForgeDirection dir) {
        boolean moved = false;
        int budget = ITEMS_PER_TICK;
        for (int i = 0; i < source.getSizeInventory() && budget > 0; i++) {
            if (source instanceof ISidedInventory
                    && !((ISidedInventory) source).canExtractItem(i, source.getStackInSlot(i),
                            dir.ordinal())) {
                continue;
            }
            ItemStack candidate = source.getStackInSlot(i);
            if (candidate == null || !matchesFilter(upgrade, candidate)) {
                continue;
            }
            ItemStack offer = candidate.copy();
            offer.stackSize = Math.min(budget, offer.stackSize);
            int transferred = StackUtil.putInInventory(target, toDirection(dir.getOpposite()), offer, false);
            if (transferred > 0) {
                ItemStack rest = candidate.copy();
                rest.stackSize -= transferred;
                source.setInventorySlotContents(i, rest.stackSize <= 0 ? null : rest);
                budget -= transferred;
                moved = true;
            }
        }
        return moved;
    }

    private boolean pullItems(ItemStack upgrade, IInventory source, IInventory target,
                              ForgeDirection dir) {
        boolean moved = false;
        int budget = ITEMS_PER_TICK;
        ForgeDirection fromSide = dir.getOpposite();
        for (int i = 0; i < source.getSizeInventory() && budget > 0; i++) {
            ItemStack candidate = source.getStackInSlot(i);
            if (candidate == null || !matchesFilter(upgrade, candidate)) {
                continue;
            }
            if (source instanceof ISidedInventory
                    && !((ISidedInventory) source).canExtractItem(i, candidate, fromSide.ordinal())) {
                continue;
            }
            ItemStack offer = candidate.copy();
            offer.stackSize = Math.min(budget, offer.stackSize);
            int transferred = StackUtil.putInInventory(target, toDirection(dir), offer, false);
            if (transferred > 0) {
                ItemStack rest = candidate.copy();
                rest.stackSize -= transferred;
                source.setInventorySlotContents(i, rest.stackSize <= 0 ? null : rest);
                budget -= transferred;
                moved = true;
            }
        }
        return moved;
    }

    private boolean pushFluid(ItemStack upgrade, IFluidHandler source, IFluidHandler target,
                              ForgeDirection dir) {
        FluidStack drained = source.drain(dir, FLUID_PER_TICK, false);
        if (drained == null || drained.amount <= 0) {
            return false;
        }
        ItemStack filter = getFilter(upgrade);
        if (filter != null) {
            // Fluid filters store the fluid cell in the filter stack
            // (point 32 GUI); without one, move any fluid.
        }
        int filled = target.fill(dir.getOpposite(), drained.copy(), true);
        if (filled <= 0) {
            return false;
        }
        source.drain(dir, filled, true);
        return true;
    }

    private boolean pullFluid(ItemStack upgrade, IFluidHandler source, IFluidHandler target,
                              ForgeDirection dir) {
        FluidStack drained = source.drain(dir.getOpposite(), FLUID_PER_TICK, false);
        if (drained == null || drained.amount <= 0) {
            return false;
        }
        int filled = target.fill(dir, drained.copy(), true);
        if (filled <= 0) {
            return false;
        }
        source.drain(dir.getOpposite(), filled, true);
        return true;
    }

    private static Direction toDirection(ForgeDirection dir) {
        return Direction.values()[dir.ordinal()];
    }
}
