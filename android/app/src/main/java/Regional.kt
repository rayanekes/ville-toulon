package fr.rayane.tpmmistral

import java.io.InputStream
import java.util.zip.GZIPInputStream

// Keep Mistral IDs unchanged (GTFS-RT, shortcuts). Prefix every foreign key
// in the regional packs, even when two operators use the same service ID.
val tpmNetworks=listOf("sncf","prox","express")
val Stop.rail get()=id.startsWith("sncf:")
val Trip.rail get()=line.startsWith("sncf:")
val Trip.vehicle get()=when {
    rail -> "Train"
    line.startsWith("prox:") || line.startsWith("express:") -> "Car"
    line in setOf("8M","18M","28M") -> "Bateau"
    line=="T" -> "Téléphérique"
    else -> "Bus"
}

internal fun Network.loadRegion(name:String,input:InputStream,calendar:(List<String>)->Unit,exception:(List<String>)->Unit) {
    var trip:Trip?=null
    GZIPInputStream(input).bufferedReader().use { reader->
        require(reader.readLine()=="PACA1\t$name")
        reader.forEachLine { row->
            val r=row.split('\t')
            fun id(index:Int)="$name:${r[index]}"
            val k=id(1)
            when(r[0]) {
                "S" -> stops[k]=Stop(k,r[2],r[3].toDouble(),r[4].toDouble(),if(name=="sncf") "Gare TER" else "Arrêt ZOU")
                "R" -> { lines[k]=r[2]; colors[k]="#"+r[3] }
                "W" -> calendar(listOf(k)+r.drop(2))
                "D" -> exception(listOf(k)+r.drop(2))
                "T" -> {
                    trip=Trip(k,id(2),id(3),terminus=r[4])
                    trips[k]=trip!!
                }
                "C" -> trip!!.calls.add(Call(stops.getValue(id(2)),r[3].toInt(),r[4].toInt(),r[1].toInt(),r[5]=="1",r[6]=="1"))
                else -> error("Format régional inconnu")
            }
        }
    }
}
