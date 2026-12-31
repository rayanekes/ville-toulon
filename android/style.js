// Adapt the prototype once at packaging time. No JavaScript runs on Android.
const fs=require('fs')
const location={origin:''}
const style=eval(fs.readFileSync('../prototype/basemap.js','utf8')+'\nvarStyle()')
style.sources.var.url='pmtiles://file://VAR_PATH'
style.glyphs='asset://fonts/{fontstack}/{range}.pbf'
for (const name of ['lines','stops','vehicles'])
  style.sources[name]={type:'geojson',data:name==='vehicles'?{type:'FeatureCollection',features:[]}:'asset://'+name+'.json'}
for (const [mode,width,color] of [[3,1.6,['get','color']],[4,4,'#075bd7'],[6,4,'#da4130']])
  style.layers.push({id:'line'+mode,type:'line',source:'lines',filter:['==',['get','mode'],mode],
    paint:{'line-width':width,'line-color':color,'line-opacity':mode===3?.46:.94,...(mode===4?{'line-dasharray':[2,1.4]}:{})}})
style.layers.push({id:'stops',source:'stops',type:'circle',minzoom:11,paint:{
  'circle-radius':['interpolate',['linear'],['zoom'],11,2,16,6],'circle-color':'white','circle-stroke-width':1.2,'circle-stroke-color':'#18588a'}})
style.layers.push({id:'cars',source:'vehicles',type:'circle',paint:{'circle-radius':10,'circle-color':'#164fdf','circle-stroke-color':'white','circle-stroke-width':2}})
style.layers.push({id:'numbers',source:'vehicles',type:'symbol',layout:{'text-field':['get','line'],'text-size':10,'text-font':['Noto Sans Regular'],'text-allow-overlap':true},paint:{'text-color':'white'}})
for(const l of style.layers) if(l.type==='symbol') l.layout['text-font']=['NotoSansRegular']
style.sources.chosen={type:'geojson',data:{type:'FeatureCollection',features:[]}}
style.layers.push({id:'selected',source:'chosen',type:'circle',paint:{'circle-radius':8,'circle-color':'#bd2450','circle-stroke-color':'white','circle-stroke-width':3}})
fs.writeFileSync('app/src/main/assets/style.json',JSON.stringify(style,null,2))
