#!/usr/bin/env python3
"""HTTP smoke check against the local demo. Creates a synthetic quotation and imports a synthetic carrier rate."""
import json
import time
import urllib.request
import urllib.error

BASE = 'http://localhost:8080'

def request(path, data=None, base=BASE, raw=None, content_type='application/json'):
    body = raw if raw is not None else (json.dumps(data).encode() if data is not None else None)
    headers = {'Content-Type': content_type} if body is not None else {}
    with urllib.request.urlopen(urllib.request.Request(base + path, data=body, headers=headers), timeout=10) as response:
        return json.load(response)

for port in (8081, 8082):
    for _ in range(90):
        try:
            if request('/actuator/health', base=f'http://localhost:{port}')['status'] == 'UP':
                break
        except (OSError, ValueError):
            pass
        time.sleep(2)
    else:
        raise SystemExit(f'Service on port {port} did not become healthy')

q = {'origin': 'DEHAM', 'destination': 'CNSHA', 'equipment': 'HIGH_CUBE_40', 'departure': '2027-01-12',
     'containers': 3, 'markupPercent': 10, 'eurRates': {'USD': 0.92, 'GBP': 1.17}}
result = request('/api/quotes/compare', q)
assert result['offers'], 'No matching demo rates; reset the demo if you retired all seed rates.'
assert all(o['rate']['draft']['carrier'] != 'Expired Demo' for o in result['offers'])
assert [o['pricing']['costEur'] for o in result['offers']] == sorted(o['pricing']['costEur'] for o in result['offers'])
rate = result['offers'][0]['rate']
quote = request('/api/quotes', {'rateId': rate['id'], 'request': q})
assert request('/api/quotes/' + quote['id']) == quote
preview = request('/api/imports/carrier')
assert preview['rows'] and not preview['rows'][0]['errors'], preview
# Check that a valid source can be submitted twice without duplicate rows.
first = request('/api/rates', preview['rows'][0]['draft'])
second = request('/api/rates', preview['rows'][0]['draft'])
assert first['id'] == second['id']
from pathlib import Path
csv_bytes = (Path(__file__).resolve().parents[1] / 'samples' / 'carrier-rates.csv').read_bytes()
boundary = 'FreightRateSmokeBoundary'
body = (f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="rates.csv"\r\nContent-Type: text/csv\r\n\r\n'.encode() + csv_bytes + f'\r\n--{boundary}--\r\n'.encode())
rows = request('/api/imports/csv', raw=body, content_type='multipart/form-data; boundary=' + boundary)['rows']
assert len(rows) == 3 and not rows[0]['errors'] and not rows[1]['errors'] and rows[2]['errors'], rows
print('HTTP smoke checks passed: comparison, snapshot, carrier API, CSV validation and idempotent import.')
