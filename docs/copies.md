Le parcours de correction utilise deux routes. Le navigateur envoie l’image
à `copies/analyser`, affiche le résultat et laisse l’opérateur confirmer ou
corriger la note. La confirmation envoie le jeton et la note à `copies/valider`.

La caméra du membre 1 transmet l’image complète de la première page avec
l’événement `copie:capturee` et sa propriété `detail.blob`. L’import d’une photo
utilise le même traitement. Les fichiers du membre 1 restent sous sa responsabilité.

`POST /SKANEO-copies/copies/analyser` reçoit un formulaire `multipart/form-data`
avec un champ fichier nommé `image`. Adapter le contexte au déploiement Tomcat.
La servlet accepte JPEG et PNG, jusqu’à 10 Mio et 24 millions de pixels.
La requête complète est limitée à 11 Mio.

La réponse JSON contient `jeton`, `note`, `confiance` et `message`.
Le statut HTTP vaut 200 quand l’analyse renvoie un résultat. Le jeton et la
note peuvent être `null`. Une note non détectée peut être saisie manuellement
si le QR est lisible.

| Statut HTTP d’analyse | Situation |
|---|---|
| 400 | Image manquante, vide, endommagée ou requête illisible |
| 405 | Méthode GET |
| 413 | Taille ou résolution excessive |
| 415 | Format ou type de requête non accepté |
| 500 | Échec du traitement d’analyse |
| 503 | Méthode d’analyse encore absente |

La servlet attend la méthode publique
`copies.vision.AnalyseurCopie.analyser(BufferedImage)` renvoyant
un `copies.model.ResultatAnalyse`. Cette méthode est recherchée au moment
de l’appel pour permettre la compilation pendant que le membre 1 termine
sa classe. Une instance est créée pour chaque analyse. Lorsque la méthode
sera disponible, la servlet l’utilisera à chaque requête.

`POST /SKANEO-copies/copies/valider` reçoit les champs `jeton` et `note`,
par formulaire URL-encodé ou multipart, jusqu’à 8 Kio. Aucune image n’est
renvoyée à cette étape.

Le jeton attendu contient 43 caractères Base64URL. La note doit être un entier
de 1 à 20, conformément à la grille imprimée et à l’interface. La servlet
calcule SHA-256 sur le texte exact du jeton en UTF-8 et recherche cette
empreinte dans `copie_examen.token_hash` avec une requête paramétrée.

La copie est verrouillée avec `SELECT ... FOR UPDATE` jusqu’à la fin de
la transaction. Les statuts `IMPRIMEE` et `RENDUE` sont acceptés. Le contrôle
de remise peut ainsi être raccordé séparément par l’autre équipe.

La note est insérée dans `notes` avec le matricule de la copie, la matière,
le coefficient, la session et la date de l’examen retrouvés côté serveur.
La session est limitée aux 30 caractères prévus par `notes.session_ou_type`.
Le statut de la copie passe à `CORRIGEE` dans la même transaction. Une erreur
annule l’insertion et la modification du statut. Les demandes concurrentes
pour une copie sont sérialisées et une copie déjà corrigée est refusée.

Le schéma commun est conservé. Il ne contient pas de référence directe
entre `notes.id_note` et `copie_examen.id`. La servlet renvoie ces deux
identifiants après l’insertion. Une modification ultérieure d’une note
depuis une copie nécessiterait un lien persistant entre ces identifiants.

| Statut HTTP de validation | Situation |
|---|---|
| 201 | Note enregistrée et copie corrigée |
| 400 | Jeton ou note manquant, invalide ou répété |
| 404 | Jeton inconnu ou remplacé lors d’une réimpression |
| 405 | Méthode GET |
| 409 | Copie déjà corrigée ou impression non confirmée |
| 413 | Formulaire trop volumineux |
| 415 | Type de requête non accepté |
| 500 | Erreur interne |
| 503 | Enregistrement non confirmé par MySQL |

La réponse de réussite contient `copieId`, `noteId`, `note`,
`statut` avec la valeur `CORRIGEE` et `message`. Les erreurs contiennent
un `message` que l’interface affiche.

Le connecteur MySQL est fourni dans `WEB-INF/lib`. `ConnexionBd` lit les
quatre champs `driver`, `url`, `username` et `password` de `database.xml`,
au même format que `com.data.ConnexionDB` dans SKANEO. Les deux applications
peuvent utiliser le même fichier externe, hors du dossier web.

L’ordre de recherche est :

1. Le chemin défini par `-Dskaneo.database.config=/chemin/database.xml`.
2. `$CATALINA_BASE/conf/database.xml`.
3. `database.xml` dans le répertoire de travail, pour le développement local.

Le dossier `conf/SKANEO-copies` n’est plus utilisé. Un fichier explicitement
désigné mais absent ou invalide provoque une erreur, sans repli vers un autre
fichier. Le modèle `database.xml.example` contient une URL MySQL vers
`universitaire_db` sur le port 3306 avec `sslMode=REQUIRED` ; ces paramètres
sont désormais lus depuis l’URL et ne sont plus imposés dans Java.
Dans une URL comportant plusieurs paramètres, écrire `&amp;` entre eux
pour respecter la syntaxe XML.

Pour convertir l’ancien format local, remplacer `<ip>HOTE</ip>` par :

```xml
<driver>com.mysql.cj.jdbc.Driver</driver>
<url>jdbc:mysql://HOTE:3306/universitaire_db?sslMode=REQUIRED</url>
```

Conserver les champs `username` et `password`. Le fichier contenant les
identifiants reste exclu de Git.

Le compte JDBC a besoin de `SELECT` sur `copie_examen`, `examens` et
`matieres`, de `INSERT` sur `notes` et de `UPDATE` sur `copie_examen`.

Le chargement du XML se vérifie sans serveur MySQL, avec un pilote de test :

```sh
javac --release 17 -encoding UTF-8 -d build/test-config src/main/java/copies/dao/ConnexionBd.java test/TestConnexionBd.java
java -cp build/test-config TestConnexionBd
```

Le test HTTP de l’analyse s’exécute après déploiement avec
`python3 test/test-analyser-copie.py http://localhost:8080/SKANEO-copies`.
Il vérifie les rejets de fichiers et le statut 503 attendu tant que la
méthode du membre 1 est absente.
