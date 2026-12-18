// Run from SignalShow-Java, with the Chirplet checkout as the optional argument.
import assert from 'node:assert/strict';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

const source = process.argv[2] ?? '../nuthatch-desktop';
const load = file => import(pathToFileURL(resolve(source, 'src/lib/signals/generators', file)).href);
const { BesselFunctionTerm1D: Bessel } = await load('kernels.js');
const { HannWindowFunctionTerm1D: Hann } = await load('windows.js');

const parameter = (type, name) => type.getParameterMetadata().find(p => p.name === name);
assert.equal(parameter(Hann, 'width').displayName, 'Half Width');
assert.equal(parameter(Hann, 'exponent').default, 2);
assert.equal(parameter(Bessel, 'exponent').multipleOf, .5);
assert.ok(parameter(Hann, 'width').min > 0 && parameter(Bessel, 'width').min > 0);
assert.equal(new Bessel().params.argument, 'signed');

function integral(n, z) {
  let sum = 0;
  for (let i = 0; i < 128; i++) {
    const t = Math.PI * (i + .5) / 128;
    sum += Math.cos(n * t - z * Math.sin(t));
  }
  return sum / 128;
}

let besselError = 0;
const x = [-28, -13, -1, 1, 2.999, 3, 3.001, 5, 7, 19, 34];
for (const width of [4, -4]) {
  for (const exponent of [0, 1, 2, 5, 15]) {
    for (const argument of ['signed', 'radial']) {
      const term = new Bessel({ amplitude: -1.25, center: 3, width, exponent, argument });
      const output = new Float64Array(x.length);
      term.generateInto(x, output);
      assert.deepEqual([...output], term.generate(x));
      for (const [i, t] of x.entries()) {
        const z = Math.PI * (argument === 'signed' ? t - 3 : Math.abs(t - 3)) / width;
        besselError = Math.max(besselError, Math.abs(output[i] + 1.25 * integral(exponent, z)));
      }
    }
  }
  for (const exponent of [1, 2, 4]) {
    const term = new Hann({ amplitude: 2, center: 5, width, exponent });
    const positions = [0, 1, 3, 5, 7, 9, 10];
    const shape = term.generate(positions);
    const output = new Float64Array(positions.length);
    term.generateInto(positions, output);
    assert.deepEqual([...output], shape);
    const half = 2 * Math.pow(.5, exponent / 2);
    const expected = [0, 0, half, 2, half, 0, 0];
    shape.forEach((v, i) => assert.ok(Math.abs(expected[i] - v) < 1e-12));
  }
}
console.log({ besselError, besselProfiles: 20, hannProfiles: 6 });
assert.ok(besselError < 5e-6);
