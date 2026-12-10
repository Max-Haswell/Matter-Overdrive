/*
 * This file is part of Matter Overdrive
 * Copyright (c) 2015., Simeon Radivoev, All rights reserved.
 *
 * Matter Overdrive is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package matteroverdrive.machines;

import java.util.EnumSet;

public enum MachineNBTCategory
{
	DATA,
	CONFIGS,
	INVENTORY,
	GUI;

	public static final EnumSet<MachineNBTCategory> ALL_OPTS = EnumSet.allOf(MachineNBTCategory.class);
	private static final int VALID_MASK = (1 << values().length) - 1;

	public static int encode(EnumSet<MachineNBTCategory> set)
	{
		int ret = 0;
		for (MachineNBTCategory val : set)
			ret |= 1 << val.ordinal();
		return ret;
	}

	/**
	 * Decodes a category bit mask. Unknown bits are rejected by returning an empty set;
	 * this is safe for values received over the network and keeps all callers bounded.
	 */
	public static EnumSet<MachineNBTCategory> decode(int code)
	{
		EnumSet<MachineNBTCategory> result = EnumSet.noneOf(MachineNBTCategory.class);
		if ((code & ~VALID_MASK) != 0)
			return result;

		MachineNBTCategory[] values = values();
		for (int i = 0; i < values.length; i++)
		{
			if ((code & (1 << i)) != 0)
				result.add(values[i]);
		}
		return result;
	}
}
