# Résolution du combat — Throne Rush

## Périmètre et analyse

Le modèle fournit déjà `AttackHeight`, `AttackPhase`, `KnightBoxes` et `Box.overlaps`.
Le renderer utilise `Knight.getAttackElapsed()` : cette horloge reste la seule source des phases
et des images d'attaque. Les commandes restent celles du pattern Command et les deux contrôleurs
gardent leurs touches. Le debug F1 reste désactivé au démarrage et utilise les mêmes boîtes.

Aucun GDD ni UML séparé n'a été trouvé dans le dépôt. La matrice et les valeurs de parade
proviennent de la demande d'implémentation. Le rapport technique local est antérieur au second
joueur et aux hitboxes ; le code actuel a donc servi de référence pour l'intégration.

## Fichiers

Créés :

- `core/src/main/java/com/thronerush/rules/CombatResolver.java`
- `core/src/main/java/com/thronerush/rules/CombatResult.java`
- `core/src/test/java/com/thronerush/rules/CombatResolverTest.java`
- `core/src/test/java/com/thronerush/view/screen/CombatIntegrationTest.java`
- `COMBAT.md`

Modifiés :

- `Knight.java` : numéro de coup, état de blocage, refus des commandes pendant une parade,
  application du recul et annulation du coup paré.
- `GameScreen.java` : création de l'arbitre, lecture de la largeur réelle de carte,
  coordination des sous-pas et application des décisions.

Aucune modification de carte, menus, HUD, contrôleurs, timings ou ressources graphiques.

## Comprendre le fonctionnement

1. **Détecter une attaque.** `getAttackHitbox()` ne fournit un rectangle que pendant ACTIVE.
   Préparation, retour et repos restent donc inoffensifs. Le resolver ignore aussi un numéro
   de coup déjà consommé. L'orientation réelle est déjà appliquée par `Box.at`.

2. **Comparer les zones.** La lame de chacun est comparée au corps adverse par `Box.overlaps`.
   Une intersection doit avoir une largeur et une hauteur strictement positives : toucher
   seulement un bord ne suffit pas. Aucun calcul de proximité supplémentaire n'est utilisé.

3. **Appliquer la matrice.** Après la géométrie, `canHit` examine la posture du défenseur.
   Debout/course : les trois coups passent. Accroupi : MID et LOW passent. En saut : HIGH et
   MID passent. En roulade : seul LOW passe. La roulade et le saut priment sur un éventuel
   indicateur d'accroupissement résiduel.

4. **Reconnaître l'esquive.** Un chevauchement corporel interdit par cette matrice produit
   EVADED, sauf si l'autre direction donne un coup valide ou si une parade s'impose.
   Sans chevauchement, le résultat est NONE, y compris pour un saut assez haut.
   Une esquive n'épuise pas le coup : se relever pendant son activité peut exposer le corps.

5. **Déterminer une parade.** Deux lames actives de même hauteur doivent se chevaucher.
   Elles peuvent donc parer sans que les corps soient à portée. À des hauteurs différentes,
   les deux contacts corporels doivent être valides dans le même sous-pas.

6. **Résoudre simultanément.** `resolve` calcule les deux contacts et les deux autorisations
   avant de consommer quoi que ce soit. Deux coups valides donnent PARRY ; un seul donne HIT.
   Si une attaque touche pendant la préparation adverse, elle gagne cet échange. Ni le modèle
   ni les positions ne sont modifiés avant que cette décision soit complète.

7. **Éviter les répétitions.** Chaque attaque acceptée incrémente `attackSequence`. Le resolver
   mémorise les numéros résolus par identité de chevalier. HIT et PARRY consomment les coups
   déjà engagés des deux participants : le perdant ne produit pas un coup tardif du même échange.
   Cette règle est nécessaire tant que la mort n'est pas appliquée. Un nouveau coup a un nouveau
   numéro et peut toucher normalement. Après HIT, les animations finissent sans être interrompues.

8. **Appliquer la parade.** `applyParry` annule le coup et l'ancienne vitesse horizontale,
   adopte le repos debout et bloque les commandes pendant 0,3 seconde. La gravité reste active.
   Chaque personnage recule de 24 pixels en s'éloignant de l'autre. Si les centres coïncident,
   chacun recule à l'opposé de son propre regard. Le corps reste entre les limites de carte :
   le recul peut donc être inférieur à 24 pixels contre un bord. Une tolérance d'une microseconde
   élimine les résidus d'arrondi du minuteur, sans ajouter une image de blocage.

9. **Intégrer dans GameScreen.** Les commandes sont toujours lues une fois par image, hors pause.
   `advanceCombat` met à jour les deux chevaliers, demande une décision, puis applique une parade
   et transmet les événements HIT/PARRY à la console. Les contacts absents ou esquivés ne sont
   pas journalisés à chaque image. Le match et le rendu conservent leur coordination existante.
   
10. **Préparer la suite.** `CombatResult` conserve le type, l'auteur et la cible d'un coup,
    ainsi que les deux hauteurs. Le destinataire d'un HIT pourra ultérieurement déclencher la mort
    et les règles de priorité ; aucune de ces conséquences n'est appliquée ici. Une future
    posture de glissade pourra ajouter sa règle dans `canHit`.

## Synchronisation et grands deltas

Pendant une attaque ou un blocage, `advanceCombat` découpe le delta en pas d'au plus 1/120 seconde.
Une image d'attaque dure 1/12 seconde : il y a ainsi plusieurs évaluations dans chaque fenêtre
active, même quand le delta dépasse la durée totale d'un coup. Chaque sous-pas utilise les mêmes
horloges et boîtes que le renderer ; il ne reconstruit pas une période d'activité distincte.

Les deux joueurs avancent avec le même pas avant l'arbitrage. La simultanéité signifie le même
sous-pas de simulation. Hors attaque et blocage, le pas de physique historique est conservé.
Cette méthode est une détection discrète, pas une collision continue le long des trajectoires.
La pause ne fait aucun appel à cette simulation et un delta nul n'avance aucun état.

## Vérification exécutée

Commande : `gradlew.bat :core:test :lwjgl3:classes --offline --no-daemon --continue --console=plain`.
Utilisation du JDK 21 local pour Gradle ; compatibilité Java 17 du projet inchangée.

- 39 tests exécutés : 38 réussis, 1 échec.
- Les 10 nouveaux tests réussissent (6 métier et 4 d'intégration).
- Compilation séparée réussie : `gradlew.bat :core:classes :lwjgl3:classes --offline --no-daemon --console=plain`.
- Ils couvrent les 12 cases de la matrice dans les deux sens, la géométrie réelle,
  les phases, la mauvaise orientation, la distance, le saut hors portée, la consommation
  unique, les nouvelles attaques, les lames seules, les hauteurs différentes,
  la symétrie, le recul, le blocage, les limites de carte et les grands deltas.
- Les tests existants de commandes, contrôleurs J1/J2, phases, boîtes et mouvements réussissent.
- L'échec est `MatchTest.screenCenterOfScreenZeroIsMapCenter` : le test attend 48 pour
  `Match.screenCenterX(-3)`, tandis que le calcul existant donne 320. Le test, `Match`
  et `GameConfig` sont inchangés. Ce problème hors combat n'a pas été corrigé.
- Le delta nul est testé pour la suspension de la simulation ; les menus, F1 et le rendu
  des animations n'ont pas été vérifiés visuellement dans une session de jeu.

## Limites et prochaines étapes

La physique actuelle connaît un sol horizontal mais ne résout pas les collisions avec des murs.
Le recul est borné à la carte ; l'absence de traversée d'obstacles ne peut pas être garantie.
Il faudra raccorder ce déplacement au futur solveur d'obstacles plutôt que dupliquer la physique.
Les rectangles de lame restent les approximations existantes documentées dans `HITBOXES_DEBUG.md`.

Le renderer existant ne libère pas `jumpSheet` et `fallSheet` dans `dispose` ; ce point hors combat
reste inchangé. Les grands pas hors combat gardent également les limites de la physique d'Euler
existante. Une vérification manuelle des animations et des menus reste à effectuer.

Les prochaines interventions pourront consommer les HIT pour la mort, la réapparition et la
priorité, puis ajouter les collisions avec les obstacles. Aucun de ces mécanismes n'est ajouté ici.

## Méthodes ajoutées

- `Knight.getAttackSequence()`, `Knight.isParryBlocked()`, `Knight.applyParry(...)`.
- `CombatResolver.resolve(...)`, `availableHitbox(...)`, `consume(...)`, `canHit(...)`.
- `GameScreen.advanceCombat(...)` (visibilité de package pour le test d'intégration sans OpenGL).
- Accesseurs du record `CombatResult` et méthodes des deux classes de tests.
