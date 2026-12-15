from playwright.sync_api import sync_playwright
from pathlib import Path
import json
p=Path(__file__).parent/'Treasure-Quest-P4-GPS.html'
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox']); page=b.new_page(accept_downloads=True);errors=[];page.on('pageerror',lambda e:errors.append(str(e)));page.route('https://**/*',lambda r:r.abort());page.set_content(p.read_text());page.evaluate('''()=>{window.fakeTime=100000;Date.now=()=>window.fakeTime;Object.defineProperty(navigator,'geolocation',{value:{watchPosition(ok,err){window.fix=ok;return 7},clearWatch(){}}});}''')
 with page.expect_download() as e: page.click('#geoexport')
 data=json.loads(Path(e.value.path()).read_text());target=data['missions'][0]['location'];page.click('#playgeo');page.click('#loc')
 def fix(t,acc,lat=None):page.evaluate('''([t,a,x,y])=>{window.fakeTime=t;window.fix({timestamp:t,coords:{latitude:x,longitude:y,accuracy:a}})}''',[t,acc,target[0] if lat is None else lat,target[1]])
 fix(100000,100);assert page.locator('#fieldquest input').count()==0
 fix(101000,5);fix(103000,5);assert page.locator('#fieldquest input').count()==0
 fix(106000,5);assert page.locator('#fieldquest input').count()==1
 page.locator('#fieldquest input').fill(data['missions'][0]['a']);page.get_by_role('button',name='Sprawdź',exact=True).last.click();assert page.locator('#fieldquest input').count()==0
 assert not errors, errors;print('PASS: poor fix rejected, dwell required, first mission unlocks and answer advances; simulated GPS.');b.close()
