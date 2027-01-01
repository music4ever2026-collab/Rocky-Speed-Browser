package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class GeckoFullscreenStateTest {
    @Test public void onlySelectedEligibleSessionMayOwnFullscreen() {
        GeckoFullscreenState<Object> state = new GeckoFullscreenState<>();
        Object foreground = new Object(), background = new Object();
        assertFalse(state.begin(background, foreground, true));
        assertFalse(state.begin(foreground, foreground, false));
        assertFalse(state.begin(null, null, true));
        assertNull(state.owner());
        assertTrue(state.begin(foreground, foreground, true));
        assertSame(foreground, state.owner());
    }
    @Test public void duplicateEnterDoesNotReplaceOwnerOrWindowState() {
        GeckoFullscreenState<Object> state = new GeckoFullscreenState<>();
        Object first = new Object(), second = new Object();
        assertTrue(state.begin(first, first, true));
        assertFalse(state.begin(first, first, true));
        assertFalse(state.begin(second, second, true));
        assertSame(first, state.owner());
    }
    @Test public void backgroundOrLateExitCannotClearAnotherSession() {
        GeckoFullscreenState<Object> state = new GeckoFullscreenState<>();
        Object first = new Object(), second = new Object();
        assertTrue(state.begin(first, first, true));
        assertTrue(state.end(first));
        assertTrue(state.begin(second, second, true));
        assertFalse(state.end(first));
        assertFalse(state.end(null));
        assertSame(second, state.owner());
    }
    @Test public void userExitAndEngineExitAreIdempotent() {
        GeckoFullscreenState<Object> state = new GeckoFullscreenState<>();
        Object tab = new Object();
        assertTrue(state.begin(tab, tab, true));
        assertTrue(state.end(tab));
        assertFalse(state.end(tab));
        assertNull(state.owner());
        assertTrue(state.begin(tab, tab, true));
    }
}
