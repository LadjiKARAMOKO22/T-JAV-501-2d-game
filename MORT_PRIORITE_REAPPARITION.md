# Mort, priorité et réapparition

Ce document décrit la suite de l'étape de combat documentée dans `COMBAT.md`.
Les indications « aucune mort » de ce précédent compte rendu correspondent à son périmètre historique.
La demande jointe s'arrêtait au milieu du point 9 ; les objectifs 1 à 8 ont servi de spécification.
Aucun GDD ou UML séparé n'a été trouvé dans le dépôt.

## Analyse et responsabilités conservées

- `CombatResolver` fournissait déjà un HIT avec auteur et cible, ou une PARRY sans vainqueur.
  Il continue à décider uniquement du résultat logique et ignore maintenant les morts.
- `Knight` stocke les actions, la physique et l'horloge des coups. Il porte désormais aussi
  l'état de mort et les opérations de remise à zéro, communes aux deux joueurs.
- `Match` possédait déjà la priorité et un minuteur unique de réapparition. Ces mécanismes
  sont complétés ; il n'existe pas de deuxième compte à rebours dans le modèle ou l'écran.
- `PlayerId.getGoalDirection()` et `opponent()` fournissent les rôles symétriques existants.
- `GameScreen` conserve les commandes, les sous-pas et les conséquences de parade existantes.
- `MatchOverlay` conserve HUD, pause, objectifs et écran de victoire. Il n'avance plus le
  minuteur, car cette tâche doit maintenant suivre les sous-pas de simulation.
- Les deux couleurs disposent de `_DeathNoMovement.png`. Le renderer les découpe selon ses
  cellules habituelles de 120x80 et son mode NORMAL conserve la dernière image.

Le seul nouveau composant de règles, `MatchGameplay`, relie ces objets : application des kills,
limites de progression et placement des réapparitions. Il reçoit des `Box` et ne dépend pas de LibGDX.

## Du coup au décès

Après la mise à jour commune des deux personnages, le resolver décide comme auparavant.
Une parade suit exactement sa branche existante. Pour HIT, `handleCombat` vérifie les rôles,
la présence de deux joueurs vivants et le numéro de coup déjà traité. Puis `Match.registerKill`
enregistre les statistiques, donne la priorité et démarre le délai ; `Knight.die` efface les actions.

Le mort ne court plus, ne saute plus, ne roule plus, ne s'accroupit plus et n'attaque plus.
Sa vitesse, sa roulade, son attaque et son blocage de parade sont annulés. Le resolver exclut
un échange dès qu'un participant est mort : aucun kill supplémentaire ni parade avec un cadavre.
La numérotation croissante des attaques et la mémoire des impacts du resolver sont conservées.

`deathElapsed` avance dans le modèle avec le temps de simulation, uniquement pendant la mort.
Le renderer utilise directement ce temps : il ne redémarre pas l'animation à chaque dessin et
la pause la suspend. La dernière image reste affichée jusqu'au retour en jeu.

## Priorité et progression

`new Match()` démarre sans priorité. Le HUD utilise une couleur neutre et masque GO.
Les deux corps restent entièrement dans l'écran central jusqu'au premier kill. Un objectif
ne peut pas être gagné pendant cette phase, même avec un appel explicite sans joueur.

Après un kill, `givePriority` désigne le tueur. Seul son bord avant, selon sa direction d'objectif,
est ouvert. Son bord arrière reste fermé. Le joueur non prioritaire reste dans l'écran courant.
`Knight.constrainTo` utilise les bords de la hurtbox réelle, et non la largeur 120 du sprite.
Le contrôle s'applique après le mouvement et après le recul d'une parade : course, saut et roulade
ne permettent donc pas de sortir par un côté fermé.

Quand le prioritaire change d'écran, la caméra suit ce nouvel écran et son bord arrière se ferme.
L'adversaire vivant resté derrière est ramené au bord du nouvel écran pour rester dans la zone
de duel visible. C'est une contrainte d'écran ; aucun solveur de collision entre corps n'est ajouté.
Les morts restent à leur position de décès jusqu'à leur réapparition sur l'écran du vivant.

## Séries de décès et délai

Les compteurs appartiennent à `Match`, indépendamment pour J1 et J2.
Un kill incrémente la série de la victime et remet celle du tueur à zéro.
Réapparaître n'efface pas la série.

`respawnDelayFor(n) = min(3, 1 + (n - 1) × 0,5)` pour n au moins égal à 1.
Les valeurs et les paramètres de placement sont centralisés dans `GameConfig` :

| Décès consécutif | 1 | 2 | 3 | 4 | 5 et suivants |
|---|---|---|---|---|---|
| Délai en secondes | 1 | 1,5 | 2 | 2,5 | 3 |

Le minuteur avance une seule fois par sous-pas, avant l'éventuel nouveau HIT.
Ainsi un kill ne perd pas tout le delta de l'image qui vient de le produire.
Pendant l'attente, les sous-pas restent bornés à 1/120 seconde pour observer l'expiration.
En dehors des attaques, parades et attentes, le pas physique historique reste conservé.

À zéro, `Match` garde l'identité du joueur attendu jusqu'à `completeRespawn`.
Cette confirmation évite de perdre un joueur si aucune position sûre n'est disponible.
Le HUD conserve le compte à rebours existant ; à zéro sans placement, il affiche une attente de place.

## Placement au retour

La carte n'est pas modifiée. `TmxMapLoader` fournit déjà les rectangles en coordonnées monde :
`readTerrainBoxes` transmet les objets `solide` du calque `collisions` et `mort` du calque `zones`.
Aucune seconde inversion de l'axe Y n'est appliquée dans le jeu.

Le point idéal est à 200 pixels dans la direction d'objectif du prioritaire, quel que soit son regard.
Le corps entier conserve une marge de 32 pixels avec chaque bord d'écran.
Le placement est validé avec les conditions suivantes :

- aucune intersection avec le corps du vivant ;
- aucune intersection avec un obstacle solide ou une zone mortelle ;
- support continu sous toute la largeur du corps, au niveau du sol déjà utilisé par `Knight`.

Le point idéal exact est essayé en premier. Sinon, une recherche déterministe au pixel choisit
la place sûre la plus proche du point idéal, d'abord devant, puis ailleurs dans le même écran.
Ce second passage autorise un repli derrière le vivant lorsque le bord ou le terrain rend l'avant
impossible. S'il n'existe aucun candidat sûr, le joueur reste mort à délai zéro et la recherche
est réessayée après le déplacement du vivant. Aucune position dans le vide n'est fabriquée.

`respawn` replace le personnage au sol et vers son adversaire, remet à zéro mort, temps de mort,
attaque, vitesses, saut, roulade, accroupissement et blocage de parade. La génération de vie change,
ce qui réinitialise également le renderer si mort et réapparition se sont produites entre deux dessins.
Les statistiques de Match et les numéros croissants de coups ne sont pas réinitialisés.

Les contrôleurs sont toujours interrogés pendant la mort ; leurs commandes sont rejetées par le modèle.
Ils ne possèdent pas de file d'attente et utilisent `isKeyJustPressed` pour les attaques.
Un appui effectué pendant la mort ne se rejoue donc pas au retour. Les mouvements maintenus peuvent
reprendre lors de la prochaine lecture normale, sans ancienne vitesse résiduelle.

## Fichiers de cette intervention

Créés :

- `core/src/main/java/com/thronerush/rules/MatchGameplay.java`
- `core/src/test/java/com/thronerush/model/KnightLifecycleTest.java`
- `core/src/test/java/com/thronerush/rules/MatchGameplayTest.java`
- `core/src/test/java/com/thronerush/rules/TerrainRespawnTest.java`
- `core/src/test/java/com/thronerush/view/input/DeathInputTest.java`
- Ce compte rendu.

Complétés :

- `GameConfig.java`, `Knight.java`, `CombatResolver.java`, `Match.java`.
- `GameScreen.java`, `MatchOverlay.java`, `KnightRenderer.java`, `Hud.java`.
- `MatchTest.java` : adaptation des attentes à la priorité neutre et à l'acquittement du placement.
- `CombatIntegrationTest.java` : deux scénarios de partie avec conséquences réelles.

Les fichiers de combat encore non suivis par Git depuis l'étape précédente n'ont pas été recréés.
Aucun changement des touches, du GDD de combat, des phases, des ressources graphiques ou de `castle.tmx`.

Méthodes principales ajoutées :

- `Knight.die`, `respawn`, `resetActions`, `constrainTo`, `isDead`, `getDeathElapsed`,
  `getLifeSequence`, `getGroundY`.
- `Match()` neutre, `registerKill`, `respawnDelayFor`, `getConsecutiveDeaths`,
  `isRespawnReady`, `completeRespawn`.
- `MatchGameplay.handleCombat`, `update`, `constrainProgression`, `isWaitingForRespawn`,
  et ses méthodes privées de placement et d'accès au modèle.
- Surcharge de `GameScreen.advanceCombat` avec règles de match et `readTerrainBoxes`.

## Vérifications

Commande exécutée :
`gradlew.bat :core:test :lwjgl3:classes --offline --no-daemon --continue --console=plain`.

54 tests exécutés : 53 réussis, 1 échec. Les 15 nouveaux tests de cette intervention réussissent.
Les deux tests existants adaptés aux nouvelles règles réussissent également.

La couverture inclut les deux sens de kill, les doublons avant et après retour, les séries et leur
plafond, la restitution des actions, la pause par absence de simulation, la progression neutre
et prioritaire, les replis aux bords, les trous, les obstacles, les zones mortelles, l'attente à zéro,
la réapparition unique, les touches maintenues, les parades sans kill et les grands deltas de partie.
La géométrie réelle de `castle.tmx` est testée sur les sept écrans dans les deux directions.
Les PNG de mort des deux couleurs sont décodés et leurs dimensions de cellules vérifiées.

L'unique échec est celui déjà présent avant cette intervention :
`MatchTest.screenCenterOfScreenZeroIsMapCenter` attend 48 pour l'écran -3, alors que le calcul
inchangé renvoie 320. Cette assertion hors périmètre est conservée et signalée.

La compilation séparée de `core` et du lanceur desktop est également vérifiée.
Aucune validation visuelle interactive des animations, du HUD, des menus ou de F1 n'est revendiquée.

## Limites et suite

La validation du placement utilise effectivement les solides et les zones mortelles de la carte.
Les déplacements ordinaires utilisent toujours le sol horizontal et ne résolvent pas les obstacles
ni les trous. Un placement valide n'est donc pas une garantie de collision terrain lors des
déplacements ultérieurs. Les supports à une autre altitude sont volontairement écartés : sans
physique de plateformes, y faire apparaître un joueur serait incohérent avec son mouvement suivant.

Le contrôle d'écran peut réduire le recul de parade à proximité d'un bord fermé, comme le bornage
de carte le faisait déjà. Les rectangles d'attaque restent les approximations existantes.
Le renderer conserve aussi son ancien oubli de libération des textures saut/chute, hors périmètre.

La suite utile est une vérification manuelle complète, puis un solveur commun de terrain pour
les déplacements, les reculs et les zones de mort. Aucun nouveau système physique n'est ajouté ici.
