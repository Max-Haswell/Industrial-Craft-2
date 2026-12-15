import ic2.core.block.personal.TradeInventoryPayment;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Regression tests for split-stack payments and tag-sensitive matching. */
public class TradeInventoryPaymentTest {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        InventoryBasic inv = new InventoryBasic("payment", false, 4);
        ItemStack wanted = new ItemStack(Items.iron_ingot, 5);
        inv.setInventorySlotContents(0, new ItemStack(Items.iron_ingot, 2));
        inv.setInventorySlotContents(1, new ItemStack(Items.iron_ingot, 4));
        require(TradeInventoryPayment.consume(inv, 4, wanted, true), "simulation should succeed");
        require(inv.getStackInSlot(0).stackSize == 2 && inv.getStackInSlot(1).stackSize == 4, "simulation mutated inventory");
        require(TradeInventoryPayment.consume(inv, 4, wanted, false), "payment should succeed");
        require(inv.getStackInSlot(0) == null && inv.getStackInSlot(1).stackSize == 1, "did not consume exactly five");
        require(!TradeInventoryPayment.consume(inv, 4, wanted, false), "insufficient payment accepted");
        require(inv.getStackInSlot(1).stackSize == 1, "failed payment changed inventory");
        inv.setInventorySlotContents(2, new ItemStack(Items.iron_ingot, 10));
        require(!TradeInventoryPayment.consume(inv, 2, wanted, true), "used a slot beyond the allowed range");
        ItemStack tagged = new ItemStack(Items.iron_ingot, 5);
        tagged.stackTagCompound = new NBTTagCompound();
        tagged.stackTagCompound.setString("owner", "test");
        require(!TradeInventoryPayment.consume(inv, 4, tagged, false), "accepted wrong NBT");
        require(!TradeInventoryPayment.consume(inv, 4, new ItemStack(Items.iron_ingot, 0), false), "accepted empty demand");
        System.out.println("TRADE PAYMENT TEST OK");
    }
}
