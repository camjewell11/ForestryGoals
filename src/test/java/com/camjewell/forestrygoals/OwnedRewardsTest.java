package com.camjewell.forestrygoals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

public class OwnedRewardsTest
{
	/**
	 * Ticks the log basket, the Forestry hat and ritual mulch (5,000 + 1,250 + 150 bark).
	 */
	private static final ForestryGoalsConfig CONFIG = new ForestryGoalsConfig()
	{
		@Override
		public boolean trackLogBasket()
		{
			return true;
		}

		@Override
		public boolean trackForestryHat()
		{
			return true;
		}

		@Override
		public boolean trackRitualMulch()
		{
			return true;
		}
	};

	private static Set<RewardItem> ownedBy(int itemId)
	{
		Set<RewardItem> owned = EnumSet.noneOf(RewardItem.class);
		RewardItem.addOwnedBy(itemId, owned);
		return owned;
	}

	@Test
	public void forestryOutfitProvesTheLumberjackPieceToo()
	{
		assertEquals(EnumSet.of(RewardItem.FORESTRY_HAT, RewardItem.LUMBERJACK_HAT),
			ownedBy(ItemID.FORESTRY_LUMBERJACK_HAT));
		assertEquals(EnumSet.of(RewardItem.LUMBERJACK_TOP), ownedBy(ItemID.RAMBLE_LUMBERJACK_TOP));
	}

	@Test
	public void forestryBasketProvesBasketAndBrace()
	{
		assertEquals(EnumSet.of(RewardItem.LOG_BASKET, RewardItem.LOG_BRACE), ownedBy(ItemID.FORESTRY_BASKET_OPEN));
		assertEquals(EnumSet.of(RewardItem.LOG_BRACE), ownedBy(ItemID.FORESTRY_STURDY_HARNESS));
	}

	@Test
	public void usedUpRewardsAreRecognisedByWhatTheyBecame()
	{
		assertEquals(EnumSet.of(RewardItem.FELLING_AXE_HANDLE), ownedBy(ItemID.DRAGON_AXE_2H));
		assertEquals(EnumSet.of(RewardItem.GOLDEN_PHEASANT_EGG), ownedBy(ItemID.SKILLPET_WC_PHEASANT));
		assertEquals(EnumSet.of(RewardItem.FOX_WHISTLE), ownedBy(ItemID.SKILLPET_WC_FOX));
		assertEquals(EnumSet.of(RewardItem.CLOTHES_POUCH), ownedBy(ItemID.FORESTRY_CLOTHES_POUCH));
	}

	@Test
	public void consumablesAndCurrencyProveNothing()
	{
		assertTrue(ownedBy(ItemID.FORESTRY_SAWMILL_VOUCHER).isEmpty());
		assertTrue(ownedBy(ItemID.FORESTRY_SECATEURS_BLADE).isEmpty());
		assertTrue(ownedBy(ItemID.GATHERING_EVENT_SAPLING_MULCH).isEmpty());
		assertTrue(ownedBy(ItemID.FORESTRY_CURRENCY).isEmpty());
		assertTrue(ownedBy(ItemID.FORESTRY_KIT).isEmpty());
		assertTrue(ownedBy(-1).isEmpty());
	}

	@Test
	public void ownedRewardsDropOutOfTheGoal()
	{
		Goal goal = new Goal();
		goal.recalculate(CONFIG, 500, 0, EnumSet.noneOf(RewardItem.class), Collections.emptyMap());
		assertEquals(6_400, goal.getBarkGoal());
		assertTrue(goal.getSkippedOwned().isEmpty());

		goal.recalculate(CONFIG, 500, 0, EnumSet.of(RewardItem.LOG_BASKET), Collections.emptyMap());
		assertEquals(1_400, goal.getBarkGoal());
		assertEquals(2, goal.getSelected().size());
		assertEquals(1, goal.getSkippedOwned().size());
		assertFalse(goal.isMetThreshold());
	}

	@Test
	public void everythingOwnedLeavesOnlyTheConsumable()
	{
		Goal goal = new Goal();
		goal.recalculate(CONFIG, 200, 0, EnumSet.allOf(RewardItem.class), Collections.emptyMap());
		// Ritual mulch is a consumable: you're never "done" owning it.
		assertEquals(1, goal.getSelected().size());
		assertEquals(150, goal.getBarkGoal());
		assertTrue(goal.isMetThreshold());
	}
}
