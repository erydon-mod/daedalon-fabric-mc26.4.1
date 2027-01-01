# ERYDON Daedalon for Fabric 26.4.1

![Animated ERYDON Daedalon logo](docs/branding/daedalon-logo.gif)

ERYDON Daedalon is ERYDON's standalone collection of detailed OBJ decor for
Minecraft 26.4.1.

Install compat3 builds of any other ERYDON family mods and Collection packs alongside this version.

Daedalon uses native 16x textures. The unified ERYDON Collection 32x and
64x resource packs support Daedalon, ERYDON, and ERYDON Themelios together.
Daedalon does not require or bundle Continuity: its detailed OBJ models already
use a built-in world-aligned repeat-phase renderer.

### Block options

In Creative, point at a decoration and press **J** to rotate the preview and try settings. **Reset** previews defaults. **Apply** submits the edited state and **Cancel** keeps the original. A multi-block decoration edits its owner after checking the affected parts. Right-click with an empty hand or a different item to cycle the primary option. Shift reverses the cycle with an empty hand.

Bulk edits to entasis columns refresh surviving shaft ends on the following server ticks. Directional light follows the surface of plinths and curved OBJ details. Item views use the Collection camera angles.

**Changed in 1.1.11**

Fountain basins now read both saved 1.21.1 plinths and older component lists,
preserving the plinth style, orientation, size and bowl count on upgrade.

**Changed in 1.1.10**

This branch uses Minecraft 26.4.1's item definitions and Fabric's current mesh
and item emitters. Materials and geometry are shared across finishes. Inventory
icons use the vanilla GUI cache, removing an extra CPU rasterization pass during
resource reloads. When you point at an assembled fountain, the game can reuse
the same ordered hit boxes on later picks. Block picking now runs on the server.
Back up old worlds before testing and use matching 26.4.1 builds of every
installed family mod.

**Changed in 1.1.8**

Raised fountain bases now combine all 128 sampled strips before simplifying
their shapes. This reduces startup work and keeps the original collision
and outline boxes for all nine styles and sizes.

**Changed in 1.1.7**

Restored the menu lettering size and baseline used in 1.20.1. The new
TrueType renderer measures the same Cinzel font in different units.

**Changed in 1.1.6**

Version 1.1.6 targets Minecraft 1.21.1. When upgrading from Minecraft 1.20.1,
back up the world first and load a copy. Install matching versions of all mods
that supplied blocks or items in the original save. If you used ERYDON as well,
install [its Fabric 1.21.1 port](https://github.com/erydon-mod/erydon-fabric-mc1.21.1).

**Changed in 1.1.4**

The Pege Fountain has two carved bowls in both Small and Large. One water
bucket fills both bowls and an empty bucket drains them. The stone pattern
matches Louterion's scale. Existing Pege fountains start Small and dry.

Landing on a projecting decoration now uses its visible material for particles.

**Changed in 1.1.3**

The Stamnos, Pithos and Pelike now have hollow interiors. With ERYDON
2.1.3, standard capitals turn with bare square and Gothic shafts.
Glaux keeps smooth highlights on its moving head and feathers with
Iris 1.7.6 and Sodium 0.5.13.

**Changed in 1.1.2**

Seated and hanging lanterns now shield their outer stone from their own
flame. Texture alignment has improved across all three lantern styles,
sculptures, Glaux, architectural carving, urns, finials and Pege.

The 23 updated statues and 13 busts use 41% fewer triangles. Fifteen
statues now rest directly on the supporting surface. Existing placements
will sit lower by the height of the removed base. Separate plinth blocks
are unchanged. Phaeton's wheel has also been removed.

## Install

Use Java 25, Fabric Loader 0.20.1 or later and Fabric API 0.170.1+26.4.1.
Install Daedalon and Fabric API on the server and each player's client.
This port uses the Fabric Renderer API. Private 1.21.1 hooks for Sodium, Iris,
Lithium, Starlight, Axiom, Conquest and EMI are maintained only on the older branch.

This repository is source-available under Oliver's restricted licence. It is
not open-source software; see `LICENSE`. Build-tool licences and branding
attributions for the source repository are listed in
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Fountain droplets

Use `/daedalon fountainParticles high` for four times the fountain liquid drops
and their landing ripples, or `/daedalon fountainParticles normal` for the default.
`/daedalon fountainParticles` reports the saved setting for this computer.
Changes take effect immediately; Normal restores the original particle budgets,
including clearing any remaining High-mode drops. No server work or network
traffic is added. Minecraft's Decreased and Minimal particle settings still apply.
Dome-breaking particles are disabled.

## Finding decorations

Creative search, REI and JEI share Daedalon's material, style and shape
keywords. For example, search for `vase`, `sculpture`, `bench`, `pedestal`,
`column capital`, `marble` or `weathered`; German, Spanish, French and Japanese
keywords work alongside English. Fountain searches include stone plinths that can build
tiered fountains; decorative metal plinths remain outside that group.

Matching block and item tags also support tools and browser tag searches.
Daedalon's decorative stone, metal and flower-pot tags describe appearance;
they do not make decorations into vanilla recipe ingredients or functional pots.
The bundled search vocabulary is generated from the same tag catalogue, so
ordinary search works before joining a server. REI and JEI are optional.

## Development validation

The initial publication checkpoint is recorded in
[the Daedalon 1.0.0 audit](docs/PREPUBLICATION_AUDIT.md).

Use Java 25 and Python 3.13. To run compilation, unit tests, branding and texture checks, run

```sh
python -m pip install -r requirements.txt
./gradlew --no-daemon check
```

Run `./gradlew build` to package the mod and audit its resources.
The retired 1.21.1 adapters and their API-specific tests are preserved in
`src/legacy1211`. The existing game tests and benchmark harness also target
1.21.1 and are outside the 26.4.1 build.

## Exedra curved bench

Exedra is available in all 27 standard and aged stone finishes. Place it at
the default 3m width; the debug stick selects `width=2`, `width=3` or `width=4`,
then **Orientation**, which turns through eight positions in 45° steps. All widths stay 1m high; depth scales with width while preserving
the original footprint proportions (about 1.07m, 1.60m and 2.13m deep). Search for Exedra,
bench, seat or furniture.

Each width uses a pre-sized Blender mesh shared across all materials, with
consistent projected texture density. This is ordinary single-block decor:
24 states covering all eight directions, cached curved selection/collision shapes, no proxy blocks, no
block entity and no ticking. The visible seat and legs can be selected across cell boundaries.
See [building with overlapping decorations](docs/DECOR_INTERACTION.md) for picking and movement.

Source provenance and exact measurements are recorded in
`docs/evidence/exedra-source.json`.

Statues and busts also offer Straight and Diagonal (45°) positions using the
debug stick. Existing sizes, materials and straight placements are preserved;
offset placement follows the chosen direction. See [diagonal decor](docs/DIAGONAL_DECOR.md).

## Fountain particle prototype

Waterlogged fountains with at least one bowl now show a fuller upward jet and
gravity-driven drops from four rim outlets per bowl, ending in brief splashes
at the receiving water level. Changing the assembly, emptying the fountain or
unloading it retires the previous particles. Restart the development client to
test this Java change; no new block state or saved-world data is required.
At full rate each outlet emits every tick, with four drops per tick in the top
jet (8/12/16 total for one/two/three tiers). Droplets vary in size and jet height;
Motion-stretched drops and larger expanding ripples make the flow easier to see.
A stronger top jet and outward-curving spill streams use the same particle-count limits.
Dedicated transparent 64x64 neutral sprites keep drops and splashes colour-matched.
Circular landing ripples lie flat on the receiving water surface, independent of
camera or fountain facing; only airborne drops remain camera-facing.

This first pass uses ordinary lit droplet/ripple particles, not
refractive shader-water geometry or Physics Mod. The drops follow predetermined
bounded ballistic arcs to the pools; they do not yet collide with arbitrary intervening
blocks or players, or form a continuous sheet across the rim. The stone models,
pooled water, collision and debug-stick properties remain unchanged.

In Normal mode the client-only effect is limited to 32 blocks, 768 live particles globally,
320 per fountain and 48 new particles per tick. Decreased particles halves the
per-fountain/global spawn budgets and cadence; Minimal disables the prototype.
Fountain loading events supply the sources, with at most 64 source checks per
tick, instead of world/chunk scans or a server-side ticker.

Fountain sound uses the original Minecraft water clip at its original fountain pitch,
with staggered repeats covering the clip fade-in and fade-out. Up to four fountains
are audible within 16 blocks, with at most two short voices per fountain. It stops when the
water is switched off, a fountain unloads, or you walk away; no server audio
packets or world searches are added. `/daedalon fountainSound off` mutes it and
`/daedalon fountainSound on` restores it. This saved setting is independent of
particle quality and Minecraft's Minimal particles; volume follows Blocks.

Motion inspiration: [Fontana aerating jets](https://fontanafountains.com/products/spray-systems/fountain-nozzles-heads/aerating-jet/)
and [Roman Fountains on flowing-water sound](https://www.romanfountains.com/why-do-water-fountains-make-noise/).

The water clip is referenced from Minecraft rather than copied into the mod.
Each voice lasts about three seconds; repeats overlap halfway through to keep
the familiar water texture without the strong gaps between clips.
