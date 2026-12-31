"""Package an explicit allowlist after the Android build. Run from project root."""
from pathlib import Path
from hashlib import sha256
from zipfile import ZipFile, ZIP_DEFLATED
from shutil import copyfile

root = Path(__file__).resolve().parents[1]
out = root / 'releases' / 'v2.0.0'
out.mkdir(parents=True,exist_ok=True)
apk = out / 'AEGIS-v2.0.0-release.apk'
src = out / 'AEGIS-v2.0.0-source.zip'
bundle = out / 'AEGIS-v2.0.0-release.aab'
kit = out / 'AEGIS-v2.0.0-play-kit.zip'
pack = out / 'AEGIS-v2.0.0-indicators.aegis'
inputs = [root / path for path in (
    '.gitattributes', '.gitignore', 'LICENSE', 'gradlew', 'gradlew.bat', 'settings.gradle',
    'gradle.properties', 'build.gradle', 'app/build.gradle', 'app/aegis.pro',
    'gradle/wrapper/gradle-wrapper.jar', 'gradle/wrapper/gradle-wrapper.properties'
)]
inputs.extend(root.glob('*.md'))
for folder in ('app/src', 'scripts', 'documentation', 'research', 'test-data', 'play'):
    for p in (root / folder).rglob('*'):
        if p.is_file() and p.suffix in ('.md', '.kt', '.xml', '.png', '.py', '.ps1', '.txt', '.json', '.csv', '.aegis', '.java', '.html'):
            if 'private' not in p.relative_to(root).parts and not p.is_relative_to(root / 'documentation/screenshots'):
                inputs.append(p)
with ZipFile(src, 'w', ZIP_DEFLATED) as z:
    for p in sorted(inputs):
        assert p.resolve().is_relative_to(root)
        z.write(p, p.relative_to(root))
with ZipFile(src) as z:
    assert z.testzip() is None and 'gradlew.bat' in z.namelist()
    assert len(set(z.namelist())) == len(inputs)
    assert all(z.read(p.relative_to(root).as_posix()) == p.read_bytes() for p in inputs)
copyfile(root / 'app/build/outputs/apk/release/app-release.apk', apk)
copyfile(root / 'app/build/outputs/bundle/release/app-release.aab', bundle)
copyfile(root / 'app/src/main/assets/baseline.aegis', pack)
notice=out / 'ESET-LICENSE.txt'
copyfile(root / 'app/src/main/assets/ESET-LICENSE.txt', notice)
with ZipFile(kit, 'w', ZIP_DEFLATED) as z:
    for p in sorted(inputs):
        if p.is_relative_to(root/'play'):
            z.write(p,p.relative_to(root/'play'))
    z.write(notice,notice.name)
with ZipFile(kit) as z:
    assert z.testzip() is None and len([n for n in z.namelist() if n.startswith('screenshots/')])>=2
with ZipFile(bundle) as z:
    assert z.testzip() is None and 'base/dex/classes.dex' in z.namelist()
    assert z.read('base/assets/baseline.aegis')==pack.read_bytes()
    assert any(n.startswith('META-INF/') and n.endswith('.RSA') for n in z.namelist())
with ZipFile(apk) as z:
    assert z.testzip() is None and 'classes.dex' in z.namelist() and 'AndroidManifest.xml' in z.namelist()
sums = ''.join(f'{sha256(p.read_bytes()).hexdigest()}  {p.name}\n' for p in (apk, bundle, src, kit, pack, notice))
(out / 'SHA256SUMS.txt').write_text(sums, encoding='ascii')
print(len(inputs), 'source files verified')
print(sums)
