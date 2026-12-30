(function(){
    "use strict";
    // Presentation only; never inspect forms, content, subframes, cookies or network.
    if(window.top!==window||!/^https?:$/.test(location.protocol))return;
    var target="width=1280",observer=null;
    function apply(){
        var head=document.head;if(!head)return;
        var meta=head.querySelector('meta[name="viewport" i]');
        if(!meta){meta=document.createElement("meta");meta.setAttribute("name","viewport");
            meta.setAttribute("content",target);head.appendChild(meta);}
        else if(meta.getAttribute("content")!==target)meta.setAttribute("content",target);
    }
    function finish(){if(observer)observer.disconnect();apply();}
    apply();
    if(document.readyState==="loading"){
        // Observe only the initial parse, not the live page or its data.
        if(typeof MutationObserver!=="undefined"){
            observer=new MutationObserver(apply);
            observer.observe(document,{subtree:true,childList:true});
        }
        document.addEventListener("DOMContentLoaded",finish,{once:true});
    }
})();
