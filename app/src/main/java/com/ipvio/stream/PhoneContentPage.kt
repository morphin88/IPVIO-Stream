package com.ipvio.stream

/**
 * T-324: the phone page `/choose` for the content choice of a new playlist (plan docs/tasks/T-324-phone-content-choice.md).
 * The TV sends the categories as a numbered list together with what it keeps so far; the phone filters and toggles them in
 * the page itself and sends back the numbers it keeps ([PhoneContentLogic.parseKeep]). No Android, testable on the JVM.
 *
 * The in-page script mirrors the filter rules of [PhoneContentLogic] (search key, whole-word code); the JVM test checks that
 * the page carries the data, and the maintainer checks the behaviour on the phone.
 */
object PhoneContentPage {

    /** Longest accepted form body of the answer (about 40 000 categories as "0,1,2,..."). */
    const val MAX_BODY = 256L * 1024

    /** Escapes [s] as a JSON string that is safe inside a `<script>` element. */
    fun jsonString(s: String): String {
        val b = StringBuilder("\"")
        for (ch in s) when {
            ch == '"' -> b.append("\\\"")
            ch == '\\' -> b.append("\\\\")
            ch == '\n' -> b.append("\\n")
            ch == '\r' -> b.append("\\r")
            ch == '\t' -> b.append("\\t")
            ch < ' ' || ch == '<' || ch == '>' || ch == '&' || ch == ' ' || ch == ' ' ->
                b.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
            else -> b.append(ch)
        }
        return b.append('"').toString()
    }

    /** The data block: names, entry counts, language codes and what the TV keeps now. */
    fun dataJson(names: List<String>, counts: List<Int>, langs: List<String>, keep: Set<Int>): String =
        "{\"n\":" + names.joinToString(",", "[", "]") { jsonString(it) } +
            ",\"c\":" + counts.joinToString(",", "[", "]") { it.coerceAtLeast(0).toString() } +
            ",\"l\":" + langs.joinToString(",", "[", "]") { jsonString(if (it == LangTagLogic.UNKNOWN) "" else it.uppercase()) } +
            ",\"k\":" + keep.sorted().joinToString(",", "[", "]") + "}"

    private const val CSS = """
:root{--bg:#0B0F19;--fg:#fff;--mut:#9aa4b8;--surf:#171a26;--line:#2a3042;--acc:#4ADE80;--ink:#0B0F19;--err:#F87171}
@media (prefers-color-scheme: light){:root{--bg:#f4f6fb;--fg:#0b1220;--mut:#5a6a8a;--surf:#fff;--line:#c5cee0;--acc:#15803d;--ink:#fff;--err:#b91c1c}}
*{box-sizing:border-box}
body{font-family:system-ui,sans-serif;background:var(--bg);color:var(--fg);margin:0;padding:0 0 112px;-webkit-tap-highlight-color:transparent}
.wrap{max-width:640px;margin:0 auto;padding:0 16px}
h1{font-size:22px;margin:20px 0 4px}
.sub{color:var(--mut);font-size:15px;line-height:1.4;margin:0 0 12px}
.top{position:sticky;top:0;z-index:5;background:var(--bg);padding:8px 0 10px;border-bottom:1px solid var(--line)}
input[type=search],input[type=text],input[type=tel]{width:100%;height:52px;padding:0 14px;border-radius:12px;border:1px solid var(--line);background:var(--surf);color:var(--fg);font-size:17px}
.chips{display:flex;gap:8px;overflow-x:auto;padding:10px 0 2px;scrollbar-width:none}
.chips::-webkit-scrollbar{display:none}
.chip{flex:none;min-height:44px;padding:0 14px;border-radius:22px;border:1px solid var(--line);background:var(--surf);color:var(--fg);font-size:15px;font-weight:600}
.chip b{color:var(--mut);font-weight:600;margin-left:6px}
.chip[aria-pressed=true]{background:var(--acc);border-color:var(--acc);color:var(--ink)}
.chip[aria-pressed=true] b{color:var(--ink)}
.tools{display:flex;gap:8px;align-items:center;padding-top:10px}
.tools button{flex:1;min-height:48px;border-radius:12px;border:1px solid var(--line);background:var(--surf);color:var(--fg);font-size:16px;font-weight:600}
.shown{color:var(--mut);font-size:14px;padding:10px 0 4px}
.row{display:flex;align-items:center;gap:12px;width:100%;min-height:64px;margin:0 0 8px;padding:8px 14px;border-radius:12px;border:1px solid var(--line);background:var(--surf);color:var(--fg);text-align:left;font-size:16px}
.row .t{flex:1;min-width:0}
.row .n{display:block;font-weight:600;overflow-wrap:anywhere}
.row .m{display:block;color:var(--mut);font-size:13px;margin-top:2px}
.sw{flex:none;display:flex;align-items:center;justify-content:center;width:52px;height:32px;border-radius:16px;border:2px solid var(--line);color:var(--mut);font-size:13px;font-weight:700}
.row[aria-pressed=true]{border-color:var(--acc)}
.row[aria-pressed=true] .sw{background:var(--acc);border-color:var(--acc);color:var(--ink)}
.row[aria-pressed=false] .n{color:var(--mut)}
.more{width:100%;min-height:52px;margin:4px 0 12px;border-radius:12px;border:1px dashed var(--line);background:transparent;color:var(--fg);font-size:16px}
.empty{color:var(--mut);text-align:center;padding:32px 0}
.bar{position:fixed;left:0;right:0;bottom:0;z-index:6;background:var(--bg);border-top:1px solid var(--line);padding:10px 0 calc(10px + env(safe-area-inset-bottom))}
.bar .wrap{display:flex;align-items:center;gap:12px}
.sum{flex:1;font-size:15px;line-height:1.3}
.sum span{display:block;color:var(--mut);font-size:13px}
.done{flex:none;min-width:132px;height:56px;border:0;border-radius:14px;background:var(--acc);color:var(--ink);font-size:18px;font-weight:700}
.done:disabled{opacity:.4}
.msg{min-height:20px;color:var(--err);font-size:14px;padding:0 0 4px}
.ok{text-align:center;padding:64px 0}
.ok h1{font-size:26px}
.go{width:100%;height:56px;margin-top:12px;border:0;border-radius:14px;background:var(--acc);color:var(--ink);font-size:18px;font-weight:700}
button:focus-visible,input:focus-visible{outline:3px solid var(--fg);outline-offset:2px}
"""

    private const val JS = """
var D=__DATA__,T=__TEXTS__,CODE=__CODE__;
var N=D.n.length,keep={},q='',lang='',lim=120,shown=[];
for(var i=0;i<D.k.length;i++)keep[D.k[i]]=1;
function key(s){return s.normalize('NFD').replace(/[̀-ͯ]/g,'').toLowerCase().trim().split(/\s+/).join(' ')}
var K=D.n.map(key);
function esc(s){return s.replace(/[.*+?^\${'$'}{}()|[\]\\]/g,'\\${'$'}&')}
function word(i,c){return new RegExp('(^|[^a-z0-9])'+esc(c)+'(${'$'}|[^a-z0-9])').test(K[i])}
function find(){
  var w=key(q).split(' ').filter(Boolean),c=lang?lang.toLowerCase():'';out=[];
  for(var i=0;i<N;i++){
    var ok=true;
    for(var j=0;j<w.length&&ok;j++)ok=K[i].indexOf(w[j])>=0||(D.l[i]&&D.l[i].toLowerCase()===w[j]);
    if(ok&&c)ok=D.l[i].toLowerCase()===c||word(i,c);
    if(ok)out.push(i)
  }
  return out
}
var out=[];
function el(id){return document.getElementById(id)}
function num(n){return n.toLocaleString()}
function count(){var n=0;for(var i=0;i<N;i++)if(keep[i])n++;return n}
function summary(){
  var n=count();
  el('sum').innerHTML='';
  var a=document.createElement('div');a.textContent=T.kept.replace('{0}',num(n)).replace('{1}',num(N));
  el('sum').appendChild(a);
  var d=el('done');d.disabled=n===0;
  el('msg').textContent=n===0?T.none:''
}
function mark(b,i){
  var on=!!keep[i];b.setAttribute('aria-pressed',on?'true':'false');
  b.lastChild.textContent=on?T.on:T.off
}
function row(i){
  var b=document.createElement('button');b.type='button';b.className='row';b.dataset.i=i;
  var t=document.createElement('span');t.className='t';
  var n=document.createElement('span');n.className='n';n.textContent=D.n[i];t.appendChild(n);
  var meta=[];if(D.l[i])meta.push(D.l[i]);if(D.c[i]>0)meta.push(T.entries.replace('{0}',num(D.c[i])));
  if(meta.length){var m=document.createElement('span');m.className='m';m.textContent=meta.join(' · ');t.appendChild(m)}
  b.appendChild(t);
  var s=document.createElement('span');s.className='sw';b.appendChild(s);
  mark(b,i);return b
}
function draw(){
  out=find();
  el('shown').textContent=T.shown.replace('{0}',num(out.length));
  var box=el('list');box.innerHTML='';
  if(!out.length){var e=document.createElement('div');e.className='empty';e.textContent=T.nothing;box.appendChild(e);return}
  var end=Math.min(out.length,lim);
  for(var k=0;k<end;k++)box.appendChild(row(out[k]));
  if(end<out.length){
    var m=document.createElement('button');m.type='button';m.className='more';
    m.textContent=T.more.replace('{0}',num(out.length-end));
    m.onclick=function(){lim+=200;draw()};box.appendChild(m)
  }
}
function langs(){
  var cnt={},ord=[];
  for(var i=0;i<N;i++){var l=D.l[i];if(!l)continue;if(!cnt[l]){cnt[l]=0;ord.push(l)}cnt[l]++}
  ord.sort(function(a,b){return cnt[b]-cnt[a]||(a<b?-1:1)});
  var box=el('chips');box.innerHTML='';
  function chip(code,label,n){
    var b=document.createElement('button');b.type='button';b.className='chip';
    b.setAttribute('aria-pressed',lang===code?'true':'false');
    b.appendChild(document.createTextNode(label));
    if(n!==null){var s=document.createElement('b');s.textContent=num(n);b.appendChild(s)}
    b.onclick=function(){lang=code;lim=120;langs();draw()};box.appendChild(b)
  }
  chip('',T.all,N);
  for(var j=0;j<ord.length&&j<40;j++)chip(ord[j],ord[j],cnt[ord[j]])
}
el('list').onclick=function(ev){
  var b=ev.target;while(b&&b!==this&&!b.dataset.i)b=b.parentNode;
  if(!b||b===this)return;
  var i=+b.dataset.i;if(keep[i])delete keep[i];else keep[i]=1;
  mark(b,i);summary()
};
var tm=0;
el('q').oninput=function(){var v=this.value;clearTimeout(tm);tm=setTimeout(function(){q=v;lim=120;draw()},200)};
el('all').onclick=function(){for(var k=0;k<out.length;k++)keep[out[k]]=1;draw();summary()};
el('clear').onclick=function(){for(var k=0;k<out.length;k++)delete keep[out[k]];draw();summary()};
el('done').onclick=function(){
  var ks=[];for(var i=0;i<N;i++)if(keep[i])ks.push(i);
  if(!ks.length)return;
  var d=el('done');d.disabled=true;el('msg').textContent='';
  fetch('/choose',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:'code='+encodeURIComponent(CODE)+'&keep='+ks.join(',')})
  .then(function(r){
    if(r.status===200){el('app').hidden=true;el('bar').hidden=true;el('fin').hidden=false;window.scrollTo(0,0)}
    else{d.disabled=false;el('msg').textContent=r.status===403?T.code:r.status===429?T.lock:T.fail}
  }).catch(function(){d.disabled=false;el('msg').textContent=T.fail})
};
langs();draw();summary();
"""

    /**
     * The page. [t] returns the text for the page language (German, English). Names are numbered by their place in the
     * list; the same list must be used for [PhoneContentLogic.parseKeep] on the TV.
     */
    fun page(
        langCode: String, t: (String, String) -> String, code: String,
        names: List<String>, counts: List<Int>, langs: List<String>, keep: Set<Int>
    ): String {
        val texts = "{\"kept\":" + jsonString(t("{0} von {1} Gruppen aktiv", "{0} of {1} groups on")) +
            ",\"none\":" + jsonString(t("Wähle mindestens eine Gruppe.", "Choose at least one group.")) +
            ",\"on\":" + jsonString(t("An", "On")) + ",\"off\":" + jsonString(t("Aus", "Off")) +
            ",\"entries\":" + jsonString(t("{0} Einträge", "{0} entries")) +
            ",\"shown\":" + jsonString(t("{0} Gruppen angezeigt", "{0} groups shown")) +
            ",\"nothing\":" + jsonString(t("Nichts gefunden", "Nothing found")) +
            ",\"more\":" + jsonString(t("{0} weitere anzeigen", "Show {0} more")) +
            ",\"all\":" + jsonString(t("Alle", "All")) +
            ",\"code\":" + jsonString(t("Falscher Code. Lade die Seite neu und gib den Code vom Fernseher ein.", "Wrong code. Reload the page and enter the code from the TV.")) +
            ",\"lock\":" + jsonString(t("Zu viele Fehlversuche. Auf dem Fernseher neu starten.", "Too many attempts. Restart on the TV.")) +
            ",\"fail\":" + jsonString(t("Das hat nicht geklappt. Versuche es noch einmal.", "That did not work. Try again.")) + "}"
        val js = JS.replace("__DATA__", dataJson(names, counts, langs, keep)).replace("__TEXTS__", texts)
            .replace("__CODE__", jsonString(code))
        return """<!doctype html><html lang="$langCode"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>IPVIO Stream</title><style>$CSS</style></head><body>
<div id="app" class="wrap"><h1>${t("Inhalte wählen", "Choose content")}</h1>
<p class="sub">${t("Was angeschaltet ist, wird geladen. Tippe auf eine Gruppe, um sie an- oder auszuschalten.", "Groups that are on will be loaded. Tap a group to turn it on or off.")}</p>
<div class="top"><input id="q" type="search" autocomplete="off" autocapitalize="off" enterkeyhint="search" placeholder="${t("Suchen, z. B. DE oder Kinder", "Search, e.g. DE or Kids")}" aria-label="${t("Suchen", "Search")}">
<div id="chips" class="chips"></div>
<div class="tools"><button id="all" type="button">${t("Angezeigte an", "Select shown")}</button><button id="clear" type="button">${t("Angezeigte aus", "Clear shown")}</button></div></div>
<div id="shown" class="shown"></div><div id="list"></div></div>
<div id="bar" class="bar"><div class="wrap"><div id="sum" class="sum"></div><button id="done" class="done" type="button">${t("Fertig", "Done")}</button></div><div class="wrap"><div id="msg" class="msg" role="alert"></div></div></div>
<div id="fin" class="wrap ok" hidden><h1>${t("Fertig", "Done")}</h1><p class="sub">${t("Schau auf den Fernseher. Die Playlist lädt jetzt.", "Look at your TV. The playlist is loading now.")}</p></div>
<script>$js</script></body></html>"""
    }

    /** Asks for the code when the page is opened without it (the QR code carries it). */
    fun codePage(langCode: String, t: (String, String) -> String): String =
        """<!doctype html><html lang="$langCode"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>IPVIO Stream</title><style>$CSS</style></head><body><div class="wrap"><h1>${t("Inhalte wählen", "Choose content")}</h1>
<p class="sub">${t("Gib den Code ein, den du auf dem Fernseher siehst.", "Enter the code you see on the TV.")}</p>
<form method="get" action="/choose"><input name="code" type="tel" inputmode="numeric" maxlength="4" autocomplete="off" placeholder="${t("Code vom Fernseher", "Code from the TV")}" required>
<button class="go" type="submit">${t("Weiter", "Continue")}</button></form></div></body></html>"""
}
