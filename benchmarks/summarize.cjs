const fs = require("node:fs");
const stats = values => {
  const sorted = values.map(Number).sort((a,b) => a-b);
  const percentile = p => sorted[Math.ceil(sorted.length*p)-1]/1000;
  return {p50:percentile(.5),p95:percentile(.95),p99:percentile(.99)};
};
for (const path of process.argv.slice(2)) {
  const [header,...lines] = fs.readFileSync(path,"utf8").trim().split(/\r?\n/);
  const fields = header.split(",");
  const groups = new Map();
  for (const line of lines) {
    const row = Object.fromEntries(line.split(",").map((value,index)=>[fields[index],value]));
    const key = row.engine+"/"+row.scenario;
    if (!groups.has(key)) groups.set(key,[]);
    groups.get(key).push(row);
  }
  console.log(path);
  console.table([...groups].map(([group,rows])=>({
    group, samples:rows.length,
    readyP50:stats(rows.map(r=>r.nanos)).p50,
    readyP95:stats(rows.map(r=>r.nanos)).p95,
    readyP99:stats(rows.map(r=>r.nanos)).p99,
    submitP50:stats(rows.map(r=>r.submit)).p50,
    clickP50:fields.includes("click")?stats(rows.map(r=>r.click)).p50:undefined,
    clickP95:fields.includes("click")?stats(rows.map(r=>r.click)).p95:undefined,
    mainBytes:Math.round(rows.reduce((sum,r)=>sum+Number(r.bytes),0)/rows.length)
  })));
}
