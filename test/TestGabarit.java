import copies.vision.GabaritFeuille;
import copies.vision.LecteurQr;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.nio.file.*;

public class TestGabarit {

    public static void main(String[] args) throws Exception {
        Path entree = Path.of(args.length == 0
                ? "test/images/feuille-note14.png"
                : args[0]);

        if (!Files.isRegularFile(entree)) {
            throw new IllegalArgumentException(
                    "Fichier absent : " + entree.toAbsolutePath());
        }

        var image = ImageIO.read(entree.toFile());

        if (image == null) {
            throw new IllegalArgumentException(
                    "Utiliser un PNG ou un JPEG, pas un PDF ni un SVG");
        }

        double e = image.getWidth() / GabaritFeuille.LARGEUR_MM;
        double ey = image.getHeight() / GabaritFeuille.HAUTEUR_MM;

        // Petite tolérance pour l'arrondi des dimensions lors de l'export.
        if (Math.abs(e - ey) / e > 0.002) {
            throw new IllegalArgumentException(
                    "Image attendue : page A4 complète, sans déformation");
        }

        // Lire avant de dessiner les rectangles de contrôle.
        var lecture = new LecteurQr().lire(image);

        System.out.println(
                "QR : " + lecture.map(l -> l.texte()).orElse("illisible"));

        System.out.printf(
                "%s : %dx%d px, %.3f px/mm%n",
                GabaritFeuille.IDENTIFIANT,
                image.getWidth(),
                image.getHeight(),
                e);

        System.out.println(
                "Case 14 en pixels : "
                + GabaritFeuille.enPixels(
                        GabaritFeuille.caseNote(14), e));

        var g = image.createGraphics();

        try {
            g.setStroke(new BasicStroke(3));

            // Rouge : les 20 cases.
            g.setColor(Color.RED);

            for (int n = 1; n <= 20; n++) {
                g.draw(GabaritFeuille.enPixels(
                        GabaritFeuille.caseNote(n), e));
            }

            // Bleu : l'image du QR, marge comprise.
            g.setColor(Color.BLUE);

            g.draw(GabaritFeuille.enPixels(
                    GabaritFeuille.zoneQr(), e));

            // Vert : les quatre repères.
            g.setColor(new Color(0, 150, 0));

            for (int i = 0; i < 4; i++) {
                g.draw(GabaritFeuille.enPixels(
                        GabaritFeuille.repere(i), e));
            }
        } finally {
            g.dispose();
        }

        Path sortie = Path.of("test/sortie/verif-gabarit.png");

        Files.createDirectories(sortie.getParent());
        ImageIO.write(image, "PNG", sortie.toFile());

        System.out.println("À ouvrir : " + sortie.toAbsolutePath());
    }
}