package ic2.core.item.reactor;

import ic2.api.reactor.IReactor;
import ic2.api.reactor.IReactorComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Iridium neutron reflector, ported from IC2 2.8.222: reflects neutron
 * pulses like the normal reflectors but never wears out.
 */
public class ItemIridiumReflector extends ItemAddedReactorComponent
{
	public ItemIridiumReflector()
	{
		super("itemReactorIridiumReflector", "reactor/iridium_reflector");
		this.setMaxStackSize(1);
	}

	@Override
	public boolean acceptUraniumPulse(IReactor reactor, ItemStack stack, ItemStack pulsingStack,
			int youX, int youY, int pulseX, int pulseY, boolean heatrun)
	{
		if (!heatrun)
		{
			Item item = pulsingStack.getItem();

			if (item instanceof IReactorComponent)
			{
				((IReactorComponent) item).acceptUraniumPulse(reactor, pulsingStack, stack,
						pulseX, pulseY, youX, youY, heatrun);
			}
		}

		return true;
	}

	@Override
	public float influenceExplosion(IReactor reactor, ItemStack stack)
	{
		return -1.0F;
	}
}
