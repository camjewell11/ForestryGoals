package com.camjewell.forestrygoals;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Experience;

/**
 * Aggregates the ticked Forestry Shop rewards into one combined bark target (and the logs they
 * need, against the logs owned), tracks the Woodcutting
 * level/XP target, and holds the pure math the estimate overlay uses to turn "bark or XP still
 * needed" into "Forestry events still needed".
 */
class Goal
{
	private final List<RewardItem> selected = new ArrayList<>();
	private final Map<RewardItem, Integer> quantities = new EnumMap<>(RewardItem.class);
	private final List<RewardItem> skippedOwned = new ArrayList<>();
	private String displayName = "";
	private RewardItem representativeItem = RewardItem.NONE;

	private int barkGoal = 0;
	private int barkOwned = 0;
	private boolean metThreshold = false;

	private final Map<Log, Integer> logsNeeded = new EnumMap<>(Log.class);
	private Map<Log, Integer> logsOwned = Collections.emptyMap();

	private boolean levelGoalEnabled = false;
	private int currentXp = 0;
	private int currentLevel = 1;
	private int targetXp = 0;
	private int targetLevel = 1;
	private boolean targetXpOverride = false;

	List<RewardItem> getSelected()
	{
		return selected;
	}

	/**
	 * @return how many of a selected reward are being saved for (more than 1 only for consumables)
	 */
	int getQuantity(RewardItem reward)
	{
		return quantities.getOrDefault(reward, 0);
	}

	/**
	 * @return rewards ticked in the config but left out of the total because they're already owned
	 */
	List<RewardItem> getSkippedOwned()
	{
		return skippedOwned;
	}

	String getDisplayName()
	{
		return displayName;
	}

	RewardItem getRepresentativeItem()
	{
		return representativeItem;
	}

	int getBarkGoal()
	{
		return barkGoal;
	}

	int getBarkOwned()
	{
		return barkOwned;
	}

	int getBarkRemaining()
	{
		return Math.max(barkGoal - barkOwned, 0);
	}

	double getBarkProgress()
	{
		return barkGoal == 0 ? 1.0 : Math.min((double) barkOwned / barkGoal, 1.0);
	}

	boolean isMetThreshold()
	{
		return metThreshold;
	}

	/**
	 * @return the logs the selected rewards need between them, by type, only types they need
	 */
	Map<Log, Integer> getLogsNeeded()
	{
		return logsNeeded;
	}

	int getLogsOwned(Log log)
	{
		return logsOwned.getOrDefault(log, 0);
	}

	/**
	 * @return logs still needed beyond those owned, by type, only types that are short
	 */
	Map<Log, Integer> getLogsShort()
	{
		Map<Log, Integer> short_ = new EnumMap<>(Log.class);
		for (Map.Entry<Log, Integer> entry : logsNeeded.entrySet())
		{
			int missing = entry.getValue() - getLogsOwned(entry.getKey());
			if (missing > 0)
			{
				short_.put(entry.getKey(), missing);
			}
		}
		return short_;
	}

	/**
	 * @return true if every log the selected rewards need is owned
	 */
	boolean isLogsMet()
	{
		for (Map.Entry<Log, Integer> entry : logsNeeded.entrySet())
		{
			if (getLogsOwned(entry.getKey()) < entry.getValue())
			{
				return false;
			}
		}
		return true;
	}

	boolean isLevelGoalEnabled()
	{
		return levelGoalEnabled;
	}

	int getCurrentXp()
	{
		return currentXp;
	}

	int getCurrentLevel()
	{
		return currentLevel;
	}

	int getTargetXp()
	{
		return targetXp;
	}

	int getTargetLevel()
	{
		return targetLevel;
	}

	/**
	 * @return true if the target is an exact XP amount rather than a level
	 */
	boolean isTargetXpOverride()
	{
		return targetXpOverride;
	}

	int getXpRemaining()
	{
		return Math.max(targetXp - currentXp, 0);
	}

	double getXpProgress()
	{
		return targetXp == 0 ? 1.0 : Math.min((double) currentXp / targetXp, 1.0);
	}

	/**
	 * @param owned     rewards the player already has, which drop out of the goal so the bark spent
	 *                  on them doesn't show up as lost progress
	 * @param logsOwned logs the player has (noted or not), by type
	 */
	void recalculate(ForestryGoalsConfig config, int barkOwned, int currentXp, Set<RewardItem> owned,
		Map<Log, Integer> logsOwned)
	{
		selected.clear();
		quantities.clear();
		skippedOwned.clear();
		addReward(config.trackLumberjackHat() ? 1 : 0, RewardItem.LUMBERJACK_HAT, owned);
		addReward(config.trackLumberjackTop() ? 1 : 0, RewardItem.LUMBERJACK_TOP, owned);
		addReward(config.trackLumberjackLegs() ? 1 : 0, RewardItem.LUMBERJACK_LEGS, owned);
		addReward(config.trackLumberjackBoots() ? 1 : 0, RewardItem.LUMBERJACK_BOOTS, owned);
		addReward(config.trackForestryHat() ? 1 : 0, RewardItem.FORESTRY_HAT, owned);
		addReward(config.trackForestryTop() ? 1 : 0, RewardItem.FORESTRY_TOP, owned);
		addReward(config.trackForestryLegs() ? 1 : 0, RewardItem.FORESTRY_LEGS, owned);
		addReward(config.trackForestryBoots() ? 1 : 0, RewardItem.FORESTRY_BOOTS, owned);
		addReward(config.trackLogBasket() ? 1 : 0, RewardItem.LOG_BASKET, owned);
		addReward(config.trackLogBrace() ? 1 : 0, RewardItem.LOG_BRACE, owned);
		addReward(config.trackClothesPouch() ? 1 : 0, RewardItem.CLOTHES_POUCH, owned);
		addReward(config.trackCapePouch() ? 1 : 0, RewardItem.CAPE_POUCH, owned);
		addReward(config.trackFellingAxeHandle() ? 1 : 0, RewardItem.FELLING_AXE_HANDLE, owned);
		addReward(config.trackTwitchersGloves() ? 1 : 0, RewardItem.TWITCHERS_GLOVES, owned);
		addReward(config.trackFunkyShapedLog() ? 1 : 0, RewardItem.FUNKY_SHAPED_LOG, owned);
		addReward(config.secateursBladeQuantity(), RewardItem.SECATEURS_BLADE, owned);
		addReward(config.ritualMulchQuantity(), RewardItem.RITUAL_MULCH, owned);
		addReward(config.sawmillVoucherPacks(), RewardItem.SAWMILL_VOUCHERS, owned);
		addReward(config.trackGoldenPheasantEgg() ? 1 : 0, RewardItem.GOLDEN_PHEASANT_EGG, owned);
		addReward(config.trackFoxWhistle() ? 1 : 0, RewardItem.FOX_WHISTLE, owned);

		if (selected.isEmpty())
		{
			displayName = "";
			representativeItem = RewardItem.NONE;
		}
		else if (selected.size() == 1)
		{
			RewardItem only = selected.get(0);
			int quantity = getQuantity(only);
			displayName = quantity > 1 ? only.itemName() + " x" + quantity : only.itemName();
			representativeItem = only;
		}
		else
		{
			displayName = selected.size() + " rewards";
			representativeItem = selected.get(0);
		}

		int goal = 0;
		logsNeeded.clear();
		for (RewardItem item : selected)
		{
			int quantity = getQuantity(item);
			goal += item.barkCost() * quantity;
			item.logCosts().forEach((log, amount) -> logsNeeded.merge(log, amount * quantity, Integer::sum));
		}
		this.barkGoal = goal;
		this.logsOwned = logsOwned;
		this.barkOwned = barkOwned;
		this.metThreshold = !selected.isEmpty() && barkOwned >= barkGoal;

		this.levelGoalEnabled = config.trackLevelGoal();
		this.currentXp = currentXp;
		// getLevelForXp() goes up to virtual level 126; only real levels are meaningful here.
		this.currentLevel = Math.min(Experience.getLevelForXp(currentXp), Experience.MAX_REAL_LEVEL);
		this.targetXpOverride = config.targetXp() > 0;
		if (targetXpOverride)
		{
			this.targetXp = Math.min(config.targetXp(), Experience.MAX_SKILL_XP);
			this.targetLevel = Math.min(Experience.getLevelForXp(this.targetXp), Experience.MAX_REAL_LEVEL);
		}
		else
		{
			// 0 means "next level", so the default is useful at any level without configuring.
			int level = config.targetLevel() > 0 ? config.targetLevel() : currentLevel + 1;
			this.targetLevel = Math.max(2, Math.min(level, Experience.MAX_REAL_LEVEL));
			this.targetXp = Experience.getXpForLevel(this.targetLevel);
		}
	}

	/**
	 * @param quantity how many to save for: 0 or 1 for a checkbox, any number for a consumable
	 */
	private void addReward(int quantity, RewardItem reward, Set<RewardItem> owned)
	{
		if (quantity <= 0)
		{
			return;
		}
		if (owned.contains(reward) && !reward.isConsumable())
		{
			skippedOwned.add(reward);
		}
		else
		{
			selected.add(reward);
			quantities.put(reward, quantity);
		}
	}

	/**
	 * @return events to earn {@code barkRemaining}, 0 if already there, or null without a rate
	 */
	static Integer eventsForBark(int barkRemaining, Double barkPerEvent)
	{
		return eventsForDeficit(barkRemaining, barkPerEvent);
	}

	/**
	 * @return events to gain {@code xpRemaining}, 0 if already there, or null without a rate
	 */
	static Integer eventsForXp(int xpRemaining, Double xpPerEvent)
	{
		return eventsForDeficit(xpRemaining, xpPerEvent);
	}

	/**
	 * @return events to close {@code deficit} at {@code perEvent} each, 0 if already there, or null
	 * without a rate
	 */
	static Integer eventsForDeficit(double deficit, Double perEvent)
	{
		if (deficit <= 0)
		{
			return 0;
		}
		if (perEvent == null || perEvent <= 0)
		{
			return null;
		}
		// The epsilon keeps floating-point noise from rounding an exact answer up by one.
		return (int) Math.ceil(deficit / perEvent - 1e-9);
	}
}
