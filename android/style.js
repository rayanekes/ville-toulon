// Build both native styles from the same local layers. No remote glyph or sprite requests.
const fs=require('fs')
const location={origin:''}
const base=fs.readFileSync('../prototype/basemap.js','utf8')
for (const night of [false,true]) {
  const style=eval(base+'\nvarStyle()')
  style.sources.var.url='pmtiles://file://VAR_PATH'
  style.glyphs='asset://fonts/{fontstack}/{range}.pbf'
  for (const name of ['lines','stops','labels','landmarks'])
    style.sources[name]={type:'geojson',data:'asset://'+name+'.json'}
  const select=(light,dark)=>night?dark:light
  const halo=select('#fffefa','#19283b')
  const zoom=(...stops)=>['interpolate',['linear'],['zoom'],...stops]
  const layer=id=>style.layers.find(l=>l.id===id)
  layer('land').paint['background-color']=select('#f3f2ec','#27384b')
  for(const [id,color] of [['sea',select('#acdaed','#10283e')],['green',select('#cfe7d2','#174d48')],['houses',select('#e2dfd9','#3a4960')]])
    layer(id).paint['fill-color']=color
  layer('roads').paint['line-color']=['match',['get','kind'],['highway','major_road'],select('#f6d79e','#7c8798'),'rail',select('#bdc4ca','#596c80'),select('#ffffff','#506178')]
  layer('roads').filter=['all',layer('roads').filter,['!=',['get','kind'],'ferry']]
  layer('paths').minzoom=14
  layer('paths').paint['line-opacity']=zoom(14,.48,17,.85)
  layer('paths').paint['line-color']=select('#ac8973','#af9c91')
  // Only known building heights, capped for readability at street level.
  style.layers.splice(style.layers.indexOf(layer('roads')),0,{
    id:'heights',type:'fill-extrusion',source:'var','source-layer':'buildings',minzoom:16,
    filter:['has','height'],paint:{'fill-extrusion-color':select('#e9e5e0','#465775'),
      'fill-extrusion-height':['min',22,['number',['get','height'],0]],
      'fill-extrusion-opacity':zoom(16,0,17,.64)}})
  for(const l of style.layers) if(l.type==='symbol') {
    l.layout['text-font']=['NotoSansRegular']
    l.paint={'text-color':select('#42586b','#d4e3ef'),'text-halo-color':halo,'text-halo-width':1.5}
  }
  layer('streets').layout['text-size']=zoom(13,10,17,13)
  layer('streets').layout['symbol-spacing']=430
  for(const [mode,width,color] of [[3,1.3,['get','color']],[4,2.4,select('#2884bb','#54c3df')],[6,2.2,'#de7554']])
    style.layers.push({id:'line'+mode,type:'line',source:'lines',filter:['==',['get','mode'],mode],
      paint:{'line-width':width,'line-color':color,'line-opacity':mode===3?zoom(11,.025,15,.12,18,.06):.74,
        ...(mode===4?{'line-dasharray':[2,2]}:{})}})
  style.layers.push({id:'stops',source:'stops',type:'circle',minzoom:13,paint:{
    'circle-radius':zoom(13,1.5,17,3.8),'circle-color':select('#2e42c9','#95baff'),'circle-stroke-width':1,'circle-stroke-color':halo}})
  const hue=['match',['get','icon'],
    ['market','shop'],select('#885606','#ffda7c'),
    ['food','coffee','bread'],select('#ab4814','#ffb278'),
    ['parking','bus'],select('#1e5798','#95c7ff'),
    'boat',select('#016c77','#6de1da'),
    ['campus','hotel'],select('#67449c','#d2afff'),
    'nature',select('#2f7554','#86dfa2'),
    'health',select('#ac385c','#ffa0c4'),select('#505c73','#c3ceea')]
  layer('streets').filter=['all',['has','name'],['!=',['get','kind'],'ferry']]
  // Native symbol placement tries higher layers first. A hidden label can
  // still leave a small, collision-tested dot at the actual location.
  for(const [id,minzoom,op] of [['dots',13,'!='],['local-dots',15,'==']])
    style.layers.push({id,type:'symbol',source:'labels',minzoom,
    filter:[op,['get','icon'],'place'],layout:{
    'icon-image':['concat','dot-',['get','icon']],'icon-size':zoom(13,.25,16,.47,20,.78),'icon-padding':2}})
  for(const rank of [17,16,15,14,13,12,11]) {
    const major=rank<=14
    const layout={'text-field':['get','name'],'text-font':['NotoSansRegular'],
      'text-size':major?zoom(11,12,16,14.5):zoom(14,11,18,13),'text-max-width':10,'text-padding':4}
    if(major) Object.assign(layout,{'icon-image':['get','icon'],'icon-size':.54,
      'text-anchor':'left','text-offset':[.92,0],'icon-padding':2})
    style.layers.push({id:'near'+rank,type:'symbol',source:'labels',minzoom:rank,
      filter:['==',['get','rank'],rank],layout,
      paint:{'text-color':hue,'text-halo-color':halo,'text-halo-width':1.65}})
  }
  // Keep the name of a major place if its full badge and title collide.
  // Lower priority than the full symbol, above the minor dots.
  const medium=layer('near15')
  style.layers.splice(style.layers.indexOf(layer('near17')),0,{
    ...medium,id:'major-names',minzoom:14,
    filter:['<=',['get','rank'],14],
    layout:{...medium.layout,'text-size':12,'text-padding':5}
  })
  // At street scale individual shops and cafés become landmarks. Their
  // name-only layer remains a fallback when a badge would not fit.
  layer('near17').minzoom=18
  const streets=layer('streets')
  style.layers.splice(style.layers.indexOf(streets),1)
  style.layers.splice(style.layers.indexOf(layer('near14')),0,streets)
  const majorLayer=layer('near14')
  style.layers.splice(style.layers.indexOf(streets),0,{
    ...majorLayer,id:'street-icons',minzoom:16,
    filter:['all',['>=',['get','rank'],15],['!=',['get','icon'],'place']],
    layout:{...majorLayer.layout,'text-size':13,'icon-size':.48,'text-padding':9}
  })
  style.layers.push({id:'walking',type:'symbol',source:'landmarks',minzoom:17,layout:{
    'icon-image':['get','icon'],'icon-size':zoom(17,.44,19,.63),'icon-padding':3}})
  style.sources.chosen={type:'geojson',data:{type:'FeatureCollection',features:[]}}
  style.layers.push({id:'selected',source:'chosen',type:'circle',paint:{'circle-radius':7,'circle-color':'#c43860','circle-stroke-color':'white','circle-stroke-width':3}})
  fs.writeFileSync('app/src/main/assets/style'+(night?'-night':'')+'.json',JSON.stringify(style,null,2))
}
