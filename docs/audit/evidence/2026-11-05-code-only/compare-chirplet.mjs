// Usage: node 2026-11-05-compare.mjs /path/to/nuthatch-desktop
import assert from 'node:assert/strict';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const load = name => import(pathToFileURL(resolve(process.argv[2],name)).href);
const {inputAlignmentOffset}=await load('src/lib/signals/inputAlignment.js');
const {principalSquareRootInto}=await load('src/lib/signals/complexSquareRoot.js');
const {BesselFunctionTerm1D:Bessel}=await load('src/lib/signals/generators/kernels.js');
const {PolarSeparable2D:Polar}=await load('src/lib/signals/generators2d/separable.js');
const {Rectangle2D}=await load('src/lib/signals/generators2d/apertures.js');
const {Signal2D}=await load('src/lib/signals/Signal2D.js');
const offsets=['coordinates','arrays'].map(mode=>inputAlignmentOffset(32,32,false,true,mode));
assert.deepEqual(offsets,[16,0]);
const re=[0],im=[0];principalSquareRootInto([3],[4],re,im);assert.deepEqual([re[0],im[0]],[2,1]);
const bessel=Object.fromEntries(['default','radial'].map(mode=>[mode,Array.from(new Bessel({
  width:4,exponent:1,...(mode==='default'?{}:{argument:mode})}).generate([-2,2]))]));
assert(bessel.default[0]<-.56 && bessel.default[1]>.56 && bessel.radial[0]===bessel.radial[1]);
const polar=[true,false].map(centered=>{
  const radius=Polar.generateRadiusIndices(64,32,centered),angle=Polar.generateAngleIndices(64,32,centered);
  const k=radius.indexOf(0),sample=(x,y)=>[radius[64*y+x],angle[64*y+x]];
  return {centered,radiusZero:[k%64,Math.floor(k/64)],atTopLeft:sample(0,0),atBottomLeft:sample(0,31),atRadiusZero:sample(k%64,Math.floor(k/64))};
});
assert.deepEqual(polar[0].radiusZero,[32,16]);assert.deepEqual(polar[0].atRadiusZero,[0,0]);
assert.deepEqual(polar[1].atTopLeft,[0,90]);assert.deepEqual(polar[1].atBottomLeft,[31,0]);
const s=new Signal2D({dimensionX:64,dimensionY:32,zeroCentered:true,representation:'realImag'});
s.partA={terms:[new Rectangle2D({amplitude:2,width:8,height:4})],combineRule:[1]};
const json=JSON.parse(JSON.stringify(s));
const open=z=>Signal2D.fromJSON(z,term=>new Rectangle2D(term.params));
const expected=Array.from(s.getReal());assert.deepEqual(Array.from(open(json).getReal()),expected);
json.partA.terms[0].params.amplitude=3;
assert.equal(Math.max(...expected),2);assert.equal(Math.max(...open(json).getReal()),3);
console.log(JSON.stringify({offsets,root:[re[0],im[0]],bessel,polar,restoredRectanglePeaks:[2,3]},null,2));
