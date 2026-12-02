# Stained Glass Blast — Game Design Specification

Status: Initial engineering baseline (2026-12-03)
Product: Native Android puzzle game
Audience: Children, teenagers and adults; low learning curve, meaningful long-run decisions.

## Product direction

A calm, tactile, endless puzzle built around a distinctive loop: sort coloured glass from bottles, fill shaped glass moulds, place the finished pieces on a board, and shatter completed lines. The rules should be teachable in under a minute. Difficulty should emerge from spatial planning and colour sequencing, not from complicated systems.

The default experience is **Endless Journey**. The visible Level is a lightweight progression milestone, not a separate campaign: it advances as the player clears line milestones and introduces a gradually broader shape mix. This avoids forcing players through menus or objectives before they can enjoy the core loop. Structured challenges can be added later without changing the core engine.

## Board and tray

- The board is 8 columns × 8 rows.
- The tray contains exactly three pieces.
- A piece is a fixed-orientation connected shape of 2–4 square cells. No rotation in v1; orientation is visible before selection.
- A placement must keep every cell inside the board and on an empty board cell.
- Pieces remain where placed. There is no falling gravity.
- After a placement, every completed horizontal row and vertical column is detected from the same resulting board state and cleared simultaneously. Intersections are cleared once.
- A fresh tray of three pieces appears only after all three current pieces have been placed.
- The shape generator must avoid dealing a batch that has no legal placement at deal time. It must not promise that every individual piece will fit.

## Bottles and glass moulds

- Five bottles are visible in the standard gameplay layout.
- Each bottle contains four ordered colour units.
- Six initial colours: ruby, sapphire, emerald, amber, amethyst and cyan. Colour identity must also have a secondary symbol/pattern cue so colour perception is never the only way to distinguish a piece.
- Only the topmost contiguous run in a bottle can be poured.
- A pour is legal only into an empty mould or a partially filled mould whose existing colour matches the bottle's exposed colour.
- Each mould is a tray shape. Its number of cells is its capacity; every cell accepts one colour unit.
- A mould locks to its first colour unit. It cannot mix colours.
- A pour transfers the largest possible part of the exposed run that fits in the mould's remaining capacity. Any excess remains in the bottle.
- A partially filled mould persists until it is completed and placed. It is never silently discarded when another piece is placed.
- A completed mould solidifies visually and becomes placeable on the board.

### Input model

- Tap a bottle, then tap a compatible unfinished mould to pour.
- If exactly one mould is compatible, tapping the bottle may resolve directly into that mould; show a short preview/highlight before the pour.
- If more than one mould is compatible, require the player to choose the target.
- Dragging a bottle to a mould may be added as an alternate gesture, but must not be the only way to play.
- Completed pieces support both drag-to-place and tap-piece-then-tap-board placement.
- Invalid actions give a gentle visual cue and do not consume a turn.

## Refill fairness

When a bottle becomes empty, it receives four new colour units from a deterministic, state-seeded generator. A bottle cannot contain a run of more than two identical adjacent colours after a refill. The generator preserves uncertainty and player planning; it must not simply reveal the exact colour needed for every open mould. Future balancing improvements must be covered by deterministic fairness tests before changing this rule.

A move-availability guard runs after each state transition. A limited Flush Bottle booster can refresh a bottle when the player has no useful pour. The engine evaluates remaining legal placements, pours and usable boosters before declaring game over.

## Scoring and progression (v1 defaults; tune after playtesting)

- +1 point per cell successfully placed.
- +10 points per cleared line.
- When multiple lines clear on one placement, award the line value for each line plus a modest simultaneous-clear bonus.
- A combo increases when a line clear follows another line-clearing placement without an intervening non-clear placement; it resets after a placement that clears no line.
- Level advances every 10 total lines cleared. Levels widen the shape generator's eligible shape pool gradually, but never remove the basic 2-cell and 3-cell shapes.
- Best score and current run state persist locally.
- Score constants live in one balance configuration, not scattered through UI code.

## Boosters

- **Hammer:** select a board cell; clear occupied cells in the surrounding 3×3 area. It must clear at least one occupied cell to be valid.
- **Flush Bottle:** select a bottle and replace its four layers using the controlled refill generator.
- Boosters have limited charges. Charges are granted through play milestones; optional rewarded ads may be considered later, but the core game must remain fully playable without ads or network access.
- Game over is checked after considering all valid core actions and any available booster that can legally change the state.

## Game over

The run ends only when:
1. no completed tray piece has a legal board placement;
2. no unfinished mould can accept a legal pour that can advance it toward a placeable completed piece; and
3. no available booster can produce a valid recovery action.

The engine, not the UI, owns this decision. A game-over state must be deterministic and testable.

## Accessibility and comfort

- Pair every colour with a distinct icon, letter, or glass pattern.
- Maintain readable contrast for score, controls and board state.
- Support mute, haptics toggle and reduced-motion preference.
- Use short, purposeful animations; never make an animation block input for long.
- Provide a first-run tutorial with skippable, one-action-at-a-time guidance.
- Layout is portrait-first and responsive to actual available height; do not hard-lock a 9:16 viewport.

## Visual quality bar

The central material is real-looking stained glass, not flat coloured plastic:
- translucent colour with visible thickness and internal depth;
- beveled edges, bright specular reflections and controlled refraction-like highlights;
- subtle variation in the glass body, with no muddy opacity;
- gold/bronze trim used as a frame accent, not as a substitute for glass;
- shattering should create sharp, irregular translucent shards with a bright fracture glint, brief motion and fade; avoid uniform triangles or confetti-like particles.

The Stitch archive is the visual reference. Its screen hierarchy, spacing, typography and palette must be reviewed before the final UI implementation. Where a design conflicts with usability, accessibility or responsive layout, retain its visual intent and correct the implementation.

## Out of scope for the first playable milestone

- Online accounts, cloud saves, leaderboards and multiplayer.
- Paid APIs, subscription gates, energy systems or mandatory ads.
- Complex currencies, crafting, daily quests and multiple game modes.
- Runtime 3D engine. The first version uses native Compose drawing and animation; add external assets only where they materially improve the result.
