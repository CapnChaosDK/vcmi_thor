#include "StdInc.h"
#include "../../lib/thor/ThorVisualAssetCache.h"

#include "../../lib/thor/ThorAction.h"
#include "../../lib/thor/ThorBattleControls.h"

#include <limits>
#include <thread>

namespace
{
	ThorContextRecord movementContext()
	{
		ThorContextRecord context;
		context.revision = 7;
		context.contextId = ThorContextIds::ADVENTURE_MAP;
		context.selectedHeroId = 4;
		context.heroes = {{4, "Hero", 100, 200, true, false}};
		context.enabledActionMask = thorActionMask(ThorAction::ADVENTURE_PLAN_ROUTE)
			| thorActionMask(ThorAction::ADVENTURE_ROUTE_COMMAND) | thorActionMask(ThorAction::MOVE_HERO)
			| thorActionMask(ThorAction::ADVENTURE_CENTER_VIEW);
		ThorAdventureMap map;
		map.width = 12;
		map.height = 8;
		map.levels = 2;
		map.contentRevision = 1;
		map.rgb = std::make_shared<const std::vector<std::uint8_t>>(12 * 8 * 3, 0);
		context.adventureMap = map;
		ThorAdventureRoute route;
		route.heroId = 4;
		route.state = ThorRouteState::PREVIEW;
		route.flags = THOR_ROUTE_CAN_CONFIRM | THOR_ROUTE_CAN_CANCEL;
		route.width = 12;
		route.height = 8;
		route.levels = 2;
		route.start = {2, 3, 0};
		route.destination = {4, 3, 0};
		route.movement = 100;
		route.limit = 200;
		route.arrivalTurns = 1;
		route.arrivalRemains = 150;
		route.totalNodes = 3;
		route.nodes = {{{2, 3, 0}, 0, 100, 0, 3}, {{3, 3, 0}, 0, 50, 0, 3}, {{4, 3, 0}, 1, 150, 0, 3}};
		context.adventureRoute = route;
		return context;
	}

	ThorAdventureMovementAuthority movementAuthority()
	{
		ThorAdventureMovementAuthority live;
		live.active = live.top = live.makingTurn = live.localPlayer = live.ownedWanderingHero = true;
		live.heroId = 4;
		live.width = 12;
		live.height = 8;
		live.levels = 2;
		live.movement = 100;
		live.position = {2, 3, 0};
		return live;
	}
}

TEST(ThorActionMovementTest, SignBitActionsAreUniqueAndContextQualified)
{
	std::uint64_t all = 0;
	for(int id = 1; id <= 64; ++id)
	{
		if(id == 22) continue;
		const auto action = thorActionFromId(id);
		ASSERT_TRUE(action);
		const auto mask = thorActionMask(*action);
		EXPECT_EQ(all & mask, 0);
		all |= mask;
	}
	EXPECT_EQ(all, std::numeric_limits<std::uint64_t>::max() & ~(std::uint64_t{1} << 21));
	EXPECT_EQ(thorActionMask(ThorAction::ADVENTURE_PLAN_ROUTE), std::uint64_t{1} << 62);
	EXPECT_EQ(thorActionMask(ThorAction::ADVENTURE_ROUTE_COMMAND), std::uint64_t{1} << 63);
	const auto context = movementContext();
	EXPECT_NE(context.enabledActionMask & (std::uint64_t{1} << 63), 0);
	EXPECT_EQ(validateThorActionRequest({7, ThorAction::ADVENTURE_ROUTE_COMMAND, 1}, context), ThorActionValidation::VALID);
	for(const auto * id : {ThorContextIds::UNKNOWN, ThorContextIds::HERO_WINDOW, ThorContextIds::TOWN_WINDOW,
		ThorContextIds::BATTLE, ThorContextIds::MAIN_MENU})
	{
		EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::ADVENTURE_PLAN_ROUTE, id));
		EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::ADVENTURE_ROUTE_COMMAND, id));
	}
}

TEST(ThorActionMovementTest, PlansUseExactBoundedTileAndNoExtraPayload)
{
	const auto context = movementContext();
	const auto live = movementAuthority();
	ThorActionRequest request{7, ThorAction::ADVENTURE_PLAN_ROUTE, *encodeThorMapTile({11, 7, 0})};
	EXPECT_EQ(validateThorAdventureMovementRequest(request, context, live), ThorActionValidation::VALID);
	for(const auto target : {-1, 12, 8 * THOR_MAP_MAX_SIDE, THOR_MAP_MAX_TILES, THOR_MAP_MAX_TILES * 2})
	{
		request.targetId = target;
		EXPECT_EQ(validateThorAdventureMovementRequest(request, context, live), ThorActionValidation::INVALID_TARGET);
	}
	request.targetId = *encodeThorMapTile({11, 7, 0});
	request.amount = 1;
	EXPECT_EQ(validateThorAdventureMovementRequest(request, context, live), ThorActionValidation::INVALID_TARGET);
}

TEST(ThorActionMovementTest, LiveAuthorityRejectsWrongOwnerTurnSpectatorBusyAndMoving)
{
	const auto context = movementContext();
	const ThorActionRequest request{7, ThorAction::ADVENTURE_ROUTE_COMMAND, 1};
	const auto good = movementAuthority();
	EXPECT_EQ(validateThorAdventureMovementRequest(request, context, good), ThorActionValidation::VALID);
	for(const auto member : {&ThorAdventureMovementAuthority::active, &ThorAdventureMovementAuthority::top,
		&ThorAdventureMovementAuthority::makingTurn, &ThorAdventureMovementAuthority::localPlayer,
		&ThorAdventureMovementAuthority::ownedWanderingHero})
	{
		auto live = good;
		live.*member = false;
		EXPECT_EQ(validateThorAdventureMovementRequest(request, context, live), ThorActionValidation::UNAVAILABLE);
	}
	for(const auto member : {&ThorAdventureMovementAuthority::spectator, &ThorAdventureMovementAuthority::dialogBusy,
		&ThorAdventureMovementAuthority::moving, &ThorAdventureMovementAuthority::animating})
	{
		auto live = good;
		live.*member = true;
		EXPECT_EQ(validateThorAdventureMovementRequest(request, context, live), ThorActionValidation::UNAVAILABLE);
	}
}

TEST(ThorActionMovementTest, ConfirmationBindsHeroPositionMovementShapeLevelAndRevision)
{
	const auto context = movementContext();
	const ThorActionRequest request{7, ThorAction::ADVENTURE_ROUTE_COMMAND, 1};
	const auto good = movementAuthority();
	for(const auto member : {&ThorAdventureMovementAuthority::heroId, &ThorAdventureMovementAuthority::width,
		&ThorAdventureMovementAuthority::height, &ThorAdventureMovementAuthority::levels,
		&ThorAdventureMovementAuthority::currentLevel, &ThorAdventureMovementAuthority::movement})
	{
		auto live = good;
		++(live.*member);
		EXPECT_EQ(validateThorAdventureMovementRequest(request, context, live), ThorActionValidation::INVALID_TARGET);
	}
	auto moved = good;
	++moved.position.x;
	EXPECT_EQ(validateThorAdventureMovementRequest(request, context, moved), ThorActionValidation::INVALID_TARGET);
	auto stale = request;
	--stale.revision;
	EXPECT_EQ(validateThorAdventureMovementRequest(stale, context, good), ThorActionValidation::STALE_REVISION);
	auto changed = context;
	changed.selectedHeroId = 5;
	EXPECT_EQ(validateThorAdventureMovementRequest(request, changed, good), ThorActionValidation::INVALID_TARGET);
	changed.adventureRoute.reset();
	EXPECT_EQ(validateThorAdventureMovementRequest(request, changed, good), ThorActionValidation::INVALID_TARGET);
}

TEST(ThorActionMovementTest, TypedCommandsCannotConfusePreviewClearAndStop)
{
	auto context = movementContext();
	const auto live = movementAuthority();
	for(const auto target : {-1, 0, 3, 4, 5, std::numeric_limits<int>::max()})
		EXPECT_EQ(validateThorAdventureMovementRequest({7, ThorAction::ADVENTURE_ROUTE_COMMAND, target}, context, live),
			ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorAdventureMovementRequest({7, ThorAction::ADVENTURE_ROUTE_COMMAND, 2}, context, live),
		ThorActionValidation::VALID);
	context.adventureRoute->state = ThorRouteState::COMMITTED;
	context.adventureRoute->flags = THOR_ROUTE_CAN_CLEAR | THOR_ROUTE_CAN_CONTINUE;
	EXPECT_EQ(validateThorAdventureMovementRequest({7, ThorAction::ADVENTURE_ROUTE_COMMAND, 1}, context, live),
		ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorAdventureMovementRequest({7, ThorAction::ADVENTURE_ROUTE_COMMAND, 2}, context, live),
		ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorAdventureMovementRequest({7, ThorAction::ADVENTURE_ROUTE_COMMAND, 3}, context, live),
		ThorActionValidation::VALID);
	EXPECT_EQ(validateThorAdventureMovementRequest({7, ThorAction::MOVE_HERO}, context, live), ThorActionValidation::VALID);
	context.adventureRoute->state = ThorRouteState::READY_NEXT_TURN;
	context.adventureRoute->flags = THOR_ROUTE_CAN_CLEAR;
	EXPECT_EQ(validateThorAdventureMovementRequest({7, ThorAction::MOVE_HERO}, context, live), ThorActionValidation::UNAVAILABLE);
}

TEST(ThorActionMovementTest, StopUsesNativePendingPredicateDuringAnimationAndRejectsRepeats)
{
	auto context = movementContext();
	context.adventureRoute->state = ThorRouteState::MOVING;
	context.adventureRoute->flags = THOR_ROUTE_CAN_STOP;
	auto live = movementAuthority();
	live.moving = live.animating = live.canStop = true;
	const ThorActionRequest stop{7, ThorAction::ADVENTURE_ROUTE_COMMAND, 4};
	EXPECT_EQ(validateThorAdventureMovementRequest(stop, context, live), ThorActionValidation::VALID);
	// With the published origin still current, movement alone prevents planning.
	EXPECT_EQ(validateThorAdventureMovementRequest({7, ThorAction::ADVENTURE_PLAN_ROUTE, 0}, context, live),
		ThorActionValidation::UNAVAILABLE);
	// Cosmetic progress can advance within a coalesced publication window. Stop
	// binds the selected hero/controller, while Confirm binds the exact origin.
	++live.position.x;
	live.movement = 50;
	EXPECT_EQ(validateThorAdventureMovementRequest(stop, context, live), ThorActionValidation::VALID);
	// Planning remains origin-bound even though Stop tolerates coalesced progress.
	EXPECT_EQ(validateThorAdventureMovementRequest({7, ThorAction::ADVENTURE_PLAN_ROUTE, 0}, context, live),
		ThorActionValidation::INVALID_TARGET);
	// Ending and restarting the same hero's travel creates another native journey.
	++live.movementSequence;
	EXPECT_EQ(validateThorAdventureMovementRequest(stop, context, live), ThorActionValidation::INVALID_TARGET);
	--live.movementSequence;
	live.canStop = false;
	EXPECT_EQ(validateThorAdventureMovementRequest(stop, context, live), ThorActionValidation::UNAVAILABLE);
	context.adventureRoute->state = ThorRouteState::STOPPING;
	context.adventureRoute->flags = 0;
	EXPECT_EQ(validateThorAdventureMovementRequest(stop, context, live), ThorActionValidation::INVALID_TARGET);
}

TEST(ThorActionMovementTest, SemanticRouteEpochSuppressesDuplicateConfirmAndKeepsRasterIdentity)
{
	ThorContextStore store;
	auto context = movementContext();
	context = store.publishNext(context);
	ASSERT_TRUE(context.adventureRoute);
	const auto rgb = context.adventureMap->rgb;
	ThorActionRequest request{context.revision, ThorAction::ADVENTURE_ROUTE_COMMAND, 1};
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	++context.actionEpoch;
	context.adventureRoute->state = ThorRouteState::MOVING;
	context.adventureRoute->flags = THOR_ROUTE_CAN_STOP;
	context = store.publishNext(context);
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	EXPECT_EQ(context.adventureMap->rgb, rgb);
	const auto previous = context.revision;
	++context.adventureMovementSequence;
	context = store.publishNext(context);
	EXPECT_GT(context.revision, previous);
	const auto journeyRevision = context.revision;
	context.adventureRoute->movement = 50;
	context = store.publishNext(context);
	EXPECT_GT(context.revision, journeyRevision);
	EXPECT_EQ(context.adventureMap->rgb, rgb);
	context.contextId = ThorContextIds::UNKNOWN;
	context = store.publishNext(context);
	EXPECT_FALSE(context.adventureRoute);
	EXPECT_EQ(context.enabledActionMask & thorActionMask(ThorAction::ADVENTURE_ROUTE_COMMAND), 0);
}

TEST(ThorActionTest, MapsOnlyStablePublicIdentifiers)
{
	EXPECT_EQ(thorActionFromId(0), std::nullopt);
	EXPECT_EQ(thorActionFromId(1), ThorAction::OPEN_KINGDOM_OVERVIEW);
	EXPECT_EQ(thorActionFromId(2), ThorAction::OPEN_QUEST_LOG);
	EXPECT_EQ(thorActionFromId(3), ThorAction::OPEN_PUZZLE_MAP);
	EXPECT_EQ(thorActionFromId(4), ThorAction::OPEN_SAVE_GAME);
	EXPECT_EQ(thorActionFromId(5), ThorAction::NEXT_HERO);
	EXPECT_EQ(thorActionFromId(6), ThorAction::MOVE_HERO);
	EXPECT_EQ(thorActionFromId(7), ThorAction::TOGGLE_HERO_SLEEP);
	EXPECT_EQ(thorActionFromId(8), ThorAction::END_TURN);
	EXPECT_EQ(thorActionFromId(9), ThorAction::BATTLE_WAIT);
	EXPECT_EQ(thorActionFromId(10), ThorAction::BATTLE_DEFEND);
	EXPECT_EQ(thorActionFromId(11), ThorAction::BATTLE_TACTICS_NEXT);
	EXPECT_EQ(thorActionFromId(12), ThorAction::BATTLE_TACTICS_END);
	EXPECT_EQ(thorActionFromId(13), ThorAction::SELECT_HERO);
	EXPECT_EQ(thorActionFromId(14), ThorAction::SELECT_TOWN);
	EXPECT_EQ(thorActionFromId(15), ThorAction::HERO_MEETING_MOVE_STACK);
	EXPECT_EQ(thorActionFromId(16), ThorAction::HERO_MEETING_TRANSFER_STACK);
	EXPECT_EQ(thorActionFromId(17), ThorAction::HERO_MEETING_ARMY_LEFT_TO_RIGHT);
	EXPECT_EQ(thorActionFromId(18), ThorAction::HERO_MEETING_ARMY_RIGHT_TO_LEFT);
	EXPECT_EQ(thorActionFromId(19), ThorAction::HERO_MEETING_SWAP_ARMIES);
	EXPECT_EQ(thorActionFromId(20), ThorAction::HERO_MEETING_SPLIT_STACK);
	EXPECT_EQ(thorActionFromId(21), ThorAction::HERO_MEETING_TRANSFER_ARTIFACT);
	EXPECT_FALSE(thorActionFromId(22));
	EXPECT_EQ(thorActionFromId(23), ThorAction::HERO_MEETING_ARTIFACTS_LEFT_TO_RIGHT);
	EXPECT_EQ(thorActionFromId(24), ThorAction::HERO_MEETING_ARTIFACTS_RIGHT_TO_LEFT);
	EXPECT_EQ(thorActionFromId(25), ThorAction::HERO_MEETING_SWAP_ARTIFACTS);
	EXPECT_EQ(thorActionFromId(26), ThorAction::LOBBY_SET_DIFFICULTY);
	EXPECT_EQ(thorActionFromId(27), ThorAction::LOBBY_START_GAME);
	EXPECT_EQ(thorActionFromId(28), ThorAction::LOBBY_BACK);
	EXPECT_EQ(thorActionFromId(29), ThorAction::LOBBY_PREVIOUS_SCENARIO);
	EXPECT_EQ(thorActionFromId(30), ThorAction::LOBBY_NEXT_SCENARIO);
	for(int id = 31; id <= 49; ++id)
		EXPECT_EQ(thorActionFromId(id), static_cast<ThorAction>(id));
	for(int id = 50; id <= 57; ++id)
		EXPECT_EQ(thorActionFromId(id), static_cast<ThorAction>(id));
	EXPECT_EQ(THOR_MAX_ACTION_ID, 64);
	EXPECT_EQ(thorActionMask(ThorAction::WINDOW_CONFIRM), std::uint64_t{1} << 56);
	EXPECT_EQ(thorActionFromId(58), ThorAction::ADVENTURE_CENTER_VIEW);
	EXPECT_EQ(thorActionFromId(59), ThorAction::ADVENTURE_SET_MAP_LEVEL);
	EXPECT_EQ(thorActionFromId(60), ThorAction::HERO_WINDOW_TRANSFER_STACK);
	EXPECT_EQ(thorActionFromId(61), ThorAction::HERO_WINDOW_TRANSFER_ARTIFACT);
	EXPECT_EQ(thorActionFromId(62), ThorAction::TOWN_WINDOW_TRANSFER_STACK);
	EXPECT_EQ(thorActionMask(ThorAction::TOWN_WINDOW_TRANSFER_STACK), std::uint64_t{1} << 61);
	EXPECT_EQ(thorActionFromId(63), ThorAction::ADVENTURE_PLAN_ROUTE);
	EXPECT_EQ(thorActionFromId(64), ThorAction::ADVENTURE_ROUTE_COMMAND);
	EXPECT_EQ(thorActionFromId(65), std::nullopt);
	EXPECT_EQ(thorActionFromId(-1), std::nullopt);
}

TEST(ThorActionTest, TownArmyPairsEncodeDirectionAndBoundBothSlots)
{
	EXPECT_EQ(encodeThorTownArmyPair(false, 0, false, 1), 1);
	EXPECT_EQ(encodeThorTownArmyPair(false, 6, true, 6), 97);
	EXPECT_EQ(encodeThorTownArmyPair(true, 0, false, 0), 98);
	EXPECT_EQ(encodeThorTownArmyPair(true, 6, true, 5), 194);
	EXPECT_EQ(decodeThorTownArmyPair(194), (ThorTownArmyPair{true, true, 6, 5}));
	EXPECT_FALSE(encodeThorTownArmyPair(false, -1, false, 0));
	EXPECT_FALSE(encodeThorTownArmyPair(false, 0, true, 7));
	EXPECT_FALSE(encodeThorTownArmyPair(false, 0, false, 0));
	EXPECT_FALSE(decodeThorTownArmyPair(196));
}

TEST(ThorActionTest, TownArmyTransferRequiresCurrentTownSnapshotAndOccupiedSource)
{
	ThorContextRecord context;
	context.revision = 11;
	context.contextId = ThorContextIds::TOWN_WINDOW;
	context.windowSubjectId = 9;
	context.enabledActionMask = thorActionMask(ThorAction::TOWN_WINDOW_TRANSFER_STACK);
	ThorTownManagement management;
	management.townId = 9;
	management.garrisonArmyId = 11;
	management.visitingHeroId = 12;
	management.locallyControllable = true;
	for(int slot = 0; slot < static_cast<int>(THOR_HERO_MEETING_ARMY_SIZE); ++slot)
	{
		management.garrisonSlots[slot].armyId = 11;
		management.garrisonSlots[slot].slot = slot;
		management.visitingSlots[slot].armyId = 12;
		management.visitingSlots[slot].slot = slot;
	}
	management.garrisonSlots[0].occupied = true;
	management.garrisonSlots[0].creatureId = 3;
	management.garrisonSlots[0].count = 5;
	management.garrisonSlots[0].creatureName = "Troops";
	context.townManagement = management;
	const auto target = *encodeThorTownArmyPair(false, 0, true, 0);
	EXPECT_EQ(validateThorActionRequest({11, ThorAction::TOWN_WINDOW_TRANSFER_STACK, target}, context),
		ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({10, ThorAction::TOWN_WINDOW_TRANSFER_STACK, target}, context),
		ThorActionValidation::STALE_REVISION);
	const auto sameArmyMove = *encodeThorTownArmyPair(false, 0, false, 1);
	EXPECT_EQ(validateThorActionRequest({11, ThorAction::TOWN_WINDOW_TRANSFER_STACK, sameArmyMove}, context),
		ThorActionValidation::VALID);
	const auto emptySource = *encodeThorTownArmyPair(true, 0, false, 0);
	EXPECT_EQ(validateThorActionRequest({11, ThorAction::TOWN_WINDOW_TRANSFER_STACK, emptySource}, context),
		ThorActionValidation::INVALID_TARGET);
	context.townManagement->visitingSlots[0].armyId = -1;
	EXPECT_EQ(validateThorActionRequest({11, ThorAction::TOWN_WINDOW_TRANSFER_STACK, target}, context),
		ThorActionValidation::INVALID_TARGET);
	context.townManagement->visitingSlots[0].armyId = 12;
	context.townManagement->locallyControllable = false;
	EXPECT_EQ(validateThorActionRequest({11, ThorAction::TOWN_WINDOW_TRANSFER_STACK, target}, context),
		ThorActionValidation::INVALID_TARGET);
}

TEST(ThorActionTest, HeroWindowArmyAndArtifactPairsAreBounded)
{
	EXPECT_EQ(encodeThorHeroArmyPair(0, 1), 1);
	EXPECT_EQ(decodeThorHeroArmyPair(1), std::pair(0, 1));
	EXPECT_FALSE(encodeThorHeroArmyPair(0, 0));
	EXPECT_FALSE(decodeThorHeroArmyPair(49));
	EXPECT_EQ(encodeThorHeroArtifactPair(0, 1), 1);
	EXPECT_EQ(decodeThorHeroArtifactPair(1), std::pair(0, 1));
	const int lastArtifactPair = *encodeThorHeroArtifactPair(82, 81);
	EXPECT_EQ(decodeThorHeroArtifactPair(lastArtifactPair), std::pair(82, 81));
	EXPECT_FALSE(encodeThorHeroArtifactPair(0, 0));
	EXPECT_FALSE(decodeThorHeroArtifactPair(static_cast<int>(THOR_HERO_MANAGEMENT_ARTIFACT_COUNT
		* THOR_HERO_MANAGEMENT_ARTIFACT_COUNT)));
}

TEST(ThorActionTest, HeroWindowMutationsRequireVisibleLiveSnapshotSlots)
{
	ThorContextRecord context;
	context.revision = 9;
	context.contextId = ThorContextIds::HERO_WINDOW;
	context.windowSubjectId = 12;
	context.enabledActionMask = thorActionMask(ThorAction::HERO_WINDOW_TRANSFER_STACK)
		| thorActionMask(ThorAction::HERO_WINDOW_TRANSFER_ARTIFACT);
	ThorHeroManagement management;
	management.heroId = 12;
	management.locallyControllable = true;
	for(std::size_t index = 0; index < management.armySlots.size(); ++index)
	{
		management.armySlots[index].armyId = 12;
		management.armySlots[index].slot = static_cast<int>(index);
	}
	management.armySlots[0].occupied = true;
	management.armySlots[0].creatureId = 4;
	management.armySlots[0].count = 3;
	management.artifactSlots.resize(THOR_HERO_MEETING_EQUIPPED_ARTIFACT_COUNT + 1);
	for(std::size_t index = 0; index < management.artifactSlots.size(); ++index)
	{
		management.artifactSlots[index].heroId = 12;
		management.artifactSlots[index].position = static_cast<int>(index);
		management.artifactSlots[index].backpack = index >= THOR_HERO_MEETING_EQUIPPED_ARTIFACT_COUNT;
	}
	management.artifactSlots[0].occupied = true;
	management.artifactSlots[0].instanceId = 91;
	management.artifactSlots[0].artifactTypeId = 7;
	management.artifactSlots[0].name = "Artifact";
	context.heroManagement = management;

	ThorActionRequest army{9, ThorAction::HERO_WINDOW_TRANSFER_STACK};
	army.targetId = *encodeThorHeroArmyPair(0, 1);
	EXPECT_EQ(validateThorActionRequest(army, context), ThorActionValidation::VALID);
	army.targetId = *encodeThorHeroArmyPair(0, 2);
	context.heroManagement->armySlots[2].slot = 1;
	EXPECT_EQ(validateThorActionRequest(army, context), ThorActionValidation::INVALID_TARGET);
	context.heroManagement->armySlots[2].slot = 2;
	army.revision = 8;
	EXPECT_EQ(validateThorActionRequest(army, context), ThorActionValidation::STALE_REVISION);

	ThorActionRequest artifact{9, ThorAction::HERO_WINDOW_TRANSFER_ARTIFACT};
	artifact.targetId = *encodeThorHeroArtifactPair(0, 1);
	EXPECT_EQ(validateThorActionRequest(artifact, context), ThorActionValidation::VALID);
	artifact.targetId = *encodeThorHeroArtifactPair(0, 19);
	EXPECT_EQ(validateThorActionRequest(artifact, context), ThorActionValidation::VALID);
	artifact.targetId = *encodeThorHeroArtifactPair(0, 20);
	EXPECT_EQ(validateThorActionRequest(artifact, context), ThorActionValidation::INVALID_TARGET);
	artifact.targetId = *encodeThorHeroArtifactPair(0, 1);
	context.heroManagement->artifactSlots[1].locked = true;
	EXPECT_EQ(validateThorActionRequest(artifact, context), ThorActionValidation::INVALID_TARGET);
}

TEST(ThorActionTest, LobbyStartRequiresMatchingMapAndNativeAvailability)
{
	EXPECT_FALSE(thorLobbyStartActionAvailable(false, true, true));
	EXPECT_FALSE(thorLobbyStartActionAvailable(true, false, true));
	EXPECT_FALSE(thorLobbyStartActionAvailable(true, true, false));
	EXPECT_TRUE(thorLobbyStartActionAvailable(true, true, true));
}

TEST(ThorActionTest, HapticAcceptanceRequiresValidSuccessfullyExecutedSemanticAction)
{
	ThorActionRequest request;
	request.revision = 42;
	request.action = ThorAction::BATTLE_WAIT;
	const auto accepted = thorActionAcceptance(request, ThorActionValidation::VALID, true);
	ASSERT_TRUE(accepted);
	EXPECT_EQ(accepted->revision, 42);
	EXPECT_EQ(accepted->action, ThorAction::BATTLE_WAIT);

	EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::STALE_REVISION, true));
	EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::UNAVAILABLE, true));
	EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::VALID, false));
	request.action = ThorAction::NEXT_HERO;
	EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::VALID, true));
	request.action = ThorAction::SELECT_HERO;
	EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::VALID, true));
	request.action = ThorAction::SELECT_TOWN;
	EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::VALID, true));
	request.action = ThorAction::LOBBY_PREVIOUS_SCENARIO;
	EXPECT_FALSE(isThorActionHapticEligible(request.action));
	EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::VALID, true));
	request.action = ThorAction::LOBBY_NEXT_SCENARIO;
	EXPECT_FALSE(isThorActionHapticEligible(request.action));
	EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::VALID, true));
	for(int id = 31; id <= 35; ++id)
	{
		request.action = static_cast<ThorAction>(id);
		EXPECT_FALSE(isThorActionHapticEligible(request.action));
		EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::VALID, true));
	}
	request.action = ThorAction::OPEN_QUEST_LOG;
	EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::VALID, true));
	request.action = ThorAction::RESERVED_22;
	EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::VALID, true));
	EXPECT_FALSE(isThorActionHapticDeferredUntilServerResult(request.action));
	EXPECT_TRUE(isThorActionHapticDeferredUntilServerResult(ThorAction::HERO_MEETING_SWAP_ARTIFACTS));
	EXPECT_TRUE(isThorActionHapticDeferredUntilServerResult(ThorAction::HERO_MEETING_TRANSFER_ARTIFACT));
	EXPECT_FALSE(isThorActionHapticDeferredUntilServerResult(ThorAction::BATTLE_WAIT));
	EXPECT_TRUE(isThorActionArtifactMutation(ThorAction::HERO_MEETING_TRANSFER_ARTIFACT));
	EXPECT_TRUE(isThorActionArtifactMutation(ThorAction::HERO_MEETING_ARTIFACTS_LEFT_TO_RIGHT));
	EXPECT_FALSE(isThorActionArtifactMutation(ThorAction::HERO_MEETING_SPLIT_STACK));
	request.revision = 0;
	EXPECT_FALSE(thorActionAcceptance(request, ThorActionValidation::VALID, true));
}

TEST(ThorActionTest, HeroMeetingPairEncodingCoversEveryCrossArmySlotPair)
{
	for(int source = 0; source < static_cast<int>(THOR_HERO_MEETING_ARMY_SIZE * 2); ++source)
	{
		for(int destination = 0; destination < static_cast<int>(THOR_HERO_MEETING_ARMY_SIZE * 2); ++destination)
		{
			const auto encoded = encodeThorHeroMeetingTransferPair(source, destination);
			if(source / 7 == destination / 7)
			{
				EXPECT_FALSE(encoded.has_value());
				continue;
			}
			ASSERT_TRUE(encoded.has_value());
			EXPECT_EQ(*encoded, source * 14 + destination);
			const auto decoded = decodeThorHeroMeetingTransferPair(*encoded);
			ASSERT_TRUE(decoded.has_value());
			const ThorHeroMeetingTransferPair expected{source, destination, source < 7, source % 7,
				destination < 7, destination % 7};
			EXPECT_EQ(*decoded, expected);
		}
	}
}

TEST(ThorActionTest, HeroMeetingPairEncodingRejectsMalformedAndOverflowValues)
{
	EXPECT_FALSE(encodeThorHeroMeetingTransferPair(-1, 7));
	EXPECT_FALSE(encodeThorHeroMeetingTransferPair(14, 0));
	EXPECT_FALSE(encodeThorHeroMeetingTransferPair(3, 3));
	EXPECT_FALSE(encodeThorHeroMeetingTransferPair(0, 6));
	EXPECT_FALSE(encodeThorHeroMeetingTransferPair(7, 7));
	EXPECT_TRUE(encodeThorHeroMeetingTransferPair(0, 7));
	EXPECT_FALSE(decodeThorHeroMeetingTransferPair(-1));
	EXPECT_FALSE(decodeThorHeroMeetingTransferPair(196));
	EXPECT_FALSE(decodeThorHeroMeetingTransferPair(std::numeric_limits<int>::max()));
	EXPECT_FALSE(decodeThorHeroMeetingTransferPair(3 * 14 + 3));
	EXPECT_FALSE(decodeThorHeroMeetingTransferPair(3 * 14 + 4));
}

TEST(ThorActionTest, HeroMeetingMoveAllAvailabilityRequiresARealStackChange)
{
	ThorHeroMeetingArmies armies;
	for(std::size_t index = 0; index < THOR_HERO_MEETING_ARMY_SIZE; ++index)
	{
		armies.leftSlots[index] = {1, static_cast<int>(index), false, -1, {}, 0};
		armies.rightSlots[index] = {2, static_cast<int>(index), false, -1, {}, 0};
	}
	EXPECT_FALSE(canThorHeroMeetingMoveArmy(armies, true));
	EXPECT_FALSE(canThorHeroMeetingMoveArmy(armies, false));

	armies.rightSlots[0] = {2, 0, true, 3, "Pikemen", 1};
	EXPECT_FALSE(canThorHeroMeetingMoveArmy(armies, false)); // The source hero must keep its final unit.
	armies.rightSlots[0].count = 2;
	EXPECT_TRUE(canThorHeroMeetingMoveArmy(armies, false));

	for(std::size_t index = 0; index < THOR_HERO_MEETING_ARMY_SIZE; ++index)
		armies.leftSlots[index] = {1, static_cast<int>(index), true, static_cast<int>(index + 10), "Other", 2};
	EXPECT_FALSE(canThorHeroMeetingMoveArmy(armies, false)); // No free destination or matching creature.
	armies.leftSlots[6].creatureId = 3;
	EXPECT_TRUE(canThorHeroMeetingMoveArmy(armies, false)); // A full destination can still merge.
	armies.rightSlots[0].count = 1;
	EXPECT_FALSE(canThorHeroMeetingMoveArmy(armies, false));
	armies.rightSlots[1] = {2, 1, true, 4, "Archers", 1};
	EXPECT_TRUE(canThorHeroMeetingMoveArmy(armies, false)); // The other stack can remain while Pikemen move.
}

TEST(ThorActionTest, AllowsOnlySliceTwelveAdventureActions)
{
	EXPECT_FALSE(isThorActionAllowedInAdventureMap(ThorAction::NONE));
	EXPECT_TRUE(isThorActionAllowedInAdventureMap(ThorAction::OPEN_KINGDOM_OVERVIEW));
	EXPECT_TRUE(isThorActionAllowedInAdventureMap(ThorAction::OPEN_QUEST_LOG));
	EXPECT_TRUE(isThorActionAllowedInAdventureMap(ThorAction::OPEN_PUZZLE_MAP));
	EXPECT_TRUE(isThorActionAllowedInAdventureMap(ThorAction::OPEN_SAVE_GAME));
	EXPECT_TRUE(isThorActionAllowedInAdventureMap(ThorAction::NEXT_HERO));
	EXPECT_TRUE(isThorActionAllowedInAdventureMap(ThorAction::MOVE_HERO));
	EXPECT_TRUE(isThorActionAllowedInAdventureMap(ThorAction::TOGGLE_HERO_SLEEP));
	EXPECT_TRUE(isThorActionAllowedInAdventureMap(ThorAction::END_TURN));
	EXPECT_TRUE(isThorActionAllowedInAdventureMap(ThorAction::SELECT_HERO));
	EXPECT_TRUE(isThorActionAllowedInAdventureMap(ThorAction::SELECT_TOWN));
	EXPECT_FALSE(isThorActionAllowedInAdventureMap(static_cast<ThorAction>(99)));
}

TEST(ThorActionTest, AllowsOnlyActionsForTheirExactContext)
{
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::OPEN_SAVE_GAME, ThorContextIds::ADVENTURE_MAP));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::BATTLE_WAIT, ThorContextIds::ADVENTURE_MAP));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::BATTLE_WAIT, ThorContextIds::BATTLE));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::BATTLE_DEFEND, ThorContextIds::BATTLE));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::BATTLE_TACTICS_NEXT, ThorContextIds::BATTLE));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::BATTLE_TACTICS_NEXT, ThorContextIds::BATTLE_TACTICS));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::BATTLE_TACTICS_END, ThorContextIds::BATTLE_TACTICS));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::BATTLE_WAIT, ThorContextIds::BATTLE_RESULT));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::BATTLE_DEFEND, ThorContextIds::HERO_WINDOW));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::HERO_MEETING_MOVE_STACK, ThorContextIds::HERO_MEETING));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::HERO_MEETING_TRANSFER_STACK, ThorContextIds::HERO_MEETING));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::HERO_MEETING_SPLIT_STACK, ThorContextIds::HERO_MEETING));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::RESERVED_22, ThorContextIds::HERO_MEETING));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::LOBBY_PREVIOUS_SCENARIO, ThorContextIds::LOBBY_NEW_GAME_SCENARIO));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::LOBBY_NEXT_SCENARIO, ThorContextIds::LOBBY_NEW_GAME_SCENARIO));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::LOBBY_PREVIOUS_SCENARIO, ThorContextIds::LOBBY_LOAD_GAME_SCENARIO));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::LOBBY_NEXT_SCENARIO, ThorContextIds::LOBBY_LOAD_GAME_SCENARIO));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::LOBBY_START_GAME, ThorContextIds::LOBBY_LOAD_GAME_SCENARIO));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::LOBBY_BACK, ThorContextIds::LOBBY_LOAD_GAME_SCENARIO));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::LOBBY_SET_DIFFICULTY, ThorContextIds::LOBBY_LOAD_GAME_SCENARIO));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::LOBBY_PREVIOUS_SCENARIO, ThorContextIds::LOBBY_NEW_GAME_OPTIONS));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::LOBBY_NEXT_SCENARIO, ThorContextIds::ADVENTURE_MAP));
	for(const auto action : {ThorAction::HERO_MEETING_ARTIFACTS_LEFT_TO_RIGHT,
		ThorAction::HERO_MEETING_ARTIFACTS_RIGHT_TO_LEFT, ThorAction::HERO_MEETING_SWAP_ARTIFACTS})
	{
		EXPECT_TRUE(isThorActionAllowedInContext(action, ThorContextIds::HERO_MEETING));
		EXPECT_FALSE(isThorActionAllowedInContext(action, ThorContextIds::ADVENTURE_MAP));
	}
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::HERO_MEETING_SPLIT_STACK, ThorContextIds::ADVENTURE_MAP));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::HERO_MEETING_TRANSFER_STACK, ThorContextIds::ADVENTURE_MAP));
}

TEST(ThorActionTest, GameplayActionsUseExplicitMasks)
{
	for(int id = 1; id <= 25; ++id)
	{
		if(id == 22) continue;
		const auto action = thorActionFromId(id);
		ASSERT_TRUE(action);
		EXPECT_EQ(thorActionMask(*action), std::uint64_t{1} << (id - 1));
	}
	EXPECT_EQ(thorActionMask(ThorAction::NEXT_HERO), 16);
	EXPECT_EQ(thorActionMask(ThorAction::MOVE_HERO), 32);
	EXPECT_EQ(thorActionMask(ThorAction::TOGGLE_HERO_SLEEP), 64);
	EXPECT_EQ(thorActionMask(ThorAction::END_TURN), 128);
	EXPECT_EQ(thorActionMask(ThorAction::BATTLE_WAIT), 256);
	EXPECT_EQ(thorActionMask(ThorAction::BATTLE_DEFEND), 512);
	EXPECT_EQ(thorActionMask(ThorAction::BATTLE_TACTICS_NEXT), 1024);
	EXPECT_EQ(thorActionMask(ThorAction::BATTLE_TACTICS_END), 2048);
	EXPECT_EQ(thorActionMask(ThorAction::SELECT_HERO), 4096);
	EXPECT_EQ(thorActionMask(ThorAction::SELECT_TOWN), 8192);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_MEETING_MOVE_STACK), 16384);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_MEETING_TRANSFER_STACK), 32768);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_MEETING_ARMY_LEFT_TO_RIGHT), 65536);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_MEETING_ARMY_RIGHT_TO_LEFT), 131072);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_MEETING_SWAP_ARMIES), 262144);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_MEETING_SPLIT_STACK), 524288);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_MEETING_TRANSFER_ARTIFACT), 1048576);
	EXPECT_EQ(thorActionMask(ThorAction::RESERVED_22), 0);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_MEETING_ARTIFACTS_LEFT_TO_RIGHT), 4194304);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_MEETING_ARTIFACTS_RIGHT_TO_LEFT), 8388608);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_MEETING_SWAP_ARTIFACTS), 16777216);
	EXPECT_EQ(thorActionMask(ThorAction::LOBBY_SET_DIFFICULTY), std::uint64_t{1} << 25);
	EXPECT_EQ(thorActionMask(ThorAction::LOBBY_START_GAME), std::uint64_t{1} << 26);
	EXPECT_EQ(thorActionMask(ThorAction::LOBBY_BACK), std::uint64_t{1} << 27);
	EXPECT_EQ(thorActionMask(ThorAction::LOBBY_PREVIOUS_SCENARIO), std::uint64_t{1} << 28);
	EXPECT_EQ(thorActionMask(ThorAction::LOBBY_NEXT_SCENARIO), std::uint64_t{1} << 29);
	EXPECT_EQ(thorActionMask(static_cast<ThorAction>(64)), std::uint64_t{1} << 63);
	EXPECT_EQ(thorActionMask(static_cast<ThorAction>(65)), 0);
	for(int id = 31; id <= 35; ++id)
		EXPECT_EQ(thorActionMask(static_cast<ThorAction>(id)), std::uint64_t{1} << (id - 1));
	for(int id = 36; id <= 42; ++id)
		EXPECT_EQ(thorActionMask(static_cast<ThorAction>(id)), std::uint64_t{1} << (id - 1));
	for(int id = 43; id <= 49; ++id)
		EXPECT_EQ(thorActionMask(static_cast<ThorAction>(id)), std::uint64_t{1} << (id - 1));
	for(int id = 50; id <= 59; ++id)
		EXPECT_EQ(thorActionMask(static_cast<ThorAction>(id)), std::uint64_t{1} << (id - 1));
	EXPECT_EQ(thorActionMask(ThorAction::TOWN_OPEN_SERVICE), std::uint64_t{1} << 52);
	EXPECT_EQ(thorActionMask(ThorAction::TOWN_HALL_BUILD), std::uint64_t{1} << 53);
	EXPECT_EQ(thorActionMask(ThorAction::ADVENTURE_CENTER_VIEW), std::uint64_t{1} << 57);
	EXPECT_EQ(thorActionMask(ThorAction::ADVENTURE_SET_MAP_LEVEL), std::uint64_t{1} << 58);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_WINDOW_TRANSFER_STACK), std::uint64_t{1} << 59);
	EXPECT_EQ(thorActionMask(ThorAction::HERO_WINDOW_TRANSFER_ARTIFACT), std::uint64_t{1} << 60);
	EXPECT_EQ(thorActionMask(ThorAction::TOWN_WINDOW_TRANSFER_STACK), std::uint64_t{1} << 61);
	EXPECT_EQ(THOR_MAX_ACTION_ID, 64);
}

TEST(ThorActionTest, TownHallBuildUsesOneExactContextActionAndPublishedBuildableTarget)
{
	ThorContextRecord context;
	context.revision = 81;
	context.contextId = ThorContextIds::TOWN_HALL;
	context.actionSubjectId = 42;
	context.enabledActionMask = thorActionMask(ThorAction::TOWN_HALL_BUILD)
		| thorActionMask(ThorAction::WINDOW_CLOSE);
	context.browserEntries = {{70001, "Mod building", true, false, false},
		{2, "Built hall", false, false, true}, {3, "Unavailable", false, false, false}};
	context.browserNativeKeys = {"70001", "2", "3"};
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::TOWN_HALL_BUILD, ThorContextIds::TOWN_HALL));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::TOWN_HALL_BUILD, ThorContextIds::TOWN_WINDOW));
	EXPECT_EQ(validateThorActionRequest({81, ThorAction::TOWN_HALL_BUILD, 70001}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({80, ThorAction::TOWN_HALL_BUILD, 70001}, context), ThorActionValidation::STALE_REVISION);
	EXPECT_EQ(validateThorActionRequest({81, ThorAction::TOWN_HALL_BUILD, 2}, context), ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorActionRequest({81, ThorAction::TOWN_HALL_BUILD, 3}, context), ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorActionRequest({81, ThorAction::TOWN_HALL_BUILD, 4}, context), ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorActionRequest({81, ThorAction::TOWN_HALL_BUILD, 70001, 1}, context), ThorActionValidation::INVALID_TARGET);
	context.contextId = ThorContextIds::TOWN_WINDOW;
	EXPECT_EQ(validateThorActionRequest({81, ThorAction::TOWN_HALL_BUILD, 70001}, context), ThorActionValidation::WRONG_CONTEXT);
	EXPECT_EQ(validateThorActionRequest({81, ThorAction::WINDOW_CLOSE}, context), ThorActionValidation::VALID);
	EXPECT_FALSE(isThorActionHapticEligible(ThorAction::TOWN_HALL_BUILD));
}

TEST(ThorActionTest, TownServiceUsesOneContextQualifiedActionAndPublishedTargets)
{
	ThorContextRecord context;
	context.revision = 71;
	context.contextId = ThorContextIds::TOWN_WINDOW;
	context.enabledActionMask = thorActionMask(ThorAction::TOWN_OPEN_SERVICE);
	context.browserEntries = {
		{static_cast<int>(ThorTownService::HALL), "", true, false, false},
		{static_cast<int>(ThorTownService::RECRUIT), "", false, false, false},
		{static_cast<int>(ThorTownService::TAVERN), "", true, false, false}
	};
	EXPECT_EQ(validateThorActionRequest({71, ThorAction::TOWN_OPEN_SERVICE,
		static_cast<int>(ThorTownService::HALL)}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({71, ThorAction::TOWN_OPEN_SERVICE,
		static_cast<int>(ThorTownService::RECRUIT)}, context), ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorActionRequest({71, ThorAction::TOWN_OPEN_SERVICE, 5}, context),
		ThorActionValidation::INVALID_TARGET);
	context.contextId = ThorContextIds::HERO_WINDOW;
	EXPECT_EQ(validateThorActionRequest({71, ThorAction::TOWN_OPEN_SERVICE,
		static_cast<int>(ThorTownService::HALL)}, context), ThorActionValidation::WRONG_CONTEXT);
	EXPECT_EQ(thorTownServiceFromTarget(0), ThorTownService::HALL);
	EXPECT_EQ(thorTownServiceFromTarget(4), ThorTownService::MARKETPLACE);
	EXPECT_FALSE(thorTownServiceFromTarget(-1));
	EXPECT_EQ(thorTownServiceFromTarget(5), ThorTownService::BLACKSMITH);
	EXPECT_EQ(thorTownServiceFromTarget(6), ThorTownService::SHIPYARD);
	EXPECT_FALSE(thorTownServiceFromTarget(7));
	EXPECT_FALSE(isThorActionHapticEligible(ThorAction::TOWN_OPEN_SERVICE));
}

TEST(ThorActionTest, WindowNavigationIsContextQualifiedRevisionBoundAndTargetless)
{
	ThorContextRecord context;
	context.revision = 70;
	context.contextId = ThorContextIds::HERO_WINDOW;
	context.windowSubjectId = 12;
	context.enabledActionMask = thorActionMask(ThorAction::WINDOW_NEXT) | thorActionMask(ThorAction::WINDOW_CLOSE);
	EXPECT_EQ(validateThorActionRequest({70, ThorAction::WINDOW_NEXT}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({70, ThorAction::WINDOW_PREVIOUS}, context), ThorActionValidation::UNAVAILABLE);
	EXPECT_EQ(validateThorActionRequest({69, ThorAction::WINDOW_CLOSE}, context), ThorActionValidation::STALE_REVISION);
	EXPECT_EQ(validateThorActionRequest({70, ThorAction::WINDOW_NEXT, 12}, context), ThorActionValidation::INVALID_TARGET);
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	EXPECT_EQ(validateThorActionRequest({70, ThorAction::WINDOW_CLOSE}, context), ThorActionValidation::WRONG_CONTEXT);
	context.contextId = ThorContextIds::TOWN_WINDOW;
	EXPECT_EQ(validateThorActionRequest({70, ThorAction::WINDOW_CLOSE}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({70, ThorAction::WINDOW_NEXT}, context), ThorActionValidation::VALID);
	EXPECT_FALSE(isThorActionHapticEligible(ThorAction::WINDOW_CLOSE));
	EXPECT_TRUE(thorWindowOwnerMatches(context, ThorContextIds::TOWN_WINDOW, 12, true, true));
	EXPECT_FALSE(thorWindowOwnerMatches(context, ThorContextIds::TOWN_WINDOW, 12, false, true));
	EXPECT_FALSE(thorWindowOwnerMatches(context, ThorContextIds::TOWN_WINDOW, 12, true, false));
	EXPECT_FALSE(thorWindowOwnerMatches(context, ThorContextIds::TOWN_WINDOW, 13, true, true));
	EXPECT_FALSE(thorWindowOwnerMatches(context, ThorContextIds::HERO_WINDOW, 12, true, true));
}

TEST(ThorActionTest, HeroWindowNavigationConvertsOneBasedSerialToVisibleZeroBasedIndex)
{
	EXPECT_FALSE(thorHeroWindowAdjacentIndex(1, 2, ThorAction::WINDOW_PREVIOUS));
	EXPECT_EQ(thorHeroWindowAdjacentIndex(1, 2, ThorAction::WINDOW_NEXT), 1);
	EXPECT_EQ(thorHeroWindowAdjacentIndex(2, 2, ThorAction::WINDOW_PREVIOUS), 0);
	EXPECT_FALSE(thorHeroWindowAdjacentIndex(2, 2, ThorAction::WINDOW_NEXT));
	EXPECT_FALSE(thorHeroWindowAdjacentIndex(1, 1, ThorAction::WINDOW_NEXT));
	EXPECT_FALSE(thorHeroWindowAdjacentIndex(0, 2, ThorAction::WINDOW_NEXT));
	EXPECT_FALSE(thorHeroWindowAdjacentIndex(3, 2, ThorAction::WINDOW_PREVIOUS));
	EXPECT_FALSE(thorHeroWindowAdjacentIndex(1, 2, ThorAction::WINDOW_CLOSE));
	EXPECT_EQ(thorHeroWindowAdjacentIndex(8, 8, ThorAction::WINDOW_PREVIOUS), 6);
	EXPECT_FALSE(thorHeroWindowAdjacentIndex(8, 8, ThorAction::WINDOW_NEXT));
}

TEST(ThorActionTest, MainMenuChoicesRequireExactContextSlotAndBuiltInCommand)
{
	using namespace ThorContextIds;
	const std::array<std::string, 5> contexts{MAIN_MENU, MAIN_MENU_NEW_GAME,
		MAIN_MENU_LOAD_GAME, MAIN_MENU_CAMPAIGN, MAIN_MENU_CREDITS};
	const std::array<std::array<std::string_view, 5>, 5> commands{{
		{{"to new", "to load", "highscores", "to credits", "exit"}},
		{{"start single", "start multi", "to campaign", "start tutorial", "to main"}},
		{{"load single", "load multi", "load campaign", "load tutorial", "to main"}},
		{{"campaigns sod", "campaigns roe", "campaigns ab", "start campaign", "to new"}},
		{{"credits back", "", "", "", ""}}
	}};
	for(std::size_t contextIndex = 0; contextIndex < contexts.size(); ++contextIndex)
	{
		for(int choiceIndex = 0; choiceIndex < 5; ++choiceIndex)
		{
			const auto action = static_cast<ThorAction>(31 + choiceIndex);
			const auto choice = thorMainMenuChoice(contexts[contextIndex], action);
			if(contextIndex == 4 && choiceIndex != 0)
			{
				EXPECT_FALSE(choice);
				continue;
			}
			ASSERT_TRUE(choice);
			EXPECT_EQ(choice->index, contextIndex == 4 ? 0 : choiceIndex);
			EXPECT_EQ(choice->command, commands[contextIndex][choiceIndex]);
			EXPECT_TRUE(thorMainMenuChoiceMatches(*choice, choice->index, choice->command));
			EXPECT_FALSE(thorMainMenuChoiceMatches(*choice, choice->index + 1, choice->command));
			EXPECT_FALSE(thorMainMenuChoiceMatches(*choice, choice->index, "wiki"));
			EXPECT_TRUE(isThorActionAllowedInContext(action, contexts[contextIndex]));
		}
	}
	EXPECT_FALSE(thorMainMenuChoice(UNKNOWN, ThorAction::MAIN_MENU_CHOICE_1));
	EXPECT_FALSE(thorMainMenuChoice(MAIN_MENU, ThorAction::LOBBY_BACK));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::MAIN_MENU_CHOICE_1, UNKNOWN));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::MAIN_MENU_CHOICE_5, MAIN_MENU_CREDITS));
	const auto campaignChoice = thorMainMenuChoice(MAIN_MENU_CAMPAIGN, ThorAction::MAIN_MENU_CHOICE_2);
	ASSERT_TRUE(campaignChoice);
	const std::array<ThorMainMenuButtonState, 4> surviving{{
		{0, "campaigns sod", true}, {2, "campaigns ab", true},
		{3, "start campaign", true}, {4, "to new", true}
	}};
	EXPECT_FALSE(thorMainMenuChoiceAvailable(*campaignChoice, surviving)); // Missing campaign file removed the native button.
	const std::array<ThorMainMenuButtonState, 1> reordered{{{2, "campaigns roe", true}}};
	EXPECT_FALSE(thorMainMenuChoiceAvailable(*campaignChoice, reordered));
	const std::array<ThorMainMenuButtonState, 1> changed{{{1, "wiki", true}}};
	EXPECT_FALSE(thorMainMenuChoiceAvailable(*campaignChoice, changed));
	const std::array<ThorMainMenuButtonState, 1> blocked{{{1, "campaigns roe", false}}};
	EXPECT_FALSE(thorMainMenuChoiceAvailable(*campaignChoice, blocked));
	const std::array<ThorMainMenuButtonState, 1> available{{{1, "campaigns roe", true}}};
	EXPECT_TRUE(thorMainMenuChoiceAvailable(*campaignChoice, available));
	ThorContextRecord context;
	context.contextId = MAIN_MENU;
	context.revision = 7;
	context.enabledActionMask = thorActionMask(ThorAction::MAIN_MENU_CHOICE_1);
	ThorActionRequest request;
	request.action = ThorAction::MAIN_MENU_CHOICE_1;
	request.revision = 7;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	request.revision = 6;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	request.revision = 7;
	request.targetId = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.targetId = -1;
	context.contextId = MAIN_MENU_NEW_GAME;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	context.enabledActionMask = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
}

TEST(ThorActionTest, MultiplayerAndHighScoreMenusUseContextQualifiedExistingActions)
{
	const auto multiNew = ThorContextIds::MULTI_MODE_NEW_GAME;
	const auto multiLoad = ThorContextIds::MULTI_MODE_LOAD_GAME;
	for(const auto & context : {multiNew, multiLoad})
	{
		for(int index = 0; index < 5; ++index)
		{
			const auto action = static_cast<ThorAction>(static_cast<int>(ThorAction::MAIN_MENU_CHOICE_1) + index);
			const auto choice = thorMainMenuChoice(context, action);
			ASSERT_TRUE(choice);
			EXPECT_EQ(choice->index, static_cast<std::size_t>(index));
			EXPECT_TRUE(isThorActionAllowedInContext(action, context));
		}
	}
	EXPECT_EQ(thorMainMenuChoice(multiNew, ThorAction::MAIN_MENU_CHOICE_1)->command, "multi hotseat");
	EXPECT_EQ(thorMainMenuChoice(multiLoad, ThorAction::MAIN_MENU_CHOICE_5)->command, "multi cancel");
	EXPECT_FALSE(thorMainMenuChoice(ThorContextIds::MAIN_MENU, ThorAction::WINDOW_CLOSE));

	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_PREVIOUS, ThorContextIds::HIGH_SCORES));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_NEXT, ThorContextIds::HIGH_SCORES));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_CONFIRM, ThorContextIds::HIGH_SCORES));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_CLOSE, ThorContextIds::HIGH_SCORES));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::WINDOW_CONFIRM, ThorContextIds::MAIN_MENU));
	for(const auto & context : {ThorContextIds::MENU_QUIT_CONFIRMATION, ThorContextIds::HIGH_SCORE_RESET_CONFIRMATION})
	{
		EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_CONFIRM, context));
		EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_CLOSE, context));
		EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::WINDOW_PREVIOUS, context));
	}
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_CLOSE, ThorContextIds::TUTORIAL_MISSING_DIALOG));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::WINDOW_CONFIRM, ThorContextIds::TUTORIAL_MISSING_DIALOG));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::WINDOW_CLOSE, ThorContextIds::UNKNOWN));
}

TEST(ThorActionTest, HighScoreAndMenuModalRequestsRequireCurrentContextAndAvailability)
{
	ThorContextRecord context;
	context.revision = 91;
	context.contextId = ThorContextIds::HIGH_SCORES;
	context.enabledActionMask = thorActionMask(ThorAction::WINDOW_PREVIOUS)
		| thorActionMask(ThorAction::WINDOW_NEXT) | thorActionMask(ThorAction::WINDOW_CONFIRM)
		| thorActionMask(ThorAction::WINDOW_CLOSE);
	EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_PREVIOUS}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_NEXT}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_CONFIRM}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_CLOSE}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({90, ThorAction::WINDOW_CLOSE}, context), ThorActionValidation::STALE_REVISION);
	ThorContextRecord unknown;
	unknown.revision = 91;
	EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_CLOSE}, unknown), ThorActionValidation::WRONG_CONTEXT);

	for(const auto contextId : {ThorContextIds::MENU_QUIT_CONFIRMATION, ThorContextIds::HIGH_SCORE_RESET_CONFIRMATION})
	{
		context.contextId = contextId;
		context.enabledActionMask = thorActionMask(ThorAction::WINDOW_CONFIRM) | thorActionMask(ThorAction::WINDOW_CLOSE);
		EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_CONFIRM}, context), ThorActionValidation::VALID);
		EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_CLOSE}, context), ThorActionValidation::VALID);
		EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_PREVIOUS}, context), ThorActionValidation::WRONG_CONTEXT);
		context.enabledActionMask &= ~thorActionMask(ThorAction::WINDOW_CONFIRM);
		EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_CONFIRM}, context), ThorActionValidation::UNAVAILABLE);
	}

	context.contextId = ThorContextIds::TUTORIAL_MISSING_DIALOG;
	context.enabledActionMask = thorActionMask(ThorAction::WINDOW_CLOSE);
	EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_CLOSE}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_CONFIRM}, context), ThorActionValidation::WRONG_CONTEXT);
	context.contextId = ThorContextIds::UNKNOWN;
	EXPECT_EQ(validateThorActionRequest({91, ThorAction::WINDOW_CLOSE}, context), ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorActionTest, MainMenuNavigationTargetsRequireCanonicalUniqueTabs)
{
	const std::array<std::string, 5> builtIn{"main", "new", "load", "campaign", "credits"};
	EXPECT_TRUE(thorMainMenuTabMatches(ThorContextIds::MAIN_MENU, 0, builtIn, 4));
	EXPECT_TRUE(thorMainMenuTabMatches(ThorContextIds::MAIN_MENU_NEW_GAME, 1, builtIn, 4));
	EXPECT_TRUE(thorMainMenuTabMatches(ThorContextIds::MAIN_MENU_LOAD_GAME, 2, builtIn, 4));
	EXPECT_TRUE(thorMainMenuTabMatches(ThorContextIds::MAIN_MENU_CAMPAIGN, 3, builtIn, 4));
	EXPECT_TRUE(thorMainMenuTabMatches(ThorContextIds::MAIN_MENU_CREDITS, 4, builtIn, 4));
	EXPECT_EQ(thorMainMenuNavigationTarget("to credits"), ThorContextIds::MAIN_MENU_CREDITS);
	EXPECT_EQ(thorMainMenuNavigationTarget("exit"), "");
	EXPECT_FALSE(thorMainMenuTabMatches(ThorContextIds::MAIN_MENU_NEW_GAME, 2, builtIn, 4));
	const std::array<std::string, 5> reordered{"main", "load", "new", "campaign", "credits"};
	EXPECT_FALSE(thorMainMenuTabMatches(ThorContextIds::MAIN_MENU_NEW_GAME, 1, reordered, 4));
	const std::array<std::string, 6> duplicateCredits{"main", "new", "load", "campaign", "credits", "credits"};
	EXPECT_FALSE(thorMainMenuTabMatches(ThorContextIds::MAIN_MENU_CREDITS, 5, duplicateCredits, 5));
	const std::array<std::string, 1> missingMain{"credits"};
	EXPECT_FALSE(thorMainMenuTabMatches(ThorContextIds::MAIN_MENU_CREDITS, 0, missingMain, 0));
	const std::array<std::string, 5> renamed{"main", "new", "modded", "campaign", "credits"};
	EXPECT_FALSE(thorMainMenuTabMatches(ThorContextIds::MAIN_MENU_LOAD_GAME, 2, renamed, 4));
}

TEST(ThorActionTest, ScenarioNavigationUsesTheFilteredSortedSelectableOrderAndSkipsFolders)
{
	// These flags represent the current upper SelectionTab::curItems order after filtering and sorting.
	const std::array<std::uint8_t, 6> selectableEntries{0, 1, 0, 1, 1, 0};
	EXPECT_EQ(thorAdjacentScenarioPosition(selectableEntries, 1, ThorAction::LOBBY_NEXT_SCENARIO), 3);
	EXPECT_EQ(thorAdjacentScenarioPosition(selectableEntries, 3, ThorAction::LOBBY_PREVIOUS_SCENARIO), 1);
	EXPECT_EQ(thorAdjacentScenarioPosition(selectableEntries, 3, ThorAction::LOBBY_NEXT_SCENARIO), 4);
	EXPECT_EQ(thorAdjacentScenarioPosition(selectableEntries, 1, ThorAction::LOBBY_PREVIOUS_SCENARIO), std::nullopt);
	EXPECT_EQ(thorAdjacentScenarioPosition(selectableEntries, 4, ThorAction::LOBBY_NEXT_SCENARIO), std::nullopt);
	EXPECT_EQ(thorAdjacentScenarioPosition(selectableEntries, 0, ThorAction::LOBBY_NEXT_SCENARIO), std::nullopt);
	EXPECT_EQ(thorAdjacentScenarioPosition(selectableEntries, 6, ThorAction::LOBBY_PREVIOUS_SCENARIO), std::nullopt);
	EXPECT_EQ(thorAdjacentScenarioPosition(selectableEntries, 1, ThorAction::LOBBY_BACK), std::nullopt);
	EXPECT_EQ(thorAdjacentScenarioPosition(selectableEntries, 1, ThorAction::CAMPAIGN_NEXT_SCENARIO), 3);
	EXPECT_EQ(thorAdjacentScenarioPosition(selectableEntries, 3, ThorAction::CAMPAIGN_PREVIOUS_SCENARIO), 1);
}

TEST(ThorActionTest, SaveBrowserKeepsNativeOrderAndFiveRowPageBoundaries)
{
	const std::array<std::uint8_t, 13> entries{0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 1, 1};
	const auto positions = thorSelectableBrowserPositions(entries);
	ASSERT_EQ(positions.size(), 10);
	EXPECT_EQ((std::vector<std::size_t>(positions.begin(), positions.begin() + THOR_SAVE_BROWSER_PAGE_SIZE)),
		(std::vector<std::size_t>{1, 2, 4, 5, 6}));
	EXPECT_EQ((std::vector<std::size_t>(positions.begin() + THOR_SAVE_BROWSER_PAGE_SIZE, positions.end())),
		(std::vector<std::size_t>{7, 9, 10, 11, 12}));
	const std::array<std::uint8_t, 8> incomplete{0, 1, 1, 0, 1, 1, 1, 1};
	EXPECT_EQ(thorSelectableBrowserPositions(incomplete).size(), 6);
	std::vector<std::uint8_t> oversized(10001, 1);
	EXPECT_TRUE(thorSelectableBrowserPositions(oversized).empty());
}

TEST(ThorActionTest, LobbyActionsAreScopedAndValidateDifficultyTargets)
{
	ThorContextRecord context;
	context.revision = 17;
	context.contextId = ThorContextIds::LOBBY_NEW_GAME_SCENARIO;
	context.enabledActionMask = thorActionMask(ThorAction::LOBBY_SET_DIFFICULTY)
		| thorActionMask(ThorAction::LOBBY_START_GAME) | thorActionMask(ThorAction::LOBBY_BACK)
		| thorActionMask(ThorAction::LOBBY_PREVIOUS_SCENARIO) | thorActionMask(ThorAction::LOBBY_NEXT_SCENARIO);

	for(int difficulty = 0; difficulty <= 4; ++difficulty)
	{
		ThorActionRequest request{.revision = 17, .action = ThorAction::LOBBY_SET_DIFFICULTY, .targetId = difficulty};
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	}
	for(const int invalid : {-1, 5})
	{
		ThorActionRequest request{.revision = 17, .action = ThorAction::LOBBY_SET_DIFFICULTY, .targetId = invalid};
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	}

	ThorActionRequest stale{.revision = 16, .action = ThorAction::LOBBY_BACK};
	EXPECT_EQ(validateThorActionRequest(stale, context), ThorActionValidation::STALE_REVISION);
	ThorActionRequest unavailable{.revision = 17, .action = ThorAction::LOBBY_START_GAME};
	context.enabledActionMask &= ~thorActionMask(ThorAction::LOBBY_START_GAME);
	EXPECT_EQ(validateThorActionRequest(unavailable, context), ThorActionValidation::UNAVAILABLE);
	context.enabledActionMask |= thorActionMask(ThorAction::LOBBY_START_GAME);
	for(const auto action : {ThorAction::LOBBY_PREVIOUS_SCENARIO, ThorAction::LOBBY_NEXT_SCENARIO})
	{
		ThorActionRequest request{.revision = 17, .action = action};
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
		request.targetId = 0;
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	}

	for(const auto action : {ThorAction::LOBBY_SET_DIFFICULTY, ThorAction::LOBBY_START_GAME,
		ThorAction::LOBBY_BACK, ThorAction::LOBBY_PREVIOUS_SCENARIO, ThorAction::LOBBY_NEXT_SCENARIO})
	{
		EXPECT_TRUE(isThorActionAllowedInContext(action, ThorContextIds::LOBBY_NEW_GAME_SCENARIO));
		EXPECT_FALSE(isThorActionAllowedInContext(action, ThorContextIds::LOBBY_NEW_GAME_OPTIONS));
		EXPECT_FALSE(isThorActionAllowedInContext(action, ThorContextIds::ADVENTURE_MAP));
		EXPECT_FALSE(thorActionAcceptance(ThorActionRequest{.revision = 17, .action = action},
			ThorActionValidation::VALID, true));
	}
}

TEST(ThorActionTest, LobbyExecutionRequiresLiveOwnerTabAuthorityAndStartAvailability)
{
	ThorContextRecord context;
	context.revision = 8;
	context.contextId = ThorContextIds::LOBBY_NEW_GAME_SCENARIO;
	context.enabledActionMask = thorActionMask(ThorAction::LOBBY_SET_DIFFICULTY)
		| thorActionMask(ThorAction::LOBBY_START_GAME) | thorActionMask(ThorAction::LOBBY_BACK)
		| thorActionMask(ThorAction::LOBBY_PREVIOUS_SCENARIO) | thorActionMask(ThorAction::LOBBY_NEXT_SCENARIO);
	ThorActionRequest difficulty{.revision = 8, .action = ThorAction::LOBBY_SET_DIFFICULTY, .targetId = 3};
	EXPECT_EQ(validateThorLobbyActionRequest(difficulty, context, false, true, true, true, true, true),
		ThorActionValidation::WRONG_CONTEXT);
	EXPECT_EQ(validateThorLobbyActionRequest(difficulty, context, true, false, true, true, true, true),
		ThorActionValidation::WRONG_CONTEXT);
	EXPECT_EQ(validateThorLobbyActionRequest(difficulty, context, true, true, false, true, true, true),
		ThorActionValidation::UNAVAILABLE);
	EXPECT_EQ(validateThorLobbyActionRequest(difficulty, context, true, true, true, false, true, true),
		ThorActionValidation::UNAVAILABLE);

	ThorActionRequest start{.revision = 8, .action = ThorAction::LOBBY_START_GAME};
	EXPECT_EQ(validateThorLobbyActionRequest(start, context, true, true, true, true, false, false),
		ThorActionValidation::UNAVAILABLE);
	EXPECT_EQ(validateThorLobbyActionRequest(start, context, true, true, true, false, true, false),
		ThorActionValidation::UNAVAILABLE);
	ThorActionRequest back{.revision = 8, .action = ThorAction::LOBBY_BACK};
	EXPECT_EQ(validateThorLobbyActionRequest(back, context, true, true, false, false, false, false),
		ThorActionValidation::VALID);

	for(const auto action : {ThorAction::LOBBY_PREVIOUS_SCENARIO, ThorAction::LOBBY_NEXT_SCENARIO})
	{
		ThorActionRequest request{.revision = 8, .action = action};
		EXPECT_EQ(validateThorLobbyActionRequest(request, context, true, true, false, true, true, true),
			ThorActionValidation::UNAVAILABLE); // A guest cannot select a scenario.
		EXPECT_EQ(validateThorLobbyActionRequest(request, context, true, true, true, false, true, true),
			ThorActionValidation::UNAVAILABLE); // The currently selected map no longer matches the server map.
		EXPECT_EQ(validateThorLobbyActionRequest(request, context, true, true, true, true, true, false),
			ThorActionValidation::UNAVAILABLE); // No adjacent valid scenario remains.
		EXPECT_EQ(validateThorLobbyActionRequest(request, context, false, true, true, true, true, true),
			ThorActionValidation::WRONG_CONTEXT);
		EXPECT_EQ(validateThorLobbyActionRequest(request, context, true, false, true, true, true, true),
			ThorActionValidation::WRONG_CONTEXT);
	}
}

TEST(ThorActionTest, CampaignActionsAreRevisionBoundAndScopedToBonusSelection)
{
	ThorContextRecord context;
	context.revision = 23;
	context.contextId = ThorContextIds::CAMPAIGN_BONUS_SELECTION;
	for(int id = static_cast<int>(ThorAction::CAMPAIGN_PREVIOUS_SCENARIO);
		id <= static_cast<int>(ThorAction::CAMPAIGN_BACK); ++id)
	{
		const auto action = static_cast<ThorAction>(id);
		context.enabledActionMask |= thorActionMask(action);
		ThorActionRequest request{.revision = 23, .action = action};
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
		request.revision = 22;
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
		request.revision = 23;
		request.targetId = 0;
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	}
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::LOBBY_START_GAME,
		ThorContextIds::CAMPAIGN_BONUS_SELECTION));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::CAMPAIGN_START,
		ThorContextIds::LOBBY_CAMPAIGN_LIST));
}

TEST(ThorActionTest, BrowserActionsRequireCurrentEnabledVisibleIdentityAndExactContext)
{
	ThorContextRecord campaign;
	campaign.revision = 51;
	campaign.contextId = ThorContextIds::CAMPAIGN_BROWSER;
	campaign.browserPage = 1;
	campaign.browserPageCount = 2;
	campaign.browserEntries = {{8, "Complete", true, false, true}, {9, "Locked", false, false, false}};
	campaign.enabledActionMask = thorActionMask(ThorAction::CAMPAIGN_BROWSER_SELECT)
		| thorActionMask(ThorAction::CAMPAIGN_BROWSER_PREVIOUS_PAGE)
		| thorActionMask(ThorAction::CAMPAIGN_BROWSER_BACK);
	EXPECT_EQ(validateThorActionRequest({51, ThorAction::CAMPAIGN_BROWSER_SELECT, 8}, campaign), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({51, ThorAction::CAMPAIGN_BROWSER_SELECT, 9}, campaign), ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorActionRequest({51, ThorAction::CAMPAIGN_BROWSER_SELECT, 10}, campaign), ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorActionRequest({50, ThorAction::CAMPAIGN_BROWSER_SELECT, 8}, campaign), ThorActionValidation::STALE_REVISION);
	EXPECT_EQ(validateThorActionRequest({51, ThorAction::CAMPAIGN_BROWSER_NEXT_PAGE}, campaign), ThorActionValidation::UNAVAILABLE);
	EXPECT_EQ(validateThorActionRequest({51, ThorAction::CAMPAIGN_BROWSER_BACK}, campaign), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({51, ThorAction::CAMPAIGN_START}, campaign), ThorActionValidation::WRONG_CONTEXT);

	ThorContextRecord load = campaign;
	load.contextId = ThorContextIds::LOBBY_LOAD_GAME_SCENARIO;
	load.browserEntries = {{2, "Save A", true, true, false}};
	load.enabledActionMask = thorActionMask(ThorAction::LOAD_BROWSER_SELECT)
		| thorActionMask(ThorAction::LOAD_BROWSER_NEXT_PAGE) | thorActionMask(ThorAction::LOBBY_BACK);
	EXPECT_EQ(validateThorActionRequest({51, ThorAction::LOAD_BROWSER_SELECT, 2}, load), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({51, ThorAction::CAMPAIGN_BROWSER_SELECT, 2}, load), ThorActionValidation::WRONG_CONTEXT);
	EXPECT_EQ(validateThorLobbyActionRequest({51, ThorAction::LOAD_BROWSER_SELECT, 2}, load,
		false, true, true, true, true, true), ThorActionValidation::WRONG_CONTEXT);
	EXPECT_EQ(validateThorActionRequest({51, ThorAction::LOAD_BROWSER_NEXT_PAGE}, load), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({51, ThorAction::LOBBY_BACK}, load), ThorActionValidation::VALID);
}

TEST(ThorActionTest, HeroMeetingExactSplitValidatesEveryDetailedField)
{
	ThorContextRecord context;
	context.revision = 22;
	context.contextId = ThorContextIds::HERO_MEETING;
	context.enabledActionMask = thorActionMask(ThorAction::HERO_MEETING_SPLIT_STACK);
	ThorHeroMeetingArmies armies;
	armies.leftArmyId = armies.leftHeroId = 10;
	armies.rightArmyId = armies.rightHeroId = 20;
	armies.locallyControllable = true;
	for(int slot = 0; slot < 7; ++slot)
	{
		armies.leftSlots[slot] = {10, slot, false, -1, {}, 0};
		armies.rightSlots[slot] = {20, slot, false, -1, {}, 0};
	}
	armies.leftSlots[0] = {10, 0, true, 3, "Pikemen", 12};
	armies.leftSlots[2] = {10, 2, true, 3, "Pikemen", 4};
	armies.rightSlots[1] = {20, 1, true, 3, "Pikemen", 5};
	armies.rightSlots[2] = {20, 2, true, 4, "Archers", 5};
	context.heroMeetingArmies = armies;
	ThorActionRequest request{22, ThorAction::HERO_MEETING_SPLIT_STACK, -1, 10, 0, 20, 0, 1};
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID); // Empty opposite slot.
	request.destinationSlot = 1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID); // Matching opposite stack.
	request.destinationArmyId = 10;
	request.destinationSlot = 2;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID); // Matching same-army stack.
	request.destinationArmyId = 20;
	request.destinationSlot = 2;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET); // Different creature.
	request.destinationSlot = 0;
	request.amount = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.amount = 11;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	request.amount = 12;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.amount = 1;
	request.sourceSlot = 1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET); // Empty source.
	request.sourceSlot = 0;
	context.heroMeetingArmies->leftSlots[0].count = 1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	context.heroMeetingArmies->leftSlots[0].count = 12;
	request.destinationArmyId = 99;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.destinationArmyId = 20;
	request.revision = 21;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	request.revision = 22;
	context.enabledActionMask = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
	context.enabledActionMask = thorActionMask(ThorAction::HERO_MEETING_SPLIT_STACK);
	context.contextId = ThorContextIds::BATTLE;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorActionTest, HeroMeetingQuickMoveRequiresPublishedSourceOnly)
{
	ThorContextRecord context;
	context.revision = 20;
	context.contextId = ThorContextIds::HERO_MEETING;
	context.enabledActionMask = thorActionMask(ThorAction::HERO_MEETING_MOVE_STACK);
	ThorHeroMeetingArmies armies;
	armies.leftHeroId = 1;
	armies.rightHeroId = 2;
	armies.leftArmyId = 1;
	armies.rightArmyId = 2;
	armies.locallyControllable = true;
	for(std::size_t index = 0; index < THOR_HERO_MEETING_ARMY_SIZE; ++index)
	{
		armies.leftSlots[index].armyId = 1;
		armies.leftSlots[index].slot = static_cast<int>(index);
		armies.rightSlots[index].armyId = 2;
		armies.rightSlots[index].slot = static_cast<int>(index);
	}
	armies.leftSlots[0] = {1, 0, true, 3, "Pikemen", 12};
	armies.rightSlots[6] = {2, 6, true, 4, "Archers", 8};
	context.heroMeetingArmies = armies;
	ThorActionRequest request;
	request.revision = 20;
	request.action = ThorAction::HERO_MEETING_MOVE_STACK;
	request.targetId = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	request.targetId = 13;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	request.targetId = 1; // Empty published source.
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.targetId = -1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.targetId = 14;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.targetId = 0;
	request.sourceArmyId = 1; // Action 15 carries no endpoint fields.
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.sourceArmyId = -1;
	request.sourceSlot = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.sourceSlot = -1;
	request.destinationArmyId = 2;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.destinationArmyId = -1;
	request.destinationSlot = 6;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.destinationSlot = -1;
	context.heroMeetingArmies->leftSlots[0].slot = 1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	context.heroMeetingArmies->leftSlots[0].slot = 0;
	context.heroMeetingArmies->leftSlots[0].armyId = 2;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	context.heroMeetingArmies->leftSlots[0].armyId = 1;
	request.revision -= 1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	request.revision += 1;
	context.enabledActionMask = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
	context.enabledActionMask = thorActionMask(ThorAction::HERO_MEETING_MOVE_STACK);
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
	context.contextId = ThorContextIds::HERO_MEETING;
	context.heroMeetingArmies->locallyControllable = false;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
}

TEST(ThorActionTest, HeroMeetingDragTransferRequiresValidPublishedOppositeArmyEndpoints)
{
	ThorContextRecord context;
	context.revision = 20;
	context.contextId = ThorContextIds::HERO_MEETING;
	context.enabledActionMask = thorActionMask(ThorAction::HERO_MEETING_TRANSFER_STACK);
	ThorHeroMeetingArmies armies;
	armies.leftHeroId = armies.leftArmyId = 1;
	armies.rightHeroId = armies.rightArmyId = 2;
	armies.locallyControllable = true;
	for(std::size_t index = 0; index < THOR_HERO_MEETING_ARMY_SIZE; ++index)
	{
		armies.leftSlots[index] = {1, static_cast<int>(index), false, -1, {}, 0};
		armies.rightSlots[index] = {2, static_cast<int>(index), false, -1, {}, 0};
	}
	armies.leftSlots[0] = {1, 0, true, 3, "Pikemen", 12};
	context.heroMeetingArmies = armies;
	ThorActionRequest request;
	request.revision = context.revision;
	request.action = ThorAction::HERO_MEETING_TRANSFER_STACK;
	request.targetId = *encodeThorHeroMeetingTransferPair(0, 13);
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	request.targetId = 6; // decodes to a same-side pair
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.targetId = 196;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.targetId = *encodeThorHeroMeetingTransferPair(7, 0); // right-to-left source is empty
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.targetId = *encodeThorHeroMeetingTransferPair(0, 13);
	request.sourceSlot = 0; // action 16 accepts only the bounded encoded pair field
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.sourceSlot = -1;
	request.revision -= 1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	request.revision += 1;
	context.heroMeetingArmies->locallyControllable = false;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	context.heroMeetingArmies->locallyControllable = true;
	context.heroMeetingArmies->leftSlots[0].occupied = false;
	context.heroMeetingArmies->leftSlots[0].creatureId = -1;
	context.heroMeetingArmies->leftSlots[0].count = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	context.heroMeetingArmies->leftSlots[0].occupied = true;
	context.heroMeetingArmies->leftSlots[0].creatureId = 3;
	context.heroMeetingArmies->leftSlots[0].count = 12;
	context.heroMeetingArmies->rightSlots[6].armyId = 9;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	context.heroMeetingArmies->rightSlots[6].armyId = 2;
	context.heroMeetingArmies->rightSlots[6].slot = 5;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	context.heroMeetingArmies->rightSlots[6].slot = 6;
	context.enabledActionMask = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
}

TEST(ThorActionTest, TownTargetMustMatchPublishedRosterAndRevision)
{
	ThorContextRecord context;
	context.revision = 8;
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.enabledActionMask = thorActionMask(ThorAction::SELECT_TOWN);
	context.towns.push_back({42, "Castle Stronghold", false});
	EXPECT_EQ(validateThorActionRequest({8, ThorAction::SELECT_TOWN, 42}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({8, ThorAction::SELECT_TOWN}, context), ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorActionRequest({8, ThorAction::SELECT_TOWN, 43}, context), ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorActionRequest({7, ThorAction::SELECT_TOWN, 42}, context), ThorActionValidation::STALE_REVISION);
	context.contextId = ThorContextIds::TOWN_WINDOW;
	EXPECT_EQ(validateThorActionRequest({8, ThorAction::SELECT_TOWN, 42}, context), ThorActionValidation::WRONG_CONTEXT);
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.enabledActionMask = 0;
	EXPECT_EQ(validateThorActionRequest({8, ThorAction::SELECT_TOWN, 42}, context), ThorActionValidation::UNAVAILABLE);
	context.enabledActionMask = thorActionMask(ThorAction::SELECT_TOWN);
	context.towns.clear();
	EXPECT_EQ(validateThorActionRequest({8, ThorAction::SELECT_TOWN, 42}, context), ThorActionValidation::INVALID_TARGET);
}

TEST(ThorActionTest, TargetMustMatchPublishedHeroAndRevision)
{
	ThorContextRecord context;
	context.revision = 7;
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.enabledActionMask = thorActionMask(ThorAction::SELECT_HERO);
	context.heroes.push_back({42, "Hero", 100, 200, false, false});
	EXPECT_EQ(validateThorActionRequest({7, ThorAction::SELECT_HERO, 42}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({7, ThorAction::SELECT_HERO}, context), ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorActionRequest({7, ThorAction::SELECT_HERO, 43}, context), ThorActionValidation::INVALID_TARGET);
	EXPECT_EQ(validateThorActionRequest({6, ThorAction::SELECT_HERO, 42}, context), ThorActionValidation::STALE_REVISION);
	context.contextId = ThorContextIds::HERO_WINDOW;
	EXPECT_EQ(validateThorActionRequest({7, ThorAction::SELECT_HERO, 42}, context), ThorActionValidation::WRONG_CONTEXT);
	EXPECT_EQ(validateThorActionRequest({7, ThorAction::OPEN_SAVE_GAME, 42}, context), ThorActionValidation::WRONG_CONTEXT);
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.heroes.clear(); // ownership/removal refresh invalidates the published target
	EXPECT_EQ(validateThorActionRequest({7, ThorAction::SELECT_HERO, 42}, context), ThorActionValidation::INVALID_TARGET);
}

TEST(ThorActionTest, ValidatesRevisionContextAndAvailability)
{
	ThorContextRecord context;
	context.revision = 12;
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.enabledActionMask = thorActionMask(ThorAction::OPEN_SAVE_GAME);

	EXPECT_EQ(validateThorActionRequest({12, ThorAction::OPEN_SAVE_GAME}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({12, ThorAction::OPEN_SAVE_GAME, 999}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({11, ThorAction::OPEN_SAVE_GAME}, context), ThorActionValidation::STALE_REVISION);
	EXPECT_EQ(validateThorActionRequest({12, ThorAction::OPEN_PUZZLE_MAP}, context), ThorActionValidation::UNAVAILABLE);
	context.contextId = ThorContextIds::HERO_WINDOW;
	EXPECT_EQ(validateThorActionRequest({12, ThorAction::OPEN_SAVE_GAME}, context), ThorActionValidation::WRONG_CONTEXT);
	EXPECT_EQ(validateThorActionRequest({12, static_cast<ThorAction>(99)}, context), ThorActionValidation::UNKNOWN_ACTION);
}

TEST(ThorActionTest, ValidatesBattleContextsSeparately)
{
	ThorContextRecord context;
	context.revision = 42;
	context.contextId = ThorContextIds::BATTLE;
	context.enabledActionMask = thorActionMask(ThorAction::BATTLE_WAIT);

	EXPECT_EQ(validateThorActionRequest({42, ThorAction::BATTLE_WAIT}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({42, ThorAction::BATTLE_DEFEND}, context), ThorActionValidation::UNAVAILABLE);
	EXPECT_EQ(validateThorActionRequest({42, ThorAction::OPEN_SAVE_GAME}, context), ThorActionValidation::WRONG_CONTEXT);
	context.actionSubjectId = 101; // read-only opponent information does not enable commands
	context.enabledActionMask = 0;
	EXPECT_EQ(validateThorActionRequest({42, ThorAction::BATTLE_WAIT}, context), ThorActionValidation::UNAVAILABLE);

	context.contextId = ThorContextIds::BATTLE_TACTICS;
	context.enabledActionMask = thorActionMask(ThorAction::BATTLE_TACTICS_END);
	EXPECT_EQ(validateThorActionRequest({42, ThorAction::BATTLE_TACTICS_END}, context), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorActionRequest({42, ThorAction::BATTLE_WAIT}, context), ThorActionValidation::WRONG_CONTEXT);

	context.contextId = ThorContextIds::BATTLE_RESULT;
	context.enabledActionMask = thorActionMask(ThorAction::BATTLE_WAIT);
	EXPECT_EQ(validateThorActionRequest({42, ThorAction::BATTLE_WAIT}, context), ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorActionTest, ActiveActionStateCreatesOneNewRevision)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.enabledActionMask = thorActionMask(ThorAction::TOGGLE_HERO_SLEEP);
	const auto awake = store.publishNext(context);
	EXPECT_EQ(awake.revision, 1);
	EXPECT_EQ(store.publishNext(context).revision, awake.revision);

	context.activeActionMask = thorActionMask(ThorAction::TOGGLE_HERO_SLEEP);
	const auto asleep = store.publishNext(context);
	EXPECT_EQ(asleep.revision, awake.revision + 1);
	EXPECT_EQ(store.publishNext(context).revision, asleep.revision);
}

TEST(ThorActionTest, ChangedSelectedHeroRejectsStaleAction)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.enabledActionMask = thorActionMask(ThorAction::MOVE_HERO);
	context.selectedHeroId = 4;
	const auto firstHero = store.publishNext(context);

	context.selectedHeroId = 9;
	const auto secondHero = store.publishNext(context);
	EXPECT_EQ(secondHero.revision, firstHero.revision + 1);
	EXPECT_EQ(validateThorActionRequest({firstHero.revision, ThorAction::MOVE_HERO}, secondHero), ThorActionValidation::STALE_REVISION);
}

TEST(ThorActionTest, ConsumedActionInvalidatesItsRenderedRevision)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.enabledActionMask = thorActionMask(ThorAction::MOVE_HERO);
	const auto rendered = store.publishNext(context);

	++context.actionEpoch;
	const auto consumed = store.publishNext(context);
	EXPECT_EQ(consumed.revision, rendered.revision + 1);
	EXPECT_EQ(validateThorActionRequest({rendered.revision, ThorAction::MOVE_HERO}, consumed), ThorActionValidation::STALE_REVISION);
}

TEST(ThorActionTest, ConsumedTownActionInvalidatesItsRenderedRevision)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.enabledActionMask = thorActionMask(ThorAction::SELECT_TOWN);
	context.towns.push_back({4, "Castle Stronghold", true});
	const auto rendered = store.publishNext(context);

	++context.actionEpoch;
	const auto consumed = store.publishNext(context);
	EXPECT_EQ(consumed.revision, rendered.revision + 1);
	EXPECT_EQ(validateThorActionRequest({rendered.revision, ThorAction::SELECT_TOWN, 4}, consumed),
		ThorActionValidation::STALE_REVISION);
}

TEST(ThorActionTest, BattleActionSubjectChangesRevisionWithoutMaskChurn)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::BATTLE;
	context.enabledActionMask = thorActionMask(ThorAction::BATTLE_WAIT) | thorActionMask(ThorAction::BATTLE_DEFEND);
	context.actionSubjectId = 101;
	const auto firstStack = store.publishNext(context);
	EXPECT_EQ(store.publishNext(context).revision, firstStack.revision);

	context.actionSubjectId = 202;
	const auto secondStack = store.publishNext(context);
	EXPECT_EQ(secondStack.revision, firstStack.revision + 1);
	EXPECT_EQ(validateThorActionRequest({firstStack.revision, ThorAction::BATTLE_WAIT}, secondStack), ThorActionValidation::STALE_REVISION);
}

TEST(ThorActionTest, ConsumingBattleActionClearsRenderedAvailability)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::BATTLE;
	context.enabledActionMask = thorActionMask(ThorAction::BATTLE_DEFEND);
	context.actionSubjectId = 7;
	const auto rendered = store.publishNext(context);

	++context.actionEpoch;
	context.enabledActionMask = 0;
	const auto consumed = store.publishNext(context);
	EXPECT_GT(consumed.revision, rendered.revision);
	EXPECT_EQ(consumed.enabledActionMask, 0);
	EXPECT_EQ(validateThorActionRequest({rendered.revision, ThorAction::BATTLE_DEFEND}, consumed), ThorActionValidation::STALE_REVISION);
}

TEST(ThorActionTest, ArtifactPairRejectsSameHeroAndMalformedTargets)
{
	EXPECT_EQ(encodeThorHeroMeetingArtifactPair(0, 24), 24);
	EXPECT_EQ(encodeThorHeroMeetingArtifactPair(47, 23), 47 * 48 + 23);
	EXPECT_FALSE(encodeThorHeroMeetingArtifactPair(0, 23));
	EXPECT_FALSE(encodeThorHeroMeetingArtifactPair(24, 47));
	EXPECT_FALSE(encodeThorHeroMeetingArtifactPair(-1, 24));
	EXPECT_FALSE(encodeThorHeroMeetingArtifactPair(0, 48));
	EXPECT_EQ(decodeThorHeroMeetingArtifactPair(24), (std::pair{0, 24}));
	EXPECT_FALSE(decodeThorHeroMeetingArtifactPair(-1));
	EXPECT_FALSE(decodeThorHeroMeetingArtifactPair(48 * 48));
	EXPECT_FALSE(decodeThorHeroMeetingArtifactPair(1));
}

TEST(ThorActionTest, ArtifactRequestRequiresCurrentVisibleUnlockedSource)
{
	ThorContextRecord context;
	context.revision = 8;
	context.contextId = ThorContextIds::HERO_MEETING;
	context.enabledActionMask = thorActionMask(ThorAction::HERO_MEETING_TRANSFER_ARTIFACT);
	ThorHeroMeetingArtifacts artifacts;
	artifacts.leftHeroId = 1;
	artifacts.rightHeroId = 2;
	for(int index = 0; index < static_cast<int>(THOR_HERO_MEETING_ARTIFACT_COUNT); ++index)
		artifacts.artifactSlots.push_back({index < 24 ? 1 : 2, index % 24, index % 24 >= 19, false, false, "", -1});
	artifacts.artifactSlots[0].occupied = true;
	artifacts.artifactSlots[0].instanceId = 7;
	context.heroMeetingArtifacts = artifacts;
	ThorActionRequest request{8, ThorAction::HERO_MEETING_TRANSFER_ARTIFACT, 24};
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	request.revision = 7;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	request.revision = 8;
	request.targetId = 1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.targetId = 24;
	request.sourceSlot = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.sourceSlot = -1;
	context.heroMeetingArtifacts->artifactSlots[0].occupied = false;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	context.heroMeetingArtifacts->artifactSlots[0].occupied = true;
	context.heroMeetingArtifacts->artifactSlots[0].locked = true;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	context.heroMeetingArtifacts->artifactSlots[0].locked = false;
	context.heroMeetingArtifacts->artifactSlots[24].locked = true;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	context.heroMeetingArtifacts->artifactSlots[24].locked = false;
	context.enabledActionMask = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
}

TEST(ThorActionTest, BulkArtifactRequestsRequireExactMeetingPayloadAndAvailability)
{
	ThorContextRecord context;
	context.revision = 17;
	context.contextId = ThorContextIds::HERO_MEETING;
	context.heroMeetingArmies = ThorHeroMeetingArmies{};
	context.heroMeetingArmies->locallyControllable = true;
	context.heroMeetingArmies->leftHeroId = 1;
	context.heroMeetingArmies->rightHeroId = 2;
	context.heroMeetingArtifacts = ThorHeroMeetingArtifacts{};
	context.heroMeetingArtifacts->leftHeroId = 1;
	context.heroMeetingArtifacts->rightHeroId = 2;
	for(int index = 0; index < static_cast<int>(THOR_HERO_MEETING_ARTIFACT_COUNT); ++index)
		context.heroMeetingArtifacts->artifactSlots.push_back({index < 24 ? 1 : 2, index % 24,
			index % 24 >= 19, false, false, "", -1});
	for(const auto action : {ThorAction::HERO_MEETING_ARTIFACTS_LEFT_TO_RIGHT,
		ThorAction::HERO_MEETING_ARTIFACTS_RIGHT_TO_LEFT, ThorAction::HERO_MEETING_SWAP_ARTIFACTS})
	{
		context.enabledActionMask = thorActionMask(action);
		ThorActionRequest request{17, action};
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
		request.targetId = 0;
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
		request.targetId = -1;
		request.amount = 1;
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
		request.amount = -1;
		request.revision = 16;
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
		request.revision = 17;
		context.enabledActionMask = 0;
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
		context.enabledActionMask = thorActionMask(action);
		context.contextId = ThorContextIds::ADVENTURE_MAP;
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
		context.contextId = ThorContextIds::HERO_MEETING;
		context.heroMeetingArmies->locallyControllable = false;
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
		context.heroMeetingArmies->locallyControllable = true;
		context.heroMeetingArtifacts.reset();
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
		context.heroMeetingArtifacts = ThorHeroMeetingArtifacts{};
		context.heroMeetingArtifacts->leftHeroId = 1;
		context.heroMeetingArtifacts->rightHeroId = 2;
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
		for(int index = 0; index < static_cast<int>(THOR_HERO_MEETING_ARTIFACT_COUNT); ++index)
			context.heroMeetingArtifacts->artifactSlots.push_back({index < 24 ? 1 : 2, index % 24,
				index % 24 >= 19, false, false, "", -1});
	}
}

TEST(ThorActionTest, BulkArtifactRoutingAndCurrentOwnerChecks)
{
	EXPECT_EQ(thorBulkArtifactOperation(ThorAction::HERO_MEETING_ARTIFACTS_LEFT_TO_RIGHT),
		ThorBulkArtifactOperation::LEFT_TO_RIGHT);
	EXPECT_EQ(thorBulkArtifactOperation(ThorAction::HERO_MEETING_ARTIFACTS_RIGHT_TO_LEFT),
		ThorBulkArtifactOperation::RIGHT_TO_LEFT);
	EXPECT_EQ(thorBulkArtifactOperation(ThorAction::HERO_MEETING_SWAP_ARTIFACTS),
		ThorBulkArtifactOperation::SWAP);
	EXPECT_FALSE(thorBulkArtifactOperation(ThorAction::HERO_MEETING_TRANSFER_ARTIFACT));

	ThorContextRecord context;
	context.contextId = ThorContextIds::HERO_MEETING;
	ThorHeroMeetingArtifacts artifacts;
	artifacts.leftHeroId = 1;
	artifacts.rightHeroId = 2;
	context.heroMeetingArtifacts = artifacts;
	EXPECT_TRUE(canExecuteThorBulkArtifactAction(context, artifacts, true, false, 3, 3, 3));
	EXPECT_FALSE(canExecuteThorBulkArtifactAction(context, artifacts, false, false, 3, 3, 3));
	EXPECT_FALSE(canExecuteThorBulkArtifactAction(context, artifacts, true, true, 3, 3, 3));
	EXPECT_FALSE(canExecuteThorBulkArtifactAction(context, artifacts, true, false, 4, 3, 3));
	EXPECT_FALSE(canExecuteThorBulkArtifactAction(context, artifacts, true, false, 3, 4, 3));
	artifacts.rightHeroId = 4;
	EXPECT_FALSE(canExecuteThorBulkArtifactAction(context, artifacts, true, false, 3, 3, 3));
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	EXPECT_FALSE(canExecuteThorBulkArtifactAction(context, *context.heroMeetingArtifacts, true, false, 3, 3, 3));
}

TEST(ThorActionTest, BulkArtifactResponseRestoresConsumedOrRejectedActionEpoch)
{
	EXPECT_TRUE(shouldRestoreThorBulkArtifactActions(true, 0)); // Accepted with no artifact change.
	EXPECT_TRUE(shouldRestoreThorBulkArtifactActions(false, 0));
	EXPECT_TRUE(shouldRestoreThorBulkArtifactActions(false, thorActionMask(ThorAction::HERO_MEETING_SWAP_ARTIFACTS)));
	EXPECT_FALSE(shouldRestoreThorBulkArtifactActions(true, thorActionMask(ThorAction::HERO_MEETING_SWAP_ARTIFACTS)));
}

TEST(ThorActionTest, BulkArtifactHapticsRequireAnActualSlotChange)
{
	ThorHeroMeetingArtifacts before;
	before.leftHeroId = 1;
	before.rightHeroId = 2;
	before.artifactSlots = {
		ThorHeroMeetingArtifact{.heroId = 1, .position = 0, .occupied = true, .instanceId = 50},
		ThorHeroMeetingArtifact{.heroId = 2, .position = 0}};
	auto after = before;
	EXPECT_FALSE(thorHeroMeetingArtifactsChanged(before, after));

	after.artifactSlots[0].occupied = false;
	after.artifactSlots[0].instanceId = -1;
	after.artifactSlots[1].occupied = true;
	after.artifactSlots[1].instanceId = 50;
	EXPECT_TRUE(thorHeroMeetingArtifactsChanged(before, after));

	const auto moved = after;
	after.artifactSlots[1].name = "updated display text";
	EXPECT_FALSE(thorHeroMeetingArtifactsChanged(moved, after));
}

TEST(ThorActionQueueTest, KeepsRequestsBoundedAndOrdered)
{
	ThorActionQueue queue;
	for(std::uint64_t revision = 1; revision <= 16; ++revision)
		EXPECT_TRUE(queue.submit({revision, ThorAction::OPEN_SAVE_GAME}));

	EXPECT_FALSE(queue.submit({17, ThorAction::OPEN_SAVE_GAME}));
	EXPECT_EQ(queue.size(), 16);

	for(std::uint64_t revision = 1; revision <= 16; ++revision)
	{
		const auto request = queue.pop();
		ASSERT_TRUE(request.has_value());
		EXPECT_EQ(request->revision, revision);
	}
	EXPECT_FALSE(queue.pop().has_value());
}

TEST(ThorActionQueueTest, ConcurrentSubmissionsRemainBounded)
{
	ThorActionQueue queue;
	auto submit = [&queue](std::uint64_t firstRevision)
	{
		for(std::uint64_t revision = firstRevision; revision < firstRevision + 32; ++revision)
			queue.submit({revision, ThorAction::OPEN_SAVE_GAME});
	};

	std::thread first(submit, 1);
	std::thread second(submit, 100);
	first.join();
	second.join();

	EXPECT_EQ(queue.size(), 16);
	queue.clear();
	EXPECT_EQ(queue.size(), 0);
}

TEST(ThorActionExtended, EnvelopeAndAvailabilityBounds)
{
	EXPECT_EQ(ThorExtended::decode(std::array{1, 5, -1}), 5);
	EXPECT_FALSE(ThorExtended::decode(std::array{2, 5, -1}));
	EXPECT_FALSE(ThorExtended::decode(std::array{1, 6, -1}));
	EXPECT_FALSE(ThorExtended::decode(std::array{1, 5, 0}));
	EXPECT_FALSE(ThorExtended::decode(std::array{1, 5}));
	EXPECT_FALSE(ThorExtended::decode(std::array{1, 5, -1, 0}));
	ThorExtended::State state;
	state.enabled = {1, 1};
	EXPECT_FALSE(state.valid());
	state.enabled.assign(17, 1);
	EXPECT_FALSE(state.valid());
	state.enabled = {6};
	EXPECT_FALSE(state.valid());
	state.enabled = {1}; state.version = 2;
	EXPECT_FALSE(state.valid());
	EXPECT_EQ(static_cast<int>(ThorAction::ADVENTURE_ROUTE_COMMAND), 64);
	EXPECT_EQ(thorActionMask(ThorAction::ADVENTURE_ROUTE_COMMAND), std::uint64_t{1} << 63);
	EXPECT_FALSE(thorActionFromId(65));
}

TEST(ThorActionExtended, RevisionOwnerContextAndOneShotEpoch)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::BATTLE;
	context.nativeOwnerToken = &store;
	context.extendedCommands.enabled = {ThorExtended::CAST_SPELL};
	context = store.publishNext(context);
	ThorActionRequest request;
	request.revision = context.revision;
	request.commandVersion = 1;
	request.commandId = ThorExtended::CAST_SPELL;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	ThorActionQueue queue;
	EXPECT_TRUE(queue.submit(request)); EXPECT_TRUE(queue.submit(request));
	EXPECT_TRUE(queue.pop());
	++context.actionEpoch;
	context = store.publishNext(context);
	EXPECT_EQ(validateThorActionRequest(*queue.pop(), context), ThorActionValidation::STALE_REVISION);
	request.revision = context.revision;
	context.contextId = ThorContextIds::BATTLE_TACTICS;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
	context.contextId = ThorContextIds::BATTLE;
	context.nativeOwnerToken = nullptr;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
	context.nativeOwnerToken = &store;
	request.sourceSlot = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.sourceSlot = -1; request.action = ThorAction::BATTLE_WAIT;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNKNOWN_ACTION);
	request.action = ThorAction::NONE;
	context.extendedCommands.enabled.clear();
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
}

TEST(ThorActionExtended, NativeBattleEligibilityAndAutoTransitions)
{
	ThorExtended::BattleAvailability a;
	a.owner = a.local = a.makingTurn = a.canCast = a.canFlee = a.canSurrender = true;
	a.opening = a.blocked = a.criticalHero = false;
	const auto ready = ThorExtended::battleState(a);
	EXPECT_TRUE(ready.allows(ThorExtended::GAME_MENU));
	EXPECT_TRUE(ready.allows(ThorExtended::AUTO_START));
	EXPECT_TRUE(ready.allows(ThorExtended::CAST_SPELL));
	EXPECT_TRUE(ready.allows(ThorExtended::RETREAT));
	EXPECT_TRUE(ready.allows(ThorExtended::SURRENDER));
	a.autoOn = a.aiExists = a.blocked = true; a.makingTurn = false;
	auto running = ThorExtended::battleState(a);
	EXPECT_FALSE(running.allows(ThorExtended::GAME_MENU));
	EXPECT_TRUE(running.allows(ThorExtended::AUTO_STOP));
	EXPECT_FALSE(running.allows(ThorExtended::AUTO_START));
	EXPECT_FALSE(running.allows(ThorExtended::CAST_SPELL));
	a.endWithConfirmation = true;
	EXPECT_FALSE(ThorExtended::battleState(a).allows(ThorExtended::AUTO_STOP));
	a.endWithConfirmation = a.autoOn = false;
	EXPECT_FALSE(ThorExtended::battleState(a).allows(ThorExtended::AUTO_START));
	a.aiExists = a.blocked = false; a.makingTurn = true; a.criticalHero = true;
	EXPECT_FALSE(ThorExtended::battleState(a).allows(ThorExtended::RETREAT));
	EXPECT_FALSE(ThorExtended::battleState(a).allows(ThorExtended::SURRENDER));
	a.criticalHero = false; a.canCast = a.canFlee = a.canSurrender = false;
	EXPECT_EQ(ThorExtended::battleState(a).enabled, (std::vector<int>{ThorExtended::GAME_MENU, ThorExtended::AUTO_START}));
	for(int mode = 0; mode < 5; ++mode)
	{
		auto blocked = a;
		if(mode == 0) blocked.local = false;
		if(mode == 1) blocked.owner = false;
		if(mode == 2) blocked.targeting = true;
		if(mode == 3) blocked.tactics = true;
		if(mode == 4) blocked.makingTurn = false;
		EXPECT_TRUE(ThorExtended::battleState(blocked).enabled.empty());
	}
}

TEST(ThorActionExtended, ChildRestorationAndInvalidPublicationFailClosed)
{
	ThorContextStore store;
	ThorContextRecord battle;
	battle.contextId = ThorContextIds::BATTLE;
	battle.nativeOwnerToken = &store;
	battle.extendedCommands.enabled = {ThorExtended::CAST_SPELL};
	const auto before = store.publishNext(battle);
	ThorContextRecord child;
	child.contextId = ThorContextIds::UNKNOWN;
	child.extendedCommands = battle.extendedCommands;
	const auto hidden = store.publishNext(child);
	EXPECT_TRUE(hidden.extendedCommands.enabled.empty());
	const auto restored = store.publishNext(battle);
	EXPECT_GT(restored.revision, before.revision);
	EXPECT_TRUE(restored.extendedCommands.allows(ThorExtended::CAST_SPELL));
	battle.extendedCommands.enabled.assign(17, 1);
	EXPECT_TRUE(store.publishNext(battle).extendedCommands.enabled.empty());
}

TEST(ThorActionExtended, ExactWindowAndParticipantOwnership)
{
	int window = 0, participant = 0, other = 0;
	ThorContextRecord context;
	context.contextId = ThorContextIds::BATTLE;
	context.nativeOwnerToken = &window;
	context.nativeParentToken = &participant;
	EXPECT_TRUE(ThorExtended::battleOwnerMatches(context, &window, &participant, true, true));
	EXPECT_FALSE(ThorExtended::battleOwnerMatches(context, &other, &participant, true, true));
	EXPECT_FALSE(ThorExtended::battleOwnerMatches(context, &window, &other, true, true));
	EXPECT_FALSE(ThorExtended::battleOwnerMatches(context, &window, &participant, false, true));
	EXPECT_FALSE(ThorExtended::battleOwnerMatches(context, &window, &participant, true, false));
	context.contextId = ThorContextIds::BATTLE_TACTICS;
	EXPECT_FALSE(ThorExtended::battleOwnerMatches(context, &window, &participant, true, true));
}

TEST(ThorActionLobbyPlayers, PermissionRulesMatchUpperArrowsAndFlags)
{
	ThorLobbyPlayerRules rules;
	rules.local = true; rules.human = true; rules.canHuman = true; rules.humanCount = 1;
	rules.factionChoice = true; rules.heroChoice = true;
	EXPECT_EQ(rules.flags() & 15, 14); // Last human cannot be removed.
	rules.human = false;
	EXPECT_EQ(rules.flags() & 15, 15); // Local host can configure AI and move its human here.
	rules.human = true; rules.humanCount = 2;
	EXPECT_EQ(rules.flags() & 15, 15); // Hot-seat flag follows native cycling.
	rules.guest = true;
	EXPECT_EQ(rules.flags() & 15, 14); // Guest's own options, never assignment.
	rules.local = false;
	EXPECT_EQ(rules.flags() & 15, 0); // Remote guest slot is read-only.
	rules.guest = false; rules.factionChoice = false; rules.heroChoice = false; rules.canHuman = false;
	EXPECT_EQ(rules.flags() & 15, 8); // Fixed faction/hero and AI-only flag.
	rules.supported = false;
	EXPECT_EQ(rules.flags() & 15, 0);
}

TEST(ThorActionLobbyPlayers, V1SlotTargetsAndMalformedEnvelopes)
{
	for(int command = 6; command <= 12; ++command)
	{
		EXPECT_EQ(ThorExtended::decode(std::array{1, command, 0}), command);
		EXPECT_EQ(ThorExtended::decode(std::array{1, command, 7}), command);
		EXPECT_FALSE(ThorExtended::decode(std::array{1, command, -1}));
		EXPECT_FALSE(ThorExtended::decode(std::array{1, command, 8}));
		EXPECT_FALSE(ThorExtended::decode(std::array{2, command, 0}));
	}
	EXPECT_FALSE(ThorExtended::decode(std::array{1, static_cast<int>(ThorExtended::ADVENTURE_SPELLBOOK) + 1, -1}));
	// Market commands decode in v1, but are never lobby player commands.
	ThorContextRecord lobby;
	lobby.contextId = ThorContextIds::LOBBY_NEW_GAME_SCENARIO;
	lobby.revision = 7;
	lobby.nativeOwnerToken = &lobby;
	ThorActionRequest marketRequest;
	marketRequest.revision = lobby.revision;
	marketRequest.commandVersion = ThorExtended::VERSION;
	marketRequest.commandId = ThorExtended::MARKET_SELL;
	marketRequest.targetId = 0;
	EXPECT_EQ(validateThorActionRequest(marketRequest, lobby), ThorActionValidation::WRONG_CONTEXT);
	for(int command = 1; command <= 5; ++command)
	{
		EXPECT_EQ(ThorExtended::decode(std::array{1, command, -1}), command);
		EXPECT_FALSE(ThorExtended::decode(std::array{1, command, 0}));
	}
}

TEST(ThorActionLobbyPlayers, NativePublicationRevisionAndPendingAcknowledgement)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::LOBBY_NEW_GAME_SCENARIO;
	context.nativeOwnerToken = &store;
	ThorLobbyPlayer player;
	player.slot = 7; player.flags = 15;
	player.labels = {"Pink", "Player", "Random", "None", "Random"};
	player.nativeState = {-1, -2, -1};
	context.lobbyPlayers = {player};
	context = store.publishNext(context);
	const auto firstRevision = context.revision;
	EXPECT_EQ(store.publishNext(context).revision, firstRevision);
	context.lobbyPlayers[0].nativeState[0] = 1; // Same public name, different native identity.
	context = store.publishNext(context);
	EXPECT_GT(context.revision, firstRevision);
	const auto revision = context.revision;
	ThorActionRequest request;
	request.revision = revision; request.commandVersion = 1; request.commandId = 8; request.targetId = 7;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	request.targetId = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
	request.targetId = 7;
	context.lobbyPlayers[0].flags |= 64;
	context = store.publishNext(context);
	EXPECT_GT(context.revision, revision);
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	request.revision = context.revision;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
	context.lobbyPlayers[0].flags &= ~64;
	context.lobbyPlayers[0].labels[2] = "Castle";
	context = store.publishNext(context);
	request.revision = context.revision;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	request.amount = 1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.amount = -1;
	context.scenarioSelectionRevision++;
	context = store.publishNext(context);
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	context.contextId = ThorContextIds::LOBBY_LOAD_GAME_SCENARIO;
	context = store.publishNext(context);
	request.revision = context.revision;
	EXPECT_TRUE(context.lobbyPlayers.empty());
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorActionLobbyPlayers, InvalidRowsAndOwnerWithdraw)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::LOBBY_NEW_GAME_SCENARIO;
	ThorLobbyPlayer player; player.slot = 0; player.flags = 15;
	player.labels[0] = std::string(300, 'a');
	context.lobbyPlayers = {player};
	context = store.publishNext(context);
	EXPECT_LE(context.lobbyPlayers[0].labels[0].size(), 256);
	ThorActionRequest request;
	request.revision = context.revision; request.commandVersion = 1; request.commandId = 6; request.targetId = 0;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
	context.nativeOwnerToken = &store;
	context.lobbyPlayers.push_back(player);
	EXPECT_TRUE(store.publishNext(context).lobbyPlayers.empty());
	context.lobbyPlayers = {player}; context.lobbyPlayers[0].slot = 8;
	EXPECT_TRUE(store.publishNext(context).lobbyPlayers.empty());
	context.lobbyPlayers.assign(9, player);
	EXPECT_TRUE(store.publishNext(context).lobbyPlayers.empty());
}

TEST(ThorActionLobbyPlayers, ScenarioPlayerDifficultyStartContractJourney)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::LOBBY_NEW_GAME_SCENARIO;
	context.nativeOwnerToken = &store;
	context.enabledActionMask = thorActionMask(ThorAction::LOBBY_NEXT_SCENARIO)
		| thorActionMask(ThorAction::LOBBY_SET_DIFFICULTY) | thorActionMask(ThorAction::LOBBY_START_GAME);
	ThorLobbyPlayer player; player.slot = 0; player.flags = 14;
	context.lobbyPlayers = {player};
	context = store.publishNext(context);
	ThorActionRequest request{context.revision, ThorAction::LOBBY_NEXT_SCENARIO};
	EXPECT_EQ(validateThorLobbyActionRequest(request, context, true, true, true, true, true, true), ThorActionValidation::VALID);
	++context.scenarioSelectionRevision;
	context = store.publishNext(context);
	for(int command : {8, 10, 12})
	{
		request = {}; request.revision = context.revision; request.commandVersion = 1;
		request.commandId = command; request.targetId = 0;
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
		++context.actionEpoch;
		context = store.publishNext(context);
		EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	}
	request = {context.revision, ThorAction::LOBBY_SET_DIFFICULTY, 3};
	EXPECT_EQ(validateThorLobbyActionRequest(request, context, true, true, true, true, true, true), ThorActionValidation::VALID);
	request = {context.revision, ThorAction::LOBBY_START_GAME};
	EXPECT_EQ(validateThorLobbyActionRequest(request, context, true, true, true, true, true, true), ThorActionValidation::VALID);
	EXPECT_EQ(validateThorLobbyActionRequest(request, context, true, true, true, true, false, true), ThorActionValidation::UNAVAILABLE);
}

namespace
{
ThorMarket marketQuote()
{
	ThorMarket market;
	market.controllable = true;
	market.selling = 0; market.buying = 6;
	market.bid = 10; market.offer = 1; market.amount = 2; market.maximum = 10;
	market.rows = {{0, 100, "Wood", true, true}, {6, 50, "Gold", true, true}};
	return market;
}
}

TEST(ThorActionMarket, QuoteSelectionQuantityPendingAndClose)
{
	auto market = marketQuote();
	ASSERT_TRUE(market.valid());
	EXPECT_TRUE(market.allows(ThorExtended::MARKET_SELL, 0));
	EXPECT_TRUE(market.allows(ThorExtended::MARKET_BUY, 6));
	EXPECT_FALSE(market.allows(ThorExtended::MARKET_BUY, 7));
	EXPECT_TRUE(market.allows(ThorExtended::MARKET_AMOUNT, 10));
	EXPECT_FALSE(market.allows(ThorExtended::MARKET_AMOUNT, 11));
	EXPECT_FALSE(market.allows(ThorExtended::MARKET_AMOUNT, -1));
	EXPECT_TRUE(market.allows(ThorExtended::MARKET_TRADE, -1));
	EXPECT_TRUE(market.allows(ThorExtended::MARKET_MODES, -1));
	EXPECT_FALSE(market.allows(ThorExtended::MARKET_MODES, 0));
	EXPECT_FALSE(market.allows(ThorExtended::MARKET_TRADE, 0));
	market.status = 1;
	for(int command : {13, 14, 15, 16, 18, 39})
		EXPECT_FALSE(market.allows(command, command < 16 ? 0 : -1));
	EXPECT_TRUE(market.allows(ThorExtended::MARKET_CLOSE, -1));
	market.status = 2; market.amount = 0;
	EXPECT_FALSE(market.allows(ThorExtended::MARKET_TRADE, -1));
	EXPECT_TRUE(market.allows(ThorExtended::MARKET_RESET, -1));
	market.controllable = false;
	EXPECT_FALSE(market.allows(ThorExtended::MARKET_SELL, 0));
	EXPECT_TRUE(market.allows(ThorExtended::MARKET_CLOSE, -1));
}

TEST(ThorActionCompanion, ServiceAndReportActionsStayWithinTheirOwners)
{
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_CONFIRM, ThorContextIds::SHIPYARD));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_CLOSE, ThorContextIds::SHIPYARD));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::WINDOW_NEXT, ThorContextIds::SHIPYARD));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_NEXT, ThorContextIds::BATTLE_RESULT));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_CONFIRM, ThorContextIds::BATTLE_RESULT));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::LOAD_BROWSER_SELECT, ThorContextIds::BATTLE_RESULT));
	EXPECT_TRUE(isThorActionAllowedInContext(ThorAction::WINDOW_PREVIOUS, ThorContextIds::THIEVES_GUILD));
	EXPECT_FALSE(isThorActionAllowedInContext(ThorAction::WINDOW_CLOSE, ThorContextIds::THIEVES_GUILD));
}

TEST(ThorActionMarket, ExactOwnerRevisionAndContextIsolation)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::RESOURCE_MARKET;
	context.nativeOwnerToken = &store;
	context.market = marketQuote();
	context = store.publishNext(context);
	ASSERT_EQ(context.nativeOwnerToken, &store);
	ASSERT_TRUE(context.market);
	ThorActionRequest request;
	request.revision = context.revision; request.commandVersion = 1;
	request.commandId = ThorExtended::MARKET_TRADE;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	EXPECT_EQ(store.publishNext(context).revision, context.revision);
	context.market->rows[0].balance = 101;
	context = store.publishNext(context);
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	request.revision = context.revision;
	request.amount = 1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.amount = -1;
	context.nativeOwnerToken = nullptr;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
	context.nativeOwnerToken = &store;
	context.contextId = ThorContextIds::BATTLE;
	context = store.publishNext(context);
	EXPECT_FALSE(context.market);
	request.revision = context.revision;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorActionMarket, MalformedBoundsAndNamespacesFailClosed)
{
	auto market = marketQuote();
	market.bid = std::numeric_limits<int>::max();
	EXPECT_FALSE(market.valid());
	market = marketQuote(); market.buying = market.selling;
	EXPECT_FALSE(market.valid());
	market = marketQuote(); market.rows.push_back(market.rows[0]);
	EXPECT_FALSE(market.valid());
	market = marketQuote(); market.rows[0].balance = -1;
	EXPECT_FALSE(market.valid());
	market = marketQuote(); market.rows[0].name.assign(257, 'a');
	EXPECT_FALSE(market.valid());
	market = marketQuote(); market.rows.resize(10);
	EXPECT_FALSE(market.valid());
	ThorExtended::State commands; commands.enabled = {ThorExtended::MARKET_SELL};
	EXPECT_FALSE(commands.valid());
	EXPECT_FALSE(ThorExtended::decode(std::array{2, 13, 0}));
	EXPECT_FALSE(ThorExtended::decode(std::array{1, 16, 0}));
	EXPECT_TRUE(ThorExtended::decode(std::array{1, 13, 6}));
	EXPECT_EQ(thorActionFromId(22), std::nullopt);
}

namespace
{
ThorTavern tavernOffers()
{
	ThorTavern value;
	value.selected = 12; value.cost = 2500; value.gold = 5000;
	value.controllable = value.canRecruit = value.canGuild = true;
	value.rows = {{12, 1, "First hero", "First details", 12, 0}, {34, 1, "Second hero", "Second details", 34, 1}, {87, 2, "Invited", ""}};
	return value;
}
}

TEST(ThorActionTavern, CompleteOfferInvitationRecruitmentAndParentJourney)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::TAVERN;
	context.nativeOwnerToken = &store;
	context.tavern = tavernOffers();
	context = store.publishNext(context);
	ASSERT_TRUE(context.tavern);
	EXPECT_EQ(store.publishNext(context).revision, context.revision);
	ThorActionRequest request;
	request.commandVersion = 1; request.revision = context.revision;
	request.commandId = ThorExtended::TAVERN_SELECT; request.targetId = 34;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	context.tavern->selected = 34;
	context = store.publishNext(context);
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	request.revision = context.revision; request.commandId = ThorExtended::TAVERN_INVITE; request.targetId = 87;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	context.tavern->invited = 87; context = store.publishNext(context);
	request.revision = context.revision; request.commandId = ThorExtended::TAVERN_RECRUIT; request.targetId = -1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	context.contextId = ThorContextIds::TOWN_WINDOW;
	context = store.publishNext(context);
	EXPECT_FALSE(context.tavern);
	request.revision = context.revision;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorActionTavern, CurrentMembershipAvailabilityAndOwnerAreRequired)
{
	ThorContextRecord context;
	context.revision = 7; context.contextId = ThorContextIds::TAVERN;
	context.nativeOwnerToken = &context; context.tavern = tavernOffers();
	ThorActionRequest request;
	request.revision = 7; request.commandVersion = 1;
	request.commandId = ThorExtended::TAVERN_INVITE; request.targetId = 12;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
	request.commandId = ThorExtended::TAVERN_SELECT; request.targetId = 87;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
	request.commandId = ThorExtended::TAVERN_RECRUIT; request.targetId = -1;
	context.tavern->controllable = context.tavern->canRecruit = false; context.tavern->reason = 1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
	request.commandId = ThorExtended::TAVERN_CLOSE;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	request.amount = 2;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.amount = -1; context.nativeOwnerToken = nullptr;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorActionTavern, MalformedPayloadsAndNamespaceIsolationFailClosed)
{
	auto value = tavernOffers(); ASSERT_TRUE(value.valid());
	value.rows.push_back(value.rows[0]); EXPECT_FALSE(value.valid());
	value = tavernOffers(); value.selected = 87; EXPECT_FALSE(value.valid());
	value = tavernOffers(); value.invited = 12; EXPECT_FALSE(value.valid());
	value = tavernOffers(); value.gold = 0; EXPECT_FALSE(value.valid());
	value = tavernOffers(); value.rows[0].flags = 4; EXPECT_FALSE(value.valid());
	value = tavernOffers(); value.rumor.assign(1025, 'x'); EXPECT_FALSE(value.valid());
	value = tavernOffers(); value.rows[0].name.assign(257, 'x'); EXPECT_FALSE(value.valid());
	value = tavernOffers(); value.rows[0].description.assign(1025, 'x'); EXPECT_FALSE(value.valid());
	value = tavernOffers(); EXPECT_FALSE(value.allows(ThorExtended::MARKET_CLOSE, -1));
	for(int command = ThorExtended::TAVERN_SELECT; command <= ThorExtended::TAVERN_CLOSE; ++command)
	{
		EXPECT_TRUE(ThorExtended::known(command));
		EXPECT_TRUE(ThorExtended::tavernCommand(command));
		EXPECT_FALSE(ThorExtended::marketCommand(command));
		ThorExtended::State battle; battle.enabled = {command}; EXPECT_FALSE(battle.valid());
	}
	EXPECT_FALSE(ThorExtended::decode(std::array{1, static_cast<int>(ThorExtended::ADVENTURE_SPELLBOOK) + 1, -1}));
	EXPECT_FALSE(ThorExtended::decode(std::array{1, static_cast<int>(ThorExtended::TAVERN_RECRUIT), 12}));
	EXPECT_TRUE(ThorExtended::decode(std::array{1, static_cast<int>(ThorExtended::TAVERN_SELECT), 34}));
	EXPECT_EQ(static_cast<int>(ThorExtended::TAVERN_SELECT), 19);
	EXPECT_EQ(static_cast<int>(ThorExtended::TAVERN_CLOSE), 23);
}

TEST(ThorActionTavern, ReviewTracksArmyInvitationPageAndVisibleArtwork)
{
	auto value = tavernOffers();
	value.rows[0].skillFrames = {5};
	value.rows[0].skills = {"Expert Archery"};
	value.rows[0].creatures = {22};
	value.rows[0].stacks = {"15 Elves"};
	for(int id = 88; id <= 91; ++id)
		value.rows.push_back({id, 2, "Replacement", "", id});
	EXPECT_TRUE(value.allows(ThorExtended::TAVERN_PAGE, 1));
	EXPECT_FALSE(value.allows(ThorExtended::TAVERN_PAGE, 2));
	EXPECT_FALSE(value.allows(ThorExtended::TAVERN_INVITE, -1));
	value.invited = 88;
	EXPECT_TRUE(value.allows(ThorExtended::TAVERN_INVITE, -1));
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::TAVERN;
	context.nativeOwnerToken = &store;
	context.tavern = value;
	const auto before = store.publishNext(context);
	auto keys = collectThorContextVisualAssetKeys(before);
	EXPECT_TRUE(std::count(keys.begin(), keys.end(), thorCreatureVisualAssetKey(22)));
	EXPECT_TRUE(std::count(keys.begin(), keys.end(), thorVisualAssetKey(ThorVisualAssetKind::SECONDARY_SKILL, 5)));
	EXPECT_TRUE(std::count(keys.begin(), keys.end(), thorVisualAssetKey(ThorVisualAssetKind::TAVERN_PORTRAIT, 12)));
	EXPECT_FALSE(std::count(keys.begin(), keys.end(), thorVisualAssetKey(ThorVisualAssetKind::TAVERN_PORTRAIT, 91)));
	context.tavern->page = 1;
	auto after = store.publishNext(context);
	EXPECT_GT(after.revision, before.revision);
	keys = collectThorContextVisualAssetKeys(after);
	EXPECT_TRUE(std::count(keys.begin(), keys.end(), thorVisualAssetKey(ThorVisualAssetKind::TAVERN_PORTRAIT, 91)));
	EXPECT_TRUE(std::count(keys.begin(), keys.end(), thorVisualAssetKey(ThorVisualAssetKind::TAVERN_PORTRAIT, 88)));
	EXPECT_FALSE(std::count(keys.begin(), keys.end(), thorVisualAssetKey(ThorVisualAssetKind::TAVERN_PORTRAIT, 89)));
	context.tavern->rows[0].stacks[0] = "14 Elves";
	EXPECT_GT(store.publishNext(context).revision, after.revision);
	value.rows[0].stacks.clear();
	EXPECT_FALSE(value.valid());
	value = tavernOffers();
	value.rows[1].position = 0;
	EXPECT_FALSE(value.valid());
}

TEST(ThorActionTavern, BoundedInvitationRosterAndWithdrawal)
{
	ThorTavern value;
	value.controllable = true;
	for(int id = 0; id < 256; ++id) value.rows.push_back({id, 2, "Invited", ""});
	ASSERT_TRUE(value.valid());
	EXPECT_FALSE(value.allows(ThorExtended::TAVERN_INVITE, 255));
	value.page = 63;
	EXPECT_TRUE(value.allows(ThorExtended::TAVERN_INVITE, 255));
	EXPECT_FALSE(value.allows(ThorExtended::TAVERN_INVITE, 256));
	value.rows.push_back({256, 2, "Overflow", ""});
	EXPECT_FALSE(value.valid());
	ThorContextStore store;
	ThorContextRecord context; context.contextId = ThorContextIds::TAVERN; context.tavern = value;
	EXPECT_FALSE(store.publishNext(context).tavern);
}

TEST(ThorActionTest, ServicePanelsValidatePurchaseResearchAndStaleContext)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::BLACKSMITH;
	context.nativeOwnerToken = &store;
	ThorTownServicePanel panel;
	panel.kind = 1; panel.owner = 42; panel.cost = 100; panel.gold = 200;
	panel.rows = {{4, 0, true, "Ballista", "Current offer"}};
	context.servicePanel = panel;
	const auto current = store.publishNext(context);
	ASSERT_TRUE(current.servicePanel);
	EXPECT_EQ(current.nativeOwnerToken, &store);
	EXPECT_EQ(store.publishNext(context).revision, current.revision);
	ThorActionRequest request;
	request.revision = current.revision;
	request.commandVersion = 1; request.commandId = ThorExtended::BLACKSMITH_BUY; request.targetId = 4;
	EXPECT_EQ(validateThorActionRequest(request,current),ThorActionValidation::VALID);
	request.targetId = 5;
	EXPECT_EQ(validateThorActionRequest(request,current),ThorActionValidation::UNAVAILABLE);
	request.targetId = 4; request.commandId = ThorExtended::GUILD_RESEARCH;
	EXPECT_EQ(validateThorActionRequest(request,current),ThorActionValidation::UNAVAILABLE);
	request.commandId = ThorExtended::BLACKSMITH_BUY;
	context.servicePanel->rows[0].actionable = false;
	const auto disabled = store.publishNext(context);
	EXPECT_GT(disabled.revision,current.revision);
	EXPECT_EQ(validateThorActionRequest(request,disabled),ThorActionValidation::STALE_REVISION);
	request.revision = disabled.revision;
	EXPECT_EQ(validateThorActionRequest(request,disabled),ThorActionValidation::UNAVAILABLE);
	request.commandId = ThorExtended::SERVICE_CLOSE; request.targetId = -1;
	EXPECT_EQ(validateThorActionRequest(request,disabled),ThorActionValidation::VALID);
	context.contextId = ThorContextIds::MAGE_GUILD;
	context.servicePanel->kind = 2; context.servicePanel->rows = {{10,1,true,"Spell","Description"}};
	const auto guild = store.publishNext(context);
	request.revision = guild.revision; request.commandId = ThorExtended::GUILD_RESEARCH; request.targetId = 10;
	EXPECT_EQ(validateThorActionRequest(request,guild),ThorActionValidation::VALID);
	request.sourceSlot = 0;
	EXPECT_EQ(validateThorActionRequest(request,guild),ThorActionValidation::INVALID_TARGET);
	request.sourceSlot = -1;
	context.contextId = ThorContextIds::TOWN_WINDOW;
	const auto parent = store.publishNext(context);
	EXPECT_FALSE(parent.servicePanel);
	request.revision = parent.revision;
	EXPECT_EQ(validateThorActionRequest(request,parent),ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorActionTest, ServicePanelBoundsIdentityAndNamespaceFailClosed)
{
	ThorTownServicePanel panel;
	panel.kind = 2; panel.owner = 42;
	EXPECT_TRUE(panel.valid()); // Empty/summary Guild still has Close.
	EXPECT_TRUE(panel.allows(ThorExtended::SERVICE_CLOSE,-1));
	panel.rows = {{10,1,true,"Spell","Details"},{10,2,false,"Duplicate",""}};
	EXPECT_FALSE(panel.valid());
	panel.rows.resize(1); panel.rows[0].description.resize(4097,'x');
	EXPECT_FALSE(panel.valid());
	panel.rows[0].description.clear(); panel.rows[0].level = 0;
	EXPECT_FALSE(panel.valid());
	panel.rows.resize(ThorTownServicePanel::MAX_ROWS+1);
	EXPECT_FALSE(panel.valid());
	panel.kind = 1; panel.rows = {{4,0,true,"Machine",""}}; panel.cost = 100; panel.gold = 99;
	EXPECT_FALSE(panel.valid());
	panel.rows[0].actionable = false;
	EXPECT_TRUE(panel.valid()); EXPECT_TRUE(panel.allows(ThorExtended::SERVICE_CLOSE,-1));
	for(int command = ThorExtended::BLACKSMITH_BUY; command <= ThorExtended::SERVICE_CLOSE; ++command)
	{
		EXPECT_TRUE(ThorExtended::known(command));
		EXPECT_FALSE(ThorExtended::tavernCommand(command));
		ThorExtended::State battle; battle.enabled = {command}; EXPECT_FALSE(battle.valid());
	}
	EXPECT_FALSE(ThorExtended::decode(std::array{1,24,-1}));
	EXPECT_FALSE(ThorExtended::decode(std::array{1,25,-1}));
	EXPECT_FALSE(ThorExtended::decode(std::array{1,26,0}));
	EXPECT_FALSE(ThorExtended::decode(std::array{1,27,-1}));
}

namespace
{
ThorSpellbook spellbookFixture()
{
	ThorSpellbook book;
	book.hero = 11; book.heroName = "Solmyr"; book.mana = 20;
	book.schools = {0, 7}; book.schoolNames = {"Air", "Custom"};
	book.rows = {{9, 2, 8, false, true, {0}, "View Air", "Description"},
		{18, 3, 12, true, false, {0, 7}, "Lightning", "Battle description"}};
	return book;
}
}

TEST(ThorActionSpellbook, NativeBoundariesAndNamespaceIsolation)
{
	auto book = spellbookFixture(); ASSERT_TRUE(book.valid());
	EXPECT_TRUE(book.allows(ThorExtended::SPELLBOOK_CAST, 9));
	EXPECT_FALSE(book.allows(ThorExtended::SPELLBOOK_CAST, 18));
	EXPECT_FALSE(book.allows(ThorExtended::SPELLBOOK_CAST, 900));
	EXPECT_TRUE(book.allows(ThorExtended::SPELLBOOK_CLOSE, -1));
	EXPECT_FALSE(book.allows(ThorExtended::SPELLBOOK_CLOSE, 9));
	EXPECT_FALSE(book.allows(ThorExtended::GUILD_RESEARCH, 9));
	EXPECT_TRUE(ThorExtended::decode(std::array{1, 27, 9}));
	EXPECT_TRUE(ThorExtended::decode(std::array{1, 28, -1}));
	EXPECT_FALSE(ThorExtended::decode(std::array{2, 27, 9}));
	EXPECT_FALSE(ThorExtended::decode(std::array{1, 27, -1}));
	for(int command : {27, 28})
	{
		ThorExtended::State battle; battle.enabled = {command}; EXPECT_FALSE(battle.valid());
		EXPECT_FALSE(ThorExtended::serviceCommand(command));
		EXPECT_TRUE(ThorExtended::spellbookCommand(command));
	}
}

TEST(ThorActionSpellbook, MalformedAndOversizedBooksFailClosed)
{
	auto book = spellbookFixture(); book.rows.push_back(book.rows[0]); EXPECT_FALSE(book.valid());
	book = spellbookFixture(); book.schools.push_back(0); book.schoolNames.push_back("Air"); EXPECT_FALSE(book.valid());
	book = spellbookFixture(); book.rows[0].schools = {99}; EXPECT_FALSE(book.valid());
	book = spellbookFixture(); book.rows[0].schools = {0, 0}; EXPECT_FALSE(book.valid());
	book = spellbookFixture(); book.rows[0].level = 6; EXPECT_FALSE(book.valid());
	book = spellbookFixture(); book.mana = 1; EXPECT_FALSE(book.valid());
	book = spellbookFixture(); book.battle = true; EXPECT_FALSE(book.valid());
	book = spellbookFixture(); book.rows[0].description.assign(4097, 'x'); EXPECT_FALSE(book.valid());
	book = spellbookFixture(); book.rows.resize(257); EXPECT_FALSE(book.valid());
	book = spellbookFixture(); book.hero = -1; EXPECT_FALSE(book.valid());
}

TEST(ThorActionSpellbook, OwnerRevisionAndPublishedTargetAreMandatory)
{
	ThorContextRecord context;
	context.contextId = ThorContextIds::SPELLBOOK; context.nativeOwnerToken = &context;
	context.revision = 91; context.spellbook = spellbookFixture();
	ThorActionRequest request; request.revision = 91; request.commandVersion = 1;
	request.commandId = ThorExtended::SPELLBOOK_CAST; request.targetId = 9;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::VALID);
	request.revision = 90;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::STALE_REVISION);
	request.revision = 91; request.targetId = 18;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::UNAVAILABLE);
	request.targetId = 9; request.amount = 1;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::INVALID_TARGET);
	request.amount = -1; context.contextId = ThorContextIds::MAGE_GUILD;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
	context.contextId = ThorContextIds::SPELLBOOK; context.nativeOwnerToken = nullptr;
	EXPECT_EQ(validateThorActionRequest(request, context), ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorActionSpellbook, PublicationTracksManaEligibilityAndOwner)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::SPELLBOOK; context.nativeOwnerToken = &context;
	context.spellbook = spellbookFixture();
	const auto first = store.publishNext(context);
	ASSERT_TRUE(first.spellbook); EXPECT_EQ(first.nativeOwnerToken, &context);
	EXPECT_EQ(store.publishNext(context).revision, first.revision);
	context.spellbook->mana = 19;
	const auto second = store.publishNext(context); EXPECT_GT(second.revision, first.revision);
	context.spellbook->rows[0].castable = false;
	EXPECT_GT(store.publishNext(context).revision, second.revision);
	context.contextId = ThorContextIds::UNKNOWN;
	EXPECT_FALSE(store.publishNext(context).spellbook);
}

TEST(ThorActionSpellbook, AdventureEntryIsContextQualifiedAndRevisionBound)
{
	ThorContextStore store;
	ThorContextRecord context; context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.extendedCommands.enabled = {ThorExtended::ADVENTURE_SPELLBOOK, ThorExtended::RETREAT};
	context.extendedCommands.active = {ThorExtended::RETREAT};
	const auto published = store.publishNext(context);
	EXPECT_TRUE(published.extendedCommands.allows(ThorExtended::ADVENTURE_SPELLBOOK));
	EXPECT_FALSE(published.extendedCommands.allows(ThorExtended::RETREAT));
	EXPECT_TRUE(published.extendedCommands.active.empty());
	ThorActionRequest request; request.revision = published.revision;
	request.commandVersion = 1; request.commandId = ThorExtended::ADVENTURE_SPELLBOOK;
	EXPECT_EQ(validateThorActionRequest(request, published), ThorActionValidation::VALID);
	request.targetId = 1;
	EXPECT_EQ(validateThorActionRequest(request, published), ThorActionValidation::UNKNOWN_ACTION);
	request.targetId = -1; --request.revision;
	EXPECT_EQ(validateThorActionRequest(request, published), ThorActionValidation::STALE_REVISION);
	context.contextId = ThorContextIds::BATTLE;
	const auto battle = store.publishNext(context);
	EXPECT_FALSE(battle.extendedCommands.allows(ThorExtended::ADVENTURE_SPELLBOOK));
	request.revision = battle.revision;
	EXPECT_EQ(validateThorActionRequest(request, battle), ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorActionTown, EnterRequiresSelectedOwnedRosterIdentityAndCurrentAdventureRevision)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.towns = {{5, "A", true}, {7, "B", false}};
	context.extendedCommands.enabled = {ThorExtended::ENTER_TOWN};
	const auto published = store.publishNext(context);
	ThorActionRequest request;
	request.revision = published.revision;
	request.commandVersion = ThorExtended::VERSION;
	request.commandId = ThorExtended::ENTER_TOWN;
	request.targetId = 5;
	EXPECT_EQ(validateThorActionRequest(request, published), ThorActionValidation::VALID);
	request.targetId = 7;
	EXPECT_EQ(validateThorActionRequest(request, published), ThorActionValidation::INVALID_TARGET);
	request.targetId = -1;
	EXPECT_EQ(validateThorActionRequest(request, published), ThorActionValidation::UNKNOWN_ACTION);
	request.targetId = 5;
	context.towns[0].built = 1;
	auto changed = store.publishNext(context);
	EXPECT_EQ(validateThorActionRequest(request, changed), ThorActionValidation::STALE_REVISION);
	context.extendedCommands = {};
	changed = store.publishNext(context);
	request.revision = changed.revision;
	EXPECT_EQ(validateThorActionRequest(request, changed), ThorActionValidation::UNAVAILABLE);
	context.contextId = ThorContextIds::BATTLE;
	context.extendedCommands.enabled = {ThorExtended::ENTER_TOWN};
	changed = store.publishNext(context);
	EXPECT_FALSE(changed.extendedCommands.allows(ThorExtended::ENTER_TOWN));
	request.revision = changed.revision;
	EXPECT_EQ(validateThorActionRequest(request, changed), ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorActionTown, GameMenuRequiresLiveAdventureOrBattleOwner)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.extendedCommands.enabled = {ThorExtended::GAME_MENU};
	const auto current = store.publishNext(context);
	ThorActionRequest request;
	request.revision = current.revision;
	request.commandVersion = ThorExtended::VERSION;
	request.commandId = ThorExtended::GAME_MENU;
	request.targetId = -1;
	EXPECT_EQ(validateThorActionRequest(request, current), ThorActionValidation::VALID);
	request.targetId = 3;
	EXPECT_EQ(validateThorActionRequest(request, current), ThorActionValidation::UNKNOWN_ACTION);
	request.targetId = -1;
	context.contextId = ThorContextIds::BATTLE;
	const auto battle = store.publishNext(context);
	EXPECT_TRUE(battle.extendedCommands.allows(ThorExtended::GAME_MENU));
	EXPECT_EQ(validateThorActionRequest(request, battle), ThorActionValidation::STALE_REVISION);
	request.revision = battle.revision;
	EXPECT_EQ(validateThorActionRequest(request, battle), ThorActionValidation::WRONG_CONTEXT);
}

TEST(ThorContextConstruction, BrowserIdentityAndResourceChangesInvalidateReview)
{
	ThorContextStore store;
	ThorContextRecord context;
	context.contextId = ThorContextIds::TOWN_HALL;
	context.actionSubjectId = 1;
	context.browserPageCount = 1;
	context.browserEntries = {{7, "Hall", true, false}};
	context.browserNativeKeys = {"7"};
	context.construction = ThorConstruction{2, {{6, 2000, "Gold"}}, {{7, "Ready", "Income", {1000}}}};
	const auto first = store.publishNext(context);
	ASSERT_TRUE(first.construction);
	context.construction->resources.front().have = 1900;
	EXPECT_GT(store.publishNext(context).revision, first.revision);
	context.construction->rows.front().building = 8;
	EXPECT_FALSE(store.publishNext(context).construction);
	context.construction->rows.front().costs.clear();
	EXPECT_FALSE(context.construction->valid());
}
