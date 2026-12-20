#pragma once

#include "../../Global.h"

#include <algorithm>
#include <array>
#include <optional>
#include <span>
#include <vector>

/// Separate from ThorAction IDs and their immutable 64-bit mask.
namespace ThorExtended
{
inline constexpr int VERSION = 1;
inline constexpr std::size_t MAX_AVAILABLE = 16;
enum Command : int
{
	AUTO_START = 1, AUTO_STOP = 2, CAST_SPELL = 3, RETREAT = 4, SURRENDER = 5,
	PLAYER_SELECT = 6, FACTION_PREVIOUS = 7, FACTION_NEXT = 8,
	HERO_PREVIOUS = 9, HERO_NEXT = 10, BONUS_PREVIOUS = 11, BONUS_NEXT = 12,
	MARKET_SELL = 13, MARKET_BUY = 14, MARKET_AMOUNT = 15,
	MARKET_TRADE = 16, MARKET_CLOSE = 17, MARKET_RESET = 18,
	TAVERN_SELECT = 19, TAVERN_RECRUIT = 20, TAVERN_INVITE = 21,
	TAVERN_GUILD = 22, TAVERN_CLOSE = 23,
	BLACKSMITH_BUY = 24, GUILD_RESEARCH = 25, SERVICE_CLOSE = 26,
	SPELLBOOK_CAST = 27, SPELLBOOK_CLOSE = 28, ADVENTURE_SPELLBOOK = 29,
	REFERENCE_SELECT = 30, REFERENCE_PREVIOUS = 31, REFERENCE_NEXT = 32,
	REFERENCE_TEXT_PREVIOUS = 33, REFERENCE_TEXT_NEXT = 34, REFERENCE_QUESTS = 35,
	REFERENCE_EVENTS = 36, REFERENCE_CENTER = 37, REFERENCE_CLOSE = 38,
	MARKET_MODES = 39, ENTER_TOWN = 40, GAME_MENU = 41, TAVERN_PAGE = 42
};

inline bool known(int command) { return command >= AUTO_START && command <= TAVERN_PAGE; }
inline bool referenceCommand(int command) { return command >= REFERENCE_SELECT && command <= REFERENCE_CLOSE; }
inline bool marketCommand(int command) { return (command >= MARKET_SELL && command <= MARKET_RESET) || command == MARKET_MODES; }
inline bool tavernCommand(int command) { return (command >= TAVERN_SELECT && command <= TAVERN_CLOSE) || command == TAVERN_PAGE; }

inline bool spellbookCommand(int command) { return command >= SPELLBOOK_CAST && command <= SPELLBOOK_CLOSE; }

inline bool serviceCommand(int command) { return command >= BLACKSMITH_BUY && command <= SERVICE_CLOSE; }

inline bool playerCommand(int command) { return command >= PLAYER_SELECT && command <= BONUS_NEXT; }
inline bool validTarget(int command, int target)
{
	if(command == ENTER_TOWN) return target >= 0;
	if(command == REFERENCE_SELECT) return target >= 0 && target < 10000;
	if(command == SPELLBOOK_CAST) return target >= 0;
	if(command == BLACKSMITH_BUY || command == GUILD_RESEARCH) return target >= 0;
	if(command == TAVERN_INVITE) return target >= -1;
	if(command == TAVERN_PAGE) return target >= 0 && target < 64;
	if(command == TAVERN_SELECT) return target >= 0;
	if(command == MARKET_SELL || command == MARKET_BUY || command == MARKET_AMOUNT)
		return target >= 0;
	return known(command) && (playerCommand(command) ? target >= 0 && target < 8 : target == -1);
}

/// V1 is exactly [version, command, target]. Battle commands require the no-target sentinel.
inline std::optional<int> decode(std::span<const int> payload)
{
	if(payload.size() != 3 || payload[0] != VERSION || !validTarget(payload[1], payload[2]))
		return std::nullopt;
	return payload[1];
}

struct DLL_LINKAGE State
{
	int version = VERSION;
	std::vector<int> enabled;
	std::vector<int> active;
	bool operator==(const State &) const = default;
	bool valid() const
	{
		auto validList = [](const auto & list)
		{
			if(list.size() > MAX_AVAILABLE)
				return false;
			for(std::size_t i = 0; i < list.size(); ++i)
				if(!known(list[i]) || playerCommand(list[i]) || marketCommand(list[i]) || tavernCommand(list[i]) || serviceCommand(list[i]) || spellbookCommand(list[i]) || referenceCommand(list[i]) || std::find(list.begin(), list.begin() + i, list[i]) != list.begin() + i)
					return false;
			return true;
		};
		return version == VERSION && validList(enabled) && validList(active);
	}
	bool allows(int command) const
	{
		return valid() && known(command) && std::find(enabled.begin(), enabled.end(), command) != enabled.end();
	}
};

}
