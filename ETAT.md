# App TPM Mistral — état au 1er janvier 2027

## Tâche 19 · Android 0.15 (15) · 1er janvier 2027

[APK de test signé](android/app-tpm-mistral-debug.apk) · [Fiche avant](android/tache-19/avant.png) · [Fiche après](android/tache-19/apres.png) · [Choix du départ](android/tache-19/dep.png) · [Guide de reconstruction](android/README-ANDROID.md)

### Résultats pour le voyageur

**Le 1er janvier**, la fiche indique « Aujourd’hui 1er janvier, service Mistral très réduit. Pas de 191 ni de U au campus. » Le GTFS embarqué donne 263 courses Mistral, dont 15 sur la 102. Les lignes actives sont 1, 2, 3, 11, 12, 29, 39, 67, 70, 72, **102**, 103, 8M et 28M. La [fiche officielle Mistral de la 103](https://files.reseaumistral.com/s3fs-public/documents/Fiche%20horaire%20hiver%20L.103.pdf?VersionId=yAy5fCFekXowI_yugZxkP55Y0_j4HdPI#page=1) confirme cette liste. La 2 et la 103 desservent GACAMN et GACAMS. Le texte et le moteur conservent donc ces possibilités. Le calcul du service réduit compare les seules courses Mistral au même jour de la semaine suivante, seuil de 50 %. Les jours fériés métropolitains sont aussi signalés. Aucun diagnostic de panne à partir d’une seule absence de résultat.

**La fiche lieu** regroupe le type, l’action principale Itinéraire, puis Partir d’ici et Arriver ici. L’action principale utilise la dernière position obtenue depuis moins de deux minutes ou ouvre le choix du départ. Les deux autres imposent le rôle du lieu et ouvrent le choix du point opposé. En fermant la recherche, on peut aussi désigner le point manquant sur la carte. Inversion, favoris, préférences et suivi conservés.

**Transports** compare l’arrivée porte à porte sur les chemins calculés depuis l’heure demandée, y compris l’attente initiale, les changements et le passage au lendemain. Le seuil retenu faute de valeur imposée est un gain de 5 min, ou au moins 2 min et 15 %. Le classement des véhicules conserve les préférences et les perturbations. La marche est proposée en tête si elle bat le premier véhicule classé ou si elle est la seule solution calculable. Les alternatives restent sélectionnables. Les temps sont arrondis à la minute supérieure. Le moteur de suivi en cours de trajet continue à chercher des alternatives de transport.

- [Coudon → Campus côté ouest sur émulateur](android/tache-19/pied.png) donne 520 m et 7 min à pied. Le premier trajet proposé en car s’étend sur 10 h 41 avec l’attente. Le test séparé vers GACAMN donne 389 m et 6 min. Plusieurs arrêts portent le nom Campus.
- [Coudon → Pôle des écoles, 07 h 21](android/tache-19/pem.png) donne 26,9 km et 5 h 49 à pied. La 2 puis le 28M arrivent à 14 h 09. La distance, les trottoirs incertains et le carrefour Canniers–Lagoubran restent signalés. Un avantage de temps ne garantit pas que cette marche soit adaptée. Les horaires viennent des fichiers, sans essai terrain.
- Sans transport le jour même, le moteur essaie demain. Une marche aujourd’hui ne prend pas la date du véhicule de demain. Sans chemin ni transport, deux actions permettent de changer le départ ou d’essayer le vélo. Les fiches d’arrêt cherchent aussi les départs du lendemain. Le prototype web Mistral reprend le message de service réduit et la comparaison avec la marche dans sa limite de 5 km.
- [Recherche](android/tache-19/hit.png), proximité, bus proches et écarts de rattachement précisent « à vol d’oiseau » quand la mesure est géométrique. Les catégories essaient d’abord un chemin piéton de 3 km maximum. Les kilomètres du parcours excluent les écarts entre repères et graphe. Les étapes sans géométrie GTFS sont dessinées en tirets et signalées comme schématiques, sans kilométrage déduit des segments entre arrêts.

### Horaires régionaux et limites

[Import reproductible](scripts/paca.py) · [Empreintes des sources](android/tache-19/sources.sha256) · [Volumes après filtrage](android/tache-19/packs.txt) · [Tests de correspondance](android/tache-19/regional.txt). Archives récupérées le 01/01 via le Point d’accès national. Rectangle de calcul de 5,75 à 6,25° E et 43,03 à 43,21° N. Volumes en octets, avant compression supplémentaire par Android. Les courses sont des identifiants GTFS distincts sur toute la période.

| Source et licence | ZIP source | Paquet local | Arrêts | Courses | Passages |
|---|---:|---:|---:|---:|---:|
| [SNCF Voyageurs, ODbL](https://transport.data.gouv.fr/datasets/horaires-sncf) | 5 151 749 | 26 979 | 10 | 356 | 2 116 |
| [Région Sud, ZOU Proximité, Licence Ouverte 2.0](https://transport.data.gouv.fr/datasets/lignes-des-reseaux-transport-zou-provence-alpes-cote-d-azur-proximite-3-3) | 8 253 667 | 26 829 | 171 | 232 | 3 506 |
| [Région Sud, ZOU Express, Licence Ouverte 2.0](https://transport.data.gouv.fr/datasets/lignes-des-reseaux-transport-zou-provence-alpes-cote-d-azur-express-3-3) | 7 885 803 | 932 | 5 | 11 | 55 |

**TER C6 et C9.** [Départs de Toulon](android/tache-19/gare.png) et [Toulon → La Pauline](android/tache-19/ter.png). Bandol, Ollioules–Sanary, La Seyne–Six Fours, Toulon, Toulon Sainte-Musse, La Garde, La Pauline, La Crau, Hyères et Solliès-Pont. Export SNCF du 31/12/2026 au 30/06/2027. Seuls les trains TER avec montée et descente locales autorisées sont retenus. Les fiches ne constituent pas le tableau exhaustif de la gare vers les autres régions. Les gares sont accessibles par la carte, le nom, les favoris et la catégorie Gares TER. La direction conserve le terminus réel hors zone.

Le **4 janvier à 07 h**, le Coudon → Hyères comprend une option avec 310 m à pied, la 129 de 07 h 05 à 07 h 16, 105 m avec escaliers à La Garde et le C6 de 07 h 44 à 07 h 58. Autre option avec le car ZOU 879 puis 182 m à pied à Sainte-Musse et le C6 de 07 h 40. Une correspondance maximum, 600 m possibles pour rejoindre le train et jusqu’à 800 m en dernier recours, cinq minutes de marge ferroviaire en plus de la marche. Le parvis de La Pauline a 26 nœuds OSM isolés. Le chemin entre le repère SNCF et GAGPAE mesure 52 m sur cette composante, sans raccord inventé au quartier. Pas de chemin Mistral validé à moins de 600 m pour Bandol, La Seyne et Solliès-Pont dans ce test. Les quais, ascenseurs et entrées précises restent à vérifier.

**ZOU.** Horaires locaux théoriques des 828, 848, 849, 878, 879, 880, 881, 883, 885, 888 et du car Express K6 selon calendrier. Les 24 courses de la 59 ayant deux points dans la zone ne permettent aucune paire montée–descente locale et ont été écartées. Les arrêts des cars sont recherchables. Les tarifs et restrictions commerciales extérieures au GTFS ne sont pas vérifiés.

**Temps réel.** Seul Mistral est actif dans l’application. Les catalogues [SNCF](https://transport.data.gouv.fr/datasets/horaires-sncf) et [Trains régionaux ZOU](https://transport.data.gouv.fr/datasets/trains-zou-en-provence-alpes-cote-dazur) consultés donnent notamment des mises à jour et alertes mais aucun flux VehiclePositions ferroviaire identifié. Aucune position de train simulée en direct. Restent les retards, suppressions et alertes TER/ZOU, les géométries, les trajets hors rectangle et plus d’une correspondance. Les schémas limitent la précision du suivi et des alertes de descente. Estimation de travail pour le temps réel ferroviaire et les alertes, 5 à 10 jours de développement et tests après validation des identifiants communs.

### Prototype ZOU et extension PACA

[Mesures des positions](android/tache-19/zou.txt) par quatre lectures de chaque flux à quatre secondes d’intervalle le matin du 1er janvier, avant filtrage final de la 59. Les deux fiches ZOU annoncent quatre secondes. Proximité a livré 23 à 24 positions, entre 2 936 et 3 063 octets, dont une position locale exploitable à chaque relevé. Un horodatage d’en-tête est resté identique entre deux lectures. Express a livré 35 positions, 5 813 octets, dont deux dans la zone mais aucune associée à une course ayant deux arrêts locaux. Les identifiants correspondaient aux archives complètes. Fenêtre de fraîcheur de −5 à 60 s. Échantillon de jour férié, insuffisant pour extrapoler la charge de pointe. Au volume maximal observé, 900 lectures par heure de chaque flux représentent environ 8 Mo/h hors HTTP et reprises.

Les horaires locaux fonctionnent hors ligne. Les positions restent dans le prototype pour éviter un suivi incomplet des cars traversants. Prévoir 4 à 7 jours pour ajouter un index léger des courses traversantes, séparer les minuteries, respecter les durées de cache et reprises, isoler les erreurs, masquer les mesures périmées, tester la batterie et les identifiants sur plusieurs jours. Ne charger les flux visibles qu’à la demande.

**Architecture.** [Chargeur régional](android/app/src/main/java/Regional.kt) et paquets indépendants avec identifiants d’arrêt, service, ligne et course préfixés par réseau. Mistral conserve les identifiants de la 0.14. [Générateur de zones](android/territories.py) et [catalogue local](android/tache-19/catalog.json) avec tailles, emprises, empreintes SHA-256, date et dépendances. Les quatre archives PMTiles ont été générées depuis le Var Protomaps du 30/12, zoom 8 à 15, puis relues tuile par tuile. © Contributeurs OpenStreetMap, ODbL. Ce sont des rectangles de test, pas des limites administratives.

| Zone | Carte seule en octets | Contenu disponible |
|---|---:|---|
| TPM et îles | 18 537 971 | Carte identique à la 0.14, graphes et horaires locaux |
| Dracénie | 10 816 581 | Fond de carte |
| Estérel | 9 373 756 | Fond de carte |
| Brignoles | 8 413 400 | Fond de carte |
| Var source | 78 784 458 | Référence du prototype |

Les fichiers locaux de test sont dans `.build/t19/territories/`. Aucun fichier publié. Un gestionnaire Android de téléchargement reste à faire. Prévoir 8 à 15 jours pour un catalogue signé servi en HTTPS, contrôle d’espace, téléchargement temporaire, validation des versions et empreintes, remplacement atomique et retour au paquet précédent. Garder TPM embarqué. Prévoir ensuite 3 à 7 jours par réseau urbain selon son GTFS, et une étude distincte pour les trajets entre zones, les frontières des graphes et les mises à jour. La liste de zones ne couvre pas toute PACA.

### V16 et Rust

**Recommandation — conserver Kotlin et MapLibre.** Profiler d’abord l’ouverture du graphe et le décodage du GTFS, puis tester un index binaire préparé à la génération. Une réécriture complète ne se justifie pas avec ces mesures. Aucun changement de langage effectué.

Référence 0.14 debug avant modifications fonctionnelles, V16 Intel Core 7 240H, JDK 21, émulateur Android 15 x86_64, 4 cœurs, 3 Go, 720 × 1 600, rendu logiciel. [Journal émulateur](android/tache-19/avd.txt) et [journal JVM](android/tache-19/v16.txt). Trois démarrages après arrêt forcé du processus, caches système non purgés. Temps Android `am start -W` jusqu’à la première fenêtre. Les autres chronomètres partent de l’entrée de `onCreate`, avec rappel MapLibre de fin de chargement, puis disponibilité de la recherche et du style. Les mesures se recouvrent.

| Démarrage en ms | Premier | Deuxième | Troisième | Médiane |
|---|---:|---:|---:|---:|
| Première fenêtre | 2 442 | 1 562 | 1 749 | 1 749 |
| Carte chargée | 5 144 | 3 420 | 3 842 | 3 842 |
| Construction graphe piéton et réseau | 10 113 | 6 646 | 6 706 | 6 706 |
| Recherche utilisable | 11 404 | 7 847 | 7 946 | 7 946 |

[Scénario de calcul](android/app/src/test/java/TimingTest.kt) du Coudon au Pôle des écoles, 04/01/2027 à 07 h 21, même fonction de calcul sur JVM et émulateur, premier passage puis médiane des sept suivants en millisecondes. Graphes Auto et Vélo ouverts à la demande au premier passage. Hors requêtes réseau, dessin, décodage des formes au premier affichage et distorsions propres au Pixel. L’instrumentation temporaire de l’activité a été retirée avant livraison. La 0.15 ajoute la comparaison piétonne et les réseaux régionaux, le tableau décrit la référence mesurée.

| Mode | JVM premier | JVM médiane | Émulateur premier | Émulateur médiane |
|---|---:|---:|---:|---:|
| Pied | 230,6 | 59,3 | 363,8 | 281,1 |
| Auto | 320,0 | 64,1 | 807,9 | 315,7 |
| Vélo | 196,1 | 67,6 | 553,3 | 346,6 |
| Transports | 133,8 | 16,9 | 241,4 | 112,4 |

**Ordres de grandeur, sans benchmark Rust.** Si 70 % du calcul était accéléré de 1,5 à 2 fois, le gain total théorique serait de 23 à 35 % avant frais JNI, soit environ 65 à 98 ms à pied et 26 à 39 ms en transports sur cet émulateur. Porter seulement le routage ne réduit pas le chargement du GTFS. Diviser par deux les 6,7 s de préparation économiserait idéalement 3,35 s si le reste ne changeait pas. La carte et la recherche s’exécutent en partie simultanément.

- Index Kotlin de chargement et mesures comparatives, environ 3 à 6 jours. Les lectures, allocations et décompressions restent à isoler. Vérifier ensuite en version optimisée sur téléphone.
- Noyau Rust ciblé par JNI/NDK, environ 2 à 4 semaines pour un prototype comparable, 6 à 10 semaines pour la parité, les quatre ABI et la maintenance des ponts natifs. Budget indicatif de 0,5 à 2 Mo par ABI, soit 2 à 8 Mo sur un APK universel. Éviter les échanges par nœud. Ne poursuivre qu’avec des résultats identiques et un gain mesuré pertinent, par exemple 25 % sur les calculs lents.
- Réécriture complète, environ 4 à 8 mois-personne, avec risques sur le GPS, les services d’arrière-plan, les permissions et l’interface. Aucun gain chiffrable fiable de poids ou de vitesse. MapLibre est déjà natif et les données hors ligne restent nécessaires. Coûts et tailles natives sont des hypothèses de planification.

### Validation et livraison

La compilation propre `clean assembleDebug testDebugUnitTest` a réussi hors ligne avec le rejeu Mistral local. [91 tests JVM](android/tache-19/tests.txt), [25 tests du prototype](android/tache-19/prototype.txt) et [3 tests des graphes](android/tache-19/graphes.txt) ont réussi. Contrôle JavaScript par `node --check prototype/app.js`. Sur Android 15, essai des actions Itinéraire et Partir d’ici, sélection GPS simulée, alternative à la marche, horaires et parcours TER. Le contrôle de la 0.14 sur les positions du clavier et des dix catégories existantes passe. Les captures des boutons montrent le même accès nord du Pôle des écoles dans les deux versions. La carte TPM est identique octet pour octet après régénération.

**APK 0.15**, code 15, 92 484 590 octets, minSdk 26, cible 35, quatre ABI dont arm64-v8a. Intégrité ZIP, manifeste et signature v2 vérifiés avec le même certificat debug local que la 0.14. SHA-256 `2104a7011d92ec6aad0fbfe4302aa62632e91073ed22494cb778e2c1072f2784`. La taille diminue de 148 946 octets après reconstruction propre malgré les données supplémentaires. [Copie locale 0.14](android/tache-18/app-tpm-mistral-014-debug.apk) conservée. Aucun secret ajouté aux sources, aucun push, aucune installation sur Pixel. Aucun essai terrain, sur Pixel ou en version optimisée.

Les sections suivantes décrivent les versions antérieures.

## Tâche 18 · Android 0.14 (14)

[APK local signé en mode debug](android/tache-18/app-tpm-mistral-014-debug.apk) · [Guide Android et génération des graphes](android/README-ANDROID.md) · [Reproduction avant correction](android/tache-18/avant.txt) · [Résultats JVM](android/tache-18/tests.txt) · [Captures ADB](android/tache-18/)

### Lieu et horaires

Le résultat « Pôle des écoles Méditerranée » du catalogue désigne **Saint-Mandrier-sur-Mer**. Le [guide d’accès du ministère des Armées](https://www.defense.gouv.fr/sites/default/files/defense-mobilite/Guide%20stagiaire%20St%20Mandrier.pdf#page=5) indique l’approche par le port et l’entrée nord. Le point du fond de carte, 43,073925 N et 5,941713 E, était à l’intérieur du site. La 0.14 utilise le nœud OSM 6390705769 sur la rue Rouget de l’Isle, avant la grille, 43,0814709 N et 5,9295313 E. C’est une approximation de l’accès public à vérifier sur place. Aucun franchissement du portail n’est proposé. La recherche, le choix depuis la carte et les anciens favoris utilisent ce repère. [Le nom précise la commune](android/tache-18/hits.png). L’arrêt GTFS SMPEMS et le ponton restent distincts.

Les six images du 01/01 à 07 h 21 ont été examinées. La position GPS exacte ne figure pas sur les captures. Les essais utilisent l’allée du Coudon (43,1359701 N et 6,0175172 E), Campus GACAMN et deux positions de test proches. Les temps proviennent du GTFS embarqué avec exceptions de service, sans garantie de ponctualité. Les heures d’arrivée incluent le chemin depuis le ponton, 569 m.

| Recherche depuis le Coudon | Premier trajet retenu | Arrivée prévue |
|---|---|---|
| [Vendredi 01/01, 07 h 21](android/tache-18/journey.png) | Départ à pied 12 h 27, ligne 2 à 12 h 31, Strasbourg 13 h 04, 622 m à pied, 28M à 13 h 40 | 14 h 09 |
| [Vendredi 01/01, 23 h 59](android/tache-18/tomorrow.png) | Samedi 02/01, U à 06 h 18, Station Maritime 06 h 32, 28M à 06 h 50 | 07 h 22 |
| Lundi 04/01, 07 h 21 | U à 07 h 28, Station Maritime 07 h 49, 28M à 08 h | 08 h 29 |
| Lundi 04/01, 16 h 46 | U à 17 h, Station Maritime 17 h 24, 28M à 17 h 30 | 17 h 59 |

**Capture 27.** La 0.13 échoue aussi le lundi. L’arrêt le plus proche par un chemin calculé depuis l’ancien repère est à 871 m, au-delà des 800 m explorés. Après déplacement du repère, le lundi fonctionne mais le 1er janvier échoue encore. Le GTFS ne donne que 263 courses sur 14 lignes contre 3 734 sur 96 lignes le vendredi suivant. Ni U ni 18 ne circulent le 1er. Le premier 2 à 08 h 31 ne permet pas de prendre le bateau du matin. La marche Strasbourg → Ponton Toulon dépasse les 160 m admis entre deux lignes.

Le moteur conserve les recherches usuelles, puis autorise en dernier recours 800 m de correspondance sur le graphe avec deux minutes de marge. Il conserve les exclusions et le plafond de « Moins de marche ». Si rien ne convient, il interroge le calendrier du lendemain, sans reporter les alertes et annulations du jour. Les alternatives en navigation restent sur la journée du trajet. Une proposition du lendemain est consultable et simulable, le suivi GPS se lance le jour prévu. Limites maintenues de deux véhicules, une heure d’attente après la marge de correspondance et départs de la journée civile. Les départs de la veille après minuit ne sont pas repris. La mention fériée couvre le 1er janvier, le signalement de service réduit compare le nombre de courses à celui du même jour de la semaine suivante (moins de la moitié). Lorsque l’attente initiale atteint une heure, la durée de la fiche commence au départ à pied.

### Marche, Auto et Vélo

**Capture 26.** Les deux repères de la 0.13 se rattachaient à des composantes distinctes de 42 035 et 1 662 nœuds. Déplacer le point vers l’accès nord ne suffisait pas. La 0.14 garde le graphe initial pour les accès, les changements et le premier calcul à pied. Si ce dernier échoue, elle explore les raccords OSM par identifiants de nœuds communs, avec des pénalités sur les rues dont le trottoir n’est pas renseigné. Aucun raccord à travers la rade, entre nœuds voisins ou à travers AV83. Les nœuds de rattachement et la limite de 30 km sont conservés. [Marche depuis le Coudon](android/tache-18/foot.png) de 26 912 m, 20 900 s (5 h 49 arrondies), depuis Campus de 27 038 m, 21 013 s. La vitesse utilisée est de 1,3 m/s, moitié dans les escaliers.

**Limite importante à pied.** Des axes de rue représentent des trottoirs non vérifiés. Le détour terrestre nécessite entre autres la jonction Canniers–Lagoubran. Le graphe représente sur 5 m le coin entre deux branches avec traversées marquées, sans certitude de continuité du trottoir. La carte ne dessine pas cette portion du giratoire. La fiche et le suivi à moins de 100 m invitent à vérifier les passages. Le parcours et les accès du campus n’ont pas été parcourus sur le terrain.

**Captures 24 et 25.** Deux retours anticipés dans l’activité et le moteur empêchaient tout calcul. Les deux modes utilisent maintenant des graphes orientés distincts dérivés du PBF local Geofabrik PACA du 30/12/2026, © [contributeurs OpenStreetMap](https://www.openstreetmap.org/copyright), ODbL 1.0. Les modes restent classables dans les préférences. La recherche minimise le temps pondéré par le type de voie, la durée affichée utilise les temps des segments retenus. Les graphes se chargent à la demande sur le fil de calcul.

| Mode et contrôle hors ligne | Nœuds et arcs orientés | Tracé depuis le Coudon | Durée estimée |
|---|---|---|---|
| [Auto](android/tache-18/car.png) | 167 784 et 304 715 | 25 118 m, 1 071 points | 2 477 s, soit 42 min arrondies |
| [Vélo](android/tache-18/bike.png) | 202 810 et 382 877 | 25 162 m, 1 483 points | 5 930 s, soit 1 h 39 arrondie |

Le calcul tient compte des sens uniques, giratoires, interdictions et exceptions cyclables encodées, des pistes, voies et chemins, de vitesses par classe, de limites numériques et d’un délai aux feux. [Accès au tracé](android/tache-18/follow.png), [suivi Auto](android/tache-18/midcar.png), [suivi Vélo](android/tache-18/midbike.png) et [notification en arrière-plan](android/tache-18/foreground.txt) contrôlés par injection GPS. L’heure restante dépend des segments à parcourir. Ces essais ne mesurent pas les temps réels de circulation.

**Limites routières.** Principale composante accessible dans les deux sens dans la zone 5,75–6,25 E, 43,03–43,21 N, hors zone AV83. Le point de départ routable est à 164 m en Auto et 55 m à Vélo de la position de test. Rattachement à un nœud local dans un rayon de 200 m ou 120 m respectivement. Les écarts ne sont ni tracés ni chronométrés et le côté de rue peut être erroné. Pas de trafic, recherche de stationnement, pente, relations OSM d’interdiction de tourner, instructions vocales virage par virage ni recalcul routier automatique. Certaines voies à accès conditionnel sont écartées. Le suivi indique la progression et les écarts au tracé. Vérifier la signalisation.

### Clavier et bus

**Captures 29 et 30.** En 0.13, le panneau animé utilisait la hauteur précédente de la carte au changement des insets. L’émulateur reproduit [le contenu remonté sous le champ et le grand vide](android/tache-18/beforeIme.png). Le bouton des bus, indépendant de la recherche et rafraîchi chaque seconde, restait au-dessus de la fiche. [Avant](android/tache-18/search013.png), ses limites verticales de 169 à 224 px empiétaient sur la fiche qui commençait à 180 px, même sans les deux lignes du bandeau en direct.

**Correction.** La fenêtre tient compte des barres système, de la découpe et du clavier. En recherche, le parent mesure la fiche dès le même passage de mise en page, avec une marge de 72 dp sous le haut de la zone disponible. L’animation de hauteur est interrompue et la poignée disparaît pendant la saisie. Les catégories défilent dans l’espace restant. Seule la barre de saisie reste en haut. Hors recherche, le bouton des bus occupe une seule ligne et se masque si la fiche laisse moins de 164 dp libres. Les détails de position restent dans la fiche du véhicule.

[Clavier ouvert](android/tache-18/newime2.png) · [Après glissement](android/tache-18/newscroll.png) · [Bus et perturbations](android/tache-18/backlive.png). Android 15 x86_64, 720 × 1 600, densité 300, clavier AOSP, thèmes clair puis sombre. Deux ouvertures, défilement, fermeture, saisie et sélection vérifiés. [Contrôle des coordonnées](android/check_search.py) en échec sur le relevé 0.13, réussi en 0.14. Champ jusqu’à 160 px, titre dès 180, dix catégories entre 338 et 867, clavier à partir de 989. Après réactivation du réseau et remise à l’heure, [choix du bus](android/tache-18/near.png), [saisie pendant le rafraîchissement](android/tache-18/withfleet.png) puis [retour à la carte](android/tache-18/closeime.png). Le contrôle des coordonnées passe aussi avec le flux actif. Le rendu Gboard du Pixel reste à vérifier.

### Validation de la livraison

- **81 tests JVM**, zéro erreur, échec ou test ignoré. [Régressions PEM](android/app/src/test/java/PemTest.kt) et contrôles existants Campus → Hôtel de Ville, 28M Saint-Mandrier, Campus → Sablettes 191 + 18, Coudon → IKEA via Valgora, plafond « Moins de marche », hiérarchie des lieux, filtrage, boussole, suivi et alternatives. Rejeu du 31/12 à 22 h 11 avec 20 véhicules retenus sur 24. **24 tests du prototype** et **3 tests des graphes** réussis, dont le double sens cyclable et le sens unique automobile de la rue Clément Daniel (OSM 26509436).
- Sur l’APK final, seuls les fichiers de graphes walk.bin, car.bin et bike.bin changent parmi les assets de la 0.13. Carte TPM inchangée de 18 537 971 octets, GTFS, styles, repères et index inchangés. Aucun changement de fournisseur satellite IGN. Les contrôles de terrain, le satellite en ligne et les notifications sur écran verrouillé du Pixel n’ont pas été rejoués dans cette tâche.
- APK **0.14**, code **14**, 92 633 536 octets, minSdk 26, cible 35, arm64-v8a inclus. Vérifications aapt, intégrité ZIP et apksigner v2 réussies. Même certificat debug local que la 0.13. SHA-256 de l’APK `d62456c67eefe32972cdb504ada6036f9dae4090cbe16f213c251442bae1b127`. Aucune clé ajoutée au code. ADB ciblé sur l’émulateur 5590, sans installation sur le Pixel et sans envoi GitHub.

Reproduction depuis la racine du projet, avec l’environnement Java et Android du guide configuré pour le dossier android.

```bash
MISTRAL_OFFLINE=1 python3 -B -m unittest discover -s prototype -v
python3 -B android/test_roads.py -v
python3 -B android/check_search.py android/tache-18/014.xml
export MISTRAL_REPLAY="$PWD/.build/nuit/positions.pb"
(cd android && ./gradlew --offline assembleDebug testDebugUnitTest)
```

Les sections suivantes sont historiques.

## Suite de la mission nuit · 31 décembre 2026 · Android 0.13 (13)

[APK debug local](android/app-tpm-mistral-debug.apk) · [Guide](android/README-ANDROID.md) · [Tests du suivi](android/app/src/test/java/TrackingTest.kt) · [Captures ADB](android/nuit-013/)

### Utilisation et portée

- **Démarrer le trajet** suit la position précise du téléphone sur l’itinéraire choisi. La carte, les horaires GTFS et le calcul des alternatives fonctionnent hors ligne. Les marches sans chemin trouvé sur le graphe embarqué ne sont plus proposées en transport. Les raccords non vérifiés entre le graphe et les entrées ou les quais ne sont plus tracés. Cela ne garantit ni la sécurité ni l’ouverture des accès.
- **Suivre le bus** part d’un véhicule de la carte ou du bouton « arrêt proche » après activation des véhicules. Choisir la descente parmi les arrêts à venir. L’application suit la même course et le même véhicule sans GPS du téléphone. Un glissement suspend le recentrage automatique. Le bouton « Recentrer » le rétablit. Le symbole ≈ désigne une projection graphique. Seules les mesures guident la progression. Après 60 s sans mesure exploitable, le bus disparaît et le suivi est en pause. Le réseau est nécessaire pour ce mode.
- **Descente.** L’indication donne le nombre d’arrêts restants sur l’étape et le prochain arrêt. Une seule séquence de deux impulsions par étape accompagne la consigne de descente. La mention STOP est réservée aux bus. Les arrêts déclarés sautés sont écartés. Une course annulée ou une descente non desservie déclenche un avertissement. Une mesure GPS de plus de 15 s ou de précision supérieure à 45 m ne fait pas progresser le guidage. Sans position utilisable pendant 20 s, le suivi GPS se met en pause.
- **Alternatives.** Jusqu’à trois propositions sans fermer la carte. Calcul local au changement d’étape ou d’arrêt, actualisation des alertes et des TripUpdates toutes les 30 s. Les retards modifient les horaires du calcul. Les courses annulées sont exclues et les lignes perturbées sont déclassées. Le bouton signale les incidents, la correspondance compromise ou un gain d’au moins une minute. L’utilisateur choisit le changement. À bord, la recherche conserve la course jusqu’au prochain quai de descente et réserve deux minutes de marge en plus de la marche. Le moteur reste limité à une correspondance. Depuis le bus distant, la poursuite en GPS demande confirmation. Une proposition périmée peut être refusée.
- **Interface.** Une consigne principale, un rappel d’arrivée et un accès aux alternatives. Aucun contenu sponsorisé ajouté. Les priorités retenues sont celles du brief de Rayane, sans prétendre à une enquête sur les réseaux sociaux.

### Service Android

Le [service lié à la carte](android/app/src/main/java/TrackingService.kt) conserve la session en mémoire. L’application le démarre pendant qu’elle est visible, puis le passe au premier plan à la mise en pause de l’activité. Il retire sa notification au retour. Le type [location ou specialUse](https://developer.android.com/develop/background-work/services/fgs/service-types) est choisi selon le mode. Le second correspond au suivi distant d’un véhicule public sur Android 14 et suivants. Le motif figure dans le [manifeste](android/app/src/main/AndroidManifest.xml). Aucune autorisation de localisation permanente. Une publication Play nécessiterait de déclarer les types et de faire examiner cet usage.

La notification de navigation publique est mise à jour sous le même identifiant. Elle rouvre la carte et offre « Arrêter ». Autoriser les notifications permet de voir les étapes sur l’écran verrouillé. Les noms d’arrêts peuvent donc y être visibles. La [promotion en Live Update](https://developer.android.com/develop/ui/views/notifications/live-update) est demandée sur les systèmes compatibles. Android garde la main sur le classement, le masquage par l’utilisateur, la confidentialité et l’AOD. Un arrêt forcé ou la destruction du processus interrompt la session. Pas d’historique GPS écrit sur disque.


### Contrôles locaux

**APK final.** Android 15 x86_64, 720 × 1 600, densité 300, ANGLE sur SwiftShader. Commandes ADB adressées exclusivement à l’émulateur. Wi-Fi et données mobiles désactivés, aucun réseau par défaut. Horloge de test au 31 décembre 2026 à 16 h 46 et positions injectées via la console GPS de l’émulateur. [Accueil hors ligne](android/nuit-013/offlinehome.png), [trajet de 39 min](android/nuit-013/route191.png) depuis Campus côté nord vers la mairie de Toulon, [montée et trois alternatives](android/nuit-013/gps191.png), [neuf arrêts restants](android/nuit-013/ride191.png), puis Accueil. À Fourches, [six arrêts et prochaine étape](android/nuit-013/gpsnotif.png). Le diagnostic Android indique un service de type location, la notification 13 en cours et la catégorie navigation.

Écran éteint, injection de Clemenceau à 17 h 15. Android a enregistré une séquence de 803 ms, avec deux impulsions de 320 ms espacées de 160 ms. [STOP sur l’écran verrouillé](android/nuit-013/gpslock.png), [reprise dans l’application](android/nuit-013/stop191.png) sans notification restante, [sortie à Strasbourg](android/nuit-013/alight.png) et [arrivée à la mairie](android/nuit-013/end.png). La durée et la réception en conditions réelles restent à mesurer. La vibration a été contrôlée dans le journal système. Le système émulé signale que l’AOD est indisponible. La promotion Live Update et le rendu sur un écran toujours allumé ne sont donc pas validés.

**Essais intermédiaires de la 0.13.** Autorisations de localisation et de notification accordées via les dialogues Android. [Choix d’une alternative](android/nuit-013/alts.png) et [bascule 191 vers U](android/nuit-013/altapply.png) sans quitter le guidage. Sur le flux VehiclePosition du soir, [ligne 2](android/nuit-013/card.png), [choix de la descente](android/nuit-013/busstops.png), [suivi à Clemenceau](android/nuit-013/busfollow.png) et [déplacement à Strasbourg](android/nuit-013/returned.png). La [notification verrouillée](android/nuit-013/buslock2.png) passe de sept à [six arrêts](android/nuit-013/busagain.png). Retour par toucher et arrêt depuis la notification vérifiés. Le diagnostic du service distant donne specialUse. Le libellé et l’horodatage du bus ont ensuite été précisés.

**Bus sur l’APK final.** Réseau réactivé et horloge remise à l’heure. Les permissions de localisation précise et approximative étaient toutes les deux refusées. [Carte des bus](android/nuit-013/busmap.png), [arrêt proche du centre de la carte](android/nuit-013/nearstop2.png), [choix de Champ de Mars](android/nuit-013/picknear2.png), [ligne 2 en direct](android/nuit-013/nearfollow.png). Une première sélection expirée sur la ligne 3 a bien été refusée. Après retrait de la tâche des applications récentes, le service est resté au premier plan et [la notification a continué à afficher les mesures](android/nuit-013/closed2.png). Un toucher a [restauré le suivi](android/nuit-013/restored.png) avec deux [alternatives pendant la perturbation](android/nuit-013/livealt.png). La notification a disparu. Le bouton Arrêter a mis fin à la session. Aucun crash de l’application relevé dans le journal Android de ces essais.

**Résultats.** 74 tests JVM réussis, aucun échec ni test ignoré, dont 10 nouveaux cas de suivi. Rejeu du fichier local de 22 h 11, 20 véhicules retenus sur 24. Prototype inchangé, 24 tests hors ligne réussis. APK debug 0.13, code 13, minSdk 26, cible 35, 84 194 708 octets. Vérifications aapt, intégrité ZIP et signature v2 réussies. Même certificat de test que la 0.12. SHA-256 de l’APK `88153dc5e57eae20f95bafcc9f82582dcfc4424b82fc3164a7029a73d90c32f8`.

**Reproduction.** Depuis la racine, `MISTRAL_OFFLINE=1 python3 -B -m unittest discover -s prototype -v`. Pour le rejeu facultatif, exporter `MISTRAL_REPLAY="$PWD/.build/nuit/positions.pb"` avant de passer dans `android/`. Après les exports du guide Android, lancer `./gradlew --offline assembleDebug testDebugUnitTest`. Les données GPS injectées et les horaires du trajet témoin ne constituent pas une mesure de ponctualité. Aucune intervention sur le Pixel, aucun envoi Git, PC laissé allumé. Les versions ci-dessous sont historiques.

## Mission nuit de Rayane · 31 décembre 2026 · Android 0.12 (12)

[APK debug local](android/app-tpm-mistral-debug.apk) · [Guide Android](android/README-ANDROID.md) · [Tests de la nuit](android/app/src/test/java/NightTest.kt) · [Filtre des véhicules](android/app/src/test/java/FleetFilterTest.kt)

### Ce qui change pour le voyageur

- **Accueil.** La recherche, les alertes et la fiche à trois crans restent sur le plan. Les dix catégories se lisent par rangées, séparées par un filet. Un seul fond, des pastilles rondes à pictogramme, deux colonnes lorsque la largeur et la taille de police le permettent. Les lieux que vous épinglez passent devant les catégories sur l’accueil et restent disponibles en cherchant un départ ou une arrivée. Le signet sert aussi à les retirer. Aucune sauvegarde automatique des recherches ni de « Ma position ».
- **Recherche.** La mairie de Toulon garde la priorité pour « Hôtel de Ville » depuis le campus. Les quais homonymes de La Garde restent des choix distincts. Pour les paires d’arrêts de même nom distantes de 8 à 200 m, la mention du côté géographique est calculée selon l’axe dominant. Elle décrit la position du quai, sans présumer la direction du bus. Un point d’intérêt hors des deux rectangles téléchargés est signalé. La recherche vide donne accès à « Ma position ». La touche Recherche replie le clavier en laissant la liste ouverte.
- **Itinéraire.** Le bouton entre les champs inverse les deux lieux. Les numéros des lignes, la durée et l’heure d’arrivée restent dans l’en-tête quand on descend dans les étapes. Les marches d’accès, de changement et de sortie comptent toutes dans la comparaison. Une alternative indique sa durée complète, l’arrivée, le temps à pied, le changement éventuel et les perturbations. La sélectionner ramène aux étapes et recadre le plan. Le départ choisi reste affiché quand on rouvre l’horloge.
- **Préférences.** Ordre des modes, priorité de calcul et exclusions sont conservés sur l’appareil. Les exclusions actives sont rappelées près du trajet. Déplacer deux modes secondaires conserve le choix en cours. Les contrôles utilisent le bleu de l’application. Les horaires et les itinéraires affectés gardent un avertissement textuel.
- **Arrêt et suivi.** La fiche aligne numéro, destination, heure et provenance de chaque départ. Le vert accompagne « Temps réel », les heures prévues sont explicitement nommées et les départs annulés ou non desservis sont barrés et signalés. L’estimation de montée est redemandée dès l’entrée dans une phase d’approche avec véhicules activés. Le recentrage du suivi efface la marge que la fiche itinéraire avait laissée sur la caméra. Le point GPS disparaît après 20 s sans mesure exploitable.

### Comparaison avec les applications de référence

Analyse des captures locales, des fonctions décrites dans les guides des éditeurs et des écrans Android du projet. Les comportements retenus sont adaptés au réseau Mistral. Aucune reprise de logo, d’image d’interface, de code ni de catalogue de ces applications. Les guides ne permettent pas de connaître leurs règles internes de classement ou d’anticollision.

| Référence et point fort | Écart concret de la 0.11 | Décision en 0.12 |
|---|---|---|
| **Apple Plans**. [Fiche redimensionnable](https://support.apple.com/en-euro/guide/iphone/iph1df24639/26/ios/26) et [services proches](https://support.apple.com/guide/iphone/find-nearby-attractions-restaurants-services-iphbaf51b2c0/ios). Dans les [captures de Rayane](Screenshot_20261231-132726_11_j6ay.png), une grande enseigne reste identifiable de loin. Au [niveau rue](1000014742_15_qmiu.png), un petit point permet de découvrir un lieu même quand son nom prendrait trop de place. | La fiche et les dix catégories existaient déjà. La répétition de fonds arrondis mettait toutes les actions au même niveau. Un grand repère sans assez de place pour son icône et son titre pouvait directement se réduire à un point. | Conserver les trois crans et la carte en contexte. Regrouper les [catégories](Screenshot_20261231-132624_10_apdt.png) par lignes. Du zoom 14 en avant, tenter aussi un nom seul pour les grands repères qui ne tiennent pas en entier. Les petits points grandissent avec le zoom et partagent l’espace avec les rues. |
| **Google Maps**. [Calcul et choix d’un trajet](https://support.google.com/maps/answer/144339?co=GENIE.Platform%3DAndroid&hl=fr) et [navigation](https://support.google.com/maps/answer/3273406?hl=fr). Le voyageur peut partir d’un lieu trouvé sur la carte, changer de mode, comparer et consulter le détail avant le départ. | Deux quais pouvaient afficher exactement le même libellé et la même distance. Une fois sur la fiche, il fallait ressaisir les lieux pour faire le retour. Les autres choix ne montraient ni l’effort à pied ni le nombre de changements. Sur la carte, une ligne droite reliait chaque paire d’arrêts. | Donner un indice de quai, inverser en une action, laisser les champs en place pendant le changement de mode. Rendre les coûts comparables avant de toucher une option. Utiliser la géométrie vérifiée de chaque tronçon. |
| **Spotify**. [Bibliothèque personnalisée](https://newsroom.spotify.com/2021-04-29/listeners-can-explore-their-spotify-collections-faster-and-easier-with-a-new-your-library-2/) et [contrôle de l’accueil](https://newsroom.spotify.com/2026-11-12/home-feed-updates/). Les éléments conservés sont accessibles immédiatement. Le choix reste réversible et le classement compréhensible. | L’ordre des modes persistait. À la réouverture, les exclusions et la priorité de calcul étaient perdues. Un arrêt quotidien demandait une nouvelle recherche. | Épinglage volontaire par signet, dernier épinglé à gauche, retrait sur la même fiche. Les modes, le tri et les exclusions sont réunis sur une page. Libellés courts et verbes d’action. Aucun profilage d’habitudes ni compte. |
| **Transit**. [Lire un départ](https://help.transitapp.com/article/445-how-to-track-departures-on-your-transit-line). La distinction entre horaire prévu, actualisé et annulé est perceptible au moment de choisir. | La 0.11 produisait un paragraphe de huit départs. Le qualificatif pouvait passer à la ligne suivante et se détacher de son heure. | Garder le statut sous chaque heure, renforcer les départs actualisés, barrer l’heure en cas d’annulation. Le texte permet de lire la différence sans dépendre de la couleur. |
| **Citymapper**. [Prochains départs et GO](https://citymapper.com/news/1524/velkommen-kobenhavn). L’arrêt répond à la question du prochain passage et le suivi se concentre sur l’action qui vient. | La position du véhicule, son ancienneté et l’heure de montée pouvaient sembler provenir de la même mesure. La prévision d’une nouvelle correspondance pouvait attendre le prochain cycle. | Distinguer « mesure », « ≈ estimé » et l’origine du décompte. Rafraîchir la prévision au changement d’étape et ignorer une réponse tardive de l’étape précédente. Pas de partage de position. |

**Langage visuel.** Bleu Majorelle `#2E42C9` pour l’action principale, les véhicules et l’itinéraire, déclinaison plus claire pour le texte en thème sombre. Couleurs du réseau sur les numéros de ligne, vert pour le temps réel, ambre pour les perturbations, rouge pour l’arrivée ou l’arrêt du suivi. Les catégories gardent leurs propres familles de couleur. Typographie système Android, graisse moyenne pour les listes, forte pour la décision à prendre. Rayon de 6 dp pour le numéro, 12 dp pour le groupe des lieux et 25 dp en haut de la fiche. La poignée utilise une décélération de 210 ms. Aucun dégradé, emoji décoratif, effet de verre ni rebond.

### Vérifications du 31 décembre, heure de Paris

**Trajet témoin.** Sur Android 15, choisir [Campus La Garde/La Valette côté nord](android/nuit-012/search.png), [Départ](android/nuit-012/stop.png), puis chercher [Hôtel de Ville](android/nuit-012/hall.png). La première réponse est la mairie de Toulon à 7,3 km à vol d’oiseau. Les deux quais de La Garde à 1,7 km restent accessibles. Pour une demande à 16 h 46, [la fiche donne 39 min](android/nuit-012/191.png). La course 5813092 du 191 part à 16 h 56 vers Observatoire, atteint Strasbourg à 17 h 17, puis il reste 580 m à pied, soit environ 8 min. Arrivée calculée à 17 h 24 min 27 s. L’heure est affichée à la minute entamée, la durée totale arrondie au-dessus. [Étapes](android/nuit-012/steps.png) · [Autres choix](android/nuit-012/alt.png) · [Début du suivi simulé](android/nuit-012/sim.png) · [En véhicule](android/nuit-012/ride.png).

Le calcul JVM hors ligne donne aussi le 191 pour les trois tris depuis Parking Nord, le giratoire, Coudon et le quai nord. Depuis ce quai, l’optimum brut de « Moins de marche » ajouterait 1 h 47. Le garde-fou de la 0.11 est conservé, au premier dépassement de +50 % ou +30 min, attente comprise. La priorité aux solutions non perturbées reste active. En marche seule, environ 11,2 km et 2 h 26, avec escaliers et accès à vérifier. Le 28M direct en 22 min de navigation, la correspondance 191 puis 18 vers les Sablettes, IKEA, Valgora, les exclusions et le scénario 10 contre 94 min passent aussi. Le choix de 16 h 46 rejoue les horaires théoriques du jour. Les alertes affichées pendant cet essai sont celles du soir.

**Tracé et suivi.** La géométrie GTFS était utilisée pour les véhicules, mais la route choisie reliait les arrêts à vol d’oiseau. Le lecteur exploite la convention de cet export, premier sommet de l’arrêt de séquence n à `10000 × n + 1`. Il vérifie l’ordre et la distance à chaque arrêt (60 m au maximum). En cas d’échec il conserve les segments entre arrêts pour cette étape. Les arrêts sont indexés séparément des virages. Le test du 191 mesure 307 points, 11 arrêts et 7,68 km en géométrie locale. Les avertissements de descente restent liés aux arrêts. Le parcours de démonstration suit aussi les courbes. Les tests de boussole vérifient passage dans les deux sens, pont réel du graphe, angle relatif, proximité, disparition après passage, en attente, en véhicule et hors chemin. [Pont à 11 m en simulation](android/nuit-012/sim2.png). Le repère aide à se situer. Il faut suivre la signalisation et vérifier les accès réels.

**Carte et photos aériennes.** Plan local de 18 537 971 octets non recompressé. Les 2 532 tuiles des zooms 8 à 15 ont été décompressées et comparées à la source Var. Les données de l’APK sont inchangées par rapport à la 0.11, hormis les deux styles. La somme SHA-256 de la carte privée sur l’émulateur correspond à celle de l’asset, `1195ab6e13c90791913de76ff69bdd22238448fb9a378267ef3cf1f5b2d83f91`. Le plan est désormais lancé avant le chargement du GTFS et des lieux. Le lecteur évite de découper les heures en listes sur les 384 991 passages du fichier fourni. L’activation de la recherche attend les données et le style. Sur une relance à froid de l’APK final avec la carte déjà copiée, Android a signalé la première fenêtre à 1,52 s et l’activation à 8,84 s. Ces deux mesures sur émulateur logiciel ne chronomètrent ni la première tuile ni un Pixel.

[Photos IGN en situation](android/nuit-012/ignN.png) puis [retour au plan en mode avion](android/nuit-012/offlineN.png) sur l’émulateur. Requête distincte pour la mairie sur la matrice PM, zoom 14, colonne 8461, ligne 6012, réponse HTTP 200 JPEG 256 × 256. [Service WMTS Géoplateforme](https://cartes.gouv.fr/aide/fr/guides-utilisateur/utiliser-les-services-de-la-geoplateforme/diffusion/wmts/) et [BD ORTHO® IGN](https://www.data.gouv.fr/datasets/bd-ortho-r), Licence Ouverte 2.0. Sur demande, l’IGN reçoit les indices des tuiles consultées. Aucune photo embarquée.

**Véhicules.** Relevé du [flux direct](https://feed-rdtpm-toulon.ratpdev.com/VehiclePosition/GTFS-RT) daté de 22 h 11 min 06 s, rejoué à l’heure de publication +5 s. 20 véhicules retenus sur 24, 18 mobiles selon le modèle. Vérification des positions sur 61 instants espacés de 0,5 s par véhicule retenu. Les courses supprimées ou annulées sont écartées, les doublons regroupés par identifiant sur la mesure la plus récente. Le contrôle ligne, course, tracé, âge et écart strictement inférieur à 30 m reste en vigueur. Véhicules éteints au démarrage. La vue mémorise les couleurs de lignes et demande un dessin synchronisé sur la prochaine image lorsqu’un modèle visible bouge. [Ligne 2 à La Garde](android/nuit-012/buslive2.png) et [18M au ponton de Toulon](android/nuit-012/boat4.png) observés avec le flux réel. Le symbole ≈ désigne une estimation. L’anticipation s’arrête à 30 s, la position disparaît après 60 s. Une course en déviation peut rester invisible. Aucun relevé ne prouve la position réelle au sol, la taille du véhicule ni une cadence d’affichage garantie.

### Résultats, portée et reprise par Arli

**Build vérifié.** 64/64 tests JVM, 24/24 tests du prototype hors ligne, aucun ignoré ni en échec. Contrôle du manifeste par aapt, intégrité ZIP et signature v2 par apksigner. Certificat debug identique à la 0.11. Version 0.12, code 12, 84 130 264 octets. SHA-256 de l’APK `94c64d598a039ffa29f904fc05c4583b52418fe5725695ff00e36a41d846cfa0`.

**Écrans.** [Accueil sombre](android/nuit-012/home.png), [descente à Strasbourg](android/nuit-012/descente.png), [marche finale](android/nuit-012/marche.png), [arrivée à la mairie](android/nuit-012/arrivee.png), [trajet inverse en U](android/nuit-012/retour.png) et [retour à pied](android/nuit-012/pied.png) sur l’APK final. La recherche, le trajet et le suivi ont été manipulés dans l’application. Les captures des véhicules, du pont, des [préférences](android/nuit-012/nightprefs.png) et du satellite proviennent des builds intermédiaires de cette nuit. Ces essais couvrent les deux thèmes et la persistance du tri, des exclusions, de l’ordre et de l’épinglage après relance. Aucun plantage de l’application observé pendant le parcours final.

**Limites observées et essais à poursuivre.**

- L’image Android 17 disponible localement a présenté un plantage graphique système pendant les captures. Sur Android 15, le rendu logiciel SwiftShader seul a omis les symboles sur les deux versions, malgré les polices chargées et les objets de carte détectés. [Signalement comparable chez MapLibre](https://github.com/maplibre/maplibre-native/issues/3648). Avec ANGLE sur SwiftShader, les noms et pictogrammes apparaissent sur la même compilation de diagnostic. Les contrôles finaux ont utilisé cette configuration Android 15 x86_64, 800 × 1 760, densité 320. Les émulateurs et l’image Android téléchargée pour ces essais étaient temporaires. Pas de modification du moteur graphique de production.
- Un changement de thème ou d’orientation peut recréer l’activité et ramener à l’accueil. Les préférences sont conservées. Les grands caractères et le paysage restent à vérifier. Les 10 catégories ont des tests de contenu et de distance. Toutes les combinaisons de zoom, de chevauchement et de taille de police ne sont pas couvertes.
- Deux modes calculés, transports avec au plus une correspondance et marche sur le graphe local. Auto et Vélo restent classables et annoncent leur indisponibilité, vérifiée à l’écran. Le graphe piéton ne porte pas les règles routières adaptées. Accès, trottoirs et rattachements OSM partiels. Certaines adresses de l’index Var dépassent la zone TPM. La recherche n’assure pas le numéro de rue.
- Le calcul reste fondé sur les horaires du calendrier. Les alertes classent les solutions, les prédictions servent aux fiches et à la montée. Une alerte de ligne ne prouve pas l’annulation de toutes ses courses. La simulation ne valide ni la réception GPS ni les notifications de descente. Suivi au premier plan uniquement. À contrôler sur appareil par Arli, en particulier le premier lancement, la fluidité et la consommation en mouvement, la localisation réelle, les vibrations et la reprise après interruption. Aucun accès au Pixel, aucun envoi GitHub, PC laissé allumé.

**Reproduction locale.** Depuis la racine, lancer `MISTRAL_OFFLINE=1 python3 -B -m unittest discover -s prototype -v`. Pour Android, reprendre les exports de compilation du [guide](android/README-ANDROID.md), puis `./gradlew --offline assembleDebug testDebugUnitTest` dans `android/`. Pendant cette validation, `MISTRAL_REPLAY` pointait vers le fichier local `.build/nuit/positions.pb` en chemin absolu. Sans cette variable, le rejeu facultatif du flux du soir est inactif. Les régressions synthétiques et le rejeu du 28M sur tracé embarqué restent indépendants du réseau.

**Fichiers.** Dans `android/`, version dans `app/build.gradle`, styles dans `style.js` et les deux JSON dérivés. Interface et suivi dans `MainActivity.kt`, `Shortcuts.kt`, `Places.kt`, `Trace.kt`, `Guidance.kt`, `Presentation.kt` et `Walking.kt`. Horaires et véhicules dans `Network.kt`, `Live.kt`, `Fleet.kt` et `FleetView.kt`. Tests dans `NightTest.kt` et `FleetFilterTest.kt`. Guide, captures dans `nuit-012/`, APK debug et présent rapport. Le code du prototype reste inchangé.

## Tâche 17 · 31 décembre 2026 · Android 0.11 (11)

[Capture de Rayane près de Mataffe](Screenshot_20261231-215956_23_0l1e.png) · [APK debug](android/app-tpm-mistral-debug.apk) · [Tests de filtrage](android/app/src/test/java/FleetFilterTest.kt)

À 21 h 59, le marqueur « ? » porte le badge « ≈ 26 s ». La 0.10 pouvait afficher une ligne absente et prolonger une position en ligne droite sans tracé compatible. La capture ne contient ni la mesure GPS brute ni l’identifiant de course. Les tests reproduisent ces conditions avec des données synthétiques.

**Filtrage.** La course doit exister dans le GTFS embarqué. En l’absence de ligne dans le flux, celle de la course fait foi. Les lignes contradictoires, inconnues ou sans libellé exploitable et les tracés absents ou de longueur nulle sont écartés. La vue ignore aussi les libellés vides ou « ? ».

**Position.** Le filtre exige moins de 30 m du tracé de la course, y compris au-delà du dernier segment et avant réutilisation d’une mesure de même horodatage. Avec un cap opposé, seule la position mesurée est affichée, sans extrapolation. Les estimations suivent le tracé GTFS. Ce contrôle peut masquer un véhicule en déviation ou une course ajoutée au dernier moment. Il ne vérifie pas la chaussée OSM.

**Validation locale.** 55/55 tests JVM dont quatre nouveaux tests de filtrage et 24/24 tests du prototype réussis. APK 0.11 (11), signature v2 vérifiée avec le même certificat que la 0.10. SHA-256 `c010a063c6433744fc8ba6d100fca292ab7fdbba087358803f10517833454905`. Aucun push ni accès au Pixel.

## Tâche 16 · 31 décembre 2026 · Android 0.10 (10)

[APK debug](android/app-tpm-mistral-debug.apk) · [Découpe reproductible](android/clip_map.py) · [Guide Android](android/README-ANDROID.md)

| Mesure | 0.9 | 0.10 | Réduction |
|---|---:|---:|---:|
| Carte embarquée | 78 784 458 octets | 18 537 971 octets | 76,5 % |
| APK debug signé | 144 185 342 octets | 83 938 850 octets | 41,8 % |
| Copie initiale de la carte sur PC | 84,7 ms | 9,5 ms | 88,8 % |

**TPM élargie.** Deux rectangles en degrés couvrent le continent (5,75–6,25 E, 43,01–43,24 N) et les îles d’Hyères (6,14–6,55 E, 42,97–43,07 N). Les marges incluent des secteurs voisins. Couverture vérifiée sur les [contours des douze communes](https://geo.api.gouv.fr/epcis/248300543/communes?format=geojson&geometry=contour), les 2 013 arrêts et les 188 133 points de tracé GTFS. Les 2 532 tuiles des zooms 8 à 15 sont toutes présentes et identiques à la source. Plan et polices locaux, photos IGN toujours en ligne. L’index de recherche reste inchangé et peut proposer des lieux hors carte. Le prototype conserve la source Var.

**Mesure locale.** Médiane de 11 copies alternées par APK après échauffement, données non compressées lues directement dans chaque APK vers un fichier temporaire, cache chaud, sans synchronisation disque forcée. Simulation Python avec tampons de 8 puis 128 Kio. Seule la copie au premier lancement est mesurée. La 0.10 réutilise ensuite le fichier privé et retire l’ancienne carte après copie réussie. Démarrage et rendu Android non chronométrés.

**Validation.** 51/51 tests JVM et 24/24 tests du prototype réussis. Trajets de la tâche 15 conservés, dont le 191 direct en 39 min, la marche vers la mairie, le 28M, les Sablettes, IKEA et Valgora. Tous les autres assets de l’APK sont identiques à la 0.9. Version vérifiée par aapt, signature v2 et même certificat. SHA-256 de l’APK `072da1bae80af1c3bdc6cd1012280c5ba282b202cd329eec776729cc52b6331e`. Aucun push ni accès au Pixel.

## Tâche 15 · 31 décembre 2026 · Android 0.9 (9)

[APK debug](android/app-tpm-mistral-debug.apk) · [Guide Android](android/README-ANDROID.md) · [Régressions JVM](android/app/src/test/java/CityHallTest.kt)

### Ce que reproduit la 0.8

Les [captures Transports](Screenshot_20261231-164622.png) et [À pied](Screenshot_20261231-164617.png) montrent « Ma position » et « Hôtel de Ville » sans commune à 16 h 46. Elles ne donnent ni coordonnées GPS, ni identifiant du résultat, ni détail des trois perturbations. Deux tests initiaux sur quatre échouent sur la 0.8, le classement et la marche jusqu’à la mairie de Toulon. L’ancien graphe et l’index ont été comparés aux fichiers de l’APK 0.8.

- **Recherche ambiguë.** Depuis Parking Nord, « Hôtel de Ville » donnait d’abord les quais GAHVIO et GAHVIE de La Garde. Le premier résultat de type mairie était La Farlède (43.166874, 6.043419). Il reproduit les deux échecs, sans arrêt accessible à 600 m et sur une autre composante de 11 440 nœuds. « Hôtel de Ville Toulon » ne donnait aucun résultat. La bonne entrée était « Mairie de Toulon » (43.120331, 5.932523). Avec cette entrée, la 0.8 proposait déjà le 103, 36 min dont 543 m estimés depuis Clemenceau. Impossible d’attribuer avec certitude la capture à un homonyme précis.
- **Marche coupée même vers la bonne mairie.** Dans le binaire 0.8, les quatre départs rejoignent une composante de 17 395 nœuds, la mairie une autre de 13 024. Rattachements respectifs à 40,7 m, 34 m, 0 m, 1,4 m et 16,6 m. Les deux composantes dépassaient 100 nœuds et tous les écarts étaient sous 75 m. Aucun chemin ne les reliait, même sans limite de coût. L’import ignorait notamment `sidewalk:both=yes` sur l’avenue Joseph Gasquet (OSM 154078396) et écartait des tronçons entre jonctions, notamment montée du Thouar. La limite Android de 30 km est inchangée.
- **Horaires et préférences.** Le 31/12, 57 services actifs. Les jours ordinaires du service `191-LVVs-Semaine-1-PA_26_27-1111100-` sont à zéro, mais `calendar_dates.txt` l’ajoute ce jour-là (type 1). La course 5813092 est directe et dans la fenêtre de départ qui va jusqu’à 23 h 59 min 59 s. Les arrêts des deux côtés sont à moins de 600 m. Aucun changement de calendrier, de fenêtre ou du maximum d’une correspondance. Les perturbations modifient l’ordre des propositions. Test avec 191 perturbé, autre trajet en tête, 191 toujours proposé.

### Correction

La recherche accepte les variantes avec ou sans « de » devant Toulon. « Hôtel de Ville » donne la priorité à la mairie de Toulon quand le centre de carte est à moins de 12 km. La commune distingue les homonymes locaux dans la liste et la fiche. Les deux quais de La Garde conservent leurs identifiants.

Le graphe partagé reprend les trottoirs latéraux déclarés et de courts tronçons de rues tertiaires nommées, sur des arêtes OSM existantes. Chaînes de 120 m maximum entre jonctions, avec traversée renseignée sur la chaîne ou sur la même section continue, écartées si un chemin existe déjà à 240 m ou moins. Aucun raccord par simple proximité entre composantes. Les cinq points sont maintenant sur la même composante de 42 035 nœuds. Le chemin Clemenceau → mairie mesure désormais 821 m, ce qui explique le passage du 103 estimé au 191. Les filtres d’accès restent actifs. Contrôle de toutes les arêtes du graphe contre les exclusions et le rectangle AV83.

Les raccordements et estimations Android évitent aussi ce rectangle. Cela écarte les 299 m estimés depuis VAAVUN vers IKEA. En l’absence de trajet à 600 m, Android réessaie jusqu’à 800 m côté point ou repère, uniquement sur le graphe pour toutes les marches. Les arrêts GTFS restent à 600 m et les changements à 160 m. Ce second essai sert pour IKEA, où la marche finale fait 660 m.

### Rejeu hors ligne du 31/12/2026, heure de Paris

**Hôtel de Ville Toulon, départ demandé à 16 h 46.** Pour chaque point, Plus rapide, Moins de marche et Moins de correspondances donnent le **191 direct** jusqu’à Strasbourg à 17 h 17, puis 580 m à pied. Arrivée à 17 h 24 min 27 s, soit **39 min** affichées avec attente. « Moins de marche » écarte un supplément de 1 h 47, ou 50 min depuis Coudon. Plafond de la tâche 14 inchangé, premier seuil dépassé entre +50 % et +30 min.

| Départ (latitude, longitude) | Accès et montée | Distance en bus | Marche seule |
|---|---|---:|---:|
| Parking Nord estimé (43.137563, 6.015760) | 55 m, Campus à 16 h 57 | 7,283 km | 10 843 m · 2 h 21 |
| Giratoire estimé (43.138275, 6.016970) | 146 m, GACAMN à 16 h 56 | 7,694 km | 11 231 m · 2 h 27 |
| Coudon (43.1359701, 6.0175172) | 389 m, GACAMN à 16 h 56 | 7,694 km | 11 047 m · 2 h 24 |
| Campus GACAMN (43.138304, 6.018368) | sur place, 16 h 56 | 7,694 km | 11 172 m · 2 h 26 |

| Autres contrôles Android | Résultat, attente comprise |
|---|---|
| Ponton Saint-Mandrier → Station Maritime à 7 h | 28M jusqu’au Ponton Toulon à 7 h 22, 5,020 km en 22 min puis 100 m à pied. Total 23 min 17 s, affiché 24 min. |
| Campus → Sablettes à 8 h | Option 191 de 8 h 19 à 8 h 36, puis 18 de 9 h 02 à 9 h 32 à Strasbourg. 18,479 km en bus. Une minute finale entre les quais SESABS et SESABN rattachés au même nœud. Arrivée 9 h 33, total 1 h 33. |
| Coudon → IKEA à 16 h 46 | 2 362 m à pied en 31 min. Sinon 389 m, bus 2 de 16 h 52 à 16 h 54 (692 m), puis 660 m. Total 17 min. |
| Coudon → arrêt Valgora VAVAGN à 16 h 46 | 2 406 m à pied en 32 min. Avec les 389 m d’accès et le même bus 2, total 8 min. |

Distances en véhicule calculées par différence des valeurs GTFS `shape_dist_traveled`. Durées arrondies à la minute supérieure, heures affichées à la minute entamée. Horaires théoriques. Les distances piétonnes excluent le décalage entre le point et le nœud. La carte ne garantit ni l’entrée du magasin, ni les horaires des accès UTLN, ni la continuité des trottoirs. Depuis Parking Nord, environ 493 m de rues sans trottoir explicitement renseigné sur le parcours à pied. L’application signale cette incertitude. Présence d’escaliers. Pas de validation sur le terrain ni de rejeu des alertes réelles de 16 h 46.

**51/51 tests JVM et 24/24 tests du prototype**, sans échec ni test ignoré. APK de 144 185 342 octets, version contrôlée par aapt, signature v2 vérifiée avec le même certificat que la 0.8. GTFS, index, graphe et repères comparés octet par octet à ceux de l’APK. SHA-256 `e843c425c1c20fa70377e95491c67f7227ca860db8e398e05e376d850cf803b7`. Aucune intervention sur Pixel ni publication GitHub. Installation, captures et publication réservées à Arli.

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
