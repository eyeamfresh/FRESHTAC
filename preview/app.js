/* ==================== STATE ==================== */

const state = {
    theme: 'dark-midnight',
    esp32Ip: '192.168.4.1',
    connected: false,
    debugMode: false,
    topBarVisible: true,
    units: 'imperial',
    telemetry: { voltage: 13.0, temp: 17, elevation: 1240 },
    relayStates: [false, false, false, false, false, false, false, false],
    strobeActive: [false, false, false, false, false, false, false, false],
    configs: [
        { name: 'ROOF', color: '#00FF00', trigger: 'TOGGLE', icon: 'light-bar', launchApp: '', tap: 'TOGGLE_SELF', hold: 'NONE', dbl: 'NONE' },
        { name: 'HOOD', color: '#00FFFF', trigger: 'TOGGLE', icon: 'roof-led-light', launchApp: '', tap: 'TOGGLE_SELF', hold: 'NONE', dbl: 'NONE' },
        { name: 'LIGHT 1', color: '#FF00FF', trigger: 'TOGGLE', icon: 'lightbar', launchApp: '', tap: 'TOGGLE_SELF', hold: 'NONE', dbl: 'NONE' },
        { name: 'ROCK LIGHTS', color: '#FFFF00', trigger: 'TOGGLE', icon: 'rock', launchApp: '', tap: 'TOGGLE_SELF', hold: 'NONE', dbl: 'NONE' },
        { name: 'STROBE', color: '#FF8800', trigger: 'STROBE', icon: 'strobe', launchApp: '', tap: 'STROBE_SELF', hold: 'NONE', dbl: 'NONE' },
        { name: 'AUX', color: '#0088FF', trigger: 'TOGGLE', icon: 'aux1', launchApp: '', tap: 'TOGGLE_SELF', hold: 'NONE', dbl: 'NONE' },
        { name: 'AUX 2', color: '#FF4444', trigger: 'TOGGLE', icon: 'aux2', launchApp: '', tap: 'TOGGLE_SELF', hold: 'NONE', dbl: 'NONE' },
        { name: 'AUX 3', color: '#FFFFFF', trigger: 'TOGGLE', icon: 'fan-off', launchApp: '', tap: 'TOGGLE_SELF', hold: 'NONE', dbl: 'NONE' }
    ]
};

// ==================== LOCAL STORAGE PERSISTENCE ====================

function loadSettings() {
    try {
        const saved = localStorage.getItem('freshtac_settings');
        if (saved) {
            const parsed = JSON.parse(saved);
            if (parsed.theme) state.theme = parsed.theme;
            if (parsed.esp32Ip) state.esp32Ip = parsed.esp32Ip;
            if (parsed.debugMode !== undefined) state.debugMode = parsed.debugMode;
            if (parsed.units) state.units = parsed.units;
            if (parsed.topBarVisible !== undefined) state.topBarVisible = parsed.topBarVisible;
        }
    } catch (e) {
        console.warn('Failed to load settings from localStorage:', e);
    }

    try {
        const savedConfigs = localStorage.getItem('freshtac_configs');
        if (savedConfigs) {
            const parsed = JSON.parse(savedConfigs);
            if (Array.isArray(parsed) && parsed.length === state.configs.length) {
                state.configs = parsed;
            }
        }
    } catch (e) {
        console.warn('Failed to load relay configs from localStorage:', e);
    }
}

function persistSettings() {
    try {
        localStorage.setItem('freshtac_settings', JSON.stringify({
            theme: state.theme,
            esp32Ip: state.esp32Ip,
            debugMode: state.debugMode,
            units: state.units,
            topBarVisible: state.topBarVisible
        }));
    } catch (e) {
        console.warn('Failed to save settings to localStorage:', e);
    }

    try {
        localStorage.setItem('freshtac_configs', JSON.stringify(state.configs));
    } catch (e) {
        console.warn('Failed to save relay configs to localStorage:', e);
    }
}const themes = {
    'dark-midnight': { bg: '#121212', accent: '#00FF00', accentRgb: '0, 255, 0', card: '#1E1E1E', border: '#333333', text: '#FFFFFF', textDim: '#666666', surface: '#1A1A1A' },
    'neon-cyber': { bg: '#050505', accent: '#00FFFF', accentRgb: '0, 255, 255', card: '#0A0A0A', border: '#00FFFF', text: '#00FFFF', textDim: '#44AAAA', surface: '#0A0A0A' },
    'ocean-deep': { bg: '#0B1C2C', accent: '#00BFFF', accentRgb: '0, 191, 255', card: '#12263A', border: '#1E4A6B', text: '#E0F7FF', textDim: '#6BA4C4', surface: '#12263A' },
    'forest-green': { bg: '#1B261B', accent: '#228B22', accentRgb: '34, 139, 34', card: '#233323', border: '#3A5A3A', text: '#CCFFCC', textDim: '#8FA08F', surface: '#233323' },
    'sunset-orange': { bg: '#2E1B14', accent: '#FF4500', accentRgb: '255, 69, 0', card: '#3A221A', border: '#6B3A2A', text: '#FFE4CC', textDim: '#B57A6A', surface: '#3A221A' },
    'royal-purple': { bg: '#2A1A3A', accent: '#8A2BE2', accentRgb: '138, 43, 226', card: '#33224A', border: '#5A3A7A', text: '#E6CCFF', textDim: '#9A7AB0', surface: '#33224A' },
    'steel-blue': { bg: '#1A2A3A', accent: '#4682B4', accentRgb: '70, 130, 180', card: '#223344', border: '#3A5A7A', text: '#CCE0F0', textDim: '#7A9AB0', surface: '#223344' },
    'carbon-gray': { bg: '#1A1A1A', accent: '#808080', accentRgb: '128, 128, 128', card: '#252525', border: '#3A3A3A', text: '#E0E0E0', textDim: '#707070', surface: '#252525' }
};

const relayNames = ['ROOF', 'HOOD', 'LIGHT 1', 'ROCK LIGHTS', 'STROBE', 'AUX', 'AUX 2', 'AUX 3'];
const relayIcons = ['light-bar', 'roof-led-light', 'lightbar', 'rock', 'strobe', 'aux1', 'aux2', 'fan-off'];

/* ==================== THEME ==================== */

function applyTheme() {
    const t = themes[state.theme];
    const root = document.documentElement;
    root.style.setProperty('--bg', t.bg);
    root.style.setProperty('--accent', t.accent);
    root.style.setProperty('--card', t.card);
    root.style.setProperty('--border', t.border);
    root.style.setProperty('--text', t.text);
    root.style.setProperty('--text-dim', t.textDim);
    root.style.setProperty('--surface', t.surface);
    root.style.setProperty('--accent-rgb', t.accentRgb);
    document.body.style.background = t.bg;
}

/* ==================== RENDER ==================== */

function renderMain() {
    const root = document.getElementById('app-root');
    root.innerHTML = `
        <div class="top-bar">
            <div class="top-bar-left">
                <svg class="icon" viewBox="0 0 24 24"><path d="M1 9l2 2c1.1 1.1 2.9 1.1 4 0l2 -2c1.1 -1.1 2.9 -1.1 4 0l2 2c1.1 1.1 2.9 1.1 4 0l2 -2C21 6.21 19.79 5 18.5 5S17 6.21 17 7.41l-2 2c-1.1 1.1 -2.9 1.1 -4 0l-2 -2c-1.1 -1.1 -2.9 -1.1 -4 0l-2 2c-1.1 1.1 -1.1 2.9 0 4l2 2c1.1 1.1 2.9 1.1 4 0l2 -2c1.1 -1.1 1.1 -2.9 0 -4l-2 -2c-0.79 -0.79 -2 -0.79 -2.83 0L5.83 7.41C5.21 6.62 4 6.21 3.5 5 2.21 5 1 6.21 1 7.41z" fill="currentColor"/></svg>
            </div>
            <div class="top-bar-center">FRESHTAC</div>
            <div class="top-bar-right">
            </div>
        </div>
        <div class="main-content">
            <div class="relay-grid">
                ${state.configs.map((cfg, i) => `
                    <div class="card ${state.relayStates[i] ? 'on' : ''}" data-relay="${i}" style="--accent-color: ${cfg.color}">
                        <div class="card-icon">
                            <div class="icon-bg"></div>
                            <div class="relay-icon-${i} card-icon-img"></div>
                        </div>
                        <div class="card-label">${cfg.name}</div>
                    </div>
                `).join('')}
            </div>
            <div class="metrics-panel">
            <div class="settings-gear-metric" id="settingsGearMetric" title="Settings">
                <img src="../pictures/714e97768dbe51616c88e333b06b50d7.jpg" style="width:100%;height:100%;object-fit:contain;">
            </div>
                <div class="metric">
                    <div class="metric-label">Voltage</div>
                    <div class="metric-value" id="valVoltage">--V</div>
                </div>
                <div class="divider"></div>
                <div class="metric">
                    <div class="metric-label">Outside Temp</div>
                    <div class="metric-value" id="valTemp">--°C</div>
                </div>
                <div class="divider"></div>
                <div class="metric">
                    <div class="metric-label">Elevation</div>
                    <div class="metric-value" id="valElevation">-- ft</div>
                </div>
            </div>
        </div>
        <div class="connection-indicator">
            <div class="conn-light ${state.connected ? 'connected' : 'disconnected'}"></div>
            <span class="conn-text">${state.connected ? 'CONNECTED' : 'DISCONNECTED'}</span>
        </div>
    `;

    setupCardListeners();
    setupSettingsGear();
    updateTelemetryDisplay();
    renderIcons();
}

function setupCardListeners() {
    document.querySelectorAll('.card').forEach(card => {
        const relayIdx = parseInt(card.dataset.relay);
        let tapTimer = null;
        let tapCount = 0;
        let holdTimer = null;

        const startPress = (e) => {
            e.preventDefault();
            holdTimer = setTimeout(() => {
                tapCount = 0;
                if (tapTimer) { clearTimeout(tapTimer); tapTimer = null; }
                openRelayEditor(relayIdx);
                card.classList.add('holding');
            }, 600);
        };

        const endPress = (e) => {
            e.preventDefault();
            if (holdTimer) { clearTimeout(holdTimer); holdTimer = null; }
            card.classList.remove('holding');

            if (tapCount === 0) {
                tapCount = 1;
                tapTimer = setTimeout(() => {
                    tapCount = 0;
                    tapTimer = null;
                    executeRelayMode(relayIdx);
                }, 250);
            } else {
                clearTimeout(tapTimer);
                tapCount = 0;
                tapTimer = null;
                turnRelayOff(relayIdx);
            }
        };

        // Mouse events
        card.addEventListener('mousedown', startPress);
        card.addEventListener('mouseup', endPress);
        card.addEventListener('mouseleave', () => {
            if (holdTimer) { clearTimeout(holdTimer); holdTimer = null; }
            card.classList.remove('holding');
        });

        // Touch events (mobile support)
        card.addEventListener('touchstart', (e) => {
            e.preventDefault();
            startPress(e);
        }, { passive: false });
        card.addEventListener('touchend', (e) => {
            e.preventDefault();
            endPress(e);
        }, { passive: false });

        card.addEventListener('dblclick', (e) => {
            e.preventDefault();
            if (tapTimer) { clearTimeout(tapTimer); tapTimer = null; }
            tapCount = 0;
            turnRelayOff(relayIdx);
        });
    });
}

function executeRelayMode(relayIdx) {
    const config = state.configs[relayIdx];

    if (config.trigger === 'LAUNCH_APP') {
        launchApp(config.launchApp);
        return;
    }

    if (config.trigger === 'STROBE') {
        toggleStrobe(relayIdx);
        return;
    }

    if (config.trigger === 'MOMENTARY') {
        state.relayStates[relayIdx] = true;
        stopStrobe(relayIdx);
        updateCardVisual(relayIdx);
        simulateEsp32Command(relayIdx, 'on');
        fetchTelemetry();
        setTimeout(() => {
            state.relayStates[relayIdx] = false;
            updateCardVisual(relayIdx);
            simulateEsp32Command(relayIdx, 'off');
            fetchTelemetry();
        }, 300);
        return;
    }

    state.relayStates[relayIdx] = !state.relayStates[relayIdx];
    updateCardVisual(relayIdx);
    simulateEsp32Command(relayIdx, state.relayStates[relayIdx] ? 'on' : 'off');
    fetchTelemetry();
}

function turnRelayOff(relayIdx) {
    state.relayStates[relayIdx] = false;
    stopStrobe(relayIdx);
    updateCardVisual(relayIdx);
    simulateEsp32Command(relayIdx, 'off');
    fetchTelemetry();
}

function toggleStrobe(relayIdx) {
    if (state.strobeActive[relayIdx]) {
        stopStrobe(relayIdx);
        state.relayStates[relayIdx] = false;
        updateCardVisual(relayIdx);
        simulateEsp32Command(relayIdx, 'off');
        fetchTelemetry();
    } else {
        startStrobe(relayIdx);
    }
}

function startStrobe(relayIdx) {
    stopStrobe(relayIdx);
    state.strobeActive[relayIdx] = true;
    state.relayStates[relayIdx] = true;
    updateCardVisual(relayIdx);

    const interval = setInterval(() => {
        if (!state.strobeActive[relayIdx]) {
            clearInterval(interval);
            return;
        }
        state.relayStates[relayIdx] = !state.relayStates[relayIdx];
        updateCardVisual(relayIdx);
        simulateEsp32Command(relayIdx, state.relayStates[relayIdx] ? 'on' : 'off');
    }, 200);

    state.strobeIntervals = state.strobeIntervals || {};
    state.strobeIntervals[relayIdx] = interval;
}

function stopStrobe(relayIdx) {
    state.strobeActive[relayIdx] = false;
    if (state.strobeIntervals && state.strobeIntervals[relayIdx]) {
        clearInterval(state.strobeIntervals[relayIdx]);
        delete state.strobeIntervals[relayIdx];
    }
    // Don't change relayStates here - let the caller manage it
}

function updateCardVisual(relayIdx) {
    const card = document.querySelector(`.card[data-relay="${relayIdx}"]`);
    const config = state.configs[relayIdx];
    if (!card) return;

    const rgb = hexToRgb(config.color);

    if (state.relayStates[relayIdx]) {
        card.classList.add('on');
        card.style.borderColor = config.color;
        card.style.setProperty('--btn-color', config.color);
        card.style.setProperty('--btn-rgb', rgb);
        card.style.boxShadow = `0 8px 0 rgba(0,0,0,0.3), 0 12px 24px rgba(0,0,0,0.4), 0 0 30px rgba(${rgb}, 0.3)`;
    } else {
        card.classList.remove('on');
        card.style.borderColor = '#333333';
        card.style.removeProperty('--btn-color');
        card.style.removeProperty('--btn-rgb');
        card.style.boxShadow = `0 8px 0 #0a0a0a, 0 12px 24px rgba(0,0,0,0.4), inset 0 1px 0 rgba(255,255,255,0.1), inset 0 -1px 0 rgba(0,0,0,0.3)`;
    }
}

function hexToRgb(hex) {
    const r = parseInt(hex.slice(1, 3), 16);
    const g = parseInt(hex.slice(3, 5), 16);
    const b = parseInt(hex.slice(5, 7), 16);
    return `${r}, ${g}, ${b}`;
}

/* ==================== DEBUG TOGGLE ==================== */

function setupDebugToggle() {
    const toggle = document.getElementById('debugToggle');
    toggle.addEventListener('click', () => {
        state.debugMode = !state.debugMode;
        toggle.classList.toggle('on');
        if (state.debugMode) {
            showToast('Debug mode ON - IP: ' + state.esp32Ip);
        } else {
            showToast('Debug mode OFF');
        }
    });
}

function setupSettingsGear() {
    const gear = document.getElementById('settingsGear');
    const gearMetric = document.getElementById('settingsGearMetric');
    if (gear) gear.addEventListener('click', () => openSettingsModal());
    if (gearMetric) gearMetric.addEventListener('click', () => openSettingsModal());
}

function updateTopBarVisibility() {
    const topBar = document.querySelector('.top-bar');
    if (topBar) {
        if (state.topBarVisible) {
            topBar.classList.remove('hidden');
        } else {
            topBar.classList.add('hidden');
        }
    }
}

/* ==================== NAV LISTENERS ==================== */

function setupNavListeners() {
    document.getElementById('navCustomize').addEventListener('click', () => {
        openCustomize();
    });
}

/* ==================== TELEMETRY ==================== */

let telemetryInterval = null;

function updateTelemetryDisplay() {
    const isImperial = state.units === 'imperial';
    const tempF = Math.round(state.telemetry.temp * 9 / 5 + 32);
    const elevM = Math.round(state.telemetry.elevation * 0.3048);
    document.getElementById('valVoltage').textContent = state.telemetry.voltage.toFixed(1) + 'V';
    document.getElementById('valTemp').textContent = isImperial ? tempF + '°F' : state.telemetry.temp + '°C';
    document.getElementById('valElevation').textContent = isImperial ? state.telemetry.elevation + ' ft' : elevM + ' m';
    
    const connLight = document.querySelector('.conn-light');
    const connText = document.querySelector('.conn-text');
    if (connLight) {
        connLight.className = 'conn-light ' + (state.connected ? 'connected' : 'disconnected');
    }
    if (connText) {
        connText.textContent = state.connected ? 'CONNECTED' : 'DISCONNECTED';
    }
}

function fetchTelemetry() {
    setTimeout(() => {
        if (!state.connected) {
            state.connected = true;
        }
        const activeCount = state.relayStates.filter(s => s).length;
        state.telemetry.voltage = 13.5 - (activeCount * 0.3) + (Math.random() * 0.1 - 0.05);
        state.telemetry.temp = 17 + Math.floor(Math.random() * 3) - 1;
        state.telemetry.elevation = 1240 + Math.floor(Math.random() * 10) - 5;
        updateTelemetryDisplay();
    }, 300);
}

function startTelemetryPolling() {
    if (telemetryInterval) clearInterval(telemetryInterval);
    telemetryInterval = setInterval(fetchTelemetry, 5000);
}

function stopTelemetryPolling() {
    if (telemetryInterval) clearInterval(telemetryInterval);
}

/* ==================== ESP32 SIMULATION ==================== */

function simulateEsp32Command(relay, action) {
    showToast('ESP32: Relay ' + relay + ' ' + action + ' (' + state.esp32Ip + ')');
    if (!state.connected) {
        state.connected = true;
        startTelemetryPolling();
    }
    fetchTelemetry();
}

function launchApp(packageName) {
    showToast('Launching app: ' + packageName);
    // On Android, this would use an intent to launch the app
    // window.location.href = 'intent://' + packageName + '#Intent;scheme=android-app;package=' + packageName + ';end';
}

function showToast(msg) {
    const existing = document.querySelector('.toast');
    if (existing) existing.remove();

    const toast = document.createElement('div');
    toast.className = 'toast';
    toast.textContent = msg;
    toast.style.cssText = `
        position: fixed; bottom: 20px; left: 50%; transform: translateX(-50%);
        background: #333; color: #fff; padding: 8px 16px; border-radius: 20px;
        font-size: 13px; z-index: 300; border: 1px solid #555;
    `;
    document.body.appendChild(toast);
    setTimeout(() => toast.remove(), 2000);
}

/* ==================== RELAY EDITOR (Hold Gesture) ==================== */

function openRelayEditor(relayIdx) {
    const config = state.configs[relayIdx];
    const iconOptions = Object.entries(iconLibrary).map(([key, def]) => `
        <div class="icon-chip ${config.icon === key ? 'selected' : ''}" onclick="selectIcon('${key}', this)" title="${def.label}">
            <img src="${def.file}" width="24" height="24" style="display:block;margin:0 auto;">
            <div style="font-size:9px;text-align:center;margin-top:2px;color:var(--text-dim)">${def.label}</div>
        </div>
    `).join('');

    const html = `
        <div style="margin-bottom:16px;">
            <div class="input-label">Name</div>
            <input type="text" id="editName" value="${config.name}">
        </div>
        <div style="margin-bottom:16px;">
            <div class="input-label">Color</div>
            <div class="color-grid">
                ${['#00FF00', '#00FFFF', '#FF00FF', '#FFFF00', '#FF8800', '#0088FF', '#FF4444', '#FFFFFF'].map(c => `
                    <div class="color-shoot ${config.color === c ? 'selected' : ''}" style="background:${c}" onclick="document.getElementById('editColor').value='${c}'; updateColorPreview('${c}')"></div>
                `).join('')}
            </div>
            <input type="hidden" id="editColor" value="${config.color}">
            <div id="colorPreview" style="width:20px;height:20px;border-radius:4px;background:${config.color};margin-top:8px;border:1px solid #000"></div>
        </div>
        <div style="margin-bottom:16px;">
            <div class="input-label">Trigger Type</div>
            <select id="editTrigger" onchange="toggleLaunchAppInput(this.value)">
                <option value="TOGGLE" ${config.trigger === 'TOGGLE' ? 'selected' : ''}>TOGGLE</option>
                <option value="MOMENTARY" ${config.trigger === 'MOMENTARY' ? 'selected' : ''}>MOMENTARY</option>
                <option value="STROBE" ${config.trigger === 'STROBE' ? 'selected' : ''}>STROBE</option>
                <option value="LAUNCH_APP" ${config.trigger === 'LAUNCH_APP' ? 'selected' : ''}>LAUNCH APP</option>
            </select>
        </div>
        <div id="launchAppInput" style="margin-bottom:16px;display:${config.trigger === 'LAUNCH_APP' ? 'block' : 'none'};">
            <div class="input-label">App Package Name</div>
            <input type="text" id="editLaunchApp" value="${config.launchApp}" placeholder="com.example.app">
        </div>
        <div style="margin-bottom:16px;">
            <div class="input-label">Icon</div>
            <div class="icon-grid" style="max-height:200px;overflow-y:auto;">
                ${iconOptions}
            </div>
            <input type="hidden" id="editIcon" value="${config.icon}">
        </div>
    `;
    openModal('Edit Relay ' + (relayIdx + 1), html + `<div style="display:flex;gap:8px;margin-top:16px;">
        <button onclick="saveRelayEdit(${relayIdx}); closeModal()" style="flex:1;background:var(--accent);color:#000;border:none;padding:10px;border-radius:6px;font-weight:bold">Save</button>
        <button onclick="closeModal()" style="flex:1;background:var(--surface);color:var(--text);border:1px solid var(--border);padding:10px;border-radius:6px">Cancel</button>
    </div>`);
}

function selectIcon(iconKey, element) {
    document.getElementById('editIcon').value = iconKey;
    document.querySelectorAll('.icon-chip').forEach(chip => {
        chip.classList.remove('selected');
    });
    element.classList.add('selected');
}

function toggleLaunchAppInput(triggerType) {
    const input = document.getElementById('launchAppInput');
    if (input) {
        input.style.display = triggerType === 'LAUNCH_APP' ? 'block' : 'none';
    }
}

function updateColorPreview(color) {
    const el = document.getElementById('colorPreview');
    if (el) el.style.background = color;
}

function saveRelayEdit(relayIdx) {
    const name = document.getElementById('editName').value.trim();
    const color = document.getElementById('editColor').value;
    const trigger = document.getElementById('editTrigger').value;
    const icon = document.getElementById('editIcon').value;
    const launchApp = document.getElementById('editLaunchApp') ? document.getElementById('editLaunchApp').value.trim() : '';

    if (name) state.configs[relayIdx].name = name;
    state.configs[relayIdx].color = color;
    state.configs[relayIdx].trigger = trigger;
    state.configs[relayIdx].icon = icon;
    state.configs[relayIdx].launchApp = launchApp;
    updateCardVisual(relayIdx);
    renderIcons();
    const cardLabel = document.querySelector(`.card[data-relay="${relayIdx}"] .card-label`);
    if (cardLabel) cardLabel.textContent = state.configs[relayIdx].name;
    persistSettings();
    showToast('Relay ' + (relayIdx + 1) + ' updated');
}

/* ==================== SETTINGS MODAL ==================== */

function openSettingsModal() {
    state.topBarVisible = true;
    updateTopBarVisibility();
    const html = `
        <div style="margin-bottom:16px;">
            <div class="input-label">ESP32 IP Address</div>
            <input type="text" id="settingsEsp32Ip" value="${state.esp32Ip}">
        </div>
        <div style="margin-bottom:16px;">
            <div style="display:flex;align-items:center;gap:8px;">
                <input type="checkbox" id="settingsDebugMode" ${state.debugMode ? 'checked' : ''}>
                <label for="settingsDebugMode" style="color:var(--text);font-size:14px;">Debug Mode</label>
            </div>
        </div>
        <div style="margin-bottom:16px;">
            <div class="input-label">Units</div>
            <select id="settingsUnits" style="width:100%;padding:8px;background:var(--surface);border:1px solid var(--border);color:var(--text);border-radius:6px;">
                <option value="imperial" ${state.units === 'imperial' ? 'selected' : ''}>Imperial (°F, ft)</option>
                <option value="metric" ${state.units === 'metric' ? 'selected' : ''}>Metric (°C, m)</option>
            </select>
        </div>
        <div style="margin-bottom:16px;">
            <div class="input-label">App Theme</div>
            <div class="theme-grid">
                ${Object.entries(themes).map(([key, t]) => `
                    <div class="theme-chip ${state.theme === key ? 'selected' : ''}" style="background:${t.accent}" onclick="setTheme('${key}')"></div>
                `).join('')}
            </div>
        </div>
        <div style="margin-bottom:16px; padding:12px; background:var(--surface); border:1px solid var(--border); border-radius:8px;">
            <div class="input-label" style="margin-bottom:8px;">Updates</div>
            <div style="display:flex; align-items:center; gap:8px; padding:8px; background:rgba(255,255,255,0.05); border-radius:6px;">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" style="flex-shrink:0;">
                    <path d="M9 19c-5 1.5-5-2.5-7-3m14 6v-3.87a3.37 3.37 0 0 0-.94-2.65c3.14-.35 6.44-1.54 6.44-4.77 0-0.84-.43-1.54-.85-2.07C18.23 6.63 16.8 4.23 13.38 3.37c-.22-.11-.45-.23-.69-.35-.22-.1-.48-.22-.74-.35S11.4 2.27 11.25 2c-.48.03-.98.14-1.48.32C8.4 2.72 7 3.37 7 5.03c0 1.35.71 2.53 1.48 3.37.32.29.66.56 1 .82a3.73 3.73 0 0 0-.94 2.65c0 2.86 2.38 5.12 5.42 5.46C14.03 18.89 15.28 21 12.5 21c-2.63 0-4.38-1.95-4.38-4.12 0-.24.03-.49.08-.72C1.78 9.63 4 5.85 7.78 5c0 .09.03.18.08.27c0 .25.12.48.27.7c.32.51.82 1.06 1.39 1.55C10.67 8.23 12.12 9 14 9c1.44 0 2.69-.83 3.64-2.16.45-.63.7-1.41.78-2.17l.03-.23c.02-.11.06-.21.11-.31C14.82 5.16 14.23 4.96 13.58 4.85c-1.75-.26-3.64.22-4.34 1.29C8.71 5.27 9.88 7.67 9.9 8.78c0 .38-.09.75-.25 1.11z"/>
                </svg>
                <div style="flex:1;">
                    <div style="font-size:13px; font-weight:bold; color:var(--text);">GitHub Repository</div>
                    <div style="font-size:11px; color:var(--text-dim);">Coming soon — updates and releases will be posted here</div>
                </div>
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="flex-shrink:0;">
                    <line x1="5" y1="12" x2="19" y2="12"></line>
                    <polyline points="12 5 19 12 12 19"></polyline>
                </svg>
            </div>
        </div>
    `;
    openModal('Settings', html + `<div style="display:flex;gap:8px;margin-top:16px;">
        <button onclick="saveSettings(); closeModal()" style="flex:1;background:var(--accent);color:#000;border:none;padding:10px;border-radius:6px;font-weight:bold">Save</button>
        <button onclick="closeModal()" style="flex:1;background:var(--surface);color:var(--text);border:1px solid var(--border);padding:10px;border-radius:6px">Cancel</button>
    </div>`);
}

function saveSettings() {
    const ip = document.getElementById('settingsEsp32Ip').value.trim();
    const debug = document.getElementById('settingsDebugMode').checked;
    const units = document.getElementById('settingsUnits').value;
    if (ip) state.esp32Ip = ip;
    state.debugMode = debug;
    state.units = units;
    updateTelemetryDisplay();
    persistSettings();
    showToast('Settings saved');
}

/* ==================== CUSTOMIZE PANEL ==================== */

function openCustomize() {
    const panel = document.createElement('div');
    panel.className = 'customize-panel visible';
    panel.innerHTML = `
        <div class="customize-header">
            <button class="close-btn" id="closeCustomize">×</button>
            <div class="customize-title">Customize Buttons</div>
            <div></div>
        </div>
        <div class="customize-list">
            ${state.configs.map((cfg, i) => `
                <div class="relay-config-item" data-relay="${i}">
                    <div class="relay-config-header">
                        <div class="relay-config-name">${cfg.name} <span style="font-size:12px;font-weight:normal;opacity:0.7">(Relay ${i+1})</span></div>
                        <div style="width:24px;height:24px;border-radius:6px;background:${cfg.color};border:1px solid #000"></div>
                    </div>
                    <div class="setting-row">
                        <div>
                            <div class="setting-label">Color</div>
                            <div class="setting-value" onclick="openColorPicker(${i})">${cfg.color}</div>
                        </div>
                        <div>
                            <div class="setting-label">Trigger</div>
                            <div class="setting-value" onclick="openTriggerPicker(${i})">${cfg.trigger}</div>
                        </div>
                        <div>
                            <div class="setting-label">Icon</div>
                            <div class="setting-value" onclick="openIconPicker(${i})">${cfg.icon}</div>
                        </div>
                    </div>
                </div>
            `).join('')}
        </div>
        <div class="theme-selector">
            <div style="margin-bottom:8px;font-size:11px;text-transform:uppercase;letter-spacing:0.1em;color:var(--text-dim)">App Theme</div>
            <div class="theme-grid">
                ${Object.entries(themes).map(([key, t]) => `
                    <div class="theme-chip ${state.theme === key ? 'selected' : ''}" style="background:${t.accent}" onclick="setTheme('${key}')"></div>
                `).join('')}
            </div>
        </div>
    `;
    document.getElementById('app-root').appendChild(panel);
    document.getElementById('closeCustomize').addEventListener('click', () => {
        panel.remove();
    });
}

window.openColorPicker = function(relayIdx) {
    const colors = ['#00FF00', '#00FFFF', '#FF00FF', '#FFFF00', '#FF8800', '#0088FF', '#FF4444', '#FFFFFF'];
    const names = ['Green', 'Cyan', 'Magenta', 'Yellow', 'Orange', 'Blue', 'Red', 'White'];
    const html = colors.map((c, i) => `
        <div class="color-shoot ${state.configs[relayIdx].color === c ? 'selected' : ''}" style="background:${c}" onclick="setRelayColor(${relayIdx}, '${c}'); closeModal()"></div>
        <div class="color-label">${names[i]}</div>
    `).join('');
    openModal('Select Color', '<div class="color-grid">' + html + '</div>');
};

window.setRelayColor = function(relayIdx, color) {
    state.configs[relayIdx].color = color;
    updateCardVisual(relayIdx);
    showToast('Relay ' + (relayIdx + 1) + ' color set to ' + color);
};

window.openTriggerPicker = function(relayIdx) {
    const types = ['TOGGLE', 'MOMENTARY', 'STROBE'];
    const html = types.map(t => `
        <div style="padding:12px;color:var(--text);cursor:pointer;border-bottom:1px solid var(--border);${state.configs[relayIdx].trigger === t ? 'font-weight:bold;color:var(--accent)' : ''}" onclick="setRelayTrigger(${relayIdx}, '${t}'); closeModal()">${t}</div>
    `).join('');
    openModal('Trigger Type', html);
};

window.setRelayTrigger = function(relayIdx, trigger) {
    state.configs[relayIdx].trigger = trigger;
    showToast('Relay ' + (relayIdx + 1) + ' trigger: ' + trigger);
};

window.openIconPicker = function(relayIdx) {
    const html = Object.entries(iconLibrary).map(([key, def]) => `
        <div style="padding:12px;color:var(--text);cursor:pointer;border-bottom:1px solid var(--border);display:flex;align-items:center;gap:8px;${state.configs[relayIdx].icon === key ? 'font-weight:bold;color:var(--accent)' : ''}" onclick="setRelayIcon(${relayIdx}, '${key}'); closeModal()">
            <img src="${def.file}" width="16" height="16" style="flex-shrink:0;">
            <span>${def.label}</span>
        </div>
    `).join('');
    openModal('Select Icon', html);
};

window.setRelayIcon = function(relayIdx, iconKey) {
    state.configs[relayIdx].icon = iconKey;
    renderIcons();
    showToast('Relay ' + (relayIdx + 1) + ' icon set');
};

window.setTheme = function(themeKey) {
    state.theme = themeKey;
    applyTheme();
    persistSettings();
    showToast('Theme: ' + themeKey);
};

function openModal(title, content) {
    const modal = document.createElement('div');
    modal.className = 'modal visible';
    modal.innerHTML = `
        <div class="modal-content">
            <div class="modal-title">${title}</div>
            <div>${content}</div>
            <button class="modal-close" onclick="closeModal()">Close</button>
        </div>
    `;
    document.body.appendChild(modal);
}

window.closeModal = function() {
    const modal = document.querySelector('.modal');
    if (modal) modal.remove();
    state.topBarVisible = false;
    updateTopBarVisibility();
};

/* ==================== ICON RENDER ==================== */

function renderIcons() {
    state.configs.forEach((cfg, i) => {
        const el = document.querySelector(`.relay-icon-${i}`);
        const iconName = cfg.icon || 'light-bar';
        const iconDef = iconLibrary[iconName];
        if (el && iconDef) {
            el.innerHTML = '<img src="' + iconDef.file + '" style="width:100%;height:100%;object-fit:contain;filter:drop-shadow(0 2px 2px rgba(0,0,0,0.3))">';
        }
    });
}

/* ==================== INIT ==================== */

loadSettings();
applyTheme();
renderMain();

// Auto-hide top bar after bootup (3 seconds), unless settings is open
setTimeout(() => {
    if (!document.querySelector('.modal.visible')) {
        state.topBarVisible = false;
        updateTopBarVisibility();
    }
}, 3000);
