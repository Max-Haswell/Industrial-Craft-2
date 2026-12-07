package ic2.core.client.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;

/**
 * Draws the currently bound texture 1:1 over the given rectangle.
 *
 * <p>Added-machine GUI backgrounds are exactly window-sized PNGs copied
 * from the 2.8.222 jar (176x248, 216x166, 338x238, ...), while vanilla
 * 1.7.10's {@code Gui.drawTexturedModalRect} hard-codes a 256x256
 * texture sheet: it stretches such backgrounds and never samples
 * anything past x/y 121/210, which silently ate e.g. the industrial
 * workbench's result and tool slots. Drawing the quad with explicit
 * 0..1 UVs is exact for any texture size. The caller binds the texture
 * and sets the color, exactly as for drawTexturedModalRect.</p>
 */
@SideOnly(Side.CLIENT)
public final class CustomTexture {

    private CustomTexture() {
    }

    public static void draw(int x, int y, int width, int height) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x, y + height, 0.0D, 0.0D, 1.0D);
        tessellator.addVertexWithUV(x + width, y + height, 0.0D, 1.0D, 1.0D);
        tessellator.addVertexWithUV(x + width, y, 0.0D, 1.0D, 0.0D);
        tessellator.addVertexWithUV(x, y, 0.0D, 0.0D, 0.0D);
        tessellator.draw();
    }
}
