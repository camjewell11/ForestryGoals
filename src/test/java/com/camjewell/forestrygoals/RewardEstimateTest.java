package com.camjewell.forestrygoals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import org.junit.Test;

public class RewardEstimateTest
{
	private static final double EPSILON = 1e-9;

	private static Map<Log, Integer> ints(Log log, int value)
	{
		Map<Log, Integer> map = new EnumMap<>(Log.class);
		map.put(log, value);
		return map;
	}

	private static Map<Log, Double> doubles(Log log, double value)
	{
		Map<Log, Double> map = new EnumMap<>(Log.class);
		map.put(log, value);
		return map;
	}

	@Test
	public void barkAloneWhenNoLogsAreShort()
	{
		RewardEstimate estimate = RewardEstimate.compute(1_000, 25.0, 500.0,
			Collections.emptyMap(), Collections.emptyMap(), Collections.emptyMap());
		assertEquals(Integer.valueOf(40), estimate.getEvents());
		assertEquals(2.0, estimate.getHours(), EPSILON);
		assertNull(estimate.getLimitingLog());
		assertFalse(estimate.isPartial());
	}

	@Test
	public void aShortLogFurtherAwayThanTheBarkSetsTheEstimate()
	{
		// Bark: 40 events / 2h. Yew: 300 short at 5 an event / 60 an hour = 60 events / 5h.
		RewardEstimate estimate = RewardEstimate.compute(1_000, 25.0, 500.0,
			ints(Log.YEW, 300), doubles(Log.YEW, 5.0), doubles(Log.YEW, 60.0));
		assertEquals(Integer.valueOf(60), estimate.getEvents());
		assertEquals(5.0, estimate.getHours(), EPSILON);
		assertEquals(Log.YEW, estimate.getLimitingLog());
	}

	@Test
	public void aCloserLogDoesntChangeIt()
	{
		RewardEstimate estimate = RewardEstimate.compute(1_000, 25.0, 500.0,
			ints(Log.OAK, 50), doubles(Log.OAK, 30.0), doubles(Log.OAK, 400.0));
		assertEquals(Integer.valueOf(40), estimate.getEvents());
		assertEquals(2.0, estimate.getHours(), EPSILON);
		assertNull(estimate.getLimitingLog());
	}

	@Test
	public void aShortLogNeverChoppedMakesItAMinimum()
	{
		// Magic logs short but none chopped in the window (rate 0, or no rate at all).
		RewardEstimate estimate = RewardEstimate.compute(1_000, 25.0, 500.0,
			ints(Log.MAGIC, 100), doubles(Log.MAGIC, 0.0), Collections.emptyMap());
		assertEquals(Integer.valueOf(40), estimate.getEvents());
		assertTrue(estimate.isPartial());
		assertEquals(Collections.singletonList(Log.MAGIC), estimate.getUnrated());
	}

	@Test
	public void logsAloneCanKeepAFundedGoalOpen()
	{
		RewardEstimate estimate = RewardEstimate.compute(0, 25.0, 500.0,
			ints(Log.YEW, 30), doubles(Log.YEW, 10.0), doubles(Log.YEW, 120.0));
		assertEquals(Integer.valueOf(3), estimate.getEvents());
		assertEquals(0.25, estimate.getHours(), EPSILON);
	}

	@Test
	public void noBarkRateMeansNoEstimateYet()
	{
		RewardEstimate estimate = RewardEstimate.compute(1_000, null, null,
			ints(Log.YEW, 30), doubles(Log.YEW, 10.0), doubles(Log.YEW, 120.0));
		assertNull(estimate.getEvents());
		assertNull(estimate.getHours());
	}
}
