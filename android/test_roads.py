"""Profile rules and real arcs from the bundled OSM snapshot. No network."""
import struct
import unittest
from pathlib import Path
from roads import access, directions, profile


class Profiles(unittest.TestCase):
    def test_one_way_and_roundabouts(self):
        for tags in [dict(oneway='yes'),dict(junction='roundabout'),dict(highway='motorway')]:
            self.assertEqual((1,),directions(tags,False))
        self.assertEqual((-1,),directions(dict(oneway='-1'),False))
        self.assertEqual((),directions(dict(oneway='reversible'),False))
        self.assertEqual((1,-1),directions({'oneway':'yes','oneway:bicycle':'no'},True))

    def test_restrictions(self):
        self.assertFalse(access(dict(access='private'),False))
        self.assertFalse(access(dict(barrier='gate'),True))
        self.assertFalse(access(dict(motor_vehicle='no'),False))
        self.assertFalse(access(dict(bicycle='no'),True))
        self.assertIsNone(profile(dict(highway='motorway'),True))
        self.assertIsNone(profile(dict(highway='steps'),True))
        self.assertIsNone(profile(dict(highway='cycleway'),False))
        self.assertIsNotNone(profile(dict(highway='cycleway'),True))
        self.assertIsNotNone(profile(dict(highway='path',bicycle='designated'),True))

    def test_rue_clement_daniel(self):
        # OSM 26509436: one-way motor traffic, two-way cycling.
        a,b = (431021687,58793418),(431021530,58790712)
        for mode in ('car','bike'):
            found = {}
            with (Path(__file__).parent/'app/src/main/assets'/f'{mode}.bin').open('rb') as graph:
                nodes,edges = struct.unpack('>ii',graph.read(8))
                for i in range(nodes):
                    y,x,local,degree = struct.unpack('>iiBB',graph.read(10))
                    arcs = graph.read(9*degree)
                    if (y,x) in (a,b):
                        found[y,x] = i,{v for v,_,_ in struct.iter_unpack('>ifB',arcs)}
                    edges -= degree
                self.assertEqual(edges,0)
                self.assertEqual(graph.read(),b'')
            self.assertIn(found[b][0],found[a][1])
            self.assertEqual(mode=='bike',found[a][0] in found[b][1])


if __name__ == '__main__':
    unittest.main()
