#include "StdInc.h"

#include "../../lib/thor/ThorVisualAssetCache.h"

TEST(ThorVisualAssetTest, marketOnlyReferencesVisibleResourcesAndSkin)
{
	ThorContextRecord context;
	context.contextId = ThorContextIds::RESOURCE_MARKET;
	context.market.emplace();
	context.market->rows = {{6, 50, "Gold", true, true}, {0, 100, "Wood", true, true}};
	const std::vector<std::uint64_t> expected{thorVisualAssetKey(ThorVisualAssetKind::INTERFACE, 0),
		thorVisualAssetKey(ThorVisualAssetKind::RESOURCE, 6), thorVisualAssetKey(ThorVisualAssetKind::RESOURCE, 0)};
	EXPECT_EQ(expected, collectThorContextVisualAssetKeys(context));
	context.market->rows.front().balance = -1;
	EXPECT_TRUE(collectThorContextVisualAssetKeys(context).empty());
	context.market->rows.front().balance = 50;
	context.contextId = ThorContextIds::TOWN_WINDOW;
	EXPECT_TRUE(collectThorContextVisualAssetKeys(context).empty());
}

TEST(ThorVisualAssetTest, interfaceArtworkIsBounded)
{
	EXPECT_TRUE(isThorVisualAssetKey(thorVisualAssetKey(ThorVisualAssetKind::INTERFACE, 0)));
	EXPECT_TRUE(isThorVisualAssetKey(thorVisualAssetKey(ThorVisualAssetKind::INTERFACE, 16)));
	EXPECT_FALSE(isThorVisualAssetKey(thorVisualAssetKey(ThorVisualAssetKind::INTERFACE, 17)));
}

namespace
{
	ThorVisualAssetPayload payload(std::uint64_t key, std::size_t bytes = 24)
	{
		ThorVisualAssetPayload result;
		result.key = key;
		result.width = 4;
		result.height = 4;
		result.pngBytes.resize(bytes, 0x2a);
		return result;
	}

	ThorHeroMeetingArmies armiesWithOneCreature(std::uint64_t key)
	{
		ThorHeroMeetingArmies armies;
		armies.leftArmyId = 1;
		armies.rightArmyId = 2;
		for(std::size_t index = 0; index < THOR_HERO_MEETING_ARMY_SIZE; ++index)
		{
			armies.leftSlots[index] = {1, static_cast<int>(index), false, -1, "", 0};
			armies.rightSlots[index] = {2, static_cast<int>(index), false, -1, "", 0};
		}
		armies.leftSlots[0] = {1, 0, true, 7, "Creature", 3, key};
		return armies;
	}

	ThorHeroMeetingArtifacts emptyArtifacts()
	{
		ThorHeroMeetingArtifacts artifacts;
		artifacts.leftHeroId = 1;
		artifacts.rightHeroId = 2;
		for(std::size_t index = 0; index < THOR_HERO_MEETING_ARTIFACT_COUNT; ++index)
		{
			const auto position = index % 24;
			artifacts.artifactSlots.push_back({index < 24 ? 1 : 2, static_cast<int>(position), position >= 19,
				false, false, "", -1});
		}
		return artifacts;
	}
}

TEST(ThorVisualAssetTest, StableKeysSeparateKindsAndUseArtifactTypeIdentity)
{
	const auto creatureKey = thorCreatureVisualAssetKey(7);
	const auto artifactKey = thorArtifactVisualAssetKey(7);
	const auto heroPortraitKey = thorHeroPortraitVisualAssetKey(7);
	ASSERT_TRUE(isThorVisualAssetKey(creatureKey));
	ASSERT_TRUE(isThorVisualAssetKey(artifactKey));
	ASSERT_TRUE(isThorHeroPortraitVisualAssetKey(heroPortraitKey));
	EXPECT_NE(creatureKey, artifactKey);
	EXPECT_NE(creatureKey, heroPortraitKey);
	EXPECT_NE(artifactKey, heroPortraitKey);
	EXPECT_EQ(thorArtifactVisualAssetKey(7), thorArtifactVisualAssetKey(7));
	EXPECT_NE(thorArtifactVisualAssetKey(7), thorArtifactVisualAssetKey(8));
	EXPECT_EQ(thorHeroPortraitVisualAssetKey(7), thorHeroPortraitVisualAssetKey(7));
	EXPECT_NE(thorHeroPortraitVisualAssetKey(7), thorHeroPortraitVisualAssetKey(8));
	EXPECT_EQ(thorVisualAssetAnimationName(ThorVisualAssetKind::HERO), "PortraitsSmall");
	EXPECT_FALSE(isThorVisualAssetKey(thorArtifactVisualAssetKey(-1)));
	EXPECT_FALSE(isThorHeroPortraitVisualAssetKey(thorHeroPortraitVisualAssetKey(-1)));
	EXPECT_FALSE(isThorVisualAssetKey((1ULL << 56) | (1ULL << 40) | 1ULL));
}

TEST(ThorVisualAssetTest, PayloadDimensionsAndBytesAreExplicitlyBounded)
{
	auto candidate = payload(thorCreatureVisualAssetKey(1));
	EXPECT_TRUE(isThorVisualAssetPayloadValid(candidate));
	candidate.width = static_cast<std::uint16_t>(THOR_VISUAL_ASSET_MAX_DIMENSION + 1);
	EXPECT_FALSE(isThorVisualAssetPayloadValid(candidate));
	candidate = payload(thorCreatureVisualAssetKey(1), THOR_VISUAL_ASSET_MAX_PAYLOAD_BYTES + 1);
	EXPECT_FALSE(isThorVisualAssetPayloadValid(candidate));
	EXPECT_TRUE(isThorVisualAssetPayloadValid({thorArtifactVisualAssetKey(2)})); // bounded negative-cache marker
	EXPECT_FALSE(isThorVisualAssetPayloadValid({0}));
}

TEST(ThorVisualAssetTest, SnapshotKeysStayWithTheirOccupiedSlotsAndDuplicateTypesShareOneAsset)
{
	const auto sharedCreature = thorCreatureVisualAssetKey(7);
	auto armies = armiesWithOneCreature(sharedCreature);
	armies.heroPortraitAssetKeys = {thorHeroPortraitVisualAssetKey(20), thorHeroPortraitVisualAssetKey(21)};
	auto artifacts = emptyArtifacts();
	artifacts.artifactSlots[0].occupied = true;
	artifacts.artifactSlots[0].instanceId = 400;
	artifacts.artifactSlots[0].artifactTypeId = 11;
	artifacts.artifactSlots[0].visualAssetKey = thorArtifactVisualAssetKey(11);
	artifacts.artifactSlots[1].occupied = true;
	artifacts.artifactSlots[1].instanceId = 401;
	artifacts.artifactSlots[1].artifactTypeId = 11;
	artifacts.artifactSlots[1].visualAssetKey = thorArtifactVisualAssetKey(11);

	const auto keys = collectThorHeroMeetingVisualAssetKeys(armies, artifacts);
	ASSERT_EQ(keys.size(), 4);
	EXPECT_EQ(keys[0], thorHeroPortraitVisualAssetKey(20));
	EXPECT_EQ(keys[1], thorHeroPortraitVisualAssetKey(21));
	EXPECT_EQ(keys[2], sharedCreature);
	EXPECT_EQ(keys[3], thorArtifactVisualAssetKey(11));

	artifacts.artifactSlots[1].artifactTypeId = 12;
	artifacts.artifactSlots[1].visualAssetKey = thorArtifactVisualAssetKey(12);
	EXPECT_EQ(collectThorHeroMeetingVisualAssetKeys(armies, artifacts).size(), 5);
}

TEST(ThorVisualAssetTest, BattleAssetsSeparateEffectFramesAndReuseRepeatedCreatures)
{
	ThorContextRecord context;
	context.contextId = ThorContextIds::BATTLE;
	auto & panel = context.battlePanel.emplace();
	panel.creatureId = 5;
	panel.effects.push_back({5, 1, 1, "Haste"});
	panel.turns = {{5, 3, 0, false, "Archer"}, {9, 2, 1, true, "Pikeman"}, {-1, 1, 1, true, "Tower"}};
	const auto effect = thorVisualAssetKey(ThorVisualAssetKind::SPELL_EFFECT, 5);
	EXPECT_EQ(thorVisualAssetAnimationName(ThorVisualAssetKind::SPELL_EFFECT), "SpellInt");
	EXPECT_TRUE(isThorVisualAssetKey(effect));
	const std::vector<std::uint64_t> expected{thorCreatureVisualAssetKey(5), effect, thorCreatureVisualAssetKey(9)};
	EXPECT_EQ(collectThorContextVisualAssetKeys(context), expected);
	context.contextId = ThorContextIds::BATTLE_TACTICS;
	EXPECT_EQ(collectThorContextVisualAssetKeys(context).size(), 2);
	context.contextId = ThorContextIds::UNKNOWN;
	EXPECT_TRUE(collectThorContextVisualAssetKeys(context).empty());
}

TEST(ThorVisualAssetTest, AdventureRosterOnlyAddsDistinctHeroPortraits)
{
	ThorContextRecord adventure;
	adventure.contextId = ThorContextIds::ADVENTURE_MAP;
	adventure.heroPortraitAssetKey = thorHeroPortraitVisualAssetKey(6);
	adventure.heroes.resize(3);
	adventure.heroes[0].portraitKey = adventure.heroPortraitAssetKey;
	adventure.heroes[1].portraitKey = thorHeroPortraitVisualAssetKey(9);
	adventure.heroes[2].portraitKey = thorCreatureVisualAssetKey(9);
	const std::vector<std::uint64_t> expected{adventure.heroPortraitAssetKey, adventure.heroes[1].portraitKey};
	EXPECT_EQ(collectThorContextVisualAssetKeys(adventure), expected);
	adventure.heroes.resize(THOR_MAX_HEROES + 1);
	EXPECT_EQ(collectThorContextVisualAssetKeys(adventure), std::vector<std::uint64_t>{adventure.heroPortraitAssetKey});
	adventure.heroes.resize(3);
	adventure.contextId = ThorContextIds::HERO_WINDOW;
	EXPECT_EQ(collectThorContextVisualAssetKeys(adventure), std::vector<std::uint64_t>{adventure.heroPortraitAssetKey});
}

TEST(ThorVisualAssetTest, ContextAssetReferencesStayWithinTheirSemanticSurface)
{
	ThorContextRecord adventure;
	adventure.contextId = ThorContextIds::ADVENTURE_MAP;
	adventure.heroPortraitAssetKey = thorHeroPortraitVisualAssetKey(6);
	EXPECT_EQ(collectThorContextVisualAssetKeys(adventure),
		std::vector<std::uint64_t>{thorHeroPortraitVisualAssetKey(6)});

	adventure.contextId = ThorContextIds::HERO_WINDOW;
	EXPECT_EQ(collectThorContextVisualAssetKeys(adventure),
		std::vector<std::uint64_t>{thorHeroPortraitVisualAssetKey(6)});

	adventure.contextId = ThorContextIds::TOWN_WINDOW;
	EXPECT_TRUE(collectThorContextVisualAssetKeys(adventure).empty());
	adventure.contextId = ThorContextIds::ADVENTURE_MAP;
	adventure.heroPortraitAssetKey = thorCreatureVisualAssetKey(6);
	EXPECT_TRUE(collectThorContextVisualAssetKeys(adventure).empty());
}

TEST(ThorVisualAssetTest, HeroWindowAssetsKeepBoundedRowsWithoutRequiringAPortrait)
{
	ThorContextRecord context;
	context.contextId = ThorContextIds::HERO_WINDOW;
	ThorHeroManagement management;
	for(std::size_t index = 0; index < management.armySlots.size(); ++index)
	{
		management.armySlots[index].occupied = true;
		management.armySlots[index].visualAssetKey = thorCreatureVisualAssetKey(static_cast<int>(index));
	}
	management.artifactSlots.resize(THOR_HERO_MANAGEMENT_ARTIFACT_COUNT);
	for(std::size_t index = 0; index < management.artifactSlots.size(); ++index)
	{
		management.artifactSlots[index].occupied = true;
		management.artifactSlots[index].visualAssetKey = thorArtifactVisualAssetKey(static_cast<int>(index));
	}
	context.heroManagement = std::move(management);

	const auto keys = collectThorContextVisualAssetKeys(context);
	ASSERT_EQ(keys.size(), THOR_MAX_VISUAL_ASSET_KEYS);
	EXPECT_EQ(keys.front(), thorCreatureVisualAssetKey(0));
}

TEST(ThorVisualAssetTest, AssetCollectionFailsClosedOnTooManySlotsOrInvalidKeys)
{
	const auto armies = armiesWithOneCreature(thorCreatureVisualAssetKey(1));
	auto artifacts = emptyArtifacts();
	artifacts.artifactSlots.push_back({});
	EXPECT_EQ(collectThorHeroMeetingVisualAssetKeys(armies, artifacts),
		std::vector<std::uint64_t>{thorCreatureVisualAssetKey(1)});
	artifacts = emptyArtifacts();
	artifacts.artifactSlots[0].occupied = true;
	artifacts.artifactSlots[0].visualAssetKey = 9;
	EXPECT_EQ(collectThorHeroMeetingVisualAssetKeys(armies, artifacts),
		std::vector<std::uint64_t>{thorCreatureVisualAssetKey(1)});
}

TEST(ThorVisualAssetTest, HeroMeetingSupportsBothPortraitsWithinTheSharedKeyBound)
{
	auto armies = armiesWithOneCreature(thorCreatureVisualAssetKey(100));
	armies.heroPortraitAssetKeys = {thorHeroPortraitVisualAssetKey(0), thorHeroPortraitVisualAssetKey(1)};
	armies.rightSlots[0] = {armies.rightArmyId, 0, true, 7, "Creature", 1, thorCreatureVisualAssetKey(7)};
	for(std::size_t index = 1; index < THOR_HERO_MEETING_ARMY_SIZE; ++index)
	{
		armies.leftSlots[index] = {armies.leftArmyId, static_cast<int>(index), true,
			static_cast<int>(index), "Creature", 1, thorCreatureVisualAssetKey(static_cast<int>(index))};
		armies.rightSlots[index] = {armies.rightArmyId, static_cast<int>(index), true,
			static_cast<int>(index + THOR_HERO_MEETING_ARMY_SIZE), "Creature", 1,
			thorCreatureVisualAssetKey(static_cast<int>(index + THOR_HERO_MEETING_ARMY_SIZE))};
	}
	auto artifacts = emptyArtifacts();
	for(std::size_t index = 0; index < artifacts.artifactSlots.size(); ++index)
	{
		auto & artifact = artifacts.artifactSlots[index];
		artifact.occupied = true;
		artifact.instanceId = static_cast<int>(index);
		artifact.artifactTypeId = static_cast<int>(index);
		artifact.visualAssetKey = thorArtifactVisualAssetKey(static_cast<int>(index));
		artifact.name = "Artifact";
	}

	EXPECT_EQ(collectThorHeroMeetingVisualAssetKeys(armies, artifacts).size(), THOR_MAX_VISUAL_ASSET_KEYS);
}

TEST(ThorVisualAssetTest, DuplicateCacheInsertReusesBytesAndLruEvictionStaysBounded)
{
	ThorVisualAssetCache cache;
	const auto firstKey = thorCreatureVisualAssetKey(0);
	auto original = payload(firstKey);
	ASSERT_TRUE(cache.put(original));
	auto duplicate = payload(firstKey);
	duplicate.pngBytes.assign(24, 0x55);
	ASSERT_TRUE(cache.put(duplicate));
	EXPECT_EQ(cache.size(), 1);
	EXPECT_EQ(cache.get(firstKey), original);
	EXPECT_TRUE(cache.get(firstKey).has_value());

	for(int id = 1; id < static_cast<int>(THOR_VISUAL_ASSET_CACHE_MAX_ENTRIES); ++id)
		ASSERT_TRUE(cache.put(payload(thorArtifactVisualAssetKey(id))));
	EXPECT_EQ(cache.size(), THOR_VISUAL_ASSET_CACHE_MAX_ENTRIES);
	EXPECT_TRUE(cache.get(firstKey).has_value()); // Refresh the older entry immediately before eviction.
	ASSERT_TRUE(cache.put(payload(thorArtifactVisualAssetKey(static_cast<int>(THOR_VISUAL_ASSET_CACHE_MAX_ENTRIES)))));
	EXPECT_EQ(cache.size(), THOR_VISUAL_ASSET_CACHE_MAX_ENTRIES);
	EXPECT_TRUE(cache.get(firstKey).has_value());
	EXPECT_FALSE(cache.get(thorArtifactVisualAssetKey(1)).has_value());
	EXPECT_LE(cache.bytes(), THOR_VISUAL_ASSET_CACHE_MAX_BYTES);
}

TEST(ThorVisualAssetTest, ByteBudgetEvictsOldPayloadsAndNegativeResultsUseNoImageMemory)
{
	ThorVisualAssetCache cache;
	for(int id = 0; id < 33; ++id)
		ASSERT_TRUE(cache.put(payload(thorCreatureVisualAssetKey(id), THOR_VISUAL_ASSET_MAX_PAYLOAD_BYTES)));
	EXPECT_LE(cache.bytes(), THOR_VISUAL_ASSET_CACHE_MAX_BYTES);
	EXPECT_LT(cache.size(), 33);
	ASSERT_TRUE(cache.put({thorArtifactVisualAssetKey(1)}));
	EXPECT_EQ(cache.get(thorArtifactVisualAssetKey(1)), ThorVisualAssetPayload{thorArtifactVisualAssetKey(1)});
}

TEST(ThorVisualAssetTest, TownCardsSharePortraitsAndTownServicesAreFactionSpecific)
{
	ThorContextRecord context;
	context.contextId = ThorContextIds::ADVENTURE_MAP;
	context.towns = {{1, "A", true, "Castle", 2, 4, -1, 0}, {2, "B", false, "Castle", 2, -1, 4, 1}};
	const auto icon = thorVisualAssetKey(ThorVisualAssetKind::TOWN, 2);
	EXPECT_EQ(collectThorContextVisualAssetKeys(context), (std::vector<std::uint64_t>{icon, thorHeroPortraitVisualAssetKey(4)}));
	for(int i = 2; i < THOR_MAX_TOWNS; ++i)
		context.towns.push_back({i + 1, "Town", false, "Faction", i + 2, i, -1, 0});
	EXPECT_LE(collectThorContextVisualAssetKeys(context).size() + 8, THOR_VISUAL_ASSET_CACHE_MAX_ENTRIES);
	context.contextId = ThorContextIds::TOWN_WINDOW;
	EXPECT_TRUE(collectThorContextVisualAssetKeys(context).empty());
	auto & town = context.townManagement.emplace();
	town.icon = 2;
	town.faction = 3;
	town.visitingSlots[0].occupied = true;
	town.visitingSlots[0].creatureId = 9;
	const auto keys = collectThorContextVisualAssetKeys(context);
	ASSERT_EQ(keys.size(), 9);
	EXPECT_EQ(keys.front(), icon);
	EXPECT_EQ(keys[1], thorVisualAssetKey(ThorVisualAssetKind::TOWN_SERVICE, 21));
	EXPECT_EQ(keys[7], thorVisualAssetKey(ThorVisualAssetKind::TOWN_SERVICE, 27));
	EXPECT_EQ(keys.back(), thorCreatureVisualAssetKey(9));
}

TEST(ThorVisualAssetTest, serviceArtworkMatchesVisibleOffersAndScrollsWithinBudget)
{
	ThorContextRecord context;
	context.contextId = ThorContextIds::BLACKSMITH;
	auto & panel = context.servicePanel.emplace();
	panel.kind = 1;
	panel.owner = 3;
	panel.rows = {{4, 0, true, "Ballista", ""}};
	panel.visitorPortrait = 7;
	panel.replacement = 9;
	panel.replacementName = "Old machine";
	EXPECT_EQ(collectThorContextVisualAssetKeys(context), (std::vector<std::uint64_t>{
		thorVisualAssetKey(ThorVisualAssetKind::ARTIFACT, 4),
		thorVisualAssetKey(ThorVisualAssetKind::RESOURCE, 6),
		thorHeroPortraitVisualAssetKey(7),
		thorVisualAssetKey(ThorVisualAssetKind::ARTIFACT, 9)}));
	panel.replacement = 4;
	EXPECT_FALSE(panel.valid());
	EXPECT_TRUE(collectThorContextVisualAssetKeys(context).empty());

	panel = {};
	panel.kind = 2;
	panel.owner = 3;
	for(int id = 0; id < panel.MAX_ROWS; ++id)
		panel.rows.push_back({id, 1, false, "Visible spell", ""});
	EXPECT_TRUE(collectThorContextVisualAssetKeys(context).empty()); // Context mismatch.
	context.contextId = ThorContextIds::MAGE_GUILD;
	const auto keys = collectThorContextVisualAssetKeys(context);
	ASSERT_EQ(keys.size(), THOR_VISUAL_ASSET_CACHE_MAX_ENTRIES);
	for(std::size_t id = 0; id < keys.size(); ++id)
		EXPECT_EQ(keys[id], thorVisualAssetKey(ThorVisualAssetKind::SPELL_EFFECT, static_cast<int>(id)));
}
