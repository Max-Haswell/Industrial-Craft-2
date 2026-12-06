package ic2.core.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.machine.tileentity.TileEntityUuAssemblyBenchAdded;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

/** UU assembly bench block (2.8.222 port) with genuine upstream textures. */
public class BlockUuAssemblyBench extends BlockContainer {

    private IIcon sideIcon;
    private IIcon topIcon;
    private IIcon bottomIcon;

    public BlockUuAssemblyBench() {
        super(Material.iron);
        this.setBlockName("uu_assembly_bench");
        this.setHardness(2.0F);
        this.setResistance(10.0F);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerBlock(this, ic2.core.item.block.ItemBlockAdded.class, "uu_assembly_bench");
    }

    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityUuAssemblyBenchAdded();
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        String base = "ic2:blocks/machine/uu/uu_assembly_bench_";
        this.sideIcon = register.registerIcon(base + "side");
        this.topIcon = register.registerIcon(base + "top");
        this.bottomIcon = register.registerIcon(base + "bottom");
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
        if (te instanceof TileEntityUuAssemblyBenchAdded) {
            if (!world.isRemote) {
                IC2.platform.launchGui(player, (TileEntityUuAssemblyBenchAdded) te);
            }
            return true;
        }
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityUuAssemblyBenchAdded && !world.isRemote) {
            TileEntityUuAssemblyBenchAdded bench = (TileEntityUuAssemblyBenchAdded) te;
            ic2.core.block.invslot.InvSlot[] slots = {
                bench.craftingGrid, bench.ingredients, bench.craftingOutput,
                bench.containerOutput, bench.upgradeSlot
            };
            for (ic2.core.block.invslot.InvSlot slot : slots) {
                for (int i = 0; i < slot.size(); i++) {
                    ItemStack stack = slot.get(i);
                    if (stack != null) {
                        ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, stack);
                    }
                }
            }
            ItemStack discharge = bench.dischargeSlot.get();
            if (discharge != null) {
                ic2.core.util.StackUtil.dropAsEntity(world, x, y, z, discharge);
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
