package matteroverdrive.compat.eventhelper;

import com.gamerforea.eventhelper.fake.FakePlayerContainer;
import com.gamerforea.eventhelper.util.EventUtils;
import com.gamerforea.eventhelper.util.ExplosionByPlayer;
import com.gamerforea.matteroverdrive.ModUtils;
import matteroverdrive.compat.EventHelperBridge;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** EventHelper-backed implementation, packaged only in the server release. */
public final class EventHelperProvider implements EventHelperBridge.Provider
{
	@Override
	public EventHelperBridge.FakePlayer wrap(Entity entity)
	{
		return new WrappedFakePlayer(ModUtils.NEXUS_FACTORY.wrapFake(entity));
	}

	@Override
	public EventHelperBridge.FakePlayer wrap(TileEntity tileEntity)
	{
		return new WrappedFakePlayer(ModUtils.NEXUS_FACTORY.wrapFake(tileEntity));
	}

	@Override
	public boolean cantDamage(Entity source, Entity target)
	{
		return source != null && target != null && EventUtils.cantDamage(source, target);
	}

	@Override
	public boolean cantBreak(EntityPlayer player, int x, int y, int z)
	{
		return player != null && EventUtils.cantBreak(player, x, y, z);
	}

	@Override
	public void createExplosionByPlayer(EntityPlayer player, World world, Entity exploder,
										   double x, double y, double z, float strength, boolean flaming)
	{
		if (player != null && world != null)
			ExplosionByPlayer.createExplosion(player, world, exploder, x, y, z, strength, flaming);
	}

	private static final class WrappedFakePlayer implements EventHelperBridge.FakePlayer
	{
		private final FakePlayerContainer delegate;

		private WrappedFakePlayer(FakePlayerContainer delegate)
		{
			this.delegate = delegate;
		}

		@Override
		public void setRealPlayer(EntityPlayer player)
		{
			this.delegate.setRealPlayer(player);
		}

		@Override
		public boolean cantDamage(Entity target)
		{
			return this.delegate.cantDamage(target);
		}

		@Override
		public boolean cantBreak(int x, int y, int z)
		{
			return this.delegate.cantBreak(x, y, z);
		}

		@Override
		public void createExplosion(Entity exploder, double x, double y, double z, float strength, boolean flaming)
		{
			this.delegate.createExplosion(exploder, x, y, z, strength, flaming);
		}

		@Override
		public void writeToNBT(NBTTagCompound tag)
		{
			this.delegate.writeToNBT(tag);
		}

		@Override
		public void readFromNBT(NBTTagCompound tag)
		{
			this.delegate.readFromNBT(tag);
		}
	}
}
