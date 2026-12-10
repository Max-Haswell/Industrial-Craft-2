package ic2.core.item.logistics;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.transport.TileEntityFluidPipeAdded;
import ic2.core.item.ItemAdded;
import java.util.List;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

/**
 * Pump cover (2.8.222 port): attaches to a face of a fluid pipe and
 * pumps fluid from the adjacent handler into the pipe. Upstream only
 * ships LV (640 mB/t) and MV (2560 mB/t) items (HV/EV exist only as
 * lang stubs); HV (10240) and EV (40960) continue the x4 series here.
 */
public class ItemPumpCoverAdded extends ItemAdded {

    public static final String[] TYPES = {"pump_lv", "pump_mv", "pump_hv", "pump_ev"};
    public static final int[] RATES = {640, 2560, 10240, 40960};
    public static final int[] COLORS = {0x00FF00, 0xFFFF00, 0xFF7F00, 0xFF00FF};

    private IIcon backgroundIcon;
    private IIcon foregroundIcon;

    public ItemPumpCoverAdded() {
        super("coverPump", "cover/pump_foreground");
        this.setHasSubtypes(true);
        this.setMaxDamage(0);
    }

    public static int getRate(ItemStack stack) {
        return RATES[stack.getItemDamage() & 3];
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return "ic2.cover." + TYPES[stack.getItemDamage() & 3];
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < 4; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        this.backgroundIcon = reg.registerIcon("ic2:cover/pump_background");
        this.foregroundIcon = reg.registerIcon("ic2:cover/pump_foreground");
        this.itemIcon = this.foregroundIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return pass == 0 ? this.backgroundIcon : this.foregroundIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return pass == 0 ? 0xFFFFFF : COLORS[stack.getItemDamage() & 3];
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world,
                             int x, int y, int z, int side,
                             float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityFluidPipeAdded)) {
            return false;
        }
        TileEntityFluidPipeAdded pipe = (TileEntityFluidPipeAdded) te;
        if (!world.isRemote) {
            if (pipe.getCover(side) != null) {
                return false;
            }
            ItemStack cover = stack.copy();
            cover.stackSize = 1;
            pipe.setCover(side, cover);
            if (!player.capabilities.isCreativeMode) {
                stack.stackSize--;
                if (stack.stackSize <= 0) {
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                }
            }
        }
        return true;
    }
}
