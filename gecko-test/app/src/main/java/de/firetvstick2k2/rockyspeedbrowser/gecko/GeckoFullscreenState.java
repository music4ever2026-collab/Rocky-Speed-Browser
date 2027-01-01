package de.firetvstick2k2.rockyspeedbrowser.gecko;

/** In-memory native fullscreen ownership. Identity, never a URL, is the key. */
final class GeckoFullscreenState<T> {
    private T owner;
    T owner() { return owner; }
    boolean begin(T requested, T selected, boolean eligible) {
        if (!eligible || requested == null || requested != selected || owner != null) return false;
        owner = requested;
        return true;
    }
    boolean end(T requested) {
        if (owner == null || owner != requested) return false;
        owner = null;
        return true;
    }
}
