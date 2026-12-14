"""Offline structural checks; Android CI is required in addition."""
import json,pathlib,re,sqlite3
root=pathlib.Path(__file__).resolve().parents[1]
schema=json.loads((root/'app/schemas/com.example.data.local.db.PawLifeDatabase/2.json').read_text())['database']
db=sqlite3.connect(':memory:'); db.execute('PRAGMA foreign_keys=ON')
for e in schema['entities']:
    db.execute(e['createSql'].replace('${TABLE_NAME}',e['tableName']))
    for idx in e.get('indices',[]):db.execute(idx['createSql'].replace('${TABLE_NAME}',e['tableName']))
for pet in ('p','q'):
    db.execute("INSERT INTO pet_profiles(id,name,species,sex,preferredWeightUnit,neuteredStatus,createdAtEpochMillis,updatedAtEpochMillis) VALUES (?,?,'cat','unknown','kg','unknown',0,0)",(pet,pet))
db.execute("INSERT INTO care_entries VALUES ('e','p','VACCINE','Vaccine',null,'','',0,null,null,'DONE','{}',null,null)")
source=(root/'app/src/main/java/com/example/data/local/db/PawLifeDatabase.kt').read_text().split('val MIGRATION_2_3',1)[1]
for sql in re.findall(r'db.execSQL\("([^"]+)"\)',source):db.execute(sql)
assert db.execute("SELECT title FROM care_entries WHERE petId='p'").fetchone()==('Vaccine',)
db.execute("INSERT INTO life_records VALUES ('r','p','EXPENSE','VET','Checkup',2000,'USD',20000,'')")
db.execute("INSERT INTO life_goals VALUES ('p','EXPENSE','USD',5000)")
db.execute("INSERT INTO pet_documents VALUES ('d','p','LAB','Report','application/pdf',10,0)")
db.execute("INSERT INTO pet_document_chunks VALUES ('d',0,?)",(b'%PDF-1.7',))
assert db.execute("SELECT count(*) FROM pet_documents WHERE petId='q'").fetchone()==(0,)
db.execute("DELETE FROM pet_profiles WHERE id='p'")
for table in ['life_records','life_goals','pet_documents','pet_document_chunks','care_entries']:
    assert db.execute('SELECT count(*) FROM '+table).fetchone()==(0,),table
assert not db.execute('PRAGMA foreign_key_check').fetchall()
s=(root/'app/src/main/java/com/example/core/i18n/LifeText.kt').read_text()
keys=re.search(r'keys="([^"]+)"',s).group(1).split()
rows=re.findall(r'row\("([^"]+)"\)',s)
assert len(rows)==10 and len(set(keys))==len(keys) and all(len(r.split('|'))==len(keys) for r in rows)
print(f'PASS: Room v2->v3 SQL, prior care retained, pet isolation, document chunks cascade, {len(keys)} labels in 10 languages')
