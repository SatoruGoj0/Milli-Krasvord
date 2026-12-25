import fs from "node:fs";
import path from "node:path";
import sharp from "sharp";

const ROOT = process.cwd();
const ICON_SVG = path.join(ROOT, "public/icons/icon.svg");
const PUBLIC_ICONS = path.join(ROOT, "public/icons");

const SPLASH_SVG = Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1080 1920" width="1080" height="1920">
  <rect width="1080" height="1920" fill="#FAF8F3"/>
  <g transform="translate(360, 680)">
    <rect x="0" y="0" width="360" height="360" rx="48" fill="#101D32"/>
    <rect x="34" y="34" width="292" height="292" rx="18" fill="#263348"/>
    <rect x="44" y="44" width="131" height="131" rx="10" fill="#D9DCE0"/>
    <path d="M118 110 L162 110 M152 100 L164 110 L152 120" stroke="#101D32" stroke-width="8" stroke-linecap="round" stroke-linejoin="round" fill="none"/>
    <path d="M110 120 L110 162 M100 152 L110 164 L120 152" stroke="#101D32" stroke-width="8" stroke-linecap="round" stroke-linejoin="round" fill="none"/>
    <rect x="185" y="44" width="131" height="131" rx="10" fill="#FFD000"/>
    <text x="250" y="112" text-anchor="middle" dominant-baseline="central" font-family="Georgia, serif" font-weight="700" font-size="100" fill="#101D32">Ə</text>
    <rect x="44" y="185" width="131" height="131" rx="10" fill="#FAF8F3"/>
    <text x="110" y="252" text-anchor="middle" dominant-baseline="central" font-family="Georgia, serif" font-weight="700" font-size="82" fill="#101D32">S</text>
    <rect x="185" y="185" width="131" height="131" rx="10" fill="#FFF0B8"/>
    <text x="250" y="252" text-anchor="middle" dominant-baseline="central" font-family="Georgia, serif" font-weight="700" font-size="82" fill="#101D32">X</text>
  </g>
  <text x="522" y="1150" text-anchor="middle" font-family="Georgia, serif" font-weight="700" font-size="112" fill="#101D32">SözXana</text>
  <rect x="752" y="1124" width="24" height="24" fill="#FFD000"/>
  <text x="540" y="1220" text-anchor="middle" font-family="sans-serif" font-size="34" fill="#64748B">Azərbaycan Skandinav Krossvordu</text>
</svg>`);

async function main() {
  fs.mkdirSync(PUBLIC_ICONS, { recursive: true });
  const svgBuffer = fs.readFileSync(ICON_SVG);

  await sharp(svgBuffer).resize(192, 192).png().toFile(path.join(PUBLIC_ICONS, "icon-192.png"));
  await sharp(svgBuffer).resize(512, 512).png().toFile(path.join(PUBLIC_ICONS, "icon-512.png"));
  await sharp(svgBuffer).resize(180, 180).png().toFile(path.join(PUBLIC_ICONS, "apple-touch-icon.png"));
  await sharp(svgBuffer).resize(48, 48).png().toFile(path.join(PUBLIC_ICONS, "favicon-48.png"));

  // Maskable icon with extra safe padding
  const inner = await sharp(svgBuffer).resize(392, 392).png().toBuffer();
  await sharp({
    create: {
      width: 512,
      height: 512,
      channels: 4,
      background: { r: 16, g: 29, b: 50, alpha: 1 },
    },
  })
    .composite([{ input: inner, gravity: "center" }])
    .png()
    .toFile(path.join(PUBLIC_ICONS, "icon-maskable-512.png"));

  // Copy into Android resources if android/ exists
  const androidRes = path.join(ROOT, "android/app/src/main/res");
  if (fs.existsSync(androidRes)) {
    const densities: Array<{ dir: string; iconSize: number; fgSize: number }> = [
      { dir: "mipmap-mdpi", iconSize: 48, fgSize: 108 },
      { dir: "mipmap-hdpi", iconSize: 72, fgSize: 162 },
      { dir: "mipmap-xhdpi", iconSize: 96, fgSize: 216 },
      { dir: "mipmap-xxhdpi", iconSize: 144, fgSize: 324 },
      { dir: "mipmap-xxxhdpi", iconSize: 192, fgSize: 432 },
    ];

    for (const d of densities) {
      const target = path.join(androidRes, d.dir);
      fs.mkdirSync(target, { recursive: true });
      await sharp(svgBuffer).resize(d.iconSize, d.iconSize).png().toFile(path.join(target, "ic_launcher.png"));

      // Round icon
      const mask = Buffer.from(
        `<svg xmlns="http://www.w3.org/2000/svg" width="${d.iconSize}" height="${d.iconSize}"><circle cx="${d.iconSize / 2}" cy="${d.iconSize / 2}" r="${d.iconSize / 2}" fill="#fff"/></svg>`
      );
      await sharp(svgBuffer)
        .resize(d.iconSize, d.iconSize)
        .composite([{ input: mask, blend: "dest-in" }])
        .png()
        .toFile(path.join(target, "ic_launcher_round.png"));

      // Adaptive foreground with safe zone inset
      const fgInnerSize = Math.round(d.fgSize * 0.68);
      const fgInner = await sharp(svgBuffer).resize(fgInnerSize, fgInnerSize).png().toBuffer();
      await sharp({
        create: {
          width: d.fgSize,
          height: d.fgSize,
          channels: 4,
          background: { r: 16, g: 29, b: 50, alpha: 1 },
        },
      })
        .composite([{ input: fgInner, gravity: "center" }])
        .png()
        .toFile(path.join(target, "ic_launcher_foreground.png"));
    }

    // Generate splash screen drawable
    const drawableDir = path.join(androidRes, "drawable");
    fs.mkdirSync(drawableDir, { recursive: true });
    await sharp(SPLASH_SVG).resize(1080, 1920).png().toFile(path.join(drawableDir, "splash.png"));

    const drawablePort = [
      { dir: "drawable-port-mdpi", w: 320, h: 480 },
      { dir: "drawable-port-hdpi", w: 480, h: 800 },
      { dir: "drawable-port-xhdpi", w: 720, h: 1280 },
      { dir: "drawable-port-xxhdpi", w: 960, h: 1600 },
      { dir: "drawable-port-xxxhdpi", w: 1280, h: 1920 },
    ];
    for (const sp of drawablePort) {
      const target = path.join(androidRes, sp.dir);
      if (fs.existsSync(target)) {
        await sharp(SPLASH_SVG)
          .resize(sp.w, sp.h, { fit: "contain", background: { r: 250, g: 248, b: 243, alpha: 1 } })
          .png()
          .toFile(path.join(target, "splash.png"));
      }
    }
    console.log("Generated Android icons and splash screens.");
  }

  console.log("Generated PWA icons in public/icons/.");
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
