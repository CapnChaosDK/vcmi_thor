/*
 * CAndroidVMHelper.h, part of VCMI engine
 *
 * Authors: listed in file AUTHORS in main folder
 *
 * License: GNU General Public License v2.0 or later
 * Full text of license available in license.txt file, in main folder
 *
 */
#pragma once

#include "Global.h"

#ifdef VCMI_ANDROID

#include <jni.h>
#include <cstdint>
#include <string>

#include "thor/ThorContext.h"
#include "thor/ThorAction.h"
#include "thor/ThorVisualAssetCache.h"

/// helper class that allows access to java vm to communicate with java code from native
class DLL_LINKAGE CAndroidVMHelper
{
	JNIEnv * envPtr;
	bool detachInDestructor;

	jclass findClass(const std::string & name, bool classloaded);

public:
	CAndroidVMHelper();

	~CAndroidVMHelper();

	JNIEnv * get();

	jclass findClassloadedClass(const std::string & name);

	void callStaticVoidMethod(const std::string & cls, const std::string & method, bool classloaded = false);

	std::string callStaticStringMethod(const std::string & cls, const std::string & method, bool classloaded = false);

	void callCustomMethod(const std::string & cls, const std::string & method, const std::string & signature,
						  std::function<void(JNIEnv *, jclass, jmethodID)> fun, bool classloaded = false);

	void publishThorBattlePanel(std::uint64_t revision, const ThorBattlePanel & panel, const std::string & hint);
	void publishThorContext(std::uint64_t revision, const std::string & contextId,
							const std::string & title, const std::string & status,
							const ThorContextDetails & details = {}, std::uint64_t heroPortraitAssetKey = 0);
	void rejectThorDialogAction(std::uint64_t revision, ThorAction action);
	void publishThorActionState(std::uint64_t revision, std::uint64_t enabledActionMask,
		std::uint64_t activeActionMask);
	void acknowledgeThorCommand(std::uint64_t revision, int command);
	void publishThorLobbyPlayers(std::uint64_t revision, const std::vector<ThorLobbyPlayer> & players);
	void publishThorCommands(std::uint64_t revision, const ThorExtended::State & state);
	void publishThorSpellbook(std::uint64_t revision, const ThorSpellbook & book);
	void publishThorServicePanel(std::uint64_t revision, const ThorTownServicePanel & panel);
	void publishThorTavern(std::uint64_t revision, const ThorTavern & tavern);
	void publishThorMarket(std::uint64_t revision, const ThorMarket & market);
	void publishThorReference(std::uint64_t revision, const ThorReference & panel);
	void publishThorConstruction(std::uint64_t revision, const ThorConstruction & panel);
	void publishThorBrowser(std::uint64_t revision, int page, int pageCount,
		const std::vector<ThorBrowserEntry> & entries);
	void publishThorRecruitment(std::uint64_t revision, const ThorRecruitmentSnapshot & recruitment);
	void acknowledgeThorAction(std::uint64_t revision, ThorAction action, std::uint64_t submittedRevision = 0);
	void publishThorHeroes(std::uint64_t revision, const std::vector<ThorHeroEntry> & heroes);
	void publishThorTowns(std::uint64_t revision, const std::vector<ThorTownEntry> & towns);
	void publishThorAdventureMap(std::uint64_t revision, const ThorAdventureMap & map,
		ThorMapViewport viewport, bool includeColors);
	void publishThorAdventureRoute(std::uint64_t revision, const std::optional<ThorAdventureRoute> & route);
	void publishThorHeroMeetingArmies(std::uint64_t revision, const ThorHeroMeetingArmies & armies);
	void publishThorHeroMeetingArtifacts(std::uint64_t revision, const ThorHeroMeetingArtifacts & artifacts);
	void publishThorHeroManagement(std::uint64_t revision, const ThorHeroManagement & management);
	void publishThorTownManagement(std::uint64_t revision, const ThorTownManagement & management);
	bool hasThorVisualAsset(std::uint64_t key);
	void publishThorVisualAsset(std::uint64_t revision, const ThorVisualAssetPayload & payload);

	static void cacheVM(JNIEnv * env);

	static void initClassloader(void * baseEnv);
	
	static bool alwaysUseLoadedClass;

	static constexpr const char * NATIVE_METHODS_DEFAULT_CLASS = "eu/vcmi/vcmi/NativeMethods";
};

#endif
