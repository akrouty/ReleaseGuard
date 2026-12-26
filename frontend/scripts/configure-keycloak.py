"""Create or update only the ReleaseGuard web client in an existing local realm."""
import json
import os
from pathlib import Path
import urllib.error
import urllib.parse
import urllib.request


def request(url, method='GET', body=None, token=None, form=False):
    headers = {}
    if body is not None:
        headers['Content-Type'] = 'application/x-www-form-urlencoded' if form else 'application/json'
        body = (urllib.parse.urlencode(body) if form else json.dumps(body)).encode()
    if token:
        headers['Authorization'] = 'Bearer ' + token
    try:
        with urllib.request.urlopen(urllib.request.Request(url, data=body, headers=headers, method=method), timeout=30) as response:
            data = response.read()
            return json.loads(data) if data else None
    except urllib.error.HTTPError as error:
        raise RuntimeError(f'{method} failed with HTTP {error.code}') from None


def main():
    base = os.environ.get('KC_URL', 'http://localhost:8080').rstrip('/')
    url = urllib.parse.urlsplit(base)
    if url.scheme != 'https' and not (url.scheme == 'http' and url.hostname in ('localhost', '127.0.0.1')):
        raise ValueError('KC_URL must use HTTPS outside localhost')
    credentials = {key: os.environ.get(key) for key in ('KC_ADMIN_USERNAME', 'KC_ADMIN_PASSWORD')}
    if not all(credentials.values()):
        raise ValueError('Set KC_ADMIN_USERNAME and KC_ADMIN_PASSWORD in the process environment')
    realm_file = Path(__file__).resolve().parents[2] / 'backend/keycloak/releaseguard-realm.json'
    realm = json.loads(realm_file.read_text(encoding='utf-8-sig'))
    client = next(item for item in realm['clients'] if item['clientId'] == 'releaseguard-web')
    token = request(base + '/realms/master/protocol/openid-connect/token', 'POST', {
        'grant_type': 'password', 'client_id': 'admin-cli',
        'username': credentials['KC_ADMIN_USERNAME'], 'password': credentials['KC_ADMIN_PASSWORD']
    }, form=True)['access_token']
    clients_url = base + '/admin/realms/releaseguard/clients'
    matches = request(clients_url + '?clientId=releaseguard-web', token=token)
    if len(matches) > 1:
        raise RuntimeError('Multiple matching clients')
    if not matches:
        request(clients_url, 'POST', client, token)
        print('Client releaseguard-web created')
    else:
        current = request(clients_url + '/' + matches[0]['id'], token=token)
        current.update(client)
        request(clients_url + '/' + matches[0]['id'], 'PUT', current, token)
        print('Client releaseguard-web updated')


if __name__ == '__main__':
    try:
        main()
    except (ValueError, RuntimeError, OSError) as error:
        raise SystemExit(str(error)) from None
