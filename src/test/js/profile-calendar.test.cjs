const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const { test } = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');

const script = readFileSync(join(__dirname, '../../main/resources/static/profile-calendar.js'), 'utf8');

async function agendaDebts(debts) {
    const elements = new Map();
    function element() {
        return {
            children: [], hidden: true, textContent: '', classList: { add() {} },
            setAttribute() {},
            append(...children) { this.children.push(...children); },
            replaceChildren(...children) { this.children = children; }
        };
    }
    class Today extends Date {
        constructor(...args) {
            super(...(args.length ? args : [2028, 2, 31, 12]));
        }
    }
    const context = vm.createContext({
        Date: Today,
        setInterval() {},
        document: {
            addEventListener() {},
            createDocumentFragment: element,
            createElement: element,
            getElementById(id) {
                if (!elements.has(id)) elements.set(id, element());
                return elements.get(id);
            }
        },
        apiFetch: async path => ({
            ok: true, json: async () => path === '/debts' ? debts : []
        })
    });
    vm.runInContext(script, context);
    context.initProfileCalendar();
    await new Promise(resolve => setImmediate(resolve));
    return elements.get('agenda-list').children.map(row => row.children.map(child => child.textContent));
}

const debt = {
    active: true, name: 'Fixture', startDate: '2028-01-31',
    nextPaymentDate: '2028-03-31', totalAmount: 100, monthlyPayment: 33.33
};

test('Profile agenda shows the actual final installment on its due date', async () => {
    const rows = await agendaDebts([{ ...debt, nextInstallmentAmount: 33.34 }]);
    assert.deepEqual(rows, [['Payment due', 'Fixture', '$33.34']]);
});

test('Profile agenda keeps legacy monthly amounts when the next installment is absent', async () => {
    const rows = await agendaDebts([debt, { ...debt, name: 'Legacy', nextInstallmentAmount: null }]);
    assert.deepEqual(rows, [['Payment due', 'Fixture', '$33.33'], ['Payment due', 'Legacy', '$33.33']]);
});
