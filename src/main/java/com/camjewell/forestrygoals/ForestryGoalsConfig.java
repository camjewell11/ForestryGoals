package com.camjewell.forestrygoals;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Notification;
import net.runelite.client.config.Range;

import static com.camjewell.forestrygoals.ForestryGoalsConfig.CONFIG_GROUP;

@ConfigGroup(CONFIG_GROUP)
public interface ForestryGoalsConfig extends Config
{
	String CONFIG_GROUP = "forestrygoals";

	@ConfigSection(
		name = "Reward Tracking",
		description = "Tick the Forestry Shop rewards you're working toward. The overlay shows progress toward their "
			+ "combined anima-infused bark cost, and the logs they need against the logs you own. Rewards you "
			+ "already own are skipped once the plugin sees them.",
		position = 0
	)
	String REWARD_TRACKING = "RewardTracking";

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "thresholdNotification",
		name = "Threshold notification",
		description = "Fires once when your bark meets the combined cost of every selected reward",
		position = 0
	)
	default Notification thresholdNotification()
	{
		return Notification.OFF;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackLumberjackHat",
		name = "Lumberjack hat",
		description = "Include the Lumberjack hat (1,200 bark, plus 200 yew and 100 magic logs). Skipped once you own "
			+ "it or a Forestry hat.",
		position = 1
	)
	default boolean trackLumberjackHat()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackLumberjackTop",
		name = "Lumberjack top",
		description = "Include the Lumberjack top (1,500 bark, plus 60 yew, 120 magic and 120 redwood logs). Skipped "
			+ "once you own it or a Forestry top.",
		position = 2
	)
	default boolean trackLumberjackTop()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackLumberjackLegs",
		name = "Lumberjack legs",
		description = "Include the Lumberjack legs (1,300 bark, plus 160 yew and 140 magic logs). Skipped once you own"
			+ " them or Forestry legs.",
		position = 3
	)
	default boolean trackLumberjackLegs()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackLumberjackBoots",
		name = "Lumberjack boots",
		description = "Include the Lumberjack boots (1,000 bark, plus 100 maple and 200 yew logs). Skipped once you "
			+ "own them or Forestry boots.",
		position = 4
	)
	default boolean trackLumberjackBoots()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackForestryHat",
		name = "Forestry hat",
		description = "Include the Forestry hat (1,250 bark, a Lumberjack hat and 60 of each of nine logs). Tick the "
			+ "Lumberjack hat too if you don't have one.",
		position = 5
	)
	default boolean trackForestryHat()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackForestryTop",
		name = "Forestry top",
		description = "Include the Forestry top (1,250 bark, a Lumberjack top and 60 of each of nine logs). Tick the "
			+ "Lumberjack top too if you don't have one.",
		position = 6
	)
	default boolean trackForestryTop()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackForestryLegs",
		name = "Forestry legs",
		description = "Include the Forestry legs (1,250 bark, Lumberjack legs and 60 of each of nine logs). Tick the "
			+ "Lumberjack legs too if you don't have them.",
		position = 7
	)
	default boolean trackForestryLegs()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackForestryBoots",
		name = "Forestry boots",
		description = "Include the Forestry boots (1,250 bark, Lumberjack boots and 60 of each of nine logs). Tick the"
			+ " Lumberjack boots too if you don't have them.",
		position = 8
	)
	default boolean trackForestryBoots()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackLogBasket",
		name = "Log basket",
		description = "Include the Log basket (5,000 bark, plus 300 oak and 300 willow logs). Skipped once you own it "
			+ "or a Forestry basket.",
		position = 9
	)
	default boolean trackLogBasket()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackLogBrace",
		name = "Log brace",
		description = "Include the Log brace (3,000 bark, plus 300 maple and 300 yew logs). Skipped once you own it, a"
			+ " sturdy harness or a Forestry basket.",
		position = 10
	)
	default boolean trackLogBrace()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackClothesPouch",
		name = "Clothes pouch blueprint",
		description = "Include the Clothes pouch blueprint (10,000 bark, plus 300 willow and 300 maple logs). Skipped "
			+ "once you own the blueprint or the pouch, or an outfit piece is seen in your kit.",
		position = 11
	)
	default boolean trackClothesPouch()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackCapePouch",
		name = "Cape pouch",
		description = "Include the Cape pouch (2,500 bark, needs 99 Woodcutting). Skipped once you own it or a "
			+ "Woodcutting cape is seen in your kit.",
		position = 12
	)
	default boolean trackCapePouch()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackFellingAxeHandle",
		name = "Felling axe handle",
		description = "Include the Felling axe handle (10,000 bark, plus 500 oak logs). Skipped once you own it or any"
			+ " felling axe.",
		position = 13
	)
	default boolean trackFellingAxeHandle()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackTwitchersGloves",
		name = "Twitcher's gloves",
		description = "Include Twitcher's gloves (5,000 bark, plus 500 willow logs). Skipped once you own them.",
		position = 14
	)
	default boolean trackTwitchersGloves()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackFunkyShapedLog",
		name = "Funky shaped log",
		description = "Include the Funky shaped log (15,000 bark, plus 500 of each of nine logs). Skipped once it's "
			+ "been seen; it's used up on the beaver.",
		position = 15
	)
	default boolean trackFunkyShapedLog()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "secateursBladeQuantity",
		name = "Secateurs blades",
		description = "How many Secateurs blades to save for (20 bark each, plus 10 oak and 5 willow logs and an "
			+ "iron bar). 0 leaves them out. Consumable, so never skipped as owned.",
		position = 16
	)
	@Range(min = 0, max = 1_000)
	default int secateursBladeQuantity()
	{
		return 0;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "ritualMulchQuantity",
		name = "Ritual mulch",
		description = "How much Ritual mulch to save for (150 bark each, plus 10 maple logs and a herb). 0 leaves "
			+ "it out. Consumable, so never skipped as owned.",
		position = 17
	)
	@Range(min = 0, max = 1_000)
	default int ritualMulchQuantity()
	{
		return 0;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "sawmillVoucherPacks",
		name = "Sawmill voucher packs",
		description = "How many packs of 10 Sawmill vouchers to save for (150 bark a pack). 0 leaves them out. "
			+ "Consumable, so never skipped as owned.",
		position = 18
	)
	@Range(min = 0, max = 1_000)
	default int sawmillVoucherPacks()
	{
		return 0;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackGoldenPheasantEgg",
		name = "Golden pheasant egg",
		description = "Include the Golden pheasant egg (75,000 bark). Skipped once you own the egg or the pheasant "
			+ "pet.",
		position = 19
	)
	default boolean trackGoldenPheasantEgg()
	{
		return false;
	}

	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = "trackFoxWhistle",
		name = "Fox whistle",
		description = "Include the Fox whistle (75,000 bark). Skipped once you own the whistle or the fox pet.",
		position = 20
	)
	default boolean trackFoxWhistle()
	{
		return false;
	}

	String FORGET_OWNED_KEY = "forgetOwned";

	/**
	 * Config panels can't hold buttons, so this acts as one: ticking it forgets every reward the
	 * plugin has seen you own, and the plugin immediately unticks it again.
	 */
	@ConfigItem(
		section = REWARD_TRACKING,
		keyName = FORGET_OWNED_KEY,
		name = "Forget owned rewards",
		description = "Tick to forget which rewards you own, e.g. after selling one back. They're found again as "
			+ "they're seen in your bank, inventory, equipment or Forestry kit. Unticks itself.",
		position = 21
	)
	default boolean forgetOwned()
	{
		return false;
	}

	@ConfigSection(
		name = "Level Goal",
		description = "A Woodcutting level (or exact XP) to estimate Forestry events remaining toward.",
		position = 1
	)
	String LEVEL_GOAL = "LevelGoal";

	@ConfigItem(
		section = LEVEL_GOAL,
		keyName = "trackLevelGoal",
		name = "Track level goal",
		description = "Show progress and events remaining toward the Woodcutting target below",
		position = 0
	)
	default boolean trackLevelGoal()
	{
		return false;
	}

	@ConfigItem(
		section = LEVEL_GOAL,
		keyName = "showLevelOverlay",
		name = "Show level overlay",
		description = "Show the XP progress bar overlay. Turn off to keep the level goal only as a row in the "
			+ "estimates overlay.",
		position = 1
	)
	default boolean showLevelOverlay()
	{
		return true;
	}

	@ConfigItem(
		section = LEVEL_GOAL,
		keyName = "targetLevel",
		name = "Target level",
		description = "The Woodcutting level you're working toward. 0 always targets your next level.",
		position = 2
	)
	@Range(min = 0, max = 99)
	default int targetLevel()
	{
		return 0;
	}

	@ConfigItem(
		section = LEVEL_GOAL,
		keyName = "targetXp",
		name = "Target XP (overrides level)",
		description = "An exact Woodcutting XP target, e.g. for 200M. Leave at 0 to use Target level instead.",
		position = 3
	)
	@Range(min = 0, max = 200_000_000)
	default int targetXp()
	{
		return 0;
	}

	@ConfigSection(
		name = "Bark",
		description = "Anima-infused bark is counted from your inventory, plus your Forestry kit and bank as of the "
			+ "last time each was seen. The field below is a manual fallback, or a way to preview the overlay.",
		position = 2
	)
	String BARK = "Bark";

	@ConfigItem(
		section = BARK,
		keyName = "useManualBark",
		name = "Use manual total",
		description = "When enabled, the field below is used instead of what the plugin counts in-game",
		position = 0
	)
	default boolean useManualBark()
	{
		return false;
	}

	@ConfigItem(
		section = BARK,
		keyName = "manualBark",
		name = "Anima-infused bark",
		description = "Your current anima-infused bark (inventory + Forestry kit + bank)",
		position = 1
	)
	@Range(min = 0, max = 10_000_000)
	default int manualBark()
	{
		return 0;
	}

	@ConfigSection(
		name = "Overlay",
		description = "Overlay display options",
		position = 3
	)
	String OVERLAY = "Overlay";

	@ConfigItem(
		section = OVERLAY,
		keyName = "onlyShowWhileWoodcutting",
		name = "Only show while woodcutting",
		description = "Hide the overlays unless you've gained Woodcutting XP or bark in the last 5 minutes",
		position = 0
	)
	default boolean onlyShowWhileWoodcutting()
	{
		return true;
	}

	@ConfigItem(
		section = OVERLAY,
		keyName = "showPercentages",
		name = "Show percent complete",
		description = "Adds percent complete to each progress bar, alongside the remaining amount",
		position = 1
	)
	default boolean showPercentages()
	{
		return true;
	}

	@ConfigItem(
		section = OVERLAY,
		keyName = "showLogs",
		name = "Show logs needed",
		description = "Shows each kind of log the selected rewards need, against the logs you own (noted or "
			+ "not) in your inventory, your bank as of the last time you opened it, and the Forestry Shop's log "
			+ "storage",
		position = 2
	)
	default boolean showLogs()
	{
		return true;
	}

	@ConfigItem(
		section = OVERLAY,
		keyName = "showBarkPerHour",
		name = "Show bark per hour",
		description = "Shows your bark per hour of active play under the bark bar, over your recent timed Forestry "
			+ "events. The estimates overlay's time remaining is worked out from it.",
		position = 3
	)
	default boolean showBarkPerHour()
	{
		return true;
	}

	@ConfigItem(
		section = OVERLAY,
		keyName = "showEventLine",
		name = "Show bark this event",
		description = "Shows the bark gained from the Forestry event in progress under the bark bar",
		position = 4
	)
	default boolean showEventLine()
	{
		return true;
	}

	@ConfigItem(
		section = OVERLAY,
		keyName = "showKitContents",
		name = "Show kit contents",
		description = "Shows the bark stored in your Forestry kit (or Forestry basket, which shares the kit's "
			+ "storage), as of the last time its contents were seen",
		position = 5
	)
	default boolean showKitContents()
	{
		return true;
	}

	@ConfigItem(
		section = OVERLAY,
		keyName = "showKitLeaves",
		name = "Show kit leaves",
		description = "Also shows each kind of leaves stored in the kit. Off by default, since no Forestry Shop "
			+ "reward costs leaves (they're spent on Forester's rations).",
		position = 6
	)
	default boolean showKitLeaves()
	{
		return false;
	}

	@ConfigItem(
		section = OVERLAY,
		keyName = "showOwnedRewards",
		name = "Show owned rewards",
		description = "Shows how many ticked rewards were skipped because you already own them, or \"All owned\" "
			+ "when that's all of them. Turn off to tick what you own and never see it again.",
		position = 7
	)
	default boolean showOwnedRewards()
	{
		return true;
	}

	@ConfigSection(
		name = "Completion Estimates",
		description = "A second overlay estimating how many more Forestry events until your level and reward goals "
			+ "are met, from your averages over recent events.",
		position = 4
	)
	String ESTIMATES = "Estimates";

	@ConfigItem(
		section = ESTIMATES,
		keyName = "showEstimatesOverlay",
		name = "Show estimates overlay",
		description = "Toggle the events remaining overlay",
		position = 0
	)
	default boolean showEstimatesOverlay()
	{
		return false;
	}

	@ConfigItem(
		section = ESTIMATES,
		keyName = "eventsWindow",
		name = "Events to average",
		description = "How many of your most recent Forestry events the bark, XP and time-per-event averages use. "
			+ "Fewer reacts faster to a change in how you play (e.g. a busier world); more is steadier.",
		position = 1
	)
	@Range(min = 1, max = 50)
	default int eventsWindow()
	{
		return 10;
	}

	@ConfigItem(
		section = ESTIMATES,
		keyName = "showTimeEstimates",
		name = "Show time estimates",
		description = "Adds an estimated play time in parentheses next to each events-remaining count, from your "
			+ "bark (or Woodcutting XP) per hour of active play over recent events",
		position = 2
	)
	default boolean showTimeEstimates()
	{
		return true;
	}

	String RESET_AVERAGES_KEY = "resetAverages";

	/**
	 * Config panels can't hold buttons, so this acts as one: ticking it clears the recorded events
	 * and the plugin immediately unticks it again.
	 */
	@ConfigItem(
		section = ESTIMATES,
		keyName = RESET_AVERAGES_KEY,
		name = "Reset averages",
		description = "Tick to forget every recorded event and start the per-event averages from scratch. "
			+ "Unticks itself.",
		position = 3
	)
	default boolean resetAverages()
	{
		return false;
	}
}
