package copies.vision;

import java.util.stream.IntStream;

/** Remet une photo de la feuille à plat : page normalisée de 1680 x 2376 px (8 px/mm). */
public final class Redresseur
{

    private Redresseur() { }

    /** page : niveaux de gris de la page normalisée ; horsImage : part de la page tombée hors de la photo. */
    public record Resultat(int[][] page, double horsImage) { }

    /**
     * photo : matrice de gris de la photo.
     * reperesPhoto : centres des 4 repères dans la photo (pixels), dans l'ordre
     *                haut-gauche, haut-droite, bas-droite, bas-gauche.
     */
    public static Resultat redresser(int[][] photo, double[][] reperesPhoto)
    {
        double[] pageVersPhoto = Homographie.calculer(centresReperesPage(), reperesPhoto);

        int l = GabaritFeuille.LARGEUR_PX;
        int h = GabaritFeuille.HAUTEUR_PX;
        double e = GabaritFeuille.PX_PAR_MM;

        int[][] page = new int[h][l];
        int[] horsParLigne = new int[h];

        // Chaque ligne est indépendante : on les calcule en parallèle
        IntStream.range(0, h).parallel().forEach(py -> {
            double yMm = (py + 0.5) / e;
            for (int px = 0; px < l; px++)
            {
                double xMm = (px + 0.5) / e;
                double[] p = Homographie.appliquer(pageVersPhoto, xMm, yMm);
                double valeur = OutilsImage.echantillon(photo, p[0], p[1]);
                if (Double.isNaN(valeur))
                {
                    page[py][px] = 255;                // hors de la photo : blanc, et on le compte
                    horsParLigne[py]++;
                }
                else
                {
                    page[py][px] = (int) Math.round(valeur);
                }
            }
        });

        long hors = 0;
        for (int n : horsParLigne) 
        {
        	hors += n;
        }
        return new Resultat(page, hors / ((double) l * h));
    }

    /** Centres des 4 repères sur la page, en mm : haut-gauche, haut-droite, bas-droite, bas-gauche. */
    public static double[][] centresReperesPage()
    {
        int[] ordre = { 0, 1, 3, 2 };       // GabaritFeuille : 0 = HG, 1 = HD, 2 = BG, 3 = BD
        double[][] pts = new double[4][];
        int i ;
        for (i = 0; i < 4; i++)
        {
            var r = GabaritFeuille.repere(ordre[i]);
            pts[i] = new double[] { r.getCenterX(), r.getCenterY() };
        }
        return pts;
    }
}