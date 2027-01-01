package copies.web;

import copies.dao.ConnexionBd;

import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

@WebServlet("/copies/valider")
@MultipartConfig(maxFileSize = 8192, maxRequestSize = 8192)
public class ValiderCopieServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String type = req.getContentType();
        type = type == null ? "" : type.split(";", 2)[0].trim();
        if (!"application/x-www-form-urlencoded".equalsIgnoreCase(type)
                && !"multipart/form-data".equalsIgnoreCase(type)) {
            erreur(resp, 415, "Envoyez le jeton et la note dans un formulaire.");
            return;
        }
        if (req.getContentLengthLong() > 8192) {
            erreur(resp, 413, "Le formulaire dépasse la taille autorisée.");
            return;
        }

        String jeton;
        int note;
        try {
            req.setCharacterEncoding("UTF-8");
            String[] jetons = req.getParameterValues("jeton");
            String[] notes = req.getParameterValues("note");
            if (jetons == null || jetons.length != 1 || notes == null || notes.length != 1) {
                erreur(resp, 400, "Un jeton et une note sont nécessaires.");
                return;
            }
            jeton = jetons[0];
            if (!jeton.matches("[A-Za-z0-9_-]{43}")) {
                erreur(resp, 400, "Le format du jeton QR est invalide.");
                return;
            }
            note = Integer.parseInt(notes[0]);
            if (note < 1 || note > 20) {
                erreur(resp, 400, "La note doit être un entier compris entre 1 et 20.");
                return;
            }
        } catch (NumberFormatException e) {
            erreur(resp, 400, "La note doit être un entier compris entre 1 et 20.");
            return;
        } catch (IllegalStateException e) {
            erreur(resp, 413, "Le formulaire dépasse la taille autorisée.");
            return;
        } catch (IllegalArgumentException e) {
            erreur(resp, 400, "Le formulaire de validation est illisible.");
            return;
        }

        byte[] empreinte;
        try {
            empreinte = MessageDigest.getInstance("SHA-256").digest(jeton.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            log("SHA-256 indisponible", e);
            erreur(resp, 500, "Le service de validation est indisponible.");
            return;
        }

        String resultat;
        try (Connection connexion = ConnexionBd.getConnection()) {
            connexion.setAutoCommit(false);
            try {
                resultat = enregistrer(connexion, empreinte, note);
                connexion.commit();
            } catch (SQLException | Refus | RuntimeException e) {
                try {
                    connexion.rollback();
                } catch (SQLException annulation) {
                    e.addSuppressed(annulation);
                }
                throw e;
            }
        } catch (Refus e) {
            erreur(resp, e.statut, e.getMessage());
            return;
        } catch (SQLException e) {
            log("Échec de l’enregistrement de la note", e);
            erreur(resp, 503, "Enregistrement non confirmé. Vérifiez la copie avant de réessayer.");
            return;
        } catch (RuntimeException e) {
            log("Échec de la validation de la note", e);
            erreur(resp, 500, "Le service de validation est indisponible.");
            return;
        }
        json(resp, 201, resultat);
    }

    private static String enregistrer(Connection connexion, byte[] empreinte, int note)
            throws SQLException, Refus {
        long copieId;
        String statut;
        String recherche = "SELECT id, statut FROM copie_examen WHERE token_hash = ? FOR UPDATE";
        try (PreparedStatement requete = connexion.prepareStatement(recherche)) {
            requete.setBytes(1, empreinte);
            try (ResultSet copie = requete.executeQuery()) {
                if (!copie.next()) {
                    throw new Refus(404, "QR inconnu ou remplacé. Reprenez le scan de la copie.");
                }
                copieId = copie.getLong("id");
                statut = copie.getString("statut");
            }
        }
        if ("CORRIGEE".equals(statut)) {
            throw new Refus(409, "Cette copie est déjà corrigée. Aucune nouvelle note enregistrée.");
        }
        if (!"IMPRIMEE".equals(statut) && !"RENDUE".equals(statut)) {
            throw new Refus(409, "L’impression de cette copie doit être confirmée avant sa correction.");
        }

        String insertion = """
                INSERT INTO notes (num_inscription, code_matiere, valeur_note,
                                   coefficient, session_ou_type, date_evaluation)
                SELECT c.num_inscription, e.code_matiere, ?,
                       m.coefficient, LEFT(e.session_examen, 30), e.date_examen
                FROM copie_examen c
                JOIN examens e ON e.id = c.examen_id
                JOIN matieres m ON m.code_matiere = e.code_matiere
                WHERE c.id = ?
                """;
        long noteId;
        try (PreparedStatement requete = connexion.prepareStatement(insertion, Statement.RETURN_GENERATED_KEYS)) {
            requete.setInt(1, note);
            requete.setLong(2, copieId);
            if (requete.executeUpdate() != 1) {
                throw new SQLException("La note n’a pas été insérée.");
            }
            try (ResultSet cles = requete.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw new SQLException("Identifiant de note manquant.");
                }
                noteId = cles.getLong(1);
            }
        }
        try (PreparedStatement requete = connexion.prepareStatement(
                "UPDATE copie_examen SET statut = 'CORRIGEE' WHERE id = ?")) {
            requete.setLong(1, copieId);
            if (requete.executeUpdate() != 1) {
                throw new SQLException("Le statut de la copie n’a pas été mis à jour.");
            }
        }
        return "{\"copieId\":" + copieId + ",\"noteId\":" + noteId
                + ",\"note\":" + note + ",\"statut\":\"CORRIGEE\",\"message\":\"Note enregistrée.\"}";
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setHeader("Allow", "POST");
        erreur(resp, 405, "Utilisez POST avec le jeton et la note confirmée.");
    }

    private static void erreur(HttpServletResponse resp, int statut, String message) throws IOException {
        json(resp, statut, "{\"message\":\"" + message + "\"}");
    }

    private static void json(HttpServletResponse resp, int statut, String contenu) throws IOException {
        resp.setStatus(statut);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write(contenu);
    }

    private static class Refus extends Exception {
        private static final long serialVersionUID = 1L;
        final int statut;

        Refus(int statut, String message) {
            super(message);
            this.statut = statut;
        }
    }
}
