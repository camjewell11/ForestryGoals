package com.camjewell.forestrygoals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

public class LogCostTest
{
	/**
	 * Ticks the Lumberjack boots (100 maple, 200 yew) and the Log brace (300 maple, 300 yew).
	 */
	private static final ForestryGoalsConfig CONFIG = new ForestryGoalsConfig()
	{
		@Override
		public boolean trackLumberjackBoots()
		{
			return true;
		}

		@Override
		public boolean trackLogBrace()
		{
			return true;
		}
	};

	@Test
	public void logsOfTheSelectedRewardsAddUp()
	{
		Map<Log, Integer> owned = new EnumMap<>(Log.class);
		owned.put(Log.MAPLE, 400);
		owned.put(Log.YEW, 120);
		owned.put(Log.OAK, 9_999);

		Goal goal = new Goal();
		goal.recalculate(CONFIG, 0, 0, EnumSet.noneOf(RewardItem.class), owned);
		assertEquals(2, goal.getLogsNeeded().size());
		assertEquals(Integer.valueOf(400), goal.getLogsNeeded().get(Log.MAPLE));
		assertEquals(Integer.valueOf(500), goal.getLogsNeeded().get(Log.YEW));
		assertEquals(400, goal.getLogsOwned(Log.MAPLE));
		assertEquals(0, goal.getLogsOwned(Log.MAGIC));
		assertFalse(goal.isLogsMet());

		owned.put(Log.YEW, 500);
		goal.recalculate(CONFIG, 0, 0, EnumSet.noneOf(RewardItem.class), owned);
		assertTrue(goal.isLogsMet());
	}

	@Test
	public void ownedRewardsNeedNoLogs()
	{
		Goal goal = new Goal();
		goal.recalculate(CONFIG, 0, 0, EnumSet.of(RewardItem.LOG_BRACE), new EnumMap<>(Log.class));
		assertEquals(Integer.valueOf(100), goal.getLogsNeeded().get(Log.MAPLE));
		assertEquals(Integer.valueOf(200), goal.getLogsNeeded().get(Log.YEW));
	}

	@Test
	public void consumableQuantitiesMultiplyBarkAndLogs()
	{
		ForestryGoalsConfig config = new ForestryGoalsConfig()
		{
			@Override
			public int secateursBladeQuantity()
			{
				return 4;
			}

			@Override
			public int sawmillVoucherPacks()
			{
				return 3;
			}
		};
		Goal goal = new Goal();
		// Consumables count even when "owned", which they never really are.
		goal.recalculate(config, 0, 0, EnumSet.allOf(RewardItem.class), new EnumMap<>(Log.class));
		assertEquals(4 * 20 + 3 * 150, goal.getBarkGoal());
		assertEquals(Integer.valueOf(40), goal.getLogsNeeded().get(Log.OAK));
		assertEquals(Integer.valueOf(20), goal.getLogsNeeded().get(Log.WILLOW));
		assertEquals(4, goal.getQuantity(RewardItem.SECATEURS_BLADE));
		assertEquals("2 rewards", goal.getDisplayName());
	}

	@Test
	public void aSingleConsumableShowsItsQuantity()
	{
		ForestryGoalsConfig config = new ForestryGoalsConfig()
		{
			@Override
			public int ritualMulchQuantity()
			{
				return 5;
			}
		};
		Goal goal = new Goal();
		goal.recalculate(config, 0, 0, EnumSet.noneOf(RewardItem.class), new EnumMap<>(Log.class));
		assertEquals("Ritual mulch x5", goal.getDisplayName());
		assertEquals(750, goal.getBarkGoal());
		assertEquals(Integer.valueOf(50), goal.getLogsNeeded().get(Log.MAPLE));
	}

	@Test
	public void forestryOutfitAndFunkyLogNeedEveryLog()
	{
		assertEquals(9, RewardItem.FORESTRY_TOP.logCosts().size());
		assertEquals(Integer.valueOf(60), RewardItem.FORESTRY_TOP.logCosts().get(Log.REDWOOD));
		assertEquals(Integer.valueOf(500), RewardItem.FUNKY_SHAPED_LOG.logCosts().get(Log.ARCTIC_PINE));
		assertTrue(RewardItem.FOX_WHISTLE.logCosts().isEmpty());
	}

	@Test
	public void choppedLogsAreRecognisedFromChat()
	{
		// Seen in-game.
		assertEquals(Log.OAK, Log.fromChopMessage("You get some oak logs."));
		assertEquals(Log.YEW, Log.fromChopMessage("You get some yew logs."));
		// Not yet seen in-game, but the same pattern.
		assertEquals(Log.ARCTIC_PINE, Log.fromChopMessage("You get some arctic pine logs."));
		// Plain logs aren't one the shop wants; other messages aren't logs at all.
		assertNull(Log.fromChopMessage("You get some logs."));
		assertNull(Log.fromChopMessage("Your inventory is too full to hold any more oak logs."));
	}

	@Test
	public void logsAreRecognisedByTheirUnnotedId()
	{
		assertEquals(Log.ARCTIC_PINE, Log.forItem(ItemID.ARCTIC_PINE_LOG));
		assertEquals(Log.REDWOOD, Log.forItem(ItemID.REDWOOD_LOGS));
		assertNull(Log.forItem(ItemID.LOGS));
		assertNull(Log.forItem(ItemID.FORESTRY_CURRENCY));
	}
}
