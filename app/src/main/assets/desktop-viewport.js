(function(){
    "use strict";
    // Presentation only; never inspect forms, content, subframes, cookies or network.
    if(window.top!==window||!/^https?:$/.test(location.protocol))return;
    var target="width=1280",observer=null;
    function apply(finalPass){
        var head=document.head;if(!head)return;
        var metas=head.querySelectorAll('meta[name="viewport" i]');
        // Do not insert a competing tag before the page parser has supplied its own.
        if(!metas.length&&finalPass){
            var meta=document.createElement("meta");
            meta.setAttribute("name","viewport");
            meta.setAttribute("content",target);head.appendChild(meta);
        }else{
            // A second viewport tag can otherwise restore mobile width after our first edit.
            for(var i=0;i<metas.length;i++){
                if(metas[i].getAttribute("content")!==target)metas[i].setAttribute("content",target);
            }
        }
    }
    function finish(){if(observer)observer.disconnect();apply(true);}
    if(document.readyState==="loading"){
        apply(false);
        if(typeof MutationObserver!=="undefined"){
            observer=new MutationObserver(function(){apply(false);});
            observer.observe(document,{subtree:true,childList:true,attributes:true,attributeFilter:["name","content"]});
        }
        document.addEventListener("DOMContentLoaded",finish,{once:true});
    }else apply(true);
})();
