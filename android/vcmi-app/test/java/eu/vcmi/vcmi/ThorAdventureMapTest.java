package eu.vcmi.vcmi;

import org.junit.Test;
import static org.junit.Assert.*;

public class ThorAdventureMapTest
{
    private ThorAdventureMap map(final int width, final int height, final int level, final int[] markers)
    {
        return ThorAdventureMap.copyOf(ThorAdventureMap.EMPTY, 1, width, height, level, 2,
                0, 0, width, height, new byte[width * height * 3], markers);
    }

    @Test
    public void dialogRestoresZoomOnlyAndToolbarLeavesFooterClear()
    {
        ThorMapViewState state = new ThorMapViewState();
        state.setZoom(4);
        state.pan = true;
        state.centerX = 77;
        ThorMapViewState restored = state.cleared();
        assertEquals(4, restored.zoom);
        assertFalse(restored.pan);
        assertEquals(0, restored.centerX, 0);
        float footerTop = .962f - .014f;
        assertTrue(ThorMapControls.MAP_BOTTOM < footerTop);
        assertTrue(ThorMapControls.bounds(0, 1, true, true, 1, 1)[3] < footerTop);
    }

    @Test
    public void skinResourcesAreContextBound()
    {
        long next = ThorVisualAssetKey.forInterface(1);
        long wait = ThorVisualAssetKey.forInterface(8);
        assertTrue(ThorVisualAssetKey.interfaceAllowed(ThorContextIds.ADVENTURE_MAP, next));
        assertFalse(ThorVisualAssetKey.interfaceAllowed(ThorContextIds.BATTLE, next));
        assertTrue(ThorVisualAssetKey.interfaceAllowed(ThorContextIds.BATTLE, wait));
        assertFalse(ThorVisualAssetKey.interfaceAllowed(ThorContextIds.SPELLBOOK, wait));
        assertFalse(ThorVisualAssetKey.isValid((5L << 56) | 18L));
    }

    @Test
    public void payloadBoundsRejectInvalidDimensionsLevelsBytesViewportAndMarkers()
    {
        assertFalse(ThorAdventureMap.dimensionsValid(0, 20));
        assertFalse(ThorAdventureMap.dimensionsValid(513, 20));
        assertFalse(ThorAdventureMap.dimensionsValid(Integer.MAX_VALUE, Integer.MAX_VALUE));
        assertTrue(map(512, 512, 1, new int[0]).valid());
        assertFalse(map(20, 10, 2, new int[0]).valid());
        assertFalse(map(20, 10, 0, new int[]{13, 1, 20, 0, 0, 0}).valid());
        assertFalse(map(20, 10, 0, new int[]{13, 1, 0, 10, 0, 0}).valid());
        assertFalse(map(20, 10, 0, new int[]{13, 1, 0, 0, 2, 0}).valid());
        assertFalse(map(20, 10, 0, new int[]{13, 1, 0, 0, 0, 2}).valid());
        assertFalse(map(20, 10, 0, new int[]{58, 1, 0, 0, 0, 0}).valid());
        assertFalse(map(20, 10, 0, new int[]{13, -1, 0, 0, 0, 0}).valid());
        assertFalse(map(20, 10, 0, new int[]{13}).valid());
        assertFalse(map(20, 10, 0, null).valid());
        assertFalse(map(20, 10, 0, new int[]{13, 1, 0, 0, 0, 0, 13, 1, 2, 2, 0, 0}).valid());
        assertFalse(ThorAdventureMap.copyOf(ThorAdventureMap.EMPTY, 1, 2, 2, 0, 1,
                0, 0, 2, 2, new byte[11], new int[0]).valid());
        assertFalse(ThorAdventureMap.copyOf(ThorAdventureMap.EMPTY, 1, 2, 2, 0, 1,
                1, 0, 2, 2, new byte[12], new int[0]).valid());
        assertFalse(ThorAdventureMap.copyOf(ThorAdventureMap.EMPTY, 1, 2, 2, 0, 1,
                0, 0, Integer.MAX_VALUE, 2, new byte[12], new int[0]).valid());
    }

    @Test
    public void markerCountLimitsArePerRosterAndAggregate()
    {
        final int[] heroes = new int[9 * 6];
        for (int i = 0; i < 9; ++i)
        {
            heroes[i * 6] = 13;
            heroes[i * 6 + 1] = i;
        }
        assertFalse(map(4, 4, 0, heroes).valid());
        final int[] towns = new int[65 * 6];
        for (int i = 0; i < 65; ++i)
        {
            towns[i * 6] = 14;
            towns[i * 6 + 1] = i;
        }
        assertFalse(map(4, 4, 0, towns).valid());
        assertFalse(map(4, 4, 0, new int[73 * 6]).valid());
    }

    @Test
    public void viewportOnlyReuseRequiresExactContentIdentityAndCopiesExternalData()
    {
        final byte[] bytes = new byte[24];
        final int[] markers = {13, 42, 1, 1, 0, 1};
        final ThorAdventureMap first = ThorAdventureMap.copyOf(ThorAdventureMap.EMPTY, 7, 4, 2, 0, 2,
                0, 0, 4, 2, bytes, markers);
        bytes[0] = 45;
        markers[1] = 90;
        assertEquals(0, first.rgb[0]);
        assertEquals(42, first.markers[1]);
        final ThorAdventureMap reused = ThorAdventureMap.copyOf(first, 7, 4, 2, 0, 2,
                1, 0, 2, 1, null, new int[0]);
        assertTrue(reused.valid());
        assertSame(first.rgb, reused.rgb);
        assertEquals(1, reused.viewportX);
        assertFalse(ThorAdventureMap.copyOf(first, 8, 4, 2, 0, 2, 0, 0, 4, 2, null, new int[0]).valid());
        assertFalse(ThorAdventureMap.copyOf(first, 7, 2, 4, 0, 2, 0, 0, 2, 4, null, new int[0]).valid());
        assertFalse(ThorAdventureMap.copyOf(first, 7, 4, 2, 1, 2, 0, 0, 4, 2, null, new int[0]).valid());
        assertFalse(ThorAdventureMap.copyOf(ThorAdventureMap.EMPTY, 7, 4, 2, 0, 2, 0, 0, 4, 2, null, new int[0]).valid());
    }

    @Test
    public void rectangularFitLetterboxesAndRoundTripsExactTileCenters()
    {
        for (final int[] size : new int[][]{{120, 60}, {60, 120}, {512, 512}, {1, 1}})
        {
            final ThorMapTransform fit = new ThorMapTransform(size[0], size[1], 10, 20, 610, 620,
                    1, size[0] / 2f, size[1] / 2f);
            assertEquals(fit.screenX(1) - fit.screenX(0), fit.screenY(1) - fit.screenY(0), 0.0001f);
            for (int y = 0; y < size[1]; ++y)
                for (int x = 0; x < size[0]; ++x)
                    assertEquals(y * 512 + x, fit.tileAt(fit.screenX(x + 0.5f), fit.screenY(y + 0.5f)));
            assertEquals(-1, fit.tileAt(fit.screenX(size[0]), fit.screenY(0.5f)));
            assertEquals(-1, fit.tileAt(9, 30));
        }
        final ThorMapTransform wide = new ThorMapTransform(120, 60, 0, 0, 600, 600, 1, 60, 30);
        assertEquals(-1, wide.tileAt(300, 100));
        assertEquals(150, wide.screenY(0), 0.001f);
        assertEquals(-1, wide.tileAt(Float.NaN, 250));
        assertEquals(-1, new ThorMapTransform(0, 0, 0, 0, 1, 1, 1, 0, 0).tileAt(0, 0));
    }

    @Test
    public void detailPanClampsWithoutChangingNativeViewportAndStateRestores()
    {
        final ThorAdventureMap map = map(120, 60, 0, new int[0]);
        final ThorMapViewState state = new ThorMapViewState();
        state.update(map);
        state.setZoom(4);
        state.pan = true;
        final ThorMapTransform start = new ThorMapTransform(120, 60, 0, 0, 600, 600, 4, state.centerX, state.centerY);
        state.panFrom(start, 100000, -100000);
        assertEquals(15, state.centerX, 0.001f);
        assertEquals(45, state.centerY, 0.001f);
        assertEquals(0, map.viewportX);
        final ThorMapViewState restored = state.copy();
        assertEquals(state.modeKey(), restored.modeKey());
        assertEquals(state.centerX, restored.centerX, 0);
        restored.setZoom(1);
        assertFalse(restored.pan);
        restored.setZoom(3);
        assertEquals(1, restored.zoom);
        state.update(map(120, 60, 1, new int[0]));
        assertEquals(60, state.centerX, 0);
        assertEquals(30, state.centerY, 0);
        assertEquals(4, state.zoom);
    }

    @Test
    public void detailRasterViewportMarkersAndInputShareTransform()
    {
        final ThorMapTransform detail = new ThorMapTransform(120, 60, 0, 0, 600, 400, 2, 1000, -1000);
        assertEquals(120, detail.screenX(120) / detail.scale + (-detail.originX / detail.scale), 0.001f);
        final float x = detail.screenX(90.5f);
        final float y = detail.screenY(20.5f);
        assertEquals(20 * 512 + 90, detail.tileAt(x, y));
        assertEquals(100, detail.screenX(100) - detail.screenX(90), 0.001f);
    }

    @Test
    public void markerPrecedenceUniqueSelectedAndLevelBound()
    {
        final ThorMapTransform fit = new ThorMapTransform(20, 10, 0, 0, 400, 200, 1, 10, 5);
        final ThorAdventureMap unique = map(20, 10, 0, new int[]{13, 1, 5, 5, 0, 0, 14, 2, 7, 7, 1, 0});
        assertEquals(0, unique.markerAt(fit, fit.screenX(5.5f), fit.screenY(5.5f), 10));
        assertEquals(-1, unique.markerAt(fit, fit.screenX(7.5f), fit.screenY(7.5f), 10));
        final ThorAdventureMap overlap = map(20, 10, 0, new int[]{13, 1, 5, 5, 0, 0, 14, 2, 5, 5, 0, 0});
        assertEquals(-1, overlap.markerAt(fit, 110, 110, 10));
        final ThorAdventureMap selected = map(20, 10, 0, new int[]{13, 1, 5, 5, 0, 0, 14, 2, 5, 5, 0, 1});
        assertEquals(6, selected.markerAt(fit, 110, 110, 10));
        final ThorAdventureMap both = map(20, 10, 0, new int[]{13, 1, 5, 5, 0, 1, 14, 2, 5, 5, 0, 1});
        assertEquals(-1, both.markerAt(fit, 110, 110, 10));
    }

    @Test
    public void gestureBindsRevisionSessionPointerLevelModeAndCancelsOutside()
    {
        final ThorMapTransform fit = new ThorMapTransform(20, 10, 0, 0, 400, 200, 1, 10, 5);
        final ThorMapGesture gesture = new ThorMapGesture();
        for (int invalid = 0; invalid < 7; ++invalid)
        {
            gesture.begin(7, 8, 3, 0, 2, -1, 100, 100, fit);
            assertTrue(gesture.active());
            assertFalse(gesture.matches(invalid == 0 ? 9 : 7, invalid == 1 ? 9 : 8,
                    invalid == 2 ? 4 : 3, invalid == 3 ? 2 : 1, invalid == 4 ? 1 : 0,
                    invalid == 5 ? 4 : 2, invalid != 6));
            assertFalse(gesture.active());
            assertFalse(gesture.matches(7, 8, 3, 1, 0, 2, true));
        }
        gesture.begin(7, 8, 3, 0, 2, -1, 100, 100, fit);
        gesture.move(105, 105, 10);
        assertFalse(gesture.moved());
        gesture.move(200, 100, 10);
        assertTrue(gesture.moved());
        assertTrue(gesture.matches(7, 8, 3, 1, 0, 2, true));
        gesture.move(401, 100, 10);
        assertFalse(gesture.active());
        gesture.begin(7, 8, 3, 0, 2, -1, -1, 100, fit);
        assertFalse(gesture.active());
        gesture.begin(7, 8, 3, 0, 2, 0, 100, 100, fit);
        gesture.cancel();
        assertFalse(gesture.active());
    }

    @Test
    public void fixedControlsHaveLocalizedLabels()
    {
        for (int control = 0; control < 7; ++control)
            assertTrue(ThorMapControls.label(control) != 0);
        assertEquals(R.string.thor_map_navigate, ThorMapControls.label(3));
        assertEquals(R.string.thor_map_pan, ThorMapControls.label(4));
    }

    private ThorMapGesture.Release release(final ThorMapGesture gesture, final ThorAdventureMap map,
            final boolean pan, final float x, final float y, final int control, final long mask)
    {
        return gesture.release(7, 8, 3, 1, map.level, pan ? 5 : 4, true,
                x, y, control, map, pan, mask, 10, 10);
    }

    @Test
    public void releaseSubmitsOneCenterRequestAndDragNeverSelectsEndMarker()
    {
        final ThorAdventureMap map = map(20, 10, 0, new int[]{13, 42, 10, 5, 0, 1});
        final ThorMapTransform fit = new ThorMapTransform(20, 10, 0, 0, 400, 200, 1, 10, 5);
        final ThorMapGesture gesture = new ThorMapGesture();
        gesture.begin(7, 8, 3, 0, 4, -1, 10, 10, fit);
        gesture.move(210, 110, 10);
        final long mask = ThorActionIds.maskFor(58) | ThorActionIds.maskFor(13);
        final ThorMapGesture.Release first = release(gesture, map, false, 210, 110, -1, mask);
        assertEquals(58, first.action);
        assertEquals(5 * 512 + 10, first.target);
        assertEquals(-1, first.localControl);
        assertEquals(0, release(gesture, map, false, 210, 110, -1, mask).action);
        assertFalse(gesture.active());
    }

    @Test
    public void panDragIsLocalButPanAndNavigateTapsStillSelectOrCenter()
    {
        final ThorMapTransform fit = new ThorMapTransform(20, 10, 0, 0, 400, 200, 1, 10, 5);
        for (final int markerAction : new int[]{13, 14})
        {
            final ThorAdventureMap map = map(20, 10, 0, new int[]{markerAction, 42, 10, 5, 0, 1});
            final long mask = ThorActionIds.maskFor(58) | ThorActionIds.maskFor(markerAction);
            for (final boolean pan : new boolean[]{false, true})
            {
                final ThorMapGesture gesture = new ThorMapGesture();
                gesture.begin(7, 8, 3, 0, pan ? 5 : 4, -1, 210, 110, fit);
                // Jitter within slop still uses the unchanged raster transform and remains a tap.
                gesture.move(211, 111, 10);
                assertFalse(gesture.moved());
                final ThorMapGesture.Release selected = release(gesture, map, pan, 211, 111, -1, mask);
                assertEquals(markerAction, selected.action);
                assertEquals(42, selected.target);
                gesture.begin(7, 8, 3, 0, pan ? 5 : 4, -1, 50, 50, fit);
                assertEquals(58, release(gesture, map, pan, 50, 50, -1, mask).action);
            }
            final ThorMapGesture gesture = new ThorMapGesture();
            gesture.begin(7, 8, 3, 0, 5, -1, 10, 10, fit);
            gesture.move(210, 110, 10);
            assertEquals(0, release(gesture, map, true, 210, 110, -1, mask).action);
        }
    }

    @Test
    public void releaseControlsAreLocalExceptValidatedMapLevelChange()
    {
        final ThorAdventureMap map = map(20, 10, 0, new int[0]);
        final ThorMapTransform fit = new ThorMapTransform(20, 10, 0, 0, 400, 200, 1, 10, 5);
        for (final int control : new int[]{0, 1, 2, 3, 4, 10, 11, 12, 13})
        {
            final ThorMapGesture gesture = new ThorMapGesture();
            gesture.begin(7, 8, 3, 0, 4, control, 100, 100, fit);
            final ThorMapGesture.Release result = release(gesture, map, false, 100, 100, control, -1L);
            assertEquals(control, result.localControl);
            assertEquals(0, result.action);
        }
        final ThorMapGesture gesture = new ThorMapGesture();
        gesture.begin(7, 8, 3, 0, 4, 6, 100, 100, fit);
        final ThorMapGesture.Release level = release(gesture, map, false, 100, 100, 6, ThorActionIds.maskFor(59));
        assertEquals(59, level.action);
        assertEquals(1, level.target);
        assertEquals(0, release(gesture, map, false, 100, 100, 6, ThorActionIds.maskFor(59)).action);
        for (final int control : new int[]{5, 6})
        {
            gesture.begin(7, 8, 3, 0, 4, control, 100, 100, fit);
            assertEquals(0, release(gesture, map, false, 100, 100, control, 0).action);
        }
        gesture.begin(7, 8, 3, 0, 4, 5, 100, 100, fit);
        assertEquals(0, release(gesture, map, false, 100, 100, 5, -1L).action);
        gesture.begin(7, 8, 3, 0, 4, 2, 100, 100, fit);
        assertEquals(-1, release(gesture, map, false, 100, 100, 1, -1L).localControl);
    }

    @Test
    public void releaseRejectsStaleCancelledOutsideAndUnavailableRequests()
    {
        final ThorAdventureMap map = map(20, 10, 0, new int[]{13, 42, 10, 5, 0, 1});
        final ThorMapTransform fit = new ThorMapTransform(20, 10, 0, 0, 400, 200, 1, 10, 5);
        final ThorMapGesture gesture = new ThorMapGesture();
        gesture.begin(7, 8, 3, 0, 4, -1, 210, 110, fit);
        assertEquals(58, release(gesture, map, false, 210, 110, -1, ThorActionIds.maskFor(58)).action);
        gesture.begin(7, 8, 3, 0, 4, -1, 210, 110, fit);
        assertEquals(0, release(gesture, map, false, 210, 110, -1, 0).action);
        gesture.begin(7, 8, 3, 0, 4, -1, 210, 110, fit);
        assertEquals(0, release(gesture, map, false, 401, 110, -1, -1L).action);
        gesture.begin(7, 8, 3, 0, 4, -1, 210, 110, fit);
        gesture.cancel();
        assertEquals(0, release(gesture, map, false, 210, 110, -1, -1L).action);
        gesture.begin(7, 8, 3, 0, 4, -1, 210, 110, fit);
        assertEquals(0, gesture.release(9, 8, 3, 1, 0, 4, true, 210, 110, -1, map, false, -1L, 10, 10).action);
        assertEquals(0, release(gesture, map, false, 210, 110, -1, -1L).action);
    }

    @Test
    public void actionsRemainWithinMaskBudgetAndTileTargetsAreBounded()
    {
        assertEquals(58, ThorActionIds.ADVENTURE_CENTER_VIEW);
        assertEquals(59, ThorActionIds.ADVENTURE_SET_MAP_LEVEL);
        assertEquals(64, ThorActionIds.MAX_ACTION_ID);
        assertFalse(ThorHapticState.isEligible(ThorContextIds.ADVENTURE_MAP, 58));
        assertFalse(ThorHapticState.isEligible(ThorContextIds.ADVENTURE_MAP, 59));
        assertFalse(ThorHapticState.isEligible(ThorContextIds.ADVENTURE_MAP, 13));
        assertFalse(ThorHapticState.isEligible(ThorContextIds.ADVENTURE_MAP, 14));
        assertEquals(1L << 57, ThorActionIds.maskFor(58));
        assertEquals(1L << 58, ThorActionIds.maskFor(59));
        assertEquals(1L << 59, ThorActionIds.maskFor(60));
        assertEquals(1L << 60, ThorActionIds.maskFor(61));
        assertEquals(524287, ThorAdventureMap.encodeTarget(511, 511, 1));
        assertEquals(-1, ThorAdventureMap.encodeTarget(512, 0, 0));
        assertEquals(-1, ThorAdventureMap.encodeTarget(0, -1, 0));
        assertEquals(-1, ThorAdventureMap.encodeTarget(0, 0, 2));
    }

    private ThorAdventureMap objects(final int[] data, final String[] labels)
    {
        return ThorAdventureMap.copyOf(ThorAdventureMap.EMPTY, 1, 20, 10, 0, 2,
                0, 0, 20, 10, new byte[600], new int[0], data, labels, false);
    }

    @Test
    public void objectPayloadBoundsAndImmutableCopy()
    {
        final int[] data = {1, 2, 2, 0, 1};
        final String[] labels = {"Resource"};
        final ThorAdventureMap map = objects(data, labels);
        assertTrue(map.valid());
        data[1] = 19; labels[0] = "changed";
        assertEquals(2, map.objects[1]); assertEquals("Resource", map.objectLabels[0]);
        assertFalse(objects(new int[]{1, 20, 2, 0, 1}, new String[]{"X"}).valid());
        assertFalse(objects(new int[]{1, 2, 2, 1, 1}, new String[]{"X"}).valid());
        assertFalse(objects(new int[]{1, 2, 2, 0, 6}, new String[]{"X"}).valid());
        assertFalse(objects(new int[]{1, 2, 2, 0, 1, 1, 3, 2, 0, 1}, new String[]{"X", "Y"}).valid());
        assertFalse(objects(new int[]{2, 2, 2, 0, 1, 1, 3, 2, 0, 1}, new String[]{"X", "Y"}).valid());
        assertFalse(objects(new int[]{1}, new String[]{"X"}).valid());
        assertFalse(objects(new int[]{1, 2, 2, 0, 1}, new String[]{""}).valid());
        assertFalse(objects(new int[]{1, 2, 2, 0, 1}, new String[]{"a\0b"}).valid());
        assertFalse(ThorAdventureMap.objectsBounded(new int[1025 * 5], new String[1025]));
        assertFalse(ThorAdventureMap.objectsBounded(new int[5], new String[]{"\ud83d"}));
        assertFalse(ThorAdventureMap.objectsBounded(new int[5], new String[]{"\ude00"}));
        assertFalse(ThorAdventureMap.objectsBounded(new int[5], new String[]{"日".repeat(86)}));
        assertTrue(ThorAdventureMap.objectsBounded(new int[5], new String[]{"😀".repeat(64)}));
    }

    @Test
    public void clustersUseTransformedCentersAndFiltersAtAllZooms()
    {
        final ThorAdventureMap map = objects(new int[]{1, 2, 2, 0, 1, 2, 3, 2, 0, 2},
                new String[]{"Resource", "Mine"});
        for (int zoom : new int[]{1, 2, 4})
        {
            final ThorMapTransform transform = new ThorMapTransform(20, 10, 0, 0, 200, 100, zoom, 3, 3);
            final ThorMapInspection clusters = new ThorMapInspection(map, transform, 8);
            assertEquals(zoom == 1 ? 1 : 2, clusters.size);
            if (zoom == 1) { assertEquals(2, clusters.count[0]); assertEquals(0, clusters.row[0]); }
            final ThorMapInspection filtered = new ThorMapInspection(map, transform, 8, 2);
            assertEquals(1, filtered.size); assertEquals(1, filtered.row[0]);
            assertEquals(transform.screenX(3.5f), filtered.x[0], 0.001f);
            assertEquals(transform.screenY(2.5f), filtered.y[0], 0.001f);
            assertEquals(0, filtered.at(filtered.x[0], filtered.y[0], 10));
        }
    }

    @Test
    public void overlapChainsClusterDeterministicallyAndOffscreenEntriesStayInert()
    {
        final ThorAdventureMap map = objects(new int[]{1, 2, 2, 0, 1, 2, 3, 2, 0, 1, 3, 4, 2, 0, 1},
                new String[]{"A", "B", "C"});
        final ThorMapTransform fit = new ThorMapTransform(20, 10, 0, 0, 200, 100, 1, 10, 5);
        final ThorMapInspection clusters = new ThorMapInspection(map, fit, 8);
        assertEquals(1, clusters.size); assertEquals(3, clusters.count[0]); assertEquals(0, clusters.row[0]);
        assertEquals(35, clusters.x[0], 0.001f);
        final ThorMapTransform pan = new ThorMapTransform(20, 10, 0, 0, 200, 100, 4, 18, 8);
        assertEquals(0, new ThorMapInspection(map, pan, 8).size);
    }

    @Test
    public void inspectionConsumesHeldReleaseAndCancelsOnEveryIdentityBoundary()
    {
        final ThorMapGesture gesture = new ThorMapGesture();
        final ThorMapTransform transform = new ThorMapTransform(20, 10, 0, 0, 200, 100, 1, 10, 5);
        gesture.begin(1, 2, 3, 0, 0, -1, 20, 20, transform);
        assertTrue(gesture.inspect(1, 2, 3, 1, 0, 0, true, 20, 20, 5, 500));
        assertFalse(gesture.active());
        assertFalse(gesture.inspect(1, 2, 3, 1, 0, 0, true, 20, 20, 5, 800));
        final long[][] changes = {{2,2,3,1,0,0,1},{1,3,3,1,0,0,1},{1,2,4,1,0,0,1},
                {1,2,3,2,0,0,1},{1,2,3,1,1,0,1},{1,2,3,1,0,1,1},{1,2,3,1,0,0,0}};
        for (long[] c : changes)
        {
            gesture.begin(1, 2, 3, 0, 0, -1, 20, 20, transform);
            assertFalse(gesture.inspect(c[0], c[1], (int)c[2], (int)c[3], (int)c[4], (int)c[5],
                    c[6] == 1, 20, 20, 5, 800)); assertFalse(gesture.active());
        }
        gesture.begin(1, 2, 3, 0, 0, -1, 20, 20, transform);
        assertFalse(gesture.inspect(1, 2, 3, 1, 0, 0, true, 40, 20, 5, 800));
        gesture.cancel(); assertFalse(gesture.active());
        gesture.begin(1, 2, 3, 0, 0, 7, 20, 20, transform);
        assertFalse(gesture.inspect(1, 2, 3, 1, 0, 0, true, 20, 20, 5, 800));
    }

    @Test
    public void withdrawalAndChangedInformationReplaceSnapshotWithoutPixelChurn()
    {
        final ThorAdventureMap map = objects(new int[]{1, 2, 2, 0, 1}, new String[]{"Resource"});
        final ThorAdventureMap changed = ThorAdventureMap.copyOf(map, 1, 20, 10, 0, 2, 0, 0, 20, 10,
                null, new int[0], new int[]{1, 3, 2, 0, 1}, new String[]{"Visited"}, false);
        assertSame(map.rgb, changed.rgb); assertEquals("Visited", changed.objectLabels[0]);
        final ThorAdventureMap withdrawn = ThorAdventureMap.copyOf(changed, 1, 20, 10, 0, 2, 0, 0, 20, 10,
                null, new int[0], new int[0], new String[0], false);
        assertTrue(withdrawn.valid()); assertEquals(0, withdrawn.objectLabels.length);
    }
    private int[] routeHeader(final int state, final int flags, final int count)
    {
        return new int[]{42, state, flags, 20, 10, 2, 1, 2, 0, 3, 2, 0, 200, 1500, 1, 1200, count};
    }

    private int[] routeNodes()
    {
        return new int[]{1, 2, 0, 0, 200, 0, 0, 2, 2, 0, 0, 100, 0, 3, 3, 2, 0, 1, 1200, 0, 3};
    }

    @Test
    public void routeSnapshotValidatesGeometryIdentityOrderingAndCopiesAllArrays()
    {
        final int[] header = routeHeader(2, 3, 3), nodes = routeNodes();
        final ThorAdventureRoute route = ThorAdventureRoute.copyOf(header, nodes);
        assertTrue(route.valid()); assertTrue(route.preview()); assertEquals(3, route.size());
        header[0] = 7; nodes[0] = 9;
        assertEquals(42, route.value(0)); assertEquals(1, route.node(0, 0));
        assertTrue(route.fits(map(20, 10, 0, new int[0])));
        assertFalse(route.fits(map(10, 20, 0, new int[0])));
        assertFalse(ThorAdventureRoute.copyOf(new int[0], new int[0]).valid());
        assertFalse(ThorAdventureRoute.copyOf(null, null).valid());
        assertFalse(ThorAdventureRoute.copyOf(routeHeader(2, 3, 3), new int[4097 * 7]).valid());
        for (final int[] malformed : new int[][]{{0,-2},{1,12},{2,64},{3,513},{5,3},{6,20},{8,2},{9,20},{12,-1},{14,256},{16,2}})
        {
            final int[] bad = routeHeader(2, 3, 3); bad[malformed[0]] = malformed[1];
            assertFalse(ThorAdventureRoute.copyOf(bad, routeNodes()).valid());
        }
        for (final int[] malformed : new int[][]{{0,2},{2,2},{3,-1},{4,-1},{5,5},{6,10},{14,19},{17,-1}})
        {
            final int[] bad = routeNodes(); bad[malformed[0]] = malformed[1];
            assertFalse(ThorAdventureRoute.copyOf(routeHeader(2, 3, 3), bad).valid());
        }
        final int[] idle = routeHeader(1, 0, 0);
        idle[9] = idle[10] = idle[11] = idle[14] = idle[15] = -1;
        assertTrue(ThorAdventureRoute.copyOf(idle, new int[0]).valid());
        idle[0] = -1; idle[1] = 0; idle[6] = idle[7] = idle[8] = -1;
        idle[12] = idle[13] = 0;
        assertTrue(ThorAdventureRoute.copyOf(idle, new int[0]).valid());
        for (final int moving : new int[]{5, 6})
        {
            final int[] awaitingAck = routeHeader(moving, moving == 5 ? 8 : 0, 0);
            awaitingAck[14] = awaitingAck[15] = -1;
            assertTrue(ThorAdventureRoute.copyOf(awaitingAck, new int[0]).valid());
        }
    }

    @Test
    public void routeRenderEdgesNeverInventPortalLayerOrMapLevelSegments()
    {
        ThorAdventureRoute route = ThorAdventureRoute.copyOf(routeHeader(2, 3, 3), routeNodes());
        assertTrue(route.connects(1, 0)); assertTrue(route.connects(2, 0));
        assertFalse(route.connects(0, 0)); assertFalse(route.connects(1, 1));
        for (int action = 7; action <= 9; ++action)
        {
            final int[] nodes = routeNodes(); nodes[13] = action;
            route = ThorAdventureRoute.copyOf(routeHeader(2, 3, 3), nodes);
            assertTrue(route.valid()); assertFalse(route.connects(1, 0));
        }
        for (final int[] special : new int[][]{{7,12},{9,1},{12,1}})
        {
            final int[] nodes = routeNodes(); nodes[special[0]] = special[1];
            route = ThorAdventureRoute.copyOf(routeHeader(2, 3, 3), nodes);
            assertTrue(route.valid()); assertFalse(route.connects(1, 0));
        }
        final int[] header = routeHeader(2, 35, 4097);
        header[3] = header[4] = 512;
        final int[] prefix = new int[4096 * 7];
        for (int i = 0; i < prefix.length; i += 7)
        {
            prefix[i] = 1; prefix[i + 1] = 2; prefix[i + 4] = 200; prefix[i + 6] = 3;
        }
        route = ThorAdventureRoute.copyOf(header, prefix);
        assertTrue(route.valid()); assertTrue(route.allows(ThorAdventureRoute.TRUNCATED));
        assertEquals(64, ThorMapControls.routeAction(20, map(512, 512, 0, new int[0]), route, Long.MIN_VALUE));
        assertEquals(1, ThorMapControls.routeTarget(20));
        header[2] = 3;
        assertFalse(ThorAdventureRoute.copyOf(header, prefix).valid());
    }

    @Test
    public void routeStateWithdrawsOnContextRevisionAndRestoresOnlyCurrentImmutableSnapshot()
    {
        final ThorAdventureRoute route = ThorAdventureRoute.copyOf(routeHeader(2, 3, 3), routeNodes());
        final ThorAdventureRouteState state = new ThorAdventureRouteState();
        state.updateContext(7, ThorContextIds.ADVENTURE_MAP);
        assertFalse(state.publish(6, route)); assertFalse(state.current().valid());
        assertTrue(state.publish(7, route)); assertSame(route, state.current());
        // Recreated display may take this immutable state, never a gesture from its predecessor.
        state.updateContext(7, ThorContextIds.ADVENTURE_MAP); assertSame(route, state.current());
        state.updateContext(8, ThorContextIds.ADVENTURE_MAP); assertFalse(state.current().valid());
        assertFalse(state.publish(7, route)); assertTrue(state.publish(8, route));
        state.updateContext(9, ThorContextIds.HERO_WINDOW); assertFalse(state.current().valid());
        assertFalse(state.publish(9, route));
        state.updateContext(10, ThorContextIds.ADVENTURE_MAP); assertFalse(state.current().valid());
        assertTrue(state.publish(10, route)); assertTrue(state.publish(10, ThorAdventureRoute.EMPTY));
        assertFalse(state.current().valid());
    }

    private ThorMapGesture.Release movementRelease(final ThorMapGesture gesture, final ThorAdventureMap map,
            final boolean plan, final int control, final float x, final float y,
            final ThorAdventureRoute route, final long mask, final long held)
    {
        return gesture.release(7, 8, 3, 1, map.level, 4, true, x, y, control,
                map, false, plan, route, mask, 10, 10, held);
    }

    @Test
    public void planEveryTileIncludingHeroMarkersPreviewsWhileNavigateStillSelects()
    {
        final ThorAdventureMap map = map(20, 10, 0, new int[]{13, 42, 10, 5, 0, 1});
        final ThorMapTransform fit = new ThorMapTransform(20, 10, 0, 0, 400, 200, 1, 10, 5);
        final ThorMapGesture gesture = new ThorMapGesture();
        final long mask = ThorActionIds.maskFor(63) | ThorActionIds.maskFor(58) | ThorActionIds.maskFor(13);
        gesture.begin(7, 8, 3, 0, 4, -1, 50, 50, fit);
        ThorMapGesture.Release result = movementRelease(gesture, map, true, -1, 50, 50, ThorAdventureRoute.EMPTY, mask, 100);
        assertEquals(63, result.action); assertEquals(2 * 512 + 2, result.target);
        gesture.begin(7, 8, 3, 0, 4, -1, 210, 110, fit);
        result = movementRelease(gesture, map, true, -1, 210, 110, ThorAdventureRoute.EMPTY, mask, 100);
        assertEquals(63, result.action); assertEquals(5 * 512 + 10, result.target);
        gesture.begin(7, 8, 3, 0, 4, -1, 210, 110, fit);
        result = movementRelease(gesture, map, false, -1, 210, 110, ThorAdventureRoute.EMPTY, mask, 100);
        assertEquals(13, result.action); assertEquals(42, result.target);
        gesture.begin(7, 8, 3, 0, 4, -1, 50, 50, fit);
        assertEquals(0, movementRelease(gesture, map, true, -1, 80, 50, ThorAdventureRoute.EMPTY, mask, 100).action);
        gesture.begin(7, 8, 3, 0, 4, -1, 50, 50, fit);
        assertEquals(0, movementRelease(gesture, map, true, -1, 50, 50, ThorAdventureRoute.EMPTY, mask, 500).action);
        gesture.begin(7, 8, 3, 0, 4, -1, 50, 50, fit);
        assertEquals(58, movementRelease(gesture, map, false, -1, 50, 50, ThorAdventureRoute.EMPTY, mask, 100).action);
        gesture.begin(7, 8, 3, 0, 4, -1, 50, 50, fit);
        assertEquals(0, movementRelease(gesture, map, true, -1, 50, 50, ThorAdventureRoute.EMPTY, 0, 100).action);
    }

    @Test
    public void routeCommandsRequireNativeFlagSignedMaskSameControlAndFreshTap()
    {
        final ThorAdventureMap map = map(20, 10, 0, new int[0]);
        final ThorMapTransform fit = new ThorMapTransform(20, 10, 0, 0, 400, 200, 1, 10, 5);
        final ThorMapGesture gesture = new ThorMapGesture();
        final long mask = Long.MIN_VALUE | ThorActionIds.maskFor(6);
        assertTrue(mask < 0); assertEquals(Long.MIN_VALUE, ThorActionIds.maskFor(64));
        assertEquals(1L << 62, ThorActionIds.maskFor(63)); assertEquals(0L, ThorActionIds.maskFor(65));
        for (int control = 20; control <= 24; ++control)
        {
            final int state = control <= 21 ? 2 : control == 23 ? 5 : 4;
            final int flag = control == 24 ? 16 : 1 << (control - 20);
            final ThorAdventureRoute route = ThorAdventureRoute.copyOf(routeHeader(state, flag, 3), routeNodes());
            assertTrue(route.valid());
            assertEquals(control == 24 ? 6 : 64, ThorMapControls.routeAction(control, map, route, mask));
            // A different semantic action must not enable this control, even with a valid route.
            final long wrongAction = ThorActionIds.maskFor(control == 24 ? 64 : 6);
            assertEquals(0, ThorMapControls.routeAction(control, map, route, wrongAction));
            assertEquals(0, ThorMapControls.routeAction(control, map(21, 10, 0, new int[0]), route, mask));
            assertEquals(0, ThorMapControls.routeAction(19, map, route, mask));
            assertEquals(0, ThorMapControls.routeAction(25, map, route, mask));
            gesture.begin(7, 8, 3, 0, 4, control, 50, 50, fit);
            final ThorMapGesture.Release result = movementRelease(gesture, map, false, control, 50, 50, route, mask, 100);
            assertEquals(control == 24 ? 6 : 64, result.action);
            assertEquals(control == 24 ? -1 : control - 19, result.target);
            assertEquals(0, movementRelease(gesture, map, false, control, 50, 50, route, mask, 100).action);
            for (int invalid = 0; invalid < 5; ++invalid)
            {
                gesture.begin(7, 8, 3, 0, 4, control, 50, 50, fit);
                final ThorMapGesture.Release rejected = movementRelease(gesture, map, false,
                        invalid == 0 ? 19 : control, invalid == 1 ? 80 : 50, 50,
                        invalid == 2 ? ThorAdventureRoute.EMPTY : route, invalid == 3 ? 0 : mask,
                        invalid == 4 ? 500 : 100);
                assertEquals(0, rejected.action);
            }
        }
        final ThorAdventureRoute disabled = ThorAdventureRoute.copyOf(routeHeader(2, 0, 3), routeNodes());
        for (int control = 20; control <= 24; ++control)
        {
            gesture.begin(7, 8, 3, 0, 4, control, 50, 50, fit);
            assertEquals(0, movementRelease(gesture, map, false, control, 50, 50, disabled, mask, 100).action);
        }
    }

    @Test
    public void movementControlsFitMeasuredDisplayWithoutTabMapOrControlOverlap()
    {
        assertTrue(ThorMapControls.MAP_BOTTOM - ThorMapControls.MAP_TOP > 0.48f);
        assertTrue(ThorMapControls.MAP_BOTTOM_WITH_ACTIONS - ThorMapControls.MAP_TOP > 0.36f);
        for (int columns = 1; columns <= 6; ++columns)
        {
            float previousRight = 0f;
            for (int column = 0; column < columns; ++column)
            {
                final float[] toolbar = ThorMapControls.bounds(column, columns, false, false, 1080, 1240);
                final float[] compact = ThorMapControls.bounds(column, columns, false, true, 1080, 1240);
                final float[] route = ThorMapControls.bounds(column, columns, true, false, 1080, 1240);
                assertTrue(toolbar[0] >= previousRight && toolbar[2] <= 1080);
                assertTrue(toolbar[2] - toolbar[0] >= 150);
                assertTrue(toolbar[3] - toolbar[1] >= 130);
                assertTrue(toolbar[1] >= 1240 * (ThorAdventureLayout.DIVIDER
                        + (1f - ThorAdventureLayout.DIVIDER) * ThorAdventureLayout.TAB_END));
                assertTrue(toolbar[3] < 1240 * ThorMapControls.MAP_TOP);
                assertTrue(compact[1] > 1240 * ThorMapControls.MAP_FIRST_DIVIDER);
                assertTrue(compact[3] < 1240 * ThorMapControls.mapTop(true));
                assertEquals(toolbar[3] - toolbar[1], compact[3] - compact[1], 0.01f);
                assertTrue(route[1] > 1240 * ThorMapControls.MAP_BOTTOM_WITH_ACTIONS);
                assertTrue(route[3] < 1240 * 0.96f);
                previousRight = toolbar[2];
            }
        }
        final ThorMapViewState view = new ThorMapViewState();
        final int navigate = view.modeKey(); view.plan = true;
        assertNotEquals(navigate, view.modeKey()); assertTrue(view.copy().plan);
        view.plan = false; view.pan = true;
        assertNotEquals(navigate, view.modeKey());
    }

    @Test
    public void mapFirstToggleRequiresReleaseOverTheSameControlAndStaysLocal()
    {
        final ThorAdventureMap map = map(36, 36, 0, new int[0]);
        final ThorMapGesture gesture = new ThorMapGesture();
        final ThorMapTransform transform = new ThorMapTransform(map.width, map.height, 0, 0, 400, 400, 1, 0, 0);
        final int toggle = ThorMapControls.TOGGLE_MAP_FIRST;
        gesture.begin(7, 8, 3, map.level, 4, toggle, 30, 40, transform);
        final ThorMapGesture.Release accepted = release(gesture, map, false, 30, 40, toggle, 0L);
        assertEquals(toggle, accepted.localControl);
        assertEquals(ThorActionIds.NONE, accepted.action);
        gesture.begin(7, 8, 3, map.level, 4, toggle, 30, 40, transform);
        assertEquals(-1, release(gesture, map, false, 30, 40, -1, 0L).localControl);
    }

    @Test
    public void dashboardCardsAndCommandsStayOutsideMapAndRouteButtons()
    {
        for (boolean route : new boolean[]{false, true})
        {
            float bottom = route ? ThorMapControls.MAP_BOTTOM_WITH_ACTIONS : ThorMapControls.MAP_BOTTOM;
            for (int id = 30; id <= 44; ++id)
            {
                if (id == 38 || id == 39)
                {
                    assertFalse(ThorAdventureDashboard.isControl(id));
                    continue;
                }
                float[] box = ThorAdventureDashboard.bounds(id, route);
                assertTrue(box[0] >= 0 && box[2] <= 1 && box[2] > box[0]);
                assertTrue(box[1] >= ThorMapControls.mapTop(true) && box[3] <= bottom && box[3] > box[1]);
                assertTrue(box[2] <= ThorAdventureDashboard.MAP_LEFT || box[0] >= ThorAdventureDashboard.MAP_RIGHT);
                for (int other = 30; other < id; ++other)
                    if (ThorAdventureDashboard.isControl(other))
                    {
                        float[] b = ThorAdventureDashboard.bounds(other, route);
                        assertTrue(box[0] >= b[2] || box[2] <= b[0] || box[1] >= b[3] || box[3] <= b[1]);
                    }
            }
        }
    }

    @Test
    public void dashboardUsesCurrentStableIdAndDecorativeKeysOnly()
    {
        long[] keys = {ThorVisualAssetKey.forHeroPortrait(7), ThorVisualAssetKey.forCreature(7)};
        int[] mana = {15, 20, 0, 0};
        ThorHeroRoster heroes = ThorHeroRoster.copyOf(new int[]{89, 42}, new String[]{"One", "Two"},
                new int[]{200, 0}, new int[]{300, 300}, new int[]{1, 2}, keys, mana);
        keys[0] = 0;
        mana[0] = 0;
        assertTrue(heroes.referencesPortrait(ThorVisualAssetKey.forHeroPortrait(7)));
        assertFalse(heroes.referencesPortrait(0));
        assertEquals(0, heroes.portraits[1]);
        assertEquals(15, heroes.mana[0]);
        assertSame(ThorHeroRoster.EMPTY, ThorHeroRoster.copyOf(heroes.ids, heroes.names, heroes.movement,
                heroes.maximum, heroes.flags, keys, new int[3]));
        assertEquals(0f, ThorAdventureDashboard.fraction(20, 0), 0);
        assertEquals(1f, ThorAdventureDashboard.fraction(50, 20), 0);
        assertEquals(.75f, ThorAdventureDashboard.fraction(15, 20), 0);
        long mask = ThorActionIds.maskFor(ThorActionIds.SELECT_HERO);
        int card = ThorAdventureDashboard.HERO + 1;
        ThorMapGesture gesture = new ThorMapGesture();
        ThorAdventureMap map = map(36, 36, 0, new int[0]);
        ThorMapTransform transform = new ThorMapTransform(36, 36, 100, 0, 400, 400, 1, 0, 0);
        gesture.begin(7, 8, 3, 0, 4, card, 30, 40, transform);
        int control = release(gesture, map, false, 30, 40, card, mask).localControl;
        ThorMapGesture.Release request = ThorAdventureDashboard.request(control, heroes, mask);
        assertEquals(ThorActionIds.SELECT_HERO, request.action);
        assertEquals(42, request.target);
        assertSame(ThorMapGesture.Release.NONE, ThorAdventureDashboard.request(control, heroes, 0));
        assertSame(ThorMapGesture.Release.NONE, ThorAdventureDashboard.request(card + 1, heroes, mask));
        assertSame(ThorMapGesture.Release.NONE, release(gesture, map, false, 30, 40, card, mask));
        gesture.begin(7, 8, 3, 0, 4, card, 30, 40, transform);
        assertSame(ThorMapGesture.Release.NONE, release(gesture, map, false, 30, 40, card - 1, mask));
        gesture.begin(6, 8, 3, 0, 4, card, 30, 40, transform);
        assertSame(ThorMapGesture.Release.NONE, release(gesture, map, false, 30, 40, card, mask));
    }

    @Test
    public void dashboardCommandsRespectMasksAndFullDeckRemainsReachableWithoutTerrain()
    {
        int[] actions = {ThorActionIds.NEXT_HERO, ThorActionIds.TOGGLE_HERO_SLEEP, ThorActionIds.END_TURN};
        int i = 0;
        for (int control : new int[]{ThorAdventureDashboard.NEXT, ThorAdventureDashboard.SLEEP, ThorAdventureDashboard.END})
        {
            int action = actions[i++];
            assertFalse(ThorAdventureDashboard.enabled(control, ThorHeroRoster.EMPTY, 0, true));
            ThorMapGesture.Release request = ThorAdventureDashboard.request(control, ThorHeroRoster.EMPTY,
                    ThorActionIds.maskFor(action));
            assertEquals(action, request.action);
            assertEquals(ThorActionIds.NO_TARGET, request.target);
        }
        assertFalse(ThorAdventureDashboard.enabled(ThorAdventureDashboard.SPELLS, ThorHeroRoster.EMPTY, -1, false));
        assertTrue(ThorAdventureDashboard.enabled(ThorAdventureDashboard.SPELLS, ThorHeroRoster.EMPTY, 0, true));
        assertTrue(ThorAdventureDashboard.enabled(ThorAdventureDashboard.TOWNS, ThorHeroRoster.EMPTY, 0, false));
        ThorMapGesture gesture = new ThorMapGesture();
        int toggle = ThorMapControls.TOGGLE_MAP_FIRST;
        gesture.begin(7, 8, 3, ThorAdventureMap.EMPTY.level, 4, toggle, 30, 40, null);
        assertEquals(toggle, release(gesture, ThorAdventureMap.EMPTY, false, 30, 40, toggle, 0).localControl);
    }
}
