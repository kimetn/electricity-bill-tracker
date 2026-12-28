// Run against an isolated accounts test database. Start the Angular dev server on localhost:4200.
const {chromium}=require('../.local/node_modules/playwright-core');
const {randomUUID}=require('node:crypto');

(async()=>{
 const browser=await chromium.launch({channel:'msedge',headless:true});
 try{
  const page=await browser.newPage({viewport:{width:390,height:844}});
  page.setDefaultTimeout(12000);page.on('pageerror',e=>console.log(e.message.slice(0,140)));page.on('requestfailed',r=>console.log(r.failure().errorText));page.on('console',c=>{if(c.type()==='error')console.log(c.text().slice(0,160))});
  page.on('response',r=>{if(r.url().includes('/api/'))console.log(new URL(r.url()).pathname,r.status())});
  await page.goto('http://localhost:4200/');
  const name=randomUUID().replaceAll('-',''),secret=randomUUID();
  const button=name=>page.getByRole('button',{name,exact:true}).click();
  await page.getByLabel('Username').fill(name);
  await page.getByLabel('Password').fill(secret);
  await button('Register');
  await page.getByText(/Registered/).waitFor();
  async function login(){
    await page.getByLabel('Username').fill(name);
    await page.getByLabel('Password').fill(secret);
    await button('Sign in');
    await page.getByText('Upload Electricity Data').waitFor();
  }
  await login();
  async function upload(text){
    await page.locator('input[type=file]').setInputFiles({name:'demo.csv',mimeType:'text/csv',buffer:Buffer.from(text)});
    await button('Upload');
  }
  await upload('TYPE,START DATE,END DATE,USAGE (kWh),COST\nElectric billing,2025-01-01,2025-01-31,100,$25');
  await page.getByText('Actual billed charges').waitFor();
  const clock=m=>String(Math.floor(m/60)).padStart(2,'0')+':'+String(m%60).padStart(2,'0');
  await upload(['TYPE,DATE,START TIME,END TIME,USAGE (kWh)',...Array.from({length:96},(_,i)=>'Electric usage,2025-02-01,'+clock(i*15)+','+clock(i*15+14)+',0.25')].join('\n'));
  await page.getByText(/Last complete day/).waitFor();
  await page.getByLabel('Budget ($)').fill('100');
  await button('Save budget');
  await page.getByText(/Saved budget/).waitFor();
  await page.getByLabel('US number').fill('+12025550123');
  await page.getByLabel('I agree').check();
  await button('Save preferences');
  await page.getByText(/Enabled/).waitFor();
  await button('Preview');
  await page.getByText(/SIMULATED ·/).waitFor();
  await button('Opt out');
  await page.getByText(/Off ·/).waitFor();
  await button('Sign out');
  await login();
  await page.getByText(/Saved budget/).waitFor();
  console.log('PASS browser');
 }finally{await browser.close()}
})().catch(error=>{console.error(error.message.split('\n').slice(0,3));process.exitCode=1});
