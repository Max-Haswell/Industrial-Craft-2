package ic2.core.block.machine.tileentity;

import cpw.mods.fml.common.registry.GameRegistry;
import ic2.core.Ic2Items;
import ic2.core.block.machine.container.ContainerUuAssemblyBench;
import ic2.core.block.machine.gui.GuiUuAssemblyBench;
import ic2.core.upgrade.UpgradableProperty;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * UU assembly bench (2.8.222 port): upstream this tile entity extends
 * the batch crafter and only replaces the recipe lookup with the
 * 41-entry UU-matter pattern table from uu_recipes.ini. Here the
 * "matter" ingredient is the filled UU-matter cell (828 has no loose
 * matter item; its container, the empty cell, is returned through the
 * batch crafter's container output). The bench itself has no crafting
 * recipe in upstream ini files either; see AddedContent.
 */
public class TileEntityUuAssemblyBenchAdded extends TileEntityBatchCrafterAdded {

    // {row0, row1, row2, output} transcribed from 2.8.222 uu_recipes.ini.
    private static final String[][] RECIPES = {
        {" U ", "   ", "   ", "minecraft:log@0*8"},
        {"   ", " U ", "   ", "minecraft:stone*16"},
        {"UU ", "UU ", "U  ", "minecraft:stonebrick@3*48"},
        {"   ", "U  ", "U  ", "minecraft:grass*16"},
        {"   ", "U U", "UUU", "minecraft:mycelium*24"},
        {"   ", " U ", "U U", "minecraft:mossy_cobblestone*16"},
        {"UU ", "U  ", "UU ", "minecraft:clay_ball*48"},
        {" U ", "UU ", "UU ", "minecraft:flint*32"},
        {" U ", "U U", " U ", "minecraft:glass*32"},
        {"U U", "   ", " U ", "minecraft:wool@0*12"},
        {"   ", "  U", " U ", "minecraft:sandstone@0*16"},
        {" U ", "UUU", "U U", "minecraft:dye@2*48"},
        {"U U", "   ", "   ", "minecraft:snow*16"},
        {"   ", "   ", "UUU", "minecraft:snowball*16"},
        {"UU ", "  U", "UU ", "minecraft:dye@3*32"},
        {"U U", " U ", " U ", "minecraft:waterlily*64"},
        {"U U", "U U", "U U", "minecraft:reeds*48"},
        {"U U", "   ", "U U", "ic2:misc_resource#resin*21"},
        {"U  ", "U  ", "U  ", "minecraft:vine*24"},
        {"   ", " U ", " U ", "ic2:misc_resource#water_sheet"},
        {" U ", " U ", " U ", "ic2:misc_resource#lava_sheet"},
        {"U U", "U U", "   ", "minecraft:obsidian*12"},
        {"  U", " U ", "U  ", "minecraft:netherrack*16"},
        {" U ", "U U", "UUU", "minecraft:glowstone_dust*8"},
        {"UUU", "U  ", "UUU", "minecraft:gunpowder*15"},
        {"U  ", "UU ", "U  ", "minecraft:bone*32"},
        {" U ", " U ", "U U", "minecraft:feather*32"},
        {" UU", " UU", " U ", "minecraft:dye@0*48"},
        {"UUU", "U U", " U ", "minecraft:ender_pearl"},
        {"  U", "U  ", "  U", "minecraft:coal*20"},
        {"  U", "U U", "   ", "ic2:dust#copper*10"},
        {"   ", "U U", "  U", "ic2:dust#tin*10"},
        {"U U", " U ", "U U", "ic2:dust#iron*4"},
        {"UUU", "UUU", "U  ", "ic2:dust#lead*14"},
        {" U ", "UUU", " U ", "ic2:dust#gold*4"},
        {" U ", " U ", " UU", "minecraft:dye@4*9"},
        {"   ", " U ", "UUU", "minecraft:redstone*24"},
        {"UUU", "UUU", "UUU", "minecraft:diamond"},
        {"UU ", "U U", " UU", "minecraft:emerald_ore"},
        {"UUU", "UUU", " U ", "minecraft:emerald*2"},
        {"UUU", " U ", "UUU", "ic2:misc_resource#iridium_ore"},
    };

    @Override
    public String getInventoryName() {
        return "tile.uu_assembly_bench.name";
    }

    @Override
    protected ItemStack findTemplateResult() {
        boolean[] filled = new boolean[9];
        for (int i = 0; i < 9; i++) {
            ItemStack ghost = this.craftingGrid.get(i);
            if (ghost != null) {
                if (!isMatter(ghost)) {
                    return null;
                }
                filled[i] = true;
            }
        }
        for (String[] recipe : RECIPES) {
            if (matches(filled, recipe)) {
                return resolveOutput(recipe[3]);
            }
        }
        return null;
    }

    private boolean matches(boolean[] filled, String[] recipe) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                boolean want = recipe[row].charAt(col) == 'U';
                if (filled[row * 3 + col] != want) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isMatter(ItemStack stack) {
        ItemStack matter = Ic2Items.uuMatterCell;
        return matter != null && stack.getItem() == matter.getItem()
                && stack.getItemDamage() == matter.getItemDamage();
    }

    private static ItemStack resolveOutput(String spec) {
        int count = 1;
        int meta = 0;
        String body = spec;
        int star = body.indexOf('*');
        if (star >= 0) {
            count = Integer.parseInt(body.substring(star + 1));
            body = body.substring(0, star);
        }
        int at = body.indexOf('@');
        if (at >= 0) {
            meta = Integer.parseInt(body.substring(at + 1));
            body = body.substring(0, at);
        }
        if (body.startsWith("minecraft:")) {
            Item item = GameRegistry.findItem("minecraft", body.substring("minecraft:".length()));
            return item == null ? null : new ItemStack(item, count, meta);
        }
        ItemStack base = null;
        if (body.equals("ic2:misc_resource#resin")) {
            base = Ic2Items.resin;
        } else if (body.equals("ic2:misc_resource#water_sheet")) {
            // 828 has no water sheet item; the water cell is the match.
            base = Ic2Items.waterCell;
        } else if (body.equals("ic2:misc_resource#lava_sheet")) {
            base = Ic2Items.lavaCell;
        } else if (body.equals("ic2:misc_resource#iridium_ore")) {
            base = Ic2Items.iridiumOre;
        } else if (body.equals("ic2:dust#copper")) {
            base = Ic2Items.copperDust;
        } else if (body.equals("ic2:dust#tin")) {
            base = Ic2Items.tinDust;
        } else if (body.equals("ic2:dust#iron")) {
            base = Ic2Items.ironDust;
        } else if (body.equals("ic2:dust#lead")) {
            base = Ic2Items.leadDust;
        } else if (body.equals("ic2:dust#gold")) {
            base = Ic2Items.goldDust;
        }
        if (base == null) {
            return null;
        }
        ItemStack ret = base.copy();
        ret.stackSize = count;
        return ret;
    }

    @Override
    public Set<UpgradableProperty> getUpgradableProperties() {
        return EnumSet.of(UpgradableProperty.Processing, UpgradableProperty.Transformer,
                UpgradableProperty.EnergyStorage, UpgradableProperty.ItemProducing);
    }

    @Override
    public ContainerUuAssemblyBench getGuiContainer(EntityPlayer player) {
        return new ContainerUuAssemblyBench(player, this);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiUuAssemblyBench(player, this);
    }
}
