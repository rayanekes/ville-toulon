let lastAdded
const $ = id => document.getElementById(id)
const esc = s => String(s).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;')
const norm = s => s.normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().replace(/saint/g,'st').replace(/[^a-z0-9]/g,'')
const get = async url => {
  const r = await fetch(url,{cache:'no-store'})
  if(!r.ok) throw Error(url)
  return r.json()
}
const now = new Date().toLocaleString('sv-SE',{timeZone:'Europe/Paris'})
$('day').value=now.slice(0,10)
$('hour').value=now.slice(11,16)
let pendingHighlight,stops,routes,shapes,map,ready=false,query='',generation=0,search=false
const nameOf = id => esc(stops[id].name)
const line = r => esc(routes[r]?.line || r || '?')
const badge = r => '<b>'+line(r)+'</b>'
const clock = t => String(Math.floor(t/3600)%24).padStart(2,'0')+' h '+String(Math.floor(t/60)%60).padStart(2,'0')+(t>=86400?' (+1 j)':'')
const minutes = t => Math.ceil(t/60)+' min'
const pressed = id => $(id).getAttribute('aria-pressed')==='true'
function toggle(id,value=!pressed(id)) { $(id).setAttribute('aria-pressed',value);return value }
function fold(v){document.querySelector('section').hidden=v;$('fold').textContent=v?'⌄':'⌃'}
$('fold').onclick=()=>fold(!document.querySelector('section').hidden)
const center=[5.926,43.109]
const mobile=()=>innerWidth<=820
function fit(points){
  if(!ready)return
  const bounds=new maplibregl.LngLatBounds()
  points.forEach(p=>bounds.extend(p))
  map.fitBounds(bounds,{maxZoom:16,padding:{left:mobile()?30:450,right:35,top:95,bottom:mobile()?innerHeight*.58+15:55}})
}
function home(){
  fit([[5.866,43.073],[5.985,43.154]])
}
const feature=(type,coordinates,properties)=>({type:'Feature',geometry:{type,coordinates},properties})
const collection=features=>({type:'FeatureCollection',features})
function initMap(){
  maplibregl.addProtocol('pmtiles',new pmtiles.Protocol().tile)
  map=new maplibregl.Map({container:'map',center,zoom:12,maxZoom:20,
    maxBounds:[[5.64,42.96],[6.94,43.82]],style:varStyle(),attributionControl:false})
  map.addControl(new maplibregl.AttributionControl({compact:false}),'bottom-right')
  map.addControl(new maplibregl.NavigationControl({showCompass:false}),'bottom-right')
  map.on('error',()=>{$('status').textContent='Carte partiellement indisponible'})
  map.on('load',()=>{
    const lines=Object.values(shapes).map(([id,path])=>feature('LineString',path,{id,mode:routes[id].mode,color:routes[id].color}))
    const points=Object.entries(stops).map(([id,s])=>feature('Point',s.xy,{id,mode:s.lines.map(r=>routes[r].mode).find(m=>m!==3)||3}))
    for(const [id,features] of Object.entries({lines,points,selected:[],walking:[],landmarks:[]})){
      map.addSource(id,{type:'geojson',data:collection(features)})
    }
    for(const [mode,width,color] of [[3,1.6,['get','color']],[4,4,'#075bd7'],[6,4,'#da4130']]){
      map.addLayer({id:'mode'+mode,type:'line',source:'lines',filter:['==',['get','mode'],mode],
        paint:{'line-width':width,'line-color':color,'line-opacity':mode===3?.46:.94,...(mode===4?{'line-dasharray':[2,1.4]}:{})}})
    }
    map.addLayer({id:'focus',type:'line',source:'selected',paint:{'line-width':6,'line-color':'#164fdf'}})
    map.addLayer({id:'walkHalo',type:'line',source:'walking',paint:{'line-width':8,'line-color':'white'}})
    map.addLayer({id:'walkLine',type:'line',source:'walking',paint:{'line-width':5,'line-color':'#9a1560','line-dasharray':[1.4,0.8]}})
    map.addLayer({id:'stops',type:'circle',source:'points',paint:{
      'circle-radius':['interpolate',['linear'],['zoom'],10,0.6,13,2.4,16,6],
      'circle-color':'white','circle-stroke-width':1.2,'circle-stroke-color':'#18588a'}})
    map.addLayer({id:'landmarks',type:'circle',source:'landmarks',paint:{
      'circle-radius':5,'circle-color':'#006960','circle-stroke-width':2,'circle-stroke-color':'white'}})
    map.on('click','stops',e=>showStop(e.features[0].properties.id))
    map.on('mouseenter','stops',()=>map.getCanvas().style.cursor='pointer')
    map.on('mouseleave','stops',()=>map.getCanvas().style.cursor='')
    for(const r of ['8M','18M','28M','T']){
      const path=Object.values(shapes).find(([id])=>id===r)?.[1]
      if(!path)continue
      const el=document.createElement('button')
      el.className='marker'
      el.textContent=r==='T'?'T · Faron':r
      el.style.background=r==='T'?'#bc3928':'#0646b9'
      el.onclick=()=>showLine(r)
      const mid=path[Math.floor(path.length/2)]
      new maplibregl.Marker({element:el}).setLngLat(r==='T'?[5.932,43.144]:mid).addTo(map)
    }
    ready=true
    if(pendingHighlight)highlight(...pendingHighlight)
    else home()
  })
}
function highlight(paths,walks=[]){
  pendingHighlight=[paths,walks]
  if(!ready)return
  map.getSource('selected').setData(collection(paths.map(p=>feature('LineString',p,{}))))
  const traces=walks.filter(w=>w?.path.length>1).map(w=>w.path)
  map.getSource('walking').setData(collection(traces.map(p=>feature('LineString',p,{}))))
  const marks=walks.flatMap(w=>w?.landmarks||[])
  map.getSource('landmarks').setData(collection(marks.map(r=>feature('Point',r.point,{}))))
  if(paths.length||traces.length)fit([...paths,...traces].flat().concat(marks.map(r=>r.point)))
}
function showLine(r){
  highlight(Object.values(shapes).filter(([id])=>id===r).map(x=>x[1]))
  fold(false)
  $('output').innerHTML='<h3>'+badge(r)+' '+esc(routes[r].name)+'</h3>'
  $('samples').hidden=true
  query='';generation++
}
$('home').onclick=()=>{highlight([]);home()}
$('sea').onclick=()=>{
  if(!ready)return
  const on=toggle('sea')
  highlight([])
  for(const mode of [3,6])map.setLayoutProperty('mode'+mode,'visibility',on?'none':'visible')
  map.setFilter('stops',on?['==',['get','mode'],4]:null)
  if(on)fit([[5.88,43.076],[5.935,43.123]])
  else home()
}
function clear(){
  generation++;query=''
  $('output').replaceChildren()
  $('samples').hidden=search
  highlight([])
}
function mode(v){
  search=v
  toggle('travel',!v);toggle('search',v)
  $('tripFields').hidden=v
  $('go').disabled=v||!stops
  $('a').placeholder=v?'Nom de l’arrêt':'Départ'
  clear()
}
$('travel').onclick=()=>mode(false)
$('search').onclick=()=>{mode(true);$('a').select()}
function assign(key,id){
  $(key).value=stops[id].name
  $(key).dataset.id=id
  $(key).nextElementSibling.replaceChildren()
}
const localTime = new Intl.DateTimeFormat('fr-FR',{
  timeZone:'Europe/Paris',day:'2-digit',month:'2-digit',hour:'2-digit',minute:'2-digit'
})
function passageRow({route,direction,scheduled,estimate}){
  const label = badge(route)+' → '+esc(direction)
  const planned = 'Théorique · '+localTime.format(scheduled*1000)
  let live = ''
  if(typeof estimate==='number'){
    const delta=estimate-scheduled
    const duration=Math.abs(delta)<60?Math.abs(delta)+' s':Math.floor(Math.abs(delta)/60)+' min'+(delta%60?' '+Math.abs(delta%60)+' s':'')
    const status=delta===0?'à l’heure':duration+(delta>0?' de retard':' d’avance')
    live='Temps réel · '+localTime.format(estimate*1000)+' · '+status
  }else if(estimate==='cancelled') live='Temps réel · Course annulée'
  else if(estimate==='skipped') live='Temps réel · Arrêt non desservi'
  return '<p>'+label+'<br>'+(live?'<strong>'+live+'</strong><br>':'')+'<small>'+planned+'</small></p>'
}
async function refreshPassages(id,box){
  if(!box.isConnected)return
  try{
    const {available,rows}=await get('/passages?stop='+encodeURIComponent(id))
    const message=!available?'Temps réel indisponible. Horaires théoriques uniquement.':
      rows.every(row=>row.estimate===null)?'Aucune prévision en temps réel pour cet arrêt.':''
    box.innerHTML=esc(message)+(rows.length?rows.map(passageRow).join(''):'<p>Aucun départ connu dans les 6 prochaines heures.</p>')
  }catch{
    box.textContent='Passages indisponibles. Nouvelle tentative dans 30 secondes.'
  }
  if(box.isConnected)setTimeout(()=>refreshPassages(id,box),30000)
}

function showStop(id){
  mode(true);fold(false);assign('a',id)
  const s=stops[id]
  fit([s.xy])
  $('output').innerHTML='<h3>'+nameOf(id)+'</h3><small>'+(s.place?'Lieu à pied':'Point d’arrêt '+esc(id))+'</small><p><button id="from">Partir d’ici</button> <button id="to">Aller ici</button></p>'
  if(!s.place)$('output').insertAdjacentHTML('beforeend','<h3>Prochains départs</h3><div id="passages" aria-live="polite">Recherche des horaires…</div>')
  if(!s.place)refreshPassages(id,$('passages'))
  for(const r of s.lines){
    const btn=document.createElement('button')
    btn.innerHTML=badge(r)+' '+esc(routes[r].name)
    btn.onclick=()=>highlight(Object.values(shapes).filter(([rid])=>rid===r).map(x=>x[1]))
    $('output').append(btn)
  }
  $('from').onclick=()=>{mode(false);$('b').select()}
  $('to').onclick=()=>{mode(false);assign('b',id);$('a').value='';delete $('a').dataset.id;$('a').focus()}
}
const aliases={coudon:'COUDON',intermarche:'INTER',valgora:'VAVAGN',ikea:'VAVAGN',stmandriersurmer:'SMPSMS',stmandrier:'SMPSMS',campuslagarde:'GACAMN',lessablettes:'SESABN',stationmaritime:'TOSTMN'}
function matches(value){
  const q=norm(value)
  if(!q||!stops)return []
  const ids=Object.keys(stops).filter(id=>norm(stops[id].name).includes(q))
  if(aliases[q])ids.unshift(aliases[q])
  return [...new Set(ids)].slice(0,8)
}
for(const key of ['a','b']){
  const input=$(key),list=input.nextElementSibling
  input.oninput=()=>{
    clear();delete input.dataset.id;list.replaceChildren()
    for(const id of matches(input.value)){
      const btn=document.createElement('button')
      btn.type='button'
      btn.innerHTML=nameOf(id)+' <small>'+esc(id)+' · '+(stops[id].place?'Lieu à pied':stops[id].lines.map(line).join(' · '))+'</small>'
      btn.onclick=()=>search?showStop(id):assign(key,id)
      list.append(btn)
    }
  }
  input.onblur=()=>setTimeout(()=>list.replaceChildren(),200)
}
$('swap').onclick=()=>{
  const vals=['a','b'].map(k=>[$(k).value,$(k).dataset.id])
  for(const [k,[v,id]] of [['a',vals[1]],['b',vals[0]]]){
    $(k).value=v;$(k).dataset.id=id||''
  }
  clear()
}
$('day').onchange=$('hour').onchange=clear
function traffic(alerts){
  $('alerts').firstElementChild.textContent=alerts?'⚠ Infos trafic · '+alerts.length+' avis publiés':'Infos trafic indisponibles'
  $('alerts').lastElementChild.innerHTML=(alerts||[]).map(a=>'<details><summary>'+esc(a.title)+'</summary><p>'+esc(a.detail)+'</p></details>').join('')
}
function segment(l){
  const path=shapes[l.shape][1]
  function nearest(id,start){
    const [x,y]=stops[id].xy
    let best=Infinity,index=start
    for(let i=start;i<path.length;i++){
      const d=(path[i][0]-x)**2+(path[i][1]-y)**2
      if(d<best){best=d;index=i}
    }
    return index
  }
  const i=nearest(l.via[0],0),j=nearest(l.via.at(-1),i)
  return j>i?path.slice(i,j+1):l.via.map(id=>stops[id].xy)
}
function landmarkText(marks){
  if(!marks.length)return ''
  const rows=marks.map(r=>{
    const from=r.arrival?'À l’arrivée':'À '+r.at+' m du départ'
    return from+' · '+esc(r.kind)+' '+(r.meters?esc(r.arrow)+' '+r.meters+' m à vol d’oiseau':'sur le trajet')
  })
  return '<span class="landmarks">● Repères OSM · à vérifier sur place<br>'+rows.join('<br>')+
    (marks.some(r=>r.arrow)?'<br>Flèches selon le sens de marche, sans consigne de tourner.':'')+'</span>'
}
function walkText(w){
  if(!w)return '0 m'
  if(!w.meters)return 'Même point sur la carte · prévoir 1 min pour vérifier le quai'
  const details=[...w.gates,w.steps?'escaliers':'',w.parking?'parking':'',w.permissive?'accès révocable':'',
    w.slopes.length?w.slopes.join(', ')+' (partiel)':'pente inconnue',
    Math.max(...w.gaps)>5?'écarts à vol d’oiseau hors calcul (départ / arrivée) '+w.gaps.join(' m / ')+' m':''].filter(Boolean)
  return w.meters+' m · '+minutes(w.seconds)+'<br>'+esc(w.streets.join(' → ')||'Chemins piétons')+'<br>'+esc(details.join(' · '))+landmarkText(w.landmarks)
}
const caution='Passage non vérifié, peut être fermé. Restez sur les trottoirs et passages autorisés. En cas de travaux ou de porte fermée, faites demi-tour.'
function renderWalk(paths){
  const output=$('output')
  output.replaceChildren()
  if(!paths.length){output.textContent='Pas de chemin vérifiable entre ces points dans la zone couverte (5 km maximum).';return}
  const ids=[$('a').dataset.id,$('b').dataset.id]
  if(ids.some(id=>['VAVAGN','VAVAGS','VALSUD'].includes(id))){
    output.append('AV83 évité · horaires des portes inconnus. '+(ids.includes('VALSUD')?'Fin au parking sud, sans traversée vers IKEA.':'Le trajet côté IKEA contourne le centre. Le parking sud est une destination distincte.'))
  }
  output.insertAdjacentHTML('beforeend','<p class="warning">'+caution+'</p>')
  paths.forEach((w,i)=>{
    const card=document.createElement('article')
    card.innerHTML='<h3>'+(i?'Variante':'À pied')+'</h3>'+walkText(w)+'<br><button>Voir sur la carte</button>'
    card.querySelector('button').onclick=()=>highlight([],[w])
    output.append(card)
  })
  if(paths.length===1)output.append('Aucun autre chemin trouvé.')
  else if(paths[0].gates.some(g=>paths[1].gates.includes(g))||paths.every(w=>w.permissive))
    output.append('Les deux chemins partagent un passage incertain. Aucun contournement vérifié.')
  highlight([],[paths[0]])
}
function render({plans,direct,note,start:requested},focus){
  const output=$('output')
  output.innerHTML='<small>Horaires théoriques · Heure de Toulon · Marche OSM · '+caution+'</small>'
  if(note) output.insertAdjacentHTML('beforeend','<p class="warning">'+esc(note)+'</p>')
  if(direct){
    const first=plans.find(p=>!p.warnings.some(w=>w.effect===1))
    const why=first?' · '+minutes(first.arrival-requested)+' en transports, attente comprise':' · aucun transport disponible'
    const card=document.createElement('article')
    card.innerHTML='<h3>À pied'+why+'</h3>'+walkText(direct)+'<br><button>Voir sur la carte</button>'
    card.querySelector('button').onclick=()=>highlight([],[direct])
    output.append(card)
    if(focus)highlight([],[direct])
  }
  if(!plans.length){
    output.append($("day").value>lastAdded?'Horaires non publiés pour cette date. Essayez une date couverte.':
      'Aucune liaison trouvée après cette heure avec un seul changement. Essayez demain matin ou choisissez un arrêt voisin.')
    return
  }
  const warned=plans.find(p=>p.severity>=2) || (plans[0].warnings.length?plans[0]:null)
  const safe=plans.filter(p=>!p.warnings.length)
  if(warned){
    output.innerHTML+='<div class="warning">'+warned.legs.map(l=>line(l.route)).join(' → ')+' · '+esc(warned.warnings[0].title)+
      (safe.length?' Un autre trajet sans alerte est proposé.':' Aucun trajet sans alerte trouvé.')+'</div>'
  }
  const allowed=plans.filter(p=>!p.warnings.some(a=>a.effect===1))
  const picks=new Set(allowed.slice(0,3))
  if(warned && safe.length)picks.add(safe[0])
  if(warned?.severity===3){
    const bus=safe.find(p=>p.legs.every(l=>routes[l.route].mode===3))
    if(bus){picks.add(bus);output.append("Service interrompu. En bus, prenez "+bus.legs.map(l=>line(l.route)).join(" puis ") + ".")}
  }
  for(const p of allowed){
    if(p.legs.length===1||p.legs.map(l=>line(l.route)).join()==='191,18'||p===warned)picks.add(p)
  }
  if(!picks.size){output.append('Service interrompu. Essayez un arrêt voisin ou un départ demain matin.');return}
  for(const p of picks){
    const article=document.createElement('article')
    const start=Math.floor((p.legs[0].start-p.before)/60)*60
    const arrival=Math.ceil(p.arrival/60)*60
    let html='<h3>'+clock(start)+' → '+clock(arrival)+' · '+minutes(p.arrival-requested)+' attente comprise</h3>'
    html+='<small>À pied au départ ≈ '+walkText(p.walks[0])+'</small>'
    p.legs.forEach((l,i)=>{
      const s=nameOf(l.via[0])
      if(i){
        const prev=p.legs[0]
        html+='<p>À '+nameOf(prev.via.at(-1))+', '+(p.walk?'marchez environ '+walkText(p.walks[1])+' vers '+s+' puis ':'')+'prenez le '+line(l.route)+'. Vous avez '+minutes(l.start-prev.end)+' pour changer.</p>'
      }
      html+='<p>'+badge(l.route)+' '+({3:'Bus',4:'Bateau',6:'Téléphérique'}[routes[l.route].mode])+' vers '+esc(l.direction)+' · '+minutes(l.end-l.start)+'<br>'+clock(l.start)+' '+s+'<br>'+clock(l.end)+' '+nameOf(l.via.at(-1))+'</p>'
    })
    html+='<small>À pied à l’arrivée ≈ '+walkText(p.walks.at(-1))+'</small>'
    for(const a of p.warnings)html+='<details class="warning"><summary>⚠ '+esc(a.title)+'</summary>'+esc(a.detail)+'</details>'
    article.innerHTML=html+'<button>Voir sur la carte</button>'
    article.querySelector('button').onclick=()=>highlight(p.legs.map(segment),p.walks)
    output.append(article)
  }
  if(focus&&!direct)highlight([...picks][0].legs.map(segment),[...picks][0].walks)
}
async function refresh(focus=false){
  const id=++generation
  try{
    const data=await get(query||'/alerts')
    if(id!==generation)return
    if(data.paths){
      renderWalk(data.paths)
      query=''
      if(mobile())$('output').scrollIntoView({block:'start'})
      return
    }
    traffic(data.alerts)
    if(data.plans){
      const signature=JSON.stringify([data.plans,data.direct,data.note,data.start])
      if(focus||signature!==$('output').dataset.last){
        render(data,true)
        $('output').dataset.last=signature
        if(mobile()&&focus)$('output').scrollIntoView({block:'start'})
      }
    }
  }catch{
    if(id===generation){traffic(null);delete $('output').dataset.last;if(query)$('output').textContent='Calcul indisponible. Relancez le serveur local.'}
  }
}
$('planner').onsubmit=e=>{
  e.preventDefault()
  const [a,b]=['a','b'].map(k=>{
    const value=norm($(k).value)
    return $(k).dataset.id||aliases[value]||matches(value).find(id=>norm(stops[id].name)===value)
  })
  if(search&&a)return showStop(a)
  if(search){$('output').textContent='Choisissez un arrêt dans la liste.';return}
  if(!a||!b||a===b){$('output').textContent='Sélectionnez deux lieux différents.';return}
  highlight([]);assign('a',a);assign('b',b)
  $('samples').hidden=true
  query=($('foot').checked?'/walk?':'/plan?')+new URLSearchParams({a,b,date:$('day').value,time:$('hour').value})
  $('output').textContent='Recherche en cours…'
  refresh(true)
}
function footMode(value){
  $('foot').checked=value
  $('day').disabled=$('hour').disabled=value
  $('coverage').hidden=value
}
$('foot').onchange=()=>{footMode($('foot').checked);clear()}
for(const [id,a,b] of [['boat','SMMAIN','TOSTMN'],['campus','UTLN','PLAGE'],
  ['val','COUDON','VAVAGN'],['south','COUDON','VALSUD'],['uni','COUDON','GACAMN'],['shop','COUDON','INTER']]){
  $(id).onclick=()=>{if(stops){footMode(a==='COUDON');assign('a',a);assign('b',b);$('planner').requestSubmit()}}
}
const vehicles=new Map()
async function updateVehicles(){
  if(!pressed('live')||!ready)return
  try{
    const data=await get('/vehicles')
    if(!pressed('live'))return
    const seen=new Set()
    for(const v of data){
      const key=v.trip_id||v.id
      if(!key)continue
      seen.add(key)
      if(!vehicles.has(key)){
        const el=document.createElement('span'),r=routes[v.route_id]
        el.className='marker vehicle'
        el.style.background=r?.color||'#14558e'
        el.style.textShadow='0 1px 3px black'
        el.textContent=(r?.mode===4?'⚓ ':'')+(r?.line||'?')
        vehicles.set(key,new maplibregl.Marker({element:el}).setLngLat([v.lon,v.lat]).addTo(map))
      }
      vehicles.get(key).setLngLat([v.lon,v.lat])
    }
    for(const [k,m] of vehicles)if(!seen.has(k)){m.remove();vehicles.delete(k)}
    $('status').textContent=seen.size+' positions récentes · relevé à '+new Date().toLocaleTimeString('fr-FR')
  }catch{if(pressed('live'))resetVehicles('Positions indisponibles')}
}
function resetVehicles(msg){
  vehicles.forEach(m=>m.remove());vehicles.clear();$('status').textContent=msg
}
$('live').onclick=()=>toggle('live')?updateVehicles():resetVehicles('')
setInterval(updateVehicles,15000)
setInterval(()=>refresh(),60000)
refresh()
get('/network').then(data=>{
  ;({routes,stops,shapes}=data)
  const iso=s=>s.replace(/(....)(..)(..)/,'$1-$2-$3')
  $('day').min=iso(data.info.feed_start_date)
  $('day').max=iso(data.info.feed_end_date)
  lastAdded=iso(data.info.last_added)
  $("coverage").textContent="Bus et bateaux · Dates publiées jusqu’au "+iso(data.info.last_added).split("-").reverse().join("/")
  $('go').disabled=false
  try{initMap()}catch{$('status').textContent='Carte indisponible. Vérifiez WebGL.'}
}).catch(()=>{$('output').textContent='Réseau indisponible. Lancez le serveur local.'})
