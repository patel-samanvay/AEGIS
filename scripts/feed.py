"""Curate pinned public ESET hash text files and sign the local AEGIS pack."""
import base64, json, os, re, hashlib, subprocess
from pathlib import Path
from datetime import datetime, timezone
from cryptography.hazmat.primitives import serialization as ser, hashes
from cryptography.hazmat.primitives.asymmetric import ec

PIN = 'b32ec0c4fba9c45421d72749fe09ae8b703d318f'
GROUPS = 'aridspy callphantom evilvideo ghostchat gravityrat gref kamran ngate promptspy prospytospy spyloan tzrat vajraspy virtual_invaders'.split()
cache = Path('.tools/ioc')
cache.mkdir(parents=True, exist_ok=True)
tree = Path('.tools/eset.json')
if not tree.exists() or json.loads(tree.read_bytes())['sha'] != PIN:
    subprocess.run(['curl.exe','-fsSL',f'https://api.github.com/repos/eset/malware-ioc/git/trees/{PIN}?recursive=1','-o',str(tree)],check=True)
metadata=json.loads(tree.read_bytes())
assert metadata['sha']==PIN
blobs={o['path']:o['sha'] for o in metadata['tree']}

def fetched(name):
    file=cache/name.replace('/','-')
    def ok():
        if not file.exists(): return False
        raw=file.read_bytes()
        return hashlib.sha1(f'blob {len(raw)}\0'.encode()+raw).hexdigest()==blobs[name]
    if not ok():
        subprocess.run(['curl.exe','-fsSL',f'https://raw.githubusercontent.com/eset/malware-ioc/{PIN}/{name}','-o',str(file)],check=True)
    if not ok(): raise ValueError(name)
    return file.read_text(encoding='utf8')

assets=Path('app/src/main/assets')
(assets/'ESET-LICENSE.txt').write_text(fetched('LICENSE'),encoding='utf8')
rows={}
stamp=datetime.now(timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ')
for group in GROUPS:
    for s in fetched(group+'/samples.sha256').splitlines():
        s=s.strip().lower()
        if not s: continue
        if not re.fullmatch('[a-f0-9]{64}',s): raise ValueError(group)
        rows.setdefault(s,dict(type='sha256',value=s,source='ESET malware-ioc/'+group+' @ '+PIN[:10],
            confidence='High',description='Published campaign hash • '+group,added=stamp,expires=''))
keyfile=Path('.tools/signing/updates.pem')
pw=os.environ['AEGIS_FEED_PASSWORD'].encode()
pub=assets/'feed-public.txt'
if keyfile.exists():
    key=ser.load_pem_private_key(keyfile.read_bytes(),pw)
else:
    if pub.exists(): raise ValueError("Pinned public key already exists. Supply original private key.")
    key=ec.generate_private_key(ec.SECP256R1())
    keyfile.write_bytes(key.private_bytes(ser.Encoding.PEM,ser.PrivateFormat.PKCS8,ser.BestAvailableEncryption(pw)))
b64=lambda b:base64.b64encode(b).decode()
public=b64(key.public_key().public_bytes(ser.Encoding.DER,ser.PublicFormat.SubjectPublicKeyInfo))
if pub.exists() and pub.read_text().strip()!=public: raise ValueError('Key mismatch')
pub.write_text(public,encoding='ascii')
seq=int(datetime.now(timezone.utc).timestamp())
payload=json.dumps(dict(version='AEGIS '+stamp[:10],sequence=seq,revision=PIN,indicators=list(rows.values())),separators=(',',':')).encode()
sig=key.sign(payload,ec.ECDSA(hashes.SHA256()))
key.public_key().verify(sig,payload,ec.ECDSA(hashes.SHA256()))
(assets/'baseline.aegis').write_text(b64(sig)+'.'+b64(payload),encoding='ascii')
print('Signed',len(rows),'unique indicators across',len(GROUPS),'campaign directories. Sequence',seq)
