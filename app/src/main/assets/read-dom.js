(function() {
  var cap = 524288, used = 0, parts = [], stopped = false, visited = 0;
  function append(s) {
    if (stopped || !s) return;
    var left = cap - used;
    if (s.length > left) { parts.push(s.slice(0,left)); used += left; stopped = true; }
    else { parts.push(s); used += s.length; }
  }
  function escaped(s, attribute, raw) {
    if (!s) return;
    for (var i = 0; i < s.length && !stopped; i += 1024) {
      var chunk = s.slice(i,i+1024);
      if (!raw) {
        chunk = chunk.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
        if (attribute) chunk = chunk.replace(/"/g,'&quot;');
      }
      append(chunk);
    }
  }
  var root = document.documentElement;
  if (!root || window.top !== window) return JSON.stringify({html:'', truncated:false});
  var doc = document.doctype;
  if (doc) {
    append('<!DOCTYPE '); append(doc.name);
    if (doc.publicId) { append(' PUBLIC "'); escaped(doc.publicId,true,false); append('"'); }
    if (doc.systemId) { append(doc.publicId?' "':' SYSTEM "'); escaped(doc.systemId,true,false); append('"'); }
    append('>\n');
  }
  var voids = /^(area|base|br|col|embed|hr|img|input|link|meta|param|source|track|wbr)$/i;
  var raws = /^(script|style|xmp|iframe|noembed|noframes|plaintext)$/i;
  function isHtml(n) { return n.namespaceURI === 'http://www.w3.org/1999/xhtml'; }
  function tag(n) { return isHtml(n) ? n.localName : n.nodeName; }
  function sensitiveControl(n,name) {
    if (!isHtml(n) || !/^(input|textarea)$/i.test(name)) return false;
    for (var i=0;i<n.attributes.length;i++) {
      var a=n.attributes[i], key=a.name.toLowerCase();
      if (key==='type' && a.value.toLowerCase()==='password') return true;
      if (key==='autocomplete' && /(?:^|\s)(?:username|current-password|new-password|one-time-code)(?:$|\s)/i.test(a.value)) return true;
    }
    return false;
  }
  var stack = [{node:root,entered:false,next:null,raw:false}];
  while (stack.length && !stopped) {
    if (stack.length > 512) { stopped=true; break; }
    var frame = stack[stack.length-1], n = frame.node;
    if (!frame.entered) {
      if (++visited > 50000) { stopped=true; break; }
      frame.entered = true;
      if (n.nodeType === 1) {
        var name = tag(n), sensitive = sensitiveControl(n,name);
        append('<'); append(name);
        for (var a = 0; a < n.attributes.length && !stopped; a++) {
          var attr = n.attributes[a];
          append(' '); append(attr.name); append('="'); escaped(sensitive && attr.name.toLowerCase()==='value'?'[redacted]':attr.value,true,false); append('"');
        }
        append('>');
        if (isHtml(n) && voids.test(name)) { stack.pop(); continue; }
        frame.raw = isHtml(n) && raws.test(name);
        if (sensitive && name.toLowerCase()==='textarea') { append('[redacted]'); frame.next=null; }
        else frame.next = (isHtml(n) && name === 'template' && n.content) ? n.content.firstChild : n.firstChild;
      } else {
        if (n.nodeType === 3 || n.nodeType === 4) escaped(n.nodeValue,false,frame.raw);
        else if (n.nodeType === 8) { append('<!--'); escaped(n.nodeValue,false,true); append('-->'); }
        stack.pop(); continue;
      }
    }
    if (frame.next) {
      var child = frame.next;
      frame.next = child.nextSibling;
      stack.push({node:child,entered:false,next:null,raw:frame.raw});
    } else {
      append('</'); append(tag(n)); append('>'); stack.pop();
    }
  }
  return JSON.stringify({html:parts.join(''),truncated:stopped});
})();
