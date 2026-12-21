/*
 * InfoWindows.cpp, part of VCMI engine
 *
 * Authors: listed in file AUTHORS in main folder
 *
 * License: GNU General Public License v2.0 or later
 * Full text of license available in license.txt file, in main folder
 *
 */
#include "StdInc.h"
#include "InfoWindows.h"
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
#include "../../lib/thor/ThorDialog.h"
#include "../thor/ThorVisualAssetPublisher.h"
#endif

#include "../CPlayerInterface.h"
#include "../PlayerLocalState.h"

#include "../adventureMap/AdventureMapInterface.h"
#include "../adventureMap/CMinimap.h"
#include "../GameEngine.h"
#include "../GameInstance.h"
#include "../gui/CursorHandler.h"
#include "../gui/Shortcut.h"
#include "../gui/WindowHandler.h"
#include "../widgets/Buttons.h"
#include "../widgets/CComponent.h"
#include "../widgets/GraphicalPrimitiveCanvas.h"
#include "../widgets/Images.h"
#include "../widgets/MiscWidgets.h"
#include "../widgets/TextControls.h"
#include "../widgets/Slider.h"
#include "CMessage.h"

#include "../../lib/CConfigHandler.h"
#include "../../lib/callback/CCallback.h"
#include "../../lib/gameState/InfoAboutArmy.h"
#include "../../lib/mapObjects/CGCreature.h"
#include "../../lib/mapObjects/CGHeroInstance.h"
#include "../../lib/mapObjects/CGTownInstance.h"
#include "../../lib/mapObjects/Quest.h"
#include "../../lib/mapObjects/MiscObjects.h"
#include "../../lib/ConditionalWait.h"
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
#include "../../lib/CAndroidVMHelper.h"
#include "../../lib/thor/ThorAction.h"
#include "../../lib/thor/ThorContext.h"
#endif

CSelWindow::CSelWindow( const std::string & Text, PlayerColor player, int charperline, const std::vector<std::shared_ptr<CSelectableComponent>> & comps, const std::vector<std::pair<AnimationPath, CFunctionList<void()>>> & Buttons, QuestionID questionID)
{
	OBJECT_CONSTRUCTION;

	backgroundTexture = std::make_shared<CFilledTexture>(ImagePath::builtin("DiBoxBck"), pos);

	ID = questionID;
	for(int i = 0; i < Buttons.size(); i++)
	{
		buttons.push_back(std::make_shared<CButton>(Point(0, 0), Buttons[i].first, CButton::tooltip(), Buttons[i].second));
		if(!i && questionID.getNum() >= 0)
			buttons.back()->addCallback(std::bind(&CSelWindow::madeChoice, this));
		buttons[i]->addCallback(std::bind(&CInfoWindow::close, this)); //each button will close the window apart from call-defined actions
	}

	text = std::make_shared<CTextBox>(Text, Rect(0, 0, 250, 100), 0, FONT_MEDIUM, ETextAlignment::CENTER, Colors::WHITE);

	if(buttons.size() > 1 && questionID.getNum() >= 0) //cancel button functionality
		buttons.back()->addCallback([questionID](){GAME->interface()->cb->selectionMade(0, questionID);});

	if(buttons.size() == 1)
		buttons.front()->assignedKey = EShortcut::GLOBAL_RETURN;

	if(buttons.size() == 2)
	{
		buttons.front()->assignedKey = EShortcut::GLOBAL_ACCEPT;
		buttons.back()->assignedKey = EShortcut::GLOBAL_CANCEL;
	}

	if(!comps.empty())
	{
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
		thorChoices = comps;
		components = std::make_shared<CComponentBox>(comps, Rect(0,0,0,0), [this](int selection)
		{
			thorChoicePage = selection / THOR_ENCOUNTER_PAGE_SIZE;
			thorChoiceTextPage = 0;
			if(thorChoiceInterface)
				publishThorEncounter();
		});
#else
		components = std::make_shared<CComponentBox>(comps, Rect(0,0,0,0));
#endif
		for (auto & comp : comps)
			comp->onChoose = [this](){ madeChoiceAndClose(); };
	}

	CMessage::drawIWindow(this, Text, player);
}

void CSelWindow::madeChoice()
{
	if(ID.getNum() < 0)
		return;
	int ret = -1;
	if(components)
		ret = components->selectedIndex();

	GAME->interface()->cb->selectionMade(ret + 1, ID);
}

void CSelWindow::madeChoiceAndClose()
{
	madeChoice();
	close();
}

CInfoWindow::CInfoWindow(const std::string & Text, PlayerColor player, const TCompsInfo & comps, const TButtonsInfo & Buttons)
{
	OBJECT_CONSTRUCTION;

	backgroundTexture = std::make_shared<CFilledTexture>(ImagePath::builtin("DiBoxBck"), pos);

	ID = QuestionID(-1);
	for(const auto & Button : Buttons)
	{
		auto button = std::make_shared<CButton>(Point(0, 0), Button.first, CButton::tooltip(), std::bind(&CInfoWindow::close, this));
		button->setBorderColor(Colors::METALLIC_GOLD);
		button->addCallback(Button.second); //each button will close the window apart from call-defined actions
		buttons.push_back(button);
	}

	text = std::make_shared<CTextBox>(Text, Rect(0, 0, 250, 100), 0, FONT_MEDIUM, ETextAlignment::CENTER, Colors::WHITE);
	if(!text->slider)
	{
		int finalWidth = std::min(250, text->label->textSize.x + 32);
		int finalHeight = text->label->textSize.y;
		text->resize(Point(finalWidth, finalHeight));
	}

	if(buttons.size() == 1)
		buttons.front()->assignedKey = EShortcut::GLOBAL_RETURN;

	if(buttons.size() == 2)
	{
		buttons.front()->assignedKey = EShortcut::GLOBAL_ACCEPT;
		buttons.back()->assignedKey = EShortcut::GLOBAL_CANCEL;
	}

	if(!comps.empty())
		components = std::make_shared<CComponentBox>(comps, Rect(0,0,0,0));

	CMessage::drawIWindow(this, Text, player);
}

CInfoWindow::CInfoWindow()
{
	ID = QuestionID(-1);
}

void CInfoWindow::close()
{
	WindowBase::close();

	if(GAME->interface())
		GAME->interface()->showingDialog->setFree();
}

void CInfoWindow::closeAfter(uint32_t ms)
{
	closeTimeLeft = ms;
	addUsedEvents(TIME);
}

void CInfoWindow::tick(uint32_t msPassed)
{
	if(closeTimeLeft == 0)
		return;

	closeTimeLeft -= std::min(closeTimeLeft, msPassed);
	if(closeTimeLeft == 0)
		close();
}

void CInfoWindow::showAll(Canvas & to)
{
	CIntObject::showAll(to);
	CMessage::drawBorder(GAME->interface() ? GAME->interface()->playerID : PlayerColor(1), to, pos.w+28, pos.h+29, pos.x-14, pos.y-15);
}

CInfoWindow::~CInfoWindow() = default;

void CInfoWindow::showInfoDialog(const std::string & text, const TCompsInfo & components, PlayerColor player)
{
	ENGINE->windows().pushWindow(CInfoWindow::create(text, player, components));
}

void CInfoWindow::showYesNoDialog(const std::string & text, const TCompsInfo & components, const CFunctionList<void()> & onYes, const CFunctionList<void()> & onNo, PlayerColor player, uint32_t timeoutMs, QuestionID questionID)
{
	assert(!GAME->interface() || GAME->interface()->showingDialog->isBusy());
	std::vector<std::pair<AnimationPath, CFunctionList<void()>>> pom;
	pom.emplace_back(AnimationPath::builtin("IOKAY.DEF"), nullptr);
	pom.emplace_back(AnimationPath::builtin("ICANCEL.DEF"), nullptr);
	auto temp = std::make_shared<CInfoWindow>(text, player, components, pom);

	temp->buttons[0]->addCallback(onYes);
	temp->buttons[1]->addCallback(onNo);
	temp->ID = questionID;
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
	temp->configureThorDialog(ThorMenuModalType::CONFIRMATION);
	if(questionID != QuestionID::NONE && GAME->interface())
	{
		temp->thorQuestionInterface = GAME->interface();
		temp->thorOfferDetails = temp->thorQuestionInterface->thorFreeCreatureOffer(text);
	}
#endif
	if(timeoutMs > 0)
		temp->closeAfter(timeoutMs);

	ENGINE->windows().pushWindow(temp);
}

#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
void publishThorEncounterContext(ThorContextRecord context)
{
	const auto previous = thorContextStore().snapshot().revision;
	context = thorContextStore().publishNext(std::move(context));
	if(context.revision == previous)
		return;

	CAndroidVMHelper bridge;
	bridge.publishThorContext(context.revision, context.contextId, context.title, context.status, context.details);
	bridge.publishThorActionState(context.revision, context.enabledActionMask, context.activeActionMask);
	if(context.contextId == ThorContextIds::ENCOUNTER_CHOICE || context.contextId == ThorContextIds::KINGDOM_OVERVIEW
		|| context.contextId == ThorContextIds::DIALOG_INFORMATION
		|| context.contextId == ThorContextIds::THIEVES_GUILD || context.contextId == ThorContextIds::BATTLE_RESULT)
		bridge.publishThorBrowser(context.revision, context.browserPage, context.browserPageCount, context.browserEntries);
	if(context.contextId == ThorContextIds::BATTLE_RESULT)
		publishThorVisualAssets(context);
}

void CSelWindow::configureThorEncounter(CPlayerInterface * player)
{
	thorChoiceInterface = player;
	thorChoiceParent = ENGINE->windows().topWindow<IShowActivatable>().get();
}

void CSelWindow::activate()
{
	CInfoWindow::activate();
	if(thorChoiceInterface)
		publishThorEncounter();
}

void CSelWindow::deactivate()
{
	CInfoWindow::deactivate();
	if(thorChoiceInterface)
	{
		thorActionQueue().clear();
		publishThorEncounterContext();
	}
}

void CSelWindow::publishThorEncounter()
{
	if(!isActive() || !ENGINE->windows().isTopWindow(this))
		return;
	if(GAME->interface() != thorChoiceInterface || !thorChoiceParent
		|| !ENGINE->windows().isTopWindowWithParent(this, thorChoiceParent)
		|| thorChoices.size() > THOR_ENCOUNTER_MAX_CHOICES)
	{
		publishThorEncounterContext();
		return;
	}

	const int count = static_cast<int>(thorChoices.size());
	const int selected = components ? components->selectedIndex() : -1;
	auto labelFor = [](const CComponent & component)
	{
		auto label = component.getSubtitle();
		if(component.data.type == ComponentType::RESOURCE && !component.data.value)
			return std::string{};
		if(component.data.type == ComponentType::RESOURCE || component.data.type == ComponentType::RESOURCE_PER_DAY)
			label += " " + GAME->translator().translate("core.restypes", component.data.subType.getNum());
		if(component.data.type == ComponentType::EXPERIENCE)
			label += " " + GAME->translator().translate("vcmi.stackExperience.table.experience");
		std::replace(label.begin(), label.end(), '\n', ' ');
		return label;
	};

	ThorContextRecord context;
	context.contextId = ThorContextIds::ENCOUNTER_CHOICE;
	context.nativeOwnerToken = this;
	context.nativeParentToken = thorChoiceParent;
	context.actionEpoch = thorChoiceEpoch;
	context.browserPageCount = std::max(1, (count + THOR_ENCOUNTER_PAGE_SIZE - 1) / THOR_ENCOUNTER_PAGE_SIZE);
	context.browserPage = thorChoicePage;
	context.encounterSelection = selected;
	auto question = text && text->label ? text->label->getText() : std::string{};
	if(selected >= 0 && selected < count)
	{
		context.status = labelFor(*thorChoices[selected]);
		if(!thorEncounterLabelValid(context.status))
		{
			publishThorEncounterContext();
			return;
		}
		// Resource and experience descriptions are generic help, not encounter text.
		const auto type = thorChoices[selected]->data.type;
		if(type == ComponentType::RESOURCE || type == ComponentType::EXPERIENCE)
		{
			if(question.empty())
				question = context.status;
		}
		else
		{
			const auto description = thorChoices[selected]->getDescription();
			if(!description.empty())
				question += "\n\n" + context.status + "\n" + description;
		}
		if(!buttons.empty() && !buttons[0]->isBlocked() && !buttons[0]->isDisabled())
			context.enabledActionMask |= thorActionMask(ThorAction::WINDOW_CONFIRM);
	}
	const auto pages = thorEncounterPages(question);
	if(pages.empty())
	{
		publishThorEncounterContext();
		return;
	}
	thorEncounterText(context, pages, thorChoiceTextPage);
	if(buttons.size() > 1 && !buttons[1]->isBlocked() && !buttons[1]->isDisabled())
		context.enabledActionMask |= thorActionMask(ThorAction::WINDOW_CLOSE);
	if(thorChoicePage > 0)
		context.enabledActionMask |= thorActionMask(ThorAction::LOAD_BROWSER_PREVIOUS_PAGE);
	if(thorChoicePage + 1 < context.browserPageCount)
		context.enabledActionMask |= thorActionMask(ThorAction::LOAD_BROWSER_NEXT_PAGE);
	const int pageStart = thorChoicePage * THOR_ENCOUNTER_PAGE_SIZE;
	const int pageEnd = std::min(count, pageStart + THOR_ENCOUNTER_PAGE_SIZE);
	for(int i = pageStart; i < pageEnd; ++i)
	{
		auto label = labelFor(*thorChoices[i]);
		if(!thorEncounterLabelValid(label))
		{
			publishThorEncounterContext();
			return;
		}
		context.browserEntries.push_back({i, std::move(label), true, i == selected});
		context.browserNativeKeys.push_back(std::to_string(i));
		context.enabledActionMask |= thorActionMask(ThorAction::LOAD_BROWSER_SELECT);
	}
	publishThorEncounterContext(std::move(context));
}

bool CSelWindow::executeThorEncounter(const ThorActionRequest & request)
{
	publishThorEncounter();
	const auto context = thorContextStore().snapshot();
	if(!thorEncounterOwnerMatches(context, this, thorChoiceParent,
		isActive() && ENGINE->windows().isTopWindowWithParent(this, thorChoiceParent))
		|| validateThorActionRequest(request, context) != ThorActionValidation::VALID)
		return false;

	if(request.action == ThorAction::WINDOW_CONFIRM || request.action == ThorAction::WINDOW_CLOSE)
	{
		const std::size_t index = request.action == ThorAction::WINDOW_CLOSE ? 1 : 0;
		if(index >= buttons.size())
			return false;
		auto button = buttons[index];
		return !button->isDisabled() && button->invokeThorCallback();
	}

	++thorChoiceEpoch;
	if(request.action == ThorAction::LOAD_BROWSER_SELECT)
		thorChoices[request.targetId]->clickPressed(ENGINE->getCursorPosition());
	else if(request.action == ThorAction::LOAD_BROWSER_PREVIOUS_PAGE)
		--thorChoicePage;
	else if(request.action == ThorAction::LOAD_BROWSER_NEXT_PAGE)
		++thorChoicePage;
	else if(request.action == ThorAction::WINDOW_PREVIOUS)
		--thorChoiceTextPage;
	else if(request.action == ThorAction::WINDOW_NEXT)
		++thorChoiceTextPage;
	publishThorEncounter();
	return true;
}

void CInfoWindow::configureThorDialog(ThorMenuModalType type)
{
	// Information windows can be queued before their eventual parent is active.
	// Bind only when the window enters the MainGUI stack.
	configureThorMenuModal(type, nullptr, {});
}

void CInfoWindow::configureThorMenuModal(ThorMenuModalType type, IShowActivatable * sourceOwner, std::string sourceContext)
{
	thorMenuModalType = type;
	thorMenuModalSourceOwner = sourceOwner;
	thorMenuModalSourceContext = std::move(sourceContext);
}

void CInfoWindow::activate()
{
	WindowBase::activate();
	if(thorMenuModalType == ThorMenuModalType::CONFIRMATION || thorMenuModalType == ThorMenuModalType::INFORMATION)
	{
		const auto stack = ENGINE->windows().findWindows<IShowActivatable>();
		thorMenuModalSourceOwner = stack.size() > 1 ? stack[stack.size() - 2].get() : nullptr;
	}
	if(thorMenuModalType != ThorMenuModalType::NONE)
		publishThorMenuModalContext();
}

void CInfoWindow::deactivate()
{
	WindowBase::deactivate();
	if(thorMenuModalType == ThorMenuModalType::NONE)
		return;
	thorActionQueue().clear();
	ThorContextRecord context;
	context = thorContextStore().publishNext(std::move(context));
	CAndroidVMHelper().publishThorContext(context.revision, context.contextId, context.title, context.status);
	CAndroidVMHelper().publishThorActionState(context.revision, 0, 0);
}

void CInfoWindow::publishThorMenuModalContext()
{
	if(!ENGINE->windows().isTopWindow(this))
		return;
	ThorContextRecord context;
	context.menuModalType = thorMenuModalType;
	context.menuModalSourceContext = thorMenuModalSourceContext;
	context.nativeOwnerToken = this;
	context.nativeParentToken = thorMenuModalSourceOwner;
	context.contextId = thorMenuModalType == ThorMenuModalType::QUIT_CONFIRMATION
		? ThorContextIds::MENU_QUIT_CONFIRMATION
		: thorMenuModalType == ThorMenuModalType::HIGH_SCORE_RESET_CONFIRMATION
			? ThorContextIds::HIGH_SCORE_RESET_CONFIRMATION
			: thorMenuModalType == ThorMenuModalType::MISSING_TUTORIAL_INFORMATION
				? ThorContextIds::TUTORIAL_MISSING_DIALOG
				: thorMenuModalType == ThorMenuModalType::CONFIRMATION ? ThorContextIds::DIALOG_CONFIRMATION
				: thorMenuModalType == ThorMenuModalType::INFORMATION ? ThorContextIds::DIALOG_INFORMATION
				: ThorContextIds::UNKNOWN;
	if(thorQuestionInterface && thorQuestionInterface != GAME->interface())
		context.contextId = ThorContextIds::UNKNOWN;
	const bool parentMatches = thorMenuModalSourceOwner
		&& ENGINE->windows().isTopWindowWithParent(this, thorMenuModalSourceOwner);
	if(thorMenuModalOwnerMatches(context, thorMenuModalType, thorMenuModalSourceContext,
		this, thorMenuModalSourceOwner, isActive(), parentMatches))
	{
		const bool isConfirmation = thorMenuModalType == ThorMenuModalType::QUIT_CONFIRMATION
			|| thorMenuModalType == ThorMenuModalType::HIGH_SCORE_RESET_CONFIRMATION
			|| thorMenuModalType == ThorMenuModalType::CONFIRMATION;
		if((isConfirmation && buttons.size() == 2 && !buttons[0]->isBlocked() && !buttons[1]->isBlocked()
				&& !buttons[0]->isDisabled() && !buttons[1]->isDisabled())
			|| ((thorMenuModalType == ThorMenuModalType::MISSING_TUTORIAL_INFORMATION
				|| thorMenuModalType == ThorMenuModalType::INFORMATION)
				&& buttons.size() == 1 && !buttons[0]->isBlocked() && !buttons[0]->isDisabled()))
		{
			context.enabledActionMask = thorActionMask(ThorAction::WINDOW_CLOSE);
			if(isConfirmation)
				context.enabledActionMask |= thorActionMask(ThorAction::WINDOW_CONFIRM);
			if(thorMenuModalType == ThorMenuModalType::MISSING_TUTORIAL_INFORMATION)
				context.title = text && text->label ? text->label->getText() : std::string();
		}
		else
			context.contextId = ThorContextIds::UNKNOWN;
	}
	const bool generic = thorMenuModalType == ThorMenuModalType::CONFIRMATION
		|| thorMenuModalType == ThorMenuModalType::INFORMATION;
	if(generic && context.contextId != ThorContextIds::UNKNOWN)
	{
		std::string message = text && text->label ? text->label->getText() : std::string{};
		if(!thorOfferDetails.empty()) message += "\n" + thorOfferDetails;
		bool complete = true;
		if(components)
		{
			std::size_t count = 0;
			for(auto * child : components->children)
			{
				auto * component = dynamic_cast<CComponent *>(child);
				if(!component) continue;
				if(++count > 64) { complete = false; break; }
				std::string subtitle = component->getSubtitle();
				if(component->data.type == ComponentType::RESOURCE || component->data.type == ComponentType::RESOURCE_PER_DAY)
					subtitle += " " + GAME->translator().translate("core.restypes", component->data.subType.getNum());
				// An icon with no textual identity must not disappear from a decision.
				if(subtitle.empty()) { complete = false; break; }
				message += "\n" + subtitle;
			}
		}
		const auto pages = complete ? thorDialogPages(message, 96, 12) : std::vector<ThorContextDetails>{};
		if(pages.empty() || !context.enabledActionMask)
			context.contextId = ThorContextIds::UNKNOWN;
		else
		{
			thorDialogPage = std::min(thorDialogPage, pages.size() - 1);
			context.details = pages[thorDialogPage];
			context.browserPage = static_cast<int>(thorDialogPage);
			context.browserPageCount = static_cast<int>(pages.size());
			context.enabledActionMask = thorActionMask(ThorAction::WINDOW_CONFIRM);
			if(thorMenuModalType == ThorMenuModalType::CONFIRMATION)
				context.enabledActionMask |= thorActionMask(ThorAction::WINDOW_CLOSE);
			if(thorDialogPage) context.enabledActionMask |= thorActionMask(ThorAction::WINDOW_PREVIOUS);
			if(thorDialogPage + 1 < pages.size()) context.enabledActionMask |= thorActionMask(ThorAction::WINDOW_NEXT);
		}
	}
	if(context.contextId == ThorContextIds::UNKNOWN)
	{
		context.menuModalType = ThorMenuModalType::NONE;
		context.menuModalSourceContext.clear();
		context.nativeOwnerToken = nullptr;
		context.nativeParentToken = nullptr;
	}
	context = thorContextStore().publishNext(std::move(context));
	CAndroidVMHelper().publishThorContext(context.revision, context.contextId, context.title, context.status, context.details);
	CAndroidVMHelper().publishThorActionState(context.revision, context.enabledActionMask, context.activeActionMask);
	if(generic) CAndroidVMHelper().publishThorBrowser(context.revision, context.browserPage, context.browserPageCount, {});
}

bool CInfoWindow::matchesThorMenuModalContext(const ThorContextRecord & context) const
{
	const bool parentMatches = thorMenuModalSourceOwner
		&& ENGINE->windows().isTopWindowWithParent(const_cast<CInfoWindow *>(this), thorMenuModalSourceOwner);
	return (!thorQuestionInterface || thorQuestionInterface == GAME->interface())
		&& thorMenuModalOwnerMatches(context, thorMenuModalType, thorMenuModalSourceContext,
		this, thorMenuModalSourceOwner, isActive(), parentMatches);
}

bool CInfoWindow::executeThorMenuModalAction(ThorAction action)
{
	const auto context = thorContextStore().snapshot();
	if(!matchesThorMenuModalContext(context) || (context.enabledActionMask & thorActionMask(action)) == 0)
		return false;
	if(action == ThorAction::WINDOW_PREVIOUS || action == ThorAction::WINDOW_NEXT)
	{
		if(thorMenuModalType != ThorMenuModalType::CONFIRMATION && thorMenuModalType != ThorMenuModalType::INFORMATION)
			return false;
		if(action == ThorAction::WINDOW_PREVIOUS) --thorDialogPage;
		else ++thorDialogPage;
		publishThorMenuModalContext();
		return true;
	}
	std::size_t buttonIndex = 0;
	if(action == ThorAction::WINDOW_CLOSE)
		buttonIndex = thorMenuModalType == ThorMenuModalType::MISSING_TUTORIAL_INFORMATION ? 0 : 1;
	else if(action != ThorAction::WINDOW_CONFIRM
		|| thorMenuModalType == ThorMenuModalType::MISSING_TUTORIAL_INFORMATION)
		return false;
	if(buttonIndex >= buttons.size())
		return false;
	auto button = buttons[buttonIndex];
	return button && !button->isDisabled() && button->invokeThorCallback();
}

void CInfoWindow::showThorMenuConfirmation(const std::string & text, const CFunctionList<void()> & onYes,
	const CFunctionList<void()> & onNo, ThorMenuModalType type, IShowActivatable * sourceOwner,
	const std::string & sourceContext, PlayerColor player)
{
	std::vector<std::pair<AnimationPath, CFunctionList<void()>>> buttonInfo;
	buttonInfo.emplace_back(AnimationPath::builtin("IOKAY.DEF"), nullptr);
	buttonInfo.emplace_back(AnimationPath::builtin("ICANCEL.DEF"), nullptr);
	auto window = std::make_shared<CInfoWindow>(text, player, TCompsInfo(), buttonInfo);
	window->buttons[0]->addCallback(onYes);
	window->buttons[1]->addCallback(onNo);
	window->configureThorMenuModal(type, sourceOwner, sourceContext);
	ENGINE->windows().pushWindow(window);
}

void CInfoWindow::showThorMenuInformation(const std::string & text, ThorMenuModalType type,
	IShowActivatable * sourceOwner, const std::string & sourceContext, PlayerColor player)
{
	auto window = create(text, player, {});
	window->configureThorMenuModal(type, sourceOwner, sourceContext);
	ENGINE->windows().pushWindow(window);
}
#endif

std::shared_ptr<CInfoWindow> CInfoWindow::create(const std::string & text, PlayerColor playerID, const TCompsInfo & components)
{
	std::vector<std::pair<AnimationPath, CFunctionList<void()>>> pom;
	pom.emplace_back(AnimationPath::builtin("IOKAY.DEF"), nullptr);
	auto window = std::make_shared<CInfoWindow>(text, playerID, components, pom);
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
	window->configureThorDialog(ThorMenuModalType::INFORMATION);
#endif
	return window;
}

std::string CInfoWindow::genText(const std::string & title, const std::string & description)
{
	return std::string("{") + title + "}" + "\n\n" + description;
}

bool CRClickPopup::isPopupWindow() const
{
	return true;
}

void CRClickPopup::createAndPush(const std::string & txt, const CInfoWindow::TCompsInfo & comps)
{
	PlayerColor player = GAME->interface() ? GAME->interface()->playerID : PlayerColor(1); //if no player, then use blue
	if(settings["session"]["spectate"].Bool()) //TODO: there must be better way to implement this
		player = PlayerColor(1);

	auto temp = std::make_shared<CInfoWindow>(txt, player, comps);
	temp->center(ENGINE->getCursorPosition()); //center on mouse
#ifdef VCMI_MOBILE
	temp->moveBy({0, -temp->pos.h / 2});
#endif
	temp->fitToScreen(10);

	ENGINE->windows().createAndPushWindow<CRClickPopupInt>(temp);
}

void CRClickPopup::createAndPush(const std::string & txt, const std::shared_ptr<CComponent> & component)
{
	CInfoWindow::TCompsInfo intComps;
	intComps.push_back(component);

	createAndPush(txt, intComps);
}

void CRClickPopup::createAndPush(const CGObjectInstance * obj, const Point & p, ETextAlignment alignment)
{
	auto iWin = createCustomInfoWindow(p, obj); //try get custom infowindow for this obj
	if(iWin)
	{
		ENGINE->windows().pushWindow(iWin);
	}
	else
	{
		std::vector<Component> components;
		if(settings["general"]["enableUiEnhancements"].Bool())
		{
			if(GAME->interface()->localState->getCurrentHero())
				components = obj->getPopupComponents(GAME->interface()->localState->getCurrentHero());
			else
				components = obj->getPopupComponents(GAME->interface()->playerID);
		}

		std::vector<std::shared_ptr<CComponent>> guiComponents;
		for(auto & component : components)
			guiComponents.push_back(std::make_shared<CComponent>(component, CComponent::medium));

		if(GAME->interface()->localState->getCurrentHero())
			CRClickPopup::createAndPush(obj->getPopupText(GAME->interface()->localState->getCurrentHero()).toString(&GAME->translator()), guiComponents);
		else
			CRClickPopup::createAndPush(obj->getPopupText(GAME->interface()->playerID).toString(&GAME->translator()), guiComponents);
	}
}

CRClickPopupInt::CRClickPopupInt(const std::shared_ptr<CIntObject> & our) :
	dragDistance(Point(0, 0))
{
	addUsedEvents(DRAG_POPUP);

	ENGINE->cursor().hide();
	inner = our;
	addChild(our.get(), false);
}

CRClickPopupInt::~CRClickPopupInt()
{
	ENGINE->cursor().show();
}

#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
void CRClickPopupInt::activate()
{
	CRClickPopup::activate();
	const auto * info = dynamic_cast<const CInfoWindow *>(inner.get());
	if(!info || !info->text || !info->text->label || ENGINE->windows().topWindow<CRClickPopupInt>().get() != this)
		return;

	// Use only the upper inspection's visible content. No callbacks or lower actions.
	auto message = info->text->label->getText();
	if(info->components)
	{
		for(auto * child : info->components->children)
		{
			const auto * component = dynamic_cast<const CComponent *>(child);
			if(!component)
				continue;
			const auto subtitle = component->getSubtitle();
			if(subtitle.empty() || message.size() + subtitle.size() + 1 > 8192)
				return;
			message += "\n" + subtitle;
		}
	}
	publishThorEncounterContext(thorInspectionContext(message, this, ENGINE->windows().thorParentOfTopWindow(this)));
}

void CRClickPopupInt::deactivate()
{
	if(thorContextStore().snapshot().nativeOwnerToken == this)
		publishThorEncounterContext();
	CRClickPopup::deactivate();
}
#endif

void CRClickPopupInt::mouseDraggedPopup(const Point & cursorPosition, const Point & lastUpdateDistance)
{
	if(!settings["adventure"]["rightButtonDrag"].Bool())
		return;
	
	dragDistance += lastUpdateDistance;
	
	if(dragDistance.length() > 16)
		close();
}

template<typename... Args>
	requires (sizeof...(Args) != 1 || (!std::is_base_of_v<AdventureMapPopup, std::remove_cvref_t<Args>> && ...))
AdventureMapPopup::AdventureMapPopup(Args&&... args) :
	CWindowObject(std::forward<Args>(args)...), dragDistance(Point(0, 0))
{
	addUsedEvents(DRAG_POPUP);
}

void AdventureMapPopup::mouseDraggedPopup(const Point & cursorPosition, const Point & lastUpdateDistance)
{
	if(!settings["adventure"]["rightButtonDrag"].Bool())
		return;
	
	dragDistance += lastUpdateDistance;
	
	if(dragDistance.length() > 16)
		close();
}


CInfoBoxPopup::CInfoBoxPopup(Point position, const CGTownInstance * town)
	: AdventureMapPopup(RCLICK_POPUP | PLAYER_COLORED, ImagePath::builtin("TOWNQVBK"), position)
{
	InfoAboutTown iah;
	GAME->interface()->cb->getTownInfo(town, iah, GAME->interface()->localState->getCurrentArmy()); //todo: should this be nearest hero?

	OBJECT_CONSTRUCTION;
	tooltip = std::make_shared<CTownTooltip>(Point(9, 10), iah);

	if(settings["general"]["enableUiEnhancements"].Bool())
		background->setPlayerColor(town->getOwner());

	addUsedEvents(DRAG_POPUP);

	fitToScreen(10);
}

CInfoBoxPopup::CInfoBoxPopup(Point position, const CGHeroInstance * hero)
	: AdventureMapPopup(RCLICK_POPUP | PLAYER_COLORED, ImagePath::builtin("HEROQVBK"), position)
{
	InfoAboutHero iah;
	GAME->interface()->cb->getHeroInfo(hero, iah, GAME->interface()->localState->getCurrentArmy()); //todo: should this be nearest hero?

	OBJECT_CONSTRUCTION;
	tooltip = std::make_shared<CHeroTooltip>(Point(9, 10), iah);

	if(settings["general"]["enableUiEnhancements"].Bool())
		background->setPlayerColor(hero->getOwner());
	
	addUsedEvents(DRAG_POPUP);

	fitToScreen(10);
}

CInfoBoxPopup::CInfoBoxPopup(Point position, const CGGarrison * garr)
	: AdventureMapPopup(RCLICK_POPUP | PLAYER_COLORED, ImagePath::builtin(settings["general"]["enableUiEnhancements"].Bool() ? "GARRIPOP" : "TOWNQVBK"), position)
{
	InfoAboutTown iah;
	GAME->interface()->cb->getTownInfo(garr, iah);

	OBJECT_CONSTRUCTION;

	if(settings["general"]["enableUiEnhancements"].Bool())
	{
        tooltip = std::make_shared<CGarrisonTooltip>(Point(9, 10), iah);
	}
	else
	{
        tooltip = std::make_shared<CArmyTooltip>(Point(9, 10), iah);
	}

	if(settings["general"]["enableUiEnhancements"].Bool())
		background->setPlayerColor(garr->getOwner());

	addUsedEvents(DRAG_POPUP);

	fitToScreen(10);
}

CInfoBoxPopup::CInfoBoxPopup(Point position, const CGCreature * creature)
	: AdventureMapPopup(RCLICK_POPUP | BORDERED, ImagePath::builtin("DIBOXBCK"), position)
{
	OBJECT_CONSTRUCTION;
	tooltip = std::make_shared<CreatureTooltip>(Point(9, 10), creature);
	
	addUsedEvents(DRAG_POPUP);

	fitToScreen(10);
}

MinimapWithIcons::MinimapWithIcons(const Point & position)
{
	OBJECT_CONSTRUCTION;
	pos += position;

	recreate();
}

void MinimapWithIcons::recreate()
{
	OBJECT_CONSTRUCTION;

	Rect area1(11, 41, 144, 144);
	Rect area2(167, 41, 144, 144);

	Rect border1(10, 40, 147, 147);
	Rect border2(166, 40, 147, 147);

	int levels = GAME->interface()->cb->getMapSize().z;
	int currentLevel = slider ? slider->getValue() : 0;
	bool singleLevelMap = levels == 1;

	if(levels > 2)
	{
		slider = std::make_shared<CSlider>(Point(10, 192), 303, [this](int value){ recreate(); setRedrawParent(true); redraw(); }, 2, levels, currentLevel, Orientation::HORIZONTAL);
		slider->setPanningStep(147);
	}

	if (singleLevelMap)
	{
		area1.x += 78;
		border1.x += 78;
	}

	background1 = std::make_shared<TransparentFilledRectangle>(border1, Colors::TRANSPARENCY, Colors::YELLOW);
	map1 = std::make_shared<CMinimapInstance>(area1.topLeft(), area1.dimensions(), currentLevel);

	if (!singleLevelMap)
	{
		background2 = std::make_shared<TransparentFilledRectangle>(border2, Colors::TRANSPARENCY, Colors::YELLOW);
		map2 = std::make_shared<CMinimapInstance>(area2.topLeft(), area2.dimensions(), currentLevel + 1);
	}

	iconsOverlay.clear();
	for(const auto & icon : icons)
	{
		int positionX = 144 * icon.first.x / GAME->interface()->cb->getMapSize().x;
		int positionY = 144 * icon.first.y / GAME->interface()->cb->getMapSize().y;

		Point iconPosition(positionX, positionY);

		iconPosition -= Point(8,8); // compensate for 16x16 icon half-size

		if (icon.first.z == currentLevel)
			iconPosition += area1.topLeft();
		else if (icon.first.z == currentLevel + 1)
			iconPosition += area2.topLeft();
		else
			continue;

		iconsOverlay.push_back(std::make_shared<CPicture>(icon.second, iconPosition));
	}
}

void MinimapWithIcons::addIcon(const int3 & coordinates, const ImagePath & image )
{
	icons.push_back({coordinates, image});
}

TeleporterPopup::TeleporterPopup(const Point & position, const CGTeleport * teleporter)
	: AdventureMapPopup(BORDERED | RCLICK_POPUP)
{
	OBJECT_CONSTRUCTION;
	pos.w = 322;
	pos.h = 200 + (GAME->interface()->cb->getMapSize().z > 2 ? 21 : 0);

	filledBackground = std::make_shared<FilledTexturePlayerColored>(Rect(0, 0, pos.w, pos.h));
	labelTitle = std::make_shared<CLabel>(pos.w / 2, 20, FONT_MEDIUM, ETextAlignment::CENTER, Colors::WHITE, teleporter->getPopupText(GAME->interface()->playerID).toString(&GAME->translator()));
	minimap = std::make_shared<MinimapWithIcons>(Point(0,0));

	const auto & entrances = teleporter->getAllEntrances();
	const auto & exits = teleporter->getAllExits();

	std::set<ObjectInstanceID> allTeleporters;
	allTeleporters.insert(entrances.begin(), entrances.end());
	allTeleporters.insert(exits.begin(), exits.end());

	for (const auto exit : allTeleporters)
	{
		const auto * exitObject = GAME->interface()->cb->tryGetObj(exit);

		if (!exitObject)
			continue;

		int3 position = exitObject->visitablePos();
		ImagePath image;

		if (!vstd::contains(entrances, exit))
			image = ImagePath::builtin("minimapIcons/portalExit");
		else if (!vstd::contains(exits, exit))
			image = ImagePath::builtin("minimapIcons/portalEntrance");
		else
			image = ImagePath::builtin("minimapIcons/portalBidirectional");

		minimap->addIcon(position, image);
	}
	minimap->recreate();
	center(position);
	fitToScreen(10);
}

KeymasterPopup::KeymasterPopup(const Point & position, const CGObjectInstance * keyObject)
	: AdventureMapPopup(BORDERED | RCLICK_POPUP)
{
	OBJECT_CONSTRUCTION;
	pos.w = 322;
	pos.h = 220 + (GAME->interface()->cb->getMapSize().z > 2 ? 21 : 0);

	filledBackground = std::make_shared<FilledTexturePlayerColored>(Rect(0, 0, pos.w, pos.h));
	labelTitle = std::make_shared<CLabel>(pos.w / 2, 20, FONT_MEDIUM, ETextAlignment::CENTER, Colors::WHITE, keyObject->getObjectName().toString(&GAME->translator()));
	labelDescription = std::make_shared<CLabel>(pos.w / 2, 40, FONT_SMALL, ETextAlignment::CENTER, Colors::WHITE, QuestSource::keymasterVisitedText(keyObject, GAME->interface()->playerID).toString(&GAME->translator()));
	minimap = std::make_shared<MinimapWithIcons>(Point(0,20));

	const auto allObjects = GAME->interface()->cb->getAllVisitableObjs();

	for (const auto mapObject : allObjects)
	{
		if (!mapObject)
			continue;

		switch (mapObject->ID)
		{
			case Obj::KEYMASTER:
				if (mapObject->subID == keyObject->subID)
					minimap->addIcon(mapObject->visitablePos(), ImagePath::builtin("minimapIcons/keymaster"));
				break;
			case Obj::BORDERGUARD:
				if (mapObject->subID == keyObject->subID)
					minimap->addIcon(mapObject->visitablePos(), ImagePath::builtin("minimapIcons/borderguard"));
				break;
			case Obj::BORDER_GATE:
				if (mapObject->subID == keyObject->subID)
					minimap->addIcon(mapObject->visitablePos(), ImagePath::builtin("minimapIcons/bordergate"));
				break;
		}
	}
	minimap->recreate();
	center(position);
	fitToScreen(10);
}

ObeliskPopup::ObeliskPopup(const Point & position, const CGObelisk * obelisk)
	: AdventureMapPopup(BORDERED | RCLICK_POPUP)
{
	OBJECT_CONSTRUCTION;
	pos.w = 322;
	pos.h = 220 + (GAME->interface()->cb->getMapSize().z > 2 ? 21 : 0);

	filledBackground = std::make_shared<FilledTexturePlayerColored>(Rect(0, 0, pos.w, pos.h));
	labelTitle = std::make_shared<CLabel>(pos.w / 2, 20, FONT_MEDIUM, ETextAlignment::CENTER, Colors::WHITE, obelisk->getObjectName().toString(&GAME->translator()));
	labelDescription = std::make_shared<CLabel>(pos.w / 2, 40, FONT_SMALL, ETextAlignment::CENTER, Colors::WHITE, obelisk->getObjectDescription(GAME->interface()->playerID).toString(&GAME->translator()));
	minimap = std::make_shared<MinimapWithIcons>(Point(0,20));

	const auto allObjects = GAME->interface()->cb->getAllVisitableObjs();

	for (const auto mapObject : allObjects)
	{
		if (!mapObject)
			continue;

		if (mapObject->ID != Obj::OBELISK)
			continue;

		if (mapObject->wasVisited(GAME->interface()->playerID))
			minimap->addIcon(mapObject->visitablePos(), ImagePath::builtin("minimapIcons/obeliskVisited"));
		else
			minimap->addIcon(mapObject->visitablePos(), ImagePath::builtin("minimapIcons/obelisk"));
	}
	minimap->recreate();
	center(position);
	fitToScreen(10);
}

SearchPopup::SearchPopup(std::vector<const CGObjectInstance *> objs)
	: AdventureMapPopup(BORDERED | RCLICK_POPUP)
{
	OBJECT_CONSTRUCTION;
	pos.w = 322;
	pos.h = 220 + (GAME->interface()->cb->getMapSize().z > 2 ? 21 : 0);

	if(!objs.size())
		return;

	auto name = GAME->interface()->cb->getObjInstance(objs.at(0)->id)->getObjectName().toString(&GAME->translator());

	filledBackground = std::make_shared<FilledTexturePlayerColored>(Rect(0, 0, pos.w, pos.h));
	labelTitle = std::make_shared<CLabel>(pos.w / 2, 20, FONT_MEDIUM, ETextAlignment::CENTER, Colors::WHITE, name);
	minimap = std::make_shared<MinimapWithIcons>(Point(0,20));

	for (const auto obj : objs)
		minimap->addIcon(obj->visitablePos(), ImagePath::builtin("minimapIcons/generic"));
	
	minimap->recreate();
	center();
	fitToScreen(10);
}

std::shared_ptr<WindowBase>
CRClickPopup::createCustomInfoWindow(Point position, const CGObjectInstance * specific) //specific=0 => draws info about selected town/hero
{
	if(nullptr == specific)
		specific = GAME->interface()->localState->getCurrentArmy();

	if(nullptr == specific)
	{
		logGlobal->error("createCustomInfoWindow: no object to describe");
		return nullptr;
	}

	switch(specific->ID)
	{
		case Obj::HERO:
			return std::make_shared<CInfoBoxPopup>(position, dynamic_cast<const CGHeroInstance *>(specific));
		case Obj::TOWN:
			return std::make_shared<CInfoBoxPopup>(position, dynamic_cast<const CGTownInstance *>(specific));
		case Obj::MONSTER:
			return std::make_shared<CInfoBoxPopup>(position, dynamic_cast<const CGCreature *>(specific));
		case Obj::GARRISON:
		case Obj::GARRISON2:
			return std::make_shared<CInfoBoxPopup>(position, dynamic_cast<const CGGarrison *>(specific));
		case Obj::MONOLITH_ONE_WAY_ENTRANCE:
		case Obj::MONOLITH_ONE_WAY_EXIT:
		case Obj::MONOLITH_TWO_WAY:
		case Obj::SUBTERRANEAN_GATE:
		case Obj::WHIRLPOOL:
			return std::make_shared<TeleporterPopup>(position, dynamic_cast<const CGTeleport *>(specific));
		case Obj::KEYMASTER:
		case Obj::BORDERGUARD:
		case Obj::BORDER_GATE:
			return std::make_shared<KeymasterPopup>(position, specific);
		case Obj::OBELISK:
			return std::make_shared<ObeliskPopup>(position, dynamic_cast<const CGObelisk *>(specific));
		default:
			return std::shared_ptr<WindowBase>();
	}
}
