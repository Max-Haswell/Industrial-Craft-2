package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.machine.tileentity.TileEntityCreativeGeneratorAdded;
import ic2.core.item.block.ItemBlockAdded;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Creative generator block (point 38 of the 2.8.222 port). No recipe:
 * it is obtained from the creative tab, like upstream. Right-click
 * cycles the output rate.
 */
public class BlockCreativeGeneratorAdded extends BlockContainer {

    public BlockCreativeGeneratorAdded() {
        super(Material.iron);
        this.setBlockName("creative_generator");
        this.setHardness(3.5F);
        this.setResistance(10.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ItemBlockAdded.class, "creative_generator");
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityCreativeGeneratorAdded();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.blockIcon = reg.registerIcon("ic2:generator/blockCreativeGenerator");
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCreativeGeneratorAdded) {
            ((TileEntityCreativeGeneratorAdded) te).cycleOutput(player);
            return true;
        }
        return false;
    }
}
