'use strict';

// Build-time subset of the Canvas path API used by the club designs.
// Coordinates stay local to the original art, including when a part pivots.
class Path2D {
  constructor(data) {
    this.ops = [];
    if (data instanceof Path2D) this.addPath(data);
    else if (data) this.parse(data);
  }

  moveTo(x,y) { this.ops.push([1,x,y]); }
  lineTo(x,y) { this.ops.push([this.ops.length ? 2 : 1,x,y]); }
  quadraticCurveTo(...v) { this.ops.push([3,...v]); }
  bezierCurveTo(...v) { this.ops.push([4,...v]); }
  closePath() { this.ops.push([5]); }
  rect(...v) { this.ops.push([6,...v]); }
  arc(x,y,r,start,end) { this.ellipse(x,y,r,r,0,start,end); }
  ellipse(x,y,w,h,angle,start,end) {
    const turn=2*Math.PI, sweep=end-start;
    this.ops.push(angle===0 && sweep>=turn ? [7,x,y,w,h] :
      [8,x,y,w,h,angle,start,sweep<0 ? turn+sweep : Math.min(sweep,turn)]);
  }
  addPath(path) { this.ops.push(...path.ops); }

  parse(svg) {
    const a=svg.match(/[a-zA-Z]|[-+]?(?:\d*\.)?\d+(?:[eE][+-]?\d+)?/g);
    let i=0, op='', x=0, y=0, sx=0, sy=0, cx=0, cy=0, last;
    while (i<a.length) {
      if (/^[a-zA-Z]$/.test(a[i])) op=a[i++];
      const cmd=op.toUpperCase(), rel=cmd!==op;
      const X=()=>+a[i++]+(rel?x:0), Y=()=>+a[i++]+(rel?y:0);
      switch (cmd) {
        case 'M':
          this.moveTo(sx=x=X(),sy=y=Y());
          op=rel?'l':'L';
          break;
        case 'L': this.lineTo(x=X(),y=Y()); break;
        case 'H': this.lineTo(x=X(),y); break;
        case 'V': this.lineTo(x,y=Y()); break;
        case 'Q': case 'T':
          cx=cmd==='Q'?X():last==='Q'||last==='T'?2*x-cx:x;
          cy=cmd==='Q'?Y():last==='Q'||last==='T'?2*y-cy:y;
          this.quadraticCurveTo(cx,cy,x=X(),y=Y());
          break;
        case 'C': case 'S':
          this.bezierCurveTo(cmd==='C'?X():last==='C'||last==='S'?2*x-cx:x,
            cmd==='C'?Y():last==='C'||last==='S'?2*y-cy:y,cx=X(),cy=Y(),x=X(),y=Y());
          break;
        case 'A': {
          const rx=+a[i++],ry=+a[i++],rot=+a[i++],large=+a[i++],cw=+a[i++];
          if(rot || !(rx>0 && ry>0)) throw Error('Bad arc '+svg);
          const ex=X(),ey=Y(), dx=(ex-x)/rx,dy=(ey-y)/ry, len=Math.hypot(dx,dy);
          const k=Math.sqrt(Math.max(0,1/(len*len)-.25))*(large===cw?-1:1);
          const mx=(x+ex)/2-rx*dy*k, my=(y+ey)/2+ry*dx*k;
          const start=Math.atan2((y-my)/ry,(x-mx)/rx);
          let span=Math.atan2((ey-my)/ry,(ex-mx)/rx)-start;
          if(cw && span<0) span+=2*Math.PI;
          if(!cw && span>0) span-=2*Math.PI;
          this.ops.push([8,mx,my,rx*Math.max(1,len/2),ry*Math.max(1,len/2),0,start,span]);
          x=ex; y=ey;
          break;
        }
        case 'Z': this.closePath(); x=sx; y=sy; op=''; break;
        default: throw Error('Unsupported command '+cmd+' in '+svg);
      }
      last=cmd;
    }
  }
}

// Only the moving tips of lines need a distance along their path. Subdivide
// curves here so the TV draws native quadratic/cubic segments without measuring.
function measure(svg) {
  const points=[];
  let length=0, x=0, y=0, sx=0, sy=0;
  for (let [op,a,b,c,d,e,f] of new Path2D(svg).ops) {
    if(op===1){ sx=a; sy=b; }
    if(op===5){ a=sx; b=sy; op=2; }
    if (op<1 || op>4) throw Error('Cannot measure '+svg);
    const count=op<3?1:32, ox=x, oy=y;
    for (let i=1;i<=count;i++) {
      const t=i/count,u=1-t;
      const value=(p,q,r,s)=>op<3?q:op===3?u*u*p+2*u*t*q+t*t*r:
        u*u*u*p+3*u*u*t*q+3*u*t*t*r+t*t*t*s;
      const nx=value(ox,a,c,e), ny=value(oy,b,d,f);
      if (op!==1) length+=Math.hypot(nx-x,ny-y);
      x=nx; y=ny;
      points.push({x,y,length});
    }
  }
  return {length,at(dist) {
    for(let i=1;i<points.length;i++) {
      const a=points[i-1], b=points[i];
      if(dist<=b.length && b.length>a.length) {
        const t=(dist-a.length)/(b.length-a.length);
        return {x:a.x+t*(b.x-a.x),y:a.y+t*(b.y-a.y)};
      }
    }
    return {x,y};
  }};
}
module.exports={Path2D,measure};
