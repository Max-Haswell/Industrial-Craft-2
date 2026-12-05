package com.gamerforea.ic2.nexus;

import com.gamerforea.ic2.fake.FakePlayerContainer;
import com.mojang.authlib.GameProfile;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Client flavour of the mod fake-player factory used by the shared IC2 code.
 * <p>
 * Creates plain vanilla {@link FakePlayer}s via {@link FakePlayerFactory}
 * with the same {@code [IC2]} profile (name and UUID) that EventHelper
 * derives from the server {@code ModUtils} {@code @ModNexus} annotation, so
 * fake-player identity is identical between the client and server jars.
 * The server flavour ({@code src/server/java}) delegates to EventHelper.
 */
public final class ModNexusFactory
{
	private final GameProfile modFakeProfile;

	public ModNexusFactory()
	{
		// Same profile as @ModNexus(name = "IC2", uuid = "6c788982-...") on the
		// server ModUtils; EventHelper wraps the name in brackets: "[IC2]".
		this.modFakeProfile = new GameProfile(UUID.fromString("6c788982-d6ca-11e4-b9d6-1681e6b88ec1"), "[IC2]");
	}

	@Nonnull
	public GameProfile getProfile()
	{
		return this.modFakeProfile;
	}

	@Nullable
	public FakePlayer getFake(@Nonnull World world)
	{
		return this.getFake(world, this.modFakeProfile);
	}

	@Nullable
	public FakePlayer getFake(@Nullable World world, @Nonnull GameProfile profile)
	{
		if (!(world instanceof WorldServer))
			// A FakePlayer can only exist on a server world. All current
			// callers run server-side (isSimulating) and only pass the player
			// into protection checks, which are no-ops on the client.
			return null;

		FakePlayer fake = FakePlayerFactory.get((WorldServer) world, profile);
		fake.worldObj = world;
		return fake;
	}

	@Nonnull
	public FakePlayerContainer wrapFake(@Nonnull Entity entity)
	{
		return new FakePlayerContainer(this.modFakeProfile, entity);
	}

	@Nonnull
	public FakePlayerContainer wrapFake(@Nonnull TileEntity tile)
	{
		return new FakePlayerContainer(this.modFakeProfile, tile);
	}

	@Nonnull
	public FakePlayerContainer wrapFake(@Nonnull World world)
	{
		return new FakePlayerContainer(this.modFakeProfile, world);
	}
}
