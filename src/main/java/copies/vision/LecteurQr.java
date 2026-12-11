package copies.vision;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.ReaderException;
import com.google.zxing.Result;
import com.google.zxing.ResultPoint;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class LecteurQr
{
    public record Lecture(String texte, List<double[]> points) { }

    private static final int LARGEUR_REDUITE = 1280;

    private static final Map<DecodeHintType, Object> INDICES = Map.of(
            DecodeHintType.TRY_HARDER, Boolean.TRUE,
            DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.QR_CODE),
            DecodeHintType.CHARACTER_SET, "UTF-8");

    /** Essaie d'abord l'image telle quelle, puis une version réduite si elle est très grande. */
    public Optional<Lecture> lire(BufferedImage image)
    {
        Optional<Lecture> resultat = essayer(image);
        if (resultat.isPresent() || image.getWidth() <= LARGEUR_REDUITE)
        {
            return resultat;
        }
        double echelle = image.getWidth() / (double) LARGEUR_REDUITE;
        BufferedImage reduite = OutilsImage.redimensionner(image, LARGEUR_REDUITE);
        return essayer(reduite).map(l -> remettreALEchelle(l, echelle));
    }

    private Optional<Lecture> essayer(BufferedImage image)
    {
        try {
            var source = new BufferedImageLuminanceSource(image);
            var bitmap = new BinaryBitmap(new HybridBinarizer(source));
            Result res = new QRCodeReader().decode(bitmap, INDICES);

            List<double[]> points = new ArrayList<>();
            if (res.getResultPoints() != null)
            {
                for (ResultPoint p : res.getResultPoints())
                {
                    points.add(new double[] { p.getX(), p.getY() });
                }
            }
            return Optional.of(new Lecture(res.getText(), points));
        }
        catch (ReaderException e)
        {
            return Optional.empty();
        }
    }

    /** Les coordonnées lues sur l'image réduite sont ramenées à la taille de l'image d'origine. */
    private Lecture remettreALEchelle(Lecture l, double echelle)
    {
        List<double[]> points = new ArrayList<>();
        for (double[] p : l.points())
        {
            points.add(new double[] { p[0] * echelle, p[1] * echelle });
        }
        return new Lecture(l.texte(), points);
    }
}