# SUVIDHA Project Guidance

Native Android expense tracker and peer-to-peer shared ledger: Kotlin, Jetpack Compose, Material 3, Room, Coroutines. Data is local (Room DAOs behind repositories); peers sync over Nostr relays.

## Kotlin basics
- Explicit types on every variable, constant, parameter and return. Avoid `Any`.
- No blank lines inside function bodies. Functions short (under ~20 statements), one level of abstraction, early returns over nesting.
- Names: `PascalCase` types and composables, `camelCase` members, `UPPERCASE` constants. Functions start with a verb. Booleans start with `is`, `has`, `can`. Full words except standard acronyms (API, URL, DAO, ID, UI).
- Extract magic numbers into constants. Shared constants go in `constants/AppConstants.kt`; screen-only sizes stay private in their file.
- Prefer `val`, immutable collections and `data class` for entities and UI state.
- Use exceptions only for unexpected failures; model expected failures with sealed types, `Result` or UI error state.

## Architecture
- Data: Room entities, DAOs, repositories. Domain/service: sync, ledger projection, validation, rule engine. UI: Compose screens and `AppViewModel` state (`StateFlow`, `collectAsStateWithLifecycle`).
- Screens never call persistence or sync directly; they call `AppViewModel` methods.
- Every multi-step workflow (groups, friends, direct chat) runs through a YAML rule file with `RuleEngine`, `ConditionRegistry` and `ActionRegistry`. Every name in a YAML file must be registered, and registries are validated at startup. Permission checks live in the YAML conditions only.
- Use `ExecutionResult.requireSuccess()` at UI boundaries. Keep protocol work (MLS, ledger events) in `PeerSplitService`; actions only delegate to it.

## Colour styles (Settings → Theme → Color style)
- Five styles in `ui/theme/ColorStyle.kt`: Pop (default since the Pop redesign, light mode), Marigold, Emerald Ledger, Slate & Violet, Warm Copper. Values are exactly as designed.
- Money owed to you or received uses `confirm` (green in Pop and Marigold, blue elsewhere); money you owe uses `danger` (terracotta red); always with a word or sign as well as colour.
- Use only style colours. Never write `Color(0x…)`, `Color.White`, `Color.Black` or `Color.Gray` in UI code. Read `LocalSuvidhaColors.current`, or the tokens `Green`, `Ink`, `Muted`, `Canvas`, `CardSurface`, `BorderLight`, `Danger`, `Ui.Mint`, `Ui.Neutral`. Tints are `lerp` or alpha of style colours; `Color.Transparent` is allowed.
- Semantic roles: **green** (`green`, the primary) = normal actions; **confirm** (`confirm`; green in Pop and Marigold) = success, money owed to you and actions that need confirmation; **red** (`danger`) = failure and destructive actions. The red is one fixed colour shared by all styles, because no palette has one.
- Dark mode swaps each style's text and background, so it adds no colours. Every Material colour role is set from the style; Material's purple defaults must never leak.

## Database versions
- Room version is `EXPENSE_DATABASE_VERSION` in `data/ExpenseData.kt`. Current: **9**.
- v5 direct messages · v6 receipt and self-copy columns · v7 edit/delete columns (`action`, `referenceRumorId`) · v8 `expenses.currencyCode` (blank rows filled with the app currency on resume) · v9 `direct_messages.shareMinor` (a friend split that is not half).
- **Never change a migration after an APK containing it was built.** Add a new version. v6→v7 checks `PRAGMA table_info` before each `ALTER TABLE` because early test builds already had those columns.
- After a schema change, build to regenerate `app/schemas/.../N.json`, and keep `app/src/androidTest` migration tests in step.

## Bottom sheets and UI
- Every popup is an `AppSheet` or `ConfirmDialog` (bottom sheet). Do not add `AlertDialog` or centred popups, except Android's date picker.
- Where a screen opens: a single field or choice (e.g. username, inside Edit profile) is a bottom sheet. A multi-page flow (chat, groups, friends) or a list setting (Theme, Currency, Time zone, Spend limit, Categories, Relays, Backup) is a full page, routed in `SuvidhaApp`.
- Sheet heights come only from `SheetHeight` (`constants/AppConstants.kt`). Fixed sizes only: EXTRA_SMALL (20%) plain confirmations and the long-press message menu, SMALL action lists, MEDIUM one input or short form (AppSheet default), LARGE choice lists, FULL full forms. Button pairs split 50/50. Top padding comes from `statusBarTopPadding()` (`ui/components/SafeArea.kt`), which falls back to `FALLBACK_STATUS_BAR_TOP`.
- Toasts use `AppToast.kt`: the same drop-in card as the alert banner (`NoticeCard`), with a confirm-colour tick for success and a red mark for failure. A save that raises a banner shows no "Saved" toast. Report caught exceptions with `model.showFailure(failure, fallback)` (always red; internal errors show the fallback, never raw exception text). Plain `model.message` is a success unless its wording matches `ERROR_PREFIXES`.
- Page frame: tabs use `TabHeader`, inner pages `PageHeader`, chats `ChatHeader` with `BalanceStrip`. No divider under any header. Side margins are always `PAGE_MARGIN`. Groups of content start with `SectionHeading`.
- Pop layout: a screen's one most important amount goes on `InkHeroCard` (`ui/components/InkHero.kt`), never on `Ink` directly, so it stays dark in dark mode. Each person, group or payment row gets its own `Panel`; settings and transaction lists share one. Balances use `BalanceRow` or `AmountPill`.
- One control per job: `PrimaryButton`, `SecondaryButton`, `DangerButton`, `RowActionButton`, `Segments`, `SharedFilterChip`, `AppSwitch`. Do not restyle Material ones in a screen. Tap targets are at least 48dp.
- Wording is sentence case, never all capitals. Text is flat: no gradients, glows or shadows on cards.
- Scene and motion: `SceneStrip` (`ui/components/Scene.kt`) appears on the Home hero, the bill page and full-page empty states; the other page heroes use the pictures in `ui/components/HeroScenes.kt`. Motion comes only from `ui/components/Motion.kt`; it plays once, stays short, and ends at once when the phone removes animations.
- Entry cards use `RoundedCornerShape(16.dp)` with a 1dp `BorderLight` stroke.

## Group, friend and direct-chat workflows
- Group rules live in `app/rules/group_membership.yaml`; friend rules in `app/rules/friends.yaml`; direct chat in `app/rules/direct_chat.yaml`. Read the YAML before changing behaviour.
- Edit the rule first, then register its actions and conditions in the matching service (`GroupMembershipService`, `FriendService`, `DirectChatService`).
- Direct-chat delivery, receipts, edits and deletes are in `DirectChatTransport` and `DirectChatProjection`; keep their wire kinds unchanged.
- Profile photos are public addressable events (kind 30078, d tags `suvidha-avatar:small|large`, see `domain/ProfilePhoto.kt`), published by `ProfilePhotoService` like usernames when Settings → Share profile photo is on (default). Small (96px) for list rows, large (384px) for the photo viewer; other people's are cached in `PeerPhotoStore`.

## Backups
- One encrypted file (`suvidha-backup.suvb`), always swapped in only after a verified write. Scheduled backups reuse a Keystore-protected derived key (`AutoBackupPassphraseStore.loadOrCreateKey`) and skip writing when `BackupFingerprint` matches the last run and the file still exists. Manual backups always write. Do not change the file format without a version bump.

## Release versioning
- Increase `versionCode` in `app/build.gradle.kts` by one for every change set you commit and push. Skip it when only docs, store images or CI files changed: the app is the same, and the bump would start a full CI build. If the remote moved, merge first and bump from the merged value.

## Working rules (from past mistakes)
- Compile and run unit tests before reporting done. Say what was not seen on a device.
- Do not commit or push unless asked. When asked, use a branch if on `develop`.
- Do not change a shipped migration. Do not add colours outside the style palettes. Use the shared sheet and toast components.
- Fix a UI issue everywhere it appears: grep for the same pattern in all screens and prefer one shared component.
- Add every mistake to `MISTAKES.md`.

## Mistake log
Record every mistake in `MISTAKES.md` (date, what went wrong, the fix, and the rule it created).

## Testing
- Arrange-Act-Assert. Name variables `inputX`, `mockX`, `actualX`, `expectedX`.
- Unit-test business logic, projections, repositories and rule workflows. Use in-memory Room or fakes for persistence.
- Cover each rule's conditions and actions, including rejection, rollback and stale state.
