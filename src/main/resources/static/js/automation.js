document.addEventListener('DOMContentLoaded', () => {
    // Parse peta room -> devices dari JSON tersemat
    let roomsDevicesMap = {};
    const dataNode = document.getElementById('roomsDevicesData');
    if (dataNode) {
        try {
            roomsDevicesMap = JSON.parse(dataNode.textContent || '{}');
        } catch (e) {
            roomsDevicesMap = {};
        }
    }

    // === 1. Mode Hemat Energi ===
    const energyToggle = document.getElementById('energySavingToggle');
    const energyBanner = document.getElementById('energySavingBanner');
    const energyBadge = document.getElementById('energySavingBadge');
    const applyNowBtn = document.getElementById('btnApplyEnergySavingNow');

    if (energyToggle) {
        energyToggle.addEventListener('change', async () => {
            const desired = energyToggle.checked;
            energyToggle.disabled = true;
            try {
                const res = await fetch('/automation/energy-saving/toggle', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                    body: new URLSearchParams({ active: String(desired) })
                });
                const data = await res.json();
                if (!res.ok || !data.success) {
                    throw new Error(data.message || 'Gagal mengubah Mode Hemat Energi.');
                }
                if (energyBanner) energyBanner.classList.toggle('is-off', !data.active);
                if (energyBadge) {
                    energyBadge.textContent = data.active ? 'Aktif — Prioritas Akhir' : 'Nonaktif';
                    energyBadge.classList.toggle('badge-success', data.active);
                    energyBadge.classList.toggle('badge-neutral', !data.active);
                }
                if (window.SmartHomeUI) window.SmartHomeUI.showToast(data.message, 'success');
            } catch (err) {
                energyToggle.checked = !desired;
                if (window.SmartHomeUI) window.SmartHomeUI.showToast(err.message, 'error');
            } finally {
                energyToggle.disabled = false;
            }
        });
    }

    if (applyNowBtn) {
        applyNowBtn.addEventListener('click', async () => {
            applyNowBtn.disabled = true;
            try {
                const res = await fetch('/automation/energy-saving/apply', { method: 'POST' });
                const data = await res.json();
                if (!res.ok || !data.success) {
                    throw new Error(data.message || 'Gagal menerapkan penghematan energi.');
                }
                if (window.SmartHomeUI) window.SmartHomeUI.showToast(data.message, 'success');
            } catch (err) {
                if (window.SmartHomeUI) window.SmartHomeUI.showToast(err.message, 'error');
            } finally {
                applyNowBtn.disabled = false;
            }
        });
    }

    // === 2. Filter Kartu Aturan ===
    const filterRoom = document.getElementById('filterRuleRoom');
    const filterStatus = document.getElementById('filterRuleStatus');
    const summaryCounter = document.getElementById('ruleSummaryCounter');

    function updateSummaryAndFilters() {
        const roomVal = filterRoom ? filterRoom.value : '';
        const statusVal = filterStatus ? filterStatus.value : '';
        const cards = document.querySelectorAll('[data-rule-card]');
        let activeTotal = 0;

        cards.forEach((card) => {
            const isActive = card.getAttribute('data-active') === 'true';
            if (isActive) activeTotal++;
            const cardRoom = card.getAttribute('data-room-id') || '';
            const matchRoom = !roomVal || cardRoom === roomVal;
            const matchStatus = !statusVal
                || (statusVal === 'active' && isActive)
                || (statusVal === 'inactive' && !isActive);
            card.style.display = (matchRoom && matchStatus) ? '' : 'none';
        });

        if (summaryCounter) {
            summaryCounter.textContent = `${activeTotal} aktif dari ${cards.length} aturan`;
        }
    }
    if (filterRoom) filterRoom.addEventListener('change', updateSummaryAndFilters);
    if (filterStatus) filterStatus.addEventListener('change', updateSummaryAndFilters);

    // === 3. Toggle Aktif/Nonaktif Aturan via AJAX ===
    document.querySelectorAll('[data-rule-toggle]').forEach((toggle) => {
        toggle.addEventListener('change', async () => {
            const id = toggle.getAttribute('data-rule-id');
            const desired = toggle.checked;
            const card = toggle.closest('[data-rule-card]');
            toggle.disabled = true;

            try {
                const res = await fetch(`/automation/rules/${id}/toggle`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                    body: new URLSearchParams({ active: String(desired) })
                });
                const data = await res.json();
                if (!res.ok || !data.success) {
                    throw new Error(data.message || 'Gagal memperbarui status aturan.');
                }
                if (card) {
                    card.classList.toggle('is-inactive', !data.active);
                    card.setAttribute('data-active', String(data.active));
                    const badge = card.querySelector('[data-rule-status-badge]');
                    if (badge) {
                        badge.textContent = data.active ? 'Aktif' : 'Nonaktif';
                        badge.classList.toggle('badge-success', data.active);
                        badge.classList.toggle('badge-neutral', !data.active);
                    }
                    const editBtn = card.querySelector('[data-edit-rule]');
                    if (editBtn) editBtn.setAttribute('data-active', String(data.active));
                }
                updateSummaryAndFilters();
                if (window.SmartHomeUI) window.SmartHomeUI.showToast(data.message, 'success');
            } catch (err) {
                toggle.checked = !desired;
                if (window.SmartHomeUI) window.SmartHomeUI.showToast(err.message, 'error');
            } finally {
                toggle.disabled = false;
            }
        });
    });

    // === 4. Condition Builder & Target Device Selector ===
    const modal = document.getElementById('ruleFormModal');
    const modalTitle = document.getElementById('ruleFormModalTitle');
    const ruleForm = document.getElementById('ruleForm');
    const ruleNameInput = document.getElementById('ruleNameInput');
    const roomSelect = document.getElementById('ruleRoomSelect');
    const actionSelect = document.getElementById('ruleActionSelect');
    const condMetric = document.getElementById('condMetric');
    const condOperator = document.getElementById('condOperator');
    const condValueWrapper = document.getElementById('condValueWrapper');
    const condHidden = document.getElementById('ruleConditionHidden');
    const condPreview = document.getElementById('conditionPreviewText');
    const devicesBox = document.getElementById('ruleTargetDevicesBox');
    const activeRow = document.getElementById('ruleActiveToggleRow');
    const activeCheckbox = document.getElementById('ruleActiveCheckbox');

    const NUMERIC_OPS = [
        { val: '>', label: '>' },
        { val: '>=', label: '>=' },
        { val: '<', label: '<' },
        { val: '<=', label: '<=' },
        { val: '==', label: '==' },
        { val: '!=', label: '!=' }
    ];
    const BOOLEAN_OPS = [
        { val: '==', label: 'adalah (==)' },
        { val: '!=', label: 'bukan (!=)' }
    ];

    function syncConditionExpression() {
        const metric = condMetric.value;
        const op = condOperator.value;
        const valInput = document.getElementById('condValueInput');
        const val = valInput ? valInput.value : '';
        const expr = `${metric} ${op} ${val}`.trim();
        condHidden.value = expr;
        condPreview.textContent = expr;
    }

    function renderConditionInputs(metric, presetOp, presetVal) {
        const isBool = metric === 'DARK' || metric === 'PERSON';
        const ops = isBool ? BOOLEAN_OPS : NUMERIC_OPS;

        condOperator.innerHTML = '';
        ops.forEach((o) => {
            const opt = document.createElement('option');
            opt.value = o.val;
            opt.textContent = o.label;
            condOperator.appendChild(opt);
        });
        if (presetOp && ops.some((o) => o.val === presetOp)) {
            condOperator.value = presetOp;
        }

        condValueWrapper.innerHTML = '';
        if (isBool) {
            const sel = document.createElement('select');
            sel.id = 'condValueInput';
            sel.className = 'form-control';
            if (metric === 'DARK') {
                sel.innerHTML = '<option value="TRUE">Gelap (TRUE)</option><option value="FALSE">Terang (FALSE)</option>';
            } else {
                sel.innerHTML = '<option value="TRUE">Ada Orang (TRUE)</option><option value="FALSE">Kosong (FALSE)</option>';
            }
            if (presetVal) sel.value = presetVal.toUpperCase();
            sel.addEventListener('change', syncConditionExpression);
            condValueWrapper.appendChild(sel);
        } else {
            const inp = document.createElement('input');
            inp.id = 'condValueInput';
            inp.type = 'number';
            inp.className = 'form-control';
            inp.required = true;
            if (metric === 'TEMPERATURE') {
                inp.min = '-10';
                inp.max = '60';
                inp.step = '0.5';
                inp.value = presetVal || '30';
            } else {
                inp.min = '0';
                inp.max = '10000';
                inp.step = '10';
                inp.value = presetVal || '100';
            }
            inp.addEventListener('input', syncConditionExpression);
            condValueWrapper.appendChild(inp);
        }

        syncConditionExpression();
    }

    function renderRoomDevices(roomId, selectedIds = []) {
        const list = roomsDevicesMap[String(roomId)] || [];
        devicesBox.innerHTML = '';
        if (list.length === 0) {
            devicesBox.innerHTML = '<span class="card-subtitle-text">Tidak ada perangkat di ruangan ini.</span>';
            return;
        }
        const selectedSet = new Set(selectedIds.map(String));
        list.forEach((d) => {
            const label = document.createElement('label');
            label.className = 'checkbox-tile';
            const cb = document.createElement('input');
            cb.type = 'checkbox';
            cb.name = 'targetDeviceIds';
            cb.value = String(d.id);
            cb.checked = selectedSet.has(String(d.id));
            const span = document.createElement('span');
            span.textContent = d.name;
            label.appendChild(cb);
            label.appendChild(span);
            devicesBox.appendChild(label);
        });
    }

    if (condMetric) {
        condMetric.addEventListener('change', () => renderConditionInputs(condMetric.value));
    }
    if (condOperator) {
        condOperator.addEventListener('change', syncConditionExpression);
    }
    if (roomSelect) {
        roomSelect.addEventListener('change', () => renderRoomDevices(roomSelect.value, []));
    }

    // Validasi minimal 1 perangkat target
    if (ruleForm) {
        ruleForm.addEventListener('submit', (e) => {
            syncConditionExpression();
            const checked = devicesBox.querySelectorAll('input[name="targetDeviceIds"]:checked');
            if (checked.length === 0) {
                e.preventDefault();
                if (window.SmartHomeUI) {
                    window.SmartHomeUI.showToast('Pilih minimal satu perangkat target.', 'error');
                }
            }
        });
    }

    // Buka Modal Tambah Aturan
    document.querySelectorAll('[data-open-add-rule]').forEach((btn) => {
        btn.addEventListener('click', () => {
            if (!modal || !ruleForm) return;
            modalTitle.textContent = 'Tambah Aturan Otomatisasi';
            ruleForm.action = '/automation/rules';
            ruleNameInput.value = '';
            actionSelect.value = 'TURN_ON';
            activeRow.style.display = 'none';
            activeCheckbox.checked = true;

            condMetric.value = 'TEMPERATURE';
            renderConditionInputs('TEMPERATURE', '>', '30');
            if (roomSelect && roomSelect.options.length > 0) {
                renderRoomDevices(roomSelect.value, []);
            }
            modal.classList.add('is-open');
        });
    });

    // Buka Modal Edit Aturan
    document.querySelectorAll('[data-edit-rule]').forEach((btn) => {
        btn.addEventListener('click', () => {
            if (!modal || !ruleForm) return;
            const id = btn.getAttribute('data-id');
            const name = btn.getAttribute('data-name') || '';
            const roomId = btn.getAttribute('data-room-id') || '';
            const condition = (btn.getAttribute('data-condition') || 'TEMPERATURE > 30').trim();
            const action = btn.getAttribute('data-action') || 'TURN_ON';
            const active = btn.getAttribute('data-active') === 'true';
            const deviceIds = (btn.getAttribute('data-device-ids') || '').split(',').filter(Boolean);

            modalTitle.textContent = 'Edit Aturan Otomatisasi';
            ruleForm.action = `/automation/rules/${id}/edit`;
            ruleNameInput.value = name;
            roomSelect.value = roomId;
            actionSelect.value = action;
            activeRow.style.display = 'block';
            activeCheckbox.checked = active;

            const parts = condition.toUpperCase().split(/\s+/);
            const metric = parts.length === 3 ? parts[0] : 'TEMPERATURE';
            const op = parts.length === 3 ? parts[1] : '>';
            const val = parts.length === 3 ? parts[2] : '30';
            condMetric.value = ['TEMPERATURE', 'LIGHT', 'DARK', 'PERSON'].includes(metric) ? metric : 'TEMPERATURE';
            renderConditionInputs(condMetric.value, op, val);
            renderRoomDevices(roomId, deviceIds);

            modal.classList.add('is-open');
        });
    });

    // Modal Hapus Aturan
    document.querySelectorAll('[data-delete-rule]').forEach((btn) => {
        btn.addEventListener('click', () => {
            const id = btn.getAttribute('data-id');
            const name = btn.getAttribute('data-name') || 'aturan ini';
            const delForm = document.getElementById('deleteRuleForm');
            const delMsg = document.getElementById('deleteRuleMessage');
            const delModal = document.getElementById('deleteRuleModal');
            if (!delForm || !delMsg || !delModal) return;

            delForm.action = `/automation/rules/${id}/delete`;
            delMsg.textContent = `Apakah Anda yakin ingin menghapus aturan "${name}"?`;
            delModal.classList.add('is-open');
        });
    });
});