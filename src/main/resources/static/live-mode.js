/* Fail-closed display mode: demo warnings stay visible unless the server explicitly
   announces approved live mode. Display settings do not grant any access rights. */
(async()=>{
  try{
    const response=await fetch('/api/health',{cache:'no-store',credentials:'same-origin'});
    if(!response.ok)return;
    const state=await response.json();
    if(state.status!=='ok'||state.live!==true)return;
    document.querySelectorAll('[data-demo-only]').forEach(node=>{node.hidden=true;});
    document.querySelectorAll('[data-live-only]').forEach(node=>{node.hidden=false;});
    document.querySelectorAll('[data-mode-label]').forEach(node=>{
      node.textContent=node.getAttribute('data-live-text')||'Produktivbetrieb';
    });
    if(document.title.includes('Demoversion'))
      document.title=document.title.replace('Demoversion','BSO');
  }catch(_ignored){
    // Leave demo warnings in place if mode cannot be verified.
  }
})();
