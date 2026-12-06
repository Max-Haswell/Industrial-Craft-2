package com.gamerforea.ic2.nexus;

import com.gamerforea.eventhelper.util.FastUtils;
import com.gamerforea.ic2.fake.FakePlayerContainer;
import com.mojang.authlib.GameProfile;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import javax.annotation.Nonnull;

/**
 * Server flavour of the mod fake-player factory used by the shared IC2 code.
 * <p>
 * Delegates to EventHelper's {@code ModNexusFactory} (created from the
 * {@code @ModNexus} annotation on {@code com.gamerforea.ic2.ModUtils}), so the
 * server jar keeps firing Bukkit protection events through EventHelper.
 * The client flavour ({@code src/client/java}) provides the same API using a
 * plain vanilla {@link FakePlayer} with the same {@code [IC2]} profile, so
 * the client jar needs neither EventHelper nor Bukkit.
 * <p>
 * The EventHelper type is referenced by its fully qualified name because its
 * simple name would clash with this class.
 */
public final class ModNexusFactory
{
	private final com.gamerforea.eventhelper.nexus.ModNexusFactory delegate;

	public ModNexusFactory(@Nonnull com.gamerforea.eventhelper.nexus.ModNexusFactory delegate)
	{
		this.delegate = delegate;
	}

	@Nonnull
	public GameProfile getProfile()
	{
		return this.delegate.getProfile();
	}

	@Nonnull
	public FakePlayer getFake(@Nonnull World world)
	{
		return this.delegate.getFake(world);
	}

	@Nonnull
	public FakePlayer getFake(World world, @Nonnull GameProfile profile)
	{
		return FastUtils.getFake(world, profile);
	}

	@Nonnull
	public FakePlayerContainer wrapFake(@Nonnull Entity entity)
	{
		return new FakePlayerContainer(this.delegate.wrapFake(entity));
	}

	@Nonnull
	public FakePlayerContainer wrapFake(@Nonnull TileEntity tile)
	{
		return new FakePlayerContainer(this.delegate.wrapFake(tile));
	}

	@Nonnull
	public FakePlayerContainer wrapFake(@Nonnull World world)
	{
		return new FakePlayerContainer(this.delegate.wrapFake(world));
	}
}
