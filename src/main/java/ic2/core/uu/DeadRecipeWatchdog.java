package ic2.core.uu;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;

import ic2.core.IC2;
import ic2.core.util.LogCategory;

// Catches dead crafting recipes (result stack whose item does not exist in
// this pack) at the moment another mod or a script registers them, and logs
// the calling code, so the registrar can be identified instead of just
// sweeping up its garbage at post-init. Installed from IC2's pre-init by
// swapping CraftingManager's recipe list for an ArrayList subclass; every
// later add() is inspected. Registration itself is never blocked - the
// recipes are still removed by IC2.removeDeadCraftingRecipes().
public final class DeadRecipeWatchdog
{
	private static boolean installed;
	private static final Set<String> reportedCallers = new HashSet<>();

	private DeadRecipeWatchdog()
	{
	}

	public static void install()
	{
		if (installed)
		{
			return;
		}

		installed = true;
		try
		{
			CraftingManager manager = CraftingManager.getInstance();
			List live = manager.getRecipeList();
			Field listField = null;
			for (Field field : CraftingManager.class.getDeclaredFields())
			{
				if (List.class.isAssignableFrom(field.getType()))
				{
					field.setAccessible(true);
					if (field.get(manager) == live)
					{
						listField = field;
						break;
					}
				}
			}

			if (listField == null)
			{
				IC2.log.debug(LogCategory.Uu, "Dead recipe watchdog not installed: recipe list field not found.");
				return;
			}

			listField.set(manager, new WatchedList(live));
			IC2.log.debug(LogCategory.Uu, "Dead recipe watchdog installed.");
		}
		catch (Throwable t)
		{
			// Never break loading because of a diagnostic.
			IC2.log.debug(LogCategory.Uu, "Dead recipe watchdog not installed: %s", t);
		}
	}

	private static void checkRecipe(Object obj)
	{
		if (!(obj instanceof IRecipe))
		{
			return;
		}

		ItemStack output;
		try
		{
			output = ((IRecipe) obj).getRecipeOutput();
		}
		catch (Throwable t)
		{
			return;
		}

		// Null output stacks belong to dynamic recipes (fireworks, armour
		// dyeing, ...) and are legal; only a non-null stack with a missing
		// item is dead on arrival.
		if (output == null || output.getItem() != null)
		{
			return;
		}

		String caller = callerSignature();
		synchronized (reportedCallers)
		{
			if (!reportedCallers.add(caller))
			{
				return;
			}
		}

		IC2.log.warn(LogCategory.Uu, "Dead crafting recipe with a missing output item was just registered from %s. It can never craft anything and will be removed during post-init; fix or remove that registration to get rid of this warning.", caller);
	}

	private static String callerSignature()
	{
		StringBuilder ret = new StringBuilder();
		for (StackTraceElement frame : Thread.currentThread().getStackTrace())
		{
			String className = frame.getClassName();
			if (className.startsWith("java.") || className.startsWith("jdk.") || className.startsWith("sun.")
					|| className.startsWith("ic2.core.uu.DeadRecipeWatchdog")
					|| className.equals("net.minecraft.item.crafting.CraftingManager")
					|| className.equals("cpw.mods.fml.common.registry.GameRegistry"))
			{
				continue;
			}

			if (ret.length() > 0)
			{
				ret.append(" <- ");
			}

			ret.append(className).append('.').append(frame.getMethodName()).append('(').append(frame.getFileName()).append(':').append(frame.getLineNumber()).append(')');
			if (ret.toString().split(" <- ").length >= 3)
			{
				break;
			}
		}

		return ret.length() == 0 ? "unknown caller" : ret.toString();
	}

	private static final class WatchedList extends ArrayList
	{
		private static final long serialVersionUID = 1L;

		WatchedList(Collection contents)
		{
			// ArrayList(Collection) copies without calling add(), so recipes
			// registered before the watchdog existed are not reported.
			super(contents);
		}

		@Override
		public boolean add(Object obj)
		{
			checkRecipe(obj);
			return super.add(obj);
		}

		@Override
		public void add(int index, Object obj)
		{
			checkRecipe(obj);
			super.add(index, obj);
		}

		@Override
		public boolean addAll(Collection collection)
		{
			for (Object obj : collection)
			{
				checkRecipe(obj);
			}

			return super.addAll(collection);
		}
	}
}
