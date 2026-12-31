"""Contrôle du paquet cartographique sans Internet."""
import hashlib
import threading
import unittest
from http.client import HTTPConnection

from server import Handler, ROOT, ThreadingHTTPServer


class OfflineMap(unittest.TestCase):
    def test_local_map(self):
        archive = ROOT.parent / 'data' / 'var.pmtiles'
        size = archive.stat().st_size
        self.assertEqual(size, 78_784_458)
        with archive.open('rb') as stream:
            digest = hashlib.sha256()
            for chunk in iter(lambda: stream.read(1024 * 1024), b''):
                digest.update(chunk)
        self.assertEqual(digest.hexdigest(),
                         '1e84105a60d97d9a6946dceadd012d201bb32e72ce22d0ed429cca86077b23b8')

        server = ThreadingHTTPServer(('127.0.0.1', 0), Handler)
        self.addCleanup(server.server_close)
        threading.Thread(target=server.serve_forever, daemon=True).start()
        self.addCleanup(server.shutdown)
        client = HTTPConnection(*server.server_address, timeout=5)
        self.addCleanup(client.close)

        def get(path, status=200, **headers):
            client.request('GET', path, headers=headers)
            response = client.getresponse()
            self.assertEqual(response.status, status)
            return response

        header = get('/var.pmtiles', 206, Range='bytes=0-126')
        self.assertEqual(header.getheader('Content-Range'), f'bytes 0-126/{size}')
        data = header.read()
        self.assertEqual(data[:8], b'PMTiles\x03')
        self.assertEqual(data[100:102], bytes([8, 15]))
        get('/var.pmtiles', 416, Range=f'bytes={size}-').read()
        for name in ['pmtiles.js', 'maplibre-gl.js', 'maplibre-gl.css',
                     'fonts/0-255.pbf', 'fonts/256-511.pbf', 'fonts/8192-8447.pbf']:
            self.assertTrue(get('/'+name).read())
        code = ''.join(get(path).read().decode() for path in
                       ['/', '/app.js', '/basemap.js', '/style.css'])
        self.assertIn("location.origin+'/var.pmtiles'", code)
        self.assertIn("location.origin+'/fonts/", code)
        # Lien d’attribution et espace de noms SVG, sans téléchargement.
        code = code.replace('https://www.openstreetmap.org/copyright', '')
        code = code.replace('http://www.w3.org/2000/svg', '')
        self.assertNotRegex(code, r'''(?i)https?://|["']//''')
