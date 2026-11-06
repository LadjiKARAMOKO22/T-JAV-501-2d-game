# Hurtboxes, hitboxes et debug F1

## Périmètre de cette intervention

Ajout des zones géométriques du joueur 1 et de leur observation avec F1. Aucun adversaire, cible temporaire, objet de carte, dégât, mort ou CombatResolver n'a été ajouté. Les règles de déplacement et d'attaque existantes sont conservées.

Le code actuel et les documents techniques locaux ont servi de référence. Aucun GDD ni diagramme UML n'a été trouvé dans le dépôt. Les dimensions du corps sont celles demandées dans la mission ; les mesures des lames sont des approximations issues de l'inspection des sprites, pas des valeurs prétendument extraites d'un GDD.

## Fichiers créés

- `core/src/main/java/com/thronerush/model/Box.java` : rectangle immuable et calcul d'intersection en Java pur.
- `core/src/main/java/com/thronerush/model/KnightBoxes.java` : données géométriques centralisées et transformation des zones en coordonnées du monde.
- `core/src/test/java/com/thronerush/model/BoxTest.java` : deux tests de géométrie.
- `core/src/test/java/com/thronerush/model/KnightBoxesTest.java` : quatre tests des zones et de leur synchronisation.
- Ce document.

## Fichiers existants modifiés pour cette mission

- `Knight.java` : ajout de `getHurtbox()` et `getAttackHitbox()`, sans modification des mouvements ou des timings.
- `GameScreen.java` : bascule F1 et dessin des rectangles après le décor avant, avant le HUD.

Les modifications de `KeyController`, `KnightRenderer` et les types Attack déjà présents dans le dossier de travail proviennent de l'intervention précédente sur les attaques. Ils n'ont pas été modifiés dans cette intervention.

## Comprendre les coordonnées

Le renderer dessine une cellule de 120 × 80 à partir de `knight.x - 60` et `knight.y`. Le point du modèle correspond donc à l'axe horizontal de retournement et au bas de la cellule, pas au centre vertical du sprite.

Les zones locales utilisent ce même point : X positif vers la droite, Y positif vers le haut. Il n'y a aucune conversion Tiled supplémentaire à faire : la position du modèle a déjà été chargée dans le repère du jeu.

Le corps reste centré sur cet axe comme approximation initiale ; le dessin du chevalier peut être légèrement décentré et changer de silhouette pendant l'animation. Les rectangles du corps ne sont donc pas des contours pixel parfaits.

## Dimensions retenues

### Corps

| État | X local | Y local | Largeur | Hauteur |
|---|---:|---:|---:|---:|
| Debout, y compris saut | −10 | 0 | 20 | 36 |
| Accroupi | −10 | 0 | 20 | 22 |
| Roulade | −10 | 0 | 20 | 22 |

Pendant LOW, la posture accroupie du modèle donne également la petite hurtbox. Les méthodes lisent la position courante à chaque appel : mouvement, roulade et saut sont automatiquement suivis.

### Lames — indices d'images commençant à zéro

| Coup | Image active | X local | Y local | Largeur | Hauteur | Extrémité avant |
|---|---:|---:|---:|---:|---:|---:|
| HIGH | 2 | 0 | 2 | 43 | 38 | 43 |
| HIGH | 3 | 0 | 5 | 27 | 11 | 27 |
| MID | 1 | 0 | 0 | 44 | 42 | 44 |
| MID | 2 | 1 | 0 | 44 | 35 | 45 |
| LOW | 1 | 0 | 2 | 39 | 22 | 39 |
| LOW | 2 | 0 | 5 | 12 | 5 | 12 |

Ces rectangles englobent approximativement la partie avant du balayage visible, incluant la traînée claire de l'épée. Ils contiennent nécessairement de l'espace vide autour des arcs. HIGH et MID ont des balayages assez larges : leur nom ne signifie pas qu'ils sont déjà limités à une bande de hauteur exclusive.

La deuxième image active LOW possède peu de lame devant l'axe, d'où la petite boîte retenue. L'essentiel de la traînée passe derrière cet axe et n'est pas traité comme une attaque arrière.

La portée indicative de 53 pixels mentionnée dans la mission pour MID n'est pas imposée artificiellement : sur ces cellules, la partie claire avant atteint environ 44–45 pixels depuis l'axe de retournement. Une autre définition du centre du corps peut changer cette mesure. Toutes les valeurs sont regroupées dans `KnightBoxes` pour permettre leur ajustement de gameplay.

## Fonctionnement des nouvelles classes

### Box

Le `record` contient X, Y, largeur et hauteur et fournit les accesseurs automatiquement. Il est immuable : un appelant ne peut pas déplacer les zones du modèle par accident. Le constructeur refuse les dimensions négatives et les nombres non finis ; les dimensions nulles représentent une boîte vide.

`overlaps(other)` exige une intersection de largeur et de hauteur strictement positives. Une boîte vide, deux rectangles séparés, un contact par bord et un contact par coin donnent false. Les coordonnées négatives sont traitées normalement, sans cas spécial.

`at(anchorX, anchorY, facingRight)` transforme une boîte locale en boîte monde. À droite, son bord gauche vaut `anchorX + localX`. À gauche, il vaut `anchorX - localX - width`. Soustraire la largeur est essentiel : on réfléchit un intervalle entier, pas seulement son origine. Y est simplement additionné dans les deux orientations.

### KnightBoxes

Les constantes privées regroupent toutes les dimensions. Elles ne chargent aucune texture et ne dépendent pas de LibGDX.

`hurtbox(knight)` choisit la petite hauteur si le modèle est accroupi ou roule, sinon la hauteur debout, puis transforme le rectangle selon la position et l'orientation actuelles.

`attackHitbox(knight)` retourne null tant que `getAttackPhase()` n'est pas ACTIVE. Ce garde-fou réutilise les phases existantes : aucune seconde horloge n'est créée. Pendant l'activité, l'indice est la partie entière de `attackElapsed / AttackHeight.FRAME_DURATION`, comme pour l'animation. Le choix de rectangle dépend de la hauteur et de l'image active.

### Knight

`getHurtbox()` et `getAttackHitbox()` délèguent ces calculs à KnightBoxes. Ces lectures n'avancent aucun minuteur, ne déplacent pas le personnage et n'appliquent aucun résultat de combat. Elles pourront être appelées par un futur résolveur aussi bien que par le debug.

## Affichage debug

Le booléen `debugBoxes` est false par défaut. `isKeyJustPressed(F1)` le bascule une seule fois par appui, indépendamment de la pause. Il ne modifie aucune commande de gameplay.

`drawDebugBoxes()` réutilise le ShapeRenderer possédé par ThroneRushGame et lui donne `camera.combined`, exactement la projection des sprites. Le viewport monde est encore actif, y compris après un changement d'écran de l'arène. Le HUD applique son propre repère seulement après ce dessin.

La hurtbox est bleue ; la boîte de lame est rouge seulement si le modèle en fournit une. Le dessin se fait après le décor avant pour rester visible. Les SpriteBatch sont fermés avant le `begin()` du ShapeRenderer, puis celui-ci est fermé avant le HUD.

`drawBoxOutline()` dessine quatre bandes pleines de 1 pixel monde à l'intérieur du rectangle, soit environ 2 pixels à la résolution initiale. Ce choix évite de dépendre de la largeur des lignes OpenGL. Aucune nouvelle ressource graphique n'est créée ou à libérer.

En pause, les positions et le temps d'attaque sont figés par le code existant : les zones restent donc figées avec les sprites. Le debug peut toujours être activé ou désactivé.

## Vérifications exécutées

- Inspection visuelle des planches source, notamment des deux images actives de chaque attaque.
- Création et inspection d'une planche de contrôle avec les rectangles superposés aux sprites dans les deux orientations : `../hitboxes_sprite_review.png`.
- Tests des dimensions debout, accroupi et en roulade ; suivi de la position, du saut et de l'orientation.
- Tests d'absence de hitbox au repos, en préparation, au retour et après la fin du coup.
- Tests juste avant, exactement à et juste après les frontières des phases pour les trois hauteurs.
- Tests de variation entre images actives et de miroir horizontal.
- Tests d'intersection stricte, de coordonnées négatives, de boîtes vides et de transformations immuables.
- Suite complète : 27 tests exécutés, 26 réussis. Le test préexistant `MatchTest.screenCenterOfScreenZeroIsMapCenter` attend toujours 48 au lieu de 320 ; il est laissé intact, hors périmètre.
- Vérification ciblée : 19 tests réussis, comprenant les six nouveaux tests et les tests de course, saut, attaques et clavier.
- Compilation `lwjgl3:classes` réussie.
- `git diff --check` sans erreur d'espacement.

Le basculement F1 et l'alignement pendant une session interactive du jeu n'ont pas été validés visuellement. L'inspection statique des superpositions ne remplace pas cette validation dans la fenêtre, notamment lors du redimensionnement et du changement d'écran.

## Lancer et observer

Depuis la racine du dépôt :

```powershell
.\gradlew.bat lwjgl3:run
```

Choisir Jouer, appuyer sur F1, puis tester déplacement, saut, accroupissement, roulade et les trois attaques F, R et S+F dans les deux directions. F1 masque à nouveau les rectangles. Échap permet notamment de figer une attaque en cours pour observer ses zones.

Commande de vérification ciblée :

```powershell
.\gradlew.bat core:test --tests '*BoxTest' --tests '*KnightBoxesTest' --tests '*KnightAttackTest' --tests '*KeyControllerAttackTest' --tests '*JumpCommandTest' --tests '*MoveCommandTest' lwjgl3:classes --offline
```

## Limites avant le joueur 2

Les zones sont disponibles mais aucun résultat de combat n'est calculé. Il restera à intégrer un vrai second personnage, le résolveur des interactions, les règles de dégâts/parades/mort et, si nécessaire, une protection contre plusieurs impacts pendant le même coup. Les AABB initiales devront être ajustées selon les observations et les règles de combat définitives.

La géométrie décrit l'état instantané ; elle ne réalise pas de collision continue entre deux mises à jour. Les attaques aériennes restent interdites par la logique existante.
