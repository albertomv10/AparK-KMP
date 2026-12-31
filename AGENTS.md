# AparK — Agent Guide

## Project

Kotlin Multiplatform + Compose Multiplatform app for **remembering where a shared vehicle is
parked**. A vehicle can have several members; any of them can park it and everyone sees where it
is. Android and iOS ship from one `:composeApp` module, UI included.

Not a commercial project, but it is built to be publishable: the target is the App Store and Google
Play, so store requirements are treated as real constraints rather than someday-problems.

## Read these first

| Document | What it answers |
|----------|-----------------|
| [`docs/PROCESS.md`](docs/PROCESS.md) | How work happens here: Spec-Driven Development and the Git flow |
| [`docs/ROADMAP.md`](docs/ROADMAP.md) | Architecture review and the phased plan to publication |
| [`docs/DATA-MODEL.md`](docs/DATA-MODEL.md) | Where the schema is **going**, and the method behind it |
| [`docs/NAVIGATION.md`](docs/NAVIGATION.md) | Where a new **screen** goes, and why the tabs are what they are |
| [`docs/FIREBASE.md`](docs/FIREBASE.md) | The two projects, and how to stand one up from zero |
| [`docs/GOOGLE-PLAY.md`](docs/GOOGLE-PLAY.md) | Publishing on Google Play step by step, every form's answer, and the data inventory |
| [`docs/specs/NNN-*/`](docs/specs/) | One folder per feature: `spec.md`, `design.md`, `tasks.md` |
| [`CHANGELOG.md`](CHANGELOG.md) | What has actually shipped |

**Before writing code for a feature, write the spec.** Then the design, then the tasks. Plan mode
*is* the design phase, and approving the plan equals approving `design.md`. Integrate to `main` via
Pull Request — never push to `main` directly, and merge with **Squash and merge**: one commit on
`main` per spec.

**Do not work in a worktree here.** One person, one session at a time, and the gitignored config a
new worktree lacks means it will not even build. Work in the normal checkout, which is the one
Android Studio has open. Say so if a session starts in a worktree anyway.

**Commit what you can verify; wait for what only Alberto can.** Compiling is not verifying. Anything
whose proof is visual, on-device, or behind the login belongs to him — write it, say so, and leave
it uncommitted until he confirms. [`docs/PROCESS.md`](docs/PROCESS.md) has the table.

## Tooling

- **Claude Code**, with the Firebase CLI MCP server configured in `.mcp.json`
  (`npx -y firebase-tools@latest mcp`). It gives direct read access to Firestore, Auth, Functions
  logs and project config, which beats guessing from the client side.
- `opencode.json` is left over from an earlier setup and duplicates the same MCP config. Harmless,
  but it is no longer what drives this project.

## Build & Run

```sh
./gradlew :composeApp:assembleDebug                      # Android debug APK
./gradlew :composeApp:installDebug                       # install on a connected device
./gradlew :composeApp:compileKotlinIosSimulatorArm64     # fast iOS check, no Xcode needed
./gradlew :composeApp:testDebugUnitTest                  # run commonTest on the JVM
./gradlew :composeApp:compileTestKotlinIosSimulatorArm64 # check it also compiles for iOS
```

**`allTests` does not pass, and that is not a bug in the tests.** It links the iOS test binary,
which needs the Firebase frameworks — and those are resolved by SPM from Xcode, so Gradle has no
idea where they are (`ld: framework 'FirebaseCore' not found`). Run the two commands above instead:
the JVM run executes them, the iOS one compiles them. Compiling for iOS matters on its own, because
Kotlin/Native rejects backtick names the JVM accepts — a comma is enough — so a green Android job
says nothing about whether the same test builds for iOS.

iOS runs from `iosApp/iosApp.xcodeproj` in Xcode. To check the Swift side compiles without opening
the IDE:

```sh
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' build CODE_SIGNING_ALLOWED=NO
```

**Compiling Kotlin for iOS does not compile the Swift.** Changes to `iosApp/` — bridges, Info.plist,
build phases — only fail in Xcode, so run the command above before claiming an iOS change works.

**That command is for compiling, not for running.** Without signing the app has no keychain access,
Firebase cannot store the session, and signing in fails with «Ha ocurrido un error inesperado» —
the log says `FIRAuthErrorDomain Code=17995`, an error accessing the keychain. To install it in the
simulator, build without `CODE_SIGNING_ALLOWED=NO`: the simulator signs it locally, with no team.

## Environments

Two **separate Firebase projects**. Which one a build talks to is decided by the config file baked
into the binary, and by nothing at runtime:

| Build | Project | Config file |
|-------|---------|-------------|
| debug | `apark-dev` | `composeApp/src/debug/google-services.json` · `iosApp/FirebaseConfig/debug/GoogleService-Info.plist` |
| release | `apark-617fd` | `composeApp/google-services.json` · `iosApp/FirebaseConfig/release/GoogleService-Info.plist` |

All of those are **gitignored**, along with `Secrets.xcconfig`, `local.properties` and `*.jks`, so a
fresh clone has to regenerate them — see [`docs/FIREBASE.md`](docs/FIREBASE.md).

```sh
npx firebase-tools@latest deploy --only firestore:rules             # dev, via the default alias
npx firebase-tools@latest deploy --only firestore:rules -P prod     # production, explicitly named
```

`.firebaserc` points `default` at **development on purpose**: touching production requires naming it.

## Architecture

**Clean Architecture + MVI**: UI (Compose) → ViewModel → UseCase → Repository (interface) →
DataSource (impl). Koin for DI — `single` for repositories, `factory` for use cases, `viewModel` for
ViewModels, all in `SharedModule.kt`.

**Navigation 3** (`navigation3-ui`, alpha), in **two layers** — see
[spec 009](docs/specs/009-tab-navigation/design.md):

- `RootNavigation` holds one stack: the auth flow plus `Tabs`, the whole tabbed app as a **single
  destination**. Signing in and out move *this* stack with `clear()` + `add()`.
- `TabShell` holds **one `NavBackStack` per tab** — they are plain `MutableList`s, so three tabs
  are three lists — and hands the active one to the `NavDisplay`. It owns the bottom bar, which is
  why the auth screens cannot show it.

Destinations live in `Destiny.kt` and each declares `showsTabBar`, rather than the shell keeping a
list someone has to remember to update.

**Auth flow** (spec 031): Splash → Welcome (the three-step carousel, only the first time on each
device: `welcome_seen`) → Entry → Login/Register → EmailVerification → Tabs. Signing out goes to
Entry (`goToEntry`). Where Splash goes is `startDestination`, a pure function with its test.

**expect/actual** for maps (`AparKMap`), location (`LocationSource`), the social sign-in buttons,
permissions (`LocationPermissionHandler`) and the settings deep link (`OpenAppSettingsHandler`).

### Packages (commonMain)

| Package | Role |
|---------|------|
| `data.repository` | Firestore, Auth, invite and location implementations |
| `data.location` | Platform location source |
| `data.util` | Firestore constants |
| `data.catalog` · `domain.catalog` | The make and model list: loading and merging the bundled JSON, and the accent-blind search |
| `domain.model` | `User`, `Vehicle` (with nested `LocationModel`), `VehicleAttributes` (the closed lists, and `avatarFor`), `VehicleDetails` (what can be edited), `VehicleMember`, `VehicleInvite`, `JoinResult`, `Incident`, `Reminder`, `MaintenanceRecord` (with `latestKm` and `parseEuroCents`), `ReportReason`; `ItvRules`, the ITV deadlines of RD 920/2017 |
| `domain.terms` · `presentation.terms` | The terms of use (spec 037): `TERMS_VERSION`, `termsStatus`, and the gate in front of the tabs with its ViewModel |
| `presentation.report` | «Denunciar» a member (spec 037): the sheet, opened from «⋯» in *Miembros*, and what it offers afterwards |
| `domain.repository` | Repository interfaces |
| `domain.usecase` | One `operator fun invoke()` each |
| `presentation.splash` · `presentation.welcome` · `presentation.entry` · `presentation.auth.*` | Splash and `startDestination`; the welcome carousel, its scenes built from the app's own pieces and `MapSketch`; the entry; login, register, verification and reset, sharing `AuthParts.kt`; Google and Apple in `auth.social.SocialLoginViewModel`, which login and register share |
| `presentation.home` | Map + vehicle carousel: park, and open the detail. No edit mode since spec 016. Each card (specs 031 and 036): the name, with the vehicle's 3D avatar on its right; `ShortParkedText` with the parker's initial; the regulated chip and «N pendientes»; «Aparcar Tiguan», with the vehicle's name, and the default place (the house alone). «1 de 3» is only announced. Parking turns the card into «Aparcado aquí» with «Deshacer», on the same avatar. `MapSelection` and `vehicleToOpen` decide which vehicle the map opens on |
| `presentation.vehicles` · `presentation.account` | The vehicle list, with «Pendiente» on top — every vehicle's due dates that warn (spec 025), then its open incidents (spec 020) — and where vehicles are reordered (spec 016), each row with its avatar (spec 036); and the account: name, email, password, «Vincular con Apple» (spec 032), theme, «Acerca de» with the terms, the privacy policy and the licences (specs 034 and 037), sign out, delete |
| `presentation.licenses` | «Licencias» (spec 034): the list and each licence's text, read from `files/licenses/licenses.json`, written by hand; on iPhone also the notices Google Maps requires, which Swift hands over (`iosGoogleMapsNotices`) |
| `presentation.addvehicle` · `presentation.editvehicle` · `presentation.vehicledetail` | Create/join (the code in eight cells; after creating, «¿Dónde lo dejas normalmente?»), edit, and the detail (spec 031): the name and plate with the avatar beside them (spec 036), a summary — mini map, plate, who parked, three tiles — and four sections: Estado (due dates and incidents), Historial (maintenance), Datos (default place and data) and Miembros (members, invite, transfer, remove); invite also next to edit |
| `presentation.maintenance` | «Historial» in the detail (specs 027 and 031): spent this year and the last km, «Añadir intervención», every record by year, the record sheet, the form, and each type's label and icon. There is no separate history screen any more |
| `presentation.reminders` | The due-dates section of the detail (spec 025): the list, the form sheet, «Hecho» with the proposed next date, and each kind's label, icon and colour |
| `domain.notifications` · `presentation.notifications` | Push notifications (spec 033): `NotificationSettings` and `NotificationType`, `PushMessaging` (the token, its changes, the language and the Android channels — one implementation per platform, bound in Koin); the *Cuenta* section with the five switches and the permission row, `NotificationPrompt` (the Android channels and the one-time permission dialog, in `TabShell`) and `NotificationSettingsViewModel`. The bell in the detail uses the same ViewModel |
| `presentation.regulated` | The paid-parking end time (spec 030): `RegulatedParkingSheet` and its ViewModel — shortcuts, the time picker, how long before to remind, «Como alarma» and the permission notes —, `RegulatedChip` on the map card; and `ParkingRemindersViewModel`, which reconciles what this device scheduled against the vehicles |
| `presentation.incidents` | The incidents section of the detail (spec 019): the list, the report sheet, resolve with «Deshacer», the folded resolved ones, and each code's label and icon — outlined, in the text colour: categories no longer have colours (spec 031) |
| `presentation.vehicleform` | The form shared by create and edit, its pure reducer, and the labels, icons and swatches of each code; the type is required when creating (spec 026); «Avatar» and «Color» in plain sight, before «Más datos» (spec 036) |
| `presentation.components` | The design system (spec 031): `AparkButton` and its variants, `AparkLink`, `SocialButton`, `AparkChip`/`AparkChoiceChip`, `PersonAvatar`, `Plate`, `Tile`/`TileRow`, `SegmentedControl`, `AparkRow`/`RowGroup`, `RoundIconButton`, `AparkTopBar`, `AparkSheet`/`AparkFormSheet`, `AparkDialog`, `AparkSnackbar`, `AparkSwitch`, `AparkTextField`, the mark and wordmark, `VehiclePin` and `MiniMap`; `VehicleAvatarImage` and `FitOneLine` (spec 036); also map, permission handlers, `SectionTitle`, `DraftTextField` (every text field in a sheet or dialog, spec 029), the tab bar with its badges, and `ParkedText` — «Aparcado hace 5 min por Edu», the sentence the list and the detail share; the map card uses `ShortParkedText`, «Hace 5 min · Edu», and still announces the long one (spec 022) |
| `presentation.navigation` | Navigation 3 setup; `SessionViewModel`, the one exit; `PendingCountViewModel`, the badge on *Vehículos* (spec 020) |
| `di` · `ui.theme` · `utils` | Koin modules; the theme (spec 031): `AparKTheme` with the canvas tokens (`AparkColors`, `AparkType`, `AparkRadius`, spacing, elevation) poured into Material 3, and `RealWorldColors` for body paint and the DGT sticker; helpers |

### Firestore collections (as they are today)

| Collection | Document ID | Key fields |
|------------|-------------|------------|
| `users` | `FirebaseAuth.uid` | `email`, `name` — **the only copy the client writes**; `userVehicles: List<String>` — **an ordering hint only**, never the source of the list; spec 033's `notifications: {parking, regulated, incidentOpened, incidentResolved, dueDates}` (booleans, a missing one means on) and `mutedVehicles` (≤ 100 ids), both written with `update()` paths only; spec 037's `terms: {version, acceptedAt}`, the terms accepted, server time |
| `users/{uid}/devices` | The install id, a UUID in DataStore | `token` (FCM), `platform` (`android` · `ios`), `language` (`es` · `en` · `fr`), `updatedAt` (epoch ms), `expiresAt` (timestamp, +60 days, TTL) — its owner writes it; spec 033 |
| `notificationLog` | The trigger's `event.id`, or `due_{vehicle}_{reminder}_{kind}_{date}` | `expiresAt` (+30 days, TTL) — server only, clients are denied all access; it is what stops a notice going out twice |
| `vehicles` | Auto-generated | `name`, `licensePlate`, `ownerId`, `memberIds: List<String>` (owner included), `lastLocation`, `createdAt`, `updatedAt`; and spec 015's `type`, `powertrain`, `fuel`, `make`, `model`, `color`, `emissionsLabel` — codes or text, `""` meaning no data; spec 024's `defaultPlace: {name, latitude, longitude}` (absent or `null` if none) and `lastLocation.atDefaultPlace`; spec 025's `registrationDate` (`AAAA-MM-DD` or `""`, owner only); spec 030's `lastLocation.regulatedUntil` (epoch milliseconds, absent or `null` if none — any member sets it) and spec 035's `lastLocation.regulatedBy` (the uid of whoever set it, written and removed with it); spec 036's `avatar` (one of 7 codes, or `""` for the type's own; owner only) |
| `invites` | The 8-character code | `vehicleId`, `createdBy`, `expiresAt`, `usedBy` — clients are denied all access |
| `reports` | Auto-generated | `reason` (one of 5 codes), `comment` (≤ 280), `reporterId`, `reporterEmail`, `reportedId`, `reportedName`, `vehicleId`, `vehicleName`, `placeName`, `createdAt`, `expiresAt` (+90 days, TTL) — server only, clients are denied all access, the reporter's too — spec 037 |
| `vehicles/{id}/incidents` | Auto-generated | `type` (one of 16 codes, or `custom`), `title` (a custom one's name, 1–40; `""` otherwise, always present), `note` (≤ 280), `status` (`open` · `resolved`), `reportedBy` (uid only), `createdAt`; once resolved, `resolvedBy`, `resolvedAt` and `expiresAt` — spec 019 |
| `vehicles/{id}/reminders` | **The kind** for `itv`, `service`, `insurance`, `tax` — one of each per vehicle, by construction; auto-generated for `custom` | `kind`, `title` (a custom one's name, 1–40; `""` otherwise), `dueDate` (`AAAA-MM-DD`), `dueKm` (service only, absent if none), `note` (≤ 280), `lastDoneDate` (`""` or a date), `createdAt`, `updatedAt` — no author; any member writes them — spec 025 |
| `vehicles/{id}/maintenance` | Auto-generated | `type` (8 codes or `custom`), `title` (a custom one's name, 1–40; `""` otherwise), `date` (`AAAA-MM-DD`), `km` and `costCents` (integers, absent if none), `workshop` (≤ 60), `note` (≤ 280), `createdBy` (a uid or `""`), `createdAt`, `updatedAt` — any member writes them — spec 027 |

> [spec 008](docs/specs/008-vehicle-membership-model/spec.md) shipped this shape.
> [`docs/DATA-MODEL.md`](docs/DATA-MODEL.md) describes where the rest is going. Spec 019 built the
> first subcollection, `incidents`; spec 025 the second, `reminders`; spec 027 the third,
> `maintenance`.

## Backend — Cloud Functions

`functions/` is the only server-side code (TypeScript, Node 22): one `onDocumentDeleted` trigger on
`vehicles` doing five independent cleanups under `Promise.all` — the members' `userVehicles`, the
vehicle's invites, and its `incidents` (spec 019), `reminders` (spec 025) and `maintenance` (spec 027) subcollections with
`recursiveDelete` — plus two
callables for sharing that exist because the rules deny clients any access to `invites` at all.

**Push notifications** (spec 033) are five more functions in `notifications.ts`, with the decisions in
`notificationPlan.ts` and the texts in `notificationText.ts`, both import-free and tested from `tools/`:

- `notifyParking` (`onDocumentUpdated` on `vehicles`), `notifyIncidentOpened` (`onDocumentCreated` on
  `incidents`, only if `open`) and `notifyIncidentResolved` (`onDocumentUpdated`, `open` → `resolved`)
  notify the **other** members — minus whoever turned that type off or muted the vehicle. Reopening
  does not notify.
- `notifyDueDates` is the project's **first scheduled function**: `0 9 * * *`, `Europe/Madrid`, which
  creates a Cloud Scheduler job (`firebase-schedule-notifyDueDates-europe-west4`). It queries
  `collectionGroup(reminders)` for `dueDate in [today+7, today+1, today−1]` — "expired" arrives the
  day after — and notifies **every** member, since due dates have no author. To run it now: Cloud
  Scheduler → *Forzar ejecución*.
- `scheduleRegulatedNotice` and `notifyRegulatedEnd` (spec 035) tell the other members 5 minutes before the
  paid-parking end time. The first, `onDocumentUpdated` on `vehicles`, enqueues a **Cloud Task** for
  «end − 5 min» when `regulatedUntil` changes; the second, `onTaskDispatched`, re-reads the vehicle and
  notifies only if the end is still that one. **Tasks are never cancelled**: parking again, changing or
  removing the time just leaves a task that does nothing. Whoever set it (`regulatedBy`) is left out:
  their phone has its own reminder. With 5 minutes or less to go, nothing is scheduled.
- `claimDeviceToken` (`onDocumentWritten` on `users/{uid}/devices/{id}`) deletes the same token under
  any other account, so a phone that changed account stops getting the old one's notices.
- Every send first `create()`s its `notificationLog` key; `ALREADY_EXISTS` means already sent, which
  makes retries and a forced scheduler run harmless. Then `sendEach`, and the devices FCM answers
  `registration-token-not-registered` or `invalid-registration-token` for are deleted — **not**
  `invalid-argument`, which is a malformed message and would wipe every device.
- **Texts are written on the server, in the device's language** (`devices.language`). The incident
  and due-date labels are duplicated in TypeScript; `tools/test/notifications.test.ts` compares them
  with `strings.xml`, so changing one without the other fails CI.
- **In the emulator nothing is sent, nor any task enqueued** («Would schedule»; without a Tasks emulator
  the SDK could create a real one in Google): with `FUNCTIONS_EMULATOR` it logs «Would notify» with the
  recipients. The scheduled function does not run there at all (no Pub/Sub emulator); call the handler
  directly.
- `deleteAccount` deletes the person's `devices` before their `users` document.

`propagateUserProfile` (spec 011) is an `onDocumentUpdated` trigger on `users/{uid}`. The client
writes the name **only there**; the function copies it into `lastLocation.user` of every vehicle that
person parked last — one transaction per vehicle, re-checking who parked — and into the Auth
`displayName`. It copies the email only if it matches the account's, because `users` is writable by
its owner. Most writes to `users` are reorders, and those return at the first check.

`deleteAccount` (spec 012) is a callable, and the only way an account is meant to disappear. It
refuses unless the ID token's `auth_time` is under five minutes old — it does not trust the client to
have re-authenticated — and answers that as `{status: "requires-recent-login"}`, not as an error,
for the same reason `joinVehicleWithCode` does: gitlive cannot read an `HttpsError` code from common
code. Then, each step idempotent: the vehicles where the person is a member (one transaction each,
re-read before deciding — deleted if they were alone, otherwise they leave, ownership passes to the
first remaining member, and their copy in `lastLocation.user` becomes `null`), the vehicles they
parked last but no longer belong to (anonymised), their invites, `users/{uid}`, and **the Auth
account last**, so a failure halfway leaves something to retry from. The decision per vehicle is the
pure `planVehicle`, tested in `tools/test/account.test.ts`.

- **A test in `tools/` can only import files from `functions/` that import nothing.** CI's rules job
  installs `tools/` alone, so `firebase-functions` does not resolve there; locally it does, because
  `functions/node_modules` exists, and the test passes on your machine and fails in CI. That is why
  `planVehicle` and `isRecentLogin` live in `accountPlan.ts`, apart from the handler in `account.ts`.

`cleanupDeletedAccount` (spec 034) is an `onUserDeleted` trigger, 2nd gen, with retries: whoever is deleted from
the Firebase console gets the same cleanup, because both call `deleteAccountData`. It also fires after
`deleteAccount`, and finds nothing. **A function with retries needs `--force` on its first deploy** to each
project, and the Admin SDK's bulk `deleteUsers` does not fire it.

`getVehicleMembers` (spec 014) returns a vehicle's members with **one label each** — their name, or
their email if they never set one — because nobody can read anybody else's `users/{uid}`: it carries
`userVehicles`. It is called when the detail opens and again whenever `memberIds` or `ownerId`
change, so names are not live. The `members` map that `DATA-MODEL.md` proposes is still deferred:
it would need a migration and six places keeping it in sync. Not being a member comes back as
`{status: "not-member"}`. `memberList` lives in `membersPlan.ts`, with no imports, for the reason
above.

- **The owner may transfer ownership and remove members from the client, and the rules prove the
  limits** (spec 014): `ownerId` must stay inside `memberIds`, and `memberIds` may only shrink
  (`hasOnly(resource.data.memberIds)`) — members get in only through an invite code. Removing
  someone else is `removeMember`, which touches only the vehicle; `removeUserFromVehicle` also
  removes the id from the caller's own `users`, and used on another person the whole batch fails.
- **The detail screen reads its vehicle from the list query, not from the document.** A listener on
  `vehicles/{id}` answers PERMISSION_DENIED the moment you are removed; the `memberIds` query simply
  stops returning it, which is what lets the screen say "you no longer have access" instead of
  failing. `getVehicleById` was removed for that reason, and nothing should bring a by-id read back
  without handling it.

**Reporting a member** (spec 037) is `reportMember`, a callable: it checks that both people are members, copies the
names from the documents and stores the report. Its log line, `Member reported`, is what a Google Cloud alert turns
into an email to Alberto. **That text is part of the alert's filter**, and the alert lives only in each project's
console: change it in both, or nobody hears about a report. It carries the reason and the id, never who. How a report
is handled is in [`docs/GOOGLE-PLAY.md`](docs/GOOGLE-PLAY.md).

`revokeInvitesOnLeave` (spec 037), `onDocumentUpdated` on `vehicles`, deletes the unused invites when someone leaves
`memberIds`, whichever app version did it. **Only those created before that write**: it runs a few seconds later, and
would otherwise kill the code an owner creates right after removing someone.

**Every callable is declared with `CALLABLE`**, the shared options in `index.ts`: the region and
`enforceAppCheck`, read from `ENFORCE_APP_CHECK`. Only `functions/.env.apark-617fd` sets it — versioned, no
secrets in it, loaded only when deploying to production — so `apark-dev` and the emulators take calls
without a token. `tools/test/appCheck.test.ts` fails if a new callable skips it. The Functions emulator does
not verify App Check tokens: it only tells a missing one from a present one.

```sh
npm --prefix functions run build
npx firebase-tools@latest deploy --only functions            # dev
npx firebase-tools@latest functions:log
```

- **Region is not a free choice**: Firestore is in `eur3` in both projects, so functions go to
  `europe-west4`. The Eventarc trigger itself is created in `eur3`, next to the database. **One
  exception: `notifyRegulatedEnd` is in `europe-west1`**, because Cloud Tasks does not exist in
  `europe-west4`; it is the other region holding a full copy of an `eur3` database.
- **The first 2nd-gen deploy to a new project fails, and that is expected.** Firebase enables Cloud
  Build, Artifact Registry, Eventarc, Run and Pub/Sub in the same run, then grants IAM roles to
  service agents Google is still creating. Wait a couple of minutes and retry rather than touching
  permissions. Pass `--force` the first time so Artifact Registry gets a cleanup policy.
- **A callable created without its public invoker binding answers 401 to everything**, before your
  code runs. It shows up in the logs as `The request was not authorized to invoke this service`.
  The binding is applied on *create*, so a function that failed to build and was later *updated* can
  end up without it — delete it and redeploy.
- **A TTL policy on `invites` is part of how this works.** Each project deletes invitations seven
  days after `expiresAt`. It was created by hand per database; since spec 025 it is also in
  `firestore.indexes.json` as a field override with `"ttl": true`, so `deploy --only firestore:indexes`
  keeps it — and a `--force` deploy no longer deletes it, which it would have with the file empty.
  See [spec 007](docs/specs/007-invite-cleanup/spec.md).
- **So is one on `incidents`** (spec 019), also on `expiresAt`, a field only resolved incidents
  carry: resolving sets it 30 days ahead, «Deshacer» removes it. It is a collection-group policy,
  set by hand in each database and versioned in `firestore.indexes.json` like the one above. Without it the resolved ones pile up; the app hides those older than
  30 days anyway (`incidentsView`), so the policy keeps storage clean, not the screen.
- **Re-seeding with the Functions emulator running used to wipe what it had just seeded.** The seed
  deletes the vehicles and recreates them **with the same ids**; each delete fires
  `cleanupVehicleReferences`, which runs after the recreate and took the new incidents and
  `userVehicles` entries with it. `seed-emulators.ts` now disables background triggers through the
  emulator Hub while it writes. Production never reuses an id, so this is a seed-only race.
- **Import narrowly**: `firebase-functions/logger`, *not* the `firebase-functions/v2` barrel, which
  pulls in every provider and breaks deploy-time analysis.

## The web pages — `web/` and `store/`

Firebase Hosting serves `web/`: the privacy policy and the account deletion page (spec 034) and the terms of use (spec 037), in three languages,
plain HTML and CSS with a strict `Content-Security-Policy` in `firebase.json`. Deployed by hand with
`--only hosting`; production answers at `aparkapp.es`, and the app opens it there.

- **What the app stores is described in four places**: the policy in its three languages and the inventory in
  `docs/GOOGLE-PLAY.md`, which is what the Google Play forms were answered from. A new field about a person means
  touching all of them.
- **Firebase Auth's emails open `/__/auth/action` on that same site.** Our CSP would break that page, but Firebase
  does not add it under `/__/auth/`, even with the rule on `**` — checked on `apark-dev`. Check it again if the
  headers change: `curl -sI …/__/auth/action`. The links use `apark-617fd.firebaseapp.com`, not our domain: Firebase
  refuses the change with `EMAIL_TEMPLATE_UPDATE_NOT_ALLOWED`, for no published reason.
- **That page asks for a tap to verify an email**, «Completar verificación»: opening the link is not enough. The
  app's texts name the button in each language. Changing the email does not ask for it.
- `store/google-play/` holds the listing's texts and images. `tools/store/render-listing.swift` draws the images
  from screenshots taken with the data of `tools/store-demo.ts`.

## Code graph — graphify

[graphify](https://github.com/Graphify-Labs/graphify) indexes the repo into a queryable graph. Use
it to *locate* things instead of grepping; it stores signatures and line numbers, not bodies, so it
will not save you from reading the code you are about to change.

```sh
graphify update .                 # rebuild: ~3s, 0 tokens, tree-sitter only
graphify explain "HomeViewModel"
graphify path "A" "B" --undirected
```

- **Prefer the CLI over the `/graphify` skill when cost matters** — `graphify update .` spends no
  tokens; the skill's semantic phase needs an LLM, which is you.
- **Rebuild before trusting it.** A stale graph is confidently wrong about deleted code.
- **It cannot see the DI wiring.** Koin resolves at runtime, so there is no edge from a ViewModel to
  its UseCase. **A missing edge is not evidence that nothing uses something.**
- **Treat "Surprising Connections" as noise.**
- `graphify-out/` is gitignored. The binary lives in `~/.local/bin`, not on `PATH` by default.

## Tech Stack

| Layer | Choice |
|-------|--------|
| UI | Compose Multiplatform 1.9.3, Material 3 |
| Language | Kotlin 2.3.0 — the Compose Compiler plugin is bundled, no separate version |
| DI | Koin 4.1.1, koin-compose-viewmodel |
| Navigation | JetBrains Navigation 3 `navigation3-ui:1.0.0-alpha06` |
| Backend | Firebase Auth + Firestore + Functions (`dev.gitlive:firebase` 2.4.0) |
| Maps | Google Maps — `maps-compose` on Android, native `GMSMapView` on iOS |
| Auth | Email/password, Google (Credential Manager / GIDSignIn), Apple |
| Serialization | kotlinx.serialization |

## Key Gotchas

### Build and release

- **A missing R8 keep-rules file is a warning, not an error.** `proguardFiles(..., "…")` resolves
  against the *module* directory, so it must be `composeApp/proguard-rules.pro`. It once lived in
  `composeApp/src/`, and R8 printed `Supplied proguard configuration does not exist:` and **built a
  release APK anyway**, with none of the project's keeps. Nothing fails loudly, and iOS has no R8,
  so testing releases on a real iPhone cannot catch it. Verify via
  `composeApp/build/outputs/mapping/release/mapping.txt`: the domain models must map to themselves.
- **The iOS *release* link is the hungriest step of the whole build, and it runs inside the Gradle
  daemon.** Kotlin/Native runs LTO there (`DevirtualizationAnalysis`): about 3 GB of live data plus
  bursts of huge temporary arrays. The compiler runs **in-process** by default, so its ceiling is
  `org.gradle.jvmargs`. **`kotlin.native.jvmArgs` is ignored in that mode** — the plugin only checks
  it for `-ea` — and applies only with `kotlin.native.disableCompilerDaemon=true`. It sat in
  `gradle.properties` for a month as "the fix" for an `OutOfMemoryError` while the daemon stayed at
  4 GB, until the same error came back. Measured with compile and link in one daemon and the JVM
  capped at 3 CPUs like the CI runner (`-XX:ActiveProcessorCount=3`): at 4 GB the heap filled to
  4093 MB and survived only on emergency full compactions, at 5 GB it still needed one, at 6 GB
  none, peaking at 5.6 GB. Hence `-Xmx6144M`. If it fails again, **measure before raising it**: run
  the link with `-Xlog:gc:file=…` and look for `Pause Full`, which is the heap running out of room.
- **In CI that link is also slow, and that part is CPU, not memory.** On GitHub's macOS runner
  (Apple M1 virtual, 3 CPUs, 7 GB), the Kotlin phase of the Release build took 20 minutes in
  [PR #43](https://github.com/albertomv10/AparK-KMP/pull/43), with free memory never under 32 % and
  swap at zero until the last three minutes. The same step has taken 5, 13 and 24 minutes on that
  same kind of machine, so the spread is the host, not the build: a bigger heap prevents the crash,
  it does not buy speed. The measuring script lives in that PR; if you measure again, trust the
  system's free-memory percentage, because summing `ps` RSS counts shared memory once per process —
  it reported 11 GB on a 7 GB machine.
- **The secrets plugin copies *every* `local.properties` key into `BuildConfig`, in every variant.**
  That put the signing keystore passwords and path into the app: release got away with it only
  because R8 drops constants nobody reads — borrowed protection, one `keep` rule from leaking —
  while **the debug APK carried them in plain text**. `secrets { ignoreList }` now limits it to
  `MAPS_API_KEY`, which the manifest genuinely needs. Anything else should reach Gradle through
  `signingSecret()`, which never touches `BuildConfig`.
- **The Functions emulator needs `@firebase/app`, which nothing declares.** Its runtime loads the
  `firebase-functions/v2` barrel — the one our own code is careful *not* to import — which pulls in
  the Realtime Database provider, whose `@firebase/database-compat` requires `@firebase/app` without
  listing it as a dependency. Without it every callable dies with `Cannot find module '@firebase/app'`
  and the emulator reports only "your function was killed". It is a devDependency of `functions/`
  for that reason alone; deploys never needed it.
- **Adding a library means adding its licence** (spec 034). `./gradlew :composeApp:checkLicenses`, also in CI,
  compares the Maven groups of both platforms and the Swift packages with `licenses.json`, and fails if one is
  missing.
- **The app's data does not travel to a new phone, on purpose** (spec 034): it took the session and the install id
  along, so two phones shared one `devices` document and one stopped getting notices. On Android,
  `allowBackup="false"` alone does not stop a device-to-device transfer since Android 12; `dataExtractionRules`
  does. On iOS the settings live in `Application Support/settings`, and **the folder** is what is excluded from
  the backup: DataStore writes a temporary file and renames it, which would lose a mark on the file.
- **A release is signed only if the keystore's data is in `local.properties`**: without it, `assembleRelease` and
  `bundleRelease` come out unsigned. Google Play takes the signed AAB from `bundleRelease`.
- **Kotlin `Boolean` crosses to Swift boxed** as `KotlinBoolean`: read it with `.boolValue`, and
  construct it with `KotlinBoolean(bool:)`. When in doubt, check the generated
  `ComposeApp.framework/Headers/ComposeApp.h`.

### Firebase and OAuth

- **An Android OAuth client is globally unique on (package name + SHA-1)** across *all* Google
  projects. Registering the same debug fingerprint in a second project silently fails, and Google
  Sign-In there dies with `[28444] Developer console is not set up correctly`, which says nothing
  about the real cause. Removing the SHA in Firebase **unlinks but does not delete** the underlying
  OAuth client — it has to be deleted in Google Cloud → APIs & Services → Credentials.
- **`firebase apps:sdkconfig --out` does not create the parent directory.** It fails, writes
  nothing, and the next symptom is a debug build quietly talking to production, because the plugin
  falls back to the module-root `google-services.json`.
- **`apps:android:sha:create` reports `Failed to create SHA certificate hash` and registers it
  anyway.** Verify with `sha:list`; do not trust the exit code.
- **Listening to a Firestore document that does not exist returns PERMISSION_DENIED**, not "not
  found", because the rule dereferences a null `resource`. That used to crash the app and was
  survived with `retryWhen` + `catch`. **Spec 008 removed the need**: vehicles come from a query
  Firestore can prove safe, so nothing is ever asked for that cannot be answered. Keep it in mind
  before reading a document by id somewhere new — the hazard is still there, just not on that path.
- **Sign in with Apple needs the debug App ID as *primary*, not grouped with release's** (spec 032).
  Grouped, Xcode cannot sign the debug build and says only «The capability associated with
  "APPLE_ID_AUTH" could not be determined». A Sign in with Apple key is tied to one primary App ID,
  so there are **two `.p8` keys**: «AparK» (APNs, DeviceCheck, release sign-in → `apark-617fd`) and
  «AparK debug» (debug sign-in → `apark-dev`). Each project's Apple provider needs its key, or
  revoking fails — and without revoking the app will not delete the account.
- **Firebase links Apple to an existing account on its own** (spec 032): Apple is a *trusted*
  provider, so signing in with Apple with the gmail of a Google account, or the email of a verified
  password account, simply adds `apple.com` to it. *account-exists-with-different-credential*
  (17012) practically never comes from Apple — the design expected it, and the dialog built for it
  was removed after testing. With «Hide my email» the address differs and a **new** account is
  created; that is what «Vincular con Apple» in *Cuenta* is for.
- **Apple gives the person's name only on the first authorization**, ever, per Apple ID and app.
  `SocialLoginViewModel` saves it when it creates `users/{uid}`. To get it again while testing,
  remove AparK in *Settings → Apple ID → Sign in with Apple*.
- **Deleting an account with Apple revokes first** (spec 032): re-authenticate with Apple → revoke
  with `Auth.revokeToken(withAuthorizationCode:)` (Swift, through `iosAppleTokenRevoker`) →
  `deleteAccount`. If revoking fails nothing is deleted. Android has no Apple: an account with Apple
  linked confirms with its other method there, and an Apple-only one is told to use an iPhone.
- **App Attest verifies on the ad hoc IPA and on a Release run from Xcode**, because both carry
  `iosAppRelease.entitlements` with the `production` environment; Firebase rejects `development`
  tokens. What made iPhones «invalid» before spec 032 was the missing entitlement and, after it,
  the App Attest provider not yet registered for *IOS AparK RELEASE* in App Check.
- **`firebase functions:log` does not show recent entries**: on 2026-12-20 it stopped at the 17th,
  which looked like nobody calling `getVehicleMembers`. The Firebase MCP's `functions_get_logs`
  shows them, with `"verifications":{"app":…,"auth":…}` per call. It reads the *active* project:
  switch it to `prod`, and back to `default` when done.

### App code

- **The session has one exit.** `SessionViewModel`, scoped to `TabShell`, watches `authStateChanges`
  and goes to the login on `null`, whatever caused it. The sign-out button does not navigate. Firebase
  **revokes the session when the email or the password changes** — the email one happens outside the
  app, when the link is opened — and before this the app stayed on tabs where everything failed. When
  an operation on the current user comes back as a dead session, `FirebaseAuthRepository` signs out
  itself, which is what triggers the exit.
- **The terms of use are a gate inside `TabShell`, not a destination** (spec 037): it is the one place every sign-in, and
  every session already open, goes through. It sits after the three stacks are created, so a tapped notice waits behind
  it and opens on accepting. What the phone remembers (`terms_accepted_{uid}`) opens it without the network; otherwise it
  asks the **server**, never the cache, for 10 seconds at most. **No answer lets the person in**, and it asks again when the
  app comes back to the foreground: nobody is left without seeing their car. Accepting does not wait for the write.
  An important change means raising `TERMS_VERSION`, so a new app version; fixing a typo on the web does not. The rules do not
  require it, on purpose: 2.3.0 knows nothing about it.
  The screen is two checkboxes: the terms are **accepted**, the privacy policy only **read**, because accepting it would
  look like a consent, which the GDPR treats apart.
- **A `LinkAnnotation` that wraps onto two lines catches taps in the whole rectangle around them** (spec 037): tapping
  the start of the sentence opened the page instead of ticking the box. In `TermsScreen` the link is its own `Text` in a
  `FlowRow`, without Compose's 48 dp touch margin, which would cover half of the line above.
- **There is no «Bloquear», on purpose** (spec 037): people only meet inside a vehicle and only get in with a code, so
  leaving or removing someone is the block. «Denunciar» names the person in every language, because *Report* and
  *Signaler* are already the incident buttons.
- **Incidents (spec 019) store only who reported and resolved, by uid**; the name comes from the
  members list the detail already loads (`getVehicleMembers`), through `whoIs`. Someone who left, or
  deleted their account, simply shows no name — there are no copies to keep in sync.
- **An incident is its type** (spec 019). `IncidentCategory` only groups the options in the form and
  is never stored; a category alone cannot be reported. What fits no type is
  `IncidentType.CUSTOM`, the only one that stores a name (`title`): the others are translated by
  the app. Codes follow spec 015's rule — `IncidentType.fromCode` gives `CUSTOM` for anything
  unknown, shown as «Incidencia». `IncidentType.appliesTo(powertrain, fuel)` decides which types the
  form offers: no «Poca carga» on a petrol car, «AdBlue» only on a diesel.
- **Reporting uses `document` + `set`, never `add()`**: `add()` waits for the server to return the
  document, and offline it never returns. Server timestamps are read with
  `ServerTimestampBehavior.ESTIMATE`, so an incident reported offline says «hace un momento» instead
  of having no date.
- **Every vehicle's open incidents come from one listener per vehicle** (spec 020), the same query
  the detail opens: `ObserveOpenIncidentsUseCase`, used by *Inicio*, *Vehículos* and the badge. The
  Firestore SDK shares identical queries, so three screens do not mean three times the reads. Each
  caller opens them inside a `flatMapLatest` on **the set of vehicle ids**, never on the vehicle
  list: the list emits every time someone parks, and keying on it would reopen every listener for
  nothing. Each listener catches its own error, so one failing vehicle does not end the `combine`;
  and what is shown is always joined against the current vehicle list (`pendingOf`), so a vehicle
  you were removed from disappears at once. Removing a member in the emulators produced no
  `Listen … failed` on either platform: the list drops the vehicle and its listener closes first.
- **Prepending items to a `LazyColumn` that is already drawn scrolls the new ones out of view.** It
  keeps the first visible item, by key, where it was. «Pendiente» appears above the vehicles once its
  incidents arrive, and the screen opened with it hidden under the top bar. `VehiclesScreen` calls
  `requestScrollToItem(0)` during composition, before the new rows are measured, when the list was
  at the very top.
- **`NavigationBarItem` clears the icon's semantics when the item has a label**, so it is not read
  twice — and a `Badge` inside the icon goes with it. The badge's description lives on the label
  (`AparkBottomNavigationBar`), so TalkBack says «Vehículos, Incidencias abiertas: 3».
- **A listener error that escapes `viewModelScope` closes the app, on both platforms** (spec 021).
  When the session ends, Firestore re-sends every listener without credentials and the rules answer
  PERMISSION_DENIED — often *before* `authStateChanges` emits `null` and `flatMapLatest` cancels
  them. `HomeViewModel` and `VehiclesViewModel` did not catch it, and an app started with a session
  the server no longer accepted crashed on launch. Every Firestore flow collected in a ViewModel goes
  through `catchListenerFailure` (`utils/ListenerFailures.kt`), **inside** the `flatMapLatest` — outside,
  the error would also end the session listener. It tells the two cases apart with
  `getCurrentUser()`, not `authStateChanges`: Firebase clears the user before it tells Firestore, so
  by the time the denial arrives the session is already known to be gone, and that is not a failure.
  With the session alive it is one: it goes to Crashlytics, and Home and Vehicles say so.
- **The default place (spec 024) is the one piece of a vehicle any member may change.** The owner
  changes everything else; a member may only park, leave, or write `defaultPlace` — and nothing else
  in that same write, which a rules branch of its own proves. `null` counts as "no place", because
  `createVehicle` writes every field of `Vehicle`. Whether the vehicle is *at* its place is the mark
  `lastLocation.atDefaultPlace` **and** the place still existing (`parkedAtPlace`): it is a mark, not a
  copy of the name, so renaming shows at once and removing it un-names the spot.
- **A due date (spec 025) is a day, not an instant, and is stored as text `AAAA-MM-DD`.** A
  `Timestamp` at midnight moves a day in another time zone; text does not, and it still sorts and
  compares in date order, so phase 4's `collectionGroup(reminders) where dueDate <= X` works on it. The
  calendar (`DateField`, Material 3's `DatePicker`) speaks UTC milliseconds at midnight, and converts
  only in UTC for the same reason. Fixed kinds use the kind as the document id, which is what makes
  «one ITV per vehicle» hold without a query; `custom` gets an automatic id the rules forbid from being
  a kind.
- **«Pendiente» and the badge depend on the date, not only on the data** (spec 025): a due date starts
  warning 30 days before, on a day when nothing is written. `todayFlow` emits today's date and
  re-checks every minute; both `VehiclesViewModel` and `PendingCountViewModel` combine it with the
  listeners. Due dates come first in «Pendiente», soonest first; the badge adds them to the incidents.
- **gitlive encodes default values unless told otherwise.** A `@Serializable` with `val x: Int? = null`
  writes `x: null`, and a rule that wants the field *absent* rejects it. `FirestoreReminderRepository`
  passes `encodeDefaults = false` for that reason; the incidents pass `true` on purpose, because there
  every default must be written. `FirestoreMaintenanceRepository` does as the reminders do, and
  removes `km` or the cost on edit with `FieldValue.delete`.
- **A maintenance cost is stored in integer cents** (spec 027): no rounding in Kotlin or in the
  rules. It is typed as text and read by `parseEuroCents`, which takes «120», «120,5» or «1.234,56»:
  the last separator is the decimal one if one or two digits follow it, and a thousands one if three
  do. `euroText` shows it per language — «1.234,56 €», «€1,234.56», «1 234,56 €».
- **«Deshacer» a deleted maintenance record recreates it with its id**, and whoever undoes may not
  be whoever wrote it. So `createdBy` may be the writer, any current member, or `""`, and the app
  sends the original author if still a member, `""` otherwise. Both show no name when nobody matches.
- **The ITV proposal follows RD 920/2017, art. 6, and only for cars and motorbikes** (`ItvRules.kt`).
  Vans and motorhomes go as M1 or N1 depending on their registration document, which the app does not
  know, so they get no proposal; mopeds (first at 3 years) cannot be told from motorbikes and follow
  the motorbike rule. A proposal is always labelled as one: the inspection report is what counts.
- **A read-only `OutlinedTextField` does not report taps on iOS**: it takes focus and nothing else, so
  `DateField` opens its calendar from a transparent `clickable` layer on top, leaving the clear button
  free.
- **Parking at the default place does not wait for the write**, unlike parking by GPS: it is meant
  for underground garages, where there is no signal and the write never returns. `HomeViewModel`
  confirms at once, with «Deshacer», and reports a failure only if the write later fails.
- **The paid-parking reminder is local, and only on the device that set it** (spec 030). Everyone
  sees `lastLocation.regulatedUntil`; the reminder is scheduled by that phone alone, with no server,
  and the phone remembers what it scheduled in DataStore (`ParkingReminderStore`).
  `ParkingRemindersViewModel`, in `TabShell`, cancels an entry whose vehicle is gone or whose time
  changed — so parking again, which rewrites `lastLocation`, cancels it, but **only with the app
  open**: no push cancels it. It ignores entries younger than 30 s, because saving records the entry
  before the Firestore write comes back, and the listener still showing the old time would cancel what
  was just scheduled. A rules branch of its own lets any member change only that field and
  `regulatedBy`, on a parked vehicle, up to 8 days ahead. The other members' notice, 5 minutes before,
  is the server's (spec 035).
- **On Android, «Como alarma» is a service, not a notification sound.** The first version played the
  alarm sound through the notification channel, `USAGE_ALARM` and all, and HyperOS silenced it on
  silent mode, with no stop or snooze. Now `setAlarmClock` fires `ParkingReminderReceiver`, which
  starts `ParkingAlarmService`: a foreground service of type `systemExempted` — the type Android
  reserves for alarms of apps holding `SCHEDULE_EXACT_ALARM`, so it is only started with that
  permission — that plays the alarm tone itself, vibrates and stops after 10 minutes. Its notification
  has «Detener» and «Posponer 5 min» and a full-screen intent to `ParkingAlarmActivity`, over the lock
  screen. Three things learnt testing it:
  - **`NotificationCompat.setSilent(true)` kills the full-screen intent**: it puts the notification in
    a group that alerts only through its summary, and Android then does not open it. The channel has
    no sound instead.
  - **`USE_FULL_SCREEN_INTENT` is user-granted on Android 14+**: Play grants it by default only to
    clock and calling apps. Without it the notification shows as a heads-up with its buttons, and the
    sheet offers the setting. A sideloaded debug build has it granted, so test the denied case with
    `appops set … USE_FULL_SCREEN_INTENT deny`.
  - **Xiaomi also needs «Mostrar en pantalla de bloqueo»** (Otros permisos), which the app cannot
    read. Exact alarms reached the Xiaomi without enabling autostart.
- **iOS alarms are AlarmKit, from iOS 26, through a Swift bridge** (`ParkingAlarms.swift`); below 26
  the box does not appear. It needs no entitlement and works without the paid account, only
  `NSAlarmKitUsageDescription` — **in `Info.plist`, not as `INFOPLIST_KEY_…`**: Xcode drops build
  settings for keys it does not know, silently, and without the text iOS never offers the permission
  and the app falls back to a plain notification. The notification path asks for permission and
  waits for the answer before adding the request; adding it first loses it.
- **A parking notice needs the timestamp to move forward** (spec 033): `after.timestamp >
  before.timestamp`. «Deshacer» restores the old location with its old time, and a change to
  `regulatedUntil` alone keeps it, so neither notifies. **The same person parking again within 5
  minutes of their previous parking does not notify either** — that is moving the pin; anyone else
  parking always does. The window counts from their previous parking, not from the last notice.
- **Push uses the native SDKs, not gitlive** (spec 033), which has no messaging on iOS: Android
  `firebase-messaging` with `AparkMessagingService`, iOS the `FirebaseMessaging` SPM product with an
  `AppDelegate` (`PushNotifications.swift`, via `@UIApplicationDelegateAdaptor`) that hands the APNs
  token to Messaging and the FCM token to Kotlin (`iosOnPushTokenChanged`). `SessionViewModel`
  registers the device on sign-in and on every new token; it rewrites the document only if the token or
  the language changed, or every 7 days to keep the TTL alive. Signing out deletes it first (3 s at
  most), then signs out. A notice's `data` carries `vehicleId` and `target` (`map` for parking,
  `detail` otherwise), and both platforms feed `PendingVehicleOpen`.
- **An Android channel's importance cannot be raised once it exists** — the user owns it. Parking
  started on `parking_events` at `IMPORTANCE_DEFAULT`, and the notice arrived in the shade with no
  banner, so nobody saw it. It is now `parking`, at `HIGH`, and the old channel is deleted on start.
  Changing a channel's importance again means a new id, in the app and in `ANDROID_CHANNEL` on the server.
- **The permission dialog only shows if the permission is not granted**, once per install
  (`notifications_asked`), the first time there is a vehicle. A phone that already granted it — for
  the paid-parking reminder — never sees it.
- **The vehicle pin is drawn once, in common code, for both platforms** (spec 031): `drawVehiclePin`
  on a `DrawScope` — the selected one with its type icon, the parker's initial in their colour and
  the name above; the others small; the one at its default place with the house. Android draws it in
  a `Canvas` inside `MarkerComposable`; iOS renders it to an `ImageBitmap` with `CanvasDrawScope`,
  encodes it as PNG with Skia and hands Swift a `UIImage` at screen scale (`VehiclePinImage.ios.kt`),
  which Swift sets as `marker.icon` anchored at the tip. Identical by construction; Swift no longer
  draws pins.
- **A person's colour is their position in `memberIds`** (`personSlot`, four colours that repeat; grey
  if the parker is no longer a member). It is the same on every phone because the array is, and it
  needs no field: if someone leaves, those after them change colour, which was accepted.
- **A long press on a pin is never «park here»** (spec 024). Only the selected vehicle's pin is
  draggable; a long press on it starts the drag, and on any other pin does nothing. Both SDKs also
  report that long press to the map — iOS for every marker, Android for the non-draggable ones — and
  the selected vehicle used to jump to the finger, or onto the other vehicle. Each platform
  hit-tests the press against the pins first: `isOnMarker` in Swift, `isOnPin` in Kotlin.
- **iOS has two `GMSMapView`s now**: the carousel's, owned by `MapLocationController.shared`, and
  the default-place picker's, built by `iosPlacePickerFactory` with its own `PlacePickerController`.
  They must not share a delegate or a reference, or the carousel's camera orders land on the picker.
  Both style themselves through `applyMapStyle`, which pins `overrideUserInterfaceStyle`.
- **Parking signs `ParkedBy.email` with the email in the ID token** (`tokenEmail()`), not the one in
  `users` nor the profile's. The rule compares it with `request.auth.token.email`; the document lags
  behind after an email change, and **`reload()` updates the profile but not the token** — which is
  why `reloadUser()` also forces a token refresh.
- **Android blocks cleartext HTTP, and the emulators speak nothing else.** The debug variant sets
  `usesCleartextTraffic` through a manifest placeholder, `true` only when `APARK_EMULATOR_HOST` is
  set — so a normal debug against `apark-dev`, and every release, still refuse it. Before that the
  Android app had never been able to sign in against the Auth emulator: «Cleartext HTTP traffic to
  10.0.2.2 not permitted», shown as an unexpected error.
- **The Auth emulator does not revoke the session on an email change**, real Firebase does. To test
  how the app reacts, set `validSince` by hand (`accounts:update` with `Bearer owner`). The link
  itself comes from `GET :9099/emulator/v1/projects/apark-dev/oobCodes`.
- **`AuthFailure`'s reason depends on the operation.** On Android a badly formatted email arrives as
  `InvalidCredentials`, like a wrong password, and a revoked session as `InvalidUser`, like an unknown
  account at login; on iOS gitlive types 17021 (*token expired*) as `InvalidCredentials`. That is why
  `toAuthFailure()` takes the operation, and checks iOS codes before types.
- **Re-authenticating with the wrong Google account must not end the session.** Firebase answers
  *user mismatch*, and on Android that arrives as `InvalidUser` — the same type as a revoked session,
  which `FirebaseAuthRepository` answers by signing out. It is told apart only by the native
  `errorCode` (`ERROR_USER_MISMATCH`), which common code cannot see, hence the small
  `nativeAuthErrorCode()` `expect`/`actual`; on iOS it is code 17024. Both are checked **before**
  anything that means "account gone", and map to `WRONG_ACCOUNT`. Untestable in the emulators, which
  do not validate real Google tokens.
- **Auth data leak (fixed)**: `HomeViewModel` observes `authStateChanges` + `flatMapLatest` so
  vehicle data switches with the user. Never load once in `init`. `flatMapLatest` needs
  `@OptIn(ExperimentalCoroutinesApi::class)`.
- **`NavDisplay`'s `entryDecorators` list replaces the default, it does not extend it.** Both
  `rememberSaveableStateHolderNavEntryDecorator()` and `rememberViewModelStoreNavEntryDecorator()`
  must be passed: dropping the first breaks every `rememberSaveable`, and the second depends on it.
  This is what scopes ViewModels to the navigation entry (see spec 006).
- **The lifecycle version is pinned by Compose**: `lifecycle-viewmodel-navigation3` 2.10.0 targets
  `compose.runtime` 1.9.3. 2.11.0 would drag a Compose Multiplatform bump with it.
- **Compose past 1.11, or the lifecycle at 2.11, is not a version bump: it needs AGP 9 and splitting
  `composeApp`.** Since Compose 1.12 and lifecycle 2.11.0-beta01 the libraries ask for `compileSdk`
  37, which needs AGP 9.2+, and AGP 9 refuses the KMP plugin next to `com.android.application` in one
  module. The app part (variants, signing, `google-services.json`, `BuildConfig`, R8) goes to an
  `androidApp` module, and `composeApp` becomes a variant-less KMP library, so `androidDebug` and
  `androidRelease` have to move out and be injected. [Spec 028](docs/specs/028-compose-upgrade/spec.md)
  found this and was postponed.
- **A text field inside a `ModalBottomSheet` or a dialog is a `DraftTextField`, not an
  `OutlinedTextField` reading the ViewModel** (spec 029). On iOS, Compose mounts every sheet and
  dialog in a layer of its own, and a field whose text goes to the ViewModel and back has to wait for
  it to travel all the way to that layer; the iOS keyboard sends several calls per key (the letter,
  autocorrect, prediction) and, typing fast, one arrived with the field still on the old text —
  letters right of the cursor, lost ones, stray spaces. Full screens never showed it: the trip is
  short. `DraftTextField` keeps the text in the field, applies the cap and the digits filter keeping
  the cursor, and tells the ViewModel each change. Its `initial` is read **only on entering
  composition**, which works because sheets and dialogs leave composition when closed. Two dead ends
  first: collecting the state with `Dispatchers.Main.immediate` changed nothing, and the simulator
  never reproduces it, because it pastes text instead of typing it.
- **In `composeResources/`, do NOT escape apostrophes.** Android's `res/values/` requires `\'`;
  the Compose resources plugin does the opposite — it resolves `\n` into a real newline but copies
  `\'` through verbatim, so the app displays `You don\'t have any vehicles yet`, backslash and all.
  Every French string carried one for months, because nobody reads the app in French. Verify by
  decoding what was actually baked, not by reading the XML:
  `composeApp/build/**/preparedResources/**/strings.commonMain.cvr` is `kind|name|base64`.
- **A vehicle's closed lists are stored as `String` codes and read with `fromCode`, never as the
  `enum`** (spec 015): deserialising straight into an `enum` throws on a code it does not know, so a
  newer app adding one would crash every older one. `fromCode` gives `null` for `""` and `OTHER` for
  the unknown — except colour and DGT label, which have no `OTHER` and give `null`, so an unknown one
  is simply not shown. **Adding a code means touching the `enum` and `firestore.rules` in the same
  version**: old apps then show it as «Otro» or not at all, but if the rules lag, nobody can save it. Editing keeps the codes
  as text in `VehicleDetails`, so an unknown one survives an edit that does not touch that field.
- **The type is required when creating a vehicle, and only there** (spec 026). `VehicleFormState.typeRequired`
  is `true` when creating and, when editing, only if the vehicle already had a type: an old one without
  it still saves without it, so changing a plate never demands more. **The rules do not require it**,
  on purpose: 1.2.0 creates vehicles without a type, and it would stop being able to. Requiring it
  there can wait until no old version is in use.
- **The rules validate each vehicle field only when it changes** (`diff().affectedKeys()`), in
  `create` and in the owner's branch. Validating them all would let one stale value block parking.
- **The make and model search folds accents with its own table** (`foldForSearch`): `commonMain`
  has no `java.text.Normalizer`. It covers Latin letters, which is what brand names need.
- **A `Scaffold` inside the tab shell passes `contentWindowInsets = TabShellDefaults.contentWindowInsets`**
  (spec 023). The shell pads its `NavDisplay` by the tab bar's height — or by the home indicator when
  the bar is hidden — so the bottom inset is the shell's, and a screen asks only for the top and the
  sides. The default asks for everything and relies on subtracting what the shell consumed, and **on
  iOS that subtraction is lost after any full recomposition**: changing the system appearance, or the
  theme in *Cuenta*, raised the map's carousel and Google logo by the home indicator's 34pt and left a
  gap at the end of *Cuenta*, until you left the screen. Four pieces: `LocalSystemTheme` and our theme
  locals are static, so the whole tree recomposes; on iOS `WindowInsets.systemBars` is a new, unequal
  object on every read; Material's `Scaffold` keys `remember(contentWindowInsets)` on it and rebuilds
  its insets unsubtracted; and `ConsumedInsetsModifierNode.update()` stores the new block without
  running it. Android returns the same object every time, so it never shows there. The shell's own
  `consumeWindowInsets` stays: the forms' `imePadding()` relies on it. Before that, the fix was
  `Modifier.padding(p)` plus `consumeWindowInsets(p)`, which only works until the first full
  recomposition.
- **Compose Multiplatform 1.12.0 fixes that last piece upstream** (`update()` re-runs the block), and
  nothing earlier does. The app declares 1.9.3, but on iOS it links `ui`, `runtime` and
  `foundation-layout` **1.10.1**, pulled in by some dependency, with `material3` 1.9.0. Check
  `:composeApp:dependencies` before trusting the catalog about what is actually inside the binary.
- **The map camera is decided once, in common code, and both platforms only execute it** (spec 017).
  `cameraMoveFor(previous, current)` in `MapCamera.kt` is a pure function of the *focus* — the
  selected vehicle's id and location — and `HomeViewModel` turns its result into `CameraRequest`s,
  sent through a conflated `Channel` that each `AparKMap` collects. The camera moves only when the
  focus changes, the map appears (`HomeEvent.MapShown` resets the focus, so it is a jump, not a
  flight), or the user asks. Before this, each platform moved it in an effect keyed on the whole
  vehicle list, so *any* data change — another member parking another car, a rename, a reorder —
  snapped the camera back to the selected vehicle. Do not key a camera move on `vehicles` again.
- **Both platforms build a new native map on every return to the tab.** Android's `GoogleMap`
  wraps a `MapView` destroyed when it leaves composition; iOS's `UIKitView` calls the factory again,
  which builds a new `GMSMapView`. Android shows the blank first frame, so `onMapLoaded` drives a
  veil over it. On iOS a camera order can arrive before the new map exists: Swift keeps it in
  `pendingCamera` and the factory uses it as the initial camera, and `UIKitView(onRelease = …)`
  clears the reference to the old map so the order does not go to it instead.
- **On Android, touching the map mid-flight cancels `animate` with an exception that is not ours.**
  Uncaught, it ends the collector and the camera stops obeying for good. It is caught, and rethrown
  only if the collector itself was cancelled (`currentCoroutineContext().ensureActive()`).
- **The iOS map follows the *system* appearance unless told otherwise, and `mapStyle = nil` does
  not undo it.** `GMSMapView.overrideUserInterfaceStyle` is what drives the map's colour scheme
  (its own header says so), and the Maps SDK has honoured the inherited trait since v9 — so the
  map had been quietly dark on a dark phone long before anything here set a style, and clearing
  the style returned it to *that*, not to a light map. Since the app has its own theme selector,
  the trait has to be pinned explicitly. Nothing in Swift mentioned the map's appearance, which is
  exactly why grepping for it found nothing: the behaviour came from the SDK's default.
- **Buildings are switched off on every map** (`isBuildingsEnabled` / `isBuildingEnabled`): the iOS SDK
  ignores JSON styling for them and painted them cream and blue on the muted map.
- **The map's styles are JSON in `commonMain` (`mapStyleJson(dark)`), applied two different ways.** Both
  themes are muted now (spec 031), not only the dark one. Android passes
  it to `MapStyleOptions`; iOS has no maps-compose, so Kotlin hands the string to Swift through
  `updateMapStyle` and Swift builds a `GMSMapStyle` — whose initializer **throws**, so it needs
  `try?`. The Kotlin side compiled happily with the Swift broken; only Xcode caught it.
- **Push to Swift from a `LaunchedEffect`, not from `UIKitView`'s `update`.** `update`'s lambda
  captures its values, and re-running it on recomposition is not something to rely on: the dark
  style was applied when the map was created and then never withdrawn, leaving a dark map in a
  light app. Everything else in `AparKMap.ios.kt` already used `LaunchedEffect` with an explicit
  key; the style now does too. The `update` call stays only to cover creation during measurement,
  which can happen after the effect has already run.
- **The tab fade is `expect`/`actual` on purpose.** 350ms on Android, 150 on iOS. Android's longer
  fade also covers the `MapView` rebuild; on iOS there is nothing to cover, and during a crossfade
  the outgoing screen stays painted over the map, so a long fade reads as a veil and costs the
  immediacy that platform already had.
- **Writes do not finish offline, and the UI must not wait for them.** A gitlive `set` or `update`
  suspends until the server acknowledges it, which offline is never; the local cache, meanwhile,
  shows the change at once. Reordering (spec 016) launches the write and moves on, holding the new
  order in an override until the list comes back in it. A transaction is worse: it fails outright
  without a connection, which is why reordering stopped using one.
- **The carousel's selection lives in `HomeViewModel`, and the pager follows it.** The selection is
  kept by vehicle id, so it moves with the vehicle when the order changes. The pager reports only
  *changes* of page (`snapshotFlow` + `drop(1)`), never the page it is born with: coming back to the
  tab it restores its saved page, which is stale if the order changed meanwhile, and reporting it
  overwrote the selection the ViewModel had already moved.
- **What the map is showing lives in `MapSelection`, a Koin `single`, not in `HomeViewModel`** (spec
  036). Switching tabs destroys that ViewModel and the pager's saved state, so the map used to come back
  on the first vehicle every time. `vehicleToOpen` is the pure choice, the first that still exists of: the
  tapped notice's, the one being viewed, the last parked **with this phone** (DataStore, one key per
  account), the one with your most recent parking, the first of the list. `TabShell` tells `MapSelection`
  when the app hides and shows; after 30 minutes away it forgets what was being viewed. The last parked is
  saved **before** the write, which offline never ends, and put back on «Deshacer» or on failure. The
  carousel is not composed until the list arrives, so it is born on its page instead of sliding to it.
- **To imitate a notice from `adb`, send the real one's flags** (`am start -f 0x34000000`, that is
  `NEW_TASK | CLEAR_TOP | SINGLE_TOP`). Without `SINGLE_TOP` Android recreates the activity, and cases
  that work in the app fail.
- **A Material 3 `Button` draws 40 dp but takes 48**: it reserves its minimum touch target. Count 48
  when adding up a layout by hand. `CardMinHeight` in `HomeScreen` counted 40, and the «+» card sat
  8 dp shorter than the vehicle cards beside it until spec 022 measured it on screen.
- **Switching tabs is not navigating forward.** `NavDisplay` animates on whatever its back stack
  shows, so swapping in another tab's stack looks like a push and slides sideways, suggesting a
  depth that is not there. The shell tells the two apart by *cause*, not by key: every push and pop
  goes through its own `push`/`pop`, which clear the flag that the tab bar sets. Normal navigation
  delegates to `defaultTransitionSpec()`, which is `expect`/`actual` — on iOS that is the UIKit
  curve, so it is worth keeping rather than hand-rolling a slide.
- **`BackHandler` is not part of `compose.ui`** — `org.jetbrains.compose.ui:ui-backhandler` must be
  declared explicitly, with `@OptIn(ExperimentalComposeUiApi::class)`.
- **gitlive loses the exception type for the two commonest login failures — on iOS only.** Its iOS
  mapper turns an `NSError` into a typed exception by code, and the list omits `17009`
  (wrong password) and `17011` (user not found), so both arrive as a plain `FirebaseAuthException`.
  On Android the types are `typealias` to the native SDK and classify correctly. The repository
  therefore falls back to the numeric code parsed from the message — a number that is part of the
  API contract, unlike the prose it sits in, which is what the old `contains("credential")` check
  was reading.
- **Social sign-in errors carry a reason, not a string.** `SocialLoginFailure` has a
  `SocialLoginReason`: `CANCELLED` shows nothing, `NO_ACCOUNTS` is actionable, everything else gets
  one readable message. Its `detail` field is for diagnostics and **must never be displayed**.
- **The iOS map's `-30.0` is gone, and nothing should put it back.** It compensated for the map
  being drawn *behind* the tab bar, back when the bar lived inside `HomeScreen`. Spec 009 moved the
  bar out, the map stopped reaching that far, and the same subtraction started hiding the Google
  logo under the vehicle cards. Both platforms now pass `bottomPadding` straight through, which is
  what Android always did. If the logo is covered again, the thing to check is what `pagerHeight`
  measures — `onGloballyPositioned` sits *before* `.padding(...)` in the chain on purpose, so it
  includes it.

- **The Android splash is `core-splashscreen`, and its icon must be a square vector with a margin**
  (spec 018). `Theme.AparK.Starting` (parent `Theme.SplashScreen`) is the launch theme and
  `installSplashScreen()` swaps it for `Theme.AparK`. The icon, `splash_logo.xml`, is a 288×288 dp
  vector with the logo inside the central 192 dp circle: Android masks everything outside it. The
  old icon was a 2000 px PNG in `drawable/` with no density, so Android scaled it up for the screen
  and then down hard into the icon slot, which left jagged edges. A plain `<inset>` around the old
  vector would have stretched it, because it is not square. There is no `values-night` for the
  splash on purpose: it is white always, like iOS.
- **Xiaomi still darkens the splash in dark mode, and that is accepted as is** (spec 018). The app
  opts out of forced dark (`android:forceDarkAllowed=false` in both themes), because it has its own
  dark mode, chosen in *Cuenta*. On a stock Android emulator in dark mode the splash comes out white,
  as it should. On Alberto's Xiaomi (HyperOS) the logo is sharp but the background is still dark,
  and the app is not in HyperOS's list of apps with dark mode applied, so it is HyperOS painting the
  starting window on its own. If it ever matters, what is left to try is making the logo stand out
  on dark too (`windowSplashScreenIconBackgroundColor`, a white circle behind it), not fighting the
  colour.

- **The design tokens live in `ui/theme/Tokens.kt`, copied by hand from the canvas's `tokens.css`**
  (spec 031), and `AparKTheme` pours them into Material 3 so dialogs, pickers and sheets follow on
  their own. Six canvas colours were adjusted to reach WCAG 4.5:1 and `brandFill` was added for blue
  fills in dark; `ContrastTest` guards every text/background pair. **No `Color(0x` in
  `presentation`**: real-world colours (body paint, DGT sticker) live in `ui/theme/RealWorldColors.kt`.
- **Fonts are bundled**: Archivo 400–800 and Inter 700 for the plate, static files in
  `composeResources/font`, because Android 7 ignores variable axes.
- **The app icon, the splash mark and `AdaptiveLogo` are generated by `tools/brand/render-brand.swift`**
  from `apark-mark.svg`, with AppKit in explicit sRGB (the blue came out lighter otherwise). The App
  Store icon must have no alpha: the script writes it opaque. Rerun it if the mark changes.
- **The vehicle avatars are generated by `tools/avatars/render.sh`** (spec 036), a small path tracer in
  Swift and Metal, Mac only; the images are committed and CI does not generate them. Each one is two WebP
  files from the same render: `paint`, the body in grey with its shadow, multiplied by the vehicle's
  colour, and `detail`, on top, what never changes colour and the shine. Black uses a lighter paint of its own
  (`bodyBlackPaint`), or it is a stain in dark mode. **The code is stored, and `avatarFor(code, type)`
  reads it**: `""` or an unknown one gives the type's. Changing the type in the form empties it. A new
  shape means the model in `main.swift`, the `enum` and `avatarOk` in the rules.
- **A form sheet is `AparkFormSheet`**, which already does what each sheet repeated since specs 019 and
  029: the canvas header with «×» (which hides the sheet with its animation), the iOS keyboard inset
  (`sheetShrinksAboveKeyboard`), closing the keyboard on a tap outside, and scrolling all of it or only
  a part. `DraftTextField` is still the field inside.
- **Choice chips announce themselves as checkboxes** (`AparkChoiceChip`, `Role.Checkbox`), like
  `FilterChip`. With `Role.RadioButton`, Android stops offering the click on the selected option, and
  in the vehicle form options can be unselected.
- **`uiautomator dump` is how to check a field's accessible name**: the label has to appear as a child
  of the `EditText`. A `contentDescription` set on a `BasicTextField` does not reach that node; what is
  drawn in its `decorationBox` does — the invite code cells carry their label and hint that way.
- **Field labels stay inside the field**, Material's. The canvas puts them above, which Material only
  allows with `TextFieldState`; moving to it touches every field and the spec 029 keyboard fix, so it
  was left for a spec of its own.
- **`LightStatusBarIcons` counts the screens asking for it** (welcome and entry, on brand blue): the new
  screen enters before the old one leaves, and restoring on dispose left dark icons over the blue. On
  iOS it does nothing, and the status bar may come out dark there.
- **Large system fonts are part of the design, from 1.3** (`isLargeFont()`, `ui/theme/LargeFont.kt`).
  Above it, what sits side by side stacks: tiles, a row's trailing action when it takes over a quarter
  (`AparkRow` is a custom `Layout` for that), data rows. Below it nothing
  changes. Single-line labels that must stay single-line (segments, a bar's title) shrink to fit, but
  never below what a 1.0 reader sees; button labels shrink with `ButtonLabel`. To check a screen:
  `adb shell settings put system font_scale 2.0` (Android 14+ goes up to 2.0), and back to `1.0`.
  Words broken mid-word («Incidenc / ias») are the sign something needs stacking.
- **Compose's `TextAutoSize.StepBased` never shrinks on iOS when the text ends in an ellipsis** (spec
  036): it asks `isLineEllipsized`, which there always answers no, so the text is simply cut. Button labels
  and bar titles had never shrunk on iOS since spec 031, and nobody noticed. Use `FitOneLine`, which also
  looks at `hasVisualOverflow`. iOS does not apply a new system text size to the running app either: relaunch
  it to test one.
- **The map cards never stack or wrap, at any font size**: they must all be the same height, or the
  pager jumps (it is as tall as the tallest page it has measured) and the Google logo with it.
  `cardHeight()` adds up the line heights of each row, so it grows with the font; every row is one
  line; the chips shorten through `AdaptiveChips` (a `SubcomposeLayout` that tries each level until it
  fits) instead of wrapping; the name shrinks
  from 24 to 16 sp before being cut; the avatar gives up width on a large font; the default-place button is
  always the house alone.
- **The detail's mini map opens the phone's maps app** with a pin named after the vehicle
  (`rememberOpenInMaps()`: `geo:0,0?q=lat,lng(Name)` on Android, which gets the system chooser;
  `maps.apple.com/?ll=…&q=…` on iOS). iOS has no chooser, so if Google Maps (`comgooglemaps://`) or
  Waze is installed it asks with a `UIAlertController` action sheet; `canOpenURL` only answers for
  schemes listed in `LSApplicationQueriesSchemes` (Info.plist). The tap is taken by a transparent
  layer **on top** of the map: Android's lite-mode map swallows taps and opens Google Maps by itself, without a pin, so a `clickable` on the parent
  never fired there. Coordinates are written with six decimals by hand, because `Double.toString`
  gives `5.0E-4` near Greenwich.
- **`welcome_seen` is written before navigating, awaiting it**: leaving the carousel empties the stack,
  which destroys its ViewModel and would cancel a write launched in `viewModelScope`.
- **A default place may have no name** (spec 031): the field suggests «Garaje» but saves `""`, which the
  rules accept (only-spaces is still refused). The map card then shows the house alone, «Datos» says
  «Sin nombre» and texts call it «su plaza» (`textName()`). Older apps show an empty button for it.
- **Creating a vehicle returns its id** (`createVehicle`), so «Nuevo vehículo» can offer its default
  place right after.
- **Moving an Android resource between folders under the same name** (`drawable-v24/` → `drawable/`)
  leaves the incremental merge stale, and linking says it does not exist:
  `./gradlew :composeApp:mergeDebugResources --rerun`.

### Testing on devices

- **MIUI/Xiaomi suppresses third-party app logs.** `println` and `Log` from the app do not reach
  `logcat`, and the buffer only holds a few minutes. Do not debug by log on those devices — make the
  app show its own error instead. This is why Crashlytics is a priority in the roadmap.
- **Re-seeding the emulators while the iOS app is running can leave its Firestore writes hanging.**
  The seed deletes and recreates the Auth accounts; after signing back in, reads worked but a save
  spun forever, and the pending write only reached the emulator when the app was relaunched. A
  normal sign-out and sign-in does not do it. Relaunch the app after `npm run seed`.
- **Driving a Compose text field in the simulator**: once the field has focus, a tap does not move
  the cursor, which stays at the start, so `delete` erases nothing and pasted text lands in front.
  Clear a field with `forward_delete` from the start instead.
- **An Android Studio sync can leave the iPhone build without strings.** Compose's resource tasks
  read `idea.sync.active`, and in sync mode they generate accessors pointing at the raw
  `values/strings.xml`, which is never packaged — only `strings.commonMain.cvr` is. A device Debug
  build made right after a sync carried those accessors and crashed at start with
  `MissingResourceException: … compose-resources/values/strings.xml`; the simulator and Release
  frameworks were fine. How the sync output reached a normal build was not pinned down — the build
  cache and a reused daemon are the suspects. The fix: `./gradlew --stop`, delete
  `composeApp/build/generated/compose` and `composeApp/build/xcode-frameworks`, and build again from
  Xcode. To check a framework, search its binary for `values/strings.xml` encoded as UTF-16:
  Kotlin/Native stores string literals that way, so `strings` does not find them.
- **iOS caches the launch screen.** To see a change to `Launch Screen.storyboard` in the simulator,
  uninstall the app first. A location permission alert left open by a previous launch can stay
  stuck on screen even after uninstalling; rebooting the simulator clears it.
- The release build is tested on a personal iPhone, so **the Android release path gets the least
  attention** — that is where R8 problems hide.

## Known Incomplete

> The full picture and the order to tackle it: [`docs/ROADMAP.md`](docs/ROADMAP.md).

- **App Check enforcement is off in production while Google Play reviews the closed test**, sent on 2026-12-30: a
  device on Google's network failed attestation after the first upload, and a reviewer's could too. Once approved,
  Firestore's goes back on (it was, on 2026-12-29), and a day later the callables are deployed with theirs
  (`-P prod`), which is ready but not there yet. With it on, a production build that does not attest gets nothing
  from Firestore: a release APK on an emulator, or an iPhone app from before spec 032.
  It is **per service, not per platform**. The plan: [`docs/FIREBASE.md`](docs/FIREBASE.md).
- `ComposeAppCommonTest.kt` is still a placeholder, though real tests now exist beside it
  (`commonTest/.../settings/`) and in `tools/test/`.
- **The paid-parking notice (spec 035) has not been seen in production yet.** The 2.2.0 is distributed
  since 2026-12-29, with its rules and functions; a notice between two real phones is still to be tried.

**Not a bug**: `AppleSignInButton`'s Android `actual` has an empty body, so the button is not
composed at all outside iOS. That is deliberate — the platform decides whether the button exists.
