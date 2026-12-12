//Ceci est un fichier de test
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import copies.vision.LecteurQr;
import copies.vision.OutilsImage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

public class TestAnalyseurCopie {

    public static void main(String[] args) throws Exception
    {
        Path dossier = Path.of("test/images");
        Files.createDirectories(dossier);

        // 1) Générer un QR avec un jeton aléatoire
        String jeton = UUID.randomUUID().toString();
        BitMatrix matrice = new QRCodeWriter().encode(jeton, BarcodeFormat.QR_CODE, 400, 400,
                Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M));
        MatrixToImageWriter.writeToPath(matrice, "PNG", dossier.resolve("qr-genere.png"));
        System.out.println("Jeton généré : " + jeton);

        // 2) Lire toutes les images du dossier
        LecteurQr lecteur = new LecteurQr();
        File[] fichiers = dossier.toFile().listFiles((d, nom) -> nom.matches("(?i).+\\.(png|jpg|jpeg|svg)"));
        if (fichiers == null)
        {
        	return;
        }

        for (File f : fichiers)
        {
            BufferedImage image = ImageIO.read(f);
            if (image == null)
            {
                System.out.println(f.getName() + " : format non reconnu");
                continue;
            }
            int[][] gris = OutilsImage.versMatriceGris(image);
            System.out.printf("%s : %dx%d px, luminosité moyenne %.1f%n", f.getName(), image.getWidth(), image.getHeight(), OutilsImage.moyenne(gris));

            var lecture = lecteur.lire(image);
            System.out.println("   QR : " + lecture.map(l -> l.texte()).orElse("(illisible)"));
        }
    }
}