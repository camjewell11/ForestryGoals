package com.camjewell.forestrygoals;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/**
 * The player's most recent completed Forestry events, used to average bark, Woodcutting XP and
 * time per event. An event is Forestry's natural unit of play, the way a game is in Guardians of
 * the Rift or a sack is in the Motherlode Mine.
 *
 * Each sample covers the stretch from the end of the previous event to the end of this one, so
 * the XP and time include the chopping between events, not just the event itself: that's what it
 * actually takes to get from one event's bark to the next.
 *
 * Stored as a plain "bark,xp,ticks;..." string in the RuneScape-profile config so estimates survive
 * client restarts.
 */
class EventHistory
{
	/**
	 * Hard cap on stored samples, independent of {@link ForestryGoalsConfig#eventsWindow()} (which
	 * is capped lower), so the persisted string stays small however long someone plays.
	 */
	static final int MAX_STORED_EVENTS = 100;

	static final int UNKNOWN = -1;

	/**
	 * A game tick is 0.6 seconds.
	 */
	static final int TICKS_PER_HOUR = 6_000;

	private final Deque<Sample> samples = new ArrayDeque<>();

	void add(Sample sample)
	{
		samples.addLast(sample);
		while (samples.size() > MAX_STORED_EVENTS)
		{
			samples.removeFirst();
		}
	}

	void clear()
	{
		samples.clear();
	}

	int size()
	{
		return samples.size();
	}

	Double averageBark(int window)
	{
		return average(window, Sample::bark);
	}

	Double averageXp(int window)
	{
		return average(window, Sample::xp);
	}

	/**
	 * @return mean active ticks per event over the last {@code window} events that were timed, or
	 * null if none were
	 */
	Double averageTicks(int window)
	{
		return average(window, Sample::ticks);
	}

	/**
	 * @return bark per hour of active play over the last {@code window} events that were timed, or
	 * null if none were
	 */
	Double barkPerHour(int window)
	{
		return perHour(window, Sample::bark);
	}

	/**
	 * @return Woodcutting XP per hour of active play over the last {@code window} events with both
	 * XP and time known, or null if none had
	 */
	Double xpPerHour(int window)
	{
		return perHour(window, Sample::xp);
	}

	/**
	 * Total over total time, rather than the mean of each event's own rate, so a short event with
	 * a lucky payout doesn't count for more than its share of the time.
	 */
	private Double perHour(int window, SampleField field)
	{
		int remaining = Math.max(window, 1);
		long total = 0;
		long ticks = 0;
		Iterator<Sample> it = samples.descendingIterator();
		while (it.hasNext() && remaining > 0)
		{
			Sample sample = it.next();
			remaining--;
			int value = field.get(sample);
			if (value == UNKNOWN || sample.ticks() == UNKNOWN)
			{
				continue;
			}
			total += value;
			ticks += sample.ticks();
		}
		return ticks <= 0 ? null : total * (double) TICKS_PER_HOUR / ticks;
	}

	/**
	 * @return how many of the last {@code window} events the averages are drawn from
	 */
	int countInWindow(int window)
	{
		return Math.min(Math.max(window, 1), samples.size());
	}

	private Double average(int window, SampleField field)
	{
		int remaining = Math.max(window, 1);
		long total = 0;
		int count = 0;
		Iterator<Sample> it = samples.descendingIterator();
		while (it.hasNext() && remaining > 0)
		{
			int value = field.get(it.next());
			remaining--;
			if (value == UNKNOWN)
			{
				continue;
			}
			total += value;
			count++;
		}
		return count == 0 ? null : total / (double) count;
	}

	String serialize()
	{
		StringBuilder sb = new StringBuilder();
		for (Sample s : samples)
		{
			if (sb.length() > 0)
			{
				sb.append(';');
			}
			sb.append(s.bark()).append(',')
				.append(s.xp()).append(',')
				.append(s.ticks());
		}
		return sb.toString();
	}

	/**
	 * Replaces the current history with the parsed one. Malformed entries are skipped rather than
	 * failing the whole load, so one bad entry never wipes out every other event.
	 */
	void deserialize(String value)
	{
		samples.clear();
		if (value == null || value.isEmpty())
		{
			return;
		}
		for (String entry : value.split(";"))
		{
			String[] parts = entry.split(",");
			if (parts.length != 3)
			{
				continue;
			}
			try
			{
				int bark = Integer.parseInt(parts[0].trim());
				if (bark <= 0)
				{
					continue;
				}
				add(new Sample(bark, Integer.parseInt(parts[1].trim()), Integer.parseInt(parts[2].trim())));
			}
			catch (NumberFormatException e)
			{
				// skip this entry only
			}
		}
	}

	private interface SampleField
	{
		int get(Sample sample);
	}

	static final class Sample
	{
		private final int bark;
		private final int xp;
		private final int ticks;

		/**
		 * @param bark  anima-infused bark the event gave
		 * @param xp    Woodcutting XP gained since the previous event ended, or {@link #UNKNOWN} if
		 *              tracking started part-way through (login, plugin turned on)
		 * @param ticks active game ticks since the previous event ended, or {@link #UNKNOWN}
		 *              likewise
		 */
		Sample(int bark, int xp, int ticks)
		{
			this.bark = bark;
			this.xp = xp;
			this.ticks = ticks;
		}

		int bark()
		{
			return bark;
		}

		int xp()
		{
			return xp;
		}

		int ticks()
		{
			return ticks;
		}
	}
}
