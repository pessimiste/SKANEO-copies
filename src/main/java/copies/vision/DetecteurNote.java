package copies.vision;

import copies.model.ResultatAnalyse.Confiance;

import java.awt.geom.Rectangle2D;

/**
 * Trouve la note entourée sur une page NORMALISÉE (1680 x 2376 px, 8 px/mm).
 * On ne mesure l'encre que dans l'anneau de chaque case : la zone qui reste
 * blanche sur une feuille vierge.
 */
public class DetecteurNote
{

    /** note = null si rien n'a été détecté ; scores = part d'encre (0 à 1) pour les notes 1 à 20. */
    public record Detection(Integer note, Confiance confiance, String message, double[] scores) { }

    // Zones ignorées dans chaque case (en mm)
    private static final double MARGE_BORDURE_MM = 1.2;      // trait du cadre
    private static final double CENTRE_LARGEUR_MM = 9.0;     // chiffre imprimé
    private static final double CENTRE_HAUTEUR_MM = 6.4;

    // Seuils de départ, à calibrer sur de vrais exemples
    private static final double FACTEUR_ENCRE = 0.65;        // encre = gris < 65 % du papier local
    private static final double SCORE_MIN = 0.03;            // en dessous : aucune marque
    private static final double SCORE_SUR = 0.08;            // en dessous : marque légère
    private static final double RAPPORT_AMBIGU = 0.5;        // 2e case >= 50 % de la 1re : ambigu

    public Detection detecter(int[][] gris)
    {
        if (gris.length != GabaritFeuille.HAUTEUR_PX || gris[0].length != GabaritFeuille.LARGEUR_PX)
        {
            throw new IllegalArgumentException("Page normalisée attendue : "
                    + GabaritFeuille.LARGEUR_PX + "x" + GabaritFeuille.HAUTEUR_PX
                    + " px, reçu : " + gris[0].length + "x" + gris.length);
        }

        int nb, i, meilleur, note ;
        double second, best ;
        nb = GabaritFeuille.NOTE_MAX - GabaritFeuille.NOTE_MIN + 1;
        double[] scores = new double[nb];
        for (i = 0; i < nb; i++) {
            scores[i] = scoreEncre(gris, GabaritFeuille.caseNote(GabaritFeuille.NOTE_MIN + i));
        }

        meilleur = 0;
        for (i = 1; i < nb; i++) {
            if (scores[i] > scores[meilleur]) meilleur = i;
        }
        second = 0;
        for (i = 0; i < nb; i++) {
            if (i != meilleur && scores[i] > second) second = scores[i];
        }

        note = GabaritFeuille.NOTE_MIN + meilleur;
        best = scores[meilleur];

        if (best < SCORE_MIN) {
            return new Detection(null, Confiance.ECHEC, "Aucune marque détectée dans la grille.", scores);
        }
        if (second >= RAPPORT_AMBIGU * best) {
            return new Detection(note, Confiance.FAIBLE, "Plusieurs cases semblent marquées.", scores);
        }
        if (best < SCORE_SUR) {
            return new Detection(note, Confiance.FAIBLE, "Marque très légère : à vérifier.", scores);
        }
        return new Detection(note, Confiance.BONNE, "Note détectée.", scores);
    }

    /** Part de pixels d'encre dans l'anneau d'une case. */
    private static double scoreEncre(int[][] gris, Rectangle2D.Double c)
    {
    	int total, x, y, papier, cumul, v, encre ;
        double e = GabaritFeuille.PX_PAR_MM, seuil ;

        int x0 = (int) Math.round((c.x + MARGE_BORDURE_MM) * e);
        int x1 = (int) Math.round((c.x + c.width - MARGE_BORDURE_MM) * e);
        int y0 = (int) Math.round((c.y + MARGE_BORDURE_MM) * e);
        int y1 = (int) Math.round((c.y + c.height - MARGE_BORDURE_MM) * e);

        double cx = c.getCenterX() * e;
        double cy = c.getCenterY() * e;
        double demiL = CENTRE_LARGEUR_MM * e / 2;
        double demiH = CENTRE_HAUTEUR_MM * e / 2;

        // 1) Histogramme des gris de l'anneau (chiffre exclu)
        int[] histo = new int[256];
        total = 0;
        for (y = y0; y < y1; y++)
        {
            for (x = x0; x < x1; x++)
            {
                if (Math.abs(x + 0.5 - cx) < demiL && Math.abs(y + 0.5 - cy) < demiH)
                {
                	continue;
                }
                histo[gris[y][x]]++;
                total++;
            }
        }

        // 2) Niveau du papier = médiane
        papier = 255;
        cumul = 0;
        for (v = 0; v < 256; v++)
        {
            cumul += histo[v];
            if (cumul * 2 >= total)
            {
                papier = v;
                break;
            }
        }

        // 3) Part des pixels nettement plus sombres que le papier
        seuil = FACTEUR_ENCRE * papier;
        encre = 0;
        for (v = 0; v < 256 && v < seuil; v++)
        {
            encre += histo[v];
        }
        return (encre / (double) total) ;
    }
}