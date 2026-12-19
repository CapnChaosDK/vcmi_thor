/*
 * BattleResultWindow.h, part of VCMI engine
 *
 * Authors: listed in file AUTHORS in main folder
 *
 * License: GNU General Public License v2.0 or later
 * Full text of license available in license.txt file, in main folder
 *
 */
#pragma once

#include "../gui/CIntObject.h"
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
#include "../../lib/thor/ThorDialog.h"
#endif

#include "../../lib/texts/MetaString.h"
#include "../../lib/filesystem/ResourcePath.h"

struct BattleResult;
struct ThorActionRequest;

class CLabel;
class CButton;
class CAnimImage;
class VideoWidget;
class CPlayerInterface;
class CTextBox;

struct BattleResultResources
{
	VideoPath prologueVideo;
	VideoPath loopedVideo;
	AudioPath musicName;
	MetaString resultText;
};

/// Class which is responsible for showing the battle result window
class BattleResultWindow : public WindowBase
{
private:
	std::shared_ptr<CPicture> background;
	std::vector<std::shared_ptr<CLabel>> labels;
	std::shared_ptr<CButton> exit;
	std::shared_ptr<CButton> repeat;
	std::vector<std::shared_ptr<CAnimImage>> icons;
	std::shared_ptr<CTextBox> description;
	std::shared_ptr<VideoWidget> videoPlayer;
	CPlayerInterface & owner;
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
	ThorResultCards thorCards;
	std::string thorSummary;
	int thorPage = 0;
	void publishThorResult();
#endif

	BattleResultResources getResources(const BattleResult & br);

	void buttonPressed(int button); //internal function for button callbacks
public:
	BattleResultWindow(const BattleResult & br, CPlayerInterface & _owner, bool allowReplay = false);

	void bExitf(); //exit button callback
	void bRepeatf(); //repeat button callback
	std::function<void(int result)> resultCallback; //callback receiving which button was pressed

	void activate() override;
	void deactivate() override;
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
	bool executeThorResult(const ThorActionRequest & request);
#endif
};
