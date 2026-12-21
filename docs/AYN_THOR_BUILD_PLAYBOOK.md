# AYN Thor build and device-validation playbook

This is the concise hand-off for creating and validating future AYN Thor Android slices. Read it with `AGENTS.md`, which governs autonomous workflow and escalation, and `AYN_THOR_BACKLOG.md`, which records product scope, status, and validation history.

## Validated starting point

- For the latest hardware-validated slice, exact candidate SHA, CI/artifact receipt, and promotion state, use `AYN_THOR_BACKLOG.md` Current state. The older product commits and receipts below are historical checkpoints.
- Repository: `https://github.com/CapnChaosDK/vcmi_thor`
- Implementation branch: `ayn-thor-dual-screen`
- Historical hardware-accepted candidate: `4916f37f17884e3040f949c508ea5e89a4f9ff4d`
  (Slice 65, Adventure encounter decisions). The user reported all four AYN Thor
  checks passed on 2026-11-13. The [backlog receipt](../AYN_THOR_BACKLOG.md#slice-65-ci-and-hardware-acceptance)
  records CI, the verified APK checksum and [PR #65](https://github.com/CapnChaosDK/vcmi_thor/pull/65).
  Preserve the permanent candidate at the built SHA. The acceptance commit changes Markdown only.

- Current upstream base: `46f2e15ec69e0507e6d0195d6357df5a2813dde1`; integration and compatibility changes: [upstream overlay](AYN_THOR_UPSTREAM_OVERLAY.md). Older baseline/receipt references below are historical.
- Thor package: `is.xyz.vcmi.thor`
- Slice 11 final product commit: `873faeaedc153f400d39c2677cfe495bf3d07bd9` — Adventure Map semantic utility actions.
- Slice 11 candidate CI run: `35256657759`; package `is.xyz.vcmi.thor`; artifact `thor-candidate-arm64-35256657759`; artifact ZIP SHA-256 `354302b412dab6d99a0869dd67f02589007006283b2e8e0d73c8ca0d453a31c6`; APK SHA-256 `30adbcff7c4a8082e373abf6f7038378f00e40c012ab8829b8115189a060f4dc`.
- Slice 11 is hardware validated. The checksum-verified candidate APK was installed in place on an AYN Thor and passed the four Adventure Map command round trips, rapid/stale-input safety, lifecycle, and upper-input regression checks.
- Slice 12 final product commit: `221a9f9eba3614665bcce8e84c86868f1d252d20` — context-aware Adventure Map gameplay controls.
- Slice 12 candidate CI run: `35263114653`; package `is.xyz.vcmi.thor`; artifact `thor-candidate-arm64-35263114653`; artifact ZIP SHA-256 `211d1dd9cf0443ab9f4d60d11188626d267ea30c39f9a9217a27a79c4ffb41da`; APK SHA-256 `f18621aaaf1fbded950112a52f5e1f41f44a5b9900d7ec988447f2940c2609cc`.
- Slice 12 is hardware validated. The checksum-verified candidate APK was installed in place on an AYN Thor and passed Next Hero, Move Hero, Sleep/Wake, End Turn including the ordinary reminder flow, rapid/stale-input safety, the Slice 11 utility regressions, lifecycle, and upper-input checks.
- Slice 13 final product commit: `f12865c7fd4dd9208d14c928402702fffcc719bc` — selected-hero Adventure information card.
- Slice 13 candidate CI run: `35504023315`; package `is.xyz.vcmi.thor`; artifact `thor-candidate-arm64-35504023315`; APK SHA-256 `f2af72c9024ce6fb4c8e70c7775d0fde60cd463a97306b31f85b6f9b60675f24`.
- Slice 13 is hardware validated. The verified candidate APK was installed in place on an AYN Thor and passed selected-hero name/movement refresh, no-selection fallback, all eight existing commands, rapid/stale-input safety, lifecycle/display recreation, and upper-input regression checks.
- Slice 14 final product commit: `e60e7e1051d08c5fae07be207182c3f175047429` — read-only Hero Window information dashboard.
- Slice 14 candidate CI run: `35519819523`; package `is.xyz.vcmi.thor`; artifact `thor-candidate-arm64-35519819523`; artifact ZIP SHA-256 `52888aa096054de6f4d57df3ce9d0533ab3459e60a06136038070452531f812f`; APK SHA-256 `4e8158af4543e74922458608460738be331d3b726fed0ac880f202c9243a8cac`.
- Slice 14 is hardware validated. The checksum-verified candidate APK was installed in place on an AYN Thor and passed the complete Hero-card accuracy, hero-switching, long/localized text, child/modal restoration, display recreation, inert-touch, Adventure-command, and upper-input regression checklist.
- Slice 15 final product commit: `df97a1899dd9deb300a3b6b5fe21803e1e4bfcec` — read-only Town Window information dashboard.
- Slice 15 candidate CI run: `35528064000`; package `is.xyz.vcmi.thor`; artifact `thor-candidate-arm64-35528064000`; artifact ZIP SHA-256 `29dc8ad80cb7fa95386eef30baa4e5c3ca9b8c3c625b30e0639474885d95d0e3`; APK SHA-256 `c3491ee34b11f962fd4700031d450195120003c11d0cc3123042785b1419be12`.
- Slice 15 is hardware validated. The checksum-verified candidate APK was installed in place on an AYN Thor and passed the complete Town-card accuracy, construction/hero refresh, town switching, child/modal restoration, display recreation, inert-touch, Adventure-command, and upper-input regression checklist.
- Slice 16 final product commit: `f4df29a2eaa0b64a42faae5ceac3d56e1549d270` — context-aware Battle command deck. Its candidate CI run `35577409407` passed and the hardware checklist was completed; its verified APK SHA-256 was `d1ca061bd346e9022801d78fd0ef69cb70da3b1c902662868670b4a20acc65f3`.
- Slice 17 final product commit: `d4c9193be2d99233c00e2b4054d0484e0c67bf99` — live Battle information dashboard with the exact current opponent unit retained as read-only information during opponent turns. Candidate CI run `35586360399` passed; artifact `thor-candidate-arm64-35586360399`, package `is.xyz.vcmi.thor`, APK SHA-256 `29051c550f49ff86e823e2d990d47f01a1346526e6c5ea8a1500934bb3bb8148`. The checksum-verified APK was installed in place and all focused hardware checks passed.
- Slices 20 and 21 are hardware validated on candidate `24a061c915977684299250ccd20b7668ab041901` and promoted with that exact product/build tree. Thor CI run `36048661976` passed; artifact ZIP SHA-256 `f87e45e01d99156b1deb072066c09006a29fa5ec3223ee92633ec92e327ffb22`; APK SHA-256 `112ffc5c94eace5c65990cb02f04dbe9ac1f067428d9247ef1a3fe12c9c4f658`. The verified APK was installed on an AYN Thor, and the user reported that the full Slice 21 checklist on the preceding candidate and the focused source-only action-15 retest on this candidate passed. The exact receipt and test history are in `AYN_THOR_BACKLOG.md`.

`origin` is the Thor fork. Never push to `upstream`; its push URL is intentionally disabled.

## Slice 63 candidate handoff

The Save/Load implementation uses `codex/thor-save-load`, based on verified product
`08087dd1c`. Publish its reviewed commit/PR, then hand that exact SHA to the permanent
candidate branch using the procedure below. The current authored device plan is
[`CI/thor-validation-plan.json`](../CI/thor-validation-plan.json); the previous
Settings/shared-confirmations plan is archived in `docs/validation/`.

Use disposable saves and back up `Saves-upstream` before device testing. Preserve
app data with in-place installation. The scoped lower filename editor requires an
explicit device pass for Android IME placement, dismissal and upper SDL/controller
focus restoration. In-game Load intentionally follows upstream's departure question,
`endGameplay` and real Load menu; rejecting departure retains the live game, whereas
Back after accepted departure follows the normal menu lifecycle. The checklist owns
the complete steps and pass criteria. No product merge is authorized by CI alone.

## Local development with Thor-Dev

Use the persistent `Thor-Dev` WSL distribution for everyday development, testing
and development APKs on this Windows workstation. For documentation-only edits,
review the diff without building. GitHub Actions produces all official candidates.

### Confirm the source before building

The Linux checkout at `/home/thor/thor/src` is separate from the Windows checkout.
Run these checks in PowerShell from the Windows repository root.

```powershell
git status --short --branch
git rev-parse HEAD
git submodule status --recursive
wsl.exe -d Thor-Dev --exec bash -lc 'cd ~/thor/src && git status -sb && git rev-parse HEAD && git submodule status --recursive && git diff -- android/gradlew'
```

Work in the intended checkout. If developing in Windows, bring the intended commit
or a reviewed patch including new files into Linux before testing. Compare the
resulting changes and submodule revisions with the source under test. Matching
HEADs alone cannot establish that uncommitted changes are present. Preserve local
work on both sides. The expected Linux-only `android/gradlew` edit removes the
obsolete Qt property described under [Build facts](#build-facts-that-matter).
Exclude that workaround from commits. Report which revision and edits were tested.

### Build and verify

Run focused checks first. For an APK iteration or integrated Android change,
run the following from PowerShell.

```powershell
wsl.exe -d Thor-Dev --exec bash -lc 'cd ~/thor && ./build && ./verify'
```

- The scripts load `~/thor/env.sh` with JDK 17, Android SDK 35 and the Linux
  toolchain. The current setup uses Conan NDK r29, eight build jobs and a 15 GB
  compiler cache. Reuse the local Ninja build tree and compatible caches.
- For a new build tree or changed configuration, check the pinned dependency
  bundle against `CI/install_conan_dependencies.sh` and restore it if needed.
  Run `wsl.exe -d Thor-Dev --exec bash -lc 'cd ~/thor && ./configure'` before
  building. This configures the `android-thor-release` preset for local signing.
- `./build` compiles and packages the APK. `./verify` checks the package ID,
  ARM64 ABI and signature, runs the Thor JVM tests and writes
  `~/thor/Thor-local.apk` and `~/thor/Thor-local.apk.sha256`. Check the exit
  status and `~/thor/logs/` before using the output. A failed run can leave an
  older APK in place. Run applicable native tests separately.
- The debug-signed `is.xyz.vcmi.thor.local` package uses separate game data.
  Use it for development and record device checks against the local APK checksum.
  Keep candidate credentials in GitHub Actions. Promotion uses the checksum-verified
  CI artifact at the exact candidate SHA and the recorded device coverage.

If Thor-Dev is unavailable, run the focused checks supported by the current
environment and record any gaps. Diagnose build or test failures before handoff.
Local success leaves the official preflight, packaging and hardware gates in place.

## Permanent Thor CI

`.github/workflows/thor-ci.yml` is the one permanent Thor pipeline. Future slices must not create temporary `.github/workflows/thor-sliceN-validation.yml` files.

It has two validation levels:

1. Relevant pushes to `ayn-thor-dual-screen` and pull requests targeting it run a no-secret preflight. It restores the immutable Conan dependency archive when available and runs the focused host-native Thor suites plus upstream native regressions through `vcmitest`, with system dependencies and the standard `github.yml` test-data setup. Documentation-only changes do not trigger it.
2. A trusted push to the permanent `ci/thor-candidate-validation` transport branch runs that preflight, then a dependent full ARM64 candidate job. The full job uses Ubuntu 24.04, Temurin JDK 17, recursive submodules, the official Android Conan bundle and profiles, `android-thor-release`, `arm64-v8a`, the required Qt compatibility hook, validation signing, focused Android Thor tests, package verification, checksum generation, receipt generation, and artifact upload.

The current preflight builds upstream's `vcmitest` and runs its native regressions,
including registered Thor contracts. Earlier `army-transfer-tests` / ArmyTransferBoundary
instructions describe the pre-reconciliation fork. General engine/server/packet/save/AI
code must match the pinned base outside the documented JNI/build/save-location seams;
`CI/thor_upstream_base.py` checks this before compilation. The full job uses upstream's
2026-10-13 Conan dependency archive; the installer retains bounded archive caching.

The full job cannot start until preflight succeeds. It never runs for pull requests, so signing secrets are not available to fork PRs or arbitrary branches. A manual dispatch from `ci/thor-candidate-validation` can request the same trusted full path with `full_arm64`.

The workflow concurrency group includes both workflow and ref. A new push cancels an obsolete run for the permanent candidate branch without cancelling a different workflow.

### Caches and receipts

Native preflight uses its own 2 GB `ccache`, separate from Android. Keys include
Ubuntu 24.04, runner OS/architecture, native Release/no-PCH configuration, compiler
and dependency fingerprint, ref and commit; restore stays within that compatibility
prefix and ref (pull requests read their trusted base ref). C/C++ CMake launchers
are verified and cacheable calls must be nonzero. Only successful trusted product/candidate refs save objects; pull requests
restore read-only. The job summary reports the restored key, hit/miss statistics,
size and native build duration. The first run is cold; improvement requires later
compatible runs and must not be claimed before measuring them.

Only the native regression build disables precompiled headers (`ENABLE_PCH=OFF`)
so ccache can reuse ordinary objects without relaxing macro/header checks; see
[ccache's PCH requirements](https://ccache.dev/manual/4.9.1.html#_precompiled_headers).
Compiler contents and source/header inputs remain checked, with empty sloppiness.
Fresh generated native build trees, two compile workers, every regression, and the
45-minute timeout remain required. Android's PCH configuration, 3 GB cache,
dependency archive, Gradle cache, signing and packaging are unchanged.

The dependency archive is cached separately from the Conan installation. Its key includes the runner, Android ARM64 identity, and the hash of `CI/install_conan_dependencies.sh`; changing the release definition therefore cannot reuse the old archive. The installer only downloads a missing archive and uses robust retrying downloads. Caches never contain credentials, signing material, APKs, or build directories.

The ARM64 compilation uses a 3 GB `ccache` directory cached by runner OS, Android NDK r29, ABI, cache schema version, permanent candidate ref, and commit SHA. A commit-specific primary key is saved after every successful candidate; its same-ref restore prefix allows later candidate commits to reuse only compatible objects from prior permanent-candidate builds. Do not rely on GitHub Actions cache sharing between sibling branches. `CCACHE_BASEDIR`, content-based compiler checking, and disabled directory hashing avoid ephemeral runner paths needlessly reducing reuse. The workflow passes the C and C++ launcher settings explicitly to CMake, proves the launchers are configured, verifies cacheable compiler calls, and reports the restore result/key, calls, hits, misses, hit percentage, current cache size, warm/cold classification, and ARM64 build duration in both the summary and receipt.

Gradle uses the checked-in wrapper and `gradle/actions/setup-gradle@v6` with its open/basic GitHub Actions cache provider. Do not set `GRADLE_USER_HOME` to `RUNNER_TEMP`; that would defeat the supported cache. Generated CMake/Ninja trees, Qt deployment trees, Gradle-generated sources, APKs, validation receipts, and signing material are never cached. Every runner starts with a fresh generated build tree; only dependency, compiler-object, and supported Gradle state caches are reused.

Successful full candidates upload a seven-day artifact named `thor-candidate-arm64-<run-id>` containing:

- `thor-candidate-arm64.apk`
- `thor-candidate-arm64.apk.sha256`
- `thor-validation-receipt.json`
- `thor-validation-plan.json` — the authored `CI/thor-validation-plan.json`, bound by CI to this candidate and APK; its digest is recorded in the receipt. See [companion contract](THOR_CANDIDATE_COMPANION.md).
- `thor-ccache-stats.txt`

The JSON receipt records the real candidate commit, run ID and number, package ID, APK SHA-256, artifact name, Git ref, preset, ABI, and completed test/package gates. The GitHub job summary repeats the SHA, run ID, package, digest, artifact, test status, and ccache statistics.

Thor CI publishes this bundle independently. The standalone
[VCMI Builds app](https://github.com/CapnChaosDK/vcmi-builds) retrieves it through
GitHub and owns download, install, and local validation. Coordinate changes to the
[artifact contract](THOR_CANDIDATE_COMPANION.md) with both repositories.

## Candidate and promotion flow

```text
implementation branch from `ayn-thor-dual-screen`
    ↓
focused checks and incremental Thor-Dev build and verification
    ↓
review and publish the implementation commit
    ↓
update `ci/thor-candidate-validation` to the exact candidate tree
    ↓
push the permanent candidate branch
    ↓
permanent Thor CI preflight
    ↓
cached ARM64 build, Android tests, package/checksum/receipt
    ↓
verified candidate installation and accepted AYN Thor device results
    ↓
PASS
    ↓
promote exact validated product tree
```

Start a slice by confirming the repository and clean state:

```powershell
git fetch origin
git status --short
git branch --show-current
git log --oneline -5
git remote -v
```

Make product, test, and documentation changes on a normal implementation branch based on the verified `ayn-thor-dual-screen` product tree after selecting and scoping the slice under `AGENTS.md`. Publish that reviewed implementation branch/PR to the fork before candidate handoff; the PR does not replace the permanent candidate push. Before candidate creation, run `git diff --check`, review the complete diff/stat, and do not discard unrelated work. Update the permanent candidate transport branch to the exact candidate tree:

```powershell
git switch ci/thor-candidate-validation
$reviewedImplementationSha = '<published-reviewed-implementation-sha>'
git merge --ff-only $reviewedImplementationSha
git push origin ci/thor-candidate-validation
```

The candidate branch is CI transport state, not validated product history. Prefer the fast-forward above. If documentation or promotion commits mean a fast-forward cannot represent the exact current candidate tree, update only this branch deliberately:

```powershell
git switch ci/thor-candidate-validation
$reviewedImplementationSha = '<published-reviewed-implementation-sha>'
git reset --hard $reviewedImplementationSha
git push --force-with-lease origin ci/thor-candidate-validation
```

`--force-with-lease` is permitted only for `ci/thor-candidate-validation`, after confirming its target and the current remote state. Never rewrite `ayn-thor-dual-screen`, an upstream branch, validated product history, releases, or tags. Do not create `ci/thor-sliceN-validation` branches for future slices.

The first run on the permanent branch can be cold when no compatible entry exists. Existing evidence shows a cold candidate taking about 19m55s for CMake with `0 / 842` ccache hits (run `35581988420`), while later same-slice candidates took about 1m29s for CMake with `833 / 842` hits (`98.93%`, runs `35585305840` and `35586360399`). Slice 19 then restored the previous permanent-candidate cache and completed its ARM64 build in 216 seconds (about 3m36s) with `787 / 842` hits, 55 misses, a `93.47%` hit rate, and about `0.4 GB / 3.0 GB` cache size; it is classified `warm`. A normal small follow-up candidate should therefore be visibly warm, but the hit rate is diagnostic only: cache misses from changed compiler inputs, headers, toolchain/NDK, ABI, or configuration are correct and must not fail a build.

After CI succeeds, download the artifact into an ignored or explicitly excluded directory. Verify the GitHub artifact digest and the APK SHA-256 inside it, inspect the package ID, and retain the receipt with the candidate commit and run ID before installation. Install with `adb install -r -d` to preserve Thor package data.

Use the recorded AYN Thor results for visual, focus, touch, controller, panel-toggle and pause/resume checks. When the verified CI candidate matches the locally tested product and build inputs for those behaviors and the user accepts the coverage, skip the repeated gameplay walkthrough on the official APK. Record the local and official build identities and confirm the candidate install. Retest behavior affected by changes since the local test or by the official package itself.

### Hero Meeting lessons from Slices 20 and 21

- Compare the approved new-slice contract with the published preceding slice and the local implementation before changing an existing action. Slice 21 initially passed CI and a full device checklist while action 15 still meant a two-tap exact-slot transfer locally; the published Slice 20 contract required a source-only quick transfer. Keep action 15 source-only and action 16 as the exact destination pair.
- Android should report the source slot or the drag pair, then let the native exchange controller choose or validate the operation. For a short touch, retain the pressed source key even if release falls over a neighboring row. Arm exact-slot dragging independently of whether a quick transfer has a free or matching destination.
- A consumed lower action can disable the deck until a new snapshot arrives. Some native requests cannot change a stack and produce no garrison callback. Check native transfer availability before consuming the action epoch, mask whole-army directions with no legal change, and publish a fresh revision after a rejected request that cannot trigger a callback.
- Preserve drag cancellation across pointer changes, `ACTION_CANCEL`, revision changes, context/window changes, presentation replacement, lower-panel toggles, and background/resume. A stale highlight or armed gesture must never become a later transfer.
- When the local implementation branch and remote product branch diverge, do not merge them and assume the tested APK still represents the result. Compare the full product/build tree with the hardware-tested SHA; publish documentation or review work on a separate branch until exact-tree promotion is deliberately reconciled.

For Slice 20 and later native transport work, avoid identifiers that collide with Qt keyword macros in headers included by Qt translation units. In particular, the C++ Hero Meeting collection is `armySlots`; the Java/JNI transport may continue to call its array `slots` because that wire-facing name is not processed by the C++ preprocessor. Keep lifecycle-only `wasActive` snapshots under the same `VCMI_ANDROID && TARGET_AYN_THOR` guard as their Thor publication uses so generic Android and desktop warning-as-error builds do not see unused declarations.

Before promotion, compare the verified CI candidate against the proposed implementation tip. If using local hardware results, verify the local source and pinned inputs against that candidate as well. This reports product/build changes after the candidate while allowing validation documentation:

```powershell
$candidate = '<validated-candidate-sha>'
git diff --name-only "$candidate..ayn-thor-dual-screen" -- . `
  ':(exclude)AYN_THOR_BACKLOG.md' `
  ':(exclude)docs/**' `
  ':(exclude)**/*.md'
```

The command must produce no output before promoting. Resolve any product/build differences and validate affected behavior before merging. Preserve the verified candidate commit in the product history. Documentation-only receipt updates can follow the candidate. Confirm `git status --short` is clean and obtain explicit merge authorization.

## Window-lifecycle regression rule

Targeted lower-display actions carry both the rendered semantic revision and a stable native object identity. Immediately before executing the native operation, revalidate that identity against current ownership and state, as well as its membership in the revision-bound published snapshot. Never infer a target from a row coordinate or resolve a stale identity by name/type.

Thor publication is observational; it must not change the native window-stack lifecycle. In particular, do not replace a normal sequence of pop, parent activation, parent deactivation, and underlying-owner restoration with a multi-window removal merely to avoid a transient lower-deck context. Battle Result hardware testing found that skipping BattleWindow's normal activation/deactivation left its final frame over Adventure Map.

For every future context-owner change, verify the engine's existing push/pop/close ordering first. Preserve it exactly unless an equivalent cleanup path is explicitly demonstrated in focused tests and on hardware. The hardware checklist for any modal or battle-related slice must include closing the modal and confirming that the restored parent is visible, interactive, and free of the dismissed window's residual frame.

Slice 10 adds a reusable rule for ordinary Adventure utility windows: publish only a bounded, known context identifier from each concrete owner after its base lifecycle call; publish a fresh `UNKNOWN` on genuine deactivation; and let the existing immediate-parent activation republish its own context. Do not manually publish `ADVENTURE_MAP` as a substitute for parent restoration. In particular, Quest Log and Scenario Journal are separate windows even though the normal quest route can choose one in place of the other when no displayable quests exist. Save Game remains entirely functional on the upper display; Thor observes it and must not alter its selection, naming, overwrite, callback, pause, or close behavior.

## Build facts that matter

VCMI's Android application is assembled in stages: CMake configures the Qt/Android project, Qt deployment creates the Gradle project, then Gradle packages the APK. Building `android/` alone is not a substitute because native libraries and generated properties originate earlier.

The Thor-specific build boundary is `TARGET_AYN_THOR` and the `android-thor-release` preset. Preserve the normal package behavior and use `-DANDROIDDEPLOYQT_OPTIONS=` for an installable APK candidate rather than the preset's AAB default.

Qt 5.15.19 writes `android.bundle.enableUncompressedNativeLibs` into generated `gradle.properties` immediately before invoking Gradle. Android Gradle Plugin 8.1 and newer reject that removed property. The workflow injects this cleanup into the tracked wrapper before CMake configuration because `androiddeployqt` copies and runs that wrapper after generating the property:

```sh
sed -i '/^CLASSPATH=/i sed -i "/android\\.bundle\\.enableUncompressedNativeLibs/d" "$APP_HOME/gradle.properties"' android/gradlew
```

Do not remove this workaround without validating the same toolchain. Do not pass `--no-build`: Qt would then skip creating/copying the Gradle wrapper needed for packaging.

The official `dependencies-android-arm64-v8a` bundle contains Linux-host Qt tools.
Use [Thor-Dev](#local-development-with-thor-dev) with Linux/JDK 17 for local builds.

### Editor evaluation

`ENABLE_EDITOR=OFF` was evaluated for `android-thor-release` and is intentionally **not** set. The full editor currently accounts for roughly 73 of the observed 842 cold cacheable compiler calls, but Android packages the editor as an activity/process and the monolithic client links the editor object library when it is enabled. More importantly, the Android launcher has an editor-startup route that calls the editor bridge from the Qt main path, while the bridge include is conditional on `ENABLE_EDITOR`; simply disabling the preset would leave a packaging/runtime coupling rather than a proven game-only reduction. The normal launcher remains required and enabled.

The permanent same-branch compiler cache is the principal optimization. Keep the editor enabled until an editor-specific packaging and launch validation proves a clean separation; do not trade an unsupported editor path for a small build-time saving without that evidence.

## AYN Thor installation and smoke check

Before updating a running game, preserve unsaved progress in a separate slot and verify the new filename. For construction and Quit checks, load a disposable save and compare its checksum before and after the walkthrough. Check both Adventure layouts, decline the native warning first, then confirm Quit and verify the game process exits. See the [Slice 74 receipt](../AYN_THOR_BACKLOG.md#slice-74-acceptance).

Use the Android SDK platform tools at `C:\Users\steen\AppData\Local\Android\Sdk\platform-tools\adb.exe`. Wireless-debugging addresses and ports are transient: obtain the current value from the Thor before every session and confirm the model before installing.

```powershell
$device = '<current-ip:port-or-paired-adb-serial>'
adb kill-server
adb start-server
adb connect $device
adb -s $device get-state
adb -s $device shell getprop ro.product.model
adb -s $device install -r -d <verified-apk-path>
adb -s $device shell am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10200000 -n is.xyz.vcmi.thor/eu.vcmi.vcmi.ActivityLauncher
adb -s $device shell pm path is.xyz.vcmi.thor
adb -s $device shell pidof is.xyz.vcmi.thor
```

For USB use the serial from `adb devices -l` and skip the wireless connection steps. For a development APK substitute `is.xyz.vcmi.thor.local` in the package portion of the component and package queries. Use the same MAIN/LAUNCHER intent for cold start and resume. If the task was started with a bare component or its origin is unknown, return through Recents.

Mixing a bare `am start -n` cold start with a MAIN/LAUNCHER resume created a second Qt launcher above the game on the Thor. The UI thread blocked in `QtNative.startApplication`. During a resume check, compare `adb -s $device shell dumpsys activity activities` before and after. The same SDL activity should remain above a single launcher in the same task. The [Slice 73 acceptance receipt](../AYN_THOR_BACKLOG.md#slice-73-acceptance) records this check on the official package. After resume, verify the town identity and try a control even if the lower panel returns from Army to Services.

Keep automated device work limited to connection, installation, launch, process/display/log checks, and state checks. The user performs the behavioral hardware validation.

## Game data notes

The Thor package has its own app data, so standard VCMI assets/saves are not automatically shared. Import the user's legitimate Heroes III installation through VCMI's normal import flow. Do not add proprietary game files to this repository or an APK.
