const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const script = fs.readFileSync("app/src/main/assets/read-dom.js", "utf8");
const htmlNS = "http://www.w3.org/1999/xhtml";
function text(s) { return {nodeType:3,nodeValue:s,nextSibling:null}; }
function element(name, attributes={}, children=[]) {
    children.forEach((c,i)=>c.nextSibling=children[i+1]||null);
    return {nodeType:1,namespaceURI:htmlNS,localName:name,nodeName:name,
        attributes:Object.entries(attributes).map(([name,value])=>({name,value})),
        firstChild:children[0]||null,nextSibling:null};
}
function run(root, framed=false, doctype=null){
    const window={};window.top=framed?{}:window;
    return JSON.parse(vm.runInNewContext(script,{document:{documentElement:root,doctype},window},{timeout:2000}));
}
let r=run(element("html",{},[element("body",{},[element("div",{title:'a" & b'},[text("<hello> & world")]),element("input",{type:"text",value:"original"}),element("script",{},[text("if (a < b) {}")])])]),false,{name:"html",publicId:"",systemId:""});
assert.equal(r.html,'<!DOCTYPE html>\n<html><body><div title="a&quot; &amp; b">&lt;hello&gt; &amp; world</div><input type="text" value="original"><script>if (a < b) {}</script></body></html>');
assert.equal(r.truncated,false);
r=run(element("html",{},[element("iframe",{src:"https://example.org"})]));
assert.equal(r.html,'<html><iframe src="https://example.org"></iframe></html>');
const template=element("template");template.content={firstChild:element("b",{},[text("inside")])};
r=run(element("html",{},[template]));assert.equal(r.html,"<html><template><b>inside</b></template></html>");
r=run(element("html"),true);assert.equal(r.html,"");assert.equal(r.truncated,false);
r=run(element("html",{},[text("a".repeat(600000))]));assert.equal(r.html.length,524288);assert.equal(r.truncated,true);
let deep=element("b");for(let i=0;i<600;i++)deep=element("div",{},[deep]);r=run(deep);assert.equal(r.truncated,true);assert.ok(r.html.length<524288);
r=run(element("html",{},Array.from({length:51000},()=>text(""))));assert.equal(r.truncated,true);
const pw=element("input",{value:"unused",type:"password"});
Object.defineProperty(pw.attributes[0],"value",{get(){throw new Error("sensitive value was read");}});
Object.defineProperty(pw,"value",{get(){throw new Error("live form value was read");}});
r=run(element("html",{},[pw]));
assert.equal(r.html,'<html><input value="[redacted]" type="password"></html>');
r=run(element("html",{},[element("input",{autocomplete:"section-login username",value:"private-user"}),element("input",{autocomplete:"new-password",value:"fake-secret"}),element("textarea",{autocomplete:"ONE-TIME-CODE"},[text("123456")])]));
assert.equal(r.html,'<html><input autocomplete="section-login username" value="[redacted]"><input autocomplete="new-password" value="[redacted]"><textarea autocomplete="ONE-TIME-CODE">[redacted]</textarea></html>');
assert.equal(r.truncated,false);
console.log("9 DOM snapshot mock cases: escaped HTML, raw elements, template/frame, bounds, and explicitly sensitive form values redacted");
