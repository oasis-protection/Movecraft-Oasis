# Movecraft-Oasis

Movecraft-Oasis logs Movecraft crafts to [Oasis](https://github.com/oasis-protection/oasis-downloads).
Every craft a player pilots goes into the Oasis history under that player's name, so a lookup
shows who flew a craft and a rollback puts it back where it was piloted.

## What it logs

- On pilot, every block of the craft as broken by the pilot, where the craft stands.
- On release, every block of the craft as placed by the pilot, where the craft stopped.
- On sinking, every block of the wreck as placed by the pilot who lost the craft, where it
  came to rest.
- A wreck with an unknown pilot, such as a craft that sank before Movecraft-Oasis was loaded,
  is logged under `#environment`.
- The pilot sign and the release sign as an interaction by the pilot, on pilot and on release.

Chests, signs, furnaces, dispensers, and other block contents are stored with the blocks, so a
rollback brings them back as they were.

Blocks a craft passes over while it moves are not logged. Movecraft moves them without the
events a logging plugin can see, and the pilot and release rows are enough to undo the trip.

## Use it

| Command                               | What it does                                                    |
|---------------------------------------|-----------------------------------------------------------------|
| `/lookup user Steve since 1d`         | the crafts Steve piloted and released today, block by block     |
| `/lookup cause interaction user Steve` | the pilot and release signs Steve clicked                      |
| `/rollback user Steve since 2h`       | moves the crafts Steve flew in the last two hours back to where he piloted them |
| `/undo`                               | reverses that rollback                                          |

`/inspect` on a block a craft left behind shows the pilot and the time. Press Tab after any
Oasis command to see the words it takes.

## Install

1. Run Paper on Java 25 with Movecraft 8 and Oasis 2.0-SNAPSHOT.
2. Put `Movecraft-Oasis.jar` in `plugins/` and start the server. Movecraft-Oasis writes
   `plugins/Movecraft-Oasis/config.yml`.

## Configuration

```yaml
# Log the pilot sign and the release sign of a craft as an interaction.
log-signs: true

# Log every block of a craft: removed on pilot, placed on release or when it sank.
log-blocks: true
```

Oasis drops the rows of a cause that is switched off in its own `config.yml`, and every row of
a world it ignores. Pilot rows use the cause `breaking`, release rows use `placing`, and sign
rows use `interaction`.

## Build

```
.\gradlew.bat build
```

The jar is `build/libs/Movecraft-Oasis.jar`. The build compiles against the Paper API, the
Movecraft API from GitHub Packages, and `com.oasis:oasis-api:2.0-SNAPSHOT`.

## License

Movecraft-Oasis is a port of [Movecraft-CoreProtect](https://github.com/APDevTeam/Movecraft-CoreProtect)
and is released under the GNU General Public License v3. See [LICENSE.md](LICENSE.md).
