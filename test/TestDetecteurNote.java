import copies.model.ResultatAnalyse.Confiance;
import copies.vision.DetecteurNote;
import copies.vision.DetecteurNote.Detection;
import copies.vision.GabaritFeuille;
import copies.vision.OutilsImage;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

public class TestDetecteurNote {

    public static void main(String[] args) throws Exception {
        BufferedImage vierge = ImageIO.read(new File("test/images/feuille-vierge.png"));
        BufferedImage note14 = ImageIO.read(new File("test/images/feuille-note14.png"));
        DetecteurNote detecteur = new DetecteurNote();

        // 1) Cas simples
        Detection dVierge = detecteur.detecter(OutilsImage.versMatriceGris(vierge));
        afficher("feuille vierge", dVierge);
        double maxVierge = 0;
        for (double s : dVierge.scores()) maxVierge = Math.max(maxVierge, s);
        System.out.printf("   score maximal sur la feuille vierge : %.2f %% (doit rester proche de 0)%n%n",
                maxVierge * 100);

        Detection d14 = detecteur.detecter(OutilsImage.versMatriceGris(note14));
        afficher("note 14 (cercle parfait)", d14);
        histogramme(d14.scores());

        // 2) Deux cases entourées : le programme ne doit pas être sûr de lui
        Random alea = new Random(42);
        BufferedImage deux = OutilsTest.avecCercle(OutilsTest.avecCercle(vierge, 5, alea), 6, alea);
        System.out.println();
        afficher("deux cercles (5 et 6)", detecteur.detecter(OutilsImage.versMatriceGris(deux)));

        // 3) 200 cercles « à la main »
        int essais = 0, juste = 0, justeFaible = 0, rate = 0, fausseFaible = 0, fausseBonne = 0;
        for (int note = 1; note <= 20; note++) {
            for (int k = 0; k < 10; k++) {
                Detection d = detecteur.detecter(OutilsImage.versMatriceGris(OutilsTest.avecCercle(vierge, note, alea)));
                essais++;
                boolean correcte = d.note() != null && d.note() == note;

                if (d.confiance() == Confiance.ECHEC) {
                    rate++;
                } else if (correcte && d.confiance() == Confiance.BONNE) {
                    juste++;
                } else if (correcte) {
                    justeFaible++;
                } else if (d.confiance() == Confiance.BONNE) {
                    fausseBonne++;
                    System.out.printf("ERREUR GRAVE : note %d lue comme %d%n", note, d.note());
                } else {
                    fausseFaible++;
                }
            }
        }

        System.out.println();
        System.out.println("=== Bilan sur " + essais + " cercles ===");
        System.out.printf("Juste, confiance BONNE   : %d%n", juste);
        System.out.printf("Juste, confiance FAIBLE  : %d  (l'opérateur confirmera)%n", justeFaible);
        System.out.printf("Rien détecté (ECHEC)     : %d%n", rate);
        System.out.printf("Fausse, confiance FAIBLE : %d  (l'opérateur corrigera)%n", fausseFaible);
        System.out.printf("Fausse, confiance BONNE  : %d  (DOIT ÊTRE 0)%n", fausseBonne);
    }

    private static void afficher(String titre, Detection d) {
        System.out.printf("%-26s -> note=%s, confiance=%s (%s)%n",
                titre, d.note(), d.confiance(), d.message());
    }

    private static void histogramme(double[] scores) {
        for (int i = 0; i < scores.length; i++) {
            int barres = (int) Math.round(scores[i] * 100 / 2);      // 1 barre = 2 % d'encre
            System.out.printf("   case %2d : %5.1f %% %s%n", i + 1, scores[i] * 100, "#".repeat(barres));
        }
    }
}