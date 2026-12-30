const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const script = fs.readFileSync("app/src/main/assets/desktop-viewport.js","utf8");
function fixture(content, framed=false, protocol="https:", ready="complete", hasHead=true){
    const attrs={name:"viewport",content}; let writes=0,appends=0,observerCallback,disconnects=0,onReady;
    let meta=content==null?null:{getAttribute:k=>attrs[k],setAttribute:(k,v)=>{writes++;attrs[k]=v;}};
    const head={querySelector:s=>{assert.equal(s,'meta[name="viewport" i]');return meta;},appendChild:m=>{appends++;meta=m;}};
    const document={head:hasHead?head:null,readyState:ready,createElement:n=>{assert.equal(n,"meta");return {setAttribute:(k,v)=>{writes++;attrs[k]=v;},getAttribute:k=>attrs[k]};},addEventListener:(event,fn,opts)=>{assert.equal(event,"DOMContentLoaded");assert.equal(opts.once,true);onReady=fn;}};
    const window={};window.top=framed?{}:window;
    class MutationObserver{constructor(fn){observerCallback=fn;}observe(target,opts){assert.equal(target,document);assert.equal(opts.childList,true);}disconnect(){disconnects++;}}
    vm.runInNewContext(script,{window,document,location:{protocol},MutationObserver},{timeout:2000});
    return {attrs,get writes(){return writes;},get appends(){return appends;},get disconnects(){return disconnects;},loadHead(){document.head=head;observerCallback();},finish(){onReady();}};
}
let f=fixture("width=device-width, initial-scale=1");assert.equal(f.attrs.content,"width=1280");assert.equal(f.writes,1);
f=fixture(null);assert.equal(f.appends,1);assert.equal(f.attrs.content,"width=1280");
f=fixture("width=1280");assert.equal(f.writes,0);
f=fixture("width=device-width",true);assert.equal(f.writes,0);
f=fixture("width=device-width",false,"file:");assert.equal(f.writes,0);
f=fixture(null,false,"https:","loading",false);assert.equal(f.appends,0);f.loadHead();assert.equal(f.appends,1);f.finish();assert.equal(f.disconnects,1);assert.equal(f.appends,1);
console.log("6 desktop viewport mock checks passed");
