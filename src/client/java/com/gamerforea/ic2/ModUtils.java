package com.gamerforea.ic2;

import com.gamerforea.ic2.nexus.ModNexusFactory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Client flavour of the EventHelper facade used by the shared IC2 code.
 * <p>
 * Without EventHelper/Bukkit there are no protection events to fire and no
 * regions or permissions to consult, so every check allows the operation.
 * This preserves vanilla IndustrialCraft 2 behaviour for players and
 * singleplayer, and keeps this jar free of any EventHelper/Bukkit classes.
 * The server flavour ({@code src/server/java}) forwards every check to
 * EventHelper instead. Do not call EventHelper classes from shared sources
 * ({@code src/main/java}) directly; go through this class instead.
 */
public final class ModUtils
{
	public static final ModNexusFactory NEXUS_FACTORY = new ModNexusFactory();

	public static boolean cantBreak(@Nullable EntityPlayer player, int x, int y, int z)
	{
		return false;
	}

	public static boolean cantDamage(@Nullable Entity attacker, @Nullable Entity victim)
	{
		return false;
	}

	public static boolean isInPrivate(@Nullable World world, int x, int y, int z)
	{
		// No protection/region system exists without EventHelper.
		return false;
	}

	public static boolean hasPermission(@Nullable UUID playerId, @Nonnull String permission)
	{
		return false;
	}

	public static boolean cantBreakOrNotInPrivate(@Nullable EntityPlayer player, int x, int y, int z)
	{
		// Vanilla behaviour: machines/terraformers are not region-restricted.
		return false;
	}
}
