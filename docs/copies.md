# Analyse d’une copie

La caméra du membre 1 doit transmettre l’image complète de la première page avec
l’événement `copie:capturee` et sa propriété `detail.blob`.
`scan-copie.js` envoie cette image à la servlet. L’import JPEG ou PNG permet
de tester le même parcours avant la livraison de la caméra.

## Requête

`POST /SKANEO-copies/copies/analyser`, en adaptant le nom du contexte Tomcat.

Le corps utilise `multipart/form-data` avec un champ fichier nommé `image`.
Le navigateur construit la frontière multipart lors de l’envoi de `FormData`.

La servlet accepte le contenu JPEG ou PNG, jusqu’à 10 Mio et 24 millions de
pixels. La requête complète est limitée à 11 Mio. Les dimensions sont
vérifiées avant le décodage des pixels.

## Réponse

```json
{
  "jeton": "DEMO-COPIE",
  "note": 14,
  "confiance": "FAIBLE",
  "message": "Simulation — note de test. L’analyseur de vision n’est pas encore raccordé.",
  "simule": true
}
```

Le statut HTTP vaut 200 si l’analyseur renvoie un résultat, y compris une
lecture de confiance `FAIBLE` ou `ECHEC`. Le jeton et la note peuvent être
`null` si la lecture échoue. L’interface permet alors de reprendre le scan
ou de corriger la note lorsque le jeton est connu.

| Statut HTTP | Situation |
|---|---|
| 400 | Image manquante, vide, endommagée ou requête multipart invalide |
| 405 | Requête GET au lieu de POST |
| 413 | Limite de taille ou de résolution dépassée |
| 415 | Corps sans multipart ou format d’image non pris en charge |
| 500 | Erreur interne de l’analyseur |

Les erreurs renvoient un JSON contenant `jeton` et `note` à `null`,
`confiance` à `ECHEC` et un `message` affichable. Aucune note ni image
n’est conservée par cette servlet.

## Raccord avec la vision

`AnalyseurCopie` et `IAnalyseurCopie` sont encore vides au moment de ce
raccord. La servlet appelle provisoirement
`AnalyseurFactice.analyser(BufferedImage)`, qui renvoie toujours le même
résultat de test, quel que soit le contenu de l’image valide.
L’interface indique « Simulation » et désactive la validation de ce résultat.

Quand le membre 1 aura livré `AnalyseurCopie.analyser(BufferedImage)`
renvoyant un `copies.model.ResultatAnalyse`, remplacer le type et
l’instanciation du champ `ANALYSEUR` dans `AnalyserCopieServlet`, puis
passer `SIMULATION` à `false`. L’analyseur doit pouvoir servir plusieurs
requêtes simultanées sans partager un état de traitement mutable.

Les fichiers du membre 1 restent sous sa responsabilité.

## Test HTTP

Après déploiement sur Tomcat, lancer le test en adaptant le port.

```sh
python3 test/test-analyser-copie.py http://localhost:8080/SKANEO-copies
```

Ce test utilise des images synthétiques, vérifie le mode simulé et
les rejets HTTP. Il n’écrit aucune note en base.
