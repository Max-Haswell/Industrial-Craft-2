package com.gamerforea.ic2.fake;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import javax.annotation.Nullable;

/**
 * Server flavour of the fake-player container used by the shared IC2 code.
 * <p>
 * This is a thin wrapper around EventHelper's
 * {@code com.gamerforea.eventhelper.fake.FakePlayerContainer} so that the
 * shared sources only depend on this own API. The client flavour
 * ({@code src/client/java}) provides the same API backed by a plain vanilla
 * {@link FakePlayer} instead, so the client jar needs neither EventHelper
 * nor Bukkit.
 * <p>
 * The EventHelper type is referenced by its fully qualified name because its
 * simple name would clash with this class.
 */
public final class FakePlayerContainer
{
	private final com.gamerforea.eventhelper.fake.FakePlayerContainer delegate;

	public FakePlayerContainer(com.gamerforea.eventhelper.fake.FakePlayerContainer delegate)
	{
		this.delegate = delegate;
	}

	public World getWorld()
	{
		return this.delegate.getWorld();
	}

	public EntityPlayer get()
	{
		return this.delegate.get();
	}

	public FakePlayer getPlayer()
	{
		return this.delegate.getPlayer();
	}

	@Nullable
	public GameProfile getProfile()
	{
		return this.delegate.getProfile();
	}

	public void setRealPlayer(@Nullable Entity entity)
	{
		this.delegate.setRealPlayer(entity);
	}

	public void setRealPlayer(@Nullable EntityPlayer player)
	{
		this.delegate.setRealPlayer(player);
	}

	public void setParent(@Nullable FakePlayerContainer container)
	{
		this.delegate.setParent(container == null ? null : container.delegate);
	}

	public void setProfile(@Nullable Entity entity)
	{
		this.delegate.setProfile(entity);
	}

	public void setProfile(@Nullable EntityPlayer player)
	{
		this.delegate.setProfile(player);
	}

	public void setProfile(@Nullable GameProfile profile)
	{
		this.delegate.setProfile(profile);
	}

	public boolean cantBreak(int x, int y, int z)
	{
		return this.delegate.cantBreak(x, y, z);
	}

	public boolean cantBreak(double x, double y, double z)
	{
		return this.delegate.cantBreak(x, y, z);
	}

	public boolean cantDamage(Entity target)
	{
		return this.delegate.cantDamage(target);
	}

	public void writeToNBT(NBTTagCompound nbt)
	{
		this.delegate.writeToNBT(nbt);
	}

	public void readFromNBT(NBTTagCompound nbt)
	{
		this.delegate.readFromNBT(nbt);
	}
}
