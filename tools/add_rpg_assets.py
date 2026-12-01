"""Generate original low-resolution icons and cube-shaped boss head models."""
from pathlib import Path
from PIL import Image,ImageDraw
import json, random
root=Path(__file__).resolve().parents[1]/'resource-pack/assets/dragonuniverse'
def write(name, model, image):
    image.save(root/'textures/item'/f'{name}.png')
    (root/'models/item'/f'{name}.json').write_text(json.dumps(model,indent=2))
    (root/'items'/f'{name}.json').write_text(json.dumps({'model':{'type':'minecraft:model','model':f'dragonuniverse:item/{name}'}},indent=2))
colors={'dodonray':'#ffe28a','burningattack':'#ffad33','hellzonegrenade':'#f9e96c','godbreaker':'#b582ff','energybarrier':'#82c9ff','healing':'#80ff9a'}
for i,(name,col) in enumerate(colors.items()):
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
    if name=='energybarrier':
        d.polygon([(16,2),(27,7),(26,21),(16,30),(6,21),(5,7)],fill='#21375c',outline=col,width=3);d.polygon([(16,7),(22,10),(21,19),(16,25),(11,19),(10,10)],fill='#86d6ff')
    elif name=='healing':
        d.ellipse((3,3,28,28),fill='#1d5e43',outline=col,width=2);d.rectangle((12,6,19,25),fill=col);d.rectangle((6,12,25,19),fill=col)
    else:
        d.line((2,28,25,6),fill=col,width=8);d.line((3,27,25,6),fill='#ffffff',width=3);d.ellipse((19,1,31,13),fill=col);d.ellipse((23,4,27,8),fill='white');d.line((7,13,13,8),fill=col,width=2);d.line((18,27,24,21),fill=col,width=2)
        if name=='hellzonegrenade':
            for x,y in [(3,5),(21,20),(11,2)]:d.ellipse((x,y,x+5,y+5),fill=col)
    write(name,{'parent':'minecraft:item/generated','textures':{'layer0':f'dragonuniverse:item/{name}'}},im)
for name in ['dragon_radar','senzu','training_weights','battle_armor','power_pole']:
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
    if name=='dragon_radar':
        d.ellipse((2,3,29,30),fill='#7c8691',outline='#e3edf3',width=2);d.ellipse((6,7,25,26),fill='#123b2d',outline='#75ce8b',width=2);d.line((16,8,16,25),fill='#388758');d.line((8,16,24,16),fill='#388758');d.ellipse((19,10,22,13),fill='#f9d955');d.rectangle((13,0,18,4),fill='#c0c6ce')
    elif name=='senzu':
        d.ellipse((6,6,26,27),fill='#224d36',outline='#274d2c',width=2);d.ellipse((8,7,22,24),fill='#7bc15c');d.ellipse((9,9,16,15),fill='#b8e889');d.line((19,10,16,17,20,22),fill='#38784a',width=2)
    elif name=='training_weights':
        d.rectangle((3,7,10,25),fill='#444956',outline='#a8b2c2',width=2);d.rectangle((21,7,28,25),fill='#444956',outline='#a8b2c2',width=2);d.rectangle((10,13,21,19),fill='#8f9ba9')
    elif name=='battle_armor':
        d.polygon([(7,3),(12,5),(20,5),(25,3),(30,12),(25,15),(24,29),(8,29),(7,15),(2,12)],fill='#3c5489',outline='#b8c5e0',width=2);d.rectangle((10,12,22,25),fill='#c9a465');d.line((10,17,22,17),fill='#765737',width=2);d.line((10,21,22,21),fill='#765737',width=2)
    else:
        d.line((4,28,28,4),fill='#5c2829',width=5);d.line((4,27,27,4),fill='#ee5440',width=3);d.line((5,25,25,5),fill='#ffb18a',width=1)
    write(name,{'parent':'minecraft:item/generated','textures':{'layer0':f'dragonuniverse:item/{name}'}},im)
# Head geometry: six faces, front face custom pixel art; worn using head transform.
faces={'raditz':('#d4a080','#302322','#25242b'),'nappa':('#cfa17c','#d4ad8b','#59392d'),'vegeta':('#dca889','#24232c','#25232d'),'frieza':('#e9e3ed','#9259c7','#ab377c'),'cell':('#8ccf6d','#266e43','#273e37'),'buu':('#ef91ba','#dd719f','#a62256'),'beerus':('#ae86d8','#8456b8','#e3c464'),'jiren':('#a9aeb9','#838895','#252932')}
for name,(skin,hair,eye) in faces.items():
    im=Image.new('RGBA',(16,16),skin);d=ImageDraw.Draw(im)
    d.rectangle((0,0,15,3),fill=hair);d.rectangle((0,4,2,9),fill=hair);d.rectangle((13,4,15,9),fill=hair)
    d.rectangle((3,7,6,8),fill='#f9f8f6');d.rectangle((9,7,12,8),fill='#f9f8f6');d.point((5,8),fill=eye);d.point((10,8),fill=eye);d.line((3,6,6,7),fill=eye);d.line((9,7,12,6),fill=eye);d.line((6,12,9,12),fill=eye)
    if name=='cell':
        for xy in [(1,2),(4,1),(10,2),(14,6),(1,12),(13,14)]:d.rectangle((xy[0],xy[1],xy[0]+1,xy[1]+1),fill='#234532')
    # separate solid side texture to avoid duplicate face on back
    sid=f'boss_{name}_side';Image.new('RGBA',(16,16),hair).save(root/'textures/item'/f'{sid}.png')
    model={'textures':{'front':f'dragonuniverse:item/boss_{name}','side':f'dragonuniverse:item/{sid}','particle':f'dragonuniverse:item/{sid}'},'elements':[{'from':[0,0,0],'to':[16,16,16],'faces':{f:{'texture':'#front' if f=='north' else '#side'} for f in ['north','south','east','west','up','down']}}],'display':{'head':{'rotation':[0,180,0],'translation':[0,0,0],'scale':[1,1,1]},'gui':{'rotation':[25,210,0],'scale':[.8,.8,.8]}}}
    write('boss_'+name,model,im)
