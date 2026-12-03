document.addEventListener('DOMContentLoaded', () => {
    // Theme Toggle (Dark / Light)
    const themeToggleBtn = document.getElementById('themeToggleBtn');
    const themeToggleLabel = document.getElementById('themeToggleLabel');

    function getCurrentTheme() {
        return document.documentElement.getAttribute('data-theme') === 'light' ? 'light' : 'dark';
    }

    function applyTheme(theme) {
        document.documentElement.setAttribute('data-theme', theme);
        try {
            localStorage.setItem('smarthome-theme', theme);
        } catch (e) {}
        if (themeToggleBtn) {
            themeToggleBtn.setAttribute('aria-pressed', String(theme === 'light'));
        }
        if (themeToggleLabel) {
            themeToggleLabel.textContent = theme === 'light' ? 'Mode Gelap' : 'Mode Terang';
        }
    }

    applyTheme(getCurrentTheme());

    if (themeToggleBtn) {
        themeToggleBtn.addEventListener('click', () => {
            const nextTheme = getCurrentTheme() === 'light' ? 'dark' : 'light';
            applyTheme(nextTheme);
        });
    }

    const sidebar = document.getElementById('appSidebar');
    const sidebarBackdrop = document.getElementById('sidebarBackdrop');
    const openMenuButtons = document.querySelectorAll('[data-open-sidebar]');

    function toggleSidebar(open) {
        if (!sidebar || !sidebarBackdrop) return;
        sidebar.classList.toggle('is-open', open);
        sidebarBackdrop.classList.toggle('is-open', open);
    }

    openMenuButtons.forEach((btn) => {
        btn.addEventListener('click', () => toggleSidebar(true));
    });

    if (sidebarBackdrop) {
        sidebarBackdrop.addEventListener('click', () => toggleSidebar(false));
    }

    // Modal Management
    function openModal(modalId) {
        const modal = document.getElementById(modalId);
        if (!modal) return;
        modal.classList.add('is-open');
        const firstInput = modal.querySelector('input:not([type="hidden"]), button.btn-primary, button.btn-danger');
        if (firstInput) {
            setTimeout(() => firstInput.focus(), 30);
        }
    }

    function closeAllModals() {
        document.querySelectorAll('.modal-backdrop.is-open').forEach((modal) => {
            modal.classList.remove('is-open');
        });
    }

    document.querySelectorAll('[data-modal-open]').forEach((trigger) => {
        trigger.addEventListener('click', () => {
            const modalId = trigger.getAttribute('data-modal-open');
            openModal(modalId);
        });
    });

    document.querySelectorAll('[data-modal-close]').forEach((btn) => {
        btn.addEventListener('click', closeAllModals);
    });

    document.querySelectorAll('.modal-backdrop').forEach((backdrop) => {
        backdrop.addEventListener('click', (event) => {
            if (event.target === backdrop) {
                closeAllModals();
            }
        });
    });

    document.addEventListener('keydown', (event) => {
        if (event.key === 'Escape') {
            closeAllModals();
            toggleSidebar(false);
        }
    });

    // Populate Edit Room Modal
    document.querySelectorAll('[data-edit-room-id]').forEach((btn) => {
        btn.addEventListener('click', () => {
            const roomId = btn.getAttribute('data-edit-room-id');
            const roomName = btn.getAttribute('data-edit-room-name');
            const form = document.getElementById('editRoomForm');
            const nameInput = document.getElementById('editRoomNameInput');
            if (form && nameInput) {
                form.action = `/rooms/${roomId}/edit`;
                nameInput.value = roomName || '';
                openModal('editRoomModal');
            }
        });
    });

    // Populate Delete Room Confirmation Modal
    document.querySelectorAll('[data-delete-room-id]').forEach((btn) => {
        btn.addEventListener('click', () => {
            const roomId = btn.getAttribute('data-delete-room-id');
            const roomName = btn.getAttribute('data-delete-room-name');
            const deviceCount = btn.getAttribute('data-delete-room-devices') || '0';
            const form = document.getElementById('deleteRoomForm');
            const messageEl = document.getElementById('deleteRoomMessage');
            if (form && messageEl) {
                form.action = `/rooms/${roomId}/delete`;
                messageEl.textContent =
                    `Apakah Anda yakin ingin menghapus ruangan "${roomName}"? ` +
                    `Terdapat ${deviceCount} perangkat di dalamnya beserta konfigurasi terkait yang akan ikut terdampak.`;
                openModal('deleteRoomModal');
            }
        });
    });
});

window.SmartHomeUI = {
    showToast(message, type = 'success') {
        const container = document.getElementById('toastContainer');
        if (!container) return;

        const toast = document.createElement('div');
        toast.className = `toast ${type === 'error' ? 'is-error' : 'is-success'}`;
        toast.setAttribute('role', 'status');
        toast.textContent = message;
        container.appendChild(toast);

        setTimeout(() => {
            toast.remove();
        }, 3200);
    }
};
