from pathlib import Path
import importlib.util, xml.etree.ElementTree as ET, subprocess
root=Path(__file__).resolve().parents[1]
spec=importlib.util.spec_from_file_location('url',root/'scripts/validate-api-base.py')
mod=importlib.util.module_from_spec(spec);spec.loader.exec_module(mod)
for url in ['https://study.example.com/api/v1','https://study.example.com:8443/api/v1/']:
    assert mod.valid(url), url
for url in ['http://study.example.com/api/v1','https://a:b@study.example.com/api/v1','https://study.example.com/api/v1?x=1','https://study.example.com/api/v1#x','https://study.example.com','https:///api/v1','https://study.example.com:99999/api/v1']:
    assert not mod.valid(url), url
for p in root.rglob('*.xml'): ET.parse(p)
for p in (root/'scripts').glob('*.sh'): subprocess.run(['bash','-n',str(p)],check=True)
print('PASS: 9 release URL checks, XML parsing, shell syntax')
