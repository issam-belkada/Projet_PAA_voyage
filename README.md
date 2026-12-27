# Organisation des chambres pour un voyage de groupe (partie 2)

**Auteurs :** Issam Belkada et Walid Ahmed Khodja

**Cours :** Programmation avancée et application, Licence 3 Informatique, Université Paris Cité (2026-2027)

Le programme attribue une chambre à chaque personne d'un groupe en cherchant à minimiser le nombre de personnes **jalouses**. Une personne est jalouse si quelqu'un qu'elle n'aime pas occupe une chambre qu'elle préfère à la sienne. Ce nombre est le **coût** de l'affectation.

## Sommaire

1. [Exécuter le programme](#1-exécuter-le-programme)
2. [Algorithme de résolution automatique](#2-algorithme-de-résolution-automatique)
3. [Fonctionnalités](#3-fonctionnalités)
4. [Organisation du code](#4-organisation-du-code)

---

## 1. Exécuter le programme

### Classe à utiliser

| Classe | Rôle |
|---|---|
| **`voyage.Main`** (`src/voyage/Main.java`) | **Classe principale du projet** : programme en console |
| `voyage.ui.fx.LanceurFx` (`src/voyage/ui/fx/LanceurFx.java`) | Interface graphique JavaFX (en supplément) |

Il faut Java 17 ou plus récent. JavaFX (version 21 par exemple) n'est nécessaire que pour l'interface graphique. Les commandes sont à lancer depuis la racine du projet.

### Programme en console

Compilation, sans JavaFX :

```bash
javac -encoding UTF-8 -d out $(find src -name "*.java" ! -path "*/fx/*")
```

Avec un fichier de groupe (chemin relatif ou absolu) :

```bash
java -cp out voyage.Main exemples/figure1.txt
```

ou

```bash
java -cp out voyage.Main exemples/voyage_50.txt
```

Sans argument, le programme fait le travail de la partie 1 (construction et recherche manuelles) :

```bash
java -cp out voyage.Main
```

Dans Eclipse ou IntelliJ, le chemin du fichier se met dans les arguments du programme de la configuration d'exécution de `voyage.Main`.

### Interface graphique

`PATH_TO_FX` désigne le dossier `lib` du SDK JavaFX :

```bash
javac -encoding UTF-8 --module-path "$PATH_TO_FX" --add-modules javafx.controls -d out $(find src -name "*.java")
```

```bash
java --module-path "$PATH_TO_FX" --add-modules javafx.controls -cp out voyage.ui.fx.LanceurFx
```

### Exemple de fichier de groupe

Voici le contenu de `exemples/figure1.txt` (8 personnes, 8 chambres et 9 relations « déteste ») :

```text
personne(Issam).
personne(Walid).
personne(Jack).
personne(Joe).
personne(Lina).
personne(Sarah).
personne(Adam).
personne(Nora).
chambre(Chambre_B33).
chambre(Chambre_B30).
chambre(Chambre_B35).
chambre(Chambre_B37).
chambre(Chambre_B38).
chambre(Chambre_B40).
chambre(Chambre_B41).
chambre(Chambre_B42).
deteste(Issam,Walid).
deteste(Issam,Lina).
deteste(Walid,Joe).
deteste(Walid,Lina).
deteste(Jack,Joe).
deteste(Jack,Sarah).
deteste(Lina,Sarah).
deteste(Lina,Adam).
deteste(Lina,Nora).
preferences(Issam,Chambre_B33,Chambre_B30,Chambre_B41,Chambre_B35,Chambre_B38,Chambre_B42,Chambre_B40,Chambre_B37).
preferences(Walid,Chambre_B33,Chambre_B35,Chambre_B41,Chambre_B40,Chambre_B38,Chambre_B30,Chambre_B37,Chambre_B42).
preferences(Jack,Chambre_B35,Chambre_B30,Chambre_B41,Chambre_B33,Chambre_B42,Chambre_B38,Chambre_B37,Chambre_B40).
preferences(Joe,Chambre_B33,Chambre_B38,Chambre_B37,Chambre_B40,Chambre_B42,Chambre_B30,Chambre_B35,Chambre_B41).
preferences(Lina,Chambre_B35,Chambre_B38,Chambre_B33,Chambre_B37,Chambre_B41,Chambre_B30,Chambre_B42,Chambre_B40).
preferences(Sarah,Chambre_B35,Chambre_B37,Chambre_B40,Chambre_B33,Chambre_B30,Chambre_B42,Chambre_B41,Chambre_B38).
preferences(Adam,Chambre_B33,Chambre_B35,Chambre_B40,Chambre_B37,Chambre_B38,Chambre_B30,Chambre_B41,Chambre_B42).
preferences(Nora,Chambre_B33,Chambre_B37,Chambre_B40,Chambre_B30,Chambre_B35,Chambre_B38,Chambre_B41,Chambre_B42).
```

---

## 2. Algorithme de résolution automatique

**Oui, nous avons implémenté un algorithme plus efficace que celui du sujet.** Il se trouve dans `voyage.algo.SolveurAmeliore` et c'est lui qu'utilise l'option « résolution automatique ». L'algorithme du sujet est aussi implémenté, dans `voyage.algo.SolveurNaif`, pour servir de comparaison.

### Limites de l'algorithme du sujet

L'algorithme du sujet tire au hasard une personne et un de ses voisins, échange leurs chambres et garde l'échange si le coût baisse.

- Il n'échange que des personnes **qui se détestent**, alors qu'échanger deux personnes sans lien peut aussi faire baisser le coût.
- Il part d'une seule affectation. Il reste donc **bloqué dans un minimum local** dès qu'aucun de ces échanges n'améliore le coût, même si une bien meilleure solution existe ailleurs.
- Il ne sait jamais si sa solution est optimale.

### Vue d'ensemble

Notre algorithme a deux phases :

1. une **recherche locale** trouve rapidement une bonne solution ;
2. une **recherche exacte** essaie de faire mieux, ou prouve que c'est impossible.

```text
meilleure ← aucune
répéter nbEssais fois (arrêt immédiat si le coût atteint 0) :          PHASE 1
    départ ← affectation naïve au 1er essai, affectation aléatoire ensuite
    S ← descente(départ)
    si cout(S) < cout(meilleure) alors meilleure ← S

si cout(meilleure) > 0 :                                               PHASE 2
    chercher par séparation et évaluation une affectation
    de coût strictement inférieur à cout(meilleure)
    si elle existe, elle devient la meilleure

retourner meilleure
```

### Phase 1 : descente par meilleur échange, avec redémarrages

**La descente.** À chaque étape, on teste **tous** les échanges possibles entre deux personnes, soit n(n−1)/2 paires, qu'elles se détestent ou non. On applique celui qui fait le plus baisser le coût, et on recommence jusqu'à ce qu'aucun échange n'améliore le résultat.

**Les redémarrages.** Une descente peut finir dans un minimum local. On en fait donc plusieurs, depuis des points de départ différents, et on garde la meilleure. La première part de l'affectation naïve : le résultat n'est donc jamais moins bon que celle-ci.

### Phase 2 : séparation et évaluation (« branch and bound »)

**La séparation.** On construit les affectations personne par personne, ce qui forme un arbre : à chaque niveau, on choisit une chambre libre pour la personne suivante. Explorer tout l'arbre reviendrait à tester jusqu'à n! affectations, ce qui est impossible dès que n grandit.

**L'évaluation.** À chaque nœud, on calcule une **borne inférieure** : le nombre de personnes qui seront jalouses *quelle que soit la suite*. Si cette borne est supérieure ou égale au coût de la meilleure solution connue, aucune affectation de cette branche ne peut faire mieux : on l'abandonne sans l'explorer.

Une personne `p` est comptée dans la borne dans l'un de ces trois cas :

| Situation de `p` | Elle sera forcément jalouse si... |
|---|---|
| `p` a une chambre, et un ennemi aussi | cet ennemi a une chambre que `p` préfère à la sienne |
| `p` a une chambre, mais `k` de ses ennemis n'en ont pas encore | il reste moins de `k` chambres libres que `p` aime moins que la sienne : l'un d'eux aura forcément une chambre qu'elle préfère |
| `p` n'a pas encore de chambre, mais un ennemi en a une | aucune chambre libre n'est mieux classée par `p` que la meilleure chambre déjà prise par ses ennemis |

**Pour élaguer plus tôt :**

- la solution de la phase 1 sert de coût à battre dès le départ ;
- les personnes qui ont le plus d'ennemis sont placées en premier ;
- pour chaque personne, on essaie d'abord ses chambres préférées ;
- les personnes sans ennemi ne sont pas explorées : elles ne sont jamais jalouses et ne rendent personne jaloux. Elles reçoivent à la fin les chambres restantes.

**Le résultat :**

- si la recherche va jusqu'au bout, la solution est **prouvée optimale** ;
- si le budget de nœuds est épuisé avant, on garde la meilleure solution trouvée, sans garantie d'optimalité.

### Exemple

Avec le fichier `exemples/figure1.txt` (voir la section 1), le coût passe de **5 à 1**.

| Personne | Affectation naïve | Après l'échange 1 | Après l'échange 2 |
|---|---|---|---|
| Issam | Chambre_B33 | Chambre_B33 | **Chambre_B41** |
| Walid | Chambre_B35 (jalousie) | Chambre_B35 (jalousie) | Chambre_B35 |
| Jack | Chambre_B30 | Chambre_B30 | Chambre_B30 |
| Joe | Chambre_B38 | Chambre_B38 | Chambre_B38 |
| Lina | Chambre_B37 (jalousie) | **Chambre_B42** (jalousie) | Chambre_B42 (jalousie) |
| Sarah | Chambre_B40 (jalousie) | Chambre_B40 | Chambre_B40 |
| Adam | Chambre_B41 (jalousie) | Chambre_B41 | **Chambre_B33** |
| Nora | Chambre_B42 (jalousie) | **Chambre_B37** | Chambre_B37 |
| **Coût** | **5** | **2** | **1** |

1. **Affectation naïve, coût 5.** Walid est jaloux d'Issam, qui occupe la Chambre_B33. Lina est jalouse d'Issam et de Walid. Sarah, Adam et Nora sont tous les trois jaloux de Lina, qui occupe la Chambre_B37.
2. **Phase 1, échange 1 : Lina et Nora.** C'est le meilleur des 28 échanges possibles. Lina quitte la Chambre_B37, donc Sarah, Adam et Nora ne sont plus jaloux. Le coût passe à **2**.
3. **Phase 1, échange 2 : Issam et Adam.** Walid n'est plus jaloux, car il ne déteste pas Adam, qui occupe maintenant la Chambre_B33. Le coût passe à **1** : seule Lina reste jalouse. Les redémarrages ne trouvent pas mieux.
4. **Phase 2.** Elle cherche une solution de coût 0 et montre qu'il n'y en a pas, en explorant seulement 46 nœuds. Le coût 1 est donc **optimal**.

**Pourquoi l'algorithme du sujet fait moins bien ici.** Issam et Adam ne se détestent pas : l'algorithme du sujet ne peut donc jamais faire l'échange 2. Sur 200 essais avec des graines différentes (k = 2 000), il s'est toujours arrêté à un coût de **2**.

Avec `exemples/voyage_50.txt` (50 personnes), notre algorithme fait passer le coût de **7 à 0**.

### Paramètres

Ils dépendent du nombre de personnes `n` (voir `Session.depuisFichier`) :

| Paramètre | Valeur |
|---|---|
| Nombre de descentes | 20 si n ≤ 25, 8 si n ≤ 60, 3 au-delà |
| Budget de nœuds de la phase 2 | max(50 000, 2 000 000 000 / n²) |
| Graine aléatoire | 42 : un même fichier donne toujours le même résultat |

### Complexité

- **Phase 1 :** calculer un coût demande O(n + m) opérations, où m est le nombre de relations « déteste ». Une étape de descente coûte donc O(n² (n + m)).
- **Phase 2 :** exponentielle dans le pire cas, mais limitée par le budget de nœuds.

### Résultats mesurés

**Optimalité.** Sur 300 groupes aléatoires de 2 à 7 personnes, le coût trouvé est à chaque fois égal à l'optimum calculé par force brute.

**Comparaison avec l'algorithme du sujet.** Coûts moyens sur 10 groupes aléatoires par ligne. La densité est la probabilité que deux personnes se détestent.

| n | Densité | Affectation naïve | Sujet (k = 100 000) | **Notre algorithme** | Optimalité prouvée | Temps moyen |
|---:|---:|---:|---:|---:|---:|---:|
| 10 | 0,3 | 2,6 | 2,3 | **0,5** | 10/10 | < 0,01 s |
| 20 | 0,1 | 2,4 | 2,2 | **0,0** | 10/10 | 0,01 s |
| 20 | 0,3 | 4,7 | 3,8 | **0,5** | 10/10 | 0,2 s |
| 20 | 0,6 | 7,6 | 5,8 | **3,9** | 7/10 | 3,0 s |
| 20 | 1,0 | 9,0 | 6,9 | **6,9** | 4/10 | 2,7 s |
| 30 | 0,3 | 9,1 | 7,5 | **3,3** | 0/10 | 3,4 s |
| 50 | 0,3 | 13,8 | 10,5 | **7,6** | 0/10 | 3,8 s |

Le gain est important quand le graphe est peu dense. Il disparaît quand tout le monde se déteste (densité 1) : l'algorithme du sujet peut alors lui aussi échanger n'importe quelles personnes. Les temps dépendent de la machine.

---

## 3. Fonctionnalités

### Correctement implémentées

**Lecture et vérification du fichier**

- Lecture d'un groupe depuis un fichier texte passé en ligne de commande.
- En cas d'erreur, le programme s'arrête avec un message en français simple et le numéro de la ligne concernée. Il vérifie :
  - le point final, la syntaxe et les mots-clés ;
  - l'ordre des définitions ;
  - le même nombre de personnes et de chambres ;
  - le nombre d'arguments de chaque élément ;
  - que les personnes et les chambres citées sont définies ;
  - les doublons, y compris `deteste(A,B)` et `deteste(B,A)` ;
  - les caractères autorisés dans les noms (lettres, chiffres et `_`) ;
  - la présence des préférences de chaque personne.

**Menu du mode fichier**

1. Afficher l'affectation actuelle, son coût et les personnes jalouses.
2. Résolution automatique, avec affichage du coût.
3. Sauvegarder la solution actuelle. Un nom sans dossier est enregistré dans `sorties/`. Le fichier du groupe ne peut pas être écrasé, et une confirmation est demandée si le fichier existe déjà.
4. Fin.

**Mode manuel (partie 1)**

- Saisie du groupe (1 à 26 personnes), des relations et des préférences.
- Échange de deux personnes et affichage du nombre de jaloux.

**Gestion des erreurs de saisie**

- Un choix hors du menu (`7`) ou une saisie qui n'est pas un entier (`1.5`, `abc`) affiche un message, puis le programme redemande.

**Suppléments**

- Interface graphique JavaFX :
    - chargement d'un fichier, ou création d'un groupe à la main (personnes, chambres, relations et préférences) ;
    - résolution, sauvegarde et tableau des affectations avec filtre sur les jaloux.
- Tests unitaires (JUnit 5) dans le dossier `test/`.

### Manquantes ou présentant des problèmes

Aucune fonctionnalité demandée n'est absente. Les problèmes et limites connus sont les suivants :

- **Optimalité non affichée.** Le programme écrit « Meilleure solution trouvée » même quand l'optimalité n'est pas prouvée.
- **Grands groupes.** L'optimalité n'est généralement plus prouvée à partir d'une trentaine de personnes, sauf si le graphe est peu dense. Pour 100 personnes, la résolution a pris de 8 à 27 secondes selon la densité. L'interface graphique ne répond pas pendant ce calcul.
- **Erreurs sans numéro de ligne.** Une information manquante constatée à la fin du fichier (par exemple des préférences oubliées) est signalée sans numéro, car aucune ligne précise n'est en cause.
- **Ligne supplémentaire à la sauvegarde.** Le fichier de solution se termine par `cout(n).`, en plus du format demandé.

---

## 4. Organisation du code

| Paquet | Contenu |
|---|---|
| `voyage` | `Main`, point d'entrée |
| `voyage.modele` | `Personne`, `Chambre`, `Groupe` (le problème et le calcul du coût), `Affectation` (une solution) |
| `voyage.io` | `LecteurGroupe`, `SauvegardeSolution`, `FormatFichierException` |
| `voyage.algo` | `Solveur` (interface), `SolveurNaif` (algorithme du sujet), `SolveurAmeliore` (notre algorithme) |
| `voyage.appli` | `Session`, état courant partagé par la console et l'interface graphique ; `ConstructeurGroupe`, création d'un groupe à la main |
| `voyage.ui.console` | `MenuConsole`, menus et saisies |
| `voyage.ui.fx` | `AppFx`, `FenetreCreation`, `LanceurFx`, interface graphique |
