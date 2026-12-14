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
	public void otherMessagesAreIgnored()
	{
		assertNull(Leaf.fromKitDropMessage("You get some oak logs."));
		assertNull(Leaf.fromKitDropMessage("Some oak leaves fall to the ground."));
		assertNull(Leaf.fromKitDropMessage(
			"Some teak leaves fall to the ground and you place them into your Forestry kit."));
	}
}
