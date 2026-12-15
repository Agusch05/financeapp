const overviewStatus = new Map();
const overviewMoney = new Intl.NumberFormat('en-US', {style: 'currency', currency: 'USD'});
let overviewMonth = new Date();
overviewMonth.setDate(1);

function sumCents(records) {
    return records.reduce((total, record) => total + Math.round(record.amount * 100), 0);
}

function reportOverview(dataset, success) {
    overviewStatus.set(dataset, success);
    renderOverview();
}

function renderOverview() {
    const element = id => document.getElementById(id);
    const period = localDateValue(overviewMonth).slice(0, 7);
    element('summary-month').textContent = overviewMonth.toLocaleDateString('en', {month:'long', year:'numeric'});
    const failed = [...overviewStatus].filter(([, success]) => !success).map(([key]) => key);
    element('summary-status').textContent = failed.length
        ? 'Could not refresh ' + failed.join(', ') + '. Retrying automatically.'
        : overviewStatus.size < 3 ? 'Loading activity…' : '';
    if (overviewStatus.get('Expenses') && overviewStatus.get('Incomes')) {
        const inPeriod = row => row.date?.slice(0, 7) === period;
        const expenses = allExpenses.filter(inPeriod);
        const income = sumCents(allIncomes.filter(inPeriod));
        const spent = sumCents(expenses);
        const scale = Math.max(1, income, spent);
        element('month-net').textContent = overviewMoney.format((income - spent) / 100);
        element('month-in').textContent = overviewMoney.format(income / 100);
        element('month-out').textContent = overviewMoney.format(spent / 100);
        element('income-bar').style.width = (100 * income / scale) + '%';
        element('expense-bar').style.width = (100 * spent / scale) + '%';
        const groups = new Map();
        for (const expense of expenses) {
            const name = expense.category?.name || 'Uncategorized';
            groups.set(name, (groups.get(name) || 0) + Math.round(expense.amount * 100));
        }
        const largest = [...groups].sort((a,b) => b[1] - a[1])[0];
        element('top-category').textContent = largest
            ? 'Top category · ' + largest[0] + ' · ' + overviewMoney.format(largest[1] / 100)
            : 'No expenses for this month.';
    } else {
        for (const id of ['month-net','month-in','month-out','top-category']) element(id).textContent = '—';
        for (const id of ['income-bar','expense-bar']) element(id).style.width = '0%';
    }

    const list = element('payment-preview');
    list.replaceChildren();
    if (!overviewStatus.get('Debts')) return;
    const payments = allDebts.filter(d => d.active && d.nextPaymentDate)
        .sort((a,b) => a.nextPaymentDate.localeCompare(b.nextPaymentDate)).slice(0, 3);
    if (!payments.length) {
        const empty = document.createElement('li');
        empty.textContent = 'No payments due.';
        list.append(empty);
    }
    const today = localDateValue();
    for (const debt of payments) {
        const row = document.createElement('li');
        const date = document.createElement('time');
        date.dateTime = debt.nextPaymentDate;
        date.textContent = new Date(date.dateTime + 'T12:00:00').toLocaleDateString('en', {day:'numeric',month:'short',year:'numeric'});
        if (date.dateTime < today) {
            date.className = 'overdue';
            date.textContent += ' · Overdue';
        } else if (date.dateTime === today) date.textContent += ' · Today';
        const title = document.createElement('span');
        title.textContent = debt.name;
        const amount = document.createElement('strong');
        amount.textContent = overviewMoney.format(debt.monthlyPayment);
        row.append(date, title, amount);
        list.append(row);
    }
}

document.addEventListener('DOMContentLoaded', () => {
    function shiftMonth(direction) {
        overviewMonth.setMonth(overviewMonth.getMonth() + direction, 1);
        renderOverview();
    }
    document.getElementById('previous-month').onclick = () => shiftMonth(-1);
    document.getElementById('next-month').onclick = () => shiftMonth(1);
    document.getElementById('reset-month').onclick = () => {
        overviewMonth = new Date();
        shiftMonth(0);
    };
    renderOverview();
});
