/*
 * ThorRecruitmentSupport.cpp, part of VCMI engine
 *
 * Authors: listed in file AUTHORS in main folder
 *
 * License: GNU General Public License v2.0 or later
 * Full text of license available in license.txt file, in main folder
 *
 */
#include "StdInc.h"
#include "ThorRecruitmentSupport.h"

#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)

#include "../GameEngine.h"
#include "../thor/ThorWindowPublisher.h"
#include "../../lib/GameLibrary.h"
#include "../../lib/mapObjects/army/CArmedInstance.h"
#include "../../lib/mapObjects/army/CStackInstance.h"
#include "../../lib/CCreatureHandler.h"
#include "../../lib/entities/ResourceTypeHandler.h"

std::string formatThorRecruitmentCost(const ResourceSet & cost)
{
	std::string result;
	for(const GameResID resource : LIBRARY->resourceTypeHandler->getAllObjects())
	{
		const auto amount = cost[resource];
		if(amount <= 0)
			continue;
		if(!result.empty())
			result += ", ";
		result += std::to_string(amount) + " " + resource.toResource()->getNameTranslated();
	}
	return thorBoundedText(std::move(result));
}

void fillThorRecruitmentPreview(ThorRecruitmentSnapshot & snapshot, const CArmedInstance & army,
	const ResourceSet & balance, const ResourceSet & planned, const ResourceSet & fitting)
{
	for(int i = 0; i < GameConstants::ARMY_SIZE; ++i)
	{
		const auto * stack = army.getStackPtr(SlotID(i));
		snapshot.preview.push_back(stack ? stack->getCreatureID().getNum() : -1);
		snapshot.preview.push_back(stack ? stack->getCount() : 0);
		snapshot.previewNames.push_back(stack ? thorBoundedText(stack->getCreature()->getNameSingularTranslated()) : "");
	}
	for(const GameResID id : LIBRARY->resourceTypeHandler->getAllObjects())
	{
		if(snapshot.previewNames.size() >= GameConstants::ARMY_SIZE + 16)
		{
			snapshot.preview.clear();
			snapshot.previewNames.clear();
			return;
		}
		snapshot.preview.insert(snapshot.preview.end(), {id.getNum(), balance[id], planned[id], fitting[id]});
		snapshot.previewNames.push_back(thorBoundedText(id.toResource()->getNameTranslated()));
	}
}

void publishThorRecruitmentContext(ThorContextRecord next)
{
	publishThorWindowContext(std::move(next));
}

#endif
