package eu.vcmi.vcmi;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import org.libsdl.app.SDLActivity;

import java.lang.reflect.Method;

import eu.vcmi.vcmi.util.LibsLoader;
import eu.vcmi.vcmi.util.Log;
import eu.vcmi.vcmi.util.Notifications;

public class VcmiSDLActivity extends SDLActivity
{
    protected static final int COMMAND_USER = 0x8000;

    private static final long INPUT_FOCUS_RETRY_DELAY_MS = 200;
    private static final int INPUT_FOCUS_RETRY_COUNT = 4;

    final Messenger mClientMessenger = new Messenger(
            new IncomingServerMessageHandler(
                    new OnServerRegisteredCallback()));
    Messenger mServiceMessenger = null;
    boolean mIsServerServiceBound;
    private View mProgressBar;
    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event)
    {
        if (!BuildConfig.AYN_THOR_BUILD || !ThorStick.applies(event))
            return super.dispatchGenericMotionEvent(event);
        ThorStick preset = ThorStick.load(this);
        if (preset == ThorStick.FAST)
            return super.dispatchGenericMotionEvent(event);
        MotionEvent adjusted = preset.adjust(event);
        try
        {
            return super.dispatchGenericMotionEvent(adjusted);
        }
        finally
        {
            adjusted.recycle();
        }
    }

    private ThorSecondScreenController mThorSecondScreenController;

    private ServiceConnection mServerServiceConnection = new ServiceConnection()
    {
        public void onServiceConnected(ComponentName className,
                                       IBinder service)
        {
            Log.i(this, "Service connection");
            mServiceMessenger = new Messenger(service);
            mIsServerServiceBound = true;

            try
            {
                Message msg = Message.obtain(null, ServerService.CLIENT_MESSAGE_CLIENT_REGISTERED);
                msg.replyTo = mClientMessenger;
                mServiceMessenger.send(msg);
            }
            catch (RemoteException ignored)
            {
            }
        }

        public void onServiceDisconnected(ComponentName className)
        {
            Log.i(this, "Service disconnection");
            mServiceMessenger = null;
        }
    };

    public void hackCallNewIntentDirectly(final Intent intent)
    {
        onNewIntent(intent);
    }

    public void displayProgress(final boolean show)
    {
        if (mProgressBar != null)
        {
            mProgressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }

    void publishThorContext(final long revision, final String contextId, final String title, final String status,
                            final String detailLine1, final String detailLine2,
                            final String detailLine3, final String detailLine4,
                            final long heroPortraitAssetKey)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishContext(revision, contextId, title, status,
                    detailLine1, detailLine2, detailLine3, detailLine4, heroPortraitAssetKey);
    }

    void publishThorLobbyPlayers(final long revision, final ThorLobbyPlayers players)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishLobbyPlayers(revision, players);
    }

    void publishThorMarket(final long revision, final ThorMarketState market)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishMarket(revision, market);
    }

    void publishThorTavern(final long revision, final ThorTavernState tavern)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishTavern(revision, tavern);
    }

    void publishThorSpellbook(final long revision, final ThorSpellbookState state)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishSpellbook(revision, state);
    }

    void publishThorReference(final long revision, final ThorReferenceState state)
    {
        if (mThorSecondScreenController != null) mThorSecondScreenController.publishReference(revision, state);
    }

    void publishThorServicePanel(final long revision, final ThorTownServiceState state)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishServicePanel(revision, state);
    }

    void publishThorBattlePanel(long revision, ThorBattlePanel panel)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishBattlePanel(revision, panel);
    }

    void publishThorCommands(final long revision, final ThorExtendedCommands commands)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishCommands(revision, commands);
    }

    void publishThorActionState(final long revision, final long enabledActionMask, final long activeActionMask)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishActionState(revision, enabledActionMask, activeActionMask);
    }

    void publishThorAdventureRoute(final long revision, final ThorAdventureRoute route)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishAdventureRoute(revision, route);
    }

    void publishThorAdventureMap(final long revision, final long contentRevision,
            final int width, final int height, final int level, final int levels,
            final int vx, final int vy, final int vw, final int vh, final byte[] rgb, final int[] markers,
            final int[] objects, final String[] labels, final boolean limited)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishAdventureMap(revision, contentRevision, width, height,
                    level, levels, vx, vy, vw, vh, rgb, markers, objects, labels, limited);
    }

    void publishThorConstruction(ThorConstruction panel)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishConstruction(panel);
    }

    void publishThorBrowser(final long revision, final int page, final int pageCount,
                            final int[] targets, final String[] labels, final int[] flags)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishBrowser(revision, page, pageCount, targets, labels, flags);
    }

    void publishThorRecruitment(final long revision, final int mode, final int selectedTarget,
            final int[] targets, final int[] creatureIds, final int[] available, final int[] selectedAmounts,
            final int[] maximum, final int[] variantIndexes, final int[] variantCounts, final int[] flags,
            final long[] visualKeys, final String[] names, final String[] unitCosts, final String[] selectedCosts,
            final String townName, final String totalCost, final int[] preview, final String[] previewNames)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishRecruitment(revision, mode, selectedTarget, targets, creatureIds,
                    available, selectedAmounts, maximum, variantIndexes, variantCounts, flags, visualKeys,
                    names, unitCosts, selectedCosts, townName, totalCost, preview, previewNames);
    }

    void registerThorActionSubmission(final long revision, final int actionId)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.registerActionSubmission(revision, actionId);
    }

    void rejectThorDialogAction(final long revision, final int actionId)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.rejectDialogAction(revision, actionId);
    }

    void cancelThorActionSubmission(final long revision, final int actionId)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.cancelActionSubmission(revision, actionId);
    }

    long peekThorActionSubmissionToken(final long revision, final int actionId)
    {
        return mThorSecondScreenController == null ? 0
                : mThorSecondScreenController.peekActionSubmissionToken(revision, actionId);
    }

    void acknowledgeThorAction(final long revision, final long submittedRevision, final int actionId,
                               final long callbackToken)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.acknowledgeAction(revision, submittedRevision, actionId, callbackToken);
    }

    void publishThorHeroes(final long revision, final ThorHeroRoster roster)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishHeroes(revision, roster);
    }

    void publishThorTowns(final long revision, final ThorTownRoster roster)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishTowns(revision, roster);
    }

    void publishThorHeroMeetingArmies(final long revision, final ThorHeroMeetingArmies armies)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishHeroMeetingArmies(revision, armies);
    }

    void publishThorHeroMeetingArtifacts(final long revision, final ThorHeroMeetingArtifacts artifacts)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishHeroMeetingArtifacts(revision, artifacts);
    }

    void publishThorHeroManagement(final long revision, final ThorHeroManagement management)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishHeroManagement(revision, management);
    }

    void publishThorTownManagement(final long revision, final ThorTownManagement management)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishTownManagement(revision, management);
    }

    boolean hasThorVisualAsset(final long key)
    {
        return mThorSecondScreenController != null && mThorSecondScreenController.hasVisualAsset(key);
    }

    void publishThorVisualAsset(final long revision, final long key, final int width, final int height,
                                final byte[] encoded)
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.publishVisualAsset(revision, key, width, height, encoded);
    }

    @Override
    public void loadLibraries()
    {
        LibsLoader.loadClientLibs(this);
    }

    @Override
    protected String[] getLibraries() {
        // app main library and SDL are loaded when launcher starts, no extra work to do
        return new String[] {
        };
    }

    @Override
    protected String getMainSharedObject() {
        return String.format("%s/lib%s.so", getContext().getApplicationInfo().nativeLibraryDir, LibsLoader.CLIENT_LIB);
    }

    @Override
    protected void onNewIntent(final Intent intent)
    {
        Log.i(this, "Got new intent with action " + intent.getAction());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        final View outerLayout = getLayoutInflater().inflate(R.layout.activity_game, null, false);
        final ViewGroup layout = (ViewGroup) outerLayout.findViewById(R.id.game_outer_frame);
        mProgressBar = outerLayout.findViewById(R.id.game_progress);

        mLayout.removeView(mSurface);
        layout.addView(mSurface);
        mLayout = layout;

        setContentView(outerLayout);

        if (BuildConfig.AYN_THOR_BUILD)
            mThorSecondScreenController = new ThorSecondScreenController(this);

        VcmiSDLActivity.this.setWindowStyle(true); // set fullscreen

        Notifications.createChannels(this);
        startService(new Intent(this, ClientBackgroundService.class));
    }

    @Override
    protected void onDestroy()
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.destroy();

        unbindServer();
        Notifications.setForeground(this, false);
        Notifications.stopService(this);

        super.onDestroy();

        finishAffinity();
        System.exit(0);
    }

    @Override
    protected void onStart()
    {
        super.onStart();

        if (mThorSecondScreenController != null)
            mThorSecondScreenController.start();
    }

    @Override
    protected void onStop()
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.stop();

        super.onStop();
    }


    @Override
    protected void onResume()
    {
        super.onResume();
        Notifications.setForeground(this, true);
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.resume();
        scheduleInputFocusRestore();
    }

    @Override
    protected void onPause()
    {
        if (mThorSecondScreenController != null)
            mThorSecondScreenController.pause();

        Notifications.setForeground(this, false);
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(final boolean hasFocus)
    {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus)
            scheduleInputFocusRestore();
    }

    private void scheduleInputFocusRestore()
    {
        if (mSurface == null)
            return;

        // Some devices restore lockscreen / immersive state asynchronously.
        // Retry a few times after resume/focus to make sure SDL input gets reattached.
        for (int attempt = 0; attempt < INPUT_FOCUS_RETRY_COUNT; ++attempt)
            mSurface.postDelayed(this::ensureInputFocusNow, INPUT_FOCUS_RETRY_DELAY_MS * attempt);
    }

    private void ensureInputFocusNow()
    {
        if (mSurface == null)
            return;

        VcmiSDLActivity.this.setWindowStyle(true);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);

        mSurface.setFocusable(true);
        mSurface.setFocusableInTouchMode(true);
        mSurface.requestFocus();

        notifySdlFocusChanged();
    }

    private void notifySdlFocusChanged()
    {
        try
        {
            final Method onNativeFocusChanged = SDLActivity.class.getDeclaredMethod("onNativeFocusChanged", boolean.class);
            onNativeFocusChanged.setAccessible(true);
            onNativeFocusChanged.invoke(null, true);
        }
        catch (ReflectiveOperationException ignored)
        {
            // Older/newer SDL Java wrappers may not expose onNativeFocusChanged.
        }
    }

    private void initService()
    {
        unbindServer();
        startService(new Intent(this, ServerService.class));
        bindService(
            new Intent(VcmiSDLActivity.this, ServerService.class),
            mServerServiceConnection,
            Context.BIND_AUTO_CREATE);
    }

    private void unbindServer()
    {
        Log.d(this, "Unbinding server " + mIsServerServiceBound);
        if (mIsServerServiceBound)
        {
            unbindService(mServerServiceConnection);
            mIsServerServiceBound = false;
        }
    }

    private interface IncomingServerMessageHandlerCallback
    {
        void unbindServer();
    }

    private class OnServerRegisteredCallback implements IncomingServerMessageHandlerCallback
    {
        @Override
        public void unbindServer()
        {
            VcmiSDLActivity.this.unbindServer();
        }
    }

    private static class IncomingServerMessageHandler extends Handler
    {
        private VcmiSDLActivity.IncomingServerMessageHandlerCallback mCallback;

        IncomingServerMessageHandler(
                final VcmiSDLActivity.IncomingServerMessageHandlerCallback callback)
        {
            mCallback = callback;
        }
    }
}
