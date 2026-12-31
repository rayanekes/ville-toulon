"""TripUpdate simulé sur le GTFS local, sans réseau."""
import datetime as dt
import unittest
from unittest.mock import patch
import server as s


def varint(n):
    n &= (1 << 64)-1
    return bytes([n]) if n < 128 else bytes([128 | n & 127]) + varint(n >> 7)


def field(n, value):
    if isinstance(value, bytes):
        return varint(n*8+2) + varint(len(value)) + value
    return varint(n*8) + varint(value)


NOW = int(dt.datetime(2026, 12, 31, 6, 59, tzinfo=s.PARIS).timestamp())
STOP = 'SMPSMS'


class Passages(unittest.TestCase):
    def setUp(self):
        active = s.services(dt.date(2026, 12, 31))
        self.tid, self.rank = next((t, r) for t, r, sec in s.departures[STOP]
            if sec == 7*3600 and s.trips[t]['service_id'] in active and s.trips[t]['route_id']=='28M')

    def raw(self, event, relation=0, stamp=NOW, date=b''):
        trip = field(1,self.tid.encode()) + field(4,relation) + field(3,date)
        update = field(1,trip) + field(2,event)
        return field(1,field(3,stamp)) + field(2,field(3,update))

    def board(self, raw):
        updates = s.parse_updates(raw, NOW)
        with patch.object(s,'feed',return_value=updates):
            return s.passages(STOP,NOW)['rows']

    def test_signed_delay_and_zero(self):
        for delay in (-30, 0, 120):
            event = field(4,STOP.encode()) + field(3,field(1,delay))
            row = self.board(self.raw(event))[0]
            self.assertEqual(row['scheduled'],NOW+60)
            self.assertEqual(row['estimate'],NOW+60+delay)

    def test_absolute_wins_and_delayed_departure_remains(self):
        event = field(1,self.rank) + field(3,field(1,0)+field(2,NOW+180))
        with patch.object(s,'feed',return_value=s.parse_updates(self.raw(event),NOW)):
            row = s.passages(STOP,NOW+90)['rows'][0]
            self.assertEqual(row['estimate'],NOW+180)

    def test_no_guess(self):
        departure = field(3,field(1,90))
        for event in (field(4,b'OTHER')+departure, field(1,self.rank+1)+departure,
                      field(4,STOP.encode())+field(2,field(1,20)),
                      field(1,self.rank)+field(5,2)+departure):
            self.assertIsNone(self.board(self.raw(event))[0]['estimate'])
        self.assertIsNone(self.board(self.raw(field(1,self.rank)+departure,date=b'20270101'))[0]['estimate'])

    def test_cancellation_and_skip(self):
        self.assertEqual(self.board(self.raw(b'',3))[0]['estimate'],'cancelled')
        self.assertEqual(self.board(self.raw(field(1,self.rank)+field(5,1)))[0]['estimate'],'skipped')

    def test_timeout(self):
        with patch.object(s.urllib.request,'urlopen',side_effect=TimeoutError):
            board = s.passages(STOP,NOW)
        self.assertFalse(board['available'])
        self.assertEqual(board['rows'][0]['scheduled'],NOW+60)
        self.assertTrue(all(r['estimate'] is None for r in board['rows']))

    def test_stale_or_empty(self):
        for raw in (b'',self.raw(b'',stamp=NOW-301)):
            with self.assertRaises(ValueError):
                s.parse_updates(raw,NOW)
