#!/usr/bin/env python3
"""Static checks; not a substitute for live Android, RLS or Billing tests."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
src=root/'app/src/main/java/com/example'
text=(src/'core/i18n/CloudText.kt').read_text()
keys=re.search(r'private val keys="([^"]+)"',text).group(1).split()
rows=re.findall(r'row\("([^"]+)"\)',text)
assert len(rows)==10 and all(len(r.split('|'))==len(keys) for r in rows)
sql=(root/'backend/pawlife_schema.sql').read_text()
for table in ['paw_entitlements','paw_purchase_tokens','paw_snapshots','paw_members']:
    assert f'alter table public.{table} enable row level security' in sql
assert 'grant all on public.paw_entitlements' in sql and 'to service_role' in sql
assert 'from anon,authenticated' in sql
assert "new.revision<>old.revision+1" in sql
assert "m.role='editor'" in sql
assert not re.search(r'grant[^;]+to anon\b',sql,re.I)
for color in ['254C3B','E0EBE2','F8F6F0','CDA879','192C25']:
    assert color in (src/'ui/theme/Color.kt').read_text()
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml')
ns='{http://schemas.android.com/apk/res/android}'
assert manifest.find('application').get(ns+'usesCleartextTraffic')=='false'
assert 'service_role' not in (src/'core/cloud/PawCloud.kt').read_text()
print(f'PASS: approved palette, 10 languages ({len(keys)} labels), HTTPS-only configuration, static RLS/revision checks')
