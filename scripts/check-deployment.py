"""Exercise two isolated sessions against the disposable CI database."""
import json
import sys
from decimal import Decimal
from http.cookiejar import CookieJar
from urllib import parse, request, error

base = 'http://localhost:8080'
def client():
    return request.build_opener(request.HTTPCookieProcessor(CookieJar()))

def call(browser, path, data=None, *, form=False, method=None, expected=200):
    headers = {}
    body = None
    if data is not None:
        with browser.open(base + '/csrf') as response:
            headers['X-CSRF-TOKEN'] = response.read().decode()
        if form:
            body = parse.urlencode(data).encode()
        else:
            headers['Content-Type'] = 'application/json'
            body = json.dumps(data).encode()
    try:
        response = browser.open(request.Request(base + path, body, headers, method=method))
    except error.HTTPError as exc:
        response = exc
    with response:
        assert response.status == expected, (path, response.status, expected)
        raw = response.read()
        return json.loads(raw) if raw and expected < 400 else None

def account(name, register):
    browser = client()
    password = 'integration-test-only'
    if register:
        row = call(browser, '/users', {'name': name, 'password': password})
        assert set(row) == {'id', 'name'}
    call(browser, '/session', {'username': name, 'password': password}, form=True, expected=204)
    return browser

first = sys.argv[1] == 'create'
call(client(), '/incomes', expected=401)
alice = account('alice', first)
bob = account('bob', first)
if first:
    for bad in (0, -12):
        call(alice, '/incomes', {'amount': bad, 'source': 'Rejected', 'date': '2026-01-01'}, expected=400)
        call(alice, '/expenses', {'amount': bad, 'date': '2026-01-01'}, expected=400)
    expense = call(alice, '/expenses', {'amount': 2.75, 'date': '2026-01-01'})
    path = f"/expenses/{expense['id']}"
    for bad in (0, -12):
        call(alice, path, {'amount': bad, 'date': '2026-01-01'}, method='PUT', expected=400)
    assert call(alice, path)['amount'] == 2.75
    assert call(alice, path, {'amount': 3.20, 'date': '2026-01-01'}, method='PUT')['amount'] == 3.20
    call(alice, '/incomes', {'source': 'CI fixture', 'amount': 12.75, 'date': '2026-01-01'})
assert [i['source'] for i in call(alice, '/incomes')] == ['CI fixture']
assert call(bob, '/incomes') == []
assert [expense['amount'] for expense in call(alice, '/expenses')] == [3.20]
assert call(bob, '/expenses') == []


def cents(amount):
    return Decimal(str(amount)).quantize(Decimal('0.01'))

if first:
    debt = call(alice, '/debts', {
        'name': 'CI installment fixture', 'totalAmount': 100, 'monthlyPayment': 100 / 3,
        'totalMonths': 3, 'remainingMonths': 3, 'remainingAmount': 100,
        'interestRate': 0, 'startDate': '2028-01-31',
    })
    assert cents(debt['nextInstallmentAmount']) == Decimal('33.33')
    debt = call(alice, f"/debts/{debt['id']}/pay", {})
    assert cents(debt['remainingAmount']) == Decimal('66.67')
    assert debt['nextPaymentDate'] == '2028-03-31'
else:
    debt, = call(alice, '/debts')
    assert debt['remainingMonths'] == 2
    assert cents(debt['remainingAmount']) == Decimal('66.67')
    path = f"/debts/{debt['id']}"
    debt = call(alice, path + '/pay', {})
    assert cents(debt['nextInstallmentAmount']) == Decimal('33.34')
    debt = call(alice, path + '/pay', {})
    assert not debt['active'] and debt['remainingAmount'] == 0
    payments = sorted(call(alice, path + '/payments'), key=lambda payment: payment['monthNumber'])
    amounts = [cents(payment['amount']) for payment in payments]
    assert amounts == list(map(Decimal, ('33.33', '33.33', '33.34')))
    assert sum(amounts) == Decimal('100.00')

# Keep a separate account for the new interest-bearing fixed repayment plan.
borrower = account('interest-fixture', first)
if first:
    quote_path = '/debts/installment-preview'
    quote = call(borrower, quote_path, {'amount': 100, 'months': 3, 'annualRate': 12})
    assert quote == {'totalCents': 10201, 'regularCents': 3400, 'finalCents': 3401}
    payload = {'name': 'CI interest fixture', 'totalAmount': 100, 'monthlyPayment': 1,
               'totalMonths': 3, 'remainingMonths': 1, 'remainingAmount': 1,
               'interestRate': 12, 'startDate': '2028-01-31'}
    call(borrower, '/debts', {**payload, 'interestRate': -12}, expected=400)
    debt = call(borrower, '/debts', payload)
    assert cents(debt['remainingAmount']) == Decimal('102.01')
    assert cents(debt['nextInstallmentAmount']) == Decimal('34.00')
    debt = call(borrower, f"/debts/{debt['id']}/pay", {})
    assert cents(debt['remainingAmount']) == Decimal('68.01')
    assert debt['nextPaymentDate'] == '2028-03-31'
else:
    debt, = call(borrower, '/debts')
    assert debt['remainingMonths'] == 2
    assert cents(debt['remainingAmount']) == Decimal('68.01')
    path = f"/debts/{debt['id']}"
    debt = call(borrower, path + '/pay', {})
    assert cents(debt['remainingAmount']) == Decimal('34.01')
    assert cents(debt['nextInstallmentAmount']) == Decimal('34.01')
    debt = call(borrower, path + '/pay', {})
    assert not debt['active'] and debt['remainingAmount'] == 0
    payments = sorted(call(borrower, path + '/payments'), key=lambda payment: payment['monthNumber'])
    amounts = [cents(payment['amount']) for payment in payments]
    assert amounts == list(map(Decimal, ('34.00', '34.00', '34.01')))
    assert sum(amounts) == Decimal('102.01')
