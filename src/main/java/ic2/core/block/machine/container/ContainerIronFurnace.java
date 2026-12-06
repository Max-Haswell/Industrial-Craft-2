package ic2.core.block.machine.container;

import cpw.mods.fml.common.FMLCommonHandler;
import ic2.core.ContainerFullInv;
import ic2.core.block.invslot.InvSlot;
import ic2.core.block.machine.tileentity.TileEntityIronFurnace;
import ic2.core.slot.SlotInvSlot;
import java.util.List;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.MathHelper;

/**
 * Point 36 of the 2.8.222 port: like the vanilla furnace, the iron
 * furnace now awards smelting experience when the player takes items
 * out of the output slot. Identical to the 828 container except for
 * the experience-granting output slot below.
 */
public class ContainerIronFurnace extends ContainerFullInv {

    public ContainerIronFurnace(EntityPlayer player, TileEntityIronFurnace tileEntity) {
        super(player, tileEntity, 166);
        this.addSlotToContainer(new SlotInvSlot(tileEntity.inputSlot, 0, 56, 17));
        this.addSlotToContainer(new SlotInvSlot(tileEntity.fuelSlot, 0, 56, 53));
        this.addSlotToContainer(new SlotExperience(tileEntity.outputSlot, 0, 116, 35));
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> fields = super.getNetworkedFields();
        fields.add("progress");
        fields.add("fuel");
        fields.add("maxFuel");
        return fields;
    }

    /** Output slot that pays out vanilla smelting XP on pickup. */
    public static class SlotExperience extends SlotInvSlot {

        public SlotExperience(InvSlot invSlot, int index, int x, int y) {
            super(invSlot, index, x, y);
        }

        @Override
        public void onPickupFromSlot(EntityPlayer player, ItemStack stack) {
            super.onPickupFromSlot(player, stack);
            if (player == null || stack == null || player.worldObj.isRemote) {
                return;
            }
            FMLCommonHandler.instance().firePlayerSmeltedEvent(player, stack);
            float experience = FurnaceRecipes.smelting().func_151398_b(stack);
            if (experience <= 0.0F) {
                return;
            }
            float total = experience * stack.stackSize;
            int xp = MathHelper.floor_float(total);
            if (xp < MathHelper.ceiling_float_int(total)
                    && (double) player.worldObj.rand.nextFloat() < (double) (total - (float) xp)) {
                ++xp;
            }
            while (xp > 0) {
                int split = EntityXPOrb.getXPSplit(xp);
                xp -= split;
                player.worldObj.spawnEntityInWorld(new EntityXPOrb(player.worldObj,
                        player.posX, player.posY + 0.5D, player.posZ + 0.5D, split));
            }
        }
    }
}
