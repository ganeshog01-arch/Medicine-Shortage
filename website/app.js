const STORE_KEY = 'medinear-demo-v1';
const seed = {
  pharmacies: [
    {id:1,name:'CityCare Pharmacy',address:'12th Main Road, Indiranagar, Bengaluru',phone:'080-4123-1001',lat:12.9784,lon:77.6408},
    {id:2,name:'GreenCross Medicals',address:'4th Block, Jayanagar, Bengaluru',phone:'080-2663-2002',lat:12.9250,lon:77.5838},
    {id:3,name:'LifeLine Pharmacy',address:'Sampige Road, Malleshwaram, Bengaluru',phone:'080-2334-3003',lat:13.0068,lon:77.5690},
    {id:4,name:'Wellness Drugs',address:'80 Feet Road, Koramangala, Bengaluru',phone:'080-2552-4004',lat:12.9352,lon:77.6245}
  ],
  stock: [
    {pharmacy:1,medicine:'Paracetamol 500 mg',quantity:42,updated:3},
    {pharmacy:4,medicine:'Paracetamol 500 mg',quantity:7,updated:8},
    {pharmacy:2,medicine:'Paracetamol 500 mg',quantity:0,updated:11},
    {pharmacy:1,medicine:'Cetirizine 10 mg',quantity:16,updated:17},
    {pharmacy:4,medicine:'Cetirizine 10 mg',quantity:0,updated:26},
    {pharmacy:2,medicine:'ORS sachets',quantity:28,updated:31},
    {pharmacy:3,medicine:'Amoxicillin 500 mg',quantity:12,updated:38},
    {pharmacy:4,medicine:'Metformin 500 mg',quantity:34,updated:45},
    {pharmacy:1,medicine:'Ibuprofen 200 mg',quantity:18,updated:6},
    {pharmacy:1,medicine:'Pantoprazole 40 mg',quantity:9,updated:12},
    {pharmacy:1,medicine:'Azithromycin 250 mg',quantity:0,updated:19},
    {pharmacy:2,medicine:'Vitamin C 500 mg',quantity:20,updated:9},
    {pharmacy:2,medicine:'Saline nasal spray',quantity:6,updated:21},
    {pharmacy:2,medicine:'Amlodipine 5 mg',quantity:14,updated:29},
    {pharmacy:3,medicine:'Cough syrup 100 ml',quantity:6,updated:14},
    {pharmacy:3,medicine:'Vitamin D3 60,000 IU',quantity:8,updated:24},
    {pharmacy:3,medicine:'Omeprazole 20 mg',quantity:25,updated:36},
    {pharmacy:4,medicine:'Dolo 650 mg',quantity:31,updated:5},
    {pharmacy:4,medicine:'Atorvastatin 10 mg',quantity:13,updated:27},
    {pharmacy:4,medicine:'Antacid tablets',quantity:22,updated:41}
  ]
};
let data;
try { data = JSON.parse(localStorage.getItem(STORE_KEY)) || structuredClone(seed); }
catch { data = structuredClone(seed); }
for (const item of seed.stock) {
  if (!data.stock.some(row => row.pharmacy === item.pharmacy && row.medicine.toLowerCase() === item.medicine.toLowerCase())) data.stock.push({...item});
}
let radius = 25;
let searchCenter = {lat:12.9716,lon:77.5946};
const $ = s => document.querySelector(s);
const esc = value => String(value).replace(/[&<>"']/g, ch => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[ch]));
function persist(){localStorage.setItem(STORE_KEY,JSON.stringify(data));}
function pharmacy(id){return data.pharmacies.find(p=>p.id===Number(id));}
function mapUrl(p){return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(`${p.lat},${p.lon}`)}`;}
function distance(lat1,lon1,lat2,lon2){const r=6371,dLat=(lat2-lat1)*Math.PI/180,dLon=(lon2-lon1)*Math.PI/180,a=Math.sin(dLat/2)**2+Math.cos(lat1*Math.PI/180)*Math.cos(lat2*Math.PI/180)*Math.sin(dLon/2)**2;return 2*r*Math.atan2(Math.sqrt(a),Math.sqrt(1-a));}
function ago(n){return n<2?'just now':`${n} min ago`;}
function status(q){return q===0?['out','Out of stock']:q<10?['low','Low stock']:['available','In stock'];}
function renderResults(){
  const query=$('#medicine-search').value.trim().toLowerCase(),area=$('#area-search').value.trim().toLowerCase();
  const matches=data.stock.map(s=>({s,p:pharmacy(s.pharmacy)})).filter(x=>x.p&&(!query||x.s.medicine.toLowerCase().includes(query))&&(!area||x.p.address.toLowerCase().includes(area)||x.p.name.toLowerCase().includes(area))).map(x=>({...x,d:distance(searchCenter.lat,searchCenter.lon,x.p.lat,x.p.lon)})).filter(x=>x.d<=(radius==='all'?Infinity:radius));
  const mode=$('#sort-select').value;
  matches.sort((a,b)=>mode==='availability'?(b.s.quantity>0)-(a.s.quantity>0)||a.d-b.d:mode==='updated'?a.s.updated-b.s.updated:a.d-b.d);
  $('#result-count').textContent=matches.length;
  $('#result-summary').textContent=query?`Matching “${$('#medicine-search').value.trim()}” in ${$('#area-search').value.trim()||'all areas'}`:`Showing recently updated medicine availability in ${$('#area-search').value.trim()||'all areas'}`;
  $('#results').innerHTML=matches.map(({s,p,d})=>{const [cls,label]=status(s.quantity);return `<article class="pharmacy-card"><div class="card-top"><div class="pharm-brand"><div class="pharm-icon">✚</div><div><a class="pharm-name map-link" href="${mapUrl(p)}" target="_blank" rel="noopener" title="Open location in Google Maps">${esc(p.name)}</a><div class="pharm-area">${esc(p.address.split(',')[0])}</div></div></div><span class="status ${cls}">${label}</span></div><div class="med-row"><span class="med-name">${esc(s.medicine)}</span><span class="quantity"><strong>${s.quantity}</strong> ${s.quantity===1?'unit':'units'}</span></div><div class="card-meta"><div class="meta-left"><a class="distance map-link" href="${mapUrl(p)}" target="_blank" rel="noopener" title="View ${esc(p.name)} on Google Maps">⌖ ${d.toFixed(1)} km away ↗</a></div><span>${esc(p.address.split(',').slice(-2).join(','))}</span></div><div class="card-contact"><span class="updated">Updated ${ago(s.updated)}</span><a class="call-link" href="tel:${esc(p.phone.replace(/[^+\d]/g,''))}">☎ &nbsp;${esc(p.phone)}</a></div></article>`;}).join('');
  $('#empty-state').hidden=matches.length!==0;
}
function renderStock(){
  const list=[...data.stock].sort((a,b)=>a.updated-b.updated).slice(0,7);
  $('#stock-list').innerHTML=list.map(s=>{const p=pharmacy(s.pharmacy);if(!p)return '';return `<div class="stock-item"><div class="pharm-icon">✚</div><div class="stock-item-main"><strong>${esc(s.medicine)}</strong><span>${esc(p.name)} · ${ago(s.updated)}</span></div><div class="stock-qty"><strong class="${s.quantity===0?'out-text':''}">${s.quantity===0?'Out of stock':`${s.quantity} units`}</strong>reported</div></div>`;}).join('');
}
function renderDirectory(){
  $('#pharmacy-count').textContent=`${data.pharmacies.length} ${data.pharmacies.length===1?'pharmacy':'pharmacies'}`;
  $('#pharmacy-directory').innerHTML=data.pharmacies.map(p=>{const count=data.stock.filter(s=>s.pharmacy===p.id).length;return `<article class="directory-card"><div class="pharm-icon">✚</div><div class="directory-info"><h3><a class="map-link" href="${mapUrl(p)}" target="_blank" rel="noopener" title="Open location in Google Maps">${esc(p.name)} ↗</a></h3><p>${esc(p.address)}</p><div class="directory-details"><a class="map-link" href="${mapUrl(p)}" target="_blank" rel="noopener">⌖ ${distance(searchCenter.lat,searchCenter.lon,p.lat,p.lon).toFixed(1)} km away · View map</a><a href="tel:${esc(p.phone.replace(/[^+\d]/g,''))}">☎ ${esc(p.phone)}</a><span class="record-count">${count} stock ${count===1?'item':'items'}</span></div></div></article>`;}).join('');
  $('#stock-pharmacy').innerHTML=data.pharmacies.map(p=>`<option value="${p.id}">${esc(p.name)}</option>`).join('');
}
function renderAll(){renderResults();renderStock();renderDirectory();}
function toast(message){const t=$('#toast');t.textContent=message;t.classList.add('show');setTimeout(()=>t.classList.remove('show'),2400);}
function showView(name){document.querySelectorAll('.view').forEach(v=>v.classList.toggle('active',v.id===`view-${name}`));document.querySelectorAll('.nav-link').forEach(b=>b.classList.toggle('active',b.dataset.view===name));document.querySelector('.main-nav').classList.remove('open');history.replaceState(null,'',`#${name}`);window.scrollTo({top:0,behavior:'smooth'});}
document.querySelectorAll('.nav-link').forEach(b=>b.addEventListener('click',()=>showView(b.dataset.view)));
document.querySelector('.mobile-menu').addEventListener('click',()=>document.querySelector('.main-nav').classList.toggle('open'));
document.querySelectorAll('.radius-options button').forEach(b=>b.addEventListener('click',()=>{document.querySelectorAll('.radius-options button').forEach(x=>x.classList.remove('selected'));b.classList.add('selected');radius=b.dataset.radius==='all'?'all':Number(b.dataset.radius);renderResults();}));
$('#search-button').addEventListener('click',()=>{renderResults();toast('Nearby pharmacy results updated');});
$('#medicine-search').addEventListener('keydown',e=>{if(e.key==='Enter'){e.preventDefault();renderResults();}});
$('#area-search').addEventListener('keydown',e=>{if(e.key==='Enter'){e.preventDefault();renderResults();}});
$('#medicine-search').addEventListener('input',renderResults);
$('#area-search').addEventListener('input',renderResults);
$('#clear-search').addEventListener('click',()=>{$('#medicine-search').value='';renderResults();$('#medicine-search').focus();});
$('#sort-select').addEventListener('change',renderResults);
$('#reset-search').addEventListener('click',()=>{$('#medicine-search').value='';$('#area-search').value='';radius=25;document.querySelectorAll('.radius-options button').forEach(b=>b.classList.toggle('selected',b.dataset.radius==='25'));renderResults();});
$('#stock-form').addEventListener('submit',e=>{e.preventDefault();const id=Number($('#stock-pharmacy').value),name=$('#stock-medicine').value.trim(),quantity=Number($('#stock-quantity').value);if(!name||!Number.isInteger(quantity)||quantity<0)return;let row=data.stock.find(s=>s.pharmacy===id&&s.medicine.toLowerCase()===name.toLowerCase());if(row){row.quantity=quantity;row.updated=0;}else data.stock.unshift({pharmacy:id,medicine:name,quantity,updated:0});persist();renderAll();$('#stock-medicine').value='';$('#stock-quantity').value='';toast('Stock update saved');});
$('#add-pharmacy-toggle').addEventListener('click',()=>{const form=$('#pharmacy-form');form.hidden=!form.hidden;if(!form.hidden)form.scrollIntoView({behavior:'smooth',block:'center'});});
$('#pharmacy-form').addEventListener('submit',e=>{e.preventDefault();const p={id:Date.now(),name:$('#new-name').value.trim(),phone:$('#new-phone').value.trim(),address:$('#new-address').value.trim(),lat:Number($('#new-lat').value),lon:Number($('#new-lon').value)};if(!p.name||!p.phone||!p.address||!Number.isFinite(p.lat)||!Number.isFinite(p.lon)||Math.abs(p.lat)>90||Math.abs(p.lon)>180){toast('Enter valid pharmacy details and coordinates');return;}data.pharmacies.push(p);persist();renderAll();e.target.reset();e.target.hidden=true;toast('Pharmacy registered');});
const initialView=location.hash.slice(1);if(['find','stock','pharmacies'].includes(initialView))showView(initialView);renderAll();
