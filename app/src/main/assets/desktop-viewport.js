// Rocky Speed Browser: desktop layout only. No credentials, bridge, storage or network.
// Runs only in explicitly desktop-enabled tabs before page scripts, if supported.
(() => {
    'use strict';
    if (window.top !== window || !/^https?:$/.test(location.protocol)) return;
    if (document.contentType !== 'text/html') return;
    const target = 'width=1280';
    let remaining = 12, observedHead = null, stopped = false;
    let observer = null, timer = null;
    const stop = () => {
        if (stopped) return;
        stopped = true;
        if (observer) observer.disconnect();
        if (timer !== null) clearTimeout(timer);
        document.removeEventListener('DOMContentLoaded', finish);
    };
    const apply = () => {
        if (stopped || remaining <= 0) { stop(); return; }
        const head = document.head;
        if (!head) return;
        if (observer && observedHead !== head) {
            observer.disconnect();
            observer.observe(head, {subtree:true, childList:true, attributes:true, attributeFilter:['name','content']});
            observedHead = head;
        }
        // Only viewport metadata in the top-level head; never look at body/form values.
        const metas = head.querySelectorAll('meta[name="viewport" i]');
        if (metas.length > 32) { stop(); return; }
        if (!metas.length) {
            const meta = document.createElement('meta');
            meta.setAttribute('name', 'viewport');
            meta.setAttribute('content', target);
            head.appendChild(meta);
            remaining--;
        } else {
            for (const meta of metas) {
                if (meta.getAttribute('content') !== target) {
                    if (remaining <= 0) { stop(); return; }
                    meta.setAttribute('content', target);
                    remaining--;
                }
            }
        }
        if (remaining <= 0) stop();
    };
    function finish() { apply(); stop(); }
    observer = new MutationObserver(apply);
    observer.observe(document, {subtree:true, childList:true});
    document.addEventListener('DOMContentLoaded', finish, {once:true});
    timer = setTimeout(finish, 4000);
    apply();
    if (document.readyState !== 'loading') finish();
})();
