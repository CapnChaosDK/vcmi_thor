#pragma once

#include "ThorContext.h"
#include "ThorAction.h"

#include <algorithm>

/// Complete UTF-8 text, split into bounded transport chunks. Empty means unsupported;
/// never offer confirmation on a silently truncated question.
inline std::vector<ThorContextDetails> thorDialogPages(const std::string & text,
	std::size_t chunkBytes = 96, int linesPerPage = 0)
{
	if(chunkBytes < 4 || chunkBytes > 96 || text.empty() || text.size() > 8192 || thorBoundedText(text, text.size()) != text)
		return {};
	std::vector<ThorContextDetails> pages;
	std::size_t position = 0;
	while(position < text.size())
	{
		ThorContextDetails page;
		int lines = 0;
		for(auto & chunk : page)
		{
			if(position == text.size() || (linesPerPage && lines >= linesPerPage)) break;
			chunk = thorBoundedText(text.substr(position), chunkBytes);
			if(linesPerPage)
			{
				for(std::size_t i = 0; i < chunk.size(); ++i)
				{
					if(chunk[i] == '\n' && ++lines == linesPerPage)
					{
						chunk.resize(i + 1);
						break;
					}
				}
			}
			position += chunk.size();
		}
		pages.push_back(std::move(page));
	}
	return pages;
}

/// Held inspection is informational only. The upper popup owns dismissal.
inline ThorContextRecord thorInspectionContext(const std::string & message, const void * owner, const void * parent)
{
	const auto pages = thorDialogPages(message, 96, 12);
	if(!owner || !parent || pages.size() != 1)
		return {};
	ThorContextRecord context;
	context.contextId = ThorContextIds::DIALOG_INFORMATION;
	context.menuModalType = ThorMenuModalType::INFORMATION;
	context.nativeOwnerToken = owner;
	context.nativeParentToken = parent;
	context.details = pages.front();
	context.browserPageCount = 1;
	return context;
}

inline std::vector<ThorContextDetails> thorEncounterPages(const std::string & text)
{
	// The choice rows leave a shorter reading area than an ordinary dialog.
	return thorDialogPages(text, 64, 5);
}

inline constexpr int THOR_ENCOUNTER_PAGE_SIZE = 4;
inline constexpr int THOR_ENCOUNTER_MAX_CHOICES = 4096;

inline bool thorEncounterLabelValid(const std::string & label)
{
	return !label.empty() && thorBoundedText(label, 128) == label;
}

template<typename TargetAt>
int thorEncounterIndex(int begin, int end, int target, TargetAt targetAt)
{
	for(int i = begin; i < end; ++i)
		if(targetAt(i) == target)
			return i;
	return -1;
}

inline void thorEncounterText(ThorContextRecord & context, const std::vector<ThorContextDetails> & pages, int & page)
{
	page = std::clamp(page, 0, std::max(0, static_cast<int>(pages.size()) - 1));
	if(pages.empty())
		return;
	context.details = pages[page];
	context.title = std::to_string(page + 1) + " / " + std::to_string(pages.size());
	if(page > 0)
		context.enabledActionMask |= thorActionMask(ThorAction::WINDOW_PREVIOUS);
	if(page + 1 < pages.size())
		context.enabledActionMask |= thorActionMask(ThorAction::WINDOW_NEXT);
}

// Read-only browser rows: two side names, then three pairs of losses per page.
// A positive target is creature ID + 1. Zero means text only or an empty slot.
struct ThorResultCards
{
	std::array<std::string, 2> names;
	std::array<std::vector<ThorBrowserEntry>, 2> losses;
	std::string outcome;

	bool publish(ThorContextRecord & context, int & page) const
	{
		auto pages = thorDialogPages(outcome);
		const auto rows = std::max(losses[0].size(), losses[1].size());
		if(pages.size() != 1 || rows == 0 || rows > 6000)
			return false;
		for(std::size_t side = 0; side < 2; ++side)
		{
			if(names[side].empty() || thorBoundedText(names[side]) != names[side])
				return false;
			for(const auto & loss : losses[side])
				if(loss.target < 0 || loss.label.empty() || thorBoundedText(loss.label) != loss.label)
					return false;
		}
		context.browserPageCount = static_cast<int>((rows + 2) / 3);
		page = std::clamp(page, 0, context.browserPageCount - 1);
		context.browserPage = page;
		context.details = pages.front();
		if(page > 0)
			context.enabledActionMask |= thorActionMask(ThorAction::WINDOW_PREVIOUS);
		if(page + 1 < context.browserPageCount)
			context.enabledActionMask |= thorActionMask(ThorAction::WINDOW_NEXT);
		for(const auto & name : names)
			context.browserEntries.push_back({0, name});
		for(int row = 0; row < 3; ++row)
			for(const auto & side : losses)
			{
				const auto index = static_cast<std::size_t>(page * 3 + row);
				context.browserEntries.push_back(index < side.size() ? side[index] : ThorBrowserEntry{0, ""});
			}
		return true;
	}
};

inline bool thorResultRowsValid(const std::vector<ThorBrowserEntry> & rows)
{
	if(rows.size() != 8)
		return false;
	for(std::size_t i = 0; i < rows.size(); ++i)
	{
		const auto & row = rows[i];
		if(row.enabled || row.selected || row.completed || row.target < 0
			|| (i < 2 && (row.target != 0 || row.label.empty()))
			|| (row.target && row.label.empty()) || thorBoundedText(row.label) != row.label)
			return false;
	}
	return true;
}

inline bool thorEncounterOwnerMatches(const ThorContextRecord & context, const void * owner, const void * parent, bool active)
{
	return active && owner && parent && context.contextId == ThorContextIds::ENCOUNTER_CHOICE
		&& context.nativeOwnerToken == owner && context.nativeParentToken == parent;
}
