# Fire Bolt workshop

[Design goal and open decisions](https://github.com/Tyr-Development/Creatures-of-the-Night/issues/12)

A book carries an executable spell. Research belongs to the player and determines what they can **write**. A level 1 player can cast a level 5 author's program. Energy and Matter advance independently of one another and of any XP system.

This is a first playable experiment for NeoForge 1.21.1. It needs neither Progression nor Full Stack. Vanilla books and arrows stand in for future implements and delivery. The workshop uses chat instead of a custom screen. The sample items, effects and costs are provisional.

## Try it in an authorized test world

1. Have an operator give themselves a primer with `/loot give @s loot tyr_creatures_of_the_night:spellcraft/primer`, then hand it to the tester. The table is available to packs. No existing loot pool changes.
2. Hold the book in your main hand. Right-click into open air, aiming at a safe backstop away from players, animals and flammable targets. Fire Bolt shoots a burning arrow. No research is needed to cast.
3. Run `/cotn`. Clickable actions fill the chat box. Check the held books and press Enter to confirm. All workshop actions are player commands. The server reads your current inventory when the command runs.
4. To study, hold a prepared spellbook in your main hand and the indicated sample in your offhand. One sample is consumed on success in survival. Keep valuable named or modified samples out of the offhand. Creative requires the sample but retains it.
5. To preserve a book, put it away before composing. Compose onto a single unmodified vanilla book or replace a prepared spell. Tuning and programming edit a prepared book. A new composition resets parameters and bindings.

### Walkthrough

| Realm level | Example action | What changes |
| --- | --- | --- |
| 1 · Practitioner | Use the primer | The finished spell works. Studying the book's display alone teaches nothing. |
| 2 · Composer | Study a fire charge with `/cotn study energy fire`, then `/cotn bolt fire` | Learning a noun includes Bolt for that Realm in this trial. A feather and `/cotn study energy fan` add the Fan form. Try `/cotn fan fire`. |
| 3 · Designer | Study blaze powder with `/cotn study energy power`, then `/cotn tune power 3` | Power accepts 1–4. Speed stays locked until you study sugar with `/cotn study energy speed`. Speed accepts 1–3. Both default to 2. |
| 4 · Architect | Study an amethyst shard with `/cotn study energy create` and a piston with `/cotn study energy move`. Run `/cotn create fire move left right`. | After at least one control, both principles unlock guided reconstruction. One to three directions are allowed. Choose forward, left, right, back or loft. Forward alone reproduces Bolt. Left, forward and right reproduce Fan. |
| 5 · Programmer | Study a comparator with `/cotn study energy logic`. Try `/cotn program sneak look up 0.5 * + look select`. | The spell now uses the current caster's aim. Sneaking lobs the projectile, standing fires straight ahead. Vanilla gravity still applies. |

### Other nouns and Realms

| Realm | Topic | Sample | Prototype payload |
| --- | --- | --- | --- |
| Energy | fire | Fire charge | Burning arrow |
| Energy | lightning | Lightning rod | Marks the target with Glowing, no world lightning |
| Matter | stone | Stone | Extra base damage |
| Matter | ice | Ice | Slowness |

Study each noun separately, e.g. `/cotn study matter ice`. All other samples repeat independently in each Realm. Discoveries use the player's persisted NeoForge data. There is no research reset command. Use fresh test players for clean runs.

### A program that uses someone else's spell

Ask a second player to compose Ice Bolt on a separate book. With Energy 5 and Matter 1, hold your programmable Fire Bolt in the main hand and their Ice Bolt in the offhand. Run `/cotn bind`. Give the original Ice Bolt back. Sneaking now invokes the stored Ice Bolt instead of the main working, even if that working also tests sneak. Standing fires the primary spell. There is one binding slot and no nesting. Editing the primary keeps the other working intact.

Give the bound book to a third, untrained player. Both modes should still work. Tuning, programming and recomposing from locked parts should fail. No research travels with an item. Reload and check the books and each player's research again.

## Programming reference

`/cotn program` replaces the primary Move expressions. Separate up to three expressions with a semicolon. Every expression is a postfix calculation that must produce one vector.

- `look`, `right`, `up` supply the current look vector, horizontal right vector and world up.
- `health` supplies current health points. `sneak` is a boolean. Decimal constants range from −32 to 32.
- `+` adds two numbers or two vectors. `*` multiplies numbers or scales a vector by a number. `<` compares numbers.
- `condition yes no select` chooses between two values of the same type.
- `look right 0.3 * + ; look right -0.3 * +` fires a pair to either side. `health 10 < up look select` shoots upward below five hearts.

Each expression has at most 32 tokens and 128 characters. The whole expression list allows 230 characters. There are no loops or arbitrary commands. Type errors fail before writing. Directions are normalized so scaling cannot bypass Speed. A zero direction cancels the volley before launch.

## Scope and cleanup

Power sets vanilla arrow base damage. Actual damage also depends on velocity and impact. The prototype uses the vanilla book cooldown shared by a player's books, in ticks, equal to 10 + projectile count × (3 × power + 2 × speed). This only exercises one price. It does not implement Tass, Quintessence, casting time, buyoffs, discounts, the research minigame, permanent creation, Awakening or the full programming language. No new item, recipe, creative tab or viewer integration is registered.

Discard test books and restore the disposable world after testing. Check interaction with other book handlers, multiplayer synchronization, death and relog in live QA. Automated loader tests cover command registration, native loot decoding, saved book round trips, construction rights and program evaluation. They do not launch the game or test combat.
