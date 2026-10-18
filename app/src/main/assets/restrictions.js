// These configurable reminders are not MWL parameters or exact juristic boundaries.
function restrictionConfig(prefs={}) {
  const minutes=(v,fallback,max)=>Number.isFinite(Number(v))?Math.max(5,Math.min(max,Math.round(Number(v)))):fallback;
  return {school:['shafii','hanbali','maliki'].includes(prefs.restrictionSchool)?prefs.restrictionSchool:'shafii',sunrise:minutes(prefs.sunriseMargin,20,60),noon:minutes(prefs.noonMargin,10,30),sunset:minutes(prefs.sunsetMargin,20,60)};
}
function restrictionWindows(day,prefs={}) {
  const c=restrictionConfig(prefs),t=n=>Date.parse(day?.timings?.[n]);
  const sunrise=t('Sunrise'),dhuhr=t('Dhuhr'),sunset=Number.isFinite(t('Sunset'))?t('Sunset'):t('Maghrib');
  const windows=[{id:'sunrise',name:'Sunrise precaution',start:sunrise,end:sunrise+c.sunrise*60000,approximate:true}];
  const friday=Number.isFinite(sunrise)&&new Intl.DateTimeFormat('en',{timeZone:'Europe/Tallinn',weekday:'short'}).format(new Date(sunrise))==='Fri';
  if(c.school!=='maliki'&&!(c.school==='shafii'&&friday))windows.push({id:'noon',name:'Solar-noon precaution',start:dhuhr-c.noon*60000,end:dhuhr,approximate:true});
  windows.push({id:'sunset',name:'Sunset precaution',start:sunset-c.sunset*60000,end:sunset,approximate:true});
  return windows.filter(w=>Number.isFinite(w.start)&&Number.isFinite(w.end)&&w.end>w.start);
}
function activeRestriction(day,prefs={},completed={},now=Date.now()) {
  const solar=restrictionWindows(day,prefs).find(w=>now>=w.start&&now<w.end);if(solar)return solar;
  const t=n=>Date.parse(day?.timings?.[n]);
  for(const [name,endName] of [['Fajr','Sunrise'],['Asr','Sunset']]){
    const end=Number.isFinite(t(endName))?t(endName):t('Maghrib');
    if(completed[name]===true&&now>=t(name)&&now<end)return{id:'after-'+name.toLowerCase(),name:'After '+name+' · nafl caution',start:t(name),end,approximate:false};
  }
  return null;
}
if(typeof module!=='undefined')module.exports={restrictionConfig,restrictionWindows,activeRestriction};
