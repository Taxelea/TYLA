import pathlib, shutil, sys, re
root=pathlib.Path(sys.argv[1]); dest=root/'mobile/android/app'
src=root/'android/app/src/main'
# Flutter template's launcher is replaced by FlutterHostActivity. Native workspace stays a secondary Activity.
main=dest/'src/main'
shutil.copytree(src/'java',main/'java',dirs_exist_ok=True)
shutil.copytree(src/'res',main/'res',dirs_exist_ok=True)
shutil.copytree(root/'focus-core/src/main/kotlin',main/'java',dirs_exist_ok=True)
for p in (main/'kotlin').rglob('MainActivity.kt'): p.unlink()
shutil.copy2(root/'mobile/native/FlutterHostActivity.kt',main/'java/com/taxelea/android/FlutterHostActivity.kt')
manifest=(src/'AndroidManifest.xml').read_text()

manifest=manifest.replace('<activity android:name=".MainActivity" android:exported="true"><intent-filter>', '<activity android:name=".MainActivity" android:exported="false"/>\n        <activity android:name=".FlutterHostActivity" android:exported="true" android:launchMode="singleTop" android:configChanges="orientation|keyboardHidden|keyboard|screenSize|smallestScreenSize|locale|layoutDirection|fontScale|screenLayout|density|uiMode" android:hardwareAccelerated="true" android:windowSoftInputMode="adjustResize"><intent-filter>')
manifest=manifest.replace('</application>','<meta-data android:name="flutterEmbedding" android:value="2"/>\n    </application>')
(main/'AndroidManifest.xml').write_text(manifest)
# No release INTERNET permission or cleartext override. Debug template may retain INTERNET for Flutter tooling.
for icon in (main/'res').glob('mipmap-anydpi*/ic_launcher*.xml'): icon.unlink()
gradle=dest/'build.gradle.kts'
if not gradle.exists(): raise RuntimeError('Expected current Flutter Kotlin Gradle template; update bootstrap for your SDK.')
s=gradle.read_text(); s,n=re.subn(r'minSdk\s*=\s*flutter\.minSdkVersion','minSdk = 29',s); assert n==1
s,n=re.subn(r'applicationId\s*=\s*"[^"]+"','applicationId = "com.taxelea.android"',s); assert n==1
s,n=re.subn(r'namespace\s*=\s*"[^"]+"','namespace = "com.taxelea.android"',s); assert n==1
s=re.sub(r'JavaVersion\.VERSION_11','JavaVersion.VERSION_17',s).replace('JavaVersion.VERSION_1_8','JavaVersion.VERSION_17')
s=re.sub(r'jvmTarget\s*=\s*"(?:1\.8|11)"', 'jvmTarget = "17"',s)
s=s.replace('compileSdk = flutter.compileSdkVersion','compileSdk = maxOf(35, flutter.compileSdkVersion)')
s=s.replace('targetSdk = flutter.targetSdkVersion','targetSdk = maxOf(35, flutter.targetSdkVersion)')
gradle.write_text(s)
