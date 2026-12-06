package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.machine.tileentity.TileEntityIndustrialWorkbenchAdded;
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
 * Industrial workbench block (2.8.222 port) with the genuine per-face
 * textures; contents stay in the dropped item via the tile entity.
 */
public class BlockIndustrialWorkbench extends BlockContainer {

    private IIcon frontIcon;
    private IIcon backIcon;
    private IIcon leftIcon;
    private IIcon rightIcon;
    private IIcon topIcon;
    private IIcon bottomIcon;

    public BlockIndustrialWorkbench() {
        super(Material.iron);
        this.setBlockName("industrial_workbench");
        this.setHardness(2.0F);
        this.setResistance(10.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class, "industrial_workbench");
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityIndustrialWorkbenchAdded();
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        String base = "ic2:blocks/machine/misc/industrial_workbench_";
        this.frontIcon = register.registerIcon(base + "front");
        this.backIcon = register.registerIcon(base + "back");
        this.leftIcon = register.registerIcon(base + "left");
        this.rightIcon = register.registerIcon(base + "right");
        this.topIcon = register.registerIcon(base + "top");
        this.bottomIcon = register.registerIcon(base + "bottom");
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        if (side == 1) return this.topIcon;
        if (side == 0) return this.bottomIcon;
        TileEntity te = world.getTileEntity(x, y, z);
        int facing = te instanceof TileEntityIndustrialWorkbenchAdded
                ? ((TileEntityIndustrialWorkbenchAdded) te).getFacing()
                : 3;
        if (side == facing) return this.frontIcon;
        if (side == (facing ^ 1)) return this.backIcon;
        // left/right relative to facing (ForgeDirection rotateY)
        int left = rotateY(facing, false);
        return side == left ? this.leftIcon : this.rightIcon;
    }

    private static int rotateY(int facing, boolean clockwise) {
        switch (facing) {
            case 2: return clockwise ? 5 : 4;
            case 3: return clockwise ? 4 : 5;
            case 4: return clockwise ? 2 : 3;
            case 5: return clockwise ? 3 : 2;
            default: return facing;
        }
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side == 1) return this.topIcon;
        if (side == 0) return this.bottomIcon;
        return side == 3 ? this.frontIcon : this.rightIcon;
    }

    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityIndustrialWorkbenchAdded) {
            if (!world.isRemote) {
                IC2.platform.launchGui(player, (TileEntityIndustrialWorkbenchAdded) te);
            }
            return true;
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    public void onBlockPlacedBy(World world, int x, int y, int z,
                                EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityIndustrialWorkbenchAdded) {
            TileEntityIndustrialWorkbenchAdded bench = (TileEntityIndustrialWorkbenchAdded) te;
            int l = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
            short facing = 2;
            switch (l) {
                case 0: facing = 2; break;
                case 1: facing = 5; break;
                case 2: facing = 3; break;
                case 3: facing = 4; break;
            }
            bench.setFacing(facing);
            if (placer instanceof EntityPlayer) {
                bench.onPlaced(stack, (EntityPlayer) placer);
            }
        }
    }

    public ItemStack getPickBlock(net.minecraft.util.MovingObjectPosition target, World world,
                                  int x, int y, int z) {
        ItemStack stack = super.getPickBlock(target, world, x, y, z);
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityIndustrialWorkbenchAdded) {
            return ((TileEntityIndustrialWorkbenchAdded) te).adjustDrop(stack, false);
        }
        return stack;
    }

    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        java.util.ArrayList<ItemStack> drops = getDrops(world, x, y, z, meta, 0);
        if (!drops.isEmpty()) {
            ItemStack drop = drops.get(0);
            if (te instanceof TileEntityIndustrialWorkbenchAdded) {
                drop = ((TileEntityIndustrialWorkbenchAdded) te).adjustDrop(drop, false);
            }
            this.dropBlockAsItem(world, x, y, z, drop);
        }
        world.setBlockToAir(x, y, z);
        onBlockHarvested(world, x, y, z, meta, player);
    }
}
