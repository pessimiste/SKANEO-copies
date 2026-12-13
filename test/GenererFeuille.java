import copies.vision.GabaritFeuille;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

public class GenererFeuille {

    public static void main(String[] args) throws Exception {
        byte[] octets = new byte[32];
        new SecureRandom().nextBytes(octets);

        String jeton = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(octets);

        Path dossier = Path.of("test/images");
        Files.createDirectories(dossier);

        ecrire(dossier.resolve("feuille-vierge.png"), jeton, null);
        ecrire(dossier.resolve("feuille-note14.png"), jeton, 14);

        System.out.println("Jeton de TEST : " + jeton);
    }

    private static void ecrire(
            Path fichier, String jeton, Integer note) throws Exception {

        var image = new BufferedImage(
                GabaritFeuille.LARGEUR_PX,
                GabaritFeuille.HAUTEUR_PX,
                BufferedImage.TYPE_INT_RGB);

        Graphics2D g = image.createGraphics();

        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, image.getWidth(), image.getHeight());

            g.setColor(Color.BLACK);
            double e = GabaritFeuille.PX_PAR_MM;

            // Les quatre repères.
            for (int i = 0; i < 4; i++) {
                g.fill(GabaritFeuille.enPixels(
                        GabaritFeuille.repere(i), e));
            }

            // QR : le jeton seul, avec une marge blanche de 4 modules.
            var zone = GabaritFeuille.enPixels(
                    GabaritFeuille.zoneQr(), e);

            var matrice = new QRCodeWriter().encode(
                    jeton,
                    BarcodeFormat.QR_CODE,
                    (int) zone.width,
                    (int) zone.height,
                    Map.of(
                            EncodeHintType.MARGIN, 4,
                            EncodeHintType.ERROR_CORRECTION,
                            ErrorCorrectionLevel.M));

            g.drawImage(
                    MatrixToImageWriter.toBufferedImage(matrice),
                    (int) zone.x,
                    (int) zone.y,
                    null);

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g.setFont(new Font(
                    "SansSerif", Font.PLAIN, (int) (3.5 * e)));

            g.drawString(
                    GabaritFeuille.IDENTIFIANT + " - TEST",
                    (float) (GabaritFeuille.GRILLE_X_MM * e),
                    240);

            g.drawString(
                    "Note sur 20 : entourer un seul nombre",
                    (float) (GabaritFeuille.GRILLE_X_MM * e),
                    (float) ((GabaritFeuille.GRILLE_Y_MM - 5) * e));

            // Grille et nombres.
            g.setFont(new Font(
                    "SansSerif", Font.PLAIN, (int) (6.5 * e)));

            g.setStroke(new BasicStroke((float) (0.3 * e)));

            for (int n = 1; n <= 20; n++) {
                var r = GabaritFeuille.enPixels(
                        GabaritFeuille.caseNote(n), e);

                // Le trait reste à l'intérieur du rectangle de la case.
                double demiTrait = 0.15 * e;

                g.draw(new Rectangle2D.Double(
                        r.x + demiTrait,
                        r.y + demiTrait,
                        r.width - 2 * demiTrait,
                        r.height - 2 * demiTrait));

                String texte = Integer.toString(n);
                FontMetrics fm = g.getFontMetrics();

                float x = (float) (
                        r.getCenterX() - fm.stringWidth(texte) / 2.0);

                float y = (float) (
                        r.getCenterY()
                        + (fm.getAscent() - fm.getDescent()) / 2.0);

                g.drawString(texte, x, y);
            }

            // Cercle artificiel pour les prochains exercices.
            if (note != null) {
                var r = GabaritFeuille.enPixels(
                        GabaritFeuille.caseNote(note), e);

                g.setColor(new Color(25, 40, 150));
                g.setStroke(new BasicStroke((float) (0.7 * e)));

                g.draw(new Ellipse2D.Double(
                        r.getCenterX() - 6 * e,
                        r.getCenterY() - 5.5 * e,
                        12 * e,
                        11 * e));
            }
        } finally {
            g.dispose();
        }

        ImageIO.write(image, "PNG", fichier.toFile());
        System.out.println("Créé : " + fichier);
    }
}