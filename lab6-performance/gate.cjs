const fs = require("node:fs");
const assert = require("node:assert/strict");
const path=require("node:path");
const root=process.argv[2]||__dirname;
const versions={baseline:"862c1ae68da91ec30f53aaf356b40ef5d99bc739",candidate:"175fd1cec819c4e2ac77c025173dbf5627e7a3e3"};
function read(role){
 const text=fs.readFileSync(path.join(root,role+"-measure.txt"),"utf8");
 assert(text.includes("PZ06 START,"+versions[role]));assert(text.includes("OK (1 test)"));
 const groups=new Map(),data=[];
 for(const line of text.split(/\r?\n/)){
 if(!line.startsWith("PZ06 "))continue;
 const a=line.slice(5).split(",");
 if(a[3]==="REQUEST"){
  const [mode,rep,workers,_,page,code,id,valid,ms,error]=a;
  const key=[mode,rep,workers].join(",");
  if(!groups.has(key))groups.set(key,[]);
  groups.get(key).push({page:+page,code:+code,id:+id,valid:valid==="true",ms:+ms,error});
 }
 if(a[0]==="SERIES"){
  const [_,mode,rep,workers,count,good,min,p95,max,pss,samples,cpu,duration]=a;
  const requests=groups.get([mode,rep,workers].join(","));
  assert.equal(requests.length,+count);assert.equal(new Set(requests.map(x=>x.page)).size,+count);
  assert(requests.every(x=>x.page>=0&&x.page<+count&&x.id===x.page+1&&x.valid&&x.code===200&&x.error==="-"));
  const ms=requests.map(x=>x.ms).sort((a,b)=>a-b);
  assert.equal(ms[0],+min);assert.equal(ms[Math.ceil(.95*ms.length)-1],+p95);assert.equal(ms.at(-1),+max);
  assert.equal(+good,requests.filter(x=>x.valid).length);
  data.push({mode,rep:+rep,workers:+workers,count:+count,good:+good,min:+min,p95:+p95,max:+max,pss:+pss,samples:+samples,cpu:+cpu,duration:+duration,requests});
 }
 }
 assert.equal(data.length,10);
 assert.equal(data.reduce((s,x)=>s+x.count,0),185);
 return data;
}
const a=read("baseline"),b=read("candidate");
const median=v=>[...v].sort((a,b)=>a-b)[Math.floor(v.length/2)];
function summary(rows,mode){
 const r=rows.filter(x=>x.mode===mode);assert.equal(r.length,3);
 return {p95:median(r.map(x=>x.p95)),pss:Math.max(...r.map(x=>x.pss)),good:r.reduce((s,x)=>s+x.good,0),count:r.reduce((s,x)=>s+x.count,0),absolute:r.every(x=>x.p95<=2000&&x.pss<=262144&&x.good===x.count)};
}
const within=(value,threshold)=>value<=threshold;
assert(within(10,10));assert(!within(10.001,10));
let results=[];
console.log("QUALITY GATE v2 | TC-40 / NFR-01 | actual measurement logs");
console.log("accepted="+versions.baseline+"\ncandidate="+versions.candidate);
console.log("boundary: actual Android Retrofit GET/parse/FeedLogic; local fixture; same AVD");
for(const mode of ["baseline","load"]){
 const x=summary(a,mode),y=summary(b,mode);
 const timeLimit=x.p95+Math.max(x.p95*.2,10),memoryLimit=x.pss+Math.max(x.pss*.2,16384);
 const time=within(y.p95,timeLimit),mem=within(y.pss,memoryLimit);
 const result={mode,accepted:x,candidate:y,timeLimit,memoryLimit,time,mem,regression:time&&mem&&y.good===y.count};
 results.push(result);
 console.log(mode+" | P95 ms: accepted="+x.p95.toFixed(3)+" candidate="+y.p95.toFixed(3)+" threshold="+timeLimit.toFixed(3)+" "+(time?"PASS":"WARN"));
 console.log(mode+" | max sampled PSS KiB: accepted="+x.pss+" candidate="+y.pss+" threshold="+memoryLimit.toFixed(1)+" "+(mem?"PASS":"WARN"));
 console.log(mode+" | absolute <=2000ms / provisional <=262144KiB / correct: "+(y.absolute?"PASS":"FAIL")+" "+y.good+"/"+y.count);
}
console.log("Equality boundary check: at threshold PASS; above threshold WARN");
console.log("Shared host: trend-only; no automatic blocking. Results conditional on local fixture.");
console.log("Raw requests checked: 370/370, all HTTP 200 and expected IDs");
fs.writeFileSync(path.join(root,"results.json"),JSON.stringify({versions,baseline:a,candidate:b,gate:results},null,2));
