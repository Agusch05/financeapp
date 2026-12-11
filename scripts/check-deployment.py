"""Exercise two isolated sessions against the disposable CI database."""
import json
import sys
from http.cookiejar import CookieJar
from urllib import parse, request, error

base = 'http://localhost:8080'
def client():
    return request.build_opener(request.HTTPCookieProcessor(CookieJar()))

def call(browser, path, data=None, *, form=False, expected=200):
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
        response = browser.open(request.Request(base + path, body, headers))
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
    call(alice, '/incomes', {'source': 'CI fixture', 'amount': 12, 'date': '2026-01-01'})
assert [i['source'] for i in call(alice, '/incomes')] == ['CI fixture']
assert call(bob, '/incomes') == []
