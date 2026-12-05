package com.gamerforea.ic2.fake;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.UUID;

/**
 * Client flavour of the fake-player container used by the shared IC2 code.
 * <p>
 * Mirrors EventHelper's {@code FakePlayerContainer} behaviour that the
 * shared code relies on (real-player tracking, profile persistence in NBT
 * under the same {@code eventhelper_fakeName/eventhelper_fakeUUID} keys, so
 * worlds saved with the server jar load unchanged), but backed by a plain
 * vanilla {@link FakePlayer} and with protection checks that always allow
 * the operation: without EventHelper/Bukkit there is no region/protection
 * system to consult, which is exactly vanilla IC2 behaviour.
 * <p>
 * The server flavour ({@code src/server/java}) provides the same API by
 * delegating to EventHelper.
 */
public final class FakePlayerContainer
{
	private static final String NBT_OWNER_NAME = "eventhelper_fakeName";
	private static final String NBT_OWNER_UUID = "eventhelper_fakeUUID";

	private final GameProfile modFakeProfile;
	// Entity, TileEntity or World the fake player is bound to; resolved lazily
	// because the owner may not be attached to a world yet at construction time.
	private final Object source;

	private FakePlayer modFake;

	@Nullable
	private GameProfile profile;
	private FakePlayer player;

	private WeakReference<EntityPlayer> realPlayer;

	public FakePlayerContainer(@Nonnull GameProfile modFakeProfile, @Nonnull Entity entity)
	{
		this.modFakeProfile = modFakeProfile;
		this.source = entity;
		this.setRealPlayer(entity);
	}

	public FakePlayerContainer(@Nonnull GameProfile modFakeProfile, @Nonnull net.minecraft.tileentity.TileEntity tile)
	{
		this.modFakeProfile = modFakeProfile;
		this.source = tile;
	}

	public FakePlayerContainer(@Nonnull GameProfile modFakeProfile, @Nonnull World world)
	{
		this.modFakeProfile = modFakeProfile;
		this.source = world;
	}

	@Nullable
	public World getWorld()
	{
		if (this.source instanceof Entity)
			return ((Entity) this.source).worldObj;
		if (this.source instanceof net.minecraft.tileentity.TileEntity)
			return ((net.minecraft.tileentity.TileEntity) this.source).getWorldObj();
		return (World) this.source;
	}

	@Nullable
	public EntityPlayer get()
	{
		if (this.realPlayer != null)
		{
			EntityPlayer p = this.realPlayer.get();
			if (p == null || p instanceof EntityPlayerMP && ((EntityPlayerMP) p).playerNetServerHandler == null)
				this.realPlayer = null;
			else
				return p;
		}

		return this.getPlayer();
	}

	@Nullable
	public FakePlayer getPlayer()
	{
		World world = this.getWorld();
		if (!(world instanceof WorldServer))
			// A FakePlayer can only be created on the server thread/world.
		// Protection checks on the client do not need a player (they always
		// allow), and every remaining caller runs on the server side.
			return this.player;

		if (this.player != null)
		{
			this.player.worldObj = world;
			return this.player;
		}
		if (this.profile != null)
			return this.player = FakePlayerFactory.get((WorldServer) world, this.profile);
		if (this.modFake != null)
		{
			this.modFake.worldObj = world;
			return this.modFake;
		}
		return this.modFake = FakePlayerFactory.get((WorldServer) world, this.modFakeProfile);
	}

	public void setRealPlayer(@Nullable Entity entity)
	{
		this.setRealPlayer(entity instanceof EntityPlayer ? (EntityPlayer) entity : null);
	}

	public void setRealPlayer(@Nullable EntityPlayer player)
	{
		this.reset();
		if (player != null)
		{
			this.setProfile(player);
			if (this.profile != null && !(player instanceof FakePlayer))
				this.realPlayer = new WeakReference<>(player);
		}
	}

	public void setParent(@Nullable FakePlayerContainer container)
	{
		this.reset();
		if (container != null && container.profile != null)
		{
			this.profile = container.profile;
			this.player = container.player;
			this.realPlayer = container.realPlayer;
		}
	}

	@Nullable
	public GameProfile getProfile()
	{
		return this.profile;
	}

	public void setProfile(@Nullable Entity entity)
	{
		this.setProfile(entity instanceof EntityPlayer ? (EntityPlayer) entity : null);
	}

	public void setProfile(@Nullable EntityPlayer player)
	{
		this.setProfile(player == null ? null : player.getGameProfile());
	}

	public void setProfile(@Nullable GameProfile profile)
	{
		this.reset();
		this.profile = profile == null || !profile.isComplete() ? null : profile;
	}

	public boolean cantBreak(int x, int y, int z)
	{
		// No Bukkit protection events to fire without EventHelper: allow.
		return false;
	}

	public boolean cantBreak(double x, double y, double z)
	{
		return false;
	}

	public boolean cantDamage(@Nonnull Entity target)
	{
		return false;
	}

	private void reset()
	{
		this.profile = null;
		this.player = null;
		this.realPlayer = null;
	}

	public void writeToNBT(NBTTagCompound nbt)
	{
		if (this.profile != null)
		{
			nbt.setString(NBT_OWNER_NAME, this.profile.getName());
			nbt.setString(NBT_OWNER_UUID, this.profile.getId().toString());
		}
	}

	public void readFromNBT(NBTTagCompound nbt)
	{
		this.profile = readProfile(nbt, NBT_OWNER_NAME, NBT_OWNER_UUID);
		if (this.profile == null)
			this.profile = readProfile(nbt, "ownerName", "ownerUUID");
	}

	@Nullable
	private static GameProfile readProfile(NBTTagCompound nbt, String nameKey, String uuidKey)
	{
		String name = nbt.getString(nameKey);
		if (!name.isEmpty())
		{
			String uuid = nbt.getString(uuidKey);
			if (!uuid.isEmpty())
			{
				try
				{
					return new GameProfile(UUID.fromString(uuid), name);
				}
				catch (Throwable ignored)
				{
					return null;
				}
			}
		}

		return null;
	}
}
