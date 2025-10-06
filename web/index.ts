const img = document.getElementById('frame') as HTMLImageElement;
const stats = document.getElementById('stats') as HTMLDivElement;

type FrameInfo = {
    base64: string;
    width: number;
    height: number;
    fps?: number;
};

function updateViewer(info: FrameInfo) {
    img.src = 'data:image/png;base64,' + info.base64;
    const fpsText = typeof info.fps === 'number' ? info.fps.toFixed(0) : '--';
    stats.innerText = `FPS: ${fpsText} | Resolution: ${info.width}x${info.height}`;
}

// Allow users to paste a base64 string for quick testing
window.addEventListener('paste', (e: ClipboardEvent) => {
    const text = e.clipboardData?.getData('text');
    if (!text) return;
    // Heuristics: if it's base64 image, try to show it
    if (/^[A-Za-z0-9+/=\n\r]+$/.test(text) && text.length > 100) {
        updateViewer({ base64: text.replace(/\s+/g, ''), width: 640, height: 480 });
    }
});

// Expose a simple global to update from console or mock
(window as any).showFrame = (base64: string, width = 640, height = 480, fps?: number) => {
    updateViewer({ base64, width, height, fps });
};

// Demo: if you have a sample string, set it here
const sample = '';
if (sample) {
    (window as any).showFrame(sample, 640, 480, 30);
} else {
    img.alt = 'Paste base64 here or call window.showFrame(base64, w, h, fps)';
}
