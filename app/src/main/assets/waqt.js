function waqtWindow(day, previous, next, now) {
  if (!day?.timings || !previous?.timings || !next?.timings) return null;
  const t=(d,n)=>Date.parse(d.timings[n]);
  const ranges=[
    ['Isha',t(previous,'Isha'),t(day,'Fajr'),'isha'],
    ['Fajr',t(day,'Fajr'),t(day,'Sunrise'),'fajr'],
    ['Between prayers',t(day,'Sunrise'),t(day,'Dhuhr'),'daylight'],
    ['Dhuhr',t(day,'Dhuhr'),t(day,'Asr'),'dhuhr'],
    ['Asr',t(day,'Asr'),t(day,'Maghrib'),'asr'],
    ['Maghrib',t(day,'Maghrib'),t(day,'Isha'),'maghrib'],
    ['Isha',t(day,'Isha'),t(next,'Fajr'),'isha']
  ];
  const r=ranges.find(x=>Number.isFinite(x[1])&&Number.isFinite(x[2])&&now>=x[1]&&now<x[2]);
  return r?{name:r[0],start:r[1],end:r[2],theme:r[3]}:null;
}
function prayerInterval(day, next, name) {
  const ends={Fajr:'Sunrise',Dhuhr:'Asr',Asr:'Maghrib',Maghrib:'Isha',Isha:'Fajr'};
  if(!ends[name])return null;
  const start=Date.parse(day?.timings?.[name]);
  const end=Date.parse((name==='Isha'?next:day)?.timings?.[ends[name]]);
  return {start:Number.isFinite(start)?start:null,end:Number.isFinite(end)&&end>start?end:null,nextDay:name==='Isha'};
}
function clock12(at) {
  if(at===null||at===undefined||at==='')return '—';
  const d=new Date(at);
  return Number.isFinite(d.getTime())?new Intl.DateTimeFormat('en-US',{timeZone:'Europe/Tallinn',hour:'numeric',minute:'2-digit',hour12:true}).format(d):'—';
}
if(typeof module!=='undefined')module.exports={waqtWindow,prayerInterval,clock12};
