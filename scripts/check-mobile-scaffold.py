from pathlib import Path
import shutil, tempfile, subprocess, sys, xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory() as d:
    dest=Path(d)
    for folder in ['android','focus-core','mobile/native']:
        shutil.copytree(root/folder,dest/folder)
    app=dest/'mobile/android/app'; (app/'src/main/kotlin/com/taxelea/android').mkdir(parents=True)
    (app/'src/main/kotlin/com/taxelea/android/MainActivity.kt').write_text('placeholder')
    (app/'build.gradle.kts').write_text('''android {
 namespace = "com.taxelea.android"
 compileSdk = flutter.compileSdkVersion
 defaultConfig { applicationId = "com.taxelea.android"\n minSdk = flutter.minSdkVersion\n targetSdk = flutter.targetSdkVersion }
}''')
    subprocess.run([sys.executable,str(root/'scripts/patch-mobile-host.py'),str(dest)],check=True)
    a='{http://schemas.android.com/apk/res/android}'
    m=ET.parse(app/'src/main/AndroidManifest.xml').getroot()
    assert not any(p.get(a+'name')=='android.permission.INTERNET' for p in m.findall('uses-permission'))
    assert m.find('application').get(a+'icon')=='@mipmap/ic_launcher'
    assert m.find('.//receiver[@'+a+'name=".ReminderReceiver"]') is not None
    assert (app/'src/main/res/mipmap-xxxhdpi/ic_launcher.png').is_file()
    assert (app/'src/main/java/com/taxelea/android/Reminders.kt').is_file()
    assert m.find('.//activity[@'+a+'name=".MainActivity"]').get(a+'exported')=='false'
    launcher=m.find('.//activity[@'+a+'name=".FlutterHostActivity"]')
    assert launcher.get(a+'exported')=='true' and launcher.find('intent-filter') is not None
    assert (app/'src/main/java/com/taxelea/android/FlutterHostActivity.kt').is_file()
    assert (app/'src/main/java/com/taxelea/core/FocusEngine.kt').is_file()
    assert (app/'src/main/java/com/taxelea/android/FocusService.kt').is_file()
    assert not (app/'src/main/kotlin/com/taxelea/android/MainActivity.kt').exists()
    assert 'minSdk = 29' in (app/'build.gradle.kts').read_text()
    assert m.find('application').get(a+'usesCleartextTraffic') is None
print('PASS: synthetic host overlay, launcher, permissions, source copy and offline manifest and reminder checks (not an Android build)')
