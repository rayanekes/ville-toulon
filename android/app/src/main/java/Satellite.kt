package fr.rayane.tpmmistral

const val ORTHO="https://data.geopf.fr/wmts?SERVICE=WMTS&VERSION=1.0.0&REQUEST=GetTile"+
    "&LAYER=ORTHOIMAGERY.ORTHOPHOTOS&STYLE=normal&FORMAT=image/jpeg&TILEMATRIXSET=PM"+
    "&TILEMATRIX={z}&TILECOL={x}&TILEROW={y}"

// Every activation gets a distinct source ID. A late error on a removed
// source must never turn off a new session or report a plan tile as an IGN error.
class Satellite {
    private var sequence=0
    var source:String?=null
        private set
    fun enable():String = "ign-${++sequence}".also { source=it }
    fun disable(id:String):Boolean {
        if(id!=source) return false
        source=null
        return true
    }
}
