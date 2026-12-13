# Gabarit de copie SKC-A4-v1

## Coordonnées

Toutes les coordonnées sont exprimées en millimètres
depuis le coin supérieur gauche de la page.

- x augmente vers la droite.
- y augmente vers le bas.
- Page A4 portrait : 210 × 297 mm.

## Repères

Quatre carrés noirs de 10 × 10 mm.

Positions du coin supérieur gauche :

- Haut-gauche : (10, 10).
- Haut-droite : (190, 10).
- Bas-gauche : (10, 277).
- Bas-droite : (190, 277).

Centres correspondants :

- (15, 15).
- (195, 15).
- (15, 282).
- (195, 282).

Les repères étant identiques, l'orientation devra également
être vérifiée grâce à la position attendue du QR.

## QR

- Position de l'image : (145, 25).
- Dimensions : 35 × 35 mm, marge blanche comprise.
- Marge du symbole : 4 modules.
- Contenu prévu : jeton opaque de 43 caractères,
  issu de 32 octets encodés en Base64URL sans remplissage.

## Grille des notes

- Coin supérieur gauche : (30, 90).
- 10 colonnes et 2 lignes.
- Cases de 15 × 15 mm.
- Première ligne : notes 1 à 10.
- Deuxième ligne : notes 11 à 20.
- Entourer un seul nombre.
- Aucun bouton radio imprimé.

Cette version prévoit uniquement des notes entières de 1 à 20.

## Image normalisée

- Échelle choisie : 8 pixels par millimètre.
- Dimensions : 1680 × 2376 pixels.

## Validation

1. Exporter la vraie feuille SKANEO en PDF A4.
2. Vérifier qu'elle tient sur une seule page.
3. Convertir la page entière en PNG.
4. Superposer GabaritFeuille avec TestGabarit.
5. Imprimer à 100 % et mesurer les dimensions.

Les images du générateur Java servent aux exercices.
Le PDF issu de SKANEO sert à vérifier l'accord entre les projets.

Toute modification de géométrie doit être répercutée dans
le CSS, GabaritFeuille et ce document.