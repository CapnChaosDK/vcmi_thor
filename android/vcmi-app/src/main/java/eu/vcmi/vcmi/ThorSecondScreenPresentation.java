package eu.vcmi.vcmi;

import static eu.vcmi.vcmi.ThorDeckDrawing.*;

import android.app.Presentation;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Display;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.Window;
import android.view.WindowManager;

final class ThorSecondScreenPresentation extends Presentation
{
    interface HapticsChangeListener
    {
        void onHapticsChanged(boolean enabled);
    }

    interface SessionValidity
    {
        boolean isCurrent(long sessionId);
    }

    private ThorFoundationView foundationView;
    private ThorSaveNameEditor saveNameEditor;
    private final ThorVisualAssetCache<Bitmap> visualAssets;
    private final HapticsChangeListener hapticsChangeListener;
    private final boolean hapticsEnabled;
    private final long presentationSessionId;
    private final SessionValidity sessionValidity;

    ThorSecondScreenPresentation(final Context context, final Display display,
                                 final ThorVisualAssetCache<Bitmap> visualAssets,
                                 final boolean hapticsEnabled, final HapticsChangeListener hapticsChangeListener,
                                 final long presentationSessionId, final SessionValidity sessionValidity)
    {
        super(context, display);
        this.visualAssets = visualAssets;
        this.hapticsEnabled = hapticsEnabled;
        this.hapticsChangeListener = hapticsChangeListener;
        this.presentationSessionId = presentationSessionId;
        this.sessionValidity = sessionValidity;
    }

    @Override
    protected void onCreate(final Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        final Window window = getWindow();
        if (window != null)
        {
            window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }

        saveNameEditor = new ThorSaveNameEditor(this);
        foundationView = new ThorFoundationView(getContext(), visualAssets, hapticsEnabled,
                hapticsChangeListener, presentationSessionId, sessionValidity, saveNameEditor);
        foundationView.setContentDescription(getContext().getString(R.string.thor_deck_title));
        setContentView(foundationView);
    }

    @Override
    protected void onStop()
    {
        if (saveNameEditor != null) saveNameEditor.cancel();
        super.onStop();
    }

    void updateContext(final long revision, final String contextId, final String title, final String status,
                       final long heroPortraitAssetKey, final String[] detailLines,
                       final long enabledActionMask, final long activeActionMask)
    {
        if (foundationView != null)
            foundationView.updateContext(revision, contextId, title, status, heroPortraitAssetKey, detailLines,
                    enabledActionMask, activeActionMask);
    }

    void updateLobbyPlayers(final ThorLobbyPlayers players)
    {
        if (foundationView != null)
        {
            foundationView.playerSetup.update(players);
            foundationView.invalidate();
            foundationView.setContentDescription(foundationView.commandDeckDescription());
        }
    }

    void updateMarket(final ThorMarketState market)
    {
        if (foundationView != null && ThorContextIds.RESOURCE_MARKET.equals(foundationView.contextId)
                && (market == ThorMarketState.EMPTY || market.revision == foundationView.revision))
        {
            foundationView.marketDeck.update(market);
            foundationView.invalidate();
            foundationView.setContentDescription(foundationView.commandDeckDescription());
        }
    }

    void updateSpellbook(final ThorSpellbookState state)
    {
        if (foundationView != null && ThorContextIds.SPELLBOOK.equals(foundationView.contextId)
                && (state == ThorSpellbookState.EMPTY || state.revision == foundationView.revision))
        {
            foundationView.spellbookDeck.update(state);
            foundationView.invalidate();
            foundationView.setContentDescription(foundationView.commandDeckDescription());
        }
    }

    void updateReference(final ThorReferenceState state)
    {
        if (foundationView != null && ThorReferenceState.context(foundationView.contextId)
                && (state == ThorReferenceState.EMPTY || state.revision == foundationView.revision
                && state.context().equals(foundationView.contextId)))
        {
            foundationView.referenceDeck.update(state);
            foundationView.invalidate();
            foundationView.setContentDescription(foundationView.commandDeckDescription());
        }
    }

    void updateServicePanel(final ThorTownServiceState state)
    {
        if (foundationView != null && (ThorContextIds.BLACKSMITH.equals(foundationView.contextId)
                || ThorContextIds.MAGE_GUILD.equals(foundationView.contextId))
                && (state == ThorTownServiceState.EMPTY || state.revision == foundationView.revision
                && state.context().equals(foundationView.contextId)))
        {
            foundationView.serviceDeck.update(state);
            foundationView.invalidate();
            foundationView.setContentDescription(foundationView.commandDeckDescription());
        }
    }

    void updateTavern(final ThorTavernState tavern)
    {
        if (foundationView != null && ThorContextIds.TAVERN.equals(foundationView.contextId)
                && (tavern == ThorTavernState.EMPTY || tavern.revision == foundationView.revision))
        {
            foundationView.tavernDeck.update(tavern);
            foundationView.invalidate();
            foundationView.setContentDescription(foundationView.commandDeckDescription());
        }
    }

    void updateBattlePanel(ThorBattlePanel panel)
    {
        if (foundationView != null && ThorBattleControls.isBattle(foundationView.contextId))
        {
            foundationView.battleDeck.panel = panel;
            foundationView.setContentDescription(foundationView.commandDeckDescription());
            foundationView.invalidate();
        }
    }

    void updateCommands(final ThorExtendedCommands commands)
    {
        if (foundationView != null)
        {
            foundationView.battleDeck.update(commands);
            foundationView.adventureCommands = commands;
            foundationView.invalidate();
            foundationView.setContentDescription(foundationView.commandDeckDescription());
        }
    }

    void updateHeroes(final ThorHeroRoster roster)
    {
        if (foundationView != null)
            foundationView.updateHeroes(roster);
    }

    void updateTowns(final ThorTownRoster roster)
    {
        if (foundationView != null)
            foundationView.updateTowns(roster);
    }

    void updateAdventureRoute(final ThorAdventureRoute route)
    {
        if (foundationView != null)
            foundationView.updateAdventureRoute(route);
    }

    void updateAdventureMap(final ThorAdventureMap map, final Bitmap bitmap)
    {
        if (foundationView != null)
            foundationView.updateAdventureMap(map, bitmap);
    }

    ThorMapViewState getMapViewState()
    {
        return foundationView == null ? new ThorMapViewState() : foundationView.mapViewState.copy();
    }

    void setMapViewState(final ThorMapViewState state)
    {
        if (foundationView != null)
        {
            state.setZoom(foundationView.deckPreferences.getInt(ThorFoundationView.MAP_ZOOM_PREFERENCE, state.zoom));
            foundationView.mapViewState = state;
        }
    }

    void rejectDialogAction(final long revision)
    {
        if (foundationView != null && foundationView.pendingDialogRevision == revision)
        {
            foundationView.pendingDialogRevision = 0;
            foundationView.invalidate();
        }
    }

    void updateConstruction(ThorConstruction panel)
    {
        if (foundationView != null && panel != null
                && panel.matches(foundationView.revision, foundationView.contextId, foundationView.browser))
        {
            foundationView.construction = panel;
            foundationView.invalidate();
        }
    }

    void updateBrowser(final ThorBrowserState browser)
    {
        if (foundationView != null)
            foundationView.updateBrowser(browser);
    }

    void updateRecruitment(final ThorRecruitmentState recruitment)
    {
        if (foundationView != null)
            foundationView.updateRecruitment(recruitment);
    }

    void updateHeroMeetingArmies(final ThorHeroMeetingArmies armies)
    {
        if (foundationView != null)
            foundationView.heroMeeting.updateHeroMeetingArmies(armies);
    }

    void updateHeroMeetingArtifacts(final ThorHeroMeetingArtifacts artifacts)
    {
        if (foundationView != null)
            foundationView.heroMeeting.updateHeroMeetingArtifacts(artifacts);
    }

    void updateHeroManagement(final ThorHeroManagement management)
    {
        if (foundationView != null)
            foundationView.heroManagement.updateHeroManagement(management);
    }

    void updateTownManagement(final ThorTownManagement management)
    {
        if (foundationView != null)
            foundationView.updateTownManagement(management);
    }

    void invalidateVisualAssets()
    {
        if (foundationView != null)
            foundationView.invalidate();
    }

    void clearTransientState()
    {
        if (foundationView != null)
            foundationView.clearTransientState();
    }

    void setHapticsEnabled(final boolean enabled, final boolean preview)
    {
        if (foundationView != null)
            foundationView.setHapticsEnabled(enabled, preview);
    }

    void performAcceptedHaptic()
    {
        if (foundationView != null)
            foundationView.performAcceptedHaptic();
    }

    int getAdventureTab()
    {
        return foundationView == null ? 0 : foundationView.adventureTab;
    }

    void setAdventureTab(final int value)
    {
        if (foundationView != null)
            foundationView.adventureTab = value;
    }

    private static final class ThorFoundationView extends View
    {
        private final ThorSaveNameEditor saveNameEditor;

        private static final class RecruitmentHit
        {
            final int target;
            final int operation;

            RecruitmentHit(final int target, final int operation)
            {
                this.target = target;
                this.operation = operation;
            }
        }

        private final HapticsChangeListener hapticsChangeListener;
        private final long presentationSessionId;
        private final SessionValidity sessionValidity;
        private boolean hapticsEnabled;
        private final ThorHapticsToggleGesture hapticsToggleGesture = new ThorHapticsToggleGesture();

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ThorSkin skin;
        private final Paint iconPaint = new Paint();
        private final ThorVisualAssetCache<Bitmap> visualAssets;
        private String title;
        private String status;
        private long revision;
        private long heroPortraitAssetKey;
        private String contextId = ThorContextIds.UNKNOWN;
        private final String[] detailLines = new String[ThorContextDetails.COUNT];
        private final ThorLobbyPlayerSetup playerSetup = new ThorLobbyPlayerSetup();
        private final ThorMarketDeck marketDeck = new ThorMarketDeck();
        private final ThorTavernDeck tavernDeck = new ThorTavernDeck();
        private ThorExtendedCommands adventureCommands = ThorExtendedCommands.EMPTY;
        private boolean spellbookEntryTouch;
        private final ThorControlGesture gameMenuGesture = new ThorControlGesture(0);
        private final ThorControlGesture spellbookEntryGesture = new ThorControlGesture(0);
        private final ThorSpellbookDeck spellbookDeck = new ThorSpellbookDeck();
        private final ThorReferenceDeck referenceDeck = new ThorReferenceDeck();
        private final ThorTownServiceDeck serviceDeck = new ThorTownServiceDeck();
        private final ThorHeroMeetingDeck heroMeeting;
        private final ThorHeroManagementDeck heroManagement;
        private final ThorBattleDeck battleDeck = new ThorBattleDeck();
        private long enabledActionMask;
        private long activeActionMask;
        private ThorHeroRoster heroes = ThorHeroRoster.EMPTY;
        private ThorTownRoster towns = ThorTownRoster.EMPTY;
        private final ThorConstructionDeck constructionDeck = new ThorConstructionDeck(getContext(), this::drawVisualAsset);
        private ThorConstruction construction;
        private ThorBrowserState browser = ThorBrowserState.EMPTY;
        private ThorRecruitmentState recruitment = ThorRecruitmentState.EMPTY;
        private ThorTownManagement townManagement = ThorTownManagement.EMPTY;
        private int adventureTab;
        private static final String MAP_ZOOM_PREFERENCE = "adventure_map_zoom";
        private static final String MAP_FIRST_PREFERENCE = "adventure_map_first";
        private final SharedPreferences deckPreferences;
        private boolean mapFirst;
        private boolean dashboardTowns; // Local selector over Map first.
        private final android.graphics.DashPathEffect routePreviewEffect =
                new android.graphics.DashPathEffect(new float[]{12f, 8f}, 0);
        private ThorAdventureRoute adventureRoute = ThorAdventureRoute.EMPTY;
        private ThorAdventureMap adventureMap = ThorAdventureMap.EMPTY;
        private ThorMapInspection mapInspection;
        private ThorMapTransform inspectionTransform;
        private int inspectedCluster = -1;
        private Bitmap adventureMapBitmap;
        private ThorMapViewState mapViewState = new ThorMapViewState();
        private final ThorMapGesture mapGesture = new ThorMapGesture();
        private int townPage;
        private final ThorControlGesture townTap = new ThorControlGesture(-1);
        private int townManagementTab;
        private int townManagementOwnerId = -1;
        private int selectedTownArmyKey = -1;
        private boolean townManagementTouchSequence;
        private boolean townManagementTouchCancelled;
        private int townManagementPointerId = -1;
        private long townManagementTouchRevision;
        private int townManagementPressedTab = -1;
        private int townManagementPressedArmyKey = -1;
        private final ThorTownHallBrowser townHall = new ThorTownHallBrowser();
        private final ThorRecruitmentDeck recruitmentDeck = new ThorRecruitmentDeck(getContext(),
                (canvas, key, area) -> drawVisualAsset(canvas, key, area, 2f));
        private boolean reviewing;
        private boolean purchasePending;
        private int editPage;
        private int dragAmount = -1;
        private int recruitmentPage;
        private final ThorRecruitmentGesture recruitmentGesture = new ThorRecruitmentGesture();
        private final int touchSlop;
        private final ThorLobbyScenarioGesture lobbyScenarioGesture = new ThorLobbyScenarioGesture();
        private final ThorLobbyScenarioGesture buildConfirmationGesture = new ThorLobbyScenarioGesture();
        private final ThorMainMenuDeck mainMenu = new ThorMainMenuDeck();
        private long pendingDialogRevision;
        private final ThorBrowserGesture browserGesture = new ThorBrowserGesture();
        private final ThorWindowNavigation windowNavigation = new ThorWindowNavigation();
        private final ThorTownServices townServices = new ThorTownServices();
        ThorFoundationView(final Context context, final ThorVisualAssetCache<Bitmap> visualAssets,
                           final boolean hapticsEnabled, final HapticsChangeListener hapticsChangeListener,
                           final long presentationSessionId, final SessionValidity sessionValidity,
                           final ThorSaveNameEditor saveNameEditor)
        {
            super(context);
            skin = new ThorSkin(visualAssets);
            deckPreferences = context.getSharedPreferences(ThorHapticPreference.FILE_NAME, Context.MODE_PRIVATE);
            mapFirst = deckPreferences.getBoolean(MAP_FIRST_PREFERENCE, false);
            this.saveNameEditor = saveNameEditor;
            this.visualAssets = visualAssets;
            this.hapticsEnabled = hapticsEnabled;
            this.hapticsChangeListener = hapticsChangeListener;
            this.presentationSessionId = presentationSessionId;
            this.sessionValidity = sessionValidity;
            title = context.getString(R.string.thor_deck_title);
            status = context.getString(R.string.thor_quick_starting);
            touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
            heroMeeting = new ThorHeroMeetingDeck(this, paint, touchSlop, new ThorHeroMeetingDeck.Drawing()
            {
                public boolean asset(Canvas canvas, long key, RectF area) { return drawVisualAsset(canvas, key, area); }
                public void fitted(Canvas canvas, String text, float x, float y, float width, float size)
                { drawFittedText(canvas, text, x, y, width, size); }
                public void ellipsized(Canvas canvas, String text, float x, float y, float width, float size)
                { drawEllipsizedText(canvas, text, x, y, width, size); }
            }, () -> { setContentDescription(commandDeckDescription()); invalidate(); });
            heroManagement = new ThorHeroManagementDeck(this, paint, new ThorHeroManagementDeck.Drawing()
            {
                public boolean asset(Canvas canvas, long key, RectF area) { return drawVisualAsset(canvas, key, area); }
                public void fitted(Canvas canvas, String text, float x, float y, float width, float size)
                { drawFittedText(canvas, text, x, y, width, size); }
                public void ellipsized(Canvas canvas, String text, float x, float y, float width, float size)
                { drawEllipsizedText(canvas, text, x, y, width, size); }
            }, () -> sessionValidity.isCurrent(presentationSessionId),
                    () -> { setContentDescription(commandDeckDescription()); invalidate(); });
            setBackgroundColor(BACKGROUND);
            setClickable(true);
            setFocusable(false);
            setHapticFeedbackEnabled(true);
        }

        @Override
        protected void onSizeChanged(final int width, final int height, final int oldWidth, final int oldHeight)
        {
            super.onSizeChanged(width, height, oldWidth, oldHeight);
            cancelRecruitmentGesture();
            reviewing = false;
            restoreRecruitmentPage();
            townTap.cancel();
            townServices.cancel();
            cancelTownManagementTouch();
            windowNavigation.cancel();
            battleDeck.cancel();
            marketDeck.cancel();
            tavernDeck.cancel();
            serviceDeck.cancel();
            referenceDeck.cancel();
            spellbookDeck.cancel();
            gameMenuGesture.cancel();
            spellbookEntryGesture.cancel();
            heroMeeting.cancel();
            heroManagement.cancel();
            playerSetup.cancel();
            mapGesture.cancel();
            inspectedCluster = -1;
        }

        void clearTransientState()
        {
            if (saveNameEditor != null) saveNameEditor.cancel();
            townTap.cancel();
            battleDeck.reset();
            marketDeck.reset();
            tavernDeck.reset();
            serviceDeck.reset();
            referenceDeck.reset();
            spellbookDeck.reset();
            gameMenuGesture.cancel();
            spellbookEntryGesture.cancel();
            adventureCommands = ThorExtendedCommands.EMPTY;
            playerSetup.withdraw(false);
            heroManagement.clear();
            townManagement = ThorTownManagement.EMPTY;
            mapGesture.cancel();
            inspectedCluster = -1;
            adventureRoute = ThorAdventureRoute.EMPTY;
            adventureMap = ThorAdventureMap.EMPTY;
            adventureMapBitmap = null;
            heroMeeting.clear();
            heroPortraitAssetKey = 0L;
            cancelLobbyScenarioTouch();
            buildConfirmationGesture.cancel();
            cancelMainMenuTouch();
            browserGesture.cancel();
            pendingDialogRevision = 0;
            windowNavigation.cancel();
            townServices.cancel();
            townManagementTouchCancelled = townManagementTouchSequence;
            selectedTownArmyKey = -1;
            cancelRecruitmentGesture();
            recruitment = ThorRecruitmentState.EMPTY;
            recruitmentPage = 0;
            reviewing = purchasePending = false;
            invalidate();
        }

        void updateContext(final long revision, final String contextId, final String publishedTitle,
                           final String publishedStatus, final long publishedHeroPortraitAssetKey,
                           final String[] publishedDetails,
                           final long enabledActionMask, final long activeActionMask)
        {
            if (revision != this.revision || !contextId.equals(this.contextId))
            {
                if (!ThorContextIds.TOWN_WINDOW.equals(contextId))
                {
                    townManagementTab = 0;
                    townManagementOwnerId = -1;
                }
                battleDeck.reset();
                adventureCommands = ThorExtendedCommands.EMPTY;
                gameMenuGesture.cancel();
                spellbookEntryGesture.cancel();
                if (contextId.equals(this.contextId)) spellbookDeck.withdraw();
                else spellbookDeck.reset();
                if (contextId.equals(this.contextId)) referenceDeck.withdraw();
                else referenceDeck.reset();
                if (ThorContextIds.BLACKSMITH.equals(contextId) || ThorContextIds.MAGE_GUILD.equals(contextId)
                        || ThorContextIds.UNKNOWN.equals(contextId) || ThorContextIds.DIALOG_CONFIRMATION.equals(contextId)
                        || ThorContextIds.DIALOG_INFORMATION.equals(contextId)) serviceDeck.withdraw();
                else serviceDeck.reset();
                if (ThorContextIds.TAVERN.equals(contextId) || ThorContextIds.THIEVES_GUILD.equals(contextId)
                        || ThorContextIds.UNKNOWN.equals(contextId)) tavernDeck.withdraw();
                else tavernDeck.reset();
                marketDeck.reset();
                playerSetup.withdraw(!ThorContextIds.LOBBY_NEW_GAME_SCENARIO.equals(contextId));
            }
            if (saveNameEditor != null) saveNameEditor.update(contextId, revision, presentationSessionId);
            // publishContext resets the mask to zero before the action-state callback for a new
            // revision. Keep an already enabled Back press through that transient state; the
            // release still requires Back to be enabled under the new revision.
            final boolean retainLoadBackGesture = browserGesture.retainsLoadBackAcrossContextUpdate(contextId,
                    this.enabledActionMask, enabledActionMask, revision != this.revision);
            if (revision != this.revision || !contextId.equals(this.contextId))
            {
                mapGesture.cancel();
                inspectedCluster = -1;
                adventureRoute = ThorAdventureRoute.EMPTY;
                adventureMap = ThorAdventureMap.EMPTY;
                adventureMapBitmap = null;
                cancelLobbyScenarioTouch();
                buildConfirmationGesture.cancel();
                cancelMainMenuTouch();
                if (!retainLoadBackGesture)
                    browserGesture.cancel();
                windowNavigation.cancel();
                townServices.cancel();
                townManagementTouchCancelled = townManagementTouchSequence;
                selectedTownArmyKey = -1;
                cancelRecruitmentGesture();
                heroes = ThorHeroRoster.EMPTY;
                towns = ThorTownRoster.EMPTY;
                townManagement = ThorTownManagement.EMPTY;
                construction = null;
                browser = ThorBrowserState.EMPTY;
                pendingDialogRevision = 0;
                recruitment = ThorRecruitmentState.EMPTY;
                recruitmentPage = 0;
                reviewing = purchasePending = false;
                townPage = 0;
                townHall.reset();
            }
            if ((ThorContextIds.LOBBY_NEW_GAME_SCENARIO.equals(contextId)
                    || ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId)
                    || ThorContextIds.CAMPAIGN_BONUS_SELECTION.equals(contextId))
                    && this.enabledActionMask != enabledActionMask)
                cancelLobbyScenarioTouch();
            if (ThorMainMenuState.choiceCount(contextId) > 0
                    && this.enabledActionMask != enabledActionMask)
                cancelMainMenuTouch();
            if (isConfirmationContext(contextId)
                    && this.enabledActionMask != enabledActionMask)
                buildConfirmationGesture.cancel();
            if (((ThorContextIds.CAMPAIGN_BROWSER.equals(contextId)
                    || ThorBrowserState.isSettings(contextId) || ThorBrowserState.isDialog(contextId)
                    || ThorBrowserState.isEncounter(contextId)
                    || ThorContextIds.SAVE_GAME.equals(contextId))
                    || ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId)
                    || ThorContextIds.TOWN_HALL.equals(contextId))
                    && this.enabledActionMask != enabledActionMask && !retainLoadBackGesture)
                browserGesture.cancel();
            if (ThorWindowNavigation.isWindow(contextId) && this.enabledActionMask != enabledActionMask)
                windowNavigation.cancel();
            if (ThorContextIds.TOWN_WINDOW.equals(contextId) && this.enabledActionMask != enabledActionMask)
                townServices.cancel();
            heroManagement.updateContext(revision, contextId, enabledActionMask);
            heroMeeting.updateContext(revision, contextId, enabledActionMask);
            this.revision = revision;
            this.contextId = contextId;
            heroPortraitAssetKey = publishedHeroPortraitAssetKey;

            if (!ThorContextIds.ADVENTURE_MAP.equals(contextId))
            {
                adventureTab = 0;
                dashboardTowns = false;
                mapViewState = mapViewState.cleared();
                heroes = ThorHeroRoster.EMPTY;
                towns = ThorTownRoster.EMPTY;
                townPage = 0;
            }
            this.enabledActionMask = enabledActionMask;
            this.activeActionMask = activeActionMask;
            for (int index = 0; index < detailLines.length; ++index)
                detailLines[index] = publishedDetails != null && index < publishedDetails.length
                        ? ThorContextDetails.orEmpty(publishedDetails[index]) : "";
            if (ThorContextIds.MAIN_MENU.equals(contextId))
            {
                title = getContext().getString(R.string.thor_deck_title);
                status = getContext().getString(R.string.thor_context_main_menu_status);
            }
            else if (ThorContextIds.MAIN_MENU_NEW_GAME.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_new_game);
                status = getContext().getString(R.string.thor_context_new_game_status);
            }
            else if (ThorContextIds.MAIN_MENU_LOAD_GAME.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_load_game);
                status = getContext().getString(R.string.thor_context_load_game_status);
            }
            else if (ThorContextIds.MAIN_MENU_CAMPAIGN.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_campaign);
                status = getContext().getString(R.string.thor_context_campaign_status);
            }
            else if (ThorContextIds.MAIN_MENU_CREDITS.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_credits);
                status = getContext().getString(R.string.thor_context_credits_status);
            }
            else if (ThorContextIds.HIGH_SCORES.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_high_scores);
                status = getContext().getString(isActionActive(ThorActionIds.WINDOW_PREVIOUS)
                        ? R.string.thor_menu_campaign_scores : R.string.thor_menu_scenario_scores);
            }
            else if (ThorContextIds.MULTI_MODE_NEW_GAME.equals(contextId)
                    || ThorContextIds.MULTI_MODE_LOAD_GAME.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_multiplayer);
                status = getContext().getString(R.string.thor_menu_multiplayer_status);
            }
            else if (ThorContextIds.MENU_QUIT_CONFIRMATION.equals(contextId))
            {
                title = getContext().getString(R.string.thor_menu_quit_confirmation);
                status = "";
            }
            else if (ThorContextIds.HIGH_SCORE_RESET_CONFIRMATION.equals(contextId))
            {
                title = getContext().getString(R.string.thor_menu_reset_confirmation);
                status = "";
            }
            else if (ThorContextIds.TUTORIAL_MISSING_DIALOG.equals(contextId))
            {
                title = getContext().getString(R.string.thor_menu_tutorial_missing);
                status = "";
            }
            else if (ThorContextIds.MULTI_PLAYERS_NEW_GAME.equals(contextId)
                    || ThorContextIds.MULTI_PLAYERS_LOAD_GAME.equals(contextId)
                    || ThorContextIds.JOIN_SCREEN_NEW_GAME.equals(contextId)
                    || ThorContextIds.JOIN_SCREEN_LOAD_GAME.equals(contextId)
                    || ThorContextIds.SIMPLE_JOIN.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_multiplayer);
                status = getContext().getString(R.string.thor_quick_multiplayer);
            }
            else if (ThorContextIds.LOBBY_NEW_GAME.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_new_game);
                status = getContext().getString(R.string.thor_context_lobby_new_game_status);
            }
            else if (ThorContextIds.LOBBY_NEW_GAME_SCENARIO.equals(contextId))
            {
                title = ThorLobbyScenarioState.scenarioName(publishedTitle,
                        getContext().getString(R.string.thor_lobby_no_scenario));
                status = getContext().getString(R.string.thor_context_lobby_new_game_scenario_status);
            }
            else if (ThorContextIds.LOBBY_NEW_GAME_OPTIONS.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_new_game);
                status = getContext().getString(R.string.thor_context_lobby_new_game_options_status);
            }
            else if (ThorContextIds.LOBBY_NEW_GAME_RANDOM_MAP.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_random_map);
                status = getContext().getString(R.string.thor_context_lobby_random_map_status);
            }
            else if (ThorContextIds.LOBBY_NEW_GAME_TURN_OPTIONS.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_turn_options);
                status = getContext().getString(R.string.thor_context_lobby_new_game_turn_options_status);
            }
            else if (ThorContextIds.LOBBY_NEW_GAME_EXTRA_OPTIONS.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_extra_options);
                status = getContext().getString(R.string.thor_context_lobby_new_game_extra_options_status);
            }
            else if (ThorContextIds.LOBBY_NEW_GAME_BATTLE_MODE.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_battle_mode);
                status = getContext().getString(R.string.thor_context_lobby_battle_mode_status);
            }
            else if (ThorContextIds.LOBBY_LOAD_GAME.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_load_game);
                status = getContext().getString(R.string.thor_context_lobby_load_game_status);
            }
            else if (ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId))
            {
                title = ThorLobbyScenarioState.scenarioName(publishedTitle,
                        getContext().getString(R.string.thor_lobby_no_save));
                status = getContext().getString(R.string.thor_context_lobby_load_game_scenario_status);
            }
            else if (ThorContextIds.LOBBY_LOAD_GAME_OPTIONS.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_load_game);
                status = getContext().getString(R.string.thor_context_lobby_load_game_options_status);
            }
            else if (ThorContextIds.LOBBY_LOAD_GAME_TURN_OPTIONS.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_turn_options);
                status = getContext().getString(R.string.thor_context_lobby_load_game_turn_options_status);
            }
            else if (ThorContextIds.LOBBY_LOAD_GAME_EXTRA_OPTIONS.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_extra_options);
                status = getContext().getString(R.string.thor_context_lobby_load_game_extra_options_status);
            }
            else if (ThorContextIds.LOBBY_CAMPAIGN_LIST.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_campaign);
                status = getContext().getString(R.string.thor_context_lobby_campaign_list_status);
            }
            else if (ThorContextIds.CAMPAIGN_BONUS_SELECTION.equals(contextId))
            {
                title = ThorLobbyScenarioState.scenarioName(publishedTitle,
                        getContext().getString(R.string.thor_campaign_no_scenario));
                status = ThorLobbyScenarioState.scenarioName(publishedStatus,
                        getContext().getString(R.string.thor_context_campaign));
            }
            else if (ThorBrowserState.isSettings(contextId) || ThorBrowserState.isDialog(contextId)
                    || ThorBrowserState.isEncounter(contextId))
            {
                if (ThorContextIds.KINGDOM_OVERVIEW.equals(contextId))
                    title = getContext().getString(R.string.thor_context_kingdom_overview);
                else if (ThorBrowserState.isEncounter(contextId))
                    title = publishedTitle;
                else if (ThorBrowserState.isSettings(contextId))
                {
                    if (ThorContextIds.SETTINGS.equals(contextId) && "preferences".equals(publishedStatus))
                        title = ThorQuickSettings.label(getContext(), publishedTitle, false);
                    else if ("session".equals(publishedStatus))
                        title = getContext().getString(R.string.thor_settings_session);
                    else
                        title = publishedTitle.isEmpty() ? getContext().getString(R.string.thor_settings_title) : publishedTitle;
                }
                else if (ThorContextIds.BATTLE_RESULT.equals(contextId))
                    title = getContext().getString(R.string.thor_context_battle_result);
                else if (ThorContextIds.THIEVES_GUILD.equals(contextId))
                    title = getContext().getString(R.string.thor_thieves_guild);
                else if (ThorBrowserState.isDialog(contextId))
                    title = getContext().getString(ThorContextIds.DIALOG_CONFIRMATION.equals(contextId)
                            ? R.string.thor_dialog_confirmation : R.string.thor_dialog_information);
                status = publishedStatus;
            }
            else if (ThorContextIds.CAMPAIGN_BROWSER.equals(contextId))
            {
                title = getContext().getString(R.string.thor_campaign_browser_title);
                status = getContext().getString(R.string.thor_campaign_browser_status);
            }
            else if (isConfirmationContext(contextId))
            {
                if (ThorContextIds.BUILD_CONFIRMATION.equals(contextId))
                {
                    title = publishedTitle;
                    status = getContext().getString(R.string.thor_build_confirmation_status);
                }
                else if (ThorContextIds.SHIPYARD.equals(contextId))
                {
                    title = publishedTitle;
                    status = publishedStatus;
                }
            }
            else if (ThorContextIds.ADVENTURE_MAP.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_adventure_map);
                status = publishedTitle.isEmpty()
                        ? getContext().getString(R.string.thor_context_adventure_map_status)
                        : getContext().getString(R.string.thor_context_adventure_map_hero_status,
                                publishedTitle, publishedStatus);
            }
            else if (ThorContextIds.HERO_WINDOW.equals(contextId))
            {
                title = publishedTitle.isEmpty() ? getContext().getString(R.string.thor_context_hero) : publishedTitle;
                status = publishedStatus.isEmpty() ? getContext().getString(R.string.thor_context_hero_status) : publishedStatus;
            }
            else if (ThorContextIds.TOWN_WINDOW.equals(contextId))
            {
                title = publishedTitle.isEmpty() ? getContext().getString(R.string.thor_context_town) : publishedTitle;
                status = publishedStatus.isEmpty() ? getContext().getString(R.string.thor_context_town_status) : publishedStatus;
            }
            else if (isRecruitmentContext(contextId))
            {
                title = publishedTitle == null ? "" : publishedTitle;
                status = "";
            }
            else if (ThorContextIds.HERO_MEETING.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_hero_meeting);
                status = getContext().getString(R.string.thor_context_hero_meeting_status);
            }
            else if (ThorContextIds.BATTLE.equals(contextId))
            {
                title = publishedTitle.isEmpty()
                        ? getContext().getString(R.string.thor_battle_no_active_unit) : publishedTitle;
                status = publishedStatus;
            }
            else if (ThorContextIds.BATTLE_TACTICS.equals(contextId))
            {
                title = publishedTitle.isEmpty()
                        ? getContext().getString(R.string.thor_battle_no_active_unit) : publishedTitle;
                status = publishedStatus;
            }
            else if (ThorContextIds.QUEST_LOG.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_quest_log);
                status = getContext().getString(R.string.thor_context_quest_log_status);
            }
            else if (ThorContextIds.SCENARIO_EVENT_JOURNAL.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_scenario_event_journal);
                status = getContext().getString(R.string.thor_context_scenario_event_journal_status);
            }
            else if (ThorContextIds.PUZZLE_MAP.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_puzzle_map);
                status = getContext().getString(R.string.thor_context_puzzle_map_status);
            }
            else if (ThorContextIds.SAVE_GAME.equals(contextId))
            {
                title = getContext().getString(R.string.thor_context_save_game);
                status = publishedStatus;
            }
            else
            {
                title = publishedTitle.isEmpty() ? getContext().getString(R.string.thor_deck_title) : publishedTitle;
                status = publishedStatus.isEmpty() ? getContext().getString(revision == 0
                        ? R.string.thor_quick_starting : R.string.thor_deck_status) : publishedStatus;
            }
            setContentDescription(commandDeckDescription());
            invalidate();
        }

        void updateBrowser(final ThorBrowserState publishedBrowser)
        {
            if (!browserGesture.retainsLoadBackAfterBrowserUpdate(contextId,
                    isActionEnabled(ThorActionIds.LOBBY_BACK)))
                browserGesture.cancel();
            townServices.cancel();
            browser = publishedBrowser == null ? ThorBrowserState.EMPTY : publishedBrowser;
            if (ThorContextIds.BATTLE_RESULT.equals(contextId) || ThorContextIds.SETTINGS.equals(contextId))
                setContentDescription(commandDeckDescription());
            if (ThorContextIds.TOWN_HALL.equals(contextId))
                townHall.update(contextId, revision, presentationSessionId, browser);
            invalidate();
        }

        void updateRecruitment(final ThorRecruitmentState publishedRecruitment)
        {
            if (publishedRecruitment == null || !isRecruitmentContext(contextId)
                    || (publishedRecruitment != ThorRecruitmentState.EMPTY
                            && publishedRecruitment.revision != revision))
                return;
            recruitment = publishedRecruitment;
            if (!reviewing)
                restoreRecruitmentPage();
            cancelRecruitmentGesture();
            invalidate();
        }

        void updateAdventureRoute(final ThorAdventureRoute route)
        {
            if (!ThorContextIds.ADVENTURE_MAP.equals(contextId)) return;
            mapGesture.cancel();
            adventureRoute = route;
            setContentDescription(commandDeckDescription());
            invalidate();
        }

        void updateAdventureMap(final ThorAdventureMap map, final Bitmap bitmap)
        {
            if (!ThorContextIds.ADVENTURE_MAP.equals(contextId))
                return;
            if (map.level != adventureMap.level || map.contentRevision != adventureMap.contentRevision
                    || !java.util.Arrays.equals(map.objects, adventureMap.objects)
                    || !java.util.Arrays.equals(map.objectLabels, adventureMap.objectLabels))
            {
                mapGesture.cancel();
                mapInspection = null;
                inspectedCluster = -1;
            }
            adventureMap = map;
            adventureMapBitmap = bitmap;
            mapViewState.update(map);
            setContentDescription(commandDeckDescription());
            invalidate();
        }

        void updateHeroes(final ThorHeroRoster roster)
        {
            heroes = ThorContextIds.ADVENTURE_MAP.equals(contextId) ? roster : ThorHeroRoster.EMPTY;
            setContentDescription(commandDeckDescription());
            invalidate();
        }

        void updateTowns(final ThorTownRoster roster)
        {
            towns = ThorContextIds.ADVENTURE_MAP.equals(contextId) ? roster : ThorTownRoster.EMPTY;
            syncTownPageToSelection();
            setContentDescription(commandDeckDescription());
            invalidate();
        }

        void updateTownManagement(final ThorTownManagement management)
        {
            townManagementTouchCancelled = townManagementTouchSequence;
            selectedTownArmyKey = -1;
            final ThorTownManagement updated = ThorContextIds.TOWN_WINDOW.equals(contextId) && management.complete()
                    ? management : ThorTownManagement.EMPTY;
            if (townManagementOwnerId != updated.townId)
            {
                townManagementTab = 0;
                townManagementOwnerId = updated.townId;
            }
            townManagement = updated;
            if (!townManagementTouchSequence)
                townManagementTouchCancelled = false;
            setContentDescription(commandDeckDescription());
            invalidate();
        }

        @Override
        protected void onDraw(final Canvas canvas)
        {
            super.onDraw(canvas);

            final float density = getResources().getDisplayMetrics().density;
            final ThorPresentationLayout layout = presentationLayout();
            final float bevel = layout.bevel;
            final float contentWidth = Math.max(0f, layout.contentWidth);
            final float contentHeight = Math.max(0f, layout.contentHeight);
            if (!layout.hasContent())
                return;

            final RectF frame = ThorDeckDrawing.frame(layout);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(STONE_DARK);
            canvas.drawRect(frame, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(bevel);
            paint.setColor(STONE_LIGHT);
            canvas.drawRect(frame, paint);
            paint.setStrokeWidth(Math.max(1f, bevel * 0.35f));
            paint.setColor(GOLD);
            canvas.drawRect(new RectF(frame.left + bevel, frame.top + bevel, frame.right - bevel, frame.bottom - bevel), paint);

            final boolean battleDashboard = ThorContextIds.BATTLE.equals(contextId)
                    || ThorContextIds.BATTLE_TACTICS.equals(contextId);
            final boolean adventure = ThorContextIds.ADVENTURE_MAP.equals(contextId);
            final boolean lobbyScenario = ThorContextIds.LOBBY_NEW_GAME_SCENARIO.equals(contextId)
                    || ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId);
            final boolean campaignBonus = ThorContextIds.CAMPAIGN_BONUS_SELECTION.equals(contextId);
            final boolean buildConfirmation = isConfirmationContext(contextId);
            final boolean browserContext = (ThorContextIds.CAMPAIGN_BROWSER.equals(contextId)
                    || ThorBrowserState.isSettings(contextId) || ThorBrowserState.isDialog(contextId)
                    || ThorBrowserState.isEncounter(contextId)
                    || ThorContextIds.SAVE_GAME.equals(contextId))
                    || ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId)
                    || ThorContextIds.TOWN_HALL.equals(contextId);
            final boolean recruitmentContext = isRecruitmentContext(contextId);
            final boolean townServiceContext = ThorContextIds.BLACKSMITH.equals(contextId) || ThorContextIds.MAGE_GUILD.equals(contextId);
            final float dividerY = frame.top + contentHeight * (ThorReferenceState.context(contextId) ? .235f
                    : ThorContextIds.TAVERN.equals(contextId) ? .28f : battleDashboard ? 0.55f
                    : adventure ? (isMapFirst() ? ThorMapControls.MAP_FIRST_DIVIDER : ThorAdventureLayout.DIVIDER)
                    : recruitmentContext ? 0.14f : browserContext ? 0.20f
                    : lobbyScenario || campaignBonus ? 0.48f : 0.34f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(PARCHMENT_DARK);
            canvas.drawRect(frame.left + bevel * 2f, frame.top + bevel * 2f, frame.right - bevel * 2f, dividerY - bevel, paint);
            paint.setColor(PARCHMENT);
            canvas.drawRect(frame.left + bevel * 2f, dividerY + bevel, frame.right - bevel * 2f, frame.bottom - bevel * 2f, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(2f, bevel * 0.55f));
            paint.setColor(GOLD);
            canvas.drawLine(frame.left + bevel * 2f, dividerY, frame.right - bevel * 2f, dividerY, paint);

            if (ThorMainMenuState.choiceCount(contextId) > 0 || ThorContextIds.UNKNOWN.equals(contextId)
                    || ThorContextIds.SETTINGS.equals(contextId) || battleDashboard || ThorContextIds.TAVERN.equals(contextId) || ThorContextIds.TOWN_WINDOW.equals(contextId)
                    || ThorContextIds.ENCOUNTER_CHOICE.equals(contextId)
                    || ThorContextIds.SPELLBOOK.equals(contextId) || adventure || townServiceContext
                    || ThorContextIds.RESOURCE_MARKET.equals(contextId)
                    || ThorContextIds.BATTLE_RESULT.equals(contextId))
            {
                RectF inner = new RectF(frame);
                inner.inset(bevel * 2, bevel * 2);
                if (adventure && !isMapFirst()) inner.bottom = dividerY;
                skin.panel(canvas, inner, 0x560e0601);
            }
            if (dashboardTowns)
            {
                paint.setStyle(Paint.Style.FILL);
                paint.setFakeBoldText(false);
                skin.button(canvas, townMapBounds(frame), getContext().getString(R.string.thor_tab_map),
                        true, false, 0, false);
                paint.setColor(TEXT);
                paint.setTextAlign(Paint.Align.CENTER);
                drawFittedText(canvas, getContext().getString(R.string.thor_tab_towns), frame.centerX(),
                        frame.top + contentHeight * .156f, contentWidth * .84f, contentHeight * .055f);
                drawTowns(canvas, frame, dividerY, bevel, density);
                drawHapticsToggle(canvas, density);
                return;
            }
            if (isMapFirst())
            {
                drawGameMenu(canvas);
                drawDashboard(canvas, frame, density);
                skin.button(canvas, mapModeBounds(), getContext().getString(R.string.thor_map_full_deck),
                        true, false, 0, false);
                drawAdventureMap(canvas, density);
                return;
            }
            if (ThorReferenceState.context(contextId))
            {
                referenceDeck.draw(canvas, paint, getContext(), layout, density);
            }
            else if (ThorContextIds.SPELLBOOK.equals(contextId))
            {
                spellbookDeck.draw(canvas, paint, getContext(), layout, skin);
            }
            else if (townServiceContext)
            {
                serviceDeck.draw(canvas, paint, getContext(), layout, density, skin, visualAssets, hapticsToggleBounds().left);
            }
            else if (ThorContextIds.RESOURCE_MARKET.equals(contextId))
            {
                marketDeck.draw(canvas, paint, getContext(), title, layout, skin, this::drawVisualAsset, hapticsToggleBounds().left);
            }
            else if (ThorContextIds.TAVERN.equals(contextId))
            {
                tavernDeck.draw(canvas, paint, getContext(), title, layout, skin, this::drawVisualAsset, hapticsToggleBounds().left);
            }
            else if (recruitmentContext)
            {
                drawRecruitmentDashboard(canvas, frame, bevel, density);
            }
            else if (battleDashboard)
            {
                ThorBattleDashboard.draw(canvas, paint, getContext(), frame, headerButtonBounds(), bevel,
                        contextId, title, status, detailLines, battleDeck.panel, this::drawVisualAsset);
            }
            else if (browserContext)
            {
                drawBrowserDashboard(canvas, frame, density);
            }
            else if (lobbyScenario)
            {
                if (!playerSetup.showingPlayers())
                    drawLobbyScenarioDashboard(canvas, frame, dividerY, bevel, density);
                if (ThorContextIds.LOBBY_NEW_GAME_SCENARIO.equals(contextId))
                    playerSetup.draw(canvas, paint, getContext(), frame, density, enabledActionMask, revision);
            }
            else if (campaignBonus)
            {
                drawCampaignDashboard(canvas, frame, dividerY, bevel, density);
            }
            else if (buildConfirmation)
            {
                drawBuildConfirmationDashboard(canvas, frame, dividerY, bevel, density);
            }
            else if (ThorMainMenuState.choiceCount(contextId) > 0 || ThorContextIds.UNKNOWN.equals(contextId))
            {
                mainMenu.draw(canvas, paint, skin, getContext(), contextId, title, status,
                        enabledActionMask, activeActionMask, frame, dividerY, density);
            }
            else if (ThorContextIds.HERO_WINDOW.equals(contextId))
            {
                heroManagement.draw(canvas, title, status, heroPortraitAssetKey, detailLines,
                        frame, bevel, density);
                drawWindowNavigation(canvas, frame, bevel, density);
            }
            else if (ThorContextIds.TOWN_WINDOW.equals(contextId))
            {
                drawTownDashboard(canvas, frame);
                if (townManagementTab == 0)
                    drawTownServices(canvas, frame);
                drawTownManagementTabs(canvas, frame);
                if (townManagementTab == 1)
                    drawTownArmies(canvas, frame, dividerY, density, bevel);
                drawWindowNavigation(canvas, frame, bevel, density);
            }
            else if (ThorContextIds.HERO_MEETING.equals(contextId))
            {
                heroMeeting.draw(canvas, title, status, frame, bevel, density);
            }
            else
            {
                paint.setStyle(Paint.Style.FILL);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setFakeBoldText(true);
                paint.setColor(TEXT);
                final float titleY = frame.top + contentHeight * (adventure ? ThorAdventureLayout.TITLE : 0.18f);
                boolean portraitDrawn = false;
                float portraitTextLeft = 0f;
                if (adventure && ThorVisualAssetKey.isHeroPortrait(heroPortraitAssetKey))
                {
                    final float iconSize = Math.min(52f * density, frame.height() * 0.12f);
                    final RectF icon = new RectF(frame.left + bevel * 3f, titleY - iconSize * 0.5f,
                            frame.left + bevel * 3f + iconSize, titleY + iconSize * 0.5f);
                    portraitDrawn = drawVisualAsset(canvas, heroPortraitAssetKey, icon);
                    if (portraitDrawn)
                        portraitTextLeft = icon.right + bevel;
                }
                if (adventure)
                {
                    final float titleLeft = portraitDrawn ? portraitTextLeft : frame.left + bevel * 3f;
                    final float titleRight = Math.min(frame.right - bevel * 3f,
                            headerButtonBounds().left - bevel);
                    drawFittedText(canvas, title, (titleLeft + titleRight) * 0.5f, titleY,
                            Math.max(0f, titleRight - titleLeft), Math.min(42f * density, contentHeight * 0.09f));
                }
                else if (portraitDrawn)
                {
                    drawFittedText(canvas, title, (portraitTextLeft + frame.right - bevel * 3f) * 0.5f,
                            titleY, frame.right - bevel * 3f - portraitTextLeft,
                            Math.min(42f * density, contentHeight * 0.09f));
                }
                else
                    drawFittedText(canvas, title, getWidth() * 0.5f, titleY, contentWidth * 0.82f,
                            Math.min(42f * density, contentHeight * 0.09f));

                paint.setFakeBoldText(false);
                paint.setColor(adventure ? TEXT : PARCHMENT_DARK);
                if (adventure && adventureTab == 3)
                    drawMapHeaderStatus(canvas, frame, density, ThorAdventureLayout.STATUS);
                else
                    drawFittedText(canvas, status, getWidth() * 0.5f,
                        adventure ? frame.top + contentHeight * ThorAdventureLayout.STATUS
                                : dividerY + contentHeight * 0.075f,
                        contentWidth * 0.78f, Math.min(30f * density, contentHeight * 0.055f));
            }

            if (ThorContextIds.ADVENTURE_MAP.equals(contextId))
            {
                drawAdventureTabs(canvas, frame, dividerY, bevel, density);
                if (adventureTab == 1)
                    drawHeroes(canvas, frame, dividerY, bevel, density);
                else if (adventureTab == 2)
                    drawTowns(canvas, frame, dividerY, bevel, density);
                else if (adventureTab == 3)
                {
                    skin.button(canvas, mapFirstToggleBounds(), getContext().getString(R.string.thor_map_focus),
                            true, false, 0, false);
                    drawAdventureMap(canvas, density);
                }
                else
                    drawAdventureActions(canvas, frame, dividerY, bevel, density);
            }
            else if (ThorContextIds.BATTLE.equals(contextId) || ThorContextIds.BATTLE_TACTICS.equals(contextId))
                battleDeck.draw(canvas, getContext(), contextId, enabledActionMask, presentationLayout(), skin);
            drawHapticsToggle(canvas, density);
        }

        @Override
        public boolean onTouchEvent(final android.view.MotionEvent event)
        {
            final int action = event.getActionMasked();
            if (serviceDeck.suppressPurchaseRepeat(event, contextId)) return true;
            if (action == MotionEvent.ACTION_DOWN)
            {
                townTap.cancel();
                spellbookEntryTouch = false;
            }
            else if (spellbookEntryTouch && !(ThorContextIds.ADVENTURE_MAP.equals(contextId) && adventureTab == 0))
            {
                gameMenuGesture.cancel();
                spellbookEntryGesture.cancel();
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) spellbookEntryTouch = false;
                return true;
            }
            if (hasGameMenu()
                    && (gameMenuGesture.isActive() || action == MotionEvent.ACTION_DOWN
                            && gameMenuBounds().contains(event.getX(), event.getY())))
            {
                boolean enabled = adventureCommands.allows(ThorExtendedCommands.GAME_MENU);
                if (action == MotionEvent.ACTION_DOWN)
                    gameMenuGesture.begin(contextId, 1, revision, presentationSessionId, event.getPointerId(0), enabled);
                else if (event.getPointerCount() != 1 || action == MotionEvent.ACTION_CANCEL
                        || !gameMenuBounds().contains(event.getX(), event.getY()))
                    gameMenuGesture.cancel();
                else if (action == MotionEvent.ACTION_UP && gameMenuGesture.finish(contextId, 1, 1,
                        event.getPointerId(0), revision, presentationSessionId, enabled,
                        sessionValidity != null && sessionValidity.isCurrent(presentationSessionId)))
                    NativeMethods.submitThorCommand(revision, ThorExtendedCommands.GAME_MENU);
                return true;
            }
            if (action == MotionEvent.ACTION_DOWN
                    && !isMapFirst()
                    && hapticsToggleGesture.begin(hapticsToggleBounds().contains(event.getX(), event.getY())))
            {
                marketDeck.cancel();
                tavernDeck.cancel();
                serviceDeck.cancel();
                referenceDeck.cancel();
                spellbookDeck.cancel();
                gameMenuGesture.cancel();
                spellbookEntryGesture.cancel();
                mapGesture.cancel();
                inspectedCluster = -1;
                return true;
            }
            if (hapticsToggleGesture.isActive())
            {
                if (action == MotionEvent.ACTION_UP)
                {
                    final boolean toggle = hapticsToggleGesture.finish(
                            hapticsToggleBounds().contains(event.getX(), event.getY()));
                    if (toggle)
                    {
                        hapticsEnabled = !hapticsEnabled;
                        hapticsChangeListener.onHapticsChanged(hapticsEnabled);
                        invalidate();
                        performClick();
                    }
                }
                else if (action == MotionEvent.ACTION_CANCEL)
                    hapticsToggleGesture.cancel();
                else if (action == MotionEvent.ACTION_POINTER_DOWN)
                    hapticsToggleGesture.pointerAdded();
                return true;
            }
            if (townTap.isActive() || (ThorContextIds.ADVENTURE_MAP.equals(contextId) && adventureTab == 2 && !isMapFirst()))
                return handleTownTap(event);
            if (ThorReferenceState.context(contextId))
            {
                if (referenceDeck.touch(event, revision, presentationSessionId, presentationLayout(),
                        sessionValidity != null && sessionValidity.isCurrent(presentationSessionId))) performClick();
                invalidate();
                setContentDescription(commandDeckDescription());
                return true;
            }
            if (ThorContextIds.SPELLBOOK.equals(contextId))
            {
                if (spellbookDeck.touch(event, revision, presentationSessionId, presentationLayout(),
                        sessionValidity != null && sessionValidity.isCurrent(presentationSessionId))) performClick();
                invalidate();
                setContentDescription(commandDeckDescription());
                return true;
            }
            if (ThorContextIds.BLACKSMITH.equals(contextId) || ThorContextIds.MAGE_GUILD.equals(contextId))
            {
                if (serviceDeck.touch(event, revision, presentationSessionId, presentationLayout(),
                        sessionValidity != null && sessionValidity.isCurrent(presentationSessionId))) performClick();
                invalidate();
                setContentDescription(commandDeckDescription());
                return true;
            }
            if (ThorContextIds.TAVERN.equals(contextId))
            {
                if (tavernDeck.touch(event, revision, presentationSessionId, presentationLayout(),
                        sessionValidity != null && sessionValidity.isCurrent(presentationSessionId))) performClick();
                invalidate();
                setContentDescription(commandDeckDescription());
                return true;
            }
            if (ThorContextIds.RESOURCE_MARKET.equals(contextId))
            {
                if (marketDeck.touch(event, revision, presentationSessionId, presentationLayout(),
                        sessionValidity != null && sessionValidity.isCurrent(presentationSessionId))) performClick();
                invalidate();
                return true;
            }
            if (ThorContextIds.ADVENTURE_MAP.equals(contextId) && (isMapFirst() || adventureTab == 3))
                return handleAdventureMapTouch(event);
            if ((ThorContextIds.CAMPAIGN_BROWSER.equals(contextId)
                    || ThorBrowserState.isSettings(contextId) || ThorBrowserState.isDialog(contextId)
                    || ThorBrowserState.isEncounter(contextId)
                    || ThorContextIds.SAVE_GAME.equals(contextId))
                    || ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId)
                    || ThorContextIds.TOWN_HALL.equals(contextId))
                return handleBrowserTouch(event);
            if (isConfirmationContext(contextId))
                return handleBuildConfirmationTouch(event);
            if (isRecruitmentContext(contextId))
                return handleRecruitmentTouch(event);
            if (ThorContextIds.TOWN_WINDOW.equals(contextId) && windowNavigation.isActive())
                return handleWindowNavigationTouch(event);
            if (ThorContextIds.TOWN_WINDOW.equals(contextId) && townServices.isActive())
                return handleTownServiceTouch(event);
            if (ThorContextIds.TOWN_WINDOW.equals(contextId) && (townManagementTouchSequence
                    || townManagementTabAt(event.getX(), event.getY()) >= 0
                    || (townManagementTab == 1 && townManagementAt(event.getX(), event.getY()) >= 0)))
                return handleTownManagementTouch(event);
            if (ThorContextIds.TOWN_WINDOW.equals(contextId) && townManagementTab == 0
                    && townServiceAt(event.getX(), event.getY()) != ThorTownServices.NONE)
                return handleTownServiceTouch(event);
            if (ThorContextIds.HERO_WINDOW.equals(contextId))
            {
                if (windowNavigation.isActive() || (!heroManagement.isTouchActive()
                        && event.getActionMasked() == MotionEvent.ACTION_DOWN
                        && windowNavigationControlAt(event.getX(), event.getY()) >= 0))
                    return handleWindowNavigationTouch(event);
                return heroManagement.touch(event);
            }
            if (ThorWindowNavigation.isWindow(contextId))
                return handleWindowNavigationTouch(event);
            if (ThorContextIds.LOBBY_NEW_GAME_SCENARIO.equals(contextId)
                    && playerSetup.touch(event, ThorDeckDrawing.frame(presentationLayout()), revision, presentationSessionId,
                            enabledActionMask, sessionValidity != null && sessionValidity.isCurrent(presentationSessionId)))
            {
                cancelLobbyScenarioTouch();
                invalidate();
                setContentDescription(commandDeckDescription());
                return true;
            }
            if (ThorContextIds.LOBBY_NEW_GAME_SCENARIO.equals(contextId)
                    || ThorContextIds.CAMPAIGN_BONUS_SELECTION.equals(contextId))
                return handleLobbyScenarioTouch(event);
            if (ThorMainMenuState.choiceCount(contextId) > 0)
                return handleMainMenuTouch(event);
            if (ThorBattleControls.isBattle(contextId))
            {
                if (battleDeck.touch(event, contextId, revision, presentationSessionId, enabledActionMask,
                        presentationLayout(), sessionValidity != null && sessionValidity.isCurrent(presentationSessionId)))
                    performClick();
                invalidate();
                return true;
            }
            if (heroMeeting.touch(event))
                return true;

            if (spellbookEntryTouch || ThorContextIds.ADVENTURE_MAP.equals(contextId) && adventureTab == 0
                    && actionAt(event.getX(), event.getY()) == -ThorExtendedCommands.ADVENTURE_SPELLBOOK)
            {
                int control = actionAt(event.getX(), event.getY());
                boolean enabled = adventureCommands.allows(ThorExtendedCommands.ADVENTURE_SPELLBOOK);
                if (action == MotionEvent.ACTION_DOWN)
                {
                    spellbookEntryTouch = true;
                    spellbookEntryGesture.begin(contextId, control, revision, presentationSessionId, event.getPointerId(0), enabled && event.getPointerCount() == 1);
                }
                else if (action == MotionEvent.ACTION_UP)
                {
                    spellbookEntryTouch = false;
                    if (spellbookEntryGesture.finish(contextId, control, event.getPointerCount(), event.getPointerId(0), revision,
                            presentationSessionId, enabled, sessionValidity != null && sessionValidity.isCurrent(presentationSessionId)))
                        NativeMethods.submitThorCommand(revision, ThorExtendedCommands.ADVENTURE_SPELLBOOK);
                }
                else if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP
                        || event.getPointerCount() != 1 || control != -ThorExtendedCommands.ADVENTURE_SPELLBOOK) spellbookEntryGesture.cancel();
                if (action == MotionEvent.ACTION_CANCEL) spellbookEntryTouch = false;
                return true;
            }
            if (!ThorContextIds.ADVENTURE_MAP.equals(contextId)
                    && !ThorContextIds.BATTLE.equals(contextId)
                    && !ThorContextIds.BATTLE_TACTICS.equals(contextId))
                return false;

            if (event.getAction() == MotionEvent.ACTION_UP)
            {
                if (ThorContextIds.ADVENTURE_MAP.equals(contextId))
                {
                    final int tab = tabAt(event.getX(), event.getY());
                    if (tab >= 0)
                    {
                        mapGesture.cancel();
                        inspectedCluster = -1;
                        adventureTab = tab;
                        if (tab == 3)
                            dashboardTowns = false;
                        setContentDescription(commandDeckDescription());
                        invalidate();
                        performClick();
                        return true;
                    }
                    if (adventureTab == 1)
                    {
                        final int row = heroAt(event.getX(), event.getY());
                        if (row >= 0 && isActionEnabled(ThorActionIds.SELECT_HERO))
                        {
                            performClick();
                            NativeMethods.submitThorAction(revision, ThorActionIds.SELECT_HERO, heroes.ids[row]);
                        }
                        return true;
                    }
                }
                final int actionId = actionAt(event.getX(), event.getY());
                if (actionId != ThorActionIds.NONE && isActionEnabled(actionId))
                {
                    performClick();
                    NativeMethods.submitThorAction(revision, actionId, ThorActionIds.NO_TARGET);
                }
            }
            return true;
        }

        @Override
        public boolean performClick()
        {
            super.performClick();
            return true;
        }

        void setHapticsEnabled(final boolean enabled, final boolean preview)
        {
            hapticsEnabled = enabled;
            invalidate();
            if (preview)
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }

        void performAcceptedHaptic()
        {
            if (hapticsEnabled)
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }

        private RectF hapticsToggleBounds()
        {
            RectF bounds = headerButtonBounds();
            if (hasGameMenu())
                bounds.left = bounds.centerX() + adventureBevel() * .5f;
            return bounds;
        }

        private boolean hasGameMenu()
        {
            return ThorContextIds.ADVENTURE_MAP.equals(contextId) || ThorContextIds.BATTLE.equals(contextId);
        }

        private RectF gameMenuBounds()
        {
            RectF bounds = isMapFirst() ? mapFirstToggleBounds() : headerButtonBounds();
            bounds.right = bounds.centerX() - adventureBevel() * .5f;
            return bounds;
        }

        private void drawGameMenu(Canvas canvas)
        {
            skin.button(canvas, gameMenuBounds(), getContext().getString(R.string.thor_game_menu),
                    adventureCommands.allows(ThorExtendedCommands.GAME_MENU), false, 0, false);
        }

        private RectF headerButtonBounds()
        {
            final RectF frame = adventureFrame();
            final float density = getResources().getDisplayMetrics().density;
            final float bevel = adventureBevel();
            final float width = Math.min(138f * density, frame.width() * 0.36f);
            final float height = ThorBattleControls.isBattle(contextId) || ThorContextIds.TAVERN.equals(contextId)
                    || ThorContextIds.BLACKSMITH.equals(contextId) || ThorContextIds.MAGE_GUILD.equals(contextId)
                    || ThorContextIds.RESOURCE_MARKET.equals(contextId) || ThorContextIds.TOWN_WINDOW.equals(contextId) || dashboardTowns
                    ? Math.min(36f * density, frame.height() * .075f) : 36f * density;
            return new RectF(frame.right - bevel * 3f - width, frame.top + bevel * 2f,
                    frame.right - bevel * 3f, frame.top + bevel * 2f + height);
        }

        private void drawHapticsToggle(final Canvas canvas, final float density)
        {
            if (hasGameMenu()) drawGameMenu(canvas);
            final RectF button = hapticsToggleBounds();
            if (ThorBattleControls.isBattle(contextId) || ThorContextIds.ADVENTURE_MAP.equals(contextId)
                    || ThorContextIds.TOWN_WINDOW.equals(contextId) || ThorContextIds.SPELLBOOK.equals(contextId)
                    || ThorContextIds.BATTLE_RESULT.equals(contextId) || ThorContextIds.BLACKSMITH.equals(contextId)
                    || ThorContextIds.MAGE_GUILD.equals(contextId))
            {
                skin.button(canvas, button, getContext().getString(hapticsEnabled
                        ? R.string.thor_haptics_on : R.string.thor_haptics_off), true, hapticsEnabled, 0, false);
                return;
            }
            final float bevel = adventureBevel();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(hapticsEnabled ? STONE_DARK : PARCHMENT_DARK);
            canvas.drawRoundRect(button, bevel, bevel, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, bevel * 0.35f));
            paint.setColor(GOLD);
            canvas.drawRoundRect(button, bevel, bevel, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setFakeBoldText(true);
            paint.setColor(TEXT);
            paint.setTextAlign(Paint.Align.CENTER);
            drawFittedText(canvas, getContext().getString(hapticsEnabled
                    ? R.string.thor_haptics_on : R.string.thor_haptics_off), button.centerX(), button.centerY(),
                    button.width() * 0.9f, Math.min(16f * density, button.height() * 0.48f));
            paint.setFakeBoldText(false);
        }

        @Override
        protected void onDetachedFromWindow()
        {
            if (saveNameEditor != null) saveNameEditor.cancel();
            marketDeck.cancel();
            tavernDeck.cancel();
            serviceDeck.cancel();
            referenceDeck.cancel();
            spellbookDeck.cancel();
            gameMenuGesture.cancel();
            spellbookEntryGesture.cancel();
            heroManagement.cancel();
            cancelLobbyScenarioTouch();
            buildConfirmationGesture.cancel();
            cancelMainMenuTouch();
            browserGesture.cancel();
            cancelRecruitmentGesture();
            recruitment = ThorRecruitmentState.EMPTY;
            recruitmentPage = 0;
            reviewing = purchasePending = false;
            heroMeeting.detach();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onWindowVisibilityChanged(final int visibility)
        {
            super.onWindowVisibilityChanged(visibility);
            if (visibility != View.VISIBLE)
            {
                if (saveNameEditor != null) saveNameEditor.cancel();
                marketDeck.cancel();
                tavernDeck.cancel();
                serviceDeck.cancel();
                referenceDeck.cancel();
                spellbookDeck.cancel();
                gameMenuGesture.cancel();
                spellbookEntryGesture.cancel();
                heroMeeting.cancel();
                heroManagement.cancel();
                cancelLobbyScenarioTouch();
                buildConfirmationGesture.cancel();
                cancelMainMenuTouch();
                browserGesture.cancel();
                cancelRecruitmentGesture();
                if (reviewing)
                {
                    reviewing = purchasePending = false;
                    recruitmentPage = editPage;
                }
            }
        }

        private boolean singleEncounterConfirm()
        {
            return ThorContextIds.ENCOUNTER_CHOICE.equals(contextId) && browser.pageCount == 1
                    && !isActionEnabled(ThorActionIds.WINDOW_PREVIOUS)
                    && !isActionEnabled(ThorActionIds.WINDOW_NEXT)
                    && !isActionEnabled(ThorActionIds.WINDOW_CLOSE);
        }

        private RectF browserControlBounds(final int control, final RectF frame)
        {
            final boolean choice = ThorBrowserState.isEncounter(contextId);
            final float[] bounds = ThorContextIds.BATTLE_RESULT.equals(contextId)
                    ? ThorBrowserState.resultBounds(control, frame.width(), frame.height(),
                            getResources().getDisplayMetrics().density, isActionEnabled(ThorActionIds.WINDOW_CLOSE))
                    : ThorContextIds.KINGDOM_OVERVIEW.equals(contextId)
                    ? ThorBrowserState.kingdomBounds(control, frame.width(), frame.height())
                    : choice || ThorBrowserState.isDialog(contextId) ? ThorBrowserState.encounterBounds(control, frame.width(), frame.height(),
                            getResources().getDisplayMetrics().density, choice, browser.rowCount(), singleEncounterConfirm())
                    : ThorBrowserState.rowBounds(contextId, control, frame.width(), frame.height(), browser.rowCount());
            return new RectF(frame.left + bounds[0], frame.top + bounds[1],
                    frame.left + bounds[2], frame.top + bounds[3]);
        }

        private void drawRecruitmentDashboard(final Canvas canvas, final RectF frame,
                                              final float bevel, final float density)
        {
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setColor(TEXT);
            final float left = frame.left + frame.width() * .06f;
            final float headerRight = hapticsToggleBounds().left - bevel;
            final float headerX = (left + headerRight) * .5f;
            final boolean named = !recruitment.townName.isEmpty();
            drawFittedText(canvas, getContext().getString(R.string.thor_recruitment_title),
                    headerX, frame.top + frame.height() * (named ? .052f : .074f), headerRight - left,
                    Math.min(36f * density, frame.height() * .047f));
            paint.setFakeBoldText(false);
            paint.setColor(GOLD);
            if (named)
                drawFittedText(canvas, recruitment.townName, headerX, frame.top + frame.height() * .103f,
                        headerRight - left, Math.min(29f * density, frame.height() * .036f));
            final ThorRecruitmentState.Row choice = selectedRecruitmentRowVisible() ? selectedRecruitmentRow() : null;
            recruitmentDeck.draw(canvas, skin, frame, recruitment, recruitmentPage, reviewing, choice, dragAmount);
            final String[] labels = {"−10", "−1", "+1", "+10", "Min", "Max",
                    getContext().getString(R.string.thor_recruitment_previous),
                    getContext().getString(reviewing ? (purchasePending ? R.string.thor_plan_pending
                            : R.string.thor_recruitment_buy) : R.string.thor_recruitment_variant),
                    getContext().getString(R.string.thor_recruitment_next),
                    getContext().getString(R.string.thor_plan_review),
                    getContext().getString(reviewing ? R.string.thor_plan_cancel : R.string.thor_recruitment_back),
                    getContext().getString(R.string.thor_plan_clear)};
            for (int index = 0; index < labels.length; ++index)
            {
                final int code = ThorRecruitmentState.control(index, reviewing);
                if (code == 0)
                    continue;
                boolean variant = code == ThorRecruitmentState.CYCLE_VARIANT && choice != null && choice.variantCount > 1;
                skin.button(canvas, recruitmentControlBounds(index, frame), labels[index],
                        recruitmentControlEnabled(code), false, variant ? choice.visualAssetKey : 0, variant);
            }
        }

        private RectF recruitmentControlBounds(final int index, final RectF frame)
        {
            final int row = index < 6 ? 0 : 1;
            final int column = index % 6;
            final float left = frame.left + frame.width() * 0.055f;
            final float width = frame.width() * 0.89f;
            final float gap = frame.width() * 0.012f;
            final float buttonWidth = (width - gap * 5f) / 6f;
            final float top = frame.top + frame.height() * (row == 0 ? 0.728f : 0.818f);
            final float height = frame.height() * 0.073f;
            final float x = left + column * (buttonWidth + gap);
            return new RectF(x, top, x + buttonWidth, top + height);
        }

        private void restoreRecruitmentPage()
        {
            recruitmentPage = 0;
            if (getWidth() > 0 && getHeight() > 0)
                for (int i = 0; i < recruitment.rows.length; ++i)
                    if (recruitment.rows[i].selected)
                        recruitmentPage = i / recruitmentPageSize();
        }

        private int recruitmentPageSize()
        {
            RectF frame = adventureFrame();
            return ThorRecruitmentState.pageSize(frame.width(), frame.height());
        }

        private boolean recruitmentControlEnabled(final int code)
        {
            if (code == 0 || (purchasePending && code != ThorRecruitmentState.BACK_CONTROL))
                return false;
            if (code == ThorRecruitmentState.REVIEW)
                return recruitment.revision == revision && recruitment.rows.length > 0;
            if (code == ThorRecruitmentState.CLEAR_PLAN)
                return recruitment.canClear() && isActionEnabled(ThorActionIds.RECRUITMENT_EDIT);
            if (code == ThorRecruitmentGesture.PAGE_PREVIOUS)
                return recruitmentPage > 0;
            if (code == ThorRecruitmentGesture.PAGE_NEXT)
                return recruitmentPage + 1 < recruitment.pages(recruitmentPageSize(), reviewing);
            if (code == ThorRecruitmentState.BUY_CONTROL)
                return reviewing && recruitment.revision == revision && isActionEnabled(ThorActionIds.RECRUITMENT_BUY);
            if (code == ThorRecruitmentState.BACK_CONTROL)
                return isActionEnabled(ThorActionIds.WINDOW_CLOSE);
            final ThorRecruitmentState.Row selected = selectedRecruitmentRow();
            return recruitment.revision == revision && isActionEnabled(ThorActionIds.RECRUITMENT_EDIT)
                    && selected != null && selectedRecruitmentRowVisible() && selected.canEdit(code);
        }

        private ThorRecruitmentState.Row selectedRecruitmentRow()
        {
            for (final ThorRecruitmentState.Row row : recruitment.rows)
                if (row.selected)
                    return row;
            return null;
        }

        private boolean selectedRecruitmentRowVisible()
        {
            int size = recruitmentPageSize();
            for (int position = 0; position < size; ++position)
            {
                final int index = recruitment.rowIndexOnPage(recruitmentPage, position, size);
                if (index < 0)
                    break;
                if (recruitment.rows[index].selected)
                    return true;
            }
            return false;
        }

        private RecruitmentHit recruitmentHit(final float x, final float y)
        {
            final RectF frame = adventureFrame();
            if (!reviewing && !purchasePending && recruitment.revision == revision
                    && isActionEnabled(ThorActionIds.RECRUITMENT_EDIT))
            {
                if (ThorRecruitmentDeck.slider(frame).contains(x, y)
                        && recruitmentControlEnabled(ThorRecruitmentState.SET_AMOUNT))
                    return new RecruitmentHit(selectedRecruitmentRow().target, ThorRecruitmentState.SET_AMOUNT);
                int size = recruitmentPageSize();
                for (int position = 0; position < size; ++position)
                {
                    int i = recruitment.rowIndexOnPage(recruitmentPage, position, size);
                    if (i >= 0 && ThorRecruitmentDeck.card(frame, size,
                            recruitment.rows.length - recruitmentPage * size, position, false).contains(x, y)
                            && recruitment.rows[i].canEdit(ThorRecruitmentState.SELECT_ROW))
                        return new RecruitmentHit(recruitment.rows[i].target, ThorRecruitmentState.SELECT_ROW);
                }
            }
            for (int index = 0; index < 12; ++index)
            {
                final int code = ThorRecruitmentState.control(index, reviewing);
                if (recruitmentControlBounds(index, frame).contains(x, y) && recruitmentControlEnabled(code))
                {
                    final ThorRecruitmentState.Row selected = selectedRecruitmentRow();
                    final int target = code == ThorRecruitmentGesture.PAGE_PREVIOUS
                            || code == ThorRecruitmentGesture.PAGE_NEXT
                            || code == ThorRecruitmentState.BUY_CONTROL
                            || code == ThorRecruitmentState.BACK_CONTROL ? ThorActionIds.NO_TARGET
                            : selected == null ? ThorActionIds.NO_TARGET : selected.target;
                    return new RecruitmentHit(target, code);
                }
            }
            return null;
        }

        private void cancelRecruitmentGesture()
        {
            recruitmentGesture.cancel();
            dragAmount = -1;
            invalidate();
        }

        private int sliderAmount(float x)
        {
            RectF track = ThorRecruitmentDeck.slider(adventureFrame());
            return (int) Math.round(Math.max(0d, Math.min(1d, (x - track.left) / track.width()))
                    * selectedRecruitmentRow().maximum);
        }

        private boolean handleRecruitmentTouch(final MotionEvent event)
        {
            final int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN)
            {
                if (event.getPointerCount() != 1 || !sessionValidity.isCurrent(presentationSessionId))
                    return true;
                cancelRecruitmentGesture();
                final RecruitmentHit hit = recruitmentHit(event.getX(), event.getY());
                if (hit == null)
                    return true;
                if (hit.operation == ThorRecruitmentState.SET_AMOUNT)
                    dragAmount = sliderAmount(event.getX());
                recruitmentGesture.begin(revision, presentationSessionId, event.getPointerId(0),
                        hit.target, hit.operation);
                return true;
            }
            if (!recruitmentGesture.isActive())
                return true;
            if (event.getPointerCount() != 1 || event.getPointerId(0) != recruitmentGesture.pointerId()
                    || action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP)
            {
                cancelRecruitmentGesture();
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL)
            {
                cancelRecruitmentGesture();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE)
            {
                RecruitmentHit move = recruitmentHit(event.getX(), event.getY());
                if (move == null || !recruitmentGesture.matches(move.target, move.operation))
                    cancelRecruitmentGesture();
                else if (dragAmount >= 0)
                {
                    dragAmount = sliderAmount(event.getX());
                    invalidate();
                }
                return true;
            }
            if (action != MotionEvent.ACTION_UP)
                return true;
            if (!sessionValidity.isCurrent(presentationSessionId))
            {
                cancelRecruitmentGesture();
                return true;
            }
            final RecruitmentHit hit = recruitmentHit(event.getX(), event.getY());
            final int pointerId = event.getPointerId(0);
            final int result = hit == null ? 0
                    : recruitmentGesture.finish(revision, presentationSessionId, pointerId, hit.target, hit.operation);
            if (result == 0)
            {
                cancelRecruitmentGesture();
                return true;
            }
            dragAmount = -1;
            if (result == ThorRecruitmentGesture.PAGE_PREVIOUS)
                --recruitmentPage;
            else if (result == ThorRecruitmentGesture.PAGE_NEXT)
                ++recruitmentPage;
            else if (result == ThorRecruitmentState.REVIEW)
            {
                editPage = recruitmentPage;
                recruitmentPage = 0;
                reviewing = true;
            }
            else if (result == ThorRecruitmentState.BUY_CONTROL)
                purchasePending = NativeMethods.submitThorAction(revision, ThorActionIds.RECRUITMENT_BUY, ThorActionIds.NO_TARGET);
            else if (result == ThorRecruitmentState.BACK_CONTROL)
            {
                if (reviewing)
                {
                    reviewing = false;
                    purchasePending = false;
                    recruitmentPage = editPage;
                }
                else
                    NativeMethods.submitThorAction(revision, ThorActionIds.WINDOW_CLOSE, ThorActionIds.NO_TARGET);
            }
            else
            {
                int target = result == ThorRecruitmentState.CLEAR_PLAN ? recruitment.rows[0].target : hit.target;
                int amount = result == ThorRecruitmentState.SET_AMOUNT ? sliderAmount(event.getX()) : -1;
                NativeMethods.submitThorRecruitmentEdit(revision, target, result, amount);
            }
            performClick();
            invalidate();
            return true;
        }

        private static boolean isRecruitmentContext(final String value)
        {
            return ThorContextIds.TOWN_RECRUITMENT_QUICK.equals(value)
                    || ThorContextIds.TOWN_RECRUITMENT_DWELLING.equals(value)
                    || ThorContextIds.ADVENTURE_RECRUITMENT.equals(value);
        }

        private static boolean isConfirmationContext(final String value)
        {
            return ThorContextIds.BUILD_CONFIRMATION.equals(value)
                    || ThorContextIds.SHIPYARD.equals(value)
                    || ThorContextIds.MENU_QUIT_CONFIRMATION.equals(value)
                    || ThorContextIds.HIGH_SCORE_RESET_CONFIRMATION.equals(value);
        }

        private void drawBrowserDashboard(final Canvas canvas, final RectF frame, final float density)
        {
            final boolean campaign = ThorContextIds.CAMPAIGN_BROWSER.equals(contextId);
            final boolean saving = ThorContextIds.SAVE_GAME.equals(contextId);
            final boolean settings = ThorBrowserState.isSettings(contextId);
            if (ThorBrowserState.isEncounter(contextId))
            {
                if (ThorContextIds.KINGDOM_OVERVIEW.equals(contextId))
                    drawKingdomDashboard(canvas, frame, density);
                else
                    drawEncounterChoices(canvas, frame, density);
                return;
            }
            if (ThorBrowserState.isDialog(contextId))
            {
                drawDialogDashboard(canvas, frame, density);
                return;
            }
            final boolean townHallContext = ThorContextIds.TOWN_HALL.equals(contextId);
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setColor(TEXT);
            final float headingLeft = frame.left + frame.width() * 0.11f;
            final float headingRight = hapticsToggleBounds().left - adventureBevel();
            final float headingCenter = (headingLeft + headingRight) * 0.5f;
            final float headingWidth = Math.max(0f, headingRight - headingLeft);
            drawFittedText(canvas, saving ? getContext().getString(R.string.thor_context_save_game)
                            : (campaign || settings) ? title : townHallContext
                            ? getContext().getString(R.string.thor_town_hall_title) + "  ·  " + title
                            : getContext().getString(R.string.thor_context_load_game),
                    headingCenter, frame.top + frame.height() * 0.065f, headingWidth,
                    Math.min(36f * density, frame.height() * 0.060f));
            paint.setFakeBoldText(false);
            String pageLabel = getContext().getString(R.string.thor_browser_page,
                    browser.pageCount == 0 ? 0 : (townHallContext ? townHall.page() : browser.page) + 1, browser.pageCount);
            final boolean quick = ThorContextIds.SETTINGS.equals(contextId);
            final boolean session = quick && "session".equals(status);
            if (quick)
                pageLabel = getContext().getString(session ? R.string.thor_quick_menu_hint
                        : browser.rowCount() == ThorBrowserState.AUDIO_ROWS
                        ? R.string.thor_quick_volume_hint : R.string.thor_quick_prefs_hint);
            if (campaign)
                pageLabel = browser.rowCount() == 0 ? getContext().getString(R.string.thor_quick_empty_campaign)
                        : pageLabel + "  ·  " + getContext().getString(R.string.thor_quick_campaign_hint);
            if (townHallContext)
                pageLabel += "   ·   " + ("limit".equals(status) ? getContext().getString(R.string.thor_hall_limit)
                        : getContext().getString(R.string.thor_town_buildings) + " " + status);
            drawFittedText(canvas, pageLabel, headingCenter, frame.top + frame.height() * 0.112f, headingWidth,
                    Math.min(26f * density, frame.height() * (townHallContext ? .029f : .035f)));
            if (!campaign && !townHallContext && !settings)
            {
                if (saving)
                    drawEllipsizedText(canvas, saveFilename(), frame.centerX(), frame.top + frame.height() * 0.145f,
                            frame.width() * 0.82f, Math.min(27f * density, frame.height() * 0.031f));
                else
                    drawFittedText(canvas, title, frame.centerX(), frame.top + frame.height() * 0.145f,
                            frame.width() * 0.82f, Math.min(27f * density, frame.height() * 0.031f));
                drawEllipsizedText(canvas, saving ? status + "   " + detailLines[3]
                                : detailLines[0] + "   " + detailLines[1] + "   " + detailLines[3],
                        frame.centerX(), frame.top + frame.height() * 0.177f,
                        frame.width() * 0.84f, Math.min(22f * density, frame.height() * 0.029f));
            }
            if (saving)
                drawLobbyScenarioButton(canvas, browserControlBounds(ThorBrowserState.CONTROL_EDIT_NAME, frame),
                        getContext().getString(R.string.thor_save_edit), browserControlEnabled(ThorBrowserState.CONTROL_EDIT_NAME), false, density);
            if (visibleSaveBrowserEmpty())
                drawFittedText(canvas, getContext().getString(saving ? R.string.thor_save_empty : R.string.thor_lobby_no_save), frame.centerX(),
                        frame.top + frame.height() * 0.4f, frame.width() * 0.8f, 28f * density);
            if (townHallContext)
                constructionDeck.hall(canvas, frame, construction, firstSelectedBuilding());
            final int first = townHallContext ? townHall.page() * ThorBrowserState.TOWN_HALL_PAGE_SIZE : 0;
            final int visibleCount = townHallContext
                    ? townHall.rowCount()
                    : browser.rowCount();
            for (int row = 0; row < visibleCount; ++row)
            {
                final int index = first + row;
                String label = townHallContext ? townHall.labelAt(row) : browser.labels[index];
                if (quick)
                    label = ThorQuickSettings.label(getContext(), label, browser.selected(index));
                if (label.isEmpty())
                    label = getContext().getString(campaign ? R.string.thor_browser_unavailable : R.string.thor_quick_unavailable);
                if (townHallContext)
                {
                    constructionDeck.card(canvas, browserControlBounds(ThorBrowserState.CONTROL_FIRST_ROW + row, frame),
                            construction, index, label, townHall.builtAt(row), townHall.buildableAt(row), townHall.isSelectedAt(row));
                    continue;
                }
                else if (browser.completed(index))
                    label += "  " + getContext().getString(R.string.thor_browser_completed);
                final RectF rowBounds = browserControlBounds(ThorBrowserState.CONTROL_FIRST_ROW + row, frame);
                if (quick && browser.rowCount() == ThorBrowserState.AUDIO_ROWS && index < 4)
                {
                    if (index % 2 == 0)
                    {
                        float left = frame.left + frame.width() * .27f;
                        float width = frame.width() * .46f;
                        float y = rowBounds.centerY();
                        paint.setColor(TEXT);
                        drawFittedText(canvas, label, frame.centerX(), y - rowBounds.height() * .15f,
                                width, rowBounds.height() * .27f);
                        paint.setColor(STONE_DARK);
                        canvas.drawRect(left, y + rowBounds.height() * .12f, left + width,
                                y + rowBounds.height() * .23f, paint);
                        paint.setColor(GOLD);
                        canvas.drawRect(left, y + rowBounds.height() * .12f,
                                left + width * Math.max(0, ThorQuickSettings.volume(browser.labels[index])) / 100f,
                                y + rowBounds.height() * .23f, paint);
                    }
                    label = index % 2 == 0 ? "−" : "+";
                }
                if (saving || ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId))
                {
                    final TextPaint rowPaint = new TextPaint(paint);
                    rowPaint.setTextSize(Math.min(25f * density, rowBounds.height() * 0.36f));
                    label = TextUtils.ellipsize(label, rowPaint, rowBounds.width() * 0.86f, TextUtils.TruncateAt.MIDDLE).toString();
                }
                drawLobbyScenarioButton(canvas,
                        rowBounds,
                        label, browser.enabled(index) && isActionEnabled(campaign
                                ? ThorActionIds.CAMPAIGN_BROWSER_SELECT : ThorActionIds.LOAD_BROWSER_SELECT),
                        browser.selected(index), density);
            }
            if (quick)
            {
                if (!session)
                    skin.button(canvas, browserControlBounds(ThorBrowserState.CONTROL_PREVIOUS, frame),
                            getContext().getString(R.string.thor_settings_session),
                            browserControlEnabled(ThorBrowserState.CONTROL_PREVIOUS), false, 0, false);
                skin.button(canvas, browserControlBounds(ThorBrowserState.CONTROL_BACK, frame),
                        getContext().getString(R.string.thor_quick_resume),
                        browserControlEnabled(ThorBrowserState.CONTROL_BACK), false, 0, false);
                return;
            }
            if (townHallContext || browser.pageCount > 1)
            {
                drawLobbyScenarioButton(canvas, browserControlBounds(ThorBrowserState.CONTROL_PREVIOUS, frame),
                        getContext().getString(R.string.thor_browser_previous_page),
                        browserControlEnabled(ThorBrowserState.CONTROL_PREVIOUS), false, density);
                drawLobbyScenarioButton(canvas, browserControlBounds(ThorBrowserState.CONTROL_NEXT, frame),
                        getContext().getString(R.string.thor_browser_next_page),
                        browserControlEnabled(ThorBrowserState.CONTROL_NEXT), false, density);
            }
            if (!campaign && (!settings || ThorContextIds.SETTINGS_SELECTION.equals(contextId)))
                drawLobbyScenarioButton(canvas, browserControlBounds(ThorBrowserState.CONTROL_PRIMARY, frame),
                        getContext().getString(saving ? R.string.thor_action_save_game : settings ? R.string.thor_menu_ok : townHallContext ? R.string.thor_town_hall_build : R.string.thor_lobby_load),
                        browserControlEnabled(ThorBrowserState.CONTROL_PRIMARY), false, density);
            drawLobbyScenarioButton(canvas, browserControlBounds(ThorBrowserState.CONTROL_BACK, frame),
                    getContext().getString(R.string.thor_lobby_back),
                    browserControlEnabled(ThorBrowserState.CONTROL_BACK),
                    false, density);
        }

        private void drawKingdomDashboard(final Canvas canvas, final RectF frame, final float density)
        {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(TEXT);
            paint.setTextAlign(Paint.Align.CENTER);
            drawFittedText(canvas, title, frame.centerX(), frame.top + frame.height() * .055f,
                    frame.width() * .72f, Math.min(27f * density, frame.height() * .045f));
            if (browser.rowCount() == 0)
            {
                paint.setColor(PARCHMENT_DARK);
                drawFittedText(canvas, getContext().getString(R.string.thor_encounter_use_upper),
                        frame.centerX(), frame.centerY(), frame.width() * .85f, 20f * density);
                return;
            }
            final boolean towns = browser.labels[0].equals("heroes");
            for (int tab = 0; tab < 2; ++tab)
            {
                final boolean selected = towns == (tab == 1);
                drawLobbyScenarioButton(canvas, kingdomTabBounds(tab == 1, frame),
                        getContext().getString(tab == 0 ? R.string.thor_tab_heroes : R.string.thor_tab_towns),
                        !selected && browserControlEnabled(ThorBrowserState.CONTROL_FIRST_ROW), selected, density);
            }
            paint.setColor(PARCHMENT_DARK);
            drawFittedText(canvas, getContext().getString(R.string.thor_browser_page, browser.page + 1,
                    browser.pageCount), frame.centerX(), frame.top + frame.height() * .27f,
                    frame.width() * .70f, Math.min(18f * density, frame.height() * .03f));
            for (int row = 1; row < browser.rowCount(); ++row)
            {
                final int control = ThorBrowserState.CONTROL_FIRST_ROW + row;
                drawLobbyScenarioButton(canvas, browserControlBounds(control, frame), browser.labels[row],
                        browserControlEnabled(control), browser.selected(row), density);
            }
            if (browser.rowCount() == 1)
            {
                paint.setColor(PARCHMENT_DARK);
                drawFittedText(canvas, getContext().getString(towns ? R.string.thor_no_towns : R.string.thor_no_heroes),
                        frame.centerX(), frame.centerY(), frame.width() * .8f, 20f * density);
            }
            final int[] controls = {ThorBrowserState.CONTROL_PREVIOUS, ThorBrowserState.CONTROL_NEXT,
                    ThorBrowserState.CONTROL_PRIMARY, ThorBrowserState.CONTROL_BACK};
            final int[] labels = {R.string.thor_browser_previous_page, R.string.thor_browser_next_page,
                    R.string.thor_kingdom_open, R.string.thor_market_close};
            for (int index = 0; index < controls.length; ++index)
                drawLobbyScenarioButton(canvas, browserControlBounds(controls[index], frame),
                        getContext().getString(labels[index]), browserControlEnabled(controls[index]), false, density);
        }

        private RectF kingdomTabBounds(final boolean towns, final RectF frame)
        {
            return new RectF(towns ? frame.centerX() + frame.width() * .01f : frame.left + frame.width() * .055f,
                    frame.top + frame.height() * .095f,
                    towns ? frame.right - frame.width() * .055f : frame.centerX() - frame.width() * .01f,
                    frame.top + frame.height() * .185f);
        }

        private void drawEncounterChoices(final Canvas canvas, final RectF frame, final float density)
        {
            if (browser.pageCount == 0) return;
            final RectF firstRow = browserControlBounds(ThorBrowserState.CONTROL_FIRST_ROW, frame);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(TEXT);
            paint.setTextAlign(Paint.Align.CENTER);
            if (firstRow.isEmpty())
            {
                drawFittedText(canvas, getContext().getString(R.string.thor_encounter_use_upper),
                        frame.centerX(), frame.centerY(), frame.width() * .85f, 20f * density);
                return;
            }

            final float h = frame.height();
            final float headerRight = hapticsToggleBounds().left - frame.width() * .02f;
            final boolean textPages = isActionEnabled(ThorActionIds.WINDOW_PREVIOUS)
                    || isActionEnabled(ThorActionIds.WINDOW_NEXT);
            final String heading = browser.pageCount > 1
                    ? getContext().getString(R.string.thor_encounter_pages, title, browser.page + 1, browser.pageCount)
                    : textPages ? title : getContext().getString(R.string.thor_encounter_choose);
            drawFittedText(canvas, heading,
                    (firstRow.left + headerRight) / 2, frame.top + h * .07f,
                    headerRight - firstRow.left, Math.min(17f * density, h * .038f));
            final RectF reading = new RectF(firstRow.left, frame.top + h * .13f,
                    frame.right - (firstRow.left - frame.left), firstRow.top - h * .02f);
            skin.panel(canvas, reading, 0xc0181009);
            skin.rim(canvas, reading, GOLD);
            drawDialogText(canvas, frame, density, h * .15f, reading.height() - h * .04f);

            if (browser.rowCount() == 0)
                drawFittedText(canvas, getContext().getString(R.string.thor_encounter_empty),
                        frame.centerX(), firstRow.centerY(), frame.width() * .85f, 20f * density);
            for (int row = 0; row < browser.rowCount(); ++row)
            {
                final int control = ThorBrowserState.CONTROL_FIRST_ROW + row;
                final String label = dialogText(browser.labels[row]).replace('\n', ' ');
                drawChoiceButton(canvas, frame, control, label, browser.selected(row));
            }

            final int[] controls = {ThorBrowserState.CONTROL_TEXT_PREVIOUS, ThorBrowserState.CONTROL_TEXT_NEXT,
                    ThorBrowserState.CONTROL_PREVIOUS, ThorBrowserState.CONTROL_NEXT,
                    ThorBrowserState.CONTROL_PRIMARY, ThorBrowserState.CONTROL_BACK};
            final int[] labels = {R.string.thor_encounter_text_previous, R.string.thor_encounter_text_next,
                    R.string.thor_encounter_choices_previous, R.string.thor_encounter_choices_next,
                    R.string.thor_route_confirm, R.string.thor_split_cancel};
            for (int i = 0; i < controls.length; ++i)
            {
                final int action = ThorBrowserState.actionForControl(contextId, controls[i]);
                if (!isActionEnabled(action) && controls[i] != ThorBrowserState.CONTROL_PRIMARY)
                    continue;
                final String label;
                if (controls[i] == ThorBrowserState.CONTROL_PRIMARY && isActionActive(action))
                    label = getContext().getString(R.string.thor_market_pending);
                else if (controls[i] == ThorBrowserState.CONTROL_PRIMARY && !status.isEmpty())
                    label = getContext().getString(R.string.thor_encounter_confirm_selection, dialogText(status));
                else
                    label = getContext().getString(labels[i]);
                drawChoiceButton(canvas, frame, controls[i], label, false);
            }
        }

        private void drawChoiceButton(Canvas canvas, RectF frame, int control, String label, boolean selected)
        {
            RectF box = browserControlBounds(control, frame);
            boolean enabled = browserControlEnabled(control);
            skin.button(canvas, box, "", enabled, selected, 0, false);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(enabled ? TEXT : MUTED_TEXT);
            paint.setFakeBoldText(true);
            drawEllipsizedText(canvas, (selected ? "\u2713 " : "") + label, box.centerX(), box.centerY(),
                    box.width() * .92f, Math.min(box.height() * .32f, frame.height() * .042f));
            paint.setFakeBoldText(false);
        }

        private static String dialogText(final String text)
        {
            return text.replaceAll("\\{#[0-9a-fA-F]{6}\\|", "").replace("{", "").replace("}", "");
        }

        private boolean isReadOnlyInspection()
        {
            return ThorContextIds.DIALOG_INFORMATION.equals(contextId) && enabledActionMask == 0
                    && browser.pageCount == 1;
        }

        private void drawDialogText(final Canvas canvas, final RectF frame, final float density,
                                    final float top, final float height)
        {
            if (height <= 0f) return;
            final String message = dialogText(String.join("", detailLines));
            final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(ThorContextIds.BATTLE_RESULT.equals(contextId)
                    || ThorContextIds.ENCOUNTER_CHOICE.equals(contextId)
                    || isReadOnlyInspection() ? TEXT : PARCHMENT_DARK);
            final int width = Math.max(1, (int) (frame.width() * .86f));
            StaticLayout textLayout;
            float size = Math.min(28f * density, frame.height() * .047f);
            do
            {
                textPaint.setTextSize(size);
                textLayout = StaticLayout.Builder.obtain(message, 0, message.length(), textPaint, width)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).build();
                size *= .9f;
            } while (textLayout.getHeight() > height && size > 1f);
            canvas.save();
            canvas.clipRect(frame.left, frame.top + top, frame.right, frame.top + top + height);
            canvas.translate(frame.left + frame.width() * .07f, frame.top + top);
            textLayout.draw(canvas);
            canvas.restore();
        }

        private void drawDialogDashboard(final Canvas canvas, final RectF frame, final float density)
        {
            if (isReadOnlyInspection())
            {
                final float h = frame.height();
                final float inset = frame.width() * .045f;
                final RectF panel = new RectF(frame.left + inset, frame.top + h * .16f,
                        frame.right - inset, frame.bottom - h * .15f);
                skin.panel(canvas, panel, 0xd0181009);
                skin.rim(canvas, panel, GOLD);
                paint.setStyle(Paint.Style.FILL);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setColor(TEXT);
                final float right = hapticsToggleBounds().left - inset;
                drawFittedText(canvas, title, (panel.left + right) / 2, frame.top + h * .08f,
                        right - panel.left, h * .05f);
                drawDialogText(canvas, frame, density, h * .19f, h * .63f);
                paint.setColor(PARCHMENT_DARK);
                drawFittedText(canvas, getContext().getString(R.string.thor_inspection_hint),
                        frame.centerX(), frame.bottom - h * .08f, panel.width(), h * .036f);
                return;
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(TEXT);
            paint.setFakeBoldText(true);
            drawFittedText(canvas, title, frame.centerX(), frame.top + frame.height() * 0.075f,
                    frame.width() * 0.86f, Math.min(34f * density, frame.height() * 0.055f));
            paint.setFakeBoldText(false);
            if (browser.pageCount > 1)
                drawFittedText(canvas, getContext().getString(R.string.thor_browser_page, browser.page + 1,
                        browser.pageCount), frame.centerX(), frame.top + frame.height() * 0.13f,
                        frame.width() * 0.8f, Math.min(24f * density, frame.height() * 0.04f));
            final RectF paging = browserControlBounds(ThorBrowserState.CONTROL_PREVIOUS, frame);
            if (paging.isEmpty() || browser.pageCount == 0)
            {
                paint.setColor(PARCHMENT_DARK);
                drawFittedText(canvas, getContext().getString(R.string.thor_encounter_use_upper),
                        frame.centerX(), frame.centerY(), frame.width() * .85f, 20f * density);
                return;
            }
            final boolean confirmation = ThorContextIds.DIALOG_CONFIRMATION.equals(contextId);
            final boolean battleResult = ThorContextIds.BATTLE_RESULT.equals(contextId);
            if (battleResult && browser.rowCount() == 8)
            {
                float bottom = browser.pageCount > 1 ? paging.top
                        : browserControlBounds(ThorBrowserState.CONTROL_PRIMARY, frame).top;
                ThorResultDeck.draw(canvas, paint, skin, frame, bottom, browser,
                        dialogText(String.join("", detailLines)), this::drawVisualAsset);
            }
            else
                drawDialogText(canvas, frame, density, frame.height() * .235f,
                        paging.top - frame.top - frame.height() * .255f);
            final int[] controls = {ThorBrowserState.CONTROL_PREVIOUS, ThorBrowserState.CONTROL_NEXT,
                    ThorBrowserState.CONTROL_PRIMARY, ThorBrowserState.CONTROL_BACK};
            final int[] labels = {R.string.thor_browser_previous_page, R.string.thor_browser_next_page,
                    battleResult ? R.string.thor_battle_continue : confirmation ? R.string.thor_menu_yes
                            : ThorContextIds.THIEVES_GUILD.equals(contextId) ? R.string.thor_market_close : R.string.thor_menu_ok,
                    battleResult ? R.string.thor_battle_replay : R.string.thor_menu_no};
            for (int index = 0; index < controls.length; ++index)
            {
                if (!isActionEnabled(ThorBrowserState.actionForControl(contextId, controls[index]))) continue;
                RectF bounds = browserControlBounds(controls[index], frame);
                String label = getContext().getString(labels[index]);
                if (battleResult)
                    skin.button(canvas, bounds, label, browserControlEnabled(controls[index]), false,
                            controls[index] == ThorBrowserState.CONTROL_PRIMARY
                                    ? ThorVisualAssetKey.forInterface(ThorVisualAssetKey.RESULT_OK) : 0, false);
                else
                    drawLobbyScenarioButton(canvas, bounds, label, browserControlEnabled(controls[index]), false, density);
            }
        }

        private int firstSelectedBuilding()
        {
            for (int i = 0; i < townHall.rowCount(); i++)
                if (townHall.isSelectedAt(i)) return townHall.page() * ThorTownHallBrowser.PAGE_SIZE + i;
            return -1;
        }

        private void drawLobbyScenarioDashboard(final Canvas canvas, final RectF frame, final float dividerY,
                                                final float bevel, final float density)
        {
            final float contentHeight = frame.height();
            final float left = frame.left + bevel * 3f;
            final float width = frame.width() - bevel * 6f;
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setColor(TEXT);
            if (!ThorContextIds.LOBBY_NEW_GAME_SCENARIO.equals(contextId))
                drawFittedText(canvas, getContext().getString(ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId)
                            ? R.string.thor_context_load_game : R.string.thor_context_new_game), frame.centerX(),
                    frame.top + contentHeight * 0.09f, frame.width() * 0.78f,
                    Math.min(27f * density, contentHeight * 0.048f));
            drawFittedText(canvas, title, frame.centerX(), frame.top + contentHeight * 0.20f,
                    frame.width() * 0.84f, Math.min(43f * density, contentHeight * 0.078f));
            paint.setFakeBoldText(false);
            paint.setColor(PARCHMENT_DARK);
            drawFittedText(canvas, status, frame.centerX(), frame.top + contentHeight * 0.285f,
                    frame.width() * 0.82f, Math.min(27f * density, contentHeight * 0.05f));

            final String mapSize = detailLines[0].isEmpty() ? getContext().getString(R.string.thor_battle_not_available)
                    : detailLines[0];
            final String players = detailLines[1].isEmpty() ? getContext().getString(R.string.thor_battle_not_available)
                    : detailLines[1];
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setFakeBoldText(true);
            drawFittedText(canvas, getContext().getString(R.string.thor_lobby_map_size), left,
                    frame.top + contentHeight * 0.365f, width * 0.34f,
                    Math.min(24f * density, contentHeight * 0.044f));
            drawFittedText(canvas, getContext().getString(R.string.thor_lobby_players), left,
                    frame.top + contentHeight * 0.435f, width * 0.34f,
                    Math.min(24f * density, contentHeight * 0.044f));
            paint.setTextAlign(Paint.Align.RIGHT);
            paint.setFakeBoldText(false);
            drawFittedText(canvas, mapSize, frame.right - bevel * 3f,
                    frame.top + contentHeight * 0.365f, width * 0.54f,
                    Math.min(25f * density, contentHeight * 0.046f));
            drawFittedText(canvas, players, frame.right - bevel * 3f,
                    frame.top + contentHeight * 0.435f, width * 0.54f,
                    Math.min(25f * density, contentHeight * 0.046f));

            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setColor(PARCHMENT_DARK);
            final boolean loadGame = ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId);
            if (loadGame)
                drawFittedText(canvas, detailLines[3], frame.centerX(),
                        dividerY + (frame.bottom - dividerY) * 0.40f, frame.width() * 0.76f,
                        Math.min(25f * density, (frame.bottom - dividerY) * 0.055f));
            else
                drawFittedText(canvas, getContext().getString(R.string.thor_lobby_difficulty), frame.centerX(),
                        dividerY + (frame.bottom - dividerY) * 0.255f, frame.width() * 0.76f,
                        Math.min(25f * density, (frame.bottom - dividerY) * 0.055f));

            drawLobbyScenarioButton(canvas,
                    lobbyScenarioControlBounds(ThorLobbyScenarioState.CONTROL_PREVIOUS_SCENARIO, frame, dividerY),
                    getContext().getString(R.string.thor_lobby_previous_scenario),
                    isActionEnabled(ThorActionIds.LOBBY_PREVIOUS_SCENARIO), false, density);
            drawLobbyScenarioButton(canvas,
                    lobbyScenarioControlBounds(ThorLobbyScenarioState.CONTROL_NEXT_SCENARIO, frame, dividerY),
                    getContext().getString(R.string.thor_lobby_next_scenario),
                    isActionEnabled(ThorActionIds.LOBBY_NEXT_SCENARIO), false, density);

            final int difficulty = ThorLobbyScenarioState.difficultyIndex(detailLines);
            final int[] difficultyLabels = {
                    R.string.thor_lobby_difficulty_easy,
                    R.string.thor_lobby_difficulty_normal,
                    R.string.thor_lobby_difficulty_hard,
                    R.string.thor_lobby_difficulty_expert,
                    R.string.thor_lobby_difficulty_impossible
            };
            final boolean canSetDifficulty = isActionEnabled(ThorActionIds.LOBBY_SET_DIFFICULTY);
            for (int index = 0; !loadGame && index < ThorLobbyScenarioState.DIFFICULTY_COUNT; ++index)
            {
                final RectF bounds = lobbyScenarioControlBounds(
                        ThorLobbyScenarioState.CONTROL_DIFFICULTY_FIRST + index, frame, dividerY);
                drawLobbyScenarioButton(canvas, bounds, getContext().getString(difficultyLabels[index]),
                        canSetDifficulty, index == difficulty, density);
            }
            drawLobbyScenarioButton(canvas,
                    lobbyScenarioControlBounds(ThorLobbyScenarioState.CONTROL_START, frame, dividerY),
                    getContext().getString(loadGame ? R.string.thor_lobby_load : R.string.thor_lobby_start),
                    isActionEnabled(ThorActionIds.LOBBY_START_GAME), false, density);
            drawLobbyScenarioButton(canvas,
                    lobbyScenarioControlBounds(ThorLobbyScenarioState.CONTROL_BACK, frame, dividerY),
                    getContext().getString(R.string.thor_lobby_back),
                    isActionEnabled(ThorActionIds.LOBBY_BACK), false, density);
        }

        private RectF lobbyScenarioControlBounds(final int control, final RectF frame, final float dividerY)
        {
            final float[] bounds = ThorLobbyScenarioState.boundsForControl(control, frame.width(), frame.height(),
                    dividerY - frame.top);
            return new RectF(frame.left + bounds[0], frame.top + bounds[1],
                    frame.left + bounds[2], frame.top + bounds[3]);
        }

        private void drawCampaignDashboard(final Canvas canvas, final RectF frame, final float dividerY,
                                           final float bevel, final float density)
        {
            final float contentHeight = frame.height();
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setColor(TEXT);
            drawFittedText(canvas, status, frame.centerX(), frame.top + contentHeight * 0.10f,
                    frame.width() * 0.82f, Math.min(27f * density, contentHeight * 0.048f));
            drawFittedText(canvas, title, frame.centerX(), frame.top + contentHeight * 0.22f,
                    frame.width() * 0.86f, Math.min(43f * density, contentHeight * 0.078f));
            paint.setColor(PARCHMENT_DARK);
            drawFittedText(canvas, getContext().getString(R.string.thor_campaign_choose_bonus), frame.centerX(),
                    frame.top + contentHeight * 0.36f, frame.width() * 0.82f,
                    Math.min(25f * density, contentHeight * 0.046f));

            drawLobbyScenarioButton(canvas,
                    lobbyScenarioControlBounds(ThorLobbyScenarioState.CONTROL_PREVIOUS_SCENARIO, frame, dividerY),
                    getContext().getString(R.string.thor_campaign_previous_scenario),
                    isActionEnabled(ThorActionIds.CAMPAIGN_PREVIOUS_SCENARIO), false, density);
            drawLobbyScenarioButton(canvas,
                    lobbyScenarioControlBounds(ThorLobbyScenarioState.CONTROL_NEXT_SCENARIO, frame, dividerY),
                    getContext().getString(R.string.thor_campaign_next_scenario),
                    isActionEnabled(ThorActionIds.CAMPAIGN_NEXT_SCENARIO), false, density);
            for (int index = 0; index < 3; ++index)
            {
                final int control = ThorLobbyScenarioState.CONTROL_DIFFICULTY_FIRST + index;
                final int action = ThorActionIds.CAMPAIGN_SELECT_BONUS_1 + index;
                if (detailLines[index].isEmpty() && !isActionEnabled(action))
                    continue;
                drawLobbyScenarioButton(canvas, lobbyScenarioControlBounds(control, frame, dividerY),
                        detailLines[index], isActionEnabled(action), isActionActive(action), density);
            }
            drawLobbyScenarioButton(canvas,
                    lobbyScenarioControlBounds(ThorLobbyScenarioState.CONTROL_START, frame, dividerY),
                    getContext().getString(R.string.thor_lobby_start),
                    isActionEnabled(ThorActionIds.CAMPAIGN_START), false, density);
            drawLobbyScenarioButton(canvas,
                    lobbyScenarioControlBounds(ThorLobbyScenarioState.CONTROL_BACK, frame, dividerY),
                    getContext().getString(R.string.thor_lobby_back),
                    isActionEnabled(ThorActionIds.CAMPAIGN_BACK), false, density);
        }

        private void drawBuildConfirmationDashboard(final Canvas canvas, final RectF frame,
                                                    final float dividerY, final float bevel, final float density)
        {
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setColor(TEXT);
            if (ThorContextIds.BUILD_CONFIRMATION.equals(contextId) && construction != null)
            {
                constructionDeck.review(canvas, frame, hapticsToggleBounds().bottom + bevel, title, detailLines[0], construction);
                drawLobbyScenarioButton(canvas, buildConfirmationControlBounds(frame, dividerY, ThorBuildConfirmationState.CONTROL_BUY),
                        getContext().getString(R.string.thor_hall_construct),
                        pendingDialogRevision != revision && isActionEnabled(ThorActionIds.WINDOW_CONFIRM), false, density);
                drawLobbyScenarioButton(canvas, buildConfirmationControlBounds(frame, dividerY, ThorBuildConfirmationState.CONTROL_CANCEL),
                        getContext().getString(R.string.thor_split_cancel),
                        pendingDialogRevision != revision && isActionEnabled(ThorActionIds.WINDOW_CLOSE), false, density);
                return;
            }
            final float headerTop = hapticsToggleBounds().bottom + bevel;
            final float headerHeight = dividerY - headerTop;
            drawFittedText(canvas, title, frame.centerX(), headerTop + headerHeight * .24f,
                    frame.width() * .84f, Math.min(38f * density, headerHeight * .34f));
            paint.setColor(GOLD);
            drawFittedText(canvas, detailLines[0], frame.centerX(), headerTop + headerHeight * .71f,
                    frame.width() * .86f, Math.min(34f * density, headerHeight * .30f));
            paint.setFakeBoldText(false);
            paint.setColor(PARCHMENT_DARK);
            final boolean shipyard = ThorContextIds.SHIPYARD.equals(contextId);
            final String availability = shipyard && detailLines[2].isEmpty() && !isActionEnabled(ThorActionIds.WINDOW_CONFIRM)
                    ? getContext().getString(R.string.thor_shipyard_unavailable) : detailLines[2];
            drawFittedText(canvas, availability, frame.centerX(), frame.top + frame.height() * 0.42f,
                    frame.width() * 0.86f, Math.min(25f * density, frame.height() * 0.05f));
            drawFittedText(canvas, detailLines[1], frame.centerX(), frame.top + frame.height() * 0.53f,
                    frame.width() * 0.86f, Math.min(25f * density, frame.height() * 0.055f));
            final RectF confirm = buildConfirmationControlBounds(frame, dividerY, ThorBuildConfirmationState.CONTROL_BUY);
            final RectF cancel = buildConfirmationControlBounds(frame, dividerY, ThorBuildConfirmationState.CONTROL_CANCEL);
            final boolean menuConfirmation = ThorContextIds.MENU_QUIT_CONFIRMATION.equals(contextId)
                    || ThorContextIds.HIGH_SCORE_RESET_CONFIRMATION.equals(contextId);
            drawLobbyScenarioButton(canvas, confirm, getContext().getString(menuConfirmation
                            ? R.string.thor_menu_yes : R.string.thor_build_confirm),
                    isActionEnabled(ThorActionIds.WINDOW_CONFIRM), false, density);
            drawLobbyScenarioButton(canvas, cancel, getContext().getString(menuConfirmation
                            ? R.string.thor_menu_no : shipyard ? R.string.thor_split_cancel : R.string.thor_lobby_back),
                    isActionEnabled(ThorActionIds.WINDOW_CLOSE), false, density);
        }

        private RectF buildConfirmationControlBounds(final RectF frame, final float dividerY, final int control)
        {
            if (ThorContextIds.BUILD_CONFIRMATION.equals(contextId))
            {
                float left = frame.left + frame.width() * (control == ThorBuildConfirmationState.CONTROL_BUY ? .53f : .06f);
                return new RectF(left, frame.top + frame.height() * .815f, left + frame.width() * .41f,
                        frame.top + frame.height() * .97f);
            }
            final float[] bounds = ThorBuildConfirmationState.boundsForControl(control, frame.width(),
                    frame.height(), dividerY - frame.top);
            return new RectF(frame.left + bounds[0], frame.top + bounds[1],
                    frame.left + bounds[2], frame.top + bounds[3]);
        }

        private int buildConfirmationControlAt(final float x, final float y)
        {
            final RectF frame = adventureFrame();
            final float dividerY = frame.top + frame.height() * 0.34f;
            if (ThorContextIds.BUILD_CONFIRMATION.equals(contextId))
            {
                if (pendingDialogRevision == revision) return ThorBuildConfirmationState.CONTROL_NONE;
                for (int control = 1; control <= 2; control++)
                    if (buildConfirmationControlBounds(frame, dividerY, control).contains(x, y)) return control;
                return ThorBuildConfirmationState.CONTROL_NONE;
            }
            return ThorBuildConfirmationState.controlAt(x - frame.left, y - frame.top,
                    frame.width(), frame.height(), dividerY - frame.top);
        }

        private boolean handleBuildConfirmationTouch(final MotionEvent event)
        {
            final int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN)
            {
                final int control = buildConfirmationControlAt(event.getX(), event.getY());
                final int actionId = ThorBuildConfirmationState.actionForControl(control);
                buildConfirmationGesture.begin(control, revision, presentationSessionId, event.getPointerId(0),
                        actionId != ThorActionIds.NONE && isActionEnabled(actionId));
                return true;
            }
            if (!buildConfirmationGesture.isActive())
                return true;
            if (event.getPointerCount() != 1 || event.getPointerId(0) != buildConfirmationGesture.pointerId()
                    || action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP)
            {
                buildConfirmationGesture.cancel();
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL)
            {
                buildConfirmationGesture.cancel();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE && buildConfirmationControlAt(event.getX(), event.getY())
                    != buildConfirmationGesture.control())
                buildConfirmationGesture.cancel();
            if (action != MotionEvent.ACTION_UP)
                return true;
            final int control = buildConfirmationGesture.control();
            final long submittedRevision = buildConfirmationGesture.revision();
            final long submittedSession = buildConfirmationGesture.session();
            final int actionId = ThorBuildConfirmationState.actionForControl(control);
            final boolean enabled = actionId != ThorActionIds.NONE && isActionEnabled(actionId);
            final boolean currentSession = sessionValidity != null && sessionValidity.isCurrent(submittedSession);
            if (buildConfirmationGesture.finish(buildConfirmationControlAt(event.getX(), event.getY()),
                    event.getPointerCount(), event.getPointerId(0), revision, presentationSessionId,
                    enabled, currentSession))
            {
                performClick();
                if (NativeMethods.submitThorAction(submittedRevision, actionId, ThorActionIds.NO_TARGET)
                        && ThorContextIds.BUILD_CONFIRMATION.equals(contextId))
                {
                    pendingDialogRevision = submittedRevision;
                    invalidate();
                }
            }
            return true;
        }

        private void drawLobbyScenarioButton(final Canvas canvas, final RectF bounds, final String label,
                                             final boolean enabled, final boolean selected, final float density)
        {
            skin.button(canvas, bounds, (selected ? "✓  " : "") + label, enabled, selected, 0, false);
        }

        private RectF townManagementTabBounds(int tab, RectF frame)
        {
            float left = frame.left + frame.width() * (.055f + tab * .454f);
            return new RectF(left, frame.top + frame.height() * .282f,
                    left + frame.width() * .436f, frame.top + frame.height() * .36f);
        }

        private void drawTownManagementTabs(Canvas canvas, RectF frame)
        {
            final int[] labels = {R.string.thor_town_tab_services, R.string.thor_town_tab_army};
            for (int tab = 0; tab < labels.length; ++tab)
                skin.button(canvas, townManagementTabBounds(tab, frame), getContext().getString(labels[tab]),
                        true, townManagementTab == tab, 0, false);
        }

        private void drawTownArmies(final Canvas canvas, final RectF frame, final float dividerY,
                                    final float density, final float bevel)
        {
            if (!townManagement.complete())
            {
                drawFittedText(canvas, getContext().getString(R.string.thor_town_army_unavailable),
                        frame.centerX(), frame.top + frame.height() * 0.62f, frame.width() * 0.82f,
                        Math.min(25f * density, frame.height() * 0.045f));
                return;
            }
            final boolean hasVisitingHero = townManagement.visitingHeroId >= 0;
            final String visitingTitle = hasVisitingHero ? townManagement.visitingHeroName
                    : getContext().getString(R.string.thor_town_no_visiting_hero);
            final float left = frame.left + bevel * 2f;
            final float right = frame.right - bevel * 2f;
            final float gap = bevel;
            final float columnWidth = (right - left - gap) / 2f;
            final float listTop = Math.max(dividerY + bevel * 2f, frame.top + frame.height() * 0.454f);
            final float listBottom = frame.top + frame.height() * 0.83f;
            final float rowGap = Math.max(3f * density, bevel * 0.28f);
            final float rowHeight = (listBottom - listTop - rowGap * 6f) / 7f;
            paint.setColor(TEXT);
            drawFittedText(canvas, getContext().getString(isActionEnabled(ThorActionIds.TOWN_WINDOW_TRANSFER_STACK)
                            ? R.string.thor_town_transfer_ready : R.string.thor_town_transfer_unavailable),
                    frame.centerX(), frame.top + frame.height() * 0.395f, frame.width() * 0.88f,
                    Math.min(16f * density, frame.height() * 0.032f));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setColor(TEXT);
            drawFittedText(canvas, detailLines[3].isEmpty() ? getContext().getString(R.string.thor_town_garrison) : detailLines[3],
                    left + columnWidth * 0.5f, listTop - frame.height() * .018f, columnWidth * 0.92f,
                    Math.min(20f * density, rowHeight * 0.56f));
            drawFittedText(canvas, visitingTitle, left + columnWidth + gap + columnWidth * 0.5f,
                    listTop - frame.height() * .018f, columnWidth * 0.92f, Math.min(20f * density, rowHeight * 0.56f));
            paint.setFakeBoldText(false);
            for (int side = 0; side < 2; ++side)
            {
                for (int slot = 0; slot < ThorTownManagement.ARMY_SIZE; ++slot)
                {
                    final int key = side * ThorTownManagement.ARMY_SIZE + slot;
                    final RectF row = townArmyBounds(key, frame, dividerY, bevel, density);
                    final boolean occupied = townArmyCreatureId(key) >= 0;
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(key == selectedTownArmyKey ? Color.rgb(174, 137, 60)
                            : occupied ? PARCHMENT : PARCHMENT_DARK);
                    canvas.drawRoundRect(row, bevel, bevel, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(1f, bevel * 0.25f));
                    paint.setColor(key == selectedTownArmyKey ? GOLD : STONE_DARK);
                    canvas.drawRoundRect(row, bevel, bevel, paint);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(occupied ? PARCHMENT_DARK : MUTED_TEXT);
                    final String text = occupied ? townArmyCount(key) + " " + townArmyName(key)
                            : getContext().getString(R.string.thor_army_empty);
                    if (occupied && drawVisualAsset(canvas, ThorVisualAssetKey.forCreature(townArmyCreatureId(key)),
                            new RectF(row.left, row.top, row.left + row.height(), row.bottom)))
                        row.left += row.height();
                    drawFittedText(canvas, text, row.centerX(), row.centerY(), row.width() * 0.9f,
                            Math.min(18f * density, row.height() * 0.53f));
                }
            }
        }

        private RectF townArmyBounds(final int key, final RectF frame, final float dividerY,
                                     final float bevel, final float density)
        {
            final int side = key / ThorTownManagement.ARMY_SIZE;
            final int slot = key % ThorTownManagement.ARMY_SIZE;
            final float left = frame.left + bevel * 2f;
            final float right = frame.right - bevel * 2f;
            final float gap = bevel;
            final float columnWidth = (right - left - gap) / 2f;
            final float rowGap = Math.max(3f * density, bevel * 0.28f);
            final float listTop = Math.max(dividerY + bevel * 2f, frame.top + frame.height() * 0.454f);
            final float listBottom = frame.top + frame.height() * 0.83f;
            final float rowHeight = (listBottom - listTop - rowGap * 6f) / 7f;
            final float x = left + side * (columnWidth + gap);
            final float y = listTop + slot * (rowHeight + rowGap);
            return new RectF(x, y, x + columnWidth, y + rowHeight);
        }

        private int townManagementTabAt(final float x, final float y)
        {
            final RectF frame = adventureFrame();
            for (int tab = 0; tab < 2; ++tab)
                if (townManagementTabBounds(tab, frame).contains(x, y))
                    return tab;
            return -1;
        }

        private int townManagementAt(final float x, final float y)
        {
            final RectF frame = adventureFrame();
            final float density = getResources().getDisplayMetrics().density;
            for (int key = 0; key < ThorTownManagement.ARMY_SIZE * 2; ++key)
                if (townArmyBounds(key, frame, frame.top + frame.height() * 0.34f,
                        adventureBevel(), density)
                        .contains(x, y))
                    return key;
            return -1;
        }

        private int townArmyCreatureId(final int key)
        {
            final int slot = key % ThorTownManagement.ARMY_SIZE;
            return key < ThorTownManagement.ARMY_SIZE ? townManagement.garrisonCreatureIds[slot]
                    : townManagement.visitingCreatureIds[slot];
        }

        private int townArmyCount(final int key)
        {
            final int slot = key % ThorTownManagement.ARMY_SIZE;
            return key < ThorTownManagement.ARMY_SIZE ? townManagement.garrisonCounts[slot]
                    : townManagement.visitingCounts[slot];
        }

        private String townArmyName(final int key)
        {
            final int slot = key % ThorTownManagement.ARMY_SIZE;
            return key < ThorTownManagement.ARMY_SIZE ? townManagement.garrisonNames[slot]
                    : townManagement.visitingNames[slot];
        }

        private void drawTownDashboard(Canvas canvas, RectF frame)
        {
            float h = frame.height(), w = frame.width(), top = frame.top;
            float left = frame.left + .055f * w;
            RectF banner = new RectF(left, top + .03f * h, hapticsToggleBounds().left - .02f * w, top + .139f * h);
            if (drawVisualAsset(canvas, ThorVisualAssetKey.forTown(townManagement.icon),
                    new RectF(left, banner.top, left + w * .17f, banner.bottom)))
                banner.left += w * .19f;
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setColor(TEXT);
            drawEllipsizedText(canvas, title, banner.centerX(), top + .062f * h, banner.width(), .049f * h);
            paint.setFakeBoldText(false);
            paint.setColor(GOLD);
            String owner = getContext().getString(townManagement.complete()
                    ? R.string.thor_town_owned_by_you : R.string.thor_town_not_owned_by_you);
            drawFittedText(canvas, status + " · " + owner, banner.centerX(), top + .116f * h, banner.width(), .032f * h);
            drawFittedText(canvas, getContext().getString(R.string.thor_town_income_value, detailLines[0])
                    + " · " + townBuildingsValue(detailLines[1]), frame.centerX(), top + .163f * h, .89f * w, .033f * h);
            paint.setColor(TEXT);
            if (townManagement.complete())
            {
                int[] amounts = townManagement.resources;
                drawFittedText(canvas, getContext().getString(R.string.thor_town_resources, amounts[0], amounts[1], amounts[2]),
                        frame.centerX(), top + .205f * h, .89f * w, .032f * h);
                drawFittedText(canvas, getContext().getString(R.string.thor_town_rare, amounts[3], amounts[4], amounts[5], amounts[6]),
                        frame.centerX(), top + .247f * h, .89f * w, .032f * h);
            }
            if (townManagementTab != 0) return;
            for (int side = 0; side < 2; ++side)
            {
                float x = left + side * w * .454f;
                float width = w * .436f;
                String label = getContext().getString(side == 0 ? R.string.thor_town_garrison_hero : R.string.thor_town_visiting_hero);
                drawFittedText(canvas, label + " · " + townHeroName(detailLines[3 - side]), x + width / 2,
                        top + .387f * h, width, .028f * h);
                if (!townManagement.complete()) continue;
                float cell = width / ThorTownManagement.ARMY_SIZE;
                for (int slot = 0; slot < ThorTownManagement.ARMY_SIZE; ++slot)
                {
                    int key = side * ThorTownManagement.ARMY_SIZE + slot;
                    if (townArmyCreatureId(key) < 0) continue;
                    float cx = x + (slot + .5f) * cell;
                    RectF icon = new RectF(cx - cell * .46f, top + h * .407f, cx + cell * .46f, top + h * .46f);
                    if (!drawVisualAsset(canvas, ThorVisualAssetKey.forCreature(townArmyCreatureId(key)), icon))
                        drawEllipsizedText(canvas, townArmyName(key), cx, icon.centerY(), icon.width(), .023f * h);
                    drawFittedText(canvas, Integer.toString(townArmyCount(key)), cx, top + h * .476f, icon.width(), .022f * h);
                }
            }
        }

        private String townBuildingsValue(final String value)
        {
            final String[] parts = value == null ? new String[0] : value.split(":", -1);
            if (parts.length != 3)
                return value == null ? "" : value;
            try
            {
                return getContext().getString(R.string.thor_town_hall_buildings_value,
                        Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
            }
            catch (final NumberFormatException ignored)
            {
                return "";
            }
        }

        private void drawTownServices(final Canvas canvas, final RectF frame)
        {
            final int[] labels = {R.string.thor_town_service_hall, R.string.thor_town_service_recruit,
                    R.string.thor_town_service_tavern, R.string.thor_town_service_mage_guild,
                    R.string.thor_town_service_marketplace, R.string.thor_service_blacksmith,
                    R.string.thor_town_service_shipyard};
            for (int service = 0; service < ThorTownServices.SERVICE_COUNT; ++service)
            {
                final float[] box = ThorTownServices.bounds(service, frame.width(), frame.height());
                skin.button(canvas, new RectF(frame.left + box[0], frame.top + box[1],
                                frame.left + box[2], frame.top + box[3]),
                        getContext().getString(labels[service]), townServiceEnabled(service), false,
                        ThorVisualAssetKey.forService(townManagement.faction, service), false);
            }
        }

        private boolean townServiceEnabled(final int service)
        {
            if (!isActionEnabled(ThorActionIds.TOWN_OPEN_SERVICE))
                return false;
            for (int row = 0; row < browser.rowCount(); ++row)
                if (browser.targets[row] == service)
                    return browser.enabled(row);
            return false;
        }

        private int townServiceAt(final float x, final float y)
        {
            final RectF frame = adventureFrame();
            return ThorTownServices.serviceAt(x - frame.left, y - frame.top, frame.width(), frame.height());
        }

        private boolean handleTownServiceTouch(final MotionEvent event)
        {
            final int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN)
            {
                final int service = townServiceAt(event.getX(), event.getY());
                townServices.begin(service, revision, presentationSessionId, event.getPointerId(0),
                        townServiceEnabled(service));
                return true;
            }
            if (!townServices.isActive())
                return true;
            if (event.getPointerCount() != 1 || event.getPointerId(0) != townServices.pointerId()
                    || townServiceAt(event.getX(), event.getY()) != townServices.service()
                    || action == MotionEvent.ACTION_CANCEL)
            {
                townServices.cancel();
                return true;
            }
            if (action == MotionEvent.ACTION_UP)
            {
                final int service = townServices.service();
                final long submittedRevision = townServices.revision();
                if (townServices.finish(townServiceAt(event.getX(), event.getY()), revision,
                        presentationSessionId, event.getPointerId(0), event.getPointerCount(),
                        townServiceEnabled(service),
                        sessionValidity != null && sessionValidity.isCurrent(presentationSessionId)))
                {
                    performClick();
                    NativeMethods.submitThorAction(submittedRevision, ThorActionIds.TOWN_OPEN_SERVICE, service);
                }
            }
            return true;
        }

        private boolean handleTownManagementTouch(final MotionEvent event)
        {
            final int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN)
            {
                townManagementTouchSequence = true;
                townManagementTouchCancelled = false;
                townManagementTouchRevision = revision;
                townManagementPointerId = event.getPointerId(0);
                townManagementPressedTab = townManagementTabAt(event.getX(), event.getY());
                townManagementPressedArmyKey = townManagementTab == 1
                        ? townManagementAt(event.getX(), event.getY()) : -1;
                return true;
            }
            if (!townManagementTouchSequence)
                return true;
            if (event.getPointerCount() != 1 || event.getPointerId(0) != townManagementPointerId
                    || action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP
                    || action == MotionEvent.ACTION_CANCEL || revision != townManagementTouchRevision
                    || sessionValidity == null || !sessionValidity.isCurrent(presentationSessionId))
            {
                townManagementTouchCancelled = true;
                cancelTownManagementTouch();
                return true;
            }
            if (action == MotionEvent.ACTION_UP)
            {
                final int tab = townManagementPressedTab;
                final int key = townManagementPressedArmyKey;
                final boolean acceptedSession = !townManagementTouchCancelled;
                cancelTownManagementTouch();
                if (!acceptedSession)
                    return true;
                if (tab >= 0 && tab == townManagementTabAt(event.getX(), event.getY()))
                {
                    townManagementTab = tab;
                    selectedTownArmyKey = -1;
                    invalidate();
                    performClick();
                }
                else if (townManagementTab == 1 && key >= 0 && key == townManagementAt(event.getX(), event.getY()))
                    finishTownArmyTouch(key);
            }
            return true;
        }

        private void cancelTownManagementTouch()
        {
            townManagementTouchSequence = false;
            townManagementTouchCancelled = false;
            townManagementPointerId = -1;
            townManagementTouchRevision = 0L;
            townManagementPressedTab = -1;
            townManagementPressedArmyKey = -1;
        }

        private void finishTownArmyTouch(final int key)
        {
            if (!townManagement.complete() || !townManagement.locallyControllable
                    || townManagement.visitingHeroId < 0 || !isActionEnabled(ThorActionIds.TOWN_WINDOW_TRANSFER_STACK))
                return;
            if (selectedTownArmyKey < 0)
            {
                if (townArmyCreatureId(key) >= 0)
                {
                    selectedTownArmyKey = key;
                    invalidate();
                }
                return;
            }
            if (key == selectedTownArmyKey)
            {
                selectedTownArmyKey = -1;
                invalidate();
                return;
            }
            final int sourceSide = selectedTownArmyKey / ThorTownManagement.ARMY_SIZE;
            final int sourceSlot = selectedTownArmyKey % ThorTownManagement.ARMY_SIZE;
            final int destinationSlot = key % ThorTownManagement.ARMY_SIZE;
            final int target = ThorTownArmyPair.encode(sourceSide == 1, sourceSlot,
                    key / ThorTownManagement.ARMY_SIZE == 1, destinationSlot);
            selectedTownArmyKey = -1;
            if (target >= 0)
                NativeMethods.submitThorAction(revision, ThorActionIds.TOWN_WINDOW_TRANSFER_STACK, target);
        }

        private String townHeroName(final String heroName)
        {
            return heroName.isEmpty() ? getContext().getString(R.string.thor_town_none) : heroName;
        }

        private void drawWindowNavigation(final Canvas canvas, final RectF frame,
                                          final float bevel, final float density)
        {
            final int[] labels = {R.string.thor_previous, R.string.thor_next, R.string.thor_lobby_back};
            for (int control = ThorWindowNavigation.PREVIOUS; control <= ThorWindowNavigation.CLOSE; ++control)
            {
                final float[] box = ThorWindowNavigation.bounds(control, frame.width(), frame.height());
                final RectF bounds = new RectF(frame.left + box[0], frame.top + box[1],
                        frame.left + box[2], frame.top + box[3]);
                final boolean enabled = isActionEnabled(ThorWindowNavigation.actionFor(control));
                if (ThorContextIds.TOWN_WINDOW.equals(contextId))
                {
                    skin.button(canvas, bounds, getContext().getString(labels[control]), enabled, false, 0, false);
                    continue;
                }
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(enabled ? STONE_DARK : Color.rgb(76, 74, 67));
                canvas.drawRoundRect(bounds, bevel, bevel, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(2f, bevel * 0.4f));
                paint.setColor(enabled ? GOLD : PARCHMENT_DARK);
                canvas.drawRoundRect(bounds, bevel, bevel, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setFakeBoldText(enabled);
                paint.setColor(enabled ? TEXT : MUTED_TEXT);
                drawFittedText(canvas, getContext().getString(labels[control]), bounds.centerX(),
                        bounds.centerY(), bounds.width() * 0.88f,
                        Math.min(30f * density, bounds.height() * 0.36f));
            }
            paint.setFakeBoldText(false);
        }

        private int windowNavigationControlAt(final float x, final float y)
        {
            final RectF frame = adventureFrame();
            return ThorWindowNavigation.controlAt(x - frame.left, y - frame.top,
                    frame.width(), frame.height());
        }

        private boolean handleWindowNavigationTouch(final MotionEvent event)
        {
            final int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN)
            {
                final int control = windowNavigationControlAt(event.getX(), event.getY());
                windowNavigation.begin(contextId, control, revision, presentationSessionId,
                        event.getPointerId(0), isActionEnabled(ThorWindowNavigation.actionFor(control)));
                return true;
            }
            if (!windowNavigation.isActive())
                return true;
            if (event.getPointerCount() != 1 || event.getPointerId(0) != windowNavigation.pointerId()
                    || (ThorContextIds.TOWN_WINDOW.equals(contextId)
                        && windowNavigationControlAt(event.getX(), event.getY()) != windowNavigation.control())
                    || action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP
                    || action == MotionEvent.ACTION_CANCEL)
            {
                windowNavigation.cancel();
                return true;
            }
            if (action == MotionEvent.ACTION_UP)
            {
                final int control = windowNavigation.control();
                final long submittedRevision = windowNavigation.revision();
                if (windowNavigation.finish(contextId, windowNavigationControlAt(event.getX(), event.getY()),
                        revision, presentationSessionId, event.getPointerId(0), event.getPointerCount(),
                        isActionEnabled(ThorWindowNavigation.actionFor(control)),
                        sessionValidity != null && sessionValidity.isCurrent(presentationSessionId)))
                {
                    performClick();
                    NativeMethods.submitThorAction(submittedRevision,
                            ThorWindowNavigation.actionFor(control), ThorActionIds.NO_TARGET);
                }
            }
            return true;
        }

        private String battleValue(final int index)
        {
            return detailLines[index].isEmpty() ? getContext().getString(R.string.thor_battle_not_available)
                    : detailLines[index];
        }

        private RectF tabBounds(final int index, final RectF frame, final float dividerY, final float bevel)
        {
            final float left = frame.left + bevel * 3f;
            final float gap = Math.max(bevel, 8f);
            final float width = (frame.width() - bevel * 6f - gap * 3f) / 4f;
            final float top = dividerY + bevel * 2f;
            return new RectF(left + index * (width + gap), top,
                    left + index * (width + gap) + width,
                    dividerY + (frame.bottom - dividerY) * ThorAdventureLayout.TAB_END);
        }

        private int tabAt(final float x, final float y)
        {
            final RectF frame = adventureFrame();
            final float bevel = adventureBevel();
            final float dividerY = frame.top + frame.height() * ThorAdventureLayout.DIVIDER;
            for (int index = 0; index < 4; ++index)
                if (tabBounds(index, frame, dividerY, bevel).contains(x, y))
                    return index;
            return -1;
        }

        private ThorPresentationLayout presentationLayout()
        {
            return new ThorPresentationLayout(getWidth(), getHeight(), getResources().getDisplayMetrics().density);
        }

        private RectF adventureFrame()
        {
            return ThorDeckDrawing.frame(presentationLayout());
        }

        private float adventureBevel()
        {
            return presentationLayout().bevel;
        }

        private void drawAdventureTabs(final Canvas canvas, final RectF frame, final float dividerY,
                                       final float bevel, final float density)
        {
            final int[] labels = {R.string.thor_tab_actions, R.string.thor_tab_heroes, R.string.thor_tab_towns, R.string.thor_tab_map};
            for (int index = 0; index < labels.length; ++index)
            {
                final RectF tab = tabBounds(index, frame, dividerY, bevel);
                skin.button(canvas, tab, getContext().getString(labels[index]), true, index == adventureTab, 0, false);
            }
            paint.setFakeBoldText(false);
        }

        private boolean dashboardEnabled(int control)
        {
            return ThorAdventureDashboard.enabled(control, heroes, enabledActionMask,
                    adventureCommands.allows(ThorExtendedCommands.ADVENTURE_SPELLBOOK));
        }

        private RectF dashboardBounds(RectF frame, int control, boolean route)
        {
            float[] b = ThorAdventureDashboard.bounds(control, route);
            return new RectF(frame.left + frame.width() * b[0], frame.top + frame.height() * b[1],
                    frame.left + frame.width() * b[2], frame.top + frame.height() * b[3]);
        }

        private String dashboardLabel(int control)
        {
            switch (control)
            {
                case ThorAdventureDashboard.NEXT: return getContext().getString(R.string.thor_action_next_hero);
                case ThorAdventureDashboard.SLEEP:
                    return getContext().getString(isActionActive(ThorActionIds.TOGGLE_HERO_SLEEP)
                            ? R.string.thor_action_wake_hero : R.string.thor_action_sleep_hero);
                case ThorAdventureDashboard.SPELLS: return getContext().getString(R.string.thor_spellbook_title);
                case ThorAdventureDashboard.TOWNS: return getContext().getString(R.string.thor_tab_towns);
                case ThorAdventureDashboard.END: return getContext().getString(R.string.thor_action_end_turn);
                default: return "";
            }
        }

        private String dashboardDescription()
        {
            StringBuilder description = new StringBuilder(status);
            for (int i = 0; i < heroes.ids.length; ++i)
            {
                description.append(". ").append(heroes.names[i]).append(" ").append(dashboardStats(i));
                if ((heroes.flags[i] & 2) != 0)
                    description.append(" ").append(getContext().getString(R.string.thor_hero_sleeping));
            }
            for (int control = ThorAdventureDashboard.NEXT; control <= ThorAdventureDashboard.END; ++control)
                if (dashboardEnabled(control))
                    description.append(". ").append(dashboardLabel(control));
            return description.toString();
        }

        private String dashboardStats(int i)
        {
            return getContext().getString(R.string.thor_dashboard_status, heroes.movement[i], heroes.maximum[i],
                    heroes.mana[2 * i], heroes.mana[2 * i + 1]);
        }

        private void drawDashboard(Canvas canvas, RectF frame, float density)
        {
            boolean route = mapRouteControls().length > 0;
            int pressed = mapGesture.active() && !mapGesture.moved() ? mapGesture.control() : -1;
            float left = frame.left + frame.width() * .035f;
            float right = mapFirstToggleBounds().left - adventureBevel();
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(TEXT);
            paint.setFakeBoldText(true);
            int selected = -1;
            for (int i = 0; i < heroes.ids.length; ++i)
                if ((heroes.flags[i] & 1) != 0)
                    selected = i;
            drawEllipsizedText(canvas, selected < 0 ? status : heroes.names[selected], (left + right) / 2,
                    frame.top + frame.height() * (selected < 0 ? .067f : .042f),
                    right - left, Math.min(24f * density, frame.height() * .041f));
            paint.setFakeBoldText(false);
            if (selected >= 0)
                drawFittedText(canvas, dashboardStats(selected), (left + right) / 2, frame.top + frame.height() * .09f,
                        right - left, Math.min(20f * density, frame.height() * .034f));
            if (heroes.ids.length == 0)
            {
                paint.setColor(BACKGROUND);
                drawFittedText(canvas, getContext().getString(R.string.thor_no_heroes),
                        frame.left + frame.width() * .15f, frame.centerY(), frame.width() * .22f, 19f * density);
            }
            for (int i = 0; i < heroes.ids.length; ++i)
            {
                int control = ThorAdventureDashboard.HERO + i;
                RectF card = dashboardBounds(frame, control, route);
                ThorAdventureHeroCard.draw(canvas, paint, card, heroes, i, dashboardEnabled(control),
                        pressed == control, this::drawVisualAsset);
            }
            for (int control = ThorAdventureDashboard.NEXT; control <= ThorAdventureDashboard.END; ++control)
            {
                int icon = control == ThorAdventureDashboard.SLEEP && isActionActive(ThorActionIds.TOGGLE_HERO_SLEEP)
                        ? 6 : control - ThorAdventureDashboard.NEXT + 1;
                skin.button(canvas, dashboardBounds(frame, control, route), dashboardLabel(control),
                        dashboardEnabled(control), pressed == control, ThorVisualAssetKey.forInterface(icon), true);
            }
        }

        private boolean isMapFirst()
        {
            return mapFirst && !dashboardTowns && ThorContextIds.ADVENTURE_MAP.equals(contextId);
        }

        private RectF mapModeBounds()
        {
            RectF bounds = mapFirstToggleBounds();
            if (isMapFirst()) bounds.left = bounds.centerX() + adventureBevel() * .5f;
            return bounds;
        }

        private RectF mapFirstToggleBounds()
        {
            final RectF frame = adventureFrame();
            final RectF bounds = headerButtonBounds();
            bounds.top = frame.top + frame.height() * (isMapFirst() ? 0.009f : 0.113f);
            bounds.bottom = bounds.top + frame.height() * 0.106f;
            return bounds;
        }

        private void drawMapHeaderStatus(final Canvas canvas, final RectF frame, final float density,
                                         final float baseline)
        {
            final float left = frame.left + adventureBevel() * 3f;
            final float right = mapFirstToggleBounds().left - adventureBevel();
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(TEXT);
            drawFittedText(canvas, status, (left + right) * 0.5f, frame.top + frame.height() * baseline,
                    Math.max(0f, right - left), Math.min(28f * density, frame.height() * 0.047f));
        }

        private int[] mapToolbar()
        {
            return adventureMap.levels == 2
                    ? new int[]{ThorMapControls.ZOOM, ThorMapControls.NAVIGATE, ThorMapControls.PAN,
                            ThorMapControls.PLAN, ThorMapControls.FILTER, 6 - adventureMap.level}
                    : new int[]{ThorMapControls.ZOOM, ThorMapControls.NAVIGATE, ThorMapControls.PAN,
                            ThorMapControls.PLAN, ThorMapControls.FILTER};
        }

        private int[] mapRouteControls()
        {
            return java.util.stream.IntStream.rangeClosed(ThorMapControls.CONFIRM, ThorMapControls.CONTINUE)
                    .filter(this::mapControlEnabled).toArray();
        }

        private RectF mapControlBounds(final int column, final int columns, final boolean route)
        {
            final RectF frame = adventureFrame();
            final float[] box = ThorMapControls.bounds(column, columns, route, isMapFirst(), frame.width(), frame.height());
            return new RectF(frame.left + box[0], frame.top + box[1], frame.left + box[2], frame.top + box[3]);
        }

        private ThorMapTransform mapTransform()
        {
            final RectF frame = adventureFrame();
            return new ThorMapTransform(adventureMap.width, adventureMap.height,
                    frame.left + frame.width() * (isMapFirst() ? ThorAdventureDashboard.MAP_LEFT : .035f),
                    frame.top + frame.height() * ThorMapControls.mapTop(isMapFirst()),
                    frame.left + frame.width() * (isMapFirst() ? ThorAdventureDashboard.MAP_RIGHT : .965f),
                    frame.top + frame.height() * (mapRouteControls().length == 0
                            ? ThorMapControls.MAP_BOTTOM : ThorMapControls.MAP_BOTTOM_WITH_ACTIONS),
                    mapViewState.zoom, mapViewState.centerX, mapViewState.centerY);
        }

        private int mapControlAt(final float x, final float y)
        {
            if (mapModeBounds().contains(x, y))
                return ThorMapControls.TOGGLE_MAP_FIRST;
            if (isMapFirst())
            {
                RectF frame = adventureFrame();
                boolean route = mapRouteControls().length > 0;
                for (int control = ThorAdventureDashboard.HERO; control <= ThorAdventureDashboard.END; ++control)
                    if (dashboardEnabled(control) && dashboardBounds(frame, control, route).contains(x, y))
                        return control;
            }
            final int tab = isMapFirst() ? -1 : tabAt(x, y);
            if (tab >= 0)
                return 10 + tab;
            if (adventureMapBitmap == null)
                return -1;
            final int toolbarControl = mapControlAt(x, y, mapToolbar(), false);
            return toolbarControl >= 0 ? toolbarControl : mapControlAt(x, y, mapRouteControls(), true);
        }

        private int mapControlAt(final float x, final float y, final int[] controls, final boolean route)
        {
            for (int column = 0; column < controls.length; ++column)
                if (mapControlEnabled(controls[column])
                        && mapControlBounds(column, controls.length, route).contains(x, y))
                    return controls[column];
            return -1;
        }

        private boolean mapControlEnabled(final int control)
        {
            if (!adventureMap.valid())
                return false;
            if (control >= ThorMapControls.CONFIRM && control <= ThorMapControls.CONTINUE)
                return ThorMapControls.routeAction(control, adventureMap, adventureRoute, enabledActionMask) != ThorActionIds.NONE;
            if (control == 8 || control == 3 || control == 7 || control < 3) return true;
            if (control == 4) return mapViewState.zoom > 1;
            return adventureMap.levels == 2 && adventureMap.level != control - 5
                    && isActionEnabled(ThorActionIds.ADVENTURE_SET_MAP_LEVEL);
        }

        private void drawAdventureMap(final Canvas canvas, final float density)
        {
            final RectF frame = adventureFrame();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(TEXT);
            paint.setTextAlign(Paint.Align.CENTER);
            if (!adventureMap.valid() || adventureMapBitmap == null)
            {
                drawFittedText(canvas, getContext().getString(R.string.thor_map_unavailable), frame.centerX(),
                        frame.centerY(), frame.width() * (isMapFirst() ? .45f : .8f), 24f * density);
                return;
            }
            drawMapControls(canvas, density, mapToolbar(), false);
            drawMapControls(canvas, density, mapRouteControls(), true);
            drawMapTerrain(canvas, frame, density);
        }

        private void drawMapControls(final Canvas canvas, final float density, final int[] controls,
                                     final boolean route)
        {
            for (int column = 0; column < controls.length; ++column)
            {
                final int control = controls[column];
                final RectF box = mapControlBounds(column, controls.length, route);
                final boolean selected = control == ThorMapControls.NAVIGATE && !mapViewState.pan && !mapViewState.plan
                        || control == ThorMapControls.PAN && mapViewState.pan
                        || control == ThorMapControls.PLAN && mapViewState.plan;
                skin.button(canvas, box, mapControlLabel(control), mapControlEnabled(control) || selected,
                        selected, control == ThorMapControls.CONTINUE ? ThorVisualAssetKey.forInterface(7) : 0, false);
            }
            paint.setFakeBoldText(false);
        }

        private String mapControlLabel(final int control)
        {
            if (control == ThorMapControls.ZOOM)
                return getContext().getString(R.string.thor_map_zoom_format, getContext().getString(
                        ThorMapControls.label(mapViewState.zoom == 4 ? 2 : mapViewState.zoom == 2 ? 1 : 0)));
            if (control != ThorMapControls.FILTER)
                return getContext().getString(ThorMapControls.label(control));
            final int[] filterLabels = {R.string.thor_map_filter_all, R.string.thor_map_filter_resources,
                    R.string.thor_map_filter_mines, R.string.thor_map_filter_dwellings,
                    R.string.thor_map_filter_travel, R.string.thor_map_filter_sites};
            return getContext().getString(filterLabels[mapViewState.categoryFilter]);
        }

        private void drawMapTerrain(final Canvas canvas, final RectF frame, final float density)
        {
            final ThorMapTransform transform = mapTransform();
            canvas.save();
            canvas.clipRect(transform.left, transform.top, transform.right, transform.bottom);
            paint.setColor(Color.BLACK);
            canvas.drawRect(transform.left, transform.top, transform.right, transform.bottom, paint);
            // No decode during drawing. Nearest-neighbour preserves authored tile colors.
            canvas.drawBitmap(adventureMapBitmap, null, new RectF(transform.screenX(0), transform.screenY(0),
                    transform.screenX(adventureMap.width), transform.screenY(adventureMap.height)), null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(2f, density));
            paint.setColor(Color.WHITE);
            canvas.drawRect(transform.screenX(adventureMap.viewportX), transform.screenY(adventureMap.viewportY),
                    transform.screenX(adventureMap.viewportX + adventureMap.viewportWidth),
                    transform.screenY(adventureMap.viewportY + adventureMap.viewportHeight), paint);
            final float radius = Math.max(5f, 5f * density);
            final ThorMapInspection clusters = inspection(transform, density);
            for (int i = 0; i < clusters.size; ++i)
            {
                paint.setStyle(Paint.Style.FILL);
                switch (clusters.category[i])
                {
                    case 1: paint.setColor(Color.rgb(112, 220, 100)); break;
                    case 2: paint.setColor(Color.rgb(215, 161, 94)); break;
                    case 3: paint.setColor(Color.rgb(232, 131, 190)); break;
                    case 4: paint.setColor(Color.rgb(168, 141, 239)); break;
                    default: paint.setColor(Color.rgb(245, 227, 139)); break;
                }
                if (clusters.count[i] > 1) paint.setColor(Color.LTGRAY);
                canvas.drawCircle(clusters.x[i], clusters.y[i], radius * 1.4f, paint);
                if (clusters.count[i] > 1)
                {
                    paint.setColor(Color.BLACK);
                    drawFittedText(canvas, String.valueOf(clusters.count[i]), clusters.x[i], clusters.y[i],
                            radius * 2.5f, radius * 1.8f);
                }
            }
            drawAdventureRoute(canvas, transform, density);
            for (int i = 0; i < adventureMap.markers.length; i += ThorAdventureMap.MARKER_FIELDS)
            {
                if (adventureMap.markers[i + 4] != adventureMap.level)
                    continue;
                final float x = transform.screenX(adventureMap.markers[i + 2] + 0.5f);
                final float y = transform.screenY(adventureMap.markers[i + 3] + 0.5f);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(adventureMap.markers[i] == ThorActionIds.SELECT_HERO
                        ? Color.rgb(76, 210, 240) : Color.rgb(244, 192, 62));
                if (adventureMap.markers[i] == ThorActionIds.SELECT_HERO)
                    canvas.drawCircle(x, y, radius, paint);
                else
                    canvas.drawRect(x - radius, y - radius, x + radius, y + radius, paint);
                if (adventureMap.markers[i + 5] == 1)
                {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setColor(Color.WHITE);
                    canvas.drawCircle(x, y, radius * 1.5f, paint);
                }
            }
            canvas.restore();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(TEXT);
            final String info = inspectedCluster >= 0 && inspectedCluster < clusters.size
                    ? (clusters.count[inspectedCluster] == 1
                        ? adventureMap.objectLabels[clusters.row[inspectedCluster]]
                        : getContext().getString(R.string.thor_map_cluster_info, clusters.count[inspectedCluster]))
                    : mapViewState.plan || (adventureRoute.fits(adventureMap) && adventureRoute.value(1) > 1)
                        ? routeStatusText() : getContext().getString(adventureMap.objectsLimited
                            ? R.string.thor_map_inspection_limited : R.string.thor_map_inspection_hint);
            paint.setColor(isMapFirst() ? TEXT : BACKGROUND);
            drawEllipsizedText(canvas, info, frame.centerX(), frame.top + frame.height() * 0.962f,
                    frame.width() * 0.93f, Math.min(17f * density, frame.height() * .028f));
        }

        private String routeStatusText()
        {
            if (!adventureRoute.fits(adventureMap)) return getContext().getString(R.string.thor_route_no_hero);
            final int[] labels = {R.string.thor_route_no_hero, R.string.thor_route_idle,
                    R.string.thor_route_preview, R.string.thor_route_unreachable, R.string.thor_route_committed,
                    R.string.thor_route_moving, R.string.thor_route_stopping, R.string.thor_route_next_turn,
                    R.string.thor_route_paused, R.string.thor_route_finished, R.string.thor_route_interrupted,
                    R.string.thor_route_changed};
            return getContext().getString(labels[adventureRoute.value(1)])
                    + (adventureRoute.allows(ThorAdventureRoute.TRUNCATED)
                        ? getContext().getString(R.string.thor_route_truncated) : "");
        }

        private String routePositionText()
        {
            if (!adventureRoute.fits(adventureMap) || adventureRoute.value(0) < 0) return "";
            final String currentLevel = getContext().getString(adventureRoute.value(8) == 1
                    ? R.string.thor_map_underground : R.string.thor_map_surface);
            return getContext().getString(R.string.thor_route_movement, adventureRoute.value(6), adventureRoute.value(7),
                    currentLevel, adventureRoute.value(12), adventureRoute.value(13));
        }

        private String routeDestinationText()
        {
            if (!adventureRoute.fits(adventureMap) || adventureRoute.value(9) < 0) return "";
            final String destinationLevel = getContext().getString(adventureRoute.value(11) == 1
                    ? R.string.thor_map_underground : R.string.thor_map_surface);
            return getContext().getString(R.string.thor_route_destination,
                    adventureRoute.value(9), adventureRoute.value(10), destinationLevel)
                    + (adventureRoute.value(14) >= 0
                        ? " • " + getContext().getString(R.string.thor_route_arrival,
                            adventureRoute.value(14), adventureRoute.value(15)) : "");
        }

        private String routeMetadataText()
        {
            return routePositionText() + " • " + routeDestinationText();
        }

        private void drawAdventureRoute(final Canvas canvas, final ThorMapTransform transform, final float density)
        {
            if (!adventureRoute.fits(adventureMap)) return;
            final boolean preview = adventureRoute.preview();
            final float radius = Math.max(4f, 3f * density);
            for (int i = 0; i < adventureRoute.size(); ++i)
            {
                if (adventureRoute.node(i, 2) != adventureMap.level) continue;
                final float x = transform.screenX(adventureRoute.node(i, 0) + 0.5f);
                final float y = transform.screenY(adventureRoute.node(i, 1) + 0.5f);
                paint.setColor(adventureRoute.node(i, 3) > 0 ? Color.LTGRAY
                        : preview ? Color.CYAN : Color.rgb(100, 245, 100));
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(3f, 2f * density));
                if (adventureRoute.connects(i, adventureMap.level))
                {
                    if (preview) paint.setPathEffect(routePreviewEffect);
                    canvas.drawLine(transform.screenX(adventureRoute.node(i - 1, 0) + 0.5f),
                            transform.screenY(adventureRoute.node(i - 1, 1) + 0.5f), x, y, paint);
                    paint.setPathEffect(null);
                }
                // Every discontinuity is explicit, including portal and map-level endpoints.
                if (i == 0 || !adventureRoute.connects(i, adventureMap.level)
                        || i + 1 == adventureRoute.size() || !adventureRoute.connects(i + 1, adventureMap.level))
                    canvas.drawRect(x - radius, y - radius, x + radius, y + radius, paint);
                if (i > 0 && adventureRoute.node(i, 3) != adventureRoute.node(i - 1, 3))
                {
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(x, y, radius * 1.5f, paint);
                    paint.setColor(Color.BLACK);
                    drawFittedText(canvas, "+" + adventureRoute.node(i, 3), x, y, radius * 3f, radius * 2f);
                }
            }
            if (adventureRoute.value(9) >= 0 && adventureRoute.value(11) == adventureMap.level)
            {
                final float x = transform.screenX(adventureRoute.value(9) + 0.5f);
                final float y = transform.screenY(adventureRoute.value(10) + 0.5f);
                paint.setColor(preview ? Color.CYAN : Color.rgb(100, 245, 100));
                paint.setStyle(Paint.Style.STROKE);
                canvas.drawCircle(x, y, radius * 2f, paint);
                canvas.drawLine(x - radius * 3f, y, x + radius * 3f, y, paint);
                canvas.drawLine(x, y - radius * 3f, x, y + radius * 3f, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setPathEffect(null);
        }

        private ThorMapInspection inspection(final ThorMapTransform transform, final float density)
        {
            if (mapInspection == null || inspectionTransform == null
                    || transform.scale != inspectionTransform.scale
                    || transform.originX != inspectionTransform.originX || transform.originY != inspectionTransform.originY
                    || transform.left != inspectionTransform.left || transform.top != inspectionTransform.top
                    || transform.right != inspectionTransform.right || transform.bottom != inspectionTransform.bottom)
            {
                mapInspection = new ThorMapInspection(adventureMap, transform, Math.max(8f, 8f * density), mapViewState.categoryFilter);
                inspectionTransform = transform;
                inspectedCluster = -1;
            }
            return mapInspection;
        }

        private boolean handleAdventureMapTouch(final MotionEvent event)
        {
            final int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN)
            {
                inspectedCluster = -1;
                int control = mapControlAt(event.getX(), event.getY());
                if (control < 0 && adventureMapBitmap == null)
                {
                    mapGesture.cancel();
                    return true;
                }
                mapGesture.begin(revision, presentationSessionId, event.getPointerId(0), adventureMap.level,
                        mapViewState.modeKey(), control, event.getX(), event.getY(),
                        mapTransform());
                if (isMapFirst()) invalidate();
                return true;
            }
            if (!mapGesture.matches(revision, presentationSessionId, event.getPointerId(0), event.getPointerCount(),
                    adventureMap.level, mapViewState.modeKey(), sessionValidity != null
                            && sessionValidity.isCurrent(presentationSessionId))
                    || action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP
                    || action == MotionEvent.ACTION_CANCEL)
            {
                mapGesture.cancel();
                inspectedCluster = -1;
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE)
            {
                mapGesture.move(event.getX(), event.getY(), touchSlop);
                if (isMapFirst() && mapGesture.control() >= 0 && mapGesture.moved()) invalidate();
                if (mapGesture.active() && mapGesture.moved() && mapGesture.control() < 0 && mapViewState.pan)
                {
                    mapViewState.panFrom(mapGesture.transform, event.getX() - mapGesture.downX,
                            event.getY() - mapGesture.downY);
                    invalidate();
                }
                return true;
            }
            if (action != MotionEvent.ACTION_UP)
                return true;
            mapGesture.move(event.getX(), event.getY(), touchSlop);
            if (mapGesture.active() && mapGesture.moved() && mapGesture.control() < 0 && mapViewState.pan)
                mapViewState.panFrom(mapGesture.transform, event.getX() - mapGesture.downX,
                        event.getY() - mapGesture.downY);
            if (mapGesture.inspect(revision, presentationSessionId, event.getPointerId(0), event.getPointerCount(),
                    adventureMap.level, mapViewState.modeKey(), sessionValidity != null
                        && sessionValidity.isCurrent(presentationSessionId), event.getX(), event.getY(), touchSlop,
                    event.getEventTime() - event.getDownTime()))
            {
                final float density = getResources().getDisplayMetrics().density;
                final ThorMapInspection clusters = inspection(mapTransform(), density);
                inspectedCluster = clusters.at(event.getX(), event.getY(), Math.max(14f, 14f * density));
                setContentDescription(inspectedCluster >= 0 && clusters.count[inspectedCluster] == 1
                        ? adventureMap.objectLabels[clusters.row[inspectedCluster]] : commandDeckDescription());
                performClick();
                invalidate();
                return true;
            }
            final ThorMapGesture.Release release = mapGesture.release(revision, presentationSessionId,
                    event.getPointerId(0), event.getPointerCount(), adventureMap.level, mapViewState.modeKey(),
                    sessionValidity != null && sessionValidity.isCurrent(presentationSessionId),
                    event.getX(), event.getY(), mapControlAt(event.getX(), event.getY()), adventureMap,
                    mapViewState.pan, mapViewState.plan, adventureRoute, enabledActionMask,
                    Math.max(10f, 10f * getResources().getDisplayMetrics().density), touchSlop,
                    event.getEventTime() - event.getDownTime());
            if (isMapFirst() && dashboardEnabled(release.localControl))
            {
                if (release.localControl == ThorAdventureDashboard.TOWNS)
                {
                    dashboardTowns = true;
                    adventureTab = 2;
                }
                else if (release.localControl == ThorAdventureDashboard.SPELLS)
                    NativeMethods.submitThorCommand(revision, ThorExtendedCommands.ADVENTURE_SPELLBOOK);
                else
                {
                    ThorMapGesture.Release request = ThorAdventureDashboard.request(release.localControl, heroes, enabledActionMask);
                    if (request.action != ThorActionIds.NONE)
                        NativeMethods.submitThorAction(revision, request.action, request.target);
                }
            }
            else if (release.localControl >= 10 && release.localControl <= 13)
                adventureTab = release.localControl - 10;
            else if (release.localControl == ThorMapControls.TOGGLE_MAP_FIRST)
            {
                mapFirst = !mapFirst;
                if (mapFirst && mapViewState.zoom == 1) mapViewState.setZoom(4);
                adventureTab = 3;
                deckPreferences.edit().putBoolean(MAP_FIRST_PREFERENCE, mapFirst)
                        .putInt(MAP_ZOOM_PREFERENCE, mapViewState.zoom).apply();
            }
            else if (release.localControl == ThorMapControls.ZOOM)
            {
                mapViewState.setZoom(mapViewState.zoom == 4 ? 1 : mapViewState.zoom * 2);
                deckPreferences.edit().putInt(MAP_ZOOM_PREFERENCE, mapViewState.zoom).apply();
            }
            else if (release.localControl == 3 || release.localControl == 4 || release.localControl == 8)
            {
                mapViewState.pan = release.localControl == 4;
                mapViewState.plan = release.localControl == 8;
            }
            else if (release.localControl == 7)
            {
                mapViewState.categoryFilter = (mapViewState.categoryFilter + 1) % 6;
                mapInspection = null;
                inspectedCluster = -1;
            }
            if (release.action != ThorActionIds.NONE)
                NativeMethods.submitThorAction(revision, release.action, release.target);
            if (release.localControl >= 0 || release.action != ThorActionIds.NONE)
                performClick();
            setContentDescription(commandDeckDescription());
            invalidate();
            return true;
        }

        private RectF heroBounds(final int index, final RectF frame, final float dividerY, final float bevel)
        {
            final float gap = Math.max(bevel, 8f);
            final float top = actionTop(frame, dividerY, bevel);
            final float left = frame.left + bevel * 3f;
            final float width = (frame.width() - bevel * 6f - gap) / ThorAdventureLayout.HERO_COLUMNS;
            final float height = (frame.bottom - bevel * 3f - top - gap * (ThorAdventureLayout.HERO_ROWS - 1))
                    / ThorAdventureLayout.HERO_ROWS;
            final int column = index % ThorAdventureLayout.HERO_COLUMNS;
            final int row = index / ThorAdventureLayout.HERO_COLUMNS;
            return new RectF(left + column * (width + gap), top + row * (height + gap),
                    left + column * (width + gap) + width, top + row * (height + gap) + height);
        }

        private int heroAt(final float x, final float y)
        {
            final RectF frame = adventureFrame();
            final float bevel = adventureBevel();
            final float dividerY = frame.top + frame.height() * ThorAdventureLayout.DIVIDER;
            for (int index = 0; index < heroes.ids.length; ++index)
                if (heroBounds(index, frame, dividerY, bevel).contains(x, y))
                    return index;
            return -1;
        }

        private void drawHeroes(final Canvas canvas, final RectF frame, final float dividerY,
                                final float bevel, final float density)
        {
            paint.setTextAlign(Paint.Align.CENTER);
            if (heroes.ids.length == 0)
            {
                paint.setColor(PARCHMENT_DARK);
                drawFittedText(canvas, getContext().getString(R.string.thor_no_heroes), frame.centerX(),
                        (dividerY + frame.bottom) * 0.55f, frame.width() * 0.8f, 30f * density);
            }
            for (int index = 0; index < heroes.ids.length; ++index)
            {
                final RectF row = heroBounds(index, frame, dividerY, bevel);
                final boolean selected = (heroes.flags[index] & 1) != 0;
                skin.panel(canvas, row, selected ? 0x557c4200 : 0x65120000);
                float pad = row.height() * .08f;
                RectF portrait = new RectF(row.left + pad, row.top + pad,
                        row.left + row.width() * .24f, row.bottom - pad);
                if (drawVisualAsset(canvas, heroes.portraits[index], portrait)) row.left = portrait.right;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(TEXT);
                paint.setFakeBoldText(selected);
                final boolean sleeping = (heroes.flags[index] & 2) != 0;
                final String name = (selected ? "● " : "") + heroes.names[index];
                drawEllipsizedText(canvas, name, row.centerX(), row.top + row.height() * (sleeping ? 0.22f : 0.31f),
                        row.width() * 0.87f, Math.min(27f * density, row.height() * 0.24f));
                paint.setFakeBoldText(false);
                drawFittedText(canvas, heroes.movement[index] + " / " + heroes.maximum[index], row.centerX(),
                        row.top + row.height() * (sleeping ? 0.53f : 0.71f), row.width() * 0.8f,
                        Math.min(23f * density, row.height() * 0.23f));
                if (sleeping)
                    drawFittedText(canvas, getContext().getString(R.string.thor_hero_sleeping), row.centerX(),
                            row.top + row.height() * 0.82f, row.width() * 0.8f,
                            Math.min(21f * density, row.height() * 0.19f));
            }
        }

        private int townPageCount()
        {
            return Math.max(1, (towns.ids.length + ThorAdventureLayout.TOWN_ROWS_PER_PAGE - 1)
                    / ThorAdventureLayout.TOWN_ROWS_PER_PAGE);
        }

        private void syncTownPageToSelection()
        {
            final int pages = townPageCount();
            townPage = Math.min(Math.max(0, townPage), pages - 1);
            for (int index = 0; index < towns.ids.length; ++index)
                if ((towns.flags[index] & 1) != 0)
                {
                    townPage = index / ThorAdventureLayout.TOWN_ROWS_PER_PAGE;
                    return;
                }
        }

        private RectF townMapBounds(RectF frame)
        {
            return new RectF(frame.left + frame.width() * .05f, frame.top + frame.height() * .03f,
                    frame.left + frame.width() * .4f, frame.top + frame.height() * .115f);
        }

        private RectF townEnterBounds(RectF row)
        {
            return new RectF(row.right - row.width() * .26f, row.top, row.right, row.bottom);
        }

        private int townControlAt(float x, float y)
        {
            if (!ThorContextIds.ADVENTURE_MAP.equals(contextId) || adventureTab != 2 || isMapFirst()) return -1;
            RectF frame = adventureFrame();
            int tab = dashboardTowns ? (townMapBounds(frame).contains(x, y) ? 3 : -1) : tabAt(x, y);
            if (tab >= 0) return ThorTownRoster.FIRST_TAB + tab;
            if (townPage > 0 && townPreviousBounds().contains(x, y)) return ThorTownRoster.PREVIOUS;
            if (townPage + 1 < townPageCount() && townNextBounds().contains(x, y)) return ThorTownRoster.NEXT;
            int row = townAt(x, y);
            if (row < 0) return -1;
            RectF bounds = townBounds(row % ThorAdventureLayout.TOWN_ROWS_PER_PAGE, frame,
                    frame.top + frame.height() * ThorAdventureLayout.DIVIDER, adventureBevel());
            return towns.controlAtRow(row, townEnterBounds(bounds).contains(x, y),
                    isActionEnabled(ThorActionIds.SELECT_TOWN), adventureCommands);
        }

        private boolean handleTownTap(MotionEvent event)
        {
            int action = event.getActionMasked();
            int control = townControlAt(event.getX(), event.getY());
            if (action == MotionEvent.ACTION_DOWN)
                townTap.begin(contextId, control, revision, presentationSessionId, event.getPointerId(0), control >= 0);
            else if (action == MotionEvent.ACTION_CANCEL || event.getPointerCount() != 1
                    || event.getPointerId(0) != townTap.pointerId() || control != townTap.control())
                townTap.cancel();
            else if (action == MotionEvent.ACTION_UP && townTap.finish(contextId, control, 1, event.getPointerId(0),
                    revision, presentationSessionId, control >= 0,
                    sessionValidity != null && sessionValidity.isCurrent(presentationSessionId)))
            {
                if (control >= ThorTownRoster.FIRST_TAB)
                {
                    adventureTab = control - ThorTownRoster.FIRST_TAB;
                    dashboardTowns = false;
                    mapGesture.cancel();
                    inspectedCluster = -1;
                }
                else if (control == ThorTownRoster.PREVIOUS) --townPage;
                else if (control == ThorTownRoster.NEXT) ++townPage;
                else if (control == ThorTownRoster.ENTER)
                {
                    int row = townAt(event.getX(), event.getY());
                    if (towns.canEnter(row, adventureCommands))
                        NativeMethods.submitThorCommand(revision, ThorExtendedCommands.ENTER_TOWN, towns.ids[row]);
                }
                else NativeMethods.submitThorAction(revision, ThorActionIds.SELECT_TOWN, towns.ids[control]);
                performClick();
                setContentDescription(commandDeckDescription());
                invalidate();
            }
            return true;
        }

        private RectF townBounds(final int pageRow, final RectF frame, final float dividerY, final float bevel)
        {
            final float gap = Math.max(bevel, 8f);
            final float top = dashboardTowns ? dividerY : actionTop(frame, dividerY, bevel);
            final float left = frame.left + bevel * 3f;
            final float width = frame.width() - bevel * 6f;
            final float navigationHeight = Math.max(34f * getResources().getDisplayMetrics().density,
                    (frame.bottom - top) * 0.11f);
            final float available = frame.bottom - bevel * 3f - top;
            final float height = ThorAdventureLayout.townRowHeight(towns.ids.length, available, gap,
                    navigationHeight, frame.height());
            final float offset = towns.ids.length <= ThorAdventureLayout.TOWN_ROWS_PER_PAGE
                    ? Math.max(0f, (available + gap - towns.ids.length * (height + gap)) / 2f) : 0f;
            final float rowTop = top + offset + pageRow * (height + gap);
            return new RectF(left, rowTop, left + width, rowTop + height);
        }

        private RectF townPreviousBounds()
        {
            final RectF frame = adventureFrame();
            final float bevel = adventureBevel();
            final float dividerY = frame.top + frame.height() * ThorAdventureLayout.DIVIDER;
            final RectF lastRow = townBounds(ThorAdventureLayout.TOWN_ROWS_PER_PAGE - 1, frame, dividerY, bevel);
            final float gap = Math.max(bevel, 8f);
            final float top = lastRow.bottom + gap;
            final float width = (lastRow.width() - gap * 2f) * 0.30f;
            return new RectF(lastRow.left, top, lastRow.left + width, frame.bottom - bevel * 3f);
        }

        private RectF townNextBounds()
        {
            final RectF previous = townPreviousBounds();
            final RectF frame = adventureFrame();
            final float bevel = adventureBevel();
            return new RectF(frame.right - bevel * 3f - previous.width(), previous.top,
                    frame.right - bevel * 3f, previous.bottom);
        }

        private int townAt(final float x, final float y)
        {
            final RectF frame = adventureFrame();
            final float bevel = adventureBevel();
            final float dividerY = frame.top + frame.height() * ThorAdventureLayout.DIVIDER;
            final int first = townPage * ThorAdventureLayout.TOWN_ROWS_PER_PAGE;
            final int count = Math.min(ThorAdventureLayout.TOWN_ROWS_PER_PAGE, towns.ids.length - first);
            for (int row = 0; row < count; ++row)
                if (townBounds(row, frame, dividerY, bevel).contains(x, y))
                    return first + row;
            return -1;
        }

        private void drawTownHero(Canvas canvas, RectF row, float width, long key, int label)
        {
            if (key == 0) return;
            RectF portrait = new RectF(row.right - width, row.top, row.right, row.top + row.height() * .72f);
            boolean drawn = drawVisualAsset(canvas, key, portrait);
            paint.setColor(TEXT);
            paint.setStyle(Paint.Style.FILL);
            paint.setFakeBoldText(false);
            drawFittedText(canvas, getContext().getString(label), portrait.centerX(),
                    drawn ? row.top + row.height() * .86f : row.centerY(), width, row.height() * .24f);
            row.right -= width + row.width() * .016f;
        }

        private void drawTowns(final Canvas canvas, final RectF frame, final float dividerY,
                               final float bevel, final float density)
        {
            paint.setTextAlign(Paint.Align.CENTER);
            if (towns.ids.length == 0)
            {
                paint.setColor(PARCHMENT_DARK);
                drawFittedText(canvas, getContext().getString(R.string.thor_no_towns), frame.centerX(),
                        (dividerY + frame.bottom) * 0.55f, frame.width() * 0.8f, 30f * density);
                return;
            }

            final int first = townPage * ThorAdventureLayout.TOWN_ROWS_PER_PAGE;
            final int count = Math.min(ThorAdventureLayout.TOWN_ROWS_PER_PAGE, towns.ids.length - first);
            for (int rowIndex = 0; rowIndex < count; ++rowIndex)
            {
                final int index = first + rowIndex;
                final RectF row = townBounds(rowIndex, frame, dividerY, bevel);
                final boolean selected = (towns.flags[index] & 1) != 0;
                skin.panel(canvas, row, selected ? 0x805e3306 : 0x87120000);
                if (selected) skin.rim(canvas, row, Color.YELLOW);
                RectF enter = townEnterBounds(row);
                skin.button(canvas, enter, getContext().getString(R.string.thor_town_enter),
                        towns.canEnter(index, adventureCommands), false, 0, false);
                row.right = enter.left;
                float pad = row.width() * .016f;
                row.inset(pad, row.height() * .08f);
                float art = Math.min(row.height() * 1.5f, row.width() * .26f);
                if (drawVisualAsset(canvas, towns.icon(index), new RectF(row.left, row.top, row.left + art, row.bottom)))
                    row.left += art + pad;
                float hero = Math.min(row.height(), row.width() * .16f);
                drawTownHero(canvas, row, hero, towns.visitor(index), R.string.thor_town_visitor_short);
                drawTownHero(canvas, row, hero, towns.garrison(index), R.string.thor_town_garrison);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(TEXT);
                paint.setFakeBoldText(selected);
                drawEllipsizedText(canvas, (selected ? "● " : "") + towns.names[index], row.centerX(),
                        row.top + row.height() * .28f, row.width(), Math.min(row.height() * .43f, frame.height() * .056f));
                paint.setFakeBoldText(false);
                paint.setColor(GOLD);
                if (row.height() > frame.height() * .18f)
                {
                    drawFittedText(canvas, towns.factions[index], row.centerX(), row.top + row.height() * .56f,
                            row.width(), frame.height() * .043f);
                    paint.setColor(TEXT);
                    drawFittedText(canvas, getContext().getString(R.string.thor_town_built_today, towns.built(index)),
                            row.centerX(), row.top + row.height() * .81f, row.width(), frame.height() * .035f);
                }
                else
                    drawFittedText(canvas, getContext().getString(R.string.thor_town_built_count,
                            towns.factions[index], towns.built(index)), row.centerX(), row.top + row.height() * .77f,
                            row.width(), row.height() * .34f);
            }
            paint.setFakeBoldText(false);

            if (townPageCount() > 1)
            {
                final RectF previous = townPreviousBounds();
                final RectF next = townNextBounds();
                drawTownPageControl(canvas, previous, R.string.thor_town_previous, townPage > 0, bevel, density);
                drawTownPageControl(canvas, next, R.string.thor_town_next, townPage + 1 < townPageCount(), bevel, density);
                paint.setColor(PARCHMENT_DARK);
                paint.setTextAlign(Paint.Align.CENTER);
                drawFittedText(canvas, getContext().getString(R.string.thor_town_page, townPage + 1, townPageCount()),
                        frame.centerX(), previous.centerY(), frame.width() * 0.28f, Math.min(20f * density, previous.height() * 0.5f));
            }
        }

        private void drawTownPageControl(final Canvas canvas, final RectF bounds, final int label, final boolean enabled,
                                         final float bevel, final float density)
        {
            skin.button(canvas, bounds, getContext().getString(label), enabled, false, 0, false);
        }

        private void drawAdventureActions(final Canvas canvas, final RectF frame, final float dividerY,
                                          final float bevel, final float density)
        {
            final int[] actions = {
                    ThorActionIds.NEXT_HERO,
                    ThorActionIds.MOVE_HERO,
                    ThorActionIds.TOGGLE_HERO_SLEEP,
                    ThorActionIds.END_TURN,
                    ThorActionIds.OPEN_KINGDOM_OVERVIEW,
                    ThorActionIds.OPEN_QUEST_LOG,
                    ThorActionIds.OPEN_PUZZLE_MAP,
                    ThorActionIds.OPEN_SAVE_GAME,
                    -ThorExtendedCommands.ADVENTURE_SPELLBOOK
            };
            final String[] labels = {
                    getContext().getString(R.string.thor_action_next_hero),
                    getContext().getString(R.string.thor_action_move_hero),
                    isActionActive(ThorActionIds.TOGGLE_HERO_SLEEP)
                            ? getContext().getString(R.string.thor_action_wake_hero)
                            : getContext().getString(R.string.thor_action_sleep_hero),
                    getContext().getString(R.string.thor_action_end_turn),
                    getContext().getString(R.string.thor_action_kingdom),
                    getContext().getString(R.string.thor_action_quest_log),
                    getContext().getString(R.string.thor_action_puzzle_map),
                    getContext().getString(R.string.thor_action_save_game),
                    getContext().getString(R.string.thor_spellbook_title)
            };

            final int[] icons = {1, 7, isActionActive(ThorActionIds.TOGGLE_HERO_SLEEP) ? 6 : 2, 5, 4, 0, 0, 0, 3};
            final float actionTop = actionTop(frame, dividerY, bevel);
            final float sectionTextSize = Math.min(21f * density, (frame.bottom - dividerY) * 0.045f);
            paint.setStyle(Paint.Style.FILL);
            paint.setFakeBoldText(true);
            paint.setColor(PARCHMENT_DARK);
            paint.setTextAlign(Paint.Align.LEFT);
            drawFittedText(canvas, getContext().getString(R.string.thor_action_section_gameplay),
                    frame.left + bevel * 3f, actionTop - sectionTextSize * 0.7f, frame.width() * 0.4f, sectionTextSize);
            final RectF utilityFirstButton = actionBounds(4, frame, dividerY, bevel);
            drawFittedText(canvas, getContext().getString(R.string.thor_action_section_utilities),
                    frame.left + bevel * 3f, utilityFirstButton.top - sectionGap(frame, dividerY, bevel) * 0.5f,
                    frame.width() * 0.4f, sectionTextSize);
            paint.setTextAlign(Paint.Align.CENTER);

            for (int index = 0; index < actions.length; ++index)
            {
                final RectF button = actionBounds(index, frame, dividerY, bevel);
                final boolean enabled = actions[index] < 0 ? adventureCommands.allows(-actions[index]) : isActionEnabled(actions[index]);
                skin.button(canvas, button, labels[index], enabled, false,
                        icons[index] == 0 ? 0 : ThorVisualAssetKey.forInterface(icons[index]), false);
            }
            paint.setFakeBoldText(false);
        }

        private RectF actionBounds(final int index, final RectF frame, final float dividerY, final float bevel)
        {
            final float gap = Math.max(bevel * 1.25f, 10f);
            final float left = frame.left + bevel * 3f;
            final float right = frame.right - bevel * 3f;
            final float top = actionTop(frame, dividerY, bevel);
            final float bottom = frame.bottom - bevel * 3f;
            final float columnWidth = (right - left - gap) / 2f;
            final float sectionGap = sectionGap(frame, dividerY, bevel);
            final float rowHeight = (bottom - top - gap * 4f - sectionGap) / 5f;
            final int column = index % 2;
            final int row = index / 2;
            final float rowTop = top + row * (rowHeight + gap) + (row >= 2 ? sectionGap - gap : 0f);
            return new RectF(left + column * (columnWidth + gap), rowTop,
                    left + column * (columnWidth + gap) + columnWidth, rowTop + rowHeight);
        }

        private float actionTop(final RectF frame, final float dividerY, final float bevel)
        {
            return dividerY + (frame.bottom - dividerY) * (ThorContextIds.ADVENTURE_MAP.equals(contextId)
                    ? ThorAdventureLayout.CONTENT_START : 0.13f) + bevel;
        }

        private float sectionGap(final RectF frame, final float dividerY, final float bevel)
        {
            return Math.max(bevel * 4f, (frame.bottom - dividerY) * 0.09f);
        }

        private int lobbyScenarioControlAt(final float x, final float y)
        {
            final RectF frame = ThorDeckDrawing.frame(presentationLayout());
            final float dividerY = frame.top + frame.height() * 0.48f;
            return ThorLobbyScenarioState.controlAt(x - frame.left, y - frame.top,
                    frame.width(), frame.height(), dividerY - frame.top);
        }

        private String saveFilename() { return detailLines[0] + detailLines[1] + detailLines[2]; }

        private boolean visibleSaveBrowserEmpty()
        {
            return (ThorContextIds.SAVE_GAME.equals(contextId) || ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId))
                    && browser.rowCount() == 0;
        }

        private int browserControlAt(final float x, final float y)
        {
            final RectF frame = adventureFrame();
            final boolean choice = ThorBrowserState.isEncounter(contextId);
            if (ThorContextIds.KINGDOM_OVERVIEW.equals(contextId))
            {
                if (browser.rowCount() == 0) return ThorBrowserState.CONTROL_NONE;
                if (kingdomTabBounds(browser.labels[0].equals("towns"), frame).contains(x, y))
                    return ThorBrowserState.CONTROL_FIRST_ROW;
                return ThorBrowserState.kingdomControlAt(x - frame.left, y - frame.top,
                        frame.width(), frame.height(), browser.rowCount());
            }
            if (ThorContextIds.BATTLE_RESULT.equals(contextId))
            {
                for (int control = ThorBrowserState.CONTROL_PREVIOUS; control <= ThorBrowserState.CONTROL_BACK; ++control)
                    if (browserControlBounds(control, frame).contains(x, y)) return control;
                return ThorBrowserState.CONTROL_NONE;
            }
            if (choice || ThorBrowserState.isDialog(contextId))
                return ThorBrowserState.encounterControlAt(x - frame.left, y - frame.top,
                        frame.width(), frame.height(), getResources().getDisplayMetrics().density,
                        browser.rowCount(), choice, singleEncounterConfirm());
            return ThorBrowserState.controlAt(contextId, x - frame.left, y - frame.top,
                    frame.width(), frame.height(), browser.rowCount());
        }

        private int browserTarget(final int control)
        {
            final int row = control - ThorBrowserState.CONTROL_FIRST_ROW;
            if (ThorContextIds.TOWN_HALL.equals(contextId))
            {
                if (control == ThorBrowserState.CONTROL_PRIMARY)
                    return townHall.selectedTarget();
                final int index = townHall.page() * ThorBrowserState.TOWN_HALL_PAGE_SIZE + row;
                return control >= ThorBrowserState.CONTROL_FIRST_ROW
                        && row < ThorBrowserState.TOWN_HALL_PAGE_SIZE && index < browser.rowCount()
                        ? townHall.targetAt(row) : ThorActionIds.NO_TARGET;
            }
            return ThorBrowserState.isRowControl(control) && row < browser.rowCount()
                    ? browser.targets[row] : ThorActionIds.NO_TARGET;
        }

        private boolean browserControlEnabled(final int control)
        {
            final int actionId = ThorBrowserState.actionForControl(contextId, control);
            if (ThorContextIds.TOWN_HALL.equals(contextId))
            {
                if (control >= ThorBrowserState.CONTROL_FIRST_ROW
                        && control < ThorBrowserState.CONTROL_FIRST_ROW + ThorBrowserState.TOWN_HALL_PAGE_SIZE)
                    return browserTarget(control) != ThorActionIds.NO_TARGET;
                if (control == ThorBrowserState.CONTROL_PREVIOUS)
                    return townHall.page() > 0;
                if (control == ThorBrowserState.CONTROL_NEXT)
                    return townHall.page() + 1 < browser.pageCount;
                if (control == ThorBrowserState.CONTROL_PRIMARY)
                    return townHall.canBuildSelected() && isActionEnabled(ThorActionIds.TOWN_HALL_BUILD);
                return control == ThorBrowserState.CONTROL_BACK && isActionEnabled(ThorActionIds.WINDOW_CLOSE);
            }
            if (ThorContextIds.TOWN_WINDOW.equals(contextId))
                return control >= ThorBrowserState.CONTROL_FIRST_ROW
                        && control < ThorBrowserState.CONTROL_FIRST_ROW + browser.rowCount();
            if (ThorContextIds.SAVE_GAME.equals(contextId) && control == ThorBrowserState.CONTROL_EDIT_NAME)
                return isActionEnabled(ThorActionIds.WINDOW_NEXT);
            if (actionId == ThorActionIds.NONE || !isActionEnabled(actionId))
                return false;
            if ((ThorBrowserState.isEncounter(contextId) || ThorBrowserState.isDialog(contextId))
                    && (pendingDialogRevision == revision || browser.pageCount == 0))
                return false;
            if (control == ThorBrowserState.CONTROL_PREVIOUS)
                return browser.pageCount > 0 && browser.page > 0;
            if (control == ThorBrowserState.CONTROL_NEXT)
                return browser.pageCount > 0 && browser.page + 1 < browser.pageCount;
            if (ThorBrowserState.isRowControl(control))
                return browser.enabled(control - ThorBrowserState.CONTROL_FIRST_ROW);
            return true;
        }

        private boolean handleBrowserTouch(final MotionEvent event)
        {
            final int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN)
            {
                final int control = browserControlAt(event.getX(), event.getY());
                browserGesture.begin(contextId, control, browserTarget(control), revision,
                        presentationSessionId, event.getPointerId(0), browserControlEnabled(control));
                return true;
            }
            if (!browserGesture.isActive())
                return true;
            if (event.getPointerCount() != 1 || event.getPointerId(0) != browserGesture.pointerId()
                    || action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP)
            {
                browserGesture.cancel();
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL)
            {
                browserGesture.cancel();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE
                    && (ThorBrowserState.isEncounter(contextId) || ThorBrowserState.isDialog(contextId))
                    && browserControlAt(event.getX(), event.getY()) != browserGesture.control())
                browserGesture.cancel();
            if (action != MotionEvent.ACTION_UP)
                return true;
            final int control = browserGesture.control();
            final int actionId = ThorBrowserState.actionForControl(contextId, control);
            final int target = browserGesture.target();
            final long submittedRevision = browserGesture.revision();
            final long submittedSession = browserGesture.session();
            final boolean loadBack = actionId == ThorActionIds.LOBBY_BACK
                    && ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId);
            final boolean accepted = browserGesture.finish(contextId,
                    browserControlAt(event.getX(), event.getY()),
                    browserTarget(browserControlAt(event.getX(), event.getY())),
                    event.getPointerCount(), event.getPointerId(0), revision, presentationSessionId,
                    browserControlEnabled(control), sessionValidity != null
                            && sessionValidity.isCurrent(submittedSession), loadBack);
            if (accepted)
            {
                performClick();
                if (ThorContextIds.TOWN_HALL.equals(contextId)
                        && actionId == ThorActionIds.LOCAL_CONTROL)
                {
                    if (control >= ThorBrowserState.CONTROL_FIRST_ROW
                            && control < ThorBrowserState.CONTROL_FIRST_ROW + ThorBrowserState.TOWN_HALL_PAGE_SIZE)
                        townHall.select(target);
                    else if (control == ThorBrowserState.CONTROL_PREVIOUS)
                        townHall.previousPage();
                    else if (control == ThorBrowserState.CONTROL_NEXT)
                        townHall.nextPage();
                    invalidate();
                }
                else if (ThorContextIds.SAVE_GAME.equals(contextId) && control == ThorBrowserState.CONTROL_EDIT_NAME)
                    saveNameEditor.open(saveFilename(), revision, presentationSessionId, sessionValidity);
                else if (actionId != ThorActionIds.NONE)
                {
                    final boolean dialog = ThorBrowserState.isEncounter(contextId) || ThorBrowserState.isDialog(contextId);
                    if (NativeMethods.submitThorAction(loadBack ? revision : submittedRevision, actionId, target) && dialog)
                    {
                        pendingDialogRevision = submittedRevision;
                        invalidate();
                    }
                }
            }
            return true;
        }

        private void cancelMainMenuTouch()
        {
            mainMenu.cancel();
        }

        private boolean handleMainMenuTouch(final MotionEvent event)
        {
            final long submittedRevision = revision;
            final int actionId = mainMenu.handleTouch(event.getActionMasked(), event.getX(), event.getY(),
                    event.getPointerCount(), event.getPointerId(0), contextId, revision, presentationSessionId,
                    enabledActionMask, presentationLayout(),
                    sessionValidity != null && sessionValidity.isCurrent(presentationSessionId));
            if (actionId != ThorActionIds.NONE)
            {
                performClick();
                NativeMethods.submitThorAction(submittedRevision, actionId, ThorActionIds.NO_TARGET);
            }
            return true;
        }

        private void cancelLobbyScenarioTouch()
        {
            lobbyScenarioGesture.cancel();
        }

        private boolean handleLobbyScenarioTouch(final MotionEvent event)
        {
            final int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN)
            {
                final int control = lobbyScenarioControlAt(event.getX(), event.getY());
                final int actionId = ThorContextIds.CAMPAIGN_BONUS_SELECTION.equals(contextId)
                        ? ThorCampaignState.actionForControl(control)
                        : ThorLobbyScenarioState.actionForControl(control);
                lobbyScenarioGesture.begin(control, revision, presentationSessionId, event.getPointerId(0),
                        actionId != ThorActionIds.NONE && isActionEnabled(actionId));
                return true;
            }
            if (!lobbyScenarioGesture.isActive())
                return true;
            if (event.getPointerCount() != 1 || event.getPointerId(0) != lobbyScenarioGesture.pointerId()
                    || action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP)
            {
                cancelLobbyScenarioTouch();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE)
                return true;
            if (action == MotionEvent.ACTION_CANCEL)
            {
                cancelLobbyScenarioTouch();
                return true;
            }
            if (action != MotionEvent.ACTION_UP)
                return true;

            final int control = lobbyScenarioGesture.control();
            final int releasedControl = lobbyScenarioControlAt(event.getX(), event.getY());
            final long submittedRevision = lobbyScenarioGesture.revision();
            final long submittedSession = lobbyScenarioGesture.session();
            final boolean campaignBonus = ThorContextIds.CAMPAIGN_BONUS_SELECTION.equals(contextId);
            final int actionId = campaignBonus ? ThorCampaignState.actionForControl(control)
                    : ThorLobbyScenarioState.actionForControl(control);
            final boolean actionEnabledAtUp = actionId != ThorActionIds.NONE && isActionEnabled(actionId);
            final boolean sessionIsCurrent = sessionValidity != null && sessionValidity.isCurrent(submittedSession);
            if (!lobbyScenarioGesture.finish(releasedControl, event.getPointerCount(), event.getPointerId(0),
                    revision, presentationSessionId, actionEnabledAtUp, sessionIsCurrent))
                return true;

            final int targetId = campaignBonus ? ThorActionIds.NO_TARGET
                    : ThorLobbyScenarioState.difficultyTargetForControl(control);
            if (targetId != ThorActionIds.NO_TARGET
                    && !ThorLobbyScenarioState.shouldDispatchDifficulty(
                            ThorLobbyScenarioState.difficultyIndex(detailLines), targetId))
                return true;
            if (actionId != ThorActionIds.NONE && isActionEnabled(actionId))
            {
                performClick();
                NativeMethods.submitThorAction(submittedRevision, actionId, targetId);
            }
            return true;
        }

        private int actionAt(final float x, final float y)
        {
            final ThorPresentationLayout layout = presentationLayout();
            final RectF frame = ThorDeckDrawing.frame(layout);
            final float bevel = layout.bevel;
            final boolean battleDashboard = ThorContextIds.BATTLE.equals(contextId)
                    || ThorContextIds.BATTLE_TACTICS.equals(contextId);
            final float dividerY = frame.top + layout.contentHeight * (battleDashboard ? 0.55f
                    : ThorAdventureLayout.DIVIDER);
            final int[] actions = {
                    ThorActionIds.NEXT_HERO,
                    ThorActionIds.MOVE_HERO,
                    ThorActionIds.TOGGLE_HERO_SLEEP,
                    ThorActionIds.END_TURN,
                    ThorActionIds.OPEN_KINGDOM_OVERVIEW,
                    ThorActionIds.OPEN_QUEST_LOG,
                    ThorActionIds.OPEN_PUZZLE_MAP,
                    ThorActionIds.OPEN_SAVE_GAME,
                    -ThorExtendedCommands.ADVENTURE_SPELLBOOK
            };
            for (int index = 0; index < actions.length; ++index)
                if (actionBounds(index, frame, dividerY, bevel).contains(x, y))
                    return actions[index];
            return ThorActionIds.NONE;
        }

        private boolean isActionEnabled(final int actionId)
        {
            return ThorLobbyScenarioState.isActionEnabled(enabledActionMask, actionId);
        }

        private boolean isActionActive(final int actionId)
        {
            return (activeActionMask & ThorActionIds.maskFor(actionId)) != 0;
        }

        private String difficultyLabel(final int difficulty)
        {
            switch (difficulty)
            {
                case 0: return getContext().getString(R.string.thor_lobby_difficulty_easy);
                case 1: return getContext().getString(R.string.thor_lobby_difficulty_normal);
                case 2: return getContext().getString(R.string.thor_lobby_difficulty_hard);
                case 3: return getContext().getString(R.string.thor_lobby_difficulty_expert);
                case 4: return getContext().getString(R.string.thor_lobby_difficulty_impossible);
                default: return getContext().getString(R.string.thor_battle_not_available);
            }
        }

        private String commandDeckDescription()
        {
            if (ThorReferenceState.context(contextId)) return referenceDeck.description(getContext());
            if (ThorContextIds.SPELLBOOK.equals(contextId))
                return spellbookDeck.description(getContext());
            if (ThorContextIds.BLACKSMITH.equals(contextId) || ThorContextIds.MAGE_GUILD.equals(contextId))
                return serviceDeck.description(getContext());
            if (ThorContextIds.TAVERN.equals(contextId))
                return title + ". " + tavernDeck.description(getContext());

            if (ThorContextIds.RESOURCE_MARKET.equals(contextId))
                return title + ". " + marketDeck.description(getContext());
            if (ThorContextIds.LOBBY_NEW_GAME_SCENARIO.equals(contextId) && playerSetup.showingPlayers())
                return playerSetup.description(getContext());
            if (ThorMainMenuState.choiceCount(contextId) > 0)
            {
                return mainMenu.description(getContext(), contextId, title, status, enabledActionMask);
            }
            if (ThorContextIds.LOBBY_NEW_GAME_SCENARIO.equals(contextId)
                    || ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId))
            {
                final boolean loadGame = ThorContextIds.LOBBY_LOAD_GAME_SCENARIO.equals(contextId);
                final String difficulty = difficultyLabel(ThorLobbyScenarioState.difficultyIndex(detailLines));
                return title + ". " + status + ". " + getContext().getString(R.string.thor_lobby_map_size)
                        + " " + detailLines[0] + ". " + getContext().getString(R.string.thor_lobby_players)
                        + " " + detailLines[1] + ". " + (loadGame ? "" : getContext().getString(R.string.thor_lobby_difficulty)
                        + " " + difficulty + ". ") + getContext().getString(R.string.thor_lobby_previous_scenario)
                        + ", " + getContext().getString(R.string.thor_lobby_next_scenario) + ", "
                        + getContext().getString(loadGame ? R.string.thor_lobby_load : R.string.thor_lobby_start) + ", "
                        + getContext().getString(R.string.thor_lobby_back);
            }
            if (ThorContextIds.CAMPAIGN_BONUS_SELECTION.equals(contextId))
            {
                final StringBuilder description = new StringBuilder(status).append(". ").append(title)
                        .append(". ").append(getContext().getString(R.string.thor_campaign_choose_bonus));
                for (final String detail : detailLines)
                    if (!detail.isEmpty())
                        description.append(". ").append(detail);
                return description.append(". ")
                        .append(getContext().getString(R.string.thor_campaign_previous_scenario)).append(", ")
                        .append(getContext().getString(R.string.thor_campaign_next_scenario)).append(", ")
                        .append(getContext().getString(R.string.thor_lobby_start)).append(", ")
                        .append(getContext().getString(R.string.thor_lobby_back)).toString();
            }

            if (ThorContextIds.HERO_WINDOW.equals(contextId))
                return heroManagement.description(title, status, detailLines);

            if (ThorContextIds.BUILD_CONFIRMATION.equals(contextId) || ThorContextIds.SHIPYARD.equals(contextId))
                return title + ". " + detailLines[0] + ". " + detailLines[1] + ". " + detailLines[2] + ". "
                        + getContext().getString(R.string.thor_build_confirm) + ", "
                        + getContext().getString(R.string.thor_lobby_back);

            if (ThorContextIds.TOWN_WINDOW.equals(contextId))
                return title + ". " + status + ". "
                        + getContext().getString(R.string.thor_town_income) + " " + detailLines[0] + ". "
                        + getContext().getString(R.string.thor_town_buildings) + " " + detailLines[1] + ". "
                        + getContext().getString(R.string.thor_town_visiting_hero) + " " + townHeroName(detailLines[2]) + ". "
                        + getContext().getString(R.string.thor_town_garrison_hero) + " " + townHeroName(detailLines[3]);

            if (ThorContextIds.BATTLE.equals(contextId))
                return title + ". " + (status.isEmpty() ? getContext().getString(R.string.thor_context_battle_status)
                        : getContext().getString(R.string.thor_battle_round_value, status)) + ". "
                        + getContext().getString(R.string.thor_battle_count) + " " + battleValue(0) + ". "
                        + getContext().getString(R.string.thor_battle_attack) + " " + battleValue(1) + ". "
                        + getContext().getString(R.string.thor_battle_defense) + " " + battleValue(2) + ". "
                        + getContext().getString(R.string.thor_battle_hp) + " " + battleValue(3) + ". "
                        + ThorBattleDashboard.description(getContext(), battleDeck.panel)
                        + battleDeck.description(getContext(), contextId);

            if (ThorContextIds.BATTLE_TACTICS.equals(contextId))
                return title + ". " + getContext().getString(R.string.thor_context_battle_tactics_status) + ". "
                        + getContext().getString(R.string.thor_battle_count) + " " + battleValue(0) + ". "
                        + getContext().getString(R.string.thor_battle_attack) + " " + battleValue(1) + ". "
                        + getContext().getString(R.string.thor_battle_defense) + " " + battleValue(2) + ". "
                        + getContext().getString(R.string.thor_battle_hp) + " " + battleValue(3) + ". "
                        + ThorBattleDashboard.description(getContext(), battleDeck.panel)
                        + getContext().getString(R.string.thor_action_next_unit) + ", "
                        + getContext().getString(R.string.thor_action_start_battle);

            if (ThorContextIds.HERO_MEETING.equals(contextId))
                return heroMeeting.description(title, status);

            if (ThorContextIds.BATTLE_RESULT.equals(contextId) && browser.rowCount() == 8)
                return title + ". " + dialogText(String.join("", detailLines)) + ". " + String.join(". ", browser.labels);
            if (ThorBrowserState.isDialog(contextId) || ThorBrowserState.isEncounter(contextId))
                return title + ". " + dialogText(String.join("", detailLines)) + ". " + dialogText(status);
            if (ThorContextIds.SETTINGS.equals(contextId))
            {
                StringBuilder description = new StringBuilder(title);
                for (int i = 0; i < browser.rowCount(); i += browser.rowCount() == ThorBrowserState.AUDIO_ROWS ? 2 : 1)
                    description.append(". ").append(ThorQuickSettings.label(getContext(), browser.labels[i], browser.selected(i)));
                return description.append(". ").append(getContext().getString(R.string.thor_quick_resume)).toString();
            }
            if (ThorContextIds.SAVE_GAME.equals(contextId))
                return title + ". " + saveFilename() + ". " + status + ". " + detailLines[3] + ". "
                        + getContext().getString(R.string.thor_save_edit) + ", "
                        + getContext().getString(R.string.thor_action_save_game) + ", "
                        + getContext().getString(R.string.thor_lobby_back);
            if (!ThorContextIds.ADVENTURE_MAP.equals(contextId))
                return title + ". " + status;

            if (isMapFirst() || adventureTab == 3)
                return getContext().getString(R.string.thor_tab_map) + ". "
                        + (isMapFirst() ? dashboardDescription() : status) + ". " + getContext().getString(isMapFirst() ? R.string.thor_map_full_deck
                                : R.string.thor_map_focus) + ". "
                        + getContext().getString(!adventureMap.valid() ? R.string.thor_map_unavailable
                                : R.string.thor_map_accessibility) + ". "
                        + getContext().getString(mapViewState.zoom == 1 ? R.string.thor_map_fit
                                : mapViewState.zoom == 2 ? R.string.thor_map_detail_two : R.string.thor_map_detail_four)
                        + ". " + getContext().getString(mapViewState.plan ? R.string.thor_map_plan
                                : mapViewState.pan ? R.string.thor_map_pan : R.string.thor_map_navigate)
                        + ". " + getContext().getString(adventureMap.level == 1
                                ? R.string.thor_map_underground : R.string.thor_map_surface)
                        + ". " + getContext().getString(R.string.thor_map_inspection_hint)
                        + ". " + routeStatusText() + ". " + routeMetadataText()
                        + ". " + getContext().getString(R.string.thor_route_legend)
                        + ". " + getContext().getString(R.string.thor_route_controls_accessibility)
                        + (mapInspection != null && inspectedCluster >= 0 && inspectedCluster < mapInspection.size
                            ? ". " + (mapInspection.count[inspectedCluster] == 1
                                ? adventureMap.objectLabels[mapInspection.row[inspectedCluster]]
                                : getContext().getString(R.string.thor_map_cluster_info, mapInspection.count[inspectedCluster]))
                            : "");

            if (adventureTab == 1)
            {
                final StringBuilder description = new StringBuilder(getContext().getString(R.string.thor_tab_heroes));
                if (heroes.ids.length == 0)
                    return description.append(". ").append(getContext().getString(R.string.thor_no_heroes)).toString();
                for (int index = 0; index < heroes.ids.length; ++index)
                    description.append(". ").append(heroes.names[index]).append(" ")
                            .append(heroes.movement[index]).append(" / ").append(heroes.maximum[index])
                            .append((heroes.flags[index] & 1) != 0 ? " ●" : "")
                            .append((heroes.flags[index] & 2) != 0 ? " " + getContext().getString(R.string.thor_hero_sleeping) : "");
                return description.toString();
            }

            if (adventureTab == 2)
            {
                final StringBuilder description = new StringBuilder(getContext().getString(R.string.thor_tab_towns));
                if (towns.ids.length == 0)
                    return description.append(". ").append(getContext().getString(R.string.thor_no_towns)).toString();
                for (int index = 0; index < towns.ids.length; ++index)
                    description.append(". ").append(towns.names[index]).append(" ")
                            .append(getContext().getString(R.string.thor_town_built_count, towns.factions[index], towns.built(index)))
                            .append((towns.flags[index] & 1) != 0 ? " ●" : "")
                            .append(towns.canEnter(index, adventureCommands) ? " " + getContext().getString(R.string.thor_town_enter) : "");
                return description.toString();
            }

            return title + ". " + status + ". "
                    + getContext().getString(R.string.thor_action_next_hero) + ", "
                    + getContext().getString(R.string.thor_action_move_hero) + ", "
                    + (isActionActive(ThorActionIds.TOGGLE_HERO_SLEEP)
                            ? getContext().getString(R.string.thor_action_wake_hero)
                            : getContext().getString(R.string.thor_action_sleep_hero)) + ", "
                    + getContext().getString(R.string.thor_action_end_turn) + ", "
                    + getContext().getString(R.string.thor_action_kingdom) + ", "
                    + getContext().getString(R.string.thor_action_quest_log) + ", "
                    + getContext().getString(R.string.thor_action_puzzle_map) + ", "
                    + getContext().getString(R.string.thor_action_save_game) + ", "
                    + getContext().getString(R.string.thor_spellbook_title) + ": "
                    + adventureCommands.allows(ThorExtendedCommands.ADVENTURE_SPELLBOOK);
        }

        private boolean drawVisualAsset(final Canvas canvas, final long key, final RectF area)
        {
            return drawVisualAsset(canvas, key, area, Float.MAX_VALUE);
        }

        private boolean drawVisualAsset(final Canvas canvas, final long key, final RectF area, final float maxScale)
        {
            final Bitmap bitmap = visualAssets.get(key);
            if (bitmap == null || bitmap.isRecycled() || !ThorVisualAssetKey.isValid(key))
                return false;
            final float scale = Math.min(maxScale, Math.min(area.width() / bitmap.getWidth(), area.height() / bitmap.getHeight()));
            if (!(scale > 0f) || !Float.isFinite(scale))
                return false;
            final float width = bitmap.getWidth() * scale;
            final float height = bitmap.getHeight() * scale;
            final RectF destination = new RectF(area.centerX() - width * 0.5f, area.centerY() - height * 0.5f,
                    area.centerX() + width * 0.5f, area.centerY() + height * 0.5f);
            canvas.drawBitmap(bitmap, null, destination, iconPaint);
            return true;
        }

        private void drawFittedText(final Canvas canvas, final String text, final float centerX, final float baseline,
                                    final float maxWidth, final float preferredSize)
        {
            ThorDeckDrawing.drawFittedText(canvas, paint, text, centerX, baseline, maxWidth, preferredSize);
        }

        private void drawEllipsizedText(final Canvas canvas, final String text, final float centerX,
                                       final float baseline, final float maxWidth, final float preferredSize)
        {
            float textSize = preferredSize;
            paint.setTextSize(textSize);
            while (textSize > preferredSize * 0.72f && paint.measureText(text) > maxWidth)
            {
                textSize -= 1f;
                paint.setTextSize(textSize);
            }
            String fitted = text;
            if (paint.measureText(fitted) > maxWidth)
            {
                int end = fitted.length();
                while (end > 0 && paint.measureText(fitted, 0, end) + paint.measureText("…") > maxWidth)
                    end = fitted.offsetByCodePoints(end, -1);
                fitted = fitted.substring(0, end) + "…";
            }
            canvas.drawText(fitted, centerX, baseline - (paint.ascent() + paint.descent()) * 0.5f, paint);
        }
    }
}
