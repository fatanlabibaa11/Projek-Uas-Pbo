document.addEventListener('DOMContentLoaded', () => {
    const roomSelector = document.getElementById('sensorRoomSelector');
    if (roomSelector) {
        roomSelector.addEventListener('change', () => {
            window.location.href = `/sensors?roomId=${encodeURIComponent(roomSelector.value)}`;
        });
    }

    const form = document.getElementById('sensorSimulationForm');
    if (!form) return;

    const tempSlider = document.getElementById('tempSlider');
    const tempNumber = document.getElementById('tempNumber');
    const lightSlider = document.getElementById('lightSlider');
    const lightNumber = document.getElementById('lightNumber');
    const darkBadge = document.getElementById('darkStateBadge');
    const personInput = document.getElementById('personPresentInput');
    const personBadge = document.getElementById('personStateBadge');
    const personButtons = document.querySelectorAll('[data-person-choice]');
    const runBtn = document.getElementById('btnRunSimulation');
    const resultLog = document.getElementById('simulationResultLog');
    const automationFlow = document.querySelector('[data-automation-flow]');

    function updateDarkBadge(lux) {
        if (!darkBadge) return;
        const isDark = Number(lux) < 100;
        darkBadge.textContent = isDark ? 'Gelap (< 100 lx)' : 'Terang';
        darkBadge.classList.toggle('badge-warning', isDark);
        darkBadge.classList.toggle('badge-info', !isDark);
    }

    function setPersonPresent(present) {
        personInput.value = String(present);
        personButtons.forEach((b) => {
            const isChoiceTrue = b.getAttribute('data-person-choice') === 'true';
            b.classList.toggle('is-selected', isChoiceTrue === present);
        });
        if (personBadge) {
            personBadge.textContent = present ? 'Ada Orang' : 'Ruangan Kosong';
            personBadge.classList.toggle('badge-success', present);
            personBadge.classList.toggle('badge-neutral', !present);
        }
    }

    tempSlider.addEventListener('input', () => {
        tempNumber.value = tempSlider.value;
    });
    tempNumber.addEventListener('input', () => {
        const val = parseFloat(tempNumber.value);
        if (!Number.isNaN(val)) {
            tempSlider.value = Math.max(0, Math.min(50, val));
        }
    });

    lightSlider.addEventListener('input', () => {
        lightNumber.value = lightSlider.value;
        updateDarkBadge(lightSlider.value);
    });
    lightNumber.addEventListener('input', () => {
        const val = parseFloat(lightNumber.value);
        if (!Number.isNaN(val)) {
            lightSlider.value = Math.max(0, Math.min(1500, val));
            updateDarkBadge(val);
        }
    });

    personButtons.forEach((btn) => {
        btn.addEventListener('click', () => {
            setPersonPresent(btn.getAttribute('data-person-choice') === 'true');
        });
    });

    // Preset Skenario Cepat
    document.querySelectorAll('[data-preset-temp]').forEach((btn) => {
        btn.addEventListener('click', () => {
            const t = btn.getAttribute('data-preset-temp');
            const l = btn.getAttribute('data-preset-light');
            const p = btn.getAttribute('data-preset-person') === 'true';

            tempNumber.value = t;
            tempSlider.value = Math.max(0, Math.min(50, parseFloat(t)));
            lightNumber.value = l;
            lightSlider.value = Math.max(0, Math.min(1500, parseFloat(l)));
            updateDarkBadge(l);
            setPersonPresent(p);

            form.requestSubmit();
        });
    });

    form.addEventListener('submit', async (event) => {
        event.preventDefault();
        const roomId = form.getAttribute('data-room-id');
        runBtn.disabled = true;
        if (automationFlow) {
            automationFlow.classList.add('is-running');
            automationFlow.classList.remove('has-triggered');
        }
        document.querySelectorAll('[data-sensor-block]').forEach((block) => block.classList.add('is-updated'));
        const originalText = runBtn.textContent;
        runBtn.textContent = 'Mengevaluasi...';

        try {
            const payload = new URLSearchParams({
                roomId: roomId,
                temperature: tempNumber.value,
                lightIntensity: lightNumber.value,
                personPresent: personInput.value
            });

            const res = await fetch('/sensors/simulate', {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                body: payload
            });
            const data = await res.json();
            if (!res.ok || !data.success) {
                throw new Error(data.message || 'Gagal menjalankan simulasi sensor.');
            }

            updateDarkBadge(data.lightIntensity);
            setPersonPresent(Boolean(data.personPresent));

            // Update daftar perangkat live
            (data.devices || []).forEach((d) => {
                const row = document.querySelector(`[data-live-device-id="${d.deviceId}"]`);
                if (!row) return;
                const badge = row.querySelector('[data-live-status]');
                if (badge) {
                    badge.textContent = d.status ? 'Menyala' : 'Mati';
                    badge.classList.toggle('badge-success', d.status);
                    badge.classList.toggle('badge-neutral', !d.status);
                }
                row.classList.toggle('is-changed', Boolean(d.changed));
            });

            // Update badge kecocokan aturan
            (data.rules || []).forEach((r) => {
                const row = document.querySelector(`[data-live-rule-id="${r.ruleId}"]`);
                if (!row) return;
                const badge = row.querySelector('[data-rule-match-badge]');
                if (badge) {
                    if (!r.active) {
                        badge.textContent = 'Nonaktif';
                        badge.className = 'badge badge-neutral';
                    } else if (r.matched) {
                        badge.textContent = 'Terpenuhi';
                        badge.className = 'badge badge-purple';
                    } else {
                        badge.textContent = 'Siaga';
                        badge.className = 'badge badge-neutral';
                    }
                }
            });

            const changed = data.changedDevices || [];
            const matched = data.matchedRuleNames || [];

            // Ringkasan hasil evaluasi
            if (resultLog) {
                resultLog.replaceChildren();
                const heading = document.createElement('strong');
                heading.textContent = `Hasil Evaluasi (${data.temperature} °C, ${data.lightIntensity} lx, ${data.personPresent ? 'Ada Orang' : 'Kosong'}):`;
                resultLog.appendChild(heading);
                const list = document.createElement('ul');
                if (matched.length > 0) {
                    const item = document.createElement('li');
                    item.textContent = `Aturan terpenuhi: ${matched.join(', ')}`;
                    list.appendChild(item);
                } else {
                    const item = document.createElement('li');
                    item.textContent = 'Tidak ada aturan otomatisasi aktif yang kondisinya terpenuhi.';
                    list.appendChild(item);
                }
                if (changed.length > 0) {
                    const summary = changed.map((c) => `${c.deviceName} → ${c.status ? 'Menyala' : 'Mati'}`).join(', ');
                    const item = document.createElement('li');
                    item.textContent = `Perubahan perangkat: ${summary}`;
                    list.appendChild(item);
                } else {
                    const item = document.createElement('li');
                    item.textContent = 'Tidak ada perubahan status daya perangkat.';
                    list.appendChild(item);
                }
                if (data.energySavingActive) {
                    const item = document.createElement('li');
                    item.textContent = 'Mode Hemat Energi aktif dan telah dievaluasi sebagai prioritas akhir.';
                    list.appendChild(item);
                }
                resultLog.appendChild(list);
                resultLog.style.display = 'block';
            }

            if (window.SmartHomeUI) {
                window.SmartHomeUI.showToast(data.message, 'success');
            }
            if (automationFlow) {
                automationFlow.classList.toggle('has-triggered', matched.length > 0 || changed.length > 0);
            }
        } catch (err) {
            if (window.SmartHomeUI) {
                window.SmartHomeUI.showToast(err.message, 'error');
            }
        } finally {
            runBtn.disabled = false;
            runBtn.textContent = originalText;
            if (automationFlow) automationFlow.classList.remove('is-running');
            window.setTimeout(() => {
                document.querySelectorAll('[data-sensor-block]').forEach((block) => block.classList.remove('is-updated'));
            }, 500);
        }
    });
});