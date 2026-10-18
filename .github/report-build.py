import json, os, sys, urllib.request
state = sys.argv[1]
if state not in ('pending', 'success', 'failure', 'error'):
    state = 'error'
repo = os.environ['GITHUB_REPOSITORY']
payload = {'state': state, 'context': 'Noor Android build', 'description': 'APK, lint and native device checks', 'target_url': os.environ['GITHUB_SERVER_URL'] + '/' + repo + '/actions/runs/' + os.environ['GITHUB_RUN_ID']}
req = urllib.request.Request('https://api.github.com/repos/' + repo + '/statuses/' + os.environ['GITHUB_SHA'], data=json.dumps(payload).encode(), headers={'Authorization': 'Bearer ' + os.environ['GH_TOKEN'], 'Accept': 'application/vnd.github+json', 'Content-Type': 'application/json'}, method='POST')
with urllib.request.urlopen(req, timeout=30) as response:
    print('Build status recorded:', response.status)
