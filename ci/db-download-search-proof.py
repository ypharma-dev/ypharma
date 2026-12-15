"""Prove that a fresh process can show search results after download with networking off."""
import time
import xml.etree.ElementTree as ET
import device_sweep as d

for command in [('cmd', 'connectivity', 'airplane-mode', 'enable'),
                ('svc', 'wifi', 'disable'), ('svc', 'data', 'disable')]:
    d.adb('shell', *command)
time.sleep(2)
assert d.adb('shell', 'settings', 'get', 'global', 'airplane_mode_on').strip() == '1'
d.adb('shell', 'am', 'start', '-W', '-n', d.PKG + '/com.younes.ypharma.MainActivity')
time.sleep(4)
if d.find(d.ui(), ['Guest', 'guest', 'ضيف', 'زائر']):
    assert d.tap(['Guest', 'guest', 'ضيف', 'زائر'], 'guest entry')
    time.sleep(4)
assert d.tap_edit_text(), 'Search input not found'
d.adb('shell', 'input', 'text', 'panadol')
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
