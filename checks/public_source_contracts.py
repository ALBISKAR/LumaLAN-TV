"""Source-only guard assertions; execution cannot prove complete Android/network behavior."""
from pathlib import Path
import re, xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1]
java={p.relative_to(r).as_posix():p.read_text(encoding='utf-8-sig') for p in r.glob('*/src/main/java/**/*.java')}
src='\n'.join(java.values())
def file(name):
 matches=[v for k,v in java.items() if k.endswith('/'+name+'.java')]
 assert len(matches)==1,name
 return matches[0]
n=0
def ck(id,ok):
 global n
 assert ok,id
 print('PASS '+id);n+=1
ck('S01',all(not re.search(r'com\.tinyremote|\b(?:Adb|Ij|Srv|SecureVideoPull)\b|Runtime\.getRuntime\(\)\.exec|ProcessBuilder|android\.permission\.WRITE_SECURE_SETTINGS|https?://(?:www\.|[a-z]+\.[a-z]+)',s) for s in java.values()))
ck('S02',all(not re.search(r'192\.168\.1\.(?:100|104|105)|PRIVATE KEY|\.jks|BEGIN RSA',s) for s in java.values()))
ck('S03',not any(p.suffix.lower() in {'.apk','.aab','.jks','.keystore','.jar','.dex','.p12','.pem'} for p in r.rglob('*') if p.is_file()))
ck('S04',set(k.rsplit('/',1)[-1] for k,v in java.items() if re.search(r'new URL\(|new ServerSocket\(|\.createSocket\(|\.openConnection\(',v)) <= {'LanNetwork.java','SecureLink.java','SecureTlsServer.java','WidgetLink.java'})
lan=file('LanNetwork')
ck('S05','Proxy.NO_PROXY' in lan and 'network.openConnection(url' in lan and 'setInstanceFollowRedirects(false)' in lan)
ck('S06','TRANSPORT_VPN' in lan and 'TRANSPORT_CELLULAR' in lan and 'NET_CAPABILITY_NOT_VPN' in lan and 'TRANSPORT_WIFI' in lan and 'TRANSPORT_ETHERNET' in lan)
ck('S07','!tls||!permits' in lan and 'port!=Protocol.TLS_PORT' in lan and 'Protocol.allowed(path)' in lan)
link=file('SecureLink')
ck('S08','LocalAddress.address(host)' in link and 'lan.network.getSocketFactory().createSocket()' in link and 'SHA256withRSA' in link)
ck('S09','setHostnameVerifier(policy)' in link and 'setSSLSocketFactory(factory)' in link and 'setInstanceFollowRedirects(false)' in link)
ck('S10','displayedId' in link and 'Secrets.fingerprint' in link and 'gate.getAsBoolean()' in link)
server=file('SecureTlsServer')
ck('S11','d.bind(new InetSocketAddress(lan.address' in server and 's.bind(new InetSocketAddress(lan.address' in server)
ck('S12','Protocol.allowed(route)' in server and 'Protocol.transfer(route)' in server and 'setEnabledProtocols(new String[]{"TLSv1.2"})' in server)
ck('S13','pairing.redeem(' in server and 'pairing.open(' not in server and 'new ArrayBlockingQueue<Runnable>(4)' in server)
ck('S14','replay.consume(' in server and 'grants.valid(Protocol.CONTROL' in server and 'MediaPlaylist.control' in server)
grant=file('GrantStore')
ck('S15','Secrets.sha(' in grant and 'putStringSet("grants",existing).commit()' in grant and 'group+":"+hash(scope,token)' in grant)
ck('S16','removeIf(x->x.startsWith(group+":"))' in grant and 'groups.size()>=8' in grant)
ck('S17','TvCredentialVault.seal' in file('PairedTv') and 'pairing_id' in file('PairedTv') and 'grant_'+'' in file('PairedTv'))
queue=file('SecureQueue')
ck('S18','FileReceive.beginDirectDownload' in queue and 'MediaPlaylist.playPublished' in queue and 'SecureTlsServer.valid' in queue)
ck('S19','SecureTlsServer.local(socket)' in queue and 'secureGrantStillValid' in queue and 'TransferPurpose.valid' in queue)
receive=file('FileReceive')
ck('S20','IS_PENDING' in receive and 'PublishedFileIntegrity.readback' in receive and 'getFD().sync()' in receive)
ck('S21','TransferPurpose.SHOW_SAVE' in file('MediaPlaylist') and 'Main.visible()' in file('MediaPlaylist') and 'firstFrame.await' in file('MediaPlaylist'))
ck('S22','LocalContent.allowed' in file('SecureFile') and 'LocalContent.allowed' in file('ShareActivity'))
ck('S23','com.android.externalstorage.documents' in file('LocalContent') and 'FLAG_SYSTEM' in file('LocalContent'))
ck('S24','InternalShareActivity.class' in [v for k,v in java.items() if k.endswith('/phone/Main.java')][0])
ns='{http://schemas.android.com/apk/res/android}'
for mod,allowed in [('phone',{'INTERNET','ACCESS_NETWORK_STATE'}),('tv',{'INTERNET','ACCESS_NETWORK_STATE','MODIFY_AUDIO_SETTINGS','FOREGROUND_SERVICE','FOREGROUND_SERVICE_DATA_SYNC'})]:
 man=ET.parse(r/mod/'src/main/AndroidManifest.xml').getroot()
 perms={e.attrib[ns+'name'].split('.')[-1] for e in man.findall('uses-permission')}
 ck('S25-'+mod,perms==allowed)
 app=man.find('application')
 ck('S26-'+mod,app.attrib[ns+'allowBackup']=='false' and app.attrib[ns+'usesCleartextTraffic']=='false')
 exported={e.attrib[ns+'name'] for e in app if e.attrib.get(ns+'exported')=='true'}
 ck('S27-'+mod,exported==({'.Main','.ShareActivity'} if mod=='phone' else {'.Main'}))
 build=(r/mod/'build.gradle.kts').read_text()
 ck('S28-'+mod,'org.lumalan.'+mod in build and 'compileSdk = 35' in build and 'targetSdk = 35' in build)
 refs=set(re.findall(r'(?<!android\.)R\.string\.(\w+)','\n'.join(v for k,v in java.items() if k.startswith(mod+'/'))))
 for locale in ['values','values-ar','values-tr']:
  keys=set()
  for p in (r/mod/'src/main/res'/locale).glob('*.xml'):
   t=ET.parse(p).getroot()
   keys.update(x.attrib['name'] for x in t.findall('string'))
  ck('S29-'+mod+'-'+locale,refs<=keys)
ck('S30',all((r/n).is_file() for n in ['README.md','README.ar.md','README.tr.md','AGENTS.md','docs/BUILD.md','docs/SECURITY.md','docs/INSTALL.md','docs/ARCHITECTURE.md','docs/LICENSE-STATUS.md','docs/TESTING.md','docs/VISUALS.md']))
ck('S31','static final long TERMINAL_MS=7000L;' in file('TransferUiState') and 'status.postDelayed(statusHide,TransferUiState.TERMINAL_MS);' in file('ShareActivity'))
ck('S32','DISCOVERY_PORT=18080,TLS_PORT=18443' in file('Protocol') and not re.search(r'(?<![0-9])(?:8080|8443)(?![0-9])',src))
ck('S33','Protocol.bindingMessage(nonce,host,pin)' in link and 'Protocol.bindingMessage(nonce,host,pin)' in file('ReceiverIdentity') and 'binding.getInt("port")!=Protocol.TLS_PORT' in link and '.put("port",Protocol.TLS_PORT)' in file('ReceiverIdentity') and 'Protocol.DISCOVERY_PORT' in server and 'Protocol.TLS_PORT' in server)
ck('S34','Protocol.DISCOVERY_PORT' in link and 'Protocol.discoveryAuthority(host)' in link and 'u.getPort()==Protocol.DISCOVERY_PORT' in file('WidgetLink') and 'Protocol.discoveryAuthority' in file('WidgetLink') and 'Protocol.TLS_PORT' in link)
mainPhone=[v for k,v in java.items() if k.endswith('/phone/Main.java')][0]
ck('S35','startActivityForResult(send,TRANSFER_RESULT)' in mainPhone and 'if(request==TRANSFER_RESULT)' in mainPhone and 'data.getStringExtra("transfer_result")' in mainPhone and 'startActivity(send)' not in mainPhone)
ck('S36','transferNotice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE)' in mainPhone and 'transferNotice.postDelayed(noticeHide,duration)' in mainPhone and 'transferFlow.canHide(generation)' in mainPhone)
ck('S37','!transferFlow.pending()&&known' in mainPhone and 'if(!transferFlow.begin())return' in mainPhone and 'transferFlow.end();update()' in mainPhone)
ck('S38','transfer_pending' in mainPhone and 'transfer_notice_until' in mainPhone and 'Math.min(remaining,TransferUiState.TERMINAL_MS)' in mainPhone and 'clearTransferNotice();transferFlow.close()' in mainPhone)
ck('S39','setResult(RESULT_OK,new Intent().putExtra("transfer_result",result))' in file('ShareActivity') and 'showTransferNotice(data==null?null:data.getStringExtra("transfer_result"),TransferUiState.TERMINAL_MS)' in mainPhone)
receiver=file('ReceiverService')
mainTv=[v for k,v in java.items() if k.endswith('/tv/Main.java')][0]
life=file('ReceiverLifecycle')
ck('S40','Executors.newSingleThreadExecutor' in receiver and receiver.count('SERIAL.execute(')==2 and 'new Thread(()->SecureTlsServer.stop' not in receiver)
ck('S41','if(!LIFE.claim(id,this))' in receiver and 'if(!LIFE.mayStart(id,this))return;' in receiver and 'if(!LIFE.ready(id,this))SecureTlsServer.stop(this)' in receiver)
ck('S42','if(active.owner==c)return active;throw new IOException' in server and 's.owner==owner' in server and 's.close();active=null' in server)
ck('S43','LIFE.beginShutdown(id,this)' in receiver and 'finally{LIFE.finished(id,this);}' in receiver and 'serverClosed()' in server and 'LIFE.failed(generation,this)' in receiver)
ck('S44','ReceiverService.requestStart(this);update();' in mainTv and 'ReceiverService.requestStop(this);' in mainTv and 'startForegroundService' not in mainTv and 'START_NOT_STICKY' in receiver)
ck('S45','!text.contentEquals(status.getText())' in mainTv and 'status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE)' in mainTv and 'pairButton.setEnabled(ready)' in mainTv)
ck('S46','startButton.setEnabled(ReceiverService.canStart())' in mainTv and 'stopButton.setEnabled(ReceiverService.canStop())' in mainTv and all('R.string.receiver_'+x in mainTv for x in ('starting','stopping','failed','stopped','ready')))
ck('S47','id==generation' in life and 'owner==candidate' in life and 'owner=null' in life and 'if(!mayStart(id,candidate))return false' in life)
ck('S48','long id=LIFE.requestStopGeneration()' in receiver and 'catch(RuntimeException e){LIFE.stopFailed(id);}' in receiver and 'owner==null||shutdownStarted||phase!=Phase.STOPPING' in life)
ck('S49','shutdownStarted=true' in life and 'phase==Phase.FAILED&&owner!=null&&!shutdownStarted' in life and 'R.string.receiver_stop_failed' in mainTv)
neutral=['Local receiver service — open for status','خدمة المستقبِل المحلي، افتح التطبيق لمعرفة الحالة','Yerel alıcı hizmeti — durum için açın']
ck('S50',all(ET.parse(r/'tv/src/main/res'/loc/'strings.xml').getroot().find("string[@name='receiver_local']").text==word for loc,word in zip(('values','values-ar','values-tr'),neutral)))
print('TOTAL '+str(n))

