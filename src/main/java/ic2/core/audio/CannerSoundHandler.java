package ic2.core.audio;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import ic2.core.IC2;
import ic2.core.block.machine.tileentity.TileEntityCanner;
import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Operation sounds for the fluid canner (queue point 40), whose start /
 * reverse recordings ({@code Machines/CannerOp.ogg},
 * {@code Machines/CannerReverseOp.ogg}) only exist since 2.8.222.
 *
 * <p>Upstream 2.2.828's {@code TileEntityCanner} already has the
 * {@code getStartSoundFile()} hook but returns {@code null} (the canner
 * is silent), and the class lives in the upstream overlay: its instances
 * are created directly by {@code BlockMachine}, so neither a subclass
 * nor a tile-entity registry swap can reach placed machines. This
 * client-side handler therefore watches the canners the player can
 * actually hear for inactive-&gt;active transitions and plays the start
 * sound of the current mode: bottling / enriching / solid bottling play
 * {@code CannerOp}, draining a container back into the tank
 * ({@code EmptyLiquid}, the reverse operation) plays
 * {@code CannerReverseOp}. The first sighting of a canner (chunk load)
 * only records its state, so loading a world does not spam sounds.
 * Client only; registered from {@code IC2.load} on the client side.</p>
 */
public class CannerSoundHandler {

    private final Map<TileEntity, Boolean> wasActive = new WeakHashMap<TileEntity, Boolean>();
    private int ticker;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        // A start sound tolerates a few ticks of latency; scanning the
        // loaded tile entities every tick is wasted work on big packs.
        if (++this.ticker % 4 != 0) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.isGamePaused()) {
            return;
        }
        for (Object obj : mc.theWorld.loadedTileEntityList) {
            if (!(obj instanceof TileEntityCanner)) {
                continue;
            }
            TileEntityCanner canner = (TileEntityCanner) obj;
            boolean active = canner.getActive();
            Boolean previous = this.wasActive.put(canner, active);
            if (previous == null || !active || previous.booleanValue()) {
                continue;
            }
            String sound = canner.getMode() == TileEntityCanner.Mode.EmptyLiquid
                    ? "Machines/CannerReverseOp.ogg"
                    : "Machines/CannerOp.ogg";
            IC2.audioManager.playOnce(canner, PositionSpec.Center, sound, true,
                    IC2.audioManager.getDefaultVolume());
        }
    }
}
