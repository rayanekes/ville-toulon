package fr.rayane.tpmmistral

import java.text.Normalizer
import java.time.LocalDate

fun key(text:String)=Normalizer.normalize(text.lowercase(),Normalizer.Form.NFD)
    .replace("saint","st").replace(Regex("[^a-z0-9]"),"").removePrefix("les")

fun Network.describe(p:Plan,start:Int):String=buildString {
    appendLine(p.legs.joinToString(" + "){ lines[it.trip.line] ?: it.trip.line }+
        "   ·   arrivée ${clock(p.arrival)}   ·   ${minutes(p.arrival-start)} avec attente")
    if(p.before>0) appendLine("À pied jusqu’au départ · ${p.access.details()}")
    p.legs.forEachIndexed { index,l ->
        if(index==1) {
            val previous=p.legs.first().to.stop
            val move=if(previous==l.from.stop) "" else " puis rejoignez ${l.from.stop.name} (à pied en ${p.transfer.details()})"
            appendLine("À ${previous.name}, descendez$move pour prendre la ligne ${lines[l.trip.line]}.")
        }
        val mode=l.trip.vehicle
        appendLine("$mode ${lines[l.trip.line]} vers ${l.trip.direction} · ${minutes(l.to.arr-l.from.dep)}")
        appendLine("${clock(l.from.dep)} ${l.from.stop.name} → ${clock(l.to.arr)} ${l.to.stop.name}")
    }
    if(p.after>0) appendLine("À pied à l’arrivée · ${p.exit.details()}")
}

fun Network.route(a:Stop,b:Stop,day:LocalDate,start:Int,alerts:List<Notice>?,noBoat:Boolean=false,noSteps:Boolean=false):String {
    if(a.distance(b)<1) return "Choisissez deux lieux différents."
    val result=suggestions(a,b,day,start,if(noBoat) setOf("8M","18M","28M") else emptySet(),noSteps,
        disrupted=alerts.orEmpty().flatMap { it.lines }.toSet())
    val options=result.plans
    if(options.isEmpty()) return listOfNotNull(result.serviceNote,
        "Aucune liaison trouvée aujourd’hui ou demain avec un seul changement. Essayez le vélo ou un autre arrêt.").joinToString("\n")
    val excluded=if(result.tomorrow) emptySet() else alerts.orEmpty().flatMap { it.lines }.toSet()
    fun hit(p:Plan)=p.legs.any { it.trip.line in excluded }
    val affected=options.filter(::hit)
    val safe=options.filterNot(::hit)
    return buildString {
        result.serviceNote?.let { appendLine(it) }
        result.walkReason?.let { appendLine(it) }
        appendLine("Aujourd’hui dès ${clock(start)} · horaires théoriques")
        if(walking!=null) appendLine("Accès à vérifier sur place.")
        if(alerts==null) appendLine("Alertes indisponibles.")
        if(affected.isNotEmpty()) {
            val ids=affected.flatMap { it.legs }.map { it.trip.line }.intersect(excluded)
            appendLine("Alerte en cours sur ${ids.joinToString { lines[it]?:it }}. Consultez les détails en haut.")
            if(safe.isEmpty()) appendLine("Aucune alternative trouvée.")
            else appendLine("Autre trajet évitant ces lignes")
        }
        fun show(items:List<Plan>) {
            (items.take(5)+items.filter { it.legs.size==1 }).distinct().forEach {
                appendLine()
                if(it.legs.isEmpty()) appendLine("À pied · ${it.exit.details()}")
                else {
                    if(result.nextDay(it)) appendLine("Demain")
                    append(describe(it,if(result.nextDay(it)) start-86400 else start))
                }
            }
        }
        show(safe)
        if(affected.isNotEmpty()) {
            appendLine("\nTrajets touchés · service à vérifier")
            show(affected)
        }
    }
}
