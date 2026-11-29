document.addEventListener('DOMContentLoaded', () => {
    const roomSelect = document.getElementById('roomSelector');
    if (roomSelect) {
        roomSelect.addEventListener('change', () => {
            window.location.href = `/devices?roomId=${encodeURIComponent(roomSelect.value)}`;
        });
    }

    const activeCountBadge = document.getElementById('activeDevicesCounter');
    const deviceCards = document.querySelectorAll('[data-device-card]');

    function refreshActiveCounter() {
        if (!activeCountBadge) return;
        const total = deviceCards.length;
        const active = document.querySelectorAll('[data-device-power]:checked').length;
        activeCountBadge.textContent = `${active} dari ${total} aktif`;
    }

    function applyDeviceStateToCard(card, data) {
        const statusBadge = card.querySelector('[data-status-badge]');
        const wattDisplay = card.querySelector('[data-watt-display]');
        const controlPanel = card.querySelector('[data-control-panel]');
        const powerCheckbox = card.querySelector('[data-device-power]');
        const isOn = Boolean(data.status);

        card.classList.toggle('is-on', isOn);
        card.setAttribute('aria-busy', 'false');
        if (powerCheckbox) {
            powerCheckbox.checked = isOn;
        }
        if (statusBadge) {
            statusBadge.textContent = isOn ? 'Menyala' : 'Mati';
            statusBadge.className = `badge ${isOn ? 'badge-success' : 'badge-neutral'}`;
        }
        if (wattDisplay) {
            wattDisplay.textContent = `${data.currentPowerConsumption} W`;
        }
        if (controlPanel) {
            controlPanel.classList.toggle('is-disabled', !isOn);
            controlPanel.querySelectorAll('input, button').forEach((el) => {
                el.disabled = !isOn;
            });
        }

        // Sync type-specific values from authoritative server response
        if (data.deviceType === 'AC' && data.temperature !== null) {
            const slider = card.querySelector('[data-setting="temperature"]');
            const label = card.querySelector('[data-value-label]');
            if (slider) {
                slider.value = data.temperature;
                slider.dataset.lastSaved = String(data.temperature);
            }
            if (label) label.textContent = `${data.temperature} °C`;
        } else if (data.deviceType === 'LAMP' && data.brightness !== null) {
            const slider = card.querySelector('[data-setting="brightness"]');
            const label = card.querySelector('[data-value-label]');
            if (slider) {
                slider.value = data.brightness;
                slider.dataset.lastSaved = String(data.brightness);
            }
            if (label) label.textContent = `${data.brightness}%`;
        } else if (data.deviceType === 'FAN' && data.speed !== null) {
            const label = card.querySelector('[data-value-label]');
            if (label) label.textContent = `Level ${data.speed}`;
            card.dataset.deviceSpeed = String(data.speed);
            card.querySelectorAll('[data-fan-speed]').forEach((btn) => {
                const btnLevel = Number(btn.getAttribute('data-fan-speed'));
                btn.classList.toggle('is-selected', btnLevel === data.speed);
                btn.dataset.lastSaved = String(data.speed);
            });
        } else if (data.deviceType === 'TV' && data.channel !== null) {
            const input = card.querySelector('[data-setting="channel"]');
            const label = card.querySelector('[data-value-label]');
            if (input) {
                input.value = data.channel;
                input.dataset.lastSaved = String(data.channel);
            }
            if (label) label.textContent = `Channel ${data.channel}`;
        }
        if (data.deviceType === 'AC' && data.temperature !== null) {
            const indicator = card.querySelector('[data-ac-indicator]');
            if (indicator) indicator.style.setProperty('--ac-progress', `${((data.temperature - 16) / 14) * 100}%`);
        }
        if (data.deviceType === 'LAMP' && data.brightness !== null) {
            card.style.setProperty('--lamp-glow', `${2 + data.brightness * 0.08}px`);
            card.dataset.brightness = String(data.brightness);
        }

        refreshActiveCounter();
    }

    async function sendJsonRequest(url, method, body, card) {
        const skeleton = document.createElement('span');
        skeleton.className = 'device-loading-skeleton';
        skeleton.setAttribute('role', 'status');
        skeleton.setAttribute('aria-label', 'Memperbarui status perangkat');
        card.appendChild(skeleton);
        card.classList.add('is-loading');
        card.setAttribute('aria-busy', 'true');
        try {
            const response = await fetch(url, {
                method,
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'application/json'
                },
                body: JSON.stringify(body)
            });
            const payload = await response.json().catch(() => ({}));
            if (!response.ok) {
                throw new Error(payload.message || 'Gagal memperbarui perangkat.');
            }
            return payload;
        } finally {
            skeleton.remove();
            card.classList.remove('is-loading');
            card.setAttribute('aria-busy', 'false');
        }
    }

    // Power ON/OFF toggle
    document.querySelectorAll('[data-device-power]').forEach((checkbox) => {
        checkbox.addEventListener('change', async () => {
            const card = checkbox.closest('[data-device-card]');
            const deviceId = card.getAttribute('data-device-id');
            const targetState = checkbox.checked;

            try {
                const updated = await sendJsonRequest(
                    `/api/devices/${deviceId}/power`,
                    'POST',
                    { status: targetState },
                    card
                );
                applyDeviceStateToCard(card, updated);
                window.SmartHomeUI.showToast(
                    `${updated.deviceName} ${updated.status ? 'dinyalakan' : 'dimatikan'}.`
                );
            } catch (err) {
                checkbox.checked = !targetState;
                window.SmartHomeUI.showToast(err.message, 'error');
            }
        });
    });

    // AC Temperature & Lamp Brightness sliders
    document.querySelectorAll('[data-setting="temperature"], [data-setting="brightness"]').forEach((slider) => {
        const card = slider.closest('[data-device-card]');
        const valueLabel = card.querySelector('[data-value-label]');
        const settingKey = slider.getAttribute('data-setting');

        slider.addEventListener('input', () => {
            if (!valueLabel) return;
            valueLabel.textContent = settingKey === 'temperature'
                ? `${slider.value} °C`
                : `${slider.value}%`;
        });

        slider.addEventListener('change', async () => {
            const deviceId = card.getAttribute('data-device-id');
            const previous = slider.dataset.lastSaved || slider.defaultValue;
            const numericValue = Number(slider.value);

            try {
                const updated = await sendJsonRequest(
                    `/api/devices/${deviceId}/settings`,
                    'PATCH',
                    { [settingKey]: numericValue },
                    card
                );
                applyDeviceStateToCard(card, updated);
                window.SmartHomeUI.showToast(`${updated.deviceName} diperbarui (${updated.controlSummary}).`);
            } catch (err) {
                slider.value = previous;
                if (valueLabel) {
                    valueLabel.textContent = settingKey === 'temperature' ? `${previous} °C` : `${previous}%`;
                }
                window.SmartHomeUI.showToast(err.message, 'error');
            }
        });
    });

    // AC +/- stepper buttons
    document.querySelectorAll('[data-temp-step]').forEach((btn) => {
        btn.addEventListener('click', async () => {
            const card = btn.closest('[data-device-card]');
            const slider = card.querySelector('[data-setting="temperature"]');
            const step = Number(btn.getAttribute('data-temp-step'));
            const nextTemp = Math.min(30, Math.max(16, Number(slider.value) + step));
            if (nextTemp === Number(slider.value)) return;

            slider.value = String(nextTemp);
            slider.dispatchEvent(new Event('input'));
            slider.dispatchEvent(new Event('change'));
        });
    });

    // Fan Speed segmented buttons
    document.querySelectorAll('[data-fan-speed]').forEach((btn) => {
        btn.addEventListener('click', async () => {
            const card = btn.closest('[data-device-card]');
            const deviceId = card.getAttribute('data-device-id');
            const level = Number(btn.getAttribute('data-fan-speed'));

            try {
                const updated = await sendJsonRequest(
                    `/api/devices/${deviceId}/settings`,
                    'PATCH',
                    { speed: level },
                    card
                );
                applyDeviceStateToCard(card, updated);
                window.SmartHomeUI.showToast(`${updated.deviceName} diatur ke Level ${updated.speed}.`);
            } catch (err) {
                window.SmartHomeUI.showToast(err.message, 'error');
            }
        });
    });

    // TV Channel input + CH-/CH+ buttons
    document.querySelectorAll('[data-tv-apply]').forEach((btn) => {
        btn.addEventListener('click', async () => {
            const card = btn.closest('[data-device-card]');
            const deviceId = card.getAttribute('data-device-id');
            const input = card.querySelector('[data-setting="channel"]');
            const previous = input.dataset.lastSaved || input.defaultValue;
            const channelVal = Number(input.value);

            try {
                const updated = await sendJsonRequest(
                    `/api/devices/${deviceId}/settings`,
                    'PATCH',
                    { channel: channelVal },
                    card
                );
                applyDeviceStateToCard(card, updated);
                window.SmartHomeUI.showToast(`${updated.deviceName} diatur ke Channel ${updated.channel}.`);
            } catch (err) {
                input.value = previous;
                window.SmartHomeUI.showToast(err.message, 'error');
            }
        });
    });

    document.querySelectorAll('[data-channel-step]').forEach((btn) => {
        btn.addEventListener('click', () => {
            const card = btn.closest('[data-device-card]');
            const input = card.querySelector('[data-setting="channel"]');
            const applyBtn = card.querySelector('[data-tv-apply]');
            const step = Number(btn.getAttribute('data-channel-step'));
            const nextChannel = Math.min(999, Math.max(1, Number(input.value || 1) + step));
            input.value = String(nextChannel);
            if (applyBtn) applyBtn.click();
        });
    });
});
