package ic2.core.block.personal;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.api.network.INetworkClientTileEntityEventListener;
import ic2.core.IHasGui;
import ic2.core.block.TileEntityInventory;
import ic2.core.block.invslot.InvSlotUpgrade;
import ic2.core.block.personal.container.ContainerTradingTerminal;
import ic2.core.block.personal.gui.GuiTradingTerminal;
import ic2.core.upgrade.IUpgradableBlock;
import ic2.core.upgrade.UpgradableProperty;
import ic2.core.util.StackUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Trading terminal (2.8.222 port): lists the Trade-O-Mats within range
 * (16 blocks, extended by the range upgrade slot's augmentation) and
 * trades with them directly from the player's inventory, mirroring the
 * Trade-O-Mat's own exchange logic against its adjacent supply
 * inventories. The 2.8.222 original has no crafting recipe in its ini
 * files; the recipe used here is an addition of this port.
 */
public class TileEntityTradingTerminalAdded extends TileEntityInventory
        implements IHasGui, IUpgradableBlock, INetworkClientTileEntityEventListener {

    public static final int BASE_RANGE = 16;

    public final InvSlotUpgrade rangeUpgrade = new InvSlotUpgrade(this, "range", 1, 1);
    public int range = BASE_RANGE;

    public TileEntityTradingTerminalAdded() {
        this.rangeUpgrade.setStackSizeLimit(16);
    }

    @Override
    public String getInventoryName() {
        return "ic2.trading_terminal";
    }

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        int newRange = BASE_RANGE + this.rangeUpgrade.augmentation;
        if (newRange != this.range) {
            this.range = newRange;
        }
    }

    /** Nearby Trade-O-Mats in a deterministic (distance, position) order. */
    public static List<TileEntityTradeOMat> findTraders(World world, int x, int y, int z, int range) {
        List<TileEntityTradeOMat> ret = new ArrayList<TileEntityTradeOMat>();
        if (world == null) {
            return ret;
        }
        double rangeSq = (double) range * range;
        // Scan only the chunks the range actually covers instead of the
        // whole world's loaded tile entity list: on a busy server the
        // flat scan is O(every tile entity in the world) per call.
        int minCX = (x - range) >> 4;
        int maxCX = (x + range) >> 4;
        int minCZ = (z - range) >> 4;
        int maxCZ = (z + range) >> 4;
        for (int cx = minCX; cx <= maxCX; cx++) {
            for (int cz = minCZ; cz <= maxCZ; cz++) {
                if (!world.getChunkProvider().chunkExists(cx, cz)) {
                    continue;
                }
                for (Object obj : world.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values()) {
                    if (obj instanceof TileEntityTradeOMat) {
                        TileEntityTradeOMat trader = (TileEntityTradeOMat) obj;
                        double dx = trader.xCoord - x;
                        double dy = trader.yCoord - y;
                        double dz = trader.zCoord - z;
                        if (dx * dx + dy * dy + dz * dz <= rangeSq) {
                            ret.add(trader);
                        }
                    }
                }
            }
        }
        final int fx = x;
        final int fy = y;
        final int fz = z;
        Collections.sort(ret, new Comparator<TileEntityTradeOMat>() {
            public int compare(TileEntityTradeOMat a, TileEntityTradeOMat b) {
                double da = distSq(a, fx, fy, fz);
                double db = distSq(b, fx, fy, fz);
                if (da != db) return da < db ? -1 : 1;
                if (a.xCoord != b.xCoord) return a.xCoord - b.xCoord;
                if (a.yCoord != b.yCoord) return a.yCoord - b.yCoord;
                return a.zCoord - b.zCoord;
            }
        });
        return ret;
    }

    private static double distSq(TileEntity te, int x, int y, int z) {
        double dx = te.xCoord - x;
        double dy = te.yCoord - y;
        double dz = te.zCoord - z;
        return dx * dx + dy * dy + dz * dz;
    }

    public List<TileEntityTradeOMat> getNearbyTraders() {
        return findTraders(this.worldObj, this.xCoord, this.yCoord, this.zCoord, this.range);
    }

    public void onNetworkEvent(EntityPlayer player, int event) {
        if (event < 1) {
            return;
        }
        // The event is client-triggered: make sure the player really stands
        // at this terminal (same usability range as a vanilla container),
        // or a forged packet could trade from anywhere in the world.
        if (player.worldObj != this.worldObj
                || player.getDistanceSq(this.xCoord + 0.5, this.yCoord + 0.5, this.zCoord + 0.5) > 64.0) {
            return;
        }
        List<TileEntityTradeOMat> traders = getNearbyTraders();
        int index = event - 1;
        if (index >= traders.size()) {
            return;
        }
        doTrade(player, traders.get(index));
    }

    /** Mirrors TileEntityTradeOMat.trade() with the player as the counterparty. */
    private void doTrade(EntityPlayer player, TileEntityTradeOMat trader) {
        ItemStack demand = trader.demandSlot.get();
        ItemStack offer = trader.offerSlot.get();
        if (demand == null || offer == null || demand.stackSize <= 0 || offer.stackSize <= 0) {
            return;
        }
        // Check and consume the same item, metadata, NBT and full quantity.
        // Only main inventory slots are eligible, not armor slots.
        ItemStack demandCopy = demand.copy();
        int paymentSlots = player.inventory.mainInventory.length;
        if (!TradeInventoryPayment.consume(player.inventory, paymentSlots, demandCopy, true)) {
            return;
        }
        ItemStack fetched = null;
        if (!trader.infinite) {
            fetched = StackUtil.fetch(trader, offer.copy(), true);
            if (fetched == null || fetched.stackSize != offer.stackSize) {
                return;
            }
            int distributed = StackUtil.distribute(trader, demandCopy.copy(), true);
            if (distributed != demandCopy.stackSize) {
                return;
            }
            fetched = StackUtil.fetch(trader, offer.copy(), false);
            if (fetched == null || fetched.stackSize != offer.stackSize) {
                return;
            }
        }
        if (!TradeInventoryPayment.consume(player.inventory, paymentSlots, demandCopy, false)) {
            // An adjacent inventory may have changed player inventory as a
            // side effect of extraction. Do not deliver a free offer.
            if (fetched != null) {
                int restored = StackUtil.distribute(trader, fetched.copy(), false);
                if (restored < fetched.stackSize) {
                    fetched.stackSize -= restored;
                    player.dropPlayerItemWithRandomChoice(fetched, false);
                }
            }
            return;
        }
        if (!trader.infinite) {
            StackUtil.distribute(trader, demandCopy.copy(), false);
            trader.stock -= offer.stackSize;
        }
        ItemStack give = trader.infinite ? offer.copy() : fetched;
        if (!player.inventory.addItemStackToInventory(give)) {
            player.dropPlayerItemWithRandomChoice(give, false);
        }
        trader.totalTradeCount++;
        trader.markDirty();
        player.inventory.markDirty();
    }

    // IUpgradableBlock (passive)
    public double getEnergy() {
        return 0.0;
    }

    public boolean useEnergy(double amount) {
        return false;
    }

    public Set<UpgradableProperty> getUpgradableProperties() {
        // 2.8.222 uses RemotelyAccessible here; 828's closest property
        // for a passive range-upgrade slot is Augmentable.
        return EnumSet.of(UpgradableProperty.Augmentable);
    }

    public ContainerTradingTerminal getGuiContainer(EntityPlayer player) {
        return new ContainerTradingTerminal(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiTradingTerminal(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
