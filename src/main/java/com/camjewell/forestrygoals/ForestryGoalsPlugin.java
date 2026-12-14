package com.camjewell.forestrygoals;

import com.google.inject.Provides;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Skill;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

/**
 * Tracks progress toward a Woodcutting level goal and toward Forestry Shop rewards, and estimates
 * how many more Forestry events each will take.
 *
 * Events are recognised from the bark they award. Each award posts a chat message with its amount
 * (e.g. one per poacher trap disarmed), so an event is a burst of those, then nothing for at least
 * the 40+ seconds before the next event can start. A gap longer than {@link #EVENT_GAP_TICKS}
 * closes the event. Bark spent, banked or moved in and out of the kit never posts an award, so it
 * can't be mistaken for an event.
 */
@Slf4j
@PluginDescriptor(
	name = "Forestry Goals",
	description = "Predicts how many Forestry events until a Woodcutting level or a Forestry Shop reward",
	tags = {"forestry", "woodcutting", "bark", "anima", "lumberjack", "overlay", "goal"}
)
public class ForestryGoalsPlugin extends Plugin
{
	private static final int TICKS_PER_MINUTE = 100;

	/**
	 * Bark gains this far apart belong to different events. Inside an event bark comes every few
	 * seconds at most; between events there's a 40-120 second buffer before the next can spawn,
	 * plus the time to play it.
	 */
	private static final int EVENT_GAP_TICKS = TICKS_PER_MINUTE;

	/**
	 * Time only counts toward "minutes per event" while the player is playing: within this long of
	 * their last Woodcutting XP or bark. Breaks, banking runs and logging out don't count.
	 */
	private static final int IDLE_TICKS = 3 * TICKS_PER_MINUTE;

	/**
	 * How long after their last Woodcutting XP or bark the overlays stay up when they're set to
	 * show only while woodcutting.
	 */
	private static final int SHOW_TICKS = 5 * TICKS_PER_MINUTE;

	private static final int NEVER = Integer.MIN_VALUE / 2;

	private static final String KEY_BANK_BARK = "bankBark";
	private static final String KEY_KIT_BARK = "kitBark";
	private static final String KEY_KIT_LEAVES = "kitLeaves";
	private static final String KEY_BANK_LOGS = "bankLogs";
	private static final String KEY_SHOP_LOGS = "shopLogs";
	private static final String KEY_HISTORY = "eventHistory";
	private static final String KEY_OWNED = "ownedRewards";

	/**
	 * Outfit pieces the kit can only hold once the clothes pouch is attached.
	 */
	private static final Set<Integer> OUTFIT_ITEMS = Set.of(
		ItemID.RAMBLE_LUMBERJACK_HAT, ItemID.RAMBLE_LUMBERJACK_TOP,
		ItemID.RAMBLE_LUMBERJACK_LEGS, ItemID.RAMBLE_LUMBERJACK_BOOTS,
		ItemID.FORESTRY_LUMBERJACK_HAT, ItemID.FORESTRY_LUMBERJACK_TOP,
		ItemID.FORESTRY_LUMBERJACK_LEGS, ItemID.FORESTRY_LUMBERJACK_BOOTS);

	/**
	 * Capes the kit can only hold once the cape pouch is attached.
	 */
	private static final Set<Integer> WOODCUTTING_CAPES = Set.of(
		ItemID.SKILLCAPE_WOODCUTTING, ItemID.SKILLCAPE_WOODCUTTING_TRIMMED);

	private static final Set<Integer> KIT_ITEMS = Set.of(
		ItemID.FORESTRY_KIT, ItemID.FORESTRY_BASKET_CLOSED, ItemID.FORESTRY_BASKET_OPEN);

	/**
	 * "You've been awarded @mes_hl_blu@12 Anima-infused bark</col>." as seen in-game; the
	 * {@code @mes_hl_blu@} colour code survives tag removal, so it's allowed for.
	 */
	private static final Pattern BARK_AWARD = Pattern.compile(
		"awarded\\s+(?:@\\w+@)?([\\d,]+)\\s+anima-infused bark", Pattern.CASE_INSENSITIVE);

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ForestryGoalsConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private Notifier notifier;

	@Inject
	private LevelOverlay levelOverlay;

	@Inject
	private GoalOverlay goalOverlay;

	@Inject
	private EstimateOverlay estimateOverlay;

	private final Goal goal = new Goal();
	private final EventHistory history = new EventHistory();

	/**
	 * Rewards the player has been seen to own. Never forgotten on their own, since most Forestry
	 * rewards are used up into something else (a pouch into the kit, an egg into a pet, a handle
	 * into an axe); "Forget owned rewards" clears them. Saved per character.
	 */
	private final Set<RewardItem> owned = EnumSet.noneOf(RewardItem.class);

	private int inventoryBark = -1;
	private int bankBark = -1;
	private int kitBark = -1;
	private boolean hasKit = false;

	/**
	 * Leaves in the kit as of the last time its contents were seen, or empty if never. Saved per
	 * character, like the kit's bark.
	 */
	private final Map<Leaf, Integer> kitLeaves = new EnumMap<>(Leaf.class);

	/**
	 * Logs the shop asks for: carried (live), in the bank (as of the last time it was opened, plus
	 * anything put in a deposit box since) and in the Forestry Shop's own log storage (as last
	 * seen; Ultimate Ironmen use it). Bank and shop storage are saved per character.
	 */
	private final Map<Log, Integer> inventoryLogs = new EnumMap<>(Log.class);
	private final Map<Log, Integer> bankLogs = new EnumMap<>(Log.class);
	private final Map<Log, Integer> shopLogs = new EnumMap<>(Log.class);
	private boolean bankLogsKnown = false;

	private int tickCounter = 0;
	private int lastActivityTick = NEVER;
	private int woodcuttingXp = -1;

	/**
	 * Bark from the event in progress, and the tick it last grew.
	 */
	private int eventBark = 0;
	private int lastBarkTick = NEVER;

	/**
	 * The stretch from the end of the last event to the end of the next one. Unknown (false) until
	 * an event has been seen to end since tracking began, so a stretch that started before login
	 * never counts.
	 */
	private boolean intervalKnown = false;
	private int intervalStartXp = -1;
	private int activeTicks = 0;
	private int xpAtLastBark = -1;
	private int activeTicksAtLastBark = 0;

	/**
	 * Logs chopped (by type) over the same stretch, counted from "You get some oak logs.", and
	 * the count as of the last bark, which is where the stretch ends.
	 */
	private final Map<Log, Integer> intervalLogs = new EnumMap<>(Log.class);
	private final Map<Log, Integer> logsAtLastBark = new EnumMap<>(Log.class);

	private boolean previouslyMetThreshold = false;

	private Double barkPerEvent;
	private Double xpPerEvent;
	private Double minutesPerEvent;
	private Double barkPerHour;
	private Double xpPerHour;
	private final Map<Log, Double> logsPerEvent = new EnumMap<>(Log.class);
	private final Map<Log, Double> logsPerHour = new EnumMap<>(Log.class);

	@Provides
	ForestryGoalsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ForestryGoalsConfig.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(levelOverlay);
		overlayManager.add(goalOverlay);
		overlayManager.add(estimateOverlay);
		resetTracking();
		previouslyMetThreshold = false;
		clientThread.invokeLater(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				loadProfile();
				woodcuttingXp = client.getSkillExperience(Skill.WOODCUTTING);
				ItemContainer inventory = client.getItemContainer(InventoryID.INV);
				inventoryBark = countItem(inventory, ItemID.FORESTRY_CURRENCY);
				inventoryLogs.clear();
				inventoryLogs.putAll(countLogs(inventory));
				scanOwned(inventory);
				scanOwned(client.getItemContainer(InventoryID.WORN));
				ItemContainer kit = client.getItemContainer(InventoryID.FORESTRY_KIT);
				if (kit != null)
				{
					onKitChanged(kit);
				}
			}
			refresh();
		});
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(levelOverlay);
		overlayManager.remove(goalOverlay);
		overlayManager.remove(estimateOverlay);
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		loadProfile();
		refresh();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.HOPPING)
		{
			// Forestry players hop constantly looking for events, and nothing about the XP or time
			// since the last event is lost by hopping, so the stretch carries on. Only the inventory
			// is re-read, since it empties and refills across the hop.
			inventoryBark = -1;
		}
		else if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			// Bark already in hand is a real event's reward even if it ended a moment ago, so keep
			// it; only what comes after logging back in starts afresh.
			if (eventBark > 0)
			{
				finishEvent();
			}
			resetTracking();
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (event.getSkill() != Skill.WOODCUTTING)
		{
			return;
		}
		int xp = event.getXp();
		if (woodcuttingXp >= 0 && xp > woodcuttingXp)
		{
			lastActivityTick = tickCounter;
		}
		woodcuttingXp = xp;
	}

	/**
	 * The kit's contents only reach the client when it's opened, so bark awarded into it and
	 * leaves dropping into it are added from their chat messages. Opening the kit again replaces
	 * the counts with the real ones. Until the kit has been seen at all there's no count to add to.
	 */
	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.SPAM && event.getType() != ChatMessageType.GAMEMESSAGE)
		{
			return;
		}
		String message = Text.removeTags(event.getMessage());

		int bark = barkAwarded(message);
		if (bark > 0)
		{
			onBarkEarned(bark);
			// Bark goes straight into the kit when one is worn or carried, and otherwise into the
			// inventory, whose count arrives on its own.
			if (kitBark >= 0 && isCarryingKit())
			{
				kitBark += bark;
				configManager.setRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, KEY_KIT_BARK, kitBark);
			}
			return;
		}

		Log chopped = Log.fromChopMessage(message);
		if (chopped != null)
		{
			intervalLogs.merge(chopped, 1, Integer::sum);
			return;
		}

		Map.Entry<Leaf, Integer> awarded = Leaf.fromKitAwardMessage(message);
		if (awarded != null)
		{
			if (kitBark >= 0)
			{
				kitLeaves.merge(awarded.getKey(), awarded.getValue(), Integer::sum);
				saveCounts(KEY_KIT_LEAVES, kitLeaves);
			}
			return;
		}

		Leaf leaf = Leaf.fromKitDropMessage(message);
		if (leaf != null && kitBark >= 0)
		{
			kitLeaves.merge(leaf, 1, Integer::sum);
			saveCounts(KEY_KIT_LEAVES, kitLeaves);
		}
	}

	/**
	 * @param message a chat message, with any formatting tags already removed
	 * @return the bark it awards, or 0 if it isn't a bark award
	 */
	static int barkAwarded(String message)
	{
		Matcher matcher = BARK_AWARD.matcher(message);
		if (!matcher.find())
		{
			return 0;
		}
		try
		{
			return Integer.parseInt(matcher.group(1).replace(",", ""));
		}
		catch (NumberFormatException e)
		{
			return 0;
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		tickCounter++;
		if (tickCounter - lastActivityTick <= IDLE_TICKS)
		{
			activeTicks++;
		}

		if (eventBark > 0 && tickCounter - lastBarkTick > EVENT_GAP_TICKS)
		{
			finishEvent();
		}
		refresh();
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		int id = event.getContainerId();
		ItemContainer container = event.getItemContainer();
		if (id == InventoryID.INV)
		{
			int bark = countItem(container, ItemID.FORESTRY_CURRENCY);
			// The deposit box never shows the bank, so bark put in it is added to the remembered
			// bank count.
			if (inventoryBark >= 0 && bark < inventoryBark && bankBark >= 0
				&& isAnyVisible(InterfaceID.BankDepositbox.UNIVERSE))
			{
				setBankBark(bankBark + inventoryBark - bark);
			}
			inventoryBark = bark;

			Map<Log, Integer> logs = countLogs(container);
			if (bankLogsKnown && isAnyVisible(InterfaceID.BankDepositbox.UNIVERSE))
			{
				boolean deposited = false;
				for (Log log : Log.values())
				{
					int before = inventoryLogs.getOrDefault(log, 0);
					int after = logs.getOrDefault(log, 0);
					if (after < before)
					{
						bankLogs.merge(log, before - after, Integer::sum);
						deposited = true;
					}
				}
				if (deposited)
				{
					saveCounts(KEY_BANK_LOGS, bankLogs);
				}
			}
			inventoryLogs.clear();
			inventoryLogs.putAll(logs);
			scanOwned(container);
		}
		else if (id == InventoryID.WORN)
		{
			scanOwned(container);
		}
		else if (id == InventoryID.BANK)
		{
			setBankBark(countItem(container, ItemID.FORESTRY_CURRENCY));
			Map<Log, Integer> logs = countLogs(container);
			if (!bankLogsKnown || !logs.equals(bankLogs))
			{
				bankLogs.clear();
				bankLogs.putAll(logs);
				bankLogsKnown = true;
				saveCounts(KEY_BANK_LOGS, bankLogs);
			}
			scanOwned(container);
		}
		else if (id == InventoryID.FORESTRY_SHOP_LOG_STORAGE)
		{
			Map<Log, Integer> logs = countLogs(container);
			if (!logs.equals(shopLogs))
			{
				shopLogs.clear();
				shopLogs.putAll(logs);
				saveCounts(KEY_SHOP_LOGS, shopLogs);
			}
		}
		else if (id == InventoryID.FORESTRY_KIT)
		{
			onKitChanged(container);
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!event.getGroup().equals(ForestryGoalsConfig.CONFIG_GROUP))
		{
			return;
		}
		if (ForestryGoalsConfig.RESET_AVERAGES_KEY.equals(event.getKey()))
		{
			if (config.resetAverages())
			{
				configManager.setConfiguration(ForestryGoalsConfig.CONFIG_GROUP, ForestryGoalsConfig.RESET_AVERAGES_KEY, false);
				clientThread.invokeLater(this::resetAverages);
			}
			return;
		}
		if (ForestryGoalsConfig.FORGET_OWNED_KEY.equals(event.getKey()))
		{
			if (config.forgetOwned())
			{
				configManager.setConfiguration(ForestryGoalsConfig.CONFIG_GROUP, ForestryGoalsConfig.FORGET_OWNED_KEY, false);
				clientThread.invokeLater(this::forgetOwned);
			}
			return;
		}
		clientThread.invokeLater(this::refresh);
	}

	Goal getGoal()
	{
		return goal;
	}

	EventHistory getHistory()
	{
		return history;
	}

	/**
	 * @return true once the bank has been opened (this session or a previous one) so banked bark
	 * is included, or the manual total is in use
	 */
	boolean isBankBarkKnown()
	{
		return config.useManualBark() || bankBark >= 0;
	}

	/**
	 * @return true if the player carries a Forestry kit whose contents have never been seen, so
	 * any bark stored in it is missing from the total
	 */
	boolean isKitBarkMissing()
	{
		return !config.useManualBark() && hasKit && kitBark < 0;
	}

	/**
	 * @return true once the bank has been opened (this session or a previous one) so banked logs
	 * are included
	 */
	boolean isBankLogsKnown()
	{
		return bankLogsKnown;
	}

	/**
	 * @return true once the kit's contents have been seen (this session or a previous one)
	 */
	boolean isKitKnown()
	{
		return kitBark >= 0;
	}

	int getKitBark()
	{
		return Math.max(kitBark, 0);
	}

	/**
	 * @return leaves in the kit as last seen, by type, only those it holds any of
	 */
	Map<Leaf, Integer> getKitLeaves()
	{
		return kitLeaves;
	}

	/**
	 * @return bark gained so far from the Forestry event in progress
	 */
	int getEventBark()
	{
		return eventBark;
	}

	/**
	 * @return average bark per event from recent events, or null before any are recorded
	 */
	Double getBarkPerEvent()
	{
		return barkPerEvent;
	}

	/**
	 * @return average Woodcutting XP per event (including the chopping in between), or null
	 */
	Double getXpPerEvent()
	{
		return xpPerEvent;
	}

	/**
	 * @return average active minutes per event (including the chopping in between), or null
	 */
	Double getMinutesPerEvent()
	{
		return minutesPerEvent;
	}

	/**
	 * @return bark per hour of active play over recent timed events, or null before any; what
	 * the time remaining toward the reward goal is worked out from
	 */
	Double getBarkPerHour()
	{
		return barkPerHour;
	}

	/**
	 * @return Woodcutting XP per hour of active play over recent timed events, or null before any
	 */
	Double getXpPerHour()
	{
		return xpPerHour;
	}

	/**
	 * @return logs chopped per event by type, over recent events whose logs are known; a type
	 * never chopped in that window maps to 0
	 */
	Map<Log, Double> getLogsPerEvent()
	{
		return logsPerEvent;
	}

	/**
	 * @return logs chopped per hour of active play by type, over recent timed events
	 */
	Map<Log, Double> getLogsPerHour()
	{
		return logsPerHour;
	}

	/**
	 * @return true if the player has gained Woodcutting XP or bark in the last few minutes
	 */
	boolean isWoodcuttingActive()
	{
		return tickCounter - lastActivityTick <= SHOW_TICKS;
	}

	private boolean isCarryingKit()
	{
		return containsAny(client.getItemContainer(InventoryID.INV), KIT_ITEMS)
			|| containsAny(client.getItemContainer(InventoryID.WORN), KIT_ITEMS);
	}

	private static boolean containsAny(ItemContainer container, Set<Integer> itemIds)
	{
		if (container == null)
		{
			return false;
		}
		for (Item item : container.getItems())
		{
			if (itemIds.contains(item.getId()))
			{
				return true;
			}
		}
		return false;
	}

	private void onBarkEarned(int bark)
	{
		eventBark += bark;
		lastBarkTick = tickCounter;
		lastActivityTick = tickCounter;
		// The event ends with its last bark; anything after that is the run-up to the next one.
		xpAtLastBark = woodcuttingXp;
		activeTicksAtLastBark = activeTicks;
		logsAtLastBark.clear();
		logsAtLastBark.putAll(intervalLogs);
		log.debug("Earned {} bark ({} this event)", bark, eventBark);
	}

	private void finishEvent()
	{
		boolean known = intervalKnown && intervalStartXp >= 0 && xpAtLastBark >= 0;
		int xp = known ? Math.max(xpAtLastBark - intervalStartXp, 0) : EventHistory.UNKNOWN;
		int ticks = known ? activeTicksAtLastBark : EventHistory.UNKNOWN;
		history.add(new EventHistory.Sample(eventBark, xp, ticks, known ? logsAtLastBark : null));
		configManager.setRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, KEY_HISTORY, history.serialize());
		log.debug("Recorded Forestry event: bark={} xp={} ticks={}", eventBark, xp, ticks);

		eventBark = 0;
		intervalStartXp = xpAtLastBark;
		intervalKnown = xpAtLastBark >= 0;
		activeTicks = Math.max(activeTicks - activeTicksAtLastBark, 0);
		activeTicksAtLastBark = 0;
		// Logs chopped since the last bark belong to the next stretch.
		for (Log log : Log.values())
		{
			int after = intervalLogs.getOrDefault(log, 0) - logsAtLastBark.getOrDefault(log, 0);
			if (after > 0)
			{
				intervalLogs.put(log, after);
			}
			else
			{
				intervalLogs.remove(log);
			}
		}
		logsAtLastBark.clear();
	}

	private void onKitChanged(ItemContainer kit)
	{
		int bark = countItem(kit, ItemID.FORESTRY_CURRENCY);
		if (bark != kitBark)
		{
			kitBark = bark;
			configManager.setRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, KEY_KIT_BARK, bark);
		}
		hasKit = true;

		Map<Leaf, Integer> leaves = new EnumMap<>(Leaf.class);
		for (Leaf leaf : Leaf.values())
		{
			int count = countItem(kit, leaf.itemId());
			if (count > 0)
			{
				leaves.put(leaf, count);
			}
		}
		if (!leaves.equals(kitLeaves))
		{
			kitLeaves.clear();
			kitLeaves.putAll(leaves);
			saveCounts(KEY_KIT_LEAVES, kitLeaves);
		}

		boolean changed = scanItems(kit);
		for (Item item : kit.getItems())
		{
			if (OUTFIT_ITEMS.contains(item.getId()))
			{
				changed |= owned.add(RewardItem.CLOTHES_POUCH);
			}
			else if (WOODCUTTING_CAPES.contains(item.getId()))
			{
				changed |= owned.add(RewardItem.CAPE_POUCH);
			}
		}
		if (changed)
		{
			saveOwned();
		}
	}

	private void refresh()
	{
		int bark = config.useManualBark()
			? config.manualBark()
			: Math.max(inventoryBark, 0) + Math.max(kitBark, 0) + Math.max(bankBark, 0);
		int xp = client.getGameState() == GameState.LOGGED_IN
			? client.getSkillExperience(Skill.WOODCUTTING)
			: goal.getCurrentXp();
		goal.recalculate(config, bark, xp, owned, getLogsOwned());
		updateAverages();
		checkThresholdNotification();
	}

	/**
	 * @return logs carried, banked and in the shop's log storage, by type
	 */
	private Map<Log, Integer> getLogsOwned()
	{
		Map<Log, Integer> total = new EnumMap<>(Log.class);
		inventoryLogs.forEach((log, n) -> total.merge(log, n, Integer::sum));
		bankLogs.forEach((log, n) -> total.merge(log, n, Integer::sum));
		shopLogs.forEach((log, n) -> total.merge(log, n, Integer::sum));
		return total;
	}

	/**
	 * Counts the logs the shop wants, noted or not. Bank placeholders are skipped.
	 */
	private Map<Log, Integer> countLogs(ItemContainer container)
	{
		Map<Log, Integer> logs = new EnumMap<>(Log.class);
		if (container == null)
		{
			return logs;
		}
		for (Item item : container.getItems())
		{
			if (item.getId() < 0 || item.getQuantity() <= 0)
			{
				continue;
			}
			ItemComposition composition = client.getItemDefinition(item.getId());
			if (composition.getPlaceholderTemplateId() != -1)
			{
				continue;
			}
			int unnoted = composition.getNote() != -1 ? composition.getLinkedNoteId() : item.getId();
			Log log = Log.forItem(unnoted);
			if (log != null)
			{
				logs.merge(log, item.getQuantity(), Integer::sum);
			}
		}
		return logs;
	}

	/**
	 * Recomputed once per tick rather than per overlay frame.
	 */
	private void updateAverages()
	{
		int window = config.eventsWindow();
		barkPerEvent = history.averageBark(window);
		xpPerEvent = history.averageXp(window);
		Double ticks = history.averageTicks(window);
		minutesPerEvent = ticks == null ? null : ticks / TICKS_PER_MINUTE;
		barkPerHour = history.barkPerHour(window);
		xpPerHour = history.xpPerHour(window);
		logsPerEvent.clear();
		logsPerHour.clear();
		for (Log log : Log.values())
		{
			Double perEvent = history.averageLogs(window, log);
			if (perEvent != null)
			{
				logsPerEvent.put(log, perEvent);
			}
			Double perHour = history.logsPerHour(window, log);
			if (perHour != null)
			{
				logsPerHour.put(log, perHour);
			}
		}
	}

	private boolean isAnyVisible(int... componentIds)
	{
		for (int componentId : componentIds)
		{
			Widget widget = client.getWidget(componentId);
			if (widget != null && !widget.isHidden())
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * Forgets every recorded event, so the per-event averages start over. Bark is left alone; it's
	 * a fact, not an average.
	 */
	private void resetAverages()
	{
		history.clear();
		configManager.unsetRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, KEY_HISTORY);
		log.debug("Reset Forestry event averages");
		refresh();
	}

	/**
	 * Forgets which rewards are owned, then looks again at what's in view right now.
	 */
	private void forgetOwned()
	{
		owned.clear();
		configManager.unsetRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, KEY_OWNED);
		scanOwned(client.getItemContainer(InventoryID.INV));
		scanOwned(client.getItemContainer(InventoryID.WORN));
		log.debug("Forgot owned Forestry rewards");
		refresh();
	}

	private void resetTracking()
	{
		inventoryBark = -1;
		inventoryLogs.clear();
		woodcuttingXp = -1;
		eventBark = 0;
		lastBarkTick = NEVER;
		intervalKnown = false;
		intervalStartXp = -1;
		activeTicks = 0;
		xpAtLastBark = -1;
		activeTicksAtLastBark = 0;
		intervalLogs.clear();
		logsAtLastBark.clear();
	}

	/**
	 * Adds the rewards found in the container, saving only when something new turns up, since the
	 * inventory changes constantly while chopping.
	 */
	private void scanOwned(ItemContainer container)
	{
		if (container != null && scanItems(container))
		{
			saveOwned();
		}
	}

	/**
	 * @return true if a reward not already known to be owned was found
	 */
	private boolean scanItems(ItemContainer container)
	{
		boolean changed = false;
		for (Item item : container.getItems())
		{
			if (KIT_ITEMS.contains(item.getId()))
			{
				hasKit = true;
			}
			if (RewardItem.addOwnedBy(item.getId(), owned))
			{
				changed = true;
				log.debug("Found owned Forestry reward from item {}", item.getId());
			}
		}
		return changed;
	}

	private void saveOwned()
	{
		StringBuilder sb = new StringBuilder();
		for (RewardItem reward : owned)
		{
			if (sb.length() > 0)
			{
				sb.append(',');
			}
			sb.append(reward.name());
		}
		configManager.setRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, KEY_OWNED, sb.toString());
	}

	private void setBankBark(int bark)
	{
		if (bark != bankBark)
		{
			bankBark = bark;
			configManager.setRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, KEY_BANK_BARK, bark);
		}
	}

	private void loadProfile()
	{
		Integer bank = readProfileInt(KEY_BANK_BARK);
		bankBark = bank != null ? bank : -1;
		Integer kit = readProfileInt(KEY_KIT_BARK);
		kitBark = kit != null ? kit : -1;
		hasKit = false;
		loadCounts(KEY_KIT_LEAVES, Leaf.class, kitLeaves);
		String savedBankLogs = configManager.getRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, KEY_BANK_LOGS);
		bankLogsKnown = savedBankLogs != null;
		loadCounts(KEY_BANK_LOGS, Log.class, bankLogs);
		loadCounts(KEY_SHOP_LOGS, Log.class, shopLogs);
		history.deserialize(configManager.getRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, KEY_HISTORY));

		owned.clear();
		String saved = configManager.getRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, KEY_OWNED);
		if (saved != null && !saved.isEmpty())
		{
			for (String name : saved.split(","))
			{
				try
				{
					owned.add(RewardItem.valueOf(name.trim()));
				}
				catch (IllegalArgumentException e)
				{
					// a reward removed in a later version; skip it
				}
			}
		}
	}

	/**
	 * Saves counts by type as "OAK:12,MAGIC:3". An empty map is saved as an empty string rather
	 * than unset, so "seen, and empty" stays distinct from "never seen".
	 */
	private <E extends Enum<E>> void saveCounts(String key, Map<E, Integer> counts)
	{
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<E, Integer> entry : counts.entrySet())
		{
			if (sb.length() > 0)
			{
				sb.append(',');
			}
			sb.append(entry.getKey().name()).append(':').append(entry.getValue());
		}
		configManager.setRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, key, sb.toString());
	}

	private <E extends Enum<E>> void loadCounts(String key, Class<E> type, Map<E, Integer> into)
	{
		into.clear();
		String value = configManager.getRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, key);
		if (value == null || value.isEmpty())
		{
			return;
		}
		for (String entry : value.split(","))
		{
			String[] parts = entry.split(":");
			if (parts.length != 2)
			{
				continue;
			}
			try
			{
				int count = Integer.parseInt(parts[1].trim());
				if (count > 0)
				{
					into.put(Enum.valueOf(type, parts[0].trim()), count);
				}
			}
			catch (IllegalArgumentException e)
			{
				// a malformed entry or a type removed in a later version; skip it
			}
		}
	}

	private Integer readProfileInt(String key)
	{
		String value = configManager.getRSProfileConfiguration(ForestryGoalsConfig.CONFIG_GROUP, key);
		if (value == null)
		{
			return null;
		}
		try
		{
			return Integer.parseInt(value);
		}
		catch (NumberFormatException e)
		{
			return null;
		}
	}

	private void checkThresholdNotification()
	{
		boolean nowMet = goal.isMetThreshold();
		if (nowMet && !previouslyMetThreshold)
		{
			notifier.notify(config.thresholdNotification(),
				"You have enough anima-infused bark to purchase your selected Forestry rewards.");
		}
		previouslyMetThreshold = nowMet;
	}

	private static int countItem(ItemContainer container, int itemId)
	{
		if (container == null)
		{
			return 0;
		}
		int count = 0;
		for (Item item : container.getItems())
		{
			if (item.getId() == itemId)
			{
				count += item.getQuantity();
			}
		}
		return count;
	}
}
