# Trionicalc

An Android score keeper for the triangle-domino game **Triominos**. You enter each tile as it is
placed, and Trionicalc tracks the score for 2–6 players across rounds.

## Features

- **Two game modes:** a single round, or play to a target score (default 400). In target mode the
  game ends after the round in which someone reaches the target.
- **Turn entry:** tap the tile's value (0–15, the sum of its three numbers), how many tiles were
  drawn, and any bridge or (double/triple) hexagon bonus. The points are previewed before you confirm.
- **Opening bonus:** for the first tile of a round, mark it as a triple to get the bonus
  (0 and 15 can only be 0-0-0 and 5-5-5, so those are detected automatically).
- **End of round:** choose who went out (or mark the round as blocked), enter the points left in
  each hand, and the bonuses are worked out for you.
- **Undo** for every action, plus a full move history.
- Tap a player in the scoreboard to make it their turn (e.g. whoever holds the highest triple).
- Games are saved automatically and survive closing the app.
- Every point value can be changed for house rules.
- **English and German.** Follows the phone's language, or pick one under *Settings*.

## Scoring (defaults)

| Event | Points |
|---|---|
| Place a tile | sum of its three numbers |
| Opening the round with a triple | +10 bonus |
| Opening the round with 0-0-0 | +40 bonus |
| Bridge | +40 |
| Hexagon / double / triple hexagon | +50 / +60 / +70 |
| Each tile drawn from the pool | −5 |
| Passing (cannot play) | −25 (tiles drawn before passing don't count) |
| Going out | +25 plus the sum of all tiles left in opponents' hands |
| Blocked round | the player with the lowest hand gets the other hands' total minus their own |

## Install with Obtainium

1. Install [Obtainium](https://github.com/ImranR98/Obtainium).
2. **Add app** → `https://github.com/TheBlackPrism/Trionicalc`.
3. Obtainium installs the APK from the latest GitHub release and notifies you about updates.

## Releasing

Push a version tag. The [Release workflow](.github/workflows/release.yml) runs the tests, builds a
signed APK and attaches it to a GitHub release:

```sh
git tag v0.1.0
git push origin v0.1.0
```

The version name and code come from the tag (`v1.2.3` → versionName `1.2.3`, versionCode `10203`).

### Signing secrets

Release APKs must always be signed with the same key, or Android refuses to update the app. The
workflow reads the key from these repository secrets (*Settings → Secrets and variables → Actions*):

| Secret | Value |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | the keystore, base64-encoded (`base64 -w0 release.jks`) |
| `SIGNING_KEYSTORE_PASSWORD` | keystore password |
| `SIGNING_KEY_ALIAS` | key alias |
| `SIGNING_KEY_PASSWORD` | key password |

Keep a backup of the keystore. If it is lost, existing installs can't be updated and have to be
reinstalled.

## Building locally

Requires JDK 17+ and the Android SDK.

```sh
./gradlew testDebugUnitTest   # unit tests for the scoring logic
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

To build a signed release locally, set `SIGNING_KEYSTORE_PATH` together with the password and alias
variables above, then run `./gradlew assembleRelease`.

## License

[AGPL-3.0](LICENSE)
