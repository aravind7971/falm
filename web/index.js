
const canvas = document.getElementById('canvas');
const ctx = canvas.getContext('2d');
const stats = document.getElementById('stats');
const overlay = document.getElementById('overlay');
const b64El = document.getElementById('b64');
const wEl = document.getElementById('w');
const hEl = document.getElementById('h');
const fpsEl = document.getElementById('fps');
const applyBtn = document.getElementById('apply');
const clearBtn = document.getElementById('clear');
const fileEl = document.getElementById('file');
const dropEl = document.getElementById('drop');
const urlEl = document.getElementById('url');
const loadUrlBtn = document.getElementById('loadUrl');
const fitModeEl = document.getElementById('fitMode');
const zoomEl = document.getElementById('zoom');
const zoomValEl = document.getElementById('zoomVal');
const copyB64Btn = document.getElementById('copyB64');

let lastBase64 = '';
let lastDims = { width: 0, height: 0 };
let lastDrawTs = 0;
function drawImageToCanvas(base64, width, height) {
    lastBase64 = base64; lastDims = { width, height };
    const img = new Image();
    img.onload = () => {
        const mode = fitModeEl?.value || 'fit';
        const zoom = (parseInt(zoomEl?.value || '100', 10) || 100) / 100;
        const viewW = canvas.clientWidth || canvas.parentElement.clientWidth;
        const viewH = canvas.clientHeight || canvas.parentElement.clientHeight || 400;
        canvas.width = Math.max(1, Math.floor(viewW));
        canvas.height = Math.max(1, Math.floor(viewH));
        ctx.clearRect(0, 0, canvas.width, canvas.height);

        let drawW = img.width * zoom;
        let drawH = img.height * zoom;
        if (mode === 'fit') {
            const s = Math.min(canvas.width / drawW, canvas.height / drawH);
            drawW *= s; drawH *= s;
        } else if (mode === 'fill') {
            const s = Math.max(canvas.width / drawW, canvas.height / drawH);
            drawW *= s; drawH *= s;
        }
        const dx = (canvas.width - drawW) / 2;
        const dy = (canvas.height - drawH) / 2;
        ctx.imageSmoothingEnabled = true;
        ctx.imageSmoothingQuality = 'high';
        ctx.drawImage(img, 0, 0, img.width, img.height, dx, dy, drawW, drawH);

        const now = performance.now();
        const delta = now - (lastDrawTs || now);
        lastDrawTs = now;
        const fps = delta > 0 && delta < 1000 ? (1000 / delta) : undefined;
        const fpsText = typeof fps === 'number' ? fps.toFixed(0) : '--';
        stats.innerText = `FPS: ${fpsText} | Resolution: ${width}x${height}`;
        overlay.textContent = `${width}×${height}${fps ? ` @ ${fpsText} fps` : ''}`;
    };
    img.src = 'data:image/png;base64,' + base64;
}

function updateViewer(info) {
    drawImageToCanvas(info.base64, info.width, info.height);
    const fpsText = typeof info.fps === 'number' ? info.fps.toFixed(0) : '--';
    stats.innerText = `FPS: ${fpsText} | Resolution: ${info.width}x${info.height}`;
    overlay.textContent = `${info.width}×${info.height}${info.fps ? ` @ ${fpsText} fps` : ''}`;
}

// 1x1 transparent PNG base64 for demo
const sample = 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMB/ebL2wAAAABJRU5ErkJggg==';
if (sample) {
    updateViewer({ base64: sample, width: 1, height: 1, fps: 30 });
} else {
    // no-op
}

// Expose a simple global to update from console
window.showFrame = (base64, width = 640, height = 480, fps) => {
    updateViewer({ base64, width, height, fps });
};

applyBtn?.addEventListener('click', () => {
    const base64 = (b64El?.value || '').trim().replace(/\s+/g, '');
    const width = parseInt(wEl?.value || '0', 10) || 0;
    const height = parseInt(hEl?.value || '0', 10) || 0;
    const fpsRaw = parseInt(fpsEl?.value || '0', 10);
    const fps = Number.isFinite(fpsRaw) && fpsRaw > 0 ? fpsRaw : undefined;
    if (!base64) {
        alert('Please paste a base64 string.');
        return;
    }
    if (width <= 0 || height <= 0) {
        alert('Width and Height must be positive integers.');
        return;
    }
    try {
        // quick sanity check: base64 decodes
        atob(base64.slice(0, 100));
    } catch (e) {
        alert('Invalid base64 string.');
        return;
    }
    updateViewer({ base64, width, height, fps });
});

clearBtn?.addEventListener('click', () => {
    if (b64El) b64El.value = '';
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    stats.innerText = 'FPS: -- | Resolution: --';
    overlay.textContent = '--';
});

fileEl?.addEventListener('change', async (e) => {
    const f = e.target.files && e.target.files[0];
    if (!f) return;
    const arr = await f.arrayBuffer();
    const base64 = btoa(String.fromCharCode(...new Uint8Array(arr)));
    updateViewer({ base64, width: 640, height: 480 });
});

['dragenter','dragover'].forEach(evt => dropEl?.addEventListener(evt, (e) => {
    e.preventDefault();
    dropEl.classList.add('drag');
}));
;['dragleave','drop'].forEach(evt => dropEl?.addEventListener(evt, (e) => {
    e.preventDefault();
    dropEl.classList.remove('drag');
}));
dropEl?.addEventListener('drop', async (e) => {
    const dt = e.dataTransfer;
    if (!dt || !dt.files || !dt.files[0]) return;
    const f = dt.files[0];
    const arr = await f.arrayBuffer();
    const base64 = btoa(String.fromCharCode(...new Uint8Array(arr)));
    updateViewer({ base64, width: 640, height: 480 });
});

loadUrlBtn?.addEventListener('click', async () => {
    const url = (urlEl?.value || '').trim();
    if (!url) return;
    try {
        const res = await fetch(url);
        const blob = await res.blob();
        const arr = await blob.arrayBuffer();
        const base64 = btoa(String.fromCharCode(...new Uint8Array(arr)));
        updateViewer({ base64, width: 640, height: 480 });
    } catch (e) {
        console.error('URL load failed', e);
        alert('Failed to load image from URL. Check CORS or the URL.');
    }
});

fitModeEl?.addEventListener('change', () => {
    if (lastBase64) drawImageToCanvas(lastBase64, lastDims.width, lastDims.height);
});
zoomEl?.addEventListener('input', () => {
    const val = parseInt(zoomEl.value || '100', 10) || 100;
    if (zoomValEl) zoomValEl.textContent = `${val}%`;
    if (lastBase64) drawImageToCanvas(lastBase64, lastDims.width, lastDims.height);
});

copyB64Btn?.addEventListener('click', async () => {
    if (!lastBase64) return;
    try {
        await navigator.clipboard.writeText(lastBase64);
        copyB64Btn.textContent = 'Copied!';
        setTimeout(() => (copyB64Btn.textContent = 'Copy current base64'), 1200);
    } catch (e) {
        console.error('clipboard failed', e);
    }
});


