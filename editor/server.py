import json, re, urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
BASE=Path(__file__).resolve().parent
class Handler(BaseHTTPRequestHandler):
    def send(self, status, data, mime):
        self.send_response(status); self.send_header('Content-Type',mime); self.send_header('Content-Length',str(len(data))); self.end_headers(); self.wfile.write(data)
    def do_GET(self):
        if self.path in ('/','/Treasure-Quest-P4-GPS.html'):
            self.send(200,(BASE/'Treasure-Quest-P4-GPS.html').read_bytes(),'text/html; charset=utf-8')
        else: self.send(404,b'Not found','text/plain')
    def do_POST(self):
        try:
            if self.path!='/api/generate' or self.headers.get('Origin') not in ('http://127.0.0.1:8765','http://localhost:8765'): raise ValueError('Invalid origin or path')
            n=int(self.headers.get('Content-Length','0'))
            if not 0<n<=4096: raise ValueError('Invalid input size')
            o=json.loads(self.rfile.read(n)); model=o.pop('model')
            if not re.fullmatch(r'[A-Za-z0-9_./:-]{1,100}',model): raise ValueError('Invalid model')
            prompt='Create a Polish family treasure hunt. Exactly three distinct solvable riddles, verified answers, hints and narration. No invented local landmarks or GPS points. Return JSON with title, story, finale, missions (array of objects q,a,hint,narration). Configuration: '+json.dumps(o,ensure_ascii=False)
            body={'model':model,'messages':[{'role':'user','content':prompt}],'stream':False,'format':'json','options':{'temperature':0.5}}
            req=urllib.request.Request('http://127.0.0.1:11434/api/chat',data=json.dumps(body).encode(),headers={'Content-Type':'application/json'})
            with urllib.request.urlopen(req,timeout=110) as r: result=json.loads(json.load(r)['message']['content'])
            self.send(200,json.dumps(result,ensure_ascii=False).encode(),'application/json')
        except Exception as e: self.send(400,json.dumps({'error':str(e)}).encode(),'application/json')
if __name__=='__main__':
    print('Open http://127.0.0.1:8765'); ThreadingHTTPServer(('127.0.0.1',8765),Handler).serve_forever()
