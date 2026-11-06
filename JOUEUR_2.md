# Intégration du deuxième joueur

## Ce qui a été ajouté

Deux chevaliers utilisent maintenant les mêmes classes Knight, KeyController, commandes, KnightRenderer et KnightBoxes. Aucun gameplay propre à J2 n'a été créé.

La carte fournit les deux points d'apparition : spawn_p1 à x=2080 et spawn_p2 à x=2400. Leur y brut de 320 est converti par le chargement TMX dans le repère LibGDX. GameScreen lit les deux positions chargées sans fixer leurs abscisses dans le code. Le niveau de sol existant de 48 est conservé.

J1 regarde à droite avec colour1. J2 regarde à gauche avec colour2. Les deux apparaissent sur l'écran central et utilisent la même caméra et les mêmes calques de carte.

## Contrôles effectifs

| Action | J1, convention AZERTY existante | J2 |
|---|---|---|
| Gauche / droite | Q / D, constantes A / D | Flèches gauche / droite |
| Saut | Z, constante W | Flèche haut |
| Accroupissement | S | Flèche bas |
| Attaque moyenne | F | Espace |
| Attaque haute | R | P |
| Attaque basse | S + F | Flèche bas + Espace |
| Roulade | **J, touche actuelle conservée** | L |
| Pause commune | Échap | Échap |
| Zones debug des deux joueurs | F1 | F1 |

La mission mentionnait G pour la roulade de J1, mais demandait de conserver les touches déjà fonctionnelles. Le code actuel utilise J : cette touche n'a donc pas été changée. M ne déclenche aucune attaque de J2. La correspondance physique AZERTY reste celle du projet et n'a pas été vérifiée interactivement sur le clavier.

## Fichiers modifiés pendant cette intervention

- `core/src/main/java/com/thronerush/model/Knight.java` : nouveau constructeur avec orientation initiale ; constructeur existant conservé.
- `core/src/main/java/com/thronerush/view/input/KeyController.java` : touches d'attaque configurables par instance ; constructeur existant conservé.
- `core/src/main/java/com/thronerush/view/screen/GameScreen.java` : création, commandes, mise à jour, rendu, debug et libération de J2.
- `core/src/main/java/com/thronerush/view/screen/MatchOverlay.java` : commentaires mis à jour pour refléter la présence de J2 ; règles inchangées.

Fichiers créés :

- `core/src/test/java/com/thronerush/view/input/TwoPlayerControllerTest.java` : tests des deux configurations et de l'indépendance des états.
- Ce document.

Les modifications des interventions antérieures sur les attaques et hitboxes sont conservées dans le dossier de travail. Il n'y a pas eu de refonte du modèle, de nouveau moteur de combat ou de modification des assets.

## Explication pédagogique

### Une classe, deux instances

Une classe décrit les données et opérations d'un chevalier. Chaque `new Knight(...)` crée un objet distinct : les champs de position, de vitesse, d'orientation, de posture et de temps d'attaque appartiennent à cet objet. Modifier J2 ne modifie donc pas J1.

Les dimensions de collision communes restent centralisées dans KnightBoxes. Elles sont immuables. Chaque calcul les transforme avec la position et l'orientation du chevalier reçu : il n'est pas nécessaire de créer des hitboxes spécifiques à J2.

### Orientation de départ

Le constructeur historique `Knight(x, y, groundY)` délègue au nouveau constructeur avec `facingRight=true`. Tous les appels existants gardent donc le même comportement. Le nouveau constructeur accepte un booléen supplémentaire, utilisé avec false pour J2. Cela évite de simuler un déplacement uniquement pour retourner le personnage au démarrage.

### Deux configurations de clavier

Le constructeur historique de KeyController reçoit toujours les cinq touches de mouvement. Il délègue au constructeur à sept paramètres en ajoutant F et R comme attaques par défaut : les appels et tests existants restent compatibles.

Le nouveau constructeur mémorise aussi les touches moyenne et haute. J2 reçoit Espace et P. La logique de `poll()` reste commune : la touche haute est prioritaire si deux coups arrivent ensemble, et la touche d'accroupissement décide si l'attaque moyenne devient LOW. Les coups utilisent toujours `isKeyJustPressed`, donc ils ne se répètent pas par maintien.

Chaque contrôleur lit uniquement ses propres constantes. Ces lectures ne consomment pas les événements clavier. Les deux contrôleurs peuvent donc produire des listes de commandes durant la même image.

### Orchestration dans GameScreen

GameScreen crée trois références supplémentaires : chevalier, contrôleur et renderer de J2. Le point `spawn_p2` est lu dans la même carte que `spawn_p1`.

`readInput()` appelle `applyCommands(controller, knight)` pour chaque paire. Cette petite méthode commune exécute une liste seulement sur le personnage associé : aucune condition sur l'état de J1 ne bloque les commandes de J2.

Les deux `update(delta)` sont placés dans le même bloc `!overlay.isPaused()`. La pause ou la fin du match suspend donc la simulation des deux joueurs ensemble. L'overlay reçoit désormais les deux instances au lieu de J1 et null.

Les deux personnages sont dessinés entre les mêmes calques arrière et avant. Chaque renderer possède ses animations, sa couleur, son `stateTime` et sa référence d'animation courante. Les coups utilisent le temps d'attaque de leur propre Knight. En pause, les deux appels de rendu reçoivent delta=0.

### Debug et ressources

`drawDebugBoxes()` ouvre une seule fois le ShapeRenderer partagé, puis appelle `drawKnightBoxes(shapes, knight)` pour chaque instance. Le même code affiche ainsi les deux hurtboxes bleues et les hitboxes rouges actives avec la caméra du monde.

GameScreen appelle `dispose()` sur les deux renderers en quittant la partie, puis efface les références des deux personnages et contrôleurs. Aucun nouveau renderer de formes ni nouvelle ressource commune n'est créé.

Limite préexistante : KnightRenderer ne libère pas encore ses textures jumpSheet et fallSheet dans son dispose. Cette fuite déjà signalée n'a pas été corrigée dans cette intervention ; elle concerne désormais les deux renderers. Les autres textures suivent leur libération existante.

## Match, caméra et limites préservées

La priorité initiale reste **J1** dans MatchOverlay. La caméra suit donc toujours l'écran de J1 et la victoire conserve ses règles actuelles. Si J2 s'éloigne de cet écran, il peut sortir de la vue : aucun suivi commun ou changement de caméra n'a été ajouté.

La priorité neutre, son acquisition après élimination et le blocage de progression seront traités ultérieurement. Les deux joueurs peuvent actuellement se traverser ; les boîtes existent, mais aucun coup ni dommage entre joueurs n'est résolu.

## Vérifications

- Les deux points d'apparition sont présents dans castle.tmx et placés dans l'écran central.
- Les neuf planches chargées par KnightRenderer existent pour colour2 et ont exactement les mêmes dimensions que colour1 : repos, course, accroupissement, roulade, saut, transition de chute et les trois attaques.
- Les nouveaux tests vérifient l'orientation initiale, les attaques de J2 sans réaction de J1, le maintien des touches sans répétition, l'absence de rôle de M, les touches haut/bas/L, les mouvements et attaques simultanés, le verrouillage des coups, les minuteurs indépendants et les hitboxes en miroir.
- Suite complète exécutée : 29 tests, 28 réussis et un échec préexistant dans MatchTest.screenCenterOfScreenZeroIsMapCenter, qui attend 48 au lieu de 320.
- Vérification ciblée : 21 tests réussis (géométrie, course, saut, attaques et les deux configurations clavier). Compilation `lwjgl3:classes` réussie. `git diff --check` ne signale aucune erreur d'espacement.

Les couleurs et dimensions ont été vérifiées par les fichiers et le code. La session interactive à deux joueurs, le rendu F1, le redimensionnement et les menus n'ont pas été validés visuellement pendant cette intervention. Les capacités matérielles de touches simultanées du clavier ne sont pas couvertes par les tests logiciels.

## Lancement

```powershell
.\gradlew.bat lwjgl3:run
```

Choisir Jouer, puis utiliser les touches du tableau. F1 affiche les zones des deux joueurs et Échap met la partie en pause.

Les prochaines étapes concernent la validation interactive, puis le combat entre les deux instances et le système de priorité, dans des interventions distinctes.
