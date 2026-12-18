// Run from the SignalShow-Java repository with the sibling Chirplet checkout as the argument.
import assert from 'node:assert/strict';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

const source = process.argv[2] ?? '../nuthatch-desktop';
const load = p => import(pathToFileURL(resolve(source, p)).href);
const { createInputDirectData: stage1 } = await load('system-rom/Operation1D.app/lib/createInputDirectData.js');
const { createInputDirectData: stage2 } = await load('system-rom/Operation2D.app/lib/createInputDirectData.js');
const { DataFunctionTerm1D } = await load('src/lib/signals/generators/data.js');
const { Rectangle2D, EAperture2D } = await load('src/lib/signals/generators2d/apertures.js');

function input(n, origin, zeroCentered) {
  const realData = new Float64Array(n), imagData = new Float64Array(n);
  realData[origin] = 1;
  imagData[origin] = -3;
  return { realData, imagData, zeroCentered };
}

function verifyMarker(result, origin) {
  for (let i = 0; i < result.real.length; i++) {
    assert.equal(result.real[i], i === origin ? 1 : 0);
    assert.equal(result.imag[i], i === origin ? -3 : 0);
  }
}

for (const centered of [true, false]) {
  for (const alignment of ['arrays', 'coordinates']) {
    for (const n of [32, 95]) {
      const origin = centered => centered ? Math.floor(n / 2) : 0;
      const sample = input(n, origin(!centered), !centered);
      const target = { real: new Float64Array(n), imag: new Float64Array(n) };
      const result = stage1(sample, n, centered, target, alignment);
      verifyMarker(result, origin(alignment === 'arrays' ? !centered : centered));
    }
    // Chirplet stores image rows bottom first. In Image mode the corner origin is at the top.
    for (const mode of ['math', 'image']) {
      for (const [w, h] of [[64, 32], [95, 63]]) {
        const origin = centered => centered
          ? Math.floor(w / 2) + w * (h - 1 - Math.floor(h / 2))
          : (mode === 'math' ? 0 : w * (h - 1));
        const sample = { ...input(w * h, origin(!centered), !centered), dimensionX: w, dimensionY: h };
        const result = stage2(sample, w, h, centered, alignment, mode);
        verifyMarker(result, origin(alignment === 'arrays' ? !centered : centered));
      }
    }
  }
}
console.log('24 opposite-origin placements passed.');

const xs = [], ys = [];
for (let y = 4; y >= -4; y--) {
  for (let x = -6; x <= 6; x++) {
    xs.push(x);
    ys.push(y);
  }
}
const aperture = { amplitude: 1, width: 8, height: 4, centerX: 0, centerY: 0 };
const rectangle = new Rectangle2D(aperture).generate(xs, ys, 13, 9, true);
const edge = distance => distance < 0 ? 0 : distance === 0 ? .5 : 1;
for (let i = 0; i < rectangle.length; i++) {
  assert.equal(rectangle[i], edge(4 - Math.abs(xs[i])) * edge(2 - Math.abs(ys[i])));
}
assert.equal(rectangle.reduce((a, b) => a + b, 0), 32);
assert.equal(rectangle.reduce((a, b) => a + b * b, 0), 26.25);
const letter = new EAperture2D(aperture).generate(xs, ys, 13, 9, true);
const bounds = coordinates => {
  const inside = coordinates.filter((_, i) => letter[i]);
  return [Math.min(...inside), Math.max(...inside)];
};
assert.deepEqual(bounds(xs), [-4, 4]);
assert.deepEqual(bounds(ys), [-2, 2]);
assert.deepEqual(new Set(letter), new Set([0, 1]));
console.log('Rectangle weights and letter E bounds passed.');

for (const centered of [true, false]) {
  for (const fitToDimension of [true, false]) {
    for (const width of [1, 2]) {
      const xs = Array.from({ length: 9 }, (_, i) => i - (centered ? 4 : 0));
      const profile = new DataFunctionTerm1D({
        interpolation: 'linear', realData: [1, 2, 3, 4, 5], fitToDimension, width
      });
      const expected = xs.map(x => {
        const u = fitToDimension
          ? ((x - (centered ? 0 : 4)) / width + 4) / 2
          : x / width + (centered ? 2 : 0);
        return u < 0 || u > 4 ? 0 : 1 + u;
      });
      assert.deepEqual(Array.from(profile.generate(xs)), expected);
    }
  }
}
console.log('8 sampled width and fitting checks passed.');

const { loadPackagedOpenCV } = await load('tests/helpers/packagedOpenCV.js');
globalThis.cv = await loadPackagedOpenCV();
globalThis.window = globalThis;
const { getOpenCV } = await load('src/lib/opencv/opencv-loader.js');
await getOpenCV();
const { Rotate2DOp } = await load('system-rom/Operation2D.app/lib/operations2d/unary/Rotate2DOp.js');
for (const [w, h] of [[64, 32], [95, 63]]) {
  for (const angle of [90, -90, 180]) {
    for (const interpolation of ['linear', 'cubic']) {
      const x = Math.floor(w / 2), y = h - 1 - Math.floor(h / 2);
      const re = new Float64Array(w * h), im = new Float64Array(w * h);
      re[y * w + x + 3] = 1;
      im[(y + 2) * w + x] = -3;
      const output = new Rotate2DOp({ angle, interpolation }).executeOpenCV(re, im, h, w);
      const c = Math.round(Math.cos(angle * Math.PI / 180)), s = Math.round(Math.sin(angle * Math.PI / 180));
      assert.equal(output.real.indexOf(1), (y + 3 * s) * w + x + 3 * c);
      assert.equal(output.imag.indexOf(-3), (y + 2 * c) * w + x - 2 * s);
    }
  }
}
console.log('12 packaged OpenCV rotation checks passed.');
