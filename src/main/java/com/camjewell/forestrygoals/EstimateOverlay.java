package com.camjewell.forestrygoals;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.tooltip.Tooltip;
import net.runelite.client.ui.overlay.tooltip.TooltipManager;
import net.runelite.client.util.QuantityFormatter;

/**
 * Estimates how many more Forestry events until the level and reward goals are met, from rolling
 * averages over the player's last {@link ForestryGoalsConfig#eventsWindow()} events:
 * <ul>
 *     <li>Level: XP still needed / average Woodcutting XP per event (chopping in between
 *     included).</li>
 *     <li>Reward: bark still needed / average bark per event.</li>
 * </ul>
 * Bark per event depends on the event, how many players join in and how much each does, so there's
 * no sensible fallback: until an event is recorded the rows ask for one. Rows are kept short so
 * they fit the narrow default width; the supporting detail is in a hover tooltip.
 */
class EstimateOverlay extends OverlayPanel
{
	private final ForestryGoalsPlugin plugin;
	private final ForestryGoalsConfig config;
	private final Client client;
	private final TooltipManager tooltipManager;

	@Inject
	EstimateOverlay(ForestryGoalsPlugin plugin, ForestryGoalsConfig config, Client client, TooltipManager tooltipManager)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		this.client = client;
		this.tooltipManager = tooltipManager;

		setPosition(OverlayPosition.TOP_RIGHT);
		setPriority(PRIORITY_LOW);
		panelComponent.setPreferredSize(new Dimension(GoalOverlay.PREFERRED_WIDTH, 0));
		panelComponent.setBorder(new Rectangle(3, 3, 3, 3));
		panelComponent.setGap(new Point(0, 2));
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showEstimatesOverlay())
		{
			return null;
		}

		Goal goal = plugin.getGoal();
		boolean showRewards = !goal.getSelected().isEmpty();
		if (!showRewards && !goal.isLevelGoalEnabled())
		{
			return null;
		}
		if (config.onlyShowWhileWoodcutting() && !plugin.isWoodcuttingActive())
		{
			return null;
		}

		graphics.setFont(FontManager.getRunescapeSmallFont());

		panelComponent.getChildren().add(LineComponent.builder()
			.left("Events remaining")
			.leftFont(FontManager.getRunescapeBoldFont())
			.build());

		if (goal.isLevelGoalEnabled())
		{
			addLevelRow(goal);
		}
		RewardEstimate rewardEstimate = showRewards ? addRewardRow(goal) : null;

		Dimension dimension = super.render(graphics);

		// getBounds() is where the overlay was last drawn, which is where the mouse is pointing.
		net.runelite.api.Point mouse = client.getMouseCanvasPosition();
		if (mouse != null && getBounds().contains(mouse.getX(), mouse.getY()))
		{
			tooltipManager.add(new Tooltip(basisTooltip(showRewards ? goal : null, rewardEstimate)));
		}

		return dimension;
	}

	private void addLevelRow(Goal goal)
	{
		String label = goal.isTargetXpOverride()
			? QuantityFormatter.quantityToStackSize(goal.getTargetXp()) + " xp:"
			: "Level " + goal.getTargetLevel() + ":";

		Integer events = Goal.eventsForXp(goal.getXpRemaining(), plugin.getXpPerEvent());
		addEventsRow(label, events, hoursFor(goal.getXpRemaining(), plugin.getXpPerHour()));
	}

	/**
	 * The reward goal needs its logs as well as its bark, so it's as far away as the furthest of
	 * the two (see {@link RewardEstimate}).
	 */
	private RewardEstimate addRewardRow(Goal goal)
	{
		RewardEstimate estimate = RewardEstimate.compute(goal.getBarkRemaining(), plugin.getBarkPerEvent(),
			plugin.getBarkPerHour(), goal.getLogsShort(), plugin.getLogsPerEvent(), plugin.getLogsPerHour());
		Integer events = estimate.getEvents();
		if (events == null)
		{
			addRow("Rewards:", "finish an event", Color.GRAY);
		}
		else if (events == 0 && !estimate.isPartial())
		{
			addRow("Rewards:", "Done", Color.GREEN);
		}
		else if (events == 0)
		{
			// The bark is there, but some log can't be estimated.
			addRow("Rewards:", "chop logs", Color.GRAY);
		}
		else
		{
			String plus = estimate.isPartial() ? "+" : "";
			String text = QuantityFormatter.formatNumber(events) + plus;
			if (config.showTimeEstimates() && estimate.getHours() != null)
			{
				text += " (~" + formatMinutes(estimate.getHours() * 60) + plus + ")";
			}
			addRow("Rewards:", text, Color.WHITE);
		}
		return estimate;
	}

	/**
	 * @return hours of active play to cover {@code remaining} at {@code perHour}, or null without
	 * a rate
	 */
	static Double hoursFor(int remaining, Double perHour)
	{
		if (perHour == null || perHour <= 0)
		{
			return null;
		}
		return Math.max(remaining, 0) / perHour;
	}

	private void addEventsRow(String label, Integer events, Double hours)
	{
		if (events == null)
		{
			addRow(label, "finish an event", Color.GRAY);
		}
		else if (events == 0)
		{
			addRow(label, "Done", Color.GREEN);
		}
		else
		{
			addRow(label, formatEvents(events, hours), Color.WHITE);
		}
	}

	/**
	 * Hover text saying what the estimates are based on, so a wild number from one unusual event
	 * reads as such.
	 */
	private String basisTooltip(Goal goal, RewardEstimate estimate)
	{
		List<String> lines = new ArrayList<>();
		if (goal != null && goal.getBarkRemaining() > 0)
		{
			lines.add("Bark needed: " + QuantityFormatter.formatNumber(goal.getBarkRemaining()));
		}
		if (goal != null)
		{
			for (Map.Entry<Log, Integer> entry : goal.getLogsShort().entrySet())
			{
				Double perHour = plugin.getLogsPerHour().get(entry.getKey());
				String rate = perHour != null && perHour > 0
					? QuantityFormatter.formatNumber(Math.round(perHour)) + "/h"
					: "not chopped recently";
				lines.add(entry.getKey().displayName() + " short: "
					+ QuantityFormatter.formatNumber(entry.getValue()) + " (" + rate + ")");
			}
		}
		if (estimate != null && estimate.getLimitingLog() != null)
		{
			lines.add("Limited by: " + estimate.getLimitingLog().displayName());
		}

		int events = plugin.getHistory().countInWindow(config.eventsWindow());
		if (events == 0)
		{
			lines.add("No events recorded yet");
			lines.add("Finish a Forestry event to start the averages");
			return String.join("</br>", lines);
		}

		lines.add("Averaged over: " + events + (events == 1 ? " event" : " events"));
		if (plugin.getBarkPerEvent() != null)
		{
			lines.add(String.format("Bark / event: %.1f", plugin.getBarkPerEvent()));
		}
		if (plugin.getXpPerEvent() != null)
		{
			lines.add("XP / event: " + QuantityFormatter.quantityToStackSize(Math.round(plugin.getXpPerEvent())));
		}
		if (plugin.getMinutesPerEvent() != null)
		{
			lines.add(String.format("Time / event: %.1f min", plugin.getMinutesPerEvent()));
		}
		if (plugin.getBarkPerHour() != null)
		{
			lines.add("Bark / hour: " + QuantityFormatter.formatNumber(Math.round(plugin.getBarkPerHour())));
		}
		if (plugin.getXpPerHour() != null)
		{
			lines.add("XP / hour: " + QuantityFormatter.quantityToStackSize(Math.round(plugin.getXpPerHour())));
		}
		return String.join("</br>", lines);
	}

	/**
	 * @param hours time remaining from the per-hour rate, which (unlike events x minutes per
	 *              event) doesn't round the last part-event up to a whole one
	 */
	private String formatEvents(int events, Double hours)
	{
		String text = QuantityFormatter.formatNumber(events);
		if (config.showTimeEstimates() && hours != null)
		{
			text += " (~" + formatMinutes(hours * 60) + ")";
		}
		return text;
	}

	static String formatMinutes(double minutes)
	{
		if (minutes < 60)
		{
			return Math.max(1, (int) Math.ceil(minutes)) + "m";
		}
		return String.format("%.1fh", minutes / 60.0);
	}

	private void addRow(String left, String right, Color rightColor)
	{
		panelComponent.getChildren().add(LineComponent.builder()
			.left(left)
			.leftFont(FontManager.getRunescapeFont())
			.right(right)
			.rightFont(FontManager.getRunescapeFont())
			.rightColor(rightColor)
			.build());
	}
}
