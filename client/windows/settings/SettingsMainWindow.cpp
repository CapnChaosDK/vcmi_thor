/*
 * SettingsMainContainer.cpp, part of VCMI engine
 *
 * Authors: listed in file AUTHORS in main folder
 *
 * License: GNU General Public License v2.0 or later
 * Full text of license available in license.txt file, in main folder
 *
 */

#include "StdInc.h"
#include "SettingsMainWindow.h"

#include "AdventureOptionsTab.h"
#include "BattleOptionsTab.h"
#include "GeneralOptionsTab.h"
#include "OtherOptionsTab.h"

#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
#include "../../../lib/CAndroidVMHelper.h"
#include "../../widgets/Slider.h"
#endif

#include "CMT.h"
#include "../../../lib/texts/CGeneralTextHandler.h"
#include "../../../lib/GameLibrary.h"
#include "CPlayerInterface.h"
#include "CServerHandler.h"
#include "../../../lib/filesystem/ResourcePath.h"
#include "../../GameEngine.h"
#include "../../GameInstance.h"
#include "gui/WindowHandler.h"
#include "render/Canvas.h"
#include "lobby/CSavingScreen.h"
#include "widgets/Buttons.h"
#include "widgets/Images.h"
#include "widgets/ObjectLists.h"
#include "windows/CMessage.h"

SettingsMainWindow::SettingsMainWindow(BattleInterface * parentBattleUi) : InterfaceObjectConfigurable()
{
	OBJECT_CONSTRUCTION;

	const JsonNode config(JsonPath::builtin("config/widgets/settings/settingsMainContainer.json"));
	addCallback("activateSettingsTab", [this](int tabId) { openTab(tabId); });
	addCallback("loadGame", [this](int) { loadGameButtonCallback(); });
	addCallback("saveGame", [this](int) { saveGameButtonCallback(); });
	addCallback("restartGame", [this](int) { restartGameButtonCallback(); });
	addCallback("quitGame", [this](int) { quitGameButtonCallback(); });
	addCallback("returnToMainMenu", [this](int) { mainMenuButtonCallback(); });
	addCallback("closeWindow", [this](int) { backButtonCallback(); });
	build(config);

	addUsedEvents(INPUT_MODE_CHANGE);

	std::shared_ptr<CIntObject> background = widget<CIntObject>("background");
	pos.w = background->pos.w;
	pos.h = background->pos.h;
	pos = center();

	std::shared_ptr<CButton> loadButton = widget<CButton>("loadButton");
	assert(loadButton);

	std::shared_ptr<CButton> saveButton = widget<CButton>("saveButton");
	assert(saveButton);

	std::shared_ptr<CButton> restartButton = widget<CButton>("restartButton");
	assert(restartButton);

	loadButton->block(GAME->server().isGuest());
	saveButton->block(GAME->server().isGuest() || parentBattleUi);
	restartButton->block(GAME->server().isGuest());

	int defaultTabIndex = 0;
	if(parentBattleUi != nullptr)
		defaultTabIndex = 2;
	else if(settings["general"]["lastSettingsTab"].isNumber())
		defaultTabIndex = settings["general"]["lastSettingsTab"].Integer();

	parentBattleInterface = parentBattleUi;
	tabContentArea = std::make_shared<CTabbedInt>(std::bind(&SettingsMainWindow::createTab, this, _1), Point(0, 0), defaultTabIndex);
	tabContentArea->setRedrawParent(true);

	std::shared_ptr<CToggleGroup> mainTabs = widget<CToggleGroup>("settingsTabs");
	mainTabs->setSelected(defaultTabIndex);
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
	thorPage = 0;
#endif
	
	GAME->interface()->gamePause(true);
}

std::shared_ptr<CIntObject> SettingsMainWindow::createTab(size_t index)
{
	switch(index)
	{
		case 0:
			return std::make_shared<GeneralOptionsTab>();
		case 1:
			return std::make_shared<AdventureOptionsTab>();
		case 2:
			return std::make_shared<BattleOptionsTab>(parentBattleInterface);
		case 3:
			return std::make_shared<OtherOptionsTab>();
		default:
			logGlobal->error("Wrong settings tab ID!");
			return std::make_shared<GeneralOptionsTab>();
	}
}

void SettingsMainWindow::openTab(size_t index)
{
	tabContentArea->setActive(index);
	CIntObject::redraw();

	Settings lastUsedTab = settings.write["general"]["lastSettingsTab"];
	lastUsedTab->Integer() = index;
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
	thorPage = 1;
	publishThorContext();
#endif
}

void SettingsMainWindow::close()
{
	if(!ENGINE->windows().isTopWindow(this))
		logGlobal->error("Only top interface must be closed");
	
	GAME->interface()->gamePause(false);
	ENGINE->windows().popWindows(1);
}

void SettingsMainWindow::quitGameButtonCallback()
{
	GAME->interface()->showYesNoDialog(
		LIBRARY->generaltexth->allTexts[578],
		[this]()
		{
			close();
			ENGINE->user().onShutdownRequested(false);
		},
		nullptr
	);
}

void SettingsMainWindow::backButtonCallback()
{
	close();
}

void SettingsMainWindow::mainMenuButtonCallback()
{
	GAME->interface()->showYesNoDialog(
		LIBRARY->generaltexth->allTexts[578],
		[this]()
		{
			close();
			GAME->server().endGameplay();
			GAME->mainmenu()->menu->switchToTab("main");
		},
		0
	);
}

void SettingsMainWindow::loadGameButtonCallback()
{
	close();
	GAME->interface()->proposeLoadingGame();
}

void SettingsMainWindow::saveGameButtonCallback()
{
	close();
	ENGINE->windows().createAndPushWindow<CSavingScreen>();
}

void SettingsMainWindow::restartGameButtonCallback()
{
	GAME->interface()->showYesNoDialog(
		LIBRARY->generaltexth->allTexts[67],
		[this]()
		{
			close();
			ENGINE->dispatchMainThread([](){
				GAME->server().sendRestartGame();
			});
		},
		0
	);
}

void SettingsMainWindow::showAll(Canvas & to)
{
#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
	publishThorContext();
#endif
	auto color = GAME->interface() ? GAME->interface()->playerID : PlayerColor(1);
	if(settings["session"]["spectate"].Bool())
		color = PlayerColor(1); // TODO: Spectator shouldn't need special code for UI colors

	CIntObject::showAll(to);
	CMessage::drawBorder(color, to, pos.w+28, pos.h+29, pos.x-14, pos.y-15);
}

void SettingsMainWindow::onScreenResize()
{
	InterfaceObjectConfigurable::onScreenResize();

	auto tab = std::dynamic_pointer_cast<GeneralOptionsTab>(tabContentArea->getItem());

	if (tab)
		tab->updateResolutionSelector();
}

#if defined(VCMI_ANDROID) && defined(TARGET_AYN_THOR)
namespace
{
	constexpr std::size_t thorSettingsPageSize = 8;

	bool settingsControlEnabled(const CIntObject & object)
	{
		for(auto * current = &object; current; current = current->parent)
			if(current->isDisabled())
				return false;
		return true;
	}

	bool volumeSliderEnabled(CSlider & slider)
	{
		return settingsControlEnabled(slider) && std::none_of(slider.children.begin(), slider.children.end(), [](auto * child)
		{
			auto * button = dynamic_cast<CButton *>(child);
			return button && button->isBlocked();
		});
	}

}

void SettingsMainWindow::collectThorControls(InterfaceObjectConfigurable & source, const std::vector<std::string> & names)
{
	// Explicit order keeps the session actions stable even when blocked.
	for(const auto & name : names)
	{
		auto found = source.widgets.find(name);
		if(found == source.widgets.end() || !found->second)
			continue;
		const auto & object = found->second;
		if(auto group = std::dynamic_pointer_cast<CToggleGroup>(object))
		{
			const bool category = name == "settingsTabs";
			const int current = group->getSelected();
			if(group->buttons.empty() || group->buttons.size() > thorSettingsPageSize)
			{
				thorControlsValid = false;
				return;
			}
			// A preset advances to the next existing native choice, wrapping at the end.
			auto next = group->buttons.upper_bound(current);
			if(next == group->buttons.end())
				next = group->buttons.begin();
			for(const auto & [value, base] : group->buttons)
			{
				if(!category && value != next->first)
					continue;
				auto button = std::dynamic_pointer_cast<CToggleButton>(base);
				if(!button || (category && (value < 0 || value > 2)))
					continue;
				const auto label = name + ":" + std::to_string(category ? value : current);
				thorControls.push_back({name + ":" + std::to_string(value), label,
					settingsControlEnabled(*group) && settingsControlEnabled(*button) && !button->isBlocked(),
					category && current == value,
					[this, group, button, value, category]()
					{
						if(!settingsControlEnabled(*group) || !settingsControlEnabled(*button) || button->isBlocked())
							return false;
						if(category)
							thorPage = 1;
						if(group->getSelected() != value)
							group->setSelected(value);
						return true;
					}});
			}
		}
		else if(auto slider = std::dynamic_pointer_cast<CSlider>(object))
		{
			const int position = slider->CSlider::getValue();
			const int limit = slider->getAmount() - slider->getCapacity();
			for(const int delta : {-10, 10})
			{
				const int target = std::clamp(position + delta, 0, std::max(0, limit));
				thorControls.push_back({name + ":" + std::to_string(target) + ":" + std::to_string(delta),
					name + ":" + std::to_string(slider->getValue()) + (delta < 0 ? "-" : "+"),
					volumeSliderEnabled(*slider) && target != position, false, [slider, target]()
					{
						if(!volumeSliderEnabled(*slider))
							return false;
						slider->scrollTo(target);
						return true;
					}});
			}
		}
		else if(auto button = std::dynamic_pointer_cast<CButton>(object))
		{
			auto toggle = std::dynamic_pointer_cast<CToggleButton>(button);
			thorControls.push_back({name, name,
				settingsControlEnabled(*button) && !button->isBlocked(), toggle && toggle->isSelected(),
				[button, toggle]()
				{
					if(!settingsControlEnabled(*button) || button->isBlocked())
						return false;
					if(toggle)
					{
						toggle->setSelected(!toggle->isSelected());
						return true;
					}
					return button->invokeThorCallback();
				}});
		}
	}
}

void SettingsMainWindow::activate()
{
	InterfaceObjectConfigurable::activate();
	publishThorContext();
}

void SettingsMainWindow::deactivate()
{
	InterfaceObjectConfigurable::deactivate();
	thorControls.clear();
	thorActionQueue().clear();
	ThorContextRecord context;
	context = thorContextStore().publishNext(std::move(context));
	CAndroidVMHelper().publishThorContext(context.revision, context.contextId, context.title, context.status);
	CAndroidVMHelper().publishThorActionState(context.revision, 0, 0);
}

void SettingsMainWindow::publishThorContext()
{
	if(thorUpdatingVolumes || !isActive() || !ENGINE->windows().isTopWindow(this))
		return;
	thorControls.clear();
	thorControlsValid = true;
	collectThorControls(*this, {"saveButton", "loadButton", "settingsTabs", "restartButton", "mainMenuButton", "quitButton"});
	const auto menuSize = thorControls.size();
	static const std::array<std::vector<std::string>, 3> preferences = {{
		{"musicSlider", "soundVolumeSlider"},
		{"heroMovementSpeedPicker", "enemyMovementSpeedPicker", "quickCombatCheckbox",
			"heroReminderCheckbox", "showGridCheckbox", "showMovePathCheckbox"},
		{"animationSpeedPicker", "queueSizePicker", "viewGridCheckbox",
			"movementShadowCheckbox", "showHealthBarCheckbox", "showQuickSpellCheckbox"}
	}};
	const auto active = tabContentArea->getActive();
	auto tab = std::dynamic_pointer_cast<InterfaceObjectConfigurable>(tabContentArea->getItem());
	if(tab && active < preferences.size())
		collectThorControls(*tab, preferences[active]);
	ThorContextRecord context;
	if(tab && active == 0 && thorControls.size() == menuSize + 4)
	{
		auto music = tab->widget<CSlider>("musicSlider");
		auto effects = tab->widget<CSlider>("soundVolumeSlider");
		if(music && effects)
		{
			const std::pair<int, int> levels{music->getValue(), effects->getValue()};
			const bool audible = levels.first > 0 || levels.second > 0;
			if(audible)
				thorRestoreVolumes = {0, 0};
			const bool restore = !audible && (thorRestoreVolumes.first > 0 || thorRestoreVolumes.second > 0);
			const std::string action = restore ? "restoreVolumes" : "muteVolumes";
			thorControls.push_back({action, action,
				(audible || restore) && volumeSliderEnabled(*music) && volumeSliderEnabled(*effects), false,
				[this, music, effects, levels, restore]()
				{
					if(!volumeSliderEnabled(*music) || !volumeSliderEnabled(*effects)
						|| music->getValue() != levels.first || effects->getValue() != levels.second)
						return false;
					const auto target = restore ? thorRestoreVolumes : std::pair<int, int>{0, 0};
					// Slider callbacks can redraw synchronously. Publish only the finished pair.
					thorUpdatingVolumes = true;
					music->scrollTo(target.first);
					effects->scrollTo(target.second);
					thorRestoreVolumes = levels;
					thorUpdatingVolumes = false;
					return true;
				}});
		}
	}
	// Do not reflow an incomplete panel into a different set of hit regions.
	const auto expected = active == 0 ? 5u : 6u;
	if(thorControls.size() != menuSize + expected)
		thorControls.resize(menuSize);
	if(!thorControlsValid || menuSize != thorSettingsPageSize)
	{
		thorControls.clear();
		thorActionQueue().clear();
		context = thorContextStore().publishNext(std::move(context));
		CAndroidVMHelper().publishThorContext(context.revision, context.contextId, context.title, context.status);
		CAndroidVMHelper().publishThorActionState(context.revision, 0, 0);
		return;
	}
	context.contextId = ThorContextIds::SETTINGS;
	context.title = "settingsTabs:" + std::to_string(active);
	context.nativeOwnerToken = this;
	context.actionEpoch = thorEpoch;
	context.browserPageCount = thorControls.size() > menuSize ? 2 : 1;
	thorPage = std::clamp(thorPage, 0, context.browserPageCount - 1);
	context.browserPage = thorPage;
	const auto begin = thorPage == 0 ? 0u : menuSize;
	const auto end = thorPage == 0 ? menuSize : thorControls.size();
	context.status = thorPage == 0 ? "session" : "preferences";
	const auto back = widget<CButton>("closeSettingsButton");
	if(back && settingsControlEnabled(*back) && !back->isBlocked())
		context.enabledActionMask = thorActionMask(ThorAction::WINDOW_CLOSE);
	if(thorPage > 0)
		context.enabledActionMask |= thorActionMask(ThorAction::LOAD_BROWSER_PREVIOUS_PAGE);
	std::vector<std::string> fullState;
	for(std::size_t i = 0; i < thorControls.size(); ++i)
	{
		auto & control = thorControls[i];
		if(control.label.size() > 128)
		{
			control.label = thorBoundedText(std::move(control.label), 128);
			control.enabled = false;
		}
		fullState.push_back(control.key + ":" + control.label
			+ (control.enabled ? ":1" : ":0") + (control.selected ? ":1" : ":0"));
		if(i < begin || i >= end)
			continue;
		context.browserEntries.push_back({static_cast<int>(i), control.label, control.enabled, control.selected});
		context.browserNativeKeys.push_back(control.key);
		if(control.enabled)
			context.enabledActionMask |= thorActionMask(ThorAction::LOAD_BROWSER_SELECT);
	}
	if(fullState != thorLastState)
	{
		thorLastState = std::move(fullState);
		++thorStateRevision;
	}
	context.scenarioSelectionRevision = thorStateRevision;
	const auto previous = thorContextStore().snapshot().revision;
	context = thorContextStore().publishNext(std::move(context));
	if(context.revision == previous)
		return;
	CAndroidVMHelper bridge;
	bridge.publishThorContext(context.revision, context.contextId, context.title, context.status);
	bridge.publishThorActionState(context.revision, context.enabledActionMask, 0);
	bridge.publishThorBrowser(context.revision, context.browserPage, context.browserPageCount, context.browserEntries);
}

bool SettingsMainWindow::matchesThorContext(const ThorContextRecord & context) const
{
	return isActive() && ENGINE->windows().isTopWindow(const_cast<SettingsMainWindow *>(this))
		&& context.contextId == ThorContextIds::SETTINGS && context.nativeOwnerToken == this;
}

bool SettingsMainWindow::executeThorAction(const ThorActionRequest & request)
{
	publishThorContext();
	const auto context = thorContextStore().snapshot();
	if(!matchesThorContext(context) || validateThorActionRequest(request, context) != ThorActionValidation::VALID)
		return false;
	std::function<bool()> invoke;
	if(request.action == ThorAction::WINDOW_CLOSE)
		invoke = [back = widget<CButton>("closeSettingsButton")]()
		{ return back && settingsControlEnabled(*back) && back->invokeThorCallback(); };
	else if(request.action == ThorAction::LOAD_BROWSER_PREVIOUS_PAGE)
		invoke = [this]()
		{
			thorPage = 0;
			return true;
		};
	else if(request.action == ThorAction::LOAD_BROWSER_SELECT)
	{
		const auto row = std::find_if(context.browserEntries.begin(), context.browserEntries.end(),
			[&request](const auto & entry) { return entry.target == request.targetId && entry.enabled; });
		if(row == context.browserEntries.end() || request.targetId < 0
			|| static_cast<std::size_t>(request.targetId) >= thorControls.size())
			return false;
		invoke = thorControls[request.targetId].invoke;
	}
	if(!invoke)
		return false;
	// Invoke from a local copy: opening a child deactivates this owner and
	// clears the registry. Never execute a std::function being destroyed.
	++thorEpoch;
	thorActionQueue().clear();
	const bool result = invoke();
	publishThorContext();
	return result;
}
#endif
