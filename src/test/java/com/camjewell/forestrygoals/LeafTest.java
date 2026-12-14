package com.camjewell.forestrygoals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class LeafTest
{
	@Test
	public void kitDropMessagesNameTheLeaf()
	{
		// Seen in-game.
		assertEquals(Leaf.OAK, Leaf.fromKitDropMessage(
			"Some oak leaves fall to the ground and you place them into your Forestry kit."));
		assertEquals(Leaf.YEW, Leaf.fromKitDropMessage(
			"Some yew leaves fall to the ground and you place them into your Forestry kit."));
		// Not yet seen in-game, but the same pattern.
		assertEquals(Leaf.MAGIC, Leaf.fromKitDropMessage(
			"Some magic leaves fall to the ground and you place them into your Forestry kit."));
		assertEquals(Leaf.LEAVES, Leaf.fromKitDropMessage(
			"Some leaves fall to the ground and you place them into your Forestry kit."));
	}

	@Test
	public void bulkLeafAwardsGiveTheLeafAndAmount()
	{
		// Exactly as seen in-game at the end of a Struggling Sapling, after tag removal.
		java.util.Map.Entry<Leaf, Integer> award = Leaf.fromKitAwardMessage(net.runelite.client.util.Text.removeTags(
			"You've been awarded @mes_hl_blu@20</col> piles of @mes_hl_blu@Oak leaves</col> which you put into your "
				+ "Forestry kit."));
		assertEquals(Leaf.OAK, award.getKey());
		assertEquals(Integer.valueOf(20), award.getValue());

		award = Leaf.fromKitAwardMessage("You've been awarded 1 pile of Leaves which you put into your Forestry kit.");
		assertEquals(Leaf.LEAVES, award.getKey());
		assertEquals(Integer.valueOf(1), award.getValue());
	}

	@Test
	public void barkAwardsAreNotLeafAwards()
	{
		assertNull(Leaf.fromKitAwardMessage("You've been awarded @mes_hl_blu@12 Anima-infused bark."));
		assertNull(Leaf.fromKitDropMessage("You've been awarded @mes_hl_blu@12 Anima-infused bark."));
	}

	@Test
	public void otherMessagesAreIgnored()
	{
		assertNull(Leaf.fromKitDropMessage("You get some oak logs."));
		assertNull(Leaf.fromKitDropMessage("Some oak leaves fall to the ground."));
		assertNull(Leaf.fromKitDropMessage(
			"Some teak leaves fall to the ground and you place them into your Forestry kit."));
	}
}
