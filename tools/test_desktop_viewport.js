const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const script = fs.readFileSync("app/src/main/assets/desktop-viewport.js","utf8");
function fixture(contents, framed=false, protocol="https:", ready="complete", hasHead=true){
    let writes=0,appends=0,observerCallback,disconnects=0,onReady;
    function node(content){
        const attrs={name:"viewport",content};
        return {attrs,getAttribute:k=>attrs[k],setAttribute:(k,v)=>{writes++;attrs[k]=v;}};
    }
    const metas=contents.map(node);
    const head={querySelectorAll:s=>{assert.equal(s,'meta[name="viewport" i]');return metas.filter(m=>m.attrs.name.toLowerCase()==="viewport");},appendChild:m=>{appends++;metas.push(m);}};
    const document={head:hasHead?head:null,readyState:ready,createElement:n=>{assert.equal(n,"meta");return node("");},addEventListener:(event,fn,opts)=>{assert.equal(event,"DOMContentLoaded");assert.equal(opts.once,true);onReady=fn;}};
    const window={};window.top=framed?{}:window;
    class MutationObserver{constructor(fn){observerCallback=fn;}observe(target,opts){assert.equal(target,document);assert.equal(opts.childList,true);assert.equal(opts.attributes,true);assert.equal(opts.attributeFilter.join(","),"name,content");}disconnect(){disconnects++;}}
    function run(){vm.runInNewContext(script,{window,document,location:{protocol},MutationObserver},{timeout:2000});}
    run();
    return {get contents(){return metas.map(m=>m.attrs.content);},get writes(){return writes;},get appends(){return appends;},get disconnects(){return disconnects;},loadHead(){document.head=head;observerCallback();},append(content){metas.push(node(content));observerCallback();},rewrite(i,content){metas[i].attrs.content=content;observerCallback();},finish(){document.readyState="interactive";onReady();},late(content){metas.push(node(content));document.readyState="complete";run();}};
}
let f=fixture(["width=device-width, initial-scale=1"]);assert.deepEqual(f.contents,["width=1280"]);assert.equal(f.writes,1);
f=fixture([]);assert.equal(f.appends,1);assert.deepEqual(f.contents,["width=1280"]);
f=fixture(["width=1280"]);assert.equal(f.writes,0);
f=fixture(["width=device-width"],true);assert.equal(f.writes,0);
f=fixture(["width=device-width"],false,"file:");assert.equal(f.writes,0);
f=fixture([],false,"https:","loading",false);assert.equal(f.appends,0);f.loadHead();assert.equal(f.appends,0);f.finish();assert.equal(f.disconnects,1);assert.equal(f.appends,1);
f=fixture(["width=device-width","width=device-width, initial-scale=1"]);assert.deepEqual(f.contents,["width=1280","width=1280"]);
f=fixture([],false,"https:","loading");f.append("width=device-width");assert.equal(f.appends,0);assert.deepEqual(f.contents,["width=1280"]);f.finish();assert.equal(f.appends,0);
f=fixture(["width=device-width"],false,"https:","loading");f.append("width=device-width, initial-scale=1");assert.deepEqual(f.contents,["width=1280","width=1280"]);f.rewrite(1,"width=device-width");assert.deepEqual(f.contents,["width=1280","width=1280"]);f.finish();
f=fixture(["width=device-width"],false,"https:","loading");f.finish();f.late("width=device-width");assert.deepEqual(f.contents,["width=1280","width=1280"]);assert.equal(f.appends,0);
console.log("10 desktop viewport mock checks passed");
