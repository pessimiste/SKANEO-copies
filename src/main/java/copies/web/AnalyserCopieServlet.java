package copies.web;

import copies.model.ResultatAnalyse;
import copies.vision.AnalyseurCopie;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;

@WebServlet("/copies/analyser")
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 11 * 1024 * 1024)
public class AnalyserCopieServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final long MAX_PIXELS = 24_000_000;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String type = req.getContentType();
        if (type == null || !"multipart/form-data".equalsIgnoreCase(type.split(";", 2)[0].trim())) {
            erreur(resp, 415, "Envoyez l’image dans le champ multipart image.");
            return;
        }

        BufferedImage image;
        try {
            Part fichier = req.getPart("image");
            if (fichier == null || fichier.getSize() == 0) {
                erreur(resp, 400, "L’image de la copie est manquante ou vide.");
                return;
            }
            image = lireImage(fichier);
        } catch (ImageInvalideException e) {
            erreur(resp, e.statut, e.getMessage());
            return;
        } catch (IllegalStateException e) {
            erreur(resp, 413, "L’image dépasse la limite de 10 Mio ou la requête dépasse 11 Mio.");
            return;
        } catch (IOException | ServletException e) {
            erreur(resp, 400, "L’image ou la requête est illisible. Réessayez avec une image JPEG ou PNG.");
            return;
        }

        ResultatAnalyse resultat;
        try {
            var methode = AnalyseurCopie.class.getMethod("analyser", BufferedImage.class);
            resultat = (ResultatAnalyse) methode.invoke(new AnalyseurCopie(), image);
            if (resultat == null) {
                throw new IllegalStateException("L’analyseur n’a renvoyé aucun résultat.");
            }
        } catch (NoSuchMethodException e) {
            erreur(resp, 503, "Le service d’analyse n’est pas encore disponible.");
            return;
        } catch (ReflectiveOperationException | RuntimeException e) {
            log("Échec de l’analyse de la copie", e);
            erreur(resp, 500, "L’analyse a échoué. Aucune note n’a été enregistrée.");
            return;
        }

        json(resp, 200, "{\"jeton\":" + chaine(resultat.jeton())
                + ",\"note\":" + resultat.note()
                + ",\"confiance\":" + chaine(resultat.confiance() == null ? null : resultat.confiance().name())
                + ",\"message\":" + chaine(resultat.message()) + "}");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setHeader("Allow", "POST");
        erreur(resp, 405, "Utilisez POST avec l’image de la copie.");
    }

    private static BufferedImage lireImage(Part fichier) throws IOException, ImageInvalideException {
        try (InputStream flux = fichier.getInputStream();
             ImageInputStream entree = new MemoryCacheImageInputStream(flux)) {
            Iterator<ImageReader> lecteurs = ImageIO.getImageReaders(entree);
            if (!lecteurs.hasNext()) {
                throw new ImageInvalideException(415, "Format non reconnu. Utilisez une image JPEG ou PNG.");
            }
            ImageReader lecteur = lecteurs.next();
            try {
                String format = lecteur.getFormatName();
                if (!"JPEG".equalsIgnoreCase(format) && !"PNG".equalsIgnoreCase(format)) {
                    throw new ImageInvalideException(415, "Seules les images JPEG et PNG sont acceptées.");
                }
                lecteur.setInput(entree, true, true);
                int largeur = lecteur.getWidth(0);
                int hauteur = lecteur.getHeight(0);
                if (largeur <= 0 || hauteur <= 0) {
                    throw new ImageInvalideException(400, "Les dimensions de l’image sont invalides.");
                }
                if ((long) largeur * hauteur > MAX_PIXELS) {
                    throw new ImageInvalideException(413, "L’image dépasse 24 millions de pixels. Réduisez sa résolution.");
                }
                BufferedImage image = lecteur.read(0);
                if (image == null) {
                    throw new ImageInvalideException(400, "L’image est illisible.");
                }
                return image;
            } finally {
                lecteur.dispose();
            }
        }
    }

    private static void erreur(HttpServletResponse resp, int statut, String message) throws IOException {
        json(resp, statut, "{\"jeton\":null,\"note\":null,\"confiance\":\"ECHEC\",\"message\":"
                + chaine(message) + "}");
    }

    private static void json(HttpServletResponse resp, int statut, String contenu) throws IOException {
        resp.setStatus(statut);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write(contenu);
    }

    private static String chaine(String texte) {
        if (texte == null) return "null";
        StringBuilder json = new StringBuilder("\"");
        for (int i = 0; i < texte.length(); i++) {
            char c = texte.charAt(i);
            switch (c) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                default -> {
                    if (c < 0x20) json.append(String.format("\\u%04x", (int) c));
                    else json.append(c);
                }
            }
        }
        return json.append('"').toString();
    }

    private static class ImageInvalideException extends Exception {
        private static final long serialVersionUID = 1L;
        final int statut;

        ImageInvalideException(int statut, String message) {
            super(message);
            this.statut = statut;
        }
    }
}
