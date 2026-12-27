# Organisation des chambres pour un voyage de groupe

Projet de *Programmation avancée et application* — Licence 3 Informatique, Université Paris Cité (2026-2027)

**Auteurs :** Issam Belkada et Walid Ahmed Khodja

**Réalisé :** partie 1 (saisie manuelle), partie 2 (lecture d'un fichier, résolution automatique, sauvegarde), et deux bonus (tests unitaires JUnit 5, interface graphique JavaFX).

## Sommaire

1. Informations demandées par le sujet (classe principale, algorithme, fonctionnalités)
2. Ce que le professeur a demandé, point par point
3. Consignes de rendu
4. Notions importantes du projet
5. Glossaire

---

## 1. Informations demandées par le sujet

### 1.1 Classe à exécuter (méthode `main`)

| Classe | Fichier | Rôle |
|---|---|---|
| **`voyage.Main`** | `src/voyage/Main.java` | **Programme principal, en mode console.** Sans argument : mode manuel (partie 1). Avec un argument, le chemin d'un fichier de groupe : mode fichier (partie 2). |
| `voyage.ui.fx.LanceurFx` | `src/voyage/ui/fx/LanceurFx.java` | Interface graphique JavaFX (bonus), à lancer sans argument. |

**Prérequis :** JDK 17 ou plus récent (le code utilise des `record` et des `switch` fléchés). JavaFX 17 ou plus récent uniquement pour l'interface graphique.

**Lancement en ligne de commande** (Linux ou macOS, depuis la racine du projet) :

```
# Console seule : ne nécessite pas JavaFX
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java" ! -path "src/voyage/ui/fx/*")
java -cp out voyage.Main                # mode manuel
java -cp out voyage.Main groupe.txt     # mode fichier

# Avec l'interface graphique
javac -encoding UTF-8 --module-path /chemin/vers/javafx/lib --add-modules javafx.controls -d out $(find src -name "*.java")
java --module-path /chemin/vers/javafx/lib --add-modules javafx.controls -cp out voyage.ui.fx.LanceurFx
```

Dans un IDE, on lance `voyage.Main` et on renseigne le fichier dans *Program arguments*. Si l'erreur `ClassNotFoundException` apparaît, le classpath ne contient pas le dossier des fichiers `.class` (`out` ou `bin`).

La classe `AppFx` dépend de JavaFX : pour compiler uniquement la console, il faut exclure le dossier `src/voyage/ui/fx`, comme dans la première commande.

### 1.2 Algorithme de résolution automatique : plus efficace que celui du sujet

**Oui.** Deux solveurs implémentent l'interface `Solveur` :

| Classe | Rôle |
|---|---|
| `SolveurNaif` | L'algorithme du sujet (algorithme 1), conservé comme référence et pour les comparaisons. Le « voisin » de p est une personne que p n'aime pas. |
| **`SolveurAmeliore`** | **Notre algorithme, utilisé par l'option 2 du menu.** Deux phases, décrites ci-dessous. |

**Phase 1 : descente par « meilleur échange » avec redémarrages.**
1. Le premier essai part de l'affectation naïve ; les suivants partent d'affectations tirées au hasard.
2. Depuis un point de départ, on teste **tous** les échanges de deux personnes (n(n−1)/2) et on applique celui qui fait le plus baisser le coût. On recommence jusqu'à ce qu'aucun échange ne fasse baisser le coût (un « minimum local »).
3. On garde la meilleure solution trouvée. Son coût est la **borne à battre** pour la phase 2.

Un échange n'est appliqué que s'il baisse *strictement* le coût : chaque descente se termine toujours. En cas d'égalité entre plusieurs échanges, le premier trouvé est retenu.

**Phase 2 : recherche exacte avec élagage (« branch and bound »).**
1. On attribue les chambres personne par personne, en cherchant une affectation de coût *strictement inférieur* à celui de la phase 1.
2. On ne place que les personnes qui ont au moins un ennemi (les autres ne sont jamais jalouses) ; les plus contraintes d'abord. Pour chacune, on essaie ses chambres de la préférée à la moins préférée.
3. À chaque étape, on calcule une **borne inférieure** : le nombre de personnes qui seront jalouses *quelle que soit la suite* (un ennemi déjà placé a mieux ; il ne reste plus assez de chambres moins bonnes pour les ennemis à placer ; il ne reste aucune chambre libre mieux classée que celle d'un ennemi déjà placé). Si cette borne atteint déjà la meilleure solution connue, on abandonne la branche.
4. Si la recherche va jusqu'au bout sans rien trouver de mieux, la solution est **prouvée optimale**. Un **budget de nœuds** limite la durée : s'il est épuisé, on garde la meilleure solution trouvée.

**Garanties.**
- Le résultat n'est jamais moins bon que celui de la phase 1, ni que l'affectation naïve.
- Pour les petits groupes, le résultat est **optimal** (vérifié par comparaison avec une force brute, classe de test `ForceBrute`).
- Pour les grands groupes, c'est la meilleure solution trouvée dans le budget : on ne peut pas garantir l'optimum.

**Réglages** (constantes dans `Session.depuisFichier`) :

| Taille du groupe | Descentes (phase 1) | Budget de nœuds (phase 2) |
|---|---|---|
| jusqu'à 25 personnes | 20 | 2 000 000 000 / n² |
| de 26 à 60 | 8 | 2 000 000 000 / n² |
| plus de 60 | 3 | 2 000 000 000 / n² (minimum 50 000) |

Le générateur aléatoire utilise une **graine fixe** (42) : un même fichier donne toujours le même résultat.

**Mesures** (groupes aléatoires générés par nos tests, 100 groupes par ligne, 40 % de relations, préférences aléatoires, 20 descentes) :

| Taille | Affectation naïve | Algorithme du sujet (1000 essais) | Notre algorithme |
|---|---|---|---|
| 12 personnes | 3,63 | 2,98 | **1,62** |
| 26 personnes | 8,88 | 6,91 | **4,83** |

Sur des groupes de 8 personnes, notre algorithme atteint le coût optimal dans environ 98 % des cas avec 20 descentes, contre 20 % à 50 % pour l'algorithme du sujet avec 1000 essais.

### 1.3 Fonctionnalités implémentées

| Fonctionnalité | État |
|---|---|
| Mode manuel (partie 1), sans argument | ✔ |
| Lecture d'un fichier de groupe passé en argument | ✔ |
| Vérification complète du fichier, avec la ligne de l'erreur et un message clair | ✔ |
| Menu à 4 options (afficher, résoudre, sauvegarder, fin) | ✔ |
| Résolution automatique (algorithme amélioré) | ✔ |
| Sauvegarde de la solution (groupe, puis `affectation(...)` pour chaque personne) | ✔ |
| Gestion des erreurs et des exceptions (menus, saisies, fichiers) | ✔ |
| Tests unitaires JUnit 5 (bonus) | ✔ |
| Interface graphique JavaFX (bonus) | ✔ |

**Précisions sur le comportement :**
- **Noms** : lettres (accentuées possibles), chiffres et caractère `_`. Les noms sont sensibles à la casse. Le sujet donne `nom_personne_1` en exemple : nous acceptons donc le caractère `_`.
- **Lignes vides** et espaces autour des éléments sont ignorés dans le fichier d'entrée.
- **Sauvegarde** : si on tape seulement un nom de fichier (sans dossier), il est créé dans le dossier `sorties/`. Les dossiers manquants sont créés. Le nom doit être différent du fichier du groupe. Si le fichier existe, le programme demande confirmation avant de le remplacer.
- **Fichier sauvegardé** : le fichier se termine par une ligne `cout(n).` qui donne le nombre de personnes jalouses. Il n'est pas destiné à être relu (le sujet ne le demande pas) : le lecteur de groupe refuse les mots `affectation` et `cout`.
- **Mode manuel** : de 1 à 26 personnes, nommées A, B, C... et chambres numérotées de 1 à n, comme dans la partie 1. La saisie des noms accepte les minuscules.

### 1.4 Limites et points d'attention

- **Optimalité** : non garantie pour les grands groupes (voir le budget ci-dessus). Les recherches de ce type sont reconnues difficiles dans la littérature, et notre algorithme est exact seulement quand il va jusqu'au bout.
- **Mode manuel** : il reproduit la partie 1 (échanges et nombre de jaloux). La résolution automatique n'y est pas proposée, car le sujet ne l'y demande pas.
- **Interface graphique** : elle charge un fichier, affiche l'affectation, résout et sauvegarde. La construction manuelle du groupe n'y existe pas, et la résolution s'exécute dans le fil principal : la fenêtre peut se figer quelques secondes sur un très grand groupe.
- **Fichier sauvegardé** : il ne peut pas être relu par le programme (voir ci-dessus).

---

## 2. Ce que le professeur a demandé, point par point

### 2.1 Partie 1 : construction manuelle

| Exigence du sujet | Réalisation |
|---|---|
| Demander le nombre n de personnes au démarrage (n chambres aussi) | `MenuConsole.demanderN`, de 1 à 26 |
| Personnes nommées A, B, C... ; chambres numérotées de 1 à n | Création dans `demarrerManuel` |
| Menu : 1) ajouter une relation, 2) ajouter les préférences d'une personne, 3) fin | `configurerManuellement` |
| Préférences saisies sous la forme `A 1 2 3`, séparées par au moins un espace | `saisirPreferences` (découpage sur les espaces) |
| À la fin, vérifier que chaque personne a des préférences complètes, sinon donner les noms | `Groupe.verifierPreferences` |
| Proposer une solution naïve automatiquement (chacun prend sa meilleure chambre libre) | `Groupe.affectationNaive` |
| Menu : 1) échanger deux personnes, 2) afficher le nombre de jaloux, 3) fin | `boucleMenuManuel` |
| Rappeler l'affectation au format `A:2`, `B:1`... après chaque action | `Affectation.toString` |
| Gérer les erreurs : personne inexistante, préférences incomplètes, choix de menu invalide | `IllegalArgumentException` dans le modèle, messages dans la console |

### 2.2 Partie 2 : fichier, résolution, sauvegarde

| Exigence du sujet | Réalisation |
|---|---|
| Lire un fichier : `personne(...)`, `chambre(...)`, `deteste(...)`, `preferences(...)` | `LecteurGroupe` |
| Ordre imposé : personnes, chambres, relations, préférences | `enum Phase` : une ligne ne peut pas revenir à une phase passée |
| Relation `deteste` symétrique | `Groupe.ajouterRelation` ajoute dans les deux sens |
| Le fichier est donné sur la ligne de commande (`String[] args`) | `Main` puis `MenuConsole.demarrer` |
| Sans argument : retour au travail de la partie 1 | `MenuConsole.demarrerManuel` |
| Vérifier la syntaxe (point final, mots autorisés, ordre) | `analyserLigne` |
| Même nombre de personnes et de chambres | `verifierEquilibre` |
| Bon nombre d'arguments (1, 2, n+1) | `verifierNombreArguments` |
| Arguments définis | `Groupe` refuse une personne ou une chambre inconnue |
| Pas de doublons, y compris `deteste(A,B)` et `deteste(B,A)` | `Groupe.ajouterRelation` |
| En cas d'erreur : arrêt avec l'origine et la ligne, en langage simple | `FormatFichierException` : « Ligne 5 : il manque le point à la fin de la ligne. » |
| Menu à 4 options, et uniquement ces 4 | `boucleMenuPrincipal` |
| Option 1 : affectation actuelle et son coût | `afficherEtatFichier` |
| Option 2 : algorithme au choix, affiche le coût | `Session.resoudre` et `SolveurAmeliore` |
| Option 3 : nom d'un fichier différent de celui du groupe, même format puis `affectation(personne,chambre).` | `Session.sauvegarder` et `SauvegardeSolution` |
| Option 4 : arrêt | |
| Gérer toutes les erreurs, dont un choix hors menu (par exemple 7) et `1.5` ou `abc` à la place d'un entier | `lireEntier` (`InputMismatchException`), message « Réponse incorrecte » |
| Exceptions à gérer : `IOException`, `InputMismatchException`, `FileNotFoundException` | Toutes les trois traitées, plus `FormatFichierException` |

### 2.3 Critères de notation

| Critère | Ce que nous avons fait |
|---|---|
| **Architecture** | Packages `modele`, `io`, `algo`, `appli`, `ui` ; chaque classe a un seul rôle ; l'interface `Solveur` permet de changer d'algorithme ; `Session` partage la logique entre console et interface graphique. |
| **Qualité du code** | Encapsulation (attributs `private`, `final`, collections renvoyées en lecture seule), noms explicites, aucun `println` hors de `ui`, messages d'erreur en français simple. |
| **Algorithme** | Algorithme du sujet (`SolveurNaif`) et algorithme amélioré en deux phases (`SolveurAmeliore`), avec mesures (§1.2). |
| **Lecture d'un fichier** | `LecteurGroupe` : plus de quinze erreurs détectées, avec le numéro de ligne. |
| **Sauvegarde** | `SauvegardeSolution` : écriture en UTF-8, remplacement sans fichier à moitié écrit, refus d'écraser le fichier du groupe. |
| **Ligne de commande** | Le chemin du fichier est lu dans `args`, chemin relatif ou absolu ; plus d'un argument est refusé. |
| **Robustesse** | Fichier absent ou invalide, choix de menu inexistant, saisie non entière, fin de saisie, nom de sauvegarde vide ou interdit, dossier inaccessible. |
| **Interface textuelle** | Menus numérotés, messages d'erreur préfixés par « Erreur : », affectation et coût rappelés. |
| **Javadoc** | Commentaires Javadoc en français sur les classes, les attributs et les méthodes. |
| **Bonus** | Tests JUnit 5 sur le modèle, les fichiers, les algorithmes, la session et la console ; interface graphique JavaFX. |

---

## 3. Consignes de rendu

- **Date limite : 30 décembre 2026**, sur Moodle (un seul dépôt par binôme).
- **Archive `.zip` ou `.jar`** contenant le code source documenté. Le projet et l'archive sont **renommés avec les noms des auteurs**.
- Contenu à joindre : `src/`, `test/`, ce fichier `README`.
- Ne pas joindre de fichiers inutiles (dossiers de compilation `out` ou `bin`, fichiers de l'IDE, essais de sauvegarde).
- Les trois points demandés dans le README sont en §1.1 (classe principale), §1.2 (algorithme) et §1.3 à §1.4 (fonctionnalités, manques, problèmes).
- Le non-respect de certaines consignes peut être pénalisé par un malus.

---

## 4. Notions importantes du projet

### 4.1 Le problème

- Un groupe de **n personnes** doit se partager **n chambres**. Une **affectation** donne une chambre différente à chaque personne.
- Les relations « ne s'aiment pas » forment un **graphe non orienté** : une arête entre A et B signifie que A n'aime pas B, et que B n'aime pas A (relation **symétrique**).
- Les préférences d'une personne sont un **ordre strict** sur toutes les chambres.
- Une personne est **jalouse** si l'une des personnes qu'elle n'aime pas a une chambre qu'elle préfère à la sienne. Le **coût** d'une affectation est le **nombre de personnes jalouses** (chacune compte une seule fois, même si elle est jalouse de plusieurs voisins). Le but est de le **minimiser**.
- **Observation clé** : une personne n'est pas jalouse si sa chambre est mieux classée (pour elle) que celle de chacun de ses ennemis. Avoir un ennemi ne rend donc pas jaloux : la jalousie vient d'un **conflit** sur les chambres. Une personne **sans ennemi** n'est jamais jalouse.
- **Exemple du sujet** (Figure 1) : B n'aime ni A, ni C, ni D. L'affectation A:1 B:2 C:3 D:4 coûte 1 (B est jalouse). L'affectation A:2 B:1 C:3 D:4 coûte 2 (A et D sont jalouses). Le coût minimal de ce groupe est 1.

### 4.2 Architecture

```
voyage/
├── Main                      point d'entrée console
├── modele/                   le problème : Chambre, Personne, Groupe, Affectation
├── io/                       fichiers : LecteurGroupe, SauvegardeSolution, FormatFichierException
├── algo/                     Solveur (interface), SolveurNaif, SolveurAmeliore
├── appli/                    Session : le groupe, l'affectation actuelle, les actions
└── ui/
    ├── console/              MenuConsole : menus, saisies, affichage
    └── fx/                   LanceurFx, AppFx : interface graphique
```

**Règle de dépendance** : `modele` ne dépend de rien ; `io` et `algo` dépendent de `modele` ; `appli` utilise `modele`, `io` et `algo` ; `ui` utilise `appli`. **Seules les classes de `ui` lisent le clavier ou affichent.** Les autres signalent les erreurs par des exceptions, dont le message est destiné à l'utilisateur.

| Classe | Rôle |
|---|---|
| `Chambre` | Une chambre, identifiée par son nom (immuable). |
| `Personne` | Un nom, des préférences ordonnées, l'ensemble de ses ennemis. Sait donner le rang d'une chambre. |
| `Groupe` | L'énoncé : personnes, chambres, relations, préférences. Calcule l'affectation naïve et le **coût** d'une affectation. |
| `Affectation` | Une solution : une `Map` personne → chambre. Donnée pure : échange, copie, affichage `A:2`. |
| `Session` | L'état courant : groupe, affectation actuelle, solveur. Évite de dupliquer la logique entre console et interface graphique. |

**Pourquoi `Affectation` est séparée de `Groupe`** : le groupe décrit le problème et ne change plus ; l'affectation est une solution parmi d'autres. Les algorithmes en manipulent plusieurs (copie, essai, annulation).

### 4.3 Notions Java utilisées

| Notion | Où et pourquoi |
|---|---|
| **Encapsulation** | Attributs `private` et `final`. Les getters renvoient des vues non modifiables (`Collections.unmodifiableSet/List/Map`) : on ne peut pas casser la symétrie des relations depuis l'extérieur. |
| **Immuabilité** | Le nom d'une `Chambre` ou d'une `Personne` ne change jamais : indispensable pour servir de clé de `Map`. |
| **`equals` et `hashCode`** | Définis sur le nom (`Personne`, `Chambre`). Règle : deux objets égaux ont le même `hashCode`, sinon `HashMap` et `HashSet` ne retrouvent pas leurs éléments. |
| **Collections** | `List` pour un ordre (personnes, préférences) ; `Set` pour l'unicité (ennemis) ; `Map` pour associer (personne → chambre) ; `LinkedHashMap` pour garder l'ordre d'insertion. On déclare le type d'interface (`Map`) et on choisit l'implémentation au `new`. |
| **Interface et polymorphisme** | `Solveur` : `SolveurNaif` et `SolveurAmeliore` sont interchangeables. |
| **Exceptions** | `IllegalArgumentException` et `IllegalStateException` (mauvais usage, avec un message clair) ; `FormatFichierException` (vérifiée, avec le numéro de ligne) ; `IOException` et `FileNotFoundException` (fichiers) ; `InputMismatchException` (saisie non entière). Les classes métier lèvent, `ui` attrape et affiche. |
| **try-with-resources** | Fermeture automatique des fichiers (`LecteurGroupe`, `SauvegardeSolution`). |
| **Classe interne et `enum`** | `RechercheExacte` (classe interne privée de `SolveurAmeliore`) ; `Phase` (type de ligne dans `LecteurGroupe`). |
| **Arguments de la ligne de commande** | `String[] args` dans `main` ; code de retour 1 en cas d'erreur fatale. |
| **Hasard reproductible** | `Random` avec une graine : le même fichier donne le même résultat ; le `Random` est fourni de l'extérieur, ce qui rend les tests fiables. |
| **Encodage** | Fichiers lus et écrits en UTF-8 (accents). |
| **JavaFX** | Classe qui étend `Application`, méthode `start(Stage)`, `TableView`, `FileChooser`, `Alert`. Une classe de lancement séparée (`LanceurFx`) évite l'erreur « JavaFX runtime components are missing ». |
| **Tests JUnit 5** | `@Test`, `@BeforeEach`, `@DisplayName`, `@TempDir`, `assertThrows`. Les tests sont dans un dossier séparé (`test/`). |
| **Javadoc** | Commentaires `/** ... */` avec `@param`, `@return` et `@throws`. |

### 4.4 Lecture et validation du fichier d'entrée

**Format** (un élément par ligne, terminé par un point) :

```
personne(A).
personne(B).
chambre(c1).
chambre(c2).
deteste(A,B).
preferences(A,c1,c2).
preferences(B,c2,c1).
```

**Principe** : on lit ligne par ligne en comptant les lignes. Chaque ligne passe par les mêmes contrôles : point final, forme `mot(arguments)`, mot connu, ordre des définitions, arguments non vides, nombre d'arguments, noms valides, puis application au groupe (qui refuse doublons, inconnus, auto-relation, relation inversée). À la fin : au moins une personne, autant de personnes que de chambres, préférences pour chacune. La lecture s'arrête à la **première erreur**, avec la ligne et la cause.

**Fichier de sortie** (même format, puis la solution) :

```
...description du groupe (mêmes lignes que ci-dessus)...
affectation(A,c1).
affectation(B,c2).
cout(0).
```

Chaque relation `deteste` n'est écrite qu'une fois. La dernière ligne `cout(n).` est un ajout de notre part (voir §1.3).

### 4.5 Algorithmique

- **Affectation naïve** : dans l'ordre du groupe, chaque personne reçoit sa meilleure chambre encore libre. Le résultat dépend de l'ordre ; c'est un point de départ.
- **Recherche locale** : on améliore une solution en la modifiant légèrement (échange de deux chambres). Un échange est un « pas » ; le **voisinage** est l'ensemble des affectations atteignables en un échange (n(n−1)/2).
- **Algorithme du sujet** : échanges tirés au hasard (une personne et un ennemi), gardés s'ils font baisser le coût, pendant k essais.
- **Descente par meilleur échange** : on évalue tous les échanges et on applique le meilleur. Elle peut rester bloquée dans un **minimum local**, d'où les **redémarrages** depuis des affectations aléatoires.
- **Séparation et évaluation (branch and bound)** : exploration exhaustive des affectations, avec une **borne inférieure** pour **élaguer** les branches qui ne peuvent pas battre la meilleure solution. Le coût partiel ne peut que monter quand on complète l'affectation, ce qui rend l'élagage valide.
- **Espace de recherche** : il y a **n!** affectations (10! ≈ 3,6 millions ; 26! ≈ 4 × 10²⁶ ; 100! ≈ 9 × 10¹⁵⁷). Essayer tout est impossible dès que n dépasse une quinzaine : d'où le budget et la combinaison des deux phases.
- **Difficulté du problème** : des variantes proches (minimiser le nombre de personnes jalouses quand elles sont placées sur un graphe) sont connues comme NP-difficiles. Nous n'avons pas de preuve pour exactement notre variante, mais cela explique pourquoi le sujet parle d'algorithme « approximatif ».
- **Pistes écartées** : se limiter aux « dictatures en série » (chacun prend sa meilleure chambre libre selon un ordre de passage) ne suffit pas : sur 144 petits groupes testés, cette méthode rate l'optimum dans 6 cas.

### 4.6 Tests

| Dossier de tests | Ce qu'on vérifie |
|---|---|
| `modele` | Rang et préférence, ennemis symétriques et sans doublon, échange et copie d'affectation, coûts des Figures 2 et 3 du sujet, erreurs de saisie. |
| `io` | Fichier valide ; **un test par type d'erreur**, avec la ligne attendue ; écriture du fichier de sortie ; fichier introuvable. |
| `algo` | Résultat jamais pire que l'affectation naïve ; reproductibilité avec une graine ; minimum local ; comparaison avec une **force brute** sur de petits groupes. |
| `appli` | Échange, résolution, refus de sauvegarder dans le fichier du groupe. |
| `ui/console` | Menus et messages d'erreur, avec des saisies scriptées. |

Une classe utilitaire `GroupesDeTest` fabrique des groupes aléatoires reproductibles, et `ForceBrute` donne le coût minimal exact d'un petit groupe.

---

## 5. Glossaire

| Terme | Définition |
|---|---|
| **Affectation** | Une chambre différente pour chaque personne. |
| **Coût** | Nombre de personnes jalouses dans une affectation. |
| **Jalouse** | Une personne dont un ennemi a une chambre qu'elle préfère à la sienne. |
| **Ennemi, voisin** | Personne que l'on n'aime pas (arête du graphe). |
| **Rang** | Position d'une chambre dans les préférences (0 = préférée). |
| **Minimum local** | Affectation dont aucun échange ne fait baisser le coût. |
| **Redémarrage** | Nouvelle descente depuis un point de départ différent. |
| **Borne inférieure** | Minimum garanti du coût final d'une affectation partielle. |
| **Élagage** | Abandon d'une branche de la recherche qui ne peut pas battre la meilleure solution. |
| **Budget** | Nombre maximal de nœuds explorés par la recherche exacte. |
| **Optimal prouvé** | Solution dont on a démontré qu'aucune ne fait mieux. |
| **Graine** | Valeur qui initialise le générateur aléatoire pour que les résultats soient reproductibles. |