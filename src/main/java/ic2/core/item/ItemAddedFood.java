package ic2.core.item;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

/** Food item added by this build (same registration scheme as ItemAdded). */
public class ItemAddedFood extends ItemFood {

    private final String addedName;
    private final String iconPath;

    public ItemAddedFood(String name, String iconPath, int hunger, float saturation) {
        super(hunger, saturation, false);
        this.addedName = name;
        this.iconPath = iconPath;
        this.setUnlocalizedName(name);
        this.setCreativeTab(IC2.tabIC2);
        GameRegistry.registerItem(this, name);
    }

    @Override
    public String getUnlocalizedName() {
        return "ic2." + this.addedName;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return this.getUnlocalizedName();
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return StatCollector.translateToLocal(this.getUnlocalizedName(stack));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        this.itemIcon = reg.registerIcon("ic2:" + this.iconPath);
    }
}
