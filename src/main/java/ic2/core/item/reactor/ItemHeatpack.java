package ic2.core.item.reactor;

import ic2.api.reactor.IReactor;
import ic2.api.reactor.IReactorComponent;
import net.minecraft.item.ItemStack;

/**
 * Heating cell ("heatpack"), ported from IC2 2.8.222: on every reactor
 * heat pass it pushes heat into the neighbouring components that can
 * store it, up to 1000 heat per stacked cell, as long as the reactor
 * hull itself is below that threshold (upstream semantics).
 */
public class ItemHeatpack extends ItemAddedReactorComponent
{
	private static final int MAX_PER = 1000;
	private static final int HEAT_PER = 1;

	public ItemHeatpack()
	{
		super("itemReactorHeatpack", "reactor/heatpack");
	}

	@Override
	public void processChamber(IReactor reactor, ItemStack stack, int x, int y, boolean heatrun)
	{
		if (heatrun)
		{
			int size = stack.stackSize;
			this.heat(reactor, size, x + 1, y);
			this.heat(reactor, size, x - 1, y);
			this.heat(reactor, size, x, y + 1);
			this.heat(reactor, size, x, y - 1);
		}
	}

	private void heat(IReactor reactor, int size, int x, int y)
	{
		int max = MAX_PER * size;

		if (reactor.getHeat() >= max)
		{
			return;
		}

		ItemStack compStack = reactor.getItemAt(x, y);

		if (compStack == null || !(compStack.getItem() instanceof IReactorComponent))
		{
			return;
		}

		IReactorComponent comp = (IReactorComponent) compStack.getItem();

		if (!comp.canStoreHeat(reactor, compStack, x, y))
		{
			return;
		}

		int amount = HEAT_PER * size;
		int current = comp.getCurrentHeat(reactor, compStack, x, y);

		if (amount > max - current)
		{
			amount = max - current;
		}

		if (amount > 0)
		{
			comp.alterHeat(reactor, compStack, x, y, amount);
		}
	}

	@Override
	public float influenceExplosion(IReactor reactor, ItemStack stack)
	{
		return stack.stackSize / 10.0F;
	}
}
