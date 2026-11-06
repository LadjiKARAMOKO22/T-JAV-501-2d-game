# Attaques du joueur 1 — fonctionnement et vérification

## Commandes et timings

| Entrée | Coup | Planche | Préparation | Activité | Retour | Total |
|---|---|---|---|---|---|---|
| R | HIGH | `_Attack2NoMovement.png` | 2 images | 2 images | 2 images | 0,50 s |
| F | MID | `_AttackNoMovement.png` | 1 image | 2 images | 1 image | 1/3 s |
| S + F | LOW | `_CrouchAttack.png` | 1 image | 2 images | 1 image | 1/3 s |

Une image dure `1f / 12f` seconde. Les trois planches ont été inspectées : respectivement 720 × 80, 480 × 80 et 480 × 80, soit 6, 4 et 4 cellules de 120 × 80.

Les attaques sont au sol. Une demande en plein saut ou pendant une roulade est ignorée. R prime si R et F sont nouvellement pressées ensemble. Pendant un coup, aucune nouvelle action n'est mise en attente. Un maintien de F ou R ne relance pas le coup après sa fin : il faut relâcher puis appuyer de nouveau.

## Fichiers créés

- `core/src/main/java/com/thronerush/model/AttackHeight.java` : hauteurs, nombres d'images et timings centralisés.
- `core/src/main/java/com/thronerush/model/AttackPhase.java` : phases du modèle, dont NONE hors attaque.
- `core/src/main/java/com/thronerush/input/command/AttackCommand.java` : intention d'attaque conforme au pattern Command.
- `core/src/test/java/com/thronerush/model/KnightAttackTest.java` : quatre tests du modèle et de la commande.
- `core/src/test/java/com/thronerush/view/input/KeyControllerAttackTest.java` : test de lecture des entrées.
- Ce document pédagogique.

## Fichiers existants modifiés

- `Knight.java` : état d'attaque, temps écoulé, phases et verrouillage temporaire des actions.
- `KeyController.java` : F, R et S+F, sans changement de signature ni des touches existantes.
- `KnightRenderer.java` : chargement, sélection, synchronisation et libération des animations d'attaque.

Ni `GameScreen`, ni les contrôles de déplacement/saut/roulade/pause, ni la configuration Gradle n'ont été modifiés. Aucun joueur supplémentaire, dégât, hitbox, système de mort ou mécanisme de priorité n'a été ajouté.

## Lecture pédagogique du chemin d'exécution

### 1. `AttackHeight` définit les règles temporelles

Chaque valeur de l'énumération reçoit trois entiers : les images de préparation, d'activité et de retour. Ces valeurs appartiennent au modèle : elles ne décrivent pas une texture LibGDX.

`FRAME_DURATION` définit la durée commune d'une image. `getFrameCount()` additionne les trois phases. `getDuration()` multiplie le total par la durée d'une image. Ainsi, modifier le rythme reste possible depuis ce seul fichier.

`phaseAt(elapsed)` compare le temps écoulé aux frontières cumulées. Avant la première frontière, le coup se prépare ; avant la deuxième, il est actif ; avant la fin totale, il revient au repos. Une frontière appartient à la phase suivante. NONE indique que la durée est écoulée. Le mot ACTIVE ne provoque aucun dégât dans cette étape du projet.

### 2. `KeyController.poll()` choisit une intention

Le contrôleur lit d'abord la touche d'accroupissement dans `crouchDown`. Cela permet de reconnaître S+F dès la même image, sans dépendre de la posture enregistrée à l'image précédente.

Il vérifie ensuite `isKeyJustPressed(R)`, puis F avec `else if`. Ce choix produit au maximum une intention d'attaque par image et donne la priorité à R. Pour F, l'expression conditionnelle choisit LOW si S est maintenue, MID sinon.

Le contrôleur ajoute le coup avant les commandes existantes. Quand `GameScreen` exécute la liste, le modèle est donc déjà verrouillé avant les demandes éventuelles de saut, roulade, course et accroupissement. Les touches existantes et leur logique restent identiques hors attaque.

`isKeyJustPressed` se distingue de `isKeyPressed` : il n'est vrai qu'au nouvel appui. Garder la touche enfoncée ne crée donc pas une succession de coups.

### 3. `AttackCommand` conserve le découplage

Son constructeur mémorise la hauteur demandée et refuse une valeur nulle. `execute(knight)` appelle seulement `knight.attack(height)`.

La commande ne choisit pas d'image et ne lit pas le clavier. Elle transporte une intention, tandis que Knight décide si elle est autorisée. Une autre implémentation de Controller pourrait donc produire la même commande sans changer le modèle.

### 4. `Knight.attack()` ouvre un état temporaire

Le modèle refuse une hauteur nulle, une attaque déjà en cours, une roulade, une position en l'air et un saut qui vient de démarrer. Le contrôle `isRising()` couvre notamment le moment où la vitesse de saut est positive alors que la position verticale n'a pas encore été mise à jour.

Si le coup est accepté, `attackHeight` est renseigné et `attackElapsed` revient à zéro. La vitesse horizontale est annulée pour qu'une ancienne commande de course ne redémarre pas toute seule. LOW place le chevalier accroupi ; HIGH et MID le placent debout.

`isAttacking()` vérifie si une hauteur est enregistrée. Les accesseurs exposent la hauteur, le temps et la phase pour le rendu et les tests, sans dépendance à LibGDX.

### 5. Les actions protègent l'attaque

`move()` conserve sa validation de direction, puis ignore les mouvements tant qu'un coup est en cours. Cela empêche aussi de retourner le personnage pendant le coup.

`jump()` et `roll()` ajoutent la même restriction à leurs conditions existantes. `crouch()` ne change plus la posture pendant le coup. Aucun de ces appels ne met d'action en attente.

### 6. `Knight.update(delta)` fait avancer le temps

Si une attaque est active, son temps augmente de delta, avec un plafond égal à la durée totale. Lorsque cette durée est atteinte, la hauteur revient à null et le temps à zéro.

Le `return` empêche la physique et la course de s'exécuter pendant cette mise à jour. Les attaques étant réservées au sol, cela ne suspend pas un saut existant. Même avec un delta dépassant la durée du coup, aucune ancienne action n'est rejouée à sa fin.

À l'image suivante, le contrôleur relit les touches maintenues. Le chevalier peut alors recourir, se redresser ou rester accroupi selon les entrées. Un nouveau saut ou une roulade nécessite un nouvel appui, comme auparavant.

### 7. `KnightRenderer` suit le modèle

Deux EnumMap associent chaque hauteur à sa texture et à son animation. Le renderer possède ces textures et les libère dans `dispose()`.

`loadAttack()` charge la planche du dossier de couleur existant, vérifie les dimensions et réutilise `TextureRegion.split(..., 120, 80)[0]`. La vérification empêche une planche incompatible d'être animée silencieusement. Les animations utilisent `PlayMode.NORMAL`, donc un seul passage.

Dans `draw()`, l'attaque est prioritaire. Hors attaque, l'ordre des animations existantes reste conservé : roulade, montée, descente, accroupissement, course, repos.

Pendant un coup, `stateTime` prend directement `knight.getAttackElapsed()` au lieu d'ajouter delta. Le modèle et l'animation utilisent ainsi la même horloge. Le retournement horizontal reste celui du code existant.

`GameScreen` ne met pas le modèle à jour pendant la pause : le temps du coup reste donc figé et le renderer conserve l'image correspondante. À la fin, l'animation normale est à nouveau sélectionnée.

## Résultats des vérifications

- Inspection des dimensions réelles des trois planches : conforme.
- `git diff --check` : aucune erreur d'espacement.
- Suite complète `core:test` : 21 tests exécutés, 20 réussis, 1 échec.
- L'échec se trouve dans le test existant `MatchTest.screenCenterOfScreenZeroIsMapCenter`, qui attend 48 au lieu du centre horizontal calculé 320 pour l'écran −3. Ce fichier n'a pas été modifié ; ce problème est hors périmètre.
- Exécution ciblée des tests `KnightAttackTest`, `KeyControllerAttackTest`, `JumpCommandTest` et `MoveCommandTest`, puis `lwjgl3:classes` : réussie, soit 13 tests et compilation des modules.
- Aucune dépendance ajoutée ni changement de configuration Java/Gradle. Le JDK existant et son cache ont été sélectionnés seulement pour les commandes de vérification.
- Le comportement visuel des nouvelles attaques n'a pas été vérifié par une session interactive du jeu. Les timings, dimensions, règles du modèle et commandes sont vérifiés par lecture et tests.

Commande de vérification ciblée :

```powershell
.\gradlew.bat core:test --tests '*KnightAttackTest' --tests '*KeyControllerAttackTest' --tests '*JumpCommandTest' --tests '*MoveCommandTest' lwjgl3:classes --offline
```

## Limites et problèmes préexistants laissés intacts

- Pas de combat effectif : aucun adversaire, dégât, hitbox, parade ou mort.
- Pas d'attaque aérienne ; les demandes dans les airs sont ignorées.
- L'écran d'aide des contrôles n'a pas été enrichi dans ce périmètre.
- Le renderer existant ne libère pas les textures de saut et de chute. Cette fuite préexistante n'a pas été corrigée ; les trois nouvelles textures d'attaque sont bien libérées.
- Le test de centre de caméra mentionné ci-dessus reste en échec.
