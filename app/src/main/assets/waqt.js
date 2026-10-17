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
if(typeof module!=='undefined')module.exports={waqtWindow};
