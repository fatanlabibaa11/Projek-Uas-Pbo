(() => {
    const stack = document.querySelector('[data-room-status-url]');
    if (!stack) return;

    const toolbar = document.querySelector('[data-room-toolbar]');
    const filter = document.getElementById('roomFilter');
    const sync = document.querySelector('[data-room-sync]');
    const reload = document.querySelector('[data-room-reload]');
    const empty = document.querySelector('[data-room-empty]');
    const cards = new Map(Array.from(stack.children, (card) => [card.dataset.roomId, card]));
    const decimal = new Intl.NumberFormat('id-ID', { maximumFractionDigits: 1 });
    const integer = new Intl.NumberFormat('id-ID', { maximumFractionDigits: 0 });
    const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');
    const powerFrames = new WeakMap();
    const highlights = new WeakMap();
    let timer;
    let refreshing = false;

    function setSync(message, state) {
        if (sync.textContent !== message) sync.textContent = message;
        toolbar.dataset.sync = state;
    }

    function applyFilter() {
        let visible = 0;
        for (const card of cards.values()) {
            const matches = filter.value === 'all'
                || (filter.value === 'occupied' && card.dataset.occupied === 'true')
                || (filter.value === 'active' && card.dataset.active === 'true');
            card.hidden = card.dataset.removed === 'true' || !matches;
            if (!card.hidden) visible++;
        }
        empty.hidden = visible > 0;
    }

    function updatePower(element, watts, animate) {
        const previous = Number(element.dataset.roomPower);
        if (previous === watts) return;
        element.dataset.roomPower = watts;
        const pending = powerFrames.get(element);
        if (pending !== undefined) cancelAnimationFrame(pending);
        const write = (value) => {
            element.textContent = `${decimal.format(value)} W`;
        };
        if (!animate) {
            powerFrames.delete(element);
            write(watts);
            return;
        }

        const start = performance.now();
        function tick(now) {
            const progress = Math.max(0, Math.min(1, (now - start) / 420));
            if (progress === 1 || reducedMotion.matches || element.closest('[hidden]')) {
                write(watts);
                powerFrames.delete(element);
                return;
            }
            write(previous + (watts - previous) * (1 - (1 - progress) ** 3));
            powerFrames.set(element, requestAnimationFrame(tick));
        }
        powerFrames.set(element, requestAnimationFrame(tick));
    }

    function updateCard(card, room) {
        const active = room.activeDevices > 0;
        const count = `${room.totalDevices} perangkat (${room.activeDevices} aktif)`;
        const power = card.querySelector('[data-room-power]');
        const deviceChanged = card.querySelector('[data-device-count]').textContent.trim() !== count
            || Number(power.dataset.roomPower) !== room.totalActiveWatt;
        const animate = !document.hidden && !card.hidden && !reducedMotion.matches;
        card.dataset.occupied = String(room.personPresent);
        card.dataset.active = String(active);

        function show(selector, value) {
            const element = card.querySelector(selector);
            if (element.textContent !== value) element.textContent = value;
        }

        show('.room-card-title', room.roomName);
        show('[data-device-count]', count);
        show('[data-temperature]', `Suhu ${decimal.format(room.temperature)} °C`);
        show('[data-light]', `Cahaya ${integer.format(room.lightIntensity)} lx`);
        show('[data-occupancy]', room.personPresent ? 'Ada orang' : 'Kosong');
        updatePower(power, room.totalActiveWatt, animate);

        if (animate && deviceChanged) {
            highlights.get(card)?.cancel();
            highlights.set(card, card.animate(
                [{ backgroundColor: 'var(--accent-teal-soft)' }, { backgroundColor: getComputedStyle(card).backgroundColor }],
                { duration: 620, easing: 'ease-out' }
            ));
        }

        const context = card.querySelector('[data-room-context]');
        let message = '';
        if (!room.personPresent && active) {
            message = 'Ruangan kosong, perangkat masih aktif.';
        } else if (room.personPresent && room.lightIntensity < 100) {
            message = 'Ada orang dan cahaya ruangan redup.';
        }
        show('[data-room-context]', message);
        context.hidden = !message;
        card.querySelector('[data-edit-room-id]').dataset.editRoomName = room.roomName;
        const deleteButton = card.querySelector('[data-delete-room-id]');
        deleteButton.dataset.deleteRoomName = room.roomName;
        deleteButton.dataset.deleteRoomDevices = room.totalDevices;
    }

    async function refresh() {
        clearTimeout(timer);
        if (document.hidden || refreshing) return;
        refreshing = true;
        try {
            const response = await fetch(stack.dataset.roomStatusUrl, {
                cache: 'no-store',
                signal: AbortSignal.timeout(5000)
            });
            if (!response.ok) throw new Error('Gagal memuat status ruangan');

            const rooms = await response.json();
            const byId = new Map(rooms.map((room) => [String(room.roomId), room]));
            let listChanged = byId.size !== cards.size;
            for (const [id, card] of cards) {
                const room = byId.get(id);
                card.dataset.removed = String(!room);
                if (room) updateCard(card, room);
                else listChanged = true;
            }
            applyFilter();
            reload.hidden = !listChanged;
            setSync(listChanged ? 'Daftar ruangan berubah.' : 'Pembaruan otomatis aktif', listChanged ? 'stale' : 'live');
        } catch {
            setSync('Pembaruan tertunda. Mencoba lagi…', 'stale');
        } finally {
            refreshing = false;
            if (!document.hidden) timer = setTimeout(refresh, 4000);
        }
    }

    toolbar.hidden = false;
    filter.addEventListener('change', applyFilter);
    document.addEventListener('visibilitychange', refresh);
    refresh();
})();
