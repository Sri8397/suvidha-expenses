<p align="center">
  <img src="docs/banner.svg" alt="suvidha. Track, split and settle up." width="100%">
</p>

<p align="center">
  <a href="https://github.com/Sri8397/suvidha-expenses/actions/workflows/ci.yml"><img src="https://github.com/Sri8397/suvidha-expenses/actions/workflows/ci.yml/badge.svg" alt="CI status"></a>
</p>

<p align="center">
  A native Android app to track your spending and split bills with friends and groups.<br>
  Personal data stays on your phone. Shared data is end-to-end encrypted.
</p>

<p align="center">
  <a href="https://github.com/Sri8397/suvidha-expenses/releases/latest/download/suvidha-debug.apk"><img src="https://img.shields.io/badge/Download-Android_APK-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Download the Android APK"></a>
</p>

<p align="center">
  <a href="#download">Download</a> &nbsp;·&nbsp;
  <a href="#features">Features</a> &nbsp;·&nbsp;
  <a href="#design">Design</a> &nbsp;·&nbsp;
  <a href="#build-it">Build it</a> &nbsp;·&nbsp;
  <a href="#project-structure">Structure</a> &nbsp;·&nbsp;
  <a href="#workflow-rules">Rules</a> &nbsp;·&nbsp;
  <a href="#testing">Testing</a>
</p>

## Screenshots

<table>
<tr>
<td><img src="docs/screenshots/home.png" alt="Home: this month's spending, the limit and categories" width="100%"></td>
<td><img src="docs/screenshots/month.png" alt="A month by category" width="100%"></td>
<td><img src="docs/screenshots/friends.png" alt="Friends and what each owes" width="100%"></td>
</tr>
<tr>
<td><img src="docs/screenshots/friend.png" alt="A friend's bills" width="100%"></td>
<td><img src="docs/screenshots/split.png" alt="Splitting a bill" width="100%"></td>
<td><img src="docs/screenshots/bill.png" alt="Bill details with each share" width="100%"></td>
</tr>
</table>

The people and amounts are made up.

## Download

**Android 8.0 or newer:** download [`suvidha-debug.apk`](https://github.com/Sri8397/suvidha-expenses/releases/latest/download/suvidha-debug.apk) (about 38 MB), open it on your phone, allow installing from your browser if Android asks, and tap **Install**. [All releases](https://github.com/Sri8397/suvidha-expenses/releases)

This is a test (debug) build. It appears as **Suvidha Local**, and a signed release will be a separate app: move your data across with an encrypted backup.

## Features

The app has three tabs.

| Tab | What it does |
| --- | --- |
| **Home** | This month's spending, the spend limit, where the money went and recent entries. Each month has its own page |
| **Friends** | Friends and groups with their balances. Each opens its bills, with chat one tap away |
| **You** | Your ID card and QR code, spend limit, categories, currency, notifications, colour style, backup and advanced settings |

The **+** button adds an expense or a bill. Search and notifications are at the top of Home.

- **Split your way.** Split a bill equally, as a full amount, by exact amounts or by shares.
- **Splits need a yes.** A split someone adds with you counts only after you approve it. A payment you report counts once the person who is owed approves it.
- **Settle up.** Pay all or part of what you owe, with a UPI payment link. Groups can also show the fewest payments that settle everyone.
- **Add friends without contacts access.** Use a QR code, an invite link, an @username or a public ID.
- **Encrypted groups.** Group chat and ledgers use MLS (Messaging Layer Security) through the Marmot protocol.
- **Encrypted backups.** Back up by hand or on a schedule, and restore on another phone.

### What relays can see

Shared data travels through [Nostr](https://nostr.com) relays as encrypted events. Relays can see timestamps, public keys and routing tags, but not amounts, notes or messages. If you choose a username or share your profile photo, those are public.

## Design

The current design is **Pop**: a warm cream background, white cards, one deep ink hero and lime for the main action.

| Colour | Light mode | Used for |
| --- | --- | --- |
| Ink | `#1F1B3A` | Text, hero cards and the tab bar |
| Lime | `#C6F432` | The main action and highlights |
| Cream | `#F3F0E8` | Background |
| White | `#FFFFFF` | Cards |
| Green | `#1E7E48` | Money owed to you |
| Red | `#C83E37` | Money you owe, failures and destructive actions |

- **One hero per screen.** The most important amount sits on an ink card.
- **One street scene.** An auto-rickshaw drives through the skyline on the welcome screen, Home and empty pages. Motion is short, and stops if the phone has animations turned off.
- **One card per person, group or payment.** Settings and transaction lists stay grouped in a single card.
- **Never colour alone.** Every balance also has a word or a sign.
- **Pictures drawn from your data.** Each page's hero shows its own numbers: the month's categories, a bill and its shares, or the people in a group.

Marigold, Emerald Ledger, Slate & Violet and Warm Copper are also in **You → Color style**, and every style has a dark mode. The colours are defined in [`ColorStyle.kt`](app/src/main/java/com/just_sri/suvidha/expenses/ui/theme/ColorStyle.kt), and the rules for using them are in [`AGENTS.md`](AGENTS.md).

## Build it

You need Android Studio or the Android command-line tools, JDK 17, and Android SDK 37. The app runs on Android 8.0 (API 26) and newer.

```bash
git clone https://github.com/Sri8397/suvidha-expenses.git
cd suvidha-expenses
./gradlew :app:assembleDebug
```

The APK is saved in `app/build/outputs/apk/debug/`. A signed release build (`./gradlew :app:bundleRelease`) also needs the `SUVIDHA_KEYSTORE_PATH`, `SUVIDHA_KEYSTORE_PASSWORD`, `SUVIDHA_KEY_ALIAS` and `SUVIDHA_KEY_PASSWORD` variables.

### Built with

[Kotlin](https://kotlinlang.org), [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material 3, [Room](https://developer.android.com/training/data-storage/room), [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager), OkHttp and `marmot-jvm`.

## Project structure

The code is in `app/src/main/java/com/just_sri/suvidha/expenses/`:

| Path | Contents |
| --- | --- |
| `ui` | Compose screens, shared components, colour styles and the view model |
| `domain` | Money, splits, balances, usernames and other logic without Android code |
| `data` | Room database and repositories |
| `sync` | Relay connections, group and direct-chat sync, and the outbox |
| `mls`, `identity` | Encrypted key storage, usernames and profile photos |
| `engine`, `service` | The rule engine and the friend, group and chat workflows |
| `backup`, `notification` | Encrypted backups and notifications |

The workflow rules are in [`app/rules`](app/rules), and the relay protocol is described in [`architecture.md`](architecture.md).

## Workflow rules

### Friends

`app/rules/friends.yaml` is the source of truth for friend workflows. `FriendService` uses the existing rule engine with registered actors, conditions and actions; `AppViewModel` routes Search, Friends and Group Members through it.

| Rule | Purpose |
|---|---|
| `search_friend` | Resolve a relay username, NIP-05 address, invite link or public ID without saving a friend |
| `add_friend` | Add a local friend with an optional identity; also used when naming an unlinked group member |
| `rename_friend` | Update a saved name while preserving contact metadata and identity links |
| `remove_friend` | Remove the local friend and its identity links while retaining ledger history |
| `link_group_member` | Link an existing friend to a group member without overwriting conflicting mappings |
| `unlink_group_member` | Remove an exact member–friend link; available through the service and ViewModel |

The six shared conditions validate query syntax, names (1–20 characters), friend existence, identity availability, target membership, and exact link existence. Identity availability rejects self-additions and duplicates. Username lookups retain pin protection. Input preparation runs once before the write transaction; database guards run once inside it, and any failed action rolls back the entire write.

### Groups

Group workflows are modelled as rules in `app/rules/group_membership.yaml`. Each rule declares an actor, conditions, confirmation, actions, and a message. The rule engine checks the actor and conditions before any action runs.

| Rule | Purpose |
|---|---|
| `create_group` | Create a new group |
| `post_message` | Send a chat message (active members only) |
| `add_split` | Add a split (active members only) |
| `record_payment` | Record a payment (active members only) |
| `claim_payment` | Debtor reports a payment. Balances change only when the creditor approves. |
| `resolve_payment_claim` | Creditor approves or declines a reported payment |
| `answer_split_approval` | Debtor approves or declines a split someone added with them. It counts only once approved. |
| `cancel_split` | Cancel a split. Only its author can cancel it. |
| `delete_debt` | Delete a debt |
| `self_exit` | Leave a group. Requires a settled balance. Owners must transfer ownership or close the group first. |
| `admin_removal` | Owner removes a member. Requires a zero balance. |
| `transfer_ownership` | Owner hands ownership to another active member |
| `close_group` | Owner closes the group. Requires no open transactions. |
| `rename_group` | Owner or admin renames the group |
| `invite_member` | Invite a member |
| `invitation_enabled` / `invitation_disabled` | Turn group invitations on or off |

## Background sync

Shared groups use encrypted Nostr relay events with a persistent local outbox.

- **Saving commits locally first.** Saving a group expense, payment, deletion, or chat message writes to the local database and queues delivery without waiting for a relay.
- **Scheduled sync.** WorkManager runs a network-connected sync every 15 minutes, and again when the app resumes.
- **Retries.** Background jobs use exponential backoff, up to five attempts per run. Pending invitations and restored outboxes retry automatically.
- **Single pending sync.** Only one immediate sync and one follow-up can be queued at a time. Foreground polling pauses when the screen is not resumed.
- **Shared lock.** Services, workers, backups, and database resets share one protocol lock, so encrypted state never changes concurrently.

This is eventual sync, not instant delivery. Android may delay periodic work to save power, and force-stopping the app suspends background work until it is opened again. Relay pagination and recovery of history beyond the current query limits are not finished yet.

## Continuous integration

Two workflows live in [`.github/workflows/`](.github/workflows/):

| Workflow | Trigger | What it does |
|---|---|---|
| `ci.yml` (CI) | Pull requests, pushes to `main` / `develop`, manual | Runs `assembleDebug`, `testDebugUnitTest`, `lintDebug` and `assembleDebugAndroidTest` on JDK 17. Uploads test and lint reports when a run fails. |
| `deploy-play-store.yml` | Pushes to `develop`, manual | Builds a signed release AAB and uploads it to the Google Play internal-testing track. |

Neither workflow runs when only docs or store images changed. CI also skips changes to release notes alone.

To skip the Play Store deploy for a push, include `[skip deploy]` in the head commit message. CI still runs. To skip everything, use `[skip ci]`.

```bash
git commit -m "docs: update README [skip deploy]"
```

The CI workflow needs no secrets, since it only builds debug variants. The deploy workflow requires these repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, and `PLAY_SERVICE_ACCOUNT_JSON`.

## Testing

- **Unit tests** cover ledger projections, rule conditions and actions, repositories, and services. Run them with `./gradlew :app:testDebugUnitTest`.
- **Device tests** cover the UI and persistence. Run them with `./gradlew :app:connectedDebugAndroidTest`.
- Tests follow the Arrange-Act-Assert pattern. Acceptance tests follow Given-When-Then.

## Licence

No licence has been chosen yet, so the usual copyright rules apply. The bundled Inter and Manrope fonts are under the [SIL Open Font License](app/src/main/assets/licenses).
