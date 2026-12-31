// Protomaps Basemap v4. Les symboles utilisent uniquement les glyphes locaux.
function varStyle(){
  const layer=(id,sourceLayer,type,paint,options={})=>({
    id,source:'var','source-layer':sourceLayer,type,paint,...options
  })
  const kind=['get','kind']
  const path=['==',kind,'path']
  const label=(id,sourceLayer,minzoom,size,placement)=>layer(id,sourceLayer,'symbol',{
    'text-color':'#263748','text-halo-color':'#ffffff','text-halo-width':2
  },{minzoom,filter:['has','name'],layout:{
    'text-field':['get','name'],'text-font':['Noto Sans Regular'],
    'text-size':size,'symbol-placement':placement,'symbol-spacing':320
  }})
  return {
    version:8,
    glyphs:location.origin+'/fonts/{range}.pbf?font={fontstack}',
    sources:{var:{type:'vector',url:'pmtiles://'+location.origin+'/var.pmtiles',
      attribution:'© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> · Protomaps'}},
    layers:[
      {id:'land',type:'background',paint:{'background-color':'#f3f1e9'}},
      layer('green','landuse','fill',{'fill-color':'#cee5c6'},
        {filter:['in',kind,['literal',['park','forest','wood','nature_reserve','grass','garden','scrub']]]}),
      layer('sea','water','fill',{'fill-color':'#abd9f2'},{filter:['==',['geometry-type'],'Polygon']}),
      layer('houses','buildings','fill',{'fill-color':'#dcd7d0'},{minzoom:14}),
      layer('roads','roads','line',{
        'line-color':['match',kind,['highway','major_road'],'#efc578','rail','#98a1ac','#fff'],
        'line-width':['interpolate',['linear'],['zoom'],9,0.7,14,3,18,12]
      },{filter:['!',path]}),
      layer('paths','roads','line',{'line-color':'#995337','line-dasharray':[2,1.3],
        'line-width':['interpolate',['linear'],['zoom'],13,1,18,2.6]},
        {filter:path,minzoom:13}),
      label('towns','places',8,15,'point'),
      label('streets','roads',13,14,'line')
    ]
  }
}
