# Kairo Addons: the contract (version 1)

This is the one description of how Kairo addons work that **Kairo**, the **Kairo Launcher** and this repository all
follow. If two of them disagree, this file is right and the code is wrong.

An **addon** is a small separate mod that adds things to Kairo and Kairo Void (a menu look, mods, HUD elements) through
sockets Kairo provides. The launcher lists the official addons, installs them, turns them on and off per edition and
starts the game with the chosen ones. Addons can also be installed by hand.

Words used below: **MUST** is a rule; **SHOULD** is the recommended way, with room for a better one that gives the same
result.

## 1. Who does what

| Part | Its job |
|---|---|
| **Kairo / Kairo Void** (`Mordsome/Kairo`) | Provides the sockets (`dev.mordo.kairo.api`), loads every addon Fabric hands it, and stays working whatever an addon does. Knows nothing about the launcher. |
| **This repository** (`Mordsome/KairoAddons`) | Holds the source of every official addon and publishes them as GitHub releases with a catalogue. |
| **Kairo Launcher** (`Mordsome/KairoLauncher`) | Reads the catalogue, downloads and verifies addons, remembers the player's choices, and starts the game with the right ones. Never runs or reads addon code. |

Only Mordsome publishes addons here. Other people can write addons with the same sockets and share the jar themselves
(it installs by hand, see 6), but nothing gets into the launcher's list except through this repository's releases.

## 2. What an addon is

A Fabric mod jar, built from this repository, that:

- has the mod id `kairo-addon-<id>`, where `<id>` is the addon's id: lower-case letters, digits and dashes, starting
  with a letter or digit, at most 40 characters (`plastic-menus`);
- is named `kairo-addon-<id>-<version>.jar`, with a `MAJOR.MINOR.PATCH` version (see "Jar names" below for a newer
  Minecraft);
- depends on `kairo` (both editions have that mod id) and on the Minecraft version it was built for;
- names its entry class under the `kairo:addon` entrypoint, and says which sockets version it needs and which editions
  it is for:

```json
"entrypoints": { "kairo:addon": ["dev.mordo.kairo.addons.plastic.PlasticMenus"] },
"depends": { "fabricloader": ">=0.20.1", "minecraft": "~26.3", "kairo": ">=0.3.0" },
"custom": { "kairo:addon": { "api": 1, "editions": ["kairo", "void"], "conflicts": [] } }
```

`conflicts` (optional, since Kairo 0.4.0) lists the ids of addons this one doesn't go together with (Kairo 98 lists
Themes, Plastic Menus and Command Bar: they would fight over the same look and menu). A clash counts both ways. If two
clashing addons end up in the game anyway, **the one that lists the other wins** and the other isn't loaded (a line in
the log says why).

Rules for every addon (MUST):

1. **Only add.** An addon registers new things through the sockets. It never replaces, patches or reaches into Kairo's
   or another addon's code (no mixins into `dev.mordo.kairo`, no reflection on it). A purely visual mixin into
   Minecraft's own rendering is allowed (Kairo 98's choppy hand animation is one); it must chain with others (no
   `@Overwrite`, no `@Redirect` on calls Kairo might change too).
2. **Unique names.** Everything it registers (looks, mods, settings) has an id starting with its own addon id, so two
   addons can never collide.
3. **Kairo's rules.** Visual and client-side only: no cheats, no automation, no packets, nothing sent anywhere, no
   downloads. Respect Fewer flashes and Reduce motion.
4. **No bundled mods**, and nothing an addon needs except Kairo and Minecraft.

These rules are what makes any set of addons work together: each one only adds entries to lists, and where only one
entry can be in use at a time (the menu look), Kairo shows a chooser.

### Jar names (fixed, never change them)

| Jar | Name |
|---|---|
| For Minecraft 26.3 | `kairo-<version>.jar`, `kairo-void-<version>.jar`, `kairo-addon-<part>-<version>.jar` |
| For any newer Minecraft | `kairo-mc26.4-<version>.jar`, `kairo-void-mc26.4-<version>.jar`, `kairo-addon-<part>-mc26.4-<version>.jar` |

`26.4` is the Minecraft line (26.4.1 is on it too). Kairo 0.4.0's updater and launcher 0.2.0 don't check the Minecraft
version, but they only match the first kind, so they never take a jar for a newer one. A name like
`kairo-0.6.0+26.4.jar` would break that. Kairo and the launcher both have a test that runs the old rules over the new names.

### Kairo parts (since Kairo 0.5.0)

Three addons are **Kairo parts**: Animations, Combat Effects and Music. They are built in Mordsome/Kairo, not here, and
are the one exception to rule 1: a part may use Kairo's internals and its own mixins, because it is Kairo's own code.
That ties each part to **one Kairo version**: it says which in `custom.kairo:part.kairo` (`"0.5.0"`), and with any
other Kairo its mixins don't apply and Kairo skips it with a toast, so the game always starts. A part's version is
`2.<Kairo minor>.<Kairo patch>` (Kairo 0.5.0's are 2.5.0), always above the old unlock-only 1.0.0. Its jar is
published on Kairo's own release (listed in that release's `SHA256SUMS.txt`); this repository's catalogue lists it with
its `addon.json` and icon and takes the jar from there. Kairo Void has Animations and Combat Effects built in; Music is
an addon in both editions.

In this repository a part is a folder in `addons/` with only `addon.json`, `icon.png` and `preview.jpg`, and `"from": "kairo-release"`
in its `addon.json`; its `kairo` field is the one exact Kairo version (`"0.5.0"`). `./gradlew catalogue` takes its jar
from `libs/parts/` (CI puts the part jars and Kairo's `SHA256SUMS.txt` there from the same Kairo release it builds
against), checks it against that `SHA256SUMS.txt` and its own `fabric.mod.json` (id, version, part and Kairo version),
and lists it like any other addon. Because a part goes with one Kairo version, every Kairo release that changes the
parts' version needs a new catalogue release, made after that Kairo release is out.

## 3. The sockets (inside Kairo)

Package `dev.mordo.kairo.api`, version **1** (`Addons.API_VERSION`), in Kairo 0.3.0 and later:

| Socket | What it adds |
|---|---|
| `AddonRegistrar.menuLook(MenuLook)` | A look for the menus: how panels, ring segments and the backdrop are drawn, and since Kairo 0.4.0 every control too (buttons, cards, fields, tabs, popups, toasts, Minecraft's own buttons). The player picks one in Look → Themes; a look seen for the first time is picked once. A look can have its own options. Since Kairo 0.4.0 a look may also ask for a text colour (`textColor`, for light surfaces), draw a desktop behind the main menu (`desktop`), and repaint Minecraft's own GUI images (`repaints`, `repaint`): Kairo reads each image from the game, the look changes its pixels, and Kairo keeps the result in a resource pack it writes itself, so no Mojang image is ever shipped in an addon. Inventory glass and the Hotbar mod step aside while such a look is in use. A look can also have window buttons (`windowButton`: Kairo closes the menu or makes it fill the screen; since Kairo 0.5.0 `roomAbove` keeps room for a title bar drawn above a menu that fills the screen), and its own loading screen (`loadingBackground`, `loading`; drawn with plain filled rectangles only, since the first loading screen comes before any shaders or fonts). A change of the look's colours that repaints the same images is written straight to the GPU, without a reload. Since Kairo 0.4.1 a look may also say which text colour goes on each surface (`textColorOn(tint, stroke)`, given the tint and stroke Kairo drew that surface with; 0 keeps `textColor`), so a look can invert some surfaces (a black picked item on light cards) and keep their text readable. Kairo asks for it for every surface it draws through the look, the ring and Minecraft's own buttons included. |
| `AddonRegistrar.hudLook(HudLook)` | Kairo 0.4.0 and later. A look for the HUD: how the box behind each HUD mod and each key of Keystrokes is drawn (only the box; text and icons stay the mod's own). A menu look and a HUD look with the **same id** are one **theme**: Since Kairo 0.5.0 Look → Themes shows it as one card and picking it sets both (Visuals → Theme before 0.5.0). The card shows the theme's picture if its jar ships one (see "Theme pictures" below), else the look's own live scene. An addon theme keeps the player's colour. One object may implement both interfaces; its options are then saved and listed once. A look seen for the first time is picked once. |
| `AddonRegistrar.homeMenu(HomeMenu)` | Kairo 0.4.0 and later. A different home for the menu: what Right Shift opens instead of the ring, and where "Back" in every page leads. Kairo gives it the player's ring sections and a search over pages, mods and mod settings (`HomeMenu.Context`), and runs what it picks; the menu only draws and handles input. The player picks it in Look → Ring and corners (Right Shift opens); one seen for the first time is picked once. Since Kairo 0.5.0 `HomeMenu.Context.corners()` also gives the sections the player put in the ring screen's corners (a default method, empty before 0.5.0; the sockets version stays 1), so a home menu can offer them after the ring's. If it throws, the ring takes over until the game restarts. |
| `AddonRegistrar.visualsTab(String, Icon, List<Setting>)` | Kairo 0.4.0 and later. A tab of the addon's own with its options; Kairo saves them. Since Kairo 0.5.0 it is a page of Look in both editions (before: a tab in Visuals, a card under Interface in Kairo Void). The method keeps its name and the sockets version stays 1. |
| `AddonRegistrar.backdrop(Backdrop)` | Kairo 0.5.0 and later. A background for the menus without a world: a full-screen fragment shader of the addon's (`assets/<mod id>/shaders/backdrop/<name>.fsh`, starting with `#include <kairo:backdrop.glsl>`), which gets the time, the mouse and its trail, the last clicks, the player's colour, 32 music levels (with the Music addon), a picture or GIF, and 96 numbers of the backdrop's own (`Backdrop.frame`). It shows in the main menu's background picker with the picture `assets/<mod id>/backdrops/<id>.jpg`; its options show under it. The first one of a new addon is picked once if the player still has Kairo's own background. It MUST look good standing still (Reduce motion) and keep sudden light away with Fewer flashes. One that fails is put away until the next start. |
| `AddonRegistrar.backgroundFor(Function<Screen, String>)` | Kairo 0.5.0 and later. Lets one addon give menus a background of their own: returns the id of one of `AddonRegistrar.backgrounds()`, or null for the main menu's. |
| `AddonRegistrar.menuBackdrops(MenuBackdrops)` | Kairo 0.5.0 and later. Puts backgrounds on menus that show the world: Kairo's windows (by page: `mods`, `cosmetics`, `look`, `visuals`, `settings`, `pvp`, `screenshots`), the `ring`, and Minecraft's menus in a world. On the window or over the whole screen. SHOULD be off until the player picks one. The first addon that does this wins. |
| `AddonRegistrar.mod(Module)` | A mod in the Mods list (a `Module`, or a `HudElement` for the HUD), with its own settings. |
| `AddonRegistrar.unlock(String)` | Kairo 0.4 only. Turned on a part of plain Kairo that only came with an addon: `animations` or `combat-effects`. Since Kairo 0.5.0 it does nothing except ask the player to update the old addon: the parts carry their own code (see "Kairo parts" in 2). |

Since Kairo 0.5.0, two more parts of the sockets for looks that react to the player:

- `dev.mordo.kairo.api.Pointer`: where the cursor is (`x()`, `y()`, in GUI pixels) and whether the left button is
  held (`down()`, with where and when it went down: `downX()`, `downY()`, `downNanos()`), on Kairo's screens and on
  Minecraft's own. Read-only; a look turns it into its own units with the inverse of `g.pose()`.
- `Shapes.liquidGlass` and `Shapes.liquidGlassSector` with a `Shapes.LiquidGlass` description (gradient tint, edge
  line, refraction, edge band, dispersion, rim, light point, glow): glass that bends the blurred world near its
  edges, with a thin colour fringe and a rim lit from the light point. Without a blurred world (the HUD, or no
  blur) it is drawn without the bending. It never calls a look.

An addon that uses these says `"kairo": ">=0.5.0"`.

Since Kairo 0.5.0 a menu look may also ask for **click on release** (`MenuLook.clickOnRelease()`, default false):
while it is in use and says true, a left click on a control (Kairo's controls, the ring's segments and Minecraft's own
buttons) acts when the button is let go over the same control, and letting go elsewhere cancels it, so the look can
squish and stretch a held control first. Sliders, text fields, drags, other buttons and keys are unchanged. An addon
that needs it says `"kairo": ">=0.5.0"`. (0.4.1 and 0.4.2 were never published: no addon may ask for them.)

Kairo calls each addon's `KairoAddon.register(AddonRegistrar)` once at start-up, after its own mods are registered and
before settings are loaded. Addons draw with Kairo's own helpers (`render.Shapes`, `render.Colors`, `gui.Theme`,
`core.settings.*`); these count as part of the sockets. A look may build on Kairo's own glass with
`Shapes.kairoGlass`, `Shapes.kairoGlassSector` and `Shapes.kairoBackdrop` (0.4.0 and later), which never call a look.

How Kairo protects itself (MUST, already built):

- An addon whose `api` is higher than Kairo's is not loaded (a line in the log says why). The same for an addon whose
  `editions` leaves out the edition that is running.
- **Corner buttons (Kairo 0.5.0):** the ring screen can show sections in its four corners. A menu look draws them
  like its other buttons (its button drawing, its text colours); nothing new is needed. If a look ever wants to draw
  them its own way, that will be an optional method with a default, so older looks keep working. A look that draws
  the ring itself makes Look → Ring and corners say the ring's style comes from the look.
- **Theme pictures (Kairo 0.5.0):** each theme in this repository ships a real picture of itself, taken with the
  client's picture test (`./gradlew runClientGameTest -Ppictures -Paddons=<this repo>/addons` in the Kairo repo), at
  `src/main/resources/assets/kairo/pictures/theme/addon/<look id>.jpg` in the addon (in the jar:
  `assets/kairo/pictures/theme/addon/<look id>.jpg`, 480 × 270 JPEG). Kairo shows it on the theme's card in
  Look → Themes; a theme without one falls back to the look's own live scene.
- An addon that throws while registering is skipped; a menu or HUD look (or a home menu) that throws is switched off
  until the game restarts, and Kairo's own look (or the ring) takes over.
- A saved choice whose addon is gone behaves like the default. Removing an addon never breaks the settings.

**The sockets version** goes up only when an addon made for the old version could break. New sockets that old addons
don't need do not raise it (`unlock`, `hudLook` and `homeMenu` came in Kairo 0.4.0 with the sockets still at version 1: an addon that uses it
says `"kairo": ">=0.4.0"`, which keeps it off older Kairo). More sockets (ring styles, main menu styles, Look pages) will be added as addons need
them.

### Previews (since Kairo 0.5.0)

Every mod and every Visuals tab an addon adds MUST have a preview, by the same rules as Kairo's own:

- **A real picture** for anything that changes the world or the screen (a filter, the sky, a menu, a HUD look):
  `AddonRegistrar.picture(id)` shows `assets/kairo/pictures/addon/<addon id>/<id>.jpg` from the addon's jar (a tab's
  name lower-cased, spaces as `_`). An in-game JPEG, 16:9, 1280 x 720 or 1920 x 1080, with the HUD hidden, taken in a
  plain survival world. Never a Mojang image on its own (a texture, a sound), and nothing drawn to look like the game.
- **Live 3D only for 3D things** (a block, an item, the player, a mob): `AddonRegistrar.scene(modId, ...)`, a
  `PreviewScene` on Kairo's turning stage.
- **Live 2D** for a HUD mod (Kairo draws HUD mods' own samples by itself) or anything that is best shown drawn the
  way it is in game: `AddonRegistrar.preview(id, Previewable)`.

A preview that throws is hidden (and logged once) instead of breaking the menu. A missing picture is logged and the
mod shows no preview.

The addon itself also has a picture for the launcher: `preview.jpg` in its folder, listed as `preview` in the
catalogue (see 4).

## 4. Releases of this repository: the catalogue

Every release of `Mordsome/KairoAddons` holds **every** current addon, so the newest release is always the whole
catalogue. `./gradlew catalogue` builds its files into `build/release/`:

| File | What it is |
|---|---|
| `addons.json` | The catalogue: the list below. |
| `kairo-addon-<id>-<version>.jar` | One per addon (for a Kairo part, the jar from Kairo's release, unchanged). |
| `<id>.png` | The addon's icon, 256 x 256 (optional). |
| `<id>-preview.jpg` | The addon's preview picture (optional): `preview.jpg` from its folder. |
| `SHA256SUMS.txt` | `sha256sum` lines for every other file in the release, `addons.json` included. |
| `SHA256SUMS.txt.sig` | Optional: Mordsome's signature over `SHA256SUMS.txt`, the same scheme Kairo's releases use. |

`addons.json`:

```json
{
  "schema": 1,
  "addons": [
    {
      "id": "plastic-menus",
      "name": "Plastic Menus",
      "summary": "One line for the list.",
      "description": "A few sentences for the addon's own page.",
      "version": "1.0.0",
      "file": "kairo-addon-plastic-menus-1.0.0.jar",
      "sha256": "<64 hex characters>",
      "size": 30732,
      "icon": "plastic-menus.png",
      "preview": "plastic-menus-preview.jpg",
      "editions": ["kairo", "void"],
      "api": 1,
      "kairo": ">=0.3.0",
      "minecraft": "~26.3",
      "group": "themes",
      "tags": ["menus", "look"]
    }
  ]
}
```

- `editions`: the editions the addon works on (`kairo`, `void` or both).
- `api`: the sockets version it needs. `kairo` and `minecraft`: version ranges in Fabric's notation, the same ones as in
  the jar's `fabric.mod.json`.
- `group`: which group the addon is listed under: `themes` (how Kairo looks), `effects` (animations and effects),
  `fun` (playful extras) or `tools` (useful helpers). A reader that doesn't know a group lists it under "Other"; a
  missing group means `other`. Groups are shown in this order: Themes, Effects, Fun, Tools, Other.
- `conflicts`: ids of addons this one doesn't go together with (see 2). Counts both ways. May be missing (none).
- `preview`: a picture of the addon in use, shown big in the launcher's Addons page. A real in-game screenshot, 16:9
  (1280 x 720 or 1920 x 1080), JPEG, at most 2 MB, listed in `SHA256SUMS.txt` like every other file. A reader that
  can't check it, or gets anything but a PNG or JPEG, shows a plain placeholder instead. Since addons-2.
- `builds`: jars of the addon's own for newer Minecraft lines, by line (see "More than one Minecraft" below). May be
  missing (none). Since launcher 0.4.0.
- `icon`, `preview`, `group`, `conflicts`, `builds` and `tags` may be missing. Unknown fields MUST be ignored, so the catalogue can grow.
- A catalogue with a `schema` the reader doesn't know MUST be treated as "no catalogue" (keep what is installed, offer
  nothing new).

### More than one Minecraft (since launcher 0.4.0)

`file`, `sha256`, `size` and `minecraft` always describe the jar for **Minecraft 26.3**, for good: launcher 0.2.0 and
0.3.0 know nothing else. An addon reaches a newer Minecraft in one of two ways, and only **after it has been tested
there**:

- **One jar for both**, when the same jar works: its `minecraft` range covers both (`">=26.3 <26.5"`), and there are no
  `builds`.
- **A jar of its own per line**, when it doesn't: `builds` in the catalogue, next to the 26.3 fields.

```json
"file": "kairo-addon-plastic-menus-1.2.0.jar", "sha256": "<hex>", "size": 30732, "minecraft": "~26.3",
"builds": {
  "26.4": { "file": "kairo-addon-plastic-menus-mc26.4-1.2.0.jar", "sha256": "<hex>", "size": 30801, "minecraft": "~26.4" }
}
```

- The key is the Minecraft line, the file is named as in "Jar names" (section 2), and the mod id and version inside are
  the same as in the 26.3 jar: it is one addon with one version, one entry in the list and one choice for the player.
- The jar in `builds` must be in `SHA256SUMS.txt` with the same hash, like every file. A reader leaves out a build that
  doesn't check out and keeps the addon.
- A build may be added later without a new version. A launcher that has the addon without it offers it as an update.
- In this repository, `addon.json` says `"builds": { "26.4": "~26.4" }`. `./gradlew build -Pmc=26.4` makes those jars
  (code for that Minecraft only goes in the addon's `src/mc26.4/java`; what 26.3 needs instead in `src/mc26.3/java`),
  and `./gradlew catalogue` then lists them, and fails if one is missing or its range is wrong. For a Kairo part the jar
  comes from Kairo's release.

Release tags are `addons-<number>` (`addons-1`, `addons-2`, ...). Drafts and pre-releases are not catalogues.

## 5. What the launcher does

### Reading the catalogue (MUST)

1. Take the newest release of `Mordsome/KairoAddons` that is not a draft or pre-release and has `addons.json` and
   `SHA256SUMS.txt`, both downloaded only from `https://github.com/Mordsome/KairoAddons/releases/download/`.
2. If the release has `SHA256SUMS.txt.sig`, it must verify against Mordsome's release key (and if the launcher is set
   to require signatures, a release without one is skipped), exactly as for Kairo's releases.
3. `addons.json` must match its line in `SHA256SUMS.txt`. Every addon's `file` must be in `SHA256SUMS.txt` with the
   same hash as its `sha256` field; an addon that isn't is left out of the list.
4. Treat the catalogue as untrusted input: check every field's type and length, accept only ids and file names of the
   shapes in 2, and never use a name from it as a path without that check.
5. When GitHub can't be reached, use the last catalogue that verified (the launcher already does this for Kairo).

### Installing, updating, removing (MUST)

- **Install** downloads the jar from the same release, checks its SHA-256 and that it is a real jar, and keeps it in
  the launcher's own data folder (SHOULD: `addons/kairo-addon-<id>-<version>.jar`), not inside any install.
- **Update**: when the catalogue has a newer version of an installed addon, download it the same way and delete the old
  jar once the new one has verified. SHOULD happen together with "Keep Kairo updated".
- An addon with `builds` is installed with all its jars, so it works in every install; updating and uninstalling treat
  them as one.
- **Uninstall** deletes the jar and the launcher's record of it. Options the player set inside the game stay in that
  install's Kairo settings and are simply unused; they come back if the addon is installed again.
- An installed addon that has left the catalogue stays installed and usable, marked as no longer listed.

### The player's choices (MUST)

Addons are chosen **once for the whole launcher**, not per install, with an edition choice for each:

| Choice for an installed addon | Loaded when playing |
|---|---|
| Kairo and Kairo Void | Any Kairo or Kairo Void install |
| Kairo only | Kairo installs |
| Kairo Void only | Kairo Void installs |
| Off | Nothing (the jar stays downloaded) |

A choice the addon's `editions` doesn't allow is not offered.

**Clashing addons (MUST):** two addons where either lists the other in `conflicts` are never both loaded into the same
install. When the player turns one on (or widens its editions) while a clashing one is on for an edition they share,
the launcher says which addons clash and why, and lets the player keep one: the other is turned off for those
editions (SHOULD: one dialog with both names and a "Keep X" / "Keep Y" choice). The Addons place SHOULD show a clash
on each addon's page ("Doesn't go together with ..."). SHOULD: the launcher's state is one file in its data
folder, `addons.json`:

```json
{ "schema": 1, "addons": { "plastic-menus": { "version": "1.0.0", "file": "kairo-addon-plastic-menus-1.0.0.jar",
  "sha256": "<hex>", "kairo": true, "void": false } } }
```

### Starting the game (MUST)

When a **Kairo or Kairo Void install** is played, the game must load exactly these addon jars and no others: installed,
switched on for that install's edition, and **compatible** with it. Compatible means all of:

- the addon's `editions` includes the install's edition;
- the install's Kairo version satisfies the addon's `kairo` range;
- the install's Minecraft version satisfies its `minecraft` range, or that of the jar in `builds` for that Minecraft
  line: then that jar is the one to load;
- the addon's `api` is not higher than the sockets version of that Kairo (Kairo 0.3.x has 1; when in doubt, the `kairo`
  range decides).

An addon that is on but not compatible is not loaded, and the launcher says why in plain words ("needs Kairo 0.4 or
newer").

SHOULD: load them with Fabric Loader's `fabric.addMods` system property, which takes extra mod jars from anywhere:

```
-Dfabric.addMods=<path to jar 1><separator><path to jar 2>...
```

The separator is the platform's path separator (`;` on Windows, `:` on Linux and macOS). This keeps addons out of the
installs' `mods` folders, so on/off never moves a file, every install shares one copy, and an install's folder stays
exactly what the player put there. Copying jars into `mods/` gives the same result and is allowed, as long as turning an
addon off or uninstalling it leaves nothing behind.

Also (MUST):

- If an addon with the same mod id is already in the install's own `mods` folder (the player put it there by hand), do
  not pass the launcher's copy as well: Fabric refuses two mods with one id.
- Addons are never loaded into installs that aren't Kairo or Kairo Void.
- The launcher never executes, unpacks or reads code from an addon jar. It may read `fabric.mod.json` from it, as it
  does for other mods.

### What the launcher shows (SHOULD)

An Addons place with every catalogue entry (icon, name, summary, version, which editions it is for), listed under its
`group` (a heading per group, in the order above; empty groups not shown), and for each:
Install, the edition choice above, Uninstall, and "Update available". Changes apply the next time the game starts, and
the launcher says so while the game is running.

## 6. Restarting the game (Kairo 0.4.0 and later)

Kairo's Settings → About has **Restart the game**. A game can't start itself again cleanly, so the launcher does it:

- When the launcher starts a **Kairo or Kairo Void install**, it SHOULD pass
  `-Dkairo.launcher.restart=<path>`: a file path inside the launcher's own data folder, unique to this launch, that
  doesn't exist yet. Kairo then shows "Restart the game"; without the property it shows "Close the game".
- To restart, Kairo saves its settings, writes the text `restart` into that file and closes the game normally. It
  never writes anything else, anywhere else.
- When that game process has exited, the launcher MUST check the file. If it exists: delete it, then start the **same
  install again** (same account, same addons, same options), exactly as if the player had pressed Play. If it doesn't
  exist, nothing happens. A crash is never treated as a restart.
- The launcher MUST delete the file before each launch, and restart at most once per request (the file is gone after
  the check), so a game can never restart in a loop. It MUST ignore the file if its content isn't `restart`.

## 7. Installing by hand

Without the launcher: download the addon's jar from this repository's
[releases](https://github.com/Mordsome/KairoAddons/releases) and put it in the `mods` folder next to Kairo. To switch it
off, take it out again.

## 8. Changing this contract

- Things that old readers can ignore (new optional fields, new sockets, new tags) need no version change.
- A change to `addons.json` that old launchers would misread raises its `schema`.
- A change to the sockets that could break old addons raises `api`, and Kairo keeps refusing addons that ask for more
  than it has.
