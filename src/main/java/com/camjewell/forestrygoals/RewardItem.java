package com.camjewell.forestrygoals;

import java.util.Set;
import net.runelite.api.gameval.ItemID;

/**
 * Everything the Friendly Forester's Forestry Shop sells for anima-infused bark, and its bark cost.
 * Most also cost logs or other materials; only the bark is tracked. The free Forestry kit is left
 * out, since a 0-bark goal is met before it starts.
 *
 * Names in gameval differ from the in-game names: {@code RAMBLE_LUMBERJACK_*} is the Lumberjack
 * outfit (originally from Temple Trekking), and {@code FORESTRY_LUMBERJACK_*} is the Forestry
 * outfit made from it.
 *
 * Rewards the player already owns drop out of the tracked total (see {@link ForestryGoalsPlugin}).
 * The three consumables have no owning items, so they're never skipped: they're bought again and
 * again.
 */
public enum RewardItem
{
	NONE("None", -1, 0),

	// Owning a Forestry outfit piece means its Lumberjack piece was owned too: it's used up making it.
	LUMBERJACK_HAT("Lumberjack hat", ItemID.RAMBLE_LUMBERJACK_HAT, 1_200,
		ItemID.RAMBLE_LUMBERJACK_HAT, ItemID.FORESTRY_LUMBERJACK_HAT),
	LUMBERJACK_TOP("Lumberjack top", ItemID.RAMBLE_LUMBERJACK_TOP, 1_500,
		ItemID.RAMBLE_LUMBERJACK_TOP, ItemID.FORESTRY_LUMBERJACK_TOP),
	LUMBERJACK_LEGS("Lumberjack legs", ItemID.RAMBLE_LUMBERJACK_LEGS, 1_300,
		ItemID.RAMBLE_LUMBERJACK_LEGS, ItemID.FORESTRY_LUMBERJACK_LEGS),
	LUMBERJACK_BOOTS("Lumberjack boots", ItemID.RAMBLE_LUMBERJACK_BOOTS, 1_000,
		ItemID.RAMBLE_LUMBERJACK_BOOTS, ItemID.FORESTRY_LUMBERJACK_BOOTS),
	FORESTRY_HAT("Forestry hat", ItemID.FORESTRY_LUMBERJACK_HAT, 1_250, ItemID.FORESTRY_LUMBERJACK_HAT),
	FORESTRY_TOP("Forestry top", ItemID.FORESTRY_LUMBERJACK_TOP, 1_250, ItemID.FORESTRY_LUMBERJACK_TOP),
	FORESTRY_LEGS("Forestry legs", ItemID.FORESTRY_LUMBERJACK_LEGS, 1_250, ItemID.FORESTRY_LUMBERJACK_LEGS),
	FORESTRY_BOOTS("Forestry boots", ItemID.FORESTRY_LUMBERJACK_BOOTS, 1_250, ItemID.FORESTRY_LUMBERJACK_BOOTS),

	// A Forestry basket is a log basket, a sturdy harness (made from the log brace) and a kit.
	LOG_BASKET("Log basket", ItemID.LOG_BASKET_CLOSED, 5_000,
		ItemID.LOG_BASKET_CLOSED, ItemID.LOG_BASKET_OPEN,
		ItemID.FORESTRY_BASKET_CLOSED, ItemID.FORESTRY_BASKET_OPEN),
	LOG_BRACE("Log brace", ItemID.FORESTRY_LOG_BRACE, 3_000,
		ItemID.FORESTRY_LOG_BRACE, ItemID.FORESTRY_STURDY_HARNESS,
		ItemID.FORESTRY_BASKET_CLOSED, ItemID.FORESTRY_BASKET_OPEN),
	// Once attached to the kit the pouch has no item of its own; the plugin also counts it owned
	// when an outfit piece is seen stored in the kit, which only the pouch allows.
	CLOTHES_POUCH("Clothes pouch blueprint", ItemID.FORESTRY_CLOTHES_POUCH_BLUEPRINT, 10_000,
		ItemID.FORESTRY_CLOTHES_POUCH_BLUEPRINT, ItemID.FORESTRY_CLOTHES_POUCH),
	// Likewise counted owned when a Woodcutting cape is seen stored in the kit.
	CAPE_POUCH("Cape pouch", ItemID.FORESTRY_CAPE_POUCH, 2_500, ItemID.FORESTRY_CAPE_POUCH),
	FELLING_AXE_HANDLE("Felling axe handle", ItemID.FORESTRY_2H_AXE_HANDLE, 10_000,
		ItemID.FORESTRY_2H_AXE_HANDLE,
		ItemID.BRONZE_AXE_2H, ItemID.IRON_AXE_2H, ItemID.STEEL_AXE_2H, ItemID.BLACK_AXE_2H,
		ItemID.MITHRIL_AXE_2H, ItemID.ADAMANT_AXE_2H, ItemID.RUNE_AXE_2H, ItemID.DRAGON_AXE_2H,
		ItemID.CRYSTAL_AXE_2H, ItemID.CRYSTAL_AXE_2H_INACTIVE, ItemID._3A_AXE_2H),
	TWITCHERS_GLOVES("Twitcher's gloves", ItemID.FORESTRY_GLOVES, 5_000, ItemID.FORESTRY_GLOVES),
	// Used up on the beaver pet to unlock its recolours, leaving nothing behind to see.
	FUNKY_SHAPED_LOG("Funky shaped log", ItemID.FORESTRY_FUNKY_SHAPED_LOG, 15_000, ItemID.FORESTRY_FUNKY_SHAPED_LOG),

	SECATEURS_BLADE("Secateurs blade", ItemID.FORESTRY_SECATEURS_BLADE, 20),
	RITUAL_MULCH("Ritual mulch", ItemID.GATHERING_EVENT_SAPLING_MULCH, 150),
	SAWMILL_VOUCHERS("Sawmill vouchers", ItemID.FORESTRY_SAWMILL_VOUCHER, 150),

	// Each is used on the beaver pet, turning it into the pheasant or fox.
	GOLDEN_PHEASANT_EGG("Golden pheasant egg", ItemID.FORESTRY_PHEASANT_PET_EGG, 75_000,
		ItemID.FORESTRY_PHEASANT_PET_EGG, ItemID.SKILLPET_WC_PHEASANT),
	FOX_WHISTLE("Fox whistle", ItemID.FORESTRY_FOX_PET_WHISTLE, 75_000,
		ItemID.FORESTRY_FOX_PET_WHISTLE, ItemID.SKILLPET_WC_FOX);

	private final String itemName;
	private final int itemId;
	private final int barkCost;
	private final int[] ownedItemIds;

	/**
	 * @param itemId       the icon shown in the overlay header
	 * @param ownedItemIds items that mean the player already has this reward: the item itself, an
	 *                     open variant, or what it's turned into once used. Empty for consumables.
	 */
	RewardItem(String itemName, int itemId, int barkCost, int... ownedItemIds)
	{
		this.itemName = itemName;
		this.itemId = itemId;
		this.barkCost = barkCost;
		this.ownedItemIds = ownedItemIds;
	}

	public String itemName()
	{
		return itemName;
	}

	public int itemId()
	{
		return itemId;
	}

	public int barkCost()
	{
		return barkCost;
	}

	/**
	 * @return true for rewards bought again and again, which are never skipped as owned
	 */
	public boolean isConsumable()
	{
		return this != NONE && ownedItemIds.length == 0;
	}

	/**
	 * Adds every reward the given item proves the player owns. One item can prove several: a
	 * Forestry basket holds both the log basket and the harness made from the log brace.
	 *
	 * @return true if anything was added
	 */
	static boolean addOwnedBy(int itemId, Set<RewardItem> owned)
	{
		boolean added = false;
		for (RewardItem reward : values())
		{
			for (int id : reward.ownedItemIds)
			{
				if (id == itemId)
				{
					added |= owned.add(reward);
					break;
				}
			}
		}
		return added;
	}
}
