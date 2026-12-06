package com.gamerforea.ic2.config;

import cpw.mods.fml.common.registry.FMLControlledNamespacedRegistry;
import cpw.mods.fml.common.registry.GameData;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;

/**
 * Client flavour of EventHelper's {@code ItemBlockList}: same config format
 * ({@code modid:name@meta} entries, {@code @meta} omitted means all metas)
 * and same lookup semantics, but self-contained so the client jar does not
 * need EventHelper. The server flavour keeps using EventHelper's own
 * {@code ItemBlockList} type in its annotated {@code EventConfig}.
 */
public final class ItemBlockList
{
	private static final Logger LOGGER = LogManager.getLogger("IC2");
	private static final String[] DEFAULT_VALUES = { "minecraft:bedrock", "modid:block_name@meta" };
	private static final char SEPARATOR = '@';
	private static final int ALL_META = -1;

	private final Set<String> rawSet = new HashSet<>();
	private final Map<Item, Set<Integer>> items = new HashMap<>();
	private final Map<Block, Set<Integer>> blocks = new HashMap<>();
	private boolean loaded = true;

	public ItemBlockList()
	{
		this(false);
	}

	public ItemBlockList(boolean initWithDefaultValues)
	{
		if (initWithDefaultValues)
			this.addRaw(Arrays.asList(DEFAULT_VALUES));
	}

	public void clear()
	{
		this.loaded = true;
		this.items.clear();
		this.blocks.clear();
		this.rawSet.clear();
	}

	public Set<String> getRaw()
	{
		return Collections.unmodifiableSet(this.rawSet);
	}

	public void addRaw(@Nonnull Collection<String> strings)
	{
		this.loaded = false;
		this.items.clear();
		this.blocks.clear();
		this.rawSet.addAll(strings);
	}

	public boolean isEmpty()
	{
		return this.items.isEmpty() && this.blocks.isEmpty();
	}

	public boolean contains(@Nullable ItemStack stack)
	{
		return stack != null && this.contains(stack.getItem(), stack.getItemDamage());
	}

	public boolean contains(@Nonnull Item item, int meta)
	{
		this.load();
		return item instanceof ItemBlock && this.contains(((ItemBlock) item).field_150939_a, meta) || contains(this.items, item, meta);
	}

	public boolean contains(@Nonnull Block block, int meta)
	{
		this.load();
		return contains(this.blocks, block, meta);
	}

	private void load()
	{
		if (!this.loaded)
		{
			this.loaded = true;

			FMLControlledNamespacedRegistry<Item> itemRegistry = GameData.getItemRegistry();
			FMLControlledNamespacedRegistry<Block> blockRegistry = GameData.getBlockRegistry();

			for (String s : this.rawSet)
			{
				s = s.trim();
				if (!s.isEmpty())
				{
					String[] parts = StringUtils.split(s, SEPARATOR);
					if (parts != null && parts.length > 0)
					{
						String name = parts[0];
						int meta = parts.length > 1 ? safeParseInt(parts[1]) : ALL_META;
						Item item = itemRegistry.getObject(name);
						if (item != null)
							put(this.items, item, meta);
						Block block = blockRegistry.getObject(name);
						if (block != null && block != Blocks.air)
							put(this.blocks, block, meta);

						if (item == null && (block == null || block == Blocks.air))
							LOGGER.warn("Item/block {} not found", name);
					}
				}
			}
		}
	}

	private static <K> boolean put(Map<K, Set<Integer>> map, K key, int value)
	{
		Set<Integer> set = map.get(key);
		if (set == null)
			map.put(key, set = new HashSet<>());
		return set.add(value);
	}

	private static <K> boolean contains(Map<K, Set<Integer>> map, K key, int value)
	{
		Set<Integer> set = map.get(key);
		return set != null && (set.contains(value) || set.contains(ALL_META));
	}

	private static int safeParseInt(String s)
	{
		try
		{
			return Integer.parseInt(s);
		}
		catch (Throwable throwable)
		{
			return ALL_META;
		}
	}
}
