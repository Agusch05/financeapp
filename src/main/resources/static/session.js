async function apiFetch(url, options = {}) {
    const headers = new Headers(options.headers);
    if (options.method && !['GET', 'HEAD'].includes(options.method.toUpperCase())) {
        const csrf = await fetch('/csrf', {cache: 'no-store'});
        if (!csrf.ok) throw new Error('Session unavailable');
        headers.set('X-CSRF-TOKEN', await csrf.text());
    }
    const response = await fetch(url, {...options, headers});
    if (response.status === 401 && !['/login.html', '/register.html'].includes(location.pathname))
        location.replace('/login.html');
    return response;
}

async function signIn(username, password) {
    return apiFetch('/session', {method: 'POST', body: new URLSearchParams({username, password})});
}

async function logout() {
    const response = await apiFetch('/logout', {method: 'POST'});
    if (response.ok) location.replace('/login.html');
}
