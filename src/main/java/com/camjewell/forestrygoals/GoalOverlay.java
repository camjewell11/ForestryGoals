package com.camjewell.forestrygoals;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.text.DecimalFormat;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.ComponentOrientation;
import net.runelite.client.ui.overlay.components.ImageComponent;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.PanelComponent;
import net.runelite.client.ui.overlay.components.SplitComponent;
import net.runelite.client.util.QuantityFormatter;

/**
 * Bark progress toward the ticked Forestry Shop rewards, plus what's stored in the Forestry kit.
 * The level goal has its own {@link LevelOverlay}, since the two goals are unrelated.
 *
 * Each bar's name and current/goal amounts sit on a text line above it, leaving only percent and
 * remaining on the bar itself, so nothing overprints at the narrow default width.
 */
class GoalOverlay extends OverlayPanel
{
	static final int PREFERRED_WIDTH = 150;

	private static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("0.0");
	private static final int BORDER_SIZE = 3;
	private static final int VERTICAL_GAP = 2;
	private static final int ICON_GAP = 5;
	private static final Rectangle TOP_PANEL_BORDER = new Rectangle(2, 0, 4, 4);
	private static final Color PROGRESS_BAR_BACKGROUND_COLOR = new Color(61, 56, 49);
	private static final Color BARK_COLOR = Color.decode("#9ccc65");

	private final ForestryGoalsPlugin plugin;
	private final ForestryGoalsConfig config;
	private final ItemManager itemManager;

	private final PanelComponent topPanel = new PanelComponent();

	private BufferedImage cachedRewardIcon;
	private RewardItem cachedRewardItem;

	@Inject
	GoalOverlay(ForestryGoalsPlugin plugin, ForestryGoalsConfig config, ItemManager itemManager)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		this.itemManager = itemManager;

		setPosition(OverlayPosition.TOP_RIGHT);
		setPriority(PRIORITY_MED);
		panelComponent.setPreferredSize(new Dimension(PREFERRED_WIDTH, 0));
		panelComponent.setBorder(new Rectangle(BORDER_SIZE, BORDER_SIZE, BORDER_SIZE, BORDER_SIZE));
		panelComponent.setGap(new Point(0, VERTICAL_GAP));

		topPanel.setBorder(TOP_PANEL_BORDER);
		topPanel.setBackgroundColor(null);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (config.onlyShowWhileWoodcutting() && !plugin.isWoodcuttingActive())
		{
			return null;
		}

		graphics.setFont(FontManager.getRunescapeSmallFont());
		Goal goal = plugin.getGoal();

		if (!goal.getSelected().isEmpty())
		{
			addRewardHeader(goal);
			addBarkSection(goal);
			if (config.showLogs())
			{
				addLogSection(goal);
			}
			addGoalFooter(goal);
		}
		else if (config.showOwnedRewards() && !goal.getSkippedOwned().isEmpty())
		{
			// Everything ticked is already owned: say so rather than vanish, so it doesn't look
			// like the plugin stopped working.
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Rewards:")
				.leftFont(FontManager.getRunescapeFont())
				.right("All owned")
				.rightFont(FontManager.getRunescapeFont())
				.rightColor(Color.GREEN)
				.build());
		}

		if (config.showKitContents())
		{
			addKitSection();
		}

		if (panelComponent.getChildren().isEmpty())
		{
			return null;
		}
		return super.render(graphics);
	}

	private void addRewardHeader(Goal goal)
	{
		topPanel.getChildren().clear();

		var topLine = LineComponent.builder()
			.left(goal.getDisplayName())
			.leftFont(FontManager.getRunescapeFont())
			.build();

		var bottomLine = LineComponent.builder()
			.left("Progress:")
			.leftFont(FontManager.getRunescapeFont())
			.right(DECIMAL_FORMAT.format(goal.getBarkProgress() * 100) + "%")
			.rightFont(FontManager.getRunescapeFont())
			.rightColor(goal.isMetThreshold() ? Color.GREEN : Color.WHITE)
			.build();

		var textSplit = SplitComponent.builder()
			.first(topLine)
			.second(bottomLine)
			.orientation(ComponentOrientation.VERTICAL)
			.build();

		var rewardImageComponent = new ImageComponent(getRewardImage(goal.getRepresentativeItem()));
		var topInfoSplit = SplitComponent.builder()
			.first(rewardImageComponent)
			.second(textSplit)
			.orientation(ComponentOrientation.HORIZONTAL)
			.gap(new Point(ICON_GAP, 0))
			.build();

		topPanel.getChildren().add(topInfoSplit);
		panelComponent.getChildren().add(topPanel);
	}

	private void addBarkSection(Goal goal)
	{
		panelComponent.getChildren().add(labelLine("Bark", QuantityFormatter.quantityToStackSize(goal.getBarkOwned())
			+ "/" + QuantityFormatter.quantityToStackSize(goal.getBarkGoal())));

		var progressBar = newBar(BARK_COLOR, goal.getBarkProgress());
		progressBar.setCenterLabel(centerLabel(config.showPercentages(), goal.getBarkProgress(), goal.getBarkRemaining()));
		panelComponent.getChildren().add(progressBar);

		if (config.showBarkPerHour() && plugin.getBarkPerHour() != null)
		{
			addSmallLine("Bark / hour:", QuantityFormatter.formatNumber(Math.round(plugin.getBarkPerHour())), Color.WHITE);
		}
	}

	/**
	 * One line per kind of log the selected rewards need: owned/needed, green once covered.
	 */
	private void addLogSection(Goal goal)
	{
		for (Map.Entry<Log, Integer> entry : goal.getLogsNeeded().entrySet())
		{
			int needed = entry.getValue();
			int have = goal.getLogsOwned(entry.getKey());
			addSmallLine(entry.getKey().displayName() + ":",
				QuantityFormatter.quantityToStackSize(have) + "/" + QuantityFormatter.quantityToStackSize(needed),
				have >= needed ? Color.GREEN : Color.WHITE);
		}
	}

	private void addGoalFooter(Goal goal)
	{
		if (config.showEventLine() && plugin.getEventBark() > 0)
		{
			addSmallLine("This event:", "+" + QuantityFormatter.formatNumber(plugin.getEventBark()), Color.WHITE);
		}

		int skipped = goal.getSkippedOwned().size();
		if (skipped > 0 && config.showOwnedRewards())
		{
			addSmallLine("Already owned:", skipped + " skipped", Color.GRAY);
		}

		boolean logsMissBank = config.showLogs() && !goal.getLogsNeeded().isEmpty() && !plugin.isBankLogsKnown();
		if (!plugin.isBankBarkKnown() || logsMissBank)
		{
			addSmallLine("Bank:", "open bank", Color.GRAY);
		}
		if (plugin.isKitBarkMissing() && !config.showKitContents())
		{
			addSmallLine("Kit bark:", "check kit", Color.GRAY);
		}
	}

	/**
	 * The kit's bark (and leaves, if shown), as of the last time its contents were seen. The kit and the
	 * Forestry basket share one storage, so this covers both.
	 */
	private void addKitSection()
	{
		if (!plugin.isKitKnown())
		{
			if (plugin.isKitBarkMissing())
			{
				addSmallLine("Forestry kit:", "check kit", Color.GRAY);
			}
			return;
		}

		addSmallLine("Kit bark:", QuantityFormatter.formatNumber(plugin.getKitBark()), Color.WHITE);
		if (!config.showKitLeaves())
		{
			return;
		}
		for (Map.Entry<Leaf, Integer> entry : plugin.getKitLeaves().entrySet())
		{
			addSmallLine(entry.getKey().displayName() + ":", QuantityFormatter.formatNumber(entry.getValue()), Color.WHITE);
		}
	}

	static OutlinedProgressBarComponent newBar(Color color, double progress)
	{
		var progressBar = new OutlinedProgressBarComponent();
		progressBar.setForegroundColor(color);
		progressBar.setBackgroundColor(PROGRESS_BAR_BACKGROUND_COLOR);
		progressBar.setPercentage(progress);
		return progressBar;
	}

	/**
	 * The text line that sits above a bar: its name on the left, current/goal on the right.
	 */
	static LineComponent labelLine(String left, String right)
	{
		return LineComponent.builder()
			.left(left)
			.leftFont(FontManager.getRunescapeSmallFont())
			.right(right)
			.rightFont(FontManager.getRunescapeSmallFont())
			.build();
	}

	private void addSmallLine(String left, String right, Color color)
	{
		panelComponent.getChildren().add(LineComponent.builder()
			.left(left)
			.leftFont(FontManager.getRunescapeSmallFont())
			.right(right)
			.rightColor(color)
			.rightFont(FontManager.getRunescapeSmallFont())
			.build());
	}

	static String centerLabel(boolean showPercentage, double progress, int remaining)
	{
		String remainingText = remaining > 0 ? "(" + QuantityFormatter.quantityToStackSize(remaining) + ")" : "";
		if (showPercentage)
		{
			String percentText = DECIMAL_FORMAT.format(progress * 100) + "%";
			return remainingText.isEmpty() ? percentText : percentText + " " + remainingText;
		}
		return remainingText;
	}

	private BufferedImage getRewardImage(RewardItem rewardItem)
	{
		if (cachedRewardItem != rewardItem)
		{
			cachedRewardItem = rewardItem;
			cachedRewardIcon = itemManager.getImage(rewardItem.itemId());
		}
		return cachedRewardIcon;
	}
}
