"""Minimal Google Drive for the emulator check. Never part of the app."""
import glob
import hashlib, json, re, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse
FOLDER = 'application/vnd.google-apps.folder'
files, blobs, state = {}, {}, {'mode': 'ok', 'n': 0}
def add(meta, data=b''):
    state['n'] += 1
    i = 'f%d' % state['n']
    files[i] = dict(meta, id=i, trashed=False, size=str(len(data)), md5Checksum=hashlib.md5(data).hexdigest())
    blobs[i] = data
    return files[i]
class H(BaseHTTPRequestHandler):
    protocol_version = 'HTTP/1.1'
    def log_message(self, *a): pass
    def out(self, obj, code=200, headers=()):
        b = obj if isinstance(obj, bytes) else json.dumps(obj).encode()
        self.send_response(code)
        for k, v in headers: self.send_header(k, v)
        self.send_header('Content-Length', str(len(b))); self.end_headers(); self.wfile.write(b)
    def body(self): return self.rfile.read(int(self.headers.get('Content-Length', 0)))
    def do_GET(self):
        u = urlparse(self.path); q = parse_qs(u.query)
        if u.path.startswith('/mode/'):
            m = u.path[6:]
            if m == 'fill':
                folder = next(f['id'] for f in files.values() if f['mimeType'] == FOLDER)
                old = next(blobs[f['id']] for f in files.values() if f['mimeType'] != FOLDER)
                for d in range(1, 33):
                    add({'name': 'old', 'mimeType': 'application/zip', 'parents': [folder], 'appProperties': {'kind': 'auto', 'time': str(int((time.time() - d * 86400) * 1000))}}, old)
            elif m != 'state': state['mode'] = m
            live = [f for f in files.values() if not f['trashed'] and f['mimeType'] != FOLDER]
            kind = lambda k: sum(f['appProperties']['kind'] == k for f in live)
            return self.out({'mode': state['mode'], 'auto': kind('auto'), 'manual': kind('manual'), 'trashed': sum(f['trashed'] for f in files.values()), 'folders': sum(f['mimeType'] == FOLDER for f in files.values())})
        if u.path == '/names': return self.out([f['name'] for f in files.values() if not f['trashed']])
        if u.path == '/apk': return self.out(open(glob.glob('next/*.apk')[0], 'rb').read())
        if u.path == '/releases':
            return self.out([{'tag_name': 'p4-0.12', 'assets': [{'name': 'to-do-p4-0.12.apk', 'browser_download_url': 'http://10.0.2.2:8099/apk'}]}] if state['mode'] == 'update' else [])
        if u.path == '/drive/v3/files':
            s = q['q'][0]; r = [f for f in files.values() if not f['trashed']]
            p = re.search(r"'(\w+)' in parents", s)
            r = [f for f in r if p[1] in f.get('parents', []) and f['mimeType'] != FOLDER] if p else [f for f in r if f['mimeType'] == FOLDER and "name = '%s'" % f['name'] in s]
            return self.out({'files': r})
        return self.out(blobs[u.path.split('/')[-1]])
    def do_POST(self):
        u = urlparse(self.path); meta = json.loads(self.body() or b'{}')
        if self.headers.get('X-HTTP-Method-Override') == 'PATCH':
            f = files[u.path.split('/')[-1]]; f.update(meta); return self.out({'id': f['id']})
        if u.path.startswith('/upload'):
            if state['mode'] == 'quota': return self.out({'error': {'errors': [{'reason': 'storageQuotaExceeded'}], 'code': 403}}, 403)
            state['meta'] = dict(meta, mimeType='application/zip')
            return self.out(b'', headers=[('Location', 'http://10.0.2.2:8099/put')])
        return self.out(add(meta))
    def do_PUT(self):
        d = self.body()
        if state['mode'] == 'slow': time.sleep(6)
        if state['mode'] == 'damage': d = d[:-1]
        self.out(add(state['meta'], d))
ThreadingHTTPServer(('0.0.0.0', 8099), H).serve_forever()
