/*
 * InfoWindows.h, part of VCMI engine
 *
 * Authors: listed in file AUTHORS in main folder
 *
 * License: GNU General Public License v2.0 or later
 * Full text of license available in license.txt file, in main folder
 *
 */
#pragma once

#include "CWindowObject.h"
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
#include "../../lib/thor/ThorAction.h"
#include "../../lib/thor/ThorContext.h"
#endif
#include "../gui/TextAlignment.h"
#include "../../lib/FunctionList.h"

class CGObjectInstance;
class CGTownInstance;
class CGHeroInstance;
class CGGarrison;
class CGCreature;
class CGTeleport;
class CGObelisk;

class CComponent;
class CComponentBox;
class CPlayerInterface;
class CSelectableComponent;
class CTextBox;
class CButton;
class CFilledTexture;
class FilledTexturePlayerColored;
class TransparentFilledRectangle;
class CMinimapInstance;
class CLabel;
class CSlider;

/// text + comp. + ok button
class CInfoWindow : public WindowBase
{
public:
	using TButtonsInfo = std::vector<std::pair<AnimationPath, CFunctionList<void()>>>;
	using TCompsInfo = std::vector<std::shared_ptr<CComponent>>;
	QuestionID ID; //for identification
	std::shared_ptr<CFilledTexture> backgroundTexture;
	std::shared_ptr<CTextBox> text;
	std::shared_ptr<CComponentBox> components;
	std::vector<std::shared_ptr<CButton>> buttons;
	#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
	private:
	std::size_t thorDialogPage = 0;
	CPlayerInterface * thorQuestionInterface = nullptr;
	std::string thorOfferDetails;
	void configureThorDialog(ThorMenuModalType type);
	ThorMenuModalType thorMenuModalType = ThorMenuModalType::NONE;
	std::string thorMenuModalSourceContext;
	IShowActivatable * thorMenuModalSourceOwner = nullptr;
	void configureThorMenuModal(ThorMenuModalType type, IShowActivatable * sourceOwner, std::string sourceContext);
	public:
	void activate() override;
	void deactivate() override;
	void publishThorMenuModalContext();
	bool matchesThorMenuModalContext(const ThorContextRecord & context) const;
	bool executeThorMenuModalAction(ThorAction action);
	#endif

	uint32_t closeTimeLeft = 0; // ms, 0 keeps the window open until a button is pressed

	void close() override;
	void showAll(Canvas & to) override;
	void tick(uint32_t msPassed) override;

	/// closes the window on its own, as if nobody had answered
	void closeAfter(uint32_t ms);

	void sliderMoved(int to);

	CInfoWindow(const std::string & Text, PlayerColor player, const TCompsInfo & comps = TCompsInfo(), const TButtonsInfo & Buttons = TButtonsInfo());
	CInfoWindow();
	~CInfoWindow();

	//use only before the game starts! (showYesNoDialog in GAME->interface() must be used then)
	static void showInfoDialog(const std::string & text, const TCompsInfo & components, PlayerColor player = PlayerColor(1));
	/// questionID must be set when this dialog is an answer to a question asked by server, so that this window does not get closed without answering
	static void showYesNoDialog(const std::string & text, const TCompsInfo & components, const CFunctionList<void()> & onYes, const CFunctionList<void()> & onNo, PlayerColor player = PlayerColor(1), uint32_t timeoutMs = 0, QuestionID questionID = QuestionID::NONE);
	#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
	static void showThorMenuConfirmation(const std::string & text, const CFunctionList<void()> & onYes,
		const CFunctionList<void()> & onNo, ThorMenuModalType type, IShowActivatable * sourceOwner,
		const std::string & sourceContext, PlayerColor player = PlayerColor(1));
	static void showThorMenuInformation(const std::string & text, ThorMenuModalType type,
		IShowActivatable * sourceOwner, const std::string & sourceContext, PlayerColor player = PlayerColor(1));
	#endif
	static std::shared_ptr<CInfoWindow> create(const std::string & text, PlayerColor playerID = PlayerColor(1), const TCompsInfo & components = TCompsInfo());

	/// create text from title and description: {title}\n\n description
	static std::string genText(const std::string & title, const std::string & description);
};

/// popup displayed on R-click
class CRClickPopup : public WindowBase
{
public:
	bool isPopupWindow() const override;

	static std::shared_ptr<WindowBase> createCustomInfoWindow(Point position, const CGObjectInstance * specific);
	static void createAndPush(const std::string & txt, const CInfoWindow::TCompsInfo & comps = CInfoWindow::TCompsInfo());
	static void createAndPush(const std::string & txt, const std::shared_ptr<CComponent> & component);
	static void createAndPush(const CGObjectInstance * obj, const Point & p, ETextAlignment alignment = ETextAlignment::BOTTOMRIGHT);
};

/// popup displayed on R-click
class CRClickPopupInt : public CRClickPopup
{
	std::shared_ptr<CIntObject> inner;

	Point dragDistance;

public:
	CRClickPopupInt(const std::shared_ptr<CIntObject> & our);
	~CRClickPopupInt();
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
	void activate() override;
	void deactivate() override;
#endif

	void mouseDraggedPopup(const Point & cursorPosition, const Point & lastUpdateDistance) override;
};

/// adventure map popup
class AdventureMapPopup : public CWindowObject
{
	Point dragDistance;

public:
	template<typename... Args>
		requires (sizeof...(Args) != 1 || (!std::is_base_of_v<AdventureMapPopup, std::remove_cvref_t<Args>> && ...))
	AdventureMapPopup(Args&&... args);
	void mouseDraggedPopup(const Point & cursorPosition, const Point & lastUpdateDistance) override;
};

/// popup on adventure map for town\hero and other objects with customized popup content
class CInfoBoxPopup : public AdventureMapPopup
{
	std::shared_ptr<CIntObject> tooltip;

public:
	CInfoBoxPopup(Point position, const CGTownInstance * town);
	CInfoBoxPopup(Point position, const CGHeroInstance * hero);
	CInfoBoxPopup(Point position, const CGGarrison * garr);
	CInfoBoxPopup(Point position, const CGCreature * creature);
};

#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
void publishThorEncounterContext(ThorContextRecord context = {});
#endif

/// component selection window
class CSelWindow : public CInfoWindow
{
public:
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
private:
	CPlayerInterface * thorChoiceInterface = nullptr;
	IShowActivatable * thorChoiceParent = nullptr;
	std::vector<std::shared_ptr<CSelectableComponent>> thorChoices;
	int thorChoicePage = 0;
	int thorChoiceTextPage = 0;
	std::uint64_t thorChoiceEpoch = 0;
public:
	void configureThorEncounter(CPlayerInterface * player);
	void activate() override;
	void deactivate() override;
	void publishThorEncounter();
	bool executeThorEncounter(const ThorActionRequest & request);
#endif
	void madeChoice(); //looks for selected component and calls callback
	void madeChoiceAndClose();
	CSelWindow(const std::string & text, PlayerColor player, int charperline, const std::vector<std::shared_ptr<CSelectableComponent>> & comps, const std::vector<std::pair<AnimationPath,CFunctionList<void()> > > &Buttons, QuestionID questionID);
};

class MinimapWithIcons : public CIntObject
{
	std::shared_ptr<TransparentFilledRectangle> background1;
	std::shared_ptr<TransparentFilledRectangle> background2;

	std::shared_ptr<CMinimapInstance> map1;
	std::shared_ptr<CMinimapInstance> map2;

	std::vector<std::shared_ptr<CPicture>> iconsOverlay;
	std::shared_ptr<CSlider> slider;

	std::vector<std::pair<const int3, const ImagePath>> icons;
public:
	MinimapWithIcons(const Point & position);

	void recreate();
	void addIcon(const int3 & coordinates, const ImagePath & image);
};

class TeleporterPopup : public AdventureMapPopup
{
	std::shared_ptr<FilledTexturePlayerColored> filledBackground;
	std::shared_ptr<MinimapWithIcons> minimap;
	std::shared_ptr<CLabel> labelTitle;

public:
	TeleporterPopup(const Point & position, const CGTeleport * teleporter);
};

class KeymasterPopup : public AdventureMapPopup
{
	std::shared_ptr<FilledTexturePlayerColored> filledBackground;
	std::shared_ptr<MinimapWithIcons> minimap;
	std::shared_ptr<CLabel> labelTitle;
	std::shared_ptr<CLabel> labelDescription;

public:
	KeymasterPopup(const Point & position, const CGObjectInstance * keyObject);
};

class ObeliskPopup : public AdventureMapPopup
{
	std::shared_ptr<FilledTexturePlayerColored> filledBackground;
	std::shared_ptr<MinimapWithIcons> minimap;
	std::shared_ptr<CLabel> labelTitle;
	std::shared_ptr<CLabel> labelDescription;

public:
	ObeliskPopup(const Point & position, const CGObelisk * obelisk);
};

class SearchPopup : public AdventureMapPopup
{
	std::shared_ptr<FilledTexturePlayerColored> filledBackground;
	std::shared_ptr<MinimapWithIcons> minimap;
	std::shared_ptr<CLabel> labelTitle;

public:
	SearchPopup(std::vector<const CGObjectInstance *> objs);
};
