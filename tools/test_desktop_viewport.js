const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const script = fs.readFileSync("app/src/main/assets/desktop-viewport.js","utf8");
const mk = (name,content) => ({ attrs:{name,content}, getAttribute(k){return this.attrs[k];},setAttribute(k,v){this.attrs[k]=v;} });
function setup({metas=[],headAvailable=true,framed=false,protocol='https:',type='text/html'}={}){
    let cb,done,timer,disconnected=false;
    const head={metas,querySelectorAll(q){assert.equal(q,'meta[name="viewport" i]');return this.metas.filter(e=>e.attrs.name.toLowerCase()==='viewport');},appendChild(e){this.metas.push(e);}};
    const doc={head:headAvailable?head:null,contentType:type,readyState:'loading',
        createElement(tag){assert.equal(tag,'meta');return mk('','');},
        addEventListener(n,f){assert.equal(n,'DOMContentLoaded');done=f;},
        removeEventListener(n){assert.equal(n,'DOMContentLoaded');done=null;}};
    const window={};window.top=framed?{}:window;
    class Observer {constructor(f){cb=f;}observe(target,opts){assert.ok(target===doc||target===head);disconnected=false;}disconnect(){disconnected=true;}}
    vm.runInNewContext(script,{window,document:doc,location:{protocol},MutationObserver:Observer,
        setTimeout(f,n){assert.equal(n,4000);timer=f;return 1;},clearTimeout(){timer=null;}},{timeout:2000});
    return {head,doc,tick:()=>cb?.(),finish:()=>done?.(),timeout:()=>timer?.(),isStopped:()=>disconnected};
}
let r=setup({metas:[mk('viewport','width=device-width,initial-scale=1'),mk('description','untouched')]});
assert.equal(r.head.metas[0].attrs.content,'width=1280');assert.equal(r.head.metas[1].attrs.content,'untouched');
r=setup({headAvailable:false});assert.equal(r.head.metas.length,0);r.doc.head=r.head;r.tick();assert.equal(r.head.metas[0].attrs.content,'width=1280');
r.head.metas.push(mk('VIEWPORT','width=device-width'));r.tick();assert.equal(r.head.metas[1].attrs.content,'width=1280');
r.finish();assert.ok(r.isStopped());r.head.metas[1].attrs.content='width=device-width';r.tick();assert.equal(r.head.metas[1].attrs.content,'width=device-width');
r=setup({framed:true,metas:[mk('viewport','original')]});assert.equal(r.head.metas[0].attrs.content,'original');
r=setup({protocol:'file:',metas:[mk('viewport','original')]});assert.equal(r.head.metas[0].attrs.content,'original');
r=setup({type:'image/png'});assert.equal(r.head.metas.length,0);
r=setup({metas:Array.from({length:33},()=>mk('viewport','original'))});assert.ok(r.isStopped());assert.equal(r.head.metas[0].attrs.content,'original');
r=setup({metas:[mk('viewport','mobile')]});for(let i=0;i<20;i++){r.head.metas[0].attrs.content='mobile';r.tick();}assert.ok(r.isStopped());assert.equal(r.head.metas[0].attrs.content,'mobile');
r=setup();r.timeout();assert.ok(r.isStopped());assert.equal(r.head.metas[0].attrs.content,'width=1280');
console.log("Desktop viewport mock cases: early metadata, parser additions, top frame/HTML guard, bounded rewrites and cleanup");
