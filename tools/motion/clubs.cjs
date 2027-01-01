// Club-specific choreography, expressed in crest coordinates. This file runs only at build time.
// The device supplies the actual crest, colour samples and isolated pieces at playback.
const {Path2D, measure} = require('./geometry.cjs');

module.exports = function draw(c,k,t,hit,small,d){
 const TAU=Math.PI*2, {abs,min,max,cos,sin,exp,hypot,pow,round}=Math;
 const sat=n=>min(1,max(0,n)), ease=x=>(x=sat(x),x*x*(3-2*x)), s=(a,b,x)=>ease((x-a)/(b-a));
 const between=(n,a,b,k)=>s(a-k,a,n)*s(b+k,b,n);
 const power=hit?.79:1, a=0;
 function base(){c.drawImage(a,0,0,300,300)}
  if(t<=0||t>=1){base();return}
  const key=(...z)=>{
   for(let i=2;i<z.length;i+=2)if(t<=z[i])return z[i-1]+(z[i+1]-z[i-1])*s(z[i-2],z[i],t);
   return z[z.length-1];
  };
  const swell=(start,peak,end)=>s(start,peak,t)*s(end,peak,t);
  const opacity=s(0,.12,t)*s(1,.82,t);
  const path=x=>typeof x==='string'?new Path2D(x):x;
  function save(fn){c.save();fn();c.restore()}
  function around(x,y,angle,sx,sy,fn){save(()=>{c.translate(x,y);c.rotate(angle);c.scale(sx,sy);c.translate(-x,-y);fn()})}
  function clip(q,fn){save(()=>{c.clip(path(q));fn()})}
  function fill(q,col,alpha=1){if(alpha>0)save(()=>{c.globalAlpha*=sat(alpha);c.fillStyle=col;c.fill(path(q))})}
  function stroke(q,col,width,alpha=1){
   if(width<=0||alpha<=0)return;
   save(()=>{c.globalAlpha*=sat(alpha);c.strokeStyle=col;c.lineWidth=width;c.lineCap='round';c.lineJoin='round';c.stroke(path(q))})
  }
  function ellipse(x,y,r,h=r){const p=new Path2D();p.ellipse(x,y,max(0,r),max(0,h),0,0,TAU);return p}
  function spot(x,y,r,color,alpha=1){
   if(alpha<=0||r<=0)return;
   const g=c.createRadialGradient(x,y,0,x,y,r);g.addColorStop(0,color);g.addColorStop(1,color+'00');fill(ellipse(x,y,r),g,alpha)
  }
  function flash(x,y,r,col,amt,rot=0){
   if(amt<.002)return;
   spot(x,y,r*1.8,col,.78*amt);
   save(()=>{c.translate(x,y);c.rotate(rot);c.scale(r*amt,r*amt);fill('M0 -1.2 Q.06 -.12 .91 0 Q.08 .08 0 1.2 Q-.08 .08 -.91 0 Q-.08 -.08 0 -1.2Z','#ffffff',amt)})
  }

  const sample=(x,y)=>({x,y});
  function lights(q,length,from,to,v,w,col,alpha=1){
   const p=path(q),start=length*sat(v-from),end=length*sat(v+to);
   if(end-start<=.01)return;
   save(()=>{c.setLineDash([end-start,length*3]);c.lineDashOffset=-start;stroke(p,col,w,alpha)})
  }
  function glint(q,len,v,w,col){
   lights(q,len,.28,0,v,w*1.9,col,.37*opacity);
   lights(q,len,.18,0,v,w,col,.96*opacity);
   lights(q,len,.08,0,v,w*.49,'#ffffff',opacity);
  }
  function shifted(q,x,y,angle,sx,sy,fn=base){around(x,y,angle,sx,sy,()=>clip(q,fn))}
  function noPart(q){
   const p=new Path2D();p.rect(-40,-40,380,380);p.addPath(path(q));
   save(()=>{c.clip(p,'evenodd');base()})
  }
  const ice=['#2574ae','#c8edff'], gold='#ffce57', white='#ffffff';
  c.save();
   function eeV2Lift(q,bg,x,y,a,dx=0,dy=0){
    if(bg)fill(q,bg);else clip(q,()=>c.clearRect(-30,-30,360,360));
    save(()=>{c.translate(dx,dy);around(x,y,a,1,1,()=>clip(q,base))});
   }
   function eeV2Roar(x,y,dir,r,ink,begin=.17,count=2){
    for(let i=0;i<count;i++){
     const u=s(begin+.13*i,begin+.47+.13*i,t),a=new Path2D();
     a.arc(x,y,r*(.24+.76*u),dir-.57,dir+.57);
     stroke(a,ink,(small?14:8.2)*(1-.4*u),sin(Math.PI*u));
    }
   }
   function eeV2Wake(x,y,w,col,b=.1){
    for(let j=0;j<2;j++){
     const u=s(b+.13*j,.8+.13*j,t),q=new Path2D();
     for(let i=0;i<=32;i++)q.lineTo(x+w*(i/32-.5),y+7*j+3*sin(i*.46-TAU*u+j));
     stroke(q,col,small?9:4.6,sin(Math.PI*u)*.91);
    }
   }
   function eeV2Leaf(x,y,dx,dy,col,b=.08,z=1){
    const u=s(b,b+.60,t),a=sin(Math.PI*u);
    save(()=>{c.translate(x+dx*u+8*sin(6*u),y+dy*u-10*a);c.rotate(4.9*u+x);
     c.globalAlpha*=a;const scale=z*(small?2.35:1.67);c.scale(scale,scale);
     fill('M-10 0Q-3 -12 10 0Q0 11 -10 0Z',col);
     stroke('M-7 0H6','#fff4ad',1.3);
    })
   }
   function eeV2Plumes(x,y,d,ink,b=.22){
    for(let i=0;i<3;i++){
     const u=s(b+.068*i,b+.48+.07*i,t),h=sin(Math.PI*u);
     const x1=x+(i+1)*d*9*u,y1=y-14*h+13*u*u;
     fill(ellipse(x1,y1,6.4+8*u),ink,h*(.85-.16*i));
    }
   }
   function eeV2Flight(x,y,d,ink,b=.15){
    for(let i=0;i<3;i++){
     const u=s(b+.065*i,b+.46+.07*i,t),a=sin(Math.PI*u);
     save(()=>{c.translate(x+d*(u*32-6),y+i*9-8*u);c.rotate(-.3*d);
      stroke('M0 0h'+(d*(5+17*a)),ink,small?6.5:4.2,a);
     });
    }
   }
   function eeV2Flare(x,y,b,dir,ink,len=42){
    const u=s(b,b+.53,t),v=sin(Math.PI*u);
    if(v<=0)return;
    save(()=>{c.translate(x,y);c.rotate(dir);c.globalAlpha*=v;const scale=v*len/(small?36:43);c.scale(scale,scale);
     fill('M0 -4Q8 -12 21 -6Q32 -14 46 -4Q28 -3 39 6Q25 3 19 9Q6 8 0 3Z',ink);
     fill('M1 -2Q8 -6 17 -2L33 -3Q22 3 14 5L1 2Z','#ffe870');
    });
   }
   function eeV2Pennant(x,y,ink,b=.05){
    const z=s(b,.91,t),v=sin(z*Math.PI);
    save(()=>{c.translate(x,y);const z2=small?1.38:1.1;c.scale(z2,z2);c.rotate(.16*sin(9*z)*v);
     stroke('M0 16V-17',ink,3.2,v);
     fill('M1 -17L33 -10L1 1Z',ink,v);
    });
   }

   function igV2Pose(x,y,angle,alpha,fn){
    if(alpha<=.001)return;
    save(()=>{c.globalAlpha*=sat(alpha);c.translate(x,y);c.rotate(angle);fn()});
   }
   function igV2Arc(x,y,r,a,b,ink,w,q){
    const p=new Path2D();p.arc(x,y,r,a,b);stroke(p,ink,w,q);
   }
   function igV2Seed(x,y,angle,ink,alpha,kind=0){
    igV2Pose(x,y,angle,alpha,()=>{
     const feather='M-14 9Q-10 -8 13 -10Q10 -3 4 0L9 -1Q1 9 -14 9Z';
     const leaf='M-12 6Q-10 -10 12 -6Q9 8 -12 6Z';
     const drop='M0 -12Q-14 8 0 8Q14 8 0 -12Z';
     fill(kind===1?feather:kind===2?drop:leaf,ink);
     if(!small)stroke(kind===2?'M-3 3Q-6 1 -2 -4':'M-10 5L5 -3',white,1.8,.84);
    });
   }
   function igV2Ball(x,y,r,angle,alpha,ink='#15324c'){
    igV2Pose(x,y,angle,alpha,()=>{
     const q=ellipse(0,0,r),p=new Path2D();fill(q,white);stroke(q,ink,1.6);
     for(let i=0;i<5;i++){
      const a=TAU*i/5;
      p.lineTo(.43*r*cos(a),.43*r*sin(a));
      clip(q,()=>fill(ellipse(r*cos(a),r*sin(a),r*.24),ink));
     }
     fill(p,ink);
    });
   }
   function igV2Star(x,y,r,angle,ink,q){
    igV2Pose(x,y,angle,q,()=>{
     const p=new Path2D();
     for(let i=0;i<10;i++){const a=TAU*i/10-Math.PI/2,h=r*(i%2?.5:1);p.lineTo(cos(a)*h,sin(a)*h)}
     p.closePath();fill(p,ink);stroke(p,'#fff1ba',small?2:1,.82);
    });
   }
   function igV2Wind(q,len,start,end,ink=white,w=4,tail=.4){
    const u=s(start,end,t);
    if(u<=0||u>=1)return;
    const p=path(q);
    save(()=>{
     c.setLineDash([tail*len,2*len]);
     c.lineDashOffset=len*(tail-u*(1+tail));
     stroke(p,ink,w*(small?1.53:1),sin(u*Math.PI));
    });
   }
   function igV2Ripple(x,y,r,start,end,ink){
    const u=s(start,end,t);
    stroke(ellipse(x,y,7+r*u,1+u*r*.18),ink,small?6:3.5,sin(u*Math.PI));
   }
   function igV2Turn(q,x,y,rotation,dx=0,dy=0){
    save(()=>{c.translate(dx,dy);shifted(q,x,y,rotation,1,1)});
   }

    function auV2(){
     base();
     const T=(d=0)=>power*key(0,0,.14+d*.52,-.115,.445+d,1,.52+d,.98,.88+d*.35,-.036,1,0);
     const F=T(), H=T(.135),P=max(0,F),G=s(.10,.87,t),Z=small?1.46:1;
     function Q(x,y,w,h){const p=new Path2D;p.rect(x,y,w,h);return p}
     function M(q,x,y,dx,dy,j,z,bg,U=F){
      if(!U)return;z=min(.14,max(-.14,z||0));
      if(bg!==-1){
       if(bg)fill(q,Array.isArray(bg)?sample(...bg):bg);
       else clip(q,()=>c.clearRect(-50,-50,400,400));
      }
      save(()=>{c.translate(dx*U,dy*U);shifted(q,x,y,j*.0174533*U,1+z*U,1+z*U)});
     }
     function E(x,y,r,...rest){M(ellipse(x,y,r),x,y,...rest)}
     function D(x,y,r=25,col=gold,u=P){flash(x,y,r*(small?1.2:1),col,u,-.16)}
     function R(x,y,r,col=gold,del=0,start=5,j=1){
      const q=s(.13+del,.79+del,t);stroke(ellipse(x,y,start+(r-start)*q,(start+(r-start)*q)*j),col,5*Z,sin(Math.PI*q)*power);
     }
     function A(x,y,r,n,col=gold,u=P,rot=0,spread=TAU){
      if(u<=0)return;
      for(let i=0;i<n;i++)save(()=>{c.translate(x,y);c.rotate(rot+i*spread/(spread===TAU?n:n-1));c.translate(r,0);c.scale(u,u);fill('M0 -4L25 0L0 4Z',col,u)})
     }
     function J(q,l,col=gold,w=10,d=0){glint(q,l,1.25*s(.065+d,.90+d*.60,t),w*Z,col)}
     function L(q,col,w=6,u=P){stroke(q,col,w*Z,u)}
     function S(x,y,r,col=gold,u=P,n=5,rotation=0){
      if(u<=0)return;
      let q=new Path2D;for(let i=0;i<2*n;i++){let a=i*Math.PI/n+rotation,d=r*(i%2?.45:1)*u;q.lineTo(x+sin(a)*d,y-cos(a)*d)}q.closePath();fill(q,col,u);
     }
     function O(x,y,r,col,u=P,theta=0){
      if(u<=0)return;save(()=>{c.translate(x,y);c.rotate(theta);c.globalAlpha*=sat(u);const q=ellipse(0,0,r);fill(q,white);stroke(q,col,2.5);clip(q,()=>{let shape=new Path2D();for(let i=0;i<5;i++){let angle=i*TAU/5;shape.lineTo(r*.44*sin(angle),-r*.44*cos(angle))}shape.closePath();fill(shape,col);for(let i=0;i<5;i++){c.rotate(TAU/5);stroke('M0 '+(-r*.34)+'V'+(-r*.84),col,1.6);let p=new Path2D();p.moveTo(-r*.35,-r);p.lineTo(-r*.23,-r*.82);p.lineTo(0,-r*.74);p.lineTo(r*.23,-r*.82);p.lineTo(r*.35,-r);p.lineTo(0,-r*1.2);fill(p,col)}})});
     }
     function U(x,y,j,r,fn,alpha=1){if(r>0&&alpha>0)save(()=>{c.translate(x,y);c.rotate(j);c.scale(r,r);c.globalAlpha*=sat(alpha);fn()})}
     function X(x,y,r,j,col,u=P){U(x,y,j,u,()=>{fill('M0 0Q-8 -32 22 -40Q32 -11 0 0Z',col);stroke('M2 -3L15 -28','#13513e',2.5)})}
     function Y(x,y,j,cl,u=P){U(x,y,j,u,()=>{fill('M0 0Q-25 -4 -16 -36L-7 -25Q-1 -38 -4 -60Q26 -28 17 -10Q12 -2 0 0Z',cl);fill('M0 0Q-13 -6 2 -33Q12 -7 0 0Z',gold)})}
     function C(x,y,r,b,e,col,w=6,v=P){let q=new Path2D();q.arc(x,y,r,b,e);L(q,col,w,v)}
     function N(x,y,angle,len,col,width=5,u=P){U(x,y,angle,1,()=>{stroke('M0 0h'+len*u,col,width*Z,u);fill(ellipse(len*u,0,width*Z),white,u)})}
     return {F,H,P,G,M,E,D,R,A,J,Q,T,L,S,O,Z,U,X,Y,C,N};
    }

  function choreograph(){
   const P=power,F=small?1.27:1, easeIn=s(0,.1,t)*s(1,.9,t);
   const G='#ffc64a', A='#53e4ff', W=white, R='#ff5d41', H='#84f39e',B='#102344', I=['#0e4377','#e8f7ff'],D=d.color;
   const src=()=>c.drawImage(a,0,0,100,100);
   const rect=(x,y,w,h)=>{let q=new Path2D();q.rect(x,y,w,h);return q};
   const arc=(x,y,r,start,end)=>{let q=new Path2D();q.arc(x,y,r,start,end);return q};
   const smooth=(a,b)=>s(a,b,t),rise=(p=.49,w=.4)=>swell(max(.01,p-w),p,min(.99,p+w));
   const press=key(0,0,.19,-.16,.46,1,.55,.96,.86,-.035,1,0)*P;
   const bounce=key(0,0,.15,-.07,.44,1,.68,0,.8,.15,.97,0,1,0)*P;
   const beat=key(0,0,.2,.8,.37,.01,.52,1,.71,-.1,.85,.13,1,0)*P;
   const flap=key(0,0,.12,-.16,.26,1,.4,-.32,.56,.86,.75,-.12,1,0)*P;
   const twist=(n=1)=>Math.sin(TAU*n*s(.035,.96,t))*opacity*P;
   const hitV=swell(.26,.5,.87);
   const impact=key(0,0,.31,.62,.49,-1,.63,.31,.85,-.04,1,0)*P;
   const show=(n,fn)=>{if(n>.001)save(()=>{c.globalAlpha*=sat(n);fn()})};
   function ray(x,y,u,v,color=G,w=1.6,alpha=1){stroke('M'+x+' '+y+'L'+u+' '+v,color,w*F,alpha)}
   function star(x,y,r,col=G,p=.5,b=.24){flash(x,y,r*F,col,rise(p,b),.18+1.6*t)}
   function trail(q,col=G,w=2,b=.12,e=.83,gap=.21){
    let p=new Path2D(q);
    const v=s(b,e,t),vis=sin(Math.PI*v);
    if(vis<=.001)return;
    const l=measure(q).length;
    const z=v*(1+gap);
    lights(p,l,gap,0,z,w*2.2*F,col,vis*.32);lights(p,l,gap,0,z,w*F,col,vis);lights(p,l,.058,0,z,.8*w*F,W,vis)
   }
   function comet(x,y,r,col=G,rev=1,b=.08,e=.91,angle=-1.57,turns=1){
    const v=s(b,e,t),al=sin(Math.PI*v),h=angle+TAU*v*rev*turns;
    show(al,()=>{for(let i=12;i>=0;i--)fill(ellipse(x+r*cos(h-rev*i*.102),y+r*sin(h-rev*i*.102),(2.1-i*.12)*F),i?col:W,1-i/15);spot(x+r*cos(h),y+r*sin(h),8*F,col,.9)})
   }
   function burst(x,y,col=G,r=15,b=.39,e=.81,angle=0,n=7,spread=TAU){
    const v=s(b,e,t);if(v===0||v===1)return;
    for(let i=0;i<n;i++){
     const h=angle+spread*(i/n-.5),len=r*(.74+.26*cos(17*i)),w=1-v*.64,u=v*len,start=u*(.2+.8*v);
     ray(x+start*cos(h),y+start*sin(h),x+u*cos(h),y+u*sin(h),i%3===0?W:col,w*1.9,sin(Math.PI*v))
    }spot(x,y,r*.55,col,sin(Math.PI*v)*.7)
   }
   function ring(x,y,r,col=A,b=.35,e=.89){const v=s(b,e,t);stroke(ellipse(x,y,2+v*r),col,(2.9-v*1.9)*F,sin(Math.PI*v)*.94)}
   function sound(x,y,h,r=17,col=G,b=.18,n=3){
    for(let i=0;i<n;i++){const v=s(b+i*.11,min(1,b+.46+i*.11),t);stroke(arc(x,y,2+r*v,h-.69,h+.69),col,(2.65-.9*v)*F,sin(Math.PI*v))}
   }
   function drops(x,y,col=A,b=.33,h=14,width=18,n=7,dir=0){
    for(let i=0;i<n;i++){
     const v=s(b+.044*(i%3),min(1,b+.47+.1*(i%3)),t),r=(.95+.6*cos(i*3))*F,dx=(dir+(i-(n-1)/2)/n*2)*width,dy=h*(.46+.54*abs(cos(i*3.56)));
     fill(ellipse(x+dx*v,y-dy*4*v*(1-v)+v*4,r,r*1.32),i%3?col:W,sin(Math.PI*v))
    }
   }
   function confetti(x,y,w,h,col=G,b=.24,n=8){
    for(let i=0;i<n;i++){
     const v=s(b+.038*(i%5),min(1,b+.48+.048*(i%5)),t),u=x+w*(sin(i*3.8)*.8+sin(v*5+i)*.21),l=y+v*h;
     show(sin(Math.PI*v),()=>around(u,l,i+v*5,.7+abs(sin(v*5+i)),1,()=>fill(rect(u-1,l-1.8,2,3.6),i%3?col:W)))
    }
   }
   function snow(x,y,w,h,col=W){confetti(x,y,w,h,col,.04,8);confetti(x+2,y,w,h,col,.33,6)}
   function waves(x,y,w,col=A,b=.08,e=.95,h=1.5,n=2){
    const v=s(b,e,t);
    show(sin(Math.PI*v),()=>{for(let j=0;j<n;j++){
     let p=new Path2D();for(let i=0;i<=24;i++){
      let u=i/24;const z=y+j*4+sin(4*Math.PI*u-TAU*v+j*.78)*h,d=x+(u-.5)*w;
      if(!i)p.moveTo(d,z);else p.lineTo(d,z)
     }stroke(p,j?W:col,(1.85-j*.25)*F,1-j*.2)
    }})
   }
   const ink=(x,y)=>sample(x*3,y*3);
   function carry(x,y,r,dx,dy,ang,under){
    clip(ellipse(x,y,r+.48),under);
    save(()=>{c.translate(dx,dy);around(x,y,ang,1,1,()=>clip(ellipse(x,y,r),src))})
   }
   function pocket(q,fn,bg=null){
    if(bg){clip(q,()=>{if(bg==='-')c.clearRect(-40,-40,180,180);else fill(q,bg)})}
    else clip(q,()=>c.clearRect(-40,-40,180,180));
    fn()
   }
   function part(q,x,y,rad=0,dx=0,dy=0,bg=null,sx=1,sy=sx){
    if(Math.abs(rad)+Math.abs(dx)+Math.abs(dy)+Math.abs(1-sx)+Math.abs(1-sy)<.002)return;
    pocket(q,()=>save(()=>{c.translate(dx,dy);around(x,y,rad,sx,sy,()=>clip(q,src))}),bg)
   }
   function disc(x,y,r,z=.75,angle=s(.08,.89,t),bg=null){part(ellipse(x,y,r),x,y,angle*z*TAU,0,0,bg)}
   function spin(x,y,r,z=.44,amt=press,bg=null){part(ellipse(x,y,r),x,y,amt*z*TAU,0,0,bg)}
   function lift(x,y,r,dx,dy,z=1,bg=null,m=bounce){
    const px=x+dx*m,py=y+dy*m;
    part(ellipse(x,y,r),x,y,z*m,dx*m,dy*m,bg);
    if(dy<-4)fill(ellipse(x,y+r*.8,r*.72,r*.17),B,sat(m)*.41)
   }
   function glide(q,x,y,dx,dy,rad,m=press,bg=null){part(q,x,y,rad*m,dx*m,dy*m,bg)}

   function feather(x,y,r,len,col=G,h=0,swing=flap){save(()=>{
    c.translate(x,y);c.rotate(h+swing*.37);
    fill('M0 0 Q'+(-r*.22)+' '+(-len*.9)+' '+r+' '+(-len)+' Q'+r+' 0 0 0Z',col,opacity*.9)
   })}
   function crowns(x,y,width,height,liftBy=7){
    const q=rect(x-width/2,-5,width,y+height+5),g=bounce;
    glide(q,x,y+height/2,0,-liftBy,.065,g);
    for(let i=0;i<3;i++){star(x+(i-1)*width*.27,y+height*.45-liftBy*g-3,5.7,G,.36+i*.12,.16)}
   }
   function jewel(x,y,w,n=3,col=G,order=0,b=.16){
    for(let i=0;i<n;i++){const xx=x+(n===1?0:w*(i/(n-1)-.5)), ix=order<0?n-1-i:order?Math.abs(i-(n-1)*.5)*1.6:i;
     star(xx,y,5.75,col,b+ix*.53/Math.max(n-1,1),.19)
    }
   }

   function blink(x,y,sep,r,col=G){
    for(const i of sep?[-1,1]:[0]){
     const p=x+i*sep*.5,m=rise(.45+i*.04,.29);
     spot(p,y,r*1.65,col,m);save(()=>{c.translate(p,y);c.rotate(-i*.32);fill(ellipse(0,0,r*F,r*.44*F*m),col,m);fill(ellipse(.3,0,r*.26,r*.42*m),W,m)})
    }
   }
   function breeze(x,y,w,to=1,col=I){
    for(let i=0;i<3;i++){
     const v=s(.075+i*.09,.62+i*.1,t),px=x+to*(v-.5)*w,py=y+(i-1)*5,r=w*sin(v*Math.PI)*(.38-i*.06);
     ray(px,py,px-r*to,py+r*.05,i===0?W:col,2-i*.28,sin(v*Math.PI))
    }
   }
   function torch(x,y,h=22,col=R,angle=0,b=.09,e=.9){
    const v=s(b,e,t),amt=sin(v*Math.PI)*P,r=h*.32;
    show(sat(4*amt),()=>{around(x,y,angle,amt,amt,()=>{
     c.translate(x,y);spot(0,-h*.46,h*.65,col,.68);
     for(let i=0;i<3;i++){const dx=h*.23*sin(14*t+i),w=r*(1-i*.27),u=h*(1-i*.23);
      fill('M0 0Q'+(-w*1.75)+' '+(-u*.12)+' '+(-w*.67)+' '+(-u*.65)+' Q'+(-w*.22)+' '+(-u*.32)+' '+dx+' '+(-u)+'Q'+w+' '+(-u*.58)+' '+w+' '+(-u*.4)+'Q'+w+' 0 0 0Z',[col,G,W][i])}
    })})
   }
   function dart(x,y,u,v,col=G,b=.21,e=.73,bend=0,r=2.65){
    const z=s(b,e,t);let xx=x+(u-x)*z,yy=y+(v-y)*z-sin(z*Math.PI)*bend;const l=sat(z*6)*sat((1-z)*6);
    show(l,()=>{ray(xx,yy,xx-(u-x)*.17,yy-(v-y)*.17+cos(z*Math.PI)*.45*bend,col,r*.79,.9);spot(xx,yy,r*2.6,col,.75);fill(ellipse(xx,yy,r*F),W)})
   }
   function bolt(x,y,u,v,col=A,b=.17,e=.79,w=2,n=5){
    const z=s(b,e,t),amt=sin(z*Math.PI);if(amt<.001)return;
    let q=new Path2D();q.moveTo(x,y);for(let i=1;i<=n;i++){
     let dx=u-x,dy=v-y,f=i/n,wob=i===n?0:(i%2?1:-1)*(.083+.062*sin(i+t*16));
     q.lineTo(x+dx*f+wob*dy,y+dy*f-wob*dx)
    }stroke(q,col,w*3.3*F,amt*.39);stroke(q,col,w*1.85*F,amt);stroke(q,W,w*.68*F,amt)
   }
   function bells(x,y,r,col=G){for(let side of [-1,1])sound(x+side*r,y,side>0?0:Math.PI,r*.74,col,.23,2)}
   function raise(x,y,w,h,col=G,delay=.1,dir=1){
    let q=new Path2D();q.rect(x-w*.5,y,w,h);const g=swell(delay,.55+delay*.25,.97);
    if(g<=0)return;
    clip(q,()=>{const py=dir>0?y+h-h*g:y;fill(rect(x-w*.5,py,w,h*g),col,g*.48);const l=dir>0?py:py+h*g;ray(x-w*.48,l,x+w*.48,l,W,2,g)})
   }
   function boom(x,y,r,col=G){burst(x,y,col,r,.31,.78);ring(x,y,r*.89,col,.33,.89);star(x,y,6,col,.42,.17)}
   function bloom(x,y,r,n=6,col=G,mode=1){
    for(let j=0;j<n;j++){const k=rise(.37+j*.28/n,.26),angle=j*TAU/n+mode*t*.62;
     show(k,()=>around(x,y,angle,k,k,()=>{fill(ellipse(x,y-r*.69,r*.18,r*.39),j%3?col:W,.96)}))
    }star(x,y,r*.47,col,.58)
   }
   function sail(q,x,y,w,col=A,drift=1){glide(q,x,y,drift*4,-3,.11*drift,press);waves(x+drift*press*2,y,w,col,.08,.95,1.75);drops(x+drift*w*.35,y,col,.39,6,w*.16,4,drift*.22)}
   function moon(x,y,r,col=G){spot(x,y,r*1.7,col,hitV*.74);show(hitV,()=>{let ang=TAU*s(.08,.87,t);for(let i=0;i<10;i++){let h=ang+i*TAU/10;ray(x+r*cos(h),y+r*sin(h),x+r*1.37*cos(h),y+r*1.37*sin(h),col,1.8,.85)}})}
   function tinyBall(x,y,r=4,v=0){
    const n=r*(small?1.28:1);save(()=>{c.translate(x,y);c.rotate(v);c.scale(n,n);fill(ellipse(0,0,1),W);stroke(ellipse(0,0,1),B,.085);for(let i=0;i<5;i++){c.rotate(TAU/5);fill('M0 0L-.21 -.28L.05 -.42L.34 -.16L.25 .09Z M-.23 -.97L0 -.69L.34 -.91Z',B)}})
   }
   function goal(x,y,u,v,arc=10,col=G,b=.15,e=.73,r=4){
    const z=s(b,e,t);let px=x+(u-x)*z,py=y+(v-y)*z-sin(z*Math.PI)*arc;
    show(sat(z*7)*sat((1-z)*7),()=>{ray(px,py,px-(u-x)*.16,py-(v-y)*.16+cos(z*Math.PI)*.45*arc,col,r*.8,.9);tinyBall(px,py,r,TAU*z)})
    burst(u,v,col,r*3.6,e-.08,min(1,e+.27))
   }
   function blossom(x,y,r,col=G){spin(x,y,r,.07,beat);bloom(x,y,r*1.1,6,col)}
   function gate(x,y,w,h,col=G){
    const op=rise(.47,.39);show(op,()=>{fill(rect(x-w*.5,y,w,h),B,.7);for(let j=-1;j<=1;j++)ray(x+w*j*.31,y,x+w*j*.31,y+h*(1-op*.88),col,1.3);ray(x-w*.5,y+h*(1-op*.88),x+w*.5,y+h*(1-op*.88),col,1.65);spot(x,y+h,1.05*w,col,.83*op)})
   }
   function windmill(x,y,r,col=W,z=1){
    let m=rise(.52,.49);show(m,()=>{for(let j=0;j<4;j++)around(x,y,TAU*(j/4+z*s(.08,.91,t)*.62),1,1,()=>{fill('M'+x+' '+y+'l'+(-r*.17)+' '+(-r*.9)+'l'+r*.35+' '+(-r*.1)+'Z',col);fill(ellipse(x,y,r*.13),G)})})
   }
   function cry(x,y,h,col=G){sound(x,y,h,18,col,.19,3);star(x,y,3.8,col,.28,.19)}
   function stamp(x,y,w,col=G,b=.45){
    let v=s(b,b+.36,t);show(sin(v*Math.PI),()=>{stroke(ellipse(x,y,(.06+.51*v)*w,w*.1*v),col,2*F*(1-v*.67))});drops(x,y,col,b-.03,9,w*.37,6)
   }
   function hammer(x1,y1,x2,y2,col=G){const a=(x1+x2)*.5;trail('M'+x1+' '+y1+' L'+x2+' '+y2,col,3.1,.1,.59,.55);trail('M'+x2+' '+y1+' L'+x1+' '+y2,col,3.1,.11,.6,.55);boom(a,(y1+y2)*.5,17,col)}
   function note(x,y,b=.2,side=1,col=G){
    const v=s(b,b+.55,t);show(sin(Math.PI*v),()=>{const u=x+side*(9*v+3*sin(5*v)),w=y-15*v;fill(ellipse(u,w,2.6,2),col);stroke('M'+(u+2)+' '+w+'v-9q4 0 5 3',col,1.9)})
   }
   function print(x,y,r,col=G,b=.2,sign=1){let l=s(b,b+.45,t);show(sin(Math.PI*l),()=>around(x,y,.3*sign,r,r,()=>{fill(ellipse(0,.28,.58,.5),col);for(let i=-1;i<=1;i++)fill(ellipse(.54*i,-.56+.25*abs(i),.2,.28),col)}))}
   function gust(x,y,w,col=A){breeze(x,y,w,1,col);breeze(x+12,y+13,w*.69,1,W)}
   function firework(x,y,r=15,col=G){dart(x,y+24,x,y,col,.12,.44);burst(x,y,col,r,.39,.9,0,10);star(x,y,6,col,.45,.2)}
   function fly(x,y,w,col=I,dir=1,b=.08){
    const v=s(b,b+.64,t);show(sin(Math.PI*v),()=>{let u=x+dir*(v-.5)*w,h=y-7*sin(Math.PI*v),f=4*cos(6*Math.PI*v);stroke('M'+(u-6)+' '+(h-f)+'q4 -1 6 '+f+' q2 '+(-f-1)+' 6 '+(-f),col,2.1*F)})
   }
   function petals(x,y,w,col=G){confetti(x,y,w,26,col,.18,6);confetti(x+4,y+4,w*.86,23,col,.38,4)}
   // Each cutout is a rigid piece. Plate restores the paint hidden behind a piece.
   function mount(q,x,y,dx,dy,angle,plate){
    if(abs(dx)+abs(dy)+abs(angle)<.001)return;
    if(!plate)clip(q,()=>c.clearRect(-12,-12,124,124));
    else if(typeof plate==='function')clip(q,plate);
    else fill(q,plate);
    save(()=>{c.translate(dx,dy);around(x,y,angle,1,1,()=>clip(q,src))})
   }
   function figure(label,q,x,y,dx,dy,angle,kind,plate){
    if(typeof plate==='function')clip(q,plate);else if(plate)fill(q,plate);
    save(()=>{c.translate(dx,dy);around(x,y,angle,1,1,()=>clip(q,()=>c.drawImage(kind,0,0,100,100)))})
   }
   function wakes(x,y,w,depth,col=A,delay=.1){
    for(let j=0;j<3;j++){
     const v=s(delay+j*.074,.76+j*.082,t),u=sin(Math.PI*v);
     if(u<.01)continue;
     let r=(.13+.96*v)*w,Y=y+(j-1)*depth*.66+(2.1*v-.8);
     save(()=>{c.globalAlpha*=u*.92;c.lineWidth=(1.55-j*.24)*F;stroke('M'+(x-r)+' '+Y+'q'+r+' '+(depth*(.78+.7*v))+' '+(2*r)+' 0',j===0?W:col,c.lineWidth)})
    }
   }
   function guide(q,col,b,e,width=2.35,tail=.24){
    const v=s(b,e,t),alpha=sin(Math.PI*v);
    if(alpha<.004)return;
    const shape=measure(q),len=shape.length,p=shape.at(v*len);
    lights(q,len,tail,0,v,width*F,col,alpha);
    fill(ellipse(p.x,p.y,1.46*width*F),W,alpha);stroke(ellipse(p.x,p.y,1.42*width*F),col,.6,alpha)
   }
   function rune(q,col,start=.14,end=.85,width=1.4){
    let p=rise((start+end)/2,(end-start)/2);
    if(p>0){stroke(q,col,width*3,p*.32);stroke(q,col,width*F,p)}
   }
   function gull(x,y,span,high,angle,alpha,col=I){
    show(alpha,()=>around(x,y,angle,1,1,()=>{for(let j of [-1,1]){
     const p='M'+x+' '+y+'q'+(span*.34*j)+' '+(-high-2)+' '+(span*j)+' '+(-high)+'q'+(-span*.48*j)+' '+(high*.12+1.5)+' '+(-span*j)+' '+(high+2)+'Z';fill(p,col)
    }}))
   }
   function filaments(x,y,h,b=.12,dir=1,col=W,n=5){
    for(let j=0;j<n;j++){
     const v=s(b+j*.057,.71+j*.064,t),u=sin(Math.PI*v);
     if(u<=.002)continue;
     let X=x+(j-(n-1)*.5)*4+dir*(14*v+3*sin(v*TAU+j)),Y=y-h*(.66+.3*abs(cos(7*j)))*v;
     show(u,()=>{around(X,Y,.38*sin(t*8+j),1,1,()=>{ray(X,Y,X,Y+5,col,.58);for(let k of [-1,0,1])ray(X,Y,X+2*k,Y-2.4+abs(k),col,.84);fill(ellipse(X,Y+5,.7,1),G)})})
    }
   }
   function breath(x,y,dx,dy,r,col,delay=.1){
    const v=s(delay,delay+.55,t),u=sin(Math.PI*v);
    if(u>.001){const X=x+dx*v+1.2*sin(TAU*v),Y=y+dy*v;stroke(ellipse(X,Y,r*(.6+.4*v)),col,1.72*F,u);fill(ellipse(X-.3*r,Y-.42*r,.68),W,u)}
   }
   function petal(x,y,r,h,theta,col,u){
    if(u>.003)save(()=>{c.translate(x,y);c.rotate(theta);c.globalAlpha*=u;
     let p=new Path2D();p.moveTo(0,0);p.bezierCurveTo(-r,-h*.46,-r,-h*.84,0,-h);p.bezierCurveTo(r,-h*.77,r,-h*.34,0,0);fill(p,col);ray(0,0,0,-h*.65,W,.52,.8)})
   }
   function clockFace(x,y,r,col,angle,amp=1){
    show(amp*opacity,()=>{for(let j=0;j<12;j++){let a=j*TAU/12;ray(x+r*cos(a),y+r*sin(a),x+.86*r*cos(a),y+.86*r*sin(a),col,1.14)}
     ray(x,y,x+r*.76*cos(angle),y+r*.76*sin(angle),col,1.7);fill(ellipse(x,y,1.8),W)})
   }

   // Split disconnected artwork at its original transparent seams only.
   function layers(count,pose){
    c.clearRect(-20,-20,140,140);
    for(let i=0;i<count;i++){
     let [x,y,angle,dx=0,dy=0]=i?pose(i):[0,0,0];
     save(()=>{c.translate(dx,dy);around(x,y,angle,1,1,()=>c.drawImage(i+1,0,0,100,100))})
    }
   }
   function insetDisc(x,y,r,angle){
    if(Math.abs(angle)<.0001)return;
    clip(ellipse(x,y,r),()=>around(x,y,angle,1,1,src))
   }

   function run(){
    switch(k){
          // Mallorca · 红环加冕
   case '84':{
    comet(50,56,25,G,-1,.05,.79,-1.58,.95);for(let i=0;i<5;i++){let x=50+(i-2)*7,y=17+abs(i-2)*1.2;star(x,y,5.7,G,.38+abs(2-i)*.12,.22)}rune('M35 25Q50 20 65 25',W,.35,.89,1.3)
    ;break;
   }
     // Real Zaragoza · 狮爪托金
   case '91':{
    dart(36,47,47,21,G,.09,.49,8);jewel(50,13,23,3,G,1,.31);guide('M35 21Q50 17 65 21',W,.31,.84,1.71,.55);burst(50,14,G,15,.42,.83,-1.57,6,2.8)
    ;break;
   }
     // Real Oviedo · 十字发球
   case '92':{
    insetDisc(50,82.7,7.15,Math.PI*press);guide('M50 43V79',G,.11,.53,2.85,.46);burst(50,78,A,13,.4,.82)
    ;break;
   }
     // Real Valladolid · 桂冠结果
   case '95':{for(let j of [-1,1]){trail('M50 87Q'+(50+45*j)+' 70 '+(50+30*j)+' 30',H,3,.07,.81);star(50+j*27,65,5,R,.41);star(50+j*30,50,5,R,.56)};break}
     // Las Palmas · 群岛传灯
   case '98':{dart(33,77,54,87,G,.08,.4,7);dart(54,87,68,72,A,.34,.62,9);dart(68,72,50,14,G,.56,.87,7);star(50,14,7,G,.82,.17);break}
     // Numancia · 古桥开航
   case '100':{jewel(50,63,30,3,G,0,.09);waves(50,71,29,A,.22,.92);dart(31,67,66,65,W,.21,.85,1);break}
     // Hellas Verona · 双犬守梯
   case '119':{
    layers(3,j=>[j===1?41:59,73,j===1?-.12*press:.12*press]);for(let i=0;i<4;i++)raise(50,73-6*i,11,3.3,W,.045+i*.104)
    ;break;
   }
     // Vicenza · 红色跳台
   case '120':{trail('M16 21L45 69L69 19',G,3.4,.06,.72,.38);trail('M28 21L51 86L86 17',W,3,.25,.94,.39);burst(51,84,G,12,.52,.87);break}
     // VfL Bochum · 蓝白分水岭
   case '121':{trail('M28 15Q28 54 67 76',A,4,.08,.79,.36);jewel(59,40,21,4,G,-1,.31);break}
     // Energie Cottbus · 能量穗
   case '123':{trail('M50 86Q10 80 12 39',G,3,.08,.64,.39);trail('M50 86Q90 80 88 39',G,3,.08,.64,.39);bolt(28,27,73,28,G,.39,.88,1.6);break}
     // Hansa Rostock · 汉萨号出港
   case '128':{
    const u=press;clip(ellipse(50,50,40.1),()=>{fill(ellipse(50,50,41),W);save(()=>{c.translate(1.8*u,-1.4*u);around(50,50,-.064*u,1,1,()=>clip(ellipse(50,50,39),src))})});wakes(44,78,22,4,'#1a92c0');drops(21,55,A,.17,10,9,6,-.3)
    ;break;
   }
     // Hertha Berlin · 柏林执旗手
   case '129':{
    let g=key(0,0,.18,-.045,.46,.122,.62,.078,.82,-.022,1,0)*P;c.clearRect(-10,-10,120,120);around(33,91,g,1,1,src);breeze(88,33,34,1,A);breeze(83,66,24,1,I)
    ;break;
   }
     // Kaiserslautern · 红魔犄角
   case '130':{torch(37,32,19,G,-.5);torch(61,32,19,G,.5);blink(49,43,13,4,R);break}
     // TSV 1860 Munich · 黑狮双尾
   case '135':{
    for(let j of [0,1]){const q=j?'M65 53C90 48 58 41 64 31S84 24 79 36':'M65 52C45 44 87 42 71 25S74 5 77 18';guide(q,'#32adf9',.05+j*.11,.59+j*.12,1.98,.38);torch(77+j*2,18+19*j,10.4,A,.35,.38+j*.12,.85+j*.1)}
    ;break;
   }
     // VfL Wolfsburg · 狼堡车辙
   case '138':{trail('M26 29V49Q27 74 50 58V27',H,4,.05,.61,.4);trail('M50 27V52Q57 79 75 52V29',G,3,.32,.89,.46);comet(50,50,42,H,1,.24,.91);break}
     // Nantes · 金丝雀飞线
   case '165':{trail('M34 68V28L66 62V23',H,3,.04,.72,.32);fly(70,25,27,'#03874b',1,.33);break}
     // Guingamp · 三旋接力
   case '171':{
    for(let j=0;j<3;j++){let u=j*TAU/3;around(21,41,u,1,1,()=>guide('M18 38Q15 30 21 30C27 30 24 39 21 35',W,.04+j*.107,.45+j*.11,1.52,.63))}guide('M21 41H79',R,.34,.93,1.8,.35)
    ;break;
   }
     // Metz · 洛林双钟
   case '177':{
    let q=key(0,0,.21,-.65,.39,1,.57,-.4,.82,.09,1,0);for(let j of [0,1]){let v=j?twist(1.5):q*P;let y=j?66:47,w=j?26:16;for(let z of [-1,1]){let a=50+7*z;mount(rect(z<0?49-w:50+7,y-7.3,w-6,14.8),a,y,z*.19*v,0,0,null);sound(50+z*w,y,z===1?0:Math.PI,12,G,.11+.18*j,2)}}
    ;break;
   }
     // Saint-Étienne · 绿茵升星
   case '178':{
    for(let j of [0,1,2,3,4])raise(37+j*6.4,49,4.3,26,'#65ffae',.05+.053*abs(j-2));guide('M50 4L53 13H64L55 19L58 28L50 22L42 28L45 19L36 13H47Z',G,.08,.85,1.63,.36);star(50,16,8,G,.65)
    ;break;
   }
     // Tenerife · 海岛罗盘
   case '245':{
    clockFace(50,50,14,G,-1.57+TAU*s(.12,.7,t),rise(.4,.39));comet(50,50,19,G,-1,.04,.78);star(50,24,7,W,.67)
    ;break;
   }
     // 1. FC Nürnberg · 一号发令
   case '269':{
    const u=rise(.58,.29);mount(rect(39.7,12,12.6,29.9),47,40,0,-3.6*u,0,ink(33,30));for(let i=0;i<3;i++){let v=s(.08+i*.1,.18+i*.1,t)*s(.73,.5,t);fill(ellipse(39+11*i,71,3.5),i===2?H:G,v);stroke(ellipse(39+11*i,71,3.5),W,1,v)}comet(50,50,41,W,1,.33,.96,-1.57,.94)
    ;break;
   }
     // St. Pauli · 港口开门
   case '270':{gate(50,59,9,12,G,.1);star(38,35,5,R,.36);star(62,35,5,R,.55);bells(50,47,17,R);break}
     // Sochaux · 银狮接球
   case '272':{
    let v=s(.12,.87,t),x=48-13*sin(Math.PI*v),y=key(0,31,.375,53,.46,46,.565,60,.86,31,1,31);show(opacity,()=>{fill(ellipse(x,y,4.25),G);stroke(ellipse(x,y,4.35),W,.8);around(x,y,v*8,1,1,()=>{stroke(arc(x,y,2.8,-2.7,-.96),'#97510a',1)})});burst(36,54,G,10,.34,.54);burst(35,60,W,11,.55,.76)
    ;break;
   }
     // Montpellier · 地中海潮汐
   case '274':{
    spin(50,50,23.8,.16,press);clip(ellipse(50,50,25),()=>{waves(47,55,54,'#38ccee',.12,.79,2.1,2)});drops(70,43,A,.31,20,11,8,.3);comet(50,50,28,'#ff9936',1,.08,.73,1.56,.63)
    ;break;
   }
     // Lincoln City · 小鬼踩鼓点
   case '314':{
    let u=key(0,0,.14,-1.3,.4,8,.66,0,.78,2,.9,0,1,0)*P;layers(2,()=>[55,82,-.009*u,0,-u]);stamp(55,87,33,G,.57);burst(55,85,G,13,.62,.88,4.71,6,3.14)
    ;break;
   }
     // Swansea City · 天鹅掠湖
   case '318':{
    layers(5,i=>{const u=rise(.41+i*.046,.31)*P;return [65,54,i===1?-.04*press:(.068+.009*i)*u,2.26*press,-2.5*press]});wakes(44,71,25,4,A,.12);drops(20,60,A,.22,7,13,6,-.2)
    ;break;
   }
     // Bristol City · 知更鸟报晓
   case '333':{
    let v=beat;let mask='M31.5 67L35 61L42.7 50L43.5 45L46.5 34L50 30L61 30L68 36L66 46L65 56L59 60L47 64L45 66H39L36 68Z';mount(mask,44,65,0,0,-.102*v,W);note(63,37,.12,1,G);note(66,46,.38,1,R);sound(64,36,-.32,10,G,.29,2)
    ;break;
   }
     // Queens Park Rangers · 穿针引线
   case '334':{trail('M19 62 C17 18 58 21 54 50 C51 79 17 77 27 43 Q36 24 59 33 C79 46 64 63 45 55 Q53 66 79 68',A,3,.06,.91,.26);star(74,68,7,W,.78);break}
     // Stoke City · 窑火出炉
   case '336':{raise(68,60,15,25,R);torch(68,64,15);trail('M68 60 C56 53 79 49 69 41 Q59 34 67 30',W,2.8,.31,.95,.31);break}
     // Cardiff City · 蓝鸟越界
   case '347':{
    goal(74,59,26,59,11,'#3285c9',.14,.72,4.6);breeze(57,56,34,-1,A);ring(26,59,11,A,.53,.92)
    ;break;
   }
     // Wrexham · 双龙争珠
   case '352':{disc(50,52,8.4,-1,s(.27,.81,t));torch(34,50,15,'#ff7620',1.69);torch(66,50,15,'#ff7620',-1.69);star(50,52,8,G,.49);break}
     // Bolton Wanderers · 缎带接力
   case '358':{
    guide('M27 42C13 59 52 48 51 61C47 73 57 75 67 77C80 82 67 90 76 94','#fa5066',.04,.84,2.7,.23);guide('M28 43Q17 46 30 53L26 58L52 51C57 61 19 79 58 68L66 77L74 84L71 91L80 96','#90c5ff',.13,.93,2.1,.22);burst(76,93,W,12,.74,.99,-1.5,6,2.7)
    ;break;
   }
     // Blackburn Rovers · 玫瑰晨露
   case '365':{
    const v=s(.05,.83,t),x=key(0,42,.3,53,.5,42,.65,50,.9,49,1,49),y=key(0,24,.3,39,.52,57,.64,62,.81,82,1,82);show(swell(.02,.39,.88),()=>{fill(ellipse(x,y,4.5),A,.88);stroke(ellipse(x,y,4.5),W,.85);fill(ellipse(x-1.35,y-1.47,1.1),W)});rune('M31 28Q36 19 43 26Q51 21 55 29',G,.05,.49,1.35);drops(49,82,A,.65,10,17,7)
    ;break;
   }
     // Middlesbrough · 红狮落印
   case '369':{
    const u=key(0,0,.23,-.24,.49,1,.78,0,1,0)*P;mount('M26 24L37 23L42 31L40 38L27 35Z',39,32,0,0,-.45*u,W);print(32,46,10,G,.29);for(let j=0;j<3;j++)trail('M'+(30+j*3)+' 33l-3 10','#ecad44',1.25,.26+j*.04,.64+j*.04,.42)
    ;break;
   }
     // West Ham United · 双锤锻金
   case '371':{const col=ink(32,58),yellow=ink(50,55);show(opacity,()=>{fill('M22 28H78V53L71 68L74 74L69 79L55 65H45L31 79L26 74L29 68L22 53Z',col);for(const side of [-1,1]){let u=50+side*20;let a=key(0,.785,.21,.93,.48,.245,.59,.53,.72,.42,.92,.785,1,.785);around(u,76,-side*a,1,1-.167*swell(.22,.485,.86),()=>{c.translate(u,76);fill('M-1.95 0H1.95V-53H-1.95Z',yellow);c.scale(-side,1);fill('M-8 -50V-56H4L10 -51L10 -50H-8Z',yellow);stroke('M-6 -54H3','#fff5b9',.8)})}});burst(50,33,G,20,.43,.79);star(50,33,9,W,.5);break}
     // Charlton Athletic · 剑锋出鞘
   case '372':{
    let u=press;clip(ellipse(50,50,29.6),()=>{fill(rect(18,18,32.1,64),ink(33,50));fill(rect(50,18,32,64),ink(67,48));save(()=>{c.translate(0,-4.1*u);clip('M36 57L44 54L45 24L50 21L56 23L56 55L72 59L72 73L57 78L46 78L44 63L36 62Z',src)})});guide('M51 58L51 23',A,.08,.53,2.1,.48);star(50,22,6,W,.5,.21);for(let j of [-1,1]){let v=s(.49,.92,t);stroke(arc(50,50,30,1.57+(j<0?-v*2.83:0),1.57+(j>0?v*2.83:0)),W,2,sin(v*Math.PI))}
    ;break;
   }
     // Derby County · 羊角蓄势
   case '374':{
    guide('M25 44C18 26 39 19 43 33S27 46 28 36Q30 30 35 36',G,.05,.61,2.39,.45);sound(27,38,3.16,16,G,.34,2);burst(26,39,G,10,.42,.75,3.13,5,2)
    ;break;
   }
     // Southampton · 光环托球
   case '376':{
    let m=press;show(opacity,()=>{stroke(ellipse(50,13-6*m,14.5,5.6),G,1.95);let a=3.14+3.14*s(.08,.84,t);tinyBall(50+15*cos(a),13-6*m+5.6*sin(a),3.7,1+a*2)});waves(50,57,38,A,.44,.96);stamp(50,32,35,G,.61)
    ;break;
   }
     // Burnley · 城门迎客
   case '379':{
    jewel(50,40,26,3,G,1,.14);gate(50,51,9,11,G);let v=s(.34,.8,t);show(sin(Math.PI*v),()=>tinyBall(50,58+15*v,4.5,5*v));stamp(50,73,22,G,.59)
    ;break;
   }
     // Wolverhampton Wanderers · 狼群出没
   case '380':{blink(50,50,19,5,G);for(let i=0;i<3;i++)trail('M'+(29+i*12)+' 29l20 41',i===1?W:G,3,.28+i*.045,.76+i*.06,.63);break}
     // Norwich City · 金丝雀颠球
   case '381':{const green=ink(34,70),yellow=ink(46,80);show(opacity,()=>{fill(ellipse(50,73.3,13.45),green);let y=73.3-3.2*bounce;fill(ellipse(50,y,13.35),yellow);around(50,y,press*2.73,1,1,()=>{stroke(arc(50,y,10,3.27,4.3),green,1.1);stroke(arc(50,y,10,-1.2,-.51),green,1.1)});stroke('M46 55L50 '+(y-8)+'L54 '+(y-3)+'M50 '+(y-8)+'l-6 4M47 56L47 '+(y-8),green,1.57)});note(80,23,.24,1,G);break}
     // West Bromwich Albion · 画眉衔果
   case '383':{
    let v=key(0,0,.11,0,.46,1,.6,1.17,.74,1,.97,0,1,0),x=45-17*v-7*sin(Math.PI*v),y=58-17*v-9*sin(Math.PI*v);show(opacity,()=>{fill(ellipse(x,y,3.7),'#d52032');stroke(ellipse(x,y,3.7),W,.72);fill(ellipse(x-1,y-1,.8),W);petal(x,y-3,1.64,4.4,.85,H,opacity)});sound(27,40,3.6,11,G,.39,2)
    ;break;
   }
     // Portsmouth · 新月接星
   case '385':{
    let u=press;mount(ellipse(50,43,10.25),50,43,0,5.8*u,.785*u,ink(43,39));guide('M32 45 Q46 68 68 45',A,.16,.85,2.1,.32);star(50,49,6,W,.48)
    ;break;
   }
     // Millwall · 蓝狮飞扑
   case '391':{
    const g=bounce;mount(rect(-5,-4,110,86),45,55,6*g,-6*g,-.053*g);for(let j=0;j<3;j++)guide('M'+(86+4*j)+' 24q3 11 -9 22',A,.21+j*.044,.74+j*.044,1.85,.59);drops(20,77,W,.54,8,13,5,-.16)
    ;break;
   }
     // Birmingham City · 两球相传
   case '392':{
    guide('M56 19 Q87 38 41 43L32 47Q62 50 61 67Q63 77 42 81',A,.05,.91,3.1,.27);comet(50,72,16,G,1,.4,.94,-1.57,.73)
    ;break;
   }
     // Preston North End · 十字旗迎风
   case '394':{
    guide('M29 56L69 23',G,.06,.56,2.2,.38);rune('M56 23L69 36',W,.21,.76,1.7);for(let j=0;j<2;j++){let v=s(.22+j*.13,.85+j*.11,t);gull(62+v*25-9*j,34-v*19+4*j,7,5*cos(4*Math.PI*v),-.33,sin(Math.PI*v),W)}
    ;break;
   }
     // Watford · 鹿角鸣金
   case '395':{
    for(let j of [-1,1]){let u=50+j*13;guide('M50 59L'+u+' 50l'+(-j*2)+' -20',G,.08,.57,2.34,.53);guide('M'+u+' 50q'+(14*j)+' 2 '+(12*j)+' -13',G,.24,.65,1.9,.65);burst(u-j*2,30,G,12,.38,.72);burst(u+j*12,37,G,11,.48,.83)}
    ;break;
   }
     // Sheffield United · 双刀护花
   case '398':{
    for(let j of [-1,1])guide('M'+(50+22*j)+' 70Q'+(50-9*j)+' 55 '+(50-20*j)+' 35',G,.05,.69,2.44,.43);bloom(50,29,13,5,W);jewel(50,28,12,3,G,1,.31)
    ;break;
   }
     // Hannover 96 · 九六翻面
   case '2428':{const v=rise(.49,.42);for(let j of [-1,1]){const x=50+j*15,y=50+j*8.8;let h=Math.PI*press;show(v,()=>{fill(ellipse(x,y,14.4),'#000000');fill(ellipse(x+2.4*sin(h)*j,y+2.4*cos(h)*j,5.9),W);stroke(arc(x,y,12,h*j,h*j+2.24),H,1.9*F)})}trail('M28 76L70 22',H,3,.12,.84,.38);break}
     // Arminia Bielefeld · 蓝旗绕场
   case '2506':{
    mount(ellipse(50,50,27.4),32,71,0,0,.124*press,W);for(let j of [-1,1])guide('M50 85C'+(50+44*j)+' 78 '+(50+44*j)+' 19 50 12',A,.14,.92,2.25,.27)
    ;break;
   }
     // Modena · 金雀独唱
   case '2573':{
    mount('M19 3H54L81 60V65H23Z',37,62,0,0,.105*beat);note(23,24,.1,-1,G);note(25,33,.35,-1,A);sound(24,21,3.4,12,G,.15,2)
    ;break;
   }
     // Empoli · 字母穿梭
   case '2574':{trail('M71 24H40V68H67 M65 41C32 27 27 69 65 56',A,3.6,.03,.8,.29);trail('M47 28V86',W,2.7,.48,.94,.47);break}
     // Sampdoria · 水手吐圈
   case '2734':{
    torch(18,51,12,R,-.1,.04,.49);for(let i=0;i<3;i++)breath(18,48,10+i*6,-26-i*4,5.4+i*2.4,'#86d4fd',.055+i*.18);guide('M17 48C14 36 28 41 25 30T39 15',W,.12,.92,2.43,.33)
    ;break;
   }
     // Albacete · 蝠翼守城
   case '2737':{
    for(let j of [-1,1]){save(()=>{if(j>0){c.translate(100,0);c.scale(-1,1)}clip('M14 6H39V20H27L30 33H14Z',()=>c.clearRect(0,0,42,36));let lift=key(0,0,.21,1,.41,-.19,.62,.86,.89,0,1,0);fill('M39 22L36 19Q31 17 30 11Q25 16 25 21L28 21L28 28L39 22Z','#000000');around(37,18,lift*.35,1,1,()=>fill('M39 20Q32 17 30 11Q22 16 18 30Q24 31 30 37L28 21H39Z','#000000'))})}clip('M26 21H74L50 93Z',src);gate(50,28,8,10,G);jewel(50,33,19,2,G,0,.31)
    ;break;
   }
     // Palermo · 粉翼滑翔
   case '2923':{
    layers(4,i=>{let v=key(0,0,.21+i*.045,1,.42+i*.04,-.2,.58+i*.033,.74,1,0)*P;return [62-i*6,36+i*11,(.19-i*.019)*v,0,0]});breeze(24,56,30,-1,'#ffadca');star(68,33,5.5,'#ffbddc',.47)
    ;break;
   }
     // TSV Eintracht Braunschweig · 狮尾引火
   case '3067':{
    for(let j=0;j<3;j++){let x=62+j*2,y=42-j*5;guide('M'+(x-2)+' '+(y+7)+'q-1 -7 6 -10',G,.04+j*.1,.47+j*.1,2.86,.55);torch(x+3,y-1,(small?21:16)+j*2,R,.46,.19+j*.13,.65+j*.123)}drops(69,28,G,.48,12,9,5);burst(70,32,'#ed5221',14,.32,.73,-.86,7,2.4)
    ;break;
   }
     // SpVgg Greuther Fürth · 三叶摘星
   case '3070':{
    for(let j=0;j<3;j++){let x=[50,35,65][j],y=j?12:7,v=rise(.39+j*.088,.34)*P;guide('M'+x+' '+y+'L'+[43,30,51][j]+' '+[23,28,29][j],G,.09+j*.08,.5+j*.08,1.62,.32);star([43,30,51][j],[23,28,29][j],5.4,G,.5+j*.088,.162);star(x,y,6,W,.24+j*.079,.17)}
    ;break;
   }
     // Dijon FCO · 夜枭展翅
   case '3170':{
    for(let j of [-1,1]){for(let i=0;i<4;i++){let v=rise(.27+.08*i,.275),x=50+j*(10+i*3),y=44-i*2.15;petal(x,y,2.48,14+i*.57,j*(1.57-.6*v),i%2?W:G,v*.87)}let u=rise(.61,.22);fill(ellipse(50+3*j,48,2.12),G,u);fill(ellipse(50+3*j,48,1.04),B,u)}
    ;break;
   }
     // Clermont Foot · 骑士越岭
   case '3171':{
    let v=bounce;figure('rider','M30 52L41 52L44 42L46 35L49 42H63L66 56L75 64L73 67L66 64L60 67L52 67L44 67L35 72L30 72Z',52,59,3.7*v,-6*v,-.082*v,'knight',()=>{fill(rect(29,32,48,42),ink(36,46));fill(rect(29,30,48,9.45),ink(31,33))});trail('M28 57Q39 55 46 45',W,1.6,.1,.55,.54);drops(39,69,R,.53,10,14,7,-.3);stamp(58,66,23,G,.61)
    ;break;
   }
     // Stade de Reims · 王冠礼帽
   case '3243':{glide(rect(28,0,44,18),51,13,-3,-4,-.31,bounce);star(57,8,5,G,.41);break}
     // Catanzaro · 双头鹰接力
   case '3257':{sound(27,34,3.32,14,G,.09,2);star(48,25,7,G,.45);sound(73,34,-.19,14,R,.42,2);break}
     // Catania · 象鼻喷水
   case '3258':{
    drops(92,14,A,.11,12,9,8,-.3);guide('M94 14Q93 -2 71 6T38 17Q15 22 14 46Q25 51 44 50',A,.14,.81,2.15,.21);guide('M42 51Q46 66 28 63Q13 65 10 58',W,.42,.94,1.62,.45)
    ;break;
   }
     // Stade Laval · 橙黑换轨
   case '3266':{trail('M52 42 C21 31 23 54 41 56 S56 72 26 75',G,3,.02,.7,.33);trail('M53 41V74H73',W,3,.34,.91,.38);break}
     // AS Nancy Lorraine · 蓟絮乘风
   case '3267':{
    filaments(50,49,30,.11,1,W,5);for(let i=0;i<6;i++){let u=rise(.35+i*.04,.2);petal(50,57,2.1,13,-1+i*.4,G,u)}rune('M37 60Q50 49 63 60',W,.4,.86,2)
    ;break;
   }
     // MSV Duisburg · 斑马奔轮
   case '3308':{
    for(let i=0;i<3;i++)guide('M46 '+(42+i*4)+'Q21 '+(39+i*5)+' 18 '+(53+i*5),A,.055+i*.07,.53+i*.06,1.7,.54);comet(61,66,14.65,'#86ecff',1,.2,.94,3.7,1.1)
    ;break;
   }
     // Cesena · 海马潜游
   case '3337':{
    for(let j=0;j<4;j++){let u=s(.045+j*.108,.63+j*.102,t),o=sin(Math.PI*u),x=41-7*sin(Math.PI*u)+1.7*sin(10*u+j),y=43-u*25,r=(2.5+j*.58)*(.6+u*.55);show(o,()=>{fill(ellipse(x,y,r),'#2999d9',.6);stroke(ellipse(x,y,r),A,1.24*F);fill(ellipse(x-r*.25,y-r*.36,.83),W)})}guide('M52 73q-7 7 -10 0t6 -4','#2abbea',.1,.66,1.41,.47)
    ;break;
   }
     // Arezzo · 黑马踏月
   case '3345':{
    let u=press;figure('mare','M33 27H67V50L56 65L54 73H46L36 57Z',49,69,0,-1.7*u,.145*u,'black',W);for(let j of [-1,1])guide('M50 76Q'+(50+35*j)+' 63 '+(50+25*j)+' 29',G,.39,.85,2.22,.42);stamp(49,68,15,G,.6)
    ;break;
   }
     // Ascoli · 石桥落闸
   case '3346':{gate(38,53,12,13,G,.06);dart(38,63,68,73,G,.4,.87,12,3);break}
     // Granada · 字母滑道
   case '3747':{
    insetDisc(50,12,7.4,press*2.6);guide('M63 22L34 63Q35 75 50 82',G,.17,.89,2.98,.29);star(50,82,7,R,.81)
    ;break;
   }
     // Eibar · 棕球起跳
   case '3752':{
    mount('M34 0H66L66 27L61 29L55 30.5H44L35 28Z',50,15.5,0,-6.2*bounce,-2.9*bounce);stamp(50,29,27,G,.54)
    ;break;
   }
     // SV Wehen Wiesbaden · 三朵金百合
   case '3769':{
    for(let j of [0,-1,1]){let u=rise(.33+abs(j)*.19,.275);for(let i of [-1,0,1])petal(50+10*j,17,2.8,i?8:11,i*.88,G,u)}for(let j of [-1,1])guide('M'+(50+13*j)+' 17C'+(50+48*j)+' 33 '+(50+27*j)+' 69 50 74',G,.31,.93,1.76,.22)
    ;break;
   }
     // Sporting Gijón · 红白快门
   case '3788':{for(let i=0;i<5;i++)raise(38+i*6,37,5,25,i%2?R:W,.04+i*.09,i%2?1:-1);star(50,54,7,G,.62);break}
     // SV Darmstadt 98 · 百合喷泉
   case '3812':{
    for(let j of [-1,1]){let q='M50 54C'+(50+j*5)+' 20 '+(50+j*23)+' 29 '+(50+j*20)+' 55';guide(q,'#63deff',.06,.68,2.23,.73);wakes(50+j*20,56,11,2,A,.34)}drops(50,31,A,.19,13,13,7)
    ;break;
   }
     // Cádiz · 三角传切
   case '3842':{dart(23,27,50,86,G,.06,.39);dart(50,86,77,27,W,.36,.67);dart(77,27,23,27,A,.64,.95);burst(50,84,G,9,.32,.52);break}
     // FC Erzgebirge Aue · 矿灯探井
   case '3849':{trail('M43 33L60 33L55 65',G,3.7,.06,.71,.6);drops(52,64,G,.43,14,14,8);star(53,60,6,W,.61);break}
     // Padova · 白十字交接
   case '3952':{
    guide('M21 40H63',G,.07,.45,2.7,.45);guide('M39 11V74Q39 83 51 90','#92ddff',.25,.83,2.91,.36);burst(39,40,G,14,.26,.63);wakes(49,84,12,2,W,.52)
    ;break;
   }
     // Pisa · 斜塔量角
   case '3956':{
    const v=s(.075,.52,t),h=key(0,0,.25,-.23,.48,.31,.65,-.12,.8,.04,1,0);show(opacity,()=>{around(64,41,h,1,1,()=>{ray(64,41,64,41+35*v,G,1.14);fill('M64 '+(41+35*v)+'l4 5l-4 6l-4 -6Z',G);fill(ellipse(64,41,2.15),W)})});rune('M57 77H75',W,.42,.91,1.6)
    ;break;
   }
     // Juve Stabia · 黄蜂绕球
   case '3975':{
    let v=s(.1,.88,t);guide('M28 68C18 45 42 47 57 55S85 50 78 32',B,.11,.86,1.9,.24);show(sin(Math.PI*v),()=>{let x=47+35*v,y=54-29*v*v;around(x,y,-.36,1,1,()=>{for(let j of [-1,1]){let a=.9*j*cos(33*v);around(x,y,a,1,1,()=>{fill(ellipse(x-1,y-5*j,4.2,2.4),W);stroke(ellipse(x-1,y-5*j,4.2,2.4),B,.72)})}fill(ellipse(x,y,5.3,3.32),G);stroke(ellipse(x,y,5.3,3.32),B,1.25);ray(x-1,y-2.4,x-1,y+2.4,B,1.28);fill(ellipse(x+4,y,1.8),B)})})
    ;break;
   }
     // Carrarese · 大理石花轮
   case '3988':{spin(50,46,21.45,.165,press);burst(50,46,G,28,.36,.87,0,10);comet(50,46,25,G,1,.15,.86);break}
     // Mantova · 双色日食
   case '3991':{
    insetDisc(50,59.55,17.85,Math.PI*press);comet(50,59.5,20.1,G,-1)
    ;break;
   }
     // Cremonese · 唱片落针
   case '4050':{c.clearRect(-50,-50,200,200);around(50,50,.128*twist(1.5),1,1,src);bells(51,34,14,G);note(58,36,.19,1,G);break}
     // US Avellino · 背靠背狼嚎
   case '4055':{sound(25,48,3.15,14,H,.1,3);sound(75,48,0,14,I,.32,3);blink(50,40,17,3.4,G);break}
     // Benevento · 女巫飞越
   case '4059':{
    let v=press;const red=ink(36,35),yellow=ink(44,34);figure('witch','M29 61L37 60L36 50L46 45V34H61L65 52L71 52L71 56L61 60L58 72H36L29 68Z',50,55,4.7*v,-6.3*v,-.08*v,'witch',()=>{fill(rect(25,31,50,46),red);for(let x of [25.6,39.6,53.5,67.5])fill(rect(x,32,7,44),yellow)});for(let j=0;j<3;j++)star(35+5*press-6*j,62-9*press+j*5,5.25,G,.25+.144*j,.21)
    ;break;
   }
     // Castellón · 黑鹰发球
   case '4438':{
    let q=s(.12,.61,t);spin(50,77,5.95,-.46,rise(.675,.25));show(swell(.05,.35,.69),()=>tinyBall(50,29+42*q*q,4.7,4*q));trail('M50 29V71',W,1.65,.19,.68,.4);burst(50,72,G,13,.51,.86)
    ;break;
   }
     // Karlsruher SC · 蓝幕开合
   case '4471':{for(let i of [-1,1]){let x=50+i*(5+26*press);ray(x,28,x,72,A,3,opacity)}star(50,48,8,W,.77);break}
     // Mirandés · 雄鹰护城
   case '4515':{
    for(let j of [-1,1]){for(let n=0;n<4;n++){let u=rise(.28+.066*n,.22);petal(50+j*(6+n*2.3),34+1.45*n,1.95,12-n*.62,j*(1.27+.21*n),G,u)}raise(50+j*9,44,5,6,A,.24)}gate(50,51,6,8,G)
    ;break;
   }
     // Real Jaen CF · 悬冠小舞步
   case '5401':{glide(rect(22,0,56,30),50,30,2,0,.23,twist(1.25));trail('M27 18 Q49 2 71 18',G,2.9,.1,.92,.34);break}
     // Ceuta · 棋盘闪击
   case '5404':{
    insetDisc(50,75,9.12,twist(1)*2.45);for(let i=0;i<3;i++)raise(40+i*10,36+i*5,8,11,i%2?A:G,.04+i*.15)
    ;break;
   }
     // Huesca · 斜坡运球
   case '5413':{const v=press;carry(49.8,76.6,11.45,12*v,-15*v,2.7*v,()=>{fill(rect(35,62,30,29),ink(55,62));fill(rect(36.75,62,12.9,29),ink(42,63))});trail('M18 63L85 22',G,2.7,.15,.82,.32);break}
     // FC Cartagena · 灯塔照球
   case '5419':{
    insetDisc(49.9,72,7.62,press*2.54);show(opacity,()=>around(50,28,.65*twist(1),1,1,()=>clip('M37 75L50 29L63 75Z',()=>fill('M50 28L37 75Q50 81 63 75Z',G,.52))));star(50,28,6,G,.51)
    ;break;
   }
     // Sant Andreu · 钢刃交锋
   case '5424':{
    guide('M36 26L58 41',G,.07,.55,2.35,.52);guide('M62 26L41 41',G,.075,.55,2.35,.52);burst(50,31,G,19,.31,.78);star(50,31,6,W,.45,.19)
    ;break;
   }
     // Ponferradina · 两塔对传
   case '5463':{dart(37,47,59,47,G,.06,.51,15);star(60,47,6,W,.48);ring(50,78,12,G,.49,.95);break}
     // Portugalete · 海风引航
   case '5464':{
    for(let j=0;j<2;j++)guide('M14 '+(39+j*8)+'Q23 39 47 44T91 37',j?W:'#ffe455',.06+j*.12,.65+j*.16,2.2,.29);for(let i of [0,1]){let v=s(.23+.13*i,.83+.11*i,t);gull(64+31*v-7*i,39-19*v+7*i,7,4.3*cos(4*Math.PI*v),-.29,sin(Math.PI*v),I)}
    ;break;
   }
     // Hallescher FC · 双星交班
   case '6318':{
    insetDisc(50,46.4,12.9,press*2.12);dart(50,50,50,82,G,.21,.66);star(50,82,8,R,.68);ring(50,82,10,G,.61,.94)
    ;break;
   }
     // SC Verl 1924 · 黑带引雷
   case '6325':{bolt(23,55,76,31,A,.15,.79,2.2,7);star(50,45,8,W,.48);break}
     // 1. FC Heidenheim 1846 · 红球过线
   case '6418':{
    insetDisc(50,59.5,28.95,.235*twist(1.1));for(let j of [-1,1])guide('M50 89Q'+(50+39*j)+' 83 '+(50+27*j)+' 49',W,.15,.76,2.24,.56);stamp(50,88,27,R,.61)
    ;break;
   }
     // SV Waldhof Mannheim · 菱形多米诺
   case '6610':{for(let j=0;j<3;j++){let r=16+j*5;trail('M50 '+(48-r*1.45)+'l'+r+' '+r*1.45+'l-'+r+' '+r*1.45+'l-'+r+' -'+r*1.45+'Z',j%2?W:A,2,.04+j*.13,.65+j*.14,.43)};break}
     // SG Sonnenhof Großaspch · 树冠日轮
   case '6631':{moon(50,56,25,G);bloom(49,49,10,5,H);star(49,37,5,W,.52);break}
     // Almería · 旧球上弦
   case '6832':{
    insetDisc(50,69.5,8.9,3*impact);comet(50,69.5,10.2,G,1,.23,.8);comet(50,69.5,13.5,W,1,.36,.93,1.57)
    ;break;
   }
     // Sestao · 河湾夜班
   case '6856':{waves(35,28,45,A,.08,.96,1.35);jewel(52,14,31,3,G,0,.19);dart(19,22,54,26,W,.13,.8);break}
     // Grenoble · 山花初绽
   case '6994':{
    bloom(50,32,15,6,A);petals(50,34,14,W);guide('M30 28Q50 5 70 28',A,.07,.76,1.72,.33)
    ;break;
   }
     // VfL Osnabruck · 紫色折扇
   case '7013':{for(let i=0;i<3;i++){let x=13+i*26;raise(x+10,28,18,40,'#ce8dff',i*.14);trail('M'+x+' 74l21 -16v-36',W,2.1,.1+i*.13,.65+i*.12)};break}
     // Dynamo Dresden · 发电机
   case '7017':{bolt(10,44,37,65,G,.08,.61,1.75);bolt(89,44,63,65,G,.19,.76,1.75);ring(50,45,23,G,.29,.91);star(50,43,7,G,.49);break}
     // UD Logroñés · 城楼发球
   case '7206':{spin(42.3,28.3,9.1,.52,press);dart(50,64,42,29,G,.08,.49,4);burst(42,29,W,15,.38,.83);break}
     // Bahlinger SC 1929 · 红点和弦
   case '7277':{for(let i=0;i<3;i++){let x=24+i*23;ring(x,54,13,W,.04+i*.16,.47+i*.16);star(x,54,5,G,.24+i*.16)}ring(50,50,43,R,.57,.96);break}
     // Eldense · 红蓝弹珠
   case '7320':{const v=bounce;carry(50,77.5,10.05,7*twist(1)*v,-17*v,1.6*v,()=>{fill(rect(37,64,26,26),ink(48,55));for(let j of [40.8,52.85])fill(rect(j,64,6.15,26),ink(44,55))});raise(34,41,4,31,R,.08);raise(66,41,4,31,A,.35);break}
     // Rodez Aveyron · 狮吼回城
   case '7719':{
    sound(35,44,3.32,17,G,.06,3);guide('M32 40Q20 54 41 71',G,.18,.78,2.2,.28);jewel(51,71,16,3,W,0,.42);for(let j=0;j<3;j++)raise(43+7*j,63+2*j,4,10,'#ffb23c',.21+j*.07)
    ;break;
   }
     // Dunkerque · 海豚顶球
   case '7732':{
    insetDisc(50,66.8,13.82,-2.94*press);drops(39,64,A,.12,16,18,8,-.5);waves(50,76,38,A,.25,.92);drops(60,68,A,.39,11,12,6)
    ;break;
   }
     // Boulogne · 白羽交棒
   case '7869':{
    for(let j of [-1,1]){for(let i=0;i<3;i++)guide('M'+(50+j*9)+' '+(73-i*8)+'Q'+(50+j*27)+' '+(65-i*8)+' '+(50+j*31)+' '+(49-i*8),j>0?A:G,.04+i*.09,.62+i*.09,1.52,.48);let v=s(.3,.94,t);show(sin(Math.PI*v),()=>{feather(50+(30+4*sin(7*v))*j,41+36*v,5,15,W,j*.48,cos(8*v))})}
    ;break;
   }
     // Holstein Kiel · 白鹳归巢
   case '7884':{
    let v=s(.06,.78,t),u=sin(Math.PI*v);gull(21+29*v,61-23*u,13,9*cos(5*Math.PI*v),-.1,u,W);for(let j of [-1,1])guide('M50 61l'+j*17+' -7',A,.49,.89,1.95,.45);burst(50,61,R,11,.55,.86)
    ;break;
   }
     // Eintracht Trier · 城楼信号
   case '7891':{
    jewel(53,9,29,2,W,0,.17);for(let j of [-1,1]){gate(48+j*7,19,6,8,G);guide('M'+(50+j*42)+' 66Q'+(50+j*29)+' 82 50 82',G,.19,.78,2,.35)}burst(50,81,G,13,.57,.93)
    ;break;
   }
     // Córdoba · 狮王列阵
   case '8447':{jewel(50,35,19,3,G,0,.14);trail('M50 72L50 43',H,3,.27,.84,.48);ring(50,72,13,G,.1,.5);break}
     // Rayo Majadahonda · 闪电唤五星
   case '9028':{trail('M44 23L54 48L41 37L48 64L36 52L43 76',G,4,.02,.64,.5);jewel(50,81,27,5,W,1,.39);break}
     // Antequera CF · 书页翻球
   case '9449':{carry(32,23.8,8.9,12*press,4*press,1.8*press,()=>fill(rect(20,12,25,24),W));raise(34,45,17,23,H,.05);raise(65,45,17,23,G,.3);break}
     // Rot-Weiss Essen · 红白山径
   case '9705':{for(let j of [-1,1])trail('M'+(50+j*26)+' 69L50 45V18',G,3.1,.06,.7,.33);trail('M50 22Q75 25 59 43',W,3,.46,.9);break}
     // Fortuna Düsseldorf · 红白转轴
   case '9707':{comet(50,50,32,W,1,.03,.78,-2.2,.89);trail('M33 34H59Q66 34 58 45',G,3.4,.08,.47);star(62,63,7,G,.64);break}
     // Girona · 菱格转盘
   case '9812':{
    for(let i=0;i<4;i++){let h=i*Math.PI/2;let u=rise(.21+i*.16,.23);around(50,50,h,1,1,()=>{fill('M50 16L57 23L50 30L43 23Z',G,u);stroke('M50 17L56 23L50 29L44 23Z',W,1.6,u)})}guide('M50 16L84 50L50 84L16 50Z',G,.06,.93,1.89,.27)
    ;break;
   }
     // FC Carl Zeiss Jena · 镜片调焦
   case '9865':{for(let i=0;i<3;i++)trail('M18 '+(42+i*14)+'L50 44L80 '+(63-i*12),[A,G,R][i],2.6,.04+i*.08,.76+i*.08,.6);star(50,44,7,W,.46);break}
     // Preußen Münster · 鹰羽列阵
   case '9867':{
    for(let j of [-1,1]){for(let i=0;i<5;i++){const u=swell(.045+i*.054,.31+i*.064,.7+i*.056);let x=50+j*(13+i*2.2),y=20+i*6;petal(x,y,2.6,20-i*.7,j*(1.69-.48*u-.04*i),i%2?G:'#fff9dc',u)}guide('M'+(50+13*j)+' 46Q'+(50+36*j)+' 37 '+(50+34*j)+' 18',G,.33,.91,1.45,.36)}
    ;break;
   }
     // 1. FC Magdeburg · 马蹄回声
   case '10382':{trail('M18 27V55Q21 85 50 85Q80 83 81 53V25',A,4,.04,.92,.26);star(80,25,6,G,.79);break}
     // Cultural Leonesa · 狮爪拨珠
   case '10629':{
    const a=key(0,-1.56,.27,-2.55,.48,-3.11,.97,-7.85,1,-7.85),v=key(0,20,.24,9,.32,15,.48,9,.57,17,.68,18,1,20);show(opacity,()=>{let x=50+v*cos(a),y=59+v*sin(a);fill(ellipse(x,y,4.1),G);stroke(ellipse(x,y,4.1),'#942714',.8);fill(ellipse(x-1.2,y-1.6,.89),W)});burst(41,52,G,11,.24,.43);burst(41,59,G,12,.47,.7)
    ;break;
   }
     // Pau · 山口日出
   case '10678':{
    insetDisc(50,70.65,13.42,-1.55*press);for(let i=0;i<9;i++){let h=Math.PI*(1+i/8),v=rise(.31+i*.04,.235),u=15.75;ray(50+u*cos(h),70.7+u*sin(h),50+(u+v*11)*cos(h),70.7+(u+v*11)*sin(h),i%2?W:G,1.76,v)}guide('M26 63Q39 54 50 61T74 61',W,.18,.84,1.83,.27)
    ;break;
   }
     // Virtus Entella · 小鬼挑球
   case '11137':{carry(65.3,77.45,5.5,6*bounce,-20*bounce,3*bounce,()=>fill(rect(58,69,16,16),ink(71,63)));trail('M63 76Q77 69 71 57',W,2.4,.04,.51,.35);star(71,56,7,G,.46,.19);stamp(65,83,20,G,.59);break}
     // Sudtirol · 雪坡回旋
   case '11139':{
    insetDisc(50,50.3,13.35,4.1*press);drops(57,59,W,.34,13,23,9);guide('M71 23L27 67',A,.04,.66,1.96,.33)
    ;break;
   }
     // CD Sabadell · 石榴开籽
   case '11487':{
    for(let j of [-1,0,1])rune('M50 42l'+(j*5)+' -7',G,.11+.05*j,.45+.05*j,1.5);for(let j=-3;j<=3;j++){let v=s(.19+.04*abs(j),.81+.04*abs(j),t),x=50+j*v*6.6,y=47+13*v-(25-abs(j)*3)*v*(1-v)*4;show(sin(Math.PI*v),()=>{fill(ellipse(x,y,2,2.75),'#e22435');stroke(ellipse(x,y,2,2.75),W,.66);fill(ellipse(x-.55,y-.84,.61),W)})}
    ;break;
   }
     // Red Star FC 93 · 红星绽放
   case '11884':{spin(50,50,38.35,.2,s(.07,.83,t));for(let i=0;i<5;i++){let h=TAU*i/5-1.57;star(50+35*cos(h),50+35*sin(h),5,R,.72,.22)};break}
     // Amorebieta · 菱镜折射
   case '12587':{trail('M50 84L50 18',W,3,.05,.59,.35);for(let j of [-1,1])dart(50,18,50+28*j,51,j===1?A:R,.42,.89,6);break}
     // Burgos · 横杠蹦极
   case '12597':{carry(50,74.7,5.83,0,-24*bounce,2.4*bounce,()=>{fill(rect(42,66,16,18),W);fill(rect(42,66,8.3,18),ink(45,64))});bells(50,45,16,G);star(50,49,7,W,.46);;break}
     // Würzburger Kickers · 白线回旋
   case '17491':{
    insetDisc(50,72.3,18.85,-2.47*press);for(let j of [-1,1])guide('M'+(50+j*16)+' 50Q'+(50+j*25)+' 66 '+(50+j*18)+' 77',G,.13+(j+1)*.067,.76,1.96,.49)
    ;break;
   }
     // Viktoria Köln · 胜利合拢
   case '17492':{for(let j of [-1,1])trail('M'+(50+j*26)+' 17L50 80',R,4,.1,.61,.52);burst(50,79,G,19,.43,.88,-1.4,9,2.8);break}
     // Leganés · 月桂织冠
   case '17534':{
    for(let j of [-1,1]){let q='M50 79Q'+(50+j*30)+' 67 '+(50+j*27)+' 30Q'+(50+j*12)+' 23 50 29';guide(q,G,.07,.84,1.85,.23);for(let n=0;n<6;n++)petal(50+j*(10+n*3.45),73-n*7.7,3,11,-j*.54,'#55cd6b',rise(.23+.073*n,.2))}star(50,29,6,G,.79,.14)
    ;break;
   }
     // Zamora CF · 烽火传令
   case '17565':{
    for(let j=0;j<4;j++)guide('M29 '+(30+j*4)+'l18 2','#ffbd4c',.02+j*.05,.37+j*.05,1.45,.43);gate(60,49,9,9,G);let v=s(.42,.91,t);show(sin(Math.PI*v),()=>tinyBall(60-v*4+3*sin(5*v),53+23*v,4,TAU*v));wakes(58,74,9,2,A,.32)
    ;break;
   }
     // Gimnástica Torrelavega · 缎带盘球
   case '17570':{
    guide('M40 48Q38 58 55 56Q72 52 71 64Q60 61 53 74L50 87',A,.06,.86,2.99,.25);for(let j of [-1,1])guide('M50 79l'+(j*7)+' 9',W,.59,.94,1.65,.6);comet(47,50,8.8,G,1,.04,.58)
    ;break;
   }
     // Annecy · 高山回环
   case '18066':{for(let j of [-1,1])trail('M50 20l'+26*j+' 16v31l'+(-26*j)+' 14',j===1?A:W,3,.09,.81,.29);burst(50,79,G,13,.66,.96);break}
     // Saarbrücken · 蓝狮拨弦
   case '18741':{
    for(let j=0;j<5;j++){let x=76-j*13,v=rise(.23+j*.113,.22);show(v,()=>{fill(rect(x-2.7,60,5.4,15*v),G,.77);fill(ellipse(x,60+15*v,2.7),W)});if(j%2===0)note(x,62,.09+j*.101,-1,G)}rune('M68 41l-7 10',W,.08,.42,2)
    ;break;
   }
     // Lüneburger SK Hansa · 爱心狮舞
   case '18747':{
    for(let j=-3;j<=3;j++){let v=rise(.47+.035*j,.37);if(v>.01)save(()=>{c.translate(50+j*(5+v*2.6),66-(20+10*cos(j*.96))*v);c.rotate(.13*j*v);c.globalAlpha*=v;fill('M0 4C-8 -1 -4 -6 0 -3C4 -6 8 -1 0 4','#e1263d');stroke('M0 4C-8 -1 -4 -6 0 -3C4 -6 8 -1 0 4',W,.58)})}
    ;break;
   }
     // SSV Jeddeloh II · 椭圆接力
   case '19233':{for(let j of [-1,1]){let h=TAU*s(.06,.91,t)+j*1.57;flash(50+43*cos(h),50+20*sin(h),7,j>0?A:G,opacity,h)};break}
     // FC Andorra · 山巅折光
   case '20179':{for(let i=0;i<3;i++)trail('M30 '+(68-8*i)+'l20 -31l20 31',[R,G,A][i],3,.04+.13*i,.64+.14*i,.39);comet(50,50,41,G,1,.27,.92);break}
     // VSG Altglienicke · 同心落印
   case '20735':{for(let j of [-1,1])trail('M'+(50+j*14)+' 38L50 67',A,3,.08,.56,.51);ring(50,60,23,G,.33,.91);break}
     // Coria · 越塔入网
   case '20821':{
    let v=rise(.54,.455);carry(27.6,40.3,8.45,45*v,2*v-80*v*(1-v),4*v,()=>fill(rect(17,30,22,22),ink(26,49.8)));trail('M28 40Q49 2 73 42',W,2,.07,.59,.26);burst(73,42,W,12,.43,.79)
    ;break;
   }
     // Real Sociedad II · 翻旗绕球
   case '20983':{
    for(let j=0;j<2;j++)guide('M28 '+(71+j*6)+'C44 '+(74+j*6)+' 59 '+(48+j*6)+' 84 '+(66+j*6),j?G:A,.07+.16*j,.76+.13*j,2.6,.35);drops(82,62,A,.45,12,11,7);jewel(51,18,23,3,G,1,.19)
    ;break;
   }
     // CE Europa · 字母回传
   case '21290':{
    insetDisc(31.4,74.7,11.8,press*3.5);guide('M32 65Q26 49 47 52T80 49Q56 65 42 71',A,.09,.9,2.34,.28)
    ;break;
   }
     // Schott · 越线庆祝
   case '21508':{
    for(let j of [-1,1]){let x=j<0?44:80,y=j<0?12:18;let col=j<0?W:G;guide('M'+x+' '+y+'q'+(9*j)+' -21 '+(17*j)+' -2t'+(2*j)+' 10',col,.07,.56,1.8,.39);drops(x,y,col,.14,19,15,8,j*.22);confetti(x+4*j,y-9,14,32,col,.35,8)}
    ;break;
   }
     // Atlético Paso · 林间长传
   case '21717':{
    insetDisc(50,53.5,7.45,press*2.96);goal(32,50,66,51,11,G,.13,.76,3.6)
    ;break;
   }
     // Westfalia Rhynern · 斜面反弹
   case '21957':{
    insetDisc(50,49.3,14.83,.65*press);guide('M27 18L58 49L85 28',W,.09,.79,2.25,.44);ring(58,49,12,A,.38,.79)
    ;break;
   }
     // Arosa · 倒锥托球
   case '22080':{let r=ink(39,36);carry(49.85,58.1,12.96,0,13*bounce,.95*bounce,()=>{fill(rect(34,41,32,34),W);fill(rect(34,41,15.9,17.1),r);fill(rect(49.9,58,16.2,17),r)});stamp(50,83,16,W,.38);break}
     // 1. FC Phönix Lübeck · 凤凰托球
   case '22272':{
    insetDisc(50,11.5,10.6,2.3*press);for(let j of [-1,1])guide('M50 56Q'+(50+j*18)+' 54 '+(50+j*24)+' 30',A,.07,.71,2.81,.46);star(50,15,6,G,.66)
    ;break;
   }
     // CD Extremadura · 钟楼报时
   case '22430':{
    for(let j of [-1,1])insetDisc(50+j*34.35,50.2,6.2,j*2.46*press);bells(50,49,26,G);star(43,36,6,W,.3)
    ;break;
   }
     // Real Ávila · 古城加冕
   case '22439':{jewel(50,48,19,3,G,0,.06);dart(50,46,50,18,G,.35,.79);star(50,14,7,G,.72);break}
     // Hemelingen · 六角折返
   case '131218':{trail('M50 6L90 27V72L50 94L10 72V27Z',A,3,.02,.89,.23);star(50,57,8,G,.76);break}
     // VFB Krieschow · 斜角翻页
   case '131786':{
    let m=rise(.48,.427),x=20+48*s(.07,.88,t),y=77-47*s(.07,.88,t);show(m,()=>{fill('M'+(x-10)+' '+(y+10)+'l20 -20l2 19Z','#acbafb');stroke('M'+(x-10)+' '+(y+10)+'l20 -20',W,1.94);fill('M'+(x-10)+' '+(y+10)+'l22 -1l-7 4Z','#282454',.6)});guide('M23 75L76 24',A,.06,.88,2.24,.25);rune('M57 65H77',G,.41,.94,1.85)
    ;break;
   }
     // SC St. Tönis · 迷你城墙
   case '131787':{for(let j of [-1,1])trail('M50 37H'+(50+12*j)+'V57L50 64',G,1.45,.04,.76,.36);star(47,47,2.65,W,.38);star(54,51,2.75,A,.64);break}
     // RC Celta Fortuna · 十字剑出鞘
   case '131858':{
    guide('M50 57L50 96',W,.06,.55,1.97,.49);burst(50,95,R,16,.36,.76,-1.57,8,2.61);for(let i of [-1,1])guide('M50 94l'+(i*4)+' -28',G,.5,.9,1.44,.4)
    ;break;
   }
    }
   }
   save(()=>{c.scale(3,3);src();run()})
  }

  switch(k){
   // AFC Bournemouth · 甩头攻门
   case '349':{
    const v=power*key(0,0,.15,-.08,.48,1,.55,.99,.88,-.03,1,0),q=ellipse(167.8,96.2,46.5,48);
    base();fill(ellipse(167.8,96.2,47.5,49),sample(90,90));fill('M121 132L137 125L171 150H121Z',white);
    clip(q,()=>{
     fill('M185.7 40H202V147H185.7Z',sample(192,52));
     fill('M122 147L136 125L171 147Z',white);
    });
    fill('M186 50H201V153H186Z',sample(192,52));
    eeShift(q,168,96,1.01*v,21*v,-17*v,1+.015*v);
    eeBurst(153,137,24,swell(.13,.23,.39),gold,7);
    eeSettle();
    break;
   }
   function eeSettle(){
    // Endpoint blending is applied to the complete layer below.
   }
   function eeShift(q,x,y,r,dx=0,dy=0,sx=1,sy=sx){
    save(()=>{c.translate(dx,dy);shifted(q,x,y,r,sx,sy)});
   }
   function eePulse(peak=.46){return power*key(0,0,.16,-.14,peak,1,peak+.09,.97,.92,-.02,1,0)}
   function eeBurst(x,y,r,amount,color,dirs=7,rot=0){
    if(amount<=0)return;
    for(let j=0;j<dirs;j++){
     const a=TAU*j/dirs+rot,l=r*(.4+.6*amount),n=l*(j%2?.63:.47);
     stroke('M'+(x+n*cos(a))+' '+(y+n*sin(a))+' L'+(x+l*cos(a))+' '+(y+l*sin(a)),color,small?5:3,amount);
    }
   }
   function eeSpin(x,y,r,angle,amt=0){
    const q=ellipse(x,y,r);base();eeShift(q,x,y,angle,0,0,1+.02*opacity+amt);
   }
   // Arsenal · 重炮出膛
   case '359':{
    const kick=power*key(0,0,.23,-.16,.35,1,.61,.18,.81,0,1,0),lift=power*key(0,0,.18,.5,.35,1,.85,0,1,0);
    base();
    const brass=sample(94,141),navy=sample(50,123);
    clip('M61 114H236L266 124V155L216 163L200 170L188 215H111L81 212L54 213L53 201L83 181L96 169L61 163Z',()=>{
     fill('M35 105H150V221H35Z',sample(123,115));fill('M150 105H275V221H150Z',sample(164,117));
     fill('M244 110Q245 136 238 167H266L272 112Z',navy);
     stroke('M246 109Q247 138 240 166',white,4.75);
     fill('M264 115Q263 140 256 167H266L271 115Z',brass);
     fill('M44 175L69 188L82 219H57Z',navy);
     stroke('M66 184Q72 201 80 216',white,4.8);
     fill('M44 188L61 218H69L48 184Z',brass);
    });
    const wheel=ellipse(150,167.4,47.1);
    save(()=>{
     c.translate(-11*kick,0);
     around(150,167,-.062*lift,1,1,()=>{
      const barrel='M267 128H84Q76 128 73 137H70Q63 137 66 149H73Q76 158 84 158H111L182 166L213 158Q220 157 220 152L267 149Z',
       stock='M107 168Q86 194 57 204L61 212Q88 206 116 193Z';
      stroke(stock,white,2.5);fill(stock,brass);
      stroke(barrel,white,3.5);fill(barrel,brass);
      fill('M240 128H267V149L240 151Z',brass);
      eeShift(wheel,150,167.4,-.26*kick,0,0,1+.012*kick);
     });
    });
    const v=swell(.2,.34,.52),u=s(.27,.87,t);
    save(()=>{c.translate(265-11*kick,139-7*lift);c.scale(v,v);
     fill('M0 -8L17 -26L16 -12L41 -12L24 -5L55 0L26 5L41 16L17 12L20 26L0 8Z','#ff9129');
     fill('M0 -7L25 -12L17 -5L40 0L18 5L27 12L0 7Z','#ffe776');flash(9,0,17,gold,1);
    });
    for(let j=0;j<3;j++)fill(ellipse(260+u*(19+9*j),130-u*(16+12*j)+j*9,4+10*u),white,sin(u*Math.PI)*.65);
    eeSettle();
    break;
   }
   // Aston Villa · 狮爪摘星
   case '362':{
    const p=eePulse(),claw='M72 66H103L130 88V111L101 108L69 105Z';
    base();fill(claw,sample(69,117));eeShift(claw,127,103,.34*p,2*p,-4*p);
    flash(92,47,23,'#ffffaa',swell(.25,.43,.63));eeBurst(92,47,30,swell(.39,.53,.75),white,5,-1.57);
    break;
   }
   // Brentford · 蜂翼急振
   case '337':{
    const v=power*key(0,0,.18,1,.34,-.55,.52,.96,.67,-.28,.8,.57,1,0);
    base();
    for(const sign of [1,-1]) save(()=>{
     if(sign<0){c.translate(300,0);c.scale(-1,1)}
     const q='M55 107L74 102L127 123L128 145L103 155H89L70 135L61 135Z';
     clip(q,()=>{
      fill('M52 95H78L63 136H52Z','#e90606');fill(ellipse(150,150,89),white);stroke(ellipse(150,150,84),sample(150,131),3.5);
     });
     around(129,131,.40*v,1,1,()=>{
      const wing='M60 109L74 105L127 124V143L103 153H90L72 135H65Z';
      fill(wing,sample(150,133));stroke(wing,white,3);
      stroke('M74 105L84 120L63 131 M84 120L127 128M65 134H127M83 134L102 142L91 153M102 142L127 137',white,2.75);
     });
    });
    eeSettle();
    ;break;
   }
   // Brighton & Hove Albion · 海鸥乘风
   case '331':{
    const p=power*key(0,0,.25,1,.5,-.39,.72,.55,1,0);
    base();
    clip('M22 122L132 109H197L278 125V140L188 150L136 143L86 151L22 152Z',()=>{
     fill('M18 100H55V154H18Z M245 100H280V154H245Z',white);fill(ellipse(150,150,97.5),sample(130,100));
    });
    const lw='M169 139Q207 '+(115-18*p)+' 227 '+(121-19*p)+' Q270 '+(129-21*p)+' 274 '+(137-26*p)+' Q263 '+(136-25*p)+' 232 '+(129-20*p)+' Q215 '+(128-15*p)+' 191 150Z';
    const fw='M184 149 Q147 123 137 '+(121-7*p)+' C115 '+(119-9*p)+' 72 '+(141-25*p)+' 25 '+(143-30*p)+' Q28 '+(156-30*p)+' 102 '+(144-13*p)+' Q124 '+(142-9*p)+' 137 155Z';
    for(const w of [lw,fw]){stroke(w,sample(130,100),2);fill(w,white)}
    fill('M125 141Q137 150 139 151L168 139L190 149L188 154L142 159Z',white);
    eeSettle();
    break;
   }
   // Chelsea · 狮王传球
   case '363':{
    const p=eePulse();base();const h=swell(.04,.29,.62),n=swell(.34,.62,.96);ecTurn(37,120,12,-1.7*h);ecTurn(263,120,12,1.7*n);glint('M110 208V92',116,1.28*s(.12,.58,t),small?13:7,'#88d0ff');ecSpray(110,91,24,gold,.49);;if(small){ecSpray(37,120,28,white,.29,6);ecSpray(263,120,28,white,.62,6)}
    ;break;
   }
   // Coventry City · 象足转球
   case '388':{
    const v=eePulse(.53),p=power*swell(.07,.29,.59);
    base();
    clip('M112 195Q111 176 127 165L145 165L156 163Q175 161 184 166Q196 177 196 196A42 42 0 0 1 112 195Z',()=>{
     around(154,196,.89*v,1,1,()=>{
      fill(ellipse(154,196,52),white);
      const cyan=sample(154,195),ink='#050505';
      const pent=(x,y,r,rot)=>{
       const q=new Path2D();
       for(let j=0;j<5;j++)q.lineTo(x+r*cos(rot+j*TAU/5),y+r*sin(rot+j*TAU/5));
       q.closePath();fill(q,cyan);stroke(q,ink,2);
      };
      for(let j=0;j<5;j++){
       const theta=-1.57+j*TAU/5;
       stroke('M154 196L'+(154+42*cos(theta))+' '+(196+42*sin(theta)),ink,2);
       pent(154+42*cos(theta+.628),196+42*sin(theta+.628),17,theta+.628+Math.PI);
      }
      pent(154,196,16,-1.57);
     });
    });
    eeBurst(115,146,13,swell(.16,.32,.49),gold,6);
    eeSettle();
    ;break;
   }
   // Crystal Palace · 鹰爪开球
   case '384':{
    const p=eePulse();base();ecTurn(150,226,17.4,TAU*s(.15,.92,t));eeV2Flight(64,48,-1,ice,.07);eeV2Flight(221,52,1,ice,.12);
    ;break;
   }
   // Everton · 塔楼巡夜
   case '368':{
    const v=eePulse(),q='M122 100L150 32L181 98Z';
    base();fill(q,sample(152,123));eeShift(q,150,93,0,0,-7*v);
    const q2='M150 105 L'+(150+120*cos(-2.8+2.4*t))+' '+(104+90*sin(-2.8+2.4*t))+' L'+(150+133*cos(-2.56+2.4*t))+' '+(104+94*sin(-2.56+2.4*t))+'Z';
    clip(ellipse(150,109,109),()=>fill(q2,'#fff0a8',.54*opacity));
    flash(150,105,20,gold,swell(.08,.45,.9));
    break;
   }
   // Fulham · 双箭接力
   case '370':{
    const p=power*key(0,0,.19,-.16,.46,1,.74,.04,.84,.12,1,0);
    base();
    const q='M96 41H205V238H97Z';fill(q,white);
    eeShift(q,151,140,0,0,-9*p,1,1);
    for(const i of [0,1]){
     const z=s(.04+i*.17,.56+i*.18,t);
     lights('M113 '+(149-46*i-9*p)+'l48 -46 32 31',118,.45,0,z*1.45,small?9:6,'#ffefb3',sin(Math.PI*z));
    }
    ;break;
   }
   // Hull City · 猛虎开啸
   case '306':{
    const j=eePulse(.42),jaw='M89 148Q116 164 147 141L144 171L132 203L96 197Z';
    const pivot=149;
    base();fill(jaw,sample(77,202));
    fill('M94 143Q121 157 146 130L143 168Q110 '+(175+16*j)+' '+(93+8*j)+' '+(144+17*j)+'Z','#100f0c');
    eeShift(jaw,pivot,145,-.32*j,0,2*j);
    clip('M80 135L121 138V146H80Z',base);
    for(let n=0;n<2;n++){
     const u=s(.23+.13*n,.72+.15*n,t),r=19+49*u,p=new Path2D();
     p.arc(95,155,r,2.69,3.63);stroke(p,'#fff6bb',small?6:4,sin(u*Math.PI));
    }
    eeSettle();
    break;
   }
   // Ipswich Town · 马蹄拨球
   case '373':{
    const p=eePulse();base();clip('M85 166L100 157H119V184H85Z',()=>ecTurn(102.5,169.8,12.2,1.8*p));eeV2Wake(152,198,137,'#6ef0ff',.19);ecSpray(96,160,17,'#fff5b3',.31,5);
    ;break;
   }
   // Leeds United · 白玫瑰绽放
   case '357':{
    const glow=power*swell(.05,.42,.93);
    base();eeShift(ellipse(148,77,29),148,77,1.256*s(.03,.93,t),0,0,1+.115*glow);
    for(let n=0;n<5;n++){
     const r=-1.57+TAU*n/5,d=30+14*s(.26,.82,t);
     flash(148+d*cos(r),77+d*sin(r),8.5,gold,swell(.28,.46+n*.05,.84),r);
    }
    ;break;
   }
   // Liverpool · 利物鸟展翼
   case '364':{
    const p=eePulse();base();const z=power*key(0,0,.16,-.19,.39,1,.63,.48,.73,.61,1,0);eeV2Lift('M129 119L135 94L143 84L152 75L163 65L172 54L181 37L180 12L205 4L239 5L233 131L175 146L156 140L144 124Z',0,152,126,-.16*z);eeV2Leaf(99,73,-25,54,['#cd142c','#fc5266'],.23,.84);
    ;break;
   }
   // Manchester City · 扬帆破浪
   case '382':{
    const v=power*key(0,0,.22,-.4,.52,1,.77,.51,1,0),
          q='M101 112L117 99L138 98L156 91L189 100L191 146H183V152H117V147H101Z';
    base();fill(q,white);eeShift(q,143,147,-.105*v,7*v,-8*v);
    for(let j=0;j<2;j++){
     const x=98+34*s(.03+.12*j,.78+.17*j,t);
     stroke('M'+x+' '+(151+j*4)+'q10 -5 19 0t19 0t18 0','#63bce9',small?5:3,swell(.15,.42+.2*j,.96));
    }
    break;
   }
   // Manchester United · 挑起三叉戟
   case '360':{
    const p=power*key(0,0,.19,-.21,.4,1,.54,.95,.78,.13,1,0);
    base();
    const red=sample(173,156);
    fill('M159 131H187V157H177V184H166V151H159Z',sample(185,179));
    stroke('M173 152V208',sample(185,180),8);
    save(()=>{
     c.translate(2*p,-23*p);c.translate(172,168);c.rotate(.185*p);c.translate(-172,-168);
     stroke('M164 139V152H181V139M173 139V209',red,5);
     for(const x of [164,173,181])fill('M'+x+' 132l4.8 8h-9.6Z',red);
    });
    clip('M148 155H165L177 166V182H166L151 171Z',base);
    for(let j=0;j<3;j++){
     const v=swell(.25+.04*j,.42+.04*j,.72+.03*j);
     const h=(j-1)*15;flash(180+h,109,small?21:16,'#ff6f19',v);const u=s(.31+j*.04,.76+j*.05,t);stroke('M'+(180+h)+' 111l'+(h*.92*u)+' '+(-23*u),'#ff521c',small?7:4,sin(Math.PI*u));
    }
    eeSettle();
    break;
   }
   // Newcastle United · 城楼扬旗
   case '361':{
    const p=eePulse();base();const z=ecFlit();eeV2Lift('M135 8H210V42H158L150 39H135Z',0,135,27,-.24*z);eeV2Flight(192,23,1,ice,.23);
    ;break;
   }
   // Nottingham Forest · 林梢接星
   case '393':{
    const p=eePulse();base();for(let j=0;j<2;j++){const x=129+42*j,z=swell(.08+.17*j,.36+.17*j,.74+.17*j);eeV2Lift(ellipse(x,31,20.8),0,x,31,(j?1:-1)*1.26*z,(j?5:-5)*z,-14*z)}
    ;break;
   }
   // Sunderland · 晨曦越桥
   case '366':{
    const p=eePulse();base();clip('M98 115H150V133L135 126L101 138L109 141V149H98Z',()=>{fill(ellipse(114,135-7*p,14),'#ffe693',.95*p);spot(114,135-7*p,38,'#ffe693',.75*p)});glint('M151 183Q177 182 197 191',49,1.36*s(.35,.87,t),small?12:8,'#ffe696');;const ray=swell(.07,.42,.79);for(const i of [-1,0,1])stroke('M'+(114+i*18)+' 123l'+(i*6)+' -13','#fff6ad',small?8:4,ray)
    ;break;
   }
   // Tottenham Hotspur · 金鸡独立
   case '367':{
    const p=power*key(0,0,.15,-.21,.39,1,.62,.73,.84,-.05,1,0);
    const bird='M82 0H215V157L151 163L130 167H82Z',ball=ellipse(149,196,35.1);
    noPart('M80 1H221V151H189V233H110V151H80Z');
    eeShift(ball,149,196,-.9*p,0,0,1+.035*p);
    eeShift(bird,149,163,.138*p,0,0);
    ;break;
   }
   // Alavés · 蓝旗迎风
   case '96':{
    const p=eePulse();base();eeV2Lift('M91 131L122 130L140 151L98 160Z',sample(141,136),118,144,-.026*p,10*p,0);lights('M74 107Q118 98 154 116T242 115',181,.45,0,1.46*s(.13,.78,t),small?9:6,'#28baff',opacity);
    ;break;
   }
   // Athletic Club · 橡树落叶
   case '93':{
    const v=power*key(0,0,.2,-.31,.41,1,.61,-.33,.82,.13,1,0);
    base();
    for(const j of [0,1,2]){
     const u=s(.12+.1*j,.76+.09*j,t),x=141+8*j-67*u,y=66+j*5+49*u-14*sin(Math.PI*u);
     save(()=>{c.translate(x,y);c.rotate(j+6*u);const k=small?3.3:2.41;c.scale(k,k);fill('M-7 0Q0 -8 7 0Q0 8 -7 0','#01934e',sin(Math.PI*u));stroke('M-6 0H4','#e2e884',2,sin(Math.PI*u))});
    }
    ;break;
   }
   // Atlético Madrid · 小熊摘果
   case '1068':{
    const p=eePulse(.42),n=power*key(0,0,.22,0,.36,-1,.48,.74,.64,-.35,.81,.08,1,0);
    const leafy=ellipse(93.7,59.5,17.2,13.2);
    base();
    clip('M74 44H159V67L111 113H74Z',()=>{
     fill('M75 45H135V113H75Z',white);
     fill('M91 55H96V113H91Z','#81462e');
     fill('M80 112H116V114H80Z','#81462e');
     const bear='M96 82L102 71L111 72L113 76L111 80L119 100L112 112.5H102L101 98L96 92Z';
     eeShift(leafy,93.7,72,.17*n,n,0,1);
     eeShift(bear,108,113,-.038*p,0,-5.6*p,1,1);
    });
    const u=s(.34,.85,t),y=60+46*u;
    const appleX=87-5.8*sin(Math.PI*u);const lit=s(.31,.44,t)*s(.96,.85,t);fill(ellipse(appleX,y,small?8:5.2),'#d9222f',lit);stroke('M'+appleX+' '+(y-4)+'l-3 -4','#27843f',small?5:3,lit);
    flash(84,108,16,gold,swell(.75,.87,.98));
    ;break;
   }
   // Barcelona · 金球挑起
   case '83':{
    const v=power*key(0,0,.2,-.1,.5,1,.63,.9,.88,-.02,1,0);
    const q=ellipse(150,207.5,30.9,30.5);
    base();fill(ellipse(150,207.5,32,31.5),sample(142,172));
    clip(ellipse(150,207.5,33,32),()=>{
     fill('M98 163H134.5V242H98Z M166.5 163H205V242H166.5Z',sample(125,169));
    });
    eeShift(q,150,207.5,-2.48*s(.05,.91,t),0,-11*v,1+.12*v);
    for(const i of [-1,1])stroke('M'+(150+12*i)+' 231l0 10',gold,small?5:3,swell(.19,.38,.6));
    break;
   }
   // Celta Vigo · 圣剑回斩
   case '85':{
    const p=eePulse();base();const v=key(0,0,.2,-.07,.43,.186,.68,-.046,.87,.016,1,0);clip('M124 174H176V298H124Z',()=>c.clearRect(117,173,78,127));fill('M129.8 173L170.1 173L'+(169-7*v)+' 181L'+(131-7*v)+' 181Z',sample(150,180));eeShift('M124 174H176V298H124Z',150,175,v);const arc=new Path2D();arc.arc(150,175,109,1.49,1.76);stroke(arc,'#ffcb56',5,swell(.17,.39,.63));ecSpray(129,284,18,gold,.48,5);
    ;break;
   }
   // Deportivo · 冠徽出航
   case '90':{
    const v=power*key(0,0,.14,-.03,.41,1,.59,.94,.9,-.05,1,0);
    base();const color=sample(177,180),brass=sample(127,138);
    fill('M118 162H169V194H118Z',color);
    const arrow='M211 158L'+(265)+' 178L211 198Z';
    fill(arrow,brass);fill('M210 161L'+(260)+' 178L210 195V193H144V162H210Z',color);
    eeShift('M121.5 161H165V190H121.5Z',143,177,0,58*v,0,1+.13*v);
    eeSettle();
    ;break;
   }
   // Elche · 城门初开
   case '3751':{
    const p=eePulse(.48),port='M139 182V174A11 11 0 0 1 161 174V182Z';
    base();fill(port,'#1e1920');
    clip(port,()=>eeShift('M138 163H162V184H138Z',150,175,0,0,-11*p));
    fill('M144 176H156L183 222H117Z','#ffdb6a',.49*swell(.22,.54,.84));
    flash(150,177,22,gold,swell(.25,.51,.81));
    break;
   }
   // Espanyol · 蓝白斜浪
   case '88':{
    const p=s(.05,.93,t);
    base();clip(ellipse(149.7,195.1,67.2,60.9),()=>{
     const x=55*p;
     save(()=>{c.translate(x*.5,x*.5);
      fill('M20 40H280V335H20Z',sample(126,166));
      for(let j=-4;j<=4;j++)stroke('M'+(37+55*j)+' 297 l208 -208',white,13);
     });
    });
    eeSettle();
    break;
   }
   // Getafe · 双机升空
   case '2922':{
    const v=eePulse(.47),u=s(.15,.81,t);
    base();
    eeShift(ellipse(150,49,34),150,49,-.71*v,0,0,1+.12*v);
    for(const dir of [-1,1]){
     const x=186+dir*(10+32*u),y=142-92*u;
     save(()=>{c.translate(x,y);c.rotate(dir*.32);c.scale(.72,.72);
      stroke('M0 11V39','#edfcff',4,sin(u*Math.PI)*.78);
      fill('M0 -19Q4 -17 4 -6L18 2V6L4 3L3 13L9 16V19L0 17L-9 19V16L-3 13L-4 3L-18 6V2L-4 -6Q-4 -17 0 -19','#ffffff',sin(u*Math.PI));});
    }
    break;
   }
   // Levante · 夜翼回声
   case '1538':{
    const p=eePulse();base();const v=swell(.16,.58,.97);ecTurn(149.5,213.4,24.1,1.73*v);for(const d of [-1,1])eeV2Roar(150+15*d,36,d<0?-3.12:-.02,66,ice,.05,3);
    ;break;
   }
   // Málaga · 球印转正
   case '99':{
    const u=power*key(0,0,.18,-.15,.51,1,.72,.94,1,0);
    base();eeShift(ellipse(151.2,111.1,34.5),151.2,111.1,-.31*u,0,0,1+.09*u);
    glint('M71 156L118 120',60,s(.05,.4,t)*1.33,6,gold);
    glint('M190 100L254 52',80,s(.51,.88,t)*1.33,6,gold);
    ;break;
   }
   // Osasuna · 金链巡礼
   case '97':{
    base();const p=power*swell(.08,.47,.9);
    const lion='M126 111H179V176H126Z';
    fill(lion,white);eeShift(lion,153,171,.08*p,0,-2*p,1+.10*p);
    const studs=[[113,95],[153,92],[192,95],[193,137],[185,182],[153,219],[117,182],[114,137]];
    studs.forEach(([x,y],i)=>flash(x,y,14,'#ffda5d',swell(.05+.076*i,.23+.076*i,.43+.076*i)));
    break;
   }
   // Racing Santander · 绿旗开球
   case '87':{
    const p=eePulse();base();ecTurn(150.5,237,21.4,-2.9*p,.079*p);eeV2Flight(206,174,1,'#1aa774',.13);;eeV2Wake(147,233,66,'#fff19c',.15)
    ;break;
   }
   // Rayo Vallecano · 闪电落地
   case '101':{
    const u=s(.09,.68,t);
    base();
    const bolt='M196 57L171 101L193 94L146 180L144 163L108 218';
    lights(bolt,234,.31,0,1.38*u,small?14:11,'#ffad00',opacity);
    lights(bolt,234,.21,0,1.32*u,small?7:4,'#ffffdf',opacity);
    flash(111,216,28,'#ffc046',swell(.47,.62,.79));
    eeBurst(111,216,36,swell(.5,.64,.84),'#f69517',7);
    break;
   }
   // Real Betis · 绿白旋印
   case '244':{
    const v=eePulse(.46),q=ellipse(150,167,50.5);
    base();eeShift(q,150,167,.56*v,0,0,1+.14*v);
    for(let d of [-1,1]){
     const u=s(.09,.74,t);glint('M'+(150+47*d)+' 137H'+(150+86*d)+'L'+(150+25*d)+' 207',132,1.3*u,4,'#a9f88e');
    }
    break;
   }
   // Real Madrid · 王冠加冕
   case '86':{
    const p=power*key(0,0,.17,-.07,.39,1,.51,.97,.69,-.05,.78,.11,1,0);
    const q='M75 -3H223V108L194 97Q149 78.5 104 97L75 108Z';
    noPart(q);eeShift(q,149,91,-.045*p,0,-14*p,1+.06*p);
    for(let j=0;j<4;j++){
     const v=swell(.42+.055*j,.58+.055*j,.82+.05*j);
     for(const d of [-1,1])flash(149+d*(58-17*j),68-14*j-14*p,11,gold,v);
    }
    flash(149,16-14*p,18,gold,swell(.66,.78,.97));
    break;
   }
   // Real Sociedad · 缝线牵风
   case '89':{
    const p=eePulse();base();for(let j=0;j<4;j++)stroke('M'+(177+j*6)+' '+(114+j*5)+'l10 -14',gold,5,swell(.02+.08*j,.21+.08*j,.44+.08*j));for(let j=0;j<2;j++)lights('M'+(128+j*7)+' '+(220+j*33)+'q28 -8 62 -25t64 -1',141,.4,0,1.42*s(.18+.08*j,.78+.12*j,t),6,'#80dcff',opacity);
    ;break;
   }
   // Sevilla · 皮球落彩
   case '243':{
    const p=power*swell(.08,.49,.96);
    eeSpin(151,131.5,25.5,2.39*s(.03,.97,t),.075*p);
    for(let j=0;j<4;j++){
     let x=101+j*33;const v=s(.17+j*.06,.7+j*.055,t),y=139+v*(j===0||j===3?70:108);
     stroke('M'+x+' '+(y-17)+'V'+y,'#ffdc6b',small?9:6,sin(v*Math.PI));
    }
    ;break;
   }
   // Valencia · 蝙蝠听球
   case '94':{
    const p=eePulse();base();ecTurn(150,173,30.8,-1.83*p);for(const d of [-1,1])eeV2Roar(150+15*d,25,d<0?-2.7:-.44,45,ice,.1);
    ;break;
   }
   // Villarreal · 王冠传火
   case '102':{
    const p=s(.17,.89,t);
    base();
    for(const [i,[x,y]] of [[78,53],[115,33],[150,27],[185,33],[223,53]].entries()){
     const v=swell(.02+.12*i,.24+.12*i,.49+.12*i);
     fill(ellipse(x,y,5+6*v),'#dc2420',v);flash(x,y,19,gold,v);
    }
    glint('M97 98L149 220L203 98',265,p*1.28,7,'#ffcb25');
    break;
   }

   // AC Milan · 红黑看台
   case '103':{
    base();
for(let i=0;i<5;i++)for(let j=0;j<6;j++){
 const x=96+i*11,y=192-j*16,a=swell(.01+.039*i+.037*j,.21+.039*i+.037*j,.58+.039*i+.037*j);
 if((x-150)**2+(y-150)**2<4420)igV2Pose(x,y-9*a,-.35*a,a,()=>fill('M-5 -6H5V6H-5Z',i%2?'#ff552c':white));
}
for(let i=0;i<4;i++)igV2Pose(185,149,TAU*i/4,swell(.37,.62,.88),()=>{for(let j=0;j<3;j++)fill(ellipse(3+(9+j*8)*s(.38,.67,t),0,3.8),gold)});
    ;break;
   }
   function igArc(x,y,r,a,b,ink,w,alpha=1){
    const p=new Path2D();p.arc(x,y,r,a,b);stroke(p,ink,w,alpha);
   }
   function igPart(q,ink,x,y,ang,dx=0,dy=0,sx=1,sy=1){
    fill(q,ink);
    save(()=>{c.translate(dx,dy);shifted(q,x,y,ang,sx,sy)});
   }

   // AS Roma · 双子星
   case '104':{
    base();
for(const i of [-1,1]){
 const u=s(.05+(i+1)*.05,.76,t),q=swell(.04,.4,.97),x=165+i*15-15*u+i*57*sin(Math.PI*u),y=132-u*86;
 igV2Wind(i<0?'M150 132C67 99 69 71 150 46':'M180 132C249 99 231 71 150 46',173,.04+(i+1)*.05,.89,'#fff3c4',4,.32);
 igV2Star(x,y,19,i*(1-u)*1.7,'#ac182e',q);
}
    ;break;
   }
   // Atalanta · 海风梳发
   case '105':{
    base();
for(let i=0;i<6;i++){
 const y=109+13.3*i,x=128+max(0,i-2)*11;
 igV2Wind('M'+x+' '+y+' C176 '+(y-9)+' 200 '+(y+43-i*5)+' 250 '+(y-5),155,.015+i*.059,.65+i*.061,i%2?'#54cffa':'#006bba',6);
}
igV2Wind('M166 180C248 238 287 132 248 158Q234 173 254 181',189,.28,.99,'#58c6ed',5);
    ;break;
   }
   // Bologna · 三旗开场
   case '107':{
    base();
for(let i=-1;i<=1;i++){
 const q=swell(.02+.07*(i+1),.33+.1*(i+1),.83+.07*(i+1));
 igV2Pose(150+i*36,37+11*abs(i),i*.33+.23*sin(9*t-i*.6),q,()=>{
  stroke('M0 2V-34',gold,4);fill('M1 -34H31L22 -24L31 -14H1Z',i?'#ce153a':'#123343');stroke('M1 -34H31L22 -24L31 -14H1',white,2);
 });
}
    ;break;
   }
   // Cagliari · 四方绶结
   case '2925':{
    base();
for(let i=0;i<4;i++){
 const u=s(.04+i*.059,.36+i*.08,t),x=[97,175,175,101][i],y=i<2?110:189,q=swell(.17+i*.07,.41+i*.074,.88+.03*i);
 igV2Wind('M150 151Q'+x+' 150 '+x+' '+y,87,.04+i*.059,.64+i*.08,'#df1239',6,.69);
 igV2Pose(x,y,.2*sin(15*t+i),q,()=>{fill('M2 0L-26 -17L-23 -7L-34 -2L-3 3L-25 9L-21 13L-25 21Z','#ca1031');fill(ellipse(0,0,6),gold)});
}
    ;break;
   }
   // Como · 湖帆出港
   case '2572':{
    base();
const u=s(.05,.94,t),q=swell(0,.26,1),x=81+131*u,y=189-7*sin(TAU*u);
for(let i=0;i<3;i++)igV2Ripple(85+i*39,191+4*i,32,.08+.19*i,.61+.19*i,'#56bde7');
igV2Pose(x,y,-.16*cos(u*TAU),opacity,()=>{fill('M-25 -5H25L14 4H-13Z','#182e53');fill('M-2 -9L-2 -48L-22 -9ZM3 -33L20 -9H3Z','#eb4d36');stroke('M0 -6V-49',gold,2)});
    ;break;
   }
   // Fiorentina · 鸢尾花粉
   case '109':{
    base();
for(let i of [-1,1])for(let j=0;j<5;j++){
 const u=s(.02+j*.055,.72+j*.067,t),q=sin(Math.PI*u),x=150+i*(29+u*(17+j*13)),y=90-(37+j*3)*q+u*u*33;
 if(j<3)igV2Seed(x,y,i*(u*4-j*.9),'#95368b',q);else fill(ellipse(x,y,5-(j-2)*.7),'#ef9a22',q);
}
    ;break;
   }
   // Frosinone · 雄狮破阵
   case '4057':{
    base();
for(let j=0;j<3;j++){
 const u=s(.04+j*.06,.58+j*.06,t),x=27+11*j,y=81+16*j;
 igV2Wind('M134 '+(102+j*12)+'Q44 '+(158+j*8)+' '+x+' '+y,147,j*.063,.82+j*.06,'#ffde35',8,.82);
 igV2Pose(x-12*u,y-13*u,3*u,swell(.29+j*.04,.54+j*.035,.94),()=>fill('M-7 1L-1 -7L8 3L2 6Z',white));
}
    ;break;
   }
   // Genoa · 狮鹫落羽
   case '3263':{
    base();
for(let j=0;j<2;j++){
 const u=s(.03+.15*j,.84+.15*j,t),q=sin(Math.PI*u);
 igV2Wind(j?'M192 117C252 104 257 192 205 179':'M188 102C243 65 280 155 234 192',171,.03+.12*j,.82+.12*j,'#ffdb68',4);
 igV2Seed(190+u*(49-23*j)+27*sin(4.4*u),106+u*(91+27*j)-26*sin(u*4),5*u-j*.9,'#ffd133',q,1);
}
    ;break;
   }
   // Internazionale · 双环交棒
   case '110':{
    base();
const u=s(.03,.89,t);
for(const i of [0,1]){
 const a=Math.PI*(i+u),col=i?'#030818':white;
 igV2Arc(150,150,108,a-.92*opacity,a,col,8,opacity);
 igV2Pose(150+108*cos(a),150+108*sin(a),TAU*u,opacity,()=>{fill(ellipse(0,0,14),col);stroke(ellipse(0,0,14),i?white:'#0085ff',3);stroke('M-8 -10Q2 -2 -9 10M9 -10Q-2 -2 9 10',i?white:'#009bfc',3)});
}
    ;break;
   }
   // Juventus · 双钩滑道
   case '111':{
    base();
for(let j=0;j<2;j++){
 const u=s(.02+.13*j,.8+.13*j,t),a=max(0,(u-.62)/.38)*1.19,x=150+69*j-(1-cos(a))*(101+21*j),y=33+113*min(1,u/.62)+sin(a)*(80+41*j);
 igV2Wind(j?'M219 20V147Q225 226 137 262':'M150 21V149Q151 196 80 230',j?304:245,.03+.12*j,.83+.12*j,['#cea144','#ae96ff'],6,.18);
 fill(ellipse(x,y,12),gold,sin(Math.PI*u));stroke(ellipse(x,y,12),[white,'#442b9c'],2,sin(Math.PI*u));
}
    ;break;
   }
   // Lazio · 雄鹰借风
   case '112':{
    base();
for(let i of [-1,1]){
 const u=s(.1,.92,t);
 for(let j=0;j<2;j++)igV2Wind('M'+(150+i*42)+' '+(123-j*11)+' Q'+(150+i*130)+' '+(152-21*j)+' '+(150+i*139)+' '+(80-j*12),156,.05+j*.13,.8+j*.13,j?'#eab646':'#62caec',6,.65);
 igV2Seed(150+i*(73+62*u),119-60*u+18*sin(Math.PI*u),.6-i*(1-u)*1.8,'#e4b23b',swell(.28,.62,.94),1);
}
    ;break;
   }
   // Lecce · 树下金秋
   case '113':{
    base();
for(let j=0;j<3;j++){
 const u=s(.03+j*.106,.76+j*.106,t),x=111+40*j+24*sin(u*7+j*.9),y=143+100*u;
 igV2Seed(x,y,5*u+j,'#ffc755',sin(u*Math.PI));
 igV2Ripple(117+40*j,246,20,.47+.085*j,.82+.08*j,'#e8b851');
}
    ;break;
   }
   // Monza · 双剑交锋
   case '4007':{
    base();
for(let i of [-1,1]){
 const u=key(0,0,.25,.22,.43,1,.55,.74,.64,.83,1,0);
 igV2Pose(150+i*65,235,-i*(.14+u*1.16),opacity,()=>{fill('M-6 -1V-55L0 -71L6 -55V-1Z',white);stroke('M0 -52V-7','#84beef',3);stroke('M-13 -3H13M0 -1V13',gold,6)});
}
for(let i=0;i<8;i++)igV2Pose(150,216,i*TAU/8,swell(.4,.51,.76),()=>{c.translate(8+29*s(.42,.77,t),0);fill('M0 0L19 -4V4Z',gold)});
    ;break;
   }
   // Napoli · 海湾涨潮
   case '114':{
    base();
    clip(ellipse(150,150,90),()=>{
     const u=s(.02,.95,t),y=247-122*sin(u*Math.PI)*power;
     for(let j=0;j<2;j++){
      const p=new Path2D();
      for(let x=45;x<260;x+=4)p.lineTo(x,y+j*15+9*sin(.041*x-u*9+j*2));
      stroke(p,j?'#7ee8ff':'#e7faff',small?8:4,.88*opacity);
      p.lineTo(260,260);p.lineTo(45,260);fill(p,j?'#027dba':'#45cef5',.51*opacity);
     }
    });
    break;
   }
   // Parma · 黄蓝琴键
   case '115':{
    base();
    clip('M164 61H263V183Q235 242 164 279Z',()=>{
     for(let j=0;j<3;j++){
      const v=swell(.13*j,.29+.13*j,.67+.13*j)*power,x=167+j*31;
      fill('M'+x+' 63h17v'+(106*v)+'h-17Z',sample(158,90));
      if(v>.01)fill(ellipse(x+8,63+106*v,8.4,5),white,v);
     }
    });
    break;
   }
   // Sassuolo · 脚下回旋
   case '3997':{
    base();
    const kick=power*key(0,0,.15,-.26,.58,2.57,.79,2.07,1,0);
    shifted(ellipse(150,206,39.6),150,206,kick,1,1);
    for(let j=0;j<2;j++)igArc(150,206,45,2.4+kick+j*Math.PI,3.7+kick+j*Math.PI,white,4,swell(.19,.43,.78));
    break;
   }
   // Torino · 公牛踏地
   case '239':{
    base();
igV2Wind('M121 129C75 126 110 88 64 98Q45 118 70 119',112,.01,.81,white,6,.56);
igV2Wind('M121 134C87 157 65 128 54 144T47 161',98,.11,.85,'#ffda95',5,.59);
for(let i=0;i<7;i++){const u=s(.26+i*.041,.72+i*.042,t);fill(ellipse(164+(i%2?1:-1)*(29+i*5)*u,255-(23+i*3)*sin(u*3.14),4+i%3),gold,sin(Math.PI*u))}
    ;break;
   }
   // Udinese · 双穗加冕
   case '118':{
    base();
    for(const side of [-1,1])for(let j=0;j<9;j++){
     const angle=1.39-.31*j,p=swell(.04*j,.26+.045*j,.6+.043*j);
     const x=150+side*124*cos(angle),y=159+118*sin(angle);
     around(x,y,side*(-angle+.37),1,1,()=>{
      fill(ellipse(x,y,4+4*p,11+5*p),'#ffde65',.9*p);
     });
    }
    break;
   }
   // Venezia · 金狮破风
   case '17530':{
    base();

    for(let i=0;i<5;i++){
     const v=power*swell(.1*i,.28+.10*i,.55+.1*i),x=214-10*i,y=124+25.2*i;

     if(v>0)fill('M'+x+' '+y+'h25l-3 8H'+(x-38*v)+'Z','#000000',opacity);
    }
    const f=swell(.32,.51,.72);
    fill('M137 155L165 141L160 155Z',gold,f);
    flash(151,149,14,white,f);
    break;
   }
   // 1. FC Union Berlin · 飞越柏林熊
   case '598':{
    base();
const u=s(.02,.91,t),x=67+183*u,y=174-34*u-73*sin(u*Math.PI);
igV2Wind('M67 174Q137 8 250 140',280,.02,.9,'#ed1c24',6,.32);
igV2Pose(x,y,6*u,opacity,()=>{fill(ellipse(0,0,13),'#ffda00');stroke(ellipse(0,0,13),'#df142d',3);fill('M-7 0L-2 -6L6 -4L7 4L-3 7Z','#211b21')});
    ;break;
   }
   // Bayer Leverkusen · 双狮守环
   case '131':{
    base();
for(let i of [-1,1])for(let j=0;j<2;j++){
 const u=s(.03+j*.1,.8+j*.1,t),a=Math.PI/2+i*(2.54-u*3.28),r=63+5*j,q=sin(u*Math.PI);
 igV2Arc(150,150,r,a+(i<0?-.7:0),a+(i>0?.7:0),j?white:gold,5,q);
 fill(ellipse(150+r*cos(a),150+r*sin(a),j?7:11),j?'#fdcc1e':'#df1022',q);
}
    ;break;
   }
   // Bayern Munich · 菱格风轮
   case '132':{
    base();
    const p=key(0,0,.13,-.04,.74,1.025,.91,1,1,1);
    shifted(ellipse(150,150,71.6),150,150,Math.PI*p,1,1);
    break;
   }
   // Borussia Dortmund · 黄墙助威
   case '124':{
    base();
for(let i=-1;i<=1;i++){
 const a=swell(.02+.07*(i+1),.38+.055*(i+1),.86+.06*(i+1));
 igV2Pose(150+i*68,79-28*a+22*abs(i),i*.31+.26*sin(10*t+i),a,()=>{
  stroke('M0 7V-45','#171713',5);fill('M0 -45H44L37 -30L44 -14H0Z','#1b171d');fill('M0 -45H19L42 -15H23Z','#ffdb0d');stroke('M0 -45H44L37 -30L44 -14H0Z','#ffdb0d',2);
 });
}
    ;break;
   }
   // Borussia Mönchengladbach · 菱形回声
   case '268':{
    base();
    const diamond='M150 16L233 150L150 284L67 150Z';
    for(let j=0;j<2;j++){
     const u=s(.03+j*.23,.71+j*.21,t),size=.53+.54*u;
     around(150,150,0,size,size,()=>stroke(diamond,j?'#36d797':'#1b9b5c',small?13:8,sin(Math.PI*u)));
    }
    break;
   }
   // Eintracht Frankfurt · 红鹰加冕
   case '125':{
    base();
const q='M128 57H171V76.6H128Z',v=key(0,0,.12,-.08,.41,1,.56,.93,.87,0,1,0)*power;
fill(q,white);igV2Turn(q,149,74,.06*v,0,-17*v);
for(let i of [-1,1])for(let j=0;j<3;j++){const u=swell(.1+j*.09,.37+j*.06,.75+j*.07);igV2Seed(149+i*(65-j*9-9*u),76-j*12-4*u,.54+i*(1+j*.4),'#f7b829',u)}
    ;break;
   }
   // FC Augsburg · 松果开鳞
   case '3841':{
    base();
for(let j=0;j<5;j++)for(let i=0;i<3;i++){
 const x=150+(i-1)*20+(j%2?0:10);
 if(abs(x-150)<(j===4?15:30))igV2Pose(x,167-j*12,0,swell(.015+j*.07,.23+j*.063,.56+j*.074),()=>fill('M0 -5L9 0L0 5L-9 0Z','#ffdc65'));
}
for(let i of [-2,-1,1,2]){const u=s(.31+.042*abs(i),.97,t);igV2Seed(150+i*29*u,118+39*u-48*sin(Math.PI*u),i*u,gold,sin(Math.PI*u))}
    ;break;
   }
   // FC Cologne · 山羊敲钟
   case '122':{
    base();
igV2Pose(105,152,.57*sin(15*t)*opacity,opacity,()=>{
 fill(ellipse(0,34,7),'#ebb32d');fill('M-19 32Q-13 24 -13 11Q0 -10 13 11Q13 24 19 32Z','#ffd756');stroke('M-19 32H19','#945731',3);
});
for(let j=0;j<3;j++){const u=s(.1+.16*j,.63+.16*j,t);igV2Arc(116,62,39+36*u,2.91,4.45,j%2?'#eb2628':'#f5bc36',6,sin(Math.PI*u))}
    ;break;
   }
   // Hamburg SV · 双菱对转
   case '127':{
    base();
    const u=key(0,0,.17,-.042,.77,1.04,.96,1,1,1),z=1-.18*sin(Math.PI*u);
    fill('M64 64H236V236H64Z',sample(37,148));
    around(150,150,Math.PI*.5*u,z,z,()=>fill('M150 69L231 150L150 231L69 150Z',white));
    around(150,150,-Math.PI*.5*u,z,z,()=>fill('M150 100L200 150L150 200L100 150Z','#000000'));
    around(150,150,Math.PI*u,1,1,()=>fill('M150 132L168 150L150 168L132 150Z',white));
    break;
   }
   // Mainz · 莱茵分流
   case '2950':{
    base();
for(const i of [-1,1]){
 const u=s(.08,.84,t),x=147+i*(4+57*max(0,u-.57)/.43),y=233-143*min(1,u/.57)-52*max(0,u-.57)/.43;
 igV2Wind(i<0?'M143 238V91L87 36':'M151 238V91L209 36',228,.02,.95,white,6,.38);
 fill(ellipse(x,y,10),'#ffca55',sin(Math.PI*u));stroke(ellipse(x,y,10),white,2,sin(Math.PI*u));
}
    ;break;
   }
   // RB Leipzig · 双牛对撞
   case '11420':{
    base();
const charge=power*key(0,0,.19,-.75,.4,1,.55,-.17,.72,.12,1,0);
const up=power*key(0,0,.36,0,.56,1,.76,0,.84,.18,1,0);
const blue='#001e49';
c.clearRect(-9,99,76.1,68);c.clearRect(232.9,99,76.1,68);
fill('M67 98H233V162H191L175 177H125L109 162H67Z M105 124H195V87H105Z',white);
stroke('M74 98V164 M226 98V164',blue,4.5);
save(()=>{c.translate(0,-14*up);around(150,129,up*.55,1,1,()=>{
 fill(ellipse(150,129,39.35),white);stroke(ellipse(150,129,39.35),blue,2.2);
 clip(ellipse(150,129,38.8),()=>{
  fill('M119 116L137 109L147 122L137 139L120 136Z M182 116L168 109L157 122L168 139L183 136Z M134 172L141 154H160L168 172Z M133 84L141 97H162L170 84Z',blue)
 })
})});
for(let j of [-1,1])save(()=>{
 c.translate(-7*j*charge,-3.25*charge);around(150+64*j,132,-j*.05*charge,1,1,()=>{
   clip(j<0?'M0 98H150V166H0Z':'M150 98H300V166H150Z',()=>{
    c.drawImage('bulls',0,0,300,300)
   })
 });
});
let v=s(.32,.72,t);
for(let j of [-1,1])for(let n of [-1,1]){const d=43+v*17,e=58+v*20;
 stroke('M'+(150+j*d*.57)+' '+(129+n*d)+'L'+(150+j*e*.57)+' '+(129+n*e),gold,small?7:4,sin(v*Math.PI))}
flash(150,155,small?25:17,gold,swell(.33,.43,.66));

    ;break;
   }
   // SC Freiburg · 鹰啸山谷
   case '126':{
    base();
for(let j=0;j<3;j++){
 const u=s(.025+.147*j,.676+.147*j,t),q=sin(u*Math.PI);
 igV2Arc(97,84,14+63*u,2.53,3.69,['#151720',white],7,q);
 igV2Arc(97,84,11+63*u,2.55,3.66,'#e22d30',3.3,q);
}
igV2Wind('M133 64L119 66L139 74',44,.06,.71,'#e6272e',5);
    ;break;
   }
   // SC Paderborn 07 · 冲线方旗
   case '3307':{
    base();
const u=s(.03,.91,t),x=62+207*u;
igV2Pose(x,166,-.23+.37*sin(10*u),opacity,()=>{
 stroke('M0 0V-64','#018cd9',5);
 for(let i=0;i<4;i++)for(let j=0;j<3;j++){const p=new Path2D();p.rect(i*11-44,-63+j*11,11.3,11.3);fill(p,(i+j)%2?white:'#151821')}
});
igV2Wind('M61 165H285',224,.02,.98,'#39c5ff',6,.33);
    ;break;
   }
   // SV Elversberg · 金银穿梭
   case '10388':{
    base();
    const q='M163 88C100 34 24 116 112 148C177 177 162 259 64 214';
    const z='M214 75C181 27 117 51 116 100C115 150 175 138 157 194C138 251 219 259 227 202';
    const v=s(.01,.97,t);
    lights(q,341,.41,0,v*1.41,small?14:10,'#d7b463',opacity);
    lights(z,352,.41,0,(v-.17)*1.62,small?13:8,'#8b91a0',opacity);
    flash(172,128,16,gold,swell(.32,.55,.79));
    break;
   }
   // Schalke 04 · 矿井升斗
   case '133':{
    base();
const u=s(.01,.68,t),y=205-106*u;
stroke('M61 72V'+y,'#418acc',4,opacity);
igV2Pose(61,y,.22*sin(t*15),opacity,()=>{
 stroke('M-18 20L0 0L18 20','#2982ba',4);fill('M-17 21L-8 7L-2 14L7 6L16 20Z','#ffbe26');fill('M-22 18H22L16 43H-16Z','#1260b5');stroke('M-19 25H19M-14 37H14',white,3);
});
    ;break;
   }
   // TSG Hoffenheim · 蓝白缝线
   case '7911':{
    base();
    for(let j=0;j<13;j++){
     const u=swell(.045*j,.20+.045*j,.43+.045*j),x=84+12.4*j,y=235-14.5*j;
     const side=j%2===0?1:-1;
     stroke('M'+(x-9*side)+' '+(y-7.7*side)+'l'+18*side+' '+15.4*side,j%2===0?'#60baff':gold,small?14:6,u);
     fill(ellipse(x,y,5*u),white,u);
    }
    break;
   }
   // VfB Stuttgart · 鹿角新芽
   case '134':{
    base();
for(let j=0;j<3;j++)for(let i=0;i<3;i++){
 const u=s(.03+.089*j+.047*i,.74+.08*j+.048*i,t);
 igV2Seed(128+18*i-j*4+(j===2?53*u*u:8*u),222-25*j-12*u-(j===2?31*u*u:0),-.83+2.9*u,'#d60b29',sin(Math.PI*u));
}
    ;break;
   }
   // Werder Bremen · 威悉河白鸥
   case '137':{
    base();
const u=s(.04,.9,t),x=100+118*u,y=184-123*sin(Math.PI*u)-57*u;
igV2Wind('M100 184Q143 -48 218 127',293,.04,.97,'#63d79d',5,.25);
igV2Pose(x,y,-.4+.69*u,opacity,()=>{const q='M-42 -13Q-17 -19 0 -1Q15 -21 39 -15Q14 -10 0 10Q-21 -9 -42 -13Z';fill(q,white);stroke(q,'#079361',3)});
    ;break;
   }
   // AJ Auxerre · 四向发球
   case '172':{
    base();
igV2Turn(ellipse(148.5,162.9,28.8),148.5,162.9,s(.1,.89,t)*TAU);
for(let i=0;i<4;i++)for(let j=0;j<2;j++){
 const u=s(.05+i*.025+.14*j,.72+i*.024+.14*j,t);
 igV2Pose(148.5,162.9,i*TAU/4,sin(Math.PI*u),()=>{c.translate(0,-28-u*49);stroke('M-16 10L0 -3L16 10',j?'#1e4788':'#66e7ff',6)});
}
    ;break;
   }
   // AS Monaco · 王冠礼赞
   case '174':{
    const q='M69 -2H231V89.5H69Z',rise=power*key(0,0,.17,-1,.41,15,.56,14,.75,-1,1,0);
noPart(q);igV2Turn(q,150,94,.018*rise/16,0,-rise);
for(let i=-2;i<=2;i++){
 const u=swell(.12+.064*(i+2),.34+.064*(i+2),.68+.065*(i+2));
 igV2Pose(150+i*29,47+9*abs(i)-rise-19*u,0,u,()=>{fill('M0 -10L8 0L0 11L-8 0Z','#d01426');stroke('M0 -10L8 0L0 11L-8 0Z','#fff0aa',2)});
}
    ;break;
   }
   // Angers · 金枝抽芽
   case '7868':{
    base();
for(const i of [-1,1]){
 const x=150+i*29;
 igV2Wind('M150 192Q'+x+' 174 '+x+' 130',76,.02,.99,'#bb8945',5,1.7);
 for(let j=0;j<3;j++){const u=swell(.07+.089*j,.37+.088*j,.77+.1*j);igV2Seed(150+i*(12+j*8+7*u),177-18*j,.48-i*(1-u*1.07),'#e6ab58',u)}
}
    ;break;
   }
   // Brest · 白鼬花结
   case '6997':{
    base();
const u=power*swell(.04,.47,.95),red=sample(109,83);
for(const [i,j] of [[0,-1],[-1,0],[1,0]]){
 const x=148+i*15,y=61+j*15;
 const q=j?'M142 34H155V56H142Z':i<0?'M121 54H145V67H121Z':'M151 54H175V67H151Z';
 fill(q,red);igV2Turn(q,x,y,TAU*s(.07,.92,t),i*29*u,j*12*u);
 if(i)igV2Arc(148,61,23+33*u,i<0?2.3:-.84,i<0?3.98:.84,white,5,u);
}
    ;break;
   }
   // Le Havre AC · 海兽喷水
   case '3236':{
    base();
igV2Wind('M137 158Q195 95 209 188',151,.02,.76,'#63dffa',7,.64);
for(let j=0;j<3;j++){
 const u=s(.05+j*.079,.69+j*.078,t);
 igV2Seed(136+(69-18*j)*u,156+37*u-(47+12*j)*sin(Math.PI*u),u*3.14,j===1?white:'#53ccff',sin(u*Math.PI),2);
 igV2Ripple(205-18*j,194,26,.56+.06*j,.86+.064*j,white);
}
    ;break;
   }
   // Le Mans · 跃马方格
   case '2697':{
    base();
for(let i=0;i<5;i++)for(let j=0;j<3;j++){

 const z=s(.03,.96,t);igV2Pose(113-105*z+14*i,75+78*z*z+j*14-i*2,0,swell(.03+.047*i,.33+.026*i,.77+.051*i),()=>{fill('M-7 -8H7V7H-7Z',(i+j)%2?white:'#211721')});
}
igV2Wind('M173 72Q51 55 69 207',192,.12,.92,gold,6,.42);
    ;break;
   }
   // Lens · 城楼探照
   case '175':{
    base();
    const v=power*swell(.13,.46,.91),x=199,y=78;
    for(let j of [-1,1]){
     const n=54*v;
     const q='M'+x+' '+y+'L'+(x+j*n)+' '+(y-12-n*.18)+'V'+(y-3+n*.17)+'Z';
     fill(q,'#ffa721',.89*v);stroke(q,white,2.3,v);
     fill('M'+(x+16*j-4)+' 115h8v13h-8Z','#ffbb27',swell(.27,.5,.79));
    }
    flash(x,y,small?23:16,'#ffcf48',v);
    break;
   }
   // Lille · 两声短吠
   case '166':{
    base();
for(let j=0;j<2;j++){
 const u=s(.045+.38*j,.62+.37*j,t);
 for(let i=-1;i<=1;i++)igV2Pose(222,147,i*.57-.11,sin(u*Math.PI),()=>{c.translate(7+32*u,0);fill('M0 0L33 -7L33 7Z',i?'#ef3411':white);stroke('M0 0L33 -7L33 7Z','#202660',2)});
}
igV2Wind('M196 102L175 104L194 114',45,.04,.67,'#ed3715',5);
    ;break;
   }
   // Lorient · 鳕鱼吐泡
   case '273':{
    base();
for(let i=0;i<3;i++){
 const u=s(.01+i*.119,.73+i*.118,t),q=sin(u*Math.PI),x=185+37*u+9*sin(u*8),y=176-89*u,r=13-i*2;
 fill(ellipse(x,y,r),'#26a9d9',.7*q);stroke(ellipse(x,y,r),white,4,q);fill(ellipse(x-4,y-4,3),white,q);
 for(let j=0;j<5;j++)fill(ellipse(x+32*u*cos(j*1.257),y+32*u*sin(j*1.257),4),'#81e7ff',swell(.38+i*.13,.58+i*.13,.73+i*.13));
}
    ;break;
   }
   // Lyon · 狮爪留印
   case '167':{
    base();
for(let j=0;j<3;j++){
 const q=swell(.015+.14*j,.22+.14*j,.66+.16*j);
 igV2Pose(138+17*j,219-37*j,.52+(j%2?-.33:.15),q,()=>{
  fill('M-14 6Q0 -13 14 6Q20 20 0 13Q-20 21 -14 6Z',gold);for(let i=-1;i<=1;i++)fill(ellipse(i*12,-13+4*abs(i),5.5,7),gold);
 });
}
    ;break;
   }
   // Marseille · 港湾浪花
   case '176':{
    base();
igV2Wind('M43 175Q67 256 150 199',153,.01,.72,'#55def5',10,.61);
igV2Wind('M257 175Q233 256 150 199',153,.04,.74,'#55def5',10,.61);
for(let i=-3;i<=3;i++){
 const u=s(.26+abs(i)*.048,.83+abs(i)*.047,t);
 igV2Seed(150+29*i*u,203-(84-14*abs(i))*sin(Math.PI*u),i*.42+Math.PI*u,i%2?'#28cef1':white,sin(u*Math.PI),2);
}
    ;break;
   }
   // Nice · 金鹰振羽
   case '2502':{
    base();
for(let i of [-1,1]){
 igV2Wind('M'+(150+i*86)+' 90Q'+(150+i*164)+' 129 '+(150+i*103)+' 217',164,.05,.86,'#edc172',4);
 for(let j=0;j<3;j++){const u=s(.025+j*.12,.75+j*.12,t);igV2Seed(150+i*(96+(44-6*j)*sin(Math.PI*u)),98+j*18+109*u,.6+i*(2*u+.5),j===1?'#bd7636':'#ffc559',sin(Math.PI*u),1)}
}
    ;break;
   }
   // Paris FC · 塞纳扬帆
   case '6851':{
    base();
    const lift=power*key(0,0,.15,-.08,.57,1,.69,.93,.85,-.06,1,0);
    const q=ellipse(150,244,26);
    igPart(q,sample(150,216),150,244,lift*.24,5*sin(t*TAU)*opacity,-24*lift,1,1);
    for(let j=0;j<2;j++){
     const p=s(.28+j*.1,.73+j*.13,t);
     stroke(ellipse(150,247+9*j,8+17*p,1+3*p),j?'#ee5956':'#92d9fc',small?5:2,sin(p*Math.PI));
    }
    break;
   }
   // Paris Saint-Germain · 铁塔点灯
   case '160':{
    base();
    for(let j of [-1,1]){
     for(let n=0;n<9;n++){
      const p=n/8,v=swell(.035*n,.17+.042*n,.55+.04*n),x=150+j*(5+49*(1-p)*(1-p)),y=188-105*p;
      fill(ellipse(x,y,(small?7:4.7)*v),n%2?white:'#ffe17e',v);
     }
     const u=s(.31,.80,t),angle=1.57+j*(1.23-.95*u);
     clip(ellipse(150,150,72),()=>{
      fill('M150 86L'+(150+112*cos(angle+j*.095))+' '+(86+112*sin(angle+j*.095))+'L'+(150+112*cos(angle-j*.095))+' '+(86+112*sin(angle-j*.095))+'Z','#ffcd54',sin(Math.PI*u)*.66);
     });
    }
    flash(150,82,small?24:16,gold,swell(.35,.54,.77));
    flash(150,202,small?20:14,gold,swell(.55,.74,.97));
    break;
   }
   // Stade Rennais · 双貂争球
   case '169':{
    base();
const a=s(.03,.87,t)*Math.PI*3;
for(let i of [0,1]){const b=a+i*Math.PI,col=i?'#161722':'#f82714';igV2Arc(150,81,34,b-1.84,b,white,11,opacity);igV2Arc(150,81,34,b-1.84,b,col,7,opacity);fill(ellipse(150+34*cos(b),81+34*sin(b),10),col,opacity);stroke(ellipse(150+34*cos(b),81+34*sin(b),10),white,2,opacity)}
    ;break;
   }
   // Strasbourg · 白鹳寄羽
   case '180':{
    base();
const u=s(.05,.92,t);
igV2Wind('M122 121C68 93 49 202 151 224',202,.05,.95,'#218bd1',7,.51);
igV2Pose(121-54*sin(Math.PI*u)+31*u,121+102*u-23*sin(TAU*u),u*3,opacity,()=>{
 const p='M-30 17Q-20 -23 28 -20L15 -4L22 -5Q14 9 -30 17Z';fill(p,white);stroke(p,'#098cc8',5);stroke('M-32 19L20 -13','#e52639',6);
});
    ;break;
   }
   // Toulouse · 三花报时
   case '179':{
    base();
    const spin=key(0,0,.12,-.08,.72,1.03,.92,1,1,1);
    shifted(ellipse(150,151,18.5),150,151,Math.PI*spin*.5,1,1);
    for(let j=0;j<3;j++){
     const x=105+45*j,p=swell(.08+j*.16,.31+j*.15,.65+j*.14);
     flash(x,107,small?28:20,gold,p);
    }
    break;
   }
   // Troyes · 十号绕球
   case '170':{
    base();
    const u=s(.05,.8,t),x=150+48*sin(2*Math.PI*u),y=199-33*abs(sin(2*Math.PI*u)),v=sin(Math.PI*u);
    const q=ellipse(x,y,small?13:10);
    fill(q,white,v);stroke(q,'#ffc841',small?5:3,v);
    around(x,y,9*u,1,1,()=>stroke('M'+(x-5)+' '+y+'q5 -5 10 0 M'+x+' '+(y-5)+'q-4 5 0 10','#03538d',3,v));
    const p=s(.69,.96,t);
    stroke(ellipse(150,199,32+17*p),gold,small?6:4,sin(p*Math.PI));
    break;
   }

   // Atlanta United FC · 金门来球
   case '18418':

    {
    const {G,R,L,O}=auV2();let x=150-51*cos(Math.PI*G),y=182-91*sin(Math.PI*G);L('M104 181L150 81L196 181','#ffe8ae',5);O(x,y,23,'#b82038',opacity,G*8);R(181,178,33,gold,.2,5,.35)
    ;break;
   }
   // Austin FC · 满树新芽
   case '20906':
    {
    const {X}=auV2();for(let [i,[x,y,d]]of [[62,144,-1],[238,144,1],[98,111,-1],[201,111,1],[150,103,-1],[150,103,1]].entries()){let u=swell(.03+i*.048,.32+i*.05,.70+i*.054);X(x,y,1,-.48+d*(.21+.5*u),'#98ed58',u*(i>3?.75:.93))}
    ;break;
   }
   // CF Montréal · 百合凝露
   case '9720':
    {
    const {S,U}=auV2();let u=s(.06,.5,t);U(150,105+89*u,0,opacity,()=>{fill('M0 -30Q-33 4 0 15Q33 4 0 -30','#197aff');fill(ellipse(-6,-1,4),white)});for(let i of [-1,1]){let v=s(.41,.94,t);S(150+i*45*v,194-38*sin(v*3.14),20,'#89eaff',sin(v*3.14),4,v)}
    ;break;
   }
   // Charlotte FC · 女王城加冕
   case '21300':
    {
    const {F,M}=auV2();M('M86 120L105 120L125 94L151 109L176 94L199 120H214L192 208H108Z',150,154,0,-17,-6,0,[149,89]);for(let i=0;i<4;i++){let g=swell(.15+i*.08,.37+i*.08,.68+i*.08);around(150,154-17*F,-.105*F,1,1,()=>fill(ellipse(122+i*18.6,174-17*F,8),gold,g))}
    ;break;
   }
   // Chicago Fire FC · 六角火种
   case '182':
    {
    const {F,P,E,A}=auV2();E(150,151,29,0,0,88,.36,white);A(150,151,32,6,'#ff791d',P,.47+F*1.54);
    ;break;
   }
   // Colorado Rapids · 雪峰弹射
   case '184':
    {
    const {E,R,L}=auV2();fill(ellipse(151,174,17.8),sample(150,193));E(151,173.5,15.7,0,-28,102,.17,-1);L('M137 188L110 172 M164 188L192 172','#72ceff',5);R(151,194,34,'#193d5c',.06,10,.26)
    ;break;
   }
   // Columbus Crew · 机员焊接
   case '183':
    {
    const {P,G,A,Q,U}=auV2();U(212-29*P,129,3.9*G,opacity,()=>{for(let i=0;i<8;i++){c.rotate(TAU/8);fill(Q(-5,-29,10,15),gold)}stroke(ellipse(0,0,16),gold,12)});A(183,128,28,3,'#ff9d24',swell(.28,.54,.81),-.67,1.3)
    ;break;
   }
   // D.C. United · 三星列阵
   case '193':
    {
    const {M,E,T,L}=auV2();for(let i of [-1,0,1]){let u=T(abs(i)*.08),x=150+i*39;E(x,173,12,i*17,i?-13:-27,i*36,.42,'#000',u);L('M'+x+' 174l'+(i*14*u)+' '+((i?-11:-22)*u),'#ff283b',3,max(0,u)*.6)}
    ;break;
   }
   // FC Cincinnati · 剑锋破空
   case '18267':
    {
    const {P,M,S,C}=auV2();M('M220 155V121L224 115L229 121V155Z',224,155,0,0,39,0,[236,122]);C(224,155,47,-1.65,-1.64+.89*P,'#224fde',6);S(224+32*P,111+9*P,15,white,P,4)
    ;break;
   }
   // FC Dallas · 孤星骑手
   case '185':
    {
    const {H,E,L}=auV2();let u=s(.1,.65,t),x=150+59*sin(3.14*u),y=87+136*u;stroke(ellipse(x,y,33+12*sin(u*3.14)),white,6,opacity);L('M264 113Q269 192 '+x+' '+(y-33),white,5,opacity);E(147,234,21,0,-9,28,.24,[148,210],H)
    ;break;
   }
   // Houston Dynamo FC · 发电回路
   case '6077':
    {
    const {M,D,J}=auV2();M('M142 231H165L165 249L147 265L139 250Z',151,248,0,-1,-9,.36,sample(126,240));J('M126 166V87H87L86 77',126,'#ffb41d',9);J('M184 165V116H126V68',155,'#ff9812',9,.035);D(128,83,19,gold,swell(.56,.74,.93));
    ;break;
   }
   // Inter Miami CF · 双鹭日出
   case '20232':
    {
    const {P,U,C}=auV2();let y=135-12*P;fill(ellipse(150,y,14*P),'#ff99bc');for(let i=0;i<7;i++)U(150,y,3.4+i*.434,P,()=>fill('M15 -3L25 0L15 3Z','#ffacd1'));for(let i of [-1,1]){let u=s(.15,.86,t);C(150+i*40,119,14+20*u,.88,2.5,'#ff94c1',5,sin(3.14*u))}
    ;break;
   }
   // LA Galaxy · 银河小行星
   case '187':
    {
    const {G,L}=auV2();around(150,94,-.37,1,1,()=>{let p=new Path2D();p.ellipse(150,94,76,33,0,TAU*G-1.84,TAU*G);L(p,'#fed946',9,opacity);fill(ellipse(150+76*cos(TAU*G),94+33*sin(TAU*G),13),white,opacity)})
    ;break;
   }
   // LAFC · 金羽出鞘
   case '18966':
    {
    const {U}=auV2();for(let i=0;i<4;i++){let v=swell(.03+i*.08,.33+i*.08,.68+i*.08);let x=86+i*7,y=74+i*25;U(x,y,0,1,()=>{fill('M0 2l'+(-38*v)+' '+(-20*v)+'l10 18L1 19Z','#ebc580',v);stroke('M0 1L45 45','#ffe2ad',3,v)})}
    ;break;
   }
   // Minnesota United FC · 北星领航
   case '17362':
    {
    const {F,E,U}=auV2();E(102,56,21,-22,-11,78,.3,null,F);for(let i=0;i<3;i++){let u=swell(.04+i*.09,.39+i*.09,.77+i*.09);U(186+i*17-14*u,98+i*24-60*u,.3+i*.2,u,()=>{fill('M0 17Q-23 -7 0 -41Q14 -20 0 17',i===1?'#7dd2ff':white);stroke('M0 12V-21','#387894',3)})}
    ;break;
   }
   // Nashville SC · 录音棚推子
   case '18986':
    {
    const {M,Q,L}=auV2();for(let [i,x] of [82,104,194,216].entries()){let y=112+sin(t*10+1.45*i)*(i%3===0?27:44)*power;fill(Q(x-13,y-9,26,18),'#100a31',opacity);L('M'+(x-9)+' '+y+'h18',white,4,opacity)}
    ;break;
   }
   // New England Revolution · 纽结穿梭
   case '189':
    {
    const {G,C}=auV2();for(let [i,x,y]of [[0,150,114],[1,188,150],[2,150,186],[3,112,150]]){let u=swell(.02+i*.09,.29+i*.09,.66+i*.1),j=TAU*G+i*1.57;C(x,y,44,j-1.5,j,'#fa3040',10,u);fill(ellipse(x+44*cos(j),y+44*sin(j),8),white,u)}
    ;break;
   }
   // New York City FC · 地铁换乘
   case '17606':
    {
    const {G,M,R,L}=auV2();for(let i of [-1,1]){let x=150+i*(G-.5)*122,y=137+i*(G-.5)*111;L('M'+(x-i*32)+' '+(y-i*29)+'L'+x+' '+y,'#fc6428',8,opacity);fill(ellipse(x,y,9),white,opacity)}R(150,137,59,'#ff6a26',.17,5);
    ;break;
   }
   // Orlando City SC · 太阳狮怒吼
   case '12011':
    {
    const {P,A,C}=auV2();A(150,113,86,11,'#ffdd64',P*.79,3.33,2.79);for(let i of [0,.11,.22]){let q=s(.1+i,.76+i,t);C(150,141,12+52*q,.44,2.7,'#ffe499',7,sin(q*3.14))}
    ;break;
   }
   // Philadelphia Union · 响尾蛇出信
   case '10739':
    {
    const {M,L,U,C}=auV2();let v=(swell(.065,.32,.49)+swell(.47,.66,.89));U(123,150,-.17*v,v,()=>L('M0 0L-35 4L-52 -7 M-35 4L-51 17','#ff4c40',6,v));for(let i of [0,1])C(191,190,11+14*i,-.88,.9,gold,6,v);fill(ellipse(136,145,6),gold,v)
    ;break;
   }
   // Portland Timbers · 斧刃落木
   case '9723':
    {
    const {M,A}=auV2();let u=key(0,0,.28,-.18,.51,1,.71,-.06,1,0);M('M70 35Q150 60 229 35Q244 70 229 106Q152 69 70 106Q55 70 70 35Z',150,89,0,1,10,0,[67,130],u);A(235,109,9,4,'#ffcf30',swell(.39,.56,.86),-.7,1.45)
    ;break;
   }
   // Real Salt Lake · 王冠接球
   case '4771':
    {
    const {P,E,D,L}=auV2();let x=150+72*sin(2.28*P),y=132+72*cos(2.28*P);E(150,205,25,x-150,y-205,160*P,.16*P,[151,238],1);let arc=new Path2D();arc.arc(150,132,72,Math.PI/2-2.28*P,Math.PI/2);L(arc,'#ffc329',4,P*.72);D(x,y,16,gold,swell(.45,.54,.72));
    ;break;
   }
   // Red Bull New York · 红牛挑球
   case '190':
    {
    const {H,P,G,E,S,C}=auV2();E(150,114,25,0,0,113,.22,[151,145],H);for(let i of [-1,1]){let j=i<0?Math.PI:0;C(150,115,42,j-.88*P,j+.88*P,'#ffab17',7,P);S(150+i*42,108,13,'#ffc645',max(0,H),4,1.4*G)}
    ;break;
   }
   // San Diego FC · 镜头快门
   case '22529':
    {
    const {P,G,C}=auV2();around(150,177,TAU/6*G,1,1,()=>{clip(ellipse(150,177,77),base)});clip(ellipse(150,177,23),base);C(150,177,28,0,TAU,'#53c9fc',6,P)
    ;break;
   }
   // San Jose Earthquakes · 断层震波
   case '191':
    {
    const {P,R,U}=auV2();for(let i of [-1,1])U(150,176,i<0?3.14:0,P,()=>{stroke('M25 0H42L52 -26L63 21L73 -3H91','#64d2ff',6)});R(149,179,72,white,.06,28,.69)
    ;break;
   }
   // Seattle Sounders FC · 太空针塔发报
   case '9726':
    {
    const {R,L}=auV2();let y=207-166*s(.02,.5,t);fill(ellipse(150,y,11),'#deff7b',opacity);L('M150 '+y+'v45','#44d78c',6,opacity);for(let i of [0,.14])R(150,57,87,'#edfaff',i+.04,7,.28)
    ;break;
   }
   // Sporting Kansas City · 蓝河汇流
   case '186':
    {
    const {R}=auV2();for(let [i,[x,y,d,j]] of [[46,111,84,-23],[43,153,101,-30],[50,185,95,-30],[63,212,83,-27],[83,235,65,-22],[124,256,26,0]].entries()){let v=swell(.01+i*.065,.32+i*.065,.66+i*.065);save(()=>{c.translate(x,y);c.rotate(j*.01745);fill('M0 -8H'+(d*v)+'l14 8l-14 8H0Z','#66cfff',v)})}R(164,149,56,white,.18,14);
    ;break;
   }
   // St. Louis CITY SC · 拱门快车
   case '21812':
    {
    const {G,J,Q}=auV2();let x=47+142*G,y=186-352*G+248*G*G;J('M45 192Q134 -12 190 90',210,'#f887a8',14);save(()=>{c.translate(x,y);c.rotate(Math.atan2(-352+496*G,142));for(let i=0;i<3;i++){fill(Q(-i*19-8,-8,16,16),white,opacity);fill(Q(-i*19-4,-6,8,6),'#08133b',opacity)}});
    ;break;
   }
   // Toronto FC · 枫叶旋舞
   case '7318':
    {
    const {U}=auV2();for(let i of [-1,0,1]){let q=s(.04+.085*(i+1),.79+.08*(i+1),t),v=sin(Math.PI*q);U(150+i*104*q,46+96*q-44*v,i*q*1.56,v,()=>{let leaf='M0 -27L8 -10L16 -14L13 1L27 -5L23 7L28 10L6 19L0 16L-6 19L-28 10L-23 7L-27 -5L-13 1L-16 -14L-8 -10Z';stroke(leaf,white,5);fill(leaf,'#e52434');stroke('M0 4V27','#af1d32',4)})}
    ;break;
   }
   // Vancouver Whitecaps · 双峰雪崩
   case '9727':
    {
    const {L}=auV2();for(let i of [-1,1]){let u=s(.08,.87,t),x=150+i*54*u,y=31+84*u;L('M150 30L'+x+' '+y,'#84d1ff',9,opacity);L('M150 270L'+x+' '+(300-y),white,7,opacity);fill(ellipse(x,y,14),'#b6efff',opacity);fill(ellipse(x,300-y,11),white,opacity)}
    ;break;
   }
   // AGF · 双塔报晓
   case '7853':
    {
    const {H,P,G,M,L,S,U}=auV2();U(128,127-18*P,-.6*P,P,()=>fill('M3 -17A18 18 0 1 0 17 6A15 15 0 1 1 3 -17',gold));S(175,126-15*H,23,gold,max(0,H),7,G);for(let i=0;i<3;i++){let u=swell(.15+i*.1,.41+i*.1,.74+i*.1);L('M'+(149-44*u)+' '+(222+i*7)+'q11 -6 22 0t22 0t22 0t22 0','#1eaff7',4,u)}
    ;break;
   }
   // Ajax Amsterdam · 盔缨迎风
   case '139':
    {
    const {U}=auV2();for(let i=0;i<3;i++){let u=swell(.04+i*.085,.39+i*.085,.72+i*.085);U(177+i*7,89+i*11,-.61*u+i*.09,u,()=>fill('M0 0Q29 -36 72 -10L89 -14Q71 7 52 -2Q35 -13 0 8Z',i===1?'#95192f':'#ef283f'))}
    ;break;
   }
   // Borac Banja Luka · 斜线送球
   case '20710':
    {
    const {M,L}=auV2();let q=new Path2D();q.ellipse(90.6,89.4,40,22,-.79,0,TAU);M(q,90.6,89.4,38,-20,27,0,[142,80]);L('M65 114L88 100M77 122L111 105','#ffcb4e',5)
    ;break;
   }
   // Braga · 城门齐开
   case '2994':
    {
    const {P,M,D}=auV2();for(let x of [102,194]){save(()=>{c.translate(x,224);c.scale(P,P);fill('M-7 0V-24A7 7 0 0 1 7 -24V0Z','#ffdb67');fill('M-7 0H7L20 16H-20Z','#fff6b5',.66)});spot(x,221,30,'#ffb600',P)}for(let i=0;i<5;i++)D(49+50*i,32+5*(i-2)**2,16,gold,swell(.07+i*.06,.35+i*.06,.68+i*.06));
    ;break;
   }
   // CSKA Sofia · 群星归位
   case '10834':
    {
    const {M,E,T}=auV2();M('M150 86L163 125L205 125L171 151L184 188L150 165L117 188L129 151L95 125L137 125Z',150,144,0,0,72,-.08,white);for(let [i,x] of [86,150,214].entries())E(x,36,22,0,18,25,.13,null,T(i*.08))
    ;break;
   }
   // Egnatia · 麦穗带球
   case '21943':
    {
    const {H,P,E,L,X}=auV2();E(197,130,20,-36,-38,-141,.18,[202,149]);L('M188 133L211 150 M195 124L216 138','#68dc73',4);X(118,82,1,-1.2,'#55b853',max(0,H)*.92);X(118,82,1,.24,'#9bd354',P*.8)
    ;break;
   }
   // F.C. København · 蓝狮回声
   case '909':
    {
    const {H,C}=auV2();for(let i=0;i<3;i++){let v=s(.12+.095*i,.72+.095*i,t);C(97,196,14+64*v,2.57,3.79,i===1?'#77cfff':['#2451a9',white],7,sin(v*Math.PI))}C(150,149,117,1.91,2.91,'#fc3958',10,max(0,H))
    ;break;
   }
   // FC Lugano · 同心锁芯
   case '7672':
    {
    const {F,E,R}=auV2();E(150,163,59,0,0,52,0,'#000');around(150,163,-1.2*F,1,1,()=>clip(ellipse(150,163,45),base));R(150,163,78,'#60d8ff',.16,18);
    ;break;
   }
   // FC Midtjylland · 红狼吐息
   case '572':
    {
    const {P,L}=auV2();for(let i of [-1,1]){let v=s(.17,.84,t);fill(ellipse(150+i*(48-9*P),132,6,12),gold,P);let q=new Path2D();q.moveTo(150+i*11,202);q.bezierCurveTo(150+i*31,220,150+i*(45+26*v),193,150+i*(28+34*v),182);L(q,white,10,sin(v*3.14))}
    ;break;
   }
   // FC Nordsjælland · 猎豹拨球
   case '3101':
    {
    const {M,U,C}=auV2();let u=key(0,0,.13,-.08,.47,1,.66,.62,.79,.76,1,0),x=210+27*u,y=150+17*u-9*sin(u*3.14);fill(ellipse(210,150,18.8),sample(240,150));U(x,y,2.8*u,1,()=>{let q=ellipse(0,0,17);fill(q,'#ffc516');clip(q,()=>fill('M-13 -3L-9 -10L0 -7L0 1L-7 4Z M6 7L14 4L18 12L11 18L5 14Z M7 -16L14 -10L18 -2L9 -3Z','#a50231'))});clip('M211 130L227 128L236 135L237 151L221 148Z',base);C(236,150,36,.95,2.17,gold,5,swell(.34,.54,.73))
    ;break;
   }
   // FC Thun · 山谷流星
   case '3024':
    {
    const {E,D,L}=auV2();E(125,162,28,36,26,52,-.09,0);L('M99 143L144 173',gold,7);D(163,189,21,'#fffbbb',swell(.36,.55,.75));
    ;break;
   }
   // FC Twente · 白马踏星
   case '152':
    {
    const {S,C}=auV2();for(let i=0;i<3;i++){let d=i*.1,v=s(.08+d,.7+d,t),x=95-34*v+i*16,y=110+74*v+i*5;C(x,y,13,-.42,3.55,gold,7,sin(v*3.14));S(x-14,y-16,13,white,sin(v*3.14),4,v)}
    ;break;
   }
   // Hajduk Split · 棋盘翻色
   case '489':
    {
    const {Q}=auV2();clip(ellipse(150,149,90),()=>{for(let j=0;j<5;j++)for(let i=0;i<5;i++){let d=(i+j)*.045,p=swell(.045+d,.26+d,.62+d);let x=60+36*i,y=59+36*j;fill(Q(x,y,36,36),'#123e94',sin(Math.PI*p)*.82);fill(Q(x+18*(1-p),y,36*p,36),(i+j)%2===0?'#ee1836':white,p)}});
    ;break;
   }
   // Heart of Midlothian · 石心双拍
   case '262':
    {
    const {E,R}=auV2();let beat=swell(.04,.25,.46)+.88*swell(.38,.59,.88);E(150,148,21,0,0,28,.64,'#f8a124',beat*power);for(let d of [0,.24])R(150,148,90,'#ffa52e',d,20);
    ;break;
   }
   // Inter D'Escaldes · 蓝色折返
   case '20703':
    {
    const {J,Q}=auV2();for(let [i,x] of [169,215,261].entries()){let g=swell(.05+i*.11,.30+i*.11,.65+i*.11);fill(Q(x-11,42,23,(180-44*i)*g),'#37b9ff',g)}J('M145 233L79 170V150H134M134 109H50',256,'#36cfff',9,.06);
    ;break;
   }
   // KAA Gent · 羽冠逐风
   case '3611':
    {
    const {P,G,S,U}=auV2();for(let i=0;i<3;i++){let v=s(.03+i*.084,.78+i*.085,t);U(123-71*v,83+31*i-39*v,-1.24-i*.24,sin(Math.PI*v),()=>{fill('M0 24Q-25 -3 0 -43Q20 -8 0 24Z',i===1?white:'#49a6ff');stroke('M0 28V-34','#124789',3)})}S(183,123,20,'#1572ce',P,7,G*2)
    ;break;
   }
   // Kairat Almaty · 朝阳出山
   case '2528':
    {
    const {P,G,A,O}=auV2();clip('M78 135L149 23L223 135Q149 162 78 135',()=>{let y=138-39*P;fill(ellipse(150,y,29),'#ffb515',P);A(150,y,30,11,'#ffe565',P,3.27,2.89);O(150,y,23,'#161306',P,G*3.6)})
    ;break;
   }
   // Kauno Zalgiris · 橙门开球
   case '20028':
    {
    const {P,G,O,U}=auV2();O(150,217-76*G,24,'#141414',swell(.07,.39,.89),-5*G);for(let i of [-1,1])U(150+i*(25+39*P),149,i<0?3.14:0,P,()=>fill('M0 -19L20 0L0 19L-9 19L9 0L-9 -19Z',white))
    ;break;
   }
   // KuPS Kuopio · 昼夜翻球
   case '8169':
    {
    const {F,P,C}=auV2();clip(ellipse(150,194,65.5),()=>{around(150,194,Math.PI*F,1,1,()=>{base();fill('M127 243H174V264H127Z','#241f20')});clip('M126 243H175V263H126Z',base)});C(150,194,63,2.7+F*3.14,4.2+F*3.14,'#ffcf16',4,P)
    ;break;
   }
   // Lincoln Red Imps · 双角点火
   case '17856':
    {
    const {H,P,G,Y}=auV2();for(let i of [-1,1]){Y(150+i*15,130,.32*i,'#ef3517',max(0,i>0?H:P)*.87);fill(ellipse(150+i*(18+31*G),100-48*G,6),gold,opacity)}
    ;break;
   }
   // Mjällby AIF · 麦穗接力
   case '20301':
    {
    const {H,G,E,U}=auV2();E(150,108,29,0,0,88,.06,'#171212',H);for(let i of [-1,1]){let g=2.62*G,x=150-i*105*sin(g),y=141+105*cos(g);U(x,y,i*g+1.57,opacity,()=>{fill(ellipse(0,0,10,20),'#fff5a5');stroke('M0 -10V10','#ffaf11',4)})}
    ;break;
   }
   // Pafos · 海风扬帆
   case '22281':
    {
    const {G,M,L}=auV2();clip('M194 102H245V177L210 203L190 189Z',()=>{let x=244-65*G,y=143+7*sin(TAU*G);save(()=>{c.translate(x,y);c.globalAlpha=opacity;fill('M0 -33L-22 -1H-1Z M4 -22V-1H16Z M-26 4H21L11 13H-17Z',white);L('M-39 17Q-23 9 -7 17T25 17','#0a5c90',5,opacity)})});L('M59 134Q74 126 91 135','#fff7b1',6);
    ;break;
   }
   // Panathinaikos · 叶尖接露
   case '443':
    {
    const {M,T}=auV2();M(ellipse(150,149,79),150,177,0,0,-10,0,white);for(let i of [-1,1]){let u=max(0,T(i>0?.12:0));fill(ellipse(150+i*(102-41*u),194-50*u,11),gold,u)}
    ;break;
   }
   // Red Star Belgrade · 红星托举
   case '2290':
    {
    const {H,P,M,Q,S}=auV2();for(let i of [-1,1])M(Q(150+(i<0?-55:0),2,55,56),150+i*27,30,24*i,4,33*i,.07,null,H);S(150,149-49*P,49,'#ff5a28',P,5,P*1.256);S(150,149-49*P,30,gold,P,5,P*1.256)
    ;break;
   }
   // Riga FC · 冰蓝凝视
   case '19246':
    {
    const {H,P,M,L}=auV2();for(let i of [-1,1]){let x=150+i*20;spot(x,137,28,'#27bcff',P);let q=new Path2D();q.moveTo(x-i*9,143);q.lineTo(x-i*5,129);q.lineTo(x+i*15,123);q.lineTo(x+i*7,136);fill(q,'#95faff',P);L('M'+(150+i*68)+' 164L'+(150+i*52)+' 145L'+(150+i*64)+' 119','#53d7ff',5,max(0,H))}
    ;break;
   }
   // Sint-Truidense · 双鹰共鸣
   case '936':
    {
    const {H,C,N}=auV2();for(let i of [-1,1]){let j=i<0?3.14:0;for(let d of [0,.12]){let u=s(.03+d,.78+d,t);C(150+i*56,50,8+29*u,j-.88,j+.88,'#218bff',6,sin(u*3.14))}for(let n of [0,1,2])N(150+i*(49+n*10),137-n*8,-1.57+.36*i,46,'#f5c72c',4,max(0,H))}
    ;break;
   }
   // SK Brann · 双翼喷焰
   case '620':
    {
    const {P,G,U}=auV2();for(let i of [-1,1]){U(150+i*(41+54*G),150+i*22,1.57*i,P,()=>{fill('M0 -76Q20 -26 0 16Q-23 -18 -18 -50L-9 -38Z','#ec2419');fill('M0 -46Q7 -21 1 6Q-10 -15 0 -46Z',gold)})}
    ;break;
   }
   // Trabzonspor · 乘浪回旋
   case '997':
    {
    const {G,E,C}=auV2();E(156,54,29,28,10,110,0,[124,47]);C(154,196,59,1.3+4*G,3+4*G,white,8,opacity);C(164,187,34,3+4*G,4.3+4*G,'#9ae9ff',6,opacity)
    ;break;
   }
   // Universitatea Craiova · 剑狮颠球
   case '8089':
    {
    const {H,E,L,C}=auV2();E(164,188,14,19,-35,124,.22,[159,208]);C(164,146,36,-1.43,.27,'#8dfaff',5,max(0,H));L('M155 202L148 214M168 203L172 216',white,4)
    ;break;
   }
   // Anderlecht · 王冠接印
   case '441':
    {
    const {H,M,S,C}=auV2();for(let i of [-1,1]){let v=s(.04,.59,t);C(150+i*(67-51*v),105,25,0,TAU,i<0?'#4e38bf':gold,8,opacity)}S(150,98,24,gold,max(0,H),4);M('M122 35H178V65L166 76L148 78L132 76L122 65Z',150,56,0,-15,0,0,null,H)
    ;break;
   }
   // Ararat-Armenia · 双峰日出
   case '20024':
    {
    const {P,G,A}=auV2();clip('M78 129Q86 42 150 47Q213 45 221 132L177 85L125 138L98 112Z',()=>{let y=146-69*P;spot(135,y,69,'#ff8318',P);fill(ellipse(135,y,28),'#fcb42b',P);A(135,y,30,11,'#ffdf69',P,G)});
    ;break;
   }
   // AZ Alkmaar · 红白接力
   case '140':
    {
    const {G,M,U}=auV2();for(let i of [-1,1]){let x=150+i*(218*G-109),y=150-i*(69*G-34.5);U(x,y,-.305,opacity,()=>{let col=i>0?white:'#ee182f';stroke('M-21 0H21','#151515',17);stroke('M-21 0H21',col,12);fill(ellipse(i*21,0,7),gold)})}clip('M57 193L104 101H198L215 135L201 168H226L242 198H138L129 180H116L107 198Z',base)
    ;break;
   }
   // Benfica · 金鹰展翼
   case '1929':
    {
    const {M,U}=auV2();let v=key(0,0,.16,-.3,.36,.96,.53,.66,.67,1,.92,-.04,1,0)*power;M('M8 16H108L132 49L131 80H47L7 33Z',132,61,1,0,12,0,null,v);M('M171 47L204 13H296V50L246 84H181L174 73Z',175,61,-1,0,-12,0,null,v);for(let i of [-1,1]){let u=s(.09,.81,t);U(150+i*(56+41*u),75-15*u,-.32*i,opacity,()=>{fill('M-37 -5L37 0L-25 6Z','#ffe07d')})}
    ;break;
   }
   // Besiktas · 月牙摘星
   case '1895':
    {
    const {F,P,E,S}=auV2();E(150,127,13.5,0,-9,72,.22,[168,128]);S(150,127-9*F,17,gold,P,5,Math.PI+1.26*F);for(let i of [-1,1])for(let h of [0,.13]){let u=s(.16+h,.75+h,t);S(150+i*(10+28*sin(u*2.4)),124+58*u,small?16:12,gold,sin(u*3.14),4,u)}
    ;break;
   }
   // Celtic · 四叶风轮
   case '256':
    {
    const {P,E}=auV2();E(150,149,79,0,0,84,.025,white);for(let i=0;i<4;i++){let a=i*1.571+P*1.46,r=49+22*P;fill(ellipse(150+r*cos(a),149+r*sin(a),7),gold,P)}
    ;break;
   }
   // Dinamo Zagreb · 棋格入网
   case '597':
    {
    const {R,Q,O}=auV2();let v=s(.09,.59,t),z=swell(.035,.31,.87),x=98+100*v,y=93+116*v-32*sin(v*3.142);save(()=>{c.translate(x,y);c.rotate(v*3.14);c.globalAlpha=z;fill(Q(-20,-20,40,40),'#ed2337',1-v);O(0,0,18,'#e12532',v,v*3)});R(199,209,37,white,.18,5);
    ;break;
   }
   // Ferencvaros · 金星接球
   case '622':
    {
    const {E,T,S}=auV2();for(let [i,[x,y]] of [[101,44],[150,30],[199,44]].entries()){let u=T(i*.06);E(x,y,20,(1-i)*7,i===1?-12:11,36*(1-i),i===1?.3:.16,0,u);S(x+(1-i)*7*u,y+(i===1?-12:11)*u,19,'#ffdf46',max(0,u),5,.64*u*(1-i))}
    ;break;
   }
   // Hapoel Be'er · 火炬点燃
   case '13083':
    {
    const {H,S,Y}=auV2();Y(179,116,-.23,'#ff4111');for(let i=0;i<3;i++){let u=s(.1+i*.083,.78+i*.09,t);fill(ellipse(179-33*u+8*sin(u*6.28),95-66*u,6),gold,sin(u*3.14))}S(150,30,23,'#ffe152',max(0,H))
    ;break;
   }
   // Jagiellonia Bialystok · 弯钩弹球
   case '11505':
    {
    const {P,G,O,C}=auV2();let x=97+85*G,y=182+44*sin(3.14*G)-84*G*G;O(x,y,22,'#19141a',opacity,7*G);C(144,186,47,.34,2.73,gold,5,P)
    ;break;
   }
   // Lech Poznan · 银翼起飞
   case '2990':
    {
    const {P,G,M,L,U}=auV2();let y=195-115*G;U(150,y,0,opacity,()=>{stroke('M0 -36L8 -8L42 13L40 19L8 10L5 26L13 34H-13L-5 26L-8 10L-40 19L-42 13L-8 -8Z','#25478d',5);fill('M0 -36L8 -8L42 13L40 19L8 10L5 26L13 34H-13L-5 26L-8 10L-40 19L-42 13L-8 -8Z',white)});for(let i of [-1,1])L('M'+(150+i*18)+' '+(y+20)+'v'+45*P,'#84e3ff',6)
    ;break;
   }
   // Levski Sofia · 山口穿球
   case '490':
    {
    const {G,M,L,O}=auV2();let x=39+222*G,y=193-18*sin(G*Math.PI);L('M'+(x-39)+' '+(y+4)+'L'+x+' '+y,gold,6);O(x,y,17,'#ed8820',swell(.05,.46,.95),7*G);clip('M73 210L131 89H168L226 210H195L149 120L104 210Z',base)
    ;break;
   }
   // Lillestrom · 黑金对开
   case '987':
    {
    const {P}=auV2();clip(ellipse(150,150,112),()=>{for(let i of [-1,1]){let y=150+i*(140-68*P);fill(ellipse(150,y,116,32),'#0a1118',P);stroke(ellipse(150,y,116,32),'#ffa807',6,P)}})
    ;break;
   }
   // NEC Nijmegen · 双鹰对鸣
   case '147':
    {
    const {C}=auV2();for(let i of [-1,1])for(let n of [0,.12]){let v=s((i<0?.04:.22)+n,(i<0?.69:.85)+n,t),a=i<0?Math.PI:0;C(150+i*90,94,5+38*v,a-.94,a+.94,i<0?'#ff403a':'#04ac69',6,sin(v*3.14))}
    ;break;
   }
   // NK Celje · 城下盘球
   case '3362':
    {
    const {F,G,S}=auV2();around(150,150,1.885*F,1,1,()=>clip(ellipse(150,150,59.5),base));for(let [i,x] of [111,150,189].entries()){let v=swell(.10+.1*i,.31+.1*i,.62+.1*i);S(x,i===1?229:219,24,gold,v,7,.32*G)}
    ;break;
   }
   // OFI Crete · 三枚套环
   case '1010':
    {
    const {G,C}=auV2();for(let [i,[x,y,r]] of [[88,182,33],[147,127,33],[200,72,36]].entries()){let v=swell(.015+.133*i,.26+.135*i,.63+.138*i);C(x,y,r+14*(1-v),G*4,G*4+5.67,'#56bdff',7,v);if(i<2)fill(ellipse(x+44,y-11,10),gold,v)}
    ;break;
   }
   // Olympiacos · 月桂加冕
   case '435':
    {
    const {X}=auV2();for(let [i,[x,y]] of [[103,108],[149,95],[194,124]].entries()){let u=swell(.04+.089*i,.33+.11*i,.71+.11*i);X(x,y,1,-1.2+i*.44,'#fab12f',u);fill(ellipse(x,y,10*u),'#fce589',u)}
    ;break;
   }
   // Omonia Nicosia · 双星灌溉
   case '617':
    {
    const {U,X}=auV2();for(let i of [-1,1]){let v=s(i===1?.17:.06,i===1?.61:.5,t);let x=150+i*(31+11*v);U(x,37+96*v,0,sin(v*3.14),()=>fill('M0 -20Q-23 12 0 15Q23 12 0 -20',gold));let u=swell(.32,.6,.93);X(150+i*42,137,1,-.51+.73*i,'#ffe085',u)}
    ;break;
   }
   // RB Salzburg · 双牛传球
   case '2790':
    {
    const {P,E,Q}=auV2();let v=key(0,0,.23,-1,.61,1,1,0);clip(ellipse(150,112,26.4),()=>{fill(Q(120,82,60,60),white);fill(ellipse(150,143,54),sample(151,152))});stroke(ellipse(150,115,26.4,24),sample(151,152),1);E(150,112,26,v*31,v*v*20-6*P,-96*v,.02,-1,1);
    ;break;
   }
   // SK Sturm Graz · 黑白旗接力
   case '3746':
    {
    const {O}=auV2();for(let i=0;i<3;i++){let u=s(.02+i*.085,.78+i*.09,t),x=(i?114:145)+(i?102:68)*u,y=(i?123+i*24:100)-24*u-3*sin(TAU*u);O(x,y,15,'#121620',sin(3.14*u),6*u)}
    ;break;
   }
   // Sparta Prague · 三色起跑灯
   case '433':
    {
    const {M,S,Z}=auV2();for(let i of [-1,0,1]){let d=(i+1)*.103,v=swell(.03+d,.31+d,.7+d);save(()=>{c.translate(150,177);c.rotate(-i*.491);fill('M-21 90Q0 95 21 90L26 '+(106+17*v)+'Q0 '+(114+18*v)+' -26 '+(106+17*v)+'Z',['#409bff','#ffcc29','#f92f48'][i+1],v)});S(150+i*52,i===0?33:47,28,'#ffe581',v,5,.4*i)}
    ;break;
   }
   // Torreense · 双塔星旗
   case '21615':
    {
    const {F,S,U}=auV2();for(let i of [-1,1]){let u=swell(i>0?.20:.06,i>0?.54:.39,i>0?.88:.77);S(150+i*52,122,24,'#ffcd53',u,8,.66*F);U(150+i*52,154-17*u,i*.08,u,()=>{stroke('M0 24V-6',gold,4);let q='M0 -7L'+(i*30)+' 2L0 13Z';stroke(q,gold,3);fill(q,i>0?'#1e5f9c':'#a72c43')})}
    ;break;
   }
   // Union St.-Gilloise · 双环交锁
   case '5807':
    {
    const {P,G,S,C}=auV2();for(let i of [-1,1]){let j=i<0?TAU*G-3.14:3.14-TAU*G+3.14,x=150+i*40,col=i<0?'#548cff':'#ffce00';C(x,200,78,j-1.05,j,col,11,opacity);fill(ellipse(x+78*cos(j),200+78*sin(j),15),col,opacity)}S(150,133,19,white,P,4)
    ;break;
   }
   // Viktoria Plzen · 弧线入角
   case '11706':
    {
    const {P,E,J}=auV2();let x=133+127*P-42*P*P,y=238-71*P*P;fill(ellipse(134,237,39.3),sample(164,211));clip('M93 243Q103 267 133 276L128 284L90 264Z',base);J('M133 238Q195 238 216 165',128,white,6);E(134,237,38.4,x-133,y-238,154*P,-.35*P,-1,1);
    ;break;
   }
   // AEK Athens · 双头鹰拔剑
   case '887':
    {
    const {H,P,M,S,U}=auV2();U(92-8*P,179-12*P,-.61,P,()=>{fill('M-7 0V-54L0 -74L7 -54V0Z','#1d191b');fill('M0 -65L4 -50L4 -4H0Z','#c5deef');stroke('M-16 -6H16','#1c1920',6)});S(46,110,19,white,max(0,H),4)
    ;break;
   }
   // Bodo/Glimt · 北极光绕场
   case '2980':
    {
    const {G,M,J}=auV2();clip(ellipse(150,150,124),()=>{for(let i=0;i<9;i++){let u=swell(.012+i*.046,.24+i*.046,.61+i*.046),x=52+25*i,y=98+12*sin(i*.88+G*5);let g=c.createLinearGradient(x,y,x,y-65);g.addColorStop(0,'#40ffb3');g.addColorStop(1,'#05ceff00');fill('M'+x+' '+y+'l-10 -73h22l5 68Z',g,u*.92)}for(let i=0;i<3;i++)J('M53 '+(115-i*14)+'Q140 '+(45-i*14)+' 242 '+(82-i*12),208,'#50ffc7',6,i*.04)});
    ;break;
   }
   // Club Brugge · 蓝黑百叶窗
   case '570':
    {
    const {M,Q,L}=auV2();clip(ellipse(150,182,53),()=>{save(()=>{c.translate(150,182);c.rotate(-Math.PI/4);for(let i of [-1,0,1]){let v=swell(.05+(i+1)*.12,.38+(i+1)*.12,.75+(i+1)*.12);fill(Q(-59,i*37-15,118,30),'#010101',v);fill(Q(-57,i*37-9,114,18*abs(1-2*v)),'#12a6ea',v);L('M-60 '+(i*37)+'h120',gold,3,v*(1-v)*4)}})});
    ;break;
   }
   // FC Porto · 小龙吐焰
   case '437':
    {
    const {P,G,U}=auV2();U(137,33,-.16,(small?1.29:1.13)*P,()=>{fill('M0 0Q-25 3 -57 -17L-44 -4Q-59 0 -71 -3Q-53 22 -5 10Z','#ff5119');fill('M0 4Q-38 5 -49 1Q-31 14 0 8Z',gold)});for(let i=0;i<3;i++)fill(ellipse(100-53*G+i*9,16+i*12,6*P),'#ffbb20')
    ;break;
   }
   // Fenerbahce · 橡叶抽芽
   case '436':
    {
    const {H,X}=auV2();for(let i of [-1,1])X(150,145,1,-.47+i*.85,'#63b13d');X(150,123,1,-.5,'#aae356',max(0,H))
    ;break;
   }
   // Feyenoord Rotterdam · 红白换场
   case '142':
    {
    const {F,D,Q}=auV2();clip(ellipse(150,150,94),()=>{around(150,150,Math.PI*F,1,1,()=>{fill(Q(50,50,100,200),'#db0417');fill(Q(150,50,100,200),white)});fill('M94 86H194L200 119H192Q185 93 159 93H134V145H148Q165 145 165 122H172V171H165Q165 151 148 151H134V199Q134 209 154 209V216H94V209Q110 209 110 199V102Q110 93 94 93Z',sample(121,110))});for(let x of [32,268])D(x,152,14,gold);
    ;break;
   }
   // Galatasaray · 红金交织
   case '432':
    {
    const {G,D,J}=auV2();let a=G*TAU+.55,x=150+66*sin(a),y=151+78*cos(a);J('M184 81C184 32 110 31 119 83C123 114 204 122 196 169',260,'#ff9f08',13);J('M196 171A70 69 0 1 1 131 107',312,'#d92228',13,.09);fill(ellipse(x,y,13),'#ffbd24',opacity);D(x,y,14,white);
    ;break;
   }
   // LASK Linz · 黑白琴键
   case '4411':
    {
    const {H,E,Q}=auV2();for(let i=0;i<4;i++){let x=77+48*i,u=swell(.04+i*.114,.28+i*.114,.61+i*.114);fill(Q(x-12,167,24,43*u),white,u);fill(Q(x-12,166+43*u,24,8),'#e62939',u)}E(150,55,36,0,0,32,.07,white,H);
    ;break;
   }
   // PSV Eindhoven · 三角旗乘风
   case '148':
    {
    const {H,G,M,L,O}=auV2();let x=75+187*G,y=185-39*G;L('M'+(x-51)+' '+(y+10)+'l38 -8','#f1ba33',7,opacity);O(x,y,22,'#d92b33',opacity,G*7);L('M236 116Q254 108 276 115M245 129L280 125','#ecbb57',5,max(0,H))
    ;break;
   }
   // Sabah FK · 猫头鹰睁眼
   case '21922':
    {
    const {P,N}=auV2();for(let i of [-1,1]){let x=150+i*20;fill(ellipse(x,196,13*P,15*P),'#fca635');fill(ellipse(x+7*sin(t*10)*P,196,6*P,11*P),'#1d0c17');fill(ellipse(x+7*sin(t*10)*P-3,191,2*P),white)}for(let i=-2;i<=2;i++)N(150+i*29,60,-1.57+i*.43,28,'#ff994c',5,swell(.06+(i+2)*.08,.29+(i+2)*.08,.64+(i+2)*.08))
    ;break;
   }
   // Shakhtar Donetsk · 矿火出炉
   case '493':
    {
    const {H,A,Y}=auV2();A(150,226,8,6,'#ffba18',swell(.07,.25,.57));for(let i of [-1,1]){let g=s(.13,.53,t);fill(ellipse(150+55*sin(g*3.14)*i,226-117*g,8),gold,sin(g*3.14))}Y(146,126,0,'#ff971a',max(0,H)*1.56)
    ;break;
   }
   // Slavia Prague · 倒星陀螺
   case '494':
    {
    const {H,M,E,Q}=auV2();M(Q(40,45,220,196),150,131,0,0,82,-.09,null);for(let i of [-1,1])E(150+i*24,30,20,i*16,1,i*28,.15,null,H);
    ;break;
   }
   // Slovan Bratislava · 雪峰双轨
   case '521':
    {
    const {P,N}=auV2();for(let i of [-1,1]){let u=s(.06,.85,t),x=150+i*49*sin(Math.PI*u),y=116+78*u-16*sin(2*3.14*u);fill(ellipse(x,y,14),'#68cbff',opacity);fill(ellipse(x-4,y-4,6),white,opacity);N(150,154,i<0?3.14:0,43,white,7,P)}
    ;break;
   }
   // Sporting CP · 金狮爪痕
   case '2250':
    {
    const {U}=auV2();for(let i=0;i<3;i++){let v=s(.05+i*.08,.73+i*.08,t);U(120+i*10,128+i*5,-.08+v*.34,sin(v*3.14),()=>{fill('M0 0Q-30 11 -48 60Q-33 32 0 13Z','#ffbb20');fill(ellipse(-49,67,5),gold)})}
    ;break;
   }
   // Viking FK · 维京长船
   case '510':
    {
    const {G,M,U}=auV2();let x=51+197*G,y=170+4*sin(G*12);U(x,y,-.11*sin(G*12),opacity,()=>{fill('M-43 -5Q-27 7 27 2L47 -12Q39 11 19 13H-19Q-36 9 -43 -5',gold);stroke('M0 2V-47','#7c3015',4);fill('M-23 -46H22Q33 -27 23 -9H-23Q-14 -26 -23 -46',white);fill('M-7 -46H6Q17 -27 7 -9H-6Q3 -27 -7 -46','#ee3531');stroke('M-41 17Q-34 11 -21 17T5 17T31 17','#fee496',4)})
    ;break;
   }

   // Iberia 1999 · 旋翼探猎
   case '20025':{
    const bird=ellipse(150,130,78);
    const dive=power*key(0,0,.20,-.34,.26,-.32,.47,1,.54,.94,.90,-.03,1,0);
    const angle=.326*dive, f=max(0,dive);
    noPart(bird);
    save(()=>{
     c.translate(3*dive,0);
     around(150,130,angle,1,1,()=>{
      clip(bird,base);
      spot(155,80,19,'#fa9317',f*.72);
      fill(ellipse(155,80,3+1.5*f),gold,f);
     });
    });
    for(let i=0;i<2;i++){
     let q=new Path2D();q.arc(150,130,80-8*i,Math.PI*1.03+angle,Math.PI*1.22+angle);
     stroke(q,'#eb8016',small?7:4,swell(.25,.45,.65));
    }
    break;
   }
   // Jablonec · 苹果树结果
   case '7922':{
    const open=power*key(0,0,.13,-.1,.4,1,.58,.96,.87,-.04,1,0);
    const left='M66 54L126 130L123 172L106 173L63 113Z',right='M234 54L174 130L177 172L194 173L237 113Z';
    const crown='M118 11L140 3H160L182 11L150 61Z';
    const mask=new Path2D();mask.rect(0,0,300,300);for(let q of [left,right,crown])mask.addPath(path(q));
    save(()=>{c.clip(mask,'evenodd');base()});
    shifted(left,112,162,-.245*open,1,1);
    shifted(right,188,162,.245*open,1,1);
    save(()=>{c.translate(0,-11*open);clip(crown,base)});
    const u=key(0,0,.15,0,.41,1.08,.56,1,.82,0,1,0)*power;
    if(u>0)save(()=>{
     c.translate(150,62);c.scale(u,u);
     fill('M0 -11C-23 -25 -24 9 -8 15L0 14L8 15C24 9 23 -25 0 -11Z','#e13737');
     fill('M0 -12Q-1 -26 15 -23Q11 -13 0 -12Z','#65b039');
     fill(ellipse(-9,-5,3,4),'#ffdb9d');
    });
    break;
   }

   // Doncaster Rovers · 金剑唤花
   case '279':{

    base();ecTurn(150,194,20.1,.72*swell(.3,.64,.95));
    glint('M121 141L201 67',109,1.27*s(.08,.55,t),small?8:5,'#fff273');
    flash(201,67,18,gold,swell(.31,.49,.67));
    ;break;
   }
   function ecSettle(){
    const x=s(0,.10,t)*s(1,.90,t);if(x<1)save(()=>{c.globalAlpha=1-x;base()})
   }
   function ecLean(at=.46){
    return power*key(0,0,.16,-.12,at,1,at+.1,.93,.86,-.035,1,0)
   }
   function ecFlit(){return power*key(0,0,.17,1,.37,-.56,.57,.87,.79,-.18,1,0)}

   function ecTurn(x,y,r,a,p=0){
    const q=ellipse(x,y,r);
    around(x,y,a,1+p,1+p,()=>clip(q,base));
   }
   function ecGlow(points,ink=gold,r=19){
    points.forEach(([x,y],i)=>{
     const k=points.length===1?.20:.50*i/(points.length-1);
     flash(x,y,r,ink,swell(.06+k,.27+k,.49+k),.12*i);
    });
   }
   function ecWind(x,y,dx,dy,start=.26,end=.84,ink=white){
    const u=s(start,end,t),a=sin(Math.PI*u);
    save(()=>{c.translate(x,y);c.rotate(Math.atan2(dy,dx));c.scale(hypot(dx,dy)/60,1);
     const m=10+50*u,q=new Path2D();q.arc(0,0,m,-.52,.52);
     stroke(q,ink,small?6:3,a);
    });
   }
   function ecWake(x,y,w,ink){
    for(let i=0;i<2;i++){
     const v=s(.1+.17*i,.76+.2*i,t);
     save(()=>{c.translate(x-w*.5+15*(v-.5),y+8*i);c.scale(w/80,1);
      stroke('M0 0q10 -7 20 0t20 0t20 0t20 0',ink,small?5:3,.92*sin(v*Math.PI))});
    }
   }
   function ecSpray(x,y,r,ink,peak=.51,n=6){
    const p=swell(peak-.18,peak,peak+.25),u=s(peak-.19,peak+.19,t);
    for(let j=0;j<n;j++){
     const a=TAU*j/n+.3,dx=cos(a)*r,dy=sin(a)*r;
     const h=.31+.77*u,d=h+.34*p;
     stroke('M'+(x+dx*h)+' '+(y+dy*h)+'L'+(x+dx*d)+' '+(y+dy*d),ink,small?6:3,p);
    }
   }
   function ecPulse(q,x,y,angle,dx,dy,size=0){
    save(()=>{c.translate(dx,dy);shifted(q,x,y,angle,1+size,1+size)});
   }
   // Barnet · 双花会剑
   case '280':{
    const p=ecLean(),n=swell(.32,.62,.94);base();
    ecTurn(92,52,25,.48*p,.11*p);ecTurn(207,52,25,-.52*p,.11*p);
    ecTurn(150,117,21,1.16*n,.12*n);
    flash(150,61,20,gold,swell(.29,.46,.62));
    break;
   }
   // Forest Green Rovers · 双兽拨球
   case '282':{
    const p=eePulse();base();const z=key(0,0,.31,-1,.67,1,.95,0,1,0);ecTurn(150,171,30.6,.96*z);for(let i=0;i<2;i++)ecSpray(120+i*60,160,15,gold,.25+.34*i,4);
    ;break;
   }
   // Yeovil Town · 双杖升旗
   case '284':{
    const p=eePulse();base();for(const i of [0,1]){const x=102+95*i;glint('M'+x+' 205V118',87,1.28*s(.04+.1*i,.44+.12*i,t),5,gold);eeV2Pennant(x,99,'#f6ca26',.14+.11*i)}
    ;break;
   }
   // Stevenage · 盔顶散花
   case '285':{
    const p=eePulse();base();eeV2Leaf(120,42,-51,76,'#d12826',.08,1.15);eeV2Leaf(181,42,52,70,'#ffdd26',.21,1.15);eeBurst(150,41,29,swell(.06,.29,.57),gold,5);
    ;break;
   }
   // Dover Athletic · 白崖海风
   case '293':{
    const p=eePulse();base();const q='M157 53H174V68H157Z';eeV2Lift(q,sample(143,62),159,62,-.14*p,0,-8*p);stroke('M159 67V'+(60-8*p),'#111',2.5);eeV2Wake(149,179,124,'#84e4ff');
    ;break;
   }
   // Luton Town · 脱帽致意
   case '301':{
    const h=ecLean(.49),q='M126 85H180L189 92V100L176 102L169 114.5H126Z';
    base();fill(q,white);ecPulse(q,152,100,-.14*h,-3*h,-6.7*h,.00*h);
    ecSpray(152,106,22,'#ffae29',.35,5);
    ;break;
   }
   // Shrewsbury Town · 狮吼破圈
   case '302':{
    const p=eePulse();base();eeV2Roar(159,174,1.61,73,'#ffda54',.1,3);
    ;break;
   }
   // Rochdale · 蓝羽飘落
   case '303':{
    const p=eePulse();base();eeV2Leaf(114,95,-26,53,'#22498f',.13,1.3);eeV2Leaf(187,99,28,46,'#2e5aad',.23,1.3);glint('M139 113Q168 122 148 137',47,s(.05,.57,t)*1.33,5,ice);
    ;break;
   }
   // Mansfield Town · 白鹿吐息
   case '304':{
    const p=eePulse();base();eeV2Plumes(78,99,-1,'#fffceb',.08);eeV2Plumes(77,101,-1,white,.32);eeV2Roar(75,99,3.23,52,'#fffdd1',.12,2);
    ;break;
   }
   // Plymouth Argyle · 五月花破浪
   case '307':{
    const v=power*key(0,0,.19,-.35,.52,1,.72,.63,1,0),q='M82 91L104 94L118 47H187L199 119H222L228 132L220 146L196 158L172 189H83L72 133Z';
    base();fill(q,sample(90,83));
    ecPulse(q,151,158,-.039*v,5*v,-6*v);
    ecWake(144,174,110,'#cbfdee');break;
   }
   // Bristol Rovers · 海盗扬刀
   case '308':{
    const p=eePulse();base();eeV2Lift('M198 36L263 3H290V83H211L198 69Z',0,201,63,-.21*p);ecTurn(146,226,20.2,1.67*p);glint('M202 63Q251 52 271 '+(31-15*p),84,s(.06,.6,t)*1.4,4,ice);
    ;break;
   }
   // Leyton Orient · 飞龙吐焰
   case '309':{
    const p=eePulse();base();eeV2Flare(126,98,.14,.16,'#ff632f',34);eeV2Flare(174,98,.18,Math.PI-.16,'#ff9230',34);ecSpray(150,101,27,gold,.5,6);
    ;break;
   }
   // Oxford United · 金牛喷气
   case '311':{
    const p=eePulse();base();for(const j of [-1,1]){const x=150+j*22;eeV2Plumes(x,260,j,['#c2a12a',white],.18);for(let i=0;i<2;i++){const v=s(.12+i*.1,.7+i*.13,t);lights('M'+x+' 256q'+j*24+' 25 '+j*57+' 5',65,.64,0,v*1.64,small?8:5,['#ae8b13',white],opacity)}}
    ;break;
   }
   // FC Halifax Town · 五星接力
   case '312':{
    const n=ecLean(.55);base();
    const marks=[[100,98],[125,93],[150,91],[176,93],[202,98]];
    ecGlow(marks,gold,18);
    ecTurn(33,170,12,1.53*n,.09*n);ecTurn(269,170,12,-1.53*n,.09*n);
    ;break;
   }
   // Scunthorpe United · 钢花飞溅
   case '313':{
    const p=eePulse();base();glint('M83 167L202 90',144,s(.05,.58,t)*1.3,11.5,'#8beefe');ecSpray(84,162,33,ice,.26,7);ecSpray(272,54,36,'#ff994f',.59,7);
    ;break;
   }
   // York City · 五狮踏印
   case '315':{
    const p=eePulse();base();for(const [i,[x,y]] of [[149,102],[102,134],[193,134],[149,170],[149,213]].entries()){const v=swell(.04+.118*i,.24+.118*i,.47+.118*i);save(()=>{c.globalAlpha*=v;c.translate(x,y-8*(1-v));c.rotate(-.18);const z=small?1.6:1.21;c.scale(z,z);fill(ellipse(0,4,8,6),gold);for(const d of [-1,0,1])fill(ellipse(7*d,-6+abs(d)*2,2.9,4),'#ffec93')})}
    ;break;
   }
   // Kidderminster Harriers · 红鹰开球
   case '319':{
    const p=eePulse();base();ecTurn(149,203,41.7,-1.46*p);eeV2Flight(73,58,-1,'#ff6c67',.07);eeV2Flight(226,58,1,'#ff6c67',.12);
    ;break;
   }
   // Cheltenham Town · 白鸟穿云
   case '320':{
    const p=eePulse();base();eeV2Flight(88,184,-1,ice,.07);lights('M122 139Q96 94 44 73',97,.43,0,1.5*s(.12,.84,t),small?9:7,'#ffe5a4',opacity);
    ;break;
   }
   // Carlisle United · 龙焰点塔
   case '322':{
    const p=eePulse();base();eeV2Flare(116,129,.08,-1.32,'#ff712c',37);eeV2Flare(187,129,.17,-1.94,'#ff7821',37);eeV2Pennant(148,70,'#ffd655',.26);
    ;break;
   }
   // Exeter City · 双翼护剑
   case '324':{
    const p=eePulse();base();for(const i of [-1,1]){const u=s(.12+.075*i,.84+.075*i,t),x=150+106*i+14*i*u,y=127-63*u;save(()=>{c.translate(x,y);c.rotate(i*(.3+3.2*u));c.globalAlpha*=sin(Math.PI*u);fill('M0 -18Q-14 -8 -1 14L1 8L4 12Q12 -7 0 -18Z',white);stroke('M0 -12V18','#a27b66',1.4)})}glint('M150 155V63',92,s(.14,.83,t)*1.31,6,gold);
    ;break;
   }
   // Oldham Athletic · 夜枭转眼
   case '332':{
    const p=eePulse();base();const z=key(0,0,.29,-1,.61,.91,.88,-.08,1,0);for(const x of [138,163]){fill(ellipse(x,38,small?8.2:6.2),gold,.92*opacity);fill(ellipse(x+2.1*z,38,3.3),'#190e10',opacity)}ecSpray(150,184,35,'#7cbcd9',.57,5);;const z2=s(.26,.89,t);stroke(ellipse(150,173,12+19*z2),'#2789df',small?6:3.5,sin(Math.PI*z2))
    ;break;
   }
   // Huddersfield Town · 三星报时
   case '335':{
    const p=eePulse();base();ecGlow([[129,175],[149,165],[170,175]],gold,20);const q=ellipse(150,204,9);fill(q,'#fff5ae',p);for(let i=0;i<2;i++){const h=i?2.1*p:0;stroke('M150 204l'+(sin(h)*9)+' '+(-cos(h)*9),'#162354',2.6,p)}
    ;break;
   }
   // Reading · 金球加冕
   case '338':{
    const p=ecLean(.45);base();ecTurn(150,150,32,1.6*p,.12*p);
    const h=s(.16,.78,t);
    glint('M105 190Q67 74 194 109',175,h*1.35,5,gold);
    flash(194,107,15,gold,swell(.5,.69,.88));break;
   }
   // Colchester United · 金羽飘落
   case '339':{
    const p=eePulse();base();for(const j of [0,1]){const d=j?1:-1,u=s(.03+.14*j,.76+.19*j,t);save(()=>{c.translate(150+d*(59-33*u),181+61*u);c.rotate(d*(.18+2.4*u));c.globalAlpha*=sin(Math.PI*u);const z=small?1.46:1.17;c.scale(z,z);fill('M0 -19Q-16 -7 -2 14L-1 6L2 13Q13 -6 0 -19Z','#ffc82a');stroke('M0 -14V19','#916820',1.6)})}
    ;break;
   }
   // Notts County · 双鹊传球
   case '340':{
    const p=eePulse();base();const v=key(0,0,.25,-1,.64,.89,.94,0,1,0);ecTurn(149,137,26.1,1.24*v);ecSpray(134,111,18,'#fff1ad',.27,4);ecSpray(166,111,18,'#fff1ad',.61,4);
    ;break;
   }
   // Swindon Town · 蒸汽发车
   case '341':{
    const p=ecLean(.46);
    base();const train='M81 37H215V66H81Z';
    fill(train,white);ecPulse(train,150,54,0,-6*p,0);
    for(let j=0;j<3;j++){const u=s(.08+.1*j,.73+.09*j,t);fill(ellipse(97-7*p+28*u,43-22*u,3+5*u),'#6699b8',.82*sin(u*Math.PI))}
    ecTurn(150,151,25.5,-.9*p,.04*p);break;
   }
   // Peterborough United · 双钥交鸣
   case '342':{
    const p=eePulse();base();for(const j of [0,1]){const x=j?183:116,d=j?-1:1;glint('M'+x+' 125l'+(d*48)+' 50',70,s(.03+.07*j,.67+.07*j,t)*1.3,5,gold)}const u=s(.25,.82,t);stroke(ellipse(150,152,6+29*u),'#f5c95b',4,sin(Math.PI*u));ecSpray(150,152,23,gold,.41);
    ;break;
   }
   // Chesterfield · 尖塔升旗
   case '343':{
    const p=eePulse();base();glint('M117 235Q189 151 173 56',202,s(.02,.66,t)*1.32,small?11:6,'#91d3ff');eeV2Pennant(173,72,'#ee3a51',.27);
    ;break;
   }
   // Wycombe Wanderers · 天鹅踏浪
   case '344':{
    const p=eePulse();base();eeV2Wake(145,216,97,'#ffffff');for(let j=0;j<6;j++){const u=s(.04+.05*j,.61+.05*j,t);fill(ellipse(145+(j-2.5)*20*u,219-22*sin(Math.PI*u)+4*u,3.5),white,sin(Math.PI*u))}
    ;break;
   }
   // Tranmere Rovers · 四向开球
   case '345':{
    const p=ecLean(.48);base();ecTurn(150,111,36,1.08*p,.14*p);
    for(const a of [0,1,2,3]){
     const u=s(.16+.08*a,.73+.07*a,t),b=a*TAU/4;
     save(()=>{c.translate(150,111);c.rotate(b);lights('M36 0H98',62,.52,0,u*1.53,small?7:4,'#a8e3ff',sin(Math.PI*u))});
    }
    break;
   }
   // Blackpool · 海风转磨
   case '346':{
    base();const p=ecLean();ecTurn(148,77,13.2,Math.PI*s(.05,.95,t),.09*p);
    ecWake(150,198,79,'#8edfff');
    for(let i=0;i<4;i++){const a=i*TAU/4+Math.PI*s(.05,.95,t);flash(148+17*cos(a),77+17*sin(a),6,'#ffcf8b',swell(.22,.51,.79))}
    ;break;
   }
   // Port Vale · 桂叶护球
   case '348':{
    const p=eePulse();base();ecTurn(150,123,17.6,-1.62*p);eeV2Leaf(55,77,63,65,'#d8aa54',.08);eeV2Leaf(244,77,-63,65,'#deb652',.2);
    ;break;
   }
   // Wigan Athletic · 金冠接叶
   case '350':{
    const p=eePulse();base();for(const i of [-1,0,1])eeV2Leaf(150+27*i,119,-13*i,65,'#3d8a37',.21+.13*i,.93);
    ;break;
   }
   // Cambridge United · 城垛升灯
   case '351':{
    const p=eePulse();base();for(const i of [-1,0,1])fill('M'+(139+37*i)+' 21h22v15h-22Z','#ffae27',swell(.15+i*.13,.43+i*.13,.76+i*.13));glint('M109 122V178Q116 212 136 192',115,s(.25,.78,t)*1.28,8,'#fff4bf');glint('M166 111V193Q190 219 194 182V106',190,s(.34,.89,t)*1.29,8,'#fff4bf');
    ;break;
   }
   // Northampton Town · 城门花开
   case '353':{
    const p=eePulse();base();const n=swell(.14,.49,.91);ecTurn(150,241.7,28.3,.63*swell(.24,.6,.93));fill('M139 185V172Q150 151 161 172V185Z','#fff9c3',n);fill('M139 185H161L194 221H106Z','#ffdb61',.53*n);
    ;break;
   }
   // Leicester City · 狐狸侧耳
   case '375':{
    const p=eePulse();base();for(const d of [-1,1]){eeV2Roar(150+d*47,100,d<0?-2.4:-.74,35,'#c9890b',.15+d*.11,2);const q='M'+(150+12*d)+' 155l'+(15*d)+' -8';stroke(q,'#fcb82c',12,swell(.25,.47,.65));stroke(q,'#193e83',3.6,swell(.29,.47,.65))}
    ;break;
   }
   // Grimsby Town · 鱼群逐船
   case '386':{
    const p=eePulse();base();for(let i=0;i<3;i++){const y=145+i*20.4,q='M163 '+(y-7.5)+'h62v15h-62Z',u=s(.05+.1*i,.71+.11*i,t);eeV2Lift(q,sample(181,134),194,y,0,-4*sin(u*Math.PI));const v=s(.22+.12*i,.69+.12*i,t);stroke(ellipse(166-7*v,y-9*v,small?5:1.6+2.7*v),'#fff0c6',2.8,sin(v*Math.PI))};eeV2Wake(152,117,109,'#a5e3ff',.08)
    ;break;
   }
   // Bradford City · 晨鸡报晓
   case '387':{
    const p=ecLean(.39),q='M94 2H206V90H94Z';noPart(q);
    ecPulse(q,150,87,.18*p,0,-2*p);
    ecWind(114,34,-49,-8,.16,.6,'#ffce60');ecWind(114,34,-67,-8,.35,.83,'#ffce60');
    break;
   }
   // Gillingham · 白马跃起
   case '389':{
    const p=eePulse();base();const q='M152 84H241V145H246V172L230 213L214 218L211 226H193L181 198H153Z';eeV2Lift(q,sample(163,90),206,212,.017*p,-2*p,-11*p);eeV2Plumes(207,207,1,white,.21);
    ;break;
   }
   // Milton Keynes Dons · 红点穿梭
   case '390':{
    const p=ecLean(),m=s(.06,.84,t);
    const q=ellipse(32,115,19.8);
    noPart(q);
    const x=32+35*sin(m*Math.PI),y=115-29*sin(TAU*m);
    ecPulse(q,32,115,0,x-32,y-115,.09*p);
    glint('M112 61L172 109L226 61',148,m*1.35,9,'#ffde79');break;
   }
   // Crewe Alexandra · 金叶托球
   case '396':{
    const p=eePulse();base();ecTurn(150,175,15.2,1.81*p);eeV2Leaf(108,101,24,63,'#edad22',.06,.84);eeV2Leaf(193,95,-24,67,'#edad22',.23,.84);
    ;break;
   }
   // Barnsley · 锻造火花
   case '397':{
    const p=eePulse();base();const q='M242 191L214 245';glint(q,66,s(.03,.56,t)*1.35,8,gold);ecSpray(218,241,28,'#ffcf66',.39,7);ecSpray(217,242,44,'#ff8840',.62,6);
    ;break;
   }
   // Sheffield Wednesday · 夜枭眨眼
   case '399':{
    const p=eePulse();base();const v=key(0,0,.12,0,.31,1,.39,1,.56,0,1,0);for(const x of [135.4,160.5]){const q=ellipse(x,48,small?10.1:8,small?18:16.4);clip(q,()=>{const y=30+20*v;fill('M123 30H172V'+y+'H123Z',white);fill('M123 '+(65-15*v)+'H172V66H123Z',white);stroke('M'+(x-7)+' '+(y-2)+'q7 7 14 0','#241f1b',2.8,v)})}ecTurn(149,224,19.8,.81*swell(.44,.66,.95),.11*swell(.44,.66,.95));;if(small)ecSpray(149,224,27,'#ffca52',.69,5)
    ;break;
   }
   // Stockport County · 城楼开球
   case '400':{
    const p=eePulse();base();eeV2Pennant(150,64,'#1b54ab',.02);ecTurn(165,187,9.9,1.73*swell(.22,.51,.94));ecSpray(166,187,35,'#ffac5e',.57,5);;eeBurst(150,64,31,swell(.16,.38,.64),gold,8);if(small)eeV2Flight(179,182,1,'#e85b35',.23)
    ;break;
   }
   // Walsall · 雨燕俯冲
   case '401':{
    const v=power*key(0,0,.14,-.17,.46,1,.66,.37,.81,.61,1,0);
    base();
    clip('M81 93H264V121L281 170V267L108 275L69 173Z',()=>{
     fill(ellipse(150,150,124),sample(201,235));fill(ellipse(150,150,70),white);
     fill(ellipse(150,150,64.7),'#000');
    });
    const q='M90 102Q108 95 131 109 Q182 '+(73-21*v)+' 258 '+(118-22*v)+' Q161 125 180 160 Q198 186 264 201 Q210 200 217 240 Q151 145 135 196 Q125 227 '+(128-17*v)+' 269Q66 187 102 138Q85 122 90 102Z';
    fill(q,sample(116,158));stroke(q,white,1.8);
    ecSettle();break;
   }
   // Rotherham United · 磨轮带球
   case '402':{
    const p=ecLean(.45);base();
    const mill='M88 63L121 29L150 57L178 29L212 63L183 91L212 118L178 153L149 124L121 153L88 118L116 91Z';
    fill(mill,sample(75,89));stroke(mill,sample(75,89),2);
    fill('M117 125H182L187 155H112Z','#231f20');fill('M121 130H178L182 154H117Z',white);
    ecPulse(mill,149,91,.39*p,0,0);
    ecTurn(149,205,49,-1.13*p,.035*p);ecSettle();break;
   }
   // Aldershot Town · 凤凰腾焰
   case '632':{
    const p=eePulse();base();eeV2Flare(103,200,.06,-2.04,'#f0743f',50);eeV2Flare(193,200,.18,-1.14,'#ff7339',51);for(let j=0;j<3;j++){const u=s(.24+.06*j,.81+.07*j,t);fill(ellipse(115+j*31+9*sin(6*u+j),180-72*u,3.6),'#ffc25d',sin(Math.PI*u))}
    ;break;
   }
   // Altrincham · 麦穗传动
   case '633':{
    const p=eePulse();base();for(const i of [-1,1])for(let j=0;j<3;j++){const u=s(.09+.079*j+(i+1)*.05,.64+.1*j,t),x=148+i*(27+j*4)*(1-.62*u),y=192+29*u;around(x,y,i*(j+4*u),1,1,()=>fill(ellipse(x,y,small?6.8:3.6,small?11:7),'#ffc064',sin(Math.PI*u)))}ecTurn(148,229,17.4,-1.93*swell(.19,.61,.96));
    ;break;
   }
   // Newport County · 双箭入盾
   case '635':{
    const p=ecLean(.42);
    base();const q='M94 93H203V168H94Z';
    for(let j=0;j<2;j++){
     const v=s(.05+.21*j,.66+.21*j,t),l=sin(Math.PI*v);
     const y=103+57*v;
     stroke('M105 '+y+'l44 41 44 -41','#fece51',small?13:9,.83*l);
     flash(149,y+41,11,gold,l);
    }
    ecSpray(150,206,19,'#fdc34c',.65);
    break;
   }
   // Barrow · 蜂箭破风
   case '642':{
    const p=eePulse();base();const q='M67 108H139L147 218H111L98 189H76L58 156Z';eeV2Lift(q,sample(88,113),100,151,0,-3*p,-11*p);for(const x of [124,134])stroke('M'+x+' 196l12 18',white,3,p);
    ;break;
   }
   // Burton Albion · 凌空抽射
   case '2567':{
    const p=eePulse();base();const q=ellipse(197.6,87.7,17.4),v=key(0,0,.21,-.55,.48,1,.59,.92,.93,0,1,0);fill(q,sample(166,81));stroke('M181 80Q199 87 208 103','#17150b',2.6);ecPulse(q,198,88,1.23*v,13*v,-9*v);ecSpray(200,123,20,white,.24);
    ;break;
   }
   // Guiseley · 金十字回旋
   case '2588':{
    const p=ecLean(),q='M68 131H128V108H136V82H166V130H232V194H168V246H129V194H68Z';
    base();const center=ellipse(149,162,82);
    fill(center,sample(113,129));ecPulse(center,149,162,.48*p,0,0,.02*p);
    ecSpray(150,162,75,'#fff1ad',.52,4);break;
   }
   // Crawley Town · 红魔点火
   case '2594':{
    const p=eePulse();base();eeV2Flare(171,162,.09,-1.6,'#ff5127',small?51:44);ecTurn(198,114,17.7,1.98*swell(.17,.56,.96));;if(small)eeV2Flight(206,99,1,white,.21)
    ;break;
   }
   // Boreham Wood · 字母校准
   case '2595':{
    base();const n=power*key(0,0,.18,-.08,.44,1,.75,-.14,1,0);ecTurn(150,150,69,.32*n);const arc=new Path2D();arc.arc(150,150,70,-2.29,4.00);glint(arc,439,1.29*s(.02,.88,t),4,ice);
    ;break;
   }
   // Accrington Stanley · 双球接力
   case '2731':{
    const p=eePulse();base();ecTurn(30,166,8.4,1.85*swell(.04,.29,.67),.14*swell(.04,.29,.67));ecTurn(269,166,8.4,-1.85*swell(.35,.69,.97),.14*swell(.35,.69,.97));ecSpray(30,166,36,white,.3,6);ecSpray(269,166,36,white,.66,6);glint('M127 72Q143 40 166 72',53,1.35*s(.16,.74,t),11,'#9afc98');
    ;break;
   }
   // Bromley · 三鸦齐飞
   case '3129':{
    base();const p=eePulse();for(const [i,x] of [90,152,214].entries()){const v=swell(.03+.13*i,.28+.13*i,.59+.13*i),q='M'+(x-26)+' 98h53v26h-53Z';eeV2Lift(q,white,x,111,.087*v,-2*v,-4*v)}ecTurn(204,57,26,.62*p);
    ;break;
   }
   // Sutton United · 双钥开锁
   case '3231':{
    const p=ecLean(.52);base();
    for(const [x,d] of [[115,-1],[186,1]])ecTurn(x,175,20,d*1.5*p,.09*p);
    ecGlow([[150,138],[150,174],[150,214]],gold,17);break;
   }
   // AFC Wimbledon · 双鹰旋章
   case '3802':{
    const p=eePulse();base();ecTurn(114,122.9,17.4,-1.67*p,.115*p);ecTurn(186.7,122.8,22.15,1.45*p,.09*p);
    ;break;
   }
   // Wealdstone · 三刀一球
   case '3887':{
    const p=eePulse();base();for(let j=0;j<3;j++)glint('M84 '+(142+17*j)+'q29 -11 50 0',52,s(.01+.11*j,.58+.11*j,t)*1.3,small?10:6,'#fff3aa');ecTurn(194,156.8,33.4,1.34*swell(.17,.57,.96));
    ;break;
   }
   // Fleetwood Town · 缆绳入水
   case '3891':{
    const p=ecLean();
    base();
    glint('M149 78Q103 94 153 124Q187 142 144 158Q111 202 156 228',207,1.38*s(.02,.82,t),5,ice);
    eeV2Wake(145,235,116,'#c1f4ff');
    ;break;
   }
   // Eastleigh · 战机拉升
   case '3897':{
    const p=ecLean(.47),blue=sample(179,192);
    const body='M10 132Q10 118 28 115Q45 110 65 113H136V96L117 91L136 85L142 85L150 73L159 85L184 89L164 93V113H242Q290 116 290 132Q290 144 271 149Q239 162 169 165L162 172L155 208Q176 210 177 225L150 237L122 225Q125 209 145 208L139 172L132 165Q69 162 25 148Q10 144 10 132Z';
    const cut='M7 106H116V83L150 73L184 83V106H291V151L211 167L165 172L156 206L180 217V229L150 240L120 229V217L144 205L135 172L83 165L7 151Z';
    noPart(cut);
    clip(cut,()=>{
     fill(ellipse(150,150,125),blue);stroke(ellipse(150,150,118.5),white,3.8);
     stroke(ellipse(150,150,75),white,2);
    });
    ecPulse(body,150,146,.083*p,0,-11*p);
    for(const x of [75,225])lights('M'+x+' 157V213',56,.5,0,1.4*s(.17,.87,t),5,ice,.95*opacity);
    ecSettle();break;
   }
   // Salford City · 雄狮开口
   case '4703':{
    const p=eePulse();base();eeV2Lift('M123 148H177V201H123Z','#000',150,151,0,0,11*p);for(const d of [-1,1])eeV2Roar(150,147,d<0?2.8:.34,77,'#ffb066',.16);
    ;break;
   }
   // AFC Fylde · 港湾风车
   case '13884':{
    const p=s(.05,.94,t),blue='#003e7e';
    base();
    fill('M112 132H164V182H112Z',white);
    fill('M105 126H168V136H105Z',sample(178,130));
    fill('M107 136H161V152L141 147Q119 158 111 153Z',blue);
    fill('M127 190L138 148L145 148L155 190Z',blue);
    const b='M119 130L140 149L161 129L167 134L146 154L166 175L161 181L140 160L121 180L116 174L135 154L114 135Z';
    around(140,154,p*Math.PI*.5,1,1,()=>{stroke(b,white,3);fill(b,blue)});
    ecWake(160,208,108,'#82c8f6');ecSettle();break;
   }
   // Harrogate Town · 白玫瑰迎光
   case '19262':{
    const p=ecLean();
    base();ecTurn(150,149,24,1.255*s(.07,.92,t),.11*p);
    glint('M119 105V173L149 201L180 173V106',220,1.3*s(.11,.87,t),6,'#ffe066');
    ;break;
   }
   // Macclesfield FC · 狮爪扬麦
   case '131494':{
    const p=eePulse();base();for(let j=0;j<6;j++){const v=s(.04+.059*j,.64+.059*j,t),x=89+(j-2)*14*v,y=115-34*sin(v*Math.PI)+56*v;around(x,y,j*.71+v*4,1,1,()=>fill(ellipse(x,y,small?7.9:5.5,small?13.1:10.7),'#f6b025',sin(v*Math.PI)))}
    ;break;
   }
   // Salisbury FC · 双鹰回声
   case '132144':{
    const p=eePulse();base();eeV2Roar(114,133,0,36,'#d49b24',.05);eeV2Roar(186,133,Math.PI,36,'#d49b24',.19);ecGlow([[123,196],[150,210],[177,196]],gold,11);
    ;break;
   }
   // Plymouth Parkway · 林荫大道
   case '132948':{
    base();const p=eePulse();for(const i of [-1,0,1])eeV2Leaf(149+31*i,92,-12*i,54,'#7a5918',.2+i*.1,1.23);for(const d of [-1,1])glint('M'+(150+43*d)+' 220L'+(150+23*d)+' 157',66,1.35*s(.04,.62,t),5,'#fff5b2');
    ;break;
   }
   // Wimborne Town · 双鹊鸣和
   case '133370':{
    const p=eePulse();base();eeV2Roar(90,30,3.12,48,['#2d83a3','#4f9ac0'],.06);eeV2Roar(212,30,.01,48,'#4c9ac4',.28);
    ;break;
   }

   // Caen · 战盔醒目
   case '2927':{
    base();
const q=swell(.08,.37,.8);
fill('M113 131L138 136L128 140ZM187 131L162 136L172 140Z','#ff5727',q);
for(let i of [-1,1]){
 igV2Wind(i<0?'M126 128Q60 83 133 56':'M174 128Q240 83 167 56',137,.04,.69,'#ffb534',6);
 for(let j=0;j<4;j++){const u=s(.24+.06*j,.76+.067*j,t);igV2Pose(150+i*(23+(31+13*j)*u),59-(33+j*4)*sin(3.14*u)+u*19,i*u*3,sin(Math.PI*u),()=>fill('M-5 -10L6 0L0 9L-4 0Z',j%2?gold:'#ff4b27'))}
}
    ;break;
   }
   function frLift(){return power*key(0,0,.14,-.09,.43,1,.54,.95,.83,-.07,1,0)}
   function frBeat(){return power*key(0,0,.21,1,.38,-.25,.58,.84,.75,-.12,1,0)}
   function frMove(q,x,y,angle,dx=0,dy=0,z=1){
    save(()=>{c.translate(dx,dy);shifted(q,x,y,angle,z,z)});
   }

   function frArc(x,y,r,start,end,col,v,w=4){
    const q=new Path2D();q.arc(x,y,r,start,end);
    stroke(q,col,w*(small?1.5:1),v);
   }
   function frDot(x,y,u,col,r=4){
    const a=sin(Math.PI*u);
    fill(ellipse(x,y,r*(small?1.46:1)*a),col,a);
   }
   function frBounce(q,x,y,dx,dy,rot,bg,zoom=0){
    fill(q,bg);frMove(q,x,y,rot,dx,dy,1+zoom);
   }
   // SC Amiens · 独角交锋
   case '3335':{
    base();
for(let i of [-1,1]){
 const u=s(.01,.59,t);
 igV2Pose(150+i*58,41,i*.82,swell(.05,.5,.88),()=>{stroke('M0 0V'+(84*u),gold,5);c.translate(0,84*u);fill('M-10 -8L0 20L10 -8L0 -2Z',i<0?'#0084d6':'#f9bc49')});
}
igV2Star(150,94,18,3*t,gold,swell(.3,.51,.85));
    ;break;
   }
   // Valenciennes · 天鹅留白
   case '6732':{
    base();
for(let j=0;j<3;j++){
 const u=s(.03+.1*j,.79+.1*j,t),x=201-(113+j*16)*u,y=62+59*u*u-18*sin(Math.PI*u)+j*9;
 igV2Seed(x,y,-u*2-.7*j,white,sin(Math.PI*u),1);
}
igV2Wind('M200 55Q122 18 66 96',174,.02,.87,'#ffe098',4,.52);
    ;break;
   }
   // Concarneau · 锚下潮涌
   case '7718':{
    base();
for(let i of [-1,1]){
 igV2Wind('M'+(150+i*105)+' 183Q'+(150+i*68)+' 141 150 207',153,.015,.78,white,6);
 for(let j=0;j<3;j++){const u=s(.05+j*.124,.74+j*.12,t);stroke(ellipse(150+i*(20+9*sin(u*8+j)),221-121*u,7+j),'#9ff8ff',4,sin(Math.PI*u))}
}
igV2Ripple(150,243,65,.14,.92,'#65d6ff');
    ;break;
   }
   // US Quevilly · 双色结盟
   case '7721':{
    base();
for(const i of [-1,1]){
 const u=swell(.02,.48,.96),x=150+i*(47-32*u),y=189-79*u;
 stroke(ellipse(x,y,25),i<0?'#a0162c':'#713612',12,u);
 stroke(ellipse(x,y,25),i<0?white:'#ffdc15',7,u);
}
igV2Arc(135,110,25,-.43,1.4,white,7,swell(.39,.48,.56));
    ;break;
   }
   // Chateaubriant · 凌空挑球
   case '7729':{
    base();
    const r=s(.11,.88,t),v=sin(Math.PI*r)*power,x=220+7*v,y=196-58*v;
    const q=ellipse(220,196,14.8);
    fill(ellipse(220,196,16.6),white);
    stroke('M203 202l7 -6','#111111',5,opacity);
    frMove(q,220,196,-2.5*v,x-220,y-196);
    for(let j=0;j<2;j++)stroke('M'+(x-6+13*j)+' '+(y+22)+'v'+16*v,'#536886',small?5:3,v);
    break;
   }
   // Nimes · 鳄口咬合
   case '7730':{
    base();
const u=key(0,0,.2,.44,.37,1,.49,.41,.63,.82,.89,0,1,0);
for(let j=0;j<7;j++)for(let i of [-1,1]){
 const x=93+21*j+(i<0?9:0),y=i<0?81-12*u:57+8*u;
 igV2Pose(x,y,i<0?Math.PI:0,opacity,()=>{const p='M-8 -3H8L0 10Z';fill(p,white);stroke(p,'#ed1421',2)});
}
fill(ellipse(114,35,5),'#fdd418',swell(.38,.61,.88));
    ;break;
   }
   // Bayonne · 扬帆顺风
   case '7733':{
    base();
igV2Wind('M112 113C216 160 268 64 222 71Q194 78 219 95',191,.02,.73,'#1387c2',7,.59);
igV2Wind('M157 183Q300 172 261 121Q243 110 233 127',169,.17,.91,'#3268bc',5,.56);
for(let j=0;j<4;j++)igV2Ripple(81+j*43,190-j*4,29,.29+j*.087,.72+j*.086,white);
    ;break;
   }
   // Rouen · 羔羊举旗
   case '9009':{
    base();
const u=swell(.04,.48,.96);
igV2Pose(151,110,.14*sin(10*t),u,()=>{stroke('M0 0V-64',gold,4);fill('M0 -66H54L37 -49L54 -32H0Z','#ec1929');stroke('M0 -66H54L37 -49L54 -32H0Z',white,2);stroke('M18 -60V-38M7 -49H29',white,4)});
for(let i=-1;i<=1;i++){const v=s(.05+.07*(i+1),.73+.09*(i+1),t);igV2Seed(150+i*46*(1-v)+49*v,50-28*sin(Math.PI*v),v*4,gold,sin(Math.PI*v))}
    ;break;
   }
   // Epinal · 城门守旗
   case '9010':{
    base();
const u=swell(.01,.4,.87);
igV2Pose(150,48-35*u,-.08,u,()=>{stroke('M0 36V-13',gold,4);fill('M0 -12L51 1L0 15Z','#ffcc24');fill('M9 -6L31 1L9 7Z','#2065bb')});
igV2Wind('M139 60C30 86 265 159 187 200',256,.06,.9,'#ffec8f',5,.31);
igV2Wind('M161 60C270 86 35 159 113 200',256,.11,.95,white,5,.31);
    ;break;
   }
   // Versailles 78 · 日耀凡尔赛
   case '10675':{
    base();
    const q=ellipse(150,203,30.5),r=frLift();
    shifted(q,150,203,.99*r,1,1);
    const u=swell(.12,.51,.89);
    for(let j=0;j<11;j++){
     const a=(1+j/10)*Math.PI,v=42+18*u*(j%2?1:.67);
     stroke('M'+(150+31*cos(a))+' '+(99+31*sin(a))+'L'+(150+v*cos(a))+' '+(99+v*sin(a)),j%2?gold:'#fff1b9',small?5:3,u);
    }
    spot(150,95,49,gold,u*.74);
    break;
   }
   // St-Ouen L'Aumone · 绿巷穿球
   case '10689':{
    base();
const x=key(0,150,.23,150,.41,87,.63,203,.82,150,1,150),y=key(0,40,.26,144,.68,144,.96,250,1,250);
igV2Wind('M150 48V144H86H208L150 161V252',437,.03,.98,'#ffb638',6,.21);
igV2Ball(x,y,17,9*t,opacity,'#186736');
    ;break;
   }
   // FC Chambly · 蓝条打拍
   case '11880':{
    base();
    clip(ellipse(150,150,87),()=>{
     for(let j=0;j<5;j++){
      const u=swell(.105*j,.21+.116*j,.49+.12*j),x=64+j*37.5;
      const y=62+46*u,z=242-47*u;
      fill('M'+x+' 55h20V'+y+'h-20Z M'+x+' 245h20V'+z+'h-20Z','#171714',u);
      for(let v of [y,z])stroke('M'+x+' '+v+'h19','#59d4ff',small?6:4,u);
     }
    });
    break;
   }
   // Bourg-Peronnas · 朱羽凌空
   case '11895':{
    base();
const u=s(.02,.93,t);
igV2Wind('M61 130C137 -32 251 42 232 122',262,.01,.95,'#ff5c55',6,.36);
igV2Seed(61+178*u,126-97*sin(Math.PI*u),u*5,'#ff1767',opacity,1);
igV2Seed(54+142*u,127-75*sin(Math.PI*u),u*5-.9,'#ff8640',opacity,1);
    ;break;
   }
   // Sablé FC · 城门开球
   case '12957':{
    base();
igV2Turn(ellipse(150,202,34),150,202,s(.09,.94,t)*TAU);
for(let i of [-1,1])igV2Pose(150+i*35,66-21*swell(.05,.4,.89),i*.17,opacity,()=>{stroke('M0 23V-26','#266e9c',4);fill('M0 -27L'+i*32+' -15L0 -4Z','#e22a44')});
igV2Wind('M53 180Q150 98 247 180',217,.03,.89,'#ffcc51',6,.64);
    ;break;
   }
   // Pontarlier · 塔前高球
   case '14439':{
    base();
    const u=s(.13,.91,t),v=sin(Math.PI*u)*power,x=211-103*v,y=210-103*v+38*v*v;
    const bg=sample(214,193);
    fill(ellipse(211,210,6.5),bg);
    stroke('M211 210Q'+(211-44*v)+' '+(210-54*v)+' '+x+' '+y,'#ffed91',small?9:3,v*.72);
    fill(ellipse(x,y,5+6*v),'#ffdb19');
    flash(x,y,12,gold,swell(.37,.51,.7));
    break;
   }
   // Bressuire · 飞翼彗星
   case '16925':{
    base();
const u=s(.01,.95,t),x=222+100*sin(Math.PI*u)-193*u*u,y=86+154*sin(u*1.71);
igV2Wind('M221 87C360 181 184 283 28 246',375,.02,.93,'#fff196',8,.37);
igV2Star(x,y,18,6*u,gold,opacity);
igV2Turn(ellipse(145,174,17.6),145,174,u*TAU);
    ;break;
   }
   // Orléans · 黄蜂筑巢
   case '17483':{
    base();
for(let j=0;j<5;j++){const u=swell(.07*j,.25+j*.073,.64+j*.079);igV2Pose(89+26*j,133+14*(j%2),0,u,()=>{const p='M0 -17L15 -8V8L0 17L-15 8V-8Z';fill(p,'#f8b119');stroke(p,'#47240e',4)})}
igV2Turn(ellipse(180,239,18.5),180,239,TAU*s(.16,.94,t));
    ;break;
   }
   // Anglet Genets · 金雀花盛开
   case '17621':{
    base();
for(let i=0;i<3;i++){
 const q=swell(.02+i*.11,.35+i*.095,.76+i*.11),x=101+i*48,y=162-i*19;
 for(let j=0;j<5;j++){const a=j*TAU/5+q*.8;igV2Seed(x+(12+13*(1-q))*cos(a),y+(12+13*(1-q))*sin(a),a+.46,'#ffdf1a',q)}
 fill(ellipse(x,y,6),'#c67017',q);
}
    ;break;
   }
   // US Marseille Endoume · 双重光环
   case '17623':{
    base();
    for(const [x,y,start] of [[145,77,.05],[185,99,.24]]){
     const v=s(start,start+.69,t),r=22+7*v;
     frArc(x,y,r,3.1,6.33,'#f9cf58',sin(Math.PI*v),4);
     for(let j=0;j<5;j++){
      const a=(1+j/4)*Math.PI,b=r+9;
      stroke('M'+(x+b*cos(a))+' '+(y+b*sin(a))+'l'+9*cos(a)+' '+9*sin(a),gold,small?6:3,sin(Math.PI*v));
     }
    }
    break;
   }
   // Racing Besancon · 隼翼俯冲
   case '18064':{
    base();
for(const i of [-1,1])for(let j=0;j<3;j++){
 const u=s(.025+j*.106,.78+j*.092,t);
 igV2Seed(150+i*(111-113*u*u),112+j*23+108*u,.55+i*(1.2+.93*u),j===1?'#ff7545':'#c41223',sin(Math.PI*u),1);
 igV2Wind('M'+(150+i*105)+' '+(120+j*20)+'Q'+(150+i*98)+' 216 150 243',159,.08*j,.78+.097*j,j===1?white:'#ef1627',4,.37);
}
    ;break;
   }
   // FC Fleury 91 · 双狮捧冠
   case '18400':{
    base();
const u=s(.05,.92,t),y=147-u*111;
igV2Pose(150,y,.21*sin(TAU*u),opacity,()=>{fill('M-23 -10L-11 1L0 -16L11 1L23 -10L18 13H-18Z',gold);stroke('M-18 7H18','#a22f16',3);fill(ellipse(0,0,4),white)});
for(let i of [-1,1])igV2Wind('M150 150Q'+(150+i*71)+' 98 150 34',143,.05,.88,gold,4,.43);
    ;break;
   }
   // Saint-Pryvé Saint Hilaire · 蓝河传球
   case '19386':{
    base();
igV2Turn(ellipse(183,248,15.5),183,248,TAU*s(.01,.87,t));
for(let j=0;j<3;j++){
 igV2Wind('M13 155Q51 143 111 159',103,.02+j*.11,.58+j*.11,white,7,.43);
 igV2Wind('M180 137Q238 138 287 118',112,.23+j*.1,.78+j*.1,'#97efff',7,.43);
}
    ;break;
   }
   // FC Limonest · 王者狮吼
   case '19388':{
    base();
for(let j=0;j<3;j++){
 const u=s(.01+j*.13,.69+j*.13,t);
 igV2Arc(200,198,12+52*u,-.88,.59,'#0067a6',7,sin(Math.PI*u));
 igV2Pose(97+j*53,52-22*sin(Math.PI*u),Math.PI*u,sin(Math.PI*u),()=>{fill('M0 -12L11 0L0 12L-11 0Z','#13bbee');stroke('M0 -12L11 0L0 12L-11 0Z','#004085',2)});
}
    ;break;
   }
   // ES Thaon · 殿前凌空
   case '21303':{
    base();
const u=s(.03,.89,t);
igV2Ball(163+82*u,214-86*sin(Math.PI*u)-22*u,16,8*u,opacity,'#0f378a');
igV2Wind('M162 213Q211 27 246 192',201,.04,.94,gold,7,.31);
    ;break;
   }
   // AS Cannes · 红龙吐焰
   case '21306':{
    base();
for(let i=0;i<3;i++){
 const u=s(.07*i,.72+.12*i,t);
 igV2Pose(124-39*u,134-9*i,.4-i*.36,sin(Math.PI*u),()=>{
  fill('M24 0Q-2 -28 -19 -9L-38 -23L-27 -4L-48 0Q-16 29 24 0Z',i===1?'#ef3922':'#fe8227');fill('M18 2L-23 -6L-8 7Z','#ffd451');
 });
 fill(ellipse(115-(59+5*i)*u,121-32*sin(u*Math.PI)-i*8,5),'#e84229',sin(Math.PI*u));
}
    ;break;
   }
   // La Tamponnaise · 双球旋流
   case '21769':{
    base();
igV2Wind('M112 51C46 154 208 200 228 71',247,.03,.91,'#f8ffff',7,.5);igV2Wind('M128 54C186 9 266 96 205 135',180,.02,.94,'#0069be',8,.66);
igV2Wind('M74 75C-47 189 203 229 265 65',364,.04,.93,'#99efff',9,.44);
for(let i=0;i<4;i++){const u=s(.23+.08*i,.74+i*.08,t);igV2Seed(199+(43+12*i)*u,121-74*sin(Math.PI*u)-24*u,3*u,'#27a7df',sin(Math.PI*u),2)}
    ;break;
   }
   // Lannion · 三彩折返
   case '21772':{
    base();
igV2Turn(ellipse(193,75,35),193,75,TAU*s(.23,.96,t));
for(let i=0;i<3;i++)igV2Wind('M78 '+(88+i*9)+'L106 '+(118+i*8)+'Q137 '+(76+i*8)+' 158 '+(69+i*8),121,.074*i,.71+.13*i,['#ff312b','#fff432','#00b4ef'][i],7,.59);
    ;break;
   }
   // Racing Club de France · 蓝白罗盘
   case '22139':{
    base();
const u=s(.08,.82,t);
for(let i=0;i<4;i++)igV2Pose(187,163,(i+u)*Math.PI/2,opacity,()=>{fill('M0 -43L9 -20L0 -25L-9 -20Z','#2674a8');stroke('M-4 -32L0 -43L4 -32',white,2)});
igV2Arc(187,163,47,-1.57,-1.57+TAU*u,'#008acc',4,opacity);
    ;break;
   }
   // Les Ulis · 圣火接力
   case '134085':{
    base();
for(let i of [-1,1]){
 const x=150+88*i;
 for(let j=0;j<3;j++){const u=s(.04+j*.09+.05*i,.74+j*.09+.05*i,t);igV2Pose(x+9*sin(11*u+j),151-88*u,.34*sin(9*u+j),sin(Math.PI*u),()=>{fill('M1 -27Q-21 6 -2 14Q18 12 7 -9L4 -3Z',j%2?'#feb21a':'#ff6429');fill('M0 -7Q-8 9 0 10Q8 5 0 -7Z','#fff491')})}
 igV2Star(150+i*81,42,16,TAU*t,gold,swell(.34,.65,.96));
}
    ;break;
   }
   // Saint-Pierre Milizac · 黄蓝分球
   case '134087':{
    base();
    const r=frLift();
    const q=ellipse(150,186,24.4);

    for(let j=0;j<3;j++){
     const v=s(.035+j*.16,.67+j*.14,t),x=150+73*v;
     for(let side of [-1,1]){
      const start=side<0?150-74*v:x;
      stroke('M'+start+' 186h'+(-side*23),white,small?9:5,sin(v*Math.PI));
     }
    }
    shifted(q,150,186,r*2.22,1,1);
    break;
   }
   // St Paul en Jarez · 拱门庆典
   case '134089':{
    base();
for(let i of [-1,1])igV2Wind('M'+(150+i*76)+' 234Q'+(150+i*76)+' 131 150 133',161,.05,.93,'#5acaff',6,.69);
for(let j=-1;j<=1;j++){const u=swell(.07+.082*(j+1),.4+.083*(j+1),.8+.08*(j+1));igV2Star(150+j*41,180+14*abs(j)-50*u,15,2*(1-u),gold,u)}
    ;break;
   }
   // Union Cosnoise · 三鸭戏水
   case '134092':{
    base();
for(const [x,y,j] of [[117,143,0],[185,143,1],[151,187,2]]){
 igV2Ripple(x,y,31,.04+j*.12,.68+j*.14,white);
 igV2Ripple(x,y,22,.13+j*.12,.75+j*.12,'#73cefa');
 const u=s(.04+j*.12,.7+j*.13,t);igV2Seed(x-24*u,y-34*sin(Math.PI*u),u*3,'#7ddaff',sin(Math.PI*u),2);
}
    ;break;
   }
   // Pays de Saint-Omer · 黑白节拍
   case '134101':{
    base();
for(let i=0;i<3;i++)for(let j of [-1,1]){
 const u=s(.04+.09*i+.043*j,.73+.087*i+.047*j,t);
 igV2Pose(97+i*64,166-i*11+j*(52+48*sin(Math.PI*u)),.25*sin(TAU*u),sin(Math.PI*u),()=>{
  fill(ellipse(-5,6,10,7),i===1?'#49bdfa':white);
  stroke('M4 6V-16L17 -10',i===1?'#49bdfa':white,5);
 });
}
    ;break;
   }
   // Castanet · 小将踩单车
   case '134106':{
    base();
    const u=s(.07,.89,t),n=sin(Math.PI*u),k=2*Math.PI*u,x=154+26*sin(k),y=127+24*n;
    fill(ellipse(154,127,8),sample(144,126));
    fill(ellipse(x,y,7+5*n),'#f7ce0c');
    frArc(x,y,14,.24+k,3.54+k,white,n,5);
    frArc(154,128,26,1.01+k,2.47+k,'#f4dd4c',n,5);
    const v=sin(k)*power;
    stroke('M148 98l'+(-7+11*v)+' '+(19+4*v),gold,5,n);
    break;
   }
   // Oberlauterbach · 弧线搓球
   case '134120':{
    base();
    const q=ellipse(192,195,34),r=frLift();
    const v=s(.07,.91,t);
    shifted(q,192,195,r*2.45,1,1);
    const n=sin(Math.PI*v);
    for(let j=0;j<2;j++)frArc(192,195,40+j*9,2.34+j*1.6+v*3.01,3.37+j*1.6+v*3.01,j?'#ffe19e':white,n,4);
    break;
   }
   // Reipertswiller · 斧尖木屑
   case '134129':{
    base();
igV2Wind('M128 14Q68 22 37 99',129,.02,.58,'#febb41',10,.72);
igV2Wind('M133 23Q65 34 52 104',123,.11,.68,white,5,.65);
for(let i=0;i<7;i++){const u=s(.17+.04*i,.71+.04*i,t);igV2Pose(48+(i*15-45)*u,91+31*u-(37+i*5)*sin(Math.PI*u),u*i*2,sin(Math.PI*u),()=>fill('M-9 -3L-1 -9L12 6L0 4Z',i%2?'#c08043':'#ffcf60'))}
    ;break;
   }
   // Riviera · 海岸日轮
   case '134135':{
    base();
    const v=frLift();
    const q=ellipse(149,90,20);
    shifted(q,149,90,1.54*v,1,1);
    for(let j=0;j<8;j++){
     const a=Math.PI*.25*j+v*1.54;
     stroke('M'+(149+13*cos(a))+' '+(90+13*sin(a))+'l'+10*v*cos(a)+' '+10*v*sin(a),gold,small?6:3,v);
    }
    {
     for(let j=0;j<2;j++){
      const p=s(.19+.13*j,.78+.13*j,t);
      lights('M85 '+(211+j*14)+'q34 21 65 5t68 1',143,.46,0,p*1.46,small?7:4,'#49d6ff',sin(Math.PI*p));
     }
    }
    break;
   }
   // Stade Bordelais · 狮爪连颠
   case '134148':{
    base();
    const u=s(.03,.91,t),v=power*abs(sin(Math.PI*u*2)),r=u>.5?.62:1;
    const q=ellipse(206,202,14.6);
    frBounce(q,206,202,6*v,-29*v*r,3.9*sin(Math.PI*u),white);
    const p=swell(.33,.5,.68);
    for(let side of [-1,1])stroke('M206 215l'+side*24*p+' '+(7*p),'#c58a2e',small?8:5,p);
    flash(206,215,small?14:9,gold,p);
    break;
   }

   default:choreograph();
  }
  c.restore();
};
