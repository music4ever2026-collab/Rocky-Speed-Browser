const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const script = fs.readFileSync("app/src/main/assets/desktop-viewport.js","utf8");
const mk = (name,content) => ({localName:'meta',attrs:{name,content},getAttribute(k){return this.attrs[k]??null;},setAttribute(k,v){this.attrs[k]=v;},removeAttribute(k){delete this.attrs[k];},remove(){if(this.parent)this.parent.metas.splice(this.parent.metas.indexOf(this),1);}});
function setup({metas=[],headAvailable=true,framed=false,protocol='https:',type='text/html'}={}){
    let cb,done,timer,disconnected=false,time=0,queries=0,created=0;
    const makeHead = ms => ({metas:ms,contains(e){return this.metas.includes(e);},querySelectorAll(q){queries++;assert.equal(q,'meta[name="viewport" i]');return this.metas.filter(e=>e.localName==='meta'&&(e.attrs.name||'').toLowerCase()==='viewport');},appendChild(e){e.parent=this;this.metas.push(e);}});
    const head=makeHead(metas);for(const m of metas)m.parent=head;
    const root={},doc={head:headAvailable?head:null,documentElement:headAvailable?root:null,contentType:type,
        createElement(tag){assert.equal(tag,'meta');created++;return mk('','');},
        addEventListener(n,f){assert.equal(n,'DOMContentLoaded');done=f;},
        removeEventListener(n){assert.equal(n,'DOMContentLoaded');done=null;}};
    const listeners=new Map(),window={addEventListener(n,f){listeners.set(n,f);},removeEventListener(n){listeners.delete(n);},dispatchEvent(e){listeners.get(e.type)?.();}};window.top=framed?{}:window;
    class Event{constructor(type){this.type=type;}}
    class Observer {constructor(f){cb=f;}observe(target,opts){assert.ok(target===doc||target===doc.head||target===doc.documentElement);if(target===doc&&doc.head)assert.equal(opts.subtree,undefined);disconnected=false;}disconnect(){disconnected=true;}}
    const context=vm.createContext({window,document:doc,location:{protocol},MutationObserver:Observer,Event,performance:{now:()=>time},
        setTimeout(f,n){assert.equal(n,4000);timer=f;return 1;},clearTimeout(){timer=null;}});
    const install=()=>vm.runInContext(script,context,{timeout:2000});install();
    return {head,doc,root,makeHead,install,tick:(records=[])=>cb?.(records),metaChanged:meta=>cb?.([{type:'attributes',attributeName:'content',target:meta}]),
        finish:()=>done?.(),off:()=>window.dispatchEvent(new Event('rocky-desktop-viewport-off')),advance:n=>time+=n,
        timeout:()=>timer?.(),isStopped:()=>disconnected,queries:()=>queries,created:()=>created};
}
let r=setup({metas:[mk('viewport','width=device-width,initial-scale=1'),mk('description','untouched')]});
assert.equal(r.head.metas[0].attrs.content,'width=1280');assert.equal(r.head.metas[1].attrs.content,'untouched');
r.finish();assert.equal(r.isStopped(),false);
// Simulate GitHub-style same-document navigation long after DOMContentLoaded.
r.advance(30000);r.head.metas[0].attrs.content='width=device-width';r.metaChanged(r.head.metas[0]);assert.equal(r.head.metas[0].attrs.content,'width=1280');
const after=r.queries();r.tick([{type:'childList',target:{localName:'body'}}]);r.metaChanged(r.head.metas[1]);assert.equal(r.queries(),after);
// Late page replaces viewport and then the whole HEAD.
const newMeta=mk('VIEWPORT','initial-scale=1');r.head.metas=[newMeta];r.tick([{type:'childList',target:r.head}]);assert.equal(newMeta.attrs.content,'width=1280');
const replacement=mk('viewport','width=device-width');r.doc.head=r.makeHead([replacement]);r.tick([{type:'childList',target:r.root}]);assert.equal(replacement.attrs.content,'width=1280');
r.install();assert.equal(replacement.attrs.content,'width=1280');r.off();assert.ok(r.isStopped());assert.equal(replacement.attrs.content,'width=device-width');
r=setup({headAvailable:false});assert.equal(r.head.metas.length,0);r.doc.head=r.head;r.doc.documentElement=r.root;r.tick();assert.equal(r.head.metas[0].attrs.content,'width=1280');
r.head.metas.push(mk('VIEWPORT','width=device-width'));r.tick([{type:'childList',target:r.head}]);assert.equal(r.head.metas[1].attrs.content,'width=1280');
r.off();assert.equal(r.head.metas.length,1);assert.equal(r.head.metas[0].attrs.content,'width=device-width');
r=setup({framed:true,metas:[mk('viewport','original')]});assert.equal(r.head.metas[0].attrs.content,'original');
r=setup({protocol:'file:',metas:[mk('viewport','original')]});assert.equal(r.head.metas[0].attrs.content,'original');
r=setup({type:'image/png'});assert.equal(r.head.metas.length,0);
r=setup({metas:Array.from({length:33},()=>mk('viewport','original'))});assert.ok(r.isStopped());assert.equal(r.head.metas[0].attrs.content,'original');
r=setup({metas:[mk('viewport','mobile')]});for(let i=0;i<20;i++){r.head.metas[0].attrs.content='mobile';r.metaChanged(r.head.metas[0]);}assert.ok(r.isStopped());assert.equal(r.head.metas[0].attrs.content,'mobile');
r.advance(2100);r.install();assert.equal(r.isStopped(),false);assert.equal(r.head.metas[0].attrs.content,'width=1280');r.off();assert.equal(r.head.metas[0].attrs.content,'mobile');
r=setup({headAvailable:false});r.timeout();assert.ok(r.isStopped());r.doc.head=r.head;r.doc.documentElement=r.root;r.finish();assert.equal(r.head.metas[0].attrs.content,'width=1280');
r=setup();for(let i=0;i<25;i++){r.advance(2100);r.head.metas[0].attrs.content='mobile';r.metaChanged(r.head.metas[0]);assert.equal(r.head.metas[0].attrs.content,'width=1280');}assert.equal(r.isStopped(),false);
console.log("Desktop viewport mock cases: initial parse, long-lived same-document navigation, head replacement, irrelevant mutations, bounded rewrites, idempotent refresh and mobile restoration");
