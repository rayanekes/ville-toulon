package fr.rayane.tpmmistral

import java.text.Normalizer
import java.time.LocalDate

fun key(text:String)=Normalizer.normalize(text.lowercase(),Normalizer.Form.NFD)
    .replace("saint","st").replace(Regex("[^a-z0-9]"),"").removePrefix("les")

fun Network.describe(p:Plan,start:Int):String=buildString {
    appendLine(p.legs.joinToString(" + "){ lines[it.trip.line] ?: it.trip.line }+
        "   ·   arrivée ${clock(p.arrival)}   ·   ${minutes(p.arrival-start)} avec attente")
    if(p.before>0) appendLine("Marche estimée jusqu’au départ · ${minutes(p.before)}")
    p.legs.forEachIndexed { index,l ->
        if(index==1) {
            val previous=p.legs.first().to.stop
            val move=if(previous==l.from.stop) "" else " puis rejoignez ${l.from.stop.name} (marche estimée à ${minutes(p.change)})"
            appendLine("À ${previous.name}, descendez$move pour prendre la ligne ${lines[l.trip.line]}.")
        }
        val mode=when(l.trip.line) {
            "8M","18M","28M" -> "Bateau"
            "T" -> "Téléphérique"
            else -> "Bus"
        }
        appendLine("$mode ${lines[l.trip.line]} vers ${l.trip.direction} · ${minutes(l.to.arr-l.from.dep)}")
        appendLine("${clock(l.from.dep)} ${l.from.stop.name} → ${clock(l.to.arr)} ${l.to.stop.name}")
    }
    if(p.after>0) appendLine("Marche finale estimée · ${minutes(p.after)}")
}

fun Network.route(a:Stop,b:Stop,day:LocalDate,start:Int,alerts:List<Notice>?):String {
    if(a==b) return "Choisissez deux arrêts différents."
    val options=plans(a,b,day,start)
    if(options.isEmpty()) return "Aucun trajet trouvé aujourd’hui à partir de ${clock(start)} avec au plus un changement."
    val excluded=alerts.orEmpty().flatMap { it.lines }.toSet()
    fun hit(p:Plan)=p.legs.any { it.trip.line in excluded }
    val affected=options.filter(::hit)
    val safe=options.filterNot(::hit)
    return buildString {
        appendLine("Aujourd’hui dès ${clock(start)} · horaires théoriques")
        appendLine("Marche estimée à vol d’oiseau, accès à vérifier.")
        if(alerts==null) appendLine("Alertes indisponibles.")
        if(affected.isNotEmpty()) {
            val ids=affected.flatMap { it.legs }.map { it.trip.line }.intersect(excluded)
            appendLine("⚠ Alerte en cours sur ${ids.joinToString { lines[it]?:it }}. Consultez les détails en haut.")
            if(safe.isEmpty()) appendLine("Aucune alternative trouvée.")
            else appendLine("Autre trajet évitant ces lignes")
        }
        fun show(items:List<Plan>) {
            (items.take(5)+items.filter { it.legs.size==1 }).distinct().forEach {
                appendLine()
                append(describe(it,start))
            }
        }
        show(safe)
        if(affected.isNotEmpty()) {
            appendLine("\nTrajets touchés · service à vérifier")
            show(affected)
        }
    }
}
