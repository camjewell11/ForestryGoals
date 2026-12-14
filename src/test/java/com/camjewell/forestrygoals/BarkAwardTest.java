package com.camjewell.forestrygoals;

import static org.junit.Assert.assertEquals;
import net.runelite.client.util.Text;
import org.junit.Test;

public class BarkAwardTest
{
	@Test
	public void awardMessagesGiveTheirAmount()
	{
		// Exactly as seen in-game, after the plugin's tag removal.
		assertEquals(12, ForestryGoalsPlugin.barkAwarded(
			Text.removeTags("You've been awarded @mes_hl_blu@12 Anima-infused bark</col>.")));
		assertEquals(11, ForestryGoalsPlugin.barkAwarded(
			Text.removeTags("You've been awarded @mes_hl_blu@11 Anima-infused bark</col>.")));
		// Without the colour code, and with a thousands separator.
		assertEquals(1_250, ForestryGoalsPlugin.barkAwarded("You've been awarded 1,250 Anima-infused bark."));
	}

	@Test
	public void otherMessagesAwardNothing()
	{
		assertEquals(0, ForestryGoalsPlugin.barkAwarded("You collect a pheasant egg."));
		assertEquals(0, ForestryGoalsPlugin.barkAwarded("You successfully disarm the trap."));
		assertEquals(0, ForestryGoalsPlugin.barkAwarded(
			"Some oak leaves fall to the ground and you place them into your Forestry kit."));
	}
}
