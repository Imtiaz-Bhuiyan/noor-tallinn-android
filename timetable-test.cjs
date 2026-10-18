const assert=require('node:assert/strict');
const {prayerInterval,clock12}=require('./app/src/main/assets/waqt.js');
const day={timings:{Fajr:'2026-10-24T05:49:00+03:00',Sunrise:'2026-10-24T08:06:00+03:00',Dhuhr:'2026-10-24T13:06:00+03:00',Asr:'2026-10-24T15:28:00+03:00',Maghrib:'2026-10-24T18:05:00+03:00',Isha:'2026-10-24T20:14:00+03:00'}};
const next={timings:{Fajr:'2026-10-25T05:51:00+02:00'}};
const names=['Fajr','Dhuhr','Asr','Maghrib','Isha'];
const ends=['Sunrise','Asr','Maghrib','Isha','Fajr'];
names.forEach((name,i)=>{const r=prayerInterval(day,next,name);assert.equal(r.start,Date.parse(day.timings[name]));assert.equal(r.end,Date.parse((name==='Isha'?next:day).timings[ends[i]]));assert.equal(r.nextDay,name==='Isha');});
assert.equal(clock12(day.timings.Fajr),'5:49 AM');assert.equal(clock12(day.timings.Dhuhr),'1:06 PM');assert.equal(clock12('2026-10-24T00:00:00+03:00'),'12:00 AM');assert.equal(clock12('2026-10-24T12:00:00+03:00'),'12:00 PM');
assert.equal(clock12(next.timings.Fajr),'5:51 AM');
assert.equal(prayerInterval(day,null,'Isha').end,null);
assert.equal(prayerInterval(day,next,'Unknown'),null);
assert.equal(clock12(null),'—');assert.equal(clock12('invalid'),'—');
// The overnight interval crosses Tallinn's autumn clock change correctly.
assert.equal((prayerInterval(day,next,'Isha').end-prayerInterval(day,next,'Isha').start)/60000,637);
console.log('Timetable intervals, overnight DST and 12-hour formatting passed.');
