"""Check a signed AEGIS export against a previously recorded public-key fingerprint.
Requires Python 3.10+ and cryptography. No extraction and no network access.
"""
from argparse import ArgumentParser
from hashlib import sha256
import json
from zipfile import ZipFile
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec

def verify(path, expected):
    def require(ok):
        if not ok:
            raise ValueError("Invalid archive or digest mismatch")
    with ZipFile(path) as z:
        names=set(z.namelist())
        require(len(names)==len(z.infolist()) and len(names)<=10006)
        require({'manifest.json','signature.der','report.json','report.pdf','public.der','journal-head.txt'}<=names)
        require(sum(p.file_size for p in z.infolist())<=512*1024*1024)
        def small(name, limit):
            require(z.getinfo(name).file_size<=limit)
            return z.read(name)
        der=small('public.der',1024)
        require(sha256(der).hexdigest()==expected.strip().lower().replace(':',''))
        key=serialization.load_der_public_key(der)
        require(isinstance(key,ec.EllipticCurvePublicKey) and key.curve.name=='secp256r1')
        manifest=small('manifest.json',2*1024*1024)
        key.verify(small('signature.der',256),manifest,ec.ECDSA(hashes.SHA256()))
        files=json.loads(manifest)
        require(set(files)==names-{'manifest.json','signature.der'})
        for name,value in files.items():
            checksum=sha256()
            with z.open(name) as part:
                while data:=part.read(65536):
                    checksum.update(data)
            require(checksum.hexdigest()==value)
        return len(files)

if __name__=='__main__':
    parser=ArgumentParser(description=__doc__)
    parser.add_argument('archive')
    parser.add_argument('expected_sha256',help='Independent fingerprint from the Reports screen')
    args=parser.parse_args()
    try:
        count=verify(args.archive,args.expected_sha256)
    except Exception as error:
        raise SystemExit('Verification failed: '+type(error).__name__)
    print(f'Signature verified. All {count} signed files match the recorded device key.')
