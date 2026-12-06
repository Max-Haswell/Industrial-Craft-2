package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.machine.tileentity.TileEntitySteamRepressurizerAdded;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

/**
 * Steam re-pressurizer block (2.8.222 port), reusing the tank textures
 * like the upstream model does.
 */
public class BlockSteamRepressurizer extends BlockContainer {

    private IIcon sideIcon;
    private IIcon topIcon;
    private IIcon bottomIcon;

    public BlockSteamRepressurizer() {
        super(Material.iron);
        this.setBlockName("steam_repressurizer");
        this.setHardness(2.0F);
        this.setResistance(10.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class, "steam_repressurizer");
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntitySteamRepressurizerAdded();
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        this.sideIcon = register.registerIcon("ic2:blocks/machine/fluid/tank_side");
        this.topIcon = register.registerIcon("ic2:blocks/machine/fluid/tank_top");
        this.bottomIcon = register.registerIcon("ic2:blocks/machine/fluid/tank_bottom");
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side == 1) return this.topIcon;
        if (side == 0) return this.bottomIcon;
        return this.sideIcon;
    }

    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntitySteamRepressurizerAdded) {
            if (!world.isRemote) {
                IC2.platform.launchGui(player, (TileEntitySteamRepressurizerAdded) te);
            }
            return true;
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }
}
