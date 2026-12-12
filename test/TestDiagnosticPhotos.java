import copies.vision.LecteurQr;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;

public class TestDiagnosticPhotos
{

    public static void main(String[] args) throws Exception
    {
        File[] fichiers = new File("test/images").listFiles((d, n) -> n.matches("(?i).+\\.(png|jpg|jpeg)"));
        if (fichiers == null) return;
        Arrays.sort(fichiers);

        LecteurQr lecteur = new LecteurQr();
        for (File f : fichiers)
        {
            BufferedImage image = ImageIO.read(f);
            if (image == null) continue;
            System.out.println("=== " + f.getName() + " (" + image.getWidth() + "x" + image.getHeight() + ")");
            for (String ligne : lecteur.diagnostiquer(image))
            {
                System.out.println("   " + ligne);
            }
        }
    }
}