/*
 * ThorVisualAssetPublisher.cpp, part of VCMI engine
 *
 * Authors: listed in file AUTHORS in main folder
 *
 * License: GNU General Public License v2.0 or later
 * Full text of license available in license.txt file, in main folder
 *
 */
#include "StdInc.h"

#include "ThorVisualAssetPublisher.h"

#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)

#include "GameEngine.h"
#include "render/CAnimation.h"
#include "render/IRenderHandler.h"
#include "render/Canvas.h"
#include "render/CanvasImage.h"
#include "../render/Colors.h"

#include "../../lib/CAndroidVMHelper.h"
#include "../../lib/GameLibrary.h"
#include "../../lib/VCMIDirs.h"
#include "../../lib/filesystem/Filesystem.h"
#include "../../lib/entities/artifact/CArtHandler.h"
#include "../../lib/entities/hero/CHeroHandler.h"
#include "../../lib/CCreatureHandler.h"
#include "../../lib/entities/faction/CFaction.h"
#include "../../lib/entities/faction/CTown.h"
#include "../../lib/entities/faction/CTownHandler.h"
#include "../../lib/thor/ThorVisualAssetCache.h"

#include <fstream>

namespace
{
	ThorVisualAssetCache & thorVisualAssetCache()
	{
		static ThorVisualAssetCache cache;
		return cache;
	}

	ThorVisualAssetPayload unavailableThorVisualAsset(std::uint64_t key)
	{
		ThorVisualAssetPayload result;
		result.key = key;
		return result;
	}

	ThorVisualAssetPayload loadThorVisualAsset(std::uint64_t key)
	{
		ThorVisualAssetPayload result;
		result.key = key;
		if(!isThorVisualAssetKey(key) || !LIBRARY)
			return result;
		try
		{
			const auto kind = static_cast<ThorVisualAssetKind>(key >> 56);
			const auto typeId = static_cast<int>((key & 0xffffffffULL) - 1);
			AnimationPath path;
			int frame = -1;
			if(kind == ThorVisualAssetKind::RESOURCE || kind == ThorVisualAssetKind::SECONDARY_SKILL)
				frame = typeId;
			else if(kind == ThorVisualAssetKind::CREATURE)
			{
				if(!LIBRARY->creh || typeId >= static_cast<int>(LIBRARY->creh->objects.size())
					|| !LIBRARY->creh->objects[typeId])
					return result;
				frame = LIBRARY->creh->objects[typeId]->getIconIndex();
			}
			else if(kind == ThorVisualAssetKind::TOWN)
				frame = typeId;
			else if(kind == ThorVisualAssetKind::ARTIFACT)
			{
				if(!LIBRARY->arth || typeId >= static_cast<int>(LIBRARY->arth->objects.size())
					|| !LIBRARY->arth->objects[typeId])
					return result;
				frame = LIBRARY->arth->objects[typeId]->getIconIndex();
			}
			else if(kind == ThorVisualAssetKind::HERO || kind == ThorVisualAssetKind::TAVERN_PORTRAIT)
			{
				if(!LIBRARY->heroh || typeId >= static_cast<int>(LIBRARY->heroh->objects.size())
					|| !LIBRARY->heroh->objects[typeId])
					return result;
				frame = LIBRARY->heroh->objects[typeId]->getIconIndex();
			}
			else if(kind == ThorVisualAssetKind::SPELL_EFFECT && typeId < std::numeric_limits<int>::max())
				frame = typeId + 1; // Same SpellInt frame convention as StackInfoBasicPanel.
			std::shared_ptr<IImage> image;
			const bool texture = kind == ThorVisualAssetKind::INTERFACE && typeId == 0;
			if(texture)
				image = ENGINE->renderHandler().loadImage(ImagePath::builtin("DIBOXBCK"), EImageBlitMode::OPAQUE);
			else
			{
				if((kind == ThorVisualAssetKind::TOWN_SERVICE || kind == ThorVisualAssetKind::BUILDING))
				{
					// Same order as ThorTownService. Resolve only installed faction artwork.
					static const BuildingID buildings[] = {BuildingID::TOWN_HALL, BuildingID::FORT, BuildingID::TAVERN,
						BuildingID::MAGES_GUILD_1, BuildingID::MARKETPLACE, BuildingID::BLACKSMITH, BuildingID::SHIPYARD};
					const bool exact = kind == ThorVisualAssetKind::BUILDING;
					const auto faction = typeId / (exact ? 65536u : std::size(buildings));
					if(!LIBRARY->townh || faction >= LIBRARY->townh->objects.size()
						|| !LIBRARY->townh->objects[faction] || !LIBRARY->townh->objects[faction]->town)
						return result;
					path = LIBRARY->townh->objects[faction]->town->clientInfo.buildingsIcons;
					frame = exact ? typeId % 65536 : buildings[typeId % std::size(buildings)].getNum();
				}
				else if(kind == ThorVisualAssetKind::INTERFACE)
				{
					// Fixed IDs shared with ThorSkin. Never accept paths from Android.
					static constexpr const char * buttons[] = {
						"IAM000", "IAM005", "IAM007", "IAM002", "IAM001", "IAM011", "IAM006",
						"ICM006", "ICM007", "ICM004", "ICM005", "ICM002", "ICM001", "ICM011", "ICM012", "IOK6432"
					};
					if(typeId < 1 || typeId > std::size(buttons))
						return result;
					path = AnimationPath::builtin(buttons[typeId - 1]);
					frame = 0;
				}
				else
				{
					const auto animationName = thorVisualAssetAnimationName(kind);
					if(frame < 0 || animationName.empty())
						return result;
					path = AnimationPath::builtin(std::string(animationName));
				}
				const auto animation = ENGINE->renderHandler().loadAnimation(path, EImageBlitMode::COLORKEY);
				if(!animation || static_cast<std::size_t>(frame) >= animation->size())
					return result;
				image = animation->getImage(static_cast<std::size_t>(frame), 0, false);
			}
			if(!image || image->width() <= 0 || image->height() <= 0
				|| ((kind == ThorVisualAssetKind::TOWN_SERVICE || kind == ThorVisualAssetKind::BUILDING) ? (image->width() > 256 || image->height() > 256)
				: !texture && (image->width() > static_cast<int>(THOR_VISUAL_ASSET_MAX_DIMENSION)
				|| image->height() > static_cast<int>(THOR_VISUAL_ASSET_MAX_DIMENSION))))
				return result;

			boost::system::error_code error;
			const auto directory = VCMIDirs::get().userCachePath() / "thor-visual-assets";
			boost::filesystem::create_directories(directory, error);
			if(error)
				return result;
			const auto file = directory / boost::filesystem::unique_path("vcmi-thor-visual-%%%%-%%%%.png", error);
			if(error)
				return result;
			struct TemporaryImage
			{
				boost::filesystem::path path;
				~TemporaryImage()
				{
					boost::system::error_code cleanupError;
					boost::filesystem::remove(path, cleanupError);
				}
			} temporary{file};

			const int limit = static_cast<int>(THOR_VISUAL_ASSET_MAX_DIMENSION);
			Point dimensions(std::min<int>(limit, image->width()), std::min<int>(limit, image->height()));
			const bool scale = (kind == ThorVisualAssetKind::TOWN_SERVICE || kind == ThorVisualAssetKind::BUILDING) && (image->width() > limit || image->height() > limit);
			if(scale)
			{
				const int longest = std::max(image->width(), image->height());
				dimensions = Point(std::max(1, image->width() * limit / longest), std::max(1, image->height() * limit / longest));
			}
			auto bitmap = ENGINE->renderHandler().createImage(dimensions, CanvasScalingPolicy::IGNORE);
			{
				auto canvas = bitmap->getCanvas();
				canvas.drawColor(Rect(Point(0, 0), dimensions), Colors::TRANSPARENCY);
				if(scale)
				{
					auto original = ENGINE->renderHandler().createImage(Point(image->width(), image->height()), CanvasScalingPolicy::IGNORE);
					auto source = original->getCanvas();
					source.drawColor(Rect(0, 0, image->width(), image->height()), Colors::TRANSPARENCY);
					source.draw(image, Point(0, 0));
					canvas.drawScaled(source, Point(0, 0), dimensions);
				}
				else
					canvas.draw(image, Point(0, 0));
			}
			bitmap->exportBitmap(file);
			const auto size = boost::filesystem::file_size(file, error);
			if(error || size == 0 || size > THOR_VISUAL_ASSET_MAX_PAYLOAD_BYTES)
				return result;
			std::ifstream input(file.string(), std::ios::binary);
			if(!input)
				return result;
			result.pngBytes.resize(static_cast<std::size_t>(size));
			input.read(reinterpret_cast<char *>(result.pngBytes.data()), static_cast<std::streamsize>(size));
			if(!input || static_cast<std::size_t>(input.gcount()) != result.pngBytes.size())
				return unavailableThorVisualAsset(key);
			result.width = static_cast<std::uint16_t>(dimensions.x);
			result.height = static_cast<std::uint16_t>(dimensions.y);
			if(!isThorVisualAssetPayloadValid(result))
				return unavailableThorVisualAsset(key);
			return result;
		}
		catch(const std::exception &)
		{
			return unavailableThorVisualAsset(key);
		}
	}
}

void publishThorVisualAssets(const ThorContextRecord & context)
{
	auto keys = collectThorContextVisualAssetKeys(context);
	if(context.construction)
	{
		const auto & panel = *context.construction;
		for(const auto & resource : panel.resources)
			keys.push_back(thorVisualAssetKey(ThorVisualAssetKind::RESOURCE, resource.id));
		for(const auto & row : panel.rows)
			if(panel.faction < 32768 && row.building < 65536 && keys.size() < THOR_VISUAL_ASSET_CACHE_MAX_ENTRIES)
				keys.push_back(thorVisualAssetKey(ThorVisualAssetKind::BUILDING, panel.faction * 65536 + row.building));
	}
	const bool adventure = context.contextId == ThorContextIds::ADVENTURE_MAP;
	const bool battle = context.contextId == ThorContextIds::BATTLE || context.contextId == ThorContextIds::BATTLE_TACTICS;
	if(context.contextId == ThorContextIds::BATTLE_RESULT)
	{
		keys.push_back(thorVisualAssetKey(ThorVisualAssetKind::INTERFACE, 16));
		for(const auto & entry : context.browserEntries)
			if(entry.target > 0)
				keys.push_back(thorCreatureVisualAssetKey(entry.target - 1));
	}
	if(adventure || battle || context.contextId == ThorContextIds::TOWN_WINDOW || context.contextId == ThorContextIds::SPELLBOOK || context.contextId == ThorContextIds::BATTLE_RESULT)
		keys.push_back(thorVisualAssetKey(ThorVisualAssetKind::INTERFACE, 0));
	if(adventure || battle)
		for(int id = adventure ? 1 : 8; id <= (adventure ? 7 : 15); ++id)
			keys.push_back(thorVisualAssetKey(ThorVisualAssetKind::INTERFACE, id));
	if(context.contextId == ThorContextIds::SPELLBOOK && context.spellbook && context.spellbook->valid())
		for(const auto & row : context.spellbook->rows)
		{
			if(keys.size() >= THOR_VISUAL_ASSET_CACHE_MAX_ENTRIES)
				break;
			if(row.combat == context.spellbook->battle)
				keys.push_back(thorVisualAssetKey(ThorVisualAssetKind::SPELL_EFFECT, row.id));
		}
	CAndroidVMHelper android;
	auto & cache = thorVisualAssetCache();
	for(const auto key : keys)
	{
		if(android.hasThorVisualAsset(key))
			continue;
		auto payload = cache.get(key);
		if(!payload)
		{
			payload = loadThorVisualAsset(key);
			cache.put(*payload);
		}
		android.publishThorVisualAsset(context.revision, *payload);
	}
}

#endif
