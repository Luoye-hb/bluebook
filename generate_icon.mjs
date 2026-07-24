import sharp from 'sharp';
import fs from 'fs';

const svgFull = `<svg width="1024" height="1024" viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg">
<defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#061B45"/>
        <stop offset="100%" stop-color="#0A66C2"/>
    </linearGradient>
    <linearGradient id="line" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#FFFFFF"/>
        <stop offset="100%" stop-color="#8ED8FF"/>
    </linearGradient>
</defs>
<rect width="1024" height="1024" rx="230" fill="url(#bg)"/>
<path d="M260 560 C330 350 560 270 750 390 C820 435 820 520 760 560 C700 600 640 570 610 520 C560 440 450 430 390 510 C340 575 300 650 250 700" fill="none" stroke="url(#line)" stroke-width="70" stroke-linecap="round" stroke-linejoin="round"/>
<path d="M330 690 C430 590 540 580 660 650" fill="none" stroke="#4FC3FF" stroke-width="32" stroke-linecap="round"/>
<circle cx="760" cy="390" r="28" fill="#FFFFFF"/>
</svg>`;

// foreground = SVG without the background rect
const svgFg = svgFull.replace(/<rect[^>]*\/>/, '');

const resDir = 'app/src/main/res';
const assetsDir = 'app/src/main/assets';

fs.writeFileSync(`${assetsDir}/icon.svg`, svgFull);
fs.writeFileSync(`${assetsDir}/icon_foreground.svg`, svgFg);

// mipmap fallback icons (pre-API 26)
const sizes = [
  { density: 'mdpi', size: 48 },
  { density: 'hdpi', size: 72 },
  { density: 'xhdpi', size: 96 },
  { density: 'xxhdpi', size: 144 },
  { density: 'xxxhdpi', size: 192 },
];

// foreground sizes for adaptive icon at 108dp viewport
// Android scales: 1dp = density/160 px. For mdpi, 108dp = 108px; for xxxhdpi, 108dp = 432px
const fgSizes = [
  { density: 'mdpi', size: 108 },
  { density: 'hdpi', size: 162 },
  { density: 'xhdpi', size: 216 },
  { density: 'xxhdpi', size: 324 },
  { density: 'xxxhdpi', size: 432 },
];

async function main() {
  // Generate full-icon PNGs for fallback mipmap directories
  for (const { density, size } of sizes) {
    const mipmap = `${resDir}/mipmap-${density}`;
    await sharp(Buffer.from(svgFull)).resize(size, size).png().toFile(`${mipmap}/ic_launcher.png`);
    await sharp(Buffer.from(svgFull)).resize(size, size).png().toFile(`${mipmap}/ic_launcher_round.png`);
    for (const f of ['ic_launcher.webp', 'ic_launcher_round.webp']) {
      const p = `${mipmap}/${f}`;
      if (fs.existsSync(p)) fs.unlinkSync(p);
    }
  }

  // Generate foreground-only PNGs (for adaptive icon)
  for (const { density, size } of fgSizes) {
    const fgDir = `${resDir}/drawable-${density}`;
    if (!fs.existsSync(fgDir)) fs.mkdirSync(fgDir, { recursive: true });
    await sharp(Buffer.from(svgFg)).resize(size, size).png().toFile(`${fgDir}/ic_launcher_foreground.png`);
    // also put in mdpi (used as fallback from drawable reference)
  }
  // also put in base drawable in case density-specific is missing
  if (!fs.existsSync(`${resDir}/drawable`)) fs.mkdirSync(`${resDir}/drawable`, { recursive: true });
  await sharp(Buffer.from(svgFg)).resize(108, 108).png().toFile(`${resDir}/drawable/ic_launcher_foreground.png`);

  // Clean build intermediates
  const buildMipmap = 'app/build/intermediates/packaged_res/debug/packageDebugResources';
  for (const { density } of [...sizes, ...fgSizes]) {
    for (const dir of [`${buildMipmap}/mipmap-${density}`, `${buildMipmap}/drawable-${density}`]) {
      if (fs.existsSync(dir)) {
        for (const f of ['ic_launcher.png', 'ic_launcher_round.png', 'ic_launcher_foreground.png', 'ic_launcher.webp', 'ic_launcher_round.webp']) {
          const p = `${dir}/${f}`;
          if (fs.existsSync(p)) fs.unlinkSync(p);
        }
      }
    }
  }
  console.log('Done');
}

main().catch(e => { console.error(e); process.exit(1); });
