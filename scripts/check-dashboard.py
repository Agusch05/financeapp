"""Exercise the real dashboard HTML, styles, theme and navigation in headless Chrome."""
from pathlib import Path
import re
import shutil
import subprocess
import tempfile

source = Path("src/main/resources/static")
with tempfile.TemporaryDirectory() as temp:
    root = Path(temp)
    shutil.copytree(source / "css", root / "css")
    shutil.copy(source / "dashboard-overview.js", root)
    page = (source / "dashboard.html").read_text()
    page = re.sub(r'    <(?:link|script) [^\n]*https://[^\n]*', '', page)
    page = page.replace('<script src="/session.js"></script>', """
    <script>
        class Chart { destroy() {} resize() {} }
        async function apiFetch(path) {
            const date = localDateValue();
            const data = {
                '/me': {name: 'Test'},
                '/incomes': [{amount: 100, date, source: 'Salary'}],
                '/expenses': [{amount: 12.25, date, description: 'Lunch', category:{name:'Food'}}]
            };
            return {ok: true, json: async () => data[path.slice(path.lastIndexOf('/'))] || []};
        }
    </script>""")
    page = page.replace('</body>', """
    <script>
        function verify(expected) {
            const active = document.querySelectorAll('.dashboard-sections .active');
            const visible = [...document.querySelectorAll('.tab-content')].filter(el => el.offsetWidth);
            if (active.length !== 1 || visible.length !== 1 ||
                active[0].dataset.tab !== expected || visible[0].id !== expected + 'Tab' ||
                active[0].getAttribute('aria-current') !== 'page' ||
                getComputedStyle(active[0]).backgroundColor !== 'rgb(255, 255, 255)') {
                throw Error('Selection mismatch for ' + expected);
            }
        }
        window.addEventListener('load', async () => {
            const nextHash = () => new Promise(resolve => window.addEventListener('hashchange', resolve, {once:true}));
            const original = location.hash.slice(1) || 'expenses';
            verify(original);
            applyColorTheme('#8b5cf6');
            verify(original);
            const changed = nextHash();
            document.querySelector('[data-tab="incomes"]').click();
            await changed;
            verify('incomes');
            applyColorTheme('dark');
            verify('incomes');
            const back = nextHash();
            history.back();
            await back;
            verify(original);
            const net = document.getElementById('month-net');
            if (net.textContent !== '$87.75') throw Error('Invalid monthly net: ' + net.textContent);
            document.getElementById('previous-month').click();
            if (net.textContent !== '$0.00') throw Error('Wrong month');
            document.body.dataset.verified = 'yes';
        });
    </script></body>""")
    dashboard = root / "dashboard.html"
    dashboard.write_text(page)
    for width, fragment in [(1280, ''), (390, '#debts')]:
        result = subprocess.run([
            'google-chrome', '--headless', '--disable-gpu', '--no-sandbox',
            '--user-data-dir=' + str(root / 'browser'), '--window-size=' + str(width) + ',850',
            '--virtual-time-budget=5000', '--enable-logging=stderr', '--dump-dom',
            dashboard.as_uri() + fragment
        ], capture_output=True, text=True, timeout=40, check=True)
        if 'data-verified="yes"' not in result.stdout:
            print(result.stderr[-3000:])
            raise AssertionError(f"Dashboard check failed at width {width}")
