package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.personal.TileEntityTradingTerminalAdded;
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

/** Trading terminal block (2.8.222 port) with genuine upstream textures. */
public class BlockTradingTerminal extends BlockContainer {

    private IIcon frontIcon;
    private IIcon sideIcon;
    private IIcon topIcon;
    private IIcon bottomIcon;

    public BlockTradingTerminal() {
        super(Material.iron);
        this.setBlockName("trading_terminal");
        this.setHardness(1.5F);
        this.setResistance(10.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class, "trading_terminal");
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityTradingTerminalAdded();
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        String base = "ic2:blocks/personal/trading_terminal_";
        this.frontIcon = register.registerIcon(base + "front");
        this.sideIcon = register.registerIcon(base + "leftrightback");
        this.topIcon = register.registerIcon(base + "top");
        this.bottomIcon = register.registerIcon(base + "bottom");
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        if (side == 1) return this.topIcon;
        if (side == 0) return this.bottomIcon;
        TileEntity te = world.getTileEntity(x, y, z);
        int facing = te instanceof TileEntityTradingTerminalAdded
                ? ((TileEntityTradingTerminalAdded) te).getFacing()
                : 3;
        return side == facing ? this.frontIcon : this.sideIcon;
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side == 1) return this.topIcon;
        if (side == 0) return this.bottomIcon;
        return side == 3 ? this.frontIcon : this.sideIcon;
    }

    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTradingTerminalAdded) {
            if (!world.isRemote) {
                IC2.platform.launchGui(player, (TileEntityTradingTerminalAdded) te);
            }
            return true;
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    public void onBlockPlacedBy(World world, int x, int y, int z,
                                EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTradingTerminalAdded) {
            int l = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
            short facing = 2;
            switch (l) {
                case 0: facing = 2; break;
                case 1: facing = 5; break;
                case 2: facing = 3; break;
                case 3: facing = 4; break;
            }
            ((TileEntityTradingTerminalAdded) te).setFacing(facing);
        }
    }

    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTradingTerminalAdded && !world.isRemote) {
            ItemStack stack = ((TileEntityTradingTerminalAdded) te).rangeUpgrade.get();
            if (stack != null) {
                ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, stack);
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
