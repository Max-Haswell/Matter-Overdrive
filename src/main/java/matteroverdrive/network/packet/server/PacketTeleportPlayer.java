/*
 * This file is part of Matter Overdrive
 * Copyright (c) 2015., Simeon Radivoev, All rights reserved.
 *
 * Matter Overdrive is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Matter Overdrive is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Matter Overdrive.  If not, see <http://www.gnu.org/licenses>.
 */

package matteroverdrive.network.packet.server;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import matteroverdrive.api.events.bionicStats.MOEventBionicStat;
import matteroverdrive.data.biostats.BioticStatTeleport;
import matteroverdrive.entity.player.AndroidPlayer;
import matteroverdrive.init.MatterOverdriveBioticStats;
import matteroverdrive.network.packet.PacketAbstract;
import matteroverdrive.network.packet.client.PacketSpawnParticle;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.MinecraftForge;

import java.util.EnumSet;

/**
 * Created by Simeon on 6/1/2015.
 */
public class PacketTeleportPlayer extends PacketAbstract
{

	double x, y, z;

	public PacketTeleportPlayer()
	{

	}

	public PacketTeleportPlayer(Vec3 vec3)
	{
		this.x = vec3.xCoord;
		this.y = vec3.yCoord;
		this.z = vec3.zCoord;
	}

	public PacketTeleportPlayer(double x, double y, double z)
	{
		this.x = x;
		this.y = y;
		this.z = z;
	}

	@Override
	public void fromBytes(ByteBuf buf)
	{
		this.x = buf.readDouble();
		this.y = buf.readDouble();
		this.z = buf.readDouble();
	}

	@Override
	public void toBytes(ByteBuf buf)
	{
		buf.writeDouble(this.x);
		buf.writeDouble(this.y);
		buf.writeDouble(this.z);
	}

	public static class ServerHandler extends AbstractServerPacketHandler<PacketTeleportPlayer>
	{
		@Override
		public IMessage handleServerMessage(EntityPlayer player, PacketTeleportPlayer message, MessageContext ctx)
		{
			AndroidPlayer androidPlayer = AndroidPlayer.get(player);
			if (androidPlayer != null && androidPlayer.isAndroid())
			{
				double x = message.x;
				double y = message.y;
				double z = message.z;

				// TODO gamerforEA code start
				double maxRange = BioticStatTeleport.MAX_TELEPORT_DISTANCE + 10;
				if (player.getDistanceSq(x + 0.5, y + 0.5, z + 0.5) > maxRange * maxRange)
					return null;
				if (androidPlayer.getActiveStat() != MatterOverdriveBioticStats.teleport)
					return null;
				if (!androidPlayer.hasEnoughEnergyScaled(BioticStatTeleport.ENERGY_PER_TELEPORT))
					return null;
				// TODO gamerforEA code end

				if (!MinecraftForge.EVENT_BUS.post(new MOEventBionicStat(MatterOverdriveBioticStats.teleport, androidPlayer
						.getUnlockedLevel(MatterOverdriveBioticStats.teleport), androidPlayer)))
				{
					MatterOverdrive.packetPipeline.sendToAllAround(new PacketSpawnParticle("teleport", player.posX, player.posY + 1, player.posZ, 1, 0), player, 64);
					player.worldObj.playSoundToNearExcept(player, Reference.MOD_ID + ":" + "android_teleport", 0.2f, 0.8f + 0.4f * player.worldObj.rand
							.nextFloat());
					player.setPositionAndUpdate(x, y, z);
					player.worldObj.playSoundEffect(x, y, z, Reference.MOD_ID + ":" + "android_teleport", 0.2f, 0.8f + 0.4f * player.worldObj.rand
							.nextFloat());
					androidPlayer.getEffects()
								 .setLong("LastTeleport", player.worldObj.getTotalWorldTime() + BioticStatTeleport.TELEPORT_DELAY);
					androidPlayer.getEffects().setInteger("GlitchTime", 5);
					androidPlayer.extractEnergyScaled(BioticStatTeleport.ENERGY_PER_TELEPORT);
					androidPlayer.sync(EnumSet.of(AndroidPlayer.DataType.EFFECTS));
					androidPlayer.getPlayer().fallDistance = 0;
				}
			}
			return null;
		}
	}
}
