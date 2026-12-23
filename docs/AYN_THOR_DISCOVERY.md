# AYN Thor VCMI repository discovery

The accepted 2026-10-26 reconciliation uses pinned fresh upstream with a minimal
second-screen layer. See [upstream overlay](AYN_THOR_UPSTREAM_OVERLAY.md) for its contract, intentional
compatibility changes and validation gates. Earlier assessments below are historical
for their pinned trees; they do not authorize engine feature adaptations.

Discovery date: 2026-09-13

Baseline: VCMI `develop` at `819259d97f1de9262b97811ccb081346c20ffef2`

This report records the repository-specific evidence used to plan the AYN Thor dual-screen fork. Early discovery findings below are historical; the current implementation and validation status are in `AYN_THOR_BACKLOG.md` and current code.

## Repository and fork state

- Official reference: `https://github.com/vcmi/vcmi.git`.
- New public fork: `https://github.com/CapnChaosDK/vcmi_thor`.
- Product branch: `ayn-thor-dual-screen`. Current slice delivery branches and PRs are recorded in `AYN_THOR_BACKLOG.md`.
- `origin` is the CapnChaosDK fork. `upstream` fetches from official VCMI and has its push URL disabled locally.
- At discovery, the fork matched the clean upstream baseline. The fork now has validated Thor slices; consult `AYN_THOR_BACKLOG.md` for the current product branch, candidate, and delivery state.
- Repository guidance is in `AGENTS.md`; C++ changes must follow `docs/developers/Coding_Guidelines.md`, use established constants, and preserve the server-authoritative state model.

## Engine and thread architecture

VCMI is not a single-process game-state engine like fheroes2. Its architecture separates presentation from authoritative mechanics:

- `clientapp/EntryPoint.cpp` supplies `SDL_main` on mobile, initializes the library, creates `GameEngine` and `GameInstance`, opens the main menu, and enters `GameEngine::mainLoop()`.
- `client/GameEngine.cpp` runs the `MainGUI` loop. Each frame fetches SDL events, acquires `interfaceMutex`, updates the client, processes input, redraws the active window stack, updates the screen texture, and presents it through the selected SDL backend.
- `client/gui/WindowHandler.*` owns an ordered `windowsStack`. `pushWindow()` deactivates the current top and activates the new top; `popWindows()` deactivates/removes the top and reactivates its immediate parent. This is the primary source of visible client context and exact modal restoration. Do not collapse multiple stack transitions merely to suppress a transient Thor context: parent activation/deactivation can perform essential upper-screen cleanup, as demonstrated by Battle Result dismissal restoring Adventure Map.
- `client/gui/CIntObject.*` defines the common activatable UI base. The Thor context bridge publishes explicit stable context identities from screen/window owners rather than relying on Android labels or coordinates.
- `runNetwork` processes incoming packets and client feedback. `runServer` is the authoritative server thread for local/hosted games. The server validates client requests and sends state changes back to clients.
- `lib/gameState/CGameState.h` owns authoritative map, player, hero, army, town, and game-option state. Client-side visibility must be read through `CPlayerSpecificInfoCallback`/related callbacks.
- `lib/callback/CCallback.*` is the safe mutation boundary. Existing methods create network packs for movement, turn completion, stack arrangement, artifact exchange, hero dismissal, construction, recruitment, and other actions. A Thor action must re-resolve current client-visible objects, validate current UI/context, then invoke these existing client request paths. It must never mutate `CGameState` directly.

### Callback lookup boundary (Slice 54)

Required `getObj`, const `getTile` and `getPlayerState` throw if current access fails.
Use their `tryGet` counterparts for stale Android/native identities, fog probes and
untrusted server request targets. These optional calls retain callback visibility
and player-access checks; raw map/object access is not a substitute. Hero/Town typed
lookups and `getTopObj` remain nullable, as does Lua `Game:getObj`. Native mutable
map access retains its existing contract. Server rejection must still acknowledge
requests and release pending UI through the existing callback route. The complete
contract and validation evidence belong in [Slice 54](../AYN_THOR_BACKLOG.md#slice-54--safe-callback-lookups-and-stale-action-handling).

### Extended commands (Slice 49)

Battle Quick Controls use an additive versioned command namespace alongside the
unchanged legacy action mask. The bounded wire format, native owner/epoch checks,
Android presentation/lifecycle contract and future-family rules are maintained in
[Thor command protocol](AYN_THOR_COMMAND_PROTOCOL.md). Both envelopes reuse the
existing queue and MainGUI dispatch; no separate game-state engine is introduced.

### Battle tactical companion (Slice 70)

Under the Android Thor guard, StackQueue records the first six displayed boxes
during its normal update. BattleConsole retains only the rendered hover lines,
excluding log and entered text. BattleWindow reads these and the current live
stack on MainGUI. Preserve those observation points when updating the upstream
queue or console. No additional combat simulation or scheduler runs.

The bounded ThorBattlePanel participates in semantic revision checks. The JNI
payload contains nine header integers, effect triples and turn quadruples, plus
the hint and row names. Keep these widths aligned with ThorBattlePanel.java.
Hover-only changes reuse the revision so a changing preview cannot invalidate
a command. The controller discards old revisions and restores the current
snapshot on display recreation. Creature and SpellInt keys reference installed
assets through the existing cache. The dashboard owns no command targets.

### Thor game-thread dispatch

`GameEngine::mainLoop()` and `GameEngine::updateFrame()` provide the safe consumer location for one-shot Android requests that affect gameplay UI or issue client/server requests. The Thor bridge enqueues bounded plain data from the Android main thread and consumes it under the normal `MainGUI` frame path. Direct JNI calls from a lower-screen touch handler into gameplay code would violate thread ownership.

### New Game scenario companion

- Slice 31 assigns `LOBBY_PREVIOUS_SCENARIO = 29` and `LOBBY_NEXT_SCENARIO = 30`, preserving existing action IDs 0–28. Navigation availability is derived from the exact filtered/sorted `SelectionTab::curItems` sequence, skipping folders and invalid entries. A native-only `SelectionTab` state token joins the rendered revision so list/order/selection changes invalidate a request even when published summary text is unchanged; the token is never transported to Android.
- A successful lower navigation action uses `SelectionTab::selectAbs()` and its existing `callOnSelect`/server update route, so the upper lobby remains authoritative. MainGUI consumption rechecks the exact top lobby/scenario tab, current selected/server map match, action mask, local/host authority, and adjacent entry immediately before selection. Android receives only the existing bounded scenario summary and action mask, never paths, map objects, arbitrary metadata, or the scenario library.

- The active `CLobbyScreen` owns the New Game scenario snapshot and republishes it after map selection, tab changes, lobby readiness changes, and server state updates. The lower display receives only the translated selected-map name, dimensions, player counts, difficulty index, and enabled controls; it does not receive a map path or game-state object.
- Scenario requests carry the originating context revision and a stable action ID through the existing bounded action queue. `GameEngine::updateFrame()` resolves the active top `CLobbyScreen`; the lobby rechecks its owner, selected scenario tab, current selected/server map match, host/local authority, and native action availability before using `setDifficulty`, the existing `start(false)` path, the shared Back callback, or lower-deck Previous/Next. Scenario navigation uses the exact current filtered/sorted `SelectionTab::curItems` sequence, skips every folder and invalid map entry, and selects through `selectAbs()` so the upper lobby's existing `callOnSelect`/server update route remains authoritative. A native-only `SelectionTab` state token joins the rendered revision so list/order/selection changes invalidate stale requests even if bounded display text happens to remain identical; the token is never transported to Android. The lower deck receives only the existing translated summary and control mask, not paths, map objects, arbitrary metadata, or the scenario library.
- Thor action masks are unsigned 64-bit native values and Java `long` values with identical bit patterns across JNI. IDs remain 1-based; ID 64 occupies the sign bit in Java, so consumers must use bitwise masks and must not treat a negative `long` as invalid. New action IDs must remain within 1–64 and be added to both native and Java stable-ID contracts. Slice 31 assigns `LOBBY_PREVIOUS_SCENARIO = 29` and `LOBBY_NEXT_SCENARIO = 30`, retaining all existing IDs 0–28.
- Scenario taps are accepted only when pointer-down and pointer-up hit the same control at the same context revision and presentation session. Context changes, cancellation, additional pointers, or display recreation discard the pending tap. The panel supplements the upper SDL lobby and does not change its touch, keyboard, or controller paths.

### Core New Game player setup (Slice 50)

`CLobbyScreen` publishes the current `OptionsTab` player setup beside the existing
Scenario card. `ThorLobbyPlayerSetup` owns only lower-local views, player paging,
drawing and shared gestures. The server still chooses legal next faction/hero/bonus
and applies player assignment. Exact row bounds, authority, pending acknowledgement,
revision inputs and hardware procedure live in the [command protocol](AYN_THOR_COMMAND_PROTOCOL.md#new-game-player-setup-slice-50).

### Load Game and campaign setup companions

- Load Game reuses the `CLobbyScreen`/`SelectionTab` scenario contract for the currently selected compatible save. Native code publishes only the bounded translated name, map dimensions, player counts, and save date; navigation follows the current filtered native list, while Load and Back retain `start(false)` and `leaveLobby()` semantics. Paths and save contents never cross JNI.
- Slice 35 adds a five-row page derived from that same filtered/sorted native `SelectionTab::curItems`; each target is revalidated against the native-only list revision and exact current item before `selectAbs()`. The selected-save summary remains separate from the row payload. The configurable `CCampaignScreen` now owns a distinct `CAMPAIGN_BROWSER` context and publishes only its current page of up to eight campaign rows; exact top ownership, configured ID/order, button status, and current resource existence guard its existing campaign selection route. The two native owners share only a bounded Android page renderer and gesture contract.
- Campaign scenario and starting-bonus interaction belongs to the exact non-gameplay `CBonusSelection`, not Android or the preceding configurable campaign-set grid. It publishes only bounded campaign/scenario names and at most three translated bonus descriptions. Revision-bound actions re-resolve accessible scenarios and bonus positions before using the existing server lobby calls, and videos, child windows, gameplay campaign information, or oversized bonus collections fail closed.

### Hero and Town window navigation

- Slice 36 adds one shared lower-dashboard Previous/Next/Close action family (IDs 50–52) to the existing Hero and Town information cards. `CHeroWindow` and `CCastleInterface` publish availability and their exact current object identity; `MainGUI` validates the rendered revision, top active owner, context, subject, and current availability before calling the existing upper-window navigation or close route. Android submits only the action ID and revision, and clears pending touch state on context, pointer, lifecycle, or presentation changes.
- Hero navigation uses the upper window's visible hero order. `getHeroSerial()` is one-based, while `getHeroBySerial()` takes a zero-based index; `thorHeroWindowAdjacentIndex()` converts and bounds the adjacent target for both publication and execution. The first and last Hero disable the unavailable direction.
- Town navigation uses the zero-based `CTownList::getSelectedIndex()` directly. Its native `selectPrev()` clamps at the first town and `selectNext()` wraps after the last; the lower controls follow those same routes. Normal window replacement and close/parent activation refresh the actual Hero or Town card, including Hero opened from Town.
- Slice 44A extends the active Hero Window card with a revision-bound management snapshot (seven army slots, 19 equipped artifact slots, and at most 64 backpack positions) and three Android-local tabs. IDs 60/61 encode bounded same-Hero army and artifact source/destination pairs; `MainGUI` rechecks the exact top `CHeroWindow`, owner/turn, current snapshot identity, and live native legality before using `CExchangeController` or the existing artifact swap request. The existing `ArrangeStacks` and `ExchangeArtifacts` `PackageApplied` results release the exact Hero Window's pending lower action; `updateGarrisons()` and `updateArtifacts()` republish authoritative state while pending actions stay masked. Artifact indices are checked against both the 83-row protocol maximum and the shorter actual publication. Android selection is presentation-only, reset with the snapshot/context lifecycle, and uses the existing player-installed visual cache. Spell casting/targeting, lower split-stack editing, and child-dialog launch remain upper-screen native workflows.
- Slice 44B adds Overview, Army, and Services tabs to the exact Town Window. Its bounded seven-slot snapshot includes the local Town garrison and a locally owned visiting hero. Action 62 encodes source and destination positions across both armies (0–195, excluding identical positions); the native Town owner rechecks Town, owner/turn, visitor, both live slot states, revision, and pending state before using the generic `CExchangeController` `ArrangeStacks` path. Empty-slot move, merge, and swap follow existing controller semantics, including required-last-stack handling. Completion refreshes Town state and clears pending state after acceptance or rejection. Slice 45 consumes the remaining IDs 63/64 for route planning and context-qualified movement commands.
- Slice 38 gives the exact top `CHallInterface` a separate `TOWN_HALL` publication, derived from the same ordered `clientInfo.hallSlots` choices as its upper `CBuildingBox` rows. Android pages and selects the bounded BuildingID list locally; native revalidates the Town and current `canBuildStructure()` result before opening the existing `CBuildWindow`. Hall child/modal activation invalidates the lower action through the normal window lifecycle.
- Slice 40 closes the two terminal-action gaps attached to existing menu flows. A lower Load Game row selection may be ahead of the asynchronous `setMapInfo()` lobby update, so `CLobbyScreen` suppresses Start/Load until its authoritative state refresh republishes the matching save and current native Start button availability. The exact ordinary top `CBuildWindow` publishes a distinct `BUILD_CONFIRMATION` card with native-only Town/Building identities and bounded translated name/cost/state details; MainGUI refreshes its live availability while the owner is topmost. `WINDOW_CONFIRM = 57` invokes its existing Buy callback after live revalidation and `WINDOW_CLOSE = 52` follows the normal Cancel path. Right-click informational `CBuildWindow` popups remain non-executable. Both routes preserve MainGUI thread ownership and ordinary window restoration.
- Slice 39 adds Town-backed recruitment for the exact top `QuickRecruitmentWindow` opened through the Town interface's Recruit entry and Town-backed `CRecruitmentWindow`. Kingdom and map Quick Recruitment shortcuts keep their upper-only behavior. Native publishes bounded creature choices, current stock, affordability, selection, costs, variant, and destination-army capacity. Slice 75 replaces the original five-row layout with graphical cards. `MainGUI` revalidates the same Town, window, army, capacity, and current native choices before invoking the existing recruitment controls. Later Adventure dwelling support shares the same controls. Java never decides purchase rules or game state.

### Native window publication boundary (Slice 48)

`client/thor/ThorWindowPublisher.*` shares normalized, revision-gated publication
for Hero, Town, Hero Meeting and Town recruitment. Owners retain construction,
authority checks, pending requests and lifecycle. Per-family callback order and
epoch policy are preserved, including recruitment's unsupported-owner `UNKNOWN`
withdrawal. Adventure's map/route/viewport, movement timing and forced publications
remain specialized. See the [complexity audit](AYN_THOR_COMPLEXITY_AUDIT.md#slice-48--native-window-publication-boundary)
for measured scope and rationale.

## Android application architecture

VCMI combines Qt and SDL in one Android package:

- `android/AndroidManifest.xml` declares `ActivityLauncher` as the launcher, `VcmiSDLActivity` as the game activity, and `ActivityMapEditor` as a separate `:editor` process.
- `android/vcmi-app/src/main/java/eu/vcmi/vcmi/ActivityLauncher.java` extends Qt's `QtActivity`. It manages setup/import/mods and launches `VcmiSDLActivity` for the game or `ActivityMapEditor` for the editor. Its controller handling is limited to Android key events because SDL cannot read gamepads while the Qt launcher owns the foreground.
- `VcmiSDLActivity.java` extends `org.libsdl.app.SDLActivity`. It loads the VCMI client shared library, moves SDL's `mSurface` into `activity_game.xml`, starts background services, restores immersive mode and SDL focus after resume, and shuts the game process down in `onDestroy()`.
- `ActivityMapEditor.java` extends Qt's `QtActivity`; `AndroidManifest.xml` assigns it to `:editor`, and launcher startup selects the editor through `VCMI_LAUNCH_MAP_EDITOR`. It does not share the SDL game process or its static native state.
- `ServerService` also runs in its own process (`eu.vcmi.vcmi.srv`) and communicates with the game activity via Android `Messenger` while the native client/server layer handles game requests.
- `lib/CAndroidVMHelper.*` supports native-to-Java static calls and caches the Android VM/class loader. Thor context publication, bounded lower-action submission, and the success-only action acknowledgement use this established bridge.
- `NativeMethods.java` also contains the Thor Java-to-native action queue entry points and the native-to-Java accepted-action callback, guarded by the Thor build flag. The callback reports only the originating revision and action after native semantic execution succeeds; Java does not decide gameplay success.
- Lower-deck haptics belong to the active Android `Presentation` view and use `View.performHapticFeedback` with default flags, so Android's system touch-feedback preference remains authoritative. The existing general `NativeMethods.hapticFeedback()` path is separate.
- The validated main-menu slices show that `CMenuScreen` already publishes configured tab names. Map only exact approved names (`main`, `new`, `load`, `campaign`, and `credits`) to stable context IDs; every other name, including malformed and mod-added names, must publish `UNKNOWN`. Android must render known IDs from bounded local resources rather than from arbitrary native title/status text.

### Settings and standard dialogs

The Thor Settings owner publishes eight menu targets in fixed order. Save and Load
precede Audio, Adventure and Battle, then Restart, Main menu and Quit. The three
category actions select existing native tabs. One preference panel exposes the
live widgets for that tab. Previous returns to the menu and Close exits Settings.
The existing five-row selector remains separate for upper-screen pickers.

The native adapter reads the widget registry through the existing Thor friendship.
On upstream changes check widget names, tab indices, speed and queue values and
the volume range against ThorQuickSettings. The lower labels use Android resources.
The native window remembers pre-mute levels only until an audible setting replaces them or the window closes.
Only the owner resolves targets and invokes callbacks after live revision and
availability checks. No new JNI channel or saved preference is needed.

Standard `CInfoWindow::showYesNoDialog` and `create` factories opt into lower Yes/No
and OK panels. On activation, queued dialogs bind to their actual stack parent.
The complete native question, named resource amounts and component subtitles are
split into UTF-8-safe pages; invalid, oversized or unnameable content withdraws
lower actions. Original native callbacks, question IDs, timeouts and server rules
remain authoritative. Bespoke selection windows and physical key rebinding retain
upper input. These source changes still require an exact-candidate APK/device gate;
see the current [structured checklist](../CI/thor-validation-plan.json).

### Adventure reference companion (Slice 64)

`JournalWindow` provides the shared lower Quest/Event adapter around its existing
native selection, text/component content, tab group and Close callbacks. Concrete
owners expose their existing minimap marker-centering route. Exact native owner,
immediate parent, revision and action epoch guard every command on MainGUI.
Five-row native pages and complete bounded description pages are rendered by the
Android reference deck with readable local subpages. Native snapshot semantics and
quest/event visibility remain unchanged; no coordinates cross JNI.

`CPuzzleWindow` captures one 592x544 RGB image after the reveal completes, using
its existing software PuzzleMapView and every remaining native covering piece.
The capture transaction reads no pixels until all covers are composed. The raw
uncovered map and grail coordinates never cross JNI. Immutable image state is
cached for lifecycle restoration; no continuous frame stream is introduced.
Extended V1 commands 30–38 belong to this panel; legacy action IDs are unchanged.
The complete contract, limits and device gates are in the backlog and current
`CI/thor-validation-plan.json`; source implementation does not establish hardware
masking, image readability or input/focus success.

### Save and native Load companion (Slice 63)

`CSavingScreen` mirrors the current `SelectionTab` list, including folders, with
five bounded rows, selection/date/map details, pages, Save and Back. Tokens bind to
the whole native list identity, selection revision, filename, exact owner/parent
and consumed action epoch. MainGUI rechecks live state before original callbacks.
The scoped attached Android filename dialog never changes the permanent
Presentation's non-focusable flags. OK/Done submits at most 240 UTF-8 bytes through
a dedicated JNI method into the native widget's existing filter; Save separately
uses the unchanged native overwrite/autosave-warning/callback path. Drafts cancel
on revision, IME, activity and display lifecycle changes. Context/browser strings
use UTF-16 JNI construction, preserving supplementary characters.

The actual in-game Load route is `SettingsMainWindow::loadGameButtonCallback` →
`CPlayerInterface::proposeLoadingGame` → native departure confirmation →
`endGameplay` → real Load menu and existing `CLobbyScreen` browser. There is no
independent in-game Load owner in this upstream base. Preserve that native lifecycle;
never construct a fabricated main-menu lobby over the running game. Hardware must
verify secondary-display IME placement and upper input after transient editing.

### Presentation responsibility boundary (Slice 47)

The lower view retains snapshots, lifecycle cancellation, session checks and native action submission. `ThorPresentationLayout` is the shared immutable shell calculation for drawing and hit testing. `ThorMainMenuDeck` owns the existing menu family's drawing, local control detection, accessibility description and semantic gesture facade, using values supplied per call; it retains no game snapshot or view/controller reference. `ThorDeckDrawing` shares the existing palette and two paint primitives without retaining mutable state. See the [Slice 47 audit](AYN_THOR_COMPLEXITY_AUDIT.md#slice-47--presentation-geometry-and-main-menu-boundary) for measurements and limits.

### Rendering lifecycle

- The upper game remains a single SDL surface owned by `VcmiSDLActivity`; SDL2 and SDL3 backends live under `clientsdl2/` and `clientsdl3/`.
- `GameEngine::mainLoop()` presents the normal screen texture. The lower deck should be an Android `Presentation` with its own Android `View`; it must not request a second SDL renderer or redirect the primary surface.
- `VcmiSDLActivity` already repairs input focus after resume/window-focus changes. The presentation must be non-focus-stealing and must not interfere with this logic.
- The presentation controller should register display callbacks only while its activity is alive/visible, dismiss before the existing `onDestroy()` process exit, and ignore late callbacks after teardown.

### Player-installed visual assets in hero-centric Thor contexts

- Visual keys are decorative and revision-bound. Creature keys use CreatureID, artifact keys use artifact type ID (never artifact instance ID), and HERO keys use the stable portrait-source HeroTypeID returned by `CGHeroInstance::getPortraitSource()` (never a hero instance ID or pointer). Adventure and Hero Window carry the exact selected/active portrait key in their context; Hero Meeting carries ordered left/right keys beside its Army and Artifact snapshots.
- Native lookup uses the existing render handler and player-installed `CPRSMALL`, `Artifact`, and `PortraitsSmall` frames. The `PortraitsSmall` path matches the portrait resource used by VCMI's Adventure hero list and honors map-specific portrait sources. Images are transported only when referenced by the current semantic context.
- A Hero Meeting context may reference at most 64 distinct assets: 14 creature rows, 48 artifact slots, and two hero portraits. Each PNG is at most 64×64 pixels and 32 KiB. Native and Android caches retain at most 64 entries and 1 MiB each. Native checks the Android cache before sending; Android rejects stale/unreferenced keys and preserves existing text and interaction behavior if a resource is unavailable or fails decoding.
- Context/revision changes replace rendered references and clear transient gestures. The bounded activity-owned image cache may reuse type assets across revisions and presentation recreation. This path stays separate from SDL frame publication and adds no gameplay action, hit target, or game-state mutation.

## Multi-display baseline and Thor implementation

The initial repository-wide Android/client search found no use of `DisplayManager`, `Presentation`, display-listener callbacks, virtual displays, or secondary Android surfaces. The Thor fork subsequently added a lifecycle-owned lower `Presentation`; this paragraph records the original baseline, not current Thor capability.

`ThorSecondScreenController` compares candidates with the activity's current display, prefers `DISPLAY_CATEGORY_PRESENTATION`, accepts a valid active non-activity display as a compatibility fallback, does not persist display IDs, and reacts to Android add/remove/change callbacks. The exact candidate's panel toggle/reconnect, pause/resume, focus, and upper-input behavior passed the physical AYN Thor checklist recorded in `AYN_THOR_BACKLOG.md`.

## Input paths

- `clientsdl2/events/InputHandler.*` and its SDL3 counterpart fetch SDL events into a queue and process them on `MainGUI`.
- Mouse, keyboard/text, touch, and controller sources are separated in `clientsdl2/events/InputSource*` and mirrored under `clientsdl3/events/`.
- Touch input has native tap, long-press, panning, pinch, and cancellation state in `InputSourceTouch`; lower-screen gestures must stay in the Android presentation and must not leak into this upper-screen SDL touch source.
- `InputSourceGameController` opens SDL game controllers, tracks stable joystick instance IDs, and dispatches configured semantic shortcuts through `EventDispatcher`.
- In manual battle, Slice 53 consumes the configured cursor/swipe axes as native hex/unit navigation. A confirms through the native battle action owner; B cancels/inspects; melee shoulders change native approaches, X/Y supply Defend/Wait, and left-stick click restores cursor fallback for advanced native interfaces. Turn/window/device/input boundaries cancel paired presses and require held sticks to return to neutral. Both SDL backends use the same native input gates; Thor commands keep their existing routes and contracts. See the Slice 53 backlog contract for exact controls and pending acceptance.
- Outside that native battle mode, `config/keyBindingsConfig.json` maps physical controls to `EShortcut` values. Defaults include left-stick cursor, right-stick map swipe, A/B accept/cancel, X/Y mouse clicks, shoulders for next hero/town or battle defend/wait, triggers for visit/spell, Back for end turn/autocombat, Start for options, and D-pad navigation/context shortcuts.
- `client/gui/ShortcutHandler.*` already has a broad stable `EShortcut` vocabulary for menus, Adventure, battle, towns, hero exchange, recruitment, settings, and lists. Shortcuts are useful compatibility entry points, but native semantic callbacks are safer where availability and object identity matter.

Slice 1 must leave every existing input source untouched. Later Android touches should enqueue separate semantic requests rather than synthesize coordinates. Key/shortcut reuse should be limited to actions whose existing shortcut path already expresses the exact semantic operation and availability.

## Visible screens and workflow owners

The real VCMI hierarchy differs from the fheroes2 fork and must drive context names:

- Main menu: `client/mainmenu/CMainMenu.*`, configured by `config/mainmenu.json`. The SDL menu contains Main, New, Load, and Campaign submenus. Main exposes New Game, Load Game, High Scores, Credits, and Quit. New exposes Single Player, Multiplayer, Campaign, Tutorial, and Back. Load exposes single, multiplayer, campaign, tutorial, and Back. Campaign selection includes SoD, RoE, Armageddon's Blade, custom campaigns, and Back, with mod/config-dependent additions.
- High scores and campaigns: `client/mainmenu/CHighScoreScreen.*`, `CCampaignScreen.*`, `CPrologEpilogVideo.*`, and `client/lobby/CBonusSelection.*`.
- Scenario/load/campaign setup: `client/lobby/CLobbyScreen.*`, `CSelectionBase.*`, `SelectionTab.*`, `OptionsTab.*`, `ExtraOptionsTab.*`, `TurnOptionsTab.*`, `RandomMapTab.*`, `CScenarioInfoScreen.*`, `CCampaignInfoScreen.*`, `CSavingScreen.*`, and `BattleOnlyModeTab.*`.
- Adventure Map: `client/adventureMap/AdventureMapInterface.*`; commands are centralized substantially in `AdventureMapShortcuts.*`. `CList.*`, `CMinimap.*`, `CInfoBar.*`, and `CResDataBar.*` expose focused hero/town, minimap, date, and resources. `client/windows/CMapOverview.*`, `CKingdomInterface.*`, `CPuzzleWindow.*`, and `CQuestLog.*` own related views.
- Hero: `client/windows/CHeroWindow.*` with reusable garrison and artifact widgets under `client/widgets/`.
- Town/castle: `client/windows/CCastleInterface.*`, with native callbacks for building, recruitment, upgrades, visiting/garrison heroes, markets, guilds, shipyards, and related nested windows.
  The Thor Town dashboard shows overview and Town navigation, with local Army and Services tabs. Services reuses the existing Town Hall/construction, Town quick recruitment, Tavern, Mage Guild, and Marketplace owners. One context-qualified service action carries a bounded target; `CCastleInterface` revalidates the exact current Town and service availability before invoking the normal native route. Town army snapshots use the exact upper garrison (Town or garrison hero) and locally owned visitor; one pending typed pair action uses `CExchangeController`, and `ArrangeStacks` completion releases the pending action and republishes current armies. Child windows retain their normal lifecycle and temporarily invalidate the deck.
- Hero meeting/exchange: `client/windows/CExchangeWindow.*`, `client/widgets/CGarrisonInt.*`, and artifact widgets. Existing callbacks already represent exact move/merge/split/swap and bulk army/artifact operations.
- Battle: `client/battle/BattleInterface.*`, `BattleWindow.*`, `BattleActionsController.*`, `BattleFieldController.*`, `UnitActionPanel.*`, `StackQueue.*`, and `BattleResultWindow.*`. Battle availability depends on active side/unit, tactics, spell targeting, and server battle state.
- Dialogs and choices: `client/windows/CMessage.*`, `InfoWindows.*`, recruitment/market/spell/level/reward windows, plus numerous object-specific windows. The `WindowHandler` top and parent stack are essential to avoid stale controls and stacked dialogs.
- Settings: `client/windows/settings/SettingsMainWindow.*` and its General, Adventure, Battle, Other, and key-binding tabs, configured under `config/widgets/settings/`.
- Map editor: Qt code under `mapeditor/`, launched through `ActivityMapEditor` in a different process. It cannot be modeled as another SDL `WindowHandler` context. A later editor milestone needs a separately approved Qt/editor publication and action path.

## Recommended context and state integration points

1. Add a small Thor UI-state service owned by the client `GameEngine`, created only in Thor builds.
2. Publish visible context changes from the concrete owner that already owns the visible window lifecycle. Call its established base activation/deactivation first, then publish a stable identifier or `UNKNOWN`; do not alter `WindowHandler::pushWindow()`, `popWindows()`, or close behavior to optimize deck transitions. Avoid a large RTTI classifier and do not derive context from rendered pixels.
3. Treat every top-window transition as a new context revision and clear the pending request slot immediately. Nested windows naturally restore their exact immediate parent through the existing stack.
4. Publish action availability from the owning screen/controller after its native state checks. Do not let Android infer availability from labels or visible widgets.
5. Use `CPlayerSpecificInfoCallback` and battle callbacks for visible state. Bind entries to stable VCMI object IDs plus a revision; never expose raw pointers.
6. Consume one pending Android request in `GameEngine::updateFrame()` on `MainGUI`, re-resolve the current top context and IDs, and call existing UI/controller or `CCallback` request paths.
7. After an existing semantic execution path returns success, acknowledge the originating revision/action to Android; emit no acknowledgement on validation failure or no-op execution. Android may provide feedback but does not decide whether execution succeeded.
8. Let the server perform its existing final gameplay validation. Client-side revalidation is still required to reject stale/incorrect lower-screen requests before a packet is issued.
9. Use `CAndroidVMHelper` only for bounded transfer/notification. Define hard limits before adding text arrays or pixels. Do not poll or stream full SDL frames.

Stable action IDs are a scarce cross-language protocol because availability currently uses a 64-bit mask. Allocate one ID per native semantic operation, not per rendered row: context-qualify actions and carry only bounded typed targets that are present in the current published snapshot. Reuse an ID across contexts only when execution and validation semantics are genuinely identical.

## Build, test, packaging, CI, and release

- Root build: CMake, C++20, with Conan on Windows and CMake presets in `CMakePresets.json`.
- Android is a two-stage generated build: CMake compiles native shared libraries and invokes Qt's `androiddeployqt`; Gradle then packages `android/vcmi-app`. A standalone Gradle build from the source `android/` tree is not a complete VCMI build.
- Android requirements documented in `docs/developers/Building_Android.md`: CMake 3.26+, JDK 17, Android SDK, NDK (documented r25c or compatible), Ninja optionally, Qt Android, and Conan dependencies. CI currently builds ARMv7, ARM64, and x86_64; Thor should target ARM64 while leaving upstream variants untouched.
- The app namespace is `eu.vcmi.vcmi`; the production application ID is `is.xyz.vcmi`, debug adds `.debug`, and release builds already accept an `applicationIdSuffix` generated through CMake/Gradle properties. The document provider authority uses `${applicationId}`, which naturally follows the fork package.
- Existing unit tests use GoogleTest under `test/`, enabled by `ENABLE_TEST`, registered through `gtest_discover_tests`, and run with CTest. New bridge contract tests should be independent of proprietary game data where possible.
- Hosted CI is `.github/workflows/github.yml`. It builds packages across desktop/mobile platforms, builds/tests multiple Linux compiler combinations, validates server startup, validates JSON, checks relative includes, enforces LF line endings, and runs Markdown lint. Android packaging produces APK and AAB artifacts.
- Official release flow builds from `master`, stages versioned platform artifacts, source archives including submodules, and creates a draft GitHub release. The Thor fork uses its permanent branch-scoped ARM64 workflow only through `ci/thor-candidate-validation`; it never publishes to VCMI infrastructure and later publishes prereleases only from hardware-validated checkpoints.
- Repository submodules are GoogleTest, VCMI innoextract, VCMI dependencies, and Discord presence. They were not initialized during read-only discovery.
- Current local readiness: Android SDK and ADB exist; an isolated Conan/CMake/Ninja toolchain and NDK r29 are available. Windows is suitable for focused source checks, but the official ARM64 dependency cache contains Linux-host Qt generators and Android Studio's JDK 25 has a Gradle cache-close limitation. Use Linux/JDK 17 CI for a complete candidate APK. The exact repeatable procedure is in `docs/AYN_THOR_BUILD_PLAYBOOK.md`.
- The known-good full build is GitHub Actions run `35142531415`: Ubuntu 24.04, Temurin JDK 17, recursive submodules, isolated `GRADLE_USER_HOME`, the official Conan ARM64 dependency bundle/profiles, `android-thor-release`, and an installable release APK. The permanent-candidate validation workflow injects a one-line cleanup into `android/gradlew` before configuration because Qt 5.15.19 writes the removed `android.bundle.enableUncompressedNativeLibs` property immediately before starting Gradle. See the playbook for the exact commands and why earlier cleanup attempts failed.

## Licensing and original assets

- VCMI source files and `license.txt` state GNU GPL version 2 or later. Distributed modified binaries must remain GPL-compatible, retain notices/license, and make the corresponding source and build scripts available under GPL terms. Dependency and bundled-asset licenses still need to be preserved in packaged notices.
- VCMI does not provide the proprietary Heroes III game data. `docs/players/Installation_Android.md` requires the player to supply data from Heroes III: Shadow of Death or Complete and imports `Data`, `Maps`, and `Mp3` into app storage. Restoration of Erathia alone and the HD Edition are rejected by current startup/import checks.
- A distinct Android application ID yields a distinct app-specific external files directory through `Storage.getVcmiDataDir()`, so Thor assets, settings, mods, and saves remain separate from standard VCMI.
- The Thor APK must contain only VCMI/fork-created generic framing and appropriately licensed resources. Heroes III portraits, creatures, artifacts, town art, fonts, or other original assets may be decoded only from the player's imported data at runtime. Missing, malformed, or oversized resources must fall back to bounded generic/text UI.

## Initial discovery conclusions and subsequent milestones

- The smallest safe foundation is Android-only: fork identity plus a lifecycle-safe inert `Presentation` owned by `VcmiSDLActivity`.
- No native bridge belongs in Slice 1. This isolates multi-display, focus, package/data separation, and lifecycle behavior before exposing gameplay state.
- `WindowHandler` plus explicit per-window context descriptors is the preferred later context source.
- `GameEngine::updateFrame()` is the preferred one-shot request consumer on `MainGUI`.
- `CCallback` and existing controllers are the preferred semantic action executors; the server remains authoritative.
- The Qt launcher and separate Qt map editor require their own future designs. They must not be forced through the SDL bridge.
- Slices 1 through 19 have been implemented, CI-built, and hardware-validated. Slice 9 confirmed that a context-only change must preserve VCMI's full native window lifecycle: bypassing BattleWindow's normal restoration during Battle Result dismissal left a stale battle frame above Adventure Map until the original close sequence was restored. Slice 10 extended that lesson to Adventure utility/modal owners: `CKingdomInterface`, `CQuestLog`, `ScenarioEventJournal`, `CPuzzleWindow`, and `CSavingScreen` publish only after their real lifecycle transition; deactivation publishes `UNKNOWN`, while immediate-parent reactivation restores the correct newer context. `CPlayerInterface::showQuestLog()` may open Scenario Journal instead of Quest Log, so those windows remain distinct contexts. Slice 11 adds the first lower-display command path: revision-bound semantic actions travel from the Android deck through a bounded JNI queue and are revalidated on `MainGUI` before the existing Adventure Map shortcut executes. Slice 12 adds two reusable stale-action rules: selected-hero identity is revision-bound even when visible button state is unchanged, and every accepted command consumes its revision before later lower-screen input can replay it. Slice 13 extends the bounded Adventure Map snapshot with only the local selected hero's translated name and movement points; it adds no action, map, army, fogged, or server-private data. Slice 14 extends the same atomic context payload with four UTF-8-safe bounded generic detail lines and renders the active `CHeroWindow`'s exact `curHero` name, level/class, primary skills, mana, and experience without adding controls, images, or a global lookup. Slice 15 reuses that bounded payload for the active `CCastleInterface::town` only: translated town/faction, daily gold income, build progress, visiting hero, and garrison hero. Slice 16 provides the exact Battle-owner command deck with revision-bound Wait/Defend and tactics controls. Slice 17 adds the current active-unit dashboard; during normal opponent turns `battleActiveUnit()` supplies only the exact read-only unit while the local controller exclusively determines whether commands are enabled. Slice 18 adds the validated Adventure hero quick selector and its final spacing/contrast corrections; Slice 19 adds the validated revision-bound Adventure town quick selector. The lower display never injects coordinates or opens windows directly. Future candidates use the permanent `ci/thor-candidate-validation` branch so ccache reuse carries across slices while generated build trees remain clean. `AGENTS.md` governs autonomous selection and workflow; acceptance history and remaining roadmap are maintained in `AYN_THOR_BACKLOG.md`; the build/device hand-off and known-good GitHub candidate procedure are in `docs/AYN_THOR_BUILD_PLAYBOOK.md`.

## Pre-game menu completion architecture (Slice 41)

The ordinary pre-game menu bridge remains owned by native `CMenuScreen`/`CMenuEntry` callbacks. `CMultiMode` publishes five choices in context-qualified New Game or Load Game contexts; its simple multiplayer children expose only their existing Cancel/Back controls when those buttons exist. High Scores publishes its four fixed native buttons with current Campaign/Scenario page state. The tutorial missing-map notice exposes its own native OK button only when opened from the New Game or Load Game menu.

Root Quit and High Scores Reset use tagged `CInfoWindow` instances. The tag carries a native semantic purpose, source context, exact source owner and exact immediate stack parent. Native MainGUI dispatch checks those values, the top active window, rendered revision, current action mask and native button state before calling the original callback. These native pointers never cross JNI. Generic information and confirmation dialogs remain untagged and have no lower actions. Android reuses the bounded menu card and confirmation gesture contract; it receives only the semantic context, translated local labels, revision and action availability.


## Adventure navigation companion architecture (Slice 42)

The fourth Adventure tab renders bounded engine-authored RGB24 colors. Thor and the upper `CMinimapInstance` share visibility-gated `minimapTileColor` semantics through the player callback; fog never reaches terrain/object color evaluation. The Adventure owner supplies dimensions/level, tile-coordinate viewport and only markers from its existing authorized owned rosters using `visitablePos()`.

Immutable RGB is shared across context snapshots. Native dirty events rebuild colors; exact equality preserves content identity. Content/markers change action revisions, while camera rectangles are independently deduplicated/coalesced to ten metadata-only JNI updates per second. Android retains one bounded color/bitmap cache and accepts null colors only for exact content-generation/shape/level reuse; revision transitions hide rendered data until matching metadata arrives. The 512-per-axis, 262144-tile, two-level boundary is independent of engine presets; unsupported JSON/mod maps fail closed for the whole Map surface.

Action 58 validates a fixed-stride tile and calls `centerOnTile`; action 59 validates an actual alternate level and uses `hotkeySwitchMapLevel`. MainGUI revalidates exact active top owner, normal local view authority, dimensions/current level, revision and mask. Marker selection reuses IDs 13/14 and normal selection callbacks. No pathing, object click or new server mutation exists. Fixed Fit/Detail zoom and Pan/Navigate are local controller state within the existing Presentation; one affine transform drives rendering and exclusive-edge tile hits. Session-bound gestures cancel across revisions, pointers and lifecycle transitions and submit at most once on release. See the Slice 42 backlog contract for bounds, validation and the exact-candidate hardware gate.

## Adventure information and exploration architecture (Slice 43)

The existing Adventure map snapshot also carries at most 1024 current-level stationary-object records, sorted by stable object identity, with five integers (ID, x, y, level, category) and at most 256 UTF-8 bytes of ordinary translated hover text per record. Native obtains callback-visible visitable objects, re-resolves each identity through the local callback and additionally requires the visitable tile to be visible. An explicit safe object-type allowlist maps Resources, Mines, Dwellings, Travel and Sites to generic categories. Unknown groups, events and heroes/towns do not enter this information path; owned hero/town selection retains its existing roster contract. Oversized/empty hover text falls back to the public object name and then generic text. Overflow retains the first supported visible identities in deterministic order and publishes a display-limit indicator.

Information changes participate in semantic snapshot equality even when terrain RGB is unchanged. Fog/object dirty events rebuild information immediately; text-only changes are refreshed at a bounded cadence on the existing MainGUI publication path. Immutable RGB and cosmetic viewport caching remain Slice 42's existing path. The bridge sends bounded plain arrays/text, never native pointers or private object internals.

Android uses the existing affine transform for generic markers, deterministic screen-space density handling and inspection hits. A revision/session/pointer-bound long press consumes the gesture locally and displays an isolated visible object's native label; ambiguous clusters display a count/zoom hint. Local category filters only affect presentation. None of these information operations enqueue an object gameplay action. Existing owned hero/town selection and camera/level semantics retain IDs 13/14/58/59. Hero Window management uses IDs 60/61 and Town army transfer uses ID 62. Inspection and pending gestures clear with snapshot, context and Presentation lifecycle changes. Exact bounds, focused validation and the hardware gate are maintained in the Slice 43/44 backlog contracts.

## Adventure movement companion architecture (Slice 45)

`AdventureMapInterface` owns the uncommitted Thor `CGPath`, independent of `PlayerLocalState`'s saved paths. Plan (63) calls the same native pathfinder as upper gameplay, including the flying-boat destination layer. Confirm (typed command 1 of action 64) reacquires and compares the entire route before committing through local state and starting `CPlayerInterface::moveHero`. Other action-64 targets are Cancel preview (2), Clear idle saved route (3), and graceful Stop (4). Continue remains action 6, with fresh native saved-path verification; selection remains action 13. Native owner/turn/player/hero/position/context/revision/availability checks occur on MainGUI under the existing interface lock. No movement calculations or packets originate in Java.

The compact immutable route snapshot is separate from the shared RGB map cache: 17 header integers and up to 4096 chronological seven-integer nodes, retaining native turns, remaining movement, layer and action. Explicit truncation preserves full-route arrival metadata and full-path confirmation. Special discontinuities get endpoint markers. Plain route data participates in semantic equality; native-only movement-start sequence identity ensures an old Stop cannot affect a restarted journey. Ordinary movement progress is coalesced to 250 ms, with immediate command/state/lifecycle transitions; map RGB is sent only when its existing content generation changes.

The Thor-only graceful-stop entry sets the controller's existing stopping flag and waits for its legal-stop/acknowledgement logic. Existing immediate abort for battles/dialogs is preserved. Native path advancement, server results and controller state determine progress and completion. Preview withdrawal never clears a saved upper route. Android retains only immutable current-revision route data and local modes/zoom/pan, restoring the current snapshot after Presentation recreation while cancelling gestures across session, pointer, context, revision and level changes. The complete behavioral contract, limits and hardware gate are in the Slice 45 backlog record.

## Standalone candidate companion

The [standalone VCMI Builds app](https://github.com/CapnChaosDK/vcmi-builds)
(`dev.vcmi.builds`) consumes GitHub artifacts and owns candidate discovery, verified
downloads, installation handoff and local validation reports. It operates outside
the game process and hashes the installed `is.xyz.vcmi.thor` APK to identify the
tested candidate.
The existing Thor CI packages the commit-bound validation plan alongside its receipt.
See [companion contract](THOR_CANDIDATE_COMPANION.md) for ownership and lifecycle details.


## Server activities and question continuation (Slice 55)

The legacy server query stacks are replaced by `server/activities/`. Activities own
server-side work and player blocking; separately allocated `QuestionID` values name
only offered client questions. `ActivityProcessor` retains valid covered answers,
settles finished activities once across affected players and resumes explicit
routines after child completion. Visits keep object-specific continuation JSON and
stable IDs; hero/commander level-ups, battle results, rewards, Town buildings and
turn start share this lifecycle. Client dialogs carry question IDs; the former
interface-ready handshake is no longer required.

Thor still submits bounded revision-bound commands through MainGUI and uses the
same army/artifact acknowledgement owners. The activity allowlist preserves Thor
redistribution. Allied exchange partners receive server-driven closure, and pending
artifact acknowledgement cannot enable their Close button. Teleport path continuation
waits for its matching `QuestionResolved`, while only a matching rejected request
aborts the pending movement.

Activities are runtime-only and are not saved. A save therefore requires every
player stack to be idle or a standalone pause; pausing above pending turn-start
work does not permit saving. Existing packet type numbers and field order are
retained, including a no-op interface-ready record for old replays. The creature
save-version guard reads the legacy refused-joining byte. The complete contract,
validation status and exact-candidate checklist are maintained in the
[Slice 55 backlog](../AYN_THOR_BACKLOG.md#slice-55--activity-and-question-lifecycle-migration).

## Resource trading companion (Slices 56 and 78)

- CMarketWindow is the native owner; its existing CMarketResources widget retains
  selection, rates, slider and trade behavior. The Thor-only adapter publishes a
  typed bounded quote and uses existing slot callbacks, slider scrollTo, makeDeal
  and Close. Other modes withdraw the resource deck.
- ThorMarket validates bounded data and enabled operations; extended commands 13–18
  have their own context/owner validation and never consume legacy mask bits.
  MainGUI refreshes before request execution. TradeOnMarketplace results release
  the exact pending request; only success receives the deferred acknowledgement.
- ThorMarketState/Controls/Gesture/Deck keep parsing, geometry, one-shot identity
  and rendering separate from the Presentation lifecycle owner. The activity caches
  only the current revision and restores its immutable quote after recreation.
- Publish installed RESOURCE frames and the panel texture after the matching
  market quote. Keep the row IDs aligned with the native resource panel on updates.
  Both grids show up to nine rows without paging. A slider drag previews native
  batches and submits one quantity on release. Review and Back are local to the
  revision. Only a distinct Trade target invokes the native deal.
- Future upstream updates must verify the market window, resource panel/slider and
  request observer APIs. No market widget, callback signature or server rule is forked.

## Hero Meeting presentation ownership (Slice 57)

- `ThorHeroMeetingDeck` owns the Meeting snapshots, local mode/page/selection,
  pending suppression, army/artifact gestures, exact split editor, drawing and
  accessibility. It uses the Presentation host for scheduling, invalidation and
  shared text/visual drawing. The shared installed-asset cache remains unchanged.
- Presentation forwards revision/context, payload, detach, visibility and resize
  invalidation. Context transitions preserve the existing payload/action ordering
  and mode-retention policy. No JNI, command, native owner or gameplay rule changes.

## Tavern companion (Slice 58)

- `CTavernWindow` owns the live offers, selected hero, invitation and native buy/close
  callbacks. `ThorTavernSupport.cpp` adds guarded publication and MainGUI execution,
  re-resolving source/offered identities and eligible invitation membership. It keeps
  upstream recruitment's immediate close and normal server rejection path.
- Slice 76 uses a V3 Tavern snapshot with two fixed offer positions, up to seven
  stacks per offer and 256 invitation choices. Each row adds six integers and
  four strings. After all rows, each offer supplies its army and up to 32
  secondary skill frames paired with translated labels. Artwork is limited to
  the offers, their creatures, the selected hero’s skills, four current invitations
  and the named replacement. Tavern portraits use their own large portrait key.
- Extended V1 commands 19–23 retain their roles. Command 42 changes the four-row
  invitation page. Command 21 accepts a visible stable ID or −1 to return a named
  replacement to Random. The hidden native random result never marks a row.
- Android keeps Review local. Back restores the previous tab and page. A changed
  snapshot or owner discards Review. Only Hire sends command 20. MainGUI refreshes
  eligibility and the live pool before using the existing immediate-close route.
- Hiring can deliver the visitor before the gold charge. The guarded resource
  notification in CPlayerInterface dispatches a MainGUI refresh of the current
  top Town. Check that hook when updating resource delivery upstream. No window
  pointer crosses the dispatch and unchanged balances do not advance the revision.
- When updating upstream, check the guarded invitation callback in GUIClasses.cpp,
  the Tavern owner fields and the portrait and skill accessors against the upper
  picker and hero preview. The server and saves have no Tavern overlay.

## Hero management presentation ownership (Slice 59)

- `ThorHeroManagementDeck` owns Hero overview/Army/Artifacts rendering, geometry,
  accessibility composition and touch translation. `ThorHeroManagementState` owns
  the current snapshot, local tabs/pages/selections, bounded pair selection and
  pointer/revision/session cancellation. Native actions and authority are unchanged.
- Presentation forwards context/mask, payload, clear, resize, detach and visibility
  events; the activity retains current-payload replay across recreation. Shared
  Previous/Next/Close navigation, text/asset drawing and installed-asset cache stay
  in the shell. Resize now cancels Hero gestures and source selections explicitly.
- Same-Hero revisions retain tab/page until the current payload clamps them; Hero
  changes reset both. Context/payload changes invalidate old releases. See the
  [Slice 59 contract](../AYN_THOR_BACKLOG.md#slice-59--complete-hero-management-presentation-extraction)
  for current validation status and the single candidate checklist.

## Blacksmith and Mage Guild companions (Slices 60/61 and 77)

- `ThorTownServiceSupport.cpp` adapts the exact active `CBlacksmithDialog` and
  `CMageGuildScreen` on MainGUI. Native publication re-resolves Town/hero identities,
  checks offer/current-scroll membership and owner/turn, and uses the original Buy
  button or research scroll callback. The normal upper replacement, spellbook and
  research dialogs retain their original behavior and lifecycle.
- The version 2 service panel sends kind, town ID, price, gold, row count,
  visiting hero portrait source, replaced artifact ID and already-owned flag
  before the three integers per row. Its strings start with visitor or special Guild summary
  and replacement name, then spell or offer name and description per row.
  Guild leaves the Blacksmith artwork fields empty. Commands 24–26 retain their
  existing targets. Keep the payload indices aligned across JNI and Android.
- Blacksmith Review is local and clears on a new snapshot or presentation
  interruption. The same offer, visitor and replacement cards stay visible.
  Buy has a distinct target and dispatches the existing callback only after
  native revalidation. The presentation consumes a rapid repeat at the same
  purchase position during return to Town or replacement confirmation. Gold
  and replacement state participate in the revision.
- Guild shows four cards per page with direct level filters. Details use a
  compact spell header and a tall, larger-text reading area. Android wraps the
  full description and adds page controls only when complete lines exceed
  the available height. The list position survives details and the Guild's
  native modal return. A Town return or a different service clears the browse state.
  The original upper research dialog owns preview costs, research and reroll.
- The visual cache uses installed Artifact, PortraitsSmall, RESOURCE and
  SpellInt frames. Only assets referenced by the accepted service revision
  are eligible. The first 64 Guild rows can request artwork and later rows
  retain text. Missing artwork keeps the cards and controls usable.

## Spellbook companion (Slice 62)

- `ThorSpellbookSupport.cpp` observes the exact active ordinary `CSpellWindow` and
  re-resolves its captured Hero ID, interface, turn/current Battle hero, known spell
  membership, native costs and mechanics. It publishes bounded plain-data rows and
  native school IDs/names. Callback-based external selectors retain their native UI.
- `CSpellWindow::selectSpell` contains the original slot-click body and is shared by
  upper slots and lower Cast. Native Adventure/Battle casting, confirmations, errors,
  targeting and window exit/restoration remain authoritative. Cast does not promise
  a spell has resolved; no false gameplay-success haptic is emitted for submission.
- Extended V1 commands 27/28 cast a published eligible spell or close the book;
  command 29 opens the existing Adventure shortcut from lower Actions, with the
  same hero/turn/movement availability. Battle retains its existing Cast Spell entry.
- `ThorSpellbookState/Journey/Deck` own defensive payload parsing, category/school/
  level filtering, list/detail paging and revision/session/pointer cancellation.
  Activity replay restores only current-revision data. Context/child transitions
  withdraw controls, and normal native activation republishes the live book.
  See the backlog contract and current structured candidate checklist.

### Shared companion artwork (Slice 71)

The Thor renderer loads a tile from DIBOXBCK and fixed IAM and ICM button frames through the existing visual cache. Keep interface kind 5 and IDs 0 through 15 aligned in ThorContext, ThorVisualAssetPublisher and Android. The existing dimension, payload, revision and cache bounds apply. No images ship with the fork.

ThorSpellbookSupport publishes rows before requesting SpellInt images for up to 63 matching spells, leaving one cache entry for the texture. Android checks book revision and mode before accepting icons. Additional spells keep text controls. Preserve this publication order when updating the window adapter. ThorSkin draws inside existing hit bounds. No new gameplay commands or JNI descriptors are required.

### Battle result and zoom (Slice 72)

The Thor adapter in BattleResultWindow reads only the visible casualty list after tower filtering. Native result pages reuse the browser callback with two side headings followed by three pairs of read-only entries in attacker and defender order. Positive targets encode creature ID plus one for artwork only. Zero denotes text or padding. Keep these eight slots synchronized with ThorBrowserState and ThorResultDeck. No result row can invoke a command. Oversized labels or outcomes retain the existing paged summary.

InfoWindows publishes result artwork after browser data. The existing cache supplies CPRSMALL, DIBOXBCK and interface ID 16 for IOK6432. Missing graphics leave the text and native action routes intact. On upstream updates, retain the filtered list and normal result window activation and dismissal callbacks.

Android stores only the zoom preference alongside Map first. Recreating the lower display and leaving combat reuse Fit, 2x or 4x. New Adventure data determines the viewport. No coordinates or pending input are saved in preferences.

## Graphical companion principles

- Start with a frequent player decision. Put the information needed for it beside the action. Count taps across the whole journey, including the return. Town opens directly on Services and keeps detailed transfers on Army.
- Give repeated controls stable locations. Separate selection from entry or confirmation. Reserve disabled targets so a second tap cannot trigger a newly positioned command. Keep page, tab and footer IDs outside row ranges.
- Use the shared ThorSkin panels, readable text, gold outlines and a second selection cue. Fit long labels within their own bounds. Check both the 1080 × 1240 reference panel and smaller frames. Reserve space for navigation and gaps between targets. Only the Game menu header contains haptics and left stick settings.
- Use installed portraits, creatures and building images for recognition. Keep labels and enabled state independent of image availability. Never bundle game assets. Limit decoded dimensions, bytes and cache entries. Accept only keys referenced by the current context and revision.
- Preserve layout preferences and zoom across child windows. Discard transient targets, gestures and pending selections when owners change. Test drag cancellation, rapid taps, a second pointer, interrupted windows, display recreation and upper input on the physical device.
- Send only bounded visible data. MainGUI rechecks ownership, stable identity, revision and availability before invoking the ordinary upstream action. Keep rule calculations and gameplay state in their native owners.
- Carry the same entity name and artwork through selection and confirmation. A service icon identifies a category. A purchase needs the exact item.
- Show a short status on each card. Use a symbol and words alongside colour. Put the native reason, missing prerequisites or resource shortfall in the selected detail area.
- Show the consequences before commitment. Keep resource order and number columns consistent across the overview, cost and remaining balance. Keep a second tap on Review outside the purchase target.
- Keep frequent session actions on the first menu page. Compare every upper action with its lower route, including restricted modes and cancellation. Restore a reviewed selection only from a matching live owner.
- Inspect the rendered header with real names and resource totals. Reserve each line once and check both dense and short lists on hardware.

### Recruitment and army preparation (Slice 75)

Adventure reward cards show the amount and translated reward name. The original question remains visible. Resource and Experience help stays out of the question, while skill descriptions and longer questions can still page. A single page without a cancel action gives Confirm the full footer. Read-only text inspections use the upper popup's visible captions and publish no actions. After a touch hold, tap the upper display to dismiss the popup.

The window publisher forwards Adventure dwelling snapshots through the existing recruitment bridge. On Review, smaller offers leave more room for the cost ledger. The quantity slider keeps its full touch area with the rail below the labels. Recruitment artwork scales to at most twice its decoded size.

The recruitment deck shares one snapshot across Town quick recruitment and individual Town and Adventure dwellings. Kingdom and map quick shortcuts remain upper-only. Quick recruitment projects destinations in reverse purchase order, using the existing native slot lookup and ordered free slots. Dwellings distinguish equipment and automatic merging. Android displays these results without assigning slots or deciding affordability.

The revision includes seven creature ID and count pairs, then up to 16 resource ID, balance, planned cost and fitting cost records. Parallel names identify slots and resources. Larger resource sets retain the ordinary cost summary. Row flags above bit two encode destination plus one, with zero for no incoming stack, 1–7 for slots, 8 for equipment and 9 for automatic merging. Keep JNI signatures, flag validation and asset references aligned during upstream updates. Recheck purchase order if the upstream window changes.

The slider sends one bounded amount on release against the selected native row. Clear uses the quick window sliders. Review and Edit are local and never call purchase. MainGUI refreshes the exact owner before consuming a request. No server, save or primary input changes are required.

### Construction and game menu (Slice 74)

The Hall owns the last reviewed building ID. On reactivation it marks that row in the fresh browser snapshot. Android restores the page from this flag. The Build window and Hall share the existing translated state formatter. The owner still rechecks player, turn, ID, resources, build state and button availability before invoking the ordinary callback. Keep the upstream two-window purchase return intact.

The optional construction panel participates in revision equality. JNI sends version 1, faction, resource count and row count, then resource ID and balance pairs followed by each building ID and its costs in resource order. The strings are resource names followed by reason and description pairs. At most 16 resources and 64 buildings are supported. Android checks row order against the current browser. Ordinary text remains available without the panel. Asset kinds 8 and 9 select the installed faction building sheet (faction times 65536 plus building ID) and RESOURCE frames. Respect the shared 64-key limit.

Extended command 41 has no target. Adventure resolves GLOBAL_OPTIONS on the live map. Battle resolves bOptionsf through the current battle window on a controllable manual turn. Settings groups session actions and categories on its first screen. Keep widget indices, guest and battle restrictions, and native warning dialogs intact. On upstream updates compare shortcut eligibility, Settings widget grouping, construction state formatting, resource IDs and the building frame convention.

### Town selector and dashboard (Slice 73)

Adventure publishes up to 64 owned towns in sidebar order. Use the translated town name from the Town window because the map object label already includes the faction. One to five towns share the available height with a per-card cap. Larger rosters keep five fixed positions even on the last page. Drawing and hit testing use the same bounds. Each card adds a bounded faction name and four integers in order (ITPA frame, visiting portrait source, garrison portrait source, buildings this turn). The frame follows the upper town list including its fort and build-limit variants. Portraits require local ownership. Reserve eight Adventure skin keys within the 64-entry cache.

SELECT_TOWN still only selects. Extended V1 command 40 carries the selected town ID. MainGUI refreshes the active Adventure snapshot and requires the same selected owned row, a live turn and an enabled ADVENTURE_VIEW_SELECTED shortcut. The normal callback opens the window. No new server or save operation is involved.

Owned Town management supplies its frame, faction ID and resource totals in gold, wood, ore, mercury, sulfur, crystal and gems order. The window publishes artwork after the browser and management payload. Kind 6 identifies ITPA frames. Kind 7 encodes faction × 7 plus the existing service index. The installed faction building sheet supplies representative icons, with source dimensions capped at 256 pixels per side and output at 64. Service availability comes from the native browser. The icons do not imply ownership of a specific building level.

On upstream updates, compare the sidebar frame convention, shortcut and service ordering with the adapters. Keep both JNI descriptors and array lengths synchronized with NativeMethods, the Java snapshots and the visual key validators. Preserve normal window activation, callback order and cache limits.
