package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.reactor.tileentity.TileEntityRciAdded;
import ic2.core.block.reactor.tileentity.TileEntityRciLzhAdded;
import ic2.core.block.reactor.tileentity.TileEntityRciRshAdded;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Reactor coolant injector block (2.8.222 port), RSH and LZH variants
 * with genuine upstream textures (back face marked, as in the model).
 */
public class BlockReactorCoolantInjector extends BlockContainer {

    private final boolean lapis;
    private IIcon sidesIcon;
    private IIcon backIcon;

    public BlockReactorCoolantInjector(boolean lapis) {
        super(Material.iron);
        this.lapis = lapis;
        this.setBlockName(lapis ? "rci_lzh" : "rci_rsh");
        this.setHardness(2.0F);
        this.setResistance(10.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class,
                lapis ? "rci_lzh" : "rci_rsh");
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return this.lapis ? new TileEntityRciLzhAdded() : new TileEntityRciRshAdded();
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        String base = "ic2:blocks/machine/misc/" + (this.lapis ? "rci_lzh_" : "rci_rsh_");
        this.sidesIcon = register.registerIcon(base + "sides");
        this.backIcon = register.registerIcon(base + "back");
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        if (side < 2) return this.sidesIcon;
        TileEntity te = world.getTileEntity(x, y, z);
        int facing = te instanceof TileEntityRciAdded
                ? ((TileEntityRciAdded) te).getFacing()
                : 3;
        return side == (facing ^ 1) ? this.backIcon : this.sidesIcon;
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 2 ? this.backIcon : this.sidesIcon;
    }

    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityRciAdded) {
            if (!world.isRemote) {
                IC2.platform.launchGui(player, (TileEntityRciAdded) te);
            }
            return true;
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    public void onBlockPlacedBy(World world, int x, int y, int z,
                                EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityRciAdded) {
            int l = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
            short facing = 2;
            switch (l) {
                case 0: facing = 2; break;
                case 1: facing = 5; break;
                case 2: facing = 3; break;
                case 3: facing = 4; break;
            }
            ((TileEntityRciAdded) te).setFacing(facing);
        }
    }

    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityRciAdded && !world.isRemote) {
            TileEntityRciAdded rci = (TileEntityRciAdded) te;
            ic2.core.block.invslot.InvSlot[] slots = {rci.inputSlot, rci.upgradeSlot};
            for (ic2.core.block.invslot.InvSlot slot : slots) {
                for (int i = 0; i < slot.size(); i++) {
                    ItemStack stack = slot.get(i);
                    if (stack != null) {
                        ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, stack);
                    }
                }
            }
            ItemStack discharge = rci.dischargeSlot.get();
            if (discharge != null) {
                ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, discharge);
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
