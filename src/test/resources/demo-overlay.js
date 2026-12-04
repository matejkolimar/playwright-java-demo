// Injected only in demo mode (screen recordings). Draws what a viewer would otherwise not see.
(() => {
  if (window.__demoOverlay) return;
  window.__demoOverlay = true;
  const css = `
    #__demo_cursor{position:fixed;z-index:2147483647;width:22px;height:22px;pointer-events:none;left:-50px;top:-50px;
      transition:left .12s ease-out, top .12s ease-out;}
    #__demo_cursor svg{filter:drop-shadow(1px 2px 1px rgba(0,0,0,.5));}
    .__demo_ripple{position:fixed;z-index:2147483646;pointer-events:none;border:4px solid #e53935;border-radius:50%;
      width:14px;height:14px;margin:-9px 0 0 -9px;animation:__demo_r .6s ease-out forwards;}
    @keyframes __demo_r{to{transform:scale(4);opacity:0}}
    .__demo_hl{outline:4px solid #e53935 !important;outline-offset:2px !important;
      box-shadow:0 0 0 6px rgba(229,57,53,.25) !important;}`;
  const init = () => {
    if (document.getElementById('__demo_cursor')) return;
    const st = document.createElement('style'); st.textContent = css; document.documentElement.appendChild(st);
    const c = document.createElement('div'); c.id = '__demo_cursor';
    c.innerHTML = '<svg width="22" height="22" viewBox="0 0 24 24"><path d="M3 2l7 19 3-8 8-3z" fill="#111" stroke="#fff" stroke-width="1.5"/></svg>';
    document.documentElement.appendChild(c);
  };
  const cursor = () => document.getElementById('__demo_cursor');
  let last = null;
  const outline = (el) => {
    if (last && last !== el) last.classList.remove('__demo_hl');
    if (el && el.classList && el !== document.body && el !== document.documentElement) {
      el.classList.add('__demo_hl'); last = el;
    }
  };
  document.addEventListener('DOMContentLoaded', init);
  if (document.readyState !== 'loading') init();
  document.addEventListener('mousemove', (e) => {
    init(); const c = cursor(); if (c) { c.style.left = e.clientX + 'px'; c.style.top = e.clientY + 'px'; }
    outline(e.target);
  }, true);
  document.addEventListener('mousedown', (e) => {
    const r = document.createElement('div'); r.className = '__demo_ripple';
    r.style.left = e.clientX + 'px'; r.style.top = e.clientY + 'px';
    document.documentElement.appendChild(r); setTimeout(() => r.remove(), 700);
  }, true);
  document.addEventListener('focusin', (e) => outline(e.target), true);
})();
