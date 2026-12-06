package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.storage.tileentity.TileEntityStorageBox;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Standalone storage box block (one instance per tier), similar to
 * IndustrialCraft 2.8.222's storage boxes. Keeps its contents in the dropped
 * stack via {@link TileEntityStorageBox#adjustDrop}.
 */
public class BlockStorageBox extends BlockContainer {

    private final int slots;
    private final int tintColor;
    private final boolean iridium;

    public BlockStorageBox(String name, int slots, int tintColor, boolean iridium,
                           float hardness, float resistance, Material material) {
        super(material);
        this.slots = slots;
        this.tintColor = tintColor;
        this.iridium = iridium;
        this.setBlockName(name);
        this.setHardness(hardness);
        this.setResistance(resistance);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class, name);
    }

    public int getSlots() {
        return this.slots;
    }

    public int getTintColor() {
        return this.tintColor;
    }

    public boolean isIridium() {
        return this.iridium;
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityStorageBox(this.slots);
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        String base = this.iridium ? "storage_box_iridium" : "storage_box";
        this.faceIcon = register.registerIcon("ic2:blocks/storage/" + base + "_face");
        this.sideIcon = register.registerIcon("ic2:blocks/storage/" + base + "_side");
        this.topIcon = register.registerIcon("ic2:blocks/storage/" + base + "_top");
    }

    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        return this.iridium ? 0xFFFFFF : this.tintColor;
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side == 1) return this.topIcon;
        if (side == 3) return this.faceIcon;
        return this.sideIcon;
    }

    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityStorageBox) {
            if (!world.isRemote) {
                IC2.platform.launchGui(player, (TileEntityStorageBox) te);
            }
            return true;
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    public void onBlockPlacedBy(World world, int x, int y, int z,
                                EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityStorageBox && placer instanceof EntityPlayer) {
            ((TileEntityStorageBox) te).onPlaced(stack, (EntityPlayer) placer);
        }
    }

    public ItemStack getPickBlock(net.minecraft.util.MovingObjectPosition target, World world,
                                  int x, int y, int z) {
        ItemStack stack = super.getPickBlock(target, world, x, y, z);
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityStorageBox) {
            return ((TileEntityStorageBox) te).adjustDrop(stack, false);
        }
        return stack;
    }

    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        dropStoredItems(world, x, y, z);
        super.breakBlock(world, x, y, z, block, meta);
    }

    private void dropStoredItems(World world, int x, int y, int z) {
        // Contents stay inside the block's drop (handled by harvestBlock).
    }

    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        ItemStack drop = getFedDrop(world, x, y, z, te);
        if (drop != null) {
            this.dropBlockAsItem(world, x, y, z, drop);
        }
        world.setBlockToAir(x, y, z);
        onBlockHarvested(world, x, y, z, meta, player);
    }

    private ItemStack getFedDrop(World world, int x, int y, int z, TileEntity te) {
        java.util.ArrayList<ItemStack> drops = getDrops(world, x, y, z,
                world.getBlockMetadata(x, y, z), 0);
        if (drops.isEmpty()) return null;
        ItemStack drop = drops.get(0);
        if (te instanceof TileEntityStorageBox) {
            return ((TileEntityStorageBox) te).adjustDrop(drop, false);
        }
        return drop;
    }
}
