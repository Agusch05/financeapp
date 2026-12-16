const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const { test } = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');

process.env.TZ = 'America/Montevideo';
const html = readFileSync(join(__dirname, '../../main/resources/static/dashboard.html'), 'utf8');
const script = html.match(/<script>([\s\S]*?)<\/script>/)[1];

function dashboard(values = {}) {
    const elements = new Map();
    const ready = [];
    const debts = [];
    const alerts = [];

    class FixedDate extends Date {
        constructor(...args) {
            super(...(args.length ? args : ['2026-12-14T01:30:00Z']));
        }
    }

    const context = vm.createContext({
        Date: FixedDate,
        setInterval: () => {},
        window: { location: { origin: 'http://localhost' } },
        document: {
            addEventListener: (name, callback) => {
                if (name === 'DOMContentLoaded') ready.push(callback);
            },
            getElementById: id => {
                if (!elements.has(id)) elements.set(id, { value: values[id] ?? '', addEventListener() {} });
                return elements.get(id);
            }
        },
        apiFetch: async (url, options) => {
            if (options?.method === 'POST') debts.push(JSON.parse(options.body));
            return { ok: true, json: async () => ({ name: 'Test' }) };
        },
        alert: message => alerts.push(message)
    });

    vm.runInContext(script, context);
    for (const fn of ['setupTabs', 'loadCategories', 'loadExpenses', 'loadIncomes', 'loadDebts', 'showToast']) {
        context[fn] = () => {};
    }
    return { context, elements, ready, debts, alerts };
}

const form = { debtName: 'Test', debtAmount: '25.50', totalMonths: '2', interestRate: '0' };

test('sets expense and income defaults to the local day before UTC midnight rollover', async () => {
    const d = dashboard();
    await d.ready[0]();
    assert.equal(d.elements.get('expenseDate').value, '2026-12-13');
    assert.equal(d.elements.get('incomeDate').value, '2026-12-13');
});

test('bases the estimated end date on the selected start and clips to a shorter month', async () => {
    const d = dashboard({ ...form, debtStartDate: '2028-01-31', totalMonths: '1' });
    await d.context.addDebt();
    assert.equal(d.debts.length, 1);
    assert.equal(d.debts[0].startDate, '2028-01-31');
    assert.equal(d.debts[0].endDate, '2028-02-29');
    assert.equal(d.debts[0].monthlyPayment, 25.50);
});

test('uses the local day for an omitted start date and handles the new year', async () => {
    const d = dashboard(form);
    await d.context.addDebt();
    assert.equal(d.debts.length, 1);
    assert.equal(d.debts[0].startDate, '2026-12-13');
    assert.equal(d.debts[0].endDate, '2027-02-13');
    assert.equal(d.debts[0].monthlyPayment, 12.75);
});

test('continues rejecting zero and negative amounts before submitting', async () => {
    for (const debtAmount of ['0', '-1']) {
        const d = dashboard({ ...form, debtAmount });
        await d.context.addDebt();
        assert.equal(d.debts.length, 0);
        assert.equal(d.alerts.length, 1);
    }
});

test('shows and submits the reconciled interest-free installment preview', async () => {
    const d = dashboard({ ...form, debtAmount: '100', totalMonths: '3' });
    d.context.calculateMonthlyPayment();
    assert.equal(d.elements.get('calculatedMonthlyPayment').textContent, '$33.33');
    assert.equal(d.elements.get('finalInstallmentPreview').hidden, false);
    assert.equal(d.elements.get('finalInstallmentAmount').textContent, '$33.34');
    await d.context.addDebt();
    assert.equal(d.debts[0].monthlyPayment, 33.33);
    assert.equal(d.elements.get('finalInstallmentPreview').hidden, true);
});

test('does not submit amounts that cannot make positive cent installments', async () => {
    for (const debtAmount of ['0.02', '10.001']) {
        const d = dashboard({ ...form, debtAmount, totalMonths: '3' });
        await d.context.addDebt();
        assert.equal(d.debts.length, 0);
        assert.equal(d.alerts.length, 1);
    }
});
