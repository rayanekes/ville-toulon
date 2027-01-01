# TPM Mistral pour Android

Projet de Rayane Kessouli. « TPM Mistral » reste un nom provisoire. Cette version de test 0.15 est signée en mode debug. Elle n’a pas été publiée.

## Version 0.15 (15) · 1er janvier 2027

[APK de test signé](app-tpm-mistral-debug.apk) · [Mesures, sources et limites](../ETAT.md) · [Fiche lieu](tache-19/apres.png)

**Itinéraire** utilise une position obtenue depuis moins de deux minutes ou ouvre le choix du départ. Pour imposer un lieu sans utiliser le GPS, choisissez **Partir d’ici** ou **Arriver ici**, puis cherchez l’autre point. Dans Transports, les durées incluent toute l’attente depuis l’heure demandée. Touchez une autre proposition sous la première pour changer le parcours. La marche peut arriver en tête, y compris si elle est longue. Vérifiez la distance et les avertissements d’accès.

Cherchez « gare de Toulon », « La Pauline », « gare La Garde », « gare d’Hyères » ou ouvrez **Gares TER**. La fiche de la gare donne les départs du périmètre intégré. Les trains C6 et C9 et les cars ZOU sont théoriques. Les tracés sans géométrie suivent un schéma entre arrêts. Seul Mistral alimente les positions, les prévisions et les perturbations. Un trajet comporte au plus deux véhicules. Le temps de changement prévu pour un TER est de cinq minutes en plus du chemin calculé. Les accès aux quais restent à vérifier.

### Régénération des données régionales

Depuis la racine, avec Python 3 et curl, lancer `python3 -B scripts/paca.py`, puis `(cd android && python3 -B prepare.py)`. Les trois sources du Point d’accès national sont mises en cache dans `.build/t19/` sous les noms sncf.zip, prox.zip et express.zip. Déplacer ces archives hors du cache avant une actualisation. Conserver les versions actuelles pour rejouer exactement les tests datés. Les paquets .paca sont des TSV gzip avec en-tête PACA1. La liste des paquets est dans Regional.kt. Android traite les suffixes .gz spécialement pendant la compilation, d’où cette extension dédiée.

`python3 -B scripts/paca.py --positions` mesure les deux flux ZOU en quatre lectures espacées d’au moins quatre secondes par flux. Les échantillons ne sont pas inclus dans l’APK. Pour générer les archives cartographiques locales et leur catalogue, lancer `python3 -B android/territories.py` dans un environnement avec pmtiles 3.8.2. Les fichiers de test se trouvent dans `.build/t19/territories/`. Aucun hébergement ni gestionnaire de téléchargement dans cette version.

## Historique · Version 0.14 (14) · 1er janvier 2027

[APK signé de test](app-tpm-mistral-debug.apk) · [Diagnostic et limites](../ETAT.md) · [Captures sur émulateur](tache-18/)

Cherchez « Pôle des écoles Méditerranée » ou « PEM ». L’école se trouve à Saint-Mandrier. Le point d’arrivée est sur la voie publique côté nord, avant le portail. Le ponton du même nom est un autre résultat. Le 1er janvier, les horaires sont réduits. Si le départ est éloigné d’au moins une heure, la fiche affiche la durée à partir du départ à pied. Si aucun trajet ne reste, elle cherche aussi demain. Relancez le calcul le jour du départ pour le suivi.

Les quatre modes fonctionnent hors ligne dans la zone des graphes. Changez leur ordre dans les préférences pour fixer le mode par défaut. En Auto et à Vélo, les points bleus marquent les extrémités du tracé routable. Le GPS suit la progression, la distance et l’heure d’arrivée selon les voies restantes. Les éventuels accès hors tracé sont exclus du temps. Pas de consignes virage par virage, de trafic, de stationnement ni de prise en compte de toutes les interdictions de tourner. À pied, vérifiez les trottoirs et les traversées indiqués comme incertains.

Pour les bus, activez les véhicules puis touchez « Suivre un bus proche » lorsque des positions sont disponibles. La fiche du véhicule précise si la position est estimée. En recherche, toute la place entre le champ et le clavier est réservée à la liste.

Les sections datées ci-dessous décrivent les versions précédentes.

## Suivi du 31 décembre 2026 · 0.13 (13)

[APK debug local](app-tpm-mistral-debug.apk) · [État et essais](../ETAT.md) · [Suivi en bus](nuit-013/ride191.png) · [Écran verrouillé](nuit-013/gpslock.png)

- **Démarrer le trajet** suit votre position GPS. Choisissez un trajet et accordez la localisation précise pendant l’utilisation. La position reste sur le téléphone. Un appui long lance la simulation, limitée à l’écran de l’application.
- **Suivre le bus** utilise les mesures du réseau. Activez le bouton bus à droite de la carte. Touchez un véhicule, puis « Suivre le bus » et choisissez la descente. « Suivre un bus · arrêt proche » recherche les courses qui desservent encore le quai sélectionné. Sans quai sélectionné, le point de référence est le lieu choisi, une position récente ou le centre du plan. Le bus en or reste au centre jusqu’à un déplacement manuel du plan. Touchez « Recentrer » pour le retrouver.
- **Alternatives** ouvre les autres trajets disponibles. Touchez une proposition pour changer. Le guidage continue pendant la comparaison. À bord, une correspondance démarre au prochain arrêt utilisable. Depuis le mode bus, le passage au GPS pour la correspondance demande confirmation.
- **Quitter la carte** avec Accueil ou Retour conserve le suivi réel. Autorisez les notifications si vous voulez lire les étapes écran verrouillé. Le nom des arrêts et les consignes peuvent alors être visibles sans déverrouillage. Touchez la notification pour rouvrir le suivi. « Arrêter » termine la session depuis la carte ou la notification. À l’arrivée, le GPS s’arrête immédiatement et la fiche reste visible environ 15 secondes.
- **Hors ligne**, le plan local, le GPS et les horaires embarqués restent utilisables. Le mode bus dépend des positions publiées par le réseau. Sans mesure récente, le suivi se met en pause. Les alertes sont indicatives. Vérifiez le nom du prochain arrêt dans le véhicule et les accès piétons sur place.

Le classement, les restrictions de confidentialité, l’affichage permanent et les vibrations dépendent d’Android et de vos réglages. Les sections antérieures décrivent les anciennes versions.


## Nuit du 31 décembre 2026 · 0.12 (12)

[APK debug](app-tpm-mistral-debug.apk) · [Rapport de la nuit](../ETAT.md) · [Accueil](nuit-012/home.png) · [Trajet 191](nuit-012/191.png)

Touchez le signet sur une fiche pour retrouver le lieu à l’accueil et dans la recherche. Retouchez-le pour le retirer. Les points GPS ne sont pas enregistrés. Pour deux quais proches de même nom, « côté nord » ou « côté sud » décrit leur emplacement. Vérifiez la destination du bus sur la fiche.

Les curseurs ouvrent les préférences. L’ordre, le tri et les exclusions sont mémorisés localement. Les deux flèches entre les lieux inversent le trajet. Faites glisser la poignée vers le haut et faites défiler pour comparer la durée, la marche, les changements et les perturbations. Maintenez **Démarrer** pour simuler sans GPS. Les véhicules restent éteints au lancement. Les indications « Prévu », « Temps réel », « Annulé » et « Arrêt non desservi » se lisent sous chaque heure.

Le plan local commence à s’afficher pendant la préparation de la recherche. Les tronçons en véhicule utilisent la forme GTFS quand les arrêts correspondent, sinon une liaison approchée entre arrêts. Le mode Auto et le mode Vélo restent sans calcul. Le suivi réel nécessite la localisation et l’application ouverte. Les mesures et limites sont détaillées dans le rapport. Les sections antérieures décrivent les anciennes versions.

## Tâche 17 · 31 décembre 2026 · 0.11 (11)

La carte masque les véhicules dont la ligne, la course ou le tracé ne peuvent pas être vérifiés dans le GTFS embarqué. Elle écarte aussi les mesures à 30 m ou plus du tracé de la course. En cas de cap opposé, le marqueur reste sur la mesure reçue. Une déviation réelle peut donc faire disparaître un véhicule jusqu’à son retour sur le tracé. [Détails et tests](../ETAT.md).

## Tâche 16 · 31 décembre 2026 · 0.10 (10)

Le plan hors ligne couvre TPM et les îles d’Hyères. Au premier lancement de la 0.10, Android copie la carte de 18,54 Mo dans le stockage privé et retire l’ancienne copie du Var après réussite. La recherche garde son index d’origine. Un résultat hors zone peut donc s’afficher sans fond de carte. [Mesures et couverture](../ETAT.md).

## Tâche 15 · 31 décembre 2026 · 0.9 (9)

Depuis le campus, cherchez **Hôtel de Ville Toulon** et choisissez **Mairie de Toulon**. Les quais « Hôtel de Ville (La Garde) » restent disponibles. Le 31 décembre à 16 h 46, le test depuis Parking Nord donne le 191 jusqu’à Strasbourg puis 580 m à pied, soit 39 min avec attente. En marche seule, 10 843 m et 2 h 21. Les horaires sont théoriques.

Le graphe reconstruit relie le campus au centre. Les tronçons sans trottoir renseigné déclenchent un avertissement. Vérifiez les accès UTLN et les trottoirs sur place. AV83 reste exclu, y compris pour les marches estimées. Quand aucun trajet ne passe à 600 m, un second essai autorise 800 m depuis ou vers un point hors arrêt, uniquement sur des chemins du graphe. [Résultats et limites](../ETAT.md).

51/51 tests JVM et 24/24 tests du prototype. APK debug signé v2, même certificat que la 0.8.

## Tâche 14 · 31 décembre 2026 · 0.8 (8)

Faites glisser la poignée entre trois hauteurs. Les résultats, dix catégories et préférences partagent la fiche. Touchez les curseurs à droite de la recherche pour classer les modes. Dans un trajet, touchez le départ ou l’arrivée pour le modifier. Les préférences de marche et de correspondances reviennent au trajet rapide au-delà de +50 % ou +30 min, au premier seuil dépassé. Les exclusions restent actives.

Le bouton des calques bascule entre plan local et [photos aériennes IGN BD ORTHO®](https://www.data.gouv.fr/datasets/bd-ortho-r) sous Licence Ouverte 2.0. [Flux WMTS](https://cartes.gouv.fr/aide/fr/guides-utilisateur/utiliser-les-services-de-la-geoplateforme/diffusion/wmts/) en ligne, sans image embarquée. L’IGN reçoit les indices des tuiles consultées. En cas d’échec, retour au plan. Le thème suit Android. Les volumes des bâtiments renseignés apparaissent au zoom 16, les repères piétons au zoom 17.

En suivi à pied, la flèche indique la position du prochain passage ou pont emprunté. Elle se base sur le cap de marche, à défaut sur le sens du chemin. La distance est directe. Restez sur le chemin et respectez les passages autorisés. Pour essayer sans GPS, maintenez **Démarrer** puis choisissez **Simuler**. Le trajet du Coudon vers Campus emprunte une passerelle.

44/44 tests JVM, signature v2 vérifiée. Le rendu sur Pixel et la marche réelle restent à vérifier. Les sections numérotées suivantes décrivent les versions précédentes.

## Tâche 13 · 31 décembre 2026 · modes en 0.7

Les flèches des préférences classent les quatre modes. SharedPreferences conserve cet ordre pour les boutons, la recommandation et le mode sélectionné par défaut.

Le changement de mode conserve les deux lieux. À pied, tracé OSM local jusqu’à 30 km, passages et suivi, durée estimée entre points raccordés au graphe. Auto et Vélo affichent une limite explicite car le graphe piéton ne conserve pas les restrictions de circulation.

En transport en commun, priorité à l’arrivée la plus tôt par défaut, au temps de marche cumulé ou au nombre de correspondances (une maximum). Les lignes sans perturbation restent prioritaires à l’écran. Les options excluent les bateaux-bus ou les escaliers connus et, dans ce dernier cas, les marches sans chemin confirmé.

APK debug 0.7 (code 7) dans `android/app-tpm-mistral-debug.apk`. 36 tests JVM réussis sur 36, signature vérifiée. Vérification visuelle sur Pixel réservée à Arli.

## Tâche 12 · 31 décembre 2026 · proximité et carte en 0.6

« Trouver à proximité » propose huit catégories à faire défiler sur l’accueil et dans la recherche vide. Depuis la position de moins de deux minutes ou le centre carte, tri des 40 candidats les plus proches à vol d’oiseau et affichage de 20 résultats maximum. Graphe piéton local jusqu’à 3 km, sinon distance approximative à vol d’oiseau. Commerces et campus OSM, arrêts et bateaux-bus GTFS.

Carte claire pastel, pictogrammes et noms avec anticollision selon le zoom. Pas de nouveau relief ni de mode sombre. APK debug 0.6 (code 6) dans `android/app-tpm-mistral-debug.apk`. 33 tests JVM réussis sur 33, signature vérifiée. Rendu et fluidité à vérifier par Arli sur Pixel.

## Tâche 11 · 31 décembre 2026 · fluidité des véhicules en 0.5

Test fenêtre de Rayane sur la 0.3 à 13 h 02 — « C un peu bon mais il reste bloqué puis il avance très rapidement et puis bloqué tant que le bus roule normalement ».

La 0.4 pouvait déjà atteindre son plafond de 20 s à réception. Le raccord de 2 s amplifiait ensuite les écarts. La 0.5 conserve le flux direct et la cadence nominale de 5 s. Elle avance à vitesse constante sur le tracé pendant les 30 premières secondes depuis la mesure, avec une moyenne des trois dernières vitesses disponibles plafonnées à 14 m/s. Vitesse explicite nulle, arrêt signalé ou terminus coupent l’anticipation et réinitialisent la moyenne.

Chaque nouvelle mesure de la même course reprend la position affichée. L’écart se résorbe sur au moins 6 s, à 4 m/s de correction maximum en mouvement et 60 % de la vitesse de croisière au plus (18 m/s au total). À l’arrêt, seul le raccord à la mesure continue, à 6 m/s maximum. Le calque des véhicules demande un redessin après 50 ms si un marqueur visible bouge. Les textes sont actualisés chaque seconde. Badge d’âge, ≈ estimé, gris à 30 s et retrait après 60 s conservés.

Limites — Hors tracé, le cap est prolongé en ligne droite jusqu’à 30 s (jusqu’à 420 m au lieu de 35 m), avec risque d’écart en virage. Un gros écart peut prendre plusieurs publications à corriger. Une correction peut continuer après 30 s. Sans vitesse exploitable, aucune anticipation. Fluidité réelle, consommation et latence sur Pixel à vérifier par Arli.

Validation — 32/32 tests JVM, dont les 28 scénarios précédents (attentes adaptées pour interpolation, bounds, smoothOffTrack et speedAroundBend) et 4 nouveaux tests. APK debug signé version 0.5, code 5, dans `android/app-tpm-mistral-debug.apk`. Aucune installation ni publication GitHub.

## Tâche 10 · 31 décembre 2026 · latence des véhicules

Rayane observe un retard sur Pixel 8 en 0.3 à 12 h 58. Quatre relevés directs d’Arli vers 13 h, espacés de 5 s, donnent 158 à 159 véhicules par réponse (~12,4 ko). À réception, l’en-tête a déjà 12,9 à 22,2 s et les positions ont un âge médian de 20,9 à 29,2 s (p90 de 101 à 115 s, maximum de 280 à 297 s). Le téléchargement direct prend 0,76 à 0,91 s. Ces âges incluent le transport et ne se cumulent pas. L’application ne peut pas accélérer la production des mesures Mistral.

| Poste | 0.3 | 0.4 |
|---|---|---|
| Intervalle nominal entre départs | 15 s | 5 s |
| Attente d’une publication jusqu’au prochain départ, phase uniforme | 7,5 s en moyenne, jusqu’à 15 s | 2,5 s en moyenne, jusqu’à 5 s |
| Accès HTTP | redirection 302, 0,35 s sur un essai V16 | URL directe |
| Projection depuis la mesure | 20 s et 150 m au maximum, 35 m hors tracé | mêmes plafonds |
| Raccord des positions proches | 4 s | 2 s vers la position estimée |
| Rendu périodique | 2 Hz | 2 Hz, attente nominale de 0 à 0,5 s |
| Vieillissement | gris après 45 s, retrait après 90 s | gris dès 30 s, retrait après 60 s |

**Gain calculé** de 5 s en moyenne sur l’attente de récupération, sous réseau disponible sans recul. Le raccord commence immédiatement et ne représente pas un délai fixe à additionner. Aucun gain de bout en bout mesuré sur Pixel. Une réponse peut répéter les mêmes positions.

- [Source officielle data.gouv.fr](https://www.data.gouv.fr/api/1/datasets/r/9fe8291c-2fb2-4f89-b578-282ba05dd999) vers [VehiclePosition direct](https://feed-rdtpm-toulon.ratpdev.com/VehiclePosition/GTFS-RT). Aucun délai de cache annoncé sur la réponse directe contrôlée. Bus activé au premier plan hors simulation uniquement, une requête à la fois, environ 149 ko/min hors en-têtes contre 50 auparavant. Respect de max-age, Age, Expires et Retry-After. Recul de 10, 20, 40, 80 puis 120 s sauf délai serveur supérieur. Les dernières mesures restent visibles jusqu’à expiration. TripUpdate conserve sa cadence de 30 s en approche.
- Vitesse récente sur la distance parcourue le long du tracé compatible entre deux mesures espacées de 3 à 45 s, sinon distance directe plausible ou vitesse du flux. Exemple à 5 m/s, une mesure de 25 s permet une avance maximale de 100 m. Le véhicule peut avoir freiné, tourné ou marqué un arrêt. Le badge indique l’âge de la mesure en secondes, ≈ signifie « estimé ». La fiche suit les nouvelles mesures chaque seconde. Les grands écarts ou changements de course peuvent encore entraîner un repositionnement immédiat.

**[APK debug 0.4](app-tpm-mistral-debug.apk)** · version 4 · 143 475 025 octets · signature v2 vérifiée, même certificat que la 0.3. 28/28 tests JVM réussis, dont 23 existants et 5 nouveaux (cadence, délais HTTP, expiration, raccord hors tracé, vitesse en virage). Installation Pixel et publication GitHub laissées à Arli.

## Tâche 9 · 31 décembre 2026

**Ancien APK debug 0.3** (version 3, 143 471 010 octets, signature v2 vérifiée). Pixel 8 absent des contrôles ADB. Aucune désinstallation, installation ou capture pour cette tâche. Les captures ci-dessous concernent la 0.2.

- **Bus** reste éteint au lancement. Toucher le bouton ou « Afficher les véhicules » dans le suivi réel. Retoucher le texte du suivi pour masquer. VehiclePosition toutes les 15 s au premier plan uniquement, avec arrêt des interrogations en simulation. Les alertes et passages restent indépendants. Aucun GPS utilisateur envoyé.
- **Relevé officiel rejoué** le 31/12 vers 12 h 29, à l’heure de l’en-tête + 5 s. 147 positions retenues sur 161, dont 140 bus identifiés (deux sur la 98), trois bateaux (8M, 18M, 28M), quatre lignes inconnues « ? », aucune cabine. 127 compatibles avec le tracé de la course. Le nombre affiché dépend du cadrage et du masquage des chevauchements. Ni comptage à l’écran, ni fluidité ou autonomie vérifiés sur téléphone.
- **Mouvement** redessiné deux fois par seconde sur une vue Canvas alignée sur MapLibre. Raccord sur 4 s entre positions proches, le long de la forme GTFS si écart inférieur à 30 m et sens compatible. Cap du flux, sinon déplacement ou tangente du tracé. Vitesse déduite des mesures ou donnée du flux plafonnée. Projection limitée à 20 s et 150 m, ou 35 m hors tracé. Une boucle, une déviation ou un arrêt peuvent fausser cette estimation. Bandeau avec plage des âges, fiche au toucher avec âge à l’ouverture, direction et état. Badge gris après 45 s, retrait au-delà de 90 s ou si mesure non datée. En cas d’échec, positions effacées et horaires théoriques disponibles.
- **À partir du zoom 15**, volumes simples en projection orthographique inclinée, orientés selon la carte. Bus bleu Majorelle, argent et blanc, vitres sombres, T suggéré, girouette de face et badge de ligne. Navette à proue pointue, cabine vitrée, pont ouvert et timonerie surélevée. Cabine sur T si diffusée. Références fournies par Arli, RMTT 2021–2030 sur mes-annees-50.fr et Métropole TPM. Dessins originaux sans image ni logo repris, proportions symboliques.
- **Taille** non établie par le [GTFS et les flux Mistral](https://transport.data.gouv.fr/datasets/reseau-de-transport-urbain-de-la-metropole-toulon-provence-mediterranee/). Pas de table de parc dans le ZIP. Descripteurs VehiclePosition et TripUpdate observés avec id et label, sans modèle, longueur, capacité ou extension de taille repérée. [SIRI](https://transport.data.gouv.fr/resources/81029) interrogé ponctuellement, hors application. VehicleMonitoring indique lowFloor (plancher bas) pour 1 sur la 2 et 574 et 582 sur la 98. Cela ne distingue pas un court, un 12 m ou un articulé. La 98 seule a une silhouette courte « taille estimée par ligne » selon Rayane. Ailleurs silhouette standard, taille inconnue, y compris 1, 3 et 12. Aucun articulé attribué sans preuve.
- **Démarrer** avec véhicules activés. Avant chaque montée, halo doré sur la course correspondante, à défaut sur les véhicules de la même ligne à moins de 1,5 km du quai, sens incertain. Décompte selon TripUpdate interrogé environ toutes les 30 s pendant l’approche si course et arrêt compatibles, sinon départ théorique. Le suivi GPS et les alertes de départ manqué gardent le calendrier initial. La simulation reste séparée.
- **23/23 tests JVM réussis** dont les 17 précédents (28M en 22 min, 191 puis 18, recherche et suivi simulé), cap, interpolation, limites, âge, choix du modèle et relecture hors ligne sur le tracé 28M.

## Tâche 8 · 31 décembre 2026

**Ancien APK debug 0.2** · 143 419 070 octets · signature v2 vérifiée. Installation propre sur Pixel 8, désinstallation confirmée, aucun paquet restant avant installation, un seul paquet version 2 après installation, lancement à froid réussi.

[Accueil](capture-tache8-accueil.png) · [Recherche](capture-tache8-recherche.png) · [Appui long](capture-tache8-point.png) · [Itinéraire](capture-tache8-itineraire.png) · [Marche simulée](capture-tache8-suivi.png) · [Bus simulé](capture-tache8-bus.png)

### Suivre un trajet

1. Choisir le départ et l’arrivée. Faire défiler les fiches pour choisir une autre proposition. Les badges reprennent les couleurs du réseau. Le bouton bleu **Démarrer** suit la proposition sélectionnée.
2. Autoriser la position précise et, pour les alertes, les notifications. La position reste sur le téléphone. Sans position précise, le trajet reste consultable. Garder la fenêtre ouverte. L’écran reste allumé pendant le suivi. En arrière-plan, les mises à jour GPS s’arrêtent.
3. Lire en haut la prochaine action et en bas les mètres, le temps restant et l’arrivée prévue. Déplacer la carte puis toucher **Recentrer** pour revenir au point bleu. Le cercle indique la précision annoncée. **Arrêter** revient aux propositions.
4. Si deux positions successives sont éloignées du tracé (110 m à pied, 300 m en transport), si le départ prévu est passé depuis plus de 90 secondes sans montée détectée ou si une ligne est perturbée, **Recalculer** cherche depuis la position actuelle avec les options choisies. En l’absence de résultat, le suivi continue. Sinon choisir et démarrer le nouveau trajet.

### Vérifications et limites

- **17/17 tests JVM** dont les 12 précédents et cinq scénarios de suivi simulés (changement à Strasbourg, quais opposés au Campus, deux alertes sans répétition, écart et départ manqué). Sur Pixel, recherche Campus, sélection Sablettes, bouton Démarrer, consultation sans autorisation, simulation marche puis ligne U, arrêt du suivi et départ par appui long vérifiés. Le trajet U puis 18M des captures correspond à la recherche de midi. Le test 191 puis 18 utilise 08:00.
- Pour rejouer sans GPS, maintenir **Démarrer** puis choisir **Simuler**. Le bandeau indique SIMULATION. Positions et temps intermédiaires interpolés à partir du chemin et des horaires prévus, sans notification ni vibration. Aucun essai GPS en déplacement, de vibration ou de notification système sur le terrain.
- La montée est déduite du passage près du quai puis du déplacement le long de la ligne à partir de 90 s avant le départ. La descente est déduite de la proximité de l’arrêt (30 m). Deux avertissements sont prévus près de l’avant-dernier arrêt puis à environ 150 m. Des arrêts rapprochés, une boucle, un retard, les réglages Android ou une perte du signal peuvent faire manquer une alerte. Les positions de précision moins bonne que 45 m sont ignorées. Surveiller les annonces du véhicule.
- Le trait de transport relie les arrêts, avec des distances approximatives. Les pointillés suivent le chemin piéton disponible et relient les extrémités aux repères. Si le chemin manque, la liaison est indicative. Vérifier les accès sur place. L’estimation de marche de la fiche exclut les écarts aux extrémités que le suivi inclut. Aucun guidage rue par rue. Arrivée fondée sur le calendrier et estimation de la marche finale, sans prévision fiable des retards.

## Installer sur le Pixel 8

1. Dans Paramètres → À propos du téléphone, toucher sept fois le numéro de build si les options développeur ne sont pas encore visibles.
2. Dans Paramètres → Système → Options pour les développeurs, activer le débogage USB. Brancher le Pixel déverrouillé avec un câble de données. Accepter l’autorisation pour ce PC.
3. Dans un terminal du PC, lancer les commandes suivantes. Le Pixel doit apparaître avec la mention `device`.

```bash
/home/rkessouli/Android/Sdk/platform-tools/adb devices
adb uninstall fr.rayane.tpmmistral
# Continuer seulement si la commande suivante ne renvoie aucune ligne.
adb shell pm list packages fr.rayane.tpmmistral
adb install /home/rkessouli/app-tpm-mistral/android/app-tpm-mistral-debug.apk
```

Ouvrir TPM Mistral après le message `Success`. Attendre la préparation des horaires et de la carte. Le débogage USB peut ensuite être désactivé.

## Essayer sur place

- La carte occupe tout l’écran. Rechercher dès deux lettres, par exemple IKEA, Intermarché, Campus ou Sablettes. Les accents et espaces sont ignorés. À partir de quatre lettres, une erreur en début de nom est tolérée, y compris deux lettres inversées. Le classement combine correspondance et distance à vol d’oiseau depuis le centre de la carte. Les flèches indiquent la direction géographique, nord en haut.
- La recherche reste sur le téléphone. Elle associe les 2 013 arrêts à 80 642 repères du fond Var. Il peut exister plusieurs repères pour un même nom, dont deux pour IKEA. Les rues utilisent un point du tracé et le résultat le plus proche par nom. Pas de lien fiable entre numéro et voie, ni d’annuaire des salles. Les repères ne garantissent pas une entrée.
- Toucher le résultat ou maintenir le doigt sur la carte pour poser un point. Choisir « Départ » puis rechercher la destination et toucher « Arrivée », ou procéder dans l’autre sens. « Itinéraire » utilise la position obtenue depuis moins de deux minutes avec le bouton de localisation si disponible, sinon le départ choisi ou à choisir. La localisation est facultative. Le bouton « Maintenant » règle l’heure du jour. Glisser la poignée pour ajuster le panneau, faire défiler son contenu pour lire les alternatives. Retour efface la sélection.
- Les arrêts apparaissent au zoom 13. Les toucher pour les prochains passages à l’heure actuelle. Le bouton rond avec un bus affiche ou masque les véhicules, désactivés au lancement. Toucher la cloche pour lire les alertes.
- Le bouton des préférences permet d’éviter les bateaux-bus ou les escaliers connus. Routes non pavées, sentiers difficiles et choix de l’optimisation sont annoncés pour plus tard.
- Essayer « Ponton St Mandrier » (SMPSMS) → « Station Maritime » (TOSTMN) dès 07:00. Le dimanche 03/01/2027, le calendrier donne le 28M de 07:20 à 07:42 jusqu’à Ponton Toulon, puis une courte marche. Les 22 minutes sont la traversée.
- Essayer « Campus La Garde/La Valette » (GACAMN) → « Sablettes » (SESABN) dès 08:00. Le 31/12/2026, le 191 part à 08:19 et arrive à Strasbourg à 08:36. Le 18 repart à 09:02 et arrive à 09:32. Les dates fixes sont rejouées par les tests. L’écran utilise uniquement le jour courant à Paris.
- Rétablir Internet. Toucher la cloche des perturbations et une fiche arrêt. Toucher deux fois le pictogramme de bus pour afficher puis masquer les positions. Ce bouton est éteint au lancement.

## Ouvrir et compiler

Dans Android Studio, choisir File → Open et sélectionner exactement `/home/rkessouli/app-tpm-mistral/android`. Utiliser le JDK Gradle `/home/rkessouli/Applications/jdk21` et le SDK `/home/rkessouli/Android/Sdk`. Choisir le module app et le Pixel pour Run. La première synchronisation peut nécessiter Internet.

```bash
cd /home/rkessouli/app-tpm-mistral/android
export JAVA_HOME="$HOME/Applications/jdk21"
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME="$HOME/Android/Sdk"
export GRADLE_USER_HOME="$PWD/.gradle-home"
export JAVA_TOOL_OPTIONS="-Duser.home=$PWD/.home"
./gradlew assembleDebug testDebugUnitTest
cp app/build/outputs/apk/debug/app-debug.apk app-tpm-mistral-debug.apk
"$ANDROID_HOME/build-tools/35.0.0/aapt" dump badging app-tpm-mistral-debug.apk
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose app-tpm-mistral-debug.apk
```

Gradle 8.11.1, AGP 8.9.2, Kotlin 2.1.20, cible JVM 17. Conserver la clé locale de test `.home/.android/debug.keystore` pour signer les compilations. Elle est exclue de Git.

## Historique des vérifications de la tâche 7

Gradle hors ligne réussi, **12 tests JVM sur 12**. Les neuf tests précédents utilisent maintenant le graphe. Les trois ajouts couvrent les noms, accents et fautes, un point GPS vers la plage en arrivée et la marche Coudon → Campus (389 m, escaliers, pont et accès UTLN) avec les options. Rapport dans `app/build/reports/tests/testDebugUnitTest/index.html`.

APK debug de **143 415 891 octets (143,42 Mo)**. aapt confirme fr.rayane.tpmmistral, version 0.1 (1), API 26 minimum, cible 35, arm64-v8a inclus. apksigner valide la signature v2. Carte, GTFS, index et graphe comparés octet par octet aux fichiers embarqués. Sur Pixel, recherche IKEA, marqueur, appui long près du magasin, arrivée au point choisi, départ Campus GACAMN, passages mixtes et alternative aux alertes vérifiés. La dernière marche de cet essai était estimée. GPS, mode avion sur téléphone et validité des accès sur le terrain restent à tester.

## Contenu et limites

- Une activité Kotlin et MapLibre Native 12.3.1. Le fichier TPM de 18 537 971 octets est inclus avec le GTFS, les tracés, les polices et les bibliothèques natives de quatre architectures. La copie privée permet la lecture directe par pmtiles://file://. En mode plan, aucun serveur local, CDN ou téléchargement de tuiles. Zoom natif 8 à 15, agrandi jusqu’à 20.
- Fond Protomaps Basemap 4.15.2 du 30/12/2026, © [contributeurs OpenStreetMap](https://www.openstreetmap.org/copyright), ODbL 1.0, Natural Earth. Noto Sans sous licence OFL incluse.
- [Réseau Mistral](https://transport.data.gouv.fr/datasets/reseau-de-transport-urbain-de-la-metropole-toulon-provence-mediterranee/), 97 lignes dont 8M, 18M, 28M et T, 2 013 arrêts. Le ZIP embarqué est lu en mémoire au lancement. Le calendrier fourni va jusqu’au 04/09/2027. Une ligne tracée ne garantit aucun départ le jour choisi.
- Horaires théoriques du jour avec exceptions, trajet direct ou un changement. Recherche initiale à 600 m des extrémités et 160 m pour changer. En cas d’échec, jusqu’à 800 m pour les lieux hors arrêt puis pour le changement, avec deux minutes de marge en plus de la marche. Le lendemain est essayé si nécessaire. Marche calculée sur le graphe OSM du prototype (Geofabrik PACA du 30/12/2026, même licence ODbL). Couverture partielle entre 5,75 et 6,25° E et 43,03 et 43,21° N. Dijkstra à 1,3 m/s, vitesse divisée par deux dans les escaliers. Les extrémités sont rattachées à 75 m au plus, sans compter ces écarts. Une minute de marge si deux repères différents partagent un nœud. Les distances à vol d’oiseau ne servent pas à construire les trajets. Les rues supplémentaires à trottoirs incertains sont réservées au second calcul du tout à pied. Deux nœuds sans chemin admissible ne sont pas reliés artificiellement. Les passages et ponts empruntés sont signalés par tronçon, sans recherche des ouvrages proches hors trajet. Les portails, travaux et entrées restent à vérifier. Les services de la veille après minuit ne sont pas repris.
- Au premier plan, consultation des alertes GTFS-RT toutes les 30 secondes selon les fonctions ouvertes. Aucune recherche ou position du téléphone envoyée. Les prévisions de départ exigent une course et un arrêt compatibles. En cas de panne ou de donnée manquante, la fiche indique les horaires théoriques. Les retards ne déplacent pas les correspondances du calcul.
- Les alertes actives identifiant une ligne ou une course connue déclenchent un reclassement des trajets. Les alternatives évitent les lignes concernées. Ce filtre peut être trop large pour une simple information ou une seule direction. Les alertes limitées à un arrêt sans ligne restent dans le bandeau. Les alertes actuelles ne prédisent pas la situation à une autre heure.

## Actualiser les données

Depuis android/, exécuter `python3 -B places.py` pour reconstruire places.tsv (PMTiles v3 gzip, tuiles vectorielles au zoom 15, lecture des noms et géométries, arrêts OSM écartés au profit du GTFS). Pour les trois graphes, repartir de la racine du projet avec le PBF local PACA du 30 décembre 2026 et pyosmium 4.4.0 en cache. Le graphe piéton lit aussi data/walk.json.gz via prototype/walk.py. Les cibles de rattachement sont les nœuds des composantes originales d’au moins 100 nœuds et le parvis de La Pauline, composante isolée de 26 nœuds utilisée pour la correspondance avec les deux arrêts Gare Pauline.

```bash
mkdir -p .build/t18
uv run --offline --no-project --with osmium==4.4.0 python -B scripts/extract_roads.py .build/t15/data/paca.pbf > .build/t18/roads.jsonl
python3 -B android/graph.py .build/t18/roads.jsonl
python3 -B android/roads.py .build/t18/roads.jsonl
python3 -B android/test_roads.py -v
```

Données dérivées © contributeurs OpenStreetMap, ODbL 1.0. Les binaires sont livrés dans app/src/main/assets. La génération n’est pas nécessaire à une compilation ordinaire.

Depuis android/, lancer `python3 prepare.py` pour recopier le ZIP depuis ../data et générer lines.json, stops.json, labels.json et boats.txt après places.py. Le lecteur Kotlin suppose les colonnes du GTFS livré. Lancer `node style.js` pour recréer les styles clair et sombre à partir du fichier local ../prototype/basemap.js. Ces opérations sont déjà faites. Les polices sont dans app/src/main/assets/fonts/NotoSansRegular.

Depuis `android/`, installer `pmtiles==3.8.2` dans un environnement Python virtuel puis lancer `python3 clip_map.py` pour reconstruire `app/src/main/assets/tpm.pmtiles` depuis `../data/var.pmtiles`. Le script vérifie la présence de toutes les tuiles des deux rectangles et compare leur contenu à l’original. Garder l’archive Var hors des assets Android. Si la carte change, modifier aussi le nom de la copie privée `tpm-v10.pmtiles` dans MainActivity.kt pour invalider le cache même à taille identique.
