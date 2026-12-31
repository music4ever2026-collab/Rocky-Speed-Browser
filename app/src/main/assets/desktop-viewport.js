// Rocky Speed Browser: desktop layout only. No bridge, storage, network or form reads.
(() => {
    'use strict';
    if (window.top !== window || !/^https?:$/.test(location.protocol) || document.contentType !== 'text/html') return;
    const target = 'width=1280';
    const key = Symbol.for('rocky.desktop.viewport.v2');
    const refreshEvent = 'rocky-desktop-viewport-refresh', offEvent = 'rocky-desktop-viewport-off';
    if (window[key]) { window.dispatchEvent(new Event(refreshEvent)); return; }
    window[key] = true;
    let head = null, root = null, paused = false, disabled = false, timer = null;
    let changes = [];
    const originals = new Map(), inserted = new Set();
    function viewport(meta) {
        return meta && meta.localName === 'meta' && (meta.getAttribute('name') || '').toLowerCase() === 'viewport';
    }
    function pause() { paused = true; observer.disconnect(); }
    function allowWrite() {
        const now = performance.now();
        changes = changes.filter(t => now - t < 2000);
        if (changes.length >= 12) { pause(); return false; }
        changes.push(now);
        return true;
    }
    function connect() {
        if (disabled || paused) return;
        observer.disconnect();
        head = document.head; root = document.documentElement;
        if (!head || !root) {
            observer.observe(document, {subtree:true, childList:true});
            return;
        }
        // Only the document shell and HEAD after creation. No observation of body content.
        observer.observe(document, {childList:true});
        observer.observe(root, {childList:true});
        observer.observe(head, {subtree:true, childList:true, attributes:true, attributeFilter:['name','content']});
        if (timer !== null) { clearTimeout(timer); timer = null; }
    }
    function apply() {
        if (disabled || paused) return;
        if (document.head !== head || document.documentElement !== root) connect();
        if (!head) return;
        for (const meta of originals.keys()) if (!head.contains(meta) || !viewport(meta)) originals.delete(meta);
        for (const meta of inserted) if (!head.contains(meta) || !viewport(meta)) inserted.delete(meta);
        const metas = head.querySelectorAll('meta[name="viewport" i]');
        if (metas.length > 32) { pause(); return; }
        if (!metas.length) {
            if (!allowWrite()) return;
            const meta = document.createElement('meta');
            meta.setAttribute('name', 'viewport');meta.setAttribute('content', target);
            inserted.add(meta);head.appendChild(meta);
            return;
        }
        for (const meta of metas) {
            const content = meta.getAttribute('content');
            if (content === target) continue;
            // Do not retain arbitrary large metadata or fight a page that keeps rewriting it.
            if (content !== null && content.length > 1024) { pause(); return; }
            if (!allowWrite()) return;
            if (inserted.has(meta)) inserted.delete(meta);
            originals.set(meta,content);
            meta.setAttribute('content',target);
        }
    }
    function refresh() {
        if (disabled) return;
        if (paused) {
            const now = performance.now();
            changes = changes.filter(t => now - t < 2000);
            if (changes.length > 0) return;
            paused = false;connect();
        }
        apply();
    }
    const observer = new MutationObserver(records => {
        if (disabled || paused) return;
        if (document.head !== head || document.documentElement !== root) { connect();apply();return; }
        if (records.some(r => r.type === 'attributes' && r.target.localName === 'meta' &&
                (r.attributeName === 'name' || viewport(r.target)) ||
                r.type === 'childList' && r.target === head)) apply();
    });
    function off() {
        disabled = true;observer.disconnect();
        if (timer !== null) clearTimeout(timer);
        document.removeEventListener('DOMContentLoaded',refresh);
        window.removeEventListener(refreshEvent,refresh);
        window.removeEventListener(offEvent,off);
        // Best effort restoration on cached/active documents before native reload.
        for (const [meta,content] of originals) {
            if (document.head && document.head.contains(meta) && viewport(meta) && meta.getAttribute('content') === target) {
                if (content === null) meta.removeAttribute('content');else meta.setAttribute('content',content);
            }
        }
        for (const meta of inserted)
            if (document.head && document.head.contains(meta) && viewport(meta) && meta.getAttribute('content') === target) meta.remove();
        originals.clear();inserted.clear();delete window[key];
    }
    window.addEventListener(refreshEvent,refresh);
    window.addEventListener(offEvent,off);
    document.addEventListener('DOMContentLoaded',refresh,{once:true});
    // Limit document-wide observation to the initial parse. Once HEAD exists,
    // the narrow observer remains active for client-side navigation.
    timer = setTimeout(() => { timer = null;if (!document.head) pause();else refresh(); },4000);
    connect();apply();
})();
