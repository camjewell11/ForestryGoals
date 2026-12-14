package com.camjewell.forestrygoals;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * How far the reward goal is, in events and in hours, when it needs logs as well as bark. Each
 * need (the bark, and each kind of log still short) is worked out from its own rate, and the goal
 * is as far away as the furthest of them.
 *
 * A log that's short but hasn't been chopped recently has no rate, so it can't be estimated: the
 * result is then a minimum ({@link #isPartial()}), and that log is listed in
 * {@link #getUnrated()}.
 */
final class RewardEstimate
{
	private final Integer events;
	private final Double hours;
	private final Log limitingLog;
	private final List<Log> unrated;

	private RewardEstimate(Integer events, Double hours, Log limitingLog, List<Log> unrated)
	{
		this.events = events;
		this.hours = hours;
		this.limitingLog = limitingLog;
		this.unrated = unrated;
	}

	/**
	 * @param logsShort    logs still needed beyond those owned, by type; types not short are left out
	 *                     or 0
	 * @param logsPerEvent logs chopped per event by type, as averaged; missing means no rate
	 * @param logsPerHour  logs chopped per hour of active play by type; missing means no rate
	 */
	static RewardEstimate compute(int barkRemaining, Double barkPerEvent, Double barkPerHour,
		Map<Log, Integer> logsShort, Map<Log, Double> logsPerEvent, Map<Log, Double> logsPerHour)
	{
		Integer events = Goal.eventsForBark(barkRemaining, barkPerEvent);
		Double hours = EstimateOverlay.hoursFor(barkRemaining, barkPerHour);
		Log limiting = null;
		List<Log> unrated = new ArrayList<>();

		for (Map.Entry<Log, Integer> entry : logsShort.entrySet())
		{
			int needed = entry.getValue();
			if (needed <= 0)
			{
				continue;
			}
			Log log = entry.getKey();
			Integer logEvents = Goal.eventsForDeficit(needed, positive(logsPerEvent.get(log)));
			if (logEvents == null)
			{
				unrated.add(log);
				continue;
			}
			if (events != null && logEvents > events)
			{
				events = logEvents;
				limiting = log;
			}
			Double logHours = EstimateOverlay.hoursFor(needed, positive(logsPerHour.get(log)));
			if (hours != null && logHours != null && logHours > hours)
			{
				hours = logHours;
			}
		}
		return new RewardEstimate(events, hours, limiting, Collections.unmodifiableList(unrated));
	}

	/**
	 * A rate of 0 (that log was never chopped in the window) means no rate at all.
	 */
	private static Double positive(Double rate)
	{
		return rate == null || rate <= 0 ? null : rate;
	}

	/**
	 * @return events until the bark and every rated log are covered, or null before any event has
	 * been recorded
	 */
	Integer getEvents()
	{
		return events;
	}

	/**
	 * @return hours of active play until the bark and every rated log are covered, or null without
	 * a bark rate
	 */
	Double getHours()
	{
		return hours;
	}

	/**
	 * @return the log that sets the event count, or null if the bark does
	 */
	Log getLimitingLog()
	{
		return limitingLog;
	}

	/**
	 * @return logs still short that haven't been chopped recently, so can't be estimated
	 */
	List<Log> getUnrated()
	{
		return unrated;
	}

	/**
	 * @return true if some short log couldn't be estimated, so the real figure is higher
	 */
	boolean isPartial()
	{
		return !unrated.isEmpty();
	}
}
