package com.camjewell.forestrygoals;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.util.QuantityFormatter;

/**
 * Woodcutting XP progress toward the level goal, kept separate from the bark overlay so each can
 * be placed (or left off) independently.
 */
class LevelOverlay extends OverlayPanel
{
	private static final Color WOODCUTTING_COLOR = Color.decode("#a1887f");

	private final ForestryGoalsPlugin plugin;
	private final ForestryGoalsConfig config;

	@Inject
	LevelOverlay(ForestryGoalsPlugin plugin, ForestryGoalsConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;

		setPosition(OverlayPosition.TOP_RIGHT);
		setPriority(PRIORITY_MED);
		panelComponent.setPreferredSize(new Dimension(GoalOverlay.PREFERRED_WIDTH, 0));
		panelComponent.setBorder(new Rectangle(3, 3, 3, 3));
		panelComponent.setGap(new Point(0, 2));
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		Goal goal = plugin.getGoal();
		// The goal itself (and its estimates row) is controlled by trackLevelGoal; this toggle only
		// hides the bar, for players who just want the events-remaining number.
		if (!goal.isLevelGoalEnabled() || !config.showLevelOverlay())
		{
			return null;
		}
		if (config.onlyShowWhileWoodcutting() && !plugin.isWoodcuttingActive())
		{
			return null;
		}

		graphics.setFont(FontManager.getRunescapeSmallFont());

		String target = goal.isTargetXpOverride()
			? QuantityFormatter.quantityToStackSize(goal.getTargetXp()) + " xp"
			: String.valueOf(goal.getTargetLevel());
		panelComponent.getChildren().add(GoalOverlay.labelLine(
			"Level " + goal.getCurrentLevel() + " > " + target,
			QuantityFormatter.quantityToStackSize(goal.getCurrentXp())
				+ "/" + QuantityFormatter.quantityToStackSize(goal.getTargetXp())));

		var progressBar = GoalOverlay.newBar(WOODCUTTING_COLOR, goal.getXpProgress());
		progressBar.setCenterLabel(GoalOverlay.centerLabel(config.showPercentages(), goal.getXpProgress(), goal.getXpRemaining()));
		panelComponent.getChildren().add(progressBar);

		return super.render(graphics);
	}
}
