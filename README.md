# Padel Score

Keep score on a Garmin Venu 4 and show it on an Android phone, large enough to read from the court.

![Scoreboard on the phone](docs/phone-score.png)

| First serve | Score | Winner |
|---|---|---|
| ![Choosing the first server on the watch](docs/watch-start.png) | ![Score on the watch](docs/watch-score.png) | ![Trophy on the watch](docs/watch-winner.png) |

| Match setup | Winner on the phone |
|---|---|
| ![Match setup](docs/phone-setup.png) | ![Trophy on the phone](docs/phone-winner.png) |

## Features
- One tap per point on the watch, with undo.
- Tracks which player serves, including in tie-breaks.
- 1 set or best of 3, tie-break at 6-6. Golden point at the third deuce, at the first deuce, or always advantage.
- Team names, player names and team colours, set up on the phone. Without names, it shows Team 1 and Team 2, with Player 1 and Player 2 in each.
- Records the match as a padel activity on the watch.
- The watch keeps the score. Every update carries the whole match, so the phone catches up after a lost connection.

## Watch controls
| Action | Result |
|---|---|
| Tap the bottom half | Point for team 1 |
| Tap the top half | Point for team 2 |
| Lower button | Undo |
| Upper button | Menu: undo, swap server, save or discard |

On the phone, tap the scoreboard to show its buttons.

## Starting a match
- **From the phone:** fill in the match setup, tap **Start new match**, and open Padel Score on the watch.
- **From the watch:** choose who serves first. It uses the names and rules last sent from the phone.

If the wrong partner is shown as serving, choose **Swap server** in the watch menu.

## Build
You need JDK 21, the Android SDK, and the [Connect IQ SDK](https://developer.garmin.com/connect-iq/sdk/) with the Venu 4 device files.

Phone:

    cd phone
    ./gradlew testDebugUnitTest assembleDebug

Watch, with your own signing key (keep it out of the repository):

    openssl genrsa 4096 | openssl pkcs8 -topk8 -outform DER -nocrypt -out ~/developer_key.der
    cd watch
    monkeyc -f monkey.jungle -d venu445mm -o bin/PadelScore.prg -y ~/developer_key.der

Use `venu441mm` for the 41 mm watch.

## Install
- **Phone:** `adb install -r phone/app/build/outputs/apk/debug/app-debug.apk`. Garmin Connect must be installed and paired with the watch.
- **Watch:** set its USB mode to MTP, connect it, and copy `PadelScore.prg` to `GARMIN/Apps`.

## Tests
`shared/gen_vectors.py` is a reference scorer that writes the same test matches for both apps. Run it after changing the rules.

- Phone: `./gradlew testDebugUnitTest`
- Watch: build with `-t`, start the simulator, then run `monkeydo bin/test.prg venu445mm -t`

## Contributing
Changes go through pull requests. Each one needs an approving review before it can be merged into `main`.

## License
[MIT](LICENSE). The Garmin Connect IQ SDKs used to build the apps are not included here and have their own license terms.

This is a personal project, not affiliated with Garmin.
