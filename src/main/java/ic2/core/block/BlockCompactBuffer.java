package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.machine.tileentity.TileEntityCompactBuffer;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Standalone compact item buffer block (2.8.222 item_buffer_2 port) with
 * the genuine single-texture cube look.
 */
public class BlockCompactBuffer extends BlockContainer {

    public BlockCompactBuffer() {
        super(Material.iron);
        this.setBlockName("item_buffer_2");
        this.setHardness(1.0F);
        this.setResistance(15.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class, "item_buffer_2");
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityCompactBuffer();
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        this.blockIcon = register.registerIcon("ic2:machine/misc/item_buffer_2");
    }

    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCompactBuffer) {
            if (!world.isRemote) {
                IC2.platform.launchGui(player, (TileEntityCompactBuffer) te);
            }
            return true;
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        // Server-only spill: dropAsEntity on the client spawns ghost
        // items (same defect as BlockElectrolyzer, audit round 5).
        if (te instanceof TileEntityCompactBuffer && !world.isRemote) {
            ic2.core.block.invslot.InvSlot[] slots = {
                ((TileEntityCompactBuffer) te).buffer,
                ((TileEntityCompactBuffer) te).upgradeSlot
            };
            for (ic2.core.block.invslot.InvSlot slot : slots) {
                for (int i = 0; i < slot.size(); i++) {
                    net.minecraft.item.ItemStack stack = slot.get(i);
                    if (stack != null) {
                        ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, stack);
                    }
                }
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
