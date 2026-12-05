package ic2.core.item.reactor;

import ic2.api.reactor.IReactor;
import ic2.api.reactor.IReactorComponent;
import ic2.core.item.ItemAdded;
import net.minecraft.item.ItemStack;

/**
 * Base for reactor components added by this build (content ported from
 * IC2 2.8.222): no heat storage by default, exactly like the upstream
 * reactor component classes.
 */
public abstract class ItemAddedReactorComponent extends ItemAdded implements IReactorComponent
{
	public ItemAddedReactorComponent(String name, String iconPath)
	{
		super(name, iconPath);
	}

	@Override
	public void processChamber(IReactor reactor, ItemStack stack, int x, int y, boolean heatrun)
	{
	}

	@Override
	public boolean acceptUraniumPulse(IReactor reactor, ItemStack stack, ItemStack pulsingStack,
			int youX, int youY, int pulseX, int pulseY, boolean heatrun)
	{
		return false;
	}

	@Override
	public boolean canStoreHeat(IReactor reactor, ItemStack stack, int x, int y)
	{
		return false;
	}

	@Override
	public int getMaxHeat(IReactor reactor, ItemStack stack, int x, int y)
	{
		return 0;
	}

	@Override
	public int getCurrentHeat(IReactor reactor, ItemStack stack, int x, int y)
	{
		return 0;
	}

	@Override
	public int alterHeat(IReactor reactor, ItemStack stack, int x, int y, int heat)
	{
		return heat;
	}

	@Override
	public float influenceExplosion(IReactor reactor, ItemStack stack)
	{
		return 0.0F;
	}
}
