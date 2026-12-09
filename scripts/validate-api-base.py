"""Fail closed for release endpoints; no credentials, query strings, or fragments."""
import sys
from urllib.parse import urlsplit

def valid(value):
    try:
        u = urlsplit(value)
        return (u.scheme == 'https' and bool(u.hostname) and not u.username and not u.password
                and not u.query and not u.fragment and u.path.rstrip('/') == '/api/v1'
                and not any(c.isspace() for c in value) and (u.port is None or 1 <= u.port <= 65535))
    except ValueError:
        return False

if __name__ == '__main__':
    if len(sys.argv) != 2 or not valid(sys.argv[1]):
        sys.exit('Supply an HTTPS URL ending in /api/v1, without credentials, query or fragment.')
