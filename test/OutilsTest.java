import copies.vision.GabaritFeuille;
import copies.vision.Homographie;
import copies.vision.OutilsImage;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;
import java.util.stream.IntStream;

/** Outils partagés par les tests. Ne fait pas partie de l'application. */
final class OutilsTest {

    private OutilsTest() { }

    /** Ajoute un cercle imparfait autour d'une case : décalé, penché, de taille et de couleur variables. */
    static BufferedImage avecCercle(BufferedImage base, int note, Random alea) {
        BufferedImage img = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.drawImage(base, 0, 0, null);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        double e = GabaritFeuille.PX_PAR_MM;
        Rectangle2D.Double c = GabaritFeuille.enPixels(GabaritFeuille.caseNote(note), e);

        double cx = c.getCenterX() + (alea.nextDouble() - 0.5) * 3.0 * e;
        double cy = c.getCenterY() + (alea.nextDouble() - 0.5) * 3.0 * e;
        double rx = (5.5 + alea.nextDouble() * 1.5) * e;
        double ry = (4.5 + alea.nextDouble() * 1.5) * e;
        double angle = Math.toRadians((alea.nextDouble() - 0.5) * 40);
        float epaisseur = (float) ((0.4 + alea.nextDouble() * 0.6) * e);

        Color[] stylos = { new Color(20, 20, 20), new Color(25, 40, 150), new Color(190, 30, 30) };
        g.setColor(stylos[alea.nextInt(stylos.length)]);
        g.setStroke(new BasicStroke(epaisseur));
        g.rotate(angle, cx, cy);
        g.draw(new Ellipse2D.Double(cx - rx, cy - ry, 2 * rx, 2 * ry));
        g.dispose();
        return img;
    }

    /**
     * Fabrique une photo en niveaux de gris d'une feuille (matrice 1680 x 2376) posée sur une table.
     * coins : positions dans la photo des 4 coins de la PAGE (haut-gauche, haut-droite, bas-droite, bas-gauche).
     * ombre : assombrit progressivement de gauche à droite (de 0 à 45 %).
     */
    static int[][] photoSynthetique(int[][] feuille, double[][] coins, int w, int h, boolean ombre, long graine) {
        double[][] coinsPage = { { 0, 0 }, { 210, 0 }, { 210, 297 }, { 0, 297 } };
        double[] photoVersPage = Homographie.calculer(coins, coinsPage);
        double e = GabaritFeuille.PX_PAR_MM;

        int[][] photo = new int[h][w];
        IntStream.range(0, h).parallel().forEach(v -> {
            Random alea = new Random(graine + v);
            for (int u = 0; u < w; u++) {
                double[] p = Homographie.appliquer(photoVersPage, u + 0.5, v + 0.5);
                double valeur = 70;                                   // table sombre
                if (p[0] >= 0 && p[0] < 210 && p[1] >= 0 && p[1] < 297) {
                    double s = OutilsImage.echantillon(feuille, p[0] * e, p[1] * e);
                    if (!Double.isNaN(s)) valeur = s;
                }
                if (ombre) valeur *= 1.0 - 0.45 * u / w;
                valeur += alea.nextGaussian() * 4;                   // grain du capteur
                photo[v][u] = (int) Math.max(0, Math.min(255, Math.round(valeur)));
            }
        });
        return photo;
    }
}