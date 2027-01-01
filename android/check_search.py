"""Check an ADB uiautomator dump of the empty search with the keyboard open.
Fixture: 720x1600, 300 dpi, Android 15, regular font and no pinned locations.
"""
import re
import sys
import xml.etree.ElementTree as ET

tree=ET.parse(sys.argv[1])
boxes={n.get('text'):tuple(map(int,re.findall(r'\d+',n.get('bounds'))))
       for n in tree.iter('node') if n.get('text')}
assert not any(t.startswith(('Suivre un bus','Positions indisponibles','Recherche de bus',
                             'Bus ·','Alertes','Mesures')) or 'perturbation' in t for t in boxes), boxes
assert boxes['Lieu, rue ou arrêt'][3] <= boxes['À proximité'][1]
assert boxes['À proximité'][3] <= boxes['Ma position'][1]
bottom=boxes['Ma position'][3]
for a,b in [('Arrêts','Bateaux-bus'),('Supermarchés','Restaurants'),('Cafés','Boulangeries'),
            ('Parkings','Hôtels'),('Campus','Magasins')]:
    left,right=boxes[a],boxes[b]
    assert bottom<=left[1]<left[3] and left[2]<=right[0] and left[1::2]==right[1::2], (left,right)
    bottom=left[3]
credit=boxes['© OpenStreetMap · Protomaps']
assert bottom<=credit[1] and credit[3]<1200, credit
print('OK · champ, titre, position et dix catégories sans chevauchement au-dessus du clavier')
