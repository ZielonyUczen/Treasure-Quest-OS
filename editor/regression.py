from playwright.sync_api import sync_playwright
from pathlib import Path
import json
p=Path(__file__).parent/'Treasure-Quest-P4-GPS.html'
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox']); page=b.new_page(accept_downloads=True); errors=[];page.on('pageerror',lambda e:errors.append(str(e)));page.route('https://**/*',lambda route:route.abort());page.set_content(p.read_text());
 for level in ['Łatwy','Średni','Trudny','Ekspert']:
  for theme in ['Explorer','Pirate','Adventure','Tactical','Cyberpunk','Fantasy']:
   page.select_option('#difficulty',level);page.select_option('#theme',theme);page.click('#generate');assert 'Wersja robocza gotowa' in page.locator('#genstatus').inner_text();assert page.locator('#genpreview h3').count()==3
 page.check('#genpoints');page.click('#generate');assert page.locator('#genapply').is_disabled();page.check('#genapproved');page.click('#genapply');assert 'przeniesiona' in page.locator('#genstatus').inner_text();
 with page.expect_download() as event: page.click('#geoexport')
 data=json.loads(Path(event.value.path()).read_text());assert data['schema_version']=='0.3' and len(data['missions'])==3 and data['narrative']['source']=='templates'
 page.click('#start')
 for m in data['missions']:
  page.click('#step');page.locator('#dialog input').fill(m['a']);page.locator('#dialog button').click()
 page.click('#step');page.locator('#dialog button').click();assert 'Skarb zdobyty' in page.locator('#dialog').inner_text();assert not errors, errors
 print('PASS: 24 combinations, approval, GPS export, complete simulated game; no page errors. External map deliberately blocked.');b.close()
