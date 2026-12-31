# App TPM Mistral — état au 31/12/2026

## Tâche 14 · 31 décembre 2026 · Android 0.8 (8)

[APK debug](android/app-tpm-mistral-debug.apk) · [Guide Android](android/README-ANDROID.md)

- Carte plein écran, recherche flottante, alertes compactes et une fiche à trois crans. Dix catégories de proximité, résultats, ordre des modes, étapes et alternatives dans la même fiche. Thème selon Android, véhicules 3D toujours désactivés au lancement. Les 29 014 repères du calque des lieux se partagent la place avec les rues. Icône et nom coloré, nom seul ou point qui grossit au zoom, selon le rang et les collisions. Le fond conserve les localités et voies. Hauteurs connues des bâtiments à partir du zoom 16, plafonnées à 22 m, surtout visibles en inclinant la carte. Pas de relief du terrain.
- « Moins de marche » et « Moins de correspondances » gardent le trajet rapide si le premier choix ajouterait plus de 50 % du temps total ou plus de 30 minutes, attente incluse. Le calcul conserve les deux candidats avant le regroupement par lignes. Priorité aux itinéraires sans perturbation, mêmes exclusions de bateaux et d’escaliers. Message dans la fiche. Régression simulée de 10 contre 94 min sur 191 puis 98, mêmes lignes, 10 min retenues. Les points et l’heure du cas signalé ne sont pas connus.
- Satellite à la demande sur la carte et en suivi. [WMTS Géoplateforme](https://cartes.gouv.fr/aide/fr/guides-utilisateur/utiliser-les-services-de-la-geoplateforme/diffusion/wmts/) et [BD ORTHO® IGN, Licence Ouverte Etalab 2.0](https://www.data.gouv.fr/datasets/bd-ortho-r). Couche `ORTHOIMAGERY.ORTHOPHOTOS`, matrice `PM_0_19`, style `normal`. Catalogue et requête GetTile vérifiés sur le V16, réponse HTTP 200 JPEG 256 × 256. Attribution IGN visible en satellite. Aucun cliché dans l’APK. Les tuiles demandées révèlent à l’IGN la zone consultée. Connexion requise, cache technique possible. Retour au plan en cas de perte du réseau, erreur de tuile ou absence de réponse initiale après 15 s.
- Les 1 238 groupes de passages et 176 groupes de ponts du prototype ont un symbole à partir du zoom 17 avec anticollision. Le graphe Android écarte les composantes de moins de 100 nœuds, ce qui laisse 1 145 et 136 groupes respectivement. En marche seule, accès, changement ou sortie, la flèche vise le prochain ouvrage sur le chemin à 300 m au plus le long du trajet. Mètres à vol d’oiseau vers son entrée. Cap GPS, sinon déplacement observé, sinon tangente du chemin. Repère masqué en attente, en véhicule, à plus de 35 m du tracé ou si la précision dépasse 30 m. Ni garantie de sécurité ni consigne de traverser. Vérifier la signalisation.
- 44/44 tests JVM et 22/22 tests du prototype hors ligne. 28M en 22 min, 191 puis 18 via Strasbourg parmi les propositions, alertes, préférences, recherche, véhicules et suivi couverts. Signature v2 vérifiée avec le même certificat que la 0.7. Aperçus locaux distincts des vues Android sous Robolectric et des styles sous MapLibre GL JS. Rendu natif combiné, fluidité, transitions réseau et GPS réel à vérifier sur Pixel par Arli. Aucune intervention sur le téléphone, aucune publication.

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

**[APK debug 0.4](android/app-tpm-mistral-debug.apk)** · version 4 · 143 475 025 octets · signature v2 vérifiée, même certificat que la 0.3. 28/28 tests JVM réussis, dont 23 existants et 5 nouveaux (cadence, délais HTTP, expiration, raccord hors tracé, vitesse en virage). Installation Pixel et publication GitHub laissées à Arli.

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

[Accueil](android/capture-tache8-accueil.png) · [Recherche](android/capture-tache8-recherche.png) · [Appui long](android/capture-tache8-point.png) · [Itinéraire](android/capture-tache8-itineraire.png) · [Marche simulée](android/capture-tache8-suivi.png) · [Bus simulé](android/capture-tache8-bus.png)

Sur la fiche, choisir le trajet puis **Démarrer**. La carte suit le point bleu au premier plan, avec consigne, distance et temps restants, arrivée prévue, recentrage et arrêt. Marche, montée, correspondance et descente sont déduites de la position. Recalcul proposé en cas d’écart, de départ dépassé ou de perturbation. [Mode d’emploi et limites](android/README-ANDROID.md).

**17/17 tests** dont 28M en 22 min, 191 + 18, recherche, point précis et cinq simulations de suivi. Appui long et simulation marche → bus U observés sur Pixel. Correction du passage trop tôt en attente entre deux quais proches au Campus. Distance approximative entre arrêts, horaires prévus, suivi suspendu en arrière-plan. Les avertissements à un arrêt puis à l’approche ne sont pas garantis. Prochain essai en déplacement avec GPS, vibration et notifications, notamment à Strasbourg.

## Tâche 7 · Android installé sur Pixel 8 · 31 décembre 2026

**[APK debug](android/app-tpm-mistral-debug.apk) · [Capture IKEA](android/capture-tache7.png) · [Guide Android](android/README-ANDROID.md)**

- Carte plein écran, recherche flottante, boutons position, véhicules et options. La fiche coulissante permet de choisir un lieu ou un point posé par appui long comme départ ou arrivée. Les arrêts apparaissent en zoomant. Le direct des véhicules reste éteint au lancement.
- Recherche hors ligne dès deux lettres dans 80 642 repères issus du Var PMTiles local et 2 013 arrêts GTFS. Accents ignorés, faute simple tolérée, classement par pertinence et distance depuis le centre. Un même lieu peut avoir plusieurs repères. Rues sans numéro fiable, aucune base de salles.
- Accès, correspondances et marche finale sur le graphe OSM partiel du prototype. Escaliers et bateaux évitables. Ponts et passages empruntés signalés. Écarts jusqu’à 75 m par extrémité non comptés. Si le rattachement manque, estimation à vol d’oiseau signalée, sauf en mode sans escaliers. Aucun guidage à pied, aucune garantie sur les portes. Sentiers difficiles, routes non pavées et choix d’optimisation restent à faire.
- Compilation réussie, **12/12 tests** dont 28M en 22 min, 191 + 18 à Strasbourg, IKEA, Intermarché, Campus, Sablettes et point en arrivée. APK 143 415 891 octets, aapt et signature v2 vérifiés. Mise à jour ADB réussie et lancement confirmé sur Pixel 8. Recherche IKEA, appui long, départ Campus vers le point, prochains passages et alternative aux perturbations observés. Prochain essai conseillé en mode avion sur le campus puis sur place vers IKEA, en comparant la porte réelle et le repère du magasin. Localisation GPS non testée.
- Les sections plus anciennes ci-dessous décrivent les versions précédentes. Seul ce journal a été modifié hors du dossier Android pour la tâche 7.

## Passages piétons · prototype web · 31 décembre 2026

**Essai ce soir** — Depuis la racine du projet, lancer `MISTRAL_OFFLINE=1 python3 -B prototype/server.py`, ouvrir http://127.0.0.1:8765 et choisir **Coudon → Valgora · côté IKEA**. Lire les petites lignes vertes sous « À pied ». Les points verts situent les repères sur la carte. Revenir par **Itinéraire** et essayer **parking sud**. [Capture côté IKEA](prototype/passages-valgora.png).

- **Côté IKEA** — 2 431 m, 32 min jusqu’au côté nord, pas jusqu’à la porte du magasin. Au bout de 109 m, un pont se trouve à 43 m hors trajet. Au bout de 265 m, le passage le plus proche du tracé se situe à gauche, à 225 m à pied (6.0151275, 43.1377405, marquage inconnu). Le tracé emprunte une passerelle après 286 m (6.0176612, 43.1381094), déjà comprise dans les 2 431 m.
- **Parking sud** — 966 m. Premier passage sur le trajet après 700 m. Depuis le parking, le passage le plus proche est à **182 m** côté rue des Frères Nobel (6.0110193, 43.1378984, bandes indiquées dans OSM). Il est aussi à 1 m du tracé au niveau du 785ᵉ mètre. Ces distances mènent au bord du passage. Aucune liaison directe vérifiée vers IKEA à cet endroit.
- **Coût du détour** — En repartant du parking, le calcul vers le nord donne 3 108 m. Total via le parking **4 074 m**, soit **1 643 m de plus** que le trajet proposé. En imposant aussi le bord du passage marqué, on obtient 965,60 + 181,84 + 2 926,84 ≈ 4 074 m (arrondi final). Le calcul rejoint ce point sans imposer de traverser. Ne pas ajouter 182 m aux 4 074 m. Le point et le tracé du raccourci de Rayane restent inconnus. Impossible de mesurer l’écart avec ce raccourci ou de confirmer quel passage lui est le plus proche. Les 692 m à vol d’oiseau ne sont pas un trajet. AV83 reste exclu à toute heure.

**Inventaire** — 1 238 groupes de passages et 176 groupes de ponts accessibles à pied selon OSM. Aucun téléchargement, **0 octet de données cartographiques supplémentaires**. Index en mémoire sur les voies déjà routables de `data/walk.json.gz` (source et licence ci-dessous). Rectangle TPM partiel de 5,75 à 6,25° E et 43,03 à 43,21° N. Le PBF PACA et l’extrait intermédiaire sont absents. Le fond Var ne fournit pas le graphe piéton correspondant.

Les voies portant `footway=crossing` ou `crossing=*` sont retenues sauf traversées explicitement non marquées ou interdites. Pour `bridge=yes`, on retient chemins, voies piétonnes, escaliers et voies avec trottoir ou accès piéton explicite. Les tronçons du même type partageant des nœuds sont regroupés. Deux ouvrages contigus peuvent être confondus. Les passages renseignés uniquement sur un point OSM peuvent manquer. Ni le marquage au sol, ni l’ouverture, ni la sécurité ne sont garantis. Respecter les passages autorisés et la signalisation sur place.

**Lecture** — Par tronçon de marche, premier ouvrage emprunté de chaque type, plus proche de chaque type hors tracé et repère proche de l’arrivée. Recherche à 300 m maximum hors tracé par Dijkstra en mètres depuis les nœuds du trajet, sans pénalité d’escalier. La première distance suit le tracé depuis son départ. La seconde mesure la marche jusqu’au repère. Les flèches indiquent sa position selon le sens de marche au point indiqué, jamais une direction de traversée. Aucun suivi GPS ni détection automatique du besoin de traverser.

**Contrôle** — 22/22 tests réussis (17 existants et 5 nouveaux) avec `MISTRAL_OFFLINE=1 python3 -B -m unittest discover -s prototype -v`, serveur de test autorisé sur la boucle locale. Rendu vérifié sous Chrome avec réseau extérieur bloqué. Essai terrain et Pixel à faire.

## Android Studio + APK debug · 31 décembre 2026

- Android Studio Rabbit 3 patch 1 (2026.2.3.7) installé en espace utilisateur sur le V16 : `~/Applications/android-studio/`, raccourci dans le menu KDE. JDK 21 Temurin : `~/Applications/jdk21`. SDK : `~/Android/Sdk` (platform 35, build-tools 35.0.0). Aucun sudo : le mot de passe sudo n'a pas été demandé ni forcé, KDE intouché.
- App Android dans `android/` (Kotlin, MapLibre natif, carte Var PMTiles hors ligne incluse, GTFS embarqué, bateaux, itinéraire horaires, alertes, véhicules en direct éteints par défaut). Parties confirmées seulement, pas la phase 2 campus.
- APK debug prêt : `android/app-tpm-mistral-debug.apk`, **138,45 Mo** (138 452 614 octets, carte 78,78 Mo incluse), package `fr.rayane.tpmmistral`, version 0.1, minSdk 26, targetSdk 35, signature debug vérifiée, tests unitaires 9/9 (Saint-Mandrier 28M 22 min, Campus → Sablettes 191+18).
- Installer sur le Pixel 8 : débogage USB activé, téléphone branché, autorisation acceptée, puis `suivre la procédure de désinstallation puis installation du guide Android` sur le V16.
- Limites : pas encore testé sur le Pixel (rendu carte, temps réel, confort), marche encore estimée dans l'app Android, nom « TPM Mistral » provisoire. Guide : `android/README-ANDROID.md`.

## Marche hors ligne · essais du 31 décembre 2026

```sh
cd ~/app-tpm-mistral
MISTRAL_OFFLINE=1 python3 -B prototype/server.py
```

Ouvrir http://127.0.0.1:8765 sur la même machine. Pour réactiver les flux Mistral, arrêter avec Ctrl+C puis lancer `python3 -B prototype/server.py`. Les recherches restent locales. Les véhicules restent désactivés au démarrage.

Cliquer sur un exemple sous **Trajets à essayer**. Revenir par **Itinéraire** pour changer d’exemple. Pour les quatre essais à pied, comparer la ligne pointillée rose et **Variante → Voir sur la carte**. Pour saisir un autre couple de lieux, cocher **Tout à pied**. Pour les deux essais en transport, décocher cette case et régler la date et l’heure avant de cliquer sur l’exemple. Les horaires ci-dessous sont théoriques, à rejouer le 31/12/2026 même le soir. Pour partir réellement, choisir l’heure réelle et vérifier les alertes disponibles.

| Essai | Marche OSM et temps arrondi par tronçon | Ancienne ligne droite entre repères | À vérifier sur place |
| --- | --- | --- | --- |
| Coudon → Campus | 389 m · 6 min | 268 m | Allée piétonne, tourniquet UTLN, escaliers et passerelle vers GACAMN |
| Coudon → Valgora côté IKEA | 2 431 m · 32 min | 692 m | Même tourniquet, Condorcet, Camille Desmoulins, Plantades, Saint-Just, Ambroise Paré. Long détour sans allée de parking, à vérifier |
| Coudon → Intermarché | 1 379 m · 18 min | 853 m | Escaliers, Bécassier, Delsol, Barbusse, Flora Tristan, Revelli |
| Campus → Les Sablettes, recherche à 08 h | 142 m · 3 min puis 227 m · 3 min | 60 + 187 m | Passerelle, 191 à 08 h 19, Strasbourg 08 h 36, 18 à 09 h 02 au même arrêt, Sablettes 09 h 32, chemin vers la plage |
| Mairie de Saint-Mandrier → Station Maritime, recherche à 06 h 50 | 234 m · 4 min puis 100 m · 2 min | 169 + 83 m | Place des Résistants, quai Jean Jaurès, 28M de 07 h à 07 h 22, quai Cronstadt, avenue de la République |

**Valgora** dispose aussi d’un essai vers le **parking sud** (966 m, 13 min contre 681 m en ligne droite, parkings UTLN et SeaTech, rue des Frères Nobel). Cet accès est révocable. Il s’arrête au parking, sans liaison vérifiée vers IKEA. Le périmètre d’AV83 est exclu à toute heure faute d’horaires fiables. La variante nord de 2 406 m passe par une allée de parking. Les deux tracés nord partagent le tourniquet. Si le passage est fermé, ne pas forcer. Relever le nom de la porte, le côté de rue, le temps réel et le passage public manquant.

### Données et limites

Le graphe `data/walk.json.gz` occupe **3,35 Mo** compressés, en plus de la carte Var. Il contient **221 829 nœuds et 225 570 segments bidirectionnels**. Source [Geofabrik PACA du 30/12/2026](https://download.geofabrik.de/europe/france/provence-alpes-cote-d-azur/provence-alpes-cote-d-azur-261230.osm.pbf), © [contributeurs OpenStreetMap](https://www.openstreetmap.org/copyright), base dérivée sous ODbL 1.0. Rectangle local de 5,75 à 6,25° E et 43,03 à 43,21° N, couverture partielle de TPM.

Dijkstra tourne dans le serveur Python standard, sans clé, installation ni service de routage. Sur cette machine, graphe chargé, environ 0,3 ms pour Campus, 4,6 ms pour Valgora nord et 2 ms pour Intermarché en recherche simple, environ 18 ms pour les deux parcours nord. Valhalla, OSRM et GraphHopper demanderaient une préparation et un moteur supplémentaires. Les temps mesurés suffisent pour ces distances.

Vitesse de 4,68 km/h, moitié dans les escaliers. Les pentes indiquées par OSM sont signalées, sans correction de durée. Recherche à pied limitée à 5 km de coût équivalent. Accès et sortie de transport limités à 600 m sur le graphe, changements à 160 m avec 2 min de marge. Les chemins privés ou interdits, travaux identifiés, giratoires, portes ordinaires et restrictions horaires sont écartés. Deux entrées UTLN non interdites sont signalées comme incertaines. La variante tente de retirer des voies du premier chemin. Elle peut partager une porte ou manquer une possibilité.

Les repères sont rattachés au nœud proche dans un réseau d’au moins 100 nœuds, à 75 m maximum. Aucun trait inventé jusqu’au bâtiment ou au quai. Les écarts ne comptent ni dans les mètres ni dans le temps. Prévoir une marge, notamment pour le bateau. Un repère peut tomber du mauvais côté de la rue. OSM peut omettre une clôture, un chantier ou un trottoir. Les axes de rue représentent parfois les trottoirs. Vérifier la signalisation et les traversées sur place, sans marcher sur la chaussée.

**Validation** — 17 tests réussis, dont les 11 existants. Depuis la racine, exécuter `python3 -B -m unittest discover -s prototype -v`. Contrôle Chromium local avec requêtes extérieures bloquées, flux désactivés. Essai terrain et Pixel à faire.

### Repères à faire confirmer par Rayane

Coordonnées dans l’ordre longitude, latitude. Les arrêts viennent du GTFS local, les autres points de l’extrait OSM.

- **Le Coudon** est le bâtiment OSM 771172260. Faute de porte identifiée, départ sur l’allée est 4405500085 (6.0175172, 43.1359701). Confirmer la sortie habituelle.
- **Campus** désigne GACAMN (6.018368, 43.138304) depuis la résidence. Pour le départ vers Les Sablettes, début au nœud 4405510557 (6.0179366, 43.137863), côté université. Le 18 dessert SESABS (5.896517, 43.080317). Le chemin commence à 34 m de ce repère et rejoint le nœud 14502630662 (5.894427, 43.0796169) vers la plage.
- **Valgora nord** désigne VAVAGN (6.010267, 43.139238), avec fin rue Ambroise Paré à 19 m du repère. Ce choix vise le côté IKEA, sans entrer dans le magasin. Le parking sud est le nœud 8040020111 (6.0102134, 43.1389696).
- **Intermarché** est le supermarché OSM 1695088189 (6.0132194, 43.1293318), le plus proche du campus. Il existe un second magasin plus au sud. Arrivée rue Pierre Revelli au nœud 9370256795 (6.0131709, 43.1289821), à 39 m du point magasin. Confirmer l’entrée.
- **Saint-Mandrier** commence à SMMAIN (5.928460, 43.076916) vers SMPSMS (5.928086, 43.078410). À Toulon, TOPTOS (5.930977, 43.120350) vers TOSTMN (5.930780, 43.121083). Écarts respectifs de 6, 17, 11 et 10 m. Le raccourci de recherche « Saint-Mandrier » seul désigne toujours le ponton.

## Carte hors ligne du Var · 31 décembre 2026

La v2 affichait des images OpenStreetMap en ligne via MapLibre. Organic Maps n’a pas été utilisé. MapLibre lit désormais les tuiles vectorielles de `data/var.pmtiles` sur le serveur local.

- **78,78 Mo** (78 784 458 octets) pour le rectangle couvrant le Var, de 5,64 à 6,94° E et de 42,96 à 43,82° N. Il inclut des portions des départements voisins. L’estimation pour TPM élargie seule était de 22 Mo (5,72 à 6,51° E et 42,98 à 43,25° N). Le Var entier reste sous 80 Mo et permet de sortir de la métropole.
- [Protomaps Basemap 4.15.2 du 30 décembre 2026](https://build.protomaps.com/20261230.pmtiles), données OSM au 30 décembre 2026 à 04 h UTC selon les métadonnées. © [Contributeurs OpenStreetMap](https://www.openstreetmap.org/copyright), ODbL 1.0. Natural Earth est dans le domaine public.
- Zoom natif 8 à 15, agrandissement jusqu’à 20 sans détail supplémentaire. Les pointillés bruns indiquent des chemins, escaliers ou pistes cyclables. Leur présence ne garantit ni le droit de passage ni l’ouverture des portes.
- **Sans Internet**, le serveur local reste nécessaire. Carte, noms, arrêts, recherche, lignes, bateaux-bus, calcul d’itinéraire et départs théoriques fonctionnent avec le GTFS fourni. La marche utilise le graphe local dans la zone couverte.
- **Avec Internet**, les alertes, prévisions et positions complètent le calendrier. Les véhicules sont désactivés au démarrage. En cas de panne, après le délai réseau, les horaires théoriques restent disponibles et les itinéraires sont calculés sans les perturbations indisponibles.

**Validation** — 11 tests réussis, dont les 10 tests v2. Archive vérifiée avec pmtiles verify. Dans Chromium avec accès extérieur bloqué et flux désactivés, contrôle au zoom 17 de la rue Racine à Toulon, de la promenade de la Planquette, des chemins et des escaliers à La Garde. Le rendu sur Pixel reste à vérifier. Voir [README.md](README.md) pour le lancement et la mise à jour.

## Historique avant les tâches 1 à 3

Les notes suivantes décrivent le premier prototype. La version actuelle charge directement le ZIP GTFS avec `prototype/server.py`. Elle gère les itinéraires avec une correspondance, les alertes GTFS-RT, les passages et les véhicules. L’intégration SIRI reste à faire.


Projet de Rayane KESSOULI. Public de départ : locaux d'abord (provisoire,
non tranché par Rayane).

## Fait sans le V16 (PC injoignable en SSH aux contrôles de 08h45 et ~09h22)
- Brief complet : BRIEF-ASTRA.md
- Données officielles récupérées via l'API transport.data.gouv.fr :
  - GTFS statique téléchargé : data/mistral-gtfs.zip (4,4 Mo)
    97 lignes, 2 013 arrêts, 11 522 courses, valable jusqu'au 04/09/2027
  - Bateaux-bus confirmés dans les données : 8M Toulon–La Seyne,
    18M Toulon–Sablettes, 28M Toulon–St Mandrier ; téléphérique T Faron
  - Flux temps réel GTFS-RT vivants : VehiclePosition, Alert, TripUpdate
    + API SIRI (URLs dans prototype/data.json, champ feeds)
- scripts/build_data.py : GTFS -> prototype/data.json + instantané
  véhicules temps réel (154 véhicules parsés le 31/12 au matin)
- prototype/index.html : carte schématique géographique (vraies coordonnées
  GTFS), lignes cliquables, recherche d'arrêt, bouton « Véhicules en direct »
  activable (choix de Rayane), bouton Bateaux-bus, bouton Test Saint-Mandrier.
  JS validé (node --check), servi en local OK.
- Test n°1 validé dans les données : 28M Ponton St Mandrier -> Ponton
  Président -> Ponton Toulon (à côté de Station Maritime), 22 min
  (ex. dimanche 07:20 -> 07:42), au lieu de 1h17 en bus 18+U.

## À faire dès que le V16 répond
1. Vérifier installé : codex/Astra 6.3, java, adb, android-studio (absent probable)
2. Dossier projet dédié sur le V16, KDE intouché
3. Astra : vrai fond de carte OSM/MapLibre, itinéraire complet marche+transport
   avec horaires du jour (calendar/calendar_dates), prochains passages temps
   réel, alertes perturbations -> recalcul, véhicules en direct rafraîchis
4. Tests n°2 (Coudon -> Sablettes 191+18) et n°3 (bateau annulé -> bus)

- Alertes GTFS-RT vérifiées le 31/12 : travaux Hyères 6-7/01 (lignes 29, 39,
  102 déviées), travaux Six-Fours dès le 04/01 (ligne 87 déviée),
  téléphérique du Faron fermé jusqu'au 06/02/2027 (fermeture annuelle).

## Décisions pour Rayane
- Public : locaux / touristes / les deux (provisoire : locaux)
- Nom de l'app
- Android Studio à installer sur CachyOS quand on passe en vraie appli
