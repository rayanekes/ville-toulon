"""Repères piétons du graphe local du 30 décembre 2026."""
import unittest
from collections import Counter

import walk
from server import point


class Crossings(unittest.TestCase):
    def test_tags(self):
        for tags in [dict(footway='crossing'),dict(crossing='marked')]:
            self.assertEqual(walk.landmark(dict(highway='footway',**tags)), 'Passage piéton')
        for tags in [dict(crossing='unmarked'),{'crossing:markings':'no'}]:
            self.assertIsNone(walk.landmark(dict(highway='footway',footway='crossing',**tags)))
        self.assertIsNone(walk.landmark(dict(highway='service',bridge='yes')))
        self.assertEqual(walk.landmark(dict(highway='path',bridge='yes')), 'Pont')

    def test_groups(self):
        unique = {(k,g) for (_,k),g in walk.groups.items()}
        self.assertEqual(Counter(k for k,g in unique), {'Passage piéton':1238,'Pont':176})

    def test_direction(self):
        self.assertEqual(walk.arrow((0,0),(0,1),(-1,1)), '←')
        self.assertEqual(walk.arrow((0,1),(0,0),(-1,1)), '→')
        self.assertEqual(walk.arrow((0,0),(1,0),(1,1)), '←')
        self.assertEqual(walk.arrow((0,0),(0,0),(1,1)), '')

    def test_ikea(self):
        route = walk.alternatives(point('COUDON'),point('VAVAGN'))[0]
        self.assertEqual(route['meters'],2431)
        marks = route['landmarks']
        self.assertIn(('Pont',286,0),[(r['kind'],r['at'],r['meters']) for r in marks])
        crossing = next(r for r in marks if r['kind']=='Passage piéton')
        self.assertEqual((crossing['at'],crossing['arrow'],crossing['meters']),(265,'←',225))

    def test_parking_distance(self):
        south = point('VALSUD')
        route = walk.alternatives(point('COUDON'),south)[0]
        mark = route['landmarks'][-1]
        self.assertTrue(mark['arrival'])
        self.assertEqual(mark['point'],(6.0110193,43.1378984))
        self.assertEqual(mark['meters'],182)
        self.assertEqual(walk.between(south,mark['point'])['meters'],182)
        self.assertGreater(mark['meters'],walk.distance(south,mark['point']))
        self.assertEqual(route['meters'],966)
        self.assertEqual(walk.between(south,point('VAVAGN'))['meters'],3108)
