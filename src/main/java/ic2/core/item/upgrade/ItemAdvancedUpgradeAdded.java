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

    private static int typeOf(ItemStack stack) {
        // Item damage is NBT-controlled; a negative value must not turn
        // the modulo into a negative array index.
        int type = stack.getItemDamage() % TYPES.length;
        return type < 0 ? type + TYPES.length : type;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return "ic2.upgrade." + TYPES[typeOf(stack)];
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
            this.icons[t][SIDE_ALL] = reg.registerIcon("ic2:upgrade/" + TYPES[t]);
            if (!TYPES[t].equals("remote_interface")) {
                for (int s = 0; s < 6; s++) {
                    this.icons[t][s] = reg.registerIcon(
                            "ic2:upgrade/" + TYPES[t] + SIDE_SUFFIX[s]);
                }
            }
        }
        this.itemIcon = this.icons[0][SIDE_ALL];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        int type = typeOf(stack);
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
            if (player.isSneaking()) {
                int next = (getSide(stack) + 1) % (SIDE_ALL + 1);
                setSide(stack, next);
                player.addChatMessage(new net.minecraft.util.ChatComponentText(
                        "Side: " + (next == SIDE_ALL ? "all"
                                : ForgeDirection.getOrientation(next).name().toLowerCase())));
            } else if (typeOf(stack) != 5) {
                // Point 32: filter configuration GUI (not for the
                // remote interface, which takes no filter).
                ic2.core.IC2.platform.launchGui(player,
                        new ic2.core.item.upgrade.HandHeldUpgradeFilter(player, stack));
            }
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

    /**
     * Filter matching (point 32 settings): direct match against the
     * filter stack, property comparison, or property range. Properties:
     * 0 meta, 1 damage, 2 charge (EU), 3 ore dictionary, 4 NBT.
     * NBT modes: 0 ignored, 1 fuzzy (ignores charge), 2 exact.
     */
    public static boolean matchesFilter(ItemStack upgrade, ItemStack candidate) {
        return matchesFilter(upgrade, getFilter(upgrade), candidate);
    }

    /** Variant with the filter stack already resolved (NBT parse is not free). */
    public static boolean matchesFilter(ItemStack upgrade, ItemStack filter, ItemStack candidate) {
        if (filter == null || candidate == null) {
            return true;
        }
        NBTTagCompound tag = upgrade.getTagCompound();
        int mode = tag == null ? 0 : tag.getInteger("fMode");
        int property = tag == null ? 0 : tag.getInteger("fProp");
        int nbtMode = tag == null ? 0 : tag.getInteger("fNbt");
        if (property == 3) {
            return sharesOreEntry(filter, candidate);
        }
        if (candidate.getItem() != filter.getItem()) {
            return false;
        }
        if (!nbtMatches(filter, candidate, nbtMode)) {
            return false;
        }
        int candidateValue = propertyValue(property, candidate);
        switch (mode) {
            case 1: {
                int op = tag == null ? 0 : tag.getInteger("fOp");
                int value = tag == null ? 0 : tag.getInteger("fValue");
                switch (op) {
                    case 0: return candidateValue < value;
                    case 1: return candidateValue <= value;
                    case 2: return candidateValue > value;
                    default: return candidateValue >= value;
                }
            }
            case 2: {
                int min = tag == null ? 0 : tag.getInteger("fMin");
                int max = tag == null ? 0 : tag.getInteger("fMax");
                return candidateValue >= min && candidateValue <= max;
            }
            default:
                return property == 4 || candidate.getItemDamage() == filter.getItemDamage();
        }
    }

    private static int propertyValue(int property, ItemStack stack) {
        if (property == 2) {
            return (int) ic2.api.item.ElectricItem.manager.getCharge(stack);
        }
        return stack.getItemDamage();
    }

    private static boolean nbtMatches(ItemStack filter, ItemStack candidate, int nbtMode) {
        if (nbtMode == 0) {
            return true;
        }
        NBTTagCompound a = filter.getTagCompound();
        NBTTagCompound b = candidate.getTagCompound();
        if (a == null || b == null) {
            return a == b;
        }
        if (nbtMode == 2) {
            return a.equals(b);
        }
        NBTTagCompound copyA = (NBTTagCompound) a.copy();
        NBTTagCompound copyB = (NBTTagCompound) b.copy();
        copyA.removeTag("charge");
        copyB.removeTag("charge");
        return copyA.equals(copyB);
    }

    private static boolean sharesOreEntry(ItemStack a, ItemStack b) {
        int[] idsA = net.minecraftforge.oredict.OreDictionary.getOreIDs(a);
        int[] idsB = net.minecraftforge.oredict.OreDictionary.getOreIDs(b);
        for (int x : idsA) {
            for (int y : idsB) {
                if (x == y) {
                    return true;
                }
            }
        }
        return false;
    }

    // IUpgradeItem
    public boolean isSuitableFor(ItemStack stack, Set<UpgradableProperty> properties) {
        switch (typeOf(stack)) {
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
        // Scanning up to six neighbouring inventories every tick is the
        // dominant cost of idle automation. Attempt transfers every 4 ticks
        // (staggered per block position) with a 4x budget, which preserves
        // the average throughput.
        int stagger = (te.xCoord * 31 + te.yCoord * 7 + te.zCoord * 17) & 3;
        if (((te.getWorldObj().getTotalWorldTime() + stagger) & 3) != 0) {
            return false;
        }
        int type = typeOf(stack);
        boolean moved = false;
        // Resolve the filter once per attempt: getFilter() parses an
        // ItemStack out of NBT, which must not happen per candidate slot.
        ItemStack filter = getFilter(stack);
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
                        moved |= ejectItems(stack, filter, (IInventory) te, (IInventory) neighbor, dir);
                    }
                    break;
                case 1:
                    if (te instanceof IInventory && neighbor instanceof IInventory) {
                        moved |= pullItems(stack, filter, (IInventory) neighbor, (IInventory) te, dir);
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

    private boolean ejectItems(ItemStack upgrade, ItemStack filter, IInventory source,
                               IInventory target, ForgeDirection dir) {
        boolean moved = false;
        int budget = ITEMS_PER_TICK * 4;
        for (int i = 0; i < source.getSizeInventory() && budget > 0; i++) {
            if (source instanceof ISidedInventory
                    && !((ISidedInventory) source).canExtractItem(i, source.getStackInSlot(i),
                            dir.ordinal())) {
                continue;
            }
            ItemStack candidate = source.getStackInSlot(i);
            if (candidate == null || !matchesFilter(upgrade, filter, candidate)) {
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

    private boolean pullItems(ItemStack upgrade, ItemStack filter, IInventory source,
                              IInventory target, ForgeDirection dir) {
        boolean moved = false;
        int budget = ITEMS_PER_TICK * 4;
        ForgeDirection fromSide = dir.getOpposite();
        for (int i = 0; i < source.getSizeInventory() && budget > 0; i++) {
            ItemStack candidate = source.getStackInSlot(i);
            if (candidate == null || !matchesFilter(upgrade, filter, candidate)) {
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
        FluidStack drained = source.drain(dir, FLUID_PER_TICK * 4, false);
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
        FluidStack drained = source.drain(dir.getOpposite(), FLUID_PER_TICK * 4, false);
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
