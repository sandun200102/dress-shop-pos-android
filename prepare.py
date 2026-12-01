import pathlib, subprocess, shutil
root=pathlib.Path(__file__).resolve().parent
saved={f:(root/f).read_bytes() for f in ['pubspec.yaml','lib/main.dart']}
subprocess.run(['flutter','create','--platforms=android','--org','lk.aurevix','--project-name','aurevix_pos',str(root)],check=True)
for f,b in saved.items(): (root/f).write_bytes(b)
manifest=root/'android/app/src/main/AndroidManifest.xml'
s=manifest.read_text().replace('<application','<uses-permission android:name="android.permission.INTERNET" /><uses-feature android:name="android.hardware.usb.host" android:required="false" /><uses-permission android:name="android.permission.CAMERA" /><uses-permission android:name="android.permission.BLUETOOTH" android:maxSdkVersion="30" /><uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />\n    <application',1).replace('android:label="aurevix_pos"','android:label="Aurevix Fashion POS" android:allowBackup="false"')
manifest.write_text(s)
activity=next((root/'android/app/src/main/kotlin').rglob('MainActivity.kt'))
activity.write_text((root/'native/MainActivity.kt').read_text())
