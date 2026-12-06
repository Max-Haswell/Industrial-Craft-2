package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.steam.tileentity.TileEntityCokeKilnGrateAdded;
import ic2.core.block.steam.tileentity.TileEntityCokeKilnHatchAdded;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Coke kiln hatch / grate blocks (2.8.222 port): single-texture cubes
 * with their own tile entities and simple GUIs.
 */
public class BlockCokeKilnPart extends BlockContainer {

    private final boolean grate;

    public BlockCokeKilnPart(boolean grate) {
        super(Material.rock);
        this.grate = grate;
        String name = grate ? "coke_kiln_grate" : "coke_kiln_hatch";
        this.setBlockName(name);
        this.setHardness(2.0F);
        this.setResistance(10.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class, name);
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return this.grate ? new TileEntityCokeKilnGrateAdded() : new TileEntityCokeKilnHatchAdded();
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        this.blockIcon = register.registerIcon(
                "ic2:blocks/steam/" + (this.grate ? "coke_kiln_grate" : "coke_kiln_hatch"));
    }

    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof ic2.core.IHasGui) {
            if (!world.isRemote) {
                IC2.platform.launchGui(player, (ic2.core.IHasGui) te);
            }
            return true;
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCokeKilnHatchAdded) {
            ItemStack stack = ((TileEntityCokeKilnHatchAdded) te).inventory.get();
            if (stack != null && !world.isRemote) {
                ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, stack);
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
