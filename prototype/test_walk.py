"""Contrôles hors ligne sur les cinq sorties de Rayane."""
import unittest
from server import plan, point, nearby
import walk
from build_walk import allowed, forbidden, av83


class Walk(unittest.TestCase):
    def trace(self, path, low, high):
        self.assertIsNotNone(path)
        coords = path['path']
        self.assertGreater(len(coords), 2)
        self.assertEqual(len(coords)-1,len(path['ways']))
        self.assertTrue(low <= path['meters'] <= high)
        self.assertGreater(path['meters'],walk.distance(coords[0],coords[-1])+2)
        self.assertEqual(path['meters'],round(sum(walk.distance(a,b) for a,b in zip(coords,coords[1:]))))
        self.assertGreaterEqual(path['seconds'],path['meters']/1.3-1)
        for wid in path['ways']:
            self.assertTrue(allowed(walk.ways[wid]))
        for x,y in coords:
            self.assertFalse(av83(x,y))

    def direct(self, dest, low, high):
        first,other = walk.alternatives(point('COUDON'),point(dest))
        self.trace(first,low,high)
        self.trace(other,low,high*1.6)
        self.assertNotEqual(first['path'],other['path'])
        return first

    def test_campus(self):
        r = self.direct('GACAMN',300,480)
        self.assertTrue(r['steps'] and r['gates'])
        self.assertNotIn('GACAMN',nearby('COUDON',300))
        self.assertEqual(nearby('COUDON',600)['GACAMN'],r['seconds'])

    def test_valgora(self):
        r = self.direct('VAVAGN',1800,2500)
        self.assertFalse(r['parking'])
        self.assertIn('Rue Ambroise Paré',r['streets'])
        self.assertTrue(self.direct('VALSUD',800,1100)['permissive'])

    def test_intermarche(self):
        r = self.direct('INTER',950,1550)
        self.assertIn('Rue Pierre Revelli',r['streets'])

    def transport(self,a,b,hour,lines):
        plans = plan(a,b,'2026-12-31',hour,[])
        p = next(p for p in plans if [l['route'] for l in p['legs']]==lines)
        self.assertEqual(p['before'],p['walks'][0]['seconds'])
        self.assertEqual(p['after'],p['walks'][-1]['seconds'])
        self.assertEqual(p['arrival'],p['legs'][-1]['end']+p['after'])
        return p

    def test_sablettes(self):
        p = self.transport('UTLN','PLAGE','08:00',['0191','0018'])
        self.assertEqual(p['legs'][0]['via'][-1],'TOSTRN')
        self.assertEqual(p['legs'][1]['via'][0],'TOSTRN')
        self.trace(p['walks'][0],100,200)
        self.trace(p['walks'][-1],180,320)

    def test_mandrier(self):
        p = self.transport('SMMAIN','TOSTMN','06:50',['28M'])
        self.assertEqual(p['legs'][0]['via'],['SMPSMS','SMPPRO','TOPTOS'])
        self.trace(p['walks'][0],180,300)
        self.trace(p['walks'][-1],85,160)

    def test_access(self):
        for tags in [dict(access='private',foot='yes'),dict(access='no'),dict(foot='no'),
                     dict(barrier='gate'),dict(locked='yes'),dict(construction='yes')]:
            self.assertTrue(forbidden(tags))
            self.assertFalse(allowed(dict(highway='footway',**tags)))
        self.assertTrue(all(allowed(t) for t in walk.ways.values()))
        self.assertIsNone(walk.between((0,0),point('COUDON')))
