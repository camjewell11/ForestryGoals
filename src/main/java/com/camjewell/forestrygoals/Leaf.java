package com.camjewell.forestrygoals;

import net.runelite.api.gameval.ItemID;

/**
 * The leaves the Forestry kit (and the Forestry basket, which shares the kit's storage) holds.
 * Tree leaves drop 1 in 4 chops while a kit is carried; plain leaves come from some Forestry
 * events. They're spent on Forester's rations.
 */
enum Leaf
{
	LEAVES("Leaves", ItemID.LEAVES),
	OAK("Oak leaves", ItemID.LEAVES_OAK),
	WILLOW("Willow leaves", ItemID.LEAVES_WILLOW),
	MAPLE("Maple leaves", ItemID.LEAVES_MAPLE),
	YEW("Yew leaves", ItemID.LEAVES_YEW),
	MAGIC("Magic leaves", ItemID.LEAVES_MAGIC);

	private final String displayName;
	private final int itemId;

	Leaf(String displayName, int itemId)
	{
		this.displayName = displayName;
		this.itemId = itemId;
	}

	String displayName()
	{
		return displayName;
	}

	int itemId()
	{
		return itemId;
	}
}
