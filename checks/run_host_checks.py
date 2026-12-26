"""Portable pure-host source checks. No devices, network, build signing or credentials."""
import os, pathlib, re, subprocess, tempfile, sys
sys.dont_write_bytecode = True
from jdk_tools import JdkError, clean_child_env, probe_jdk, resolve_jdk
root=pathlib.Path(__file__).resolve().parents[1]
try:
    java,javac=resolve_jdk(os.environ.get('JAVA_HOME'))
    child_env=clean_child_env()
    major=probe_jdk(java,javac,child_env)
except JdkError as exc:
    raise SystemExit(str(exc)) from None
print(f'Using matched JDK {major}; compiling Java 17 target.')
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
def execute(argv,label):
    try:
        result=subprocess.run([str(x) for x in argv],cwd=root,env=child_env,shell=False,
                              text=True,encoding='utf-8',errors='replace',
                              capture_output=True,timeout=120)
    except subprocess.TimeoutExpired:
        raise SystemExit(f'{label} timed out after 120 seconds.') from None
    except OSError:
        raise SystemExit(f'{label} could not start.') from None
    if result.returncode:
        # Show only stable assertion identifiers and counts; never dump environment or arbitrary subprocess text.
        passes=sum(line.startswith('PASS ') for line in result.stdout.splitlines())
        match=re.search(r'AssertionError:\s*(?:["\']?)([A-Z][0-9]{2}(?:-[A-Za-z0-9]+)*)',result.stderr)
        context=f'; failed assertion {match[1]}' if match else ''
        raise SystemExit(f'{label} failed (exit {result.returncode}; {passes} assertions reported{context}).')
    return result.stdout
def verify(argv,expected,label):
    lines=execute(argv,label).splitlines()
    actual=[s[5:] for s in lines if s.startswith('PASS ')]
    if len(actual)!=len(expected) or set(actual)!=set(expected) or len(set(actual))!=len(actual) or not lines or lines[-1]!=f'TOTAL {len(expected)}':
        raise SystemExit(f'{label}: unexpected test result or IDs.')
    for line in lines:
        if line.startswith('PASS ') or line==f'TOTAL {len(expected)}':
            print(line)
try:
    with tempfile.TemporaryDirectory(prefix='lumalan-host-') as out:
        execute([javac,'--release','17','-encoding','UTF-8','-d',out,*map(str,sources)],'Java 17 fixture compilation')
        verify([java,'-cp',out,'org.lumalan.tv.PublicPolicyChecks'],host,'Java host checks')
        verify([sys.executable,'-B',str(root/'checks/public_source_contracts.py')],static,'Static source checks')
except OSError:
    raise SystemExit('Temporary host workspace could not be created or cleaned; no pass reported.') from None
print('PASS 89 host +59 static; no Android device or network verification.')
