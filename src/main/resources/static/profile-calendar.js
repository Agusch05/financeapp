function initProfileCalendar() {
    const byId = id => document.getElementById(id);
    const today = new Date();
    let selected = new Date(today);
    let weekly = false;
    let entries = new Map();
    let loaded = false;
    let busy = false;
    const amount = new Intl.NumberFormat('en', { maximumFractionDigits: 2 });
    const dateLabel = (date, options) => date.toLocaleDateString('en', options);
    const dayKey = date => [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-');
    const offset = (date, days) => new Date(date.getFullYear(), date.getMonth(), date.getDate() + days);
    function render() {
        const first = weekly ? selected : new Date(selected.getFullYear(), selected.getMonth(), 1);
        const start = offset(first, -((first.getDay() + 6) % 7));
        const length = weekly ? 7 : 7 * Math.ceil((((first.getDay() + 6) % 7) + new Date(first.getFullYear(), first.getMonth() + 1, 0).getDate()) / 7);
        const end = offset(start, length - 1);
        byId('period-title').textContent = weekly
            ? dateLabel(start, {month:'short',day:'numeric'}) + ' – ' + dateLabel(end, {month:'short',day:'numeric',year:'numeric'})
            : dateLabel(selected, {month:'long',year:'numeric'});
        const days = document.createDocumentFragment();
        for (let i = 0; i < length; i++) {
            const date = offset(start, i);
            const key = dayKey(date);
            const items = entries.get(key) || [];
            const button = document.createElement('button');
            button.className = 'planner-day';
            if (!weekly && date.getMonth() !== selected.getMonth()) button.classList.add('outside');
            if (key === dayKey(new Date())) button.setAttribute('aria-current', 'date');
            button.setAttribute('aria-pressed', String(key === dayKey(selected)));
            button.setAttribute('aria-label', dateLabel(date, {dateStyle:'full'}) + (loaded ? ', ' + items.length + ' events' : ''));
            button.textContent = date.getDate();
            const dots = document.createElement('span');
            dots.className = 'planner-dots';
            for (const type of new Set(items.map(item => item.type))) {
                const dot = document.createElement('i');
                dot.className = type;
                dots.append(dot);
            }
            button.append(dots);
            button.onclick = () => { selected = date; render(); byId('planner-days').querySelector('[aria-pressed="true"]').focus(); };
            days.append(button);
        }
        byId('planner-days').replaceChildren(days);
        byId('agenda-date').textContent = dateLabel(selected, {weekday:'long', month:'short', day:'numeric'});
        const list = byId('agenda-list');
        list.replaceChildren();
        for (const item of entries.get(dayKey(selected)) || []) {
            const row = document.createElement('li');
            const label = document.createElement('small');
            label.className = item.type;
            label.textContent = item.label;
            const name = document.createElement('span');
            name.textContent = item.name;
            const value = document.createElement('strong');
            value.textContent = '$' + amount.format(item.amount);
            row.append(label, name, value);
            list.append(row);
        }
        if (byId('calendar-retry').hidden) byId('calendar-status').textContent = loaded
            ? (list.children.length ? '' : 'No financial activity on this day.') : 'Loading activity…';
        byId('month-view').setAttribute('aria-pressed', String(!weekly));
        byId('week-view').setAttribute('aria-pressed', String(weekly));
    }
    function move(direction) {
        if (weekly) selected = offset(selected, direction * 7);
        else {
            const month = new Date(selected.getFullYear(), selected.getMonth() + direction, 1);
            const last = new Date(month.getFullYear(), month.getMonth() + 1, 0).getDate();
            month.setDate(Math.min(selected.getDate(), last));
            selected = month;
        }
        render();
    }
    async function reload() {
        if (busy || document.hidden) return;
        busy = true;
        try {
            const [expenses, incomes, debts] = await Promise.all(['/expenses','/incomes','/debts'].map(async path => {
                const result = await apiFetch(path);
                if (!result.ok) throw new Error('Calendar unavailable');
                return result.json();
            }));
            const next = new Map();
            function add(date, type, label, name, value) {
                if (!date) return;
                if (!next.has(date)) next.set(date, []);
                next.get(date).push({type, label, name, amount:value});
            }
            expenses.forEach(e => add(e.date, 'expense', 'Expense', e.description || e.category?.name || 'Expense', e.amount));
            incomes.forEach(i => add(i.date, 'income', 'Income', i.source || 'Income', i.amount));
            debts.forEach(d => {
                if (d.active) {
                    add(d.startDate, 'debt', 'Debt opened', d.name, d.totalAmount);
                    add(d.nextPaymentDate, 'debt', 'Payment due', d.name, d.nextInstallmentAmount ?? d.monthlyPayment);
                } else add(d.endDate, 'debt', 'Debt paid', d.name, d.totalAmount);
            });
            entries = next;
            loaded = true;
            byId('calendar-retry').hidden = true;
            render();
        } catch {
            byId('calendar-status').textContent = 'Could not refresh financial activity.';
            byId('calendar-retry').hidden = false;
        } finally { busy = false; }
    }
    byId('prev-period').onclick = () => move(-1);
    byId('next-period').onclick = () => move(1);
    byId('current-period').onclick = () => { selected = new Date(); render(); };
    byId('month-view').onclick = () => { weekly = false; render(); };
    byId('week-view').onclick = () => { weekly = true; render(); };
    byId('calendar-retry').onclick = reload;
    render();
    reload();
    setInterval(reload, 30000);
    document.addEventListener('visibilitychange', reload);
}
