"""Restore this private repository's development signing key between builds."""
import io, json, os, pathlib, urllib.request, zipfile

repo = os.environ['GITHUB_REPOSITORY']
headers = {'Authorization': 'Bearer ' + os.environ['GH_TOKEN'], 'Accept': 'application/vnd.github+json'}
def get(path):
    return urllib.request.urlopen(urllib.request.Request('https://api.github.com/repos/' + repo + path, headers=headers)).read()

artifacts = json.loads(get('/actions/artifacts?name=noor-development-signing&per_page=100'))['artifacts']
available = [a for a in artifacts if not a['expired'] and a['workflow_run']['head_branch'] == 'main']
if available:
    newest = max(available, key=lambda a: a['id'])
    archive = zipfile.ZipFile(io.BytesIO(get('/actions/artifacts/' + str(newest['id']) + '/zip')))
    key = archive.read('debug.keystore')
    dest = pathlib.Path.home() / '.android' / 'debug.keystore'
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_bytes(key)
    dest.chmod(0o600)
    print('Restored existing development signing key.')
else:
    print('First signed build: Gradle will create a development key; archive it for future updates.')
