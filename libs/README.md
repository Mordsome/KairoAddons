Put Kairo's jar here to build the addons: kairo-<version>.jar from https://github.com/Mordsome/Kairo/releases (0.3.0 or newer).

For `./gradlew catalogue`, also put the Kairo parts from the same Kairo release (0.5.0 or newer) in `libs/parts/`:
kairo-addon-animations-<v>.jar, kairo-addon-combat-effects-<v>.jar, kairo-addon-music-<v>.jar and that release's
SHA256SUMS.txt. `-PallowMissingParts` builds a local test catalogue without them.

For `./gradlew build -Pmc=26.4`, also put kairo-mc26.4-<version>.jar here (Kairo 0.6.0 or newer).
