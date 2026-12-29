"""Points the app to the fake Google Drive, in the throwaway test build only."""
import re
p = 'app/src/main/java/org/tasks/p4/drive/DriveClient.kt'
s = open(p).read()
n = s.replace('"https://www.googleapis.com"', '"http://10.0.2.2:8099"', 1)
n = re.sub(r'    private fun token\(\): String \{\n.*?\n    \}\n', '    private fun token(): String = "test"\n', n, flags=re.S)
assert n.count('= "test"') == 1 and '10.0.2.2' in n
open(p, 'w').write(n)
