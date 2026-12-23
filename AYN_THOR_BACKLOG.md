# AYN Thor dual-screen Heroes III backlog

## Slice 18 — Adventure hero quick selector

- Status: `hardware validated`. The exact tested product tree is `217866f94d26894a8d03dcf7a1b2001b995adf11`, which retains the final non-overlapping layout and selected-hero summary contrast correction. Thor CI run `35617394300` passed; its artifact ZIP SHA-256 is `7a7976ca6eb009d25b61fd4197329ff6c48440e033e00995559896b38b7f34b2`, and the verified APK SHA-256 is `b73d433e2e2422b5aab22b1c7e7c453d1a822dd013e0c116f87043aa6b17fa01`. The user confirmed all focused hardware checks passed on an AYN Thor.
- Behavior: the lower Adventure deck offers local Actions and Heroes tabs. Actions retains all eight existing commands. Heroes lists at most the base-game eight locally owned heroes in native sidebar order, with bounded translated names, movement, selection and sleep state. An empty roster displays “No heroes”. No army, map position, path, portrait, or other player's data is published.
- Boundary: the native Adventure publication owns a typed roster, using the same object-instance ID as `selectedHeroId`. An over-limit roster fails closed. Roster and action-state changes are semantic revisions; identical frames do not publish. Leaving Adventure clears the roster and disables hit regions.
- Request: immutable IDs 1–12 remain intact; `SELECT_HERO = 13` uses mask bit 4096. Android submits rendered revision, action 13 and stable hero ID; legacy actions carry -1. Tabs are Android-only and never submit gameplay input.
- Native responsibility: MainGUI consumes one queued request, verifies exact Adventure context and active owner, revision, mask, published roster membership, current local ownership and selectable map state, then calls the same `PlayerLocalState::setSelection` route as the upper hero list. Accepted commands invalidate the action epoch and clear queued taps. No synthetic input or direct camera coordinates.
- Android responsibility: copy and bound the typed roster, render fitted text and selected-border/marker rows, retain local tab through panel recreation, reset it outside Adventure, and submit only rendered row IDs. Pause/detach clears queued native input.
- Refresh: activation, every semantic Adventure state refresh, hero movement, selection, sleep, turn, addition, removal and reordered local list replace the roster by revision. Stale rows and modal contexts fail closed.
- Automated acceptance: native stable IDs/masks, targeted request validation, roster equality/bounds, stale epoch and queue checks; Android ID/resource/bounded-roster contracts. Permanent Thor CI remains the full ARM64 package gate.
- Regression risks: ownership changes between publication and tap, a removed hero retaining a row, double taps crossing revisions, modal transitions, long UTF-8 names, and Actions/Battle dashboard interference.
- Candidate procedure: Slice 18 was promoted as part of the Slice 19 consolidation. Future candidates use the reusable `ci/thor-candidate-validation` transport branch and its guarded exact-tip update described in `docs/AYN_THOR_BUILD_PLAYBOOK.md`; no full build tree is cached.

Hardware checklist for this candidate (user confirmed all passed):

1. Start/load Adventure with two owned heroes; verify Slice 13 information and all eight Actions commands.
2. Switch to Heroes; verify only local owned heroes and the same order as the upper hero list.
3. Compare names, movement, selected and sleeping state for two heroes.
4. Tap a non-selected hero once; verify exact selection and normal upper-map centering.
5. Verify selected marker, selected-hero information and Move/Sleep availability refresh.
6. Tap the selected hero once; verify ordinary single-selection behavior, no Hero Window or duplicate action.
7. Rapidly tap two rows; verify at most one request from the stale revision executes.
8. Use Next Hero and verify both displays' selection stays synchronized.
9. Sleep/wake a hero; verify state refresh without stale text or churn.
10. Move a hero; verify movement refresh.
11. Add/recruit a hero; if practical remove/lose one; verify current roster and inert old row.
12. Open Hero Window, Town, utility modal and Battle; verify Heroes hit regions disappear and Adventure restores.
13. Toggle lower panel off/on; verify one current presentation and no stale row.
14. Background/resume; verify roster and upper focus.
15. Check upper touch, keyboard and controller remain unaffected.
16. Recheck Battle Wait/Defend, opponent-turn information, tactics, Battle Result, Hero and Town dashboards.
17. Check for crashes, duplicate presentation, delayed/wrong-player selection, stale regions, focus loss and update loops.

## Slice 19 — Adventure town quick selector

- Status: `hardware validated`. Exact candidate `35538e408d1ef50b78a740c0458c5aa0eb559662` passed the complete Thor CI run `35631226686` (preflight and ARM64 candidate). Artifact `thor-candidate-arm64-35631226686` has ZIP SHA-256 `43dabb3191abf22ff8d161f8ffb1efbe4e74f8521209319f354d88a9cab44da6`; the verified APK SHA-256 is `800aee4e25f63b511e9e73bc88a899499741bc176b1748123a9d179da0cc2e91`. The receipt confirms package `is.xyz.vcmi.thor`, version `1.8.0`, and version code `1800`. On 2026-09-21 the user confirmed the complete AYN Thor hardware checklist passed.
- User-visible behavior: the lower Adventure deck has Android-local `Actions`, `Heroes`, and `Towns` tabs. Towns lists only the local player's towns in the same native order as the upper town list, shows a selected marker, and one tap selects a town without opening Town Window. Slice 18 Actions/Heroes behavior, layout, and hero-summary contrast remain unchanged.
- Boundary and native responsibility: `ThorTownEntry` publishes only stable town object IDs, bounded translated names, and selected state in `ADVENTURE_MAP`. The hard transport bound is `THOR_MAX_TOWNS = 64`; an over-limit or invalid collection fails closed with no partial roster and `SELECT_TOWN` disabled. MainGUI rechecks rendered revision, exact Adventure context/owner, mask, published membership, ownership, and selectable state, then uses `PlayerLocalState::setSelection(town)`. An accepted tap consumes its epoch and clears duplicates. No coordinates, direct game-state changes, town-window opening, or additional town data are used.
- Android responsibility: copy the revision-bound roster; render five touch-sized rows per page; provide local-only Previous/Next and indicator controls; clamp and selected-page-sync on revisions; and discard stale tab/page/context regions. Empty rosters show localized `No towns`.
- Stable contract: actions 0–13 are unchanged. `SELECT_TOWN = 14`, with mask `8192`, carries the rendered revision and stable town ID.
- Automated acceptance: native ID/mask, revision/context/mask/target validation, stale epoch, semantic roster equality, UTF-8 bounding, context clearing, and overflow fail-closed tests; Android ID/resource/roster and five-row page contract tests.
- Regression risks: ownership/removal/reorder between publish and tap, stale page hit regions, page controls accidentally dispatching gameplay, long translated names, and Slice 18 deck regressions.
- Required hardware checklist after checksum-verified CI APK:

  1. Confirm Slice 18 Actions/Heroes still render without overlap or contrast regressions.
  2. Confirm Towns shows only locally owned towns, in upper-list order, with translated names and a selected marker.
  3. Tap unselected and selected towns; verify ordinary upper selection only, never Town Window or duplicate action.
  4. Use upper selection, reorder, acquire/capture, and lose/remove operations where practical; verify immediate synchronized/inert lower rows.
  5. Rapidly tap two rows; at most one request from the old revision may execute.
  6. With more than five towns, verify Previous/Next, indicator, selected-page synchronization, and no native action from page controls.
  7. Rapidly switch tabs; open Hero/Town/modal/Battle contexts; toggle the display and background/resume; verify no stale row, residual panel, or focus loss.
  8. Recheck existing Adventure, Battle, Hero, Town, touchscreen, and controller behavior; confirm no crash, duplicate presentation, revision churn, delayed/wrong-player selection, or stale row. **Completed: all required checks passed on 2026-09-21.**

This is the maintained planning, product-contract, and validation-history record for the AYN Thor fork. `AGENTS.md` is authoritative for autonomous workflow and next-slice selection. Do not remove deferred work when implementing an earlier slice. Before or during each implementation slice, record the behavior, implementation boundary, native and Android responsibilities, focused acceptance tests, and regression risks. Briefly announce an unambiguous selected slice and proceed; request user input only under the stop conditions in `AGENTS.md`.

Status values: `planned`, `proposed`, `approved`, `in progress`, `awaiting CI`, `awaiting hardware validation`, `hardware validated`, `blocked`, `deferred`.

## Current state

- **Thor 1.0.1 — official candidate verified.** [PR #80](https://github.com/CapnChaosDK/vcmi_thor/pull/80) follows [Thor 1.0](https://github.com/CapnChaosDK/vcmi_thor/releases/tag/thor-v1.0). See the [official validation receipt](#thor-101-official-validation) and [local checks](#recruitment-readability-and-reusable-local-checks).

- **Release stabilization.** The user accepted [Slice 78](#slice-78-acceptance-and-promotion), the final feature. Feature development is closed. Limit work to demonstrated release blockers, affected regression checks and release preparation. No Slice 79.

- The user accepted the focused [Slice 77 coverage](#slice-77-acceptance-and-promotion) for merge. The verified official candidate includes graphical Blacksmith and Mage Guild with the larger description layout.

- The user accepted focused [Slice 76 Town Tavern coverage](#slice-76-official-validation) on its official candidate.

- The user accepted [Slice 75](#slice-75-acceptance) on the official AYN Thor build. [PR #76](https://github.com/CapnChaosDK/vcmi_thor/pull/76) delivers graphical recruitment and army preparation.
- The user accepted [Slice 74](#slice-74-acceptance) on the official AYN Thor build. [PR #75](https://github.com/CapnChaosDK/vcmi_thor/pull/75) delivers graphical construction and direct game menu access.
- The user accepted [Slice 73](#slice-73-acceptance) on the official AYN Thor build. [PR #74](https://github.com/CapnChaosDK/vcmi_thor/pull/74) carries the accepted tree, including the Adventure and Battle work from PRs #72 and #73. Slice 72 was accepted separately and is included in this candidate.

- The candidate companion moved to
  [CapnChaosDK/vcmi-builds](https://github.com/CapnChaosDK/vcmi-builds). Thor CI
  publishes the game artifacts and validation plan through GitHub under the
  [existing artifact contract](docs/THOR_CANDIDATE_COMPANION.md).
- Slice 66 — lower-screen gameplay follow-through is hardware validated on
  candidate `c4c8c5d32bac720c2a9dcf04b2a58269be4d002d`. See the
  [slice contract and receipt](#slice-66--lower-screen-gameplay-follow-through).
- Slice 65 — Adventure encounter decisions: implementation and exact-candidate
  device plan are in the [slice contract](#slice-65--adventure-encounter-decisions).
  Thor CI and all four on-device checks passed on candidate `4916f37f1`.
- Slice 64 — Adventure reference companion (Quests, Scenario Journal and Puzzle
  Map): `hardware validated` by the user's 2026-11-01 report that all six hardware
  checks passed on exact candidate `7833253367f6c81652c7a72fcc95ad8651e6c849`.
  Trusted CI `41343427557` passed both jobs. The user explicitly authorized Markdown
  updates, commit, PR #64 merge and stale-branch cleanup. PR #64 is merged as
  `22609a3b19eef1f30e88bcf34849a1dd46481244`. See the acceptance receipt
  below and [historical checklist](docs/validation/thor-adventure-reference-validation-plan.json).


- Slice 63 — lower-screen Save and native Load journeys: `hardware validated` by
  the user's confirmation on 2026-11-01 that all six hardware checks passed for
  exact candidate `da45a886ac06429510d3371c677e6148901e8b37`. Trusted CI
  `41338283368` passed preflight and ARM64 packaging. The user explicitly authorized
  documentation, commit, merge of PR #63 and stale-branch cleanup. PR #63 is merged
  as `38ffdb8198721400d8939db568a7476a269d831b`. See the acceptance
  receipt below and [current checklist](CI/thor-validation-plan.json).

- Settings and shared confirmations (2026-10-31): `hardware validated` by the user's 2026-11-01 confirmation that all six
  packaged hardware checks passed for reviewed candidate
  `41384670971141a7999eb7d1caf9d8248efebe5b`. Settings mirrors live
  native tab/action buttons, toggles, grouped choices and slider steps through
  bounded five-row pages; native Settings selectors support paging, selection,
  accept and cancel. Standard `CInfoWindow` Yes/No and OK factories publish complete
  paged questions, item labels and named resource amounts, including spellbook
  purchase and Settings restart/quit/return confirmations. Queued information
  windows bind to their live stack parent on activation. Requests revalidate the
  exact native owner, parent, current revision, target and enabled state before
  invoking the original callback. No gameplay/server/save behavior changes.
  Physical key rebinding and bespoke selection windows retain upper-screen input;
  unsupported/oversized publications fail closed. The current six-part
  [structured checklist](CI/thor-validation-plan.json) is the device authority;
  the preceding service checklist is retained in
  [its historical file](docs/validation/thor-blacksmith-mage-guild-validation-plan.json).
  Integrated validation: all 175 native Thor tests pass with cached workspace Boost
  headers; 56 host Java browser/control/gesture assertions pass, and 92 production
  plus 34 test Java files parse without syntax errors. Four changed client C++
  translation units pass syntax/type checks with and without Thor enabled, using
  declaration-only JNI/SDL stubs (not Android linkage). Upstream-boundary and all
  four CI policy/checklist tests pass. Source completeness/self-review covers
  settings navigation, callbacks, modal parent restoration, bounded text/targets,
  disabled states and stale input; the physical pass is the user's report.
  The initial default-sandbox proxy/authentication errors were resolved by enabling
  network access on commands; GitHub authentication is valid. The current product
  spellbook implementation is integrated before candidate publication.

- Slice 62 — complete lower-screen spellbook companion: `hardware validated`
  by the user's 2026-10-30 “All passed” confirmation for exact candidate
  `30aab13f9e442d8c65f0215e8068edd7da4f2f6c` and its six-part
  [historical checklist](docs/validation/thor-spellbook-validation-plan.json).
  [Thor CI 41077769885](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/41077769885)
  passed preflight and ARM64. CI-reported APK SHA-256:
  `3981710b82c093c9bcbe4c59b5f85fd4ac3b6f46888aef9b85aed9b2a7874fa8`.
  [PR #61](https://github.com/CapnChaosDK/vcmi_thor/pull/61) is promoted as
  `3be55ef63248516254e0edc6983157f03e705a78`. Native targeting and confirmations
  remain upper-screen workflows.
  Artifact/log metadata is verified; physical acceptance is user-reported.

- Slices 60/61 — complete lower-screen Blacksmith and Mage Guild: `hardware validated`
  by the user's 2026-10-30 confirmation for exact candidate
  `852e817c9d617f101f91f800cd2519d54cce6992` and its six-part
  [structured checklist](CI/thor-validation-plan.json).
  [Thor CI 40577197327](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40577197327)
  passed preflight and ARM64. CI-reported APK SHA-256:
  `cee1082ff37b8c6f1d98183a8700c0aa7f76c1b28957a384ac73f21cf2f91934`.
  [PR #60](https://github.com/CapnChaosDK/vcmi_thor/pull/60) is promoted as
  `2b1808ca6cd150bd201a72b6789682fe4d1fe924`. Native confirmations remain upper-screen.
  Artifact/log metadata is verified; physical acceptance is user-reported.

- Slice 59 — complete Hero management presentation extraction: `hardware validated`
  by the user's 2026-10-27 “All passed” confirmation for exact candidate
  `2ccb3f0d942e3a8e0be735df6819433f3feaf612` and its five-part structured checklist.
  [Thor CI 40568494174](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40568494174)
  passed preflight and ARM64. CI-reported APK SHA-256:
  `8c369fb14cc8cfca0b03bde211035c6ba190749088a38d1058eb8ba44bb64bde`.
  [PR #59](https://github.com/CapnChaosDK/vcmi_thor/pull/59) is promoted as
  `523db1bbde724368a9fe5f93a692a24c7b24228c`, preserving the tested code/build tree.
  Artifact/log metadata is verified; no companion export or independently computed
  installed-byte receipt was supplied.

- Slices 57/58 — Hero Meeting presentation extraction and complete lower-screen
  Tavern: `hardware validated` by the user's 2026-10-27 “Both has all passed” report.
  Exact combined candidate `1fa2e9bcb459f6cd4635e19ae370b9c34896d57a` passed both jobs
  in [Thor CI 40399531364](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40399531364).
  CI-reported APK SHA-256:
  `c1bb653812a9aff6c0d8fa3c0f70071e8c12f29b9e5926919d98c0c6526f8113`.
  The user confirmed both changes and authorized documentation, commits, merges
  and merged-branch cleanup. [PR #57](https://github.com/CapnChaosDK/vcmi_thor/pull/57)
  and [PR #58](https://github.com/CapnChaosDK/vcmi_thor/pull/58) are merged, with
  product merge `822fe242ea9a4079cf9e5dfaa1af39f5bebaae77` preserving the tested
  product/build tree. Artifact/log metadata is verified; no companion export
  or independently computed installed-byte receipt was supplied. Exact acceptance
  and promotion evidence is recorded below; earlier pending statements are historical.

- Slice 56 — lower-screen resource trading: `hardware validated` by the user's
  2026-10-26 “all passed” report. Exact candidate
  `e0cf84495a0abe9661cab048044241237f13c593` passed both jobs in
  [Thor CI 40392716043](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40392716043).
  CI-reported APK SHA-256:
  `8ecae63f22a024a9c9eedf2cea31cb97b960dad87faf19bdd41bbb7683e257ba`.
  The user confirmed the four-part packaged checklist and authorized promotion.
  [PR #56](https://github.com/CapnChaosDK/vcmi_thor/pull/56) is merged as
  `356e795b5c57e1e164ea6135950b0ea2ea733137`; only Markdown receipts differ from
  the tested candidate.
  Artifact/log metadata is verified; no companion export or independently computed
  installed-byte receipt was supplied here. The exact acceptance evidence and
  promotion receipt belong to the Slice 56 record below.

- Upstream-base reconciliation: `hardware validated` by the user's 2026-10-26
  “All passed” report; [PR #55](https://github.com/CapnChaosDK/vcmi_thor/pull/55)
  is promoted as `6e321c1e5986a915aac0667c156194a413221141`. Exact candidate
  `582c2817e5ac2f2c8b13050e066d5af8fbde9c78` passed both jobs in
  [Thor CI 40288183153](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40288183153).
  APK SHA-256: `6191b4ad44db171566c6ac1ced9a915cc1d30e25f7ce2ebc945fc6d16f7149d8`.
  The upstream base is `46f2e15ec69e0507e6d0195d6357df5a2813dde1`. The user approved dropping
  custom multi-slot redistribution and isolating new saves while preserving the old
  files on 2026-10-25. [Integration contract](docs/AYN_THOR_UPSTREAM_OVERLAY.md),
  [source boundary policy](CI/thor_upstream_base.json), and the single current
  [accepted checklist](docs/AYN_THOR_UPSTREAM_OVERLAY_VALIDATION_PLAN.json) define acceptance. All seven
  packaged device checks are user-reported passed; the companion export and
  installed-byte receipt were not supplied for independent inspection. The permanent
  candidate ref retains the exact tested SHA. Earlier slice statements describe
  older trees; their engine adaptations are superseded by this complete upstream base.


- Scope decision (2026-10-25): second-screen additions only; engine/server/save/AI,
  ordinary gameplay and primary-screen/controller behavior follow the chosen upstream
  base. Further selective engine migrations are excluded. Chunked saves are not the
  next feature. The [fork scope audit](docs/AYN_THOR_FORK_SCOPE_AUDIT.md) records
  historical divergence; the [accepted upstream overlay](docs/AYN_THOR_UPSTREAM_OVERLAY.md)
  defines the resulting implementation. New feature work must concern the second screen.

- Complete Slice 55 integration is `hardware validated` by the user on 2026-10-25, with promotion authorized in [PR #54](https://github.com/CapnChaosDK/vcmi_thor/pull/54). Exact candidate `d275285d37789af0ae3751518e2e82b95b7cedf2` passed both jobs in [Thor CI 40193831750](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40193831750), including the complete native regression gate and ARM64 packaging. APK SHA-256 is `f44b2adae35d1314595272b1c848313e2371607945a340da803332b8076edcf3`. The user reported all five packaged checks passed and authorized merging. The installed-byte receipt was not supplied for independent verification; the full CI and acceptance receipts are below.

- Slice 55 reply-validation stage: `hardware validated` by the user's 2026-10-23 “All passed” report for exact candidate `e9a00c57804f6aa4c44ca866af4a5e22c88b6632`. [Thor CI 39956198463](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39956198463) passed both jobs; [PR #53](https://github.com/CapnChaosDK/vcmi_thor/pull/53) is promoted as `99c3d19d228535e3bcdd50a7973c6499b67bb6c4`, with only backlog Markdown differing from the tested candidate. The installed-byte receipt was not supplied for independent verification. This was a prerequisite stage; the complete migration is now promoted through PR #54, as recorded above.

- Covered-query reply isolation: `hardware validated` by the user's 2026-10-23 report for exact candidate `f70ae38382afc1115ef2c286699dc961908183fb`; [Thor CI 39928810263](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39928810263) passed both jobs. The server confines a covered legacy reply to the answering player's query stack. The five-check candidate plan passed according to the user. The companion's installed-byte receipt was not provided here, so its checksum is not independently recorded. [PR #52](https://github.com/CapnChaosDK/vcmi_thor/pull/52) is promoted as `12699f09e83c09c4b9dfd32c32433e41cf941147`, with only backlog Markdown differing from the tested candidate. This was a prerequisite stage; the complete Slice 55 migration is now promoted through PR #54.

- Slice 54: safe callback lookups and stale-action handling is `hardware validated` on exact candidate `9700fba151a0835fbacc7ea3f339d14dc6429a5b` by the user's 2026-10-23 confirmation. It is merged through PR #46 as product commit `77db689b2fbd89ea797d1a3c77c6c642b9b1800f`; candidate-to-product differences are backlog Markdown only. The complete boundary includes strict/optional object, tile and player-state lookups, audited Thor/fork callers, real callback/server regressions and the five-part checklist packaged with that exact candidate. The original implementation passed both jobs in Thor CI 39834081628, and the public [Thor CI 39838066632](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39838066632) page reports success for the final candidate. The follow-up artifact/APK checksum was not independently available in this environment; no hash or installed-byte verification is asserted by this record.

- Slice 53 and candidate companion: `hardware validated` on integrated candidate `9e5fa181e4b9193100724ca647629302d05c23c5`. [Thor CI 39824620408](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39824620408) passed preflight and ARM64; verified game APK SHA-256 `17516eb8d8d47a5d01e3fb084e5ac31de719f93526def668bf9564b1344f4b6b`. On 2026-10-22 the user confirmed both helper 0.3.0 and the most recent candidate feature build passed, and explicitly authorized merging PRs #45/#44 and cleaning unused branches. Promoted through PR #45 and PR #44 into product merge `c606acd87b21cd03ed6a32ea38759bfadd4002fe`; the tested product/build tree is identical. Feature branches are removed; earlier pending-CI/device statements are historical.

- Slice 52: army-transfer authorization/integrity implemented in [PR #43](https://github.com/CapnChaosDK/vcmi_thor/pull/43). Corrected exact candidate `078a28c0a6d86895d30d06253e4e7a1ff67b0759` passed [Thor CI 39217037034](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39217037034), including all 21 real-server scenarios, focused Thor tests and ARM64 packaging. Archive digest, APK checksum, receipt and package identity independently verified; see the Slice 52 receipt below. Status: `hardware validated`; the user confirmed all seven checks passed on the installed exact candidate. PR #43 is merged/promoted as `fddb90d094eadc81f3b3d39e7a938e10f10d5931`, preserving the exact tested product/build tree; its feature branch is deleted locally/remotely.

- Slice 51: controlled upstream compatibility checkpoint implemented on `codex/slice-51-upstream-compatibility`, from verified product `b4b7138c382956239c5b0633cb431e72df2b6a5a`. Adapts upstream #8014 staged battle-animation completion and adds six focused native regressions. The [upstream assessment](docs/AYN_THOR_UPSTREAM_COMPATIBILITY.md) records pinned divergence, merge conflicts, #8035 safety gaps and the prioritized integration plan. No wholesale upstream history or army API migration is imported. Local checks/review passed; [PR #41](https://github.com/CapnChaosDK/vcmi_thor/pull/41) is merged as `7eda356ba223705e1a2d8f02299f4974e065ebc7`. Exact implementation `49d4dd6da2d8776b2b8123fa6206503193779da2` was handed to the permanent candidate branch; [Thor CI 39157789608](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39157789608) passed both jobs. The checksum-verified APK is installed and launched on the confirmed AYN Thor. Status: `hardware validated`; the user confirmed all four supplied checks passed on the installed exact candidate. Slice 51 is promoted with the exact hardware-tested product/build tree; its merged feature branch is deleted locally/remotely.

- Slice 50: implemented and independently reviewed on `codex/slice-50-player-setup`, based on freshly fetched product `d75b0f9811d096ba08b30f682595433197574ef2`. PR #40 is merged as `b48317af1fa12acf8110f99d731b42a9f6bf8ee8`; exact implementation `207ba5c380575993621a3ce278f75e7a644c61c7` passed Thor CI run `39154965401`. The user confirmed all five supplied hardware checks passed on the checksum-verified installed APK; Slice 50 is `hardware validated` and promoted; its merged feature branch is deleted locally/remotely. See the Slice 50 record below.

- Slice 49: `hardware validated` and promoted. [PR #39](https://github.com/CapnChaosDK/vcmi_thor/pull/39) merged as `c3659b22d29afd76be2a824945573f561b5b7c30`; exact candidate `5181c6e9765e32b3391951ed95dbd6cf38556b62` passed [Thor CI 39141292914](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39141292914). The downloaded archive/APK checksums and package identity are independently verified. The user confirmed all six hardware checks passed on the installed, checksum-verified candidate. Exact receipts are below. Local product is synchronized; the merged Slice 49 branch is deleted locally and remotely.

- Slice 48: `hardware validated` from freshly fetched product `ee900792eab5c10e706da3fd5b2fb8a96efdeae7`. Native window publication is shared for Hero, Town, Hero Meeting and recruitment with per-family ordering preserved. [PR #38](https://github.com/CapnChaosDK/vcmi_thor/pull/38) merged as `b70179ddc01f591f0e21c0108fbf1a357fe4f6eb`; the local product branch is synchronized and the merged Slice 48 branch is deleted locally and remotely. Exact candidate `97cdb79832fcb943692f9afae312fd15c7a132f8` passed both jobs in [Thor CI 39138368858](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39138368858). The installed APK checksum was independently verified and the user confirmed all five device checks passed. See the Slice 48 record/audit.

- Slice 47: `hardware validated`, on exact candidate `f9ba6e6d8124cec6eeae418f2cd7bcac4380069c`. [PR #37](https://github.com/CapnChaosDK/vcmi_thor/pull/37) merged as `332ec554311dcee78d765dbcb265a5099bdeb524`; [Thor run 39134929591](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39134929591) passed both jobs; the checksum-verified APK is installed and launched on the model-confirmed AYN Thor, with installed base.apk independently matching SHA-256 `9f0b528bfd1918df37fa926575ca884ef328395a2c729de643314fa8bab619fa`. On 2026-10-18 the user confirmed all five hardware checks passed on this installed APK. Shared shell geometry and the Main Menu presentation boundary are detailed in the [updated audit](docs/AYN_THOR_COMPLEXITY_AUDIT.md#slice-47--presentation-geometry-and-main-menu-boundary) and Slice 47 contract below. The product branch now contains the exact hardware-tested Slice 47 product/build tree.

- Slice 46: `hardware validated` on exact candidate `de244e5600b41a717f195fdfc2798a073ec02531`, APK SHA-256 `060ae40e2b3cde18d610a2a670bf9ec373979a08c1c9df2805185b5233e846ed`. Thor CI [39132783698](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39132783698) passed both jobs; the downloaded artifact and APK checksums were independently verified. On 2026-10-18 the user confirmed installation and all five focused AYN Thor hardware checks passed. [PR #36](https://github.com/CapnChaosDK/vcmi_thor/pull/36) merged normally as `4e89f517b2608ffa3070b120ed03571f4c172c79`, preserving the tested product/build tree. See the [audit](docs/AYN_THOR_COMPLEXITY_AUDIT.md) and Slice 46 receipt below.
- Previous validated product implementation: post-Slice 45 simplification in PR [#35](https://github.com/CapnChaosDK/vcmi_thor/pull/35), merged as `8476249f893816fa73d85a2c029a771d7ef9260f`; candidate `7418f92def3c33ddae49258d78ea32308c964535` and APK `19a5ac773fe0db09f7cd7efcc9ec61a0934ef8d33887abe2c1e2ab4bf631078d` passed the recorded CI/device checks. Slice 46 starts from fetched product tip `b1f7bbf59c9b6a1e2ccb81ca34464c57a3b2f486`.

- Slice 45: `hardware validated` on candidate `c3362b7f30bf32d8c3c7ebe6b0bd1846c8dad839` in PR [#33](https://github.com/CapnChaosDK/vcmi_thor/pull/33). Thor CI [39059842850](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39059842850) passed preflight and ARM64 packaging; downloaded artifact and APK checksums were verified. APK SHA-256 is `7182351a2692cfaf3cfd1f4aeec3c7611a5bec354afc3f4299f26a7f51adde88`. On 2026-10-17 the user confirmed all supplied hardware checks passed on the installed, checksum-verified candidate. PR #33 merged into `ayn-thor-dual-screen` at `bd722881f11314f2e69270a51e8cd73b4c15270f`, preserving the tested product/build tree; see the exact receipts below.

- Slice 44A: `hardware validated` on exact candidate `922c93524a17d386bbc63ef363c74d26fe6db973`, APK SHA-256 `7c96d91f632e0311c3e37ff1d2417c00148d5301bcedafa681f271890d70ca6f`; implementation was promoted with the complete prerequisite tree in Slice 45 merge `bd722881f11314f2e69270a51e8cd73b4c15270f`. GitHub now reports PR [#31](https://github.com/CapnChaosDK/vcmi_thor/pull/31) merged. Slice 44B is incorporated too; PR [#32](https://github.com/CapnChaosDK/vcmi_thor/pull/32) was closed as already included on 2026-10-17. Its older standalone APK validation record remains historical, not a blocker for the promoted Slice 45 tree.
- Slice 43: `hardware validated` on exact candidate `2541464c81fb8fbcfd238a1c2393300e440e5a87`; CI run [37821583630](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37821583630) passed, the checksum-verified APK was installed/launched, and the user confirmed all hardware checks passed on 2026-10-08. PR [#30](https://github.com/CapnChaosDK/vcmi_thor/pull/30) merged on 2026-10-08 as product commit `2c969d9d42995fbc76db4afc66b46f51854f3535`.

- Slice 42: `hardware validated` on exact candidate `21db5bd0b04c08ede9bcbdf7ba97859ed96fd20b` in PR [#29](https://github.com/CapnChaosDK/vcmi_thor/pull/29). Thor CI [37356387245](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37356387245) passed; the installed APK SHA-256 `1387cddc394f59dc81c71fbaa82c6766493ea8c3ae0180bfd06d1c8f3220527b` was verified on the AYN Thor, and the user confirmed the full hardware checklist passed on 2026-10-05. Exact evidence is recorded in Slice 42. PR #29 was promoted/merged at product commit `bc665bee993c86c4644f36930a1e020bbc4a90cc`; comparison with the tested candidate contains only `AYN_THOR_BACKLOG.md`, preserving the tested product/build tree.

- Phase: Slice 54 callback safety is hardware validated by the user and already merged through PR #46. Slice 53 and the candidate companion remain validated and promoted through PRs #45/#44. Older phase and pending-validation handoffs below are historical. Slices 1–52 retain their recorded validation receipts.
- Historical Slice 41 status: candidate `c619685a5e00fa890f146ce263b275cc666b3ac4` passed PR workflow [37230816963](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37230816963) and permanent Thor candidate run [37230815548](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37230815548). The exact checksum-verified APK was installed and tested on an AYN Thor; on 2026-10-05 the user confirmed all remaining hardware checks passed. Slice 41 is hardware validated on this candidate; its CI receipt and device checklist are recorded below. Slice 40 remains hardware validated on candidate `1c01f59d8704cc037bdb69d99089ca0dfefb984b`; its CI, APK, and device receipt are recorded below.
- Historical validation: The user confirmed the combined Slice 33/34 physical AYN Thor checklist passed for that exact candidate. Thor CI push run [`36723432343`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36723432343) passed preflight, ARM64 packaging, focused Android tests, package verification, and artifact upload; PR run [`36723438501`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36723438501) also passed. Artifact `thor-candidate-arm64-36723432343` (ID `11102417637`) has uploaded ZIP SHA-256 `e79fd65a78e5c1e150aac107aee91971b704c445ee91206dd11d1afa88b1a911`. Its downloaded receipt records package `is.xyz.vcmi.thor`, ABI `arm64-v8a`, and APK SHA-256 `dabba8aed82fdf26065b8ee1eb2e5297232f47c10b6a32f83e6c4a9d24e15e96`; the downloaded APK and checksum file independently match. Device installation details were not in the available evidence and are not asserted here.
- Slice 29 promotion evidence: PR #16 merged as product commit `9a4b2a0b3f8f3b3c6de8096e0f5e757dfdd79989`. `git diff --name-only 7b04e6df3aa0a903e616baa1575ebb52615215b1 9a4b2a0b3f8f3b3c6de8096e0f5e757dfdd79989` contains only `AYN_THOR_BACKLOG.md`; the product code tree matches the hardware-tested candidate.
- Slice 30 promotion evidence: candidate `fcf31433944424e6ec003c865dea681a77514876` passed Thor CI run [`36335531648`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36335531648) and the user's complete hardware checklist on the checksum-verified AYN Thor APK. PR #17 merged as product commit `6f09d6e62433c0689c2c76f929da4fb75e7f2eea`.
- Latest fully hardware-validated numbered slices: Slices 57/58, combined candidate `1fa2e9bcb459f6cd4635e19ae370b9c34896d57a`, successful CI `40399531364`, user-reported acceptance on 2026-10-27. See the acceptance and promotion receipts below; installed-byte verification was not independently supplied.
- Upstream reference: `https://github.com/vcmi/vcmi.git`, default branch `develop`.
- Historical original baseline: upstream commit `819259d97f1de9262b97811ccb081346c20ffef2`; the current accepted base is the reconciliation SHA recorded above.
- Fork: `https://github.com/CapnChaosDK/vcmi_thor`, public.
- Product branch: `ayn-thor-dual-screen`; use freshly fetched `origin/ayn-thor-dual-screen` and the latest promotion receipt below for the current handoff. Begin future work from the freshly fetched product ref and verify its tree; older upstream/product checkpoints and backup-branch statements are historical.
- Remote safety: `origin` points to the CapnChaosDK fork; the local `upstream` push URL is disabled.
- Repository discovery: complete; see `docs/AYN_THOR_DISCOVERY.md`.
- Reproducible build/device procedure: `docs/AYN_THOR_BUILD_PLAYBOOK.md`.
- Permanent candidate CI transport branch: `ci/thor-candidate-validation`. This is intentionally reused for every future full ARM64 candidate so its same-branch compiler cache survives across slices; the historical per-slice branches recorded below remain historical evidence only.
- Consolidation: the Slice 19 promotion merged the exact tested candidate normally and collected obsolete validation ancestry without restoring obsolete workflow, build, or product trees. The permanent candidate transport branch remains the sole future full-ARM64 candidate path.
- Build readiness: use Linux/JDK 17 CI for a complete ARM64 APK. This Windows host is useful for focused source checks, but the official dependency cache contains Linux-host Qt generators and Android Studio's JDK 25 is too new for the repository's Gradle 8.13 build scripts.
- Published implementation: Slice 1 commit `ed8e57130`; Slice 2 commit `9300bcc59`; Slice 3 promoted after hardware validation; Slice 4 commit `17fbdfbb9`; Slice 5 commit `9b8664177`; Slice 6 promoted after hardware validation; Slice 7 commit `981d2b65a`; Slice 8 promoted after hardware validation; Slice 10 product commit `8bd603d6684d107e6f72e48fbb9e04eaa4b38293`; Slice 11 product commit `873faeaedc153f400d39c2677cfe495bf3d07bd9`; Slice 12 product commit `221a9f9eba3614665bcce8e84c86868f1d252d20`; Slice 13 product commit `f12865c7fd4dd9208d14c928402702fffcc719bc`; Slice 14 product commit `e60e7e1051d08c5fae07be207182c3f175047429`; Slice 15 product commit `df97a1899dd9deb300a3b6b5fe21803e1e4bfcec`.
- Hardware validation: the lower command deck is visible and inert; it preserves upper-screen focus through resume/toggle checks. Slice 2 additionally shows the localized `Main menu / Choose a game mode` context and logs monotonic `MAIN_MENU` revisions. Slice 3 shows the localized New Game card, clears it safely on unsupported tabs, and passes panel-toggle, pause/resume, and input-regression checks. Slice 4 adds the localized Load Game card and restores the root card on Back. Slice 5 adds the localized Campaign card and restores New Game on Back. Slice 6 adds the localized Credits card and restores Main Menu on exit. Slice 7 adds localized lobby/setup cards and restores them after unsupported children close. Slice 8 adds localized Adventure Map, Hero, and Town cards, restores approved parents through normal activation, and clears unsupported child/battle contexts safely. Slice 9 adds Hero Meeting and Battle lifecycle cards, including the corrected Battle Result restoration path. Slice 10 adds Kingdom Overview, Quest Log, Scenario Journal, Puzzle Map, and Save Game cards through their concrete native owners; every focused manual check passed after the CI-built APK was installed on an AYN Thor. Slice 12 adds the native Next Hero, Move Hero, Sleep/Wake, and End Turn routes; its focused checks passed on the CI-verified APK, including ordinary End Turn confirmation, rapid/stale input safety, and upper-input regressions. All validated contexts pass transition, lifecycle, inertness, and upper-input checks; malformed and mod-added tabs continue to fail closed.
- Slice 13 promotion: product commit `f12865c7fd4dd9208d14c928402702fffcc719bc` adds the selected hero's localized name and movement snapshot to the Adventure Map header. The CI-built artifact passed all focused hardware checks, including no-selection fallback, movement/selection refresh, all eight existing commands, lifecycle/display recreation, and upper-input regressions.
- Slice 14 promotion: product commit `e60e7e1051d08c5fae07be207182c3f175047429` adds the read-only Hero Window dashboard. The CI-built artifact passed the complete Hero accuracy, hero-switching, long-text, child/modal restoration, lower-display recreation, inert-touch, Adventure command, and upper-input regression checklist on an AYN Thor.
- Slice 15 promotion: product commit `df97a1899dd9deb300a3b6b5fe21803e1e4bfcec` adds the read-only Town Window dashboard. The CI-built artifact passed the complete Town accuracy, construction/hero refresh, town switching, child/modal restoration, lower-display recreation, inert-touch, Adventure command, and upper-input regression checklist on an AYN Thor.
- Slice 16 validation: candidate commit `f4df29a2eaa0b64a42faae5ceac3d56e1549d270` adds the context-aware Battle command deck. The CI-built artifact passed focused native and Android tests, and the final AYN Thor hardware checklist passed after the post-opening publication refresh. Its former per-slice validation history is collected into the authoritative branch.
- Slice 17 validation: candidate commit `d4c9193be2d99233c00e2b4054d0484e0c67bf99` adds the live Battle information dashboard and the opponent-turn active-unit correction. CI run `35586360399` passed focused native and Android Thor checks, ARM64 packaging, and package verification. The checksum-verified APK (`29051c550f49ff86e823e2d990d47f01a1346526e6c5ea8a1500934bb3bb8148`) was installed and launched on an AYN Thor; the user reported all focused checks passed. Its former per-slice validation history is collected into the authoritative branch.
- Historical approvals: Slices 1 through 3 were approved by the user on 2026-09-13, Slice 4 on 2026-09-14, Slice 5 on 2026-09-15, Slice 6 on 2026-09-15, Slices 7 and 8 on 2026-09-17, and Slice 10 through the approved implementation brief on 2026-09-17. These receipts remain historical evidence; current autonomous selection and escalation follow `AGENTS.md`.

## Working rules

- The native engine remains authoritative for gameplay and information visibility.
- The lower display supplements the primary game; it never replaces or captures its input paths.
- Use Android public multi-display APIs and select a presentation display dynamically. Never hardcode a transient display ID or rely only on a device model.
- Preserve upstream behavior on single-display devices and guard Thor-only work with a build flavor or equivalent compile-time boundary.
- Use a distinct application ID so the Thor fork has separate assets, settings, and saves and can coexist with the standard app.
- Process game mutations on the existing game/SDL thread through native operations.
- Treat all Android requests as untrusted: revision-lock them, consume once, and revalidate context, identity, bounds, ownership, destination, and enabled state natively.
- Invalidate queued input, gestures, selection, information, and visuals on context or lifecycle changes.
- Preserve VCMI's complete owner lifecycle when closing or replacing windows. A Thor context optimization must not batch-remove an inactive parent window if its normal reactivation/deactivation performs visual, input, audio, or restoration cleanup.
- Never bundle proprietary Heroes III artwork. Decode only player-installed assets and always retain a generic/text fallback.
- Keep automated device interaction brief: connection, installation, explicit activity launch, process/display/log/state checks. Manual hardware behavior is user-validated.
- Development commits and the permanent candidate-branch push may precede hardware validation. Do not describe or promote a slice as hardware validated until the user confirms the focused checks for the exact checksum-verified candidate.
- Never push to the official upstream remote or rewrite validated history without explicit approval.
- Preserve unrelated working-tree changes.
- Treat action IDs as a scarce stable protocol. Prefer one context-qualified semantic action with a bounded typed target over one ID per rendered row or service; reuse an action across contexts only when its native semantics and validation contract are genuinely identical. Every interactive slice must state its action-ID budget and retain native/Android parity, collision, upper-bound, published-target, and stale-request tests.
- Future full ARM64 candidates follow this default sequence: reviewed implementation branch from `ayn-thor-dual-screen` → local checks and fork publication → update/push `ci/thor-candidate-validation` → Thor CI preflight, package verification, receipt, checksum, and artifact → manual AYN Thor hardware validation → promotion of the exact tested product tree. Do not create `ci/thor-sliceN-validation` branches.
- `ci/thor-candidate-validation` is a disposable CI transport branch, not product history. Prefer fast-forward updates; only it may be reset to the exact candidate and pushed with guarded `--force-with-lease` when necessary. Never use that permission to rewrite `ayn-thor-dual-screen`, upstream, validated product history, releases, or tags.
- Retain clean generated CMake/Qt/Gradle/APK trees on GitHub runners. Reuse only the safe dependency, compiler-object (`ccache`), and supported Gradle caches; never cache complete build/output trees. Manual hardware validation remains mandatory.

### Permanent candidate CI policy

`.github/workflows/thor-ci.yml` is the sole permanent Thor workflow. Its full ARM64 job accepts trusted pushes only from `ci/thor-candidate-validation`, preserving the existing preflight, package ID verification, checksums, receipt, seven-day artifact, focused tests, and signing safety. It reports cache restoration/key, call count, hits, misses, hit rate, cache size, reuse classification, and build duration so cold versus warm behavior is explicit.

Historic slice entries retain the branches and run IDs that actually validated them. They do not authorize reuse of the old per-slice branch convention for future work; see `docs/AYN_THOR_BUILD_PLAYBOOK.md` for the detailed procedure.

## Discovery checklist

Status: `done`

Completed on 2026-09-13 and recorded in `docs/AYN_THOR_DISCOVERY.md`:

1. Repository identity, remotes, branch, revision, dirty state, project instructions, and fork/upstream relationship.
2. License obligations, attribution/notices, redistribution rules, Android package/release signing, and the project's documented policy for original Heroes III assets.
3. Engine entry point, main/game thread, event loop, screen/view stack, modal ownership, and transition/restoration behavior.
4. Android application modules, activity classes, JNI/native loading, SDL version and integration, surface lifecycle, rendering thread, pause/resume/recreation paths, and manifest declarations.
5. Touch, mouse, keyboard, hotkey, SDL controller, and device-controller paths, including focus behavior.
6. Existing display enumeration, `Presentation`, virtual/external display, display-listener, or secondary-surface support.
7. Concrete native owners and entry paths for main/new/load/settings/campaign/scenario menus, Adventure Map, heroes, towns/castles, meetings, battles, dialogs, save/load, rewards/level-up, editor, and any standalone battle mode.
8. Safest locations to publish stable contexts, enabled actions, bounded state snapshots, bounded visual snapshots, and one-shot semantic requests without duplicating rules.
9. Native build systems, Android Gradle/NDK configuration, formatting, lint, static analysis, unit/integration tests, packaging, CI workflows, release/tagging, and artifact naming.
10. Existing identifier-generation or contract-test facilities suitable for native/Android parity and collision checks.

### Discovery deliverable

The architecture report identifies the client/server threading model, Android Qt-launcher and SDL-game activities, rendering/input paths, absent multi-display support, real screen hierarchy, safe integration points, build/test/release gates, and licensing/asset constraints. It also records that the map editor is a separate Qt activity/process and therefore needs a later editor-specific bridge rather than being treated as an SDL context.

## Proposed Slice 1: inert dual-display presentation foundation

Status: `hardware validated`

This is deliberately smaller than a context bridge or command implementation. It proves packaging, display choice, lifecycle safety, and upper-screen independence before gameplay state crosses the boundary.

### 1. Proposed user-visible behavior

- A Thor-specific Android build installs alongside the standard build with separate app-owned data.
- The normal game launches and renders on the primary display exactly as upstream does.
- When Android exposes an eligible secondary presentation display, that display shows a non-interactive Heroes III-inspired generic frame with clearly separated information and future command regions.
- The frame contains generic/localizable text only and no proprietary artwork or gameplay controls.
- Connecting, enabling, disabling, removing, reordering, or recreating displays safely dismisses and recreates the presentation as needed.
- Pause, resume, activity recreation, and relaunch do not leave a leaked window, blank blocking surface, duplicated presentation, or stuck input.
- With no eligible secondary display, the app behaves like upstream and creates no companion surface.
- Upper touchscreen, mouse, keyboard, hotkeys, and physical controller continue to operate independently.

### 2. Implementation boundary

- Add a Thor build property/preset layered on VCMI's existing CMake-generated Gradle properties. Use a distinct release application ID such as `is.xyz.vcmi.thor` (and the normal debug suffix for debug packages) plus a generated `BuildConfig` feature flag; do not rename the Java namespace `eu.vcmi.vcmi`.
- Add an Android lifecycle controller owned by `VcmiSDLActivity`, using `DisplayManager` callbacks and an Android `Presentation`.
- Select from currently valid presentation-capable displays by capability/state rather than a fixed ID; keep selection policy deterministic and replace the presentation safely when the chosen display disappears.
- Add a bounded, static, non-focus-stealing companion view with localizable fallback strings and generic drawn styling.
- Add no JNI state bridge, semantic actions, snapshot protocol, gameplay data, asset decoding, coordinate injection, or changes to native rules in this slice.
- Do not modify the Qt `ActivityLauncher`, separate-process `ActivityMapEditor`, SDL event sources, `GameEngine`, window stack, callbacks, or server/network packets in this slice.

### 3. Native and Android responsibilities

Native responsibilities:

- Continue normal startup, rendering, event processing, persistence, and controller handling unchanged.
- Provide no new gameplay state or mutation entry point in Slice 1.
- No native source modification is planned for Slice 1.

Android responsibilities:

- Own display discovery, deterministic eligibility/selection, listener registration, presentation construction/dismissal, and lifecycle cleanup on the Android main thread.
- Keep the companion window non-focus-stealing and non-authoritative.
- Render only bounded generic UI resources included by the fork.
- Fail closed: exceptions, absent displays, unsupported APIs, or stale callbacks result in no lower presentation and do not disturb the game.

### 4. Focused acceptance tests

Automated/local:

1. The standard and Thor variants have distinct application IDs and data namespaces; the standard variant contains no active Thor presentation path.
2. The Thor CMake/Gradle generation produces the intended package without changing the standard package or generated provider authority; APK manifest/package inspection passes.
3. Display-selection tests cover zero, one, and multiple candidates; changed IDs/order; removed or disabled selected display; and deterministic replacement.
4. Lifecycle tests cover repeated start/resume/pause/stop/destroy and display callbacks without duplicate presentation creation, leaked windows, or operations after teardown.
5. The fallback view uses bounded/localizable text, safe dimensions, and no proprietary asset.
6. Android compilation and lint, targeted Java tests, existing native tests available in the configured build, JSON/include/Markdown validation, and packaging checks pass.

Focused Thor hardware checklist after build/install/explicit launch:

1. With both panels active, the game remains on the upper display and exactly one inert framed companion appears on the lower display.
2. Upper touch, mouse/keyboard where available, and physical controller still operate the game; touching the inert lower frame causes no game action or upper focus loss.
3. Toggle the lower panel off and on once: the presentation disappears and returns without relaunch, duplication, or a frozen upper game.
4. Background and resume once, then rotate/recreate only if the app normally permits it: both displays recover and the upper game remains usable.
5. Launch on a single-display Android configuration/device if practical: upstream behavior is unchanged and no error UI appears.

### 5. Important regression risks

- SDL activity subclass or library-version assumptions may make an apparently small lifecycle hook unsafe.
- A `Presentation` can steal focus, redirect controller/key events, leak its window, or outlive the activity if flags and teardown ordering are wrong.
- Android may expose several eligible displays or change IDs/order after a panel toggle; an underspecified policy can select the wrong surface or duplicate windows.
- Flavor/application-ID changes may break JNI library loading, file-provider authorities, save/asset paths, manifest placeholders, signing, deep links, or CI packaging.
- VCMI's Android package is generated by CMake/Qt before Gradle runs; treating `android/` as a standalone Gradle project would bypass required native libraries and generated properties.
- Activity recreation and display callbacks can race, producing stale callbacks or `WindowManager` failures.
- Styling based on density assumptions may clip or become unreadable on the actual lower panel.
- `VcmiSDLActivity.onDestroy()` terminates the process, so the presentation must be dismissed before delegating to the existing shutdown path.

## Roadmap

The [current state](#current-state) records the latest implementation and
validation status. Slice 66 covers the remaining gameplay journeys identified
after the hardware acceptance of Adventure encounter decisions.
The user has superseded the
selective engine-migration roadmap with a second-screen-only scope. No chunked-save,
activity, AI or general controller rewrite is queued as the next Thor feature.

The [accepted upstream overlay](docs/AYN_THOR_UPSTREAM_OVERLAY.md) uses fresh upstream,
removes custom redistribution and isolates new saves under user-approved scope.
Its implementation, review, CI and reported device gates are complete.
The feature roadmap closed with Slice 78. Follow the [release cutoff](AGENTS.md#release-cutoff-after-slice-78). Do not restart completed milestones or select general engine
maintenance as a feature. Product history and old saves remain preserved. Earlier proposed/next-slice
headings and selective compatibility priorities below are historical records.
Completed haptics and other old milestones must not be selected again without
checking implementation/history.

## Proposed next slice: measured deck shell and diagnostics

Status: `hardware validated`

With Slice 1 hardware-validated, the next bounded step is to turn the generic companion into a measured, read-only deck shell without crossing into gameplay mutation or input injection.

- Record the Thor secondary panel's observed metrics (1080 x 1240, presentation-capable display) and define density-safe margins, typography tiers, and region bounds.
- Keep the existing inert presentation and add only lifecycle/display diagnostics that can identify selection, replacement, dismissal, and recreation in logs.
- Define a stable shell contract for a future read-only context card: title, status, revision, and bounded content regions; do not publish gameplay state yet.
- Add focused layout/diagnostic tests and repeat the existing standard-build regression checks.

Acceptance requires the shell to remain inert, upper-screen input to remain unchanged, no stale presentation after lifecycle/display changes, and no proprietary artwork or game-data dependency.

## Proposed Slice 2: read-only context publication seam

Status: `hardware validated`

The first gameplay-facing increment should publish a bounded, revisioned read-only context record to the Android deck while leaving all native input and rules unchanged. The initial context is limited to a safe transitional/main-menu state so no hero, town, battle, or save data is exposed prematurely.

- Define a small native-owned record: context identifier, monotonically increasing revision, title/status strings, and an explicit `UNKNOWN` fallback.
- Publish immutable records through a thread-safe handoff; Android consumes the latest complete revision on the main thread and drops stale revisions.
- Render only the title/status in the existing deck shell; no buttons, hit regions, commands, JNI mutation calls, or coordinate injection.
- Add parity tests for revision ordering, invalidation to `UNKNOWN`, lifecycle restart, and standard-build isolation.

This slice required explicit approval before native gameplay code was modified.

Implementation started: `lib/thor/ThorContextStore` provides a mutex-protected latest-record handoff with monotonic revisions and an explicit `UNKNOWN` fallback. `CMainMenu::activate()` now publishes the first safe `MAIN_MENU` record through the existing Android VM helper; Java forwards it to the activity main thread, drops stale revisions, and renders localized read-only title/status text. Focused native store tests cover initial fallback, revision ordering, and empty identifiers. No command or mutable gameplay path exists.

Local validation: the new native store compiles with the Android NDK C++20 compiler, Android resource processing succeeds, and the modified Java sources compile without source errors. Gradle cannot mark the Java task successful on this host because Android Studio currently supplies JDK 25, whose compiler fails while closing an Android dependency cache file; Linux/JDK 17 CI remains the authoritative APK gate.

Hardware validation: the CI-built ARM64 APK was installed over the existing Thor app, preserving game data. The user confirmed the deck changes to “Main menu / Choose a game mode,” and device logs recorded `MAIN_MENU` context revisions 1–3 with no fatal exception.

## Approved Slice 3: read-only New Game submenu context

Status: `hardware validated`

Approved by the user on 2026-09-13. This slice adds one new read-only context, `MAIN_MENU_NEW_GAME`, within the existing main-menu owner.

### 1. Approved user-visible behavior

- Entering New Game changes the lower deck to `New game / Choose single-player, multiplayer, campaign, or tutorial`.
- Returning to the root menu restores the existing `Main menu / Choose a game mode` card.
- Load, Campaign, Credits, malformed, and other unsupported tabs publish `UNKNOWN` so the New Game label cannot remain stale.
- The lower deck remains inert and cannot change gameplay or upper-screen UI state.

### 2. Implementation boundary and responsibilities

- Native code maps configured main-menu tab names to stable context identifiers and owns the monotonic revision.
- Android maps the approved identifier to bounded localizable text and drops stale revisions as before.
- Thor-only behavior remains behind the existing build boundary.
- No action identifiers, buttons, hit regions, Java-to-native calls, gameplay data, coordinate injection, or mutable state are added.

### 3. Focused acceptance tests

- Native mapping covers `main`, `new`, every currently unsupported tab, and malformed input.
- Native and Android identifiers remain in parity; revisions remain monotonic and stale records remain rejected.
- Standard-build isolation, Android compilation/resources/tests/lint, focused native tests, and ARM64 packaging pass.

### 4. Focused Thor hardware checklist

1. The root menu shows the existing Main menu card; New Game shows the new card; Back restores the root card.
2. Load, Campaign, and Credits never retain the New Game card and instead show the safe fallback.
3. Panel toggle and pause/resume while on New Game restore exactly one presentation with the latest card.
4. Lower touch remains inert, and upper touch/controller focus and operation remain unchanged.

### 5. Important regression risks

- Configurable or mod-added tabs may have unexpected names or ordering; mapping must use names and fail to `UNKNOWN`.
- Activation and tab switching can publish close together; revisions must remain monotonic without leaving stale text.
- Presentation recreation must render the controller's latest complete record.
- New context rendering must not change focus, lifecycle cleanup, package identity, or standard-build behavior.

### Milestone 1: dual-screen foundation

- Slice 1: inert presentation foundation (proposed above).
- Define measured lower-panel layout metrics, safe margins, localization behavior, and resilient generic styling.
- Introduce only the minimum lifecycle diagnostics needed for brief device verification.

### Milestone 2: context publication and decks

- Define stable context identifiers and parity tests.
- Add revisioned native context publication and explicit invalidation.
- Add data-driven decks incrementally: safe unknown/transitional state, Main Menu, nested menus/dialogs, Adventure, Hero, Town/Castle, Hero Meeting, Battle, scenario/battle setup, save/load, campaigns, and editor.
- Require exact immediate-parent restoration and rapid-input suppression for each context slice.

### Milestone 3: semantic commands

- Define stable action identifiers, collision checks, native enabled-action representation, and one-shot revisioned requests.
- Consume and revalidate commands on the game thread.
- Migrate one context at a time to native semantic operations, retaining independent original input paths.

### Milestone 4: information cards

- Add bounded, revisioned, visibility-safe snapshots one context at a time: Adventure, Hero, Town/Castle, Battle, scenario/setup, and editor.
- Clear stale or unauthorized state immediately.

### Milestone 5: complete menus and dialogs

- Mirror actual menu hierarchy and native availability for new/load/settings/campaign/scenario/save/load/reward/recruitment/marketplace and modal workflows.
- Use generic navigation only for explicitly classified safe screens.

### Milestone 6: scenario and battle setup

- Mirror native player, faction, handicap/difficulty, hot-seat, readiness, terrain, reset/start/back rules.
- Keep complex loadout editing on the upper display pending separate approval.

### Milestone 7: Adventure maps

- Compact engine-owned minimap with revisioned, clamped viewport navigation.
- Expanded lower-only map navigation, fog-safe markers, relationship filters, fixed zoom levels, deterministic clustering and labels, and authorized stationary long-press information.
- Split these into separately approved slices with transformed hit-testing and gesture cancellation tests.

### Milestone 8: quick-selection lists

- Revisioned owned-hero and town lists in native order, bounded paging, stable identity, game-thread revalidation, focus/center through native paths, and exact Adventure restoration.

### Milestone 9: Hero Meeting armies

- Army snapshot and fixed-slot identity.
- Tap select/move/merge/swap.
- Touch-slop drag-and-drop.
- Exact native-validated long-press splitting.
- Existing whole-army operations.
- Multi-slot redistribution remains explicitly deferred.

### Milestone 10: Hero Meeting artifacts

- Artifact/Army mode switching with exact context retention.
- Stable slots, names/scroll identity, locked state, tap transfers/swaps, touch-slop drag-and-drop, and existing whole-inventory operations.
- Preserve native assembly and all derived-state updates.

### Milestone 11: player-installed visuals

- Bounded revision-locked portraits, creature sprites, artifact icons, and other approved engine-owned imagery decoded from player-installed assets.
- Preserve aspect ratio, clear on invalidation, and always provide generic/text fallbacks.
- Measure memory, frame pacing, battery, and lifecycle behavior before any large or continuous visual transport.

### Milestone 12: haptics

- Persistent Thor-local setting, enabled by default, that respects Android system touch feedback.
- Exactly one tick follows native acceptance of an eligible lower-deck semantic action. Selection, inspection, navigation, gesture setup/edit/cancel, stale/rejected input, and all upper-screen input stay silent.
- Turning the setting on may play one system-respecting preview; turning it off is immediately silent.
- Correlate native acceptance with the originating revision/action and suppress duplicate or stale delivery across context and presentation lifecycle changes.

## Cross-cutting automated contract backlog

- Native/Android context and action identifier parity.
- Action-mask collision and representation limits.
- Snapshot text, count, dimension, and payload bounds; malformed payload rejection.
- One-shot consumption and duplicate-pending rejection.
- Stale-revision, wrong-context, invalid-index/identity, ownership, destination, and enabled-state rejection.
- Modal and lifecycle invalidation.
- Fog/authorization withdrawal.
- Army matching/nonmatching, last-stack, and source/destination validation.
- Artifact locked-slot, full-inventory, same-slot, identical/no-op, and scroll-spell identity cases.
- Visual payload bounds, revision parity, malformed input, and fallback.

## Build, device, validation, and release record

Populate repository-specific commands and paths only after discovery.

### Slice 1 automated validation — 2026-09-13

- Source baseline: `819259d97f1de9262b97811ccb081346c20ffef2`; planning checkpoint: `2c936cb37`.
- Pinned repository submodules initialized successfully.
- CMake preset JSON parsing and source whitespace checks pass.
- Conan ARM64 dependency resolution succeeds with VCMI's `dependencies-android-arm64-v8a` cache and NDK r29.
- The Thor CMake preset reaches generation on Windows. Full generation is blocked because VCMI's official Android dependency bundle carries Linux-host Qt tools (`moc`/later `androiddeployqt`), which cannot execute on Windows.
- The new Android display classes compile against Android API 35.
- The modified `VcmiSDLActivity` and new display classes compile against the real SDL 3.4.14 Android library.
- The real Android Gradle module compiles the Thor Java/resources and passes all five `ThorDisplaySelectorTest` tests in a generated validation copy.
- Generated Thor debug identity verified: application ID `is.xyz.vcmi.thor.debug`, `BuildConfig.AYN_THOR_BUILD=true`, label `VCMI Thor debug`, and provider authorities follow the Thor application ID.
- Standard debug generation verified: application ID `is.xyz.vcmi.debug` and `BuildConfig.AYN_THOR_BUILD=false`.
- Linux/JDK 17 CI built the complete ARM64 candidate; GitHub Actions run `34763508118` produced the verified artifact.
- The APK was installed and explicitly launched on the connected AYN Thor. The user confirmed the lower inert deck, independent upper-screen input, panel toggle, and pause/resume behavior.
- The validated implementation was committed as `ed8e57130` and pushed to `origin/ayn-thor-dual-screen`.

### Slice 2 automated validation — 2026-09-13

- Source checkpoint: `ed8e57130`; implementation commit: `9300bcc59`.
- The native context-store source passed an Android NDK C++20 syntax check. Android resources and modified Java sources compiled without source errors.
- The Windows Gradle task could not close an Android dependency-cache JAR when run under Android Studio's JDK 25; this is a host/JDK limitation, not a source failure. Linux/JDK 17 CI is the authoritative package gate.
- Linux/JDK 17 CI run `34774388683` built and tested the ARM64 APK. The downloaded ZIP digest was `bf26453182d82cf5ef6d9f7ad7a4c454e98f28f0ace9182dd311caa661d25f83`; the embedded APK SHA-256 was `683c8213256d0e18277569dfa1f2972827654b9cdbd6b15b2681ccf27d3d672c`.
- The verified APK was installed over the existing Thor package with data preserved. The user confirmed `Main menu / Choose a game mode` on the lower deck; ADB logs recorded `MAIN_MENU` revisions 1 through 3 and no fatal exception.
- The implementation was pushed to `origin/ayn-thor-dual-screen`.

### Slice 3 automated and hardware validation — 2026-09-14

- Source checkpoint: `43dd715ae`; temporary CI candidate: `c57f34123`.
- The native Thor context module passed an ARM64 Android NDK C++20 syntax check. The Android source and resources compiled under JDK 17; local cache cleanup continued to show the known Windows JAR-close limitation after successful compilation.
- Linux/JDK 17 CI run `34777738191` passed focused native context tests, complete ARM64 packaging, package identity and checksum verification, artifact upload, and Android unit tests.
- The GitHub artifact ZIP SHA-256 was `b74383997da509410629d74b300cc72a8fd3a86ef376ac616ba059c92e9665fc`; the embedded and locally verified APK SHA-256 was `6f18f1c54b408eeb6b1b10a64eb5afd1ec189135d055cdbb3eb48056469632b9`.
- The verified APK was installed over `is.xyz.vcmi.thor` with data preserved and launched on an AYN Thor. Automated checks confirmed both displays were on, the presentation-capable 1080 x 1240 lower display was available, the process was running, `MAIN_MENU` revisions were monotonic, and no fatal exception was present.
- The user confirmed the entire focused manual checklist passed: root/New Game/Back context changes, unsupported-tab fallback, panel-toggle and pause/resume recovery, lower-screen inertness, and upper-screen touch/controller operation.

### Slice 4 automated and hardware validation — 2026-09-14/15

- Source checkpoint: `1777ae44150ec9097ad41f032b6f6812b271b966`; temporary CI candidate: `e6a0f682d`; promoted implementation: `17fbdfbb9`.
- Linux/JDK 17 CI run `34885114429` passed focused native context tests, complete ARM64 packaging, package identity and checksum verification, Android unit tests, artifact upload, Markdown validation, and the Slice 4 Android lint delta.
- Full-project Android lint still reports the established project-wide baseline (including English-only `MissingTranslation` diagnostics and an untouched `NewApi` finding). The candidate retained the full report but failed only on a new non-translation error in a Slice 4 Android file; this keeps the gate meaningful without treating the baseline as a Slice 4 regression.
- The GitHub artifact ZIP SHA-256 was `ecda46f91b5cdc93e67eed229cc74dda8b80b09a09b7dd2ec52bfaae3748e103`; the embedded and locally verified APK SHA-256 was `23fdc4b88421a623a5ebabb27c483d5babdb1a13a473f3d303e92b97e7cbe03c`. The independently inspected package ID was `is.xyz.vcmi.thor`.
- The artifact was installed with data preserved and launched on an AYN Thor at a current wireless-debugging endpoint. ADB confirmed the `is.xyz.vcmi.thor` package path and a running process.
- The user confirmed the full focused manual checklist passed: Main Menu, New Game, and Load Game cards; Back/root restoration; Campaign/Credits fallback; lower-panel toggle; pause/resume; lower-deck inertness; and unaffected upper touch and physical controls.

### Slice 6 automated and hardware validation — 2026-09-16/17

- Source baseline: `b994b7d9a`; product candidate: `299e18223`; final implementation: the promoted Slice 6 commit on `ayn-thor-dual-screen`.
- Temporary validation branch `ci/thor-slice6-validation` used Ubuntu 24.04, Temurin JDK 17, recursive submodules, an isolated Gradle home, VCMI's official Conan ARM64 dependency bundle, and the `android-thor-release` preset.
- Qt 5.15.19 adds the removed `android.bundle.enableUncompressedNativeLibs` property immediately before invoking Gradle. The successful candidate injected a cleanup into the copied Gradle wrapper and cleared inherited `--aab` deployment options so CI produced an installable APK. Earlier attempts to clean global/generated properties before `androiddeployqt`, isolate Gradle alone, patch a nonexistent template, or use `--no-build` did not solve the generation timing problem.
- Linux/JDK 17 CI run `35142531415` passed focused native context tests, the complete ARM64 APK build, focused Android tests, package-ID verification, checksum generation, and artifact upload.
- The downloaded APK SHA-256 was independently verified as `672db851f231f312614096169a8c9cfa00858fd6b3db63f06a49574777dd4388`; package ID was `is.xyz.vcmi.thor`, version `1.8.0` (`1800`).
- The verified APK was installed with data preserved and launched on an AYN Thor. The user explicitly confirmed all focused Credits, restoration, transition, lifecycle, inertness, touchscreen, and controller checks passed on 2026-09-17.
- The exact reusable GitHub build recipe and failure-avoidance notes are maintained in `docs/AYN_THOR_BUILD_PLAYBOOK.md`.

For each approved slice:

1. Record source revision and pre-existing changes.
2. Run focused native tests plus the complete relevant Android build/lint/static and identifier-contract gates.
3. Use a short temporary Windows drive mapping when NDK path length requires it.
4. Record the exact APK path and SHA-256.
5. Install that APK on the connected Thor and explicitly launch the verified package/activity.
6. Perform only brief connection, process, display, log, and state checks.
7. Give the user a short checklist containing the new behavior and a few high-risk earlier regressions.
8. Record the user's hardware result. Do not mark validation passed before the user reports it.
9. Commit and push only after validation and approval under the verified fork remote policy.

For releases, first approve a cleanup-only scope, reconcile documentation/history, run all gates, rebuild and hash the APK, install and smoke-test that exact artifact, record user validation, then commit documentation, create an annotated tag at the validated checkpoint, publish a prerelease with a versioned APK name, verify remote tag/release/asset metadata and digest, and confirm hosted CI.

## Deferred ideas

- Multi-slot army redistribution.
- Continuous or high-volume rendered-frame transport before performance evidence exists.
- Any lower-screen rule engine or hidden-information inference.
- Additional layouts, handedness modes, battery-saving modes, advanced haptic customization, and extra long-press actions unless separately proposed and approved.

## Approved Slice 8: read-only primary in-game context family

Status: hardware validated
Approved by the user on 2026-09-17.

### User-visible behavior

- The lower, inert deck shows `Adventure map / Explore the world` while the Adventure Map is active.
- It shows `Hero / Review hero details` while `CHeroWindow` is the active top gameplay screen, and `Town / Review town details` while `CCastleInterface` is active.
- Opening an unsupported child or major context clears the deck to the safe `UNKNOWN` fallback. Closing that child restores the exact active approved parent card through normal VCMI activation.

### Implementation boundary and responsibilities

- Add only `ADVENTURE_MAP`, `HERO_WINDOW`, and `TOWN_WINDOW` to the stable native/Android context contract, with a pure fail-closed native in-game mapping.
- Publish only from the existing Adventure Map, Hero Window, and Castle Interface lifecycle owners, using the shared `ThorContextStore::publishNext()` revision stream and existing Thor compile guard.
- Android owns bounded title/status resources and rendering for recognized IDs. Native sends no known-context UI text and no hero, town, gameplay, or visual data.
- No controls, touch behavior, Java-to-native calls, SDL input synthesis, gameplay/network changes, or context classification beyond these three owners are included.

### Automated acceptance tests

- Test each in-game enum mapping, unknown/invalid fail-closed behavior, unchanged main-menu/lobby mappings, sequential cross-family revisions, and a fresh revision for `UNKNOWN`.
- Extend Android identifier parity tests and verify all three recognized IDs render bounded local resources.
- Run focused native/Android checks before the Linux/JDK 17 ARM64 candidate workflow, then verify package ID, APK checksum, and uploaded artifact.

### Hardware checklist

- Verify Adventure, Hero, and Town cards; parent restoration after Back; and safe fallback for reachable unsupported children and battle.
- Verify rapid transitions, lower-panel recreation, background/resume, lower-panel inertness, and unchanged upper touch/controller behavior.
- Recheck the established main-menu, New Game, and lobby cards.

### CI and hardware validation

- Candidate CI: GitHub Actions run `35197790453` at commit `4fca0af47d6783203b2aa99cb40406282991446c` passed 11 focused native tests, Android identifier parity tests, complete ARM64 APK build, package verification, checksum verification, and artifact upload.
- Candidate artifact: `thor-slice8-candidate-arm64.apk` (artifact ID `10487421830`), package `is.xyz.vcmi.thor`, version `1.8.0` (version code `1800`), APK SHA-256 `f3e43413d87437a4c5722e38ca58072afd2bbecf8680018ae4e453e4a8e6e46f`.
- The candidate APK was installed over the existing Thor application with data preserved. On 2026-09-17, the user reported every Slice 8 hardware check passed, including the three cards, parent restoration, safe fallback, rapid transitions, lower-panel lifecycle, resume, lower-panel inertness, and unchanged upper touchscreen/controller behavior.

### Regression risks

- Incorrect lifecycle ordering could retain a stale approved parent card instead of publishing a newer `UNKNOWN` record.
- Duplicate publication must still use the shared monotonic store so Android can reject stale callbacks safely.
- Android rendering/resources must remain local, inert, package-compatible, and isolated from standard builds.

## Next action

Slices 1 through 9 are hardware-validated. At that checkpoint, future read-only contexts required separate proposals and approval, while native commands, coordinate injection, and mutable gameplay state remained separately scoped. That historical approval gate was superseded by the autonomous selection and escalation rules in `AGENTS.md`.

## Approved Slice 9: read-only Hero Meeting and Battle lifecycle contexts

Status: `hardware validated`

### User-visible behavior

- The inert lower deck shows `Hero meeting / Review hero exchange` while `CExchangeWindow` is active, and restores it when an approved nested Hero window closes.
- It shows `Battle / Combat in progress` during normal battle, `Battle tactics / Arrange your forces` during the real tactics phase, and `Battle result / Review the outcome` only while `BattleResultWindow` is active.
- Unsupported children clear to `UNKNOWN`; normal parent activation restores approved contexts. Battle Result dismissal preserves VCMI's normal result-close, BattleWindow reactivation/deactivation, and Adventure Map restoration lifecycle.

### Implementation boundary and responsibilities

- Add only `HERO_MEETING`, `BATTLE`, `BATTLE_TACTICS`, and `BATTLE_RESULT` to the stable native/Android contract.
- Publish from the normal CExchangeWindow, BattleWindow, and BattleResultWindow lifecycle owners using the existing monotonic store and Thor compile boundary.
- Android renders only bounded local title/status resources. No native gameplay data, controls, input paths, or mutable requests are added.

### Automated acceptance tests

- Extend native mapping and revision tests for all four IDs, invalid-value fallback, and the tactics-to-battle revision transition.
- Extend Android identifier parity coverage and local-resource rendering branches for all four IDs.

### Hardware checklist

- Verify Hero Meeting, nested Hero restoration, and Adventure Map restoration.
- Verify normal battle, tactics-to-battle transition, result visibility, unsupported-child fallback, and result dismissal back to Adventure Map.
- Recheck rapid lifecycle transitions, panel recreation, resume, lower-panel inertness, and unchanged upper touchscreen/controller behavior.

### CI and hardware validation

- Candidate CI: GitHub Actions run `35227471813` at commit `16d3c44ed432839369ce2d394b8c257b41a697a8` passed focused native and Android Thor tests, the ARM64 APK build, package verification, checksum verification, validation receipt creation, and artifact upload.
- Candidate artifact: `thor-candidate-arm64-35227471813`, package `is.xyz.vcmi.thor`, APK SHA-256 `9514f37cd807d961f50aafa07a38ac67862b306bfff147ad43d97ad804af6064`.
- The user reported all Slice 9 AYN Thor hardware checks passed, including Hero Meeting and Battle lifecycle cards, Battle Result dismissal back to Adventure Map, lower-panel inertness, and upper-screen behavior.

### Lifecycle regression lesson

- An initial Battle Result optimization removed the result and inactive BattleWindow together. It skipped BattleWindow's normal activation/deactivation lifecycle and left the last battle frame above Adventure Map on physical hardware.
- The correction restored the engine's normal close sequence. Future Thor work must treat existing window activation/deactivation as functional behavior, not merely context publication: preserve the exact stack transition unless a full equivalent cleanup path is proven and hardware-validated.
- Battle-result regression coverage must explicitly dismiss the result and verify that Adventure Map is both visible and interactive, with no residual battle frame, before promotion.

## Approved Slice 5: read-only Campaign submenu context

Status: `hardware validated`

Approved by the user on 2026-09-15. This slice adds the `MAIN_MENU_CAMPAIGN` read-only context for the exact existing `campaign` main-menu tab.

### 1. Approved user-visible behavior

- Opening Campaign shows the localized `Campaign / Choose a campaign` card on the lower deck.
- Back from Campaign returns to the existing `New game / Choose single-player, multiplayer, campaign, or tutorial` card.
- Main Menu, New Game, and Load Game remain unchanged.
- Credits, empty, case-variant, malformed, unknown, and mod-added tab names fail closed to `UNKNOWN`; the lower deck remains inert.

### 2. Implementation boundary and responsibilities

- Use the existing `CMenuScreen` publication path and map only the exact, case-sensitive tab name `campaign` to `MAIN_MENU_CAMPAIGN`.
- Native code owns the stable identifier and exact mapping; Android owns parity and localized title/status rendering.
- No buttons, touch regions, commands, coordinate input, gameplay or campaign data, mutable behavior, artwork, networking, or broad context architecture changes.

### 3. Focused acceptance tests

- Native mapping covers `main`, `new`, `load`, `campaign`, credits, empty, case-variant, and malformed names; context-store tests remain intact.
- Java/native identifier parity includes `MAIN_MENU_CAMPAIGN`; Android sources/resources and unit tests pass; stale-revision handling is unchanged.
- Source validity, focused Thor checks, Markdown validation, relevant lint/static checks, Thor-only/standard-build isolation, and the established Linux/JDK 17 build route are checked where available.

### 4. Focused Thor hardware checklist

1. Main Menu, New Game, Campaign, and Load Game show their expected localized cards.
2. Back from Campaign restores New Game.
3. Rapid `main → new → campaign → new → load → main` transitions do not leave stale text; Credits shows the safe fallback.
4. Toggling the lower panel and pausing/resuming on Campaign restores exactly one deck with the latest context.
5. Lower touch remains inert; upper touchscreen and physical controls remain unaffected.

### 5. Important regression risks

- An imprecise tab-name match could recognize malformed or mod-added entries instead of failing closed.
- Rapid transitions or lifecycle recreation could retain stale Campaign text or duplicate the presentation.
- Rendering or resource changes could affect lower-panel inertness, focus, or standard builds.

### Hardware validation

The Linux/JDK 17 candidate build passed CI run `35003735325`. The verified APK SHA-256 was `fc9a520ad032e03ac545328e4e7f6855a753ef9545f2c151116080a1e9626696`, package ID `is.xyz.vcmi.thor`, and it was installed and launched successfully on an AYN Thor. The user confirmed all focused hardware checks passed: Campaign card, Back-to-New restoration, rapid transitions, Credits fallback, panel toggle, pause/resume, lower-touch inertness, and upper touchscreen/controller behavior.

## Approved Slice 4: read-only Load Game submenu context

Status: `hardware validated`

Approved by the user on 2026-09-14. This slice adds the `MAIN_MENU_LOAD_GAME` read-only context within the existing main-menu owner.

### 1. Approved user-visible behavior

- Entering Load Game shows `Load game / Choose single-player, multiplayer, campaign, or tutorial` on the lower deck.
- Returning to the root menu restores `Main menu / Choose a game mode`.
- New Game continues to show its existing context unchanged.
- Campaign, Credits, malformed names, mod-added tabs, and all other unsupported tabs fail closed to `UNKNOWN`; the lower deck remains inert.

### 2. Implementation boundary and responsibilities

- Use the existing `CMenuScreen` publication path and map only the exact configured tab name `load` to `MAIN_MENU_LOAD_GAME`.
- Native code owns the new stable identifier, exact mapping, and existing monotonic context publication.
- Android owns the parity identifier and localized bounded title/status rendering; it does not render arbitrary native text for this known context.
- No buttons, touch regions, action identifiers, Java-to-native commands, coordinate input, game or save data, mutable behavior, artwork, or server/network changes are permitted.

### 3. Focused acceptance tests

- Native mapping covers `main`, `new`, `load`, campaign, credits, empty, and malformed names; existing context-store tests continue to pass.
- Java/native identifier parity includes `MAIN_MENU_LOAD_GAME`; Android sources and resources compile, and stale-revision handling is unchanged.
- Thor-only and standard-build isolation, focused native tests, Android checks, Markdown validation, packaging verification, and Linux/JDK 17 ARM64 CI pass.

### 4. Focused Thor hardware checklist

1. Main Menu retains the existing Main Menu card, New Game retains its existing card, and Load Game shows the new Load Game card.
2. Back from Load Game restores Main Menu; Campaign and Credits show the safe fallback rather than retaining Load Game.
3. Toggling the lower panel and pausing/resuming while on Load Game restores exactly one deck with the latest context.
4. Lower touch remains inert; upper touch and physical controls remain unaffected.

### 5. Important regression risks

- An imprecise tab-name match could recognize malformed or mod-added menu entries instead of failing closed.
- Rapid tab changes could expose a stale card if revision filtering or presentation restoration changes.
- A context-rendering addition could inadvertently affect focus, lower-panel inertness, lifecycle behavior, or standard builds.

### Hardware validation

The user confirmed every focused hardware check passed on 2026-09-15. Slice 4 was promoted as commit `17fbdfbb9` on `ayn-thor-dual-screen`.

## Approved Slice 6: read-only Credits main-menu context

Status: `hardware validated`

Approved by the user on 2026-09-15. This slice adds the `MAIN_MENU_CREDITS` read-only context for the exact existing `credits` main-menu tab.

### 1. Approved user-visible behavior

- Opening Credits keeps the normal Credits screen on the upper display and shows the localized `Credits / View contributors and acknowledgements` card on the lower deck.
- Returning from Credits to the main menu restores the existing `Main menu / Choose a game mode` card through the revisioned publication path.
- Main Menu, New Game, Load Game, and Campaign remain unchanged; the lower deck remains inert.

### 2. Implementation boundary and responsibilities

- Use the existing `CMenuScreen` publication path and map only the exact, case-sensitive tab name `credits` to `MAIN_MENU_CREDITS`.
- Native code owns the stable identifier and exact mapping; Android owns parity and localized title/status rendering for the known context.
- No buttons, touch regions, commands, JNI mutation entry points, coordinate input, gameplay or credits data, mutable behavior, artwork, networking, or context architecture changes.

### 3. Focused acceptance tests

- Native mapping covers `main`, `new`, `load`, `campaign`, exact `credits`, case variants, empty, and malformed names; context-store revision tests remain intact.
- Java/native identifier parity includes `MAIN_MENU_CREDITS`; Android sources/resources and unit tests pass, and the known context uses local resources rather than arbitrary native text.
- Source validity, focused Thor checks, Markdown validation, relevant lint/static checks, Thor-only/standard-build isolation, and the established Linux/JDK 17 ARM64 build route are checked where available.

### 4. Focused Thor hardware checklist

1. Start on Main Menu: lower deck shows `Main menu / Choose a game mode`.
2. Open Credits: upper display shows normal Credits; lower deck shows `Credits / View contributors and acknowledgements`.
3. Exit Credits: lower deck immediately restores `Main menu / Choose a game mode`.
4. Run `Main → New → Campaign → New → Main → Load → Main → Credits → Main`; every card follows the upper context without stale text.
5. Toggle the lower panel once and background/resume once while Credits is open; exactly one correct card returns each time.
6. Touching the lower display produces no game action and does not steal upper focus; upper touchscreen and physical controller remain functional.

### 5. Important regression risks

- A loosened tab-name comparison could recognize malformed or mod-added entries instead of failing closed.
- Rapid transitions or lifecycle recreation could retain stale Credits text or duplicate the presentation.
- Resource or rendering changes could affect lower-panel inertness, focus, or standard builds.

### Hardware validation

Linux/JDK 17 CI run `35142531415` passed the focused native context tests, complete ARM64 APK build, focused Android tests, package-ID verification, checksum generation, and artifact upload. The downloaded APK SHA-256 was independently verified as `672db851f231f312614096169a8c9cfa00858fd6b3db63f06a49574777dd4388`, with package ID `is.xyz.vcmi.thor` and version `1.8.0` (`1800`). The verified APK was installed with data preserved and launched on an AYN Thor; ADB confirmed the installed package and running process. On 2026-09-17, the user explicitly reported that all focused hardware checks passed, including the Credits card, Main Menu restoration, regression route, panel toggle, pause/resume, lower-deck inertness, and unaffected upper touchscreen/controller input.

## Approved Slice 7: read-only pre-game Lobby/Setup context family

Status: `hardware validated`

Approved by the user on 2026-09-17. This slice extends the bounded Thor context bridge to the existing `CLobbyScreen` pre-game setup owner.

### 1. Approved user-visible behavior

- New Game setup shows the following local lower-deck cards: scenario selection (`New game / Select a scenario`), options, random-map options, turn options, extra options, battle-only mode, and the no-active-tab fallback (`New game / Choose a setup panel`).
- Load Game setup shows bounded cards for save selection (`Load game / Select a saved game`), options, turn options, extra options, and the no-active-tab fallback (`Load game / Choose a setup panel`). Unsupported Load Game random-map and battle-only combinations fail closed.
- Campaign-list selection shows `Campaign / Select a campaign`, with no campaign name, description, map, player, save, or other game data exposed.
- Leaving a lobby or temporarily opening an unsupported child clears the card safely; normal parent activation republishes its own existing card. The lower deck remains inert.

### 2. Implementation boundary and responsibilities

- A pure `lib/thor` mapping converts bounded lobby mode and tab enums into stable `LOBBY_*` identifiers. It rejects unknown modes/tabs and invalid combinations.
- `CLobbyScreen` maps its authoritative `screenType` and exact existing tab pointer identity only after `CSelectionBase::toggleTab()` has changed `curTab`; activation republishes the current state and deactivation clears it.
- The shared Thor context store now assigns revisions for all publishers, preventing a lobby update from being rejected after a main-menu revision.
- Android adds exact identifier parity and renders every recognised lobby card from local default resources through the existing inert presentation.
- No lower-screen buttons, Java-to-native API, coordinate/event injection, game/server state mutation, networking, map/player/save transfer, second SDL renderer, or proprietary assets are added.

### 3. Automated acceptance tests

- Native pure-mapping tests cover every approved New Game, Load Game, and campaign-list combination; no-tab fallbacks; unknown mode/tab; invalid campaign tabs; and unsupported Load Game Random Map/Battle-only combinations. Existing main-menu and context-store tests remain covered.
- Java/native parity tests cover all `LOBBY_*` identifiers. The known Android contexts select local resources, while unknown records retain the existing safe fallback behavior.
- Focused host-native tests, Android unit/resource checks, source validation, Markdown validation, and one Linux/JDK 17 ARM64 candidate build passed before hardware testing.

### 4. Focused Thor hardware checklist

1. From Main Menu, verify `Main menu / Choose a game mode`; then open New Game and confirm its existing card.
2. Enter Single Player/New Game scenario selection and confirm `New game / Select a scenario`.
3. Open Options, Random Map, Turn Options, Extra Options, and Battle-only Mode where available; each card must match its approved title/status. Return to scenario selection and confirm immediate restoration.
4. Back to New Game and confirm its existing parent card is restored. Enter Load Game → Single Player and verify save selection, Options, Turn Options, and Extra Options each follow the upper UI and restore correctly.
5. Enter the campaign-list setup path and verify `Campaign / Select a campaign`; back out through the hierarchy without a stale Lobby card.
6. Rapidly exercise `Main → New → Single → Options → Scenario → Random → Scenario → Back → Load → Single → Options → Back → Main`; no deck card may lag or remain stale.
7. While a Lobby card is visible, toggle the lower panel, background/resume once, and touch the lower display. Exactly one latest card must return; lower touch remains inert and upper touchscreen/controller input remains normal.
8. Recheck previously validated Main Menu, New Game, Load Game, Campaign, and Credits cards.

### 5. Important regression risks

- A pointer comparison that accepts an absent or future tab could classify unsupported/mod-added UI instead of failing closed.
- Activation/deactivation and rapid server-driven tab updates could leave stale text if the shared revision stream or parent restoration regresses.
- Android resource/rendering additions must not affect lower-panel focus/inertness, package identity, standard builds, or established cards.

### Hardware validation

Linux/JDK 17 CI run `35193073049` passed the focused native tests (8 tests), complete ARM64 APK build, focused Android unit test, package verification, checksum generation, and artifact upload. The candidate commit was `9a5d3a8ed75c9b4aa3c9ec0c07502b3c1eefe5fa`; package ID is `is.xyz.vcmi.thor`, version `1.8.0` (`1800`), APK SHA-256 is `3f2d573b31f87a82342486ffd303e7a359ec8b25061a26d4eda65016c8c07f56`, and the uploaded artifact ZIP digest is `d7fd7c4e5fec2c9ec800e1e5a473703e0e887bcb94dfc4c2d99410e0a609e60f`. The APK was installed with data preserved and launched on an AYN Thor on 2026-09-17; ADB confirmed model `AYN Thor`, package installation, and a running process. On 2026-09-17, the user explicitly confirmed every Slice 7 hardware check passed, including all New Game, Load Game, Campaign, transition, lifecycle, inertness, and upper-input checks.

## Approved Slice 10: read-only Adventure utility/modal context family

Status: `hardware validated`

### Scope and behaviour

- Add only the stable identifiers `KINGDOM_OVERVIEW`, `QUEST_LOG`, `SCENARIO_EVENT_JOURNAL`, `PUZZLE_MAP`, and `SAVE_GAME` to the shared native/Android contract.
- The lower deck renders bounded Android-localized cards: `Kingdom overview / Review your kingdom`, `Quest log / Review active quests`, `Scenario journal / Review scenario events`, `Puzzle map / Review the Grail map`, and `Save game / Choose a save slot`.
- Native publishes these IDs only from `CKingdomInterface`, `CQuestLog`, `ScenarioEventJournal`, `CPuzzleWindow`, and `CSavingScreen`. Each owner clears to `UNKNOWN` when genuinely deactivated; the normal immediate parent then republishes itself on its existing activation path.
- `CPlayerInterface::showQuestLog()` retains its existing decision: a missing displayable quest opens `ScenarioEventJournal`, which has its own distinct Thor context.
- Save Game remains the existing functional upper-screen window. Its selection, filename, overwrite, callback, pause, and close behavior are untouched.

### Boundaries and tests

- Thor publication is observational only. No WindowHandler stack shortcut, lifecycle optimization, lower-deck input, action request, gameplay data, journal/quest content, puzzle image, save-slot data, or state mutation is introduced.
- Native tests cover all approved in-game mappings, unknown/invalid fallback, unchanged earlier mappings, and increasing revisions across Adventure Map utility transitions including fresh `UNKNOWN` publications.
- Android parity tests include all five identifiers and verify their title/status resource IDs. The existing presentation remains non-focusable, non-clickable, and has no new listener/action path.

### Risks

- The main regression risk is bypassing an established parent restoration lifecycle. These observers deliberately call the appropriate base activation/deactivation before publishing and never manually substitute `ADVENTURE_MAP`.
- Nested standard dialogs can temporarily clear a utility card; the owner or its immediate native parent remains responsible for restoration through the normal stack lifecycle.

### CI candidate

- Candidate branch: `ci/thor-slice10-validation`.
- Exact product commit: `8bd603d6684d107e6f72e48fbb9e04eaa4b38293` (`Add Thor adventure utility contexts`).
- Permanent workflow: GitHub Actions run `35247079222` ([run details](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/35247079222)); preflight and ARM64 candidate both passed.
- Receipt: package `is.xyz.vcmi.thor`, `android-thor-release`, `arm64-v8a`, focused native and Android Thor tests passed, and package verification passed.
- Artifact: `thor-candidate-arm64-35247079222`, containing `thor-candidate-arm64.apk`, `thor-candidate-arm64.apk.sha256`, `thor-validation-receipt.json`, and `thor-ccache-stats.txt`.
- APK SHA-256: `01f577694631b0c6739938c5a5c83382736ea7451915ecc86e4b7dfd5770b05d` (downloaded artifact independently verified locally).

### Focused hardware checklist

1. On Adventure Map, open and close Kingdom Overview; verify its card and a fully visible, interactive Adventure Map afterward.
2. Open Quest Log where quests exist; verify its card and Adventure Map restoration. With no displayable quests, verify the distinct Scenario Journal card and correct parent restoration.
3. Open and close Puzzle Map; verify its card, no residual puzzle graphics, and Adventure Map interaction.
4. Open Save Game; verify its card, cancel, then perform a normal save if practical. Confirm existing save behavior and Adventure Map restoration.
5. Rapidly open/close at least two new windows, toggle the lower panel during one, and background/resume during one. Exactly one latest correct deck card must return.
6. Confirm lower touch remains inert while upper touchscreen and physical controller remain functional. Smoke-test Adventure Map, Hero, Town, a battle, and Battle Result restoration.

### Final validation

- On 2026-09-17, the user reported that every focused manual AYN Thor check passed after installing the CI-verified candidate APK. This includes the five new cards, normal parent restoration, rapid transitions, panel and app lifecycle behavior, lower-panel inertness, upper touchscreen/controller input, and the earlier Adventure Map, Hero, Town, Battle, and Battle Result smoke checks.
- The exact hardware-tested product tree is commit `8bd603d6684d107e6f72e48fbb9e04eaa4b38293`. The separate validation-record commits contain documentation only.

## Approved Slice 11: Adventure Map semantic utility actions

Status: `hardware validated`

### Scope and command contract

- The Adventure Map deck exposes four stable semantic commands only: `OPEN_KINGDOM_OVERVIEW = 1`, `OPEN_QUEST_LOG = 2`, `OPEN_PUZZLE_MAP = 3`, and `OPEN_SAVE_GAME = 4`; `NONE = 0` is never executable.
- Android renders a stable 2x2 command deck with local labels, enabled/disabled treatment, a revision-bound action mask, and accessible deck text. It submits only a snapshot revision plus one semantic ID; it never sends screen coordinates or synthetic input.
- The Java/JNI boundary accepts only a known ID and enqueues a small request. A fixed 16-entry, mutex-protected native queue drops the newest request on overflow and is cleared when the lower presentation pauses.
- `GameEngine::updateFrame()` consumes the queue on `MainGUI`. It rechecks the stable ID, current revision, `ADVENTURE_MAP` context, active Adventure Map owner, allow-list, published enabled mask, and the existing shortcut predicate immediately before execution. Rejected input is a debug-logged no-op; at most one accepted command runs per frame.

### Existing VCMI semantics reused

- `AdventureMapShortcuts` remains the single source of truth for availability and invokes its existing Kingdom Overview, Quest Log/journal fallback, Puzzle Map, and Save Game callbacks. No modal is created by Thor-specific code.
- Normal upper-screen window transitions remain authoritative. Slice 10's concrete utility owners publish their existing contexts after the normal action runs; returning through normal lifecycle restoration returns the deck to Adventure Map.
- Availability is stored with each `ThorContextRecord`. Identical semantic state returns the existing record without a revision, while an availability change creates one new revision and bounded Android update.

### Deliberately out of scope

- Movement, end turn, hero/town selection, transfers, recruitment, construction, market, battle, Main Menu, Load, Quit, direct saving, coordinate injection, synthetic touch, or a second renderer/camera.

### Automated validation and candidate hand-off

- Native tests cover ID mapping, allow-list, fixed-capacity FIFO/overflow, concurrent submissions, and revision-bound action-state no-churn. Android tests cover the explicit Java IDs and masks. The permanent candidate preflight compiles and runs both native Thor test sets; the ARM64 candidate runs the Android Thor unit test.
- Implementation commit and candidate branch SHA: `873faeaedc153f400d39c2677cfe495bf3d07bd9` (`thor: add adventure map semantic utility actions`); the candidate points directly at the product commit, with no validation-only product commit in between.
- Candidate branch: `ci/thor-slice11-validation`.
- GitHub Actions run `35256657759` succeeded: the preflight and full ARM64 candidate build passed. Artifact: `thor-candidate-arm64-35256657759`; artifact ZIP SHA-256: `354302b412dab6d99a0869dd67f02589007006283b2e8e0d73c8ca0d453a31c6`; APK SHA-256: `30adbcff7c4a8082e373abf6f7038378f00e40c012ab8829b8115189a060f4dc`.
- On 2026-09-17, the verified artifact was installed on a physical AYN Thor with existing application data preserved. The user reported that all focused Slice 11 hardware checks passed: the four Adventure Map commands, normal upper/lower context round trips, rapid/stale input safety, lifecycle behavior, and Hero/Town/Battle/Main Menu regression checks. No duplicate modal, delayed replay, stale lower context, crash, or upper-input regression was observed.

### Hardware checklist

1. Install the verified CI artifact; start or load an Adventure Map and confirm the four lower commands and normal upper input.
2. Exercise Kingdom, Quest Log (including normal Scenario Journal fallback), Puzzle Map, and Save Game. For each, confirm its normal upper modal, matching existing lower context, normal close/cancel, and Adventure Map restoration.
3. Test unavailable commands where practical, double taps, rapid mixed taps, taps during transitions, repeated open/close, Home/resume, lower-display detach/reattach, and normal Hero/Town/Battle/Main Menu regression paths.
4. Confirm no duplicate modal, delayed replay, stale lower context, crash, or loss of upper touchscreen/controller behavior.

## Approved Slice 12: Context-aware Adventure Map gameplay controls

Status: `hardware validated`

### Scope and command contract

- The existing Slice 11 IDs remain unchanged: `OPEN_KINGDOM_OVERVIEW = 1`, `OPEN_QUEST_LOG = 2`, `OPEN_PUZZLE_MAP = 3`, and `OPEN_SAVE_GAME = 4`. Slice 12 appends `NEXT_HERO = 5`, `MOVE_HERO = 6`, `TOGGLE_HERO_SLEEP = 7`, and `END_TURN = 8`; `NONE = 0` remains non-executable.
- The Adventure Map allow-list contains exactly these eight semantic commands. Android submits only a rendered revision and one ID through the existing fixed 16-entry queue; it does not send a hero, path, tile, pointer event, or confirmation response.
- Native availability is sourced only from `AdventureMapShortcuts`: `optionHasNextHero()`, `optionHeroCanMove()`, `optionHeroSelected()`, and `optionCanEndTurn()`. The sleep toggle uses the native `ADVENTURE_TOGGLE_SLEEP` action and reports the existing `optionHeroSleeping()` state as a checked/action-state bit so the deck says `Sleep Hero` or `Wake Hero` correctly.

### Implementation boundary and lifecycle safety

- `GameEngine::updateFrame()` remains the sole consumer on `MainGUI`. Before dispatch, it validates a known ID, current revision, `ADVENTURE_MAP` context, current active owner, allow-list membership, native published enablement, then re-runs the normal shortcut predicate through `executeThorAction()`.
- Each action maps to its normal VCMI shortcut: `ADVENTURE_NEXT_HERO`, `ADVENTURE_MOVE_HERO`, `ADVENTURE_TOGGLE_SLEEP`, or `ADVENTURE_END_TURN`. Thus selection, path movement, sleep state, end-turn warnings/confirmation, autosave, and server interaction retain their upstream behavior.
- An accepted command immediately refreshes the bounded state, consumes its action epoch, and clears queued taps. The consumption revision invalidates a rapid second tap even when movement has not yet produced a visible state change; normal context deactivation and Android pause continue to invalidate queued actions. No native owner is retained by Android or the queue.
- `ThorContextRecord` now includes an active-action mask alongside enablement, selected-hero identity, and a consumed-action epoch. Unchanged published state does not churn revisions; availability, sleep state, selected hero, and one-time accepted-command consumption each create one new revision and lower-panel update.

### Lower-screen presentation

- The existing Adventure Map deck is retained and expanded to eight touch targets in two sections: Gameplay (Next Hero, Move Hero, Sleep/Wake Hero, End Turn) and Utilities (Kingdom, Quest Log, Puzzle Map, Save Game). Buttons retain enabled/disabled treatment, local labels, and accessible deck text without taking focus from the upper display.

### Automated validation

- Focused native tests cover stable ID values, all eight allow-listed actions, gameplay action masks, revision/context/availability rejection, active sleep-state revision/no-churn behavior, selected-hero and consumed-action stale rejection, and the pre-existing bounded FIFO/overflow/concurrency queue behavior.
- Focused Android tests verify the explicit native-parity IDs and masks for all eight actions. The permanent Thor workflow remains the candidate gate for the native and Android test runs.

### Regression risks and focused hardware checklist

1. Load or start an Adventure Map with multiple heroes and verify Next Hero matches the ordinary shortcut exactly once, including upper-map selection/camera and lower Move/Sleep state refresh.
2. With and without a same-turn path, verify Move Hero enablement and ordinary movement behavior. Rapid/double taps, a changed selection, a modal, and a paused/detached lower display must not start delayed or duplicate movement.
3. Verify Sleep Hero changes to Wake Hero; wake it again and verify ordinary hero selection behavior. Change heroes and confirm the label always reflects the selected hero.
4. Verify End Turn both with and without the ordinary hero-reminder warning. The usual warning/confirmation must remain on the upper display and no lower queued action may run into the next turn.
5. Recheck all four utility commands, normal modal restoration, rapid context changes, Home/resume, lower-panel detach/reattach, upper touchscreen, and physical controller input.

### Candidate hand-off

- Candidate branch: `ci/thor-slice12-validation`, pointing directly at product commit `221a9f9eba3614665bcce8e84c86868f1d252d20`.
- GitHub Actions run `35263114653` passed its focused native tests, ARM64 APK build, focused Android test, package verification, and artifact upload. Artifact: `thor-candidate-arm64-35263114653`; GitHub artifact ZIP SHA-256: `211d1dd9cf0443ab9f4d60d11188626d267ea30c39f9a9217a27a79c4ffb41da`; APK SHA-256: `f18621aaaf1fbded950112a52f5e1f41f44a5b9900d7ec988447f2940c2609cc`.
- The downloaded receipt independently confirms the same product commit, candidate ref, `is.xyz.vcmi.thor` package, `arm64-v8a` ABI, and passed focused native/Android tests. The completed hardware validation is recorded below.

### Final hardware validation

- On 2026-09-17, the user reported that every focused Slice 12 check passed on the AYN Thor after the checksum-verified candidate APK was installed in place. This includes Next Hero selection/camera refresh, valid and invalid Move Hero behavior, Sleep/Wake state changes, End Turn including its normal reminder/confirmation flow, rapid/double-tap safety, all four Slice 11 utility commands, lifecycle/display changes, and upper touchscreen/controller regression checks.
- The hardware-tested product tree is exactly `221a9f9eba3614665bcce8e84c86868f1d252d20`. The later CI and hardware validation commits contain documentation only.

## Slice 13: selected-hero Adventure information card

Status: `hardware validated`

### Scope and behavior

- The Adventure Map header now shows the selected hero's translated display name and current/maximum movement points. With no selected hero it retains the existing generic `Explore the world` status.
- The native Adventure Map owner produces the visibility-safe snapshot from the local player's existing selection. The payload contains no map position, path, army, enemy, fogged, or server-private data.
- Hero information is refreshed through the existing per-frame Thor state publication, shares the action revision, and does not churn revisions while name, movement, selection, action availability, and action state are unchanged.
- Dynamic text is limited to 128 UTF-8 bytes without splitting a code point. Android supplies the local `Movement` label, renders the snapshot in the existing header, and retains the existing eight semantic controls.

### Boundaries, validation, and risks

- This is the first bounded read-only information-card slice from Milestone 4. It deliberately excludes portraits, attributes, armies, resources, quick selection, map navigation, and new commands.
- Native tests cover payload bounds, UTF-8 truncation, movement revision updates, and unchanged-state suppression. The Android resource test covers the new local format string.
- Hardware validation must check long/localized hero names, selection and movement refresh, no-selection fallback, rapid commands, lifecycle/display recreation, all eight existing commands, and unchanged upper-screen input.
- Remaining risks are header clipping on unusually long translated names, movement values changing during animation more often than expected, and device-only timing across presentation recreation. GitHub Actions Android CI is the authoritative compile gate.

### CI and hardware validation

- GitHub Actions run `35504023315` passed the focused preflight and full ARM64 candidate pipeline: Android package build, focused native and Android Thor tests, package verification, checksum generation, and artifact upload.
- Artifact: `thor-candidate-arm64-35504023315`; package `is.xyz.vcmi.thor`; APK SHA-256 `f2af72c9024ce6fb4c8e70c7775d0fde60cd463a97306b31f85b6f9b60675f24`.
- The validation ref `ci/thor-slice13-rebuild-validation` at `caa05489a30d80cb26e89c5faae8b1499986240d` differs from the Slice 13 product tree only by a CI-comment trigger and contains no product-code changes.
- On 2026-09-20, the user reported every focused Slice 13 hardware check passed on an AYN Thor after the verified artifact was installed in place, preserving app data.
- The promoted hardware-tested product tree is `f12865c7fd4dd9208d14c928402702fffcc719bc` (`thor: add selected hero information card`).

## Slice 14: Hero Window information dashboard

Status: `hardware validated`

### Scope and information boundary

- When a normal `CHeroWindow` is the active upper-screen owner, the lower deck renders a read-only dashboard for that exact window's `curHero`: translated name; level and translated class; Attack and Defense; Spell Power and Knowledge; current/max mana; and current/next-level experience.
- The native source of truth is only the `CGHeroInstance * curHero` already displayed by `CHeroWindow`. It reuses the same translated name/class, primary-skill accessors, mana limit, experience, and `CHeroHandler::reqExp()` next-level calculation shown by the upper Hero Window. It performs no global hero lookup and broadens no visibility.
- This slice excludes commands and all lower-display controls, army contents, artifacts, secondary skills, specialty/biography text, morale/luck, map position, resources, enemy/fogged information, quick hero switching, Town/Battle/Hero Meeting cards, and proprietary Heroes III imagery.

### Native payload and lifecycle

- `ThorContextRecord` now carries four generic bounded detail lines for this and later information cards. Context title, status, and every detail line are UTF-8-safe bounded to 128 bytes through `thorBoundedText()`; `UNKNOWN` explicitly clears detail lines.
- Semantic comparison includes detail lines. An unchanged Hero snapshot does not advance the revision; one rendered Hero-information change advances it once. Replacing one Hero snapshot with another and clearing to `UNKNOWN` both receive new revisions, without retaining stale Hero values.
- `CHeroWindow::activate()` publishes its complete snapshot after the normal base activation. `updateArtifacts()` refreshes only when the window is already active, so constructor-time setup cannot expose `HERO_WINDOW`. `deactivate()` retains the established `UNKNOWN` invalidation. Normal `WindowHandler` ownership and hero-switcher close/recreate behavior are unchanged.

### Android responsibility

- The existing atomic context publication path now carries all four detail lines through JNI, `NativeMethods`, `VcmiSDLActivity`, `ThorSecondScreenController`, and `ThorSecondScreenPresentation`.
- The controller caches the complete latest snapshot, including detail lines, so a recreated lower `Presentation` restores the Hero card without another native publication.
- `HERO_WINDOW` has a dedicated parchment/stone drawing treatment that fitted-renders the Hero label, name, level/class, primary-skill rows, and mana/experience row on the 1080 x 1240 reference layout. It adds no hitboxes and does not submit Thor actions. Adventure Map rendering, all eight existing commands, state, and touch behavior remain unchanged.

### Automated validation

- Focused native Thor tests cover detail-line no-churn, single-line revision changes, replacement snapshots, `UNKNOWN` clearing, every-line bounds, and UTF-8 truncation. Existing context and action tests remain in the same focused suite.
- Focused Android tests cover the fixed four-line model/resource contract; the permanent Thor CI compiles the extended Java/JNI publication path and runs the focused Android test target.

### Required AYN Thor hardware checklist

1. Start/load an Adventure Map and confirm Slice 13 still shows selected hero name/movement and all eight Adventure commands still work.
2. Open a Hero Window and verify the lower dashboard matches the upper Hero Window for hero name, level/class, four primary skills, mana, and experience.
3. Test at least two substantially different heroes and verify no stale values survive hero switching.
4. Rapidly switch between several heroes using the normal upper-screen hero list.
5. Verify a long/localized hero name and class fit without overlap or unreadable clipping where a suitable save/language is available.
6. Open a supported child such as Quest Log and verify its existing Thor context appears; closing it must restore the exact Hero dashboard.
7. Open an unsupported Hero child/modal where applicable and verify the deck fails closed rather than leaving stale Hero information; closing it must restore the Hero dashboard.
8. Toggle/recreate the lower display or pause/resume while a Hero Window is active and verify the latest complete Hero card returns.
9. Verify lower-screen touches in Hero Window perform no gameplay action and do not focus/control the upper display.
10. Verify upper touchscreen and physical controller behavior remain unchanged.
11. Return to Adventure Map and exercise all eight existing lower-screen Adventure commands, including rapid/double-tap stale-input checks.
12. Confirm no crash, stale card, revision churn symptom, duplicate window, delayed action, or lifecycle regression.

### Regression risks and CI procedure

- Check Hero detail text in long/localized languages, lifecycle restore after child/modal windows, Hero switcher replacement, display recreation cache restore, and lower-display inertness. The principal regressions to guard are stale details, duplicate revisions, clipped text, JNI signature drift, and any change to established upper-window or Adventure input behavior.
- Historical candidate procedure (superseded): the original Slice 14 record used `ci/thor-slice14-validation` for its CI receipt. Future candidates must follow the permanent `ci/thor-candidate-validation` procedure in `docs/AYN_THOR_BUILD_PLAYBOOK.md` instead.

### Final validation and next handover

- GitHub Actions run `35519819523` passed `Thor preflight` and `Thor ARM64 candidate` for `e60e7e1051d08c5fae07be207182c3f175047429`. The focused native and Android Thor tests passed; the candidate package was verified as `is.xyz.vcmi.thor`.
- Candidate artifact: `thor-candidate-arm64-35519819523`; artifact ZIP SHA-256 `52888aa096054de6f4d57df3ce9d0533ab3459e60a06136038070452531f812f`; APK SHA-256 `4e8158af4543e74922458608460738be331d3b726fed0ac880f202c9243a8cac`.
- The artifact checksum and embedded validation receipt were verified before installation. The APK was installed in place on the AYN Thor, preserving Thor package data, and launched successfully.
- On 2026-09-20, the user reported that all twelve Slice 14 hardware checks passed. Slice 14 is therefore hardware validated; the exact tested product tree is `e60e7e1051d08c5fae07be207182c3f175047429` (`thor: add hero window information dashboard`).
- Future slices must retain the generic bounded detail-line contract, no-churn revisions, authoritative Hero Window lifecycle, inert `HERO_WINDOW` lower display, Slice 13 Adventure snapshot, and all eight Adventure commands. The then-current requirement for a separately approved scope is historical; new work follows the selection and escalation rules in `AGENTS.md` and still requires a validation record.

## Slice 15: Town Window live information dashboard

Status: `hardware validated`

### Behavior, scope, and information boundary

- When `CCastleInterface` is the active upper-screen owner, the lower deck displays the exact visible `CGTownInstance`: translated town name and faction, daily gold income, buildings constructed this turn versus the configured cap, visiting hero, and garrison hero.
- The sole native source is `CCastleInterface::town`. The snapshot uses only the Town interface's existing translated name/faction, `dailyIncome()[EGameResID::GOLD]`, `built`, the configured `TOWNS_BUILDINGS_PER_TURN_CAP`, and visiting/garrison hero display names. It performs no global town lookup and exposes no army, resources, buildings list, spells, market, map, or fogged/enemy information.
- The lower Town card remains completely read-only and inert. It adds no action IDs, buttons, gestures, hitboxes, coordinate injection, focus changes, building/recruitment actions, hero switching, or army manipulation. Only `ADVENTURE_MAP` accepts lower-display action touches; its existing eight actions and masks are unchanged.

### Native responsibility and lifecycle

- `CCastleInterface::activate()` keeps its early return and base activation, then publishes a complete `TOWN_WINDOW` record. The record reuses the four generic bounded details: income; `built / cap`; visiting hero name or empty; and garrison hero name or empty. It sends the JNI snapshot only when the semantic revision changes.
- `updateGarrisons()` republishes after the normal Town UI update only while the Town window is active, so visiting/garrison changes refresh without artificial traffic. Building construction/removal retains its deactivate, update/recreate, activate lifecycle; the final activation naturally supplies the fresh dashboard. Town switching remains normal close-and-create ownership behavior, so the old context invalidates and the replacement publishes a full independent snapshot.
- The confirmed `ChangeTownName` client callback refreshes the active matching Town interface after game state has applied the new name; it updates the normal name widget and, when active, republishes the snapshot. No polling and no editable widget text is used as a data source.
- `deactivate()` retains `UNKNOWN` invalidation and does not guess or manually publish a parent. `UNKNOWN` clears all details through the existing context store.

### Android responsibility

- `TOWN_WINDOW` consumes the native title and status when present, retaining existing Town resources only as fail-safe fallbacks. A dedicated parchment/stone Town renderer presents the Town label, fitted name/faction header, and all four fields simultaneously in a fitted two-by-two layout.
- Android resources provide the static labels Income, Buildings this turn, Visiting hero, Garrison hero, and None. The command-deck content description now includes the complete Town snapshot with localized labels and empty-hero fallback. Presentation-cache restoration continues to use the existing complete context snapshot.

### Automated validation

- Focused native Thor tests cover all four Town details, unchanged-snapshot no-churn, exactly one revision for individual income/build/visiting/garrison changes, replacement without stale details, `UNKNOWN` detail clearing, and UTF-8-safe bounds for long Town fields.
- Focused Android tests confirm the existing fixed four-line contract, required Town resources, and the unchanged Adventure action identifier/mask contract. The permanent Thor CI remains the authoritative Android/native integration and ARM64 package gate.

### Required AYN Thor hardware checklist

1. Start/load an Adventure Map and confirm the Slice 13 hero header and all eight Adventure commands still work.
2. Open a Town and verify the lower display shows the exact upper-screen town name and faction.
3. Verify displayed daily gold income against the Town interface.
4. Verify `Buildings this turn` against the current Town state/configured limit.
5. Construct a building where practical and verify the Town dashboard returns with updated income and/or build-count information without stale data.
6. Test visiting/garrison hero state. Where the save permits, verify empty, visiting-hero, and garrison-hero states and confirm the correct translated hero names/fallbacks.
7. Switch between at least two substantially different towns using the normal upper-screen town navigation and verify name, faction, income, build progress, and hero occupancy never leak from the previous town.
8. From Town, open a Hero Window. Confirm the Slice 14 Hero dashboard appears. Close it and verify the exact Town dashboard is restored.
9. Open at least one Town child/modal, such as Town Hall, Fort/recruitment, Marketplace, Tavern, or another available child. Unsupported children must fail closed rather than leaving stale Town data. Closing the child must restore the exact current Town dashboard.
10. Toggle/recreate the lower display and pause/resume while Town is active. The complete latest Town snapshot must return from the Android controller cache.
11. Touch multiple areas of the lower Town dashboard and confirm absolutely no gameplay action occurs and upper-screen focus remains unaffected.
12. Exercise upper touchscreen and physical controller Town interaction and confirm behavior is unchanged.
13. Return to Adventure Map and exercise all eight existing lower-screen commands, including rapid/double-tap stale-input checks.
14. Confirm there is no crash, stale Town card, duplicate presentation, revision-churn symptom, delayed command, residual modal frame, or lifecycle regression.

### Regression risks and CI procedure

- Hardware validation must watch for long/localized field fitting, stale values after Town/hero changes, lifecycle restoration after child/modal windows, display recreation cache restoration, lower-screen inertness, and unchanged upper touchscreen/controller behavior. Preserve Slice 13 Adventure information and commands plus Slice 14 Hero behavior.
- Historical candidate procedure (superseded): the original Slice 15 record used `ci/thor-slice15-validation` for its CI receipt. Future candidates must follow the permanent `ci/thor-candidate-validation` procedure in `docs/AYN_THOR_BUILD_PLAYBOOK.md` instead.

### Final validation and next handover

- GitHub Actions run `35528064000` passed `Thor preflight` and `Thor ARM64 candidate` for `df97a1899dd9deb300a3b6b5fe21803e1e4bfcec`. The focused native and Android Thor tests passed; the candidate package was verified as `is.xyz.vcmi.thor`.
- Candidate artifact: `thor-candidate-arm64-35528064000`; artifact ZIP SHA-256 `29dc8ad80cb7fa95386eef30baa4e5c3ca9b8c3c625b30e0639474885d95d0e3`; APK SHA-256 `c3491ee34b11f962fd4700031d450195120003c11d0cc3123042785b1419be12`.
- The artifact checksum and embedded validation receipt were verified before installation. The APK was installed in place on the AYN Thor, preserving Thor package data, and launched successfully.
- On 2026-09-20, the user reported that all fourteen Slice 15 hardware checks passed. Slice 15 is therefore hardware validated; the exact tested product tree is `df97a1899dd9deb300a3b6b5fe21803e1e4bfcec` (`Candidate Thor Slice 15 build`).
- Future slices must retain the generic bounded detail-line contract, no-churn revisions, exact Town Window ownership and visibility boundary, inert `TOWN_WINDOW` lower display, Slice 13 Adventure snapshot and commands, and Slice 14 Hero dashboard behavior. The then-current separate-approval requirement is historical; new work follows `AGENTS.md` and still requires a validation record.

## Slice 16: Context-aware Battle command deck

Status: `hardware validated`

### User-visible behavior and action contract

- The lower display offers exactly **Wait** and **Defend** when the exact active upper owner is the ordinary `BattleWindow`. The controls use the native enabled mask and are disabled whenever the corresponding battle operation is not currently valid.
- During an active tactics phase owned by the same `BattleWindow`, the deck instead offers exactly **Next Unit** and **Start Battle**. Start Battle invokes VCMI's existing end-tactics operation.
- `BATTLE_RESULT`, battle children/modals, menus, dashboards, and unknown contexts remain inert. Existing Adventure Map presentation retains the unchanged eight-control layout and permanent IDs 1 through 8.
- New stable action IDs are `BATTLE_WAIT = 9`, `BATTLE_DEFEND = 10`, `BATTLE_TACTICS_NEXT = 11`, and `BATTLE_TACTICS_END = 12`; `NONE = 0` remains non-executable. The 32-bit action mask remains sufficient.

### Implementation boundary and native responsibility

- The existing single revision-bound native queue now allow-lists actions by exact context: Adventure Map permits 1–8, Battle permits 9–10, Battle Tactics permits 11–12, and all other contexts permit nothing.
- `BattleWindow` remains the sole battle command authority. It publishes Battle/Tactics state only while it is the exact active top window, derives masks from the same current stack, tactics, UI-block, opening, waited, and spell-targeting semantics used by the upper battle UI, and invokes its existing Wait, Defend, Tactics Next, and Tactics End paths. No synthetic input, coordinate path, separate battle rules engine, or direct state/network mutation is added.
- Publication is refreshed at battle activation/deactivation, tactics transitions, active-stack changes through `blockUI`, UI block/unblock, spell-target entry/cancel, and accepted-command consumption. Normal deactivation still publishes `UNKNOWN`; Battle Result retains its complete native lifecycle and never receives action availability.
- `ThorContextRecord` carries a native-only signed 64-bit `actionSubjectId`, populated from the stable VCMI stack `unitId()` only in Battle/Tactics contexts. It is part of semantic equality, so an active-stack change always creates a revision even when the mask is identical. Unknown/non-battle contexts clear it; Adventure's `selectedHeroId` remains unchanged.
- Before execution, the GUI thread rechecks the request revision/context/mask, resolves the live `CPlayerInterface::battleInt`/`BattleWindow`, requires it to still be the exact active top owner, republishes current state, and rechecks the native predicate immediately before calling the existing semantic operation. Accepted commands increment the existing action epoch, publish an immediate zero-mask stale boundary, clear queued input, and execute at most one command per frame.

### Android responsibility

- Android retains the existing Adventure layout unchanged. It renders two large context-specific controls for Battle or Battle Tactics only, uses native enabled bits for appearance and submission, and performs explicit matching hit tests. Disabled controls do not submit.
- Local resources provide Wait, Defend, Next Unit, and Start Battle labels. The command-deck content description includes the relevant Battle controls. The presentation remains not focusable and does not take upper-display input.

### Automated acceptance coverage

- Focused native tests preserve IDs 1–8, verify IDs 9–12 and their masks, reject unknown IDs, test exact allow-lists for Adventure/Battle/Tactics and inert Battle Result, reject disabled/stale/wrong-context requests, verify action-subject revision changes without churn, verify non-battle subject clearing, and verify accepted-command epoch invalidation. Existing bounded FIFO/concurrency queue tests remain in the suite.
- Focused Android tests verify IDs/masks 0–12, distinct Battle masks, and Battle command resources while retaining the Adventure, Hero, and Town contract tests. The permanent Thor CI runs the focused native suite and Android `ThorContextIdsTest` before the ARM64 candidate package.

### Required AYN Thor hardware checklist

1. Start an ordinary battle and verify the lower deck shows exactly Wait and Defend.
2. On a valid active stack, tap Wait once. Confirm ordinary VCMI Wait behavior and that no rapid second tap acts on the next stack.
3. On another active stack, tap Defend once and confirm ordinary Defend behavior.
4. Exercise a stack that has already waited and verify Wait is disabled/unavailable as appropriate.
5. During enemy movement/animations or another blocked state, verify lower actions cannot create a delayed command.
6. With a hero that has a tactics phase, verify the deck switches to Next Unit and Start Battle.
7. Use Next Unit repeatedly and confirm normal tactics selection/cycling with no duplicate movement/action.
8. Use Start Battle and confirm normal transition from tactics into battle and the deck changes to Wait/Defend.
9. Exercise rapid/double taps while the active stack changes; no command may leak to the next stack.
10. Open/close any reachable battle child/modal and verify safe fallback/restoration.
11. Finish a battle, reach Battle Result, confirm it is inert, dismiss it, and verify Adventure Map is visible and interactive with no residual battle frame.
12. Toggle the lower panel off/on and background/resume during battle; restore exactly one correct deck.
13. Verify upper touchscreen and physical controller battle input still works.
14. After returning to Adventure Map, recheck representative Slice 12 commands and verify Hero/Town dashboards still work.
15. Confirm no crash, duplicate presentation, stale command, revision churn symptom, delayed action, or lifecycle regression.

### Regression risks and candidate procedure

- Main risks remain a stale active-stack command, release of a battle child/modal that skips the normal owner lifecycle, Battle Result restoration, blocked/spell-targeted action availability, and any regression to upper touchscreen/controller or the existing Adventure/Hero/Town deck behavior. The completed validation found and corrected a post-opening publication gap: Battle/Tactics controls must be republished after `battleOpeningDelayActive` clears.
- Candidate `f4df29a2eaa0b64a42faae5ceac3d56e1549d270` on `ci/thor-slice16-validation` passed the permanent `Thor CI` in run `35577409407`: `Thor preflight` and `Thor ARM64 candidate`, including focused native and Android tests and package verification. The verified artifact was `thor-candidate-arm64-35577409407`; its receipt records package `is.xyz.vcmi.thor` and APK SHA-256 `d1ca061bd346e9022801d78fd0ef69cb70da3b1c902662868670b4a20acc65f3`.

### Final hardware validation and next-slice handover

- The CI-built candidate was checksum-verified, installed over the existing Thor package, and launched on an AYN Thor.
- The user reported the complete Slice 16 checklist passed: ordinary Wait/Defend, disabled/blocking states, tactics Next Unit/Start Battle after the opening refresh, rapid stack-change protection, child/modal fallback, Battle Result dismissal/restoration, panel and resume behavior, upper touchscreen/controller input, and Adventure/Hero/Town regressions.
- Slice 16 is hardware validated. Retain its exact context allow-list, action IDs 0–12, action-subject revision boundary, native owner/top-window checks, one-shot action epoch, Battle Result lifecycle, and Adventure/Hero/Town behavior in the next approved slice.
- Historical promotion note (superseded): this Slice 16 candidate has now been collected into `ayn-thor-dual-screen` through the Slice 19 consolidation.

## Slice 17: Live Battle information dashboard

Status: `hardware validated`

### User-visible behavior and information boundary

- With the exact active top owner `BattleWindow`, the lower display now combines the Slice 16 controls with a read-only active-unit dashboard: Battle identity, round, translated active-creature name, count, effective Attack, effective Defense, and current top-creature HP / maximum HP.
- In tactics, the same dashboard shows the selected tactics stack and retains exactly Next Unit and Start Battle. Normal Battle retains exactly Wait and Defend. Battle Result and every non-Battle owner remain inert and cannot retain an active-unit snapshot.
- The command source is the active stack already owned by `BattleInterface::stacksController`. When it is absent during a normal opponent turn, the read-only dashboard uses only `battleActiveUnit()`, the battle callback's exact current active unit. This slice adds no army list, turn queue, target, hidden/fogged state, range, spell list/effects, hero data, prediction, quick selection, creature art, or battle action.

### Native responsibilities and refresh/invalidation rules

- `BattleWindow::updateThorActionState()` clears title, status, and all four detail slots before rebuilding its atomic Battle/Tactics record. It uses `CStack::getName()`, count, the same effective `getAttack()`/`getDefense()` values as `StackInfoBasicPanel`, and that panel's top-creature remaining-health formula. Normal Battle status is the numeric round; Tactics leaves it empty for Android's local identity.
- The existing bounded UTF-8 `ThorContextRecord.details` transport is reused: Count, Attack, Defense, HP. `actionSubjectId` remains the active stack's stable unit ID or invalid. Equality therefore advances once for every display change or stack identity change, but does not churn for an identical snapshot.
- Battle refresh follows state changes after the normal UI update: activation/opening completion, tactics start/end, UI block/unblock, spell-target entry/cancel, accepted-action invalidation, active-stack activation/reset/add/removal, attacks/effects, round changes, direct command handoff, autofight handoff, tactics end, and battle finish. Publication still fails closed unless this is the exact active top owner; it does not change WindowHandler lifecycle.
- A missing active stack clears title/details and action subject immediately. `UNKNOWN` already clears details, and the existing Battle Result publication starts from a fresh inert record. Slice 16 action IDs 0–12, masks, ownership resolution, revision validation, one-shot epoch, zero-mask accepted-action boundary, and upper-input independence are unchanged.

### Android responsibilities

- `ThorSecondScreenPresentation` now has a dedicated Battle layout on the 1080 x 1240 reference panel: identity/status, fitted unit name, a compact two-by-two Count/Attack/Defense/HP grid, and two large context-specific controls. Hero, Town, and Adventure layouts are unchanged.
- Android resources own the labels, round format, no-active-unit, and unavailable fallbacks. Empty native values never render as `null`, raw IDs, or stale text. Fitted text is used for long translated creature names.
- Only the two rendered action rectangles are actionable. Unit information, headings, round, stats, and empty dashboard space resolve to no action; disabled buttons do not submit. The accessibility description now includes the unit information and the applicable Battle or tactics controls.

### Automated validation

- Focused native coverage now checks bounded Battle details, unchanged-state suppression, one revision each for Count/Attack/Defense/HP/round/subject changes, missing-stack clearing, `UNKNOWN` clearing, and clean Battle-to-Tactics transition. Existing action ID/mask, stale/wrong-context/disabled-action, and accepted-action invalidation tests remain in the same suite.
- Focused Android coverage preserves all IDs and masks 0–12 and verifies the fixed four-detail contract, dashboard labels/fallbacks, and the distinct normal-Battle versus tactics command masks. Existing Adventure, Hero, and Town resource contracts remain covered.

### Required AYN Thor hardware checklist

1. Start a normal battle; verify heading, round, active creature, Count, Attack, Defense, and HP against the upper Battle UI.
2. Move through friendly stacks and observe an enemy stack; each switch must be immediate and expose only the active stack.
3. Damage an active stack where practical; confirm Count/HP refresh, then advance a round and confirm the displayed round changes.
4. Tap Wait, then Defend, once each; verify normal behavior, the already-waited disabled state, immediate stale-action protection, and no rapid/double-tap command leak.
5. Enter tactics; verify selected-stack information plus exactly Next Unit/Start Battle. Cycle Next Unit, then Start Battle, and confirm both upper selection and lower deck convert correctly.
6. During opening, animations, blocked UI, spell targeting, enemy activity, and rapid stack changes, verify no delayed lower command executes.
7. Open/close a reachable Battle child/modal; it must fail closed while covered and restore the exact current dashboard afterward.
8. Finish a battle; Battle Result must be inert and have no stale unit frame. Dismiss it and verify Adventure Map is interactive with no residual battle frame.
9. Toggle the lower panel, then background/resume during battle; exactly one complete current dashboard must restore.
10. Verify upper touchscreen/controller input is unchanged, then recheck representative Adventure commands and Hero/Town dashboards.
11. Confirm no crash, duplicate presentation, stale creature, stale command, revision churn, delayed action, focus change, or lifecycle regression.

### Regression risks and candidate procedure

- Primary risks are stale snapshots during an active-stack handoff, effects changing current values, animation/spell blocking, Battle Result lifecycle restoration, long localized names, and regression to the validated Slice 16 command safety or Adventure/Hero/Town cards.
- Historical candidate procedure (superseded): the original Slice 17 record used `ci/thor-slice17-validation` for its CI receipt. Future candidates must follow the permanent `ci/thor-candidate-validation` procedure in `docs/AYN_THOR_BUILD_PLAYBOOK.md` instead.

### Opponent-turn correction

- Hardware testing found that opponent turns showed `No active unit` even though the upper Battle view was animating the current enemy unit. The local `BattleStacksController::activeStack` is cleared during action handoff and is not populated for opponent input.
- The dashboard now falls back to the battle callback's exact `battleActiveUnit()` when the local controller has no active stack in normal Battle. This is the authoritative current unit, not an army lookup or a future queue entry. Only this one unit supplies the read-only fields; command availability still comes solely from the local controller and native block/target checks. Invalid or dead units produce the local no-active fallback.
- The user confirmed the correction on the checksum-verified CI-built candidate: opponent turns retain the current enemy name/count/Attack/Defense/HP, its read-only data refreshes correctly, controls remain disabled, and the following local turn restores its own dashboard and actions. All remaining focused Slice 17 checks also passed.

### Final hardware validation and next-slice handover

- CI run `35586360399` passed for product candidate `d4c9193be2d99233c00e2b4054d0484e0c67bf99`. Its validated receipt records `is.xyz.vcmi.thor`, ARM64 artifact `thor-candidate-arm64-35586360399`, and APK SHA-256 `29051c550f49ff86e823e2d990d47f01a1346526e6c5ea8a1500934bb3bb8148`.
- The exact APK was checksum-verified, installed in place, and launched on an AYN Thor. The user reported the complete Slice 17 hardware checklist passed, including friendly and enemy active-unit data, opponent-turn read-only updates with disabled controls, Count/HP/round refresh, Wait/Defend safety, tactics, child/modal restoration, Battle Result cleanup, lifecycle, and upper-input regressions.
- Slice 17 is hardware validated. Future slices must preserve the distinction between the local controller stack, which alone determines lower-screen command availability, and `battleActiveUnit()`, which may supply only the exact current read-only opponent dashboard during normal Battle. Preserve the bounded four-detail payload, no-global-lookup boundary, action IDs 0–12, revision/epoch safety, exact top-owner checks, and native Battle lifecycle.
- Historical promotion note (superseded): this Slice 17 candidate has now been collected into `ayn-thor-dual-screen` through the Slice 19 consolidation.

## Slice 20 — Hero Meeting Army Deck

- Status: `hardware validated` on candidate `24a061c915977684299250ccd20b7668ab041901` and promoted with the same product/build tree.
- The lower Hero Meeting deck publishes only two hero identities/names, their fixed seven-slot army snapshots, and local-control state. Each slot retains its native army ID plus slot index; empty slots remain addressable and visible. Creature art, artifacts, bonuses, coordinates, and game-state mutation remain out of scope.
- Stack transfers and whole-army commands use revision-bound semantic actions 15–19, are revalidated on MainGUI against the exact active exchange window and published identities, and use the existing callback/controller paths. A consumed lower action invalidates its rendered action epoch until the ordinary garrison refresh publishes a new snapshot.
- A tap on an occupied slot submits action 15 with only its source key. Native `CExchangeController::moveStack` chooses the destination using the existing quick-transfer rules. Duplicate taps are suppressed while an action is pending; Android does not synthesize upper-screen input.

## Slice 21 — Precise Hero Meeting drag-and-drop army transfer

- Status: `hardware validated` on candidate `24a061c915977684299250ccd20b7668ab041901` and promoted with the same product/build tree. Candidate `0bd4fc0e4ee130f3d491b0c6ceac4b6ebbf4abde` passed the earlier full hardware checklist, but its two-tap action 15 did not match the approved Slice 20 source-only quick-transfer contract. The later candidate restored that contract and passed the focused device retest recorded below.
- Drag starts only from an occupied row, uses Android's configured touch slop, and submits one revision-bound exact-slot transfer on a valid opposite-army drop. Same-side, outside-row, cancelled, stale, hidden, and recreated interactions submit no action. The fourteen-slot native snapshot remains the sole gameplay-facing publication.
- Native action 16 encodes source and destination keys as `sourceKey * 14 + destinationKey`, with keys 0–6 for the left army and 7–13 for the right. Named encode/decode helpers reject malformed and same-side pairs. Native execution rechecks the active top exchange window, current snapshot, ownership, endpoints, transfer legality, and last-stack rule before consuming the action epoch and using existing callback operations.
- Action 15 retains its numeric ID and source-only quick-transfer semantics; action 16 remains the exact-slot drag action. Native quick transfer chooses the destination through `CExchangeController::moveStack`; Android submits only the source key.
- Existing whole-army action values move to 17–19 to free action 16; their controls and callback paths remain unchanged.
- Candidate `a7c7a2b573591b59d03b71961ef2da9232f539da` passed CI run `36042932091`, but device testing found that a `Move all` request with no remaining legal stack change could leave every lower action disabled. The native action mask now disables a whole-army direction when it cannot move a stack, and a rejected exact-slot request restores a fresh action revision.
- On 2026-09-24, corrected candidate `0bd4fc0e4ee130f3d491b0c6ceac4b6ebbf4abde` passed Thor CI run `36046034743` with focused native and Android tests and package verification. The artifact ZIP SHA-256 was `0d8dfb2231f432b56fda5e6d97f4d9754ff91779a03e900355b739ba8a1b77d4`; the APK SHA-256 was `42e317c9b99743be57a51720cdd59b629297197bdabb587bceada03885881741`. The checksum-verified APK was installed and launched on an AYN Thor. The user reported that the full Slice 21 hardware checklist, including the corrected `Move all` and rejected-drop paths, passed. This intermediate candidate was not promoted.
- On 2026-09-24, source-only correction candidate `24a061c915977684299250ccd20b7668ab041901` passed Thor CI run `36048661976`, including focused native and Android tests and package verification. The GitHub artifact ZIP and independently downloaded ZIP both had SHA-256 `f87e45e01d99156b1deb072066c09006a29fa5ec3223ee92633ec92e327ffb22`; the receipt and independently hashed APK both had SHA-256 `112ffc5c94eace5c65990cb02f04dbe9ac1f067428d9247ef1a3fe12c9c4f658`. The receipt identified the same commit, `ci/thor-candidate-validation`, package `is.xyz.vcmi.thor`, and `arm64-v8a`. The APK was installed in place and launched on AYN Thor serial `42d0284`. The user reported that the requested focused retest passed: one-tap transfers in both directions, matching-creature quick merge, and exact-slot drag. The same product/build tree was promoted after that confirmation.

### Required AYN Thor hardware checklist

1. Open a Hero Meeting between two locally owned heroes with several different creatures and at least one empty slot on each side.
2. Verify both hero names and all 14 fixed slots match the upper Hero Meeting exactly.
3. Verify creature names/counts update correctly and empty slots remain visibly fixed.
4. Tap one occupied stack; verify one native quick transfer occurs and upper selection/focus remains untouched.
5. Tap a stack whose destination has a matching creature; verify the native quick-transfer merge and counts on both screens.
6. Tap a stack whose destination has a free slot; verify native quick-transfer placement on both screens.
7. Verify an empty row tap performs no transfer and rapid repeat taps cannot duplicate a stale action.
8. Drag onto a matching creature to verify an exact-slot merge on both screens.
9. Drag onto a different creature to verify an exact-slot swap on both screens.
10. Exercise the final-required-stack case and verify the source hero is never illegally left without a required army stack.
11. Test `Move all →`.
12. Test `← Move all`.
13. Test `Swap armies`.
14. Rapidly tap two sources; verify at most one stale-revision operation executes.
15. Change the upper army during a lower gesture; verify the old gesture becomes inert after the newer revision.
16. Open a Hero/Quest/other child window from Hero Meeting and close it; verify normal parent restoration, no residual lower hit regions, and no stale Hero Meeting command.
17. Background/resume and lower-panel off/on; verify one current deck, no duplicate presentation, and no stale gesture.
18. Verify controller, keyboard, and upper touchscreen Hero Meeting behavior remain unchanged.
19. Recheck Adventure Actions/Heroes/Towns, Hero dashboard, Town dashboard, Battle dashboard/commands, and normal return to Adventure.
20. Check for crashes, wrong-army transfer, count corruption, duplicate commands, revision loops, lower-screen focus theft, or stale touch regions.
21. Drag left→right and right→left to chosen empty slots; verify the exact destinations on both screens.
22. Drag onto the chosen same-creature and different-creature destinations; verify native merge and swap results.
23. Move less than touch slop and confirm the ordinary tap behavior; test the final-stack rule against the upper garrison.
24. Cancel drags between rows, on the source side, by leaving Hero Meeting, by toggling the lower display, and through background/resume; verify no delayed transfer or stale highlight.
25. Perform rapid successive gestures; verify stale requests cannot execute twice. Recheck upper quick-transfer arrows, keyboard modifiers, artifacts, controller/mouse focus, Hero Meeting and Battle Result restoration, and display recreation.

### Next-slice handover (historical; superseded by Slice 25)

- Preserve the tested action contract: IDs 0–15 keep their existing meanings; action 15 carries one occupied source key and calls native quick transfer. Action 16 carries a bounded opposite-army source/destination pair for exact-slot drag. Whole-army actions remain 17–19.
- The lower display supplies touch intent only. Native Hero Meeting ownership, published slot identities, current army contents, destination choice, merge/swap, and final-required-stack checks remain authoritative at execution time.
- A legal-looking action may be a no-op with no garrison callback. Keep whole-army availability tied to a possible change and restore a fresh action revision after native rejection; otherwise the lower controls can remain grey. Keep one-shot revision consumption for accepted requests.
- Keep gesture state scoped to the rendered revision and presentation. A short tap uses the pressed source key; an exact drag needs an opposite-army destination. Cancel on pointer changes, `ACTION_CANCEL`, context changes, modal replacement, panel toggles, and resume before any queued action can replay.
- The exact hardware-tested product/build tree is `24a061c915977684299250ccd20b7668ab041901`. Later documentation and promotion commits do not change that tree. The promotion merge retains the published Slice 20 history as a parent while taking the tested candidate's product files.

## Slice 22 — Exact Hero Meeting long-press stack splitting

- Status: `hardware validated` on candidate `bff5550956b1297b66f132d94ac8d495342a5623` and promoted with the same product/build tree.
- Candidate `bff5550956b1297b66f132d94ac8d495342a5623` passed Thor CI run `36122109291` (#57), including focused native and Android tests, ARM64 packaging, and package verification. Artifact `thor-candidate-arm64-36122109291` has GitHub ZIP SHA-256 `01be7af1d7e834bf8a1e593fd48f225a9700225259390e4b2ebc944cc043b20f`; the receipt and independently hashed APK SHA-256 is `e224cb8806a0e2dfa6701eeb7cfac3df04243ccdc9e88d6bfd49fb6eb7ef8e69`. The receipt identifies package `is.xyz.vcmi.thor`, version `1.8.0`, version code `1800`, and ABI `arm64-v8a`. The verified APK was installed with app data preserved and launched on an AYN Thor on 2026-09-25. The user confirmed that all required Slice 22 hardware checks passed.
- A stationary Android-system-timeout long press on a locally controlled occupied stack of at least two creatures enters revision-scoped local split mode without issuing a native request. Movement beyond touch slop first retains Slice 21 exact drag, while release before the timeout retains action 15 quick transfer. Pointer changes, cancellation, context/revision replacement, presentation loss, display/lifecycle transitions, and leaving Hero Meeting clear the pending gesture and split editor.
- Split mode highlights the source, accepts an empty or same-creature destination on either army (including the same army), and rejects the source or a different creature. Its lower-only editor defaults to half the source count and provides bounded `−10`, `−1`, `+1`, `+10`, `Cancel`, and `Split` controls. The submitted value is creatures moved and is clamped to `1..source count - 1`.
- Stable action 20 uses mask `524288` and a dedicated bounded request containing revision, source army/slot, destination army/slot, and amount. Actions 15–19 and action-16 pair encoding are unchanged. Native validation rechecks the published identities and contents, active top `CExchangeWindow`, local ownership, live endpoints, creature compatibility, amount, and integer bounds before consuming the action epoch and calling `CCallback::splitStack` through `CExchangeController::splitStackExact`; Android never mutates game state.
- Focused native coverage includes ID/mask/context parity and detailed payload validation for stale/unavailable requests, army/slot/amount bounds, empty or single-unit sources, empty/matching/different destinations, and same/opposite-army splits. Focused JVM coverage retains tap/drag touch-slop behavior, adds long-press arbitration, and tests the independent revision-scoped destination/amount state and clamping. Permanent Thor CI includes the new split-state test in its existing focused Android invocation.
- Regression risks are delayed long-press execution after lifecycle changes, tap/drag arbitration changes, stale endpoint or quantity acceptance, destination-count overflow, failure to restore enabled controls after native rejection, and lower overlay/focus leakage. The implementation keeps timing/UI state presentation-local and performs authoritative native revalidation immediately before the existing callback.

### Required AYN Thor hardware checklist

1. Verify short taps still quick-transfer and exact drags still move, merge, or swap the chosen opposite-army slots in both directions.
2. Hold a stationary occupied stack; verify no quick transfer occurs, its row highlights, `Select destination` appears, and cancelling submits nothing.
3. Split into empty and same-creature slots on both sides, plus a legal same-army slot; verify exact small and larger quantities with every `±1`/`±10` control.
4. Verify a source count of two permits only one creature moved, and full-stack/zero quantities are never submitted.
5. Tap the source itself, a different-creature target, an outside region, and invalid/changed targets; verify no mutation or delayed command.
6. Cross touch slop before timeout, release just before timeout, and exercise rapid/stale input; verify drag/tap wins respectively and no request executes twice.
7. Replace the context with a modal, toggle/reconnect the lower display, background/resume, recreate the presentation, and restore Hero Meeting; verify no stale highlight/editor or disabled-control deadlock.
8. Recheck upper Hero Meeting split and quick-transfer controls, artifacts, controller, keyboard, mouse, and touch; verify the lower presentation never steals focus.
9. Recheck Adventure and Battle decks and watch for crashes, count corruption, duplicate action, stale overlay, or wrong-army mutation.

### Next-slice handover

- Preserve action IDs 15–20 exactly. Action 20 is the only detailed split request and always means a genuinely partial move; do not reuse action 16 encoding or infer quantity in Android.
- Keep split selection/editor state local to one rendered revision and presentation. Native `CExchangeWindow`/`CExchangeController` remains authoritative and the server callback remains the only mutation route.
- Multi-slot redistribution was deferred at this handover and is implemented in Slice 25 below. Hero Meeting artifact work remains a separate capability.

## Slice 23 — Hero Meeting artifact deck foundation

- Status: `hardware validated` on candidate `6db4f294b24504dc5e3d8c0dffa5daabcc52fdf3` and promoted with the same product/build tree.
- Candidate `6db4f294b24504dc5e3d8c0dffa5daabcc52fdf3` passed Thor CI run `36176901100` (#66), including focused native and Android tests, ARM64 packaging, and package verification. Artifact `thor-candidate-arm64-36176901100` has GitHub ZIP SHA-256 `36f39ae8bf4b252f0b29ea394f4d2be1a02cb6555c3352365f99cf691bec8a08`; the receipt and independently hashed APK SHA-256 is `70e75f8464acb96c01a395d42834c910dc5d3eafc54aa92edb3587ac22288f21`. The receipt identifies package `is.xyz.vcmi.thor`, version `1.8.0`, version code `1800`, and ABI `arm64-v8a`. The verified APK was installed with app data preserved and launched on an AYN Thor over wireless ADB on 2026-09-25. The user reported that the Slice 23 hardware checks passed.
- `CExchangeWindow` publishes an immutable, bounded snapshot of both exact exchange heroes, all 19 equipped positions, and the five backpack positions currently exposed by each owned artifact widget. Stable hero/position identity, translated bounded names (including the spell identity for scrolls), occupancy, lock state, and equipped/backpack identity participate in semantic revision equality. Artifact refresh uses the existing exchange update path and clears outside the exact Hero Meeting lifecycle.
- JNI transports the artifact snapshot in dedicated, shape-checked arrays. Android copies it into a dedicated immutable model, rejects malformed payloads, caches the latest matching revision for presentation recreation, and never overloads the validated army arrays.
- Hero Meeting now has local-only Army and Artifacts modes. Army remains the default and retains action IDs 0–20 and all Slice 20–22 touch/gesture behavior. Artifacts presents six read-only text rows per hero on four local pages; empty and locked positions are explicit. Tabs and paging never submit native input. Mode, page, gestures, and split state reset on revision/context or presentation lifecycle replacement.
- Focused native coverage checks bounds, stable identity, semantic no-churn/change revisions, malformed rejection, and context clearing. Focused JVM coverage checks immutable array shapes/backpack flags and mode retention/reset; the permanent Thor workflow runs both new JVM tests alongside the unchanged Army gesture/action coverage.
- The complete behavior contract and device procedure remain authoritative in [`docs/AYN_THOR_SLICE_23_SPEC.md`](docs/AYN_THOR_SLICE_23_SPEC.md).

### Required AYN Thor hardware checklist

1. Recheck Army quick tap, exact drag, long-press split, and all whole-army controls unchanged.
2. Compare both hero names, equipped positions, visible backpack positions, empty slots, locked slots, and spell-scroll names with the upper exchange.
3. Touch every artifact row and page locally; verify no gameplay mutation or native command.
4. Scroll the upper backpack and move/equip artifacts through normal upper controls; verify exactly one fresh lower snapshot without stale entries or revision churn.
5. Switch modes rapidly and verify no retained Army selection/split editor, artifact hitbox leakage, duplicate command, or disabled-control deadlock.
6. Exercise child/modal restoration, panel toggle/reconnect, and background/resume; verify Army defaults on replacement and no stale inventory.
7. Recheck upper artifact mouse/touch/controller/keyboard paths and the Adventure/Battle decks; watch for focus theft, crashes, stale names, or wrong-hero data.

### Next-slice handover

- Preserve action IDs 0–20 and keep the Slice 23 artifact payload read-only. Artifact mutation, drag/drop, bulk movement, assembly, and descriptions remain deferred.
- Continue sourcing artifact identity only from the active exchange window's two owned heroes/widgets. Any future action must be revision-bound and authoritatively revalidated on the native `MainGUI` path before using existing controller/callback routes.

## Slice 24 — Exact Hero Meeting artifact tap transfer

- Status: `hardware validated` on candidate `6591870eba4928992435aaa5ce8f277e077bc7e4`. The first implementation candidate `05fc58cec0bc3c77e41eed0aaffd4fda2cbed9f3` failed preflight run [`36181337298`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36181337298) on a native syntax error; corrected candidate `6591870eba4928992435aaa5ce8f277e077bc7e4` passed Thor CI run [`36226537550`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36226537550) (#72), including focused native/Android tests, ARM64 packaging, and package verification. Artifact `thor-candidate-arm64-36226537550` digest: `sha256:f1600537b31eed75396409be37b023b7c14ea2d710165a7480463f0c41be9ec7`; APK SHA-256: `ce7121fd410788dab457ec55a9994742496183e4c5e35df841632023806e33aa`; package: `is.xyz.vcmi.thor`. The build restored the warm ccache (787/842 hits, 93.47%) and took 214 seconds. On 2026-09-26 the checksum-verified APK was installed in place and launched on an AYN Thor. The user confirmed that the full hardware checklist below passed for this exact APK. The exact tested product/build tree was promoted locally at `6591870eba4928992435aaa5ce8f277e077bc7e4`; later receipt-only documentation does not change it.
- Behavior: in Artifacts mode, tap an occupied unlocked tradable source row, then an unlocked row on the opposite hero to move or swap ordinary uncombined artifacts. A second tap on the source cancels; paging retains the source so equipped and backpack pages can pair. Mode changes, revision replacement, lifecycle changes, and pointer cancellation clear selection. Army mode retains all existing commands and gestures.
- Boundary: action 21 carries the rendered revision and one bounded 48-by-48 row pair. The native snapshot retains artifact instance IDs for semantic revision equality, while Android receives only the existing plain text/slot data. `MainGUI` revalidates the active top exchange window, both owned heroes and visible slot positions, snapshot identity, lock and tradable state, current turn, upper cursor pickup, and fitting in both directions before consuming one action epoch and sending the existing `swapArtifacts` callback. The server inserts into a backpack rather than swapping occupied backpack rows, so the lower action permits only the exact first empty append position as a backpack destination. The ordinary cross-hero equipped transfer may trigger VCMI's upper-screen assembly prompt. Java does not change game state.
- Native/Android responsibility: native alone decides whether an exact pair is legal; Android tracks a single local source highlight and selected-name cue, retains it through local paging, and clears it whenever the snapshot, mode, context, or presentation changes. Locked and empty source rows remain inert. The pair encoding allows only opposite-hero rows. Artifact drag/drop and whole-inventory controls remain deferred.
- Automated acceptance: pair bounds and context/action parity, snapshot instance-ID revision changes, stale and malformed request rejection, and Android pair encoding. The existing Army gesture, split, artifact snapshot, and mode tests remain required.
- Regression risks: backpack scroll changing visible identity, combination and locked positions, an upper artifact already held in the transition slot, same-name instances, callback rejection without a refresh, stale selection or double tap, and upper-screen input/focus interference.

### Required AYN Thor hardware checklist

1. Open Hero Meeting; verify Army quick transfer, drag, split, and whole-army controls still work.
2. In Artifacts, tap an occupied source and an empty opposite-hero compatible slot; verify the exact item moves and both screens refresh.
3. Swap two compatible equipped items; move a backpack source into compatible equipped or first empty opposite backpack positions. Verify occupied or later empty backpack destinations, incompatible, locked, immovable, and empty sources cause no mutation.
4. Scroll the upper backpack or change an artifact between taps; verify the stale selection clears and no wrong item moves. Exercise rapid double taps.
5. Select a source, change page, and choose an opposite-hero destination; verify exact transfer. Cancel by tapping the source, changing mode, opening a child, toggling or reconnecting the lower display, and background/resume; verify no delayed action or disabled deck.
6. If an equipped transfer triggers the ordinary assembly prompt, resolve it on the upper screen and verify Hero Meeting restoration. Recheck upper artifact pickup, assembly, mouse/touch/controller/keyboard controls and Adventure/Battle decks; verify upper focus, context restoration, and absence of crashes or duplicate commands.

## Slice 25 — Hero Meeting multi-slot army redistribution

- Status: `hardware validated` on candidate `fb8e362e09c7aadeeeae19514f71050919920f69`. Thor CI run [`36235097042`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36235097042) passed focused native Thor tests, focused Android Thor tests, ARM64 APK build, checksum verification, and package verification. Artifact [`thor-candidate-arm64-36235097042`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36235097042/artifacts/10903928065) has upload digest `b5d1d62ccfada3be30fa057cebcb0d14f452da46e4a5e1d679e0e6a1048fe28b`; package `is.xyz.vcmi.thor`; ABI `arm64-v8a`; APK SHA-256 `8352b6a966915aaf6360c4077f7e86b411caa291378853848a9b4629624a742b`. The restored ccache recorded 658/842 hits (78.15%). PR #11 preflight [`36237670399`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36237670399) passed on a prior documentation-only receipt head. On 2026-09-26 the checksum-verified APK was installed on an AYN Thor, launched with `VcmiSDLActivity` in the foreground, and the user confirmed that all seven hardware checklist items passed for this exact APK and checksum. The earlier candidate `9f2abebe94ab1e037cd927385eacf7cd191a8221` failed run [`36233203449`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36233203449) at `ThorContextIdsTest.adventureActionIdsUseStableExplicitMasks` because Java's `maskFor` bound stopped at action 21; candidate `fb8e362e` contains the fix.
- Behavior: from an occupied Army stack, the existing long-press gesture opens the established split destination prompt. Its explicit **Redistribute** button enters a local multi-slot editor. The editor identifies the source creature and original count, highlights empty or same-creature destinations in either hero's army, and lets the player allocate creatures among several targets with touch-sized amount controls. It shows allocated, maximum movable, and remaining counts. The source retains at least one creature. **Confirm** sends one bounded plan; **Cancel** sends nothing. Short-tap quick transfer, exact drag/drop, exact split, whole-army actions, artifact mode, and action IDs 0–21 retain their prior meanings.
- Boundary and request contract: action 22 (`HERO_MEETING_REDISTRIBUTE_STACK`) has a dedicated revision-bound payload containing both ordered hero IDs, source army/slot/creature/count, and at most 13 distinct `(army, slot, amount)` destinations. The limit is the 14 fixed two-hero slots minus the source. JNI checks equal array lengths and the hard bound before copying into a fixed native request; malformed plans and action 22 sent through the generic action shape are rejected. Server serializer type 270 carries one fixed-size, 13-target pack.
- Native responsibility: the Android UI remains a local planner. `GameEngine` consumes the bounded request on the existing interface path, revalidates the semantic revision and current Hero Meeting snapshot, and `CExchangeWindow` checks the exact active top exchange, ordered hero identities, current turn/control, complete army snapshot, and `CExchangeController` legality for every unique target. The server checks the active player, both current hero owners, the allowed exchange query, source identity/count, every destination slot and creature type, merge overflow, distinct destinations, and that the combined move leaves one source creature. Only after every target passes does it send one `BulkRebalanceStacks` update. A cross-hero move is placed first because the existing client visitor derives its garrison refresh from that first move; this refreshes both heroes. A rejected request produces no garrison mutation and explicitly publishes a fresh action revision so the lower controls recover. The bulk visitor applies the already-validated moves sequentially in one pack; its ordinary validation path has no per-destination partial callback. Unexpected internal engine assertion failures are outside the transaction recovery model.
- Android responsibility: redistribution state is owned by the current presentation and rendered revision. It is cleared on revision or army snapshot changes, owner/control changes, Army/Artifacts mode changes, pointer cancellation, presentation detach/recreation, visibility loss, and activity pause/stop. A held row cannot arm the exact-split gesture while the editor is active. Java performs no game mutation and does not synthesize upper-screen or SDL input.
- Automated coverage: native action mapping/mask and bounded payload decoding, queue capacity/malformed rejection, source/snapshot identity and count, empty source, valid same- and opposite-hero targets, empty and matching destinations, different-creature and duplicate rejection, slot and target bounds, source-retention, total overflow, stale revision, unavailable/wrong context, and action 22's dedicated-payload requirement. Context tests cover action consumption without semantic churn followed by restoration at a fresh revision. Android state tests cover compatible multi-target selection, allocation clamps and totals, the 13-slot bound, cancel/revision reset, changed army snapshot rejection, and no plan before a positive allocation. Existing Hero Meeting gesture, exact-split, artifact, context, and action tests remain in the focused suite.
- Regression risks: long-press versus redistribution entry, stale source or destination content between edit and confirmation, overflow when merging into matching stacks, losing the source hero's final unit, incomplete garrison/UI refresh when both heroes are touched, and focus or input interference on the upper display. Candidate CI and all seven exact-candidate hardware checks passed; preserve these checks for future changes to the interaction or server contract.

### Required AYN Thor hardware checklist

1. Open a Hero Meeting and confirm that Army remains the default mode. Use a source stack of at least two creatures; verify **Redistribute** is available after long-press while short-tap, drag/drop, and exact split continue to work.
2. Allocate from one source into multiple empty slots on both heroes and into a matching-creature stack. Verify the source, each target, and the lower snapshot update to the exact requested counts, with at least one source creature retained. Exercise −10/−1/+1/+10 limits and allocated/maximum/remaining totals.
3. Try a different-creature destination, the source slot itself, a full matching stack, and a plan with no positive allocation. Verify incompatible targets stay unavailable and no invalid plan can be confirmed. Cancel a valid plan and verify no stack changes.
4. While editing, change the source or a target on the upper screen, then use the lower deck. Verify the prior plan is discarded or rejected with a fresh enabled revision and no partial move.
5. Switch Army/Artifacts mode; cancel by pointer change or `ACTION_CANCEL`; open/close a child or modal; toggle/reconnect the lower panel; background/resume. Verify the editor and plan reset, no delayed action runs, and the deck re-enables.
6. Recheck long-press exact split, source-only quick tap, exact drag/drop, whole-army move/swap, and Slice 24 artifact tap transfer. Confirm the upper exchange still reports both hero garrisons after a plan that touches both armies.
7. Recheck upper touch, mouse/keyboard, and physical controller; close the modal and verify normal Hero Meeting restoration. Confirm the Adventure and Battle decks remain unaffected and the upper display never loses input focus.

### Next-slice handover

- Preserve action IDs 0–22 and serializer type 270. Redistribution remains one source creature type, a maximum of 13 unique army destinations, explicit confirmation, and native/server revalidation.
- Do not add automatic army optimization, mixed-creature transactions, Java gameplay rules, or artifact changes as part of this capability. Select the next slice from the maintained roadmap only after Slice 25's exact candidate has passed CI and its hardware checklist is confirmed.

## Slice 26 — Hero Meeting artifact interaction completion

- Status: `hardware validated` for exact candidate `e3c9b48fe3fb9945a2a52876ef04dd3062bf8b76`. Thor run [`36240390406`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36240390406) passed preflight, focused native and Android tests, ARM64 packaging, package/checksum verification, and artifact upload. Artifact [`thor-candidate-arm64-36240390406`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36240390406/artifacts/10906065049) has upload digest `8ea14a383fe6ad99c9b721f5a7b1c8b4bfe4c2cad42dcca28c08b95b311a147c`; the receipt records package `is.xyz.vcmi.thor`, ABI `arm64-v8a`, and APK SHA-256 `878e6912e8daa16d6a1bd450bd0f0f340f29d6b2e854e8160e41de76c6c1bac8`. The downloaded APK hash matches that receipt. On 2026-09-26 the checksum-verified APK was installed over the existing AYN Thor app, launched, and remained running. The user confirmed all Slice 26 physical checklist items passed for this exact candidate and APK checksum. Initial candidate `1bc0883651b0c2946948d81f4feb408ca5969ad0` passed preflight and ARM64 packaging in run [`36239720953`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36239720953), then failed its focused Android test step because the newly registered pre-existing `ThorHeroMeetingRedistributionStateTest` incorrectly treated an occupied Archer stack as an invalid source. The corrected test uses an empty source; all 26 isolated Hero Meeting JVM tests passed locally before the corrected CI run. Slice 25's candidate and hardware receipts above remain historical.
- Behavior: Artifacts mode retains its four inventory pages and cross-page two-tap exact transfer. A short touch still selects or completes that pair. Moving beyond Android touch slop begins a local drag from an occupied, unlocked row; release on a currently visible unlocked row of the opposite hero submits the same exact pair action 21. Invalid, same-side, cancelled, stale, or interrupted drags submit nothing. The mode also offers touch-sized Move all left→right, Move all right→left, and Swap controls on every page. These operate on equipped and backpack artifacts together, matching the ordinary Hero Meeting default commands. Army mode and upper-display input remain unchanged.
- Boundary: stable actions 0–22 retain their meanings. `HERO_MEETING_ARTIFACTS_LEFT_TO_RIGHT = 23`, `HERO_MEETING_ARTIFACTS_RIGHT_TO_LEFT = 24`, and `HERO_MEETING_SWAP_ARTIFACTS = 25` use mask bits 22–24 within the existing 32-bit action mask, rendered revision, and no target or auxiliary payload. Drag and tap both use action 21's existing encoded artifact pair; no new transfer or server packet format is introduced.
- Native responsibility: the exact active top `CExchangeWindow` remains authoritative. The MainGUI action path checks rendered revision, context, action mask, ordered hero/army identity, local current-turn control, no picked artifact, current artifact snapshot, and current ownership. Exact transfer retains its source, destination, backpack, lock, tradability, fitting, and combined-artifact checks and existing `swapArtifacts` request. Bulk actions call `CExchangeController::moveArtifacts(..., true, true)` or `swapArtifacts(true, true)`, which use the existing `BulkExchangeArtifacts` server path. The bulk request ID is tracked only for lower-deck commands; the server response restores a fresh action revision after rejection or a no-change operation so the deck cannot remain consumed.
- Android responsibility: the current presentation owns gesture and two-tap state. Drag uses the platform touch slop, visible-row hit regions, local source/destination feedback, and the existing pair encoder. The controls are available on every artifact page and do not overlap rows or paging. Revision, context, mode, pointer, cancel, visibility, presentation replacement, display detach/toggle, and pause/resume clear transient state. Java does not decide fitting or mutate game state.
- Automated acceptance: native action ID/mask and context allow-list parity, exact bulk payload shape, stale/unavailable/malformed rejection, bulk routing and current owner/snapshot decision helpers, response recovery decision, and unchanged action 21 pair tests. Android tests cover tap versus drag arbitration, invalid/same-side/cancelled drag, revision/mode reset, bulk action IDs and button mapping, parity, and unchanged Army gesture/split/redistribution contracts. The permanent Thor workflow explicitly runs each relevant focused JVM test. The complete window callback wiring and physical lifecycle still require candidate CI and AYN Thor checks.
- Regression risks: crossing touch slop near another row, a page or context replacement during drag, bulk actions with zero effective moves, upper artifact pickup/assembly state, callback ordering, stale request IDs after a modal, accidentally overlapping buttons and pager, and Army/upper-screen touch or controller interference.

### Required AYN Thor hardware checklist

1. Open Hero Meeting; verify Army quick tap, exact drag, long-press split, redistribution, and whole-army commands still work. Switch to Artifacts and compare all four pages with the upper inventories.
2. Short-tap an occupied source and an opposite-hero destination, including across pages; verify the existing exact transfer. Then drag an occupied source beyond touch slop to a compatible visible opposite-hero row; verify exactly one transfer and clear source/destination feedback.
3. Drag to same-hero, locked, incompatible, empty space, paging, or an invalid backpack destination. Cancel with another pointer or `ACTION_CANCEL`; verify no mutation or delayed transfer and that a later short tap still works.
4. On different pages, use Move all left→right, Move all right→left, and Swap. Check equipped and backpack inventories on both displays, including fitting/assembly behavior through the ordinary upper UI. Try a legal-looking bulk command with no effective change and confirm controls recover.
5. Start a drag or two-tap selection, then change an artifact or hero on the upper screen, switch mode, open/close a child or assembly modal, toggle/reconnect the lower display, and background/resume. Verify stale input is discarded, the correct parent deck returns, and no action stays disabled.
6. Exercise rapid taps/drags and repeated bulk input across revisions. Confirm no duplicate or wrong-hero command, revision churn, stale highlight, crash, or lower-panel focus theft.
7. Recheck upper artifact pickup, mouse/touch, keyboard, and physical controller, plus Adventure and Battle decks and single-display behavior.

### Next-slice handover

- Preserve action IDs 0–25, action 21's exact pair protocol, the existing bulk artifact server packet, and the Slice 25 redistribution serializer. Physical acceptance and any promotion must use the exact CI candidate SHA and checksum.
- Slice 27 is hardware validated. Slice 28 extends its bounded player-installed visual assets to the selected Adventure hero, active Hero Window hero, and both Hero Meeting heroes. Preserve action IDs 0–25, existing gesture/action routes, and the current 64-key/64×64/32 KiB/64-entry/1 MiB limits.

## Slice 27 — Hero Meeting player-installed visual enrichment

- Status: `hardware validated` for exact candidate `950e8aaf7760641b0dedb28dd9878cb0d6c675f2`, promoted by PR #13 as product commit `9645eeac4f90c1d9e021fdc4854822478a2ad492` from baseline `7087228ecbd77516767238a6ed4076c9cb54aed6`. The live Thor capture on 2026-09-26 confirmed that the renderer resource-path candidate displayed Beholders but not Troglodytes or Harpies. Their source DEF frames all declare 32×32, but the stored pixel rectangles are 29×32 and 32×31 for Troglodytes and Harpies, versus 32×32 for Beholders. Direct PNG export used the cropped pixel rectangle while the transport declared the full frame, so Android rejected the mismatched PNGs. The follow-up draws onto a transparent canvas at the declared frame size before PNG export.
- Exact CI candidate: `950e8aaf7760641b0dedb28dd9878cb0d6c675f2` passed Thor CI run [`36261377889`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36261377889), including focused native and Android tests, ARM64 packaging, and package ID `is.xyz.vcmi.thor`. Artifact [`thor-candidate-arm64-36261377889`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36261377889/artifacts/10912542850) has ZIP SHA-256 `c917a087dbd24fa1cd240b1e6b92f46450e8b127918f44eee8d56be10286532c`; APK SHA-256 `f2898315c39c648619f9a288f6d53872bc5914fb0809b6bc52a868948caf03be`. The APK was checksum-verified against the CI receipt, installed on the AYN Thor, and reverified from its installed `base.apk`; package launch passed. The user confirmed Troglodyte, Harpy, and Beholder icons, and a live second-screen capture showed all three beside their occupied rows without cyan backgrounds. On 2026-09-26 the user confirmed the remaining device checklist for this exact APK: rapid/stale gestures; split, redistribution, move-all, and swap; upper-screen item changes; modal open/close; controller; and single-display behavior. Together with the previously confirmed Artifact pages, common army/artifact transfers, lower-panel toggle, background/resume, and upper controls, the complete checklist passed.
- Previous renderer-path candidate: `db84d75f36f1b1940ab2d442fbec6fcbf27df6aa` passed Thor CI run [`36259554424`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36259554424), including focused native and Android tests, ARM64 packaging, and package ID `is.xyz.vcmi.thor`. Artifact [`thor-candidate-arm64-36259554424`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36259554424/artifacts/10911529119) has ZIP SHA-256 `71378e1ab8f1c096536359bf48725ea47d78d581b8e312a583ca21bd300ec9d0`; APK SHA-256 `1ee86ff1c39ecc0545c2396428c3309cc9fadaa577c5a4b6b8c4dd5f66c8a703`. The APK was checksum-verified against the CI receipt, installed on the AYN Thor, and reverified from its installed `base.apk`; package launch passed, but the incomplete icons failed visual validation.
- Previous cache-path candidate: `ee08cb491b3982ee744b6a815ea05f5570fe71e0` passed Thor CI run [`36258200584`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36258200584), including focused native and Android tests, ARM64 packaging, and package ID `is.xyz.vcmi.thor`. Artifact [`thor-candidate-arm64-36258200584`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36258200584/artifacts/10911452730) has ZIP SHA-256 `ce4b61c1797eb12b54fc938167afdbb265dfe97cb56caf9b345415542b5ba759`; APK SHA-256 `9f60e0522cc2f3c0f19a5359db82db8bf4d3d679ee1be53d701ce0e08def24f0`. The checksum-verified APK was installed on the AYN Thor, but its text-only Hero Meeting failed visual validation.
- Previous candidate: `abc841446cebf3ae5946e6410019f98761a538bd` passed full Thor CI run [`36253013770`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36253013770). Artifact [`thor-candidate-arm64-36253013770`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36253013770/artifacts/10909512825) has ZIP SHA-256 `f7f1163b36553e5ab551b4c4ed9e365580d37d375c825829759789924ea7762f`; its APK SHA-256 is `a42d48e7aaa8e2c214689d21e47d86a6c705077f06aff7352383b73620d422c6`. The second-screen Hero Meeting capture showed occupied Army rows with text fallback and no icons. The native follow-up moves PNG staging from the process-global temporary directory to VCMI's app-private cache. Slice 26 / PR #12 is merged into `ayn-thor-dual-screen`.
- Behavior: occupied Army rows show a fitted creature icon beside the current creature name and count. Occupied Artifact rows show a fitted artifact icon beside the existing equipped/backpack name and locked state. Empty rows retain their current text. Images are decorative; native snapshot identity and existing hit regions/actions remain authoritative.
- Asset identity and boundary: creatures use their stable CreatureID; artifacts use the artifact type ID, never the artifact instance ID. Typed keys are bound to the Hero Meeting slot snapshot and its revision. Native code resolves `CPRSMALL` and `Artifact` frames through the existing VCMI resource/render pipeline, which loads player-installed game/mod resources. No proprietary image is added to the repository or package.
- Transport and caches: at most 62 unique visual keys may be referenced by one Hero Meeting snapshot. Each PNG is limited to 64×64 pixels and 32 KiB. Native and Android caches each retain at most 64 entries and 1 MiB of encoded/decoded image data. Native checks the Android cache before sending; Android accepts an image only for a currently referenced key in the current Hero Meeting revision. Missing, malformed, unsupported, oversized, or undecodable images cache as unavailable and leave the text fallback visible. Snapshot/context changes clear rendered references and gesture state; the bounded image cache may reuse still-resident type assets across revisions.
- Native responsibility: derive the creature key from the occupied stack's CreatureID and artifact key from the occupied artifact's type; publish keys with the existing revision-bound row snapshots; resolve images through VCMI's installed-resource renderer; stage PNG export files in VCMI's app-private cache; validate and cache bounded PNG payloads. No new action, gameplay identity, availability rule, or hit target is introduced.
- Android responsibility: validate asset key shape and payload limits; decode only bounded images; keep a small LRU cache; render each image in its matching occupied row while retaining existing text, touch regions, lock/backpack semantics, and aspect ratio. Unavailable images leave rows usable with their existing names/counts/state. Clear rendered references and transient interactions on revision/context, mode, presentation, display, and activity lifecycle changes.
- Stable contract: action IDs 0–25, action 21 pair encoding, Slice 25 redistribution serialization, Army/Artifact interaction semantics, and upper-display input remain unchanged.
- Automated acceptance: stable creature/artifact type key mapping; artifact type versus instance identity; slot association; payload dimension/count/byte bounds; missing/malformed/oversized fallback; duplicate cache reuse and bounded LRU eviction; revision/context invalidation; empty and locked artifact rows; existing action-ID, gesture, split, redistribution, exact transfer, and bulk artifact tests. The permanent Thor workflow runs the focused native and Android tests.
- Regression risks: mismatched art keys and rows after reordered snapshots, stale bitmap delivery across revisions, native/Android cache eviction or memory growth, corrupt player/mod resources, reduced text readability, locked/backpack state becoming unclear, and accidental changes to existing gesture hit regions or upper input.

### Required AYN Thor hardware checklist

1. Open Hero Meeting in Army mode. Compare each occupied creature icon, name, and count with the upper garrison; confirm empty rows remain empty and icons keep their proportions.
2. Switch to Artifacts and inspect all four pages for both heroes. Compare each occupied icon and name with the upper inventory; verify equipped versus backpack rows, locked/equipped artifacts, empty slots, and long names remain clear.
3. Open the same artifact type in two slots and verify both rows share the correct appearance; verify different artifact types and creatures show their own icons. Missing/unavailable mod art must leave the text row usable.
4. Tap, drag, split, redistribute, transfer, move all, and swap using the lower deck. Confirm icons never change row selection, hit testing, availability, counts, lock state, or native outcome.
5. Change a creature/artifact on the upper screen while the lower panel is open; verify the new revision pairs text and icons correctly and stale images/gestures do not linger.
6. Switch Army/Artifacts mode, toggle or reconnect the lower display, open and close a modal, and background/resume. Verify rendered references and transient feedback clear or restore from the current snapshot without duplicate transfers or delayed input.
7. Recheck upper touch, mouse/keyboard, physical controller, Hero Meeting restoration, Adventure/Battle decks, and single-display behavior. Watch for crashes, excess memory growth, stale art, frame drops, or focus theft.

## Slice 28 — Player-installed hero portraits across hero-centric decks

- Status: `hardware validated` on exact candidate `c5bc6062b6a04b8617eeaaf5d61894af99d57c13`; product-tree promotion is pending. Implementation PR [#15](https://github.com/CapnChaosDK/vcmi_thor/pull/15) is open. First candidate `dcf130cbcf05884d9fd551e7e97c8765c93fe13e` failed run [36266461474](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36266461474) because the shared publisher used the wrong SDL3 renderer include root and omitted `GameEngine.h`. Candidate `64ad69405653fc03e58362996d9a302610d1c4fe` failed run [36266999948](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36266999948) because `IRenderHandler` remained incomplete. Candidate `c57b687883823cba2e6739b645fab59f0b9ff05f` failed run [36267440750](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36267440750) because `CAnimation` remained incomplete at `size()` and `getImage()` calls. Candidate `74294f8af87256d1170f1fdcedc3dfbf0d731dfa` failed run [36268252948](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36268252948) because `CExchangeWindow.cpp` still uses `CResourceHandler` after Slice 28 removed its `Filesystem.h` include during publisher extraction. Candidate `c5bc6062b6a04b8617eeaaf5d61894af99d57c13` passed Thor CI run [36268779478](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36268779478), including focused native/Android tests, ARM64 APK build, package verification, and checksum verification. Artifact [`thor-candidate-arm64-36268779478`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36268779478/artifacts/10914986971) has upload digest `a186e92f5bf6a2dfe9fc02779949e3b9912c99a3c2f74b3015328ab0ba780682`; its receipt records package `is.xyz.vcmi.thor`, ABI `arm64-v8a`, and APK SHA-256 `63e6227d2ea40fab2f1ad78f4a78b700c943e051cedbb73d40af94b555f43d7d`. On 2026-09-27, this APK was installed in place on an AYN Thor; installed `base.apk` SHA-256 matched the receipt and launch smoke check succeeded. The user confirmed all ten hardware checklist items passed on 2026-09-27 for this exact APK SHA-256. The artifact upload digest is recorded above.
- Behavior: show the selected hero's portrait in the Adventure deck, the exact active hero window's portrait in Hero Window, and the left/right portraits in Hero Meeting. Keep all current names, status/details, row meaning, gestures, hit regions, and gameplay behavior. Missing, corrupt, unsupported, oversized, or undecodable art leaves the existing text presentation usable.
- Identity and resource boundary: add a `HERO` visual key whose type identity is the stable portrait-source `HeroTypeID` returned by `CGHeroInstance::getPortraitSource()`. This honors map-specific portrait overrides and never uses a hero object pointer or gameplay instance ID. Resolve the existing `PortraitsSmall` resource through VCMI's player-installed resource/render pipeline; store only player-provided frames at runtime.
- Context and refresh: selected Adventure hero portrait key is published with the Adventure context revision and refreshed with selected-hero information. Hero Window publishes the portrait for its exact `curHero`. Hero Meeting associates separate left/right portrait keys with the ordered hero snapshot. Android accepts a payload only when its key is referenced by the current context and revision; stale delivery after a hero/context change or presentation recreation cannot render against new state.
- Bounded shared transport: generalize the Slice 27 visual publisher/cache for Adventure, Hero Window, and Hero Meeting. A Hero Meeting snapshot can reference up to 64 unique assets: 14 creature rows, 48 artifact rows, and two portraits. Each PNG remains at most 64×64 pixels and 32 KiB; native and Android LRU caches remain at most 64 entries and 1 MiB. Preserve transparent full-frame PNG export, app-private staging, Android decode checks, negative caching, and text fallback.
- Native responsibility: derive portrait keys from each exact displayed hero's portrait source; include the key in the semantic context or ordered Hero Meeting snapshot; collect only current-context keys; use existing `PortraitsSmall` frame indices; publish through the shared bounded pipeline. No new action IDs, action-mask bits, packets, game mutation, or asset files.
- Android responsibility: validate `HERO` key parity and PNG bounds; decode into the existing LRU; check current revision/context references before caching a delivery; draw fitted decorative portraits beside the selected Adventure header, Hero Window name, and each Hero Meeting side name. Preserve existing row geometry, Hero Meeting Army/Artifacts mode, touch targets, upper-screen paths, and text fallback.
- Automated acceptance: native stable HERO key/resource mapping; portrait-source identity and left/right association; 64-key bounds; payload validation, unavailable fallback, cache reuse/eviction, and context revision changes. Android key parity, exact two-side association, malformed/unavailable handling, cache behavior, and stale revision/context reference rejection. Retain the Slice 27 creature/artifact visual suite plus Adventure, Hero Window, Hero Meeting context, and interaction contract tests.
- Regression risks: using hero-instance identity instead of portrait-source type identity; an Adventure selection refresh pairing new text with old art; swapping Hero Meeting left/right portraits; cache key/path mismatch; stale asynchronous delivery; narrowed or overlapped hero names; altered artifact/army touch geometry; upper input/focus regression; and single-display fallback.

### Required AYN Thor hardware checklist

**Completed:** On 2026-09-27, the user confirmed all ten checks passed on the checksum-verified APK for candidate `c5bc6062b6a04b8617eeaaf5d61894af99d57c13` (APK SHA-256 `63e6227d2ea40fab2f1ad78f4a78b700c943e051cedbb73d40af94b555f43d7d`).

1. In Adventure, verify the selected hero's portrait matches the upper display; change selection rapidly and confirm the portrait and existing name/movement summary update together.
2. Open Hero Window for several heroes, including a map-specific portrait override if available; verify the portrait belongs to the exact active window hero and existing details remain visible.
3. Open Hero Meeting and verify the correct left and right portraits in Army and Artifacts modes. Change one or both heroes and confirm no side swaps or stale portraits.
4. Exercise Hero Meeting Army and Artifact interactions, including transfer, drag, split, redistribution, move-all, and swap. Confirm portrait drawing does not change mode state, row layout, gestures, or action hit regions.
5. Rapidly change hero selection, switch hero windows, open/close modals, and return to Adventure/Hero Meeting. Confirm old deliveries never render under a newer context/revision and modal restoration shows the correct current portrait.
6. Toggle the lower panel off/on and reconnect the presentation display; verify one current portrait set is shown.
7. Background/resume with each of the three surfaces active; confirm current portraits restore without stale images or focus changes.
8. Test missing or unsupported player/mod portrait art; verify existing text remains clear and interactive.
9. Recheck upper touch, mouse/keyboard, and controller input; confirm portraits do not steal focus or intercept SDL actions.
10. Check standard single-display behavior and confirm no new display or portrait work affects the normal VCMI presentation.

## Slice 29 — Lower-deck haptic feedback

- Status: `hardware validated` on exact candidate `7b04e6df3aa0a903e616baa1575ebb52615215b1`; promoted through PR #16 as product commit `9a4b2a0b3f8f3b3c6de8096e0f5e757dfdd79989`. Candidate and product trees differ only in `AYN_THOR_BACKLOG.md`.
- User-visible behavior: a short Android View haptic tick follows successful native execution of an eligible lower-deck Adventure, Battle, or Hero Meeting semantic command. `Haptics: On/Off` appears in the lower deck's Android-only header chrome. The preference defaults to On and persists in Thor app-private `SharedPreferences`.
- Acceptance boundary: after current-context/revision/availability/identity validation and existing semantic execution return success, `GameEngine::updateFrame()` emits a bounded acknowledgement containing the originating revision and action ID through `CAndroidVMHelper` → `NativeMethods` → `VcmiSDLActivity` → `ThorSecondScreenController`. Hero Meeting artifact transfer, bulk artifact, and redistribution requests defer acknowledgement until their matching `PackageApplied` result succeeds. These delayed results use the latest revision only after matching the originating submission revision/action and confirming the same active Hero Meeting context. Artifact feedback also requires a changed artifact-slot identity snapshot. Each haptic-eligible Android submission captures the current lower-presentation callback token; context, pause, detach, toggle, and recreation resets invalidate pending tokens so an old server result cannot tick a newer presentation. Rejected, stale, invalid, unavailable, server-rejected, and failed/no-op execution paths emit nothing. Hero Meeting redistribution uses its dedicated accepted execution branch and action ID 22. Selection action IDs 13 and 14 are never acknowledged for haptics.
- Android responsibility: a small pure-Java policy checks enabled preference, accepted revision/action correlation, context eligibility, duplicate delivery, and a presentation callback token. The active lower Presentation view uses `performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)` with default flags, respecting Android's system touch-feedback preference. Lifecycle dismissal, pause, replacement, and context changes invalidate the transient callback token. Turning Off stores the preference before suppressing future feedback; turning On stores it before one preview tick. Artifact edits are serialized until their server result arrives, keeping each lower request's before/after slot identities attributable to that request.
- Silent interactions: Hero/Town selection, including Next Hero; opening inspection cards; row selection; tabs and pages; army/artifact mode; drag arming; split destination selection and amount editing; redistribution destination/allocation editing; cancellation; and other local navigation/inspection gestures. Upper-display touch, mouse, keyboard, and controller input never enters this acknowledgement path.
- Automated acceptance: native tests cover success-only acknowledgement policy, server-result deferral, artifact no-op silence, stale/unavailable/failure rejection, selection/inspection silence, and redistribution eligibility. Android JVM tests cover enabled/disabled state, one tick per accepted acknowledgement, duplicate and stale/context/presentation rejection, submission-token invalidation across presentation recreation, multi-pointer toggle cancellation, Adventure/Battle/Hero Meeting eligibility, local-operation silence, and preference default/reconstruction persistence contract. Thor CI registers both suites.
- Regression risks: acknowledgements delivered after a same-context revision refresh; delayed callbacks crossing context or presentation lifetime; preference toggle overlapping an existing touch region; Android system feedback being bypassed; accidental haptics on selected rows or upper controls; and JNI/class-loader threading.
- Validation state: candidate `7b04e6df3aa0a903e616baa1575ebb52615215b1` passed Thor CI run [36322908441](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36322908441) (native Thor tests, Android Thor tests, ARM64 APK build, and package verification). Artifact `thor-candidate-arm64-36322908441` has ZIP SHA-256 `2f0f852ca4e04b4f25245bbb5f7957adf7e650e939b982adf777b7f03b1d84c6`; APK package ID is `is.xyz.vcmi.thor` and APK SHA-256 is `342539d3fffbfafa4a596c2b07a16a6b10bf97399f895a0a9e29d2ced2a517ac`. The checksum-verified APK was installed with data preserved on an AYN Thor and launched to `ActivityLauncher`; its process remained active. On 2026-09-27, the user confirmed all eleven hardware checklist items passed for this exact candidate and APK checksum. Local Gradle tests could not run because Java/JDK is unavailable, and no local native build tree is configured. Product-tree promotion remains pending reconciliation under the build playbook.

### Required AYN Thor hardware checklist

1. Haptics defaults On while Android system touch feedback is enabled.
2. One successful Adventure semantic action gives exactly one tick.
3. One successful Battle action gives exactly one tick.
4. A successful Hero Meeting transfer, split, redistribution, bulk move, or swap gives exactly one tick.
5. Hero/town selection, row selection, paging, amount editing, inspection/navigation, and cancelled gestures stay silent.
6. Rapid, stale, rejected, or invalid lower input never gives delayed or duplicate feedback.
7. Haptics Off persists through presentation toggle/reconnect, background/resume, and app restart.
8. Haptics On persists and produces one system-respecting preview tick after storing the setting.
9. Disable Android system touch feedback and confirm Thor stays silent with its own preference On.
10. Upper touch, keyboard/mouse, and physical controller input never use the Thor haptic path.
11. Recheck existing Adventure, Battle, and Hero Meeting interaction/focus behavior.

The user confirmed that this checklist passed on 2026-09-27 for candidate `7b04e6df3aa0a903e616baa1575ebb52615215b1` and APK SHA-256 `342539d3fffbfafa4a596c2b07a16a6b10bf97399f895a0a9e29d2ced2a517ac` on a physical AYN Thor.

## Slice 30 — Interactive New Game scenario setup and 64-bit action masks

- Status: `hardware validated` on exact candidate `fcf31433944424e6ec003c865dea681a77514876`; PR #17 is under review.
- Rationale: Slice 7 made pre-game lobby contexts observable, but New Game scenario selection still has no useful lower-deck state or controls. Stable action IDs now reach 25 while masks remain 32-bit. Enlarge the shared action contract as part of this user-facing slice.
- Scope: enhance only `LOBBY_NEW_GAME_SCENARIO`. Scenario browsing remains on the upper display. Do not add Adventure minimap, settings, recruitment, marketplace, Random Map editing, player/faction configuration, Battle Only loadout editing, or broad lobby redesign.
- User-visible behavior: show localized `New game`, the currently selected translated scenario name, bounded map dimensions and supported/player counts from the same `CMapInfo` used by the upper lobby, current difficulty, Start availability, and large Start/Back controls. With no valid selected map, clear dynamic information and disable difficulty/Start while retaining Back. Never transport paths, arbitrary metadata, hidden information, or proprietary artwork.
- Stable action contract: preserve IDs 0–25; allocate `LOBBY_SET_DIFFICULTY = 26`, `LOBBY_START_GAME = 27`, and `LOBBY_BACK = 28`. Difficulty uses one action with target index 0–4; current difficulty is a no-op. New lobby actions remain outside haptic eligibility. Migrate enabled/active masks through native, JNI (`jlong`), and Java (`long`) with 64-bit shifts and explicit bounds; retain every existing mask value.
- Native responsibility: publish scenario summary and action availability from the exact active `CLobbyScreen`/scenario tab using current server state. Consume requests on `MainGUI`, re-resolve the top owner, revision, context, tab, map, authority, lobby state, and availability. Use `IServerAPI::setDifficulty`, the existing Start validation/`start(false)` → `startScenario` route, and the same leave/disconnect/close/global-lobby path as upper Back. Clear requests when owner/context/revision changes. The server and existing VCMI lobby semantics remain authoritative.
- Multiplayer: guests retain scenario visibility and Back, while difficulty and Start follow existing host/guest readiness rules. Local/hot-seat behavior follows the same native Start/difficulty rules as the upper UI; Java infers no readiness.
- Android responsibility: extend the current Presentation with a 1080×1240-style scenario dashboard, fitted scenario name, localized summary labels, five selected-state difficulty choices, and explicit large Start/Back hit regions. Disabled and out-of-region touches submit nothing. Presentation recreation restores the latest complete context snapshot; the lower display never takes upper SDL focus.
- Automated acceptance: native ID/mask parity, high-bit preservation, context restrictions, revision/owner/tab/target/authority/map/start rejection, difficulty no-op, existing semantic Start/Back route, invalidation, and haptic silence; Android `long` mask parity, summary fallback, difficulty selection/targets, enabled state, Back dispatch, outside-touch inertness, and stale/recreated presentation rejection. Keep Adventure, Battle, Hero Meeting, visuals, and haptics suites registered in the existing Thor workflow.
- Risks: signed JNI representation, accidental action renumbering/truncation, stale scenario or readiness state, duplicate Start/Back requests, guest mutation, changed upper lobby behavior, long localized names, and touch/focus regressions.
- Focused hardware checklist after checksum-verified CI APK:
  1. Select several scenarios on the upper display; verify lower name, dimensions, player counts, and difficulty match the upper lobby.
  2. Confirm a long scenario name fits and an absent/invalid map falls back with Start/difficulty disabled and Back available.
  3. Select each difficulty once; verify current selection, authoritative update, same-value no-op, and guest controls disabled.
  4. Start a valid local/hot-seat game and a multiplayer host lobby with/without its required remote player; confirm existing upper Start rules match the lower enabled state. Confirm a guest cannot start or change difficulty.
  5. Use lower Back from local and global-lobby scenarios; verify the existing disconnect, close, and lobby restoration behavior exactly once.
  6. Rapidly change scenario/tab/host readiness and tap stale controls; verify old revisions cannot mutate and state refreshes only after authoritative lobby updates.
  7. Recreate/toggle the lower Presentation and background/resume on the scenario context; verify complete current state and no duplicate actions.
  8. Recheck upper scenario browsing, difficulty, Start/Back, touch, keyboard, and controller behavior plus Adventure, Battle, Hero Meeting, visuals, haptic settings, and single-display fallback.
- Validation state: implementation and independent review are complete. `git diff --check`, a JDK Java helper smoke check (64-bit mask boundary, difficulty no-op, hit regions, stale revision, and presentation recreation), native/Java ID parity (29 IDs), and Android string-resource/XML consistency (150 resources, all 11 lobby labels present) pass. Thor CI run [`36335531648`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36335531648) passed focused native and Android Thor tests, ARM64 package verification, and emitted receipt `thor-validation-receipt.json` for candidate `fcf31433944424e6ec003c865dea681a77514876`; APK SHA-256 is `f9ab3ce602204faaffb77b28a7462b6dc6eb97fe7a386c8969a5c5bbe5643bcb`. The exact APK was installed and launched on the AYN Thor. Device checks passed for lower scenario title synchronization (`Arrogance` → `Arrogance (Allies)`), lower Easy selection reflected on the upper lobby (80% rating) and restoration to Normal (100%), lower Back returning to the New Game menu, lobby recreation restoring the selected scenario and deck, and a Home/background-resume cycle restoring both upper lobby and lower deck. On 2026-09-27, the user confirmed that the remaining exact-candidate hardware checks all passed: lower Start in the approved local/host setup, stale/rapid input rejection, lower-display toggle, and upper touch/controller behavior. ADB was reconnected at `192.168.68.52:44817` outside the sandbox. Slice 30 is hardware validated for this exact candidate and checksum.

## Slice 31 — Lower-deck New Game scenario navigation

- Status: `hardware validated` and promoted by PR #18.
- Behavior: while the exact active New Game scenario tab is visible, add Previous and Next controls to the existing lower scenario dashboard. Each action selects the adjacent valid, non-folder scenario in the current upper `SelectionTab::curItems` order, respecting its filters and sorting. Disable navigation at either end and when local/host authority is unavailable. Selection uses `SelectionTab::selectAbs()` and its existing `callOnSelect`/server update route.
- Stable contract: IDs 0–28 remain unchanged; `LOBBY_PREVIOUS_SCENARIO = 29` uses mask bit 28 and `LOBBY_NEXT_SCENARIO = 30` uses mask bit 29. Both are restricted to `LOBBY_NEW_GAME_SCENARIO` and remain silent for Thor haptics.
- Native boundary: publish availability from the current selection and adjacency. Requests are consumed on `MainGUI` and revalidate the exact top `CLobbyScreen`, New Game scenario tab, rendered revision, action mask, host/local authority, selected/server map agreement, current list and selection, and a valid adjacent non-folder scenario before using `selectAbs()`. A native-only `SelectionTab` state token makes list/order/selection changes invalidate a rendered request even when the displayed summary is textually identical. No path, metadata, map object, or scenario library is sent to Android.
- Android boundary: add touch-sized localized Previous/Next controls to the existing 1080×1240 dashboard between the scenario summary and five difficulty choices; preserve Start/Back and the Haptics control. Pointer-down/up must stay on the same enabled control and revision/session; cancellation, extra pointers, context/revision changes, pause/resume, display detach/toggle, and recreation clear the gesture. The controls submit the existing revision-bound action request and do not mutate lobby state or request upper-screen focus.
- Automated acceptance: native stable ID/mask parity; exact-context/owner/tab/revision/authority checks; valid adjacent availability, boundaries, folder skipping and current filtered/sorted order; changed-list/selection staleness; and haptic ineligibility. A valid target is dispatched through `SelectionTab::selectAbs()` and its existing callback/server route. Android stable IDs/64-bit masks, enabled/disabled controls, non-overlapping hit bounds, inert disabled/outside gestures, pointer/cancel/session/revision invalidation, and Slice 30 difficulty/Start/Back regressions. Existing Thor native and Android test suites cover the new cases; no workflow registration change is required.
- Risks: a list or selection changing between render and MainGUI consumption, folder entries being mistaken for scenarios, guest authority, stale rapid taps, layout overlap, upper-input interference, and unintended haptics.
- Hardware checklist after checksum-verified CI APK:

  1. From a middle scenario, use lower Previous/Next and confirm the exact adjacent item and refreshed scenario summary, dimensions, player counts, difficulty, and Start state.
  2. Verify Previous and Next disable at their respective ends; where possible, use a folder-containing map collection and confirm folders are skipped and never selected.
  3. Change upper-list sorting/filtering and selection; confirm lower availability/order follows the upper list and stale lower gestures/requests do not select an unexpected scenario.
  4. Confirm a multiplayer guest cannot change the selected scenario; confirm local play and host behavior follow the upper lobby.
  5. Confirm lower difficulty choices, Start, and Back retain Slice 30 behavior; verify selection navigation remains silent when Thor haptics are enabled.
  6. Tap outside controls and on disabled controls; cancel a touch, add a second pointer, and change scenario/revision between down/up; confirm no action submits.
  7. Toggle/reconnect the lower display and recreate the Presentation; background/resume and restore the lobby/modal context; confirm no stale tap or duplicate selection.
  8. Recheck upper scenario browsing, touch, keyboard, controller, and single-display fallback.
- Initial candidate result: reviewed implementation commit `0ccf4d71f2cf8fb47930e267fcfcff8eca87db30` is PR #18's first candidate. Thor CI push run [`36344960824`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36344960824) passed preflight, focused native tests, and the ARM64 APK build, then failed the Android JVM test step with two failures among 62 tests. The changed scenario hit-region test used a point inside the moved difficulty row; a pre-existing artifact test still expected action ID 29 to have no mask. APK verification, receipt, and artifact upload were skipped. The PR preflight run [`36344864550`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36344864550) for the implementation commit passed.
- Validation state: correction commit `ba864c6d9a4cf17deb53faca03c9442cedece2cb` was published to PR #18 and fast-forwarded to `ci/thor-candidate-validation`. Thor CI push run [`36346249858`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36346249858) passed preflight, focused native and Android Thor tests, ARM64 APK build, package verification, checksum, receipt, and artifact upload. Artifact `thor-candidate-arm64-36346249858` (ID `10941420515`, available through 2026-10-04) contains the APK, SHA-256 file, validation receipt, and ccache statistics. The downloaded receipt confirms candidate SHA, package `is.xyz.vcmi.thor`, `arm64-v8a`, and passed checks; the APK's independently computed SHA-256 matches the receipt: `e780e83587aec7179a44d44508e9cbe1b4622d5039ce6f560f1059e9c63b5525`. On 2026-09-29, the exact APK was installed in place with `adb install -r -d` on an AYN Thor, launched, and confirmed present/running by package path and process ID. The user confirmed all eight behavior-specific checks passed on this exact candidate and checksum. PR #18 was merged as product commit `dbf34f10fc0a52339dfc0d5251c7be3563a5929f`; comparing that tree with the tested candidate shows only the backlog receipt changed. Direct local JDK compilation and focused smoke checks for the corrected outside-control gap and 29–31 mask boundary pass; independent re-review found no additional stale Android test assumptions.

## Slice 32 — Interactive lower-deck main menu completion

- Status: `hardware validated` on exact candidate `794b9a3aa5f4210c5ca8264a351a7f854a706398` and APK SHA-256 `c8d15392dbb9f6d0069867fa79704c7e313e5418c0c7edd4e9d84922d3eca277`; promoted through PR #19 as product commit `ab652c283219b2c02d73b4f1aa36af7c0f28e25c`. The tested candidate and product/build trees differ only in `AYN_THOR_BACKLOG.md`.
- Rationale and behavior: complete the existing read-only Main, New Game, Load Game, Campaign, and Credits context family with five large lower-deck choices per tab (one Back choice for Credits). Root offers New Game, Load Game, High Scores, Credits, Quit. New and Load offer Single Player, Multiplayer, Campaign, Tutorial, Back. Campaign offers Shadow of Death, Restoration of Erathia, Armageddon's Blade, Custom Campaign, Back. The lower deck opens the native upper-screen child or tab and leaves child screens themselves to the upper display. Quit uses VCMI's existing Yes/No confirmation.
- Stable contract: IDs 0–30 are unchanged. `MAIN_MENU_CHOICE_1` through `_5` are IDs 31–35, mask bits 30–34. Their meaning is qualified by the exact menu context. Credits uses only choice 1 for Back. Menu navigation is excluded from accepted-action haptics.
- Native boundary: availability is derived from surviving native `CMenuEntry` buttons, their exact built-in command text, original configured slot, valid callback, and blocked state; missing campaign files remove corresponding choices. A live menu must own the top window, retain the same tab and published revision, and pass fresh availability checks on `MainGUI` before executing its retained native button callback. Unknown, changed, reordered, mod-added, removed, stale, unavailable, and malformed commands fail closed. Credits Back uses the same menu tab switch as the upper Credits exit. Menu deactivation publishes `UNKNOWN` and clears pending actions; normal activation restores the actual tab after an unsupported High Scores, campaign-set, multiplayer, or confirmation child closes. Lobby transitions retain their existing owners and publications.
- Android boundary: local resources supply bounded localized labels; no game artwork or menu command text crosses JNI. Five touch-sized rows render enabled or disabled according to the native mask. A choice submits only after pointer down/up on the same enabled row and revision/presentation session. Pointer changes, extra pointers, cancellation, context/revision changes, pause/resume, display detach/toggle, and recreation clear the gesture. The Haptics control and upper SDL input/focus remain separate.
- Automated acceptance: focused native tests cover mapping, existing ID stability, 64-bit masks, exact command/slot and surviving-button availability, canonical/unique tabs, and stale/wrong-context/invalid-payload rejection. Focused Android tests cover labels, bounds, disabled/outside inertness, same-row gestures, pointer and revision/session cancellation, resource parity, and Slice 30/31 scenario regressions. Live callback execution and child-window restoration require the exact-candidate hardware checklist; use the existing Thor test registrations and permanent CI workflow.
- Risks: modded menus with familiar tab names but changed commands, campaign resources disappearing, a child window briefly exposing a parent control, delayed taps across revision changes, Credits auto-exit, and lower control overlap or upper focus regressions.
- Initial CI result: candidate `002588374075dc33f588066edcaf83b37a47186d` passed the native Thor preflight in [run 36614603552](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36614603552), then failed ARM64 compilation at `CMenuScreen::matchesThorContext`: its `const` receiver could not be passed to `WindowHandler::isTopWindow(IShowActivatable *)`. The package and Android test steps did not run. Correction commit `05e74d8065cb79e44133e73266519bd2c19f43d6` removes `const` from this GUI-thread-only method. Its [candidate run 36615553708](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36615553708) passed ARM64 compilation, then failed one of 62 Android JVM tests: a Hero Meeting artifact gesture test still asserted that action ID 31 had no mask, although this slice assigns it to the first menu choice. APK verification and artifact upload were skipped. The assertion now checks the assigned bit and rejects the first ID after the expanded range.
- Validation state: correction candidate `69b2dfaa58fd90f5eeca125d588be3f0e997ab01` passed [Thor CI run 36617084820](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36617084820), but review found its explicit Android test list omitted the new `ThorMainMenuTest`. Candidate `794b9a3aa5f4210c5ca8264a351a7f854a706398` adds that test to the permanent workflow and passed [Thor CI run 36618436393](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36618436393): focused native and Android tests including `ThorMainMenuTest`, ARM64 APK build, package verification for `is.xyz.vcmi.thor`, checksum, validation receipt, and artifact upload. Artifact `thor-candidate-arm64-36618436393` (ID `11058341099`) has archive SHA-256 `a164ac75e18c31ae7eb829a96f55c930d7b5e0fe4e0602c923940dea72519e4f`; its run summary records APK SHA-256 `c8d15392dbb9f6d0069867fa79704c7e313e5418c0c7edd4e9d84922d3eca277`. The downloaded APK and receipt were independently checked before installation.
- Installation and hardware receipt: on 2026-09-29, the artifact ZIP, APK, checksum file, and validation receipt were downloaded and cross-checked against the exact candidate and CI run above. The checksum-verified APK was installed in place with data preserved on a connected `AYN Thor` and launched to `ActivityLauncher`; the package path, process ID, and resumed activity were confirmed through ADB. The user then reported that all seven behavior-specific hardware checks below passed on this installed candidate.
- Required exact-candidate AYN Thor checklist after checksum verification:

  1. Tap each available lower choice in Main, New, Load, and Campaign; compare with the corresponding upper native choice. Verify unavailable campaign sets stay disabled and cannot open.
  2. Enter and leave High Scores, each campaign-set selector, multiplayer setup, and Quit confirmation; verify the lower deck becomes inert `UNKNOWN` while each child is on top and restores the exact parent tab on close/cancel. Confirm Quit never exits before native confirmation.
  3. Enter Credits and use lower Back; also let Credits finish naturally and use upper exit. Confirm root Main Menu returns with current controls.
  4. Enter New/Load single-player lobbies and return; confirm the existing lobby/scenario deck, Previous/Next, difficulty, Start, and Back still work and restore the correct menu tab.
  5. Try disabled/outside taps, cross-row release, second pointer, cancellation, rapid repeated taps, and a tab/revision change during a gesture; confirm no stale or duplicate action and no menu haptic feedback.
  6. Toggle/reconnect the lower display, recreate the Presentation, and background/resume in a menu and a child; confirm current context, inert stale regions, no duplicate Presentation, and intact upper focus.
  7. Recheck upper touch, mouse, keyboard, controller, single-display fallback, and Adventure/Battle/Hero Meeting actions.

## Slice 33 — Interactive lower-deck Load Game browser

- Status: `hardware validated` on combined Slice 33/34 candidate `1b85e1cce09d93ce915374a4f96b2cd428f0ea5a`. The user confirmed the physical AYN Thor validation passed. Exact CI, artifact, and PR #20 promotion evidence are recorded in Current state. The merged product/build tree differs only in this backlog file.
- Behavior: the existing Load Game scenario context now presents the currently selected compatible save, map dimensions, player counts, save date, Previous/Next navigation, Load, and Back. Navigation follows the exact current native `SelectionTab::curItems` order and skips folders, corrupt entries, and entries without a valid map header. Difficulty remains read-only and is not rendered as an action.
- Native boundary: reuse `CLobbyScreen`, `SelectionTab::selectAbs()`, `start(false)`, and `leaveLobby()`. Before every request, require the exact top Load Game lobby and scenario tab, the current revision and native-only selection token, the selected/server save identity, current authority, valid adjacent entry, and live button availability. Paths, save contents, and arbitrary metadata never cross JNI. Corrupt/incompatible-save dialogs make the lower deck inert through the normal top-window lifecycle.
- Android boundary: reuse the proven scenario gesture and layout contract with a Load-specific heading and action label. Pointer changes, cancellation, context/revision changes, pause/resume, display replacement, and presentation recreation clear pending input. Android never reads, deletes, renames, or parses saves.
- Automated acceptance: native coverage includes exact Load context action scoping, New Game difficulty isolation, malformed targets, stale revisions, adjacent-entry boundaries, and owner/authority/availability rejection. Android coverage retains stable IDs, bounds, same-control release, pointer/session/revision cancellation, localized resources, and New Game regressions.
- Non-goals: a full save roster payload, folder traversal, deletion, rename, overwrite, thumbnails, filesystem paths, and save parsing on Android.
- Required combined-candidate AYN Thor checks: browse first/middle/last compatible saves; verify exact upper selection and bounded summary; Load the selected save; Back to the exact Load menu; exercise corrupt/incompatible saves and an intervening modal; try rapid/stale/cross-control/multipointer input; toggle/reconnect the lower display and background/resume; then recheck New Game difficulty/navigation/start and upper touch/controller behavior.

## Slice 34 — Campaign scenario and starting-bonus setup

- Status: `hardware validated` on the same combined candidate and user device confirmation as Slice 33. Exact CI, artifact, and PR #20 promotion evidence are recorded in Current state; the merged product/build tree differs only in this backlog file.
- Behavior: when the exact non-gameplay campaign bonus screen is on top, the lower deck shows the bounded translated campaign and current scenario names, up to three native starting-bonus descriptions, Previous/Next accessible scenario controls, Start, and Back. The selected bonus is highlighted. Scenario and bonus changes follow the existing server lobby routes and refresh both displays.
- Native boundary: `CBonusSelection` owns publication and execution. It derives scenario navigation from `CampaignState::allScenarios()` plus `isAvailable()`, derives bonus labels from the same `CampaignBonus` values used by the upper UI, and invokes only `setCampaignMap`, `setCampaignBonus`, `startMap`, or `goBack`. MainGUI re-resolves the exact top owner and republishes immediately before accepting a revision-bound request. Gameplay `CCampaignInfoScreen`, videos, dialogs, and child options invalidate the deck through normal activation/deactivation.
- Bounded/failure behavior: the payload remains the existing title, status, and four bounded detail strings. At most three bonus descriptions are accepted; an unexpected larger bonus collection fails closed for bonus selection and Start while retaining safe scenario navigation and Back. Campaign resource names, paths, artwork, typed bonus objects, save/progress data, and descriptions never cross JNI.
- Android boundary: a dedicated stable action mapping reuses the proven scenario hit regions and gesture/session cancellation. IDs 0–35 remain unchanged; campaign IDs 36–42 cover Previous, Next, three exact bonus positions, Start, and Back. Campaign navigation and setup remain silent under the established haptic policy.
- Non-goals: lower-deck browsing of the preceding configurable `CCampaignScreen` campaign-set grid, custom-campaign file lists, cinematics, artwork, campaign descriptions, difficulty editing, Extra Options, restart, and in-game campaign information. Those distinct owners require later contracts rather than untrusted generic callbacks.
- Automated acceptance: native tests cover ID/mask parity, exact context scoping, stale revisions, malformed payload rejection, and unchanged lobby/main-menu IDs. Android checks cover stable mapping, the three-bonus bound, resources, hit-region reuse, and action-mask parity. Full owner execution and lifecycle restoration remain exact-candidate/device gates.
- Required exact-candidate AYN Thor checks: enter a campaign through each available upper campaign set; on the bonus screen compare campaign/scenario names and all bonuses; change each bonus and accessible scenario in both directions; Start and Back through their native routes; verify unavailable scenarios and missing/zero/three-bonus cases; open a video or child and confirm inert `UNKNOWN` plus exact restoration; try stale/rapid/cross-control/multipointer input; toggle/reconnect and background/resume; then repeat Slice 33 Load Game and existing Main/New Game/upper-input regressions.

## Slice 35 — Pre-game browser completion

- Status: `hardware validated` on candidate `f6182ae16bf83c18f4581a3f664ca8f6cc585603` and promoted through PR #21 as product commit `56da464ab1120cee5f1370e7cd17705db74ee6ec`. Implementation, focused source checks, independent review, and exact candidate CI are complete. Thor CI run [`36762403922`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36762403922) passed native preflight tests, ARM64 APK build, focused Android tests, package verification, checksum, receipt, and artifact upload. Artifact [`thor-candidate-arm64-36762403922`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36762403922/artifacts/11120050266) (ID `11120050266`) has independently verified ZIP SHA-256 `671df1c3d9b532ac523386c1be1fca654bace347f9599385e41d8de0989b9544`; the downloaded receipt, checksum file, and APK hash agree on APK SHA-256 `37b5bf2364c1e4ee1eeb9ae632817115218d9f8d2e3ae04d2a08459d401a382a`. The APK declares package `is.xyz.vcmi.thor`, version `1.8.0` (code `1800`), and ABI `arm64-v8a`. On 2026-09-30, ADB identified the connected device as `AYN Thor`; the verified APK installed in place with app data preserved, launched to `ActivityLauncher`, and had a running package process. The user then confirmed that all required Slice 35 hardware checks below passed on this exact APK: campaign and save browsing/selection, failure and rapid-input cases, display reconnect and background/resume, restoration, and upper touch/controller plus New Game regressions. The merged product commit changes only `AYN_THOR_BACKLOG.md` relative to the tested candidate, so its product/build tree is identical.
- Behavior: the exact top `CCampaignScreen` publishes only the current native campaign page, up to eight entries, with available and completed state. The lower deck selects an enabled entry through the existing campaign button route, changes pages through `switchPage()`, and closes through the normal owner route. The exact Load Game scenario tab publishes five compatible saves per page from the current filtered/sorted `SelectionTab::curItems`. Users can select a visible save, change pages, Load the selected authoritative save, or Back. The existing selected-save name, dimensions, player counts, and date remain visible.
- Native boundary: campaign config IDs, button identity, status, resource existence, current page, exact top owner, current context revision, and native-only ordered keys are rechecked before a campaign request. Load Game rechecks the exact top lobby and scenario tab, selection/list token, current authority, visible row identity, and live Load availability before `SelectionTab::selectAbs()`, `start(false)`, or `leaveLobby()`. Unsupported campaign configurations, oversize lists, stale pages, missing files, and changed save order fail closed. No native pointers, campaign resource names, or save paths cross JNI.
- Android boundary: one bounded browser payload carries page number, page count, numeric row targets, translated labels, and state bits. Campaign rows use two columns of four; Load Game uses five rows. The presentation uses one browser renderer and a context/revision/session-bound gesture that requires the same enabled control and target at pointer-down and pointer-up. Context, mask, page, list, pointer, lifecycle, and display changes cancel pending input. The deck remains silent under the menu haptic policy.
- Stable contract: `CAMPAIGN_BROWSER` is a new exact-owner context. Action IDs 43–49 are campaign Select, Previous Page, Next Page, Back, then Load browser Select, Previous Page, Next Page. Existing Load and Back IDs 27–28 remain unchanged. The highest mask bit is action 49 and remains within 64 bits.
- Bounds and non-goals: campaign rows ≤8, save rows ≤5, bounded text ≤128 bytes per row, and no lower-deck scanning/parsing, save deletion/rename/overwrite, folder traversal, thumbnail/artwork/video transport, campaign descriptions, or unrelated lobby options.
- Automated acceptance: native tests cover stable IDs and masks, context scoping, stale revision, wrong/disabled/invalid targets, native page/list token changes, and context publication bounds. Android tests cover row/page bounds, selected/completed/disabled state, first/final pages, cross-row and cross-page gestures, pointer/revision/session cancellation, resource parity, and existing New Game/Campaign bonus contracts. The permanent Thor workflow must run the new Android browser test explicitly.
- Regression risks: config ID order and disabled campaign handling, save sorting/filtering and selection identity, owner activation after child screens, list updates during a gesture, lower display recreation, and upper touch/controller independence.
- Required exact-candidate AYN Thor checklist: open each built-in campaign set, page both ways, verify enabled/disabled/completed rows, select an enabled campaign, complete the Slice 34 bonus/scenario route to Start, then Back and verify exact parent restoration; open Load Game → Single Player, browse first/middle/last save pages, select a save, verify upper selection and summary, Load, and Back to Load Game menu; exercise corrupt/incompatible saves and an intervening modal/video, stale/cross-row/multipointer input, lower display toggle/reconnect, background/resume, and upper touch/controller plus New Game regressions. Confirm all checks on the exact checksum-verified candidate before changing status to `hardware validated`.

## Slice 36 — Hero and Town dashboard navigation

- Status: `hardware validated` on corrected candidate `80a04c95a311cbab85ae117e8464e754808d71fe`, promoted through merged PR [`#22`](https://github.com/CapnChaosDK/vcmi_thor/pull/22) as product commit `d64617560020dd52fdb6825417b82b13382d7dea`. The merge differs from the tested candidate only in `AYN_THOR_BACKLOG.md`, `docs/AYN_THOR_BUILD_PLAYBOOK.md`, and `docs/AYN_THOR_DISCOVERY.md`; product/build code is identical. Initial candidate `e397251d5d64ba852cd6cca9c7243bc1583f76e9` passed Thor CI run [`36911711634`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36911711634); its artifact `thor-candidate-arm64-36911711634` (ID `11186663553`) had verified ZIP SHA-256 `52e754dd9df2f6a9467238fc09edba236615652877dffdf00487b3093f0ed98b` and APK SHA-256 `0de1a23893899993e64af270a9d8b9c90ac466aa447cddddc0686f38b7202976`. On 2026-10-01 it was installed on an AYN Thor with app data preserved. The user observed an active but inert Previous control on the first Hero and both navigation controls disabled on the second. Source inspection confirmed `getHeroSerial()` is one-based but `getHeroBySerial()` is zero-based; the initial availability and target calculations mixed those conventions. The corrected mapping and focused boundary tests are in exact candidate `80a04c95a311cbab85ae117e8464e754808d71fe`. Thor CI run [`36914423276`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/36914423276) passed preflight, ARM64 build, focused native and Android Thor tests, and package verification. Artifact `thor-candidate-arm64-36914423276` (ID `11188554140`) has verified ZIP SHA-256 `c44bf3431f14368c52b1ec449e5401af46197abfe58d8e6e6287a339dec0781f`; receipt, checksum file, and downloaded APK match SHA-256 `e23774eddd76e4b13c18aba17b829988319bfe800b29bf38ad92b8373c6a72f8`, package `is.xyz.vcmi.thor`, ABI `arm64-v8a`. ADB again identified the connected device as `AYN Thor`; `adb install -r -d` succeeded with app data preserved and the launcher was opened. The user confirmed Hero Previous/Next work on this corrected build. The user also confirmed Town Previous/Next, wrap, and Close work on this corrected build. The user subsequently confirmed the remaining Slice 36 hardware checklist passed on this exact installed candidate: child/modal restoration, rapid/stale/cross-control and extra-pointer input, lower display toggle/reconnect, background/resume, no ghost actions, and upper touch/controller, Hero portrait, and Adventure selection regressions.
- Behavior: both existing lower dashboards keep their information and Hero portrait, with a shared touch-sized Previous, Next, and Close row. Hero navigation follows the upper Hero list's visible serial order and window replacement route; its ends are disabled. Town navigation calls the upper Town list's `selectPrev()`/`selectNext()` routes, which clamp Previous at the first town and wrap Next to the first. Close uses each window's normal `close()` path so Hero opened from Town returns to Town, Hero opened from Adventure returns to Adventure, and Town returns to Adventure.
- Native boundary: IDs 50–52 are the one shared `WINDOW_PREVIOUS`, `WINDOW_NEXT`, `WINDOW_CLOSE` family; IDs 0–49 and their masks are stable. The active owner publishes the three availability bits and its current Hero/Town object ID as native-only context identity. `MainGUI` rechecks revision, exact context and top active owner, current subject identity, current action mask, and live list/roster position before executing. The request carries no pointer or target; Android only submits the action ID and revision. Navigation is outside haptic feedback.
- Android boundary: the common control geometry occupies the lower edge below the unchanged dashboard content. Disabled controls are visibly dimmed and inert. A gesture requires the same enabled control on down and up and binds to context, revision, presentation session, and pointer; cross-control release, extra pointers, cancellation, mask/context/revision change, presentation replacement, pause, and display detach clear pending input. Existing Adventure Hero/Town rows remain selection only.
- Focused acceptance: native tests assert stable masks through 52, exact context/availability/revision/target rejection, and subject changes invalidating the revision. Android tests assert the common geometry, action mapping, disabled control behavior, cross-control and pointer cancellation, and context/revision/session binding. The permanent Thor workflow explicitly runs the new Android test. Exact owner lifecycle and visible restoration require candidate/device checks.
- Risks: Hero window replacement momentarily reactivates its parent, Town Next wraps while Previous clamps, roster changes can invalidate an in-flight request, and a stale lower gesture could otherwise act on a different owner. The owner identity/revision checks and normal window routes are required to contain these risks.
- Required exact-candidate AYN Thor checklist: open Hero from Adventure and Town, navigate both ways, compare the lower details and portrait with the actual upper Hero, test first/last disabled controls and Close to the exact parent; open Town, test Previous at first and Next wrapping at last, compare all four lower details with the upper Town, and Close to Adventure. Open a child/modal and verify the deck is inert then restores; try rapid/stale, cross-control, and extra-pointer touches; toggle/reconnect the lower display and background/resume; confirm no ghost hit regions or extra actions and that upper touch/controller, Hero portrait, and Adventure row selection still work. Confirm the checklist on the checksum-verified exact candidate before marking hardware validated.

## Slice 37 — Town service launcher

- Status: `hardware validated` on candidate `344c60d3382c623519a054faa8fb60b09c868042`, promoted through merged PR #23 as product commit `1e587885e012b9223d1c01c7f675c2013bc5358e`. The exact CI, artifact, checksum, and 2026-10-02 AYN Thor confirmation are recorded in Current state below.
- Behavior: the active lower Town dashboard retains its bounded town summary and Previous/Next/Close controls, and adds five fixed service choices: Town Hall, Recruit, Tavern, Mage Guild, and Marketplace. Native availability disables absent, empty, allied, or otherwise unsupported services. One tap opens the same established upper Town child route; the child makes the lower deck inert through normal owner deactivation and closing it restores the exact Town dashboard.
- Stable contract and budget: IDs 0–52 remain unchanged. One new context-qualified `TOWN_OPEN_SERVICE = 53` action carries a typed target 0–4; no action ID is allocated per button. The existing 64-bit mask therefore retains IDs 54–64 for later slices. Town service targets are transported in the bounded five-row payload with enabled state and no native label; Android uses local resources.
- Native responsibility: `CCastleInterface` publishes the fixed service targets only for its exact current town. Hall is available for a locally owned town; Recruit additionally requires a recruitable dwelling stack; Tavern, Mage Guild, and Marketplace require their corresponding built structure. `MainGUI` refreshes and revalidates exact top/active owner, context revision, town identity and owned-list position, action bit, published enabled target, and target bounds before calling the same `CCastleBuildings` or `keyPressed` routes used by upper quick controls. Java never invokes a callback or mutates game state.
- Android responsibility: render five localized, touch-sized service controls above the unchanged navigation row. A gesture is bound to target, revision, presentation session, and pointer; disabled, cross-control, stale, multipointer, cancelled, detached, paused, or recreated input submits nothing. Context/action/browser updates clear pending service gestures.
- Automated acceptance: native tests cover ID/mask stability through 53, exact Town scoping, typed target bounds, published enabled membership, wrong-context and stale rejection, and haptic silence. Android tests cover exact five-row payload bounds, local geometry above navigation, enabled state, and revision/session/pointer/cross-row cancellation. The permanent workflow explicitly runs the new JVM test.
- Risks: service availability changing between render and tap, allied Town windows, empty recruitment pools, modded buildings, child windows briefly exposing their parent, stale browser state, layout crowding, and upper focus/controller regressions.
- Required exact-candidate AYN Thor checklist: verify all four Town summary values and navigation still match the upper Town; open each enabled service and compare it with the matching upper quick control; verify missing Tavern/Mage Guild/Marketplace and empty Recruit are disabled and inert; close every child/modal and confirm exact Town restoration; change buildings, creature availability, ownership, and town selection where practical and reject old rows; exercise rapid, cross-service, disabled, stale, cancelled, and multipointer input; toggle/reconnect the lower display and background/resume in Town and a child; then recheck upper touch/controller, Hero-from-Town restoration, Adventure selectors, and single-display fallback. Remain `awaiting hardware validation` until the checksum-verified exact candidate passes this list.

## Slice 38 — Town Hall construction browser

- Status: `hardware validated` on checksum-verified candidate `476ab0a2b6e8e3a4a66bd6fba57d0a7dbf0a726d`. Replacement Thor CI run [37108533848](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37108533848) passed native preflight, the ARM64 APK build, focused native Thor tests, focused Android Thor tests, and package verification. The verified package ID is `is.xyz.vcmi.thor`; APK SHA-256 is `e3bf21c8c529eeeb2189d866ba69fa293aa032444a2ba6c3e7928aa90fc01edc`. Artifact [thor-candidate-arm64-37108533848](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37108533848/artifacts/11269255996) has digest `sha256:d8714093957cb0d40d98af09e680a13b083d05a8ac386429b7d91a93d31cd7d9`. On 2026-10-03 this APK was installed in place and launched on the AYN Thor; ADB confirmed the app process remained active and recent startup logs had no Android runtime or native fatal errors. The user confirmed every required hardware check below passed on this exact checksum. The earlier compile failure in run [37052886819](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37052886819) was fixed by renaming the shadowing Java flag and guarding Hall-only native members/lifecycle overrides with `VCMI_ANDROID && TARGET_AYN_THOR`.
- Behavior: while the exact native `CHallInterface` is topmost, the lower Town Hall deck shows the active Town name and ordered construction choices represented by the upper Town Hall. Each row shows a translated name, built/buildable/unavailable state, and compact cost information from the same native building data. Android locally pages five rows and retains a local row selection. Build opens the ordinary native construction confirmation; Back follows the native Town Hall close route.
- Action and transport contract: IDs 0–53 remain unchanged. `TOWN_HALL_BUILD = 54` uses mask bit `1ULL << 53` and carries only one stable `BuildingID` published in the exact rendered revision. Shared `WINDOW_CLOSE = 52` is reused for Back. A distinct bounded town-hall payload carries up to 64 rows with UTF-8-bounded names/costs and built/buildable/unavailable state. Full membership and Town identity remain native-only; Android receives copied plain values. Oversize, duplicate, malformed, or wrong-context data fails closed. Paging and row selection allocate no actions and mutate no game state.
- Native responsibility: publish the exact `clientInfo.hallSlots` choices and order used by `CHallInterface` to build its upper rows. Before accepting Build, re-resolve the exact context and top owner, revision, current local-player/Town authority, published `BuildingID` membership, target bounds, built status, and live `canBuildStructure` result. The existing callback remains authoritative for prerequisites, construction-per-turn cap, resources, forbidden states, water, and other native conditions. A valid request opens the same `CBuildWindow`; modal/child transitions invalidate the lower controls through the normal window lifecycle. Semantic changes to Town, list, cost, row state, or actions advance revision; identical snapshots do not.
- Android responsibility: render immutable bounded snapshots with five local rows per page, retain selection only within the same context/revision/presentation session, and cancel pending Build input on revision/context/session/target changes, multipointer or cross-control release, cancellation, presentation replacement, detach/toggle, pause, and recreation. Built and unavailable rows remain visible but never dispatch Build. Build submits only selected `BuildingID` plus revision; Back uses action 52. Preserve the current haptic policy.
- Automated acceptance: native tests pin prior IDs/masks, action 54/context allow-list, bounded list and overflow, semantic revision equality/change, exact target membership, stale/wrong-context/wrong-Town/buildability rejection, current construction state, duplicate epochs, and child/modal top-owner rejection. Android JVM tests pin list validation, five-row first/middle/final paging, revision-scoped selection, built/unavailable Build gating, exact target mapping, gesture/session cancellation, Back, layout separation, and Slice 37 service regressions. Register new JVM coverage in the permanent Thor CI invocation.
- Risks: modded hall slot count/order, mismatch with upper `CHallInterface` rows, resource/prerequisite/build-cap changes during a gesture, allied Town screens, modal restoration, duplicate requests, layout crowding, and upper Town input/lifecycle regressions.
- Exact-candidate AYN Thor checklist (user confirmed all passed on 2026-10-03): open Town Hall from Slice 37; compare Town identity, order, names, states, and costs with the upper owner; select/build a valid row and confirm the ordinary upper construction result; verify built/unavailable rows are inert; change resources/prerequisites/build limit and Town identity; exercise first/middle/final pages where available; open/cancel the normal child/modal and confirm exact restoration with no stale Build; test rapid Build, cross-control, stale selection, second pointer, cancellation, detach/toggle, reconnect, pause/resume, and recreation; recheck Slice 37 services, Slice 36 Town Previous/Next/Close, upper touch/controller/mouse/keyboard, and single-display fallback. No duplicate builds, stale actions, focus loss, crashes, or duplicate presentation were reported.

## Slice 39 — Complete Town Recruitment Deck

- Status: `hardware validated`. Replacement candidate `702e312d530140414ad656133bac1388621e6c68` passed complete Thor CI run [`37143092020`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37143092020). [Artifact `thor-candidate-arm64-37143092020`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37143092020/artifacts/11280967229) has ZIP SHA-256 `b07e87bd3f18fff8600b3e273faeb46ec750b5e6e937d95a0e6557d1bb4635ad`; package `is.xyz.vcmi.thor`, ABI `arm64-v8a`; APK SHA-256 `3abff46707412ecd1e3b78319f208098c570aa3cf0a6a4f321545c86270cbdd0`, independently matching the downloaded checksum and receipt. On 2026-10-03 it was installed and launched on an AYN Thor over ADB; app PID `21211` was present with no app fatality in launch logs. The prior candidate `4604e0f54c068f0e42b90ddb644935f648145229` passed CI but failed hardware: opening Recruit crashed the native SDL thread with uncaught `std::out_of_range: vector`. `CGTownInstance::initObj` creates an extra live tier for Portal of Summoning Towns; `QuickRecruitmentWindow::refreshThorNativeState` indexed the shorter Town definition with that extra tier. The reviewed fix bounds Quick Recruitment card and refresh paths to shared tiers. On 2026-10-03 the user confirmed the full required checklist passed on the exact checksum-verified replacement candidate; Slice 39 is hardware validated.
- Behavior: while either exact Town recruitment window is topmost, the lower deck shows the Town name and a five-row creature list with installed-game creature art when available, translated names, stock, selected amount, maximum amount, costs, and local pagination. The Quick Recruitment deck tracks currently stocked tiers, rebuilds that roster when stock changes, supports independent amounts for several tiers, and cycles the same upgrade variants as its upper cards. The ordinary Town recruitment deck retains one native selected creature at a time. Unavailable choices are visibly dimmed and inert where the native window exposes them; Buy and Back use the native purchase and close paths.
- Scope: only `QuickRecruitmentWindow` opened through the Town interface's Recruit entry and `CRecruitmentWindow` backed by a `CGTownInstance`, the Town's ordinary upper Army, and its active `CCastleInterface` are supported. Quick Recruitment shortcuts opened from the Kingdom or map interfaces retain their upper-only behavior. Generic dwellings and other recruitment contexts remain outside this slice. No game rules, purchase decisions, coordinates, or proprietary artwork move to Android.
- Action and transport contract: IDs 0–54 remain unchanged. `RECRUITMENT_EDIT = 55` carries one published row target and typed operation (`SELECT_ROW`, amount step, minimum/maximum, or supported variant cycle). `RECRUITMENT_BUY = 56` carries no target. Existing `WINDOW_CLOSE = 52` is Back. A single immutable snapshot is bounded to 64 unique rows, 128 UTF-8 bytes per text field, 16 variants per row, and the native Army-size limit for published free capacity. Overflow, malformed rows, wrong mode/context, and stale revisions fail closed. Android pages locally in groups of five.
- Native responsibility: publish live stock, selected amount, maximum affordable amount, variant, translated costs, local-turn authority, and destination Army identity/capacity from the exact native owner. Each row reports whether the current Army can accept its selected creature under the existing slot, war-machine, and merge rules; Buy is enabled only when the native purchase path can accept a positive selection. Quick Buy retains the upper window's existing reverse-order placement behavior and may skip selected tiers that do not fit; this slice adds no multi-recruit transaction protocol. Refresh semantic revisions when stock, resources/affordability, variant, selection, Town, or Army capacity changes. `MainGUI` rechecks the context revision, exact active top window, Town, destination Army/capacity, published row and operation before applying edits through existing upper-window controls or calling the established Quick/Town recruitment purchase route. Never mutate game state from Java.
- Android responsibility: copy and validate the bounded snapshot, use the shared five-row dashboard and existing creature-asset cache, and keep row selection and paging local to the presentation. Submit only revision-bound typed edits or the single Buy/Close action. Bind touches to the same control, revision, presentation session, and pointer; clear pending input on revision/context changes, extra pointers, cancellation, pause, detach, toggle, reconnect, or recreation.
- Automated acceptance: native action/context parity and mask limits; typed-operation and amount bounds; exact Town/Army/window/capacity revalidation; semantic revision changes for stock, affordability, variants, selection, and capacity; malformed, duplicate, oversized, unaffordable, and stale requests; Android immutable-copy bounds, five-row first/middle/final paging, row and Buy gating, supported variant behavior, gesture/pointer/session cancellation, and visual-reference scoping. Register the Android JVM suite in permanent Thor CI and run focused native/Android checks where the documented toolchain permits.
- Risks: resource or stock changes during a gesture, changed Army capacity, selecting an unavailable creature, upgrade variants with different prices, modal restoration, stale lower actions, and interference with upper recruitment, controller, touch, or single-display behavior.
- Required exact-candidate AYN Thor checklist: open Quick Recruitment, including in a Town with Portal of Summoning, and confirm it opens without a crash, shows only the same normal recruitable tiers as the upper cards, and does not publish the extra portal tier. Compare each creature, stock, variant, allocation, and total cost with the upper cards; allocate several tiers, cycle available upgrades, adjust by each step and Min/Max, then Buy and confirm the ordinary result. Open ordinary Town recruitment, verify single selection, affordability, amount steps and Min/Max, purchase, and Back restoration. Change resources, stock, variants, Town/Army capacity, and selection while open; verify refreshed values, changing Quick tier rows, and inert unavailable dwelling choices. Test rapid/stale and cross-control touches, a second pointer and cancellation, modal restoration, display toggle/reconnect, background/resume and presentation recreation. Recheck Town services and navigation, upper touch/mouse/keyboard/controller, and single-display fallback; confirm no duplicate purchases, stale action, focus loss, or crash. The user confirmed the full checklist passed on 2026-10-03 for candidate `702e312d530140414ad656133bac1388621e6c68` with APK SHA-256 `3abff46707412ecd1e3b78319f208098c570aa3cf0a6a4f321545c86270cbdd0`.

## Slice 40 — Load and build confirmation completion

- Status: `hardware validated`; candidate `1c01f59d8704cc037bdb69d99089ca0dfefb984b` passed Thor CI run `37225453247` (native tests, Android tests, ARM64 build, package verification). Artifact `thor-candidate-arm64-37225453247` contains package `is.xyz.vcmi.thor`, APK SHA-256 `2d8e3fa8bd445bc1d34fea6f9d70d836df09cb6ced72ecee173c9937a9953a35`, and the validation receipt. The checksum was verified locally; the APK was installed and launched on an AYN Thor on 2026-10-04 with saves preserved. The user confirmed all requested Load Game checks passed on this exact candidate on 2026-10-04. Earlier candidates `f44ae7f1fbdbf7778ccba56be9607396175c7358`, `e846f973e2a2f5c936f81517551db3dd67e1db4c`, `f2b200fcdd6145319eb203d486e92c7331b030d4`, and `dfa5b699b398fdaa6ec492c9d19c98ffc348c2f7` passed CI but failed the Load Game hardware check described below.
- Behavior: Load Game keeps the current filtered/sorted five-row save browser, Previous/Next paging, selected-save details, Load, and Back. Load remains inert while the selected save is being applied to the authoritative lobby state, then follows the existing upper Start/Load availability and `CLobbyScreen::start(false)` route. Town Hall retains its Slice 38 browser and opens the normal `CBuildWindow`; the lower confirmation card completes that window with Buy/Cancel and restores Town Hall or Town through normal window activation.
- Load root cause and remediation: `SelectionTab::selectAbs()` calls the existing `setMapInfo()` route, which updates lobby state asynchronously. A sticky pending-save flag could keep Load disabled after a valid selection. The native remediation derives availability from the selected save matching the engine's authoritative lobby map identity; native action handling rechecks that identity and current start availability. On candidate `f44ae7f1fbdbf7778ccba56be9607396175c7358`, device diagnostics then showed `map=1 ready=1 button=1 pending=0`: native Load was available. Android's touch enablement mistakenly classified Load and Back controls as save rows because it checked against `MAX_ROWS` (64) instead of the browser's row-control range (1–8). The corrected boundary treats only actual row controls as rows. Java never loads a save.
- Confirmation contract: IDs 0–56 are unchanged. `WINDOW_CONFIRM = 57` uses mask bit `1ULL << 56`; existing `WINDOW_CLOSE = 52` is Cancel. `BUILD_CONFIRMATION` is published only by the exact top ordinary `CBuildWindow`, and retains native-only Town and Building identities. MainGUI refreshes live buildability, cost/state details, and Buy availability while that owner is topmost. Right-click informational build popups publish no executable context. Confirm rechecks the same window, Town, building, local turn/ownership, native buildability and Buy-button availability, then invokes the established `buyFunc()` path; Cancel uses the ordinary close route.
- Audit: root/New Game/Load/Campaign/Credits, scenario lobby, campaign browser/bonus, Town Hall, and Town-backed recruitment remain on their existing native terminal routes. The root Main Menu Quit choice still opens the existing upper-only Yes/No `CInfoWindow`. It remains a separate follow-up because `CInfoWindow` is shared by informational dialogs and has no semantic owner identifying this specific quit confirmation; publishing arbitrary dialogs as executable lower-deck actions would be unsafe. No separate feature-sized interface is added; upper-only services and save management stay future work.
- Android boundary: the lower confirmation card shows bounded translated Town/building/cost details, Buy and Cancel. Both controls require the same pointer, control, rendered revision and presentation session on down/up. Load Game Back may follow an action-state revision or browser update only while the same Back control remains enabled in the same context and presentation; it submits the current revision and MainGUI revalidates the top lobby owner. Repeating identical browser data does not cancel a current browser gesture. Context changes, a mask change that disables Back, pointer changes, cancellation, pause, detach, display reconnect and recreation clear pending gestures.
- Automated acceptance: native coverage pins IDs/masks, build-context identity retention, informational-popup exclusion, stale/duplicate request rejection, live authority/buildability and existing native purchase route; Load coverage proves disabling until the selected save identity matches the authoritative lobby map, with filtered page/selection identity and native Load availability. Android JVM coverage pins ID/context parity, confirmation hit/gesture cancellation, disabled Buy, Cancel, browser Load/Back routing, same-content browser publication, and Back retention across browser updates. Permanent Thor CI explicitly runs the Android suite and existing native Thor suite.
- Risks: lobby/server refresh ordering after save selection; resource, turn, ownership, prerequisite, build-limit or Town changes while confirmation is open; modal restoration and duplicate requests; presentation/lifecycle cancellation; upper input and single-display regressions.
- Hardware feedback: on candidate `dfa5b699b398fdaa6ec492c9d19c98ffc348c2f7`, building worked, but Load appeared disabled despite a save and enabled Back did not respond. Candidate `f2b200fcdd6145319eb203d486e92c7331b030d4` passed CI and was installed/launched. Live upper/lower screenshots on that candidate showed NEWGAME selected, the upper Load usable, and the lower Load disabled; the user confirmed lower Back and save-row taps gave no response. Candidate `e846f973e2a2f5c936f81517551db3dd67e1db4c` passed CI and was installed/launched; save-row selection worked, but lower Load and Back still failed. Candidate `f44ae7f1fbdbf7778ccba56be9607396175c7358` passed Thor CI run `37224656073`, with APK SHA-256 `1ac4490654721e8a6633777391ed55980e9fd970c73ee3514b2e0d149d0d490c`, and was installed on the Thor with game data preserved. The user confirmed lower Load disabled and lower Back failed. Its logs showed native Load availability and an Android Back hit at control 12, but Android incorrectly reported that control disabled and never queued action 28. Candidate `1c01f59d8704cc037bdb69d99089ca0dfefb984b` corrected the row-control boundary, passed CI, and was installed on 2026-10-04 with saves preserved. The user confirmed all requested Load Game checks passed on this exact candidate: selecting and loading a save, Back restoration, and row/page plus upper Load/Back behavior. This resolves the previously failing controls.
- Exact-candidate hardware checklist: complete Load Game from main menu to Adventure Map using the lower deck; page/select saves and compare details; verify Load is disabled for no valid save and during refresh; Load, Back restoration, and stale/changed-list/folder/multipointer/cross-control/detach/pause cases. In Town Hall select a buildable structure, verify cost/name, Confirm and construct using lower controls, Cancel back to Hall, and successful purchase through the normal Town lifecycle; change resources/buildability while open and test stale/rapid duplicate prevention. Toggle/reconnect, background/resume and recreate presentation. Recheck root/New Game/Campaign/Credits, lobby Start/Back/difficulty/scenario, campaign browser/bonus, recruitment Buy/Back, Town services/Hall, upper touch/mouse/keyboard/controller, and single-display behavior. Validate only the checksum-verified APK for the exact candidate SHA.

## Slice 41 — Complete AYN Thor pre-game menu system

- Status: `hardware validated` on candidate `c619685a5e00fa890f146ce263b275cc666b3ac4`. PR [#28](https://github.com/CapnChaosDK/vcmi_thor/pull/28) targets `ayn-thor-dual-screen`; PR workflow [37230816963](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37230816963) and permanent candidate workflow [37230815548](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37230815548) passed. Artifact `thor-candidate-arm64-37230815548` (ID `11313712484`) has ZIP SHA-256 `a08e367307a78779a10586202842443f5b6d17aa82f99f4817f63a777d6d0713`. Its receipt identifies package `is.xyz.vcmi.thor`, ABI `arm64-v8a`, and APK SHA-256 `ec1acaec891291a31034b30dccf668068392ba0ba582e45fee95106b4e5da12d`; the downloaded archive digest and APK checksum independently match. On 2026-10-05, the exact APK was installed and its on-device package checksum matched. Automated Thor verification passed the root/New Game/Load/Campaign/Credits/High Scores flows; New Game and Load Multiplayer menus and Hotseat/Host/Join child Back restoration; Online Lobby routing; scenario selection and Next; campaign browser/bonus navigation; Load save selection without loading; High Scores Reset cancellation; Quit cancellation and clean confirmed exit; lower display Back, cross-control release, and touch cancellation; and background/resume with the lower companion presentation reopening on display 4. The user confirmed the remaining exact-candidate hardware checklist passed on 2026-10-05, completing display detach/reconnect, Presentation recreation, physical upper touch/controller/keyboard checks, and single-display fallback. The original reported issue is resolved on this candidate: Multiplayer Selection is mirrored to the lower screen with Hotseat, Online Lobby, Host TCP, Join TCP, and Back. Earlier candidates `d37597333e25eea9246124b20567e1f485a522ca` and `166798771fb65ff9498bec45ad064d5408f7093c` failed native preflight and ARM64 compilation respectively; both causes were corrected.
- Audit matrix: `CMenuScreen`/`CMenuEntry` already cover root, New Game, Load Game, Campaign, and Credits choices; `CLobbyScreen`, `CCampaignScreen`, and campaign bonus/browser paths remain covered by Slices 31–35 and 40. `CHighScoreScreen` had four native controls without a Thor publication. `CMultiMode` had five native choices without a Thor publication. `CMultiPlayers`, `JoinScreen`, and `CSimpleJoinScreen` had native Back/Cancel callbacks not available below. The Tutorial missing-map information dialog and root Quit / High Scores Reset confirmations were upper-only. No dynamic server list, editable text, statistic browsing, or game setup was moved to Android.
- Behavior: expose Campaign Scores, Scenario Scores, Reset, and Exit through their existing native callbacks. Expose Hotseat, Online Lobby, Host TCP, Join TCP, and Cancel from `CMultiMode`, retaining whether the source was New Game or Load Game. Expose exact-owner Back/Cancel from immediate multiplayer child screens when the native button exists. Add lower OK only to the menu-origin missing-Tutorial-map dialog. Complete only root Quit and High Scores Reset with explicit semantic purpose and exact parent ownership. Existing root/New/Load/Campaign/Credits, Load browser, lobby, campaign browser/bonus, and Town Hall/build flows keep their current native routes.
- Native contract: preserve stable action IDs and masks 0–57. Reuse actions 31–35 for context-qualified `CMultiMode` choices; IDs 50/51/52 for High Scores page/Exit and child Back; ID 57/52 for exact Yes/No dialogs; and ID 52 for tutorial information close. Publish native-only modal purpose, source context, exact `CInfoWindow` identity, and immediate parent identity; never send native pointers through JNI. MainGUI rechecks rendered revision, action mask, active top owner, semantic type, source, exact parent, and enabled native buttons, then invokes the existing callback. Arbitrary `CInfoWindow` dialogs remain unsupported. Native modal identity changes the semantic revision so a replaced dialog rejects stale taps.
- Android contract: reuse the bounded menu card and existing two-control confirmation presentation. Quit and Reset show Yes/No; the missing Tutorial information context offers one OK control. Touch requires the same control, pointer, revision, and Presentation session on down/up; established lifecycle cancellation continues to apply.
- Deliberately unsupported: player-name editing and Continue in `CMultiPlayers`; address/port editing and Connect in `CSimpleJoinScreen`; discovery/search/server rows in `JoinScreen`; global online lobby behavior; High Scores statistic browsing/editing; arbitrary dialogs; random-map and player/faction setup; save management; Settings; Marketplace, Tavern, Mage Guild, and gameplay systems.
- Automated acceptance: native tests cover action/context mappings, menu modal purpose and source, exact owner/parent token matching, native-owner revision changes, allowed actions, stale revisions, disabled actions, and arbitrary-dialog rejection. Android tests cover context IDs, labels/action positions, child close mapping, Yes/No action mapping, and the shared control/pointer/revision/session gesture contract. `ThorMainMenuTest` and `ThorBuildConfirmationTest` already run in `.github/workflows/thor-ci.yml`; that workflow needs no expansion. The current local suites do not instantiate the full SDL window stack or execute the real `CButton` callbacks; the candidate build compiles those routes, and the exact-candidate hardware checklist below covers callback execution and restoration.
- Validation state: independent review is complete with no blockers; review findings on the Exit label and modal-owner typing were corrected. XML parsing, context-ID parity, backlog handoff checks, and `git diff --check` passed. This Windows host has no C++ compiler, Java runtime, or Gradle executable, so focused suites were not run locally. Thor CI passed native tests, ARM64 packaging, focused Android tests, and package verification for candidate `c619685a5e00fa890f146ce263b275cc666b3ac4`. The artifact ZIP digest and APK SHA-256 were checked against GitHub and the included receipt/checksum file. The exact APK was installed and its checksum verified on an AYN Thor; automated verification and the user-confirmed hardware checklist passed.
- Exact-candidate hardware checklist: on the checksum-verified candidate, automated verification exercised the root/New Game/Load/Campaign/Credits/High Scores routes, Multiplayer choices and child restoration, scenario and campaign/bonus browsers, save selection, Reset cancellation, Quit confirmation, lower-screen Back/cancellation, and background/resume. The empty Custom Campaign browser displayed no lower Back control; upper Back restored its parent. The Tutorial map is installed, so the missing-map dialog does not apply; gameplay was not started during automated verification. The user confirmed the remaining physical checks passed on 2026-10-05: lower-display detach/reconnect and Presentation recreation, upper touch/controller/keyboard regressions, and single-display fallback. APK SHA-256: `ec1acaec891291a31034b30dccf668068392ba0ba582e45fee95106b4e5da12d`.


## Slice 42 -- Complete Adventure Map navigation surface

- Status: `hardware validated` on candidate `21db5bd0b04c08ede9bcbdf7ba97859ed96fd20b`, APK SHA-256 `1387cddc394f59dc81c71fbaa82c6766493ea8c3ae0180bfd06d1c8f3220527b`. Implementation, independent review, both corrected CI jobs and the user-confirmed complete AYN Thor checklist passed. PR [#29](https://github.com/CapnChaosDK/vcmi_thor/pull/29) was merged/promoted on 2026-10-05 at `bc665bee993c86c4644f36930a1e020bbc4a90cc`. Only this backlog differs from the exact tested candidate; all historical candidate/CI/device receipts below are preserved.
- Candidate handoff (2026-10-05): reviewed implementation `5c5e49f4f31541b0cebb88d06d2f590e1bbae5c6` is published in PR [#29](https://github.com/CapnChaosDK/vcmi_thor/pull/29). A normal fast-forward advanced the permanent `ci/thor-candidate-validation` ref from `c619685a5e00fa890f146ce263b275cc666b3ac4` to that exact SHA and triggered push workflow [37355825514](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37355825514), observed `in_progress`. This receipt-only documentation update does not change the candidate product/build tree. No APK/checksum receipt or hardware result is available yet; do not promote before those gates pass.
- Initial candidate failure/remediation: run `37355825514` compiled and ran all 118 focused native tests; 117 passed, including all 13 new Adventure Map tests. The sole failure was the pre-existing `ThorActionTest.GameplayActionsUseExplicitMasks` assertion still expecting maximum action ID 57. Corrected its explicit maximum to 59 and extended the mask checks through IDs 58/59 (bits 57/58), preserving the existing 64-bit overflow checks. ARM64 packaging did not start because preflight failed. This is a test-contract correction, with no production behavior or hardware-checklist changes; the corrected candidate handoff follows separately.
- Corrected handoff (2026-10-05): static native/Java ID parity and corrected mask-contract checks passed, `git diff --check` passed, and independent review found no blockers or other stale maximum-57 assertions. Published fix `21db5bd0b04c08ede9bcbdf7ba97859ed96fd20b` to PR #29, then fast-forwarded the permanent candidate ref to that exact SHA. Push run [37356387245](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37356387245) was triggered and observed queued. The full native suite remains for this corrected CI run; no local native execution, package success or hardware success is claimed. This separate receipt update changes only the backlog.
- CI/artifact receipt (2026-10-05): corrected run [37356387245](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37356387245) completed successfully for exact candidate `21db5bd0b04c08ede9bcbdf7ba97859ed96fd20b`; native preflight, ARM64 APK build, focused Android tests, package verification and artifact upload passed. [Artifact `thor-candidate-arm64-37356387245`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37356387245/artifacts/11365241837) (ID `11365241837`) has GitHub-reported ZIP digest `86aedd6de436321477c7a7a06b2221fd363ec4cec39f748fc26067820adfb019`. Downloaded extracted receipt and checksum file independently match the APK SHA-256 `1387cddc394f59dc81c71fbaa82c6766493ea8c3ae0180bfd06d1c8f3220527b`; receipt identifies package `is.xyz.vcmi.thor` and ABI `arm64-v8a`. Local APK inspection also confirms that package and ABI. The receipt records 283 seconds for ARM64 build, 741/845 ccache hits (87.69%), 104 misses, and 1.5/3.0 GB cache size. The ZIP digest is reported from GitHub metadata; the extracted APK digest was recomputed locally. Artifact and receipts are retained in ignored `build-slice42-android/candidate-37356387245`. No installation or on-device result is claimed; the checksum-verified APK is ready for the checklist below. Receipt-only documentation updates preserve the candidate product/build tree.
- Installation/launch receipt (2026-10-05): ADB identified model `AYN Thor`, serial `42d0284`. Installation with `adb install -r -d` succeeded with app data preserved. The installed `base.apk` SHA-256 matches `1387cddc394f59dc81c71fbaa82c6766493ea8c3ae0180bfd06d1c8f3220527b`. The launcher displays exact candidate `21db5bd0b04c08ede9bcbdf7ba97859ed96fd20b`; its normal Play control launched the SDL game, with PID `26759` and the game intro visibly rendering. Direct shell launch of the unexported SDL Activity was rejected as expected, so Play was used. Installation/startup is verified only; Map behavior and the full checklist remain awaiting user hardware validation.
- Behavior: local Actions | Heroes | Towns | Map tabs. Map retains the normal frame/header, draws native fog-safe colors and the upper tile-coordinate viewport, and shows generic owned hero/town markers with selected state. Fit preserves aspect ratio with inert padding; Detail 2x/4x enlarge only the lower view. Navigate drag submits one final valid camera target on release; Pan drag moves only the lower view. A tap in either mode selects an unambiguous owned marker; a unique selected marker wins overlapping hits, otherwise ambiguity falls back to camera centering. Surface/Underground appears only for two-level supported maps and rejects the current-level no-op.
- Scope/non-goals: navigation and existing owned selection only. No movement, path creation/editing, destination selection, object visit, town entry, attack, generic object selection, enemy identity, hidden-information inference, stationary-object labels/details, long press, relationship filters, map editor, extra Activity, free-form/pinch zoom, Settings, Tavern, Mage Guild, or Marketplace.
- Native responsibility/architecture: the upper `CMinimapInstance` and Thor share `minimapTileColor` semantics. `cb->getTile(pos, false)` supplies only visible tiles; hidden tiles return black without evaluating terrain or object color. Callback-filtered visible objects preserve upper minimap color precedence. Only resulting RGB colors cross JNI, never terrain/object/fog/path/private source data or enemy identities. Markers use stable IDs, selected flags and `visitablePos()` from the existing local wandering-hero and owned-town rosters; context normalization checks membership and selected state against those rosters. MainGUI rechecks rendered revision/mask, exact active top Adventure owner, normal local turn/view authority, actual dimensions/levels/current level and decoded target. Camera requests call only `centerOnTile()` or `hotkeySwitchMapLevel()`; marker requests retain IDs 13/14 and `PlayerLocalState::setSelection`. No synthetic SDL input or new server mutation route exists.
- Android responsibility/architecture: a bounded color snapshot and activity-owned bitmap feed the same non-focus-stealing Presentation. One affine `ThorMapTransform` drives raster, tile-edge viewport, tile-center markers and floor/exclusive-edge hit testing. The controller retains valid Adventure tab/zoom/pan state across Presentation replacement; transient gestures stay session-local. Context/revision/mode/level changes, pointer replacement/second pointer, cancellation, size changes, pause, detach/replacement, recreation and display toggle cancel pending input. Map/control cross-release and leaving the valid map region fail closed. Pan clamps at map bounds; level/shape changes recenter local state on the native viewport, retaining bounded zoom. Leaving Adventure clears Map state. Accessibility descriptions identify Map, controls, level, viewport and markers.
- Hard bounds/representation: each signed dimension is 1-512, at most 262144 tiles and 786432 bytes (768 KiB) of exact row-major RGB24 for the current level. Supported level count is 1-2, with level strictly below count. Giant 252 is a VCMI preset, not an engine maximum; arbitrary JSON/mod dimensions and extra levels disable the whole Map surface without clipping or mislabeling. Existing tabs still work. At most eight heroes plus 64 towns (72 markers), six integers each `[existing selection action, stable ID, x, y, level, selected]`; IDs are unique, coordinates/levels bounded. Native validates before raster allocation/JNI, Java before copying/bitmap allocation. A bitmap is at most 1 MiB, with a bounded temporary 1 MiB ARGB conversion array; immutable colors and bitmap are reused rather than allocated during drawing.
- Action-ID budget: 0-57 unchanged; `ADVENTURE_CENTER_VIEW = 58` uses mask bit 57 and target `level * 262144 + y * 512 + x`; malformed, negative, out-of-map/other-level coordinates and unrelated payload fields reject. `ADVENTURE_SET_MAP_LEVEL = 59` uses mask bit 58 and typed level target 0/1 bounded against the actual map. IDs 60-64 remain unused. Zoom, pan, modes, tabs and drawing use no action IDs. Camera/level navigation and marker selection remain haptically silent.
- Refresh/revisions: native tile/fog/object changes, activation/player changes, level changes and the minimap hero-color setting dirty the color cache. Events coalesce until the next existing MainGUI refresh; exact RGB equality preserves content generation when colors did not change. Shared immutable RGB avoids map-sized copies in repeated context snapshots. Content/level and marker position/selection/roster changes advance the action revision. Camera tile rectangles are cosmetic, separately deduplicated/coalesced to at most ten publications per second; panning neither rebuilds nor retransmits RGB. Context/marker publications can reuse pixels via null RGB only for matching content generation, dimensions and level. Context/level transitions hide stale rendered map/markers until current-revision metadata arrives; cached pixels remain private to the controller for exact reuse.
- Automated coverage: 13 native tests cover ID/mask/free-budget/haptic contracts, shared fog/visible color semantics, signed dimensions/RGB bounds, marker types/counts/identities/coordinates, square/rectangular corners and viewport clipping/overflow, context/revision/mask/live owner/authority/dimension/level validation, malformed/unrelated fields, no-underground/current-level rejection, roster membership, content/marker revision and shared RGB identity. Android coverage exercises cache/payload bounds, controls/labels and the existing four-tab production wiring, square/rectangular transform/padding/exclusive edges, fixed zoom/pan, marker placement/selection/overlap, action mapping, revision/session/pointer/mode/level cancellation, cross-boundary release, retained local state and descriptions. Registered in the sole permanent Thor workflow. Pure tests do not instantiate the full SDL window stack or physical Android display lifecycle; real callback execution, focus and performance remain hardware gates.
- Validation/review: independent release review is complete; findings were fixed and the affected Java checks rerun. The unrelated Hero Meeting control-width regression was reverted, Pan-mode taps now retain marker/camera behavior, production release decisions were extracted and tested to pin one-shot dispatch, and unsupported roster checks now run before map-sized color allocation to avoid repeated failed builds. Local Java validation passed 14 map tests with a lightweight assertion harness (not the full Gradle/JUnit runner), and all 45 Thor Java classes compiled against Android SDK 35 with only Activity/NativeMethods boundary stubs, using installed JDK 25 and `--release 17`. The host emitted its known archive-close diagnostic after compiler success; full Gradle/JUnit remains CI. XML parsing, native/Java action parity and existing-ID preservation, JNI descriptor, visibility/camera-route and permanent-test-registration source checks passed; `git diff --check` passed. Native tests and full activity/JNI/package integration have not been run locally. Architecture review identified arbitrary mod sizes/extra levels, callback visibility, visitable positions, shared immutable colors and exact active/top owner validation. Local native execution is unavailable: no host compiler/WSL distribution, and installed NDK syntax checks stop at missing Boost headers. Linux/JDK 17 CI remains the authoritative native/package gate. The successful exact-candidate CI and subsequent user-confirmed hardware receipt are recorded above and below.
- Risks: callback/publication ordering, stale level/marker caches, rectangular/off-by-one hits, marker overlap, rapid stale input, pan/navigation usability, duplicate Presentation sessions, setting changes, unsupported mod-sized maps/rosters and worst-case semantic color refresh cost. The exact-candidate checklist passed by user confirmation; retain these regression checks for later product/build changes.

- Hardware confirmation (2026-10-05): after installation and on-device checksum verification of this exact candidate, the user confirmed "All passed" for the complete requested validation checklist. This covers map/fog/viewport accuracy and rectangular boundaries; Fit/Detail zoom and local pan; camera-only tap/drag navigation; levels and fresh pixels/markers; owned hero/town selection and roster updates; stale/rapid/cross-control/multipointer cancellation; modal/context restoration; display toggle/reconnect, background/resume and Presentation recreation; upper input/minimap/movement and single-display regressions; silent haptics and performance. No skipped checks or failures were reported. Receipt-only documentation changes since the tested candidate preserve its product/build tree.

Exact-candidate hardware checklist (passed; user confirmation on 2026-10-05 for the checksum-verified Slice 42 APK):

1. Load/start Adventure and open Map.
2. Verify Actions/Heroes/Towns still work and retain their layout semantics.
3. Compare lower terrain/fog/colors with the native upper minimap.
4. Test a rectangular map if available and verify aspect ratio.
5. Verify upper-camera viewport, including map boundaries.
6. Pan the upper map; confirm lower viewport refresh without color churn.
7. Tap center and all lower map edges; verify upper camera centering.
8. Confirm taps never move a hero or create/change a path.
9. Navigate-drag; one final valid release moves the upper camera once.
10. Verify padding/letterbox touches are inert.
11. Enter Detail mode.
12. Test Fit, Detail 2x and Detail 4x.
13. Pan the enlarged lower map to all boundaries in Pan mode.
14. Verify tile taps/overlays at every zoom/pan position.
15. Switch Surface/Underground below on a two-level map.
16. Confirm upper map changes level through its normal route.
17. Confirm no stale previous-level pixels or markers.
18. Reveal fog in ordinary gameplay; verify lower refresh.
19. Verify each authorized local hero position/level.
20. Verify selected hero marker.
21. Tap at least two hero markers; verify exact normal selection/centering.
22. Verify local town positions/levels and selected state.
23. Tap at least two town markers; verify normal selection without Town entry.
24. Test nearby/overlapping markers; verify unique-selected precedence or safe centering.
25. Recruit/add a hero; verify roster refresh.
26. Move a hero with upper gameplay; verify marker position refresh.
27. Capture/acquire/lose a town where practical; verify roster refresh.
28. Exercise rapid taps/stale state; no duplicate action executes.
29. Test map-to-control and control-to-map release.
30. Test second pointer, pointer replacement and cancellation.
31. Open Hero Window, Town, Battle and another modal; hit regions disappear and normal Adventure restoration occurs.
32. Toggle/detach/reconnect lower display; verify one restored Presentation.
33. Background/resume; no armed gesture survives.
34. Recreate Presentation; verify valid local state restoration and fresh native data.
35. Verify upper touch/mouse/keyboard/controller remain unaffected.
36. Verify native upper minimap still works.
37. Verify normal hero pathing/movement remains unchanged.
38. Verify single-display fallback.
39. Enable Thor haptics; navigation/selection follows the existing silent policy.
40. Watch for stutter, excessive refresh/allocation, memory issues, stale frames or duplicate Presentation behavior.

The user confirmed this full checklist passed for candidate `21db5bd0b04c08ede9bcbdf7ba97859ed96fd20b` and APK SHA-256 `1387cddc394f59dc81c71fbaa82c6766493ea8c3ae0180bfd06d1c8f3220527b`. Any later product/build change requires its own exact-candidate validation. Subsequent Slice 42 promotion through PR #29 is recorded in the status above.

## Slice 43 — Adventure Map information and exploration completion

- CI/install receipt (2026-10-08): Thor run [37821583630](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37821583630) passed both jobs for exact implementation `2541464c81fb8fbcfd238a1c2393300e440e5a87`, including focused native/Android tests, ARM64 build, package verification and artifact upload. Artifact `thor-candidate-arm64-37821583630` (ID `11569224922`, expires 2026-10-15) has independently verified ZIP SHA-256 `82135184796e3ef2b561c6d6ca6a3992cfe926a3dbcea7dc9e94c4b05af2d8ea`. Downloaded receipt, checksum file and recomputed APK SHA-256 agree: `7e084f9842808616c3b009aca35fbdd0dd94aa0b0d4ee5c81800394454dd4379`; package `is.xyz.vcmi.thor`, ABI `arm64-v8a`. The receipt records 329 seconds for ARM64 build and 741/845 ccache hits (87.69%). ADB identified the connected device as `AYN Thor`; in-place `install -r -d` succeeded with existing app data preserved. The installed `base.apk` independently matches that APK checksum. Launcher/game startup reached the visible Heroes III main menu and startup logs identify this exact implementation SHA. After on-device testing, the user confirmed “All passed” for the complete Slice 43 hardware checklist below on this exact APK and SHA-256. Artifacts/receipts are retained in ignored `build-slice42-android/candidate-37821583630`.
- Initial candidate handoff (2026-10-08): reviewed implementation `2541464c81fb8fbcfd238a1c2393300e440e5a87` is published in PR [#30](https://github.com/CapnChaosDK/vcmi_thor/pull/30). After fetching and verifying the fork/current candidate ref and clean tree, a normal fast-forward advanced permanent `ci/thor-candidate-validation` from `21db5bd0b04c08ede9bcbdf7ba97859ed96fd20b` to this exact SHA. Push workflow [37821583630](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37821583630) was triggered and observed `in_progress`; the remote ref independently matched the implementation SHA at handoff. CI, package, checksum and hardware gates were pending then; their completed receipts are recorded above and below. This separate handoff receipt changes only the backlog and does not advance the CI candidate to a different product/build tree.
- Status: `hardware validated` on exact candidate `2541464c81fb8fbcfd238a1c2393300e440e5a87`, APK SHA-256 `7e084f9842808616c3b009aca35fbdd0dd94aa0b0d4ee5c81800394454dd4379`. The user confirmed all hardware checks passed on 2026-10-08. PR #30 is open for product review; no product merge/promotion is claimed.
- Contract: extend the existing Map surface with bounded native-authored visible stationary-object information, generic categories, deterministic density handling and local long-press inspection. Keep owned hero/town selection, viewport, Fit/Detail 2x/4x, Pan/Navigate and Surface/Underground. No movement, path creation/editing, destination confirmation, attack, visit, Town entry, hidden inference, arbitrary object internals, pinch zoom or editor support.
- Authority: native callback visibility gates both the object and visitable tile, re-resolves stable IDs, and supplies only the same player-visible text used by ordinary Adventure hover. Heroes/enemy towns and unsupported object groups receive no stationary inspection record. Records are immutable and participate in the existing semantic snapshot revision independently of RGB changes. Android may cluster, filter and inspect the supplied records; it never resolves game objects or executes object interactions.
- Transport/action budget: use the existing map publication, immutable color caching and lifecycle/session contract. Allocate zero new global actions; IDs 13/14 retain owned roster selection, 58 retains camera centering and 59 retains native level switching. IDs 60–64 remain unused. Filters and inspection are Android-local presentation state.
- Acceptance: visible information withdraws after fog/object/context changes, additions/removals/property changes republish even when pixels match, malformed/oversized payloads fail closed, unsupported objects fall back safely, and dense marker areas never select an arbitrary object. Rendering and hits share Slice 42's affine transform at Fit/2x/4x on rectangular maps. Inspection cannot submit a gameplay request. All pointer/revision/session/context, detach/replacement/recreation, pause/resume and panel-toggle transitions cancel pending inspection and clear stale text.
- Resulting behavior/bounds: at most 1024 current-level objects sorted by stable ID; five integer fields and one strict UTF-8 hover label of at most 256 bytes each. Overflow keeps the first supported visible IDs and displays a limit hint. Empty/invalid/oversized labels use a public object-name then generic fallback; JNI converts validated UTF-8 to UTF-16 without losing supplementary characters. Connected marker clusters use transformed visible centers, deterministic identity order and count/zoom guidance for ambiguity. A held release of at least 500 ms inspects locally; it suppresses selection/camera dispatch even on empty or ambiguous hits. The filter cycles All/Resources/Mines/Dwellings/Travel/Sites and remains controller-local across Presentation recreation. Owned markers render above stationary markers. Clusters are cached by snapshot/transform/filter, and cosmetic viewport updates retain inspection. Information refreshes immediately on map/fog/new-object/property events and at a 250 ms cadence for other hover-text changes; RGB equality still preserves the existing color cache.
- Automated coverage: five added native contract tests cover the production publication eligibility boundary, object/tile visibility and fog withdrawal before label reads, wrong levels/unsupported groups, IDs/add-remove-change, deterministic overflow, strict Unicode/label/payload bounds, and semantic revision changes without RGB churn. Existing native tests retain roster ownership, stale-action, map/fog-color and rectangular-coordinate contracts. Five added Android tests cover defensive copying/payload bounds, Unicode byte limits, connected overlaps and filtered transforms at Fit/2x/4x on a rectangular map, offscreen markers, held-release consumption, revision/session/pointer/count/level/mode cancellation and information replacement/withdrawal with cached RGB. Both suites use the existing permanent CI filters; no workflow was added or changed.
- Local validation: 19 Adventure Map tests passed using the local Java assertion harness (14 existing, five added). All 45 Thor Java source classes compiled cleanly against the Android API with generated resource and Activity/NativeMethods boundary stubs (installed JDK, exit 0; deprecation note only); the map assertion harness then passed all 19 tests. A read-only compiler rerun outside the sandbox resolved its JAR-close permission diagnostic. Android resource XML/all Thor string references, JNI wire descriptor/wiring, unchanged action-ID budget and permanent-test registration checks passed. Native execution and full activity/JNI/Gradle/ARM64 package integration were deferred locally to Linux/JDK 17 CI; its subsequent pass is recorded in the receipt above. This Windows host has no usable host compiler/Boost build environment. Focused helper tests do not instantiate live game callbacks/windows or physical displays. `git diff --check` passed; final status/stat/complete diff and new-file inventory were inspected.
- Independent release review: complete, no remaining blockers. Fixed findings include testing the actual native object/tile visibility boundary and deterministic limit before label reads, ensuring new native suites match the existing CI filter, retaining cluster/panel caches across cosmetic viewport updates, drawing owned markers above generic markers, and bounding long-label rendering. Strict label validation stays independent of the engine text library in the focused native transport header. Physical layout/focus/lifecycle and dense-map performance remain exact-candidate hardware gates.

Exact-candidate AYN Thor hardware checklist (user confirmed all passed on 2026-10-08 for the installed APK SHA-256 above):

1. Compare visible Resources/Mines/Dwellings/Travel/Sites and inspection text with native Adventure hover, including fog boundaries, reveal/withdrawal, collected/removed objects and changed visited/owner state. Hidden, unsupported and enemy hero/town information must remain absent.
2. Inspect isolated and dense/overlapping objects at Fit, Detail 2x/4x, after local pan, on both map levels and a rectangular map. Cluster counts must be deterministic; ambiguous clusters must not invent an object choice. Long-press inspection must not move a hero, edit a path, visit, attack or enter a town.
3. Exercise local filters, owned hero/town selection, viewport, Pan/Navigate, camera centering and Surface/Underground; verify the Slice 42 behavior and action silence remain intact.
4. Try rapid/stale input, revision changes during a hold, moved holds, second/replaced pointers, cancellation and releases across map/control boundaries. No stale panel or later native request may survive.
5. Open/close Hero, Town, Battle and modals; toggle/reconnect the lower display, background/resume and recreate the Presentation. Fresh information must restore through the normal owner, with one supplementary presentation and no retained armed gesture.
6. Verify upper touch/keyboard/controller, native minimap and normal pathing/movement, single-display fallback, and dense/large-map refresh performance without stutter or repeated map-sized allocation.

## Slice 44A — Complete Hero Management Experience

- Status: `hardware validated` on exact candidate `922c93524a17d386bbc63ef363c74d26fe6db973`, APK SHA-256 `7c96d91f632e0311c3e37ff1d2417c00148d5301bcedafa681f271890d70ca6f`; implementation commit `922c93524a17d386bbc63ef363c74d26fe6db973` is published in PR [#31](https://github.com/CapnChaosDK/vcmi_thor/pull/31), based on the fetched product branch at `2c969d9d42995fbc76db4afc66b46f51854f3535` (Slice 43 merge).
- User-visible behavior: Hero Window keeps its lower information card and Previous/Next/Close controls, and adds Overview, Army, and Artifacts tabs. Overview shows portrait, hero name, level/class, specialty name, four primary attributes, mana, experience, morale, luck, and bounded translated secondary-skill names/levels. Army presents all seven slots and supports native stack move, merge, and swap by selecting a source then any other occupied or empty destination. Artifacts presents 19 equipped slots and up to 64 backpack positions over six-row pages; when space remains, the final row is the exact next append destination. Selecting an occupied unlocked source then a destination requests an ordinary artifact transfer or swap.
- Native boundary: `CHeroWindow` publishes one bounded snapshot for its exact active hero. The context owner, hero identity, active/top window, local turn/ownership, revision, action mask, exact source/destination slots and native legality are rechecked before using `CExchangeController` or `swapArtifactsRequest`. IDs 60 and 61 are context-qualified Hero Window stack and artifact pair actions; IDs 0–59 retain their meanings and 62–64 stay unused. Artifact pairs are bounded to the maximum of 83 rows and separately checked against the actual published vector length. Backpacks over the transport limit disable lower mutation actions. `ArrangeStacks` and artifact `PackageApplied` results release the matching per-window pending request; garrison refresh republishes the exact current army while keeping subsequent lower mutations disabled until completion. No game state or legality decision is delegated to Java.
- Android boundary: the presentation copies immutable, shape-checked arrays, retains tab/page only for the same hero, and clears source selection and touch sequences on revision/context/pointer/lifecycle replacement. Local two-tap selection never changes the upper SDL or controller path. Player-installed creature/artifact/portrait visuals use the existing bounded cache with generic text fallback.
- Child interaction and exclusions: Hero Window's existing native parent/child stack continues to own modal restoration. Spellbook casting, map-targeting spells, lower-screen stack splitting, full biography/specialty-description popups, and child-window launch controls remain on existing upper-screen routes; the lower deck does not display nonfunctional controls or create a second spell/targeting subsystem. Invalid native moves are rejected and the refreshed snapshot clears the pending selection.
- Focused acceptance: native action IDs/masks, pair encoding, exact context/revision/owner and live-slot validation, artifact payload-length boundary, snapshot normalization/clearing and identity changes; Android defensive-copy/bounds/pair tests and Hero Window view wiring. Existing Hero Meeting army/artifact and navigation coverage stays registered in the sole Thor workflow.
- Regression risks: empty army destinations, stack merge/swap legality, removed or changed artifacts, backpack paging and append destinations, upper artifact pickup, rapidly changing heroes, nested dialog restoration, touch cancellation, stale requests, display recreation, and upper focus/controller interference.
- Local validation (2026-10-08): `git diff --check` passed; Android `strings.xml` parsed; native/Android action ID parity, JNI management method descriptor/wiring, resource references, and permanent Android test registration were checked statically. The initial Android Gradle attempt could not locate Java on PATH. Follow-up validation found Android Studio's JBR 25.0.2: all 47 Thor production Java sources compile with `javac --release 17` against the existing Android API jar and minimal Activity/NativeMethods/resource boundary stubs, and all 123 tests across the 23 existing Thor JUnit classes pass. This isolated check is not a full Gradle application build; the Linux/JDK 17 candidate remains authoritative. Native Thor tests/build could not run locally because no native build toolchain is available. No APK checksum or device result is asserted.
- Initial independent release review (2026-10-08, before candidate failures): complete, no actionable findings in that pass. The reviewer specifically checked request ID semantics, `PackageApplied` routing, pending-state restoration after success/rejection, and preservation of Hero Meeting callbacks. Earlier findings on stale action-ID expectations and visual asset collection were fixed and covered by focused native tests; no runtime test was available on this host.
- Delivery status (updated 2026-10-09): implementation commits are published in PR #31 on `codex/slice-44a-hero-management`; exact candidate `922c93524a17d386bbc63ef363c74d26fe6db973` is on permanent `ci/thor-candidate-validation`. PR runs 285 and 286 were canceled when newer pull-request sync requests superseded them. PR runs 287, 289 and 292 [37832646013](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37832646013) passed Thor preflight, including focused native tests; the ARM64 job is skipped for pull requests by design. Candidate run [37831281939](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37831281939) failed compiling `client/windows/CHeroWindow.cpp` because `CArtifact` was only forward-declared; commit `4925d3d` added its definition. Candidate run [37832563177](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37832563177) then found the analogous incomplete `CSpell` type when naming scroll spells. Commit `66212f0` adds `CSpell.h` and the directly used `CArtifactInstance.h`. Candidate run [37834059649](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37834059649) passed native compilation but failed Android compilation because the outer Presentation omitted its Hero Management forwarding method. Follow-up remediation adds the forwarding method and restores the cached snapshot after display recreation, clears touch/selection state on dismissal, detach and invisibility, and rejects releases from obsolete presentation sessions. Local execution of the entire Thor JUnit suite also caught and corrected an outdated recruitment asset-reference call signature and an artifact-pair expectation; the native decoder confirms `(0, 1)` encodes as `1`. Independent review of the lifecycle remediation found no remaining actionable issues. Remediation commit `922c93524a17d386bbc63ef363c74d26fe6db973` is published and both remote refs were verified at that SHA. Candidate run 296 [37837129116](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37837129116) passed preflight, ARM64 build, focused native and Android tests, package verification, and artifact upload for exact SHA `922c93524a17d386bbc63ef363c74d26fe6db973`. Artifact `thor-candidate-arm64-37837129116` (GitHub artifact ID `11576726996`) has verified ZIP SHA-256 `50d254ed4280115a6e91e6bd06aec1b2c5032da8917371de4892fa8edda22506`; receipt and recomputed APK SHA-256 agree at `7c96d91f632e0311c3e37ff1d2417c00148d5301bcedafa681f271890d70ca6f`; package is `is.xyz.vcmi.thor`, ABI `arm64-v8a`. On 2026-10-09 ADB connected to model `AYN Thor` after the service restart. The APK was installed in place, launched, and its process/activity verified. The installed `base.apk` SHA-256 matches the artifact. On 2026-10-09, the user confirmed all eight hardware checklist items passed on this exact candidate SHA and APK checksum. Slice 44A is hardware validated; no product merge or promotion is claimed.

### Required AYN Thor hardware checklist

User confirmation (2026-10-09): all eight checks below passed on candidate `922c93524a17d386bbc63ef363c74d26fe6db973` with APK SHA-256 `7c96d91f632e0311c3e37ff1d2417c00148d5301bcedafa681f271890d70ca6f`.

1. Open several heroes and compare portrait, name, class/level, primary attributes, mana/experience, morale/luck, specialty name, and secondary skills with the upper Hero Window.
2. Verify Previous/Next/Close across the first, middle, and last heroes; return from a native child/modal and confirm the exact parent hero is restored.
3. On Army, move a stack into an empty slot, merge compatible stacks, swap different stacks, and try invalid/last-army cases. Confirm the normal upper army and server result stay authoritative.
4. On Artifacts, compare equipped slots and every backpack page; move a valid artifact to equipment and backpack, swap compatible items, and check empty, locked, incompatible, combined, and immovable cases.
5. Change hero/equipment on the upper screen between lower taps; rapidly double-tap and use additional/replaced pointers. No stale or duplicate operation may execute.
6. Exercise Hero Meeting army and artifact behavior, then Adventure, Town, Battle, and modal restoration.
7. With Hero Window already open, toggle/reconnect the lower display, recreate the presentation, and background/resume; verify the cached hero snapshot returns immediately, and no retained source selection or release from the old display executes an action.
8. Verify upper touch, keyboard, and controller behavior and single-display fallback remain unchanged.

## Slice 44B — Complete Town Management Experience

- Status: `awaiting hardware validation` on corrected candidate `5d3aec149de2536b56ff9bb683f788d9713e1ced`, published to the permanent candidate ref; replacement Thor CI run [37979742052](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37979742052) passed preflight, focused native/Android tests, ARM64 packaging, and package verification. Initial candidate `f4830e898433d382ffeabf64bfce5b907dd541a4` failed run [37978148703](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/37978148703): native preflight passed, but ARM64 compilation stopped in `CCastleInterface` before Android tests or APK generation. The implementation baseline is the exact hardware-tested Slice 44A candidate `922c93524a17d386bbc63ef363c74d26fe6db973` (APK SHA-256 `7c96d91f632e0311c3e37ff1d2417c00148d5301bcedafa681f271890d70ca6f`). The local review checkout `0fe43ef311f6fdf6797802bc26f8f14146fa37bf` differs from that candidate only in backlog receipt text; no Slice 44A product/build changes are being rebuilt. Dependent review PR [#32](https://github.com/CapnChaosDK/vcmi_thor/pull/32) targets the Slice 44A review branch; merge PR #31 before product promotion.
- User-visible behavior: the active Town Window lower deck keeps its Town overview and navigation, adds Overview, Army, and Services tabs, and presents the exact garrison and visiting-hero stack slots when authorized. The Services tab reuses the existing Town Hall, quick Recruit, Tavern, Mage Guild, and Marketplace launcher. Town Hall/build confirmation and both existing Town recruitment owners remain the purchase paths.
- Native boundary: `CCastleInterface` publishes bounded Town/army identities and visible stack labels/counts only for the local player's Town. Action 62 encodes a source and destination across the 14 visible slots (target range 0–195; identical positions are rejected); native rechecks exact Town owner/window, local turn, visiting-hero identity, snapshot revision, current stack identities/counts, pending state, and controller legality before `CExchangeController` submits the normal merge/swap/move request. One request may be pending per Town Window; `ArrangeStacks` completion republishes current state and releases it. Action IDs 0–61 retain their meaning and the 64-bit mask limit remains unchanged.
- Android boundary: Town army arrays are fixed at seven slots per side and defensively copied. Android retains the selected tab for the same Town, clears source selection on each semantic refresh and presentation lifecycle transition, and submits only a revision-bound source-side/source-slot/destination-side/destination-slot target. It does not compute transfer legality. Missing visiting heroes show empty slots and disable transfer. Services and Town tab hit regions are distinct and revision/session/pointer scoped.
- Existing feature reuse: construction and quick/dwelling recruitment continue through the Slice 38–40 and Slice 39 owners and callbacks; service children retain the ordinary VCMI lifecycle; previous/next/close retain Slice 36 behavior. No Java construction, recruitment, trade, or spell rules are introduced; no lower-screen stack split is added.
- Focused tests: action 62 ID/mask and pair bounds, Town snapshot/slot validity, stale revision and owner/availability checks, Android defensive-copy/zero-roster/absent-visitor behavior, directional target encoding, and permanent Thor CI test registration. Full native/Android regression and candidate/device status will be recorded from actual results.
- Failure review (2026-10-09): fixed anonymous-publisher access to the private pending request through a const owner query, and used `.get()` for the top-window/raw-owner identity check. Independent review also caught Town ownership/tab drawing in the Hero header; it now belongs to the Town renderer, so Overview cells cannot overlap Army/Services and Hero status is restored. Corrected the absent-visitor test to expect the protocol's `-1` creature sentinel. All 126 Thor Java model/gesture JUnit tests passed locally with cached JUnit 4.13.2 and a temporary resource constant stub. The full Presentation compiled with Java 17 API targeting against Android API 35 and temporary resource/native-bridge stubs; renderer isolation, strings XML, and diff checks passed. Full ARM64 packaging remains the candidate CI gate.
- Regression risks: the garrison army may be the Town itself or a garrison hero; a visitor may depart or change ownership; last-stack restrictions and server rejection must clear pending state; Town capture or presentation replacement must invalidate gestures; existing Recruit vector bounds and upper-screen touch/controller/focus must remain intact.
- Candidate receipt (2026-10-09): artifact `thor-candidate-arm64-37979742052` (ID `11640053518`), package `is.xyz.vcmi.thor`, ABI `arm64-v8a`; artifact ZIP SHA-256 `fe3b6c63cd34b9f6266f2ef3d80abe650323d31c5ca8fb9cb5b5f644a43b52a7`; APK SHA-256 `9bb42942e2a6c6100376af871561ad52878229fd7c417c82c032bc483e6a609d`. Downloaded ZIP, APK checksum file, and JSON receipt agree with the exact candidate. The receipt records 740 ccache hits out of 845 calls (87.57%), 1.7 GB of 3 GB cache, and a 226-second ARM64 build.
- Device installation (2026-10-09): connected AYN Thor identified through ADB; checksum-verified APK installed in place successfully, preserving app data. Launched through the ordinary launcher Play button; `VcmiSDLActivity` became resumed, process 27576 remained running, native content initialization completed, and the Heroes III intro rendered. This verifies installation and startup only.
- Hardware status: `awaiting hardware validation` on candidate `5d3aec149de2536b56ff9bb683f788d9713e1ced` and the APK checksum above. The user has not yet confirmed the Slice 44B behavior checklist; no device behavior pass or product promotion is claimed.

### Required AYN Thor checklist for the exact Slice 44B candidate

1. Compare Town name, faction, local ownership, Town Hall level/build progress, gold income, garrison hero, and visiting hero with the upper Town Window.
2. Switch Overview, Army, and Services; verify tab retention for the same Town and reset after changing Town.
3. Use Previous/Next/Close across first, middle, and last owned Towns and restore from every child window/modal.
4. Browse Town Hall availability, build and cancel through the native confirmation, then verify resources/build status and duplicate-tap behavior.
5. Recruit from Town quick Recruit; exercise zero stock, variant creatures, low resources, full roster, repeated entry, and existing dwelling recruitment. Recheck the historical Recruit crash fix.
6. Inspect both armies, move a stack to an empty slot, merge matching stacks, swap distinct stacks, and verify last-required-stack handling.
7. Check no visitor, empty garrison, full hero army, enemy visitor, rejected/stale request, rapid taps, and changing stacks between taps.
8. Open and close Tavern, Mage Guild, and Marketplace; verify disabled states, normal native behavior, resource refresh, and exact Town restoration.
9. Toggle/reconnect the lower display, background/resume, and recreate Presentation during selection or pending transfer; no old tap may execute and controls must recover after rejection.
10. Recheck upper touch, keyboard, controller/focus, Hero Window, Adventure, Battle, Hero Meeting, and single-display fallback.

## Slice 45 — Complete Adventure Movement

- Status: `hardware validated` on exact candidate `c3362b7f30bf32d8c3c7ebe6b0bd1846c8dad839`, APK SHA-256 `7182351a2692cfaf3cfd1f4aeec3c7611a5bec354afc3f4299f26a7f51adde88`. Implementation is based on the complete Slice 44B tip, preserving Hero/Town management and all previous hardware/CI receipts. Historical handoff/failure records below remain historical; the successful candidate receipt is authoritative for the current build.
- Delivery receipt (2026-10-17): reviewed implementation `f7786f54b531cfb0118eb8304f74cf79d109668a` is published on `codex/slice-45-adventure-movement` in stacked PR [#33](https://github.com/CapnChaosDK/vcmi_thor/pull/33), targeting `codex/slice-44b-town-management`. The permanent `ci/thor-candidate-validation` branch was fast-forwarded from `5d3aec149de2536b56ff9bb683f788d9713e1ced` to that exact implementation SHA; both remote refs were independently verified. Thor CI run [39059556003](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39059556003) is `in progress` at handoff for that exact SHA. No CI pass, artifact/checksum, hardware result or product merge is claimed. This receipt-only documentation follow-up does not change the candidate product/build tree.
- Failure/remediation (2026-10-17): run [39059556003](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39059556003) subsequently failed native preflight: compilation succeeded and 142 of 143 tests passed. `ThorActionMovementTest.StopUsesNativePendingPredicateDuringAnimationAndRejectsRepeats` reused a live hero fixture after advancing its position/budget, then expected a Plan rejection of `UNAVAILABLE`; the origin-bound validator correctly returned `INVALID_TARGET` first. The corrected fixture asserts `UNAVAILABLE` before advancement and separately asserts `INVALID_TARGET` after advancement, while retaining coalesced-progress Stop acceptance, restarted-journey rejection and duplicate/pending Stop coverage. Production validation is unchanged; ARM64 packaging was skipped because preflight failed. A new exact candidate will rerun the same permanent gates; no APK or device result exists for the failed run.
- Corrected candidate receipt (2026-10-17): independent review approved the test correction with no production/gate changes; `git diff --check` passed. Commit `c3362b7f30bf32d8c3c7ebe6b0bd1846c8dad839` is published in PR #33, and the permanent candidate ref was fast-forwarded to that exact SHA; both remote refs were verified. Replacement run [39059842850](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39059842850) passed **Thor preflight**, including the focused native suite; its dependent ARM64 job is queued/running at handoff. Full-package status remains `awaiting CI`; hardware validation remains pending. No artifact, checksum or device pass is claimed.
- Successful candidate receipt (2026-10-17): run [39059842850](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39059842850), run number 304, completed successfully for exact candidate `c3362b7f30bf32d8c3c7ebe6b0bd1846c8dad839`. Both native preflight and ARM64 candidate jobs passed, including focused native/Android tests and package verification. Artifact `thor-candidate-arm64-39059842850` (ID `12111462332`) was downloaded into the ignored build directory; its recomputed ZIP SHA-256 matches GitHub's digest `9a34c9eb23831ee3c990acb632e3c929ad265fccbe4595f6f014c1cb73b2d9c9`. The receipt, included checksum file and recomputed APK SHA-256 agree at `7182351a2692cfaf3cfd1f4aeec3c7611a5bec354afc3f4299f26a7f51adde88`. Local APK inspection independently confirms package `is.xyz.vcmi.thor`, version `1.8.0`/1800 and ABI `arm64-v8a`. The receipt records a cold build with 0/845 ccache hits and 1533 seconds of ARM64 compilation. Hardware behavior has not been confirmed for this APK; no installation, device pass or promotion is claimed.
- Device installation (2026-10-17): connected through the user-supplied current wireless-debugging address and confirmed model `AYN Thor`. After rechecking the local APK checksum, `adb install -r -d` succeeded, preserving package data. The installed `base.apk` SHA-256 independently matches `7182351a2692cfaf3cfd1f4aeec3c7611a5bec354afc3f4299f26a7f51adde88`. Opened the normal launcher; process 13117 and resumed `eu.vcmi.vcmi.ActivityLauncher` were observed. This confirms installation and launcher startup only; Slice 45 remains `awaiting hardware validation` for the exact candidate and checksum above.
- Hardware validation (2026-10-17): after installation and installed-APK checksum verification recorded above, the user explicitly confirmed all supplied hardware checks passed on the AYN Thor and requested the PR merge. This confirms exact candidate `c3362b7f30bf32d8c3c7ebe6b0bd1846c8dad839`, APK SHA-256 `7182351a2692cfaf3cfd1f4aeec3c7611a5bec354afc3f4299f26a7f51adde88`, including movement/preview/cancel/replan, safe Stop/Continue and multi-turn behavior, map rules/interactions/geometry, stale and multipointer input, lifecycle/restoration, previous-deck regressions, upper input and performance. The supplied checklist groups the detailed checks below; no exclusions were reported. Historical pending records above describe their original handoffs. Product/build changes after the tested candidate were compared and none were present; only receipt documentation changed.
- Product promotion (2026-10-17): at the user's explicit request, PR [#33](https://github.com/CapnChaosDK/vcmi_thor/pull/33) was retargeted from its historical Slice 44B stack base to `ayn-thor-dual-screen` and merged normally as `bd722881f11314f2e69270a51e8cd73b4c15270f`. The merge includes the complete Hero/Town prerequisite implementation already present in the tested candidate. Before and after merge, comparison with `c3362b7f30bf32d8c3c7ebe6b0bd1846c8dad839` showed only `AGENTS.md` and `AYN_THOR_BACKLOG.md` differences; product/build code is identical. The permanent candidate ref retains the exact tested SHA. No validated history was rewritten. PR #31 is now reported merged by GitHub; PR #32 remains open against its historical stack base, although its implementation is included in this promoted tree. Its older standalone APK validation record is preserved.
- Handoff housekeeping (2026-10-17): PR #32 was closed as already included after verifying its head is an ancestor of the promoted product. The backlog current-state summary now identifies Slice 45 and completed promotions, while preserving historical validation records. The old divergent local product history is retained in `codex/backup-ayn-thor-before-sync-20261017`; the refreshed local `ayn-thor-dual-screen` tracks the remote product branch. Permanent candidate transport and all caches remain unchanged.
- Player workflow: select an owned wandering hero in Heroes or by a Navigate map marker, switch to Plan, tap an exact destination tile (including another hero/town), inspect the native preview, and Confirm. Preview cancellation preserves the saved upper route. Clear removes a saved route only while idle. Stop requests interruption at a legal native stopping point; Continue reuses action 6 and the saved native route. Navigate/Pan, Fit/2x/4x, both map levels, filters, inspection, and the Actions/Heroes/Towns tabs remain available. Planning never automatically ends a turn or resumes travel on a subsequent turn.
- Native authority: the active top `AdventureMapInterface` owns one independent `CGPath` preview. It re-resolves the selected locally owned wandering hero and checks local turn, spectator restrictions, dialog/query state, animation, current map dimensions/level, position, movement budget, rendered revision and exact command availability on MainGUI. Confirm reacquires native pathfinding and compares the entire semantic path (coordinates, layer, action, accessibility, turns, remaining points and fractional native cost), including any undisplayed tail. A changed preview is refreshed and requires another confirmation. Only then does `PlayerLocalState::setPath(hero, path)` commit and `CPlayerInterface::moveHero` start the existing server-authoritative controller. A future-turn first step saves the route without starting movement.
- Synchronization: real native path removal/advancement and movement-controller state drive progress, completion, paused/next-turn/interrupted states. Saved-route edits invalidate an unfinished lower preview; hero changes, loss of authority and native child transitions discard the preview without clearing the committed route. Pathfinder invalidation and hero bonus/movement changes refresh idle routes; Continue verifies the saved destination before using the existing native shortcut. Existing Actions continuation remains functional on maps outside lower-map transport bounds.
- Safe Stop: the new Thor-only controller entry sets the existing `stoppingMovement` request, leaving in-flight requests and native legal-stop checks in control. It does not call the immediate-abort route used by dialogs/battles and never deletes a path while moving. Stop is disabled during teleport-query wait or once stopping is pending. Native-only movement-start sequence numbers participate in semantic revision equality and live request validation, preventing an old Stop from affecting another journey by the same hero. Ordinary moving/stopping publications are coalesced to 250 ms; command, state and lifecycle transitions remain immediate. The exact controller state still revalidates at consumption.
- Protocol: IDs 0–62 are unchanged; 63 is `ADVENTURE_PLAN_ROUTE` with the existing fixed-stride tile target, and 64 is `ADVENTURE_ROUTE_COMMAND` with typed targets 1 Confirm, 2 Cancel preview, 3 Clear route, 4 Stop. Bit 63 is preserved even when a Java `long` is negative. Each command validates its specific native state/flag and rejects unrelated payload fields. Accepted actions consume the epoch and queued duplicates through the existing dispatcher.
- Route snapshot: `ThorAdventureRoute` is independent of RGB cache ownership and contains 17 integers of hero/state/flags/map/start/destination/movement/arrival metadata, plus a chronological prefix of at most 4096 nodes with seven integers each (x, y, level, turns, remaining points, native layer, native action). The native source remains destination-first; projection reverses it explicitly. Full route size is bounded by the supported map tile/level/layer graph. Oversized drawings carry an explicit truncation flag and whole-route arrival metadata; confirmation compares the complete native path. No geometric movement cost is invented. Unknown/malformed states, dimensions, layers, actions, turns and array shapes fail closed.
- Android: immutable defensive copies, revision-scoped controller caching and fresh Presentation restoration keep route data separate from RGB. Preview is dashed cyan, saved route green and future turns gray, with turn labels, destination crosshair and explicit endpoints at portals, noncontiguous edges and layer/level changes. The deck shows current position/level, movement, destination/level and native arrival/remaining points, plus state-specific disabled controls. Release requires the same pointer, session, revision, level, mode and control; held/dragged Plan or command gestures never move a hero. Plan targets marker tiles; Navigate retains hero/town selection. No upper SDL input path changes.
- Focused cleanup: map command bounds use existing tile transforms; local control IDs remain separate from native IDs; common route projection/equality/validation helpers are exercised directly by fixtures; stale action maxima now include 64; one route model/cache serves each layer. The new native header is registered in the existing library source list, and new tests extend existing suites already selected by permanent Thor CI. No workflow or signing/cache policy changed.
- Local validation (2026-10-17): all **132** Thor pure Java JUnit tests passed using cached JUnit 4.13.2/Hamcrest and a temporary resource boundary stub; all Thor UI/controller/helper sources compiled with `javac --release 17` against the cached Android API and temporary Activity/native bridge stubs; Android strings XML/reference checks and `aapt2 compile` passed. This is isolated source/model validation, not a complete Gradle application build. JDK 25 emits an archive-close access diagnostic after successful class generation; compiler exit status and JUnit execution were successful. Native NDK clang++ 18 was invoked for focused syntax checking, but compilation stopped at missing `boost/version.hpp`; no local native compile/test pass is claimed. Full client/native tests and Linux/JDK 17 ARM64 packaging remain CI gates. `git diff --check` passes.
- Automated coverage: seven new native authority/action tests cover sign-bit uniqueness, bounded targets, exact typed commands, owner/turn/player/spectator/dialog/animation/movement restrictions, changed hero/position/budget/dimensions/level/revision, safe-stop pending/restart identity, action 6 availability, semantic epochs and RGB identity. Seven route fixtures cover chronological projection, all supported layers/special actions, native arrival/remaining budgets, full-path stale comparison, state/command distinctions, explicit truncation and malformed omitted-tail rejection. Six new Android behavioral tests cover snapshot copies/bounds, route segment geometry, revision/context/recreation cache withdrawal, Plan/Navigate/Pan targets, command hit regions, signed masks, stale/held/dragged/multipointer gestures and nonoverlapping controls. Existing map geometry, letterboxing, zoom, inspection and management tests remain in the executed suite. Native tests are registered but require actual CI execution.
- Independent review: separate read-only architecture and complete implementation passes found and remediated Plan marker interception (hero-meeting destination), discarded preview misreported as an interrupted route, and per-tile revisions starving Stop release. Follow-up review identified and fixed the same-hero restarted-journey Stop edge through native sequence binding. Candidate compilation and hardware checks remain distinct release gates.
- Limits/risks: lower route/maps retain the existing 512x512/two-level limit; unsupported maps keep normal upper gameplay and Actions continuation. Special object, battle, town, hero-meeting and teleport dialogs retain their native owner and existing upper interaction where required. A Stop can wait for an already submitted batch and a legal landing tile; it cannot undo server movement. At fastest movement speed, test Stop timing carefully against coalesced revisions. Routes above 4096 displayed nodes remain explicitly incomplete drawings. No proprietary assets or new movement rules are included.

### Post-Slice 45 simplification (2026-10-17)

- Status: `hardware validated and promoted` for candidate `7418f92def3c33ddae49258d78ea32308c964535`, APK SHA-256 `19a5ac773fe0db09f7cd7efcc9ec61a0934ef8d33887abe2c1e2ab4bf631078d`.
- Product promotion (2026-10-17): at the user's explicit request, PR [#35](https://github.com/CapnChaosDK/vcmi_thor/pull/35) merged normally into `ayn-thor-dual-screen` as `8476249f893816fa73d85a2c029a771d7ef9260f`, after its final preflight passed. Comparison of the merged tree with the exact hardware-tested candidate shows only backlog receipt documentation changes. The merged implementation branch was removed locally and on the fork; unmerged historical branches and the local backup were preserved. The permanent candidate ref remains at the exact tested SHA. Earlier pending statements below are historical.
- Hardware validation (2026-10-17): the user explicitly confirmed all five supplied focused checks passed after the checksum-verified installation recorded below: Plan/Confirm/Cancel/Clear; Stop/Continue including next-turn and Actions continuation; rapid/stale/held input; display reconnect, background/resume and dialog restoration; upper touch/controller and single-display play. No exclusions were reported. Comparison with the exact tested candidate shows only receipt documentation changes. Historical pending statements below describe their original handoffs; no merge or promotion is claimed.
- Candidate/device receipt (2026-10-17): [run 39063773950](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39063773950) passed native preflight and ARM64 packaging, including focused Android tests, for that exact SHA. Artifact `thor-candidate-arm64-39063773950` (ID `12112726357`) has verified ZIP SHA-256 `d64ca32f9d4735738c495e0dbb503c74a1c742c9f08785341a719c75787099bd`. Receipt, checksum file and recomputed APK SHA-256 agree at `19a5ac773fe0db09f7cd7efcc9ec61a0934ef8d33887abe2c1e2ab4bf631078d`. APK inspection confirms `is.xyz.vcmi.thor`, version `1.8.0`/1800, `arm64-v8a`. The warm build reused 836/845 compiler calls (98.93%) and compiled ARM64 in 119 seconds. Installation preserving data succeeded on the connected, model-verified AYN Thor; installed `base.apk` independently matches that APK checksum. Launcher startup and process 15292 were observed. These checks establish installation only; the focused hardware checklist below remains pending and [PR #35](https://github.com/CapnChaosDK/vcmi_thor/pull/35) remains unmerged.
- Consolidated native Continue execution so lower-map and legacy Actions continuation share path verification and shortcut execution. Route-specific authority checks, unsupported-map fallback, preview isolation, busy/animation guards and graceful Stop remain intact.
- Moved Android route-control availability into the existing `ThorMapControls` owner, shared by rendering and gesture release. The immutable route model no longer maps UI controls. Confirm, Cancel, Clear, Stop and Continue retain their native flags, distinct action/target IDs, signed permission masks, bounds and gesture/lifecycle checks. No new transport, state or abstraction was added.
- Validation: all 132 pure Java tests passed, including expanded permission/map-mismatch coverage; Android API source compilation, resource references/XML and aapt2 compilation passed. A separate complete diff review checked both native continuation paths, Stop ordering, command mappings and unchanged gesture cancellation. `git diff --check` passed. Native compilation/tests and full packaging remain CI gates; local native dependencies lack Boost.
- Focused hardware retest for the new checksum-verified APK: plan/confirm/cancel/clear; Stop then Continue, including next-turn travel; Actions-tab Continue (also outside lower-map bounds if available); stale/rapid/held input; modal restoration, display toggle/reconnect and background/resume; upper touch/controller and single-display fallback. The complete Slice 45 checklist below remains the behavior contract. No new device pass or promotion is claimed.

### Required AYN Thor checklist for the exact Slice 45 candidate

Completed: the user confirmed all supplied checks passed on 2026-10-17 for candidate `c3362b7f30bf32d8c3c7ebe6b0bd1846c8dad839` and APK SHA-256 `7182351a2692cfaf3cfd1f4aeec3c7611a5bec354afc3f4299f26a7f51adde88`. Exact CI, artifact, installation and device receipts are above.

1. Select different owned heroes from Heroes and Navigate markers; compare selection, portrait/name, position and movement with the upper game.
2. In Plan, tap a reachable tile and a hero/town marker. Verify a preview/meeting route without movement or alteration of an existing upper route.
3. Confirm ordinary travel; verify the upper hero and lower remaining route, movement points, destination and completion agree.
4. Replace previews, cancel one over an existing saved route, clear an idle route, and replan after stopping. No cancellation/tab/zoom change may erase the saved route.
5. Stop a long route at ordinary and maximum/instant movement speed; verify pending/legal stopping, no duplicate Stop, correct remaining route, and Continue. Stop an immediately restarted journey and check that stale prior gestures cannot affect it.
6. Plan beyond the current movement budget, verify turn boundaries/arrival metadata, exhaust movement, end the turn normally and Continue next turn. Also confirm a route whose first step requires another turn.
7. Compare roads, difficult terrain, movement bonuses and land/water budgets against upper pathfinding; check an inaccessible tile and changed/blocked route.
8. Visit an object/town, initiate a monster encounter and hero meeting, and test embark/disembark plus a portal or level transition. Verify native windows, authoritative results and correct Adventure/route restoration after each child closes.
9. Verify Fit/2x/4x, Pan/Navigate/Plan, letterboxing, map edges, rectangular geometry and both levels. Special route transitions must show endpoints rather than fabricated connecting movement.
10. Test rapid/double Confirm/Stop, moved/held gestures, long-press inspection, second/replaced pointers, boundary releases and stale revisions/sessions. No unintended movement may execute.
11. Change hero, upper saved route, movement bonuses or map state after planning. Verify the old confirmation cannot execute a changed route; loss/death/ownership/turn/spectator changes must withdraw authority.
12. Toggle/reconnect the display and recreate Presentation during preview and movement; background/resume and open/close modals/battles. Current data must restore with no replayed gesture or ghost preview.
13. Recheck Adventure Actions, Heroes, Towns, Map navigation/filters/inspection and Slice 44A/44B Hero/Town management.
14. Smoke-test Hero Window, Town Window, Hero Meeting, Battle and menu restoration, including native child dialogs.
15. Verify upper touch, keyboard/controller/focus and single-display fallback; ordinary lower hero travel must not require upper touch.
16. Check route-update performance and memory on a large map: no visible upper stutter or repeated terrain/bitmap creation for route-only changes; verify explicit truncation if a route exceeds the drawing cap.


## Slice 46 — Architecture audit and shared control-tap state

- Status: `hardware validated` for exact implementation `de244e5600b41a717f195fdfc2798a073ec02531` in [PR #36](https://github.com/CapnChaosDK/vcmi_thor/pull/36), merged as `4e89f517b2608ffa3070b120ed03571f4c172c79`. It starts from verified fetched product `b1f7bbf59c9b6a1e2ccb81ca34464c57a3b2f486`; later commits update validation documentation only.
- Audit: [AYN_THOR_COMPLEXITY_AUDIT.md](docs/AYN_THOR_COMPLEXITY_AUDIT.md) records the baseline-relative 30,476-line net fork delta (20,358 production), 85 modified original production files, five ranked findings, and three simplification options. Subsequent upstream changes are excluded. PR #35 is already complete and was not repeated.
- Contract: preserve all current deck behavior while centralizing temporal tap acceptance/reset in pure-Java `ThorControlGesture`. Lobby/build confirmation, main menu, browser, Hero/Town navigation and Town services retain existing semantic facades and independent instances. Screen eligibility, enabled-at-down behavior, control sentinels, browser target matching and Load Back's established revision exception remain at their current boundaries. No action-ID budget is consumed; IDs 1–64, JNI, MainGUI ownership, native/server validation and lifecycle callers are unchanged.
- Maintainability: five copied temporal acceptance/reset implementations become one; the five affected owners plus the shared helper total 367 production lines versus 412 before. No screen split, new runtime snapshot owner, dependency or unrelated native cleanup.
- Focused acceptance: 135 JUnit tests passed (132 existing plus three new tests covering each temporal guard, cancellation/replacement, distinct NONE sentinels and browser revision-exception identity checks). Android API 35 compilation with Java 17 source compatibility passed for presentation/helpers using local resource/native stubs. Native syntax/test execution is unavailable locally because the installed NDK host clang cannot find the host C++ standard-library header `algorithm`; native preflight and full ARM64 packaging remain required CI gates. No native production/test source changed.
- Review: complete diff self-review checks the five before/after `begin`/`finish`/`cancel` contracts, disabled press behavior, target/Back exception, one-shot consumption and unchanged presentation lifecycle cancellation. `git diff --check` passed; no remaining behavior findings. Existing semantic tests and the new shared tests remain separate; no safety test was deleted.
- Initial candidate handoff (2026-10-18; historical pending status): fetched and verified the permanent candidate ref at `7418f92def3c33ddae49258d78ea32308c964535`, confirmed ancestry and a clean reviewed tree, then normally fast-forwarded `ci/thor-candidate-validation` to exact published implementation `de244e5600b41a717f195fdfc2798a073ec02531`. The push triggered [Thor CI run 39132783698](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39132783698), observed `queued` at handoff. No force push, automatic merge, artifact/checksum or device pass is claimed. This receipt-only update does not alter the candidate product/build tree.
- CI/artifact receipt (2026-10-18): [run 39132783698](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39132783698) passed native preflight and ARM64 candidate jobs, including focused Android tests and package verification, for `de244e5600b41a717f195fdfc2798a073ec02531`. Artifact `thor-candidate-arm64-39132783698` (ID `12138747348`) was downloaded; its ZIP SHA-256 independently matches GitHub digest `1ef7934dfce3ff4951f3d5d749f3eeec43a6e729ec73b162e97c03d5638fc2d4`. Recomputed APK SHA-256, checksum file and receipt agree at `060ae40e2b3cde18d610a2a670bf9ec373979a08c1c9df2805185b5233e846ed`. The receipt confirms exact candidate, package `is.xyz.vcmi.thor`, `arm64-v8a`, both focused test gates and package verification; CI package inspection reports version `1.8.0`/1800. Warm compilation reused 837/845 calls (99.05%) and took 105 seconds.
- Hardware confirmation (2026-10-18): the user explicitly confirmed both CI and all five AYN Thor hardware checks passed after installing the Slice 46 APK. This covers menu/scenario/confirmation, browser rows and held Back during refresh, Hero/Town navigation/services and parent restoration, stale/rapid/pointer/lifecycle/display cancellation, and upper touch/controller/single-display regressions. No exclusions were reported. This is user-reported behavioral validation; this session independently verified the downloaded artifact/APK, not the installed device file. The exact tested implementation is the candidate above; no automatic merge or product promotion is authorized or claimed.

- Promotion and cleanup (2026-10-18): at the user's explicit request, PR #36 merged normally as `4e89f517b2608ffa3070b120ed03571f4c172c79` after its final head preflight [39133525945](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39133525945) passed. Comparing the merged product with exact hardware-tested candidate `de244e5600b41a717f195fdfc2798a073ec02531` changes only this backlog and the audit documentation. The merged Slice 46 branch was deleted locally and on the fork; product and permanent candidate branches, the explicit backup, and historical branches with commits outside product ancestry were preserved. The permanent candidate ref remains at the exact tested SHA. Earlier pending statements above are historical; this receipt changes documentation only.

## Slice 47 — Presentation geometry and Main Menu extraction

- Boundary: all five shell frame/margin formulas now use `ThorPresentationLayout`, an immutable, pure-Java calculation of the existing pixel margin, bevel and extents. Values are recomputed from current view dimensions/density, with no cached geometry to invalidate. Original floating-point operation order, minimum-size draw suppression, divider fractions and strict control-edge rules are preserved.
- Main Menu family: `ThorMainMenuDeck` owns drawing, local hit testing, accessibility description and its existing `ThorMainMenuGesture`. It receives the current snapshot per call, owns no duplicated snapshot, and has no view/controller/native dependency. Root, New Game, Load Game, Campaign, multiplayer mode, High Scores and tutorial notice use the existing `ThorMainMenuState`. Two existing paint primitives/palette are shared through `ThorDeckDrawing`, retaining the view's Paint and exact drawing operations.
- Authority/lifecycle: the view still owns snapshots, session validity, all cancellation call sites, `performClick` and revision-bound native submission. `ThorControlGesture` and every semantic gesture facade, JNI signature, action ID, native owner, display controller and upper-input route are unchanged. Confirmation/browser/scenario and Hero/Town/Adventure/Battle/recruitment semantics remain intact.
- Measurements: presentation 5,169 → 5,044 physical lines; shell formulas five → one; direct `ThorMainMenuState` references in the presentation 14 → four. New production helpers: menu 112, layout 32, shared drawing 58 lines. Combined production footprint is 5,246 lines (+77): the gain is one geometry authority and an independently testable menu owner, not total line reduction. See the audit for coupling evidence.
- Local validation (2026-10-18): all 140 JUnit tests pass (135 existing plus five new geometry/menu integration tests). All Thor presentation/controller/helper and test sources compile with `javac --release 17` against Android API 35 using cached JUnit 4.13.2/Hamcrest and temporary resource/native/activity stubs. This is source/contract validation, not full Android packaging. Exact-copy comparison confirms the shared paint primitive bodies preserve all original operations. Local native syntax checking stops at missing host C++ standard-library header `algorithm`; no native source changed. The permanent CI native preflight and Linux/JDK 17 ARM64 package gates remain required. No workflow or cache behavior changes.
- Review: a separate critical pass inspected the complete production/test/documentation diff, original paint operations, float operation order, session/revision acceptance, existing cancellation call sites, minimum-size behavior and native/upper-input boundaries; no unresolved finding remains. `git diff --check` passes.
- Status: `hardware validated` on exact candidate `f9ba6e6d8124cec6eeae418f2cd7bcac4380069c`; implementation, independent review, CI, checksum verification and the user-confirmed device checklist are complete. Receipts follow below. PR #37 was merged at the user's explicit request; see the promotion receipt.

Required checksum-verified AYN Thor checklist for this exact candidate:

1. Compare Main Menu, New/Load, Campaign, multiplayer mode, High Scores and tutorial notice with the preceding APK: title/status, selected/disabled styling, spacing and button-edge/center touch alignment remain unchanged; choices and Back execute once. Check long/localized labels and root Quit/High Scores reset confirmation restoration.
2. Try disabled/cross-control releases, rapid taps, an extra pointer and a held tap across a native refresh/context change: no stale or duplicate action. Confirm ordinary move-away/back release keeps its established behavior.
3. Check frame and touch alignment on scenario setup, Load/browser row/footer controls, recruitment rows/amount/Buy and Adventure/Battle controls; briefly exercise Hero/Town and meeting/drag paths for shared-frame regressions.
4. Toggle/reconnect the lower display, recreate the presentation and background/resume during a held menu tap and after entering/leaving a child/modal. Current content must restore with no armed gesture, old hit region or residual window.
5. Verify upper touchscreen/controller, focus and single-display fallback, including entering gameplay from menus and returning. Record the exact candidate SHA and APK checksum with the user's results; remain `awaiting hardware validation` until confirmed.

- Exact-candidate handoff (2026-10-18): reviewed implementation `f9ba6e6d8124cec6eeae418f2cd7bcac4380069c` was committed and published on `codex/slice-47-presentation-simplification`; [PR #37](https://github.com/CapnChaosDK/vcmi_thor/pull/37) targets `ayn-thor-dual-screen` and remains open/unmerged. After a fresh fetch and ancestry check, `ci/thor-candidate-validation` was fast-forwarded from `de244e5600b41a717f195fdfc2798a073ec02531` to that exact published SHA, triggering [Thor CI run 39134929591](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39134929591). The run is in progress at handoff; status is `awaiting CI`, then `awaiting hardware validation`. No full-build success, artifact checksum, device installation or hardware pass is claimed. This subsequent receipt changes documentation only and does not request another ARM64 candidate.
- Next action: after both jobs succeed for the exact candidate, download `thor-candidate-arm64-39134929591`, verify the artifact digest, APK SHA-256 and receipt/package `is.xyz.vcmi.thor`, then install preserving data and complete the five checks above. The user must confirm results for that SHA/checksum before hardware validation or promotion. Follow the existing playbook if either CI gate fails; do not infer success from the local Java checks.

- CI and installation receipt (2026-10-18): [run 39134929591](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39134929591), run number 317, passed native preflight and ARM64 candidate jobs for exact candidate `f9ba6e6d8124cec6eeae418f2cd7bcac4380069c`, including focused native/Android tests and package verification. Artifact `thor-candidate-arm64-39134929591` (ID `12139637510`) was downloaded under the ignored build directory; its recomputed ZIP SHA-256 matches GitHub digest `f50832f56fb9141037f587387415557c82da08db14437e8281b05e81fa8dc7fb`. Receipt, checksum file and recomputed APK SHA-256 agree at `9f0b528bfd1918df37fa926575ca884ef328395a2c729de643314fa8bab619fa`. Local APK inspection confirms `is.xyz.vcmi.thor`, version `1.8.0`/1800 and ABI `arm64-v8a`. The warm build reused 837/845 compiler calls (99.05%) and compiled ARM64 in 112 seconds. At the user's request, installation preserving data succeeded on the connected, model-confirmed AYN Thor; the installed base.apk checksum independently matches the candidate. Launcher startup and running process were observed. Status is `awaiting hardware validation`: the five behavior checks above require user confirmation for this SHA/checksum. No hardware pass, merge or promotion is claimed. Earlier pending CI statements are historical.

- Hardware confirmation (2026-10-18): the user confirmed “All passed” in response to the five-check validation handoff after the checksum-verified Slice 47 APK was installed and launched on the AYN Thor. This confirms menu appearance/navigation/touch alignment; disabled, rapid, stale and multi-pointer input; scenario/browser, recruitment and gameplay touch alignment; display reconnect/toggle, background/resume and modal restoration; and upper touchscreen/controller and single-display behavior. No exclusions were reported. Status is `hardware validated` for exact candidate `f9ba6e6d8124cec6eeae418f2cd7bcac4380069c`, APK SHA-256 `9f0b528bfd1918df37fa926575ca884ef328395a2c729de643314fa8bab619fa`. Artifact and installed APK checksums were independently verified in this session; behavioral results are user-reported. Earlier pending statements are historical. PR #37 remains open/unmerged; no merge or promotion is authorized or claimed.

- Promotion and cleanup (2026-10-18): at the user's explicit request, PR #37 merged normally as `332ec554311dcee78d765dbcb265a5099bdeb524` after final-head Thor preflight [39136991101](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39136991101) passed. Comparing the merged tree with hardware-tested candidate `f9ba6e6d8124cec6eeae418f2cd7bcac4380069c` shows only backlog/audit validation documentation changes. The local product branch was fast-forwarded; the merged Slice 47 branch was deleted locally and on the fork. The permanent candidate ref remains at the exact tested SHA. Product/candidate branches, the explicit backup and historical branches with commits outside product ancestry were preserved. Earlier pending/open statements are historical. This receipt changes documentation only.


## Slice 48 — Native publication simplification

- Status: `hardware validated`. Baseline: fetched product `ee900792eab5c10e706da3fd5b2fb8a96efdeae7`; clean intended tree. Slice 46–47 cleanup was inspected and retained. All five checks passed by user confirmation; merge/promotion receipt follows.
- Contract/result: `client/thor/ThorWindowPublisher.*` shares MainGUI-only store normalization, semantic revision gating, window epoch carry/reset/invalidation and ordered context/action/payload delivery for Hero, Town, Hero Meeting and both Town recruitment contexts. Snapshot construction, availability, ownership, pending requests, lifecycle and authoritative callbacks stay in the existing owners. Recruitment retains its supplied epoch and unsupported-owner `UNKNOWN` withdrawal. Existing forced deactivation publications remain outside the utility.
- Ordering: Hero/Town retain zero active masks; Meeting sends armies and the explicit empty-artifact fallback before actions; other families send actions before payloads. Hero/Meeting and valid recruitment publish visuals last; Town retains its browser/optional management sequence without adding visual publication. The recruitment facade/cost formatter retains existing callers. Java, JNI signatures, action IDs/masks, normalization and live validation are unchanged. Adventure's map/route/viewport, movement timing and forced publications remain specialized.
- Coverage: six new host-native tests record production sequences, normalized payloads/revisions across all five context IDs, unchanged/text-bound deduplication, changed payloads, consumed masks, epoch carry/reset/invalidation, unsupported contexts, recruitment invalidation/withdrawal, parent restoration and optional Town management. Registered in standard CMake tests and permanent preflight under the unchanged `ThorContext*` filter. Existing native Adventure/action/recruitment/visual and Android suites remain required.
- Local validation: 140 Java JUnit tests pass with Java 17 compatibility, Android API 35 and the existing local resource stub. `git diff --check` passes. Native execution is unavailable: NDK host compilation lacks host standard headers; Android-target syntax checking resolves those but stops at missing `boost/version.hpp`. No local full non-Thor build or ARM64 package was run. The test seam is Android-independent; the concrete adapter is guarded by Android and Thor. CI remains the native compilation/test and package gate.
- Independent self-review: separate full diff/caller review found and fixed Quick Recruitment's `UNKNOWN` withdrawal compatibility before publication; a regression test pins it. Exact candidate/CI receipt follows publication.
- Hardware status: `hardware validated` by user confirmation for the installed checksum-verified candidate. All five checks below passed:
  1. Open Hero, switch heroes, move army/artifacts and close; verify details/portraits/controls and parent restoration, with one execution per accepted input.
  2. Open/switch Towns and use services/army management; Quick and dwelling recruitment must refresh selection/amount/variant, stock/cost/capacity, Buy/Cancel and Town restoration. Unsupported recruitment ownership clears the deck.
  3. In Hero Meeting, transfer/split/swap armies and artifacts; verify payloads, visual fallback and action restoration after accepted/rejected operations. No old controls survive Hero/Town/recruitment/Meeting/modal transitions.
  4. Repeat rapid/held/stale input during modal transitions, display toggle/reconnect and background/resume; verify no duplicate actions, stale payloads or retained touch regions.
  5. Recheck Adventure selection, map/route preview, confirm/continue/stop, upper touch/controller and single-display behavior.
- Recommendation: resume feature development after validation. Further publication/dispatch unification has different lifecycle/timing risks and needs concrete evidence. Design a versioned extension before adding another global action family to the saturated 64-bit protocol. Do not start another slice automatically.

- Exact candidate handoff (2026-10-18): reviewed implementation `97cdb79832fcb943692f9afae312fd15c7a132f8` was committed and published on `codex/slice-48-native-publication` in [PR #38](https://github.com/CapnChaosDK/vcmi_thor/pull/38). After fetching/verifying the permanent candidate at `f9ba6e6d8124cec6eeae418f2cd7bcac4380069c` and confirming ancestry, it advanced normally to the exact implementation SHA. Remote ref verification matches. [Thor run 39138368858](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39138368858) is in progress; native/preflight/ARM64 success and an APK checksum are not yet claimed. This follow-up changes validation documentation only. Stop at `awaiting CI`, then `awaiting hardware validation`; do not merge or promote automatically.

- Successful CI receipt (2026-10-18): exact candidate `97cdb79832fcb943692f9afae312fd15c7a132f8` passed both jobs in [Thor run 39138368858](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39138368858): 149 native tests, including all six new publisher tests, focused Android tests, ARM64 APK packaging and package verification. [Artifact 12140698221](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39138368858/artifacts/12140698221) is `thor-candidate-arm64-39138368858`; GitHub reports artifact digest `b604d2ba580247646c1fb9b55a1df10b0758c8c448279c999ee49dffe9f8a2d2` (archive digest not independently recomputed). The downloaded APK independently matches both checksum file and receipt SHA-256 `a99d26f234cf409271584cd5f1c29d87cf933ff0d44198c51d38c3c6af3ee833`. Receipt: package `is.xyz.vcmi.thor`, ABI `arm64-v8a`, 131-second ARM64 build, warm ccache with 833/846 hits (98.46%). Status is `awaiting hardware validation`; no installation, device pass, merge or promotion is claimed. Use the five checks above on this exact candidate/checksum. Earlier pending CI statements are historical. This update changes documentation only.

- Installation receipt (2026-10-18): at the user's request, installed the downloaded Slice 48 candidate with `adb install -r -d` on the connected, model-confirmed `AYN Thor`; installation returned `Success` and preserves package data. Independently hashed installed `base.apk`: `a99d26f234cf409271584cd5f1c29d87cf933ff0d44198c51d38c3c6af3ee833`, matching exact candidate `97cdb79832fcb943692f9afae312fd15c7a132f8` and CI receipt. App launch succeeded; package process was present and `ActivityLauncher` resumed. User performs the five behavioral checks above. Status remains `awaiting hardware validation`; no device behavioral pass or promotion is claimed.

- Hardware confirmation (2026-10-18): the user confirmed “all passed” for all five listed device checks on the installed Slice 48 APK, then explicitly authorized merging and branch cleanup. This confirms Hero/Town/recruitment/Meeting publication and parent restoration, stale/rapid/held input and lifecycle/display cancellation, Adventure movement/map/route, upper touchscreen/controller and single-display regression checks, with no exclusions reported. Exact tested candidate: `97cdb79832fcb943692f9afae312fd15c7a132f8`; installed APK SHA-256: `a99d26f234cf409271584cd5f1c29d87cf933ff0d44198c51d38c3c6af3ee833`. Installed bytes were independently verified; behavioral outcomes are user-reported. Earlier pending hardware statements are historical. This update changes documentation only.

- Promotion and cleanup (2026-10-18): at the user's explicit request, [PR #38](https://github.com/CapnChaosDK/vcmi_thor/pull/38) merged normally as `b70179ddc01f591f0e21c0108fbf1a357fe4f6eb` after final-head [Thor preflight 39139502515](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39139502515) passed. Comparing the merged tree with hardware-tested candidate `97cdb79832fcb943692f9afae312fd15c7a132f8` shows only backlog/audit validation documentation changes. Local product was fast-forwarded; the merged Slice 48 branch was deleted locally and on the fork. The local permanent candidate branch was fast-forwarded to its existing remote tested SHA without changing the remote candidate. Product/candidate branches, the explicit backup and historical branches with commits outside product ancestry were preserved. Earlier pending/open statements are historical. This receipt changes documentation only.


## Slice 49 — Complete Battle Quick Controls and extensible command protocol

- Status: `hardware validated`; implemented, independently reviewed, published in PR #39, passed exact-candidate CI and all six user-reported hardware checks on the checksum-verified installed APK. PR #39 is merged and promoted; its source branch is removed. Baseline: freshly fetched `1cce174b896a237bacc2d6959e8c41709c28e4ae`; feature branch `codex/slice-49-battle-quick-controls`.
- Behavior: Battle retains live unit/round information and Wait/Defend, and adds Auto-combat/Stop, Cast Spell, Retreat and Surrender in six touch-sized buttons. Tactics retains Next/End. Native availability disables opponent-turn, blocked, targeting, spectator and ineligible controls; auto-stop has its native blocked-UI exception. Stop state is distinct from its availability. Critical-hero restrictions, original spellbook, confirmation dialogs, surrender cost/marketplace and end-with-auto-combat flow stay native.
- Architecture before/after: the saturated legacy mask and BattleWindow/Presentation Wait/Defend routes remain intact. New V1 commands use a separate bounded namespace carried by the same 16-entry queue and MainGUI consumer, exact window/participant identity, revision and one-shot epoch. `ThorBattleDeck` owns battle button rendering/gestures using shared geometry/drawing and `ThorControlGesture`; Android has no battle rules. Protocol values and battle eligibility are separate small headers. Old IDs 0–64 and ID 64's signed Java mask are unchanged.
- Exact wire format, future-family rules and six behavior-specific hardware checks: [Thor command protocol](docs/AYN_THOR_COMMAND_PROTOCOL.md). Follow the existing [candidate/checksum/install playbook](docs/AYN_THOR_BUILD_PLAYBOOK.md). Do not merge/promote or infer a hardware pass.
- Focused local evidence: 145 JUnit tests pass, including five new Battle/protocol tests and existing shared gesture, haptic, layout and deck regressions. Battle presentation and controller compile against installed Android API 35 with isolated JNI/activity test stubs. XML resources and legacy IDs/masks are checked before publication. Five native tests cover bounded decoding/publication, revision/epoch/duplicates, exact ownership, child restoration and native eligibility/auto transitions; native execution and complete ARM64/Android integration require the permanent Linux CI toolchain, unavailable locally. Confirmation routing itself is reviewed in source and remains a physical checklist item.
- Independent review: separate full-diff pass checked dispatch, bounds, current participant/window ownership, auto-start/stop eligibility, JNI callbacks, feedback tags, child restoration, lifecycle/session clearing, legacy and non-Thor isolation. Private interface access was corrected to use the public battle-side authority before candidate creation. No unrelated screens, battle mechanics, AI or targeting behavior changed.
- Candidate and device receipts: recorded below. Preflight, Android tests, ARM64 packaging, package identity, independent checksum verification and all six user-reported physical checks passed for the exact candidate. Merge/promotion was explicitly authorized and completed as recorded below.

- Successful candidate receipt (2026-10-18): [PR #39](https://github.com/CapnChaosDK/vcmi_thor/pull/39) remains open/unmerged. Exact implementation `5181c6e9765e32b3391951ed95dbd6cf38556b62` was published, then fast-forwarded to the permanent candidate ref without rewriting history. [Thor CI run 39141292914](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39141292914) passed both jobs: all 154 native tests (including five new extended-command tests), focused Android tests, ARM64 packaging and package verification. [Artifact 12141343497](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39141292914/artifacts/12141343497), `thor-candidate-arm64-39141292914`, has independently verified ZIP SHA-256 `0b44f65be73284ad6e5745c7662dce7b7412078b03359c313ca301522a92a386`. The downloaded APK independently matches its checksum file and exact-SHA receipt: `8c25eef58646e52ae766bc95581c7c9a7c571c0386d835f18c306c25ab7bbe50`. Local APK inspection confirms package `is.xyz.vcmi.thor`, version `1.8.0`, version code `1800`, ABI `arm64-v8a`. Receipt: 360-second ARM64 build, restored same-ref ccache, 736/846 hits (87%). The APK is saved under ignored `out/thor-slice49/candidate-39141292914/`. Run the [six hardware checks](docs/AYN_THOR_COMMAND_PROTOCOL.md#slice-49-hardware-acceptance) on this exact SHA/checksum. No installation, behavioral device pass, merge or promotion is claimed. Earlier pending CI statements are historical. This receipt changes documentation only.

- Installation receipt (2026-10-18): at the user's request, installed exact candidate `5181c6e9765e32b3391951ed95dbd6cf38556b62` in place using `adb install -r -d` on the connected, model-confirmed `AYN Thor` (serial `42d0284`); installation returned `Success` and preserves package data. Independently hashed installed `base.apk`: `8c25eef58646e52ae766bc95581c7c9a7c571c0386d835f18c306c25ab7bbe50`, matching the verified candidate and CI receipt. Launched the app and woke the sleeping device; final state confirms its process present and `ActivityLauncher` resumed. A subsequent synchronous foreground-launch wait timed out, but final activity/process checks confirm the launcher remains running. No game/battle behavior was automated or validated. The user performs the six hardware checks; status remains `awaiting hardware validation`. Earlier no-installation statements are historical. This receipt changes documentation only.

- Hardware confirmation (2026-10-18): the user confirmed “All passed” for the six supplied checks on the installed Slice 49 APK. This confirms Wait/Defend/Tactics and live information; normal/configured auto-combat and Stop behavior; native spellbook/targeting restoration; retreat/surrender confirmation and eligibility behavior; stale/rapid/multi-pointer input; display/lifecycle and upper-input/parent-restoration regressions, with no exclusions reported. Exact candidate: `5181c6e9765e32b3391951ed95dbd6cf38556b62`; installed APK SHA-256: `8c25eef58646e52ae766bc95581c7c9a7c571c0386d835f18c306c25ab7bbe50`. Installed bytes were independently verified; behavioral results are user-reported. Status is `hardware validated`. Earlier pending/no-device-pass statements are historical. No merge or promotion was requested or performed. This receipt changes documentation only.

- Promotion and cleanup (2026-10-18): at the user's explicit request, [PR #39](https://github.com/CapnChaosDK/vcmi_thor/pull/39) merged normally as `c3659b22d29afd76be2a824945573f561b5b7c30` after final-head [Thor preflight 39144895081](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39144895081) passed. Comparison of the merged tree with exact hardware-tested candidate `5181c6e9765e32b3391951ed95dbd6cf38556b62` contains only `AYN_THOR_BACKLOG.md`; the tested product/build tree is preserved. The local product branch was fast-forwarded. The fully merged `codex/slice-49-battle-quick-controls` branch was deleted locally and remotely. The local permanent candidate branch was fast-forwarded to its existing remote tested SHA, without changing the remote candidate. The fork now retains only product and permanent candidate branches; older local branches with commits outside product ancestry and the explicit backup remain preserved. Earlier pending/unmerged/no-promotion statements are historical. This receipt changes documentation only.

## Slice 50 — Complete core New Game player setup

- Status: `hardware validated`; implemented, independently reviewed, CI passed, installed and all five supplied physical checks confirmed by the user; based on fetched/verified `d75b0f9811d096ba08b30f682595433197574ef2`. Feature branch `codex/slice-50-player-setup` was merged and deleted locally/remotely after explicit user authorization.
- Contract/result: Scenario retains Previous/Next scenario, five difficulties, Start and Back. The lower-local Players view pages through up to eight native PlayerColors, showing assignment/human/AI/local state, faction, hero and bonus. It supports native-permitted flag cycling and previous/next options, explicitly displays native Random/None, and shows disabled or pending controls. Both views keep Start/Back directly accessible. Advanced/random-map settings, handicaps, names and multiplayer administration remain upper-screen workflows.
- Authority: exact active scenario lobby/MainGUI owns all commands. `OptionsTab` supplies current names/capabilities and rechecks native upper-arrow/flag eligibility before original `setPlayerOption`/assignment routes. Server retains legal option cycling and game-start validation. Guest remote colors and unsupported modes are read-only. Native-only option/connection identities and one-shot epochs bind revisions; pending disables further lower edits/start/navigation until actual state refresh or rejection. No Java rules or direct game-state mutation.
- Transport: additive V1 IDs 6–12 with PlayerColor targets 0–7; Battle 1–5 and legacy 0–64 unchanged. Shared queue, malformed/stale/owner checks and lifecycle cancellation remain intact. Atomic bounded row snapshot, capability flags, 256-byte labels and exact revision matching; no paths, pointers or private game data. Full contract and physical checklist: [Thor command protocol](docs/AYN_THOR_COMMAND_PROTOCOL.md#new-game-player-setup-slice-50).
- Focused evidence: local Java compilation and all 149 JUnit tests passed (four new setup tests plus existing Thor suites). Native tests cover permissions, supported-mode fallback, V1 target bounds, pending/acknowledged revision changes, scenario switching, malformed fields, slot bounds, normalization and owner/context withdrawal. Native execution and complete integration/package validation require permanent Linux CI; local Java checks do not execute real server callbacks or physical display lifecycle.
- Independent review: separate full-diff pass checked native owner/permissions, mode gates, current option identity, bounded JNI/Unicode, protocol parity, pending/rejection refresh, stale/duplicate commands, control/slot separation and lifecycle/upper-input preservation. Fixed the existing haptics-toggle overlap, Qt keyword collision, connection-ID enum conversion and native test-suite filter registration; long row labels are clipped to their regions. All 149 local Java tests still pass; Android API 35 presentation/controller compilation and resource XML parse pass; `git diff --check` passes. Five new native tests include the scenario → player edits → difficulty → Start contract journey. Real lobby/server callbacks remain CI/hardware integration gates.
- CI receipt: successful exact-SHA build/checksum and installation receipts recorded below. Physical status: `hardware validated` on the exact candidate below, based on the user confirmation recorded below.

- Candidate handoff (2026-10-18): reviewed implementation `207ba5c380575993621a3ce278f75e7a644c61c7` was committed and published in [PR #40](https://github.com/CapnChaosDK/vcmi_thor/pull/40), targeting `ayn-thor-dual-screen`. After fetching/verifying product and candidate refs and confirming the clean intended feature tree, the permanent `ci/thor-candidate-validation` ref was normally fast-forwarded from hardware-tested Slice 49 candidate `5181c6e9765e32b3391951ed95dbd6cf38556b62` to that exact published SHA. Remote ref verification independently matches the implementation. [Thor CI run 39154965401](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39154965401) was observed `in_progress`. Status: `awaiting CI`; no package/artifact/checksum, CI pass, installation, device result, merge or promotion is claimed. Follow the [five-part hardware checklist](docs/AYN_THOR_COMMAND_PROTOCOL.md#slice-50-physical-acceptance) only after successful exact-SHA package/checksum verification. This receipt changes documentation only and does not move the candidate to another build tree.

- Successful candidate and installation receipt (2026-10-18): [Thor CI run 39154965401](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39154965401) passed preflight/native tests, focused Android tests, ARM64 packaging and package verification for exact implementation `207ba5c380575993621a3ce278f75e7a644c61c7`. [Artifact 12147250641](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39154965401/artifacts/12147250641), `thor-candidate-arm64-39154965401`, downloaded under ignored `out/thor-slice50/candidate-39154965401/`, independently matches GitHub ZIP SHA-256 `b8d8fd025f70f6aece8cbb8488ca989190a1ddff625efc6f4106fe408ef27fd3`. APK SHA-256 independently matches the checksum file and exact-SHA receipt: `a5b0a82335953e0b30cf300317d2c84ff99b8e82a01eac55e98559e308f56359`. Local package inspection confirms `is.xyz.vcmi.thor`, version `1.8.0`/`1800`, ABI `arm64-v8a`. Receipt records 355-second ARM64 build, restored same-ref cache and 741/846 cache hits (87.59%). At the user's request, confirmed connected model `AYN Thor`, serial `42d0284`, installed in place with `adb install -r -d` (`Success`, app data preserved), woke the device and launched `ActivityLauncher`. Process `25503` and the resumed launcher were observed. Installed `base.apk` was independently hashed and exactly matches the candidate APK above. This confirms installation and launcher startup only. The user performs the [five-part physical checklist](docs/AYN_THOR_COMMAND_PROTOCOL.md#slice-50-physical-acceptance); status remains `awaiting hardware validation`. Earlier pending/no-artifact/no-installation statements are historical. PR #40 remains unmerged; no promotion or behavioral pass is claimed. This receipt changes documentation only.

- Hardware confirmation (2026-10-18): the user confirmed “All passed” for the five supplied checks on the installed Slice 50 APK. This records successful lower-only scenario/player/faction/hero/bonus/difficulty/Start setup; native option and assignment restrictions, AI/hot-seat and the requested ownership checks; stale/rapid/multi-pointer input and pending recovery; display/background/recreation restoration; Load/campaign/menu, upper-input and Battle/Adventure/Hero/Town regressions, with no exclusions reported. Exact candidate: `207ba5c380575993621a3ce278f75e7a644c61c7`; installed APK SHA-256: `a5b0a82335953e0b30cf300317d2c84ff99b8e82a01eac55e98559e308f56359`. Installed bytes were independently verified; behavioral results are user-reported. Conditional checks were requested where available, and no additional environment coverage is inferred. Status is `hardware validated`. Earlier pending/no-device-pass statements are historical. PR #40 remains unmerged; no merge or promotion was requested or performed. This receipt changes documentation only.

- Promotion and cleanup (2026-10-18): at the user's explicit request, [PR #40](https://github.com/CapnChaosDK/vcmi_thor/pull/40) merged normally as `b48317af1fa12acf8110f99d731b42a9f6bf8ee8` after final-head [Thor preflight 39156446893](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39156446893) passed. Comparison of the merged tree with exact hardware-tested candidate `207ba5c380575993621a3ce278f75e7a644c61c7` contains only `AYN_THOR_BACKLOG.md`; the tested product/build tree is preserved. The clean local product branch was fast-forwarded to the merge. Fully merged `codex/slice-50-player-setup` was deleted locally and remotely. Local permanent `ci/thor-candidate-validation` was normally fast-forwarded to its existing remote tested SHA without changing the remote candidate. The fork retains only product and permanent candidate branches. Older local branches with commits outside product ancestry, including the explicit pre-sync backup, remain preserved; no unmerged history was force-deleted. Earlier pending/open/no-promotion statements are historical. This receipt changes documentation only.

## Slice 51 — Controlled upstream compatibility checkpoint

- Status: `hardware validated`; implementation/review and exact-candidate CI passed; checksum-verified APK installed and all four supplied hardware checks confirmed by the user. PR #41 is merged and promoted as `7eda356ba223705e1a2d8f02299f4974e065ebc7`; its feature branch is deleted locally/remotely. Based on freshly fetched product `b4b7138c382956239c5b0633cb431e72df2b6a5a`; branch `codex/slice-51-upstream-compatibility`. Slice 50 remains promoted and hardware validated. No wholesale upstream merge/rebase, upstream push, dependency upgrade or army-system migration.
- Assessment: freshly fetched upstream `5881a6f93bc3006d982198df1bd3a0e982b49e80`; true merge base `819259d97f1de9262b97811ccb081346c20ffef2`; 274 fork-only/623 upstream-only commits, 57 overlapping changed paths, ten content-conflicted paths in a Git-object-only merge simulation. See [compatibility assessment](docs/AYN_THOR_UPSTREAM_COMPATIBILITY.md) for evidence, risks, ranked candidates, cadence and dependency-aware #8035 recommendation. Simulated auto-merges do not establish compatibility.
- Contract/result: adapt upstream PR #8014 (`66fa496c6328a276c4eb14c0011b3a9d751dfac3`) so waitForAnimations drains successive staged events, including synchronous stages and reactions queued by completion. The existing stage dispatcher and animation frame owner remain authoritative. A small shared scheduling helper provides native regression coverage without constructing a renderer. The existing endAction kick, all Thor hooks, assertions and shutdown behavior remain. No action IDs, JNI, Android presentation, window lifecycle or game-state protocol changes.
- Ownership: interface lock stays held for queue inspection/stage dispatch and is released/reacquired through the existing unlock guard around every ConditionalWait. Termination propagates; no timeout, event dropping or new animation thread. Non-Thor clients use the same upstream correction; a full non-Thor build/runtime pass is not claimed.
- Army safety: #8035 spans 54 files. Thor Hero Meeting redistribution already validates both owners, source identity/count, positive bounded unique destinations, creature types, overflow and source retention before one transaction. Existing UI lock checks do not cover general server bulk authorization/non-army requests or all reverse-transfer lock cases. These are priority unresolved safety issues for the next coherent milestone; adapting the full activity/question, lock and serialization APIs here would exceed the independent animation boundary.
- Local validation: six new native scheduling tests pass NDK r27 ARM64 C++20 syntax checking with warnings as errors; native execution requires Linux CI (no local Linux distribution or host C++ toolchain available). All 149 Android Thor JVM tests compile against Android API 35 and pass; an initial invocation missing the SDK classpath failed before the corrected run. Existing Android production sources are unchanged. Full package, real spells/rendering/threads and physical input/display behavior remain CI/device gates.
- Automated acceptance: six BattleAnimationWait tests cover running completion, synchronous stages, serial animated stages, stage-added and completion-added reactions, and termination. Registered in normal CMake tests and the existing Thor preflight compile/filter, retaining all prior suites and candidate gates.
- Independent self-review: separate critical full-diff pass checked the helper against #8014, interface unlock-guard lifetime and exception unwinding, synchronous/animated queue progress, preserved endAction kick and Thor publication hooks, platform-neutral inclusion, both test registrations and unchanged CI security/cache gates. Added the test's explicit utility include. No unresolved implementation finding; actual native execution, rendering/thread integration and non-Thor platform runtime remain unverified locally. Staged/unstaged diff checks pass; only the eight intended source/test/CI/documentation files are included, with no artifacts or binaries.
- Physical acceptance: follow the [four-part Slice 51 hardware checklist](docs/AYN_THOR_UPSTREAM_COMPATIBILITY.md#validation-and-physical-acceptance) after exact-SHA artifact/checksum/package verification: battle/spell completion, Wait/Defend/Auto and legacy/extended Quick Controls, display/background/modal restoration, upper touch/controller and single-screen regressions. No hardware pass is inferred from local tests, old APKs or CI.

- Candidate handoff (2026-10-18): reviewed implementation `49d4dd6da2d8776b2b8123fa6206503193779da2` was committed/published in [PR #41](https://github.com/CapnChaosDK/vcmi_thor/pull/41), targeting `ayn-thor-dual-screen`. After fetching and confirming the clean intended tree and all remote refs, `ci/thor-candidate-validation` was normally fast-forwarded from `207ba5c380575993621a3ce278f75e7a644c61c7` to this exact published SHA; ls-remote independently matches. [Thor CI run 39157789608](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39157789608) was observed `in_progress`. Status: `awaiting CI`; do not wait for full ARM64 completion in this coding handoff. Native runtime results, APK/artifact/checksum, installation and physical validation are not yet claimed. Use the linked four-part checklist only after successful exact-SHA package/checksum verification. PR remains open; no merge/promotion. This receipt changes documentation only and leaves the candidate on the exact reviewed implementation. Earlier pending-publication statements in this record are historical.

- Successful CI and installation receipt (2026-10-18): [Thor CI 39157789608](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39157789608) passed native preflight, focused Android tests, ARM64 packaging and package verification for exact candidate `49d4dd6da2d8776b2b8123fa6206503193779da2`. [Artifact 12148245758](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39157789608/artifacts/12148245758), `thor-candidate-arm64-39157789608`, downloaded under ignored `out/thor-slice51/candidate-39157789608/`, independently matches GitHub archive SHA-256 `248066ad00690626ee88287c2d7c01655b47b4d7643d8be9fbb7425c22921b7b`. APK SHA-256 independently matches its checksum file and exact-candidate receipt: `3b365d02471d49389d04af95730eb55f64afd8cbd21d9ebd0235c456a41f8dd0`. Local package inspection confirms `is.xyz.vcmi.thor`, version `1.8.0`/`1800`, ABI `arm64-v8a`. Receipt records a 117-second ARM64 build and warm cache, 837/846 hits (98.94%). At the user's request, confirmed connected model `AYN Thor`, serial `42d0284`, installed in place with `adb install -r -d` (`Success`, app data preserved), woke and launched the app. Process `26857` and resumed `VcmiSDLActivity` were observed. Independently hashed installed `base.apk` matches the candidate APK above. This confirms installation/startup only. Status: `awaiting hardware validation`; user must perform the linked four-part checklist on this exact installed build. Earlier pending-CI statements are historical. PR #41 remains open; no merge, promotion or physical behavioral pass is claimed. This receipt changes documentation only.

- Hardware confirmation (2026-10-18): the user confirmed “all passed” for all four supplied checks on the installed Slice 51 candidate `49d4dd6da2d8776b2b8123fa6206503193779da2`, installed APK SHA-256 `3b365d02471d49389d04af95730eb55f64afd8cbd21d9ebd0235c456a41f8dd0`. This records successful attacks/chained spell reactions at normal/fast speeds and spell-ending battle completion; Wait/Defend/Auto start-stop, lower Quick Controls, rapid-input and battle-result restoration; lower-display toggle/reconnect and background/resume; upper touch/controller, modal restoration, Adventure/Hero/Town/Meeting and lower-disabled operation, with no failures or skipped checks reported. Installed bytes were independently verified; behavioral results are user-reported. Status: `hardware validated`. A separate non-Thor platform build/runtime pass is not inferred. Earlier pending-device statements are historical. PR #41 remains open; no merge or promotion was requested or performed. This receipt changes documentation only and preserves the exact tested product/build tree.

- Promotion and cleanup (2026-10-18): at the user's explicit request, [PR #41](https://github.com/CapnChaosDK/vcmi_thor/pull/41) merged normally as `7eda356ba223705e1a2d8f02299f4974e065ebc7`, after final-head [Thor preflight 39158682351](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39158682351) passed. Comparison with exact hardware-tested candidate `49d4dd6da2d8776b2b8123fa6206503193779da2` contains only `AYN_THOR_BACKLOG.md` and `docs/AYN_THOR_UPSTREAM_COMPATIBILITY.md`; the tested product/build tree is preserved. The clean local product branch was fast-forwarded to the merge. Fully merged `codex/slice-51-upstream-compatibility` was deleted locally/remotely; the fork retains only product and permanent candidate branches. Local `ci/thor-candidate-validation` was fast-forwarded to its existing remote tested SHA without changing the remote candidate. Eleven older local branches, including the explicit pre-sync backup, have commits outside product ancestry and remain preserved; no unmerged history was force-deleted. Earlier open/unpromoted statements are historical. This receipt changes documentation only.


## Slice 52 — Complete army-transfer authorization and integrity

- Status: implementation and independent review complete; corrected exact candidate `078a28c0a6d86895d30d06253e4e7a1ff67b0759` passed native preflight, all 21 server scenarios and ARM64 packaging; artifact/receipt/package/checksum verification passed. Status: `hardware validated`; exact-candidate installation/checksum verification and user-confirmed physical acceptance passed. Fresh product baseline `d05c1df0291b663c07866b1c59fbfe7b948b8362`, upstream `5881a6f93bc3006d982198df1bd3a0e982b49e80` (fetched 2026-10-18). Adapts relevant #8035 / `c72621eabebce5ba7068eb72cae7bfbee894f726` rules and scenarios without its 54-file change or activity migration.
- Authorization: army requests authenticate connection/player; outside the player's exposed exchange query they require an active turn and existing same-army or Town/visitor/garrison relationship. Actual sources must be owned, or unflaggable reward armies in that player's current query. Allies can receive deposits but cannot be robbed. Query authorization is no longer global or granted to missing identities. No blanket same-owner restriction.
- Direction/locks: swaps validate each occupied source; merge validates its source; split computes the live destination delta and sends a positive move in the actual direction. Native non-removable garrisons and the existing dialog upper-army flag block withdrawals, preserving deposits and owned internal rearrangement. The server retains that flag in the query without changing packets.
- Integrity: a shared ordered-plan simulation validates every army, slot, distinct endpoint, existing source, positive available count, compatible creature, signed stack bound and final required-last-stack condition before publication and before packet application. Invalid late bulk destinations cannot partially mutate armies/artifacts. Empty/no-op operations fail. Bulk movement retains one unit only when required; smart rebalance uses wide totals, rejects overflowing intermediate merges and emits positive moves. Single movement/swap/disband return real results. Existing stack-artifact processing remains, with null-safe non-Hero conflict cleanup that honors the packet's existing creature target.
- Thor/compatibility: RedistributeArmyStack and BulkRebalanceStacks keep all fields, registrations and atomic application. Redistribution respects the source/lock rule and its matching exposed query. PackageApplied reports the actual handler result; ordinary client request removal occurs for either result. Hero/Town completion handlers release pending state; Town success feedback now requires the actual server success; rejected Meeting redistribution forces a fresh revision without success feedback. No Java, JNI, action-ID, layout or window lifecycle change. Legacy packets are revalidated against current state but have no nonce/revision; this does not introduce exactly-once delivery for still-legal legacy requests. Thor redistribution's existing expected source/count rejects stale replays.
- Automated contract: 21 deterministic server scenarios drive real request visitors, queries, CGameHandler, CGameState mutation and acknowledgements; only transport uses the established in-memory server. Rejections compare all armies' slots/types/counts/stack and stack-artifact identities. Success cases cover owned Hero transfers/splits/merges/swaps/bulk, Town visitor, allied deposits, reward emptying, directional locks, last-stack retention, smart split, artifacts and complete redistribution. Invalid identities, players/connections, query/context, slots/actions/counts/overflow, creature mismatch, missing stacks, late invalid bulk destinations and stale redistribution are covered.
- Permanent validation: standard vcmitest registration plus a focused `army-transfer-tests` CMake target link the real `vcmi` facade and server. Existing Thor preflight builds/runs that target in non-Thor Linux using the standard native test-data procedure; ARM64 packaging depends on it. Existing standalone Thor suites and Android tests remain. No new workflow, signing or ARM64 cache change. A native boundary pass does not establish full desktop rendering/runtime compatibility.
- Local evidence: changed C++ translation units/new tests pass NDK r27 ARM64 C++20 syntax checks with warnings as errors, suppressing the existing incomplete-enum-switch warning. All 149 Android Thor JVM tests compile against API 35 and pass. Initial ad hoc JVM setup attempts failed on encoding/source selection; the corrected complete run passed. At the initial Windows handoff, host-native linking/execution was unavailable and remained a permanent preflight gate; the Linux follow-up below supplies local build/runtime evidence. Full package and physical behavior are pending.
- Phase D checkpoint/review: passed for the complete planned server boundary, including valid/rejected paths, all affected producers/consumers, query/player/direction ownership, pending-release and revision restoration. A separate critical full-diff pass found and fixed dialog-lock propagation (including disband/redistribution), false Town success feedback, and non-Hero stack-artifact conflict cleanup/creature targeting; affected syntax checks pass and focused regression cases cover those server paths. Reviewed final source/test/CMake/CI/docs inventory, all diffs and packet/serializer consistency; no generated files or unrelated user work included. At the initial handoff, native execution, guarded client compilation and device behavior remained CI/hardware gates, not inferred passes; the Linux follow-up below now verifies the native server scenarios.

Hardware acceptance: use a disposable game only after verifying the exact candidate artifact/receipt, package `is.xyz.vcmi.thor` and APK checksum.

1. Hero Meeting: quick/exact transfers, empty-slot moves, merge, swap, forward/reverse split, whole-army movement and multi-destination redistribution. Check conservation, retained units and stack/ordinary artifact management.
2. Hero/Town: internal management and Town/garrison/visitor transfers both ways, Hero swapping, recruitment and Town Services, with normal modal return.
3. Locked/non-removable armies: legal deposits and reverse-oriented deposits work; withdrawals, swaps removing locked troops and bulk removal leave both armies unchanged. Owned internal rearrangement remains available.
4. Last-stack/no-op rejection, rapid repeated transfers and redistribution after a source change: restore current controls with no duplicate movement, success feedback for rejection or stuck pending state.
5. Test allied deposits and neutral/reward collection where scenarios exist; another player cannot remove allied units. Record unavailable scenarios. Automated server cases remain the primary authorization evidence.
6. Open/close modals, toggle/reconnect the display and background/resume during pending input. Restore current armies/revision and the visible interactive parent, without stale gestures or residual windows.
7. Verify upper touch/controller focus and transfers, lower-disabled/single-screen operation and Adventure/Battle/recruitment regressions. Record failures/skips against the exact SHA/checksum.

No automatic merge, promotion or hardware-validation claim. After Slice 52 acceptance, recommend the bounded controller cancellation/navigation compatibility milestone, including dispatcher dependencies and upper/lower input regressions; defer the full activity/query migration and do not start either automatically.

- Candidate handoff (2026-10-18): reviewed implementation `88aa4f4129c11e1a26bfa191300a23afe16746e4` is published in [PR #43](https://github.com/CapnChaosDK/vcmi_thor/pull/43), targeting `ayn-thor-dual-screen`. After a fresh fetch/clean-tree/ancestry check, the permanent candidate branch fast-forwarded from `49d4dd6da2d8776b2b8123fa6206503193779da2` to that exact published SHA; independent ls-remote verification matches. [Thor candidate CI 39162121963](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39162121963) and [PR preflight 39162106414](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39162106414) were observed in progress. Status: `awaiting CI`. This receipt changes documentation only and leaves the candidate on the reviewed implementation. Native test execution, ARM64/client compilation, artifact/receipt/package/checksum verification, installation and physical acceptance are not yet observed. Follow the seven-part checklist above after exact-SHA CI and artifact verification; retain `awaiting hardware validation` until explicit user confirmation. No merge, promotion or device pass is claimed.

- PR #43 failure correction (2026-10-19): reproduced the focused target's startup failure after successful GCC 14/C++20 compilation and linking: `CONFIG/FILESYSTEM` was not found because Unix development-directory detection recognized `vcmitest` but not `army-transfer-tests`. Added the focused executable to the existing detection list, retaining the config/Mods checks and installed-path fallback. The same CMake target and `ctest -R '^ArmyTransferBoundary$' --output-on-failure` then pass all 21 scenarios on Linux with Boost 1.83 and the standard v2.0 test-data archive; no application binary or full vcmitest build is needed. Separate full-diff review and `git diff --check` pass. No gameplay, wire, UI, Android or workflow gate change; fresh remote CI and the existing seven-part exact-candidate hardware checklist remain required. The earlier in-progress CI receipts above are historical.

- Successful candidate/artifact receipt (2026-10-19): [Thor CI 39217037034](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39217037034) passed preflight (focused Thor native tests and all 21 real-server scenarios), focused Android tests, ARM64 compilation/packaging and package verification for exact candidate `078a28c0a6d86895d30d06253e4e7a1ff67b0759`. [Artifact 12170507729](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39217037034/artifacts/12170507729), `thor-candidate-arm64-39217037034`, was downloaded under ignored `out/thor-slice52/candidate-39217037034/`; its archive independently matches GitHub SHA-256 `0326a0b8e79c0543334f304a99efb87ee4e629482e1259277294b4ee9a850ec1`. APK SHA-256 independently matches the checksum file and exact-candidate receipt: `98159dc92d3e8694beac319997919b9852db17cde9c4bff5dfa5b019ce2156fa`. Local package inspection confirms `is.xyz.vcmi.thor`, version `1.8.0`/`1800`, ABI `arm64-v8a`. Receipt records a 214-second ARM64 build and warm cache, 802/846 hits (94.80%). Earlier failed/in-progress candidate statements are historical. Status: `awaiting hardware validation`; installation and the seven-part physical acceptance checklist above are not yet observed. No merge, promotion or full desktop client/runtime pass is claimed. This receipt changes documentation only, preserving the exact tested product/build tree.

- Installation receipt (2026-10-19): at the user's request, reconnected to their supplied wireless-debugging endpoint and confirmed model `AYN Thor`. Installed exact candidate `078a28c0a6d86895d30d06253e4e7a1ff67b0759` with `adb install -r -d` (`Success`, existing app data preserved), woke and launched package `is.xyz.vcmi.thor`, and observed process `31450`. Independently hashed the installed `base.apk` on-device: `98159dc92d3e8694beac319997919b9852db17cde9c4bff5dfa5b019ce2156fa`, matching the verified candidate/receipt. Installation and startup are confirmed; the seven-part physical behavior checklist remains pending user confirmation. Status: `awaiting hardware validation`. No merge or promotion performed. Documentation-only receipt; tested product/build tree unchanged.

- Hardware confirmation (2026-10-19): the user confirmed “all passed” for all seven supplied checks on the installed AYN Thor candidate `078a28c0a6d86895d30d06253e4e7a1ff67b0759`, installed APK SHA-256 `98159dc92d3e8694beac319997919b9852db17cde9c4bff5dfa5b019ce2156fa`. This records Hero Meeting transfer/merge/swap/split/bulk/redistribution and artifact checks; Hero/Town army, garrison/visitor, recruitment and service checks; locked-army deposit/rejection and unchanged-army checks; last-stack, rapid/stale input and pending-control restoration; allied/reward exchanges; modal/display reconnect/background restoration; upper touch/controller, lower-disabled, Adventure and Battle regressions. No failures or skipped checks were reported. Installation/installed bytes were independently verified; physical behavior is user-reported. Status: `hardware validated`. Earlier pending-device statements are historical. PR #43 remains open; no merge or promotion requested/performed. This documentation-only receipt preserves the exact tested product/build tree; a full desktop client/runtime pass is not inferred.

- Promotion and branch cleanup (2026-10-19): at the user's explicit request, [PR #43](https://github.com/CapnChaosDK/vcmi_thor/pull/43) merged normally with its head pinned to `d04aaf615285db6991ddd2fc2524c3805ffb9dc7`, producing product merge `fddb90d094eadc81f3b3d39e7a938e10f10d5931`. Comparison against the exact CI/hardware-tested candidate `078a28c0a6d86895d30d06253e4e7a1ff67b0759` contains only this backlog and the upstream compatibility assessment; the tested product/build tree is identical. Final documentation-head preflight `39313456423` was still in progress at merge time, not claimed passed; normal GitHub merge used no branch-protection override. The exact candidate's successful CI and user-confirmed hardware evidence remain the release evidence. The local product branch fast-forwarded to the merge. Fully merged `codex/slice-52-army-transfer-integrity` and `codex/complete-feature-development` were deleted locally/remotely; the fork retains only product and permanent candidate branches. The local permanent candidate branch fast-forwarded to the unchanged remote tested SHA. Eleven older local branches, including the pre-sync backup, retain commits outside product ancestry and are preserved; no unmerged history was force-deleted. Earlier open/unpromoted statements are historical. This promotion receipt changes documentation only.

## Candidate companion — complete build/validation workflow (2026-10-22)

- User-selected scope: extend `dev.vcmi.builds` from artifact downloader to a candidate companion with latest/running/failed build discovery, verified artifact/receipt/APK/checklist, Android installation outcome plus exact installed-byte verification, game launch, persistent per-candidate checks/notes and user-shared validation reports.
- Native game behavior is unchanged by the companion. Integrate on top of the current reviewed Slice 53 candidate rather than resetting its product tree. The structured checklist source is `CI/thor-validation-plan.json`; it includes Slice 53 controller/approach acceptance and the companion round trip. Historical hardware checklists and receipts remain preserved.
- Boundaries and tests are specified in [the companion contract](docs/THOR_CANDIDATE_COMPANION.md). Old candidates without plans remain installable only after receipt/APK verification and explicitly lack a helper checklist. Results are isolated by full candidate SHA and APK checksum, with fresh installed-byte verification on each saved result. Reports are not merge/promotion approval.
- Feature-completeness checkpoint and separate critical review: candidate discovery, verification, install/launch, result persistence, failure handling and reporting are implemented. Local Java compilation, three Python contract tests and diff checks pass. Signed helper CI, device contract checks, integrated CI handoff and the complete physical user journey remain pending. No new game APK, hardware pass or promotion is claimed.

## Slice 53 — Complete controller-driven battlefield navigation and safe cancellation

- Status: `awaiting CI` for the reviewed approach correction after user feedback; initial candidate CI passed, full hardware acceptance remains pending. Product base `dc637214c0ac68a7057965948302a40597618a97` was verified against freshly fetched `origin/ayn-thor-dual-screen` on 2026-10-20. Upstream #7772 head `6aa1bf766d54089017d7a638ba547c09dcef5467` and cancellation prerequisite `dfe0d541ce00eb233e5b0e1388185ee44a7de2ef` were fetched/inspected. No wholesale cherry-pick or merge.
- Behavior: left stick steps through adjacent native battlefield hexes, with symmetric configured dead zone, 320 ms initial repeat and 110 ms subsequent repeat, at most one step per frame. Right stick selects the nearest eligible living unit in the requested direction, including friendly units, using native unit geometry and stable-ID tie breaking. Bounds never wrap or enter display-only side columns; off-grid actors begin with playable-grid focus. Obstacles/unreachable hexes can be inspected but cannot submit an illegal action. The existing action cursor, target highlighting, movement/attack/spell preview and status bar show the current intent.
- Controls (default bindings): A confirms the current legal move, melee, ranged, tactics or targeted spell action on release. B cancels a pending confirmation or spell, clears an empty destination back to the actor, or opens the existing dismissible unit inspection window. Melee shoulders select native legal approaches; they never accidentally Wait/Defend on a melee target with only one approach. X is Defend and Y is Wait in native navigation, so both remain accessible while targeting. Back invokes the existing Auto button route in native navigation (including its configured finish-with-auto confirmation), while cursor fallback retains the original finish-with-auto shortcut; right trigger opens the native spellbook, left trigger retains creature actions/next tactics unit, Start retains options. Right shoulder ends tactics via the existing native shortcut. Left-stick click toggles native navigation/cursor fallback (superseding its battle hero-stats shortcut; hero information remains available through native UI). Cursor fallback preserves existing mouse-button bindings and native advanced interfaces, including retreat/surrender confirmations and spellbook navigation. Remapped bindings remain semantic: the configured accept/cancel, cursor/swipe axes and mouse-left/right bindings receive these battle meanings.
- Ownership: `BattleFieldController` owns only navigation intent and a value-only confirmation snapshot of actor ID, hex, target ID, approach, selected native action/spell and targeting mode. Focus uses existing hex geometry and hover dispatch; A invokes `BattleActionsController::onHexLeftClicked` directly, never a synthesized click. That owner selects/rechecks legality and uses the existing BattleInterface/callback/server path. No combat rules, retained unit pointers, battle-state model, Android actions, radial menu, assets or background thread are added. Both GPU and software battlefield rendering show the native selection cursor.
- Cancellation: the dispatcher pairs physical instance/control presses with their original window and resolved shortcuts. Window push/pop/bulk-pop/clear/detach/resize, turn/actor changes, device removal/remap, input-mode changes and shortcut reload cancel without release callbacks. A changed/illegal target, action, approach or actor cannot confirm, and release consumes its press once. Canceled presses remain latched until physical release; both axes of a live stick must reach neutral before reuse. Input resets and connection/remap sample already-held buttons/sticks and suppresses them until release. Device and focus/pause boundaries run in order with queued input on MainGUI; removed-instance input is rejected. CKeyShortcut and gesture/scroll owners clear their existing pressed/inertial state instead of executing release actions. Cancellation during an owner pop/clear/detach resets gestures without closing that owner a second time; ordinary cancellation may dismiss an active transient gesture window. Inspect popups retain only their opening right-click ownership; ordinary modal/result/spellbook restoration follows the unchanged native window stack.
- Thor integration: all legacy IDs, Extended V1 commands, masks, revisions and JNI shapes remain unchanged. Accepted lower Battle actions cancel pending upper controller intent before their existing native routes. The existing `clearThorActions()` lifecycle callback clears the bounded queues and requests one controller reset through the queue's mutex-protected flag; MainGUI consumes it before lower commands and ordinary frame input. Ordinary queue clears cannot erase a pending lifecycle reset. Java and lower-display focus/gesture behavior are unchanged.
- Automated acceptance: native production input seams cover staggered-grid adjacency/bounds, directional unit eligibility, legal approach cycling, move/melee/ranged/tactics confirmation, unavailable/rejected actions, changed actor/hex/target/direction/action/spell, repeated presses/release, modal/restored-parent ownership, reentrant cancellation, popup ownership, held axis timing/dead zone, connection/remap suppression and device isolation. Existing Thor suites cover Battle Quick Controls, revision/availability and native-route parity; an additional queue test pins lifecycle-reset delivery. Standard vcmitest and permanent Thor preflight register the controller suite. These deterministic tests use a native-legality oracle for input gating; they do not claim rendered battle, live server, real SDL or hardware coverage.
- Compatibility and risks: shared native behavior applies to SDL2/SDL3 and non-Thor clients. The adaptation excludes upstream family-specific bindings, glyph assets and prompt/side-panel layout. Validate timing/diagonal feel, two-wide units, spell targeting, held controls, queue/modals, GPU/software selection visibility and both display/focus paths on the exact APK. No proprietary assets or new wire protocol.
- Candidate handoff: publish the reviewed implementation branch/PR targeting `ayn-thor-dual-screen`, then advance only `ci/thor-candidate-validation` to that exact published SHA under the playbook. GitHub API access was forbidden during initial discovery; no remote PR/run is inferred from local tests. Do not merge or promote without explicit authorization and exact-candidate CI/device evidence.

Local implementation validation and completeness checkpoint (2026-10-20):

- Passed the permanent preflight's host-native compile/run command with extracted Boost headers: **189 tests / 17 suites passed**. After the last native shortcut-capture/Auto binding correction, rebuilt and ran the affected controller suite: **23 tests / 2 suites passed**. Unchanged Thor and animation results remain valid. The new lifecycle queue test passed in the consolidated run.
- Passed `g++ -std=c++20 -fsyntax-only` for changed shared native/SDL2 owners and both SDL3 input sources; reran affected owners after fixes. Thor-specific `BattleWindow`, `GameEngine` and JNI entry point guards also passed host syntax checks with `VCMI_ANDROID`/`TARGET_AYN_THOR`, JNI headers and a declaration of SDL's Android JNI hook. This is guarded source checking, not an NDK/ARM64 build or native link/runtime test. Key-binding/English JSON parsing and new binding/label, Back and tactics checks passed; extracted preflight shell syntax and `git diff --check` passed.
- Separate critical full-diff review checked the complete journey, native authority, target identity/legality, cancellation/reentrancy, owner restoration, both render paths, SDL2/SDL3 parity, lower command contracts, test registration, docs and changed-file inventory. Findings were fixed within this slice: gesture teardown could close an owner twice; off-grid actors lacked initial focus; direction aliases could capture Wait/tactics commands; per-axis cancellation needed whole-stick neutral; native Back needed the existing Auto button route. No known implementation gap remains from this review. The Phase D implementation checkpoint passes on code/input-test evidence; it does not establish unobserved rendering, CI or hardware behavior.
- Remote discovery: the fetched product matches the pinned base above; the GitHub fork's open-PR page showed **0 open / 43 closed**. GitHub API/`gh` access was forbidden and the configured token failed authentication. Publication/candidate results must be reported from the actual Git attempt, not inferred.
- Not run locally: complete Android/ARM64 package/signing, Android Gradle/JVM tests, the 21-scenario server target, a full desktop client link/rendered battle, or physical SDL/AYN Thor acceptance. This sandbox lacks the documented Android/JDK 17 dependency/signing environment and full native server build setup. The existing Thor workflow retains all those CI gates; no workflow, cache, signing or hardware gate was weakened. Hardware checklist below is ready for the exact successful candidate.

Hardware acceptance — pending, on one checksum-verified exact candidate:

1. Record candidate SHA, Thor CI run, package `is.xyz.vcmi.thor` and installed APK SHA-256. Left-stick navigate all edges/diagonals/obstacles; right-stick browse friendly/enemy and two-wide units. Check target/preview visibility, neutral/dead zone and repeat timing.
2. Complete legal movement, melee and ranged attacks with A; select melee approaches with both shoulders. Try unavailable destinations, rapid/double confirmation and changing target while A is held; no invalid/duplicate submission. Check X/Y Defend/Wait and lower Wait/Defend agree with native availability.
3. Use Back Auto start/stop and lower Auto controls; native spellbook, targeted and multi-target spells, cancellation, creature abilities, tactics move/next/end, options and retreat/surrender confirmations. Use cursor fallback for existing advanced interfaces. Verify lower controls enable/disable correctly during targeting, AI and pending actions.
4. Open/dismiss inspect, modal, spellbook and result windows; finish battle and return to Adventure. Hold A/B/shoulders/sticks through turns, modals, action completion and result dismissal: no release action in a new/restored window, no stale target or stuck input.
5. Disconnect/reconnect and remap controls while held; release to neutral and resume. Switch upper touch/mouse/controller; verify ordinary pointer recovery, preview and native/cursor-mode switching. No unexpected connection/remap action.
6. Toggle/disconnect/reconnect the lower display and background/resume with input held; check neutral/release recovery, one current lower deck, upper focus and independent gestures. No duplicate actions or residual navigation overlays after battle exit.
7. Recheck Adventure, Hero/Town, Battle Quick Controls, single-screen/lower-disabled and non-Thor behavior. Record every failure and skipped scenario against that exact SHA/checksum. Physical acceptance remains pending until user confirmation; CI is not hardware evidence.


Slice 53 publication/candidate receipt (2026-10-20):

- Published reviewed implementation `27c3a84c67a5de8b5858bae66cde5f7770755c9c` to `origin/codex/slice-53-battle-controller` and opened [PR #44](https://github.com/CapnChaosDK/vcmi_thor/pull/44) targeting `ayn-thor-dual-screen`. The connected GitHub tools became available and created/read the PR successfully; earlier CLI/API authentication failures describe that earlier path only, not current publication status.
- Re-fetched and verified the real permanent candidate ref (`078a28c0a6d86895d30d06253e4e7a1ff67b0759`) and published implementation SHA, then normally fast-forwarded `ci/thor-candidate-validation` to exact implementation `27c3a84c67a5de8b5858bae66cde5f7770755c9c`. Re-fetched implementation/candidate refs both match. Product history was unchanged; no force update or merge.
- The push triggered [Thor CI 39479125602](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39479125602), run 356, on the permanent candidate branch at the exact SHA. Last observed: `in_progress`; preflight dependency setup passed and its focused native tests were running. The ARM64 job, artifact, package/receipt/checksum verification and all physical acceptance remain unobserved/pending. Separate PR preflight [39479180547](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39479180547) was also in progress.
- Status remains `awaiting CI`; after successful exact-candidate package/checksum verification, use the seven-part hardware checklist above. Do not wait for the full ARM64 run in this implementation handoff. No CI success, APK installation, hardware pass, merge or promotion is claimed. This receipt changes documentation only; the reviewed implementation and candidate product/build tree are preserved.

Slice 53 approach follow-up (2026-10-21):

- User reported that attacks appeared limited to the right side, with other behavior working, then clarified that shoulder selection had not been tried because the controls were not explained. This is partial feedback, not exact-SHA/checksum hardware acceptance.
- Controls: focus an enemy with either stick, use left/right shoulder to cycle legal melee sides, then A to confirm. Stick navigation chooses the target hex. The corrected default selects the legal approach nearest the actor rather than a centered cursor's RIGHT/LEFT tie.
- Investigation confirmed centered target focus defaults to RIGHT when both horizontal approaches are legal, regardless of actor position. Native controller defaults now use actor position, matching the existing queue-target behavior. Shoulder cycling retains its native cursor/preview/submission route; regression checks exercise all eight approaches in both cycling directions, including double-wide top/bottom.
- Validation: 191 consolidated native tests and 25 final controller tests passed; changed battlefield native syntax and diff checks passed. Separate full-diff self-review and feature-completeness checkpoint passed: native legality, centered default selection, explicit shoulder override, confirmation and existing cancellation boundaries remain coherent; no transport or lifecycle state was added. Full corrected ARM64/package and device validation remain pending. Recheck default approaches from both sides and shoulder cycling through every legal side, including double-wide top/bottom, before accepting the corrected candidate.

- Corrected reviewed implementation `666cbf41f1aab844657bfeb2575ef4c86300e415` was published to PR #44, then the freshly fetched permanent candidate branch was verified as an ancestor and normally fast-forwarded to that exact SHA. [Candidate CI 39664344596](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39664344596) was observed queued; [PR preflight 39664304247](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39664304247) was in progress. Status: `awaiting CI`, then corrected APK/checksum hardware validation. No merge or promotion.

Candidate companion delivery receipt (2026-10-22):

- Reviewed integrated implementation `9e5fa181e4b9193100724ca647629302d05c23c5` preserves Slice 53 game code and adds the standalone helper plus checklist packaging. [PR #45](https://github.com/CapnChaosDK/vcmi_thor/pull/45) is stacked on PR #44 for a focused companion review. Final review fixed immediate-cancel service cleanup; Java compilation and diff checks passed afterward.
- [Helper CI 39824144647](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39824144647) passed release/debug/test compilation, Android lint, three Python contract tests and package/signature checks. Signed release 0.3.0 (versionCode 4) SHA-256: `de136b9e938bdc0a576614f793fd302e553b4f4da775b0b3baf9614c87be205d`; stable certificate SHA-256: `c2b4d17842dc56e748afef044e78bd6d96cda0d2e853b9f9c2caf29276cee80d`.
- Updated the connected Android 13 AYN Thor with `adb install -r`, preserving helper data. Candidate contract and isolated encrypted-token instrumentation suites both passed against the release app; test-only APK removed. Version and non-debuggable flags verified, app launched, home screen visually inspected. These synthetic contract checks do not claim a complete real candidate download/install/checklist or game hardware pass.
- Fetched and verified the permanent candidate ancestry, then normally fast-forwarded it from `666cbf41f1aab844657bfeb2575ef4c86300e415` to the exact published integrated SHA. [Thor CI 39824620408](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39824620408) was observed in progress. Status: `awaiting CI`, then exact APK/checksum hardware validation using `CI/thor-validation-plan.json`. Product branch unchanged; no PR merged or product promoted. This receipt is documentation only; candidate remains pinned to the implementation SHA.

## Slice 53 and companion hardware acceptance (2026-10-22)

- User confirmed: “both helper app passed and most recent candidate feature build” and explicitly requested handover updates, PR merges and unused-branch cleanup. This accepts the supplied candidate checklist; no failures or skipped checks were reported. Physical behavior is user-reported, not inferred from CI. No fresh installed-byte read was possible this turn because ADB had no connected device.
- Latest successful candidate is `9e5fa181e4b9193100724ca647629302d05c23c5`, run [39824620408](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39824620408), artifact `thor-candidate-arm64-39824620408`. Downloaded APK bytes independently match receipt/checksum `17516eb8d8d47a5d01e3fb084e5ac31de719f93526def668bf9564b1344f4b6b`, package `is.xyz.vcmi.thor`. Preflight, ARM64, focused native/Android/server tests and package gates passed. Packaged checklist digest: `b9d73c0e795e42e8620887ca662ef54d5956bfff8579c31d02417976e495bf8e`.
- Helper 0.3.0 acceptance refers to the installed signed release from CI `39824144647`, APK SHA-256 `de136b9e938bdc0a576614f793fd302e553b4f4da775b0b3baf9614c87be205d`. Earlier device contract/token checks and release installation evidence remain valid; this confirmation supplies the physical workflow acceptance previously pending.
- The reviewed merge head differs from the tested integrated candidate only in handover Markdown. Preserve the exact tested product/build tree during normal stacked PR merges. No new candidate build is required for these documentation-only receipts.

Promotion and cleanup receipt (2026-10-22):

- At the user’s explicit request, PR #45 merged normally into the Slice 53 branch with its head pinned to `8a35e93785ae9d94223081afad57e7e975126959`, producing `c7461d5b753ae552efa968ecc0c9db39187e3cb5`. PR #44 then merged normally into `ayn-thor-dual-screen` with that exact head pinned, producing `c606acd87b21cd03ed6a32ea38759bfadd4002fe`. No protection override or history rewrite was used.
- Comparisons before and after promotion show no non-Markdown differences from tested integrated candidate `9e5fa181e4b9193100724ca647629302d05c23c5`. Its successful CI and user-confirmed hardware acceptance remain the release evidence; new merge-triggered preflights are not claimed passed here.
- Verified both feature tips were ancestors of product, then deleted remote `codex/vcmi-builds-helper` and `codex/slice-53-battle-controller` plus local `codex/vcmi-builds-http415`. Local product fast-forwarded to the merge. The fork and local checkout retain product and permanent candidate branches; candidate remains pinned to the hardware-tested SHA. No open PRs remain. Upstream refs are untouched.
- At the time of this receipt, helper changes used the signed workflow on
  `codex/vcmi-builds-helper`. That procedure was retired after extraction to
  [VCMI Builds](https://github.com/CapnChaosDK/vcmi-builds). The permanent Thor
  candidate pipeline continues to use the current validation plan.


## Slice 54 — Safe callback lookups and stale-action handling

- Status: implementation complete and independently self-reviewed; candidate CI successful and `hardware validated` by the user on 2026-10-23, based on fetched product `b98058529`. Adapt upstream callback reference `e2324033600611a182cfb10b6ae4db024ccc7d18` to this fork without activity/query, serializer or packet migration. Refreshed upstream develop is `610c3cbec`.
- Contract: `getObj`, const `getTile` and `getPlayerState` require accessible identities and throw on absence. `tryGetObj`, `tryGetTile` and `tryGetPlayerState` return null for expected absence without log noise. Hero/Town getters remain nullable typed, visibility-aware lookups. Missing-player status stays `WRONG`. Native mutation access is unchanged.
- Scope: interface/implementations, editor, AI, client/server and Lua parity; audit fork-specific lower-map fog and Slice 52 army request paths. Preserve required invariants; optional server targets must reject with negative acknowledgements so pending controls recover. MainGUI retains revision/identity revalidation and the server retains ownership/query/turn/integrity validation. No Java, JNI, action-ID or presentation changes.
- Acceptance: actual callback tests cover visibility withdrawal/restoration, ownership changes, removed/invalid identities and map bounds; real server tests cover missing requests and rejection acknowledgements. Register with both normal tests and the existing non-Thor army boundary gate. Native Thor contracts and ARM64 packaging remain required gates.
- Hardware: the [structured candidate checklist](CI/thor-validation-plan.json) covers lower-map visibility, Hero/Town/Meeting actions and pending recovery, movement, neutral battles/controller controls, modal restoration and display/background lifecycle. Historical checklists remain in Git history and exact-candidate artifacts. No CI/device pass or promotion is claimed.
- Risks: throwing at an optional call site, bypassing visibility through raw access, stale identities, missing rejection acknowledgements and non-Thor/editor/Lua API parity. Activity/query migration and chunked saves remain separate milestones.


### Slice 54 local validation and completeness checkpoint (2026-10-22)

- Phase D completeness: the strict/optional API and its client/server/AI/editor/Lua consumers are integrated; expected absence retains visibility and ownership checks, normal MainGUI/window ownership and server rejection acknowledgements. Seven real callback scenarios and two added server scenarios cover missing/removed identities, fog withdrawal/restoration, ownership changes, typed/null contracts, map bounds, teleport probes, stale army requests and invalid shipyard rejection without spending resources. The structured device checklist is ready.
- Separate critical full-diff self-review checked required versus optional callers, nullable top-object semantics, AI startup/threat scans under fog, non-coastal shipyards, delayed selection, neutral battles, rejection/pending recovery, protocol/lifecycle isolation, test registration and documentation. Findings were corrected before the final pass; no known implementation gap remains. The existing native/Android revision, queue and gesture contracts are unchanged.
- Local C++20 ARM64 syntax checks passed for all 58 changed/new non-Lua translation units with the Thor define, using the installed NDK clang and compatible existing Boost/TBB headers. The final changed server implementation/test were rechecked after review corrections and both passed. Earlier checks without the Thor define also compiled the applicable native/client/server/AI/test paths. These are syntax checks, not runtime or desktop-platform passes.
- `python -B -X utf8 CI/thor_validation_plan.py` and `python -B -X utf8 -m unittest discover -s CI -p test_thor_validation_plan.py` passed (three contract tests). `git diff --check` passed; status, inventory and complete diff inspected. Generated Python caches were removed; local validation inputs/outputs remain ignored.
- Not run locally: native callback/server/Thor runtime suites, Lua compilation (local Lua headers unavailable), complete CMake/ARM64 package, or full desktop/editor runtime. The existing Linux/JDK 17 Thor preflight/candidate workflow must compile/run the native boundaries and build the full package. No signing material or build-cache policy changed. Hardware status remains `awaiting hardware validation` after CI/artifact verification; no device pass or promotion is claimed.


### Slice 54 publication and permanent candidate handoff (2026-10-22)

- Published reviewed implementation `e2a93b69991db66eee6b8b070e918b97a54e7a83` on `origin/codex/slice-54-safe-callbacks`; opened [PR #46](https://github.com/CapnChaosDK/vcmi_thor/pull/46) targeting product. Implementation publication succeeded through the configured Git remote; the connected GitHub tools created the PR. CLI authentication status is not a publication verdict.
- Freshly fetched and verified the published implementation and permanent candidate ancestry, then normally fast-forwarded `ci/thor-candidate-validation` from hardware-tested `9e5fa181e4b9193100724ca647629302d05c23c5` to that exact implementation SHA. Remote candidate head independently confirmed with `ls-remote`. No force update or product/history rewrite occurred.
- [Thor CI 39834081628](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39834081628), triggered by the candidate push, was observed `in_progress` for exact SHA `e2a93b69991db66eee6b8b070e918b97a54e7a83`. Status: `awaiting CI`; do not treat this handoff as a successful preflight, runtime-test, ARM64 or device result. This receipt changes documentation only and does not move the candidate.
- Next gate: if preflight and ARM64 both succeed, verify the artifact digest, receipt, package `is.xyz.vcmi.thor` and APK checksum, then install preserving data and complete the packaged `CI/thor-validation-plan.json` checks. Record failures/unavailable checks and obtain user acceptance for that exact SHA/checksum before promotion. If CI fails, fix the first real failure and submit a newly reviewed exact candidate. No PR merge or promotion is authorized or claimed.


### Slice 54 follow-up — Native preflight compiler cache (2026-10-22)

- User requested reducing the cold native preflight build cost. The prior integrated run spent 15m19s in the server build/test step and 17m16s in preflight. Slice 54 run 39834081628 has now passed preflight; ARM64 was observed in progress. No APK/device acceptance is inferred.
- Scope: add a separate 2 GB native ccache to the existing Thor workflow. Compatibility keys bind runner OS/architecture, Ubuntu 24.04, Release/no-PCH configuration, compiler/dependency fingerprint, same ref and commit. Restore is compatible/same-ref (pull requests read their trusted base ref); only successful trusted product/candidate refs save, with pull requests read-only. Generated build trees and test data are not cached.
- Native C/C++ launchers are explicit and verified, source/header checks remain intact, sloppiness is empty, and only native preflight disables PCH to permit safe object reuse. The two-worker build, every native/army/callback test and timeout remain. Android's PCH/compiler cache, Conan archive, Gradle cache and signing/packaging gates are unchanged. Stats prove cacheable calls and report restore key, hit/miss/size and build duration.
- Acceptance: workflow/schema and all embedded Bash scripts parse; independent full-diff review verifies cache isolation, trusted save conditions and unchanged validation gates. The first trusted CI run is cold and seeds the native cache; only a later compatible trusted run can establish measured warm reuse. No speedup is claimed from source inspection. Existing Slice 54 device checklist remains applicable to the next exact candidate; no extra gameplay/UI changes are introduced.

- Local validation: official checksum-verified actionlint 1.7.12 passes the workflow, all 19 embedded Bash scripts pass `bash -n`, and `git diff --check` passes. The separate full-diff release review checked every cache setting, key/restore boundary, save predicate, CMake flag and retained test/package gate; the completeness checkpoint passes for this CI-only boundary. Native cold/warm execution remains awaiting CI; no local Linux build or hardware result is claimed.

- Cache follow-up publication: reviewed implementation `9700fba151a0835fbacc7ea3f339d14dc6429a5b` is published on PR #46. Original Slice 54 run [39834081628](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39834081628) completed successfully, including native preflight, ARM64, Android tests and cache save; its 191 focused Thor tests and real callback/server gate passed. Artifact bytes/package checksum have not been independently verified in this follow-up, and no hardware pass is claimed.
- After that run completed and saved its existing ARM64 cache, fetched/verified the refs and normally fast-forwarded the permanent candidate from `e2a93b699` to exact published `9700fba151a0835fbacc7ea3f339d14dc6429a5b`. [Thor CI 39838066632](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39838066632) is observed `in_progress` for this SHA. Status: `awaiting CI`. The first trusted native cache population and later warm reuse remain unobserved; this receipt does not claim either. Existing checksum/device gates still apply to the final exact candidate, and no PR merge/promotion is authorized or claimed.

### Slice 54 status refresh (2026-10-23)

- A fresh fetch shows PR #46 already merged to product commit `77db689b2fbd89ea797d1a3c77c6c642b9b1800f`; comparison against exact candidate `9700fba151a0835fbacc7ea3f339d14dc6429a5b` changes only this backlog. The local checkout fast-forwarded cleanly to that product commit. This records observed remote history, not an authorization or merge performed during this status refresh.
- The public page for [Thor CI 39838066632](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39838066632) displays `Success` and lists Thor preflight and Thor ARM64 candidate jobs for `9700fba`. The GitHub API returned `Forbidden`, so this update does not claim independently inspected job logs, artifact digest, APK checksum, installed bytes, or device acceptance. The original implementation run `39834081628` is recorded as passed above. Current status is `awaiting hardware validation`, with artifact/APK verification still required before installation.

### Slice 54 hardware acceptance (2026-10-23)

- The user confirmed that the current Slice 54 candidate was validated. In this handoff, that candidate is exact SHA `9700fba151a0835fbacc7ea3f339d14dc6429a5b`, run `39838066632`, with the five-part structured checklist in `CI/thor-validation-plan.json`. No failed or skipped check was reported. This is user-reported physical acceptance; the preceding status refresh remains a historical observation made before the confirmation.
- Product merge `77db689b2fbd89ea797d1a3c77c6c642b9b1800f` contains the same product/build tree as that candidate; only backlog Markdown differs. The public CI run reports success. This environment could not retrieve the artifact or APK digest, so the exact installed checksum and installed-byte verification are unrecorded rather than inferred from the user's brief confirmation. No new build or merge was performed for this receipt.

## Covered-query reply isolation — Slice 55 security prerequisite

- Status: `hardware validated` by user report on the exact candidate; the downloaded artifact and installed-byte checksum were not independently available in this environment. This is a complete authorization boundary within the legacy query protocol, separate from the larger activity migration below.
- Behavior: when a player answers a question temporarily covered by another query, the server may store the answer only on that player's own pending question. A different player cannot target that buried question by its ID. Once the covering query ends, the rightful owner's stored answer follows the established resolution path. Normal top-of-stack replies and acknowledgements remain unchanged.
- Boundary: `CGameHandler::queryReply` uses a player-scoped lookup only for covered replies; `QueriesProcessor` rejects invalid players and searches that player's stack. The authoritative server owns the query and reply; no Android/JNI presentation or protocol field changes are involved.
- Automated acceptance: real-server wrong-player packet rejection leaves both stacks and the target answer untouched; an owner's covered answer is retained and applied after the covering query closes. The existing army-transfer/server regression suite runs alongside these cases.
- Candidate and hardware acceptance: the five-check structured checklist packaged with exact candidate `f70ae38382afc1115ef2c286699dc961908183fb` covers Hero Meeting and Town exchange/dialog responses, battle result/level-up dismissal, movement interruption/resume, and lower/upper presentation and input recovery. Multiplayer wrong-player packet isolation is proved by the server test; ordinary device play cannot manufacture that packet.
- Risks: query lifetimes and nested UI acknowledgement can strand a turn if altered. The full activity migration still owns broader question lifecycle, serialization and continuation work.
- Publication receipt (2026-10-23): reviewed implementation and structured checklist at `f70ae38382afc1115ef2c286699dc961908183fb` were published on `codex/covered-query-reply-isolation`; [PR #52](https://github.com/CapnChaosDK/vcmi_thor/pull/52) targets `ayn-thor-dual-screen`. After checking the product and permanent candidate refs, the candidate branch fast-forwarded from `9700fba151a0835fbacc7ea3f339d14dc6429a5b` to that exact SHA, triggering [Thor CI 39928810263](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39928810263). The run was observed `in_progress`; no CI pass, artifact, APK hash, hardware pass or merge is claimed. The focused `ArmyTransferBoundary` suite and checklist schema tests passed locally.
- CI completion receipt (2026-10-23): the same exact run later completed successfully. Both Thor preflight and ARM64 jobs passed, including the real-server regression gate, Android tests, package verification and artifact upload. GitHub lists artifact `thor-candidate-arm64-39928810263` (ID `12492155013`) with ZIP SHA-256 `2d603e994f6e09236b4689ef3c54d627f3dd95eb0547111d17653041e101807a`; the ARM64 job log reports package `is.xyz.vcmi.thor` and APK SHA-256 `213c135a03efb06b429aed66254248b8f532ec3796752d6987400ce214fc085d`. This environment could not retrieve the 40 MB ZIP to hash its bytes independently. Use the companion to verify the archive, receipt, APK and installed bytes before recording the five packaged checks. No physical acceptance or merge is claimed.
- Hardware acceptance receipt (2026-10-23): after the exact CI candidate and its five packaged checks were handed off, the user reported “All passed.” This records user-reported completion of Meeting exchange, Town dialogs, battle/level-up, movement recovery and display/input checks for candidate `f70ae38382afc1115ef2c286699dc961908183fb`. No failures or blocked checks were reported. The companion's exported result and installed-byte hash were not supplied, so this repository cannot independently verify the installed bytes. PR #52 remains unmerged; no product promotion is inferred from this acceptance.
- Promotion receipt (2026-10-23): after the user explicitly authorized merging, PR #52's final preflight passed on documentation receipt `9535c1f5749580473a84c5a3199cac090ca22d24`. GitHub merged it into `ayn-thor-dual-screen` as `12699f09e83c09c4b9dfd32c32433e41cf941147`. The merged product/build tree differs from exact tested candidate `f70ae38382afc1115ef2c286699dc961908183fb` only in `AYN_THOR_BACKLOG.md`. No new APK or device result is inferred from the merge.

## Slice 55 reply-validation stage — Server question answer contract

- Status: `hardware validated` by the user's 2026-10-23 report for exact implementation candidate `e9a00c57804f6aa4c44ca866af4a5e22c88b6632`. Both CI jobs passed; the installed-byte receipt was not provided for independent verification. This completes one input-validation boundary in the existing query runtime; it does not switch to upstream activities or change network packet fields.
- Behavior: only a player affected by a question may answer it. A dialog needs a value; blocking selection accepts only 0 through the number of components, hero/commander level-up accepts only an offered skill index (or 0 when no skill is offered), and battle result accepts only dismiss/replay 0 or 1. A second participant may not close the initiator's exchange. Invalid, missing or premature answers reject without removing the question, applying rewards, or acknowledging success. Existing generic null cancellation and teleport's -1/random-exit convention remain accepted.
- Boundary: the authoritative `CGameHandler::queryReply` validates both top and covered answers before `setReply`; each query type owns its answer contract. `CGarrisonDialogQuery` records its initiator explicitly at the Hero Meeting or Town visitor call site. Android/JNI and the client packet schema are unchanged.
- Automated acceptance: real-server packet tests cover missing, negative and out-of-range selection/level-up answers, unoffered hero level-up, commander level-up bounds, and a partner's attempted exchange dismissal followed by the initiator's valid dismissal. The existing covered-reply and army-transfer tests must keep passing.
- Candidate acceptance: the current [structured checklist](CI/thor-validation-plan.json) covers Hero Meeting and Town exchange ownership, valid choice/cancel dialogs, hero/commander level-up, battle result/replay, teleport selection/cancel, and display/input recovery. Malformed packets are tested by the server suite rather than device UI.
- Risks: rejecting a legitimate sentinel or early prompt can strand the player, especially after a nested battle or visit. The full activity migration still owns settled multi-player questions, duplicate/stale reply idempotency, continuation and serialization.
- Publication receipt (2026-10-23): focused `army-transfer-tests` built and its `ArmyTransferBoundary` regression suite passed after the final source change. The structured checklist validator and all three unit tests passed; `git diff --check` and an independent full-diff review passed. The implementation and checklist were published on `codex/slice-55-answer-validation` as [PR #53](https://github.com/CapnChaosDK/vcmi_thor/pull/53). After verifying the product and candidate refs, the permanent candidate branch fast-forwarded from `f70ae38382afc1115ef2c286699dc961908183fb` to the exact implementation SHA, triggering [Thor CI 39956198463](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39956198463), observed `queued`. This later backlog-only receipt commit is not part of the candidate tree.
- CI completion receipt (2026-10-23): that exact run completed successfully. Thor preflight passed checklist validation, focused native Thor tests and authoritative real-server army regressions; ARM64 passed APK build, focused Android tests, package/checksum verification, receipt binding and artifact upload. GitHub lists artifact [`thor-candidate-arm64-39956198463`](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/39956198463/artifacts/12503820000) (ID `12503820000`), upload ZIP SHA-256 `ae654b4ad436b6085b361634da936e970d199e2dbc56f1aaeec2ed3be46fb8b7`. The ARM64 job log reports package `is.xyz.vcmi.thor` and APK SHA-256 `3d7d7f948c8139f894546386ea8ede66cfea030e9c44b86af48a2e79a1038232`. The ZIP and APK bytes were not independently downloaded here. Use the Thor companion to verify the artifact, receipt, APK and installed bytes before recording the five packaged device checks. No hardware pass or merge is claimed.
- Hardware acceptance receipt (2026-10-23): after the exact candidate and packaged checklist were handed off, the user reported “All passed.” This records user-reported completion of exchange ownership, choice/cancel dialogs, hero/commander level-up, battle/teleport answers, and display/input recovery for candidate `e9a00c57804f6aa4c44ca866af4a5e22c88b6632`. No failures or blocked checks were reported. The companion's exported result and installed-byte hash were not supplied, so this repository cannot independently verify installed bytes. PR #53 is still open; no product promotion is inferred from this acceptance.
- Promotion receipt (2026-10-23): after the user explicitly authorized merging, PR #53's final documentation receipt preflight passed and GitHub merged it into `ayn-thor-dual-screen` as `99c3d19d228535e3bcdd50a7973c6499b67bb6c4`. The merged product/build tree differs from exact tested candidate `e9a00c57804f6aa4c44ca866af4a5e22c88b6632` only in `AYN_THOR_BACKLOG.md`. This later promotion receipt is documentation-only; no new APK or hardware result is inferred.

## Slice 55 — Activity and question lifecycle migration

- Status: `hardware validated` by the user on 2026-10-25, with promotion authorized in PR #54. Implementation, independent source review, the complete native regression gate and ARM64 candidate CI passed on exact candidate `d275285d37789af0ae3751518e2e82b95b7cedf2`; see the CI and acceptance receipts below. The earlier covered-reply and answer-validation stages above remain validated historical prerequisites.
- Source: adapt the upstream activity migration from `f5144abacc22cd3f448d28c18df42d2e3be25128` through `5fc20d39564cda847fbc50662ca1667a47854908`, based on `f06d7ee58d8dac601e886dfef79accae819bdabf`, onto product `06ff1c27cb73d0f9174f790dc69680680f3e56ff`. This is a selective semantic adaptation, not an upstream merge; unrelated skill, battle-effect and save-format features are excluded.
- Contract: replace the query runtime and its client/AI/Lua consumers together. The authoritative server owns question allocation, player authorization, answer validation, covered-reply retention, once-only shared removal and routine settlement. An absent, unknown, wrong-player, duplicate, superseded or already-finished question cannot apply a new answer. Ordinary null cancellation, teleport -1/random-exit and the reserved standalone pause reply retain their semantics.
- Continuation: explicit routines own hero/commander level chains, map visits, Town buildings and turn start. Object-specific plain JSON keeps the offered reward/choice and remaining rewards with the visit rather than mutable object fields. Resumed routines re-resolve object IDs. Battle results finalize once, then level-ups finish before the visit learns the battle outcome. Exchange initiators own closure; eligible idle remote human allies may donate their own troops/artifacts, receive server-driven closure and recover held artifacts and timers.
- Thor/native compatibility: retain the fork's complete army ownership, transaction, garrison-lock and stale-lookup boundaries, custom redistribution packet, artifact pending-request guard and upper-window lifecycle. Exchange refresh never enables a partner's Close button. Teleport movement matches its question and request acknowledgement, stops on rejection and continues only after the actual teleport question resolves, including covered replies. Java/JNI protocols remain unchanged.
- Serialization: question packet type numbers and field ordering remain stable. The obsolete interface-ready pack stays as a registered no-op for old replays. A new creature save version consumes the old refused-joining byte on legacy load; that transient state now belongs to the visit. Runtime continuations are not serialized: saves require idle stacks or standalone pauses across all players; a pause covering turn-start work is not saveable. Existing before-visit saves remain on their settled boundary.
- Automated acceptance: preserve and migrate real-packet army and callback regressions; add the activity/routine, multiplayer settlement, reward, level-up, battle and turn-start integration suite to the existing `army-transfer-tests`/`ArmyTransferBoundary` gate. Include invalid player/absent question, finished covered reply, saveability and legacy/current creature serialization checks. The fork has no level-granting secondary-skill feature, so that upstream-only test is adapted to its actual secondary-skill reward behavior.
- Device acceptance: the single current checklist is [CI/thor-validation-plan.json](CI/thor-validation-plan.json), covering exchange ownership, nested rewards/turn start, battle/teleport movement, save/load and display/input restoration on the exact checksum-verified candidate.
- Validation: local full compilation is currently blocked by missing CMake/Ninja and Boost/development headers; the compiler reports missing `boost/version.hpp`. Shell network access is unavailable and network permission attempts were aborted. Connected GitHub reads work. Checklist unit tests passed; the independent source review is recorded below. Native runtime, Android/ARM64 and hardware validation remain separate pending gates. The permanent candidate workflow runs the native gate before ARM64 packaging.
- Risks: partial conversion can strand a turn, double-apply a reward/battle, close an ally's exchange or resume movement before its question settles. This record is not a completion receipt.

- Draft publication (2026-10-25): GitHub commit `09d279e143611d42bd4dfef606266f86f6a918bb`, tree `0750efaee073fbb8e10489ee446a9defa768c1d6`, is published in draft PR #54. The tree is byte-identical to initial local implementation `9decb0118`; GitHub assigned different commit metadata. Run `40180280212` has passed the checklist and focused native Thor tests and is building the authoritative native gate. Review follow-ups are being collected before the final integrated candidate; no ARM64 or hardware pass is claimed.

- Independent source review: checked native/player ownership, stable-ID re-resolution, shared settlement, deferred reward state, packet registration/layout, save boundaries, client dialog lifetime, native window restoration, Thor redistribution and artifact acknowledgements. Fixed a dialog-queue use-after-pop, constructor callback capture, partner Close re-enabling, stale actor continuations and fallback AI sentinel/empty-choice answers. Source completeness covers the full journey; executable native/Android/ARM64 and device evidence are still separate gates. Follow-up tests exercise duplicate covered/completed packets, teleport exit bounds and a hero removed during level-up.

- Initial preflight result: run `40180280212` passed focused Thor tests and compiled the core library/Lua/fallback AI, then failed in server translation units because `CGameHandler.h` lacked forward declarations for its new `HeroLevelUp` and `CommanderLevelUp` return types. Added both declarations; no native server-suite pass is claimed for that run. Queued client level-up dialogs also re-resolve hero IDs and ownership before showing, rather than retaining game-state pointers.

- Preflight feedback ordering: build `vcmiservercommon` first in the same configured native tree, then build/run the unchanged complete ArmyTransferBoundary target. This catches server integration errors before the longer core build, reuses successful objects within the job and keeps dependency/cache, test and packaging gates intact.

- Follow-up preflight: run `40181880664` passed focused Thor tests and reached the early server build. Battle processor/result translation units compiled; `BattleActivities.cpp` then exposed a missing complete `CArmedInstance` include after the pointer-to-ID conversion. Added the owning header. No server-test or ARM64 pass is claimed.

- Third preflight: run `40182231294` compiled the complete server target and core library, then found test-only compile errors: direct access to the now-private commander member and incomplete serialization types. The answer-boundary test does not need a commander instance; removed that unused setup and included the concrete serialization dependencies. No native runtime pass is claimed. The next preflight compiles both regression translation units early with their real target flags before linking the full gate.

- Final answer-contract review also bounds pause, exchange and open-window dismissal to 0, validates script-dialog choices while retaining null cancellation, and removes an unused copied battle-result field. Real-packet regressions cover the added dismissal/script boundaries.

- Candidate/runtime failure receipt (2026-10-25): exact candidate `40184edca5415ab01caa66eaa5b20aed89d31036` was handed to `ci/thor-candidate-validation` in run [40189280302](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40189280302). The complete native executable compiled; checklist and focused Thor tests passed. ArmyTransferBoundary crashed in the commander-level-up packet regression because its fixture had not enabled commanders, so the real level-up packet dereferenced a missing commander. ARM64 packaging was correctly skipped. Follow-up `0296890cec3db4eeb94e350e7a42cad771fee8df` enables commanders through the map setting in a dedicated fixture and asserts their existence before the packet test. Other army tests retain their original settings. The regression still uses the production packet and level-up application path.

- Review/checkpoint after the runtime fix: the change is confined to test setup; no production guard or acceptance assertion was removed. Native compilation is now observed, but the full runtime suite must pass on the corrected candidate. The structured hardware checklist remains ready; no APK, device acceptance or merge is claimed.

- Corrected-candidate runtime result (2026-10-25): run [40190603139](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40190603139) at `cb059576bd477fdc0fb76929ff1f4bf3d2cb8869` completed all 115 native tests. The commander regression now passes; 110 tests passed overall. Four army regressions exposed an incorrectly migrated test helper that inferred the exchange initiator from the upper army owner, including neutral reward armies and allied garrisons. The helper now takes an explicit initiator (the requesting red player by default), and the wrong-player isolation case explicitly uses blue. Production exchange call sites already supply the visiting/initiating player. The fifth failure used a real timer pause with an empty player registry; the save-boundary test now initializes a live two-player map, preserving all cross-player and turn-start continuation assertions. All five failures are corrected in fixture setup without changing production authorization or removing assertions. Full native runtime validation must still be observed on the corrected tree.

- Successful candidate receipt (2026-10-25): [Thor CI 40193831750](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40193831750) completed successfully on exact candidate `d275285d37789af0ae3751518e2e82b95b7cedf2`, tree `62c718433f7cbf76148b6b9120bd44a1c1040cef`. Both preflight and ARM64 jobs passed. Preflight passed the checklist, 191 focused native Thor tests and the complete ArmyTransferBoundary runtime gate after correcting all five fixture failures. ARM64 compiled the integrated client/server/AI code, passed the configured Android tests and package checks, and uploaded artifact `thor-candidate-arm64-40193831750` (ID `12600171161`, 40,580,377 bytes). GitHub artifact ZIP digest: `abe34ca9a8e848194f8669ab4acf54b369f2ac70f98c4197bc17346035a64c4e`; job-reported APK SHA-256: `f44b2adae35d1314595272b1c848313e2371607945a340da803332b8076edcf3`; package: `is.xyz.vcmi.thor`. These hashes come from GitHub metadata and job logs; the archive and installed bytes were not downloaded/hashed independently here. Use the companion to verify the artifact, receipt, APK and installed bytes, then complete the five packaged hardware checks. The candidate ref remains on this exact tested implementation; this receipt changes only backlog Markdown. No device acceptance or merge is claimed.

- Hardware acceptance and merge authorization (2026-10-25): after receiving exact candidate `d275285d37789af0ae3751518e2e82b95b7cedf2` from successful run `40193831750`, the user reported “all passed, ready to merger”. This records user-reported completion of all five packaged checks: exchange ownership/transfers, nested rewards and turn start, battle/teleport continuation, save/load, and display/input restoration. No failure or blocked scenario was reported. The companion export and installed-byte verification were not supplied for independent inspection. The user explicitly authorized merging PR #54. The final implementation tip differs from the tested candidate only in backlog Markdown; the native/client/Android/build/test/checklist tree is identical. The latest pre-acceptance PR preflight also passed in run `40197268289`. The permanent candidate branch retains the hardware-tested SHA.

## Upstream-base reconciliation — 2026-10-25

- Contract: use the complete pinned upstream engine, server, serializers, packet
  registrations, AI and primary input behavior. Retain only second-screen display,
  bounded transport, current owner/UI routes, acceptance tracking and Thor packaging.
- Approved compatibility changes: remove custom multi-slot redistribution and reserve
  action 22; mount new `vcmi-data/Saves-upstream` while leaving old `Saves` files for
  the old APK. No conversion, old replay support or mixed-version interoperability
  is claimed. Standard lower transfers/splits and upstream bulk actions remain.
- Architecture: fresh upstream tree with pre-engine-migration Thor overlay adapted
  to current APIs. Existing callback APIs stay upstream-owned; a small client-side
  scoped observer captures their actual request IDs. The lower army adapter delegates
  bulk behavior to upstream. General Slices 51–55 adaptations are not carried.
- Acceptance: [upstream overlay contract](docs/AYN_THOR_UPSTREAM_OVERLAY.md) and
  [CI/thor-validation-plan.json](CI/thor-validation-plan.json). The former Slice 55
  checklist is retained as [historical JSON](docs/AYN_THOR_SLICE_55_VALIDATION_PLAN.json).
- Local validation: all 48 changed native production translation units passed Android
  syntax checks, all eight Thor native test translation units parsed, and 19 affected
  native translation units also passed without the Thor flag. All 144 JVM cases,
  three checklist tests and the Git-fixture scope-policy test passed. YAML/JSON and
  26 embedded shell scripts/Python heredocs parsed. These are host checks using NDK
  r27 and Java API stubs; they do not establish native runtime or APK behavior.
- Phase D checkpoint: the complete intended boundary is implemented: upstream-owned
  engine/packets/saves/AI/input; lower decks and native owner routes; scoped request
  observation; reserved action 22; fresh save mount and browser; preserved old files;
  checklist, policy and upstream native CI registration. No user-approved capability
  omission is deferred. Native runtime, ARM64 and device acceptance remain CI/device
  gates, not inferred passes.
- Independent review: a focused delegated review of request observation, army adapter,
  exchange Close/acknowledgements, save mounting and policy found that unrestricted
  root refresh could re-expose old saves. Fixed the Thor browser to enumerate only
  the dedicated save loader; added a real-loader refresh/preservation regression.
  Focused re-review found no further actionable defect. Separate primary review
  checked the full changed-file inventory/diff, source boundaries, API port conflicts,
  guards, action parity/removal, upper ownership, build registration, workflow gates,
  documentation and candidate checklist. Removed a stale CMake custom-packet entry,
  preserved upstream recruitment method naming and fixed current Wait/callback APIs.
  Native runtime, ARM64 and exact-candidate hardware acceptance remain outstanding.

- Initial overlay candidate failure (2026-10-25): run
  [40226842021](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40226842021)
  on `ffff61e6fa35125a57a7993646c53fc2d2e1c47b` passed the upstream scope/checklist
  checks and all 158 focused native Thor tests. The complete native executable
  compiled (1268 registered tests), but global setup stopped before test execution:
  `CONFIG/FILESYSTEM` was missing. Building `vcmitest` alone bypassed the upstream
  `vcmi` facade's asset-deployment post-build step. The workflow now builds both
  targets and verifies the deployed configuration, shipped mod, scripts and test
  fixture before running the unchanged full suite. No production source, test
  assertion, filter or cache policy changed. Separate source review confirmed the
  upstream deployment owner and test loader paths; YAML and embedded shell syntax,
  scope/checklist checks and diff hygiene pass locally. Runtime and ARM64 remain
  pending the corrected candidate; no device pass or promotion is claimed.

- ARM64 compile failure and correction (2026-10-26): exact candidate
  `6d50bec6bf4734d6d619b25ed7ed126ee058be39` passed Thor preflight in
  [run 40228983086](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40228983086),
  including the full upstream native regressions and focused Thor contracts.
  ARM64 compilation stopped in `client/GameEngine.cpp:180` because the port left
  `thorActionExecuted` unused under `-Werror,-Wunused-variable`. Removed only
  that obsolete local declaration. Request validation, per-request `executed`,
  acknowledgements, queue clearing and upstream frame/input handling are unchanged.
  The existing seven-part candidate checklist remains applicable. The corrected
  candidate still requires the full Thor workflow and exact-APK hardware acceptance;
  no APK, device pass or promotion is claimed by this correction.
  Validation: all 158 focused native Thor tests and all four scope/checklist
  Python tests passed on the candidate's fetched sources. Diff hygiene and a
  separate complete-diff self-review passed; no behavioral change was found.
  Full Android compilation is delegated to the existing candidate workflow.


- Successful candidate and hardware acceptance (2026-10-26): exact candidate
  `582c2817e5ac2f2c8b13050e066d5af8fbde9c78` passed both jobs in
  [Thor CI 40288183153](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40288183153).
  Preflight passed the source-boundary/checklist checks, all 158 focused native Thor
  tests and all 1268 upstream/Thor native regression tests. ARM64 compilation,
  configured Android tests, package identity and artifact/receipt/checklist gates
  passed. Package: `is.xyz.vcmi.thor`; artifact `thor-candidate-arm64-40288183153`,
  ID `12636621523`, 40,644,844 bytes, expires 2026-11-02. GitHub artifact ZIP digest:
  `03c9db8a019cfb494952c12c11dba3dc9c0f5a397ccd1fd07842a2ed50282e26`.
  Job-reported APK SHA-256:
  `6191b4ad44db171566c6ac1ced9a915cc1d30e25f7ce2ebc945fc6d16f7149d8`.
  Hashes are from GitHub metadata/logs; no archive or installed-byte hash was
  independently computed in this handover. The user reported “All passed” for the
  exact latest candidate and explicitly authorized commit, merge and unused-branch
  cleanup. This records all seven packaged checks: save isolation/preservation,
  menus/setup, Adventure, Hero/Town services, standard Meeting, Battle/upstream
  primary input and lifecycle/display/input regressions. No skipped or failed case
  was reported; the companion export was not supplied. Agent guidance now binds
  future feature selection to incomplete second-screen journeys and the executable
  upstream source-boundary policy. These handover changes are Markdown only;
  the hardware-tested product/build/checklist tree remains unchanged.

- Promotion and cleanup (2026-10-26): at the user's explicit request, PR #55 merged
  normally with head pinned to `01bb33d99517f97e26e0b34ade3c0a8ceabd0e10`, producing
  product merge `6e321c1e5986a915aac0667c156194a413221141`. Comparison with accepted
  candidate `582c2817e5ac2f2c8b13050e066d5af8fbde9c78` contains Markdown handover
  changes only; the tested product/build/checklist tree is identical. Both old
  product and pinned upstream ancestry remain reachable. The primary checkout
  fast-forwarded to the merge. The merged `codex/upstream-thor-overlay` branch was
  deleted locally/remotely; product and permanent candidate branches remain local.
  Five Dependabot branches remain remote because each still has an open PR; they
  were not treated as unused work. The permanent candidate ref retains the exact
  successful CI/device-tested SHA. Earlier uncommitted audit notes were preserved
  under ignored `out/thor-premerge-audit-notes-20261026` before replacing them with
  their incorporated, current handover. This receipt changes Markdown only; no new
  package, device cycle or candidate-branch movement is required.

## Slice 56 — Complete lower-screen resource trading

- Scope: the resource-to-resource Marketplace journey, entered through existing Town
  Services or an existing Adventure market. Give/Get selection, four-row local pages,
  live balances and native rate/total preview, quantity -10/-1/+1/+10/Max, Trade,
  Reset and Close are one slice. Other market modes remain upper-screen workflows.
- Boundary: extended protocol v1 adds commands 13–18 (Sell, Buy, Amount, Trade,
  Close, Reset), separate from immutable legacy action IDs and the 64-bit mask.
  Targets are published resource IDs, nonnegative slider batches or -1; no gameplay
  packet/save format, rules or primary input changes are introduced. A bounded
  typed quote carries up to nine currently visible native resource rows. Unsupported
  native resource layouts/selection fail closed rather than inventing a market.
- Native: the active CMarketWindow publishes on MainGUI; requests recheck the exact
  owner, context, revision, current market/hero, local turn/ownership, rows, quote,
  affordability and bounded totals before using the widget's callbacks. A scoped
  request observer tracks the upstream TradeOnMarketplace response; pending blocks
  lower edits, success alone acknowledges the trade, and rejection republishes a
  usable current deck. Close keeps the existing window lifecycle and callback.
- Android: immutable defensive snapshot copies; activity-owned current-revision
  caching/restoration; disjoint row/footer controls and shared drawing/one-shot
  gesture utilities. Held, dragged, cross-control, multi-pointer, stale revision
  and obsolete-session releases fail closed. Pages are local UI state.
- Upstream-update cost: one market window owner adapter plus dispatch/result hooks
  and bounded JNI publication. The adapter depends on existing resource panel,
  slider and native callback APIs; these must be checked on future base updates.
  Engine/server/market widgets and primary input remain upstream-owned.
- Validation plan: [CI/thor-validation-plan.json](CI/thor-validation-plan.json)
  is the single current candidate checklist. The accepted overlay's seven-part
  plan is retained in [historical JSON](docs/AYN_THOR_UPSTREAM_OVERLAY_VALIDATION_PLAN.json).
- Acceptance: focused native tests cover quote/command bounds, owner/context/revision
  isolation, pending/error availability, normalization and namespace separation;
  Android tests cover immutable payloads, quantity/row/footer boundaries, paged
  touch geometry and stale/held/dragged/multi-pointer gestures. The existing Thor
  workflow supplies native runtime and ARM64 gates; physical layout/focus/server
  timing remain exact-candidate device checks.
- Phase D completeness checkpoint: the complete planned resource-trade journey is
  implemented, including paging, disabled/zero/Max quantities, Reset/Close, pending,
  success/rejection, stale quote/owner/context checks and lifecycle withdrawal and
  restoration. Existing native callbacks, other modes and upper inputs are retained.
- Independent full-diff self-review completed. Fixed page-button release routing,
  trade-only deferred haptics, selected-resource labels across pages, UTF-16 JNI names,
  negative-balance arithmetic and stale native quote withdrawal. No outstanding
  source-review blocker remains; physical behavior is still an exact-candidate gate.
- Local validation: 150 Android JVM tests pass (six market cases plus the existing
  144), using the installed Java runtime and Android API/dependency stubs. Eight
  affected native translation units pass Android-target syntax checks, and the
  market owner, dispatcher and player result hook also parse without TARGET_AYN_THOR.
  The final market/JNI edits were rechecked. All four scope/checklist Python tests,
  source-boundary/checklist validation and git diff --check pass. The temporary Git
  fixture required unsandboxed execution; the rerun passed. Native runtime and full
  APK compilation are delegated to the existing Thor workflow.
- Status: `awaiting CI`; implementation, focused checks and separate review are
  complete. The four-part packaged checklist consolidates the whole feature and
  related lifecycle/input regressions into one candidate/device cycle. No CI/device
  pass, merge or promotion is claimed.


### Slice 56 initial preflight correction (2026-10-26)

- Candidate `b5038a4cf83ba3cad713ec5c21b24d54d1efbb6f` failed the focused
  native gate in [Thor CI 40392074544](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40392074544).
  The existing lobby-envelope test still classified extended command 13 as unknown;
  Slice 56 now assigns it to MARKET_SELL. All three new market tests passed. ARM64
  was skipped behind the failed preflight, so no APK or device result exists.
- Correct the unknown-command boundary to the first value beyond MARKET_RESET and
  explicitly assert that MARKET_SELL is rejected in the lobby context. This retains
  unknown-command and cross-context protection without changing production code,
  availability, test filters or CI gates. The four-part device checklist is unchanged.
- Focused native syntax and diff checks plus a separate review cover this correction;
  native runtime and ARM64 remain the corrected exact candidate's CI gates.


### Slice 56 CI and hardware acceptance (2026-10-26)

- Exact candidate `e0cf84495a0abe9661cab048044241237f13c593` passed both jobs in
  [Thor CI 40392716043](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40392716043).
  Preflight passed all 161 focused native Thor tests and all 1271 registered native
  regressions. ARM64 compilation, configured Android tests, package verification,
  checksum/receipt/checklist generation and artifact upload succeeded.
- Package: `is.xyz.vcmi.thor`, ARM64. Artifact
  `thor-candidate-arm64-40392716043`, ID `12685542297`, 40,659,019 bytes,
  expires 2026-11-02. GitHub archive digest:
  `76d931823c35b690723386a37223d6702f8e57a7fe9b41344727e2b9dfd50817`.
  CI-reported APK SHA-256:
  `8ecae63f22a024a9c9eedf2cea31cb97b960dad87faf19bdd41bbb7683e257ba`.
  These hashes are verified from GitHub metadata/job logs; no archive or installed
  APK was independently hashed in this acceptance turn.
- The user reported “all passed” for this latest candidate and explicitly authorized
  Markdown updates, commit and merge. This records user-reported acceptance of all
  four packaged checks: complete trading journey; unavailable/changing/competing
  state; display/modal restoration; and upper input/neighboring deck regressions.
  No failure or exclusion was reported. No companion export or installed-byte
  receipt was supplied for independent inspection.
- Status: `hardware validated`; the earlier pending-CI/device statements describe
  their original handoffs. The permanent candidate ref remains pinned to this exact
  tested SHA. This acceptance update is Markdown only and does not require another
  candidate build or physical test cycle. PR #56 promotion is explicitly authorized;
  its completed merge receipt will be recorded separately.


### Slice 56 promotion receipt (2026-10-26)

- At the user's explicit request, acceptance commit
  `159f028db43d9a2e835c502904aed37ade8e8af1` recorded CI/artifact evidence and
  user-reported hardware acceptance. PR #56 merged normally with that head pinned,
  producing product merge `356e795b5c57e1e164ea6135950b0ea2ea733137`.
- The local product checkout fast-forwarded to the merge. Comparison against tested
  candidate `e0cf84495a0abe9661cab048044241237f13c593` contains Markdown receipts
  only; code, build configuration and packaged checklist are identical. The
  permanent candidate ref retains the exact successful CI/device-accepted SHA.
- This promotion receipt is Markdown only. Diff hygiene and a separate complete
  receipt review passed; no new package/build/device result is claimed. Existing
  submodule working state is preserved. No branch cleanup was requested or performed.

## Slice 57 — Hero Meeting presentation extraction

- Status: `in progress`; first of the user's requested sequence: extraction, then complete Tavern.
- Contract: move the complete Meeting renderer and transient army/artifact, paging,
  tap/drag, long-press and split-editor state into `ThorHeroMeetingDeck`. Presentation
  forwards context/snapshot/lifecycle updates and retains the shared drawing/cache
  and Android window owner. Existing MainGUI/JNI/action IDs and server rules remain.
- Preserve native ownership, pending/revision suppression, installed-asset fallback,
  mode state, accessibility and parent restoration. Resize now cancels active Meeting
  gestures through the established cancellation path.
- Acceptance: Android compilation and existing full Thor JVM contracts; critical
  before/after body and lifecycle review; scope/checklist policy and whitespace checks.
  Physical behavior is covered by [the current structured checklist](CI/thor-validation-plan.json).
  Slice 56's accepted checklist is retained in
  [its historical record](docs/AYN_THOR_SLICE_56_VALIDATION_PLAN.json).
- Upstream-update cost: Android-only ownership extraction; no new upstream native seam,
  engine modification, action ID or transport field.

### Slice 57 local completeness and independent review

- Feature-completeness checkpoint: army/artifact tabs, all retained transfers and
  whole-inventory controls, exact split editing/cancel/confirm, installed visuals,
  paging, pending state, accessibility and context/display lifecycle forwarding are
  integrated in one component. No production path or native authority moved to Java.
- Android compilation and all 150 JVM contracts pass. All four policy/checklist
  tests pass (temporary Git initialization required running outside the sandbox).
  `python CI/thor_upstream_base.py`, checklist validation and `git diff --check` pass.
- Separate critical review compared all 30 moved method bodies with the starting
  tree: identical except accessibility refresh forwarding. Touch sequencing,
  context payload clearing, action-mask updates, delayed callback removal, mode
  retention and detach/visibility handling were reviewed separately. Resize now
  explicitly cancels Meeting input; no known source gap remains.
- Presentation reduces from 4,846 to 3,875 lines; the dedicated component contains
  the complete moved journey. This is an ownership improvement, not a net-code-size
  reduction. Native runtime, full ARM64 and physical behavior remain CI/device gates.

### Slice 57 publication and CI receipt

- Reviewed exact implementation `8d60cc63012d8c769ab3e2937b1655fa2ad585ca`
  published to `codex/hero-meeting-deck` in [PR #57](https://github.com/CapnChaosDK/vcmi_thor/pull/57).
  The permanent candidate branch fast-forwarded from the Slice 56 candidate to
  this exact SHA after fetch/ancestry verification.
- [Thor CI 40397604924](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40397604924)
  passed both preflight and ARM64 candidate jobs. Artifact/installed-byte checks and
  physical acceptance were not performed here. Status: `awaiting hardware validation`.
  Its structured checklist is retained in [the historical plan](docs/AYN_THOR_SLICE_57_VALIDATION_PLAN.json);
  the following combined candidate includes the Meeting regression to allow one
  consolidated device cycle. No merge or promotion is authorized or claimed.

## Slice 58 — Complete lower-screen Tavern

- Status: `in progress`. Second of the user's requested sequence, based on reviewed
  Slice 57; its implementation branch/PR is stacked until the cleanup is promoted.
- Journey: enter the existing Town/Adventure Tavern, browse/select either current
  hero, inspect the native offer description and rumor with local text paging,
  browse/choose available invitations, recruit, open native Thieves’ Guild and Close.
  Guild/native popup contents retain upper controls with exact Tavern restoration.
- Boundary: `CTavernWindow` remains the owner. A Thor-only adapter captures its
  source identity/interface, re-resolves the current source and offers, checks
  native/current turn, ownership, cap, gold, visitor and button availability, and
  observes current invitation-pool membership before every request. Recruitment
  uses `recruitb()` unchanged, preserving immediate close, parent callback and native
  server rejection handling; no separate Java purchase rule or pending transaction.
- Transport: typed immutable `ThorTavern`/`ThorTavernState`, at most two offered and
  256 inviteable heroes, unique stable HeroTypeIDs, bounded names/descriptions/rumor,
  exact-revision publication and MainGUI dispatch. V1 extended IDs 19–23 cover
  Select, Recruit, Invite, Guild and Close; legacy IDs/masks and version are unchanged.
- Android: dedicated state/control/deck classes; local Heroes/Details/Invitations/
  Rumor tabs, four-row pages, Unicode-safe text pages and one-shot session/revision/
  pointer-bound taps. Footer IDs 1–9 and row controls 100–103 are disjoint. Activity
  caches only the current snapshot; context, pause, visibility, resize and display
  recreation cancel old gestures. UI-only actions and recruitment emit no speculative
  success haptic. Initial native random invitations are not exposed as chosen names.
- Acceptance and risks: native command/owner/context/membership/bounds tests and JVM
  full-journey, malformed/defensive-copy, 256-invitation, text paging, footer boundary,
  geometry and stale-gesture tests; real server/upper-owner and device recovery remain
  CI/hardware gates. The single [current structured plan](CI/thor-validation-plan.json)
  includes Tavern plus the complete Meeting regression; no older device pass applies.
- Upstream-update cost: one client window adapter, seven guarded lines in the native
  constructor/picker callback, MainGUI dispatch and bounded JNI/context seams. Refresh
  must be checked against future Tavern offer/pool/button APIs. Engine/server/rules,
  packet/save formats, native recruitment and primary-screen routes remain upstream.

### Slice 58 completeness checkpoint and independent review

- Status: `awaiting CI`. Source-complete journey includes native offer selection,
  descriptions/rumor paging, eligible invitations, native recruitment and restriction
  reasons, Guild child entry/restoration, Close, exact-revision publication and
  activity/display cancellation. Native recruitment closes immediately as upstream;
  no custom transaction or artificial pending UI remains to recover.
- Separate critical full-diff review checked live source/interface and offered-pointer
  re-resolution before dereference, invitation membership including the hidden random
  choice, native restrictions, namespace isolation, footer versus row IDs, UTF-16
  JNI strings, defensive snapshots, text-page Unicode boundaries and native lifecycle.
  Corrected the draw-chain integration and required live invitation membership before
  recruitment. Real Java boundary compilation checks the modified NativeMethods and
  VcmiSDLActivity against Android/SDL with unrelated-service/resource stubs.
- Validation: all 156 Thor JVM tests pass, including six new Tavern cases. Four new
  native Tavern scenarios and the updated unknown-command boundary pass syntax checks;
  native runtime is delegated to Thor CI. Seven Android-target native syntax checks
  pass (owner, original Tavern file, MainGUI, JNI, context, action and native test
  translation unit); three owner/MainGUI/original-window checks also pass without
  TARGET_AYN_THOR. All four policy/checklist tests, current plan/schema validation,
  upstream source policy and whitespace checks pass.
- Full Gradle/ARM64 packaging is reserved for the documented Linux/JDK 17 workflow.
  Optional local YAML parsing was unavailable because this Python has no PyYAML;
  the only workflow change registers the new JVM class beside existing test filters.
  Workflow dispatch and full native runtime/package/device results are not inferred
  from source checks. No source gap remains; CI and exact-candidate hardware gates
  remain pending. The current checklist consolidates both requested changes.

### Slice 58 publication and permanent candidate handoff

- Exact reviewed implementation `1fa2e9bcb459f6cd4635e19ae370b9c34896d57a`
  published to `origin/codex/tavern-deck` in [PR #58](https://github.com/CapnChaosDK/vcmi_thor/pull/58),
  stacked on the cleanup branch for independent review. It includes the complete
  Slice 57 extraction; PR #57 remains open and neither PR has been merged.
- After fetching and verifying candidate ancestry, normally fast-forwarded
  `ci/thor-candidate-validation` from `8d60cc63012d8c769ab3e2937b1655fa2ad585ca`
  to that exact implementation SHA. No reset or force push was needed.
- Triggered [Thor CI 40399531364](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40399531364),
  observed `queued` at handoff. Status: `awaiting CI`. Full native runtime and ARM64
  success, artifact/APK verification and physical acceptance are not claimed.
- Next gate: if both jobs pass, verify the exact receipt, package and checksum,
  then run the five-part packaged checklist covering Tavern and Meeting on a real
  Thor. Remain awaiting hardware validation until the exact candidate is accepted.
  Preserve the normal PR review/explicit merge authorization gate. This receipt-only
  Markdown commit does not replace the exact candidate/build tree.

### Slices 57/58 CI and hardware acceptance — 2026-10-27

- The user reported “Both has all passed” for the combined candidate and explicitly
  requested handover updates, commit, merge and branch cleanup. Record both slices
  as `hardware validated` on exact candidate
  `1fa2e9bcb459f6cd4635e19ae370b9c34896d57a`, using the five-part packaged
  [current checklist](CI/thor-validation-plan.json). No failure or skipped check was
  reported. Slice 57's separate initial run remains build evidence; its device
  acceptance here is on the integrated Slice 58 candidate.
- [Thor CI 40399531364](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40399531364)
  reports `success` for that SHA. Thor preflight job `121841365162` and ARM64 job
  `121843032685` both passed. The ARM64 log confirms package `is.xyz.vcmi.thor`,
  version `1.8.0`/1800, and APK SHA-256
  `c1bb653812a9aff6c0d8fa3c0f70071e8c12f29b9e5926919d98c0c6526f8113`.
- Artifact `thor-candidate-arm64-40399531364`, ID `12689496690`, has GitHub-reported
  ZIP digest `371d37b21f108f3ea1104fce831ce45346a31fb4703e5e2cb301f85224155626`.
  Metadata and job logs were inspected; archive/APK bytes were not independently
  downloaded/rehashed in this acceptance handoff. No companion export or installed
  checksum receipt was supplied. Physical behavior is user-reported acceptance.
- Compared the published PR #58 head with the tested candidate: only backlog
  Markdown differed before this receipt. This handoff changes backlog/playbook
  Markdown only and preserves the tested product/build tree. Earlier pending-CI,
  pending-device and no-merge-authorized statements describe their historical state;
  the user's current request authorizes normal promotion of both PRs.

### Slices 57/58 promotion and branch cleanup — 2026-10-27

- At the user's explicit merge request, merged PR #57 normally as
  `4ab87374395d596fe842638b997c50c28d1b4b57`, retargeted the stacked PR #58 to
  `ayn-thor-dual-screen`, verified its clean merge state and exact expected head,
  then merged PR #58 normally as `822fe242ea9a4079cf9e5dfaa1af39f5bebaae77`.
  Acceptance/handover commit `6e4654bccbbf2025a92cde5f3d63e51e7f796842` is included.
- Compared the product merge with hardware-accepted candidate
  `1fa2e9bcb459f6cd4635e19ae370b9c34896d57a`: only `AYN_THOR_BACKLOG.md` and
  `docs/AYN_THOR_BUILD_PLAYBOOK.md` differ. The tested code, build, workflow,
  resources, tests and current structured checklist are preserved exactly.
- Deleted the fully merged `codex/hero-meeting-deck`, `codex/tavern-deck` and
  leftover `codex/thor-resource-trading` branches locally and from origin after
  verifying their tips were ancestors of product. No unmerged branch was deleted.
- Local product is synchronized with origin. The permanent candidate branch is
  retained locally/remotely at the exact accepted SHA; its local ref was advanced
  by fast-forward only. Existing `dependencies` submodule changes were preserved.
  No new APK/device cycle is required for these receipt-only Markdown changes.
- Both requested slices are complete and promoted. No further feature is selected;
  future work begins from freshly fetched product and the second-screen-only scope.

## Slice 59 — Complete Hero management presentation extraction

- Status: `hardware validated` on exact candidate
  `2ccb3f0d942e3a8e0be735df6819433f3feaf612` by the user on 2026-10-27;
  promoted through PR #59 as `523db1bbde724368a9fe5f93a692a24c7b24228c`.
  Based on product `23655b066`, preserving the complete Hero overview/Army/Artifacts
  journey.
- Boundary: `ThorHeroManagementDeck` owns rendering, hit geometry, accessibility
  composition and MotionEvent translation. `ThorHeroManagementState` owns the
  snapshot, same-Hero tab/page retention, source selection, pointer/revision-bound
  gesture completion, mask checks and bounded pair selection. Presentation forwards
  context/payload and lifecycle events; shared window navigation and installed-asset
  drawing/cache stay in the shell. No new protocol/action IDs or native changes.
- Behavior: preserve overview details, portrait/text fallback, seven army slots,
  equipped/backpack paging, cross-page source selection, existing pair actions and
  native pending/result handling. Snapshot/revision changes cancel old input and
  clear selections; changing Hero/context resets local navigation. Resize now also
  cancels Hero gestures/selections, matching the extracted deck lifecycle boundary.
- Acceptance: exercise army/artifact selection and pairs, locked/unpublished slots,
  same-Hero refresh/page clamp, Hero/context changes, pending masks, malformed data,
  cancellation, pointer identity/count, stale session and duplicate release. Compile
  the actual renderer/shell and activity/JNI-facing Java boundary. Use the single
  [structured candidate checklist](CI/thor-validation-plan.json) for complete device
  regression; the accepted Tavern/Meeting plan is retained in
  [the Slice 58 archive](docs/AYN_THOR_SLICE_58_VALIDATION_PLAN.json).
- Upstream-update cost: Android-only ownership extraction; no engine, server, save,
  JNI or window API adaptation. The component must follow future Hero snapshot and
  shared navigation contracts. CI/package and exact-candidate hardware acceptance
  remain required; no new device pass is inferred from earlier candidates.

### Slice 59 completeness checkpoint and independent review

- The complete overview/Army/Artifacts journey is extracted, including source
  selection/deselection, cross-page artifact targets, bounded paging, enabled and
  pending masks, snapshot/context cancellation, shared navigation precedence and
  current-session validation. The normal native request/completion and parent-window
  routes are unchanged. The five-part structured hardware checklist is ready.
- Separate critical full-diff review checked the moved renderer, state transitions,
  action pairs, footer routing, lifecycle and activity replay. All 13 rendering and
  hit-geometry methods match the previous implementation after state-owner
  substitution. The original accessibility wording is preserved. Closed the resize
  cancellation gap and removed an unused component helper; no known source gap
  remains. This is an ownership improvement, not a net source-size reduction.
- Validation: 165 Thor JVM tests pass, including nine new full state-journey cases;
  all Thor renderer/shell sources compile against Android 35. The real activity,
  NativeMethods and SDL Java boundary compile with unrelated service/resource stubs.
  Upstream source policy, current checklist schema and all four policy/checklist
  tests pass; the policy fixture required permission for temporary Git creation
  after the sandbox denied it. Whitespace checks pass.
- Full Gradle/ARM64 packaging and native runtime remain the permanent Thor CI gate;
  local source checks do not establish package or physical behavior. Exact-candidate
  checksum verification and the complete real-Thor checklist remain pending.

### Slice 59 publication and permanent candidate handoff

- Published exact reviewed implementation `2ccb3f0d942e3a8e0be735df6819433f3feaf612`
  to `origin/codex/hero-management-deck` and opened
  [PR #59](https://github.com/CapnChaosDK/vcmi_thor/pull/59), targeting product.
- After fetching origin, verifying the published SHA, clean intended tree and
  ancestry, normally fast-forwarded `ci/thor-candidate-validation` from accepted
  `1fa2e9bcb459f6cd4635e19ae370b9c34896d57a` to that exact implementation SHA.
  No reset or force push was needed. Existing submodules were left untouched.
- Triggered [Thor CI 40568494174](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40568494174),
  observed `in_progress` for the exact SHA on the permanent candidate push.
  Status: `awaiting CI`; no ARM64/package/checksum or physical pass is claimed.
- Next gate: successful preflight and ARM64 packaging, verify receipt/package/APK
  checksum, then complete the five-part packaged Hero/navigation, army, artifact,
  lifecycle and neighboring-deck checklist on a real Thor. Retain pending hardware
  status until user acceptance of that exact candidate. PR review and explicit
  merge authorization remain required. This receipt changes backlog Markdown only
  and does not advance the exact candidate/build tree.

### Slice 59 CI and hardware acceptance — 2026-10-27

- The user reported “All passed” for the current candidate and its five-part
  [structured checklist](CI/thor-validation-plan.json). Record user-reported
  physical acceptance for exact SHA `2ccb3f0d942e3a8e0be735df6819433f3feaf612`.
  No failure or skipped device check was reported.
- [Thor CI 40568494174](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40568494174)
  reports `success` for that exact SHA: preflight job `122416037618` and ARM64 job
  `122422070455` both passed. ARM64 logs confirm package `is.xyz.vcmi.thor`,
  version `1.8.0`/1800 and APK SHA-256
  `8c369fb14cc8cfca0b03bde211035c6ba190749088a38d1058eb8ba44bb64bde`.
- Artifact `thor-candidate-arm64-40568494174`, ID `12765745763`, has GitHub-reported
  ZIP digest `9d57db9c9539b63ccc107d7fa68ec79e8481ea7eea168f004a8a5f90bc464f46`.
  Job results, artifact metadata and ARM64 logs were inspected. Archive/APK bytes
  were not independently downloaded/rehashed in this handoff; no companion export
  or installed-byte checksum receipt was supplied. Physical acceptance is the
  user's report, not inferred from CI or logs.
- Only backlog Markdown differed between the current PR branch and accepted
  implementation before this receipt. This update changes backlog/playbook
  Markdown only, preserving the accepted product/build tree and permanent
  candidate ref. Earlier pending-CI/device statements describe historical status.
  No merge, promotion or branch cleanup is authorized or claimed by “All passed”.

### Slice 59 promotion preparation — 2026-10-27

- The user explicitly requested Markdown updates, commit and merge. Verified PR #59
  is open and mergeable, targets `ayn-thor-dual-screen`, and has expected head
  `4370fcac6e4f51eabef2a80fc61399a1fbc5e798` before this documentation update.
- Compared the current branch with hardware-accepted candidate
  `2ccb3f0d942e3a8e0be735df6819433f3feaf612`: only backlog/playbook Markdown differs.
  The permanent candidate remains at the accepted SHA. Its preflight and ARM64
  results are successful; the receipt-head PR preflight was still in progress,
  not a newly established pass. No code/build change or additional APK is needed.
- Earlier statements withholding merge authorization describe their historical
  state. The current explicit request authorizes normal PR promotion; its actual
  merge SHA and resulting-tree verification will be recorded after success.

### Slice 59 promotion receipt — 2026-10-27

- At the user's explicit request, committed final Markdown handover updates as
  `607781c6b73526dd9cffc2ccb0f4f8fb9490f99d`, published them to PR #59, verified
  its exact head and mergeable state, and merged normally as
  `523db1bbde724368a9fe5f93a692a24c7b24228c` into `ayn-thor-dual-screen`.
- Compared the product merge with hardware-accepted candidate
  `2ccb3f0d942e3a8e0be735df6819433f3feaf612`: only `AYN_THOR_BACKLOG.md` and
  `docs/AYN_THOR_BUILD_PLAYBOOK.md` differ. Code, resources, tests, workflow and
  structured checklist are preserved exactly. No new APK/device cycle is needed.
- Synchronized local product by fast-forward, preserving existing `dependencies`
  submodule changes. The permanent candidate remains at the exact tested SHA.
  This final receipt changes Markdown only. Slice 59 is complete and promoted;
  no next feature is selected.

## Slices 60/61 — Complete lower-screen Blacksmith and Mage Guild

- Status: `hardware validated` by the user on 2026-10-30 for exact candidate
  `852e817c9d617f101f91f800cd2519d54cce6992`, based on promoted product
  `a3e4591d48cdea6489550bc2c01cdbcb905e09e5`.
  The user requested both services together. Share one integrated candidate/device
  cycle while retaining each complete service boundary.
- Blacksmith journey: sixth Town Services entry uses the native Blacksmith shortcut.
  Publish the exact active dialog's visiting hero, available machine, price/gold and
  current eligibility. Buy invokes the existing native button callback, preserving
  its immediate close, replacement confirmation, cancellation and server rejection.
  Missing visitors use the existing native notice. Close restores the normal Town.
- Guild journey: the existing Town entry retains native spellbook-purchase handling.
  Publish only scrolls already visible in the exact active Guild. Lower-local All/
  levels 1–5 filters, four-row pages and complete text pages support inspection.
  Research uses the original scroll interaction and upper confirmation/error dialogs;
  native settings, costs, daily limits and alternative selection remain authoritative.
  Empty levels and Aurora Borealis native summary scrolls do not infer extra spells.
- Boundary: `ThorTownServicePanel` carries at most 128 unique visible rows with stable
  artifact/spell IDs, native availability and bounded UTF-8 text. Extended V1 commands
  24/25/26 are Blacksmith Buy, Guild Research and context-qualified service Close;
  no legacy action/mask IDs change. Town service target 5 is Blacksmith. MainGUI
  refreshes and revalidates exact active owner/interface, revision, current Town,
  hero/offer/spell membership, ownership/turn and native eligibility before callbacks.
  Invalid/oversized data withdraws the deck. No engine/server/save/wire rules change.
- Android: immutable defensive snapshots, current-revision activity replay, disjoint
  row/footer controls, local list/level/detail state and one-shot pointer/session/
  revision input. Context, payload, pause, resize, detach and display recreation
  cancel held input and pending presentation state. Native children withdraw the deck
  and restore it through ordinary activation. Shared asset and primary input paths
  remain intact; native text supplies a complete generic fallback.
- Acceptance: source-policy checks; native context/namespace/target/bounds/stale tests;
  Android complete browse/research and buy/disabled/close journeys, malformed data,
  Unicode/summary pagination, row/footer separation and lifecycle cancellation.
  Actual native service integration, ARM64 packaging and checksum-verified real-Thor
  behavior remain CI/device gates. The single [structured plan](CI/thor-validation-plan.json)
  covers both services and regressions; [Slice 59's accepted plan](docs/AYN_THOR_SLICE_59_VALIDATION_PLAN.json)
  remains historical.
- Upstream-update cost: guarded adapter methods/identity capture on the existing
  Castle service owners plus MainGUI dispatch, bounded JNI and Android components.
  Future upstream updates must check the Blacksmith button/visitor/offer API and
  Guild scroll/research/activation API. No shared gameplay API is changed.

### Slices 60/61 completeness checkpoint and independent review

- Complete journeys: Blacksmith entry/offer/disabled Buy/Close and original
  replacement confirmation/cancel; Guild entry/spellbook prompt, all-level/level
  lists, bounded pages, full bounded descriptions, optional native research/error
  dialogs, special summary and Close. The original server and window lifecycle
  remain authoritative. Native children withdraw controls and parent activation
  restores them; revision/session/pointer changes cancel stale releases.
- A separate critical full-diff review covered all new and changed source, tests,
  resources, registration and docs: native identity/membership/availability,
  bounded UTF-8/JNI and immutable Java values, legacy/extended namespace isolation,
  disjoint rows/footer controls, current-session replay, pending/cancel recovery,
  owner changes, special Guild summaries and standard Android isolation. Closed
  the Town browser's old five-row limit, same-owner browse retention, pending
  lifecycle cancellation, long-text whitespace/paging and header/haptics overlap;
  registered the new native source/header and JVM suite. No known source gap remains.
- Local validation: all 174 Thor JVM tests pass (nine new complete service-state,
  bounds, cancellation and geometry cases); renderer/shell/controller compile on
  Android 35, and real NativeMethods/VcmiSDLActivity/SDL Java sources compile with
  unrelated service/resource stubs. Seven affected native translation units,
  including new adapter and native tests, pass Thor Android syntax compilation;
  four owner/dispatch/JNI translation units also pass standard Android compilation
  without TARGET_AYN_THOR. Upstream policy, current checklist schema and all four
  policy/checklist tests pass. The policy fixture required permission for temporary
  Git creation after sandbox denial. Resource XML parses and whitespace checks pass.
- Native runtime tests, full Gradle/ARM64 packaging and physical dual-screen behavior
  remain the permanent Thor CI and real-device gates. The six-part structured plan
  is ready for the exact checksum-verified candidate. No unobserved CI or device pass
  is implied by this checkpoint. No merge/promotion is authorized by implementation.

### Slices 60/61 publication and permanent candidate handoff

- Published reviewed implementation `852e817c9d617f101f91f800cd2519d54cce6992`
  to `origin/codex/blacksmith-mage-guild` and opened
  [PR #60](https://github.com/CapnChaosDK/vcmi_thor/pull/60), targeting product.
- Fetched origin and verified clean intended tree, exact published head and candidate
  ancestry. Normally fast-forwarded the permanent `ci/thor-candidate-validation`
  from accepted `2ccb3f0d942e3a8e0be735df6819433f3feaf612` to that exact implementation
  SHA. No reset/force push, product merge or submodule change was performed.
- [Thor CI 40577197327](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40577197327)
  is observed `in_progress` for the exact candidate on its trusted push. Status:
  `awaiting CI`; no preflight/runtime, full ARM64, package/checksum or device pass
  is claimed. This handoff receipt is Markdown only and leaves the candidate at
  the reviewed implementation SHA.
- Next gate: after successful preflight and ARM64, verify artifact digest, receipt,
  package and APK SHA-256, then perform all six packaged checklist items on a real
  AYN Thor. Record unavailable/failing cases and retain `awaiting hardware validation`
  until user acceptance of that exact checksum-verified candidate. If CI fails,
  diagnose the first real failure, remediate and rebuild an exact reviewed candidate.
  Explicit merge/promotion authorization remains required.

### Slices 60/61 CI and hardware acceptance — 2026-10-30

- The user confirmed the newest work is hardware validated and explicitly requested
  Markdown updates, commit, merge and branch cleanup. This accepts both services
  on integrated candidate `852e817c9d617f101f91f800cd2519d54cce6992` and the six-part
  packaged checklist. No failed or skipped device check was reported.
- [Thor CI 40577197327](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/40577197327)
  passed preflight job `122446680391` and ARM64 job `122448862099` for that SHA.
  ARM64 logs confirm package `is.xyz.vcmi.thor`, version `1.8.0`/1800 and APK SHA-256
  `cee1082ff37b8c6f1d98183a8700c0aa7f76c1b28957a384ac73f21cf2f91934`.
- Artifact `thor-candidate-arm64-40577197327`, ID `12769685200`, has GitHub-reported
  ZIP SHA-256 `1a4fcb979e1b4432caba34b5c5ae1edffd835f4c22bb4374ca91e646af38984b`.
  Job results, artifact metadata and ARM64 logs were inspected. Archive/APK bytes
  were not independently downloaded/rehashed in this handoff; no companion export
  or installed-byte checksum receipt was supplied. Physical acceptance is the
  user's report.
- PR #60 head `dff39e277088807e287ca84086796c4f7abd03bd` differs from the tested
  implementation only in backlog Markdown. This receipt updates backlog/playbook
  Markdown only; code, resources, tests, workflow and structured checklist retain
  the hardware-tested tree. The permanent candidate stays at the accepted SHA.
- Earlier pending CI/device and withheld-authorization statements record historical
  state. The current request authorizes normal promotion and fully merged branch
  cleanup. No new APK or hardware cycle is required for receipt-only Markdown.

### Slices 60/61 promotion and branch cleanup — 2026-10-30

- Published acceptance/handover commit `19961040ca4280d5c8c92dff20c3dddb346c2782`,
  verified PR #60's exact head and mergeable state with no review threads or
  blocking reviews, and merged normally into `ayn-thor-dual-screen` as
  `2b1808ca6cd150bd201a72b6789682fe4d1fe924` at the user's explicit request.
- Compared the resulting product merge with hardware-accepted candidate
  `852e817c9d617f101f91f800cd2519d54cce6992`: only `AYN_THOR_BACKLOG.md` and
  `docs/AYN_THOR_BUILD_PLAYBOOK.md` differ. Code, resources, tests, workflow and
  structured checklist preserve the tested tree exactly.
- Deleted remote `codex/blacksmith-mage-guild` and leftover
  `codex/hero-management-deck` after verifying both tips are ancestors of product.
  Removed local merged `codex/blacksmith-mage-guild` and stale
  `codex/fix-slice-52-compile`; no unmerged branch was removed. Dependabot PRs remain
  separate maintenance work, outside this hardware-validated feature promotion.
- Local product is synchronized with the merge. The permanent candidate remains
  at the exact accepted SHA. This final receipt changes Markdown only; no new
  candidate build or hardware cycle is needed. Both services are complete and
  promoted; no next feature is selected.

## Slice 62 — Complete lower-screen spellbook companion

- Status: `hardware validated` by the user on 2026-10-30 for exact candidate
  `30aab13f9e442d8c65f0215e8068edd7da4f2f6c`, based on promoted product
  `ddd7a9421c7d4559212006dea94382fc5fbc84e8`. The user selected the recommended
  spellbook feature and authorized implementation and candidate delivery.
- Journey: add Spellbook to Adventure Actions through the existing native Adventure
  shortcut, with current hero/turn/movement availability. Existing Battle Cast Spell
  opens its usual book. The exact active ordinary spellbook publishes known spells,
  native costs, mana, proficiency-specific descriptions/damage estimates and native
  castability. Android browses Adventure/Battle categories, All or native/custom
  schools, All or levels 0–5, four-row pages and complete bounded text pages.
  Selection opens details; Cast uses the original native slot selection method;
  Close uses the original book exit. Empty/disabled states stay inspectable.
- Casting/ownership: re-resolve the captured Hero ID and exact top book/interface,
  ownership, turn/current Battle hero, mana, published spell membership and native
  mechanics on MainGUI. Polling is bounded to 100 ms; execution and activation
  recompute immediately. Commands are revision-bound and consumed once. The existing
  Adventure cast, Battle action, error, confirmation and targeting paths own all
  gameplay and return/restoration behavior. Casting may close the book as upstream
  already does; canceling targeting follows upstream, with ordinary entry reopening
  the book. No separate lower targeting or persistent cast queue is introduced.
- Bounds/transport: at most 256 known spell rows and 32 distinct native school IDs;
  name/hero/school labels are bounded to 256 UTF-8 bytes, descriptions to 4096.
  Invalid/oversized books withdraw the deck. Extended V1 commands 27/28 are exact
  spell Cast and book Close; 29 opens Adventure's native spellbook with target -1.
  Existing legacy IDs/masks and all server/save/network/gameplay rules are unchanged.
  External callback-based spell selectors retain their native UI.
- Android: immutable defensive snapshots and current-revision activity replay;
  local category/school/level/list/detail navigation, disjoint row/footer controls,
  enabled/pending states and one-shot pointer/revision/session input. Same-Hero
  updates retain valid navigation and clamp pages; Hero/context changes reset it.
  Pause, resize, detach, second pointers, context/revision changes and display
  recreation cancel held input. Upper touch/controller focus remains unchanged.
- Validation plan: native namespace/payload/owner/revision/bounds/publication tests;
  complete JVM browse/filter/cast/disabled/paging/Unicode/cancellation journeys;
  source and actual adapter syntax checks, upstream policy and checklist checks;
  permanent Thor CI preflight/native regressions and full ARM64/Gradle packaging.
  The [single structured plan](CI/thor-validation-plan.json) covers the complete
  real-Thor journey and neighboring decks; the accepted service plan is archived
  in [Slices 60/61 history](docs/AYN_THOR_SLICE_60_61_VALIDATION_PLAN.json).
- Upstream-update cost: guarded CSpellWindow lifecycle/identity adapter and a minimal
  extraction of its unchanged native slot-selection body, Adventure shortcut entry,
  MainGUI dispatch and existing JNI/Android seams. Future upstream updates must
  review the spellbook list/search/description/selection APIs, native casting
  legality, and Adventure/Battle activation/targeting routes. No shared engine,
  server, spell mechanics, primary controller or packet/save API is forked.

### Slice 62 completeness checkpoint and independent review

- The integrated journey includes lower Adventure entry and existing Battle entry,
  complete known-spell browsing, native/custom school and level filters, empty and
  disabled states, bounded full descriptions/costs/mana, Cast/Close, and native
  targeted/untargeted/error/confirmation handoffs. The original native book owns
  targeting cancellation and reopening. The six-part structured checklist is ready.
- A separate critical review covered the entire changed-file inventory, native
  publication/dispatch/identity/turn/legality, CMake registration, JNI array layout,
  defensive Java parsing, namespace isolation, list/detail geometry, input replay,
  activity/controller forwarding and display/context restoration. Removed unintended
  refresh edits, kept the existing service namespace disjoint, bounded expensive
  legality polling to 100 ms with forced execution-time recomputation, and latched
  canceled Adventure-entry sequences so their release cannot dispatch another action.
- Verified the shared native spell-selection body is byte-for-byte identical after
  replacing the former nested owner/member references with owner-method references.
  Upper casting, window closure, Adventure target entry and Battle continuation
  semantics therefore use the original body, with no spell/gameplay rule rewrite.
- Local validation: 172 focused native contract tests pass, including five new
  spellbook/Adventure-entry cases. Nine Java journey/geometry tests pass via their
  standalone JDK runner; the actual new renderer also syntax-compiles with narrow
  Android drawing/API stubs. Upstream source policy, checklist schema, all four
  policy/checklist tests, resource XML and whitespace checks pass.
- Native adapter/owner, MainGUI dispatch, Adventure interface and JNI translation
  units pass Thor Android syntax checks; owner/dispatch/Adventure also pass standard
  Android checks. Local syntax checks use distro Boost, host JNI with Android's
  typed thread-attach wrapper, and an unused SDL mixer pointer declaration. These
  checks are source evidence, not an Android SDK/NDK build or runtime test.
- The full Gradle/JUnit suite, actual Android renderer/activity compilation, upstream
  native runtime regressions and signed ARM64 package remain the permanent Thor CI
  gate. Hardware behavior and installed-byte checksum remain unobserved until the
  exact candidate is accepted on a real Thor. No feature promotion is authorized
  by implementation, tests or PR publication alone.

### Slice 62 publication and permanent candidate handoff

- Published reviewed implementation `30aab13f9e442d8c65f0215e8068edd7da4f2f6c`
  to `origin/codex/spellbook-companion` and opened
  [PR #61](https://github.com/CapnChaosDK/vcmi_thor/pull/61), targeting product.
- Fetched origin and verified the exact published head, clean intended tree and
  ancestry. Normally fast-forwarded permanent `ci/thor-candidate-validation` from
  accepted `852e817c9d617f101f91f800cd2519d54cce6992` to the exact implementation
  SHA. No reset, force push, product merge or submodule change was performed.
- [Thor CI 41077769885](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/41077769885)
  is observed `in_progress` on the trusted permanent-candidate push. Status:
  `awaiting CI`; full runtime/Gradle/ARM64, package/checksum and physical success
  are not yet established. This receipt changes backlog Markdown only and leaves
  the exact candidate/build tree unchanged.
- Next gate: successful preflight and ARM64 packaging, verify artifact digest,
  package and APK checksum, then perform all six packaged checklist items on the
  real Thor. Keep hardware acceptance pending until the user confirms that exact
  candidate. Any failed CI gate requires diagnosis, correction and a new reviewed
  exact candidate. PR review and explicit merge authorization remain required.

### Slice 62 CI and hardware acceptance — 2026-10-30

- The user reported “All passed” for the current candidate and explicitly requested
  Markdown updates, commit and merge. Record physical acceptance on exact candidate
  `30aab13f9e442d8c65f0215e8068edd7da4f2f6c` and its six-part packaged checklist.
  No failed or skipped hardware check was reported.
- [Thor CI 41077769885](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/41077769885)
  passed preflight job `124138430099` and ARM64 job `124140085426` for that SHA,
  including native regressions, full Android compilation and focused JVM tests.
  ARM64 logs confirm package `is.xyz.vcmi.thor`, version `1.8.0`/1800 and APK SHA-256
  `3981710b82c093c9bcbe4c59b5f85fd4ac3b6f46888aef9b85aed9b2a7874fa8`.
- Artifact `thor-candidate-arm64-41077769885`, ID `12988702193`, has GitHub-reported
  ZIP SHA-256 `b42ba6611382d6f5b3892d291c8946af4777cc45095bbb4af5082bb7a7c22014`.
  Job results, artifact metadata and ARM64 logs were inspected. Archive/APK bytes
  were not independently downloaded/rehashed in this handoff; no companion export
  or installed-byte checksum receipt was supplied. Physical acceptance is the
  user's report.
- PR #61 head `25c62ab8008e09736f1acd7430ff13c86a4a2a52` differs from the tested
  implementation only in backlog Markdown. This acceptance updates backlog/playbook
  Markdown only; code, resources, tests, workflow and structured checklist retain
  the exact accepted tree. The permanent candidate remains at the tested SHA.
- Earlier pending-CI/device and withheld-authorization statements record historical
  state. The current explicit request authorizes normal promotion. PR review has
  no submitted blocking review or unresolved inline thread. No new APK or hardware
  cycle is required for these receipt-only Markdown changes.

### Slice 62 promotion receipt — 2026-10-30

- Published acceptance commit `27c30c6c608d85934c1c16ff9a9a5a3b5365cb7a`, verified
  PR #61's exact expected head and mergeable state, then merged normally into
  `ayn-thor-dual-screen` as `3be55ef63248516254e0edc6983157f03e705a78` at the user's
  explicit request.
- Compared the resulting product merge with hardware-accepted candidate
  `30aab13f9e442d8c65f0215e8068edd7da4f2f6c`: only `AYN_THOR_BACKLOG.md` and
  `docs/AYN_THOR_BUILD_PLAYBOOK.md` differ. Code, resources, tests, workflow and
  structured checklist retain the exact tested tree.
- Synchronized local product by fast-forward. The permanent candidate remains at
  the accepted SHA. This final receipt changes Markdown only; no new APK or device
  cycle is required. Slice 62 is complete and promoted; no next feature is selected.

## Settings and shared confirmations — hardware acceptance (2026-11-01)

- The user reported **all six hardware checks passed** on their AYN Thor and explicitly authorized Markdown updates, commit and merge of [PR #62](https://github.com/CapnChaosDK/vcmi_thor/pull/62). Exact reviewed implementation/candidate: `41384670971141a7999eb7d1caf9d8248efebe5b`. No failures or skipped checks were reported.
- Accepted scope: live Settings tabs, controls and selectors; spellbook-purchase Yes/No and error notices; ordinary restart/return/quit, Blacksmith/research and other shared dialogs; rapid/stale/multitouch safety; lifecycle, second-screen and upper-input regressions. Key binding capture and unsupported custom windows remain native upper-screen workflows.
- [Thor CI 41231550581](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/41231550581) is verified successful for PR preflight, including native regression and Thor contracts; ARM64 packaging in this PR-triggered run was skipped by design. The trusted candidate full ARM64 run ID, artifact digest and APK SHA-256 were **not independently retrieved in this handoff**. Do not confuse PR preflight with a full signed candidate build. The user's physical acceptance is recorded as reported, not as an independently measured installed-byte receipt.
- PR #62 initially pointed to the exact accepted implementation SHA; receipt edits are confined to `AYN_THOR_BACKLOG.md` and `docs/AYN_THOR_BUILD_PLAYBOOK.md`. They do not change the candidate product/build tree. Preserve the permanent candidate at the tested SHA; no rebuild or repeated hardware cycle is needed solely for these Markdown changes.

## Slice 63 — Complete lower-screen Save and native Load journeys

- Status: `blocked` at ARM64 compilation/log access; implementation branch
  `codex/thor-save-load` starts from
  fresh product `08087dd1cad41dbcf6d9e463d3d26c722ff03169`. No hardware acceptance
  or product merge is claimed. The current checklist is
  [`CI/thor-validation-plan.json`](CI/thor-validation-plan.json); the preceding
  Settings checklist is archived in `docs/validation/`.

### Discovery and native contract

| Journey | Prior lower support | Native authority reused |
| --- | --- | --- |
| Save entry | Read-only Save card after Adventure/Settings entry | `CSavingScreen` |
| Save rows, native order, folders, selection and paging | Missing | `SelectionTab::curItems`, `selectAbs`, existing five-row browser controls |
| New-save name and editing | Missing | Scoped Android `EditText` draft, then `CTextInput`'s existing filename filter |
| Save, overwrite, autosave-name warning, errors and cancel | Save action missing; standard dialogs already supported | Unchanged `CSavingScreen::saveGame`, `close`, PR #62 `CInfoWindow` factories/callbacks |
| In-game Load entry and departure question | Existing Settings control and shared confirmation | `SettingsMainWindow::loadGameButtonCallback`, `CPlayerInterface::proposeLoadingGame` |
| Load browsing/selection/metadata/Load/Back | Already complete | Existing real `CLobbyScreen`/`SelectionTab` and `start(false)`/`leaveLobby()` |

The actual upstream Load route confirms departure, calls `endGameplay`, and opens
its native Load menu. There is no separate in-game Load browser to mirror. This
slice preserves that route: rejecting departure restores the live game; accepting
it makes later Back follow the original menu lifecycle. No fabricated lobby or
alternate game-lifecycle implementation is added. Native file enumeration, sorting,
compatibility, filename normalization, extensions, collision checks, file writes,
serialization and server rules are unchanged. No file rename action exists here;
editing the Save name chooses the destination of a native save.

### Implementation and boundaries

- The exact active Save owner binds its immediate parent on first activation.
  Five current native entries, including folders, are published with native-order
  position tokens bound to the complete list/object/path/name/date identity, native
  selection revision, current filename, parent, page and action epoch. Off-page
  replacement/reorder, folder change and upper filename editing invalidate input.
  MainGUI observes at most every 100 ms and forces fresh revalidation on dispatch.
- The small `ThorSaveController` executes only the exact live owner/parent and
  consumes a revision before invoking any original callback. Save also withdraws
  controls while its queued native warning is pending. Native modal deactivation
  and activation restore the exact parent and clear stale requests.
- The existing bounded browser/parser/geometry/gesture handles Save alongside Load,
  Settings and dialogs. Save adds a New / edit filename control and its scoped
  attached dialog; the permanent Presentation retains `FLAG_NOT_FOCUSABLE`.
  Cancel, IME dismissal, native revision replacement, background, panel toggle,
  display detach and presentation recreation discard the draft. OK/Done commits
  text only; the separate Save action invokes native saving.
- Filename requests use the context-qualified `WINDOW_NEXT` slot in `SAVE_GAME`,
  with a dedicated bounded UTF-8 byte-array JNI method. Only this context/action
  accepts text; other envelopes reject it. The native widget applies its actual
  existing filename filter without synthetic SDL input or focus calls. Transport
  caps are 240 filename bytes and 10000 native entries; invalid/oversized input
  fails closed. The exact filename uses three UTF-8-safe context detail chunks.
- Context and browser publication now use the existing JNI UTF-16 conversion pattern
  so supplementary Unicode characters survive both directions. Save/Load row labels
  ellipsize at readable size. No alternate browser framework or confirmation system
  was introduced; unrelated decks and engine systems are untouched.

### Completeness checkpoint and independent review

- Reviewed the finished native/Java/JNI/test diff in a separate pass for complete
  Save/new-name/overwrite/No/Yes/cancel/error and actual Load journeys; owner/parent
  restoration; stale/duplicate input; focus and lifecycle cleanup; bounded transport;
  upstream isolation; test registration; and generated/unrelated file hygiene.
- Review corrected immediate-parent lookup to use the real window-stack API,
  included folder labels and invalid upper filename changes in identity handling,
  disabled actions while native Save warnings are queued, bounded local drafts,
  retained drafts on queue rejection, guarded delayed editor dismissal/insets callbacks
  against a replacement draft, and fixed supplementary Unicode transport.
- Verified the native `saveGame()` body is byte-for-byte identical to the starting
  product. Only Thor-guarded owner/widget hooks and the existing bridge change.
- Local validation: 16 JVM production-state/gesture/geometry tests pass with Java's
  compiler module and a standalone assertion runner, covering the new Save/Load
  tests plus browser and Settings/dialog regressions. XML, upstream overlay policy,
  structured checklist validation, all four Python policy/checklist tests and
  `git diff --check` pass.
- Seven additional native dispatch/snapshot/payload tests are registered in both
  the focused runner and normal native suite. New Android tests and the previously
  omitted Settings/dialog suite are registered in the permanent workflow. Full
  native, Android SDK/JUnit and ARM64 checks require CI because local Boost/SDK
  dependencies are absent; GitHub release-asset downloads are denied by environment
  policy and the user explicitly selected CI for unavailable local checks.
- The attached dialog/secondary-display IME, exact save/load gameplay outcomes,
  upper touch/controller/focus and physical lifecycle remain device gates. Android
  controls IME placement; a keyboard that cannot support lower-display entry is a
  failed acceptance check, not an inferred successful fallback. See the single
  structured checklist for explicit pass criteria and backup preparation.

### Slice 63 publication and current CI gate

- Published [PR #63](https://github.com/CapnChaosDK/vcmi_thor/pull/63), targeting
  `ayn-thor-dual-screen`. Reviewed implementation `cc0934fb2d826b764fcd950ecae33ab315dc4faf`
  was followed by the focused exact-editor callback guard commit
  `cda07c494b578d13a0fae56943ea9909724b8522`. The latter is the current exact candidate.
- Verified the published implementation, fetched both remote refs, checked ancestry
  and tree equality, and normally fast-forwarded permanent `ci/thor-candidate-validation`
  to the candidate. No force update, product merge or submodule revision change occurred.
- [Trusted Thor CI 41328170707](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/41328170707)
  completed preflight successfully, including focused native Thor tests and upstream
  native regressions/non-Thor contracts. ARM64 configuration passed; the APK build
  failed before Android unit tests, package/checksum/receipt or artifact creation.
  The earlier run 41327917193 was superseded by the callback guard commit and cancelled.
- The GitHub API annotation contains only `Process completed with exit code 1`.
  Detailed compiler-log retrieval is explicitly denied by the managed network policy
  at `productionresultssa5.blob.core.windows.net`. The user has been asked to allow
  that exact log host or provide the first compiler error. Diagnose and fix that
  error, rerun affected checks/review and publish a new exact candidate before
  claiming an installable build. Do not retry blindly or report failed CI as passed.
- The implementation/PR remain unmerged. No installable APK, APK checksum or hardware
  acceptance exists for this candidate. The structured hardware plan is ready, but
  implementation completeness remains gated on resolving the compilation failure.

### Slice 63 ARM64 compilation correction — 2026-11-01

- Retrieved the full logs for failed ARM64 job `124913582548` in run
  `41328170707` after log access became available. The sole compiler error is
  `CExchangeWindow.cpp:860`: Clang's warning-as-error reports missing designated
  initializer for the new `ThorActionRequest::text` member. This was a source
  initialization warning, not an ARM64 ABI or dependency failure.
- Give `text` an explicit empty default, consistent with every other request
  member. Existing aggregate/designated callers retain empty text without edits;
  filename-bearing requests and native Save/Load behavior remain unchanged.
- Separate finished-diff review: the one-line source correction preserves aggregate
  layout and default behavior, does not relax compiler warnings, and changes no
  native callbacks, ownership, transport bounds, lifecycle or engine rules. The
  existing six-part checklist remains applicable. Source completeness does not
  establish an Android build or physical pass.
- Local validation: all focused native tests pass using cached Boost headers; upstream
  boundary policy, checklist schema, four Python policy/checklist tests and diff
  whitespace checks pass. Full Android Clang/SDK/ARM64 verification remains CI.
- Replacement candidate publication and validation receipts follow below. Stop
  before hardware acceptance or merge under the user's explicit task boundary.

### Slice 63 replacement candidate validation receipt — 2026-11-01

- Published correction `da45a886ac06429510d3371c677e6148901e8b37` to
  `codex/thor-save-load`, then normally fast-forwarded permanent
  `ci/thor-candidate-validation` from `cda07c494` to that exact SHA. No force
  update, product merge or submodule revision change occurred.
- [Trusted Thor CI 41338283368](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/41338283368)
  completed successfully: preflight job `124942659241` and ARM64 job
  `124943626174`. Native contracts, upstream regressions/non-Thor contracts, full
  Android/ARM64 APK build, focused Android tests, package/checksum generation,
  receipt creation, checklist binding and artifact upload all passed. Locally,
  182 focused native tests, upstream boundary policy, checklist schema, four Python
  policy/checklist tests and diff checks passed before publication.
- Inspected ARM64 logs: package `is.xyz.vcmi.thor`, version `1.8.0` / `1800`;
  APK SHA-256 `43dd0ff6e9fded7a0a43f328ae5903a33dbbbed7ec628c0dd07ae941f5401523`.
  ARM64 build took 375 seconds; restored compiler cache had 778 hits / 891
  cacheable calls (87.32%), with 113 valid misses.
- Artifact `thor-candidate-arm64-41338283368`, ID `13095554664`, size 40,738,554
  bytes; GitHub metadata and upload logs agree on ZIP SHA-256
  `ab9e5681ad5073612edd78adb014912b83bcdc04f5f92005382ec9b288b789cb`.
- Archive download was attempted but explicitly denied at
  `productionresultssa11.blob.core.windows.net`. The environment allows the log
  host `productionresultssa5.blob.core.windows.net`, not this artifact host.
  Archive/APK bytes and packaged receipt/checklist were therefore not independently
  downloaded, inspected or rehashed. Complete that verification through permitted
  access before installation; the checksums above are CI/GitHub-reported evidence.
- Current status: CI passed, awaiting hardware validation. The existing six-part
  `CI/thor-validation-plan.json` applies to this exact candidate. No installation,
  hardware acceptance or merge was performed or authorized. This receipt changes
  backlog Markdown only; preserve the permanent candidate at the built SHA.

### Slice 63 hardware acceptance and promotion authorization — 2026-11-01

- The user reported **all six hardware checks passed** for the current candidate
  `da45a886ac06429510d3371c677e6148901e8b37` and explicitly requested Markdown
  updates, commit, merge of [PR #63](https://github.com/CapnChaosDK/vcmi_thor/pull/63)
  and stale-branch cleanup. No failed or unavailable check was reported.
- Accepted scope: Save browsing/folders/paging/cancellation; lower filename editing
  and usable IME including Unicode/invalid input; editor cancellation/focus cleanup;
  overwrite/autosave warnings; actual in-game and main-menu Load lifecycle; stale
  input, multitouch, display/activity lifecycle and neighboring/upper-input regressions.
  The six-part `CI/thor-validation-plan.json` remains the exact checklist authority.
- Trusted CI `41338283368` passed both jobs on that candidate. CI-reported APK
  SHA-256 is `43dd0ff6e9fded7a0a43f328ae5903a33dbbbed7ec628c0dd07ae941f5401523`.
  Artifact `13095554664` has GitHub-reported archive SHA-256
  `ab9e5681ad5073612edd78adb014912b83bcdc04f5f92005382ec9b288b789cb`.
  Earlier independent download/rehash was blocked by the artifact-host allowlist;
  no independently measured installed-byte checksum or companion export was supplied.
  Physical acceptance is recorded as the user's report.
- Verified PR head `674d091ecd2dd47edbcb93325f39798ddef2d615` differs from the
  tested candidate only in backlog Markdown; no submitted blocking review or
  unresolved inline thread exists. This acceptance changes backlog/playbook Markdown
  only. Product code, resources, tests, workflow and checklist retain the exact
  accepted tree; preserve the permanent candidate at the built SHA.
- Earlier pending-CI/hardware and withheld-authorization statements are historical.
  The current explicit request authorizes normal promotion and deletion of merged
  feature branches; preserve product, permanent candidate and open-PR branches.

### Slice 63 promotion and branch-cleanup receipt — 2026-11-01

- Published hardware-acceptance commit `e2f9e1b9488d689696c6a2f3e7da53e1b37a6568`,
  verified the exact expected PR head, then merged PR #63 normally into
  `ayn-thor-dual-screen` as `38ffdb8198721400d8939db568a7476a269d831b` under
  the user's explicit authorization.
- Compared the merged tree to accepted candidate `da45a886ac06429510d3371c677e6148901e8b37`:
  only `AYN_THOR_BACKLOG.md` and `docs/AYN_THOR_BUILD_PLAYBOOK.md` differ. The exact
  hardware-accepted product/build/checklist tree is preserved.
- Verified merged ancestry before deleting remote `codex/thor-save-load`,
  `codex/settings-confirmations` and `codex/spellbook-companion`. Deleted merged
  local `codex/thor-save-load`, `codex/fix-slice-52-compile` and `work`; pruned
  stale tracking refs. Product, permanent candidate and all five open Dependabot
  PR branches were retained. Local checkout is synchronized to product.
- The permanent candidate remains at `da45a886ac06429510d3371c677e6148901e8b37`.
  This final receipt changes Markdown only and needs no new APK/hardware cycle.
  Slice 63 is complete and promoted; no next feature is selected.

## Slice 64 — Adventure reference companion

- Status: `awaiting CI`. The user approved bundling complete lower-screen Quest
  Log, Scenario Journal and Puzzle Map journeys after Slice 63. No Kingdom
  Overview, engine, quest-rule, visibility, save-format or general controller
  rewrite belongs to this slice.
- User journey: open the existing Adventure Quests/Puzzle actions; browse every
  bounded quest/event in native order, select, Read the complete native description
  and component information with readable paging, switch native journal tabs, use
  available native marker location actions and Close. Puzzle Map shows progress
  and one final covered image after its normal reveal animation; Close restores
  the real native parent. Upper-screen selection and normal callbacks remain
  authoritative. Empty/disabled/unsupported states are explicit.
- Native boundary: `JournalWindow` shares its existing selection, `setContent`,
  tab group and Close routes with a Thor-only adapter. Concrete quest/event owners
  expose only their existing marker-centering callbacks. Publish five rows, native
  selection, bounded translated text/components, page state and native tab/location
  availability; bind exact owner, immediate parent and action epoch. Poll at most
  every 100 ms and force revalidation immediately before MainGUI dispatch. Consume
  each revision before any callback, including unchanged row selection/centering.
- Text/list bounds: 10000 entries; five rows per page; bounded 128-byte row labels;
  complete selected text up to 8192 UTF-8 bytes, paged through existing 384-byte
  dialog chunks. Android wraps those pages at readable size and adds local subpages
  when explicit line breaks need more room. Oversized descriptions retain native
  upper-window access rather than silently truncating details. Native journal
  models are snapshots; reopen for newly collected entries as with the upper UI.
- Puzzle boundary: a single 592x544 RGB snapshot is captured on MainGUI only after
  native disappearing pieces are gone. Draw the native PuzzleMapView and every
  remaining covering piece into one software Canvas before reading ANY payload
  pixels. No hidden raw-map image or grail coordinates cross JNI. Immutable cached
  image state is republished only with semantic revisions/owner activation, not
  streamed per frame. Native upper rendering and reveal animation remain unchanged.
- Requests: extended V1 commands 30–38 cover selection, list/text previous/next,
  Quests/Events, Locate and Close. Immutable legacy action IDs/masks are unchanged.
  Native and Java validators enforce exact shapes/bounds/UTF-8, context, target,
  availability, owner/parent/revision and one-shot dispatch. Controls are native
  commands or Android-local reading/subpage navigation; Java never resolves game
  objects or changes gameplay/visibility.
- Android: bounded immutable panel state and a dedicated shared reference deck;
  non-focusable Presentation unchanged. Cancel gestures across context/revision,
  pointer, activity/display/session changes. Keep local reading mode across native
  text-page revisions, clear it on context replacement, and disable submitted
  native controls until fresh authority arrives. Controller retains the current
  snapshot for recreation; stale publications never attach to another context.
- Upstream-update cost: small guarded journal/puzzle owner hooks, the existing
  MainGUI dispatcher and bounded JNI transport. The shared empty-list guard in
  `JournalWindow::initializeItems` is necessary for explicit empty-journal display:
  it avoids selecting `size()-1` from the new lower journey, preserving all
  nonempty native behavior. No protected engine/server/renderer source changes.
- Automated acceptance: native current/off-page/disabled command gates, owner,
  parent, selection/text/list/epoch invalidation, payload bounds and Unicode
  paging; production capture-transaction test forbids reads during reveal or
  before all covers; JVM immutable payload, command/gesture/session, local reader,
  subpage and measured-control geometry tests. Actual SDK/NDK/JUnit and native
  runtime regressions remain permanent Thor CI gates.
- Hardware authority: [six-part current checklist](CI/thor-validation-plan.json).
  Previous Save/Load checklist is archived at
  `docs/validation/thor-save-load-validation-plan.json`. Required physical checks
  cover both journals, native location/tab/Close routes, zero/partial/full puzzle
  masking/scaling, stale/multitouch/modal behavior, lifecycle and neighboring decks.
  Missing/blank or incorrectly covered puzzle output is a failure, not a pass.

### Slice 64 source completeness, review and local validation

- Feature-completeness checkpoint: both journals cover bounded complete lists,
  native selection, full supported description/component text, readable subpages,
  tabs, valid/disabled location actions, empty/unsupported states and normal Close.
  Puzzle Map covers pending reveal, one final covered snapshot, native discovery
  progress and Close. No native rule, save or renderer modification is required.
- Separate finished-diff review traced native callbacks and immediate-parent
  restoration, upper selection and native tab availability, revision/epoch
  consumption, UTF-8/UTF-16 limits, immutable image bounds, modal/lifecycle cleanup,
  local reading/subpage state, non-Thor guards and test/build registration.
- Review corrections: preserve reference-owner tokens through context normalization;
  bind tab availability to actual native blocked buttons; force dispatch-time
  refresh while throttling passive journal polling; preserve local reader mode
  across native text pages; add readable local subpages for newline-heavy text;
  use an explicit 384-byte UTF-16 bridge limit instead of the existing 128-byte
  label default. Capture ordering is a production helper tested to prohibit reads
  before native reveal completion and composition of every remaining cover.
- Local results: **188 native contract tests pass**, including six new reference
  tests. **26 JVM tests pass**, including seven new reference state/gesture/reader/
  geometry cases and Save/Load, browser, Settings/dialog and control-gesture
  regressions, using the standalone JDK assertion runner. The new actual renderer
  compiles with narrow Android API declarations; all 133 production/test Java files
  parse successfully. This is not an Android SDK/JUnit runtime result.
- Journal, quest, event, puzzle and MainGUI translation units pass Android syntax
  checks both with and without Thor enabled using cached Boost and declaration-only
  JNI/SDL-mixer headers. Thor checks retain warning-as-error flags and the project's
  existing switch/unused/sign/reorder exclusions. No NDK linkage is claimed.
- Upstream boundary policy, checklist schema, four Python policy/checklist tests,
  resource XML and `git diff --check` pass. Full upstream native runtime regression,
  SDK/JUnit, ARM64 compilation/package and artifact checks remain permanent CI.
  Final puzzle masking/artwork/scaling, native centering/tab/Close restoration,
  readability and upper-input/lifecycle success remain the six-part hardware gate.

### Slice 64 publication and permanent candidate handoff

- Published [PR #64](https://github.com/CapnChaosDK/vcmi_thor/pull/64), targeting
  `ayn-thor-dual-screen`. Implementation `343a9bc917f8792f0852f71b359e0e55c4c791fc`
  was followed by reader-input guard `7833253367f6c81652c7a72fcc95ad8651e6c849`.
  The latter is the current exact candidate. The final guard avoids local subpage
  integer overflow if Next arrives before previous-page layout resolves its last-page
  sentinel; a regression assertion covers that immediate tap. All 26 JVM checks
  still pass. Separate review of that small diff found no remaining release blocker.
- Verified clean intended tree, published PR head and candidate ancestry; normally
  fast-forwarded permanent `ci/thor-candidate-validation` to the corrected SHA.
  No force update, product merge or submodule revision change occurred.
- [Trusted Thor CI 41343427557](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/41343427557)
  is observed `pending` on exact candidate `7833253367f6c81652c7a72fcc95ad8651e6c849`.
  Cancellation was requested for superseded run `41343323440`; no pass or artifact
  from that older source is a validation receipt for the corrected candidate.
- Status: `awaiting CI`. Full native runtime/SDK/JUnit/ARM64 build, package/checksum
  and artifact success are not yet established. After CI succeeds, verify the exact
  artifact/APK and use all six packaged hardware checks. No physical acceptance or
  merge authorization is claimed. This handoff adds backlog Markdown only and
  leaves the permanent candidate at the exact reviewed source/build/checklist SHA.

### Slice 64 CI and hardware acceptance — 2026-11-01

- The user reported **all six hardware checks passed** for current exact candidate
  `7833253367f6c81652c7a72fcc95ad8651e6c849` and explicitly requested Markdown
  updates, commit, merge of [PR #64](https://github.com/CapnChaosDK/vcmi_thor/pull/64)
  and stale-branch cleanup. No failed or unavailable check was reported.
- Accepted scope: complete quest/event browsing and reading, native tab/location/
  Close routes, zero/partial/full covered Puzzle Map and progress, stale/multitouch/
  modal behavior, display/activity lifecycle, readability and neighboring/upper-input
  regressions. The six-part `CI/thor-validation-plan.json` is the checklist authority.
- [Trusted CI 41343427557](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/41343427557)
  passed preflight job `124958172428` and ARM64 job `124959502508` on that exact SHA,
  including native regressions, Android tests, full package creation, checksum,
  receipt/checklist binding and artifact upload. ARM64 logs confirm package
  `is.xyz.vcmi.thor`, version `1.8.0` / `1800`, APK SHA-256
  `ba402730b3bf0ab25c9d8165026f19f4915c90e2f4a2a5a9816e8db4d53b1578`.
- Artifact `thor-candidate-arm64-41343427557`, ID `13098890916`, size 40,748,802
  bytes; GitHub-reported archive SHA-256
  `d78ea74f51b444cb27e4450c4e6166f61a9f4a2f3b5335cb08c6dd39d4fede1d`.
  Independent artifact download was denied at `productionresultssa10.blob.core.windows.net`.
  CLI aggregate logs were denied at `results-receiver.actions.githubusercontent.com`;
  individual ARM64 logs were successfully inspected through the GitHub connector.
  Archive/APK bytes were not independently downloaded/rehashed, and no installed-byte
  checksum or companion export was supplied. Physical acceptance is the user's report.
- Verified PR head `afea4bbe57eb44ad4d8470b0374dd31ae6fa62e9` differs from the tested
  candidate only in backlog Markdown; no blocking review or unresolved inline thread
  exists. These acceptance edits change backlog/playbook Markdown only. Preserve
  the permanent candidate at the exact built SHA; no rebuild or hardware repetition
  is needed for receipt-only changes.
- Earlier pending-CI/hardware and withheld-authorization statements are historical.
  The current explicit request authorizes normal promotion and merged-branch cleanup.

### Slice 64 promotion and branch-cleanup receipt — 2026-11-01

- Published acceptance commit `04b05297b274ab7b73fca5bccbcc71bb71d8f060`, verified
  the exact expected PR head and mergeability, then merged PR #64 normally into
  `ayn-thor-dual-screen` as `22609a3b19eef1f30e88bcf34849a1dd46481244` under
  the user's explicit authorization.
- Compared the merged tree against hardware-accepted candidate
  `7833253367f6c81652c7a72fcc95ad8651e6c849`: only `AYN_THOR_BACKLOG.md` and
  `docs/AYN_THOR_BUILD_PLAYBOOK.md` differ. Product code, resources, tests, workflow
  and checklist preserve the exact accepted tree.
- Verified merged ancestry, deleted remote/local `codex/adventure-reference` and
  pruned stale tracking refs. No other merged feature branch remained. Product,
  permanent candidate and all five open Dependabot branches were preserved.
- Local checkout is synchronized to product; the permanent candidate stays at
  `7833253367f6c81652c7a72fcc95ad8651e6c849`. This final receipt changes Markdown
  only and requires no new APK/hardware cycle. Slice 64 is complete and promoted;
  no next feature is selected.

## Slice 65 — Adventure encounter decisions

[Feature contract](docs/AYN_THOR_ADVENTURE_ENCOUNTER_SPEC.md) ·
[Integrated device checklist](CI/thor-validation-plan.json)

The lower screen uses the native component chooser, shared Yes/No and OK dialogs,
and explicitly opted-in server and Castle Gate destination lists. Row selection is
separate from confirmation. Question and detail paging preserve the native selection.
The free creature offer gets its quantity from the active native visit. Destination
IDs are checked against the offered list and current callback visibility; Castle Gate
also checks the original visitor and current destination eligibility. Actions use the
native selection and button paths on MainGUI. The protected upstream boundary remains
in effect.

Source review checked current native ownership, availability and target mapping,
separate select and confirm actions, one-shot input, cancellation and restoration
after a child window. Local validation includes Android-target native syntax,
focused JVM contracts, the upstream boundary and the structured plan. The Windows
native test executable linked, but Device Guard blocked execution. The permanent
Thor preflight subsequently passed the native tests.

The previous
[Adventure reference checklist](docs/validation/thor-adventure-reference-validation-plan.json)
is retained as a historical record.

### Slice 65 CI and hardware acceptance

- [Thor CI run 43471147237](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/43471147237)
  passed preflight, focused native and Android tests, and ARM64 packaging for
  `4916f37f17884e3040f949c508ea5e89a4f9ff4d`. The user reported all four
  checklist checks passed on the AYN Thor on 2026-11-13 and authorized
  promotion through [PR #65](https://github.com/CapnChaosDK/vcmi_thor/pull/65).
  The downloaded APK matched receipt SHA-256
  `2aaf0f6acd1257a7fdcbd94b8901ef3016fbb5b850653fc6c393ed03629fa986`.

### Adventure-map shipyard follow-up

The user observed the lower-screen placeholder when buying a boat at an
Adventure-map shipyard on the Slice 65 candidate. Boat buying was outside its
encounter checklist and is covered by Slice 66.

## Slice 66 — lower-screen gameplay follow-through

[Integrated device checklist](docs/validation/thor-companion-gameplay-validation-plan.json) ·
[Slice 65 checklist](docs/validation/thor-adventure-encounters-validation-plan.json)

- Shipyards share the native boat purchase window for Adventure and Town, with
  current prices, availability and Buy/Cancel. Town Services opens the native
  shipyard from the lower panel.
- Battle Result shows the outcome and both casualty lists, with Continue and
  Replay where available. Hero and Commander level-ups expose the native choices
  and confirmation, including prompts that stay open for another level.
- Adventure dwellings use the recruitment deck and native purchase and quantity
  controls. Joining monsters use the native garrison window with lower stack
  selection and transfer while it owns the active visit.
- University skills, Skeleton Transformer staging, market modes, and Altar
  selections use the current native service window and existing callbacks.
  Resource trading keeps its dedicated deck and exposes the native mode picker.
- Kingdom Overview pages through the player's heroes and towns and opens their
  native windows. Thieves' Guild displays the rankings and ties shown by the
  existing Guild window.

The Android deck uses existing bounded dialog, browser, recruitment and purchase
layouts. MainGUI resolves the current owner and revision before calling native
controls. The changed Town Services layout and multi-step service and encounter
flows require the exact candidate's physical AYN Thor checklist.

On candidate `426b6836a`, device logs showed that Shipyard Buy and Cancel
reached MainGUI but failed dispatch. The context store now retains the native
window and parent for the shipyard and the other Slice 66 panels that check
window identity.

On 2026-11-14 the user reported all hardware checks passed on replacement
candidate `c4c8c5d32bac720c2a9dcf04b2a58269be4d002d` and authorized merging
[PR #66](https://github.com/CapnChaosDK/vcmi_thor/pull/66).
[Thor CI run 43632124813](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/43632124813)
passed preflight and ARM64 packaging. The downloaded artifact matched its
GitHub digest, and the APK matched receipt SHA-256
`efd5c76975abe5a85450e168d23e8729b679133e1926e04c1340015d5f31c807`.


## Slice 67 — Thor layout and menu audit fixes

- Status: merged and hardware validated. The user confirmed the final candidate
  `2a90bcad9` on the AYN Thor. [PR #68](https://github.com/CapnChaosDK/vcmi_thor/pull/68)
  merged as `d0c757038` after [ARM64 CI](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/43753378068)
  passed. The final candidate also includes the compact map toolbar and contextual route controls.
- The lower Thieves’ Guild and Battle Results use bounded native page snapshots.
  Guild Close returns to the live parent, and Tavern retains its selected tab
  during the Guild visit. Kingdom shows dedicated Heroes and Towns tabs with
  native selection and an explicit Open action.
- The lower Settings list separates categories, preferences, and game-session
  actions. Scaling uses the live setting label, and the spellbook toggle has a
  player-readable label.
- Hero tabs and list rows have disjoint drawing and hit regions. Confirmation,
  Map, Town Army, Events and Tavern text have reserved space and improved
  contrast. Journal text uses word wrapping and preserves local pagination.
- Native changes are limited to the Thor owner adapters and existing bounded
  browser transport. The changes carry forward with these adapters during an
  upstream update. Native game rules and window callbacks are unchanged.
- [Subsequent integrated checklist](docs/validation/thor-map-first-validation-plan.json).
  [Historical Slice 66 checklist](docs/validation/thor-companion-gameplay-validation-plan.json).

## Slice 68 — Map-first Adventure view

- Status: hardware validated. The user confirmed the handheld checks passed
  on the AYN Thor with candidate `5c05bd237` and authorized merging
  [PR #69](https://github.com/CapnChaosDK/vcmi_thor/pull/69).
  [Thor CI](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/43755777951)
  passed preflight and ARM64 packaging for that commit. The artifact and APK
  checksums matched before installation.
- Map first replaces the large Adventure header and tabs with the active hero's
  movement summary and a Full deck button. The preference survives reopening the
  app and applies only when Adventure owns the lower panel.
- The layout switch is local to the Android presentation. Existing map gestures,
  native route authority and contextual actions serve both layouts.
- The [candidate checklist](docs/validation/thor-map-first-validation-plan.json) covers returning from
  native child windows, panel recreation, relaunch and the full-deck fallback.

## Slice 69 — Graphical Adventure companion

- Status: [Thor CI](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50149708886)
  passed for `7478ab7bb10e4b222cc1f09fbdb9547a68741caa`. Awaiting hardware validation.
- Map first keeps the centre map interactive between up to eight local hero
  portraits and Next Hero, Sleep/Wake, Spellbook, Towns and End Turn. Towns
  temporarily opens the full tabs. Map returns to the dashboard. Full deck
  restores the wider map and saves the layout choice.
- Each card uses the installed portrait source through the existing visual cache.
  Names remain usable without art. Green movement and blue mana bars complement
  the selected hero's exact totals. Sleeping and selected states have markers.
- The Thor Adventure adapter adds a portrait key and current/maximum mana per
  bounded roster entry. Keep the JNI descriptor and Java array lengths in sync
  when updating upstream. Stable object IDs remain the only selection targets.
  Native command masks, MainGUI revalidation and route rules are unchanged.
- [Device checklist](docs/validation/thor-adventure-portraits-validation-plan.json) covers roster changes,
  command availability, route actions, interrupted gestures and display recovery.

## Slice 70 — Graphical battle tactical companion

- Status: implemented, awaiting official candidate CI and hardware validation.
- The active or opponent stack shows installed creature art, count, attack,
  defense, movement speed, remaining shots and top-creature HP with a bar.
  Spell effects use signed names and installed icons. Durations follow the upper
  enhancement setting. As in the upper stack panel, overflow reserves the third
  slot for an ellipsis. Missing images retain readable names.
- Battle shows up to six visible queue entries in native order, including side,
  quantity and round offsets. The queue is absent during tactics or when hidden.
  The hover area follows the upper console, including native attack estimates
  when supplied. No Android forecast, queue calculation or targeting is added.
- Wait, Defend, Cast Spell, auto-combat, retreat, surrender and tactics retain
  their native availability and confirmations. Information rows accept no input.
  [Architecture and update cost](docs/AYN_THOR_DISCOVERY.md#battle-tactical-companion-slice-70).
- [Candidate hardware checklist](docs/validation/thor-battle-tactics-validation-plan.json).

## Slice 71 — Shared Adventure and Battle artwork

- Status: [candidate CI](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50325302059) passed for a898f310d. The checksum-verified official APK was exercised over USB. Final hardware acceptance remains pending.
- The [shared artwork path](docs/AYN_THOR_DISCOVERY.md#shared-companion-artwork-slice-71) covers Adventure tabs, Map first, battle and the spellbook. Text and action availability remain independent of graphics.
- Thor-Dev tested the working changes over cb975c664 with pinned dependencies. All 209 Android and 93 focused native tests passed. Installed local APK SHA-256 was `ac6013d5d378de688039acb1d2a2cd5583d9e223b3679f0ba3e8e2d48a1029db`.
- On the copied Reclamation save, USB input exercised hero selection, 4x zoom across a spellbook visit, Continue, battle spell icons, Wait, Defend, enemy controls and round two. Physical controls, missing graphics and display lifecycle still need [candidate hardware validation](docs/validation/thor-companion-artwork-validation-plan.json).

## Slice 72 — Battle result and Adventure zoom

- **Closed with user acceptance** after focused hardware testing of official candidate `6e27c435e9afe412726204c1cacbcf0f43c79792`. [Thor CI run 50333765135](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50333765135) passed preflight and ARM64. Artifact ZIP SHA-256 `046d9ff25ba5651ec66c94aef2515a78dd85066c381d254c40ef1c1551c042e2`. The installed `is.xyz.vcmi.thor` APK matched SHA-256 `df9ebecbd91694e287bbdb7dd4061b8ae615459eec57ff448049e0ef43a20342`.
- Three defeats on the Thor preserved 4×, 2× and Fit across automatic hero changes. Casualties matched both displays. The result survived background and resume, ignored casualty taps and cancelled a drag off Continue.
- **Addressed in Slice 73** — Show “1 Skeleton” instead of “1 Skeletons” for a single casualty. Keep plural labels for larger counts.
- **Coverage gap** — Victory, Replay and multi-page results were outside the observed [device checks](docs/validation/thor-battle-results-validation-plan.json).
- [Result layout and transport](docs/AYN_THOR_DISCOVERY.md#battle-result-and-zoom-slice-72) use installed creature artwork and the native result controls. The map remembers the selected zoom across combat and presentation recreation.
- Thor-Dev tested working changes over a898f310d with pinned dependencies. All 94 focused native and 211 Android tests passed. The installed final local APK SHA-256 was `84a11592424427d0f59c46ed3d62336449da029d68e37352974a787b783f44ef`.
- On the copied Reclamation save, the initial local build returned from defeat at 4x. The final build retained 4x after the update, then returned at 2x after a second battle. Losing Gurnisson switched selection to Thant. Both displays agreed on 18 Goblins, 2 Wolf Riders and no defender losses. Background recovery, read-only casualty rows, drag cancellation and the widened Continue target were exercised. Victory, Replay and multi-page results still need [candidate device checks](docs/validation/thor-battle-results-validation-plan.json).

## Slice 73 — Graphical Town selector and dashboard

- Map first opens a five-card Town selector with a direct Map return. Full deck keeps its tabs. Cards show faction, construction count, town art and local hero portraits. Selecting centres a town. Only the selected card enables the separate Enter Town target.
- Town opens on Services, saving a tab change. Income, construction, seven player resources and both army previews accompany the seven service tiles. Army retains validated transfers. Previous, Next and Back follow the native window stack.
- Battle results use the singular translated creature name for one casualty in illustrated and text results. Larger counts retain the plural.
- [Architecture and graphical principles](docs/AYN_THOR_DISCOVERY.md#graphical-companion-principles) cover the native owner, asset budget and fallback. The [candidate checklist](docs/validation/thor-town-dashboard-validation-plan.json) covers the complete journey and remaining result checks.
- Review caught and corrected a stale hero portrait reference in Town and reserved the Enter target across selection changes. Thor-Dev passed 201 native and 213 Android tests. The verified local ARM64 debug-signed APK SHA-256 was `4387bd4abad4f45149848757fc50f65653450907e25df5c49322f1af17e2dc3c`. The UI follow-up below supersedes this build.

### Slice 73 UI follow-up and launcher investigation

- [First candidate CI](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50492312362) passed for `ad70cf616d0c5a2a532b6355d155f10dc8414b7f`. The ZIP SHA-256 was `db7bfd139cbbc26208a07ba5099d658387317d3d7624a8d49a5808ea4ece8842`. The installed official APK matched `515d2619b6bdc44d956a382d2772afdcf8c2fc6443d0dbd34970957823424330`. USB checks exposed repeated faction names, ambiguous hero labels, plural single stacks, unused selector space and overlapping dialog headers. This was partial testing.
- Short rosters now expand in both layouts. The native adapters provide the translated town name and count-specific creature name. The dashboard identifies the garrison hero separately from the army. Recruitment and construction headings clear the divider and Haptics.
- Thor-Dev passed 201 native and 214 Android tests. On the Thor the installed local ARM64 APK matched `596dc0e2aafdad54babe1a1c7c236fb6e62d098072e78d741f8239dc18420411`. The copied Reclamation save showed two expanded cards, Richmond with 1 Skeleton, 15 Goblins and 9 Wolf Riders, a readable Town Hall confirmation and Agoura recruitment. Recruiting both stacks left 20,900 gold and troops without a garrison hero. The save checksum was unchanged.
- The first candidate ANR trace showed a second launcher waiting in Qt startup after mismatched ADB intents. Two [matching launcher resumes](docs/AYN_THOR_BUILD_PLAYBOOK.md#ayn-thor-installation-and-smoke-check) and Recents retained the same SDL activity and process on the local build. Army returned to Services. The Android launch mode is unchanged. The mixed-intent path remains a known risk.
- Review covered shared drawing and touch bounds, stable paging, cancellation and header spacing. The [replacement checklist](docs/validation/thor-town-dashboard-validation-plan.json) retains the wider device checks, including paging beyond five towns.

### Slice 73 acceptance

- **Closed with user acceptance** after focused testing of official candidate `994457f13f5b44e4bad0ca752ae1d88ebdb9167c`. [Thor CI run 50495948552](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50495948552) passed preflight and ARM64 packaging.
- The artifact ZIP matched GitHub SHA-256 `cc54f0fc724941910033fd28071ff38239571955e978c74f754afa22357b6c93`. The downloaded and USB-installed `is.xyz.vcmi.thor` APK matched SHA-256 `615967155211575f7422785f3ad730eb15fa030123d5012f2414b5ff6be64388` in the receipt, checksum file and validation plan. The signing certificate matched the previous official APK.
- On the Reclamation save, both layouts showed expanded cards with each faction listed once. Selection, drag cancellation, entering and switching towns, moving one Skeleton and returning it, construction cancellation and recruitment worked. Recruiting 9 Wolf Riders and 15 Goblins left 20,900 gold. Both dialog headers cleared the divider. The save checksum was unchanged after reloading.
- Two matching launcher resumes and one Recents resume retained the same process, task and SDL activity. Army reopened on Services. Adventure retained 4× zoom. Testing ended on Full deck at the original 2× zoom.
- Acceptance covers the observed journey. Six-town paging, missing artwork and physical controller input were not verified on this APK. The mixed-intent launcher risk remains. No new battle-result device pass is claimed.

## Slice 74 — Town Hall construction and game menu

- Select a building to inspect artwork, costs, native requirements and shortages. Review compares balances before and after purchase. Cancel restores the reviewed building on its page. Only the native Build callback spends resources.
- Menu opens session controls from both Adventure layouts and eligible manual battle turns. Load, Save, Restart, Main Menu and Quit use the upper widgets and warning dialogs. Settings leads to categories and preferences.
- [Graphical principles and integration](docs/AYN_THOR_DISCOVERY.md#graphical-companion-principles) describe the boundaries. The [Slice 74 checklist](docs/validation/thor-construction-menu-validation-plan.json) covers the complete journey.
- Local validation on the Slice 73 product plus the Slice 74 changes passed 203 focused native and 217 Android tests. The final USB-installed ARM64 debug APK matched SHA-256 `13003b91684aedd8491c599a5b5865ba9c5ab09f9bf74a4f3aa0498303a57f16` in `is.xyz.vcmi.thor.local`. Thor-Dev used the pinned submodules and its local Gradle workaround.
- On the copied Reclamation save, Richmond's Mage Guild Level 3 review survived drag cancellation and restored page two on Cancel. Build left 21,400 gold, 26 wood, 15 ore, 5 mercury, 5 sulfur, 5 crystal and 13 gems as previewed. Returning to the Hall showed the construction limit and disabled Review. Earlier iterations exposed a duplicated town header and an unclear limit message. Both were corrected and rechecked.
- The device walkthrough covered Menu in both layouts, settings navigation, declining Restart, Main Menu and Quit, and confirming Quit in the disposable local session. The local process exited and the copied save checksum was unchanged. Battle Menu, physical controls, guest restrictions, missing art, large modded resource sets and display interruption still need candidate checks.
- Completeness and release review covered the owner and revision checks, matching browser rows, bounded artwork and fallback, separate review and purchase targets, cancellation, navigation, settings callbacks and tests.

### Slice 74 acceptance

- **Closed with user acceptance** on official candidate `1bea253ec2440d623ee7bfd80a257604f4a05b97`. [Thor CI run 50502065465](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50502065465) passed preflight, native regressions, Android tests and ARM64 packaging.
- The artifact ZIP matched GitHub SHA-256 `acc4468f0841baa42455589cb4255eedde7785e9f7f5c13a2a710f772c15a44e`. The downloaded and USB-installed `is.xyz.vcmi.thor` APK matched the checksum file, receipt and validation plan at SHA-256 `eb1e8af1c76c60b0d27ed710af84ef6f42d71129625054071dc8b0374b66b1fd`.
- On Reclamation, Richmond's Hall showed the Marketplace prerequisite and kept Review disabled for the Freelancers' Guild. Dragging off Build and cancelling restored Mage Guild Level 3 on page two. Rapid Build taps spent the previewed amounts once. All seven balances matched, including 21,400 gold. The Hall displayed the daily limit and blocked another purchase.
- Both Adventure layouts opened the game menu. Settings navigation and declining Restart, Main Menu and Quit preserved the session. Confirming Quit exited to Android. The pre-update backup and test save retained their checksums.
- Acceptance covers the observed journey. Battle Menu, physical controls, guest restrictions, missing artwork, large modded resource sets and display interruption were not verified on this APK.

## Slice 75 — Recruitment and army preparation

- Town quick recruitment, Town dwellings and Adventure dwellings share portrait cards, stock and price labels, a quantity slider and a receiving-army preview. Quick plans can be cleared. Variant changes use the existing native switcher.
- Review preserves the editing page and separates planned costs from charges for stacks that fit. Edit returns without spending. Only the native Buy route commits. Capacity, stock, balances, army contents and variant changes invalidate old input.
- [Integration notes](docs/AYN_THOR_DISCOVERY.md#recruitment-and-army-preparation-slice-75) and [one candidate checklist](CI/thor-validation-plan.json) cover the three routes and regressions.
- Completeness and release review covered both native owners, revision and session changes, separate hit targets, cancellation, fallback art, partial purchases and return to Town Army. Review added compact four-card pages and allowed changing a blocked variant to one that can join an existing stack.
- Thor-Dev verified the matching sources with pinned submodules. All 204 focused native and 219 Android tests passed. The local debug-signed ARM64 package `is.xyz.vcmi.thor.local` matched SHA-256 `8bff9a491eba3e5e0e86ebfa70d92f0eff64a173ddd2efef201e059df26f4935`.

### Slice 75 acceptance

- **Closed with user acceptance** based on completed AYN Thor checks for official candidate `0dc4523117a3f1330c43ee70e457a693c43f70de`. [Thor CI run 50527077545](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50527077545) passed preflight, native Thor tests, upstream regressions, Android tests and ARM64 packaging.
- The ZIP matched GitHub SHA-256 `208f76b62b39ba0340cb5fbf76e992b2560cfb8fbd440e95cd74e7be17b6c579`. The downloaded and USB-installed `is.xyz.vcmi.thor` APK matched SHA-256 `df58689efab83296a41c4e695449778f299ecbd37560ff38b2654ac4c92111c9` in the receipt, checksum file and packaged validation plan. See the [candidate checklist](https://github.com/CapnChaosDK/vcmi_thor/blob/0dc4523117a3f1330c43ee70e457a693c43f70de/CI/thor-validation-plan.json). The signing certificate matched Slice 74.
- On Reclamation, Agoura showed two portrait cards. Clear, quantity controls, slider, variant changes, repeated Review, drag cancellation and Edit worked. Rapid Buy taps recruited 15 Goblins and 9 Wolf Riders once, reducing gold from 22,400 to 20,900 as previewed.
- Individual Town recruitment, construction and army transfers worked. One free slot excluded a blocked stack from Spend. A full army blocked Buy until switching to a matching Goblin variant. Seven Goblins joined an existing stack for 280 gold, leaving 20,800. Wolf Riders were skipped.
- Both Adventure layouts, upper touch and background/resume worked. The test session returned to the main menu without saving. All seven upstream and two legacy save checksums were unchanged.
- **Untested on this APK** were Adventure dwelling recruitment (none reachable in the explored areas), war machines, automatic merging to free a slot, seven-tier and paginated rosters, compact frames, long names, missing artwork, multi-resource and unaffordable purchases, extra resource pages, simultaneous pointers, upper changes during a held gesture, physical controls, display reconnection and single-display fallback.

## Slice 76 — Graphical Tavern and hero hiring

- **Hardware validated for the tested Town journey.** Town and Adventure share the [Tavern companion](docs/AYN_THOR_DISCOVERY.md#tavern-companion-slice-58) and [Slice 76 candidate checklist](https://github.com/CapnChaosDK/vcmi_thor/blob/a27dbd5bd8d419e49488c89a2bce50595f4dfb42/CI/thor-validation-plan.json).
- Two fixed portrait cards compare class, level, specialty and starting armies. The selected hero shows skills, with paged Details and Rumor. Text remains available without installed art. The Guild and upper inspection retain their native owners.
- Invitations show four portraits per page. The current hire stays separate from the replacement. Random hides its result. Review repeats the hero, army, destination, replacement when enabled and gold calculation. Back restores the previous page. Only Hire spends through the native route.
- Completeness review covered disabled and empty slots, transient input, modal return, interrupted Review, stale pool entries, upper changes, parent roster refresh and the existing server rejection route. Release review tightened visible-page checks and improved contrast. The final candidate includes the corrections below.
- Thor-Dev passed 205 native and 220 Android tests. The debug-signed local ARM64 APK matched SHA-256 e6418ad5c380384ae15765acd79296c1bc73ef1df7d0503bcb59daff546654fb. The upstream overlay and validation plan checks passed.

### Slice 76 local device follow-up

- The first local build showed 19,900 on both Town tabs after the upper balance reached 17,400. Reopening and closing Tavern restored it. The Town now republishes on the separate resource notification. Army names both heroes.
- The revised cards use full portraits and larger stack art. Details pairs the army with labelled skills and installed icons. Review lists the starting gold, charge and remaining balance once.
- Local ARM64 SHA-256 93a84bc7d2195802c187ca79bf9d28d85d4185cd7eebebd2309cb6a929eceef9 passed 206 native and 220 Android tests. On the connected Thor, Reclamation at Agoura went from 22,400 to 19,900 after Halon and 17,400 after Clavius. Services and Army matched without reopening Tavern. Halon retained 39 Gremlins in the garrison and Clavius visited with one Skeleton. The revised portraits, skill icons and Review were inspected on the local app.
- Local checks also covered Guild return, rumor text, rapid taps, drag cancellation, upper selection changes and pause/resume during Review.

### Slice 76 official validation

- [Thor CI 50638061429](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50638061429) passed preflight and ARM64 for `a27dbd5bd8d419e49488c89a2bce50595f4dfb42` in [PR #77](https://github.com/CapnChaosDK/vcmi_thor/pull/77). Artifact ZIP SHA-256 `7fe17ce00701b9b7fcf7e4b2c777da3345773ebfb0536fa0aafdd63f27cd5b3c`. Verified APK SHA-256 `9b06a9f74788c9a35f568ef90e3e75dd97920caa4db75e39d5d187762d244c1a`.
- On the connected AYN Thor, the official app showed Halon's Details and blocked hiring in occupied Richmond. At Agoura, hiring Halon and Ivor reduced gold from 22,400 to 17,400. Services showed the correct balance immediately and Army agreed. Halon retained 39 Gremlins in the garrison and Ivor visited. After cycling the lower display, both screens showed Daremyth and Clavius. Review remained disabled with the occupied-town reason.
- The user accepted this focused coverage for merge. Adventure Tavern hiring, enabled invitations, controller input, low gold, hero limits, missing offers and layout or artwork fallback cases remain unverified on this APK. The display cycle occurred with Review disabled.

The official launcher remains **VCMI Thor** (`is.xyz.vcmi.thor`). Local release builds show **TEST Thor** (`is.xyz.vcmi.thor.local`) after an in-place update. Their data stays separate.

## Slice 77 — Graphical Blacksmith and Mage Guild

- Blacksmith shows the exact visiting hero and war machine, the current replacement when applicable, and the starting gold, charge and remaining balance or shortfall. Review is local. Back occupies the Review position and Buy has its own target. The original upper replacement confirmation and the native purchase callback handle commitment.
- Mage Guild shows the visible spells on four-card pages with direct All levels and level 1–5 filters. A card opens the same spell artwork and paged native description. Spells restores the filter and page. Existing native spellbook, research, reroll and error dialogs retain their owners. Empty levels and Aurora Borealis remain readable without spell cards.
- The [service integration](docs/AYN_THOR_DISCOVERY.md#blacksmith-and-mage-guild-companions-slices-6061-and-77) covers bounded data, installed artwork and action ownership. The [candidate checklist](docs/validation/thor-graphical-town-services-validation-plan.json) covers both journeys and their regressions. Use it for the combined candidate.
- Completeness and release review covered both native owner paths, artwork and text fallback, enabled and blocked actions, the local review and return to Town, Guild modal and page restoration, and stale gestures across context, revision and session changes. The device review corrected status contrast, removed the duplicated native spell heading and blocked a repeat Buy tap from reaching Town navigation or native confirmation.
- Thor-Dev passed 207 native tests and 222 Android tests. The verified local ARM64 test package matched installed SHA-256 `ac252b75a31ac4387716618fc422f45f2a9d8851c2a9a85ca3b95ab9e14757b5`. The upstream overlay, validation plan and diff checks passed.
- On the connected Thor, Reclamation at Richmond showed the Mage Guild artwork, Lightning Bolt details and the read-only research state. The local walkthrough checked populated and empty filters, page restoration and return from the upper information dialog. Blacksmith showed Thant and the Ammo Cart. Background and resume discarded Review. After the repeat-tap fix, drag cancellation and rapid Buy left Richmond open and reduced gold once from 21,400 to 20,400. The original save checksum matched.
### Slice 77 description readability follow-up

- On official candidate `8e0b7db0fe1220feb2e1967abf40b693bda4a026`, the user confirmed review cancellation and one 1,000-gold Ammo Cart purchase for Thant. Both Richmond tabs showed 20,400 gold and the cart was equipped. The user found that Guild descriptions used small text and split before filling the panel.
- The revised Guild has a compact spell header and more room for larger description text. Android wraps the full text and paginates at complete lines only when needed. The Android suite covers a description fitting exactly, overflow and reflow to one page.
- Thor-Dev rebuilt the ARM64 package and passed all 223 Android tests. On the connected Thor, installed TEST Thor SHA-256 `fd0808fd66efde117c78783adc44fdc15e223152cacccbe7fed3b17bb07f5e37` showed Lightning Bolt and Disrupting Ray on one page in larger text. Spells restored page two and the empty Level 5 filter cleared the cards.

### Slice 77 acceptance and promotion

- [Thor CI 50648150424](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50648150424) passed preflight, upstream regressions, Android tests and ARM64 packaging for candidate `68d53cfe9d0c986fbe4c83c9620f6ebb6990366f` in [PR #78](https://github.com/CapnChaosDK/vcmi_thor/pull/78). [Artifact 17375790240](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50648150424/artifacts/17375790240) matched ZIP SHA-256 `1ce66dc0ec24444894205ba0ed03bb95a32cbfa637ec1ad2692f2921a2668a6b`. The downloaded and USB-installed `is.xyz.vcmi.thor` APK matched SHA-256 `80bea2b5337f7e56bf7218752fbc8ea7922d664abebcc0303a763dad6f9ca11d` in the receipt, checksum file and packaged plan. The signing certificate matched the previous official install. The launcher opened. The backup `NEWGAMEBeforeSlice77Update` and 11 other save files retained their checksums across installation.
- On the revised TEST Thor APK, the user confirmed the full spell description fit on one page and the larger text was easier to read. Spells restored page two, Level 2 showed only Level 2 cards, and Level 5 cleared the cards. Declining a spellbook cost nothing. Buying one cost 500 gold, equipped the book, and returned both displays to the Guild.
- The user also confirmed the already-owned and no-visitor Blacksmith states, background and display-toggle recovery during Review, stale and two-finger Buy cancellation, and upper touch and physical Back for both services with the lower display off. The Ammo Cart charge and equipment were confirmed on the original official APK.
- **Untested:** war machine replacement, low gold, enabled spell research and Aurora Borealis. The user accepted the recorded coverage for merge and requested no repeat gameplay walkthrough on the revised official APK. The revised official APK was verified, installed and launched.

## Slice 78 — Graphical Marketplace and resource trading

- **Accepted.** The [device checklist](CI/thor-validation-plan.json) and [acceptance receipt](#slice-78-acceptance-and-promotion) close the final feature before release stabilization.
- Give and Get show all seven standard resources together, with up to nine supported on each side. Installed artwork supplements names, balances and selection marks. Dragging previews batches, costs and resulting balances. Release updates the native slider once. Precise adjustments, Max and Reset remain available. Review becomes Back, with Trade on a separate target.
- The [market adapter](docs/AYN_THOR_DISCOVERY.md#resource-trading-companion-slices-56-and-78) publishes visible resource artwork after the current quote. The existing MainGUI owner rechecks the trade, tracks the server response and restores the ordinary Town window. Other trades retain their native routes. No new gameplay, protocol or save changes.
- On AYN Thor `42d0284`, installed TEST Thor SHA-256 `34c437b4d7d0de4cacbc5713e4e7b7a73b761d8fef1d999372bea17247fdd1f1`, Reclamation at Richmond showed all seven resources per side. The slider matched the upper quote. Back and dragging off Trade spent nothing. Rapid Trade taps exchanged 5,000 gold for two wood once. After cancelling Other trades, Services and Army both showed 16,900 gold and 28 wood. Upper selection changed the lower quote. The light background reduced preview contrast.
- Revised TEST Thor SHA-256 `9a360173a2f0741eb2753da9173312b1270d75dd4f5ddaf9d157721ebcd05d8c` matched the installed ARM64 APK. The dark panel restored preview contrast on the 1240 × 1080 display. Same-resource Review was disabled. Leaving the slider cancelled the drag. Home and Recents restored the live quote with Review cleared. Rapid Trade followed by a second reviewed trade exchanged 5,000 gold for one wood and one ore, leaving 16,900 gold, 27 wood and 21 ore.
- A separate explicit ADB start of ActivityLauncher after Home created a second launcher above VcmiSDLActivity and Android reported an input timeout in ActivityLauncher. Restarting TEST Thor and resuming through Recents succeeded. The mixed cold-start and resume intents match the [documented ADB issue](docs/AYN_THOR_BUILD_PLAYBOOK.md#ayn-thor-installation-and-smoke-check). This did not establish a failure of ordinary launcher-icon reentry. The original Reclamation save retained SHA-256 `3e09cd973f08bbf22915004963279d532a650c66484f3b88f4c2c56b6a6fd79a`.
- Completeness review covered trade and return, disabled and pending controls, rejection, cancellation, revision and session changes, and unchanged upper and server ownership. Thor-Dev passed 208 native and 226 Android tests, including portrait, landscape and smaller layout checks. The user confirmed that toggling the lower display cleared Review and a second finger during Trade cancelled submission. Both left 16,900 gold. With the panel off, the user confirmed upper touch and physical Back returned to Town. Zero stock, absent artwork, extra resources and server rejection were not observed on device.

### Slice 78 acceptance and promotion

- The user accepted Slice 78 and authorized merging [PR #79](https://github.com/CapnChaosDK/vcmi_thor/pull/79). [Thor CI 50666534745](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50666534745) passed preflight and ARM64 packaging for candidate `33e0fa3c5efebd26516ddc02c0c1c42a8c102de0`, including focused native and Android tests and upstream native regressions.
- [Artifact 17382791152](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50666534745/artifacts/17382791152) matched ZIP SHA-256 `c8a1be283a44d84cf69e648417b2280c4226e4489c26055491a38ae6e02844e4`. The downloaded and USB-installed `is.xyz.vcmi.thor` APK matched SHA-256 `41a0456473b5d59e8f5761ef4dacb139c2f25d4704451fad6f731c2a7f85727d` in the checksum file, receipt and packaged plan. The signing certificate matched the previous official installation.
- On AYN Thor `42d0284`, the official launcher cold-started after the in-place update. All 10 files in `Saves-upstream` were backed up and retained their paths and checksums after launch. The accepted TEST Thor gameplay and physical checks above carried forward under the [hardware gate](AGENTS.md#hardware-gate). No gameplay walkthrough was repeated on the official APK.

## Release stabilization — Adventure playtest

- Initial local build. The [validation plan](docs/validation/thor-playtest-fixes-validation-plan.json) covers the chest, level gain, held inspection, dwelling purchase and interrupted input.
- The lower encounter panel separates the explanation from the selectable cards. Reward and confirmation labels use the short translated Experience name. Level choices include the offered proficiency. Paging and hit testing share the same control bounds.
- Holding Y on a standard text popup shows a read-only information dialog with visible component captions. Unsupported multi-page inspections and specialized popup windows remain on the upper screen. The Thor-only popup hooks must continue to call the upstream activation and deactivation methods during merges. The window publisher now forwards Adventure dwellings through the existing recruitment transport and owner checks.
- Review checkpoint covered selection, confirmation, cancellation, disabled and pending actions, parent restoration and stale input. Review found that inspection ownership required the information modal type. The corrected store test verifies retention and withdrawal without actions. No changes to saves, game rules or controller defaults.
- Thor-Dev passed 209 native and 227 Android tests. The verified ARM64 TEST Thor APK installed on AYN Thor `42d0284` has SHA-256 `9a76690289fa6cada153fc872a29c570c327766a81869f1a1308163ad833f2d9`. The local user preference for stick speed is 650 for evaluation. This also affects stick scrolling. Gameplay results and official candidate validation remain pending.

### Playtest follow-up — Reward text and companion readability

- On the previous local build, chest pages included generic resource and experience help. Dragging off Confirm cancelled the gesture. Skill selection matched across displays and survived Home and resume. Touch inspection matched the Magic Well. Both Town recruitment paths synchronized quantities and cancellation retained 22,400 gold. These observations do not cover the new build.
- Resource and Experience choices retain the original question and omit generic help. Other descriptions and long questions still page. A single page without Cancel uses a full-width confirmation. Read-only inspection has a separate panel and dismissal hint. Both upstream touch handlers wait for a second tap after a long press. The lower display leaves that behavior intact. Recruitment cards share adaptive bounds with touch handling.
- Review covered page and footer hit regions, selected and pending states, owner withdrawal, and the unchanged upstream input and purchase routes. Thor-Dev passed 209 native and 229 Android tests. TEST Thor was updated in place on AYN Thor `42d0284`. Installed APK SHA-256 `7dd9c0f09288088dc434207ad7e9cf7e206dd6a62802596cdae9ee19a068f9f7` matched the verified ARM64 build. Stick speed remained 650.
- This intermediate build preceded the map dwelling tests below. The [validation plan](docs/validation/thor-playtest-fixes-validation-plan.json) tracks the complete journey.

### Recruitment readability and reusable local checks

- The Review ledger uses space reclaimed from sparse creature cards. The slider rail runs below both labels and shares the full touch range. Recruitment artwork is limited to twice its decoded size. Review checked card bounds, ledger spacing, stable footer positions, cancellation and pending purchase behavior. No native rules or transport changed.
- Thor-Dev passed 229 Android tests and the upstream boundary check passed. AYN Thor `42d0284` installed the verified ARM64 TEST Thor APK with SHA-256 `612639c596ef447f51b1661bc7acb5bf1be6c4e383046e111d39226796b1f2c2`. The [validation plan](docs/validation/thor-playtest-fixes-validation-plan.json) remains the candidate checklist.
- Reclamation Day 3, local save `Thor03ChestAndOrcs` (private, outside Git). Choose Thant and tap the foot of the Orc Tower northwest of him twice. Three Orcs showed 450 gold, then an upper increment gave four for 600. Cancelling preserved 22,400. After reload, buying seven added seven Orcs to Thant and left 21,350. Agoura Review showed five Goblins and nine Wolf Riders for 1,100. Krellion's chest offered 1,500 Gold or 1,000 Experience and the latter triggered level 4. Reload restored 22,400 and the unopened encounters.
- Four local saves were backed up with verified hashes. Physical Y, reconnect, insufficient funds, rapid duplicate purchase and dense modded recruitment remain unverified on this build. The official candidate is tracked under [Current state](#current-state).

### Thor 1.0.1 official validation

- [Thor CI run 50775806250](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50775806250) passed preflight, upstream regressions, native and Android contracts, ARM64 build and package verification for `e80065a10f9378c4b14897fb9f869faa431a3b3f`. Only Markdown changed after the candidate.
- Archive SHA-256 `3cb8c0352aff379d781fedb790b30da7c760900aa44b8b2788f219d97f17e9ce`. The receipt and packaged plan match the candidate and APK. The signed `VCMI-Thor-1.0.1-arm64.apk` has SHA-256 `6b4526880514f75abb6de28dce2ac5d102d186a5b3c47e3eb6205f13954f2963`.
- On AYN Thor `42d0284`, the certificate matched Thor 1.0. The official `is.xyz.vcmi.thor` package updated in place. The installed APK matched the signed artifact. The launcher cold-started and the main menu appeared on both screens. All 13 files across Saves and Saves-upstream matched their backed-up paths and hashes after game startup.
- Gameplay evidence comes from the matching TEST Thor checks above. The official smoke test covered installation, startup, both displays and save preservation. It did not repeat gameplay or extend coverage to the untested cases above.

## Companion menus and quick settings

- Scope includes launch and fallback artwork, primary New and Load targets, compact mode and campaign choices, upper multiplayer guidance, save name disambiguation, selection indicators and shared dialog controls. Continue has no native main-menu action. Campaign and multiplayer keep their native parent menus.
- The Game menu exposes Save, Load, Audio, Adventure, Battle, Restart, Main menu and Quit. Each category fits one screen. Tap to cycle existing presets or change a toggle. Audio adjusts each channel in ten-point steps with clamped endpoints. Mute both sets the game sliders to zero. Restore recalls both levels within the same Settings window until a level changes. Game menu returns from a category. Return to game invokes the ordinary close button.
- Native owner and enabled state, browser target, revision, guest restrictions and confirmation windows stay authoritative. The existing eight-entry browser carries the menu. Upper settings selectors retain five rows. No changes to saves, game rules or primary input.
- [Device checklist](CI/thor-validation-plan.json). The initial build passed 207 native tests and 222 Android tests.
- Local AYN Thor 42d0284 on this APK showed the launch artwork, main menu, Load → Single Player, Reclamation, Adventure, Game menu and all three settings pages. The first mute implementation lost the remembered levels during redraw. The revised owner publishes after both sliders finish. Music and Effects went from 78% and 88% to zero and restored separately. Both finished at the original 88%. Return to game restored Adventure. These checks cover displayed levels only. Physical controls, manual battle, guest restrictions, campaign, destructive confirmations and interruption cases still need review.
- After merging thor-v1.0.1, Thor-Dev passed 210 native and 231 Android tests. TEST Thor on AYN Thor 42d0284 matched ARM64 SHA-256 `7c5a2ba6ca8228fbdaa0fed9d15765b0b241f5f48e5277bec167f3801b4bc44d`. All four save files matched their backups. The launch artwork and dual-screen main menu appeared. The user accepted this TEST Thor build. Individual gameplay cases were not separately reported.
- [PR #81](https://github.com/CapnChaosDK/vcmi_thor/pull/81) targets the Thor product branch. [Candidate CI](https://github.com/CapnChaosDK/vcmi_thor/actions/runs/50887129407) covers `a93c72fc755e74e3175bff1ea4406d477f4dc070`. Preflight and ARM64 passed. Archive SHA-256 `6dd8533ca60cedaa639ecadc04493a7193860579429df4fff19f5d88acdb37fd`.
- Official `is.xyz.vcmi.thor` updated in place on AYN Thor `42d0284`. Installed SHA-256 `9e70c584378293a617089f48d3121688ca32ff9bff28375fde2a9f46f17dcc42` matched the candidate receipt. Both displays reached the main menu and all 13 saves matched their backups after launch. Gameplay acceptance carries over from TEST Thor.

## Left stick and haptics in Game menu

- The lower Game menu header cycles Standard, Precision and Fast and retains the existing feedback preference. Other screens have no haptics target. Both preferences are app-private and persist across restarts.
- At the user's request, Thor Android scales joystick X/Y above the default 0.2 dead zone before SDL dispatch. Standard retains 82% of travel above the threshold, Precision 65% and Fast the original input. Native acceleration still applies. This affects left stick bindings even with the companion hidden. No SDL, native controller, save or server changes.
- Completeness review covered menu visibility, cancellation, session changes, preference recovery, axis symmetry and unchanged non-Thor dispatch. Windows base 1c61e65f1 plus the Android changes passed the upstream guard and Thor-Dev ARM64 build with 234 Android tests. TEST Thor SHA-256 `29208b3551846c9021639bf5f3577d88629e137e31c61fbfce2ade1c4b812fa6`. No ADB device was available. [Device checks](CI/thor-validation-plan.json) including physical response, layout and vibration remain open.
