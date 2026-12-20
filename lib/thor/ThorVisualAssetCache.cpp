#include "ThorVisualAssetCache.h"
#include "../constants/EntityIdentifiers.h"

#include <algorithm>
#include <iterator>
#include <unordered_set>

bool isThorVisualAssetPayloadValid(const ThorVisualAssetPayload & payload)
{
	if(!isThorVisualAssetKey(payload.key))
		return false;
	if(payload.pngBytes.empty())
		return payload.width == 0 && payload.height == 0;
	return payload.width > 0 && payload.height > 0
		&& payload.width <= THOR_VISUAL_ASSET_MAX_DIMENSION && payload.height <= THOR_VISUAL_ASSET_MAX_DIMENSION
		&& payload.pngBytes.size() <= THOR_VISUAL_ASSET_MAX_PAYLOAD_BYTES;
}

std::string_view thorVisualAssetAnimationName(ThorVisualAssetKind kind)
{
	switch(kind)
	{
	case ThorVisualAssetKind::CREATURE:
		return "CPRSMALL";
	case ThorVisualAssetKind::ARTIFACT:
		return "Artifact";
	case ThorVisualAssetKind::TAVERN_PORTRAIT:
		return "PortraitsLarge";
	case ThorVisualAssetKind::SECONDARY_SKILL:
		return "SECSKILL";
	case ThorVisualAssetKind::HERO:
		return "PortraitsSmall";
	case ThorVisualAssetKind::SPELL_EFFECT:
		return "SpellInt";
	case ThorVisualAssetKind::TOWN:
		return "ITPA";
	case ThorVisualAssetKind::RESOURCE:
		return "RESOURCE";
	case ThorVisualAssetKind::BUILDING:
	case ThorVisualAssetKind::TOWN_SERVICE:
	case ThorVisualAssetKind::INTERFACE:
		return {}; // Individual resources are resolved by the renderer.
	}
	return {};
}

std::vector<std::uint64_t> collectThorHeroMeetingVisualAssetKeys(
	const ThorHeroMeetingArmies & armies, const ThorHeroMeetingArtifacts & artifacts)
{
	std::vector<std::uint64_t> result;
	std::unordered_set<std::uint64_t> seen;
	result.reserve(THOR_MAX_HERO_MEETING_VISUAL_ASSETS);
	seen.reserve(THOR_MAX_HERO_MEETING_VISUAL_ASSETS);
	const auto append = [&](std::uint64_t key)
	{
		if(key == 0)
			return true;
		if(!isThorVisualAssetKey(key))
			return false;
		if(seen.insert(key).second)
			result.push_back(key);
		return result.size() <= THOR_MAX_HERO_MEETING_VISUAL_ASSETS;
	};
	for(const auto key : armies.heroPortraitAssetKeys)
		if(!append(key))
			return {};

	for(const auto & slot : armies.leftSlots)
		if(!append(slot.occupied ? slot.visualAssetKey : 0))
			return {};
	for(const auto & slot : armies.rightSlots)
		if(!append(slot.occupied ? slot.visualAssetKey : 0))
			return {};
	const auto armyAssetCount = result.size();
	if(artifacts.artifactSlots.size() == THOR_HERO_MEETING_ARTIFACT_COUNT)
		for(const auto & artifact : artifacts.artifactSlots)
			if(!append(artifact.occupied ? artifact.visualAssetKey : 0))
			{
				result.resize(armyAssetCount);
				return result;
			}
	return result;
}

std::vector<std::uint64_t> collectThorContextVisualAssetKeys(const ThorContextRecord & context)
{
	if(context.contextId == ThorContextIds::RESOURCE_MARKET && context.market && context.market->valid())
	{
		std::vector<std::uint64_t> keys{thorVisualAssetKey(ThorVisualAssetKind::INTERFACE, 0)};
		for(const auto & row : context.market->rows)
			keys.push_back(thorVisualAssetKey(ThorVisualAssetKind::RESOURCE, row.id));
		return keys;
	}
	if((context.contextId == ThorContextIds::BATTLE || context.contextId == ThorContextIds::BATTLE_TACTICS)
		&& context.battlePanel && context.battlePanel->valid())
	{
		std::vector<std::uint64_t> keys;
		const auto append = [&](std::uint64_t key)
		{
			if(key && std::find(keys.begin(), keys.end(), key) == keys.end())
				keys.push_back(key);
		};
		append(thorCreatureVisualAssetKey(context.battlePanel->creatureId));
		for(const auto & effect : context.battlePanel->effects)
			append(thorVisualAssetKey(ThorVisualAssetKind::SPELL_EFFECT, effect.spellId));
		if(context.contextId == ThorContextIds::BATTLE)
			for(const auto & turn : context.battlePanel->turns)
				append(thorCreatureVisualAssetKey(turn.creatureId));
		return keys;
	}
	if(context.servicePanel && context.servicePanel->valid())
	{
		const auto & service = *context.servicePanel;
		if(context.contextId == ThorContextIds::BLACKSMITH && service.kind == 1)
		{
			std::vector<std::uint64_t> keys{
				thorVisualAssetKey(ThorVisualAssetKind::ARTIFACT, service.rows.front().id),
				thorVisualAssetKey(ThorVisualAssetKind::RESOURCE, GameResID(EGameResID::GOLD).getNum())};
			if(service.visitorPortrait >= 0)
				keys.push_back(thorHeroPortraitVisualAssetKey(service.visitorPortrait));
			if(service.replacement >= 0)
				keys.push_back(thorVisualAssetKey(ThorVisualAssetKind::ARTIFACT, service.replacement));
			return keys;
		}
		if(context.contextId == ThorContextIds::MAGE_GUILD && service.kind == 2)
		{
			std::vector<std::uint64_t> keys;
			for(const auto & row : service.rows)
			{
				if(keys.size() == THOR_VISUAL_ASSET_CACHE_MAX_ENTRIES)
					break;
				keys.push_back(thorVisualAssetKey(ThorVisualAssetKind::SPELL_EFFECT, row.id));
			}
			return keys;
		}
	}
	if(context.contextId == ThorContextIds::HERO_MEETING)
	{
		if(!context.heroMeetingArmies)
			return {};
		return collectThorHeroMeetingVisualAssetKeys(*context.heroMeetingArmies,
			context.heroMeetingArtifacts.value_or(ThorHeroMeetingArtifacts{}));
	}
	if(context.contextId == ThorContextIds::TAVERN && context.tavern && context.tavern->valid())
	{
		std::vector<std::uint64_t> result;
		const auto append = [&](std::uint64_t key)
		{
			if(isThorVisualAssetKey(key) && std::find(result.begin(), result.end(), key) == result.end())
				result.push_back(key);
		};
		int invitation = 0;
		for(const auto & row : context.tavern->rows)
		{
			const bool visible = (row.flags & 2) && invitation++ / 4 == context.tavern->page;
			if((row.flags & 1) || visible || row.id == context.tavern->invited)
				append(thorVisualAssetKey(ThorVisualAssetKind::TAVERN_PORTRAIT, row.portrait));
			if(row.id == context.tavern->selected)
				for(int frame : row.skillFrames)
					append(thorVisualAssetKey(ThorVisualAssetKind::SECONDARY_SKILL, frame));
			for(int creature : row.creatures)
				append(thorCreatureVisualAssetKey(creature));
		}
		return result;
	}
	if((context.contextId == ThorContextIds::TOWN_RECRUITMENT_QUICK
		|| context.contextId == ThorContextIds::TOWN_RECRUITMENT_DWELLING
		|| context.contextId == ThorContextIds::ADVENTURE_RECRUITMENT) && context.recruitment)
	{
		std::vector<std::uint64_t> result;
		std::unordered_set<std::uint64_t> seen;
		for(const auto & row : context.recruitment->rows)
		{
			if(row.visualAssetKey == 0 || !isThorVisualAssetKey(row.visualAssetKey)
				|| seen.contains(row.visualAssetKey))
				continue;
			seen.insert(row.visualAssetKey);
			result.push_back(row.visualAssetKey);
		}
		const auto & data = context.recruitment->preview;
		for(std::size_t i = 0; i < data.size() && result.size() < THOR_MAX_RECRUITMENT_ROWS; i += i < 14 ? 2 : 4)
		{
			if(data[i] < 0)
				continue;
			const auto key = thorVisualAssetKey(i < 14 ? ThorVisualAssetKind::CREATURE : ThorVisualAssetKind::RESOURCE, data[i]);
			if(isThorVisualAssetKey(key) && seen.insert(key).second)
				result.push_back(key);
		}
		return result.size() <= THOR_MAX_RECRUITMENT_ROWS ? result : std::vector<std::uint64_t>{};
	}

	if(context.contextId == ThorContextIds::ADVENTURE_MAP || context.contextId == ThorContextIds::HERO_WINDOW
		|| context.contextId == ThorContextIds::TOWN_WINDOW)
	{
		std::vector<std::uint64_t> result;
		std::unordered_set<std::uint64_t> seen;
		const auto append = [&](std::uint64_t key)
		{
			if(result.size() < THOR_MAX_VISUAL_ASSET_KEYS
				&& isThorVisualAssetKey(key) && seen.insert(key).second)
				result.push_back(key);
		};
		if(context.contextId != ThorContextIds::TOWN_WINDOW && isThorHeroPortraitVisualAssetKey(context.heroPortraitAssetKey))
			append(context.heroPortraitAssetKey);
		if(context.contextId == ThorContextIds::ADVENTURE_MAP && context.heroes.size() <= THOR_MAX_HEROES)
			for(const auto & hero : context.heroes)
				if(isThorHeroPortraitVisualAssetKey(hero.portraitKey))
					append(hero.portraitKey);
		if(context.contextId == ThorContextIds::ADVENTURE_MAP && context.towns.size() <= THOR_MAX_TOWNS)
		{
			for(const auto & town : context.towns)
				append(thorVisualAssetKey(ThorVisualAssetKind::TOWN, town.icon));
			for(const auto & town : context.towns)
			{
				append(thorHeroPortraitVisualAssetKey(town.visitingPortrait));
				append(thorHeroPortraitVisualAssetKey(town.garrisonPortrait));
			}
			// Reserve the eight Adventure skin entries in the shared cache.
			if(result.size() > THOR_MAX_VISUAL_ASSET_KEYS - 8)
				result.resize(THOR_MAX_VISUAL_ASSET_KEYS - 8);
		}
		if(context.contextId == ThorContextIds::TOWN_WINDOW && context.townManagement)
		{
			append(thorVisualAssetKey(ThorVisualAssetKind::TOWN, context.townManagement->icon));
			const int faction = context.townManagement->faction;
			if(faction >= 0 && faction <= (std::numeric_limits<int>::max() - 6) / 7)
				for(int service = 0; service < 7; ++service)
					append(thorVisualAssetKey(ThorVisualAssetKind::TOWN_SERVICE, faction * 7 + service));
			for(const auto & slot : context.townManagement->garrisonSlots)
				if(slot.occupied)
					append(thorCreatureVisualAssetKey(slot.creatureId));
			for(const auto & slot : context.townManagement->visitingSlots)
				if(slot.occupied)
					append(thorCreatureVisualAssetKey(slot.creatureId));
		}
		if(context.contextId == ThorContextIds::HERO_WINDOW && context.heroManagement)
		{
			for(const auto & slot : context.heroManagement->armySlots)
				if(slot.occupied)
					append(slot.visualAssetKey);
			for(const auto & slot : context.heroManagement->artifactSlots)
				if(slot.occupied)
					append(slot.visualAssetKey);
		}
		return result;
	}
	return {};
}

void ThorVisualAssetCache::touch(StoredEntry & entry)
{
	leastRecentFirst.splice(leastRecentFirst.end(), leastRecentFirst, entry.order);
	entry.order = std::prev(leastRecentFirst.end());
}

void ThorVisualAssetCache::trim()
{
	while(entries.size() > THOR_VISUAL_ASSET_CACHE_MAX_ENTRIES || currentBytes > THOR_VISUAL_ASSET_CACHE_MAX_BYTES)
	{
		const auto oldest = leastRecentFirst.front();
		const auto found = entries.find(oldest);
		if(found != entries.end())
		{
			currentBytes -= found->second.entry.size;
			entries.erase(found);
		}
		leastRecentFirst.pop_front();
	}
}

bool ThorVisualAssetCache::put(ThorVisualAssetPayload payload)
{
	if(!isThorVisualAssetPayloadValid(payload))
		return false;

	std::lock_guard lock(mutex);
	if(auto existing = entries.find(payload.key); existing != entries.end())
	{
		touch(existing->second);
		return true;
	}
	const auto key = payload.key;
	const auto size = payload.pngBytes.size();
	leastRecentFirst.push_back(key);
	auto order = std::prev(leastRecentFirst.end());
	entries.emplace(key, StoredEntry{Entry{std::move(payload), size}, order});
	currentBytes += size;
	trim();
	return entries.contains(key);
}

std::optional<ThorVisualAssetPayload> ThorVisualAssetCache::get(std::uint64_t key)
{
	std::lock_guard lock(mutex);
	auto found = entries.find(key);
	if(found == entries.end())
		return std::nullopt;
	touch(found->second);
	return found->second.entry.payload;
}

std::size_t ThorVisualAssetCache::size() const
{
	std::lock_guard lock(mutex);
	return entries.size();
}

std::size_t ThorVisualAssetCache::bytes() const
{
	std::lock_guard lock(mutex);
	return currentBytes;
}
