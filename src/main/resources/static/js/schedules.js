document.addEventListener('DOMContentLoaded', () => {
    const filterRoom = document.getElementById('filterScheduleRoom');
    const filterStatus = document.getElementById('filterScheduleStatus');
    const visibleCounter = document.getElementById('visibleScheduleCounter');
    const activeCounter = document.getElementById('activeScheduleCount');

    function applyFilters() {
        const roomVal = filterRoom ? filterRoom.value : '';
        const statusVal = filterStatus ? filterStatus.value : '';
        const cards = document.querySelectorAll('[data-schedule-card]');
        let visible = 0;

        cards.forEach((card) => {
            const cardRoom = card.getAttribute('data-room-id') || '';
            const isActive = card.getAttribute('data-active') === 'true';
            const matchRoom = !roomVal || cardRoom === roomVal;
            const matchStatus = !statusVal
                || (statusVal === 'active' && isActive)
                || (statusVal === 'inactive' && !isActive);

            const show = matchRoom && matchStatus;
            card.style.display = show ? '' : 'none';
            if (show) visible++;
        });

        if (visibleCounter) {
            visibleCounter.textContent = `${visible} jadwal ditampilkan`;
        }
    }

    if (filterRoom) filterRoom.addEventListener('change', applyFilters);
    if (filterStatus) filterStatus.addEventListener('change', applyFilters);

    // Shortcut "Sekarang" untuk simulasi waktu
    const btnNow = document.getElementById('btnUseCurrentTime');
    const simTimeInput = document.getElementById('simTimeInput');
    if (btnNow && simTimeInput) {
        btnNow.addEventListener('click', () => {
            const now = new Date();
            const hh = String(now.getHours()).padStart(2, '0');
            const mm = String(now.getMinutes()).padStart(2, '0');
            simTimeInput.value = `${hh}:${mm}`;
        });
    }

    // Validasi onTime != offTime sebelum submit
    function bindTimeValidation(formId, onId, offId) {
        const form = document.getElementById(formId);
        const onEl = document.getElementById(onId);
        const offEl = document.getElementById(offId);
        if (!form || !onEl || !offEl) return;

        form.addEventListener('submit', (e) => {
            if (onEl.value && offEl.value && onEl.value === offEl.value) {
                e.preventDefault();
                if (window.SmartHomeUI) {
                    window.SmartHomeUI.showToast('Waktu menyala dan waktu mati tidak boleh sama.', 'error');
                }
            }
        });
    }
    bindTimeValidation('addScheduleForm', 'addOnTime', 'addOffTime');
    bindTimeValidation('editScheduleForm', 'editOnTime', 'editOffTime');

    // Toggle aktif/nonaktif via AJAX
    document.querySelectorAll('[data-schedule-toggle]').forEach((toggle) => {
        toggle.addEventListener('change', async () => {
            const id = toggle.getAttribute('data-schedule-id');
            const desired = toggle.checked;
            const card = toggle.closest('[data-schedule-card]');
            toggle.disabled = true;

            try {
                const res = await fetch(`/schedules/${id}/toggle`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                    body: new URLSearchParams({ active: String(desired) })
                });
                const data = await res.json();
                if (!res.ok || !data.success) {
                    throw new Error(data.message || 'Gagal memperbarui status jadwal.');
                }

                if (card) {
                    card.classList.toggle('is-inactive', !data.active);
                    card.setAttribute('data-active', String(data.active));
                    const badge = card.querySelector('[data-schedule-status-badge]');
                    if (badge) {
                        badge.textContent = data.active ? 'Jadwal Aktif' : 'Nonaktif';
                        badge.classList.toggle('badge-success', data.active);
                        badge.classList.toggle('badge-neutral', !data.active);
                    }
                    const editBtn = card.querySelector('[data-edit-schedule]');
                    if (editBtn) editBtn.setAttribute('data-active', String(data.active));
                }

                if (activeCounter) {
                    const activeCards = document.querySelectorAll('[data-schedule-card][data-active="true"]').length;
                    activeCounter.textContent = String(activeCards);
                }
                applyFilters();
                if (window.SmartHomeUI) {
                    window.SmartHomeUI.showToast(data.message, 'success');
                }
            } catch (err) {
                toggle.checked = !desired;
                if (window.SmartHomeUI) {
                    window.SmartHomeUI.showToast(err.message, 'error');
                }
            } finally {
                toggle.disabled = false;
            }
        });
    });

    // Modal Edit Jadwal
    document.querySelectorAll('[data-edit-schedule]').forEach((btn) => {
        btn.addEventListener('click', () => {
            const id = btn.getAttribute('data-id');
            const form = document.getElementById('editScheduleForm');
            const modal = document.getElementById('editScheduleModal');
            if (!form || !modal) return;

            form.action = `/schedules/${id}/edit`;
            document.getElementById('editDeviceId').value = btn.getAttribute('data-device-id') || '';
            document.getElementById('editOnTime').value = btn.getAttribute('data-on-time') || '';
            document.getElementById('editOffTime').value = btn.getAttribute('data-off-time') || '';
            document.getElementById('editRepeatDaily').checked = btn.getAttribute('data-repeat') === 'true';
            document.getElementById('editActive').checked = btn.getAttribute('data-active') === 'true';
            modal.classList.add('is-open');
        });
    });

    // Modal Hapus Jadwal
    document.querySelectorAll('[data-delete-schedule]').forEach((btn) => {
        btn.addEventListener('click', () => {
            const id = btn.getAttribute('data-id');
            const deviceName = btn.getAttribute('data-device-name') || 'perangkat ini';
            const windowText = btn.getAttribute('data-window') || '';
            const form = document.getElementById('deleteScheduleForm');
            const msg = document.getElementById('deleteScheduleMessage');
            const modal = document.getElementById('deleteScheduleModal');
            if (!form || !msg || !modal) return;

            form.action = `/schedules/${id}/delete`;
            msg.textContent = `Apakah Anda yakin ingin menghapus jadwal "${deviceName}" (${windowText})?`;
            modal.classList.add('is-open');
        });
    });
});