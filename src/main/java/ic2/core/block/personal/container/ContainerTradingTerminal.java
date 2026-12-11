package ic2.core.block.personal.container;

import ic2.core.ContainerBase;
import ic2.core.block.personal.TileEntityTradeOMat;
import ic2.core.block.personal.TileEntityTradingTerminalAdded;
import ic2.core.slot.SlotInvSlot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/**
 * Trading terminal container: range upgrade slot + player inventory
 * and a synced, flat description of nearby traders' offers (stack
 * copies plus flat ints, all network primitives).
 */
public class ContainerTradingTerminal extends ContainerBase<TileEntityTradingTerminalAdded> {

    public final TileEntityTradingTerminalAdded base;
    public final EntityPlayer player;
    private int refreshTicker;

    // Network-synced (primitives and ItemStacks are supported).
    public int range;
    public int traderCount;
    public int tradeCount0, tradeCount1, tradeCount2, tradeCount3;
    public int tradeCount4, tradeCount5, tradeCount6, tradeCount7;
    public int traderX0, traderX1, traderX2, traderX3, traderX4, traderX5, traderX6, traderX7;
    public int traderY0, traderY1, traderY2, traderY3, traderY4, traderY5, traderY6, traderY7;
    public int traderZ0, traderZ1, traderZ2, traderZ3, traderZ4, traderZ5, traderZ6, traderZ7;
    public ItemStack demand0, demand1, demand2, demand3, demand4, demand5, demand6, demand7;
    public ItemStack offer0, offer1, offer2, offer3, offer4, offer5, offer6, offer7;

    public ContainerTradingTerminal(EntityPlayer player, TileEntityTradingTerminalAdded base) {
        super(base);
        this.base = base;
        this.player = player;
        this.addSlotToContainer(new SlotInvSlot(base.rangeUpgrade, 0, 44, 57));
        this.addPlayerInventorySlots(player, 224);
        if (!player.worldObj.isRemote) {
            refreshTraders();
        }
    }

    @Override
    public void detectAndSendChanges() {
        // The trader list used to be a one-time snapshot from when the
        // GUI opened: offers changed, traders added/removed and trades
        // already made stayed invisible until reopening, while the
        // server executes trades against a freshly scanned list.
        // Refresh server-side once a second; the networked fields
        // below carry the diffs to the client.
        if (!this.player.worldObj.isRemote && ++this.refreshTicker % 20 == 0) {
            refreshTraders();
        }
        super.detectAndSendChanges();
    }

    public void refreshTraders() {
        List<TileEntityTradeOMat> traders = this.base.getNearbyTraders();
        this.range = this.base.range;
        this.traderCount = Math.min(8, traders.size());
        for (int i = 0; i < 8; i++) {
            ItemStack demand = null;
            ItemStack offer = null;
            int count = 0;
            int x = 0, y = 0, z = 0;
            if (i < traders.size()) {
                TileEntityTradeOMat trader = traders.get(i);
                demand = trader.demandSlot.get();
                offer = trader.offerSlot.get();
                count = trader.totalTradeCount;
                x = trader.xCoord;
                y = trader.yCoord;
                z = trader.zCoord;
            }
            setRow(i, demand, offer, count, x, y, z);
        }
    }

    private void setRow(int i, ItemStack demand, ItemStack offer, int count, int x, int y, int z) {
        switch (i) {
            case 0: demand0 = demand; offer0 = offer; tradeCount0 = count; traderX0 = x; traderY0 = y; traderZ0 = z; break;
            case 1: demand1 = demand; offer1 = offer; tradeCount1 = count; traderX1 = x; traderY1 = y; traderZ1 = z; break;
            case 2: demand2 = demand; offer2 = offer; tradeCount2 = count; traderX2 = x; traderY2 = y; traderZ2 = z; break;
            case 3: demand3 = demand; offer3 = offer; tradeCount3 = count; traderX3 = x; traderY3 = y; traderZ3 = z; break;
            case 4: demand4 = demand; offer4 = offer; tradeCount4 = count; traderX4 = x; traderY4 = y; traderZ4 = z; break;
            case 5: demand5 = demand; offer5 = offer; tradeCount5 = count; traderX5 = x; traderY5 = y; traderZ5 = z; break;
            case 6: demand6 = demand; offer6 = offer; tradeCount6 = count; traderX6 = x; traderY6 = y; traderZ6 = z; break;
            case 7: demand7 = demand; offer7 = offer; tradeCount7 = count; traderX7 = x; traderY7 = y; traderZ7 = z; break;
        }
    }

    public ItemStack getDemand(int i) {
        switch (i) {
            case 0: return demand0; case 1: return demand1; case 2: return demand2; case 3: return demand3;
            case 4: return demand4; case 5: return demand5; case 6: return demand6; case 7: return demand7;
            default: return null;
        }
    }

    public ItemStack getOffer(int i) {
        switch (i) {
            case 0: return offer0; case 1: return offer1; case 2: return offer2; case 3: return offer3;
            case 4: return offer4; case 5: return offer5; case 6: return offer6; case 7: return offer7;
            default: return null;
        }
    }

    public int getTradeCount(int i) {
        switch (i) {
            case 0: return tradeCount0; case 1: return tradeCount1; case 2: return tradeCount2; case 3: return tradeCount3;
            case 4: return tradeCount4; case 5: return tradeCount5; case 6: return tradeCount6; case 7: return tradeCount7;
            default: return 0;
        }
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = new ArrayList<String>();
        ret.addAll(Arrays.asList(
                "range", "traderCount",
                "tradeCount0", "tradeCount1", "tradeCount2", "tradeCount3",
                "tradeCount4", "tradeCount5", "tradeCount6", "tradeCount7",
                "traderX0", "traderX1", "traderX2", "traderX3", "traderX4", "traderX5", "traderX6", "traderX7",
                "traderY0", "traderY1", "traderY2", "traderY3", "traderY4", "traderY5", "traderY6", "traderY7",
                "traderZ0", "traderZ1", "traderZ2", "traderZ3", "traderZ4", "traderZ5", "traderZ6", "traderZ7",
                "demand0", "demand1", "demand2", "demand3", "demand4", "demand5", "demand6", "demand7",
                "offer0", "offer1", "offer2", "offer3", "offer4", "offer5", "offer6", "offer7"));
        ret.addAll(super.getNetworkedFields());
        return ret;
    }
}
