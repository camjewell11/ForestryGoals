package com.camjewell.forestrygoals;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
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

	/**
	 * The game sends the kit's contents only when the kit is opened, so leaves dropping into it
	 * while chopping are followed from this message instead. Each one is a single leaf (checked
	 * in-game: 22 oak drops took the kit from 550 to 572 oak leaves).
	 */
	private static final Pattern KIT_DROP = Pattern.compile(
		"^Some (.+) fall to the ground and you place them into your Forestry kit\\.?$");

	/**
	 * @param message a chat message, with any formatting tags already removed
	 * @return the leaf that just went into the kit, or null if the message isn't a kit leaf drop
	 */
	static Leaf fromKitDropMessage(String message)
	{
		Matcher matcher = KIT_DROP.matcher(message);
		if (!matcher.matches())
		{
			return null;
		}
		String name = matcher.group(1);
		for (Leaf leaf : values())
		{
			if (leaf.displayName.equalsIgnoreCase(name))
			{
				return leaf;
			}
		}
		return null;
	}
}
