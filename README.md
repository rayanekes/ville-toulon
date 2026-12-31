# TPM Mistral — prototype web de Rayane

## Lancer

Depuis le dossier du projet, avec Python 3.10 ou plus récent et les données de fuseau horaire Europe/Paris disponibles sur la machine, exécuter les commandes suivantes. Aucun paquet Python à installer.

```sh
cd ~/app-tpm-mistral
python3 -B prototype/server.py
```

Ouvrir http://127.0.0.1:8765 après quelques secondes. Arrêter le serveur avec Ctrl+C.

Cliquer sur un arrêt de la carte ou sélectionner un résultat dans la recherche d’arrêt. La fiche montre jusqu’à dix départs dans les six prochaines heures, à l’heure de Paris. Elle se met à jour toutes les 30 secondes. La date du calculateur d’itinéraire ne change pas cette fiche.

- **Théorique** désigne l’heure du calendrier officiel.
- **Temps réel** indique la prévision de départ, son avance ou son retard par rapport au calendrier. Une annulation ou un arrêt non desservi est signalé explicitement.
- Si le flux échoue, un message le précise et les horaires théoriques restent visibles. Si seules certaines courses ont une prévision, les autres gardent uniquement leur heure théorique. L’absence de prévision ne signifie jamais « à l’heure ».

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

### Reconstruire le graphe (facultatif)

Seule la lecture du PBF nécessite pyosmium. Depuis la racine, avec Python 3.12 et uv disponibles, télécharger le PBF Geofabrik lié ci-dessus dans `data/paca.pbf`, puis exécuter les commandes suivantes. Si l’archive datée a expiré, utiliser un extrait récent et contrôler à nouveau les accès et les tests.

```sh
mkdir -p .build
export UV_CACHE_DIR="$PWD/.build/cache"
uv pip install --python 3.12 --target .build/lib --no-deps osmium==4.4.0
PYTHONPATH=.build/lib "$(uv python find 3.12)" -B scripts/extract_walk.py
python3 -B scripts/build_walk.py
python3 -B -m unittest discover -s prototype -v
```

Le serveur lit uniquement le résultat `data/walk.json.gz` pour la marche. Redémarrer après remplacement. Les repères des exemples sont détaillés dans [ETAT.md](ETAT.md).

## Carte hors ligne du Var · 31 décembre 2026

La v2 affichait des images OpenStreetMap en ligne via MapLibre. Organic Maps n’a pas été utilisé. MapLibre lit désormais les tuiles vectorielles de `data/var.pmtiles` sur le serveur local.

- **78,78 Mo** (78 784 458 octets) pour le rectangle couvrant le Var, de 5,64 à 6,94° E et de 42,96 à 43,82° N. Il inclut des portions des départements voisins. L’estimation pour TPM élargie seule était de 22 Mo (5,72 à 6,51° E et 42,98 à 43,25° N). Le Var entier reste sous 80 Mo et permet de sortir de la métropole.
- [Protomaps Basemap 4.15.2 du 30 décembre 2026](https://build.protomaps.com/20261230.pmtiles), données OSM au 30 décembre 2026 à 04 h UTC selon les métadonnées. © [Contributeurs OpenStreetMap](https://www.openstreetmap.org/copyright), ODbL 1.0. Natural Earth est dans le domaine public.
- Zoom natif 8 à 15, agrandissement jusqu’à 20 sans détail supplémentaire. Les pointillés bruns indiquent des chemins, escaliers ou pistes cyclables. Leur présence ne garantit ni le droit de passage ni l’ouverture des portes.
- **Sans Internet**, le serveur local reste nécessaire. Carte, noms, arrêts, recherche, lignes, bateaux-bus, calcul d’itinéraire et départs théoriques fonctionnent avec le GTFS fourni. La marche utilise le graphe local dans la zone couverte.
- **Avec Internet**, les alertes, prévisions et positions complètent le calendrier. Les véhicules sont désactivés au démarrage. En cas de panne, après le délai réseau, les horaires théoriques restent disponibles et les itinéraires sont calculés sans les perturbations indisponibles.

Le style est dans `prototype/basemap.js`. Les [glyphes Noto Sans Regular](https://github.com/protomaps/basemaps-assets/tree/main/fonts) occupent 267 990 octets supplémentaires (SIL OFL 1.1). Le lecteur [PMTiles JS 4.5.0](https://registry.npmjs.org/pmtiles/-/pmtiles-4.5.0.tgz) est fourni localement (BSD-3-Clause, fflate sous MIT). Les licences sont dans `prototype/` et `prototype/fonts/`.

### Renouveler la carte

Extraction effectuée avec [go-pmtiles 1.31.2](https://github.com/protomaps/go-pmtiles/releases/tag/v1.31.2) en 29 requêtes partielles, environ 82 Mo transférés. L’extrait brut OSM France du Var pesait déjà 84,16 Mo avant conversion et nécessitait une étape de fabrication des tuiles. Il n’est pas livré.

```sh
pmtiles extract https://build.protomaps.com/20261230.pmtiles data/nouveau.pmtiles --minzoom=8 --bbox=5.64,42.96,6.94,43.82
pmtiles verify data/nouveau.pmtiles
pmtiles show data/nouveau.pmtiles
```

Si le build a expiré, choisir une date disponible compatible avec le style v4. Vérifier les noms et les plages de glyphes, puis remplacer `data/var.pmtiles`, actualiser la date, la taille et l’empreinte SHA-256 dans la documentation et le test selon le cas. Redémarrer le serveur et recharger la page.

## Tester

À la racine du projet, les tests Python fonctionnent hors ligne. Node.js sert uniquement à contrôler la syntaxe JavaScript.

```sh
python3 -B -m unittest discover -s prototype -v
node --check prototype/app.js
node --check prototype/basemap.js
```

Le test de carte vérifie le poids, l’empreinte, les zooms, les lectures HTTP partielles, les ressources locales et les URL du code applicatif. Les quatre tests de `test_routes.py` couvrent le bateau 28M, les calendriers, la correspondance 191 + 18 et les alertes. Les six tests de `test_passages.py` simulent le flux binaire, les écarts signés, les heures absolues, les données manquantes ou anciennes, les annulations et la panne réseau. Les scénarios dépendent de l’archive fournie. Pour inspecter la réponse locale, ouvrir http://127.0.0.1:8765/passages?stop=SMPSMS avec le serveur lancé.

## Architecture et données

- `prototype/server.py` écoute uniquement sur la machine locale. Il lit directement `data/mistral-gtfs.zip` au démarrage et indexe les départs autorisés par arrêt. Les calendriers et exceptions déterminent les courses du jour, y compris les services qui dépassent minuit.
- `scripts/build_data.py` fournit les adresses des flux, la lecture des tables GTFS et le décodeur binaire Protobuf. Inutile de générer un fichier JSON.
- `/network` fournit lignes, arrêts et tracés. `/plan` calcule les trajets. `/alerts` et `/vehicles` fournissent les perturbations et positions. `/passages?stop=…` rapproche le calendrier des [prévisions TripUpdate de Mistral](https://www.data.gouv.fr/api/1/datasets/r/10f2e5d4-6a1b-45e2-897a-5b9044ebb6b3). Le serveur réutilise le flux par tranche de 30 secondes.
- `prototype/index.html`, `app.js` et `style.css` composent l’interface. MapLibre est fourni localement. Le navigateur lit uniquement les portions utiles de l’archive locale par requêtes HTTP Range. Le serveur lit les flux publics complets sans leur transmettre les recherches ou l’arrêt choisi.

## Limites

L’archive fournie couvre des services jusqu’au 4 septembre 2027. Pour la renouveler, remplacer le ZIP par une archive compatible du [Réseau Mistral](https://transport.data.gouv.fr/datasets/reseau-de-transport-urbain-de-la-metropole-toulon-provence-mediterranee/), redémarrer et vérifier les scénarios datés.

Les prévisions exigent une course connue et un arrêt identifiable par son rang ou son identifiant unique dans la course. Sans date de service dans le flux, le serveur utilise le jour parisien du flux, ce qui peut manquer des courses après minuit. Il privilégie l’heure absolue de départ, puis l’écart explicite à cet arrêt. Il ne propage pas un retard depuis un autre arrêt et ne transforme pas une arrivée en départ. Les flux différentiels et les données de plus de cinq minutes sont écartés à la lecture.

Le calculateur utilise encore les horaires théoriques et les alertes, avec une correspondance au maximum. La marche suit les chemins OSM disponibles.

## Suite envisagée par Rayane

Détails dans [le brief](BRIEF-ASTRA.md).

- Tester sur Pixel, choisir le public, le nom et la piste Android ou Organic Maps. Préparer une démonstration pour TPM.
- Améliorer le guidage à pied et à vélo, les options d’évitement. Intégrer les retards aux correspondances et aux véhicules sur la carte.
- Tenir compte des portes fermées, notamment à AV83, des travaux et des déviations avec mises à jour silencieuses et recalcul.
- Avec consentement explicite, étudier les trajets anonymisés. Faire valider les raccourcis publics et légaux, signaler les obstacles à TPM et négocier des passages avec les commerces.
- Ajouter visites virtuelles, résumés historiques hors ligne, tarifs officiels et commerces par catégorie, horaires et distance réelle à pied.
- À plus long terme, réunir les billets de transport et de loisirs avec paiement et validation par les opérateurs.

## Fichiers non versionnés (trop gros pour Git classique)

- `android/app-tpm-mistral-debug.apk` (~143 Mo) : régénérer avec Android Studio / Gradle depuis `android/`.
- `data/var.pmtiles` et `android/app/src/main/assets/var.pmtiles` (~78,78 Mo) : carte vectorielle du Var, source Protomaps Basemap / OpenStreetMap, voir ETAT.md.
- `data/mistral-gtfs.zip`, `android/app/src/main/assets/mistral-gtfs.zip` : GTFS officiel Réseau Mistral via transport.data.gouv.fr.
- `data/walk.json.gz`, captures PNG, logs Astra, polices .pbf, gradle-wrapper.jar : régénérables ou binaires, exclus du dépôt.
