#!/usr/bin/env node
/**
 * Rebuilds the HTML summary deck as a native PowerPoint file: every frame, card, bullet, image and
 * text block is measured in the rendered HTML and redrawn as an editable shape or text box, with the
 * same slide transition and staggered entrance animations.
 *
 * Run after gen-tom-tat-html.mjs: node docs/report/slides/gen-tom-tat-pptx.mjs
 * Needs the Be Vietnam Pro fonts in fonts/ installed; PowerPoint (Windows) embeds them when present.
 */
import { spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";
import JSZip from "jszip";
import { chromium } from "playwright";
import PptxGenJS from "pptxgenjs";

const __dir = dirname(fileURLToPath(import.meta.url));
const deckUrl = pathToFileURL(join(__dir, "UniPass-tom-tat-bao-ve.html")).href;
const outFile = join(__dir, "UniPass-tom-tat-bao-ve.pptx");
const previewDir = join(__dir, "preview-pptx");
const work = mkdtempSync(join(tmpdir(), "unipass-pptx-"));

const VIEW_W = 1366;
const VIEW_H = 768;
const SLIDE_W_IN = 13.333;
const IN_PER_PX = SLIDE_W_IN / VIEW_W;
const PT_PER_PX = IN_PER_PX * 72;
const FONT = "Be Vietnam Pro";

/** Runs in the page: describes the active slide (and the deck chrome) as boxes, texts and images. */
function extractSlide(slideIndex) {
  const items = [];
  let rasterSeq = 0;

  const parseColor = (s) => {
    const m = s && s.match(/rgba?\(([^)]+)\)/);
    if (!m) return null;
    const p = m[1].split(/[\s,/]+/).filter(Boolean).map(Number);
    return { r: p[0], g: p[1], b: p[2], a: p.length > 3 ? p[3] : 1 };
  };
  const parseGradient = (s) => {
    const m = s.match(/linear-gradient\((.*)\)/);
    if (!m) return null;
    const body = m[1];
    const angleMatch = body.match(/^\s*(-?[\d.]+)deg/);
    let angle = angleMatch ? Number(angleMatch[1]) : 180;
    if (/^\s*to right/.test(body)) angle = 90;
    if (/^\s*to left/.test(body)) angle = 270;
    if (/^\s*to top/.test(body)) angle = 0;
    const stops = [];
    const re = /(rgba?\([^)]+\))\s*(-?[\d.]+%)?/g;
    let sm;
    while ((sm = re.exec(body))) stops.push({ color: parseColor(sm[1]), pos: sm[2] ? parseFloat(sm[2]) : null });
    stops.forEach((st, i) => {
      if (st.pos == null) st.pos = stops.length === 1 ? 0 : (i / (stops.length - 1)) * 100;
    });
    return stops.length ? { angle, stops } : null;
  };
  const px = (v) => parseFloat(v) || 0;
  const visibleColor = (c) => c && c.a > 0.005;

  const opacityOf = (el) => {
    let o = 1;
    for (let n = el; n && n !== document.body; n = n.parentElement) o *= Number(getComputedStyle(n).opacity);
    return o;
  };

  const radiusOf = (cs, w, h) => {
    const raw = cs.borderTopLeftRadius;
    const r = raw.endsWith("%") ? (parseFloat(raw) / 100) * Math.min(w, h) : px(raw);
    return Math.min(r, Math.min(w, h) / 2);
  };

  const shadowOf = (cs) => {
    if (!cs.boxShadow || cs.boxShadow === "none") return null;
    const first = cs.boxShadow.split(/,(?![^(]*\))/)[0];
    const color = parseColor(first);
    const nums = first.replace(/rgba?\([^)]+\)/, "").trim().split(/\s+/).map(px);
    return { color, x: nums[0] || 0, y: nums[1] || 0, blur: nums[2] || 0 };
  };

  const boxFrom = (cs, rect, anim, opacity) => {
    const clipText = cs.backgroundClip === "text" || cs.webkitBackgroundClip === "text";
    const bg = parseColor(cs.backgroundColor);
    const grad = !clipText && cs.backgroundImage.includes("linear-gradient") ? parseGradient(cs.backgroundImage) : null;
    const sides = ["Top", "Right", "Bottom", "Left"].map((s) => ({
      w: px(cs[`border${s}Width`]),
      color: parseColor(cs[`border${s}Color`]),
      style: cs[`border${s}Style`],
    }));
    const hasBorder = sides.some((s) => s.w > 0 && s.style !== "none" && visibleColor(s.color));
    const shadow = shadowOf(cs);
    const fill = grad ? null : visibleColor(bg) ? bg : null;
    if (!fill && !grad && !hasBorder && !shadow) return null;
    return {
      type: "box",
      x: rect.left,
      y: rect.top,
      w: rect.width,
      h: rect.height,
      radius: radiusOf(cs, rect.width, rect.height),
      fill,
      grad,
      sides,
      dashed: sides.some((s) => s.style === "dashed"),
      shadow,
      opacity,
      anim,
    };
  };

  const animOf = (cs, el, parent) => {
    const name = cs.animationName;
    if (!name || name === "none" || cs.animationIterationCount === "infinite") return parent;
    if (!/bullet-in|img-in/.test(name)) return parent;
    return {
      key: `${slideIndex}-${items.length}-${el.className}`,
      kind: name.includes("img-in") ? "zoom" : "rise",
      delay: parseFloat(cs.animationDelay) * 1000 || 0,
      dur: parseFloat(cs.animationDuration) * 1000 || 500,
    };
  };

  const pseudoBox = (el, which, anim, opacity) => {
    const ps = getComputedStyle(el, which);
    if (!ps.content || ps.content === "none" || ps.content === "normal" || ps.display === "none") return;
    if (ps.position !== "absolute") return;
    const host = el.getBoundingClientRect();
    const hs = getComputedStyle(el);
    const w = px(ps.width);
    const h = px(ps.height);
    if (w <= 0 || h <= 0) return;
    let x = host.left + px(hs.borderLeftWidth) + px(ps.left);
    let y = host.top + px(hs.borderTopWidth) + px(ps.top);
    const t = ps.transform.match(/matrix\(([^)]+)\)/);
    if (t) {
      const m = t[1].split(",").map(Number);
      x += m[4];
      y += m[5];
    }
    const box = boxFrom(ps, { left: x, top: y, width: w, height: h }, anim, opacity * Number(ps.opacity));
    if (box) items.push(box);
  };

  const runStyle = (el) => {
    const cs = getComputedStyle(el);
    let color = parseColor(cs.color);
    const clipText = cs.backgroundClip === "text" || cs.webkitBackgroundClip === "text";
    if (clipText || !visibleColor(color)) {
      let n = el;
      while (n && !(getComputedStyle(n).backgroundImage || "").includes("gradient")) n = n.parentElement;
      const g = n && parseGradient(getComputedStyle(n).backgroundImage);
      if (g) color = g.stops[0].color;
    }
    const va = cs.verticalAlign;
    const sizeEl = va === "sub" || va === "super" ? el.parentElement : el;
    return {
      size: px(getComputedStyle(sizeEl).fontSize),
      weight: Number(cs.fontWeight),
      italic: cs.fontStyle === "italic",
      family: cs.fontFamily.split(",")[0].replace(/["']/g, "").trim(),
      color,
      opacity: opacityOf(el),
      upper: cs.textTransform === "uppercase",
      spacing: cs.letterSpacing === "normal" ? 0 : px(cs.letterSpacing),
      sub: va === "sub",
      sup: va === "super",
    };
  };

  const gatherRuns = (el, runs, rects) => {
    for (const n of el.childNodes) {
      if (n.nodeType === Node.TEXT_NODE) {
        if (!n.textContent) continue;
        runs.push({ text: n.textContent, style: runStyle(n.parentElement) });
        const r = document.createRange();
        r.selectNodeContents(n);
        for (const cr of r.getClientRects()) if (cr.width > 0) rects.push(cr);
      } else if (n.nodeType === Node.ELEMENT_NODE) {
        const cs = getComputedStyle(n);
        if (cs.display === "none") continue;
        if (n.tagName === "BR") runs.push({ br: true });
        else if (cs.display === "inline") gatherRuns(n, runs, rects);
      }
    }
  };

  const textItem = (el, cs, anim) => {
    const runs = [];
    const rects = [];
    gatherRuns(el, runs, rects);
    if (!runs.some((r) => r.text && r.text.trim())) return;
    for (const r of runs) if (r.text) r.text = r.text.replace(/\s+/g, " ");
    const firstText = runs.find((r) => r.text);
    firstText.text = firstText.text.replace(/^ /, "");
    const lastText = [...runs].reverse().find((r) => r.text);
    lastText.text = lastText.text.replace(/ $/, "");
    for (let i = 1; i < runs.length; i++) {
      if (runs[i - 1].br && runs[i].text) runs[i].text = runs[i].text.replace(/^ /, "");
      if (runs[i].br && runs[i - 1].text) runs[i - 1].text = runs[i - 1].text.replace(/ $/, "");
    }
    const rect = el.getBoundingClientRect();
    const left = rect.left + px(cs.borderLeftWidth) + px(cs.paddingLeft);
    const right = rect.right - px(cs.borderRightWidth) - px(cs.paddingRight);
    const top = Math.min(...rects.map((r) => r.top));
    const bottom = Math.max(...rects.map((r) => r.bottom));
    const lineH = cs.lineHeight === "normal" ? px(cs.fontSize) * 1.3 : px(cs.lineHeight);
    const glyphH = rects.length ? rects[0].height : lineH;
    const align = cs.textAlign === "center" ? "center" : cs.textAlign === "right" || cs.textAlign === "end" ? "right" : "left";
    items.push({
      type: "text",
      x: left,
      y: top - (lineH - glyphH) / 2,
      w: right - left,
      h: bottom - top + (lineH - glyphH),
      lineH,
      align,
      runs: runs.filter((r) => r.br || r.text),
      anim,
    });
  };

  const walk = (el, anim) => {
    const cs = getComputedStyle(el);
    if (cs.display === "none" || cs.visibility === "hidden" || Number(cs.opacity) === 0) return;
    if (el.matches(".btn-fs, .tap-prev, .tap-next")) return;
    const ctx = animOf(cs, el, anim);
    const rect = el.getBoundingClientRect();
    const opacity = opacityOf(el);

    if (el.tagName === "IMG") {
      const box = boxFrom(cs, rect, ctx, opacity);
      items.push({
        type: "image",
        src: el.currentSrc || el.src,
        x: rect.left,
        y: rect.top,
        w: rect.width,
        h: rect.height,
        radius: radiusOf(cs, rect.width, rect.height),
        border: box && box.sides[0].w ? { w: box.sides[0].w, color: box.sides[0].color } : null,
        shadow: box ? box.shadow : null,
        anim: ctx,
      });
      return;
    }

    const raster = () => {
      const id = `raster-${slideIndex}-${rasterSeq++}`;
      el.dataset.raster = id;
      items.push({ type: "raster", id, x: rect.left, y: rect.top, w: rect.width, h: rect.height, anim: ctx });
    };

    if (/url\(/.test(cs.backgroundImage)) {
      raster();
      return;
    }

    const bg = parseColor(cs.backgroundColor);
    const frosted = cs.backdropFilter && cs.backdropFilter !== "none" && (!bg || bg.a < 0.5);
    if (frosted) {
      raster();
    } else {
      if (cs.display !== "inline") {
        const box = boxFrom(cs, rect, ctx, opacity);
        if (box) items.push(box);
      }
      pseudoBox(el, "::before", ctx, opacity);
    }
    textItem(el, cs, ctx);
    for (const child of el.children) {
      const ccs = getComputedStyle(child);
      if (ccs.display !== "inline" || child.tagName === "IMG") walk(child, ctx);
    }
    if (!frosted) pseudoBox(el, "::after", ctx, opacity);
  };

  const slide = document.querySelectorAll(".deck .slide")[slideIndex];
  walk(slide, null);
  for (const chromeEl of document.querySelectorAll(".deck-chrome > *")) walk(chromeEl, null);
  return items;
}

const hex = (c) => [c.r, c.g, c.b].map((v) => Math.round(v).toString(16).padStart(2, "0")).join("").toUpperCase();
const transparencyOf = (alpha) => Math.max(0, Math.min(100, Math.round((1 - alpha) * 100)));
const inch = (v) => Math.round(v * IN_PER_PX * 10000) / 10000;

function faceFor(style) {
  if (style.family && !style.family.startsWith(FONT) && style.family !== "system-ui") {
    return { fontFace: style.family, bold: style.weight >= 600 };
  }
  if (style.weight >= 800) return { fontFace: `${FONT} ExtraBold`, bold: false };
  if (style.weight >= 700) return { fontFace: FONT, bold: true };
  if (style.weight >= 600) return { fontFace: `${FONT} SemiBold`, bold: false };
  if (style.weight >= 500) return { fontFace: `${FONT} Medium`, bold: false };
  return { fontFace: FONT, bold: false };
}

function shadowOpt(s) {
  if (!s || !s.color || s.color.a <= 0) return undefined;
  const offset = Math.hypot(s.x, s.y);
  return {
    type: "outer",
    color: hex(s.color),
    opacity: Math.min(1, s.color.a * 1.4),
    blur: Math.max(1, s.blur * PT_PER_PX),
    offset: offset * PT_PER_PX,
    angle: offset ? Math.round((Math.atan2(s.y, s.x) * 180) / Math.PI + 360) % 360 : 90,
  };
}

function gradientXml(grad, opacity) {
  const stops = grad.stops
    .map((st) => {
      const alpha = Math.round(st.color.a * opacity * 100000);
      return `<a:gs pos="${Math.round(st.pos * 1000)}"><a:srgbClr val="${hex(st.color)}">${alpha < 100000 ? `<a:alpha val="${alpha}"/>` : ""}</a:srgbClr></a:gs>`;
    })
    .join("");
  const ang = ((((grad.angle - 90) % 360) + 360) % 360) * 60000;
  return `<a:gradFill rotWithShape="1"><a:gsLst>${stops}</a:gsLst><a:lin ang="${ang}" scaled="0"/></a:gradFill>`;
}

/** Adds one extracted item to the slide; records per-shape extras for the XML pass. */
function drawItem(pptx, slide, item, meta, rasters) {
  const name = () => {
    const n = `u${meta.size + 1}`;
    meta.set(n, { anim: item.anim });
    return n;
  };

  if (item.type === "raster") {
    slide.addImage({ path: rasters.get(item.id), x: inch(item.x), y: inch(item.y), w: inch(item.w), h: inch(item.h), objectName: name() });
    return;
  }

  if (item.type === "image") {
    if (item.shadow) {
      const n = name();
      slide.addShape(pptx.ShapeType.roundRect, {
        x: inch(item.x), y: inch(item.y), w: inch(item.w), h: inch(item.h),
        rectRadius: inch(item.radius), fill: { color: "FFFFFF" }, shadow: shadowOpt(item.shadow), objectName: n,
      });
    }
    const n = name();
    meta.get(n).pic = { radius: item.radius, w: item.w, h: item.h, border: item.border };
    slide.addImage({ path: fileURLToPath(item.src), x: inch(item.x), y: inch(item.y), w: inch(item.w), h: inch(item.h), objectName: n });
    return;
  }

  if (item.type === "box") {
    const [top, right, bottom, left] = item.sides;
    const uniform = item.sides.every((s) => s.w === top.w && s.color && top.color && hex(s.color) === hex(top.color) && s.color.a === top.color.a);
    const lineOf = (s) =>
      s && s.w > 0 && s.style !== "none" && s.color && s.color.a > 0
        ? { color: hex(s.color), width: Math.max(0.25, s.w * PT_PER_PX), transparency: transparencyOf(s.color.a * item.opacity), dashType: item.dashed ? "dash" : "solid" }
        : undefined;
    const shape = (x, y, w, h, fill, grad, line, shadow) => {
      const n = name();
      if (grad) meta.get(n).grad = gradientXml(grad, item.opacity);
      const radius = Math.min(item.radius, w / 2, h / 2);
      slide.addShape(radius > 0.5 ? pptx.ShapeType.roundRect : pptx.ShapeType.rect, {
        x: inch(x), y: inch(y), w: inch(w), h: inch(h),
        rectRadius: radius > 0.5 ? inch(radius) : undefined,
        fill: fill ? { color: hex(fill), transparency: transparencyOf(fill.a * item.opacity) } : grad ? { color: "FFFFFF" } : { type: "none" },
        line: line || { type: "none" },
        shadow: shadowOpt(shadow),
        objectName: n,
      });
    };

    const hasFill = item.fill || item.grad;
    if (uniform || (!top.w && !right.w && !bottom.w && !left.w)) {
      shape(item.x, item.y, item.w, item.h, item.fill, item.grad, lineOf(top), item.shadow);
    } else if (hasFill && top.w > left.w && top.w > right.w) {
      shape(item.x, item.y, item.w, item.h, top.color, null, undefined, item.shadow);
      shape(item.x, item.y + top.w, item.w, item.h - top.w, item.fill, item.grad, lineOf(left), null);
    } else {
      if (hasFill || item.shadow) shape(item.x, item.y, item.w, item.h, item.fill, item.grad, undefined, item.shadow);
      const edge = (s, x, y, w, h) => {
        if (!s.w || !s.color || s.color.a <= 0 || s.style === "none") return;
        const n = name();
        slide.addShape(pptx.ShapeType.rect, {
          x: inch(x), y: inch(y), w: inch(w), h: inch(h),
          fill: { color: hex(s.color), transparency: transparencyOf(s.color.a * item.opacity) },
          line: { type: "none" }, objectName: n,
        });
      };
      edge(top, item.x, item.y, item.w, top.w);
      edge(bottom, item.x, item.y + item.h - bottom.w, item.w, bottom.w);
      edge(left, item.x, item.y, left.w, item.h);
      edge(right, item.x + item.w - right.w, item.y, right.w, item.h);
    }
    return;
  }

  if (item.type === "text") {
    const lineSpacing = item.lineH * PT_PER_PX;
    const runs = [];
    item.runs.forEach((r) => {
      if (r.br) {
        if (runs.length) runs[runs.length - 1].options.breakLine = true;
        return;
      }
      const s = r.style;
      const face = faceFor(s);
      const text = s.upper ? r.text.toLocaleUpperCase("vi") : r.text;
      runs.push({
        text,
        options: {
          fontSize: Math.round(s.size * PT_PER_PX * 10) / 10,
          fontFace: face.fontFace,
          bold: face.bold,
          italic: s.italic,
          color: hex(s.color || { r: 20, g: 40, b: 28 }),
          transparency: transparencyOf((s.color ? s.color.a : 1) * s.opacity),
          charSpacing: s.spacing ? Math.round(s.spacing * PT_PER_PX * 10) / 10 : undefined,
          subscript: s.sub || undefined,
          superscript: s.sup || undefined,
          lineSpacing,
        },
      });
    });
    if (!runs.length) return;
    const slack = item.align === "left" && item.w > 240 ? 2 : Math.max(8, item.w * 0.04);
    const x = item.align === "center" ? item.x - slack / 2 : item.align === "right" ? item.x - slack : item.x;
    slide.addText(runs, {
      x: inch(x), y: inch(item.y), w: inch(item.w + slack), h: inch(Math.max(item.h, item.lineH)),
      margin: 0, valign: "top", align: item.align, fit: "none", wrap: true, lineSpacing,
      paraSpaceBefore: 0, paraSpaceAfter: 0, isTextBox: true, objectName: name(),
    });
  }
}

/** Entrance effect for one shape, mirroring the CSS keyframes bullet-in (fade + rise) and img-in (fade + zoom). */
function effectXml(ids, spid, anim, first) {
  const d = Math.round(anim.dur);
  const base = ids.next();
  const motion =
    anim.kind === "zoom"
      ? `<p:animScale><p:cBhvr><p:cTn id="${ids.next()}" dur="${d}" decel="100000" fill="hold"/><p:tgtEl><p:spTgt spid="${spid}"/></p:tgtEl></p:cBhvr><p:from x="96000" y="96000"/><p:to x="100000" y="100000"/></p:animScale>`
      : `<p:anim calcmode="lin" valueType="num"><p:cBhvr additive="base"><p:cTn id="${ids.next()}" dur="${d}" decel="100000" fill="hold"/><p:tgtEl><p:spTgt spid="${spid}"/></p:tgtEl><p:attrNameLst><p:attrName>ppt_y</p:attrName></p:attrNameLst></p:cBhvr><p:tavLst><p:tav tm="0"><p:val><p:strVal val="#ppt_y+0.016"/></p:val></p:tav><p:tav tm="100000"><p:val><p:strVal val="#ppt_y"/></p:val></p:tav></p:tavLst></p:anim>`;
  return `<p:par><p:cTn id="${base}" presetID="${anim.kind === "zoom" ? 53 : 42}" presetClass="entr" presetSubtype="${anim.kind === "zoom" ? 16 : 0}" fill="hold" grpId="0" nodeType="${first ? "afterEffect" : "withEffect"}"><p:stCondLst><p:cond delay="${Math.round(anim.delay)}"/></p:stCondLst><p:childTnLst>`
    + `<p:set><p:cBhvr><p:cTn id="${ids.next()}" dur="1" fill="hold"><p:stCondLst><p:cond delay="0"/></p:stCondLst></p:cTn><p:tgtEl><p:spTgt spid="${spid}"/></p:tgtEl><p:attrNameLst><p:attrName>style.visibility</p:attrName></p:attrNameLst></p:cBhvr><p:to><p:strVal val="visible"/></p:to></p:set>`
    + `<p:animEffect transition="in" filter="fade"><p:cBhvr><p:cTn id="${ids.next()}" dur="${d}"/><p:tgtEl><p:spTgt spid="${spid}"/></p:tgtEl></p:cBhvr></p:animEffect>`
    + motion
    + `</p:childTnLst></p:cTn></p:par>`;
}

function timingXml(effects) {
  if (!effects.length) return "";
  let n = 4;
  const ids = { next: () => ++n };
  const sorted = [...effects].sort((a, b) => a.anim.delay - b.anim.delay);
  const body = sorted.map((e, i) => effectXml(ids, e.spid, e.anim, i === 0)).join("");
  const bld = sorted.filter((e) => e.isSp).map((e) => `<p:bldP spid="${e.spid}" grpId="0" animBg="1"/>`).join("");
  return `<p:timing><p:tnLst><p:par><p:cTn id="1" dur="indefinite" restart="never" nodeType="tmRoot"><p:childTnLst>`
    + `<p:seq concurrent="1" nextAc="seek"><p:cTn id="2" dur="indefinite" nodeType="mainSeq"><p:childTnLst>`
    + `<p:par><p:cTn id="3" fill="hold"><p:stCondLst><p:cond delay="indefinite"/><p:cond evt="onBegin" delay="0"><p:tn val="2"/></p:cond></p:stCondLst><p:childTnLst>`
    + `<p:par><p:cTn id="4" fill="hold"><p:stCondLst><p:cond delay="0"/></p:stCondLst><p:childTnLst>${body}</p:childTnLst></p:cTn></p:par>`
    + `</p:childTnLst></p:cTn></p:par>`
    + `</p:childTnLst></p:cTn><p:prevCondLst><p:cond evt="onPrev" delay="0"><p:tgtEl><p:sldTgt/></p:tgtEl></p:cond></p:prevCondLst><p:nextCondLst><p:cond evt="onNext" delay="0"><p:tgtEl><p:sldTgt/></p:tgtEl></p:cond></p:nextCondLst></p:seq>`
    + `</p:childTnLst></p:cTn></p:par></p:tnLst>${bld ? `<p:bldLst>${bld}</p:bldLst>` : ""}</p:timing>`;
}

/** Applies gradients, rounded pictures, the slide transition and the entrance timeline to each slide XML. */
async function patchXml(buffer, metas) {
  const zip = await JSZip.loadAsync(buffer);
  for (let i = 0; i < metas.length; i++) {
    const path = `ppt/slides/slide${i + 1}.xml`;
    let xml = await zip.file(path).async("string");
    const meta = metas[i];
    const effects = [];

    xml = xml.replace(/<p:(sp|pic)>([\s\S]*?)<\/p:\1>/g, (whole, tag, inner) => {
      const m = inner.match(/<p:cNvPr id="(\d+)" name="([^"]+)"/);
      const info = m && meta.get(m[2]);
      if (!info) return whole;
      let out = inner;
      if (info.grad) out = out.replace(/(<p:spPr>[\s\S]*?)<a:solidFill>[\s\S]*?<\/a:solidFill>/, `$1${info.grad}`);
      if (info.pic) {
        const adj = Math.round((info.pic.radius / Math.min(info.pic.w, info.pic.h)) * 100000);
        out = out.replace(/<a:prstGeom prst="rect">\s*<a:avLst\s*\/>\s*<\/a:prstGeom>/, `<a:prstGeom prst="roundRect"><a:avLst><a:gd name="adj" fmla="val ${adj}"/></a:avLst></a:prstGeom>`);
        if (info.pic.border && info.pic.border.color) {
          const b = info.pic.border;
          const ln = `<a:ln w="${Math.round(b.w * PT_PER_PX * 12700)}"><a:solidFill><a:srgbClr val="${hex(b.color)}"><a:alpha val="${Math.round(b.color.a * 100000)}"/></a:srgbClr></a:solidFill></a:ln>`;
          out = out.replace(/<\/a:prstGeom>/, `</a:prstGeom>${ln}`);
        }
      }
      if (info.anim) effects.push({ spid: m[1], anim: info.anim, isSp: tag === "sp" });
      return `<p:${tag}>${out}</p:${tag}>`;
    });

    const transition = `<p:transition spd="med"><p:fade/></p:transition>`;
    xml = xml.replace(/<\/p:clrMapOvr>/, `</p:clrMapOvr>${transition}${timingXml(effects)}`);
    zip.file(path, xml);
  }
  return zip.generateAsync({ type: "nodebuffer", compression: "DEFLATE" });
}

const browser = await chromium.launch({ channel: "chrome", headless: true });
const page = await browser.newPage({ viewport: { width: VIEW_W, height: VIEW_H }, deviceScaleFactor: 2 });
await page.goto(deckUrl, { waitUntil: "networkidle" });
await page.evaluate(() => document.fonts.ready);

const bgPath = join(work, "bg.png");
const hideAll = await page.addStyleTag({ content: ".deck,.deck *,.deck-chrome,.deck-chrome *{visibility:hidden!important}" });
await page.screenshot({ path: bgPath });
await hideAll.evaluate((s) => s.remove());

const total = await page.locator(".deck .slide").count();
const slidesData = [];
const rasters = new Map();
for (let i = 0; i < total; i++) {
  await page.waitForTimeout(1700);
  const items = await page.evaluate(extractSlide, i);
  for (const it of items.filter((x) => x.type === "raster")) {
    const file = join(work, `${it.id}.png`);
    await page.evaluate((id) => {
      const target = document.querySelector(`[data-raster="${id}"]`);
      const hide = (e) => {
        e.style.setProperty("visibility", "hidden", "important");
        e.dataset.rasterHidden = "1";
      };
      document.querySelectorAll(".deck-chrome, .deck-chrome *").forEach(hide);
      for (const e of document.querySelectorAll(".deck *")) {
        if (e === target || e.contains(target)) continue;
        const after = target.compareDocumentPosition(e) & Node.DOCUMENT_POSITION_FOLLOWING;
        if (target.contains(e) || after) hide(e);
      }
    }, it.id);
    await page.screenshot({ path: file, clip: { x: Math.max(0, it.x), y: Math.max(0, it.y), width: Math.min(it.w, VIEW_W), height: Math.min(it.h, VIEW_H) } });
    it.x = Math.max(0, it.x);
    it.y = Math.max(0, it.y);
    it.w = Math.min(it.w, VIEW_W);
    it.h = Math.min(it.h, VIEW_H);
    await page.evaluate(() => {
      for (const e of document.querySelectorAll("[data-raster-hidden]")) {
        e.style.removeProperty("visibility");
        delete e.dataset.rasterHidden;
      }
    });
    rasters.set(it.id, file);
  }
  slidesData.push(items);
  await page.keyboard.press("ArrowRight");
}
await browser.close();

const pptx = new PptxGenJS();
pptx.layout = "LAYOUT_WIDE";
pptx.author = "Ngô Tuấn Anh, Đặng Quân Bảo, Phạm Trung Kiên";
pptx.title = "UniPass — Tóm tắt đồ án tốt nghiệp";
pptx.theme = { headFontFace: FONT, bodyFontFace: FONT };

const metas = [];
for (const items of slidesData) {
  const slide = pptx.addSlide();
  slide.background = { path: bgPath };
  const meta = new Map();
  for (const item of items) drawItem(pptx, slide, item, meta, rasters);
  metas.push(meta);
}

const raw = await pptx.write({ outputType: "nodebuffer" });
const patched = await patchXml(raw, metas);
const rawFile = join(work, "deck.pptx");
writeFileSync(rawFile, patched);

mkdirSync(previewDir, { recursive: true });
const ps = spawnSync(
  "powershell",
  ["-NoProfile", "-ExecutionPolicy", "Bypass", "-File", join(__dir, "pptx-embed-fonts.ps1"), "-InFile", rawFile, "-OutFile", outFile, "-PreviewDir", previewDir],
  { encoding: "utf8" },
);
if (ps.status !== 0) {
  writeFileSync(outFile, patched);
  console.warn(`PowerPoint step skipped (${(ps.stderr || ps.stdout || "").trim().split("\n").pop()}); fonts not embedded.`);
}
console.log(`Wrote ${outFile} (${total} slides)`);
