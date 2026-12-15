class FieldGpsGate {
 constructor(){this.reset()}
 reset(){this.first=-1;this.last=-1;this.count=0}
 sample(d,a,r,fix,now){if(![d,a,r,fix,now].every(Number.isFinite)||d<0||a<=0||r<10||r>80||a>Math.min(15,r/2)||fix<0||now<fix||now-fix>5000){this.reset();return 'BAD_FIX'}if(d+a>r){this.reset();return 'OUTSIDE'}if(this.last>=0&&fix<=this.last)return 'WAIT';if(this.last<0||fix-this.last>3500){this.first=fix;this.count=0}this.last=fix;this.count++;return this.count>=3&&fix-this.first>=5000?'ARRIVED':'WAIT'}
}
if(typeof module!=='undefined')module.exports=FieldGpsGate;
