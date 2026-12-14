package com.camjewell.forestrygoals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class GoalMathTest
{
	@Test
	public void eventsForBarkRoundsUp()
	{
		// Felling axe handle: 10,000 bark at 40 an event is exactly 250 events.
		assertEquals(Integer.valueOf(250), Goal.eventsForBark(10_000, 40.0));
		assertEquals(Integer.valueOf(251), Goal.eventsForBark(10_001, 40.0));
		assertEquals(Integer.valueOf(1), Goal.eventsForBark(1, 40.0));
	}

	@Test
	public void eventsNeedARate()
	{
		assertNull(Goal.eventsForBark(100, null));
		assertNull(Goal.eventsForBark(100, 0.0));
		assertNull(Goal.eventsForXp(100, null));
		// ...but not when nothing is left to do
		assertEquals(Integer.valueOf(0), Goal.eventsForBark(0, null));
		assertEquals(Integer.valueOf(0), Goal.eventsForXp(-5, null));
	}

	@Test
	public void eventsForXpRoundsUp()
	{
		assertEquals(Integer.valueOf(4), Goal.eventsForXp(40_000, 10_000.0));
		assertEquals(Integer.valueOf(5), Goal.eventsForXp(40_001, 10_000.0));
	}

	@Test
	public void hoursComeFromTheRate()
	{
		assertEquals(2.5, EstimateOverlay.hoursFor(1_500, 600.0), 1e-9);
		assertEquals(0.0, EstimateOverlay.hoursFor(0, 600.0), 1e-9);
		assertNull(EstimateOverlay.hoursFor(1_500, null));
		assertNull(EstimateOverlay.hoursFor(1_500, 0.0));
	}

	@Test
	public void timeFormatting()
	{
		assertEquals("1m", EstimateOverlay.formatMinutes(0.2));
		assertEquals("45m", EstimateOverlay.formatMinutes(44.5));
		assertEquals("1.5h", EstimateOverlay.formatMinutes(90));
	}
}
