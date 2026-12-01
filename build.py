import os, sys, getpass, base64, hashlib, secrets, subprocess
password=os.environ.get('POS_DEVELOPER_PASSWORD') or getpass.getpass('Developer activation password: ')
if len(password)<12: sys.exit('Use at least 12 characters')
salt=secrets.token_bytes(24)
h=hashlib.pbkdf2_hmac('sha256',password.encode(),salt,210000)
enc=lambda v:base64.b64encode(v).decode()
subprocess.run([sys.executable,'prepare.py'],check=True)
subprocess.run(['flutter','pub','get'],check=True)
subprocess.run(['flutter','build','apk','--release','--dart-define=DEV_SALT='+enc(salt),'--dart-define=DEV_HASH='+enc(h)],check=True)
