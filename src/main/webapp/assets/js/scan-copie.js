(() => {
    const byId = id => document.getElementById(id);
    const form = byId('check');
    const grade = byId('grade');
    const token = byId('token');
    const photo = byId('photo');
    const file = byId('file');
    const initialMessage = byId('status').textContent;
    let image, request, enregistrement = false;

    function message(text, error = false) {
        byId('status').textContent = text;
        byId('status').classList.toggle('error', error);
    }

    function reset() {
        request?.abort();
        document.dispatchEvent(new Event('camera:stop'));
        if (image) URL.revokeObjectURL(photo.src);
        image = null;
        photo.removeAttribute('src');
        photo.hidden = byId('reset').hidden = true;
        byId('start').hidden = false;
        byId('reset').textContent = 'Recommencer';
        form.reset();
        grade.disabled = byId('save').disabled = true;
        byId('confidence').textContent = 'En attente';
        message(initialMessage);
    }

    function checkGrade() {
        byId('save').disabled = grade.disabled || !grade.validity.valid || !token.value;
    }

    function post(action, signal) {
        const body = action === 'valider' ? new URLSearchParams(new FormData(form)) : new FormData();
        if (action === 'analyser') {
            body.append('image', image, image.type === 'image/png' ? 'copie.png' : 'copie.jpg');
        }
        return fetch('copies/' + action, { method: 'POST', body, signal });
    }

    async function analyse(blob) {
        if (enregistrement) return;
        reset();
        if (!['image/jpeg', 'image/png'].includes(blob.type)) {
            return message('Choisissez une photo JPEG ou PNG.', true);
        }
        image = blob;
        photo.src = URL.createObjectURL(blob);
        photo.hidden = byId('reset').hidden = false;
        byId('start').hidden = true;
        message('Analyse en cours…');
        request = new AbortController();
        const { signal } = request;
        try {
            await photo.decode();
            if (signal.aborted) return;
            const response = await post('analyser', signal);
            const result = await response.json();
            if (signal.aborted) return;
            if (!response.ok) {
                return message(result.message || 'L’analyse a échoué. Réessayez.', true);
            }
            const labels = { BONNE: 'Bonne', FAIBLE: 'Faible', ECHEC: 'Échec' };
            byId('confidence').textContent = labels[result.confiance] || 'Inconnue';
            token.value = typeof result.jeton === 'string' ? result.jeton.trim() : '';
            if (!token.value) return message(result.message || 'QR illisible. Reprenez la photo.', true);
            grade.disabled = false;
            grade.value = Number.isInteger(result.note) ? result.note : '';
            checkGrade();
            message(result.message || 'Vérifiez la note sur la photo avant de valider.', result.confiance !== 'BONNE');
        } catch {
            if (!signal.aborted) message(photo.naturalWidth ? 'Service d’analyse indisponible. Aucune note enregistrée.' : 'Image illisible. Choisissez une autre photo.', true);
        }
    }

    form.onsubmit = async event => {
        event.preventDefault();
        if (enregistrement || byId('save').disabled || !form.reportValidity()) return;
        enregistrement = true;
        byId('save').disabled = byId('upload').disabled = byId('reset').disabled = true;
        message('Enregistrement…');
        try {
            const response = post('valider');
            grade.disabled = true;
            const result = await response;
            const contenu = await result.json();
            if (!result.ok || result.redirected) {
                message(contenu.message || 'Enregistrement non confirmé. Vérifiez avant de réessayer.', true);
                if (result.status === 409) {
                    byId('reset').textContent = 'Copie suivante';
                } else {
                    grade.disabled = false;
                    checkGrade();
                }
                return;
            }
            message('Note enregistrée. Vous pouvez passer à la copie suivante.');
            byId('reset').textContent = 'Copie suivante';
        } catch {
            message('Enregistrement non confirmé. Vérifiez avant de réessayer.', true);
            grade.disabled = false;
            checkGrade();
        } finally {
            enregistrement = false;
            byId('upload').disabled = byId('reset').disabled = false;
        }
    };

    grade.oninput = checkGrade;
    byId('reset').onclick = reset;
    byId('upload').onclick = () => file.click();
    file.onchange = () => {
        if (file.files.length) analyse(file.files[0]);
        file.value = '';
    };
    document.addEventListener('camera:ouverte', () => { byId('reset').hidden = false; });
    document.addEventListener('copie:capturee', event => analyse(event.detail.blob));
    window.addEventListener('pageshow', event => { if (event.persisted) reset(); });
})();
