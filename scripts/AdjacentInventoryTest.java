package ic2.core.util;

import com.mojang.authlib.GameProfile;
import ic2.api.Direction;
import ic2.core.block.personal.IPersonalBlock;
import java.util.Arrays;
import java.util.List;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Regression checks for adjacent-inventory fetch and ordering. */
public class AdjacentInventoryTest {
    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    private static class PersonalInventory extends InventoryBasic implements IPersonalBlock {
        PersonalInventory(int size) { super("personal", false, size); }
        public boolean permitsAccess(GameProfile profile) { return true; }
        public GameProfile getOwner() { return null; }
    }
    public static void main(String[] args) {
        Item item = new Item(); // standalone CI does not initialize vanilla Items
        InventoryBasic first = new InventoryBasic("first", false, 1);
        InventoryBasic second = new InventoryBasic("second", false, 1);
        first.setInventorySlotContents(0, new ItemStack(item, 3));
        second.setInventorySlotContents(0, new ItemStack(item, 9));
        StackUtil.AdjacentInv a = new StackUtil.AdjacentInv(first, Direction.YN);
        StackUtil.AdjacentInv b = new StackUtil.AdjacentInv(second, Direction.YP);
        List<StackUtil.AdjacentInv> inventories = Arrays.asList(a, b);
        ItemStack request = new ItemStack(item, 5);
        ItemStack simulated = StackUtil.fetchFromInventories(inventories, request, true);
        require(simulated != null && simulated.stackSize == 5, "simulation overfetched");
        require(request.stackSize == 5 && first.getStackInSlot(0).stackSize == 3
                && second.getStackInSlot(0).stackSize == 9, "simulation changed stacks");
        ItemStack actual = StackUtil.fetchFromInventories(inventories, request, false);
        require(actual != null && actual.stackSize == 5 && request.stackSize == 5, "wrong actual amount");
        require(first.getStackInSlot(0) == null && second.getStackInSlot(0).stackSize == 7, "wrong source consumption");
        request.stackSize = 2;
        second.setInventorySlotContents(0, new ItemStack(item, 9));
        first.setInventorySlotContents(0, new ItemStack(item, 3));
        require(StackUtil.fetchFromInventories(inventories, request, false).stackSize == 2, "first source should satisfy request");
        require(second.getStackInSlot(0).stackSize == 9, "unnecessary second extraction");
        StackUtil.AdjacentInv larger = new StackUtil.AdjacentInv(new InventoryBasic("large", false, 9), Direction.XN);
        StackUtil.AdjacentInv personal = new StackUtil.AdjacentInv(new PersonalInventory(1), Direction.XP);
        require(StackUtil.compareAdjacentInventories(a, a) == 0, "comparator is not reflexive");
        require(StackUtil.compareAdjacentInventories(a, b) == 0, "equal inventories not equal");
        require(StackUtil.compareAdjacentInventories(personal, larger) < 0 && StackUtil.compareAdjacentInventories(larger, personal) > 0, "personal priority incorrect");
        require(StackUtil.compareAdjacentInventories(larger, a) < 0 && StackUtil.compareAdjacentInventories(a, larger) > 0, "size priority incorrect");
        System.out.println("ADJACENT INVENTORY TEST OK");
    }
}
