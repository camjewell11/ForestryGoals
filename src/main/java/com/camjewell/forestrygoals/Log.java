package com.camjewell.forestrygoals;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.gameval.ItemID;

/**
 * The logs the Forestry Shop asks for alongside bark. The shop takes them noted, so noted and
 * unnoted logs both count.
 */
enum Log
{
	OAK("Oak logs", ItemID.OAK_LOGS),
	WILLOW("Willow logs", ItemID.WILLOW_LOGS),
	TEAK("Teak logs", ItemID.TEAK_LOGS),
	MAPLE("Maple logs", ItemID.MAPLE_LOGS),
	MAHOGANY("Mahogany logs", ItemID.MAHOGANY_LOGS),
	ARCTIC_PINE("Arctic pine logs", ItemID.ARCTIC_PINE_LOG),
	YEW("Yew logs", ItemID.YEW_LOGS),
	MAGIC("Magic logs", ItemID.MAGIC_LOGS),
	REDWOOD("Redwood logs", ItemID.REDWOOD_LOGS);

	private final String displayName;
	private final int itemId;

	Log(String displayName, int itemId)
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
	 * @param unnotedItemId an item ID with any note already removed
	 * @return the log it is, or null if it isn't one the shop wants
	 */
	static Log forItem(int unnotedItemId)
	{
		for (Log log : values())
		{
			if (log.itemId == unnotedItemId)
			{
				return log;
			}
		}
		return null;
	}

	/**
	 * "You get some oak logs." is posted for every log chopped, including ones that go straight
	 * into a log basket.
	 */
	private static final Pattern CHOPPED = Pattern.compile("^You get some (.+)\\.$");

	/**
	 * @param message a chat message, with any formatting tags already removed
	 * @return the log just chopped, or null if the message isn't a log the shop wants
	 */
	static Log fromChopMessage(String message)
	{
		Matcher matcher = CHOPPED.matcher(message);
		if (!matcher.matches())
		{
			return null;
		}
		String name = matcher.group(1);
		for (Log log : values())
		{
			if (log.displayName.equalsIgnoreCase(name))
			{
				return log;
			}
		}
		return null;
	}

	static Map<Log, Integer> none()
	{
		return Collections.emptyMap();
	}

	static Map<Log, Integer> costs(Log log, int amount)
	{
		return build(new Object[]{log, amount});
	}

	static Map<Log, Integer> costs(Log log1, int amount1, Log log2, int amount2)
	{
		return build(new Object[]{log1, amount1, log2, amount2});
	}

	static Map<Log, Integer> costs(Log log1, int amount1, Log log2, int amount2, Log log3, int amount3)
	{
		return build(new Object[]{log1, amount1, log2, amount2, log3, amount3});
	}

	/**
	 * @return {@code amount} of every log the shop uses, as the Forestry outfit and the funky
	 * shaped log ask for
	 */
	static Map<Log, Integer> eachOf(int amount)
	{
		Map<Log, Integer> map = new EnumMap<>(Log.class);
		for (Log log : values())
		{
			map.put(log, amount);
		}
		return Collections.unmodifiableMap(map);
	}

	private static Map<Log, Integer> build(Object[] pairs)
	{
		Map<Log, Integer> map = new EnumMap<>(Log.class);
		for (int i = 0; i < pairs.length; i += 2)
		{
			map.put((Log) pairs[i], (Integer) pairs[i + 1]);
		}
		return Collections.unmodifiableMap(map);
	}
}
