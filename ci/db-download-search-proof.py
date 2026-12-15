"""Prove that a fresh process can show search results after download with networking off."""
import time
import xml.etree.ElementTree as ET
import device_sweep as d

for command in [('cmd', 'connectivity', 'airplane-mode', 'enable'),
                ('svc', 'wifi', 'disable'), ('svc', 'data', 'disable')]:
    d.adb('shell', *command)
time.sleep(2)
assert d.adb('shell', 'settings', 'get', 'global', 'airplane_mode_on').strip() == '1'
launch = d.adb('shell', 'am', 'start', '-W', '-n', d.PKG + '/com.younes.ypharma.MainActivity')
print(launch)
time.sleep(9)
d.check_alive('first launch after download')
for _ in range(12):
    xml = d.ui()
    field = d.find(xml, ['resource-id="home-search-query"']) or d.find(xml, ['resource-id="home-search-field"'])
    if field is not None:
        d.adb('shell', 'input', 'tap', str(field[0]), str(field[1]))
        time.sleep(2)
        d.adb('shell', 'input', 'text', 'panadol')
        time.sleep(2)
        if 'panadol' in d.ui().lower():
            break
    guest = d.find(xml, ['Continue as Guest', 'تصفح كضيف'])
    if guest is not None:
        d.adb('shell', 'input', 'tap', str(guest[0]), str(guest[1]))
    time.sleep(2)
else:
    d.shot('offline-search-input-failed')
    raise AssertionError('Search input did not receive the query after app restart')
for _ in range(10):
    time.sleep(2)
    xml = d.ui()
    try:
        nodes = list(ET.fromstring(xml).iter('node'))
    except ET.ParseError:
        continue
    if any('panadol' in n.get('text', '').lower() and
           'EditText' not in n.get('class', '') and
           n.get('resource-id') not in ('home-search-query', 'home-search-field') for n in nodes):
        break
else:
    d.shot('offline-search-failed')
    raise AssertionError('No rendered Panadol result after downloading and disconnecting')
d.check_alive('offline search after download')
d.shot('offline-search-result')
