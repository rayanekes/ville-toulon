# App TPM / Mistral — brief Astra 6.3 (31/12/2026)

Idée de Rayane KESSOULI, étudiant BUT GEII à Toulon.
Ne pas attribuer le projet à l'IA : Astra code, Rayane décide et teste, Arli dirige et vérifie.

## Vision
Une app de transport pour la Métropole Toulon Provence Méditerranée (TPM)
qui n'existe même pas aux US : rendu type Google Maps, propre et familier,
mais précision piétonne OpenStreetMap (chemins du campus, passages,
escaliers, sorties de parkings) et logique transport Mistral complète :
bus, bateaux-bus de la rade, téléphérique du Mont Faron, piéton, vélo.
Gratuite, proposable à TPM comme plus touristique et local.

## Données officielles ouvertes
- Réseau Mistral, transport.data.gouv.fr :
  https://transport.data.gouv.fr/datasets/reseau-de-transport-urbain-de-la-metropole-toulon-provence-mediterranee/
- GTFS statique : 97 lignes, 2 013 arrêts, valable jusqu'au 04/09/2027.
  Modes : bus, ferry (bateaux-bus), gondola (téléphérique Faron).
- GTFS-RT temps réel : TripUpdate, Alert (perturbations), VehiclePosition.
- API temps réel SIRI.
- Fond de carte OpenStreetMap. Organic Maps est open source (Apache 2.0) :
  fork possible plus tard, prototype web d'abord.

## Exigence clé de Rayane (31/12)
Le réseau Mistral envoie les perturbations en messages/alertes.
L'app doit surveiller ces alertes (GTFS-RT Alert + SIRI) en continu
et modifier le trajet en temps réel : ligne déviée, arrêt supprimé,
bateau annulé pour météo, grève, travaux. Recalcul automatique de
l'itinéraire avec explication simple : « Bateau annulé, voici le bus ».
Pas seulement afficher l'alerte : agir dessus.

## Interface
- Petite amélioration d'interface par rapport à Organic Maps / Google Maps :
  plus claire, plus rapide à comprendre, pensée pour quelqu'un qui galère.
- Carte plein écran, recherche simple, modes piéton / bus / bateau / vélo.
- Fiche arrêt : prochains passages temps réel, lignes, direction.
- Itinéraire : marche + transport + marche, temps total honnête,
  correspondance expliquée en une phrase.
- Alertes perturbations visibles sur la carte et dans l'itinéraire,
  pas cachées dans un menu.
- Hors ligne pour la carte et les horaires théoriques si possible.

## Test de réussite n°1
Saint-Mandrier-sur-Mer -> Station Maritime (Toulon) doit proposer le
bateau-bus direct (~20 min), pas 1h17 en bus 18+U autour de la rade
(comportement actuel d'Organic Maps, capture du 31/12/2026).
Test n°2 : Coudon (La Garde) -> Les Sablettes, 191 + 18, correspondance
Strasbourg, comme Organic Maps le fait déjà bien.
Test n°3 : simuler une alerte bateau annulé, l'app recalcule en bus
et l'explique.

## Étapes raisonnables
1. Prototype web : carte OSM + arrêts/lignes GTFS Mistral + recherche.
2. Itinéraire transport avec horaires théoriques GTFS, bateau inclus.
3. Temps réel : prochains passages, positions véhicules.
4. Alertes perturbations -> recalcul automatique.
5. Décision : app Android native ou fork Organic Maps.
6. Proposition à TPM quand le prototype tient debout.

## Idées Rayane 31/12 — trajets réels et ville vivante
- Avec accord explicite des utilisateurs, collecter leurs trajets réels
  anonymisés pour découvrir les raccourcis que les gens utilisent vraiment.
- Mode « raccourcis du terrain » : passages publics ou tolérés qui réduisent
  fortement un trajet (ex. ouverture dans un grillage, passage entre parkings).
  Règle stricte : ne proposer que des passages légaux ou manifestement publics,
  jamais d'intrusion dans une propriété privée ou un site fermé/dangereux ;
  signaler les grillages cassés à TPM au lieu d'encourager à passer.
  Chaque raccourci validé par plusieurs utilisateurs avant publication.
- Options type Organic Maps à garder, jugées magnifiques par Rayane :
  éviter routes non pavées, ferries, escaliers, sentiers difficiles,
  optimisation d'itinéraire.
- État des magasins en ligne : si TPM obtient les données Google ou ses
  propres données commerçants, afficher ouvert/fermé, horaires.
- Mises à jour ville par messages invisibles (push silencieux) : passage
  fermé, travaux, déviation, sans déranger l'utilisateur ; l'app recalcule.
- Argument TPM : la Métropole fournit les données (transport, travaux,
  fermetures, commerces), l'app les rend utiles aux habitants et touristes.

## Idées Rayane 31/12 — tourisme, culture, commerces
- Visites virtuelles des lieux importants de la rade et de TPM.
- Monuments historiques : informations Wikipédia hors ligne, essentiel
  seulement (résumé court, dates, pourquoi c'est important), pas des articles
  entiers. Téléchargé à l'avance, utilisable sans data.
- Prix de tout ce qui compte : transport, téléphérique, entrées musées,
  bateaux, parkings, quand la donnée officielle existe. Ne jamais inventer.
- Section magasins par catégories : alimentation, vêtements, tech, santé,
  etc. Afficher les plus proches d'abord, avec distance à pied réelle,
  ouvert/fermé si donnée disponible. Pensé pour quelqu'un qui ne connaît
  pas la ville.
- Véhicules en temps réel sur la carte : bus et bateaux qui bougent
  (GTFS-RT VehiclePosition), icônes couleur de ligne, bateaux sur la rade.
  Fonction centrale, pas bonus. Dire le retard éventuel, ne pas promettre
  un GPS parfait. Pour ne pas déranger, les véhicules visibles sont
  activables/désactivables avec un bouton sur la carte, choix de Rayane.

## Idée Rayane 31/12 — billetterie unique
- Si l'app a du succès, section achat de billets où TPM a le pouvoir :
  bus/bateaux Mistral, musées, téléphérique, et à terme train régional,
  tout dans une seule place. Paiement et validation gérés par TPM/les
  opérateurs, l'app est la vitrine unique. Phase ultérieure, après le
  prototype transport + ville, jamais avant la confiance des utilisateurs.

## Idée Rayane 31/12 — horaires de fermeture = passages fermés
- L'app est alimentée par les horaires de fermeture ordinaires des lieux
  (centres commerciaux, campus, parcs, parkings) et les utilise pour savoir
  si un passage est fermé à l'heure du trajet. Un raccourci par AV83 fermé
  ne doit pas être proposé la nuit.
- Contre-exemple vécu le 30/12 : Google Maps force derrière le grillage
  d'AV83 fermé pour aller à Valgora, 3 trajets avec porte fermée, abandon.
  Notre app doit connaître les portes, leurs horaires, et recalculer.

## Idée Rayane 31/12 — passages négociés avec les commerçants
- Si l'app voit que les utilisateurs font un grand détour au lieu d'une
  simple entrée-sortie par le parking d'un magasin, elle le signale à TPM
  pour qu'elle parle aux commerçants : ouvrir un passage piéton dans le
  grillage, plus souple à pied, gagnant-gagnant (clients à pied en plus).
- Même logique pour les grillages coupés proprement par les habitants
  (ex. hôtel F1, entre Work83 et résidences marron-jaunes) : passage du
  terrain signalé, validé, puis proposé en vraie porte officielle.

## Idée Rayane 31/12 — app campus complète, connectée à l'identifiant étudiant
- Intégrable à l'app transport, mais pensée comme indépendante car connectée
  à l'identifiant étudiant UTLN : remplacer l'app existante jugée inutile.
- Demande de salle : l'étudiant demande une salle, notification envoyée à
  plusieurs profs ou au prof choisi ; fini hésiter ou interrompre un cours.
  Quand le prof accepte, accès exclusivement à la classe exacte, pour
  l'étudiant exact, avec sa carte étudiante.
- Réservation des salles de révision.
- Communauté qui manque : pas de Discord ni rien pour communiquer entre
  étudiants. Proposer une révision de groupe pour un cours/matière, les gens
  rejoignent avec heure et endroit précis.
- Places de parking disponibles en temps réel.
- Densité/affluence des dispositifs CROUS : RU, cafétérias, files.
- Puisque les étudiants ont tous internet sur le campus, plein de services
  temps réel possibles. Accord université + CROUS requis, données perso
  minimales, jamais de surveillance des étudiants.

## Idée Rayane 31/12 — vrais trajets dans le campus
- Même dehors, dans le campus, il y a de vrais trajets piétons à connaître.
  Google Maps est nul là : le premier jour, il a fait entrer Rayane dans une
  zone de travaux dans la forêt après une longue montée de pente, sans
  proposer d'autre trajet.
- Notre carte campus : chemins réels, pentes, travaux, fermetures, et
  toujours une alternative proposée. Test à ne jamais rater : ce trajet du
  premier jour de Rayane.

## Contraintes
- Gratuit, données ouvertes uniquement, aucun coût pour l'utilisateur.
- Français simple dans l'interface, mots difficiles expliqués.
- Ne jamais inventer un horaire : théorique ou temps réel, le dire.
- Rayane teste sur Pixel, ses retours terrain battent les fiches.

## Consigne visuelle Rayane — 31/12/2026 13h44, APRÈS réinitialisation quota (~14h31), ne pas exécuter avant

« soit strict avec ASTRA 6.3 tu peux la mettre à moyen ou high pour le rendu visuel, il faut quelque chose qui soit dans le genre de ce temps type apple, Spotify... (Pas les copier mais avoir leurs normes dans le classement et ordre sur seule page pour que UX sera intouchable, personnalisation, icones, boutons, couleurs, ton, etc....) »

Donc, après 14h31 : Astra en raisonnement moyen ou high pour le rendu visuel, consigne stricte, normes modernes type Apple/Spotify sans les copier. Classement et ordre sur une seule page, UX intouchable, personnalisation, icônes, boutons, couleurs, ton. Une seule mission regroupée, captures avant/après sur Pixel, fonctionnalités intactes.
