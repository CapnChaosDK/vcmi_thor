/*
 * GameEngine.cpp, part of VCMI engine
 *
 * Authors: listed in file AUTHORS in main folder
 *
 * License: GNU General Public License v2.0 or later
 * Full text of license available in license.txt file, in main folder
 *
 */
#include "StdInc.h"
#include "GameEngine.h"
#include "GameLibrary.h"
#include "Discord.h"

#include "gui/CIntObject.h"
#include "gui/CursorHandler.h"
#include "gui/ShortcutHandler.h"
#include "gui/FramerateManager.h"
#include "gui/WindowHandler.h"
#include "gui/EventDispatcher.h"
#include "events/InputHandler.h"

#include "media/CMusicHandler.h"
#include "media/CSoundHandler.h"
#include "media/CVideoHandler.h"
#include "media/CEmptyVideoPlayer.h"

#include "adventureMap/AdventureMapInterface.h"
#include "render/Canvas.h"
#include "render/Colors.h"
#include "render/IFont.h"
#include "render/EFont.h"
#include "render/ScreenHandler.h"
#include "render/RenderHandler.h"
#include "GameEngineUser.h"
#include "battle/BattleInterface.h"
#include "battle/BattleWindow.h"
#include "battle/BattleResultWindow.h"
#include "CPlayerInterface.h"

#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
#include "windows/CExchangeWindow.h"
#include "windows/CHeroWindow.h"
#include "windows/CCastleInterface.h"
#include "windows/CSpellWindow.h"
#include "windows/CJournalWindow.h"
#include "windows/CPuzzleWindow.h"
#include "windows/GUIClasses.h"
#include "windows/QuickRecruitmentWindow.h"
#include "windows/CMarketWindow.h"
#include "lobby/CLobbyScreen.h"
#include "lobby/CBonusSelection.h"
#include "mainmenu/CMainMenu.h"
#include "mainmenu/CCampaignScreen.h"
#include "mainmenu/CHighScoreScreen.h"
#include "windows/InfoWindows.h"
#include "windows/CCreatureWindow.h"
#include "windows/CKingdomInterface.h"
#include "windows/settings/SettingsMainWindow.h"
#include "lobby/CSavingScreen.h"
#endif

#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
#include "../lib/CAndroidVMHelper.h"
#include "../lib/ScopeGuard.h"
#include "../lib/thor/ThorAction.h"
#include "../lib/thor/ThorContext.h"
#endif

#include "../lib/AsyncRunner.h"
#include "../lib/CConfigHandler.h"
#include "../lib/texts/TextOperations.h"
#include "../lib/texts/CGeneralTextHandler.h"

std::unique_ptr<GameEngine> ENGINE;

static thread_local bool inGuiThread = false;

ObjectConstruction::ObjectConstruction(CIntObject *obj)
{
	ENGINE->createdObj.push_front(obj);
	ENGINE->captureChildren = true;
}

ObjectConstruction::~ObjectConstruction()
{
	assert(!ENGINE->createdObj.empty());
	ENGINE->createdObj.pop_front();
	ENGINE->captureChildren = !ENGINE->createdObj.empty();
}

GameEngine::GameEngine()
	: captureChildren(false)
	, fakeStatusBar(std::make_shared<EmptyStatusBar>())
{
	inGuiThread = true;

	eventDispatcherInstance = std::make_unique<EventDispatcher>();
	windowHandlerInstance = std::make_unique<WindowHandler>();
	screenHandlerInstance = std::make_unique<ScreenHandler>();
	renderHandlerInstance = std::make_unique<RenderHandler>();
	shortcutsHandlerInstance = std::make_unique<ShortcutHandler>();
	inputHandlerInstance = std::make_unique<InputHandler>(); // Must be after windowHandlerInstance and shortcutsHandlerInstance
	framerateManagerInstance = std::make_unique<FramerateManager>(settings["video"]["targetfps"].Integer());

	discordInstance = std::make_unique<Discord>();

#ifndef ENABLE_VIDEO
	videoPlayerInstance = std::make_unique<CEmptyVideoPlayer>();
#else
	if (settings["session"]["disableVideo"].Bool())
		videoPlayerInstance = std::make_unique<CEmptyVideoPlayer>();
	else
		videoPlayerInstance = std::make_unique<CVideoPlayer>();
#endif

	soundPlayerInstance = std::make_unique<CSoundHandler>();
	musicPlayerInstance = std::make_unique<CMusicHandler>();
	sound().setVolume(settings["general"]["sound"].Integer());
	music().setVolume(settings["general"]["music"].Integer());
	cursorHandlerInstance = std::make_unique<CursorHandler>();

	asyncTasks = std::make_unique<AsyncRunner>();
}

void GameEngine::handleEvents()
{
	events().dispatchTimer(framerate().consumeElapsedMilliseconds());

	//player interface may want special event handling
	if(engineUser->capturedAllEvents())
		return;

	input().processEvents();
}

void GameEngine::fakeMouseMove()
{
	dispatchMainThread([](){
		ENGINE->events().dispatchMouseMoved(Point(0, 0), ENGINE->getCursorPosition());
	});
}

[[noreturn]] void GameEngine::mainLoop()
{
	for (;;)
	{
		input().fetchEvents();

		// A frame with nothing new to show would still hold interfaceMutex, which is the lock the
		// network thread needs to produce the next one. The time bound is only a safety net.
		const auto now = std::chrono::steady_clock::now();

		if(!engineUser->wantsFrameRendered() && now - lastFrameRendered < maxFrameSkipDuration)
		{
			// Nothing to show yet - sleep 1ms, just enough to stop the SDL_PollEvent busy-spin.
			// Not framerateDelay(): it pads to a full frame every call, delaying the netpack
			// this skip exists to keep fast.
			std::this_thread::sleep_for(std::chrono::milliseconds(1));
			continue;
		}

		lastFrameRendered = now;
		updateFrame();
		screenHandlerInstance->presentScreenTexture();
		framerate().framerateDelay(); // holds a constant FPS
	}
}

void GameEngine::updateFrame()
{
	std::scoped_lock interfaceLock(ENGINE->interfaceMutex);

	// under the lock: netpacks load and re-cache the same assets from the network thread
	renderHandler().reclaimEvictedAssets();

	engineUser->onUpdate();

#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
	if(adventureInt)
		adventureInt->updateThorActionState();
	if(auto buildWindow = windows().topWindow<CBuildWindow>())
		buildWindow->updateThorContext();
	if(auto quickRecruitment = windows().topWindow<QuickRecruitmentWindow>())
		quickRecruitment->refreshThorNativeState();
	else if(auto dwellingRecruitment = windows().topWindow<CRecruitmentWindow>())
		dwellingRecruitment->refreshThorNativeState();
	if(auto saving = windows().topWindow<CSavingScreen>())
		saving->publishThorContext(false);
	if(auto picker = windows().topWindow<CObjectListWindow>())
		picker->refreshThorDestination();
	if(auto journal = windows().topWindow<JournalWindow>()) journal->refreshThorReference();
	if(auto puzzle = windows().topWindow<CPuzzleWindow>()) puzzle->refreshThorReference();
	if(auto shipyard = windows().topWindow<CShipyardWindow>()) shipyard->refreshThorShipyard();
	if(auto level = windows().topWindow<CLevelWindow>()) level->refreshThorLevel();
	if(auto commander = windows().topWindow<CStackWindow>()) commander->refreshThorCommander();
	if(auto kingdom = windows().topWindow<CKingdomInterface>()) kingdom->refreshThorKingdom();
	if(auto university = windows().topWindow<CUniversityWindow>()) university->refreshThorUniversity();
	if(auto confirmation = windows().topWindow<CUnivConfirmWindow>()) confirmation->refreshThorUniversityConfirm();
	if(auto garrison = windows().topWindow<CGarrisonWindow>()) garrison->refreshThorJoining();
	if(auto transformer = windows().topWindow<CTransformerWindow>()) transformer->refreshThorTransformer();
	if(auto book = windows().topWindow<CSpellWindow>())
		book->refreshThorSpellbook();
	if(auto blacksmith = windows().topWindow<CBlacksmithDialog>())
		blacksmith->refreshThorService();
	if(auto guild = windows().topWindow<CMageGuildScreen>())
		guild->refreshThorService();
	if(auto tavern = windows().topWindow<CTavernWindow>())
		tavern->refreshThorTavern();
	if(auto market = windows().topWindow<CMarketWindow>())
		market->refreshThorMarket();
	if(auto battleWindow = windows().topWindow<BattleWindow>())
		battleWindow->updateThorActionState();
	while(const auto request = thorActionQueue().pop())
	{
		const auto context = thorContextStore().snapshot();
		bool executed = false;
		const auto notifyDialogRejection = vstd::makeScopeGuard([&]
		{
			if(!executed && request->revision == context.revision
				&& thorContextStore().snapshot().revision == request->revision
				&& (context.contextId == ThorContextIds::ENCOUNTER_CHOICE
					|| context.contextId == ThorContextIds::KINGDOM_OVERVIEW
					|| context.contextId == ThorContextIds::DIALOG_CONFIRMATION
					|| context.contextId == ThorContextIds::DIALOG_INFORMATION
					|| context.contextId == ThorContextIds::BATTLE_RESULT
					|| context.contextId == ThorContextIds::THIEVES_GUILD))
				CAndroidVMHelper().rejectThorDialogAction(request->revision, request->action);
		});
		switch(validateThorActionRequest(*request, context))
		{
		case ThorActionValidation::UNKNOWN_ACTION:
			logGlobal->debug("Thor action rejected: unknown action %d", static_cast<int>(request->action));
			continue;
		case ThorActionValidation::STALE_REVISION:
			logGlobal->debug("Thor action rejected: stale revision %llu", static_cast<unsigned long long>(request->revision));
			continue;
		case ThorActionValidation::WRONG_CONTEXT:
			logGlobal->debug("Thor action rejected: wrong context");
			continue;
		case ThorActionValidation::UNAVAILABLE:
			logGlobal->debug("Thor action rejected: unavailable action %d", static_cast<int>(request->action));
			continue;
		case ThorActionValidation::INVALID_TARGET:
			logGlobal->debug("Thor action rejected: invalid target %d", request->targetId);
			if(context.contextId == ThorContextIds::HERO_MEETING)
			{
				auto exchangeWindow = windows().topWindow<CExchangeWindow>();
				if(exchangeWindow && exchangeWindow->matchesThorContext(context))
				{
					// Android has already disabled its local controls for this current-revision request.
					exchangeWindow->updateThorActionState(true);
					exchangeWindow->updateThorActionState();
				}
			}
			continue;
		case ThorActionValidation::VALID:
			break;
		}
		if(request->commandVersion != 0 && ThorExtended::playerCommand(request->commandId))
		{
			auto lobby = windows().topWindow<CLobbyScreen>();
			if(lobby && context.nativeOwnerToken == lobby.get())
				executed = lobby->executeThorPlayerCommand(*request);
		}
		else if(request->commandVersion != 0 && (request->commandId == ThorExtended::ADVENTURE_SPELLBOOK
			|| (request->commandId == ThorExtended::GAME_MENU && context.contextId == ThorContextIds::ADVENTURE_MAP)
			|| request->commandId == ThorExtended::ENTER_TOWN))
		{
			if(adventureInt) executed = adventureInt->executeThorAdventureEntry(*request);
		}
		else if(request->commandVersion != 0 && ThorExtended::referenceCommand(request->commandId))
		{
			if(auto journal = windows().topWindow<JournalWindow>(); journal && context.nativeOwnerToken == journal.get())
				executed = journal->executeThorReference(*request);
			else if(auto puzzle = windows().topWindow<CPuzzleWindow>(); puzzle && context.nativeOwnerToken == puzzle.get())
				executed = puzzle->executeThorReference(*request);
		}
		else if(request->commandVersion != 0 && ThorExtended::spellbookCommand(request->commandId))
		{
			auto book = windows().topWindow<CSpellWindow>();
			if(book && context.nativeOwnerToken == book.get()) executed = book->executeThorSpellbook(*request);
		}
		else if(request->commandVersion != 0 && ThorExtended::serviceCommand(request->commandId))
		{
			if(auto blacksmith = windows().topWindow<CBlacksmithDialog>(); blacksmith && context.nativeOwnerToken == blacksmith.get())
				executed = blacksmith->executeThorService(*request);
			else if(auto guild = windows().topWindow<CMageGuildScreen>(); guild && context.nativeOwnerToken == guild.get())
				executed = guild->executeThorService(*request);
		}
		else if(request->commandVersion != 0 && ThorExtended::tavernCommand(request->commandId))
		{
			auto tavern = windows().topWindow<CTavernWindow>();
			if(tavern && context.nativeOwnerToken == tavern.get())
				executed = tavern->executeThorTavern(*request);
		}
		else if(request->commandVersion != 0 && ThorExtended::marketCommand(request->commandId))
		{
			auto market = windows().topWindow<CMarketWindow>();
			if(market && context.nativeOwnerToken == market.get())
				executed = market->executeThorMarket(*request);
		}
		else if(request->commandVersion != 0)
		{
			auto battleWindow = windows().topWindow<BattleWindow>();
			if(!battleWindow || context.nativeOwnerToken != battleWindow.get())
				continue;
			battleWindow->updateThorActionState();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
				continue;
			executed = battleWindow->executeThorCommand(request->commandId);
		}
		else if(context.contextId == ThorContextIds::ADVENTURE_MAP)
		{
			if(!adventureInt || !adventureInt->isActive()
				|| windows().topWindow<AdventureMapInterface>() != adventureInt)
			{
				logGlobal->debug("Thor action rejected: inactive Adventure Map");
				continue;
			}
			adventureInt->updateThorActionState();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
			{
				logGlobal->debug("Thor action rejected: Adventure state changed");
				continue;
			}
			if(request->action == ThorAction::ADVENTURE_PLAN_ROUTE || request->action == ThorAction::ADVENTURE_ROUTE_COMMAND
				|| request->action == ThorAction::MOVE_HERO)
				executed = adventureInt->executeThorMovementAction(*request);
			else if(request->action == ThorAction::ADVENTURE_CENTER_VIEW || request->action == ThorAction::ADVENTURE_SET_MAP_LEVEL)
				executed = adventureInt->executeThorMapAction(*request);
			else if(request->action == ThorAction::SELECT_HERO)
				executed = adventureInt->getAdventureShortcuts().selectThorHero(request->targetId);
			else if(request->action == ThorAction::SELECT_TOWN)
				executed = adventureInt->getAdventureShortcuts().selectThorTown(request->targetId);
			else
				executed = adventureInt->getAdventureShortcuts().executeThorAction(request->action);
			if(executed)
				adventureInt->updateThorActionState(true);
		}
		else if(context.contextId == ThorContextIds::HERO_MEETING)
		{
			auto exchangeWindow = windows().topWindow<CExchangeWindow>();
			if(!exchangeWindow || !exchangeWindow->matchesThorContext(context))
			{
				logGlobal->debug("Thor action rejected: inactive Hero Meeting");
				continue;
			}
			exchangeWindow->updateThorActionState();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
			{
				logGlobal->debug("Thor action rejected: Hero Meeting state changed");
				continue;
			}
			executed = exchangeWindow->executeThorAction(*request);
		}
		else if(context.contextId == ThorContextIds::HERO_WINDOW || context.contextId == ThorContextIds::TOWN_WINDOW)
		{
			if(context.contextId == ThorContextIds::HERO_WINDOW)
			{
				auto heroWindow = windows().topWindow<CHeroWindow>();
				if(!heroWindow || !heroWindow->matchesThorContext(context))
					continue;
				heroWindow->updateThorActionState();
				if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
					continue;
				executed = heroWindow->executeThorAction(*request);
			}
			else
			{
				auto townWindow = windows().topWindow<CCastleInterface>();
				if(!townWindow || !townWindow->matchesThorContext(context))
					continue;
				townWindow->updateThorActionState();
				if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
					continue;
				executed = townWindow->executeThorAction(*request);
			}
		}
		else if(context.contextId == ThorContextIds::CAMPAIGN_BONUS_SELECTION)
		{
			auto bonusWindow = windows().topWindow<CBonusSelection>();
			if(!bonusWindow || !bonusWindow->matchesThorContext(context))
			{
				logGlobal->debug("Thor action rejected: inactive campaign bonus selection");
				continue;
			}
			bonusWindow->publishThorContext();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
			{
				logGlobal->debug("Thor action rejected: campaign selection state changed");
				continue;
			}
			executed = bonusWindow->executeThorAction(*request);
		}
		else if(context.contextId == ThorContextIds::CAMPAIGN_BROWSER)
		{
			auto campaignWindow = windows().topWindow<CCampaignScreen>();
			if(!campaignWindow)
				continue;
			executed = campaignWindow->executeThorAction(*request);
		}
		else if(context.contextId == ThorContextIds::LOBBY_NEW_GAME_SCENARIO
			|| context.contextId == ThorContextIds::LOBBY_LOAD_GAME_SCENARIO)
		{
			auto lobbyWindow = windows().topWindow<CLobbyScreen>();
			if(!lobbyWindow || !lobbyWindow->matchesThorContext(context))
			{
				logGlobal->debug("Thor action rejected: inactive scenario/load lobby");
				continue;
			}
			executed = lobbyWindow->executeThorAction(*request);
		}
		else if(context.contextId == ThorContextIds::HIGH_SCORES)
		{
			auto highScoreWindow = windows().topWindow<CHighScoreScreen>();
			if(!highScoreWindow || !highScoreWindow->matchesThorContext(context))
				continue;
			highScoreWindow->publishThorContext();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
				continue;
			executed = highScoreWindow->executeThorAction(request->action);
		}
		else if(context.contextId == ThorContextIds::MULTI_MODE_NEW_GAME
			|| context.contextId == ThorContextIds::MULTI_MODE_LOAD_GAME)
		{
			auto multiMode = windows().topWindow<CMultiMode>();
			if(!multiMode || !multiMode->matchesThorContext(context))
				continue;
			multiMode->publishThorContext();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
				continue;
			executed = multiMode->executeThorAction(request->action);
		}
		else if(context.contextId == ThorContextIds::MULTI_PLAYERS_NEW_GAME
			|| context.contextId == ThorContextIds::MULTI_PLAYERS_LOAD_GAME)
		{
			auto playersWindow = windows().topWindow<CMultiPlayers>();
			if(!playersWindow || !playersWindow->matchesThorContext(context))
				continue;
			playersWindow->publishThorContext();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
				continue;
			executed = playersWindow->executeThorAction(request->action);
		}
		else if(context.contextId == ThorContextIds::JOIN_SCREEN_NEW_GAME
			|| context.contextId == ThorContextIds::JOIN_SCREEN_LOAD_GAME)
		{
			auto joinWindow = windows().topWindow<JoinScreen>();
			if(!joinWindow || !joinWindow->matchesThorContext(context))
				continue;
			joinWindow->publishThorContext();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
				continue;
			executed = joinWindow->executeThorAction(request->action);
		}
		else if(context.contextId == ThorContextIds::SIMPLE_JOIN)
		{
			auto joinWindow = windows().topWindow<CSimpleJoinScreen>();
			if(!joinWindow || !joinWindow->matchesThorContext(context))
				continue;
			joinWindow->publishThorContext();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
				continue;
			executed = joinWindow->executeThorAction(request->action);
		}
		else if(context.contextId == ThorContextIds::SAVE_GAME)
		{
			auto owner = windows().topWindow<CSavingScreen>();
			if(owner && context.nativeOwnerToken == owner.get()) executed = owner->executeThorAction(*request);
		}
		else if(context.contextId == ThorContextIds::SETTINGS)
		{
			auto owner = windows().topWindow<SettingsMainWindow>();
			if(!owner || !owner->matchesThorContext(context)) continue;
			executed = owner->executeThorAction(*request);
		}
		else if(context.contextId == ThorContextIds::ENCOUNTER_CHOICE)
		{
			if(auto choice = windows().topWindow<CSelWindow>(); choice && context.nativeOwnerToken == choice.get())
				executed = choice->executeThorEncounter(*request);
			else if(auto picker = windows().topWindow<CObjectListWindow>(); picker && context.nativeOwnerToken == picker.get())
				executed = picker->executeThorListAction(*request);
			else if(auto level = windows().topWindow<CLevelWindow>(); level && context.nativeOwnerToken == level.get())
				executed = level->executeThorLevel(*request);
			else if(auto commander = windows().topWindow<CStackWindow>(); commander && context.nativeOwnerToken == commander.get())
				executed = commander->executeThorCommander(*request);
			else if(auto university = windows().topWindow<CUniversityWindow>(); university && context.nativeOwnerToken == university.get())
				executed = university->executeThorUniversity(*request);
			else if(auto garrison = windows().topWindow<CGarrisonWindow>(); garrison && context.nativeOwnerToken == garrison.get())
				executed = garrison->executeThorJoining(*request);
			else if(auto transformer = windows().topWindow<CTransformerWindow>(); transformer && context.nativeOwnerToken == transformer.get())
				executed = transformer->executeThorTransformer(*request);
			else if(auto market = windows().topWindow<CMarketWindow>(); market && context.nativeOwnerToken == market.get())
				executed = market->executeThorSpecialMarket(*request);
		}
		else if(context.contextId == ThorContextIds::KINGDOM_OVERVIEW)
		{
			if(auto kingdom = windows().topWindow<CKingdomInterface>(); kingdom && context.nativeOwnerToken == kingdom.get())
				executed = kingdom->executeThorKingdom(*request);
		}
		else if(context.contextId == ThorContextIds::SETTINGS_SELECTION)
		{
			auto owner = windows().topWindow<CObjectListWindow>();
			if(!owner || !owner->matchesThorListContext(context)) continue;
			executed = owner->executeThorListAction(*request);
		}
		else if(context.contextId == ThorContextIds::DIALOG_CONFIRMATION
			|| context.contextId == ThorContextIds::DIALOG_INFORMATION
			|| context.contextId == ThorContextIds::MENU_QUIT_CONFIRMATION
			|| context.contextId == ThorContextIds::HIGH_SCORE_RESET_CONFIRMATION
			|| context.contextId == ThorContextIds::TUTORIAL_MISSING_DIALOG)
		{
			auto infoWindow = windows().topWindow<CInfoWindow>();
			if(!infoWindow || !infoWindow->matchesThorMenuModalContext(context))
				continue;
			infoWindow->publishThorMenuModalContext();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
				continue;
			executed = infoWindow->executeThorMenuModalAction(request->action);
		}
		else if(thorMainMenuChoice(context.contextId, request->action))
		{
			auto menuWindow = windows().topWindow<CMenuScreen>();
			if(!menuWindow || !menuWindow->matchesThorContext(context))
			{
				logGlobal->debug("Thor action rejected: inactive Main Menu");
				continue;
			}
			menuWindow->publishThorContext();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
			{
				logGlobal->debug("Thor action rejected: Main Menu state changed");
				continue;
			}
			executed = menuWindow->executeThorAction(request->action);
		}
		else if(context.contextId == ThorContextIds::TOWN_HALL)
		{
			auto hallWindow = windows().topWindow<CHallInterface>();
			if(!hallWindow || !hallWindow->matchesThorContext(context))
			{
				logGlobal->debug("Thor action rejected: inactive Town Hall");
				continue;
			}
			executed = hallWindow->executeThorAction(*request);
		}
		else if(context.contextId == ThorContextIds::THIEVES_GUILD)
		{
			auto guild = windows().topWindow<CThievesGuildWindow>();
			if(guild && context.nativeOwnerToken == guild.get())
				executed = guild->executeThorGuildRankings(*request);
		}
		else if(context.contextId == ThorContextIds::BATTLE_RESULT)
		{
			auto result = windows().topWindow<BattleResultWindow>();
			if(result && context.nativeOwnerToken == result.get())
				executed = result->executeThorResult(*request);
		}
		else if(context.contextId == ThorContextIds::SHIPYARD)
		{
			auto shipyard = windows().topWindow<CShipyardWindow>();
			if(shipyard && context.nativeOwnerToken == shipyard.get())
				executed = shipyard->executeThorShipyard(*request);
		}
		else if(context.contextId == ThorContextIds::BUILD_CONFIRMATION)
		{
			if(auto university = windows().topWindow<CUnivConfirmWindow>(); university && context.nativeOwnerToken == university.get())
			{
				executed = university->executeThorUniversityConfirm(*request);
			}
			else
			{
				auto buildWindow = windows().topWindow<CBuildWindow>();
				if(!buildWindow || !buildWindow->matchesThorContext(context))
					continue;
				executed = buildWindow->executeThorAction(*request);
			}
		}
		else if(context.contextId == ThorContextIds::TOWN_RECRUITMENT_QUICK)
		{
			auto recruitmentWindow = windows().topWindow<QuickRecruitmentWindow>();
			if(!recruitmentWindow || !recruitmentWindow->matchesThorContext(context))
			{
				logGlobal->debug("Thor action rejected: inactive quick Town recruitment");
				continue;
			}
			recruitmentWindow->refreshThorNativeState();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
			{
				logGlobal->debug("Thor action rejected: quick recruitment state changed");
				continue;
			}
			executed = recruitmentWindow->executeThorAction(*request);
		}
		else if(context.contextId == ThorContextIds::TOWN_RECRUITMENT_DWELLING
			|| context.contextId == ThorContextIds::ADVENTURE_RECRUITMENT)
		{
			auto recruitmentWindow = windows().topWindow<CRecruitmentWindow>();
			if(!recruitmentWindow || !recruitmentWindow->matchesThorContext(context))
			{
				logGlobal->debug("Thor action rejected: inactive Town dwelling recruitment");
				continue;
			}
			recruitmentWindow->refreshThorNativeState();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
			{
				logGlobal->debug("Thor action rejected: dwelling recruitment state changed");
				continue;
			}
			executed = recruitmentWindow->executeThorAction(*request);
		}
		else
		{
			auto battleInterface = CPlayerInterface::battleInt;
			auto battleWindow = battleInterface ? battleInterface->windowObject : nullptr;
			if(!battleWindow || !battleWindow->matchesThorContext(context.contextId))
			{
				logGlobal->debug("Thor action rejected: inactive Battle Window");
				continue;
			}
			battleWindow->updateThorActionState();
			if(validateThorActionRequest(*request, thorContextStore().snapshot()) != ThorActionValidation::VALID)
			{
				logGlobal->debug("Thor action rejected: Battle state changed");
				continue;
			}
			executed = battleWindow->executeThorAction(request->action);
		}

		if(!executed)
		{
			logGlobal->debug("Thor action rejected: availability changed");
			continue;
		}
		if(request->commandVersion != 0)
		{
			if(request->commandId != ThorExtended::MARKET_TRADE && !ThorExtended::tavernCommand(request->commandId) && !ThorExtended::serviceCommand(request->commandId) && !ThorExtended::spellbookCommand(request->commandId))
				CAndroidVMHelper().acknowledgeThorCommand(request->revision, request->commandId);
		}
		else if(!isThorActionHapticDeferredUntilServerResult(request->action))
		{
			if(const auto acceptance = thorActionAcceptance(*request, ThorActionValidation::VALID, executed))
				CAndroidVMHelper().acknowledgeThorAction(acceptance->revision, acceptance->action);
		}

		logGlobal->debug("Thor action executed: %d", static_cast<int>(request->action));
		thorActionQueue().clear();
		break;
	}
	if(auto lobbyWindow = windows().topWindow<CLobbyScreen>())
		lobbyWindow->refreshThorActionAvailability();
#endif

	handleEvents();

	// before the redraw, so that a window that was only covered can reclaim its layer
	screenHandlerInstance->clearReleasedLayers();

	windows().simpleRedraw();

	if (settings["video"]["performanceOverlay"]["show"].Bool())
		drawPerformanceOverlay();

	screenHandlerInstance->updateScreenTexture();

	windows().onFrameRendered();
	ENGINE->cursor().update();
}

GameEngine::~GameEngine()
{
	// enforce deletion order on shutdown
	// all UI elements including adventure map must be destroyed before Gui Handler
	// proper solution would be removal of adventureInt global
	adventureInt.reset();
}

ShortcutHandler & GameEngine::shortcuts()
{
	assert(shortcutsHandlerInstance);
	return *shortcutsHandlerInstance;
}

FramerateManager & GameEngine::framerate()
{
	assert(framerateManagerInstance);
	return *framerateManagerInstance;
}

bool GameEngine::isKeyboardCtrlDown() const
{
	return inputHandlerInstance->isKeyboardCtrlDown();
}

bool GameEngine::isKeyboardCmdDown() const
{
	return inputHandlerInstance->isKeyboardCmdDown();
}

bool GameEngine::isKeyboardAltDown() const
{
	return inputHandlerInstance->isKeyboardAltDown();
}

bool GameEngine::isKeyboardShiftDown() const
{
	return inputHandlerInstance->isKeyboardShiftDown();
}

const Point & GameEngine::getCursorPosition() const
{
	return inputHandlerInstance->getCursorPosition();
}

Point GameEngine::screenDimensions() const
{
	return screenHandlerInstance->getLogicalResolution();
}

bool GameEngine::isRoeData() const
{
	return LIBRARY->isRoeData();
}

bool GameEngine::isDemoData() const
{
	return LIBRARY->isDemoData();
}

void GameEngine::drawPerformanceOverlay()
{
	auto font = EFonts::FONT_SMALL;
	const auto & fontPtr = ENGINE->renderHandler().loadFont(font);

	Canvas target = screenHandler().getScreenCanvas();

	auto powerState = ENGINE->input().getPowerState();
	std::string powerSymbol = ""; // add symbol if emoji are supported (e.g. VCMI extras)
	if(powerState.powerState == PowerStateMode::ON_BATTERY)
		powerSymbol = fontPtr->canRepresentCharacter("🔋") ? "🔋 " : (LIBRARY->generaltexth->translate("vcmi.overlay.battery") + " ");
	else if(powerState.powerState == PowerStateMode::CHARGING)
		powerSymbol = fontPtr->canRepresentCharacter("🔌") ? "🔌 " : (LIBRARY->generaltexth->translate("vcmi.overlay.charging") + " ");

	std::string fps = std::to_string(framerate().getFramerate())+" FPS";
	std::string time = TextOperations::getFormattedTimeLocal(std::time(nullptr));
	std::string power = powerState.powerState == PowerStateMode::UNKNOWN ? "" : powerSymbol + std::to_string(powerState.percent) + "%";

	std::string textToDisplay = time + (power.empty() ? "" : " | " + power) + " | " + fps;

	maxPerformanceOverlayTextWidth = std::max(maxPerformanceOverlayTextWidth, static_cast<int>(fontPtr->getStringWidth(textToDisplay))); // do not get smaller (can cause graphical glitches)

	Rect targetArea;
	std::string edge = settings["video"]["performanceOverlay"]["edge"].String();
	int marginTopBottom = settings["video"]["performanceOverlay"]["marginTopBottom"].Integer();
	int marginLeftRight = settings["video"]["performanceOverlay"]["marginLeftRight"].Integer();

	Point boxSize(maxPerformanceOverlayTextWidth + 6, fontPtr->getLineHeight() + 2);

	if (edge == "topleft")
		targetArea = Rect(marginLeftRight, marginTopBottom, boxSize.x, boxSize.y);
	else if (edge == "topright")
		targetArea = Rect(screenDimensions().x - marginLeftRight - boxSize.x, marginTopBottom, boxSize.x, boxSize.y);
	else if (edge == "bottomleft")
		targetArea = Rect(marginLeftRight, screenDimensions().y - marginTopBottom - boxSize.y, boxSize.x, boxSize.y);
	else if (edge == "bottomright")
		targetArea = Rect(screenDimensions().x - marginLeftRight - boxSize.x, screenDimensions().y - marginTopBottom - boxSize.y, boxSize.x, boxSize.y);

	target.drawColor(targetArea.resize(1), Colors::BRIGHT_YELLOW);
	target.drawColor(targetArea, ColorRGBA(0, 0, 0));
	target.drawText(targetArea.center(), font, Colors::WHITE, ETextAlignment::CENTER, textToDisplay);
}

bool GameEngine::amIGuiThread()
{
	return inGuiThread;
}

void GameEngine::dispatchMainThread(const std::function<void()> & functor)
{
	inputHandlerInstance->dispatchMainThread(functor);
}

IScreenHandler & GameEngine::screenHandler()
{
	return *screenHandlerInstance;
}

IRenderHandler & GameEngine::renderHandler()
{
	return *renderHandlerInstance;
}

EventDispatcher & GameEngine::events()
{
	return *eventDispatcherInstance;
}

InputHandler & GameEngine::input()
{
	return *inputHandlerInstance;
}

WindowHandler & GameEngine::windows()
{
	assert(windowHandlerInstance);
	return *windowHandlerInstance;
}

std::shared_ptr<IStatusBar> GameEngine::statusbar()
{
	auto locked = currentStatusBar.lock();

	if (!locked)
		return fakeStatusBar;

	return locked;
}

void GameEngine::setStatusbar(const std::shared_ptr<IStatusBar> & newStatusBar)
{
	currentStatusBar = newStatusBar;
}

void GameEngine::onScreenResize(bool resolutionChanged, bool windowResized)
{
	if(resolutionChanged)
		if(!screenHandler().onScreenResize(windowResized))
			return;

	windows().onScreenResize();
	ENGINE->cursor().onScreenResize();
}

void GameEngine::setEngineUser(IGameEngineUser * user)
{
	engineUser = user;
}
