"""Restore this private repository's development signing key between builds."""
import io, json, os, pathlib, subprocess, urllib.request, zipfile
from urllib.parse import urlparse

class SafeRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        redirected = super().redirect_request(req, fp, code, msg, headers, newurl)
        if redirected and urlparse(req.full_url).netloc != urlparse(newurl).netloc:
            redirected.remove_header('Authorization')
        return redirected

opener = urllib.request.build_opener(SafeRedirect())

repo = os.environ['GITHUB_REPOSITORY']
headers = {'Authorization': 'Bearer ' + os.environ['GH_TOKEN'], 'Accept': 'application/vnd.github+json'}
def get(path):
    return opener.open(urllib.request.Request('https://api.github.com/repos/' + repo + path, headers=headers), timeout=60).read()

artifacts = json.loads(get('/actions/artifacts?name=noor-development-signing&per_page=100'))['artifacts']
available = [a for a in artifacts if not a['expired'] and a['workflow_run']['head_branch'] == 'main']
dest = pathlib.Path('.signing') / 'debug.keystore'
dest.parent.mkdir(parents=True, exist_ok=True)
if available:
    newest = max(available, key=lambda a: a['id'])
    archive = zipfile.ZipFile(io.BytesIO(get('/actions/artifacts/' + str(newest['id']) + '/zip')))
    key = archive.read('debug.keystore')
    dest.write_bytes(key)
    dest.chmod(0o600)
    print('Restored existing development signing key.')
else:
    subprocess.run(['keytool', '-genkeypair', '-keystore', str(dest), '-storepass', 'android', '-alias', 'androiddebugkey', '-keypass', 'android', '-keyalg', 'RSA', '-keysize', '2048', '-validity', '10000', '-dname', 'CN=Noor Development', '-noprompt'], check=True)
    dest.chmod(0o600)
    print('Created development signing key; preserve the private signing artifact for future updates.')
