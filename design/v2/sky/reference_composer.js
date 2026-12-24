// Living sky for design version 2: four times x fourteen weathers x six seasons, all from shared layers.
const K=require('./reference_lib');const n=v=>+(+v).toFixed(1);
const h2=h=>[1,3,5].map(i=>parseInt(h.slice(i,i+2),16));
const mix=(a,b,t)=>'#'+h2(a).map((v,i)=>Math.round(v+(h2(b)[i]-v)*t).toString(16).padStart(2,'0')).join('').toUpperCase();
const TIME={
 morning:{bn:'সকাল',sky:['#3B22D6','#5C3BF0','#8A5CEB','#F58F7C','#FFD15C'],veil:'#625C93',g:['#6A3FD8','#2C148F','#14103A'],lm:'dawn',body:[300,330,88],cloud:['#FFD9CF','#B79BF2'],mist:'#F3E4FF'},
 noon:{bn:'দুপুর',sky:['#2233C4','#2F4BE6','#3E63F0','#4F79F6','#FFD23F'],veil:'#4C5B8E',g:['#3B4FD6','#2A1FA0','#14103A'],lm:'day',body:[322,176,50],cloud:['#FFFFFF','#AFC4FF'],mist:'#E3EAFF'},
 evening:{bn:'সন্ধ্যা',sky:['#24128C','#4326E8','#7D49F2','#F2765F','#FFC21F'],veil:'#4A3672',g:['#5A2BC4','#2C148F','#14103A'],lm:'dusk',body:[292,356,104],cloud:['#FFB59E','#8C5BE8'],mist:'#E9D3FF'},
 night:{bn:'রাত',sky:['#0B0730','#130B45','#1C1266','#2B1D8C','#FFF0C4'],veil:'#15163A',g:['#2A1C8A','#1A1160','#0A0628'],lm:'night',body:[320,196,44],cloud:['#5A4FB5','#33297F'],mist:'#B9B2F0'}};
// veil: how far the sky turns to the veil colour. sun: how clear the sun or moon is. back/front: clouds. rain: [count,length,width,opacity,slant]
const WX={
 clear:{bn:'পরিষ্কার',veil:0,sun:1},
 partly_cloudy:{bn:'আংশিক মেঘলা',veil:.06,sun:1,back:2,front:1},
 cloudy:{bn:'মেঘলা',veil:.5,sun:.35,back:4,front:3},
 drizzle:{bn:'গুঁড়ি গুঁড়ি বৃষ্টি',veil:.45,sun:.3,back:3,front:2,rain:[26,9,2,.65,2]},
 rain:{bn:'বৃষ্টি',veil:.62,sun:0,back:4,front:3,dark:.35,rain:[46,20,2.4,.7,5],wet:1},
 heavy_rain:{bn:'ভারী বৃষ্টি',veil:.78,sun:0,back:5,front:4,dark:.55,rain:[88,32,2.8,.7,8],wet:1},
 thunderstorm:{bn:'বজ্রবৃষ্টি',veil:.88,sun:0,back:5,front:4,dark:.7,rain:[56,26,2.6,.7,8],bolt:1,wet:1},
 storm_wind:{bn:'ঝড়, কালবৈশাখী',veil:.8,sun:0,back:4,front:4,dark:.62,wind:1,rain:[24,24,2.4,.5,22]},
 hail:{bn:'শিলাবৃষ্টি',veil:.72,sun:0,back:4,front:4,dark:.5,rain:[18,18,2.2,.5,5],hail:1},
 fog:{bn:'কুয়াশা',veil:.32,sun:.5,fog:5},
 cold_wave:{bn:'শৈত্যপ্রবাহ',veil:.42,sun:.4,fog:3,cold:1},
 haze:{bn:'ধুলো ও ধোঁয়াশা',veil:.5,sun:.6,haze:1},
 heat:{bn:'তাপপ্রবাহ',veil:0,sun:1,heat:1},
 windy:{bn:'দমকা হাওয়া',veil:.1,sun:1,back:2,front:1,wind:.5}};
const SEASON={summer:'গ্রীষ্ম',monsoon:'বর্ষা',autumn:'শরৎ',late_autumn:'হেমন্ত',winter:'শীত',spring:'বসন্ত'};
const rnd=s=>{let x=s;return()=>(x=(x*16807)%2147483647)/2147483647};
// one cloud path, flat bottom, 200 wide, bottom at y=0
const CLOUD='M22 0A22 22 0 0 1 24 -43A34 34 0 0 1 82 -66A42 42 0 0 1 152 -50A26 26 0 0 1 178 0Z';
const cloud=(x,y,s,c,o=1)=>`<path transform="translate(${n(x)} ${n(y)}) scale(${s})" d="${CLOUD}" fill="${c}"${o<1?` opacity="${o}"`:''}/>`;
const BACK=[[262,248,.8],[-40,322,.86],[312,304,.85],[84,322,.5],[168,336,.8]],FRONT=[[286,216,.7],[-74,356,.8],[322,360,.7],[104,372,.6]];
const palette=(t,w)=>{const T=TIME[t],W=WX[w];const v=w=='haze'?(t=='night'?'#2A2238':'#8A6A62'):w=='heat'?'#E8543F':T.veil;const a=w=='heat'?(t=='night'?[0,0,.05,.1,0]:[0,.08,.3,.35,0]):[.9,1,.95,.68,0].map(k=>Math.min(1,k*W.veil));return T.sky.map((c,i)=>i<4?mix(c,v,a[i]):c)};
const body=(t,w,moon=.62)=>{const T=TIME[t],W=WX[w],P=palette(t,w);const [cx,cy,r0]=T.body,r=w=='heat'&&t!='night'?r0*1.12:r0;
 let o=`<rect width="412" height="600" fill="${P[0]}"/>`+[3.7,2.55,1.65].map((m,i)=>`<circle cx="${cx}" cy="${cy}" r="${n(r*m)}" fill="${P[i+1]}"/>`).join('');
 if(t=='night'&&W.sun>.3)o+=[[40,280],[120,96],[200,40],[238,262],[70,322],[390,300],[372,118],[160,300]].map(([a,b],i)=>`<circle cx="${a}" cy="${b}" r="${i%3?1.8:2.6}" fill="#FFF0C4" opacity="${W.sun}"/>`).join('');
 if(W.sun>0){const c=mix(P[3],T.sky[4],W.sun);if(t!='night')o+=`<circle cx="${cx}" cy="${cy}" r="${n(r)}" fill="${c}"/>`;
  else{o+=`<circle cx="${cx}" cy="${cy}" r="${r}" fill="${mix(P[3],T.sky[4],.12)}"/>`;const k=r*Math.abs(2*moon-1);o+=`<path d="M${cx} ${cy-r}A${r} ${r} 0 0 1 ${cx} ${cy+r}A${n(k)} ${r} 0 0 ${moon>.5?1:0} ${cx} ${cy-r}Z" fill="${c}"/>`}}
 return o};
const clouds=(t,w,set,k)=>{const T=TIME[t],W=WX[w];if(!k)return'';const dk=t=='night'?'#0F0B33':'#2A2A55';return set.slice(0,k).map(([x,y,s],i)=>{const c=set==BACK?mix(T.cloud[1],dk,(W.dark||0)*.9):mix(mix(T.cloud[0],T.cloud[1],W.dark?1:W.veil*.8),dk,(W.dark||0)*.8);return cloud(x,y,s,c)}).join('')};
const SX={ // season layer: b sits behind the hill, f on the near hill
 summer:c=>({b:`<path d="M26 470Q34 400 22 352M27 420Q50 390 66 372M26 400Q8 380 -8 372" stroke="${c.g[2]}" stroke-width="7" stroke-linecap="round" fill="none"/>`+[[-14,360,34],[22,338,38],[62,358,32],[88,372,18],[36,364,30]].map(([x,y,r])=>`<circle cx="${x}" cy="${y}" r="${r}" fill="${c.red2}"/>`).join('')+[[-10,346],[14,328],[40,326],[58,346],[28,352],[76,360],[0,366],[46,372],[90,370]].map(([x,y])=>`<circle cx="${x}" cy="${y}" r="7" fill="${c.red}"/>`).join(''),f:[[60,500],[96,508],[130,498]].map(([x,y])=>`<circle cx="${x}" cy="${y}" r="3.4" fill="${c.red}"/>`).join('')}),
 monsoon:c=>({palm:1,f:[[352,508,1.05,-14],[386,512,1.3,10],[14,520,1.15,-8]].map(([x,y,s,r])=>`<g transform="translate(${x} ${y}) scale(${s}) rotate(${r})"><path d="M0 0Q-3 -22 0 -40" stroke="${c.leaf2}" stroke-width="3.4" fill="none"/><path d="M0 -26C-30 -26 -28 -58 -6 -56Q0 -54 0 -50Q0 -54 6 -56C28 -58 30 -26 0 -26Z" fill="${c.leaf}"/><path d="M0 -50V-28" stroke="${c.leaf2}" stroke-width="2"/></g>`).join('')}),
 autumn:c=>({palm:1,f:[[8,.95],[30,1.2],[52,.9],[330,.85],[352,1.15],[374,1.35],[398,1.05]].map(([x,s],i)=>`<g transform="translate(${x} 506) scale(${s}) rotate(${i%2?6:-5})"><path d="M0 0Q2 -34 6 -52" stroke="${c.stem}" stroke-width="2.4" fill="none"/><path d="M2 -40Q-6 -66 14 -88Q22 -66 8 -40Z" fill="${c.kash}"/></g>`).join('')}),
 late_autumn:c=>({palm:1,b:`<path d="M0 446Q120 424 250 440T412 432V476H0Z" fill="${c.gold2}"/><path d="M0 458Q120 440 250 454T412 446V480H0Z" fill="${c.gold}"/>`,f:[[60,268],[82,258],[104,266],[126,276],[40,280]].map(([x,y])=>`<path d="M${x-9} ${y-4}Q${x-4} ${y-7} ${x} ${y}Q${x+4} ${y-7} ${x+9} ${y-4}" stroke="${c.bird}" stroke-width="2.6" fill="none" stroke-linecap="round"/>`).join('')}),
 winter:c=>({b:`<path d="M24 474V392M24 430L4 404M24 416L46 388M24 396L10 366M24 396L36 362M46 388L62 380M46 388L48 370M4 404L-10 400" stroke="${c.g[2]}" stroke-width="5.5" stroke-linecap="round" fill="none"/><path d="M0 456Q120 438 250 450T412 442V480H0Z" fill="${c.must2}"/>`+Array.from({length:42},(_,i)=>`<circle cx="${n(i*10.1+3)}" cy="${n(451-6*Math.sin(i/7)+(i%3)*5)}" r="3" fill="${c.must}"/>`).join('')}),
 spring:c=>({b:`<path d="M26 472Q30 410 24 350M25 430L58 396M25 414L-6 384M24 384L48 356M24 372L4 346" stroke="${c.g[2]}" stroke-width="6.5" stroke-linecap="round" fill="none"/>`+[[24,342],[48,350],[2,340],[60,392],[74,384],[-8,380],[14,366],[40,374],[30,326],[58,364]].map(([x,y],i)=>`<path transform="translate(${x} ${y}) rotate(${i*37})" d="M0 0C-12 -4 -12 -16 0 -14C12 -16 12 -4 0 0C12 4 10 15 1 13C-10 14 -12 5 0 0Z" fill="${i%3?c.red:c.red2}"/>`).join(''),f:[[92,398],[128,430],[74,440],[188,300],[356,404],[150,350]].map(([x,y],i)=>`<ellipse cx="${x}" cy="${y}" rx="5.5" ry="3" transform="rotate(${i*50} ${x} ${y})" fill="${c.red}"/>`).join('')})};
const sc=t=>{const nt=t=='night',d=nt?.55:0,b='#1A1160',m=c=>mix(c,b,d);return {g:TIME[t].g,red:m('#FF6B4A'),red2:m('#D93A2B'),leaf:m('#3FA98A'),leaf2:m('#1F7A66'),stem:m('#8FA3C9'),kash:nt?'#A9A2DD':'#FFF6EC',gold:m('#E9A92B'),gold2:m('#B97A2A'),must:m('#FFD23F'),must2:m('#6C8A3C'),bird:nt?'#8F86D6':'#FFF0E0'}};
const front=(t,w)=>{const T=TIME[t],W=WX[w];let o='';const R=rnd(77);
 if(W.fog){const L=[[-60,300,330,30],[120,340,360,34],[-80,384,380,38],[60,424,420,36],[-40,462,500,34]];o+=(W.fog==5?L:L.slice(2)).map(([x,y,wd,h],i)=>`<rect x="${x}" y="${y}" width="${wd}" height="${h}" rx="${h/2}" fill="${T.mist}" opacity="${n(.2+i*.07).toFixed(2)}"/>`).join('')}
 if(W.haze)o+=`<defs><linearGradient id="hz" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${t=='night'?'#4A3B52':'#D9A27E'}" stop-opacity="0"/><stop offset="1" stop-color="${t=='night'?'#4A3B52':'#D9A27E'}" stop-opacity=".62"/></linearGradient></defs><rect y="230" width="412" height="252" fill="url(#hz)"/>`+Array.from({length:38},()=>`<circle cx="${n(R()*412)}" cy="${n(250+R()*220)}" r="${n(1.2+R()*1.8)}" fill="#FFE3C4" opacity=".5"/>`).join('');
 if(W.bolt)o+=`<path d="M276 266L240 338H266L248 406L310 320H280L300 266Z" fill="#FFD23F"/><path d="M70 340L54 372H68L58 402L88 364H74L82 340Z" fill="#FFD23F" opacity=".75"/>`;
 if(W.rain){const [k,l,wd,op,sl]=W.rain;o+=`<g stroke="${t=='night'?'#9FA8F2':'#D6E0FF'}" stroke-width="${wd}" stroke-linecap="round" opacity="${op}">`+Array.from({length:k},(_,i)=>{const x=(i%9)*48+R()*44,y=232+((i/9|0)%10)*(262/Math.ceil(k/9))+R()*24;return `<path d="M${n(x)} ${n(y)}l${-sl} ${l}"/>`}).join('')+'</g>'}
 if(W.hail)o+=Array.from({length:34},(_,i)=>`<circle cx="${n((i%7)*60+R()*52)}" cy="${n(240+(i/7|0)*52+R()*44)}" r="${2.6+i%3}" fill="#F4F7FF"/>`).join('');
 if(W.wind){const L=[[20,292,190],[170,326,170],[-10,372,150],[230,398,150]].slice(0,W.wind<1?2:4);o+=`<g stroke="${T.mist}" stroke-width="4" stroke-linecap="round" fill="none" opacity=".75">`+L.map(([x,y,l])=>`<path d="M${x} ${y}H${x+l}a13 13 0 1 0 -13 -13"/>`).join('')+'</g>'+(W.wind<1?'':[[64,322],[148,300],[222,372],[120,404],[330,340]].map(([x,y],i)=>`<path transform="translate(${x} ${y}) rotate(${i*40})" d="M-8 0Q0 -7 8 0Q0 7 -8 0Z" fill="#3FA98A"/>`).join(''))}
 if(W.heat&&t!='night')o+=`<g stroke="#FFD9A0" stroke-width="4" stroke-linecap="round" fill="none" opacity=".7">`+[[150,428],[196,420],[352,420],[388,430]].map(([x,y])=>`<path d="M${x} ${y}q-7 -10 0 -20t0 -20t0 -20"/>`).join('')+'</g>';
 return o};
const HILL='M0 482Q110 466 220 478T412 472V600H0Z';
const scene=(t,w,s,o={})=>{const T=TIME[t],W=WX[w],g=T.g,c=sc(t);const S=s?SX[s](c):{palm:1};const p=T.lm;const tint=c=>mix(c,T.veil,W.veil*.3);
 const wet=W.wet?[[70,500,34],[180,520,26],[330,526,38]].map(([x,y,r])=>`<ellipse cx="${x}" cy="${y}" rx="${r}" ry="5" fill="${mix(g[2],T.sky[2],.45)}"/>`).join(''):'';
 const pt=(x,y,h)=>W.wind==1?`<g transform="rotate(16 ${x} ${y})">${K.palm(x,y,h,g[2])}</g>`:K.palm(x,y,h,g[2]);
 return body(t,w,o.moon)+clouds(t,w,BACK,W.back)+K.trees(430,tint(g[0]),2)+`<rect y="428" width="412" height="172" fill="${tint(g[0])}"/>`+(S.palm?pt(24,484,130):'')+(S.b||'')+K.lm(o.level||6,o.lx||118,424+20,.95,p)+clouds(t,w,FRONT.slice(0),W.front)+`<path d="${HILL}" fill="${g[2]}"/>`+wet+(S.f||'')+front(t,w)};
const route=`<path d="M0 516H134L164 486H292" stroke="#FFC21F" stroke-width="15" fill="none" stroke-linejoin="round"/><path d="M292 486H412" stroke="#8F78F5" stroke-width="15"/>`+[[38,516],[106,516]].map(([x,y])=>`<circle cx="${x}" cy="${y}" r="14" fill="#FFC21F"/><circle cx="${x}" cy="${y}" r="7" fill="#14103A"/>`).join('')+`<circle cx="292" cy="486" r="18" fill="#FFC21F"/><circle cx="292" cy="486" r="12" fill="#fff"/><circle cx="346" cy="486" r="7" fill="#14103A"/><circle cx="388" cy="486" r="7" fill="#14103A"/>`;
module.exports={BACK,FRONT,front,TIME,WX,SEASON,SX,sc,palette,scene,route,cloud,CLOUD,mix,body};
