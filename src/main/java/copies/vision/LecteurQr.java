package copies.vision;

import com.google.zxing.Binarizer;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.ReaderException;
import com.google.zxing.Result;
import com.google.zxing.ResultPoint;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class LecteurQr
{
	/** Texte du QR, points de repérage (en pixels de l'image d'origine) et stratégie gagnante. */
    public record Lecture(String texte, List<double[]> points, String strategie) { }

    /** Largeurs essayées dans l'ordre ; 0 signifie « image d'origine ». */
    private static final int[] LARGEURS = { 0, 2000, 1600, 1280, 960, 640 };

    private static final Map<DecodeHintType, Object> INDICES = Map.of(
            DecodeHintType.TRY_HARDER, Boolean.TRUE,
            DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.QR_CODE),
            DecodeHintType.CHARACTER_SET, "UTF-8");

    /** Lecture normale : s'arrête à la première stratégie qui réussit. */
    public Optional<Lecture> lire(BufferedImage image)
    {
        return parcourir(image, null, true);
    }

    /** Teste TOUTES les stratégies et renvoie le résultat de chacune (pour comprendre un échec). */
    public List<String> diagnostiquer(BufferedImage image)
    {
        List<String> journal = new ArrayList<>();
        parcourir(image, journal, false);
        return journal;
    }
    
    private Optional<Lecture> parcourir(BufferedImage image, List<String> journal, boolean arreterAuPremier)
    {
        Optional<Lecture> premier = Optional.empty();
        int[][] gris = null;                                   // calculée une seule fois, si nécessaire

        for (int largeur : LARGEURS)
        {
            BufferedImage candidate;
            double echelle;
            if (largeur == 0)
            {
                candidate = image;
                echelle = 1.0;
            }
            else
            {
                if (largeur >= image.getWidth())
                {
                	continue;     // inutile d'agrandir
                }
                if (gris == null)
                {
                	gris = OutilsImage.versMatriceGris(image);
                }
                candidate = OutilsImage.depuisMatrice(OutilsImage.reduireParMoyenne(gris, largeur));
                echelle = image.getWidth() / (double) candidate.getWidth();
            }

            for (boolean locale : new boolean[] { true, false })
            {
                String nom = (largeur == 0 ? "image d'origine" : "réduite à " + largeur + " px")
                        + (locale ? ", binarisation locale" : ", binarisation globale");
                Optional<Lecture> r = essayer(candidate, locale, echelle, nom);

                if (journal != null)
                {
                	journal.add((r.isPresent() ? "LU      " : "échec   ") + nom);
                }
                if (r.isPresent())
                {
                    if (arreterAuPremier)
                    {
                    	return r;
                    }
                    if(premier.isEmpty())
                    {
                    	premier = r;
                    }
                }
            }
        }
        return (premier) ;
    }

    private Optional<Lecture> essayer(BufferedImage image, boolean locale, double echelle, String nom)
    {
        try
        {
            var source = new BufferedImageLuminanceSource(image);
            Binarizer binariseur = locale ? new HybridBinarizer(source) : new GlobalHistogramBinarizer(source);
            Result res = new QRCodeReader().decode(new BinaryBitmap(binariseur), INDICES);

            List<double[]> points = new ArrayList<>();
            if (res.getResultPoints() != null)
            {
                for (ResultPoint p : res.getResultPoints())
                {
                    points.add(new double[] { p.getX() * echelle, p.getY() * echelle });
                }
            }
            return Optional.of(new Lecture(res.getText(), points, nom));
        }
        catch (ReaderException e)
        {
            return Optional.empty();
        }
    }
}