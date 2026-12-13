package copies.vision;

import java.awt.geom.Rectangle2D;

/**
 * Coordonnées en millimètres depuis le coin supérieur gauche
 * de la page : x vers la droite, y vers le bas.
 */
public final class GabaritFeuille {

    private GabaritFeuille() { }

    public static final String IDENTIFIANT = "SKC-A4-v1";

    public static final double LARGEUR_MM = 210;
    public static final double HAUTEUR_MM = 297;

    public static final double PX_PAR_MM = 8;

    public static final int LARGEUR_PX =
            (int) Math.round(LARGEUR_MM * PX_PAR_MM);

    public static final int HAUTEUR_PX =
            (int) Math.round(HAUTEUR_MM * PX_PAR_MM);

    public static final double REPERE_TAILLE_MM = 10;

    public static final double QR_X_MM = 145;
    public static final double QR_Y_MM = 25;

    // Taille de l'image entière, marge blanche du QR comprise.
    public static final double QR_TAILLE_MM = 35;

    public static final double GRILLE_X_MM = 30;
    public static final double GRILLE_Y_MM = 90;
    public static final double CASE_MM = 15;

    public static final int COLONNES = 10;
    public static final int NOTE_MIN = 1;
    public static final int NOTE_MAX = 20;

    /**
     * Ordre :
     * 0 = haut-gauche ;
     * 1 = haut-droite ;
     * 2 = bas-gauche ;
     * 3 = bas-droite.
     */
    public static Rectangle2D.Double repere(int numero) {
        if (numero < 0 || numero > 3) {
            throw new IllegalArgumentException(
                    "Repère attendu : 0 à 3");
        }

        double x = numero % 2 == 0 ? 10 : 190;
        double y = numero < 2 ? 10 : 277;

        return new Rectangle2D.Double(
                x, y, REPERE_TAILLE_MM, REPERE_TAILLE_MM);
    }

    public static Rectangle2D.Double zoneQr() {
        return new Rectangle2D.Double(
                QR_X_MM, QR_Y_MM, QR_TAILLE_MM, QR_TAILLE_MM);
    }

    public static Rectangle2D.Double caseNote(int note) {
        if (note < NOTE_MIN || note > NOTE_MAX) {
            throw new IllegalArgumentException(
                    "Note attendue : 1 à 20");
        }

        int index = note - NOTE_MIN;
        int colonne = index % COLONNES;
        int ligne = index / COLONNES;

        return new Rectangle2D.Double(
                GRILLE_X_MM + colonne * CASE_MM,
                GRILLE_Y_MM + ligne * CASE_MM,
                CASE_MM,
                CASE_MM);
    }

    public static Rectangle2D.Double enPixels(
            Rectangle2D.Double mm, double pxParMm) {

        if (!Double.isFinite(pxParMm) || pxParMm <= 0) {
            throw new IllegalArgumentException(
                    "Échelle attendue : nombre positif");
        }

        return new Rectangle2D.Double(
                mm.x * pxParMm,
                mm.y * pxParMm,
                mm.width * pxParMm,
                mm.height * pxParMm);
    }
}