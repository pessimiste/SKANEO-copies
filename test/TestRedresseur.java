import copies.model.ResultatAnalyse.Confiance;
import copies.vision.DetecteurNote;
import copies.vision.DetecteurNote.Detection;
import copies.vision.Homographie;
import copies.vision.OutilsImage;
import copies.vision.Redresseur;

import javax.imageio.ImageIO;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

public class TestRedresseur {

    static final int W = 2400;
    static final int H = 3000;
    static final int[] NOTES = { 1, 4, 8, 11, 14, 17, 20 };
    static final double[] SIGMAS = { 0, 2, 5, 10 };      // erreur simulée sur les repères, en pixels de la photo
    static final double[][] COINS_PAGE = { { 0, 0 }, { 210, 0 }, { 210, 297 }, { 0, 297 } };

    public static void main(String[] args) throws Exception {
        testerHomographie();

        var vierge = ImageIO.read(new File("test/images/feuille-vierge.png"));
        DetecteurNote detecteur = new DetecteurNote();
        Files.createDirectories(Path.of("test/sortie"));

        String[] noms = { "de face", "perspective moderee", "perspective forte", "tournee de 15 deg" };
        double[][] face = { { 0.12, 0.08 }, { 0.88, 0.08 }, { 0.88, 0.92 }, { 0.12, 0.92 } };
        double[][][] coins = {
                enPixels(face),
                enPixels(new double[][] { { 0.10, 0.07 }, { 0.86, 0.11 }, { 0.90, 0.93 }, { 0.07, 0.89 } }),
                enPixels(new double[][] { { 0.22, 0.06 }, { 0.80, 0.12 }, { 0.93, 0.94 }, { 0.05, 0.88 } }),
                pivoter(enPixels(face), 15, 0.85)
        };

        Random alea = new Random(7);
        System.out.println();
        System.out.printf("%-20s %-16s %-14s %s%n", "scénario", "erreur repères", "notes justes", "erreurs graves");

        for (int s = 0; s < noms.length; s++) {
            double[] pageVersPhoto = Homographie.calculer(COINS_PAGE, coins[s]);
            double[][] reperes = reperesPhoto(pageVersPhoto);        // vérité terrain
            int[] justes = new int[SIGMAS.length];
            int[] graves = new int[SIGMAS.length];

            for (int note : NOTES) {
                int[][] feuille = OutilsImage.versMatriceGris(OutilsTest.avecCercle(vierge, note, alea));
                int[][] photo = OutilsTest.photoSynthetique(feuille, coins[s], W, H, true, 1000L * s + note);

                for (int k = 0; k < SIGMAS.length; k++) {
                    Redresseur.Resultat r = Redresseur.redresser(photo, bruiter(reperes, SIGMAS[k], alea));
                    if (r.horsImage() > 0.001) {
                        System.out.printf("   attention : %.1f %% de la page hors de la photo%n", r.horsImage() * 100);
                    }
                    Detection d = detecteur.detecter(r.page());
                    boolean juste = d.note() != null && d.note() == note;
                    if (juste) justes[k]++;
                    if (!juste && d.confiance() == Confiance.BONNE) graves[k]++;

                    if (note == 14 && k == 0) {
                        ImageIO.write(OutilsImage.depuisMatrice(photo), "PNG", new File("test/sortie/photo-" + s + ".png"));
                        ImageIO.write(OutilsImage.depuisMatrice(r.page()), "PNG", new File("test/sortie/page-" + s + ".png"));
                    }
                }
            }
            for (int k = 0; k < SIGMAS.length; k++) {
                System.out.printf("%-20s %-16s %-14s %d%n", k == 0 ? noms[s] : "",
                        "± " + (int) SIGMAS[k] + " px", justes[k] + " / " + NOTES.length, graves[k]);
            }
        }
        System.out.println("\nImages à regarder : test/sortie/photo-N.png (entrée) et page-N.png (page redressée).");
    }

    // --- Outils ---

    static double[][] enPixels(double[][] fractions) {
        double[][] p = new double[fractions.length][2];
        for (int i = 0; i < p.length; i++) {
            p[i][0] = fractions[i][0] * W;
            p[i][1] = fractions[i][1] * H;
        }
        return p;
    }

    /** Réduit puis tourne les coins autour du centre de la photo. */
    static double[][] pivoter(double[][] coins, double degres, double facteur) {
        double a = Math.toRadians(degres);
        double cx = W / 2.0, cy = H / 2.0;
        double[][] out = new double[coins.length][2];
        for (int i = 0; i < coins.length; i++) {
            double x = (coins[i][0] - cx) * facteur;
            double y = (coins[i][1] - cy) * facteur;
            out[i][0] = cx + x * Math.cos(a) - y * Math.sin(a);
            out[i][1] = cy + x * Math.sin(a) + y * Math.cos(a);
        }
        return out;
    }

    /** Position exacte des 4 repères dans la photo, d'après la transformation qui a fabriqué la photo. */
    static double[][] reperesPhoto(double[] pageVersPhoto) {
        double[][] page = Redresseur.centresReperesPage();
        double[][] out = new double[4][];
        for (int i = 0; i < 4; i++) {
            out[i] = Homographie.appliquer(pageVersPhoto, page[i][0], page[i][1]);
        }
        return out;
    }

    static double[][] bruiter(double[][] pts, double sigma, Random alea) {
        double[][] out = new double[pts.length][2];
        for (int i = 0; i < pts.length; i++) {
            out[i][0] = pts[i][0] + alea.nextGaussian() * sigma;
            out[i][1] = pts[i][1] + alea.nextGaussian() * sigma;
        }
        return out;
    }

    static void testerHomographie() {
        // Cas dont on connaît la réponse : (x, y) -> (2x + 10, 3y + 5)
        double[][] src = { { 0, 0 }, { 100, 0 }, { 100, 100 }, { 0, 100 } };
        double[][] dst = { { 10, 5 }, { 210, 5 }, { 210, 305 }, { 10, 305 } };
        double[] p = Homographie.appliquer(Homographie.calculer(src, dst), 40, 70);
        verifier("homographie simple : (40 ; 70) -> (90 ; 215)",
                Math.abs(p[0] - 90) < 1e-6 && Math.abs(p[1] - 215) < 1e-6);

        // Aller-retour sur une vraie perspective
        double[][] quad = { { 120, 80 }, { 2000, 150 }, { 2200, 2700 }, { 60, 2500 } };
        double[] aller = Homographie.calculer(src, quad);
        double[] retour = Homographie.calculer(quad, src);
        double[] m = Homographie.appliquer(aller, 33, 77);
        double[] q = Homographie.appliquer(retour, m[0], m[1]);
        verifier("aller-retour sur une perspective",
                Math.abs(q[0] - 33) < 1e-6 && Math.abs(q[1] - 77) < 1e-6);
    }

    static void verifier(String nom, boolean ok) {
        System.out.println((ok ? "OK      " : "ÉCHEC   ") + nom);
    }
}