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

package matteroverdrive.handler.weapon;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.api.events.weapon.MOEventEnergyWeapon;
import matteroverdrive.api.weapon.WeaponShot;
import matteroverdrive.entity.player.AndroidPlayer;
import matteroverdrive.items.weapon.EnergyWeapon;
import matteroverdrive.network.packet.bi.PacketFirePlasmaShot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Common weapon handling and authoritative validation for client fire requests.
 */
public class CommonWeaponHandler
{
	private static final int MAX_LATENCY_COMPENSATION_TICKS = 5;
	private static final int MAX_PROJECTILE_RANGE = 512;
	private static final int MAX_SHOT_COUNT = 32;
	private final Map<EntityPlayer, Long> weaponTimestamps = new WeakHashMap<>();
	private final Map<EntityPlayer, Long> lastServerShotTicks = new WeakHashMap<>();

	public void addTimestamp(EntityPlayer player, long timestamp)
	{
		if (player != null)
			this.weaponTimestamps.put(player, timestamp);
	}

	public boolean hasTimestamp(EntityPlayer player)
	{
		return this.weaponTimestamps.containsKey(player);
	}

	public long getTimestamp(EntityPlayer player)
	{
		Long timestamp = this.weaponTimestamps.get(player);
		return timestamp == null ? 0L : timestamp;
	}

	/**
	 * Returns a small, bounded client tick delta for latency compensation.
	 * A missing, negative, or wrapped timestamp delta is treated as zero.
	 */
	public int getShotDelay(EntityPlayer player, long timestamp)
	{
		if (!this.hasTimestamp(player))
			return 0;

		long delta = timestamp - this.getTimestamp(player);
		if (delta <= 0L)
			return 0;
		return (int) Math.min(delta, MAX_LATENCY_COMPENSATION_TICKS);
	}

	/** Kept for compatibility with existing callers; applies bounded compensation. */
	public void handlePlasmaShotFire(EntityPlayer player, PacketFirePlasmaShot request, long timestamp)
	{
		this.handlePlasmaShotRequest(player, request, this.getShotDelay(player, timestamp));
	}

	/**
	 * Validates a fire request using server-owned player, weapon, and world state.
	 * Client-provided shot statistics, position, and direction are intentionally ignored.
	 */
	public boolean handlePlasmaShotRequest(EntityPlayer player, PacketFirePlasmaShot request, int requestedDelay)
	{
		if (player == null || request == null || request.getShot() == null || player.worldObj == null || player.worldObj.isRemote
				|| request.getSender() != player.getEntityId())
			return false;

		ItemStack heldStack = player.getHeldItem();
		if (heldStack == null || heldStack.stackSize <= 0 || !(heldStack.getItem() instanceof EnergyWeapon))
			return false;

		EnergyWeapon weapon = (EnergyWeapon) heldStack.getItem();
		if (!weapon.canFire(heldStack, player.worldObj, player))
			return false;

		int cooldown = Math.max(1, weapon.getShootCooldown(heldStack));
		long now = player.worldObj.getTotalWorldTime();
		Long lastShot = this.lastServerShotTicks.get(player);
		if (lastShot != null && now >= lastShot && now - lastShot < cooldown)
			return false;

		WeaponShot serverShot = weapon.createShot(heldStack, player, false);
		if (serverShot == null || !isFinite(serverShot.getDamage()) || serverShot.getDamage() < 0.0F
				|| !isFinite(serverShot.getAccuracy()) || serverShot.getAccuracy() < 0.0F
				|| serverShot.getRange() <= 0 || serverShot.getCount() <= 0)
			return false;

		serverShot.setRange(Math.min(serverShot.getRange(), MAX_PROJECTILE_RANGE));
		serverShot.setCount(Math.min(serverShot.getCount(), MAX_SHOT_COUNT));

		Vec3 serverPosition = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
		Vec3 serverDirection = player.getLookVec();
		PacketFirePlasmaShot acceptedShot = new PacketFirePlasmaShot(player.getEntityId(), serverPosition, serverDirection, serverShot);
		int delay = Math.max(0, Math.min(requestedDelay, MAX_LATENCY_COMPENSATION_TICKS));
		if (!weapon.onServerFire(heldStack, player, serverShot, serverPosition, serverDirection, delay))
			return false;

		this.lastServerShotTicks.put(player, now);
		int broadcastRange = Math.min(MAX_PROJECTILE_RANGE + 64, serverShot.getRange() + 64);
		MatterOverdrive.packetPipeline.sendToAllAround(acceptedShot, player, broadcastRange);
		return true;
	}

	private static boolean isFinite(float value)
	{
		return !Float.isNaN(value) && !Float.isInfinite(value);
	}

	@SubscribeEvent
	public void onEnergyWeaponEvent(MOEventEnergyWeapon eventEnergyWeapon)
	{
		if (eventEnergyWeapon.entityLiving instanceof EntityPlayer)
		{
			AndroidPlayer androidPlayer = AndroidPlayer.get((EntityPlayer) eventEnergyWeapon.entityLiving);
			if (androidPlayer != null)
				androidPlayer.onWeaponEvent(eventEnergyWeapon);
		}
	}
}
