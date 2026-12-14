"""Offline structural check; does not replace Gradle/Room or Android tests."""
import json, pathlib, re, sqlite3, xml.etree.ElementTree as ET
root=pathlib.Path(__file__).resolve().parents[1]
schema=json.loads((root/'app/schemas/com.example.data.local.db.PawLifeDatabase/1.json').read_text())['database']
db=sqlite3.connect(':memory:')
db.execute('PRAGMA foreign_keys=ON')
for entity in schema['entities']:
    db.execute(entity['createSql'].replace('${TABLE_NAME}',entity['tableName']))
    for idx in entity.get('indices',[]): db.execute(idx['createSql'].replace('${TABLE_NAME}',entity['tableName']))
db.execute("""INSERT INTO pet_profiles(id,name,species,sex,preferredWeightUnit,neuteredStatus,createdAtEpochMillis,updatedAtEpochMillis) VALUES ('p','Pati','cat','unknown','kg','unknown',0,0)""")
db.execute("""INSERT INTO pet_profiles(id,name,species,sex,preferredWeightUnit,neuteredStatus,createdAtEpochMillis,updatedAtEpochMillis) VALUES ('q','Milo','dog','unknown','kg','unknown',0,0)""")
source=root/'app/src/main/java/com/example/data/local/db/PawLifeDatabase.kt'
for sql in re.findall(r'db.execSQL\("([^"]+)"\)',source.read_text()): db.execute(sql)
assert db.execute("SELECT name FROM pet_profiles WHERE id='p'").fetchone()==('Pati',)
db.execute("INSERT INTO care_plans VALUES ('plan','p','MEDICATION','Medicine',1,'ml','',10,480,'DAILY',null,1,0,1,'{}',null,null)")
db.execute("INSERT INTO care_entries VALUES ('entry','p','MEDICATION','Medicine',1,'ml','',0,'plan','plan:10','DONE','{}',null,null)")
try:
    db.execute("INSERT INTO care_entries VALUES ('entry2','p','MEDICATION','Medicine',1,'ml','',0,'plan','plan:10','DONE','{}',null,null)")
    raise AssertionError('Duplicate occurrence accepted')
except sqlite3.IntegrityError: pass
db.execute("UPDATE pet_profiles SET name='Updated' WHERE id='p'")
assert db.execute("SELECT COUNT(*) FROM care_entries WHERE petId='p'").fetchone()==(1,)
assert db.execute("SELECT COUNT(*) FROM care_entries WHERE petId='q'").fetchone()==(0,)
db.execute("INSERT INTO walk_sessions VALUES ('walk','p',0,null,1,0,'FINISHED',1)")
db.execute("INSERT INTO walk_points(sessionId,lat,lon,at) VALUES ('walk',1,2,1)")
db.execute("DELETE FROM pet_profiles WHERE id='p'")
for table in ['care_entries','care_plans','walk_sessions','walk_points']:
    assert db.execute('SELECT COUNT(*) FROM '+table).fetchone()==(0,),table
assert db.execute('PRAGMA foreign_key_check').fetchall()==[]
print('PASS: SQLite v1 migration, profile preservation, duplicate slots, pet isolation, cascade deletion')
text=(root/'app/src/main/java/com/example/core/i18n/CareText.kt').read_text()
key_expression=re.search(r'keys = \((.*?)\)\.split',text,re.S).group(1)
keys=''.join(re.findall(r'"([^"]*)"',key_expression)).split()
rows=re.findall(r'row\("([^"]+)"\)',text)
assert len(rows)==10 and len(keys)==len(set(keys))
assert all(len(r.split('|'))==len(keys) and all(r.split('|')) for r in rows)
print(f'PASS: {len(rows)} languages, {len(keys)} keys each')
for path in ['app/src/main/AndroidManifest.xml','app/src/main/res/xml/backup_rules.xml','app/src/main/res/xml/data_extraction_rules.xml']:
    ET.parse(root/path)
print('PASS: Manifest and backup rules XML parse')
