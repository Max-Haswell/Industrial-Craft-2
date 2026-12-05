package com.gamerforea.ic2;

import com.gamerforea.eventhelper.nexus.ModNexus;
import com.gamerforea.eventhelper.nexus.NexusUtils;
import com.gamerforea.eventhelper.util.EventUtils;
import com.gamerforea.ic2.nexus.ModNexusFactory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Server flavour of the EventHelper facade used by the shared IC2 code.
 * <p>
 * Every protection check is forwarded to EventHelper, which fires the
 * corresponding Bukkit events (BlockBreakEvent, EntityDamageByEntityEvent,
 * region/permission checks by WorldGuard/GriefPreventionPlus injections).
 * The client flavour ({@code src/client/java}) provides the same API with
 * vanilla no-op semantics, so the client jar works without EventHelper and
 * without Bukkit. Do not call EventHelper classes from shared sources
 * ({@code src/main/java}) directly; go through this class instead.
 */
@ModNexus(name = "IC2", uuid = "6c788982-d6ca-11e4-b9d6-1681e6b88ec1")
public final class ModUtils
{
	public static final ModNexusFactory NEXUS_FACTORY = new ModNexusFactory(NexusUtils.getFactory());

	public static boolean cantBreak(@Nonnull EntityPlayer player, int x, int y, int z)
	{
		return EventUtils.cantBreak(player, x, y, z);
	}

	public static boolean cantDamage(@Nonnull Entity attacker, @Nonnull Entity victim)
	{
		return EventUtils.cantDamage(attacker, victim);
	}

	public static boolean isInPrivate(@Nonnull World world, int x, int y, int z)
	{
		return EventUtils.isInPrivate(world, x, y, z);
	}

	public static boolean hasPermission(@Nullable UUID playerId, @Nonnull String permission)
	{
		return EventUtils.hasPermission(playerId, permission);
	}

	public static boolean cantBreakOrNotInPrivate(@Nonnull EntityPlayer player, int x, int y, int z)
	{
		return EventConfig.terraRegionOnly && !EventUtils.isInPrivate(player.worldObj, x, y, z) || EventUtils.cantBreak(player, x, y, z);
	}
}
