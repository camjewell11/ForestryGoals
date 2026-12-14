package com.camjewell.forestrygoals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class EventHistoryTest
{
	private static final double EPSILON = 1e-9;

	@Test
	public void averagesOnlyTheWindow()
	{
		EventHistory history = new EventHistory();
		history.add(new EventHistory.Sample(100, 1_000, 500));
		history.add(new EventHistory.Sample(20, 2_000, 300));
		history.add(new EventHistory.Sample(40, 4_000, 700));
		assertEquals(30.0, history.averageBark(2), EPSILON);
		assertEquals(3_000.0, history.averageXp(2), EPSILON);
		assertEquals(500.0, history.averageTicks(2), EPSILON);
		assertEquals(2, history.countInWindow(2));
		assertEquals(3, history.countInWindow(10));
	}

	@Test
	public void perHourIsTotalOverTotalTime()
	{
		EventHistory history = new EventHistory();
		// 30 bark in 3 minutes (300 ticks), then 90 bark in 9 minutes: 120 bark in 12 minutes.
		history.add(new EventHistory.Sample(30, 1_500, 300));
		history.add(new EventHistory.Sample(90, 4_500, 900));
		assertEquals(600.0, history.barkPerHour(10), EPSILON);
		assertEquals(30_000.0, history.xpPerHour(10), EPSILON);
		// The window still counts back from the most recent event.
		assertEquals(600.0, history.barkPerHour(1), EPSILON);
	}

	@Test
	public void perHourSkipsUntimedEvents()
	{
		EventHistory history = new EventHistory();
		history.add(new EventHistory.Sample(500, EventHistory.UNKNOWN, EventHistory.UNKNOWN));
		assertNull(history.barkPerHour(10));
		history.add(new EventHistory.Sample(20, EventHistory.UNKNOWN, 600));
		// 20 bark in 6 minutes; the untimed 500 is left out, and no XP is known.
		assertEquals(200.0, history.barkPerHour(10), EPSILON);
		assertNull(history.xpPerHour(10));
	}

	@Test
	public void unknownValuesAreSkipped()
	{
		EventHistory history = new EventHistory();
		history.add(new EventHistory.Sample(30, EventHistory.UNKNOWN, EventHistory.UNKNOWN));
		assertEquals(30.0, history.averageBark(10), EPSILON);
		assertNull(history.averageXp(10));
		assertNull(history.averageTicks(10));
	}

	@Test
	public void emptyHistoryHasNoAverages()
	{
		EventHistory history = new EventHistory();
		assertNull(history.averageBark(10));
		assertEquals(0, history.countInWindow(10));
	}

	@Test
	public void roundTripsAndSkipsBadEntries()
	{
		EventHistory history = new EventHistory();
		history.add(new EventHistory.Sample(25, 3_000, 400));
		history.add(new EventHistory.Sample(12, EventHistory.UNKNOWN, EventHistory.UNKNOWN));
		String saved = history.serialize();
		assertEquals("25,3000,400;12,-1,-1", saved);

		EventHistory loaded = new EventHistory();
		loaded.deserialize(saved + ";garbage;1,2;x,1,1;0,5,5");
		assertEquals(2, loaded.size());
		assertEquals(18.5, loaded.averageBark(10), EPSILON);
	}

	@Test
	public void storageIsCapped()
	{
		EventHistory history = new EventHistory();
		for (int i = 0; i < EventHistory.MAX_STORED_EVENTS + 20; i++)
		{
			history.add(new EventHistory.Sample(10, 10, 10));
		}
		assertEquals(EventHistory.MAX_STORED_EVENTS, history.size());
	}
}
