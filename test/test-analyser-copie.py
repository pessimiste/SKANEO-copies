import base64
import json
import struct
import sys
import urllib.error
import urllib.request
import zlib


def png(largeur=1, hauteur=1):
    def bloc(nom, contenu):
        return (struct.pack("!I", len(contenu)) + nom + contenu
                + struct.pack("!I", zlib.crc32(nom + contenu)))

    entete = struct.pack("!IIBBBBB", largeur, hauteur, 8, 2, 0, 0, 0)
    return (b"\x89PNG\r\n\x1a\n" + bloc(b"IHDR", entete)
            + bloc(b"IDAT", zlib.compress(b"\x00\xff\xff\xff")) + bloc(b"IEND", b""))


JPEG = base64.b64decode(
    "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAgGBgcGBQgHBwcJCQgKDBQNDAsLDBkSEw8UHRofHh0a"
    "HBwgJC4nICIsIxwcKDcpLDAxNDQ0Hyc5PTgyPC4zNDL/2wBDAQkJCQwLDBgNDRgyIRwhMjIyMjIy"
    "MjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjL/wAARCAABAAEDASIAAhEB"
    "AxEB/8QAHwAAAQUBAQEBAQEAAAAAAAAAAAECAwQFBgcICQoL/8QAtRAAAgEDAwIEAwUFBAQAAAF9AQID"
    "AAQRBRIhMUEGE1FhByJxFDKBkaEII0KxwRVS0fAkM2JyggkKFhcYGRolJicoKSo0NTY3ODk6Q0RF"
    "RkdISUpTVFVWV1hZWmNkZWZnaGlqc3R1dnd4eXqDhIWGh4iJipKTlJWWl5iZmqKjpKWmp6ipqrKz"
    "tLW2t7i5usLDxMXGx8jJytLT1NXW19jZ2uHi4+Tl5ufo6erx8vP09fb3+Pn6/8QAHwEAAwEBAQEB"
    "AQEBAQAAAAAAAAECAwQFBgcICQoL/8QAtREAAgECBAQDBAcFBAQAAQJ3AAECAxEEBSExBhJBUQdhcRMi"
    "MoEIFEKRobHBCSMzUvAVYnLRChYkNOEl8RcYGRomJygpKjU2Nzg5OkNERUZHSElKU1RVVldYWVpjZGVm"
    "Z2hpanN0dXZ3eHl6goOEhYaHiImKkpOUlZaXmJmaoqOkpaanqKmqsrO0tba3uLm6wsPExcbHyMnK0tPU"
    "1dbX2Nna4uPk5ebn6Onq8vP09fb3+Pn6/9oADAMBAAIRAxEAPwD3+iiigD//2Q==")


def multipart(image):
    contenu = b""
    if image is not None:
        contenu = (b'--skaneo-test\r\nContent-Disposition: form-data; name="image"; '
                   b'filename="copie.png"\r\nContent-Type: image/png\r\n\r\n'
                   + image + b"\r\n")
    return contenu + b"--skaneo-test--\r\n"


def verifier(url, nom, attendu, corps=None, type_corps=None, methode="POST"):
    entetes = {"Content-Type": type_corps} if type_corps else {}
    requete = urllib.request.Request(url, data=corps, headers=entetes, method=methode)
    try:
        reponse = urllib.request.urlopen(requete, timeout=15)
    except urllib.error.HTTPError as erreur:
        reponse = erreur
    with reponse:
        assert reponse.status == attendu, (nom, reponse.status, reponse.read())
        assert reponse.headers.get_content_type() == "application/json", nom
        assert reponse.headers.get_content_charset() == "utf-8", nom
        assert reponse.headers["Cache-Control"] == "no-store", nom
        resultat = json.loads(reponse.read().decode("utf-8"))
    if attendu == 200:
        assert resultat["simule"] is True, nom
        assert resultat["jeton"] == "DEMO-COPIE", nom
        assert resultat["note"] == 14, nom
        assert resultat["confiance"] == "FAIBLE", nom
        assert "Simulation" in resultat["message"], nom
    else:
        assert resultat["jeton"] is None and resultat["note"] is None, nom
        assert resultat["confiance"] == "ECHEC" and resultat["message"], nom
    print("OK", nom)


if __name__ == "__main__":
    contexte = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080/SKANEO-copies"
    url = contexte.rstrip("/") + "/copies/analyser"
    for nom, image, statut in [
        ("PNG valide", png(), 200),
        ("JPEG valide", JPEG, 200),
        ("Champ image manquant", None, 400),
        ("Fichier vide", b"", 400),
        ("Texte déclaré image/png", b"ceci est du texte", 415),
        ("Format GIF", b"GIF89a" + bytes(30), 415),
        ("PNG tronqué", png()[:40], 400),
        ("Résolution excessive", png(6000, 6000), 413),
        ("Fichier supérieur à 10 Mio", b"x" * (10 * 1024 * 1024 + 1), 413),
    ]:
        verifier(url, nom, statut, multipart(image), "multipart/form-data; boundary=skaneo-test")
    verifier(url, "Corps JSON refusé", 415, b"{}", "application/json")
    verifier(url, "Multipart invalide", 400, b"incomplet",
             "multipart/form-data; boundary=skaneo-test")
    verifier(url, "GET refusé", 405, methode="GET")
