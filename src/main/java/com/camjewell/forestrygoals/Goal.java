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
		skippedOwned.clear();
		addIfTicked(config.trackLumberjackHat(), RewardItem.LUMBERJACK_HAT, owned);
		addIfTicked(config.trackLumberjackTop(), RewardItem.LUMBERJACK_TOP, owned);
		addIfTicked(config.trackLumberjackLegs(), RewardItem.LUMBERJACK_LEGS, owned);
		addIfTicked(config.trackLumberjackBoots(), RewardItem.LUMBERJACK_BOOTS, owned);
		addIfTicked(config.trackForestryHat(), RewardItem.FORESTRY_HAT, owned);
		addIfTicked(config.trackForestryTop(), RewardItem.FORESTRY_TOP, owned);
		addIfTicked(config.trackForestryLegs(), RewardItem.FORESTRY_LEGS, owned);
		addIfTicked(config.trackForestryBoots(), RewardItem.FORESTRY_BOOTS, owned);
		addIfTicked(config.trackLogBasket(), RewardItem.LOG_BASKET, owned);
		addIfTicked(config.trackLogBrace(), RewardItem.LOG_BRACE, owned);
		addIfTicked(config.trackClothesPouch(), RewardItem.CLOTHES_POUCH, owned);
		addIfTicked(config.trackCapePouch(), RewardItem.CAPE_POUCH, owned);
		addIfTicked(config.trackFellingAxeHandle(), RewardItem.FELLING_AXE_HANDLE, owned);
		addIfTicked(config.trackTwitchersGloves(), RewardItem.TWITCHERS_GLOVES, owned);
		addIfTicked(config.trackFunkyShapedLog(), RewardItem.FUNKY_SHAPED_LOG, owned);
		addIfTicked(config.trackSecateursBlade(), RewardItem.SECATEURS_BLADE, owned);
		addIfTicked(config.trackRitualMulch(), RewardItem.RITUAL_MULCH, owned);
		addIfTicked(config.trackSawmillVouchers(), RewardItem.SAWMILL_VOUCHERS, owned);
		addIfTicked(config.trackGoldenPheasantEgg(), RewardItem.GOLDEN_PHEASANT_EGG, owned);
		addIfTicked(config.trackFoxWhistle(), RewardItem.FOX_WHISTLE, owned);

		if (selected.isEmpty())
		{
			displayName = "";
			representativeItem = RewardItem.NONE;
		}
		else if (selected.size() == 1)
		{
			displayName = selected.get(0).itemName();
			representativeItem = selected.get(0);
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
			goal += item.barkCost();
			item.logCosts().forEach((log, amount) -> logsNeeded.merge(log, amount, Integer::sum));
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

	private void addIfTicked(boolean ticked, RewardItem reward, Set<RewardItem> owned)
	{
		if (!ticked)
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

	private static Integer eventsForDeficit(double deficit, Double perEvent)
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
