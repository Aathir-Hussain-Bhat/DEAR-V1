import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';

const outDir = path.resolve('icons');
fs.mkdirSync(outDir, { recursive: true });

// Precompute CRC32 table
const crcTable = new Uint32Array(256);
for (let n = 0; n < 256; n++) {
  let c = n;
  for (let k = 0; k < 8; k++) c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
  crcTable[n] = c >>> 0;
}
function crc32(buf) {
  let c = 0xffffffff;
  for (let i = 0; i < buf.length; i++) c = crcTable[(c ^ buf[i]) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}
function chunk(type, data) {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length, 0);
  const t = Buffer.from(type, 'ascii');
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(Buffer.concat([t, data])), 0);
  return Buffer.concat([len, t, data, crc]);
}
function encodePNG(width, height, rgba) {
  const sig = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]);
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(width, 0);
  ihdr.writeUInt32BE(height, 4);
  ihdr[8] = 8; // bit depth
  ihdr[9] = 6; // RGBA
  const raw = Buffer.alloc(height * (1 + width * 4));
  for (let y = 0; y < height; y++) {
    const rowStart = y * (1 + width * 4);
    raw[rowStart] = 0;
    rgba.copy(raw, rowStart + 1, y * width * 4, (y + 1) * width * 4);
  }
  const idat = zlib.deflateSync(raw, { level: 9 });
  return Buffer.concat([sig, chunk('IHDR', ihdr), chunk('IDAT', idat), chunk('IEND', Buffer.alloc(0))]);
}

function insideRoundedRect(x, y, rx, ry, rw, rh, rad) {
  const cx = Math.max(rx + rad, Math.min(x, rx + rw - rad));
  const cy = Math.max(ry + rad, Math.min(y, ry + rh - rad));
  const dx = x - cx, dy = y - cy;
  return (x >= rx && x <= rx + rw && y >= ry && y <= ry + rh) && (dx * dx + dy * dy <= rad * rad || (Math.abs(x - (rx + rw / 2)) <= rw / 2 - rad) || (Math.abs(y - (ry + rh / 2)) <= rh / 2 - rad));
}

function renderIcon(size, maskable = false) {
  const buf = Buffer.alloc(size * size * 4);
  const scale = maskable ? 0.72 : 1.0;
  const off = (1 - scale) * 0.5;

  for (let py = 0; py < size; py++) {
    for (let px = 0; px < size; px++) {
      const idx = (py * size + px) * 4;
      const nx = px / size;
      const ny = py / size;

      // Background rounded squircle (full square when maskable)
      const bgOk = maskable || insideRoundedRect(nx, ny, 0, 0, 1, 1, 0.22);
      if (!bgOk) {
        buf[idx + 3] = 0;
        continue;
      }

      // Forest-obsidian gradient
      const t = (nx + ny) * 0.5;
      let r = Math.round(23 * (1 - t) + 11 * t);
      let g = Math.round(53 * (1 - t) + 19 * t);
      let b = Math.round(36 * (1 - t) + 16 * t);

      // Normalize coordinates into inner icon box
      const ix = (nx - off) / scale;
      const iy = (ny - off) / scale;

      const inBubble =
        insideRoundedRect(ix, iy, 0.25, 0.20, 0.50, 0.48, 0.09) ||
        (ix >= 0.25 && ix <= 0.43 && iy >= 0.62 && iy <= 0.77 && (iy - 0.62) <= (0.43 - ix) * 1.15);

      if (inBubble) {
        r = 242; g = 247; b = 244;
        // Cutout 'D' glyph
        const inOuterD =
          (ix >= 0.41 && ix <= 0.52 && iy >= 0.33 && iy <= 0.57) ||
          ((ix - 0.49) ** 2 + (iy - 0.45) ** 2 <= 0.12 ** 2 && ix >= 0.49);
        const inInnerD =
          (ix >= 0.46 && ix <= 0.51 && iy >= 0.385 && iy <= 0.515) ||
          ((ix - 0.49) ** 2 + (iy - 0.45) ** 2 <= 0.065 ** 2 && ix >= 0.49);
        if (inOuterD && !inInnerD) {
          r = 20; g = 44; b = 31;
        }
      }

      buf[idx] = r;
      buf[idx + 1] = g;
      buf[idx + 2] = b;
      buf[idx + 3] = 255;
    }
  }
  return encodePNG(size, size, buf);
}

const targets = [
  ['icon-192.png', 192, false],
  ['icon-512.png', 512, false],
  ['icon-maskable-192.png', 192, true],
  ['icon-maskable-512.png', 512, true],
  ['apple-touch-icon-180.png', 180, true]
];

for (const [name, size, maskable] of targets) {
  fs.writeFileSync(path.join(outDir, name), renderIcon(size, maskable));
  console.log(`Generated icons/${name}`);
}
