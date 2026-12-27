<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="fr">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Scanner une copie · SKANEO</title>
    <link rel="stylesheet" href="assets/css/scan-copie.css">
    <script defer src="assets/js/capture-camera.js"></script>
    <script defer src="assets/js/scan-copie.js"></script>
</head>
<body>
<header>
    <strong>SKANEO</strong>
    <h1>Scanner une copie</h1>
</header>
<main>
    <section aria-label="Caméra">
        <div class="preview">
            <video id="camera" autoplay muted playsinline hidden></video>
            <div class="guide" aria-hidden="true"></div>
            <img id="photo" alt="Première page à vérifier" hidden>
            <div id="start">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 6h4l2-3h6l2 3h4a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H3a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1Z"/><circle cx="12" cy="13" r="4"/></svg>
                <button id="open" type="button">Activer la caméra</button>
            </div>
        </div>
        <p>Cadrez la page entière avec les quatre repères, le QR code et la grille de notes.</p>
        <div class="actions">
            <!-- Référence attendue par le script caméra existant. -->
            <input type="hidden" id="capture">
            <button id="reset" type="button" hidden>Recommencer</button>
            <button id="upload" type="button">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 16V3m-5 5 5-5 5 5M4 15v5h16v-5"/></svg>Importer une photo
            </button>
            <input type="file" id="file" accept="image/jpeg,image/png" hidden>
        </div>
        <p id="cameraError" role="alert"></p>
    </section>
    <section>
        <h2>Vérification</h2>
        <form id="check">
            <label for="token">Code de la copie (QR)</label>
            <input id="token" name="jeton" placeholder="En attente du scan" readonly required>
            <div class="row">Confiance <output id="confidence">En attente</output></div>
            <label for="grade">Note à valider</label>
            <div class="grade"><input id="grade" name="note" type="number" min="1" max="20" step="1" placeholder="—" required disabled> / 20</div>
            <p>Corrigez la note si nécessaire.</p>
            <p id="status" role="status">En attente d’une copie scannée ou importée.</p>
            <button id="save" disabled>Valider la note</button>
        </form>
    </section>
</main>
</body>
</html>
