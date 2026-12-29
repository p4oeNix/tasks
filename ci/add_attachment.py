import sqlite3, sys
db = sqlite3.connect(sys.argv[1])
uri = "file:///data/user/0/com.p4oenix.todo/files/attachments/photo.png"
task = db.execute("select _id from tasks where title='Buy_bread'").fetchone()[0]
file = db.execute("insert into attachment_file(file_uuid,filename,uri) values('11','photo.png',?)", (uri,)).lastrowid
db.execute("insert into attachment(task,file,file_uuid) values(?,?,'11')", (task, file))
db.commit()
print(db.execute("pragma wal_checkpoint(truncate)").fetchall(), db.execute("select * from attachment").fetchall())
db.close()
