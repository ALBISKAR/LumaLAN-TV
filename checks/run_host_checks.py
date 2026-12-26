"""Portable pure-host source checks. No devices, network, build signing or credentials."""
import pathlib, subprocess, tempfile, shutil, sys
root=pathlib.Path(__file__).resolve().parents[1]
java=shutil.which('java');javac=shutil.which('javac')
if not java or not javac:raise SystemExit("JDK 17+ required on PATH")
common=root/'common/src/main/java/org/lumalan/net'
tv=root/'tv/src/main/java/org/lumalan/tv'
sources=[common/(n+'.java') for n in ('LocalAddress','Protocol','Secrets','PairApproval')]
sources += [tv/(n+'.java') for n in ('ControlReplay','TransferLedger','DirectPendingState','VerifiedStream','PublishedFileIntegrity','ReceiverLifecycle')]
sources += [root/'phone/src/main/java/org/lumalan/phone/TransferFlowState.java',root/'checks/PublicPolicyChecks.java']
host=([f'L{i:02}' for i in range(1,13)]+[f'P{i:02}' for i in range(1,10)]+
      [f'A{i:02}' for i in range(1,7)]+[f'A07-{i}' for i in range(4)]+['A08','A09']+
      [f'C{i:02}' for i in range(1,7)]+[f'F{i:02}' for i in range(1,10)]+
      [f'D{i:02}' for i in range(1,6)]+[f'T{i:02}' for i in range(1,10)]+[f'U{i:02}' for i in range(1,9)]+[f'V{i:02}' for i in range(1,20)])
static=([f'S{i:02}' for i in range(1,25)]+
        [f'S{i:02}-{mod}' for i in range(25,29) for mod in ('phone','tv')]+
        [f'S29-{mod}-{locale}' for mod in ('phone','tv') for locale in ('values','values-ar','values-tr')]+['S30','S31','S32','S33','S34','S35','S36','S37','S38','S39','S40','S41','S42','S43','S44','S45','S46','S47','S48','S49','S50'])
def verify(argv,expected):
    result=subprocess.run(argv,cwd=root,check=True,text=True,capture_output=True,timeout=120)
    lines=result.stdout.splitlines()
    actual=[s[5:] for s in lines if s.startswith('PASS ')]
    if len(actual)!=len(expected) or set(actual)!=set(expected) or len(set(actual))!=len(actual) or lines[-1]!=f'TOTAL {len(expected)}':
        raise RuntimeError("unexpected test result or IDs")
    print(result.stdout,end='')
with tempfile.TemporaryDirectory(prefix='lumalan-host-') as out:
    subprocess.run([javac,'-encoding','UTF-8','-d',out,*map(str,sources)],cwd=root,check=True,timeout=120)
    verify([java,'-cp',out,'org.lumalan.tv.PublicPolicyChecks'],host)
    verify([sys.executable,str(root/'checks/public_source_contracts.py')],static)
print('PASS 89 host +59 static; no Android device or network verification.')
