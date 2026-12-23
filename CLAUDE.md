# Kairo Addons

The catalogue of addons for Kairo and Kairo Void, and the contract between Kairo, its addons and the launcher
(`SPEC.md`, sockets version 1). Each folder in `addons/` with an `addon.json` is one addon. Kairo parts (Animations,
Combat Effects, Music; `"from": "kairo-release"`) have no sources here: their jars come from Kairo's release.

- Build: put `kairo-<version>.jar` in `libs/` and the Kairo release's part jars plus its `SHA256SUMS.txt` in
  `libs/parts/`, then `./gradlew catalogue` (writes `build/release`: jars, icons, previews, `addons.json`,
  `SHA256SUMS.txt`). `-PallowMissingParts` builds a local test catalogue without the parts.
- Every addon that adds a mod or a visual gives it a preview (a real picture, or live 3D only for 3D things); see
  `SPEC.md`.
- Liquid Glass and Overload live on the `addons-wip` branch until they are ready.

## The three repos, and the release order

Kairo is three GitHub repos that ship together and must match (names "Kairo" and "Kairo Void", colours ice #7FD8FF,
violet #B07BFF and the logo's orange #FF9A52, the same ring logo, Outfit and JetBrains Mono, the same addon names and
summaries, full version numbers like "0.5.0"):

- **Mordsome/Kairo**: the client. One codebase builds `kairo-<v>.jar`, `kairo-void-<v>.jar` and the three part addons
  (`kairo-addon-animations/combat-effects/music-<2.minor.patch>.jar`), all attached to the Kairo release.
- **Mordsome/KairoAddons**: the addon catalogue (`SPEC.md` is the contract). Its `addons-N` release lists every addon;
  the part addons' jars are taken from the Kairo release, not rebuilt.
- **Mordsome/KairoLauncher**: the desktop launcher. It installs Kairo and Kairo Void from Kairo's releases and addons
  from the latest `addons-N`, and reads release notes for Home.

### Jar names (fixed, never change them)

| Jar | Name |
|---|---|
| For Minecraft 26.3 | `kairo-<version>.jar`, `kairo-void-<version>.jar`, `kairo-addon-<part>-<version>.jar` |
| For any newer Minecraft | `kairo-mc26.4-<version>.jar`, `kairo-void-mc26.4-<version>.jar`, `kairo-addon-<part>-mc26.4-<version>.jar` |

`26.4` is the Minecraft line (26.4.1 is on it too). Kairo 0.4.0's updater and launcher 0.2.0 don't check the Minecraft
version, but they only match the first kind, so they never take a jar for a newer one. A name like
`kairo-0.6.0+26.4.jar` would break that. Both repos have a test that runs the old rules over the new names.

### Release order

Release in this order, every one published (never a draft: the updaters only see published releases):
1. Kairo `v<version>` (both client jars + the three part jars + `SHA256SUMS.txt`)
2. KairoAddons `addons-N` (takes the part jars from that Kairo release)
3. Kairo Launcher `v<version>` (signed builds)

Git: commit as `Mordsome <169396653+Mordsome@users.noreply.github.com>`, never a real name, email or local path. No
`Co-Authored-By` or "Generated with" lines in commits, tags, pull requests or release notes. Local `pre-commit`,
`commit-msg` and `pre-push` hooks check this: never skip them. Nothing is pushed, tagged or published without the
owner's OK for that release.
