"""Tests reproductibles sur le GTFS Mistral du 03/12/2026, hors réseau."""
import datetime
import unittest
from server import plan, services, suggestions


def lines(p):
    return [l['route'] for l in p['legs']]


def ferry(date='2026-12-31',alerts=()):
    return plan('SMPSMS','TOSTMN',date,'07:00',alerts)


class Routes(unittest.TestCase):
    def test_walk_comparison(self):
        r=suggestions('COUDON','GACAMN','2027-01-01','07:21',[])
        self.assertIn("Pas de 191 ni de U",r['note'])
        self.assertEqual(389,r['direct']['meters'])
        self.assertIsNone(suggestions('SMPSMS','TOSTMN','2026-12-31','07:00',[])['direct'])

    def test_sunday(self):
        p = ferry('2027-01-03')[0]
        self.assertEqual(lines(p),['28M'])
        leg = p['legs'][0]
        self.assertEqual((leg['start'],leg['end']),(440*60,462*60))
        self.assertEqual(leg['via'],['SMPSMS','SMPPRO','TOPTOS'])

    def test_holiday(self):
        self.assertEqual(ferry('2027-01-01')[0]['legs'][0]['start'],455*60)
        self.assertEqual(ferry()[0]['legs'][0]['start'],420*60)
        self.assertNotIn('FENOV',services(datetime.date(2027,2,6)))
        self.assertIn('FENOV',services(datetime.date(2027,2,7)))

    def test_campus(self):
        plans = plan('GACAMN','SESABN','2026-12-31','08:00',[])
        a,b = next(p['legs'] for p in plans if lines(p)==['0191','0018'])
        self.assertEqual(a['via'][-1],b['via'][0])
        self.assertEqual(b['via'][0],'TOSTRN')
        self.assertEqual([a['start'],a['end'],b['start'],b['end']],[60*m for m in (499,516,542,572)])

    def test_alert(self):
        alert = dict(targets=[['28M','',None,'','']],periods=[],effect=1,title='Simulation')
        plans = ferry(alerts=[alert])
        self.assertNotIn('28M',lines(plans[0]))
        self.assertTrue(any(lines(p)==['0018'] and not p['warnings'] for p in plans))
        self.assertTrue(any(lines(p)==['28M'] and p['severity']==3 for p in plans))
        alert['effect']=5
        p = ferry(alerts=[alert])[0]
        self.assertEqual(lines(p),['28M'])
        self.assertEqual(p['warnings'],[alert])
        alert['periods']=[[1,2]]
        self.assertFalse(ferry(alerts=[alert])[0]['warnings'])


if __name__=='__main__':
    unittest.main()
