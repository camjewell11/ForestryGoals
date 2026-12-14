# Forestry Goals

A RuneLite plugin that predicts how many more Forestry events it'll take to reach a Woodcutting
level goal, or to afford the Forestry Shop rewards you're saving anima-infused bark for.

Sibling of [Guardians of the Rift Goals](../GotRGoals), [Mage Training Arena Goals](../MageTrainingArenaGoals)
and [Motherlode Mine Goals](../MLMGoals), with the same overlay layout.

## How it works

Everything is off by default. Turn on **Track level goal** for the level overlay, tick a reward for
the bark overlay, and turn on **Show estimates overlay** for the events-remaining overlay.

- **Reward Tracking** (config): a checkbox for everything the Forestry Shop sells for bark. Tick
  several to track their *combined* bark cost and the logs they need. Other materials (an iron
  bar, a herb, the Lumberjack piece a Forestry piece is made from) aren't tracked.
  - Lumberjack hat (1,200), top (1,500), legs (1,300), boots (1,000)
  - Forestry hat, top, legs, boots (1,250 each, plus the matching Lumberjack piece)
  - Log basket (5,000), Log brace (3,000), Clothes pouch blueprint (10,000), Cape pouch (2,500)
  - Felling axe handle (10,000), Twitcher's gloves (5,000), Funky shaped log (15,000)
  - Golden pheasant egg (75,000), Fox whistle (75,000)
  - Consumables, each a **quantity** rather than a checkbox (0 leaves it out): Secateurs blades
    (20 each), Ritual mulch (150 each), packs of 10 Sawmill vouchers (150 a pack). Bark and logs
    are multiplied by the quantity.
  - The Forestry kit is left out: it's free.
- **Owned rewards are skipped**, so you can tick everything and the total only counts what you
  still need. The overlay shows how many it skipped (or *All owned*); turn off **Show owned
  rewards** to hide that. Consumables are never skipped.
  - A reward counts as owned once it's seen in your inventory, worn equipment, bank or Forestry
    kit, *or* once what it turns into is seen: a Forestry outfit piece proves its Lumberjack piece,
    a Forestry basket proves the log basket and log brace, a sturdy harness proves the log brace,
    any felling axe proves the handle, the pheasant or fox pet proves the egg or whistle.
  - The clothes pouch and cape pouch have no item once attached to the kit, so they're also
    counted owned when an outfit piece or a Woodcutting cape is seen stored in the kit.
  - Owned rewards are remembered per character and never forgotten on their own, since most are
    used up into something else. **Forget owned rewards** clears them (it unticks itself).
- **Level Goal** (config): a target Woodcutting level (default 0, meaning *your next level*), or an
  exact **Target XP** for anything past 99. Turn off **Show level overlay** to keep the goal only
  as a row in the estimates overlay.
- **Bark** is your inventory, plus your Forestry kit and bank as of the last time each was seen.
  Bark put in a deposit box is added to the remembered bank count. **Use manual total** switches
  to a typed-in value.
- **Logs**: under the bark bar, one line per kind of log the ticked rewards need, as owned/needed,
  green once covered. Owned logs (noted or not) are your inventory, your bank as of the last time
  you opened it (plus anything put in a deposit box since), and the Forestry Shop's log storage as
  last seen. Logs in a log basket can't be counted. Turn off **Show logs needed** to hide them.
- **Forestry kit contents**: the bark stored in the kit, as last seen. The Forestry basket shares
  the kit's storage, so this covers it too, and it doesn't matter whether the kit is worn or
  carried. Turn on **Show kit leaves** to also list each kind of leaves (plain, oak, willow, maple,
  yew, magic); it's off by default since no shop reward costs leaves. Turn off **Show kit
  contents** to hide the section.
  - The game only sends the kit's contents when you open it, not as things go in. Leaves dropping
    into the kit while you chop are added from their chat message ("Some oak leaves fall to the
    ground and you place them into your Forestry kit."), one leaf each, as are leaves some events
    award in bulk at the end ("You've been awarded 20 piles of Oak leaves which you put into your
    Forestry kit."). Opening the kit resets the count to the real one. Leaves are only followed once the kit has been opened at least once. Until the kit has been looked inside,
  the overlay says *check kit*.
- **Overlays** (150px wide by default, resizable): a **level** overlay with the Woodcutting XP bar,
  and a **reward** overlay with the reward header (icon, name, % complete), a bark bar, your
  **bark per hour**, the logs needed, the bark from the event in progress, and the kit contents. **Only show while woodcutting** (on by
  default) hides them unless you've gained Woodcutting XP or bark in the last 5 minutes.
- **Completion Estimates** (second overlay), counted in **Forestry events**.
  - **Rewards**: bark remaining divided by your **average bark per event**, or, if it's further
    away, any log you're still short of divided by the **logs of that kind you chop per event**.
    Logs are counted from "You get some oak logs." over the same events (chopping between events
    included). A log you're short of but haven't chopped recently can't be estimated, so the
    figure is a minimum, shown with a `+` (or *chop logs* once the bark is covered).
  - **Level**: XP remaining divided by your **average Woodcutting XP per event**, which includes
    the chopping between events.
  - Bark per event varies too much by event and by how many people join in to guess, so until an
    event is recorded the rows say *finish an event*.
  - **Hover** the estimates overlay to see what the numbers are based on, including each log
    you're short of with your rate for it, and which log (if any) is holding the goal back.
  - **Events to average** (default 10) sets how many recent events the averages cover. History is
    saved per character, so it survives restarts.
  - **Show time estimates** adds `(~X h)`: bark still needed divided by your **bark per hour**,
    or a short log divided by your rate for it if that's further (XP still needed by your XP per
    hour, for the level). The rates are total bark (or XP) over
    total active time across your recent timed events, so a short event with a lucky payout
    doesn't count for more than its share. Time only counts within 3 minutes of your last
    Woodcutting XP or bark, so breaks don't inflate it, and it includes the chopping between
    events. Bark per hour also shows on the reward overlay (**Show bark per hour**) and in the
    tooltip, with XP per hour.
  - **Reset averages** forgets every recorded event (it unticks itself).

### How events are recognised

There's no event-ended signal to read, so events are recognised from the bark they award. Each
award posts a chat message with its amount ("You've been awarded 12 Anima-infused bark.", e.g. one
per poacher trap disarmed), so an event is a burst of awards, then nothing until the next event (at
least 40 seconds later, plus its own length). Awards more than a minute apart are separate events.
Each recorded event covers the stretch from the previous event's last award to its own last award.

Spending bark, banking it or moving it in and out of the kit never posts an award, so it can't be
mistaken for an event. The first event after logging in or turning the plugin on is recorded
without XP or time, since its stretch started before tracking did.

Bark is awarded straight into the Forestry kit (worn or carried), whose contents the game only sends
when it's opened, so each award is also added to the kit's bark as it arrives. Without a kit the
bark goes to the inventory, which is counted directly.

## Not yet verified in-game

- The bark award message has been seen from Poachers (one per trap) and Struggling Sapling (one per
  mulch, plus a bonus at the end). Pheasant Control egg collection posted no award as the eggs
  were picked up; events that pay out some other way, with different wording, would be missed.
- An event that pays out bark with a gap of more than a minute in the middle would be recorded as
  two events.
- Logs are unnoted through their item definition, and bank placeholders are skipped. The Forestry
  Shop's log storage is read from `InventoryID.FORESTRY_SHOP_LOG_STORAGE`, which may only arrive
  when that storage is opened.
- The Ritual mulch icon uses `ItemID.GATHERING_EVENT_SAPLING_MULCH`, the only non-staged mulch in
  gameval.

## Running the dev client

```
./gradlew run
```

Follow the [Using Jagex Accounts](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts)
instructions to log in to the development client.

## License

BSD 2-Clause, see [LICENSE](LICENSE).
