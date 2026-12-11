/*
 *   Copyright 2018 The Portico Project
 *
 *   This file is part of portico.
 *
 *   portico is free software; you can redistribute it and/or modify
 *   it under the terms of the Common Developer and Distribution License (CDDL) 
 *   as published by Sun Microsystems. For more information see the LICENSE file.
 *   
 *   Use of this software is strictly AT YOUR OWN RISK!!!
 *   If something bad happens you do not have permission to come crying to me.
 *   (that goes for your lawyer as well)
 *
 */
package org.portico2.rti.web;

/**
 * The single page served by the {@link StatusServer}. It is kept self-contained (no external
 * fonts, scripts or styles) because an RTI often runs on networks with no internet access.
 * Everything shown is written into the document as text, never as markup, as federate and
 * federation names come from whoever connects.
 */
final class StatusPage
{
	private StatusPage() {}

	static final String HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Portico RTI</title>
<style>
:root {
  color-scheme: light;
  --page: #f4f5f7; --surface: #ffffff; --surface-2: #f7f8fa; --ink: #191919; --muted: #666666;
  --line: #e7e7e7; --axis: #c2c2c2; --border: rgba(11,11,11,0.10);
  --series-1: #257de0; --series-2: #f47230;
  --accent: #1b64be; --accent-soft: #e6f0fc; --hub: #1b64be;
  --good: #0aac23; --good-ink: #006c10; --warning: #fbb315; --critical: #dc3c3d; --critical-ink: #b3261e;
  --chip: #eef0f3; --shadow: 0 1px 2px rgba(11,11,11,0.06), 0 4px 14px rgba(11,11,11,0.05);
  --sans: system-ui, -apple-system, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
  --mono: ui-monospace, SFMono-Regular, Menlo, Consolas, "Liberation Mono", monospace;
}
@media (prefers-color-scheme: dark) {
  :root:where(:not([data-theme="light"])) {
    color-scheme: dark;
    --page: #0b0b0b; --surface: #191919; --surface-2: #202020; --ink: #efefef; --muted: #9c9c9c;
    --line: #303030; --axis: #474747; --border: rgba(255,255,255,0.10);
    --series-1: #338ced; --series-2: #e76624;
    --accent: #6aabf1; --accent-soft: #14283f; --hub: #257de0;
    --good-ink: #53c556; --critical-ink: #eb6263;
    --chip: #262626; --shadow: 0 1px 2px rgba(0,0,0,0.5);
  }
}
:root[data-theme="dark"] {
  color-scheme: dark;
  --page: #0b0b0b; --surface: #191919; --surface-2: #202020; --ink: #efefef; --muted: #9c9c9c;
  --line: #303030; --axis: #474747; --border: rgba(255,255,255,0.10);
  --series-1: #338ced; --series-2: #e76624;
  --accent: #6aabf1; --accent-soft: #14283f; --hub: #257de0;
  --good-ink: #53c556; --critical-ink: #eb6263;
  --chip: #262626; --shadow: 0 1px 2px rgba(0,0,0,0.5);
}
* { box-sizing: border-box; }
html, body { margin: 0; }
body { background: var(--page); color: var(--ink); font: 14px/1.45 var(--sans); }
button { font: inherit; color: inherit; }
.num { font-variant-numeric: tabular-nums; }
.muted { color: var(--muted); }
.mono { font-family: var(--mono); font-size: 12.5px; }

/* ---- top bar ---- */
header.bar { display: flex; align-items: center; gap: 14px; padding: 10px 20px; background: var(--surface);
  border-bottom: 1px solid var(--border); position: sticky; top: 0; z-index: 5; flex-wrap: wrap; }
.brand { display: flex; align-items: center; gap: 10px; font-weight: 650; font-size: 16px; }
.brand svg { display: block; }
.bar .meta { color: var(--muted); font-size: 13px; }
.bar .spacer { flex: 1; }
.live { display: inline-flex; align-items: center; gap: 6px; font-size: 13px; padding: 3px 10px; border-radius: 999px;
  background: var(--chip); }
.live i { width: 8px; height: 8px; border-radius: 50%; background: var(--good); display: inline-block; }
.live.down i { background: var(--critical); }
.iconbtn { border: 1px solid var(--border); background: var(--surface); border-radius: 8px; padding: 5px 9px; cursor: pointer; }
.iconbtn:hover { background: var(--surface-2); }

/* ---- layout ---- */
.shell { display: grid; grid-template-columns: 270px minmax(0,1fr); gap: 18px; padding: 18px 20px 40px; max-width: 1600px; margin: 0 auto; }
@media (max-width: 900px) { .shell { grid-template-columns: 1fr; } }
.side h2, .card h3 { font-size: 12px; letter-spacing: .06em; text-transform: uppercase; color: var(--muted); margin: 0 0 10px; font-weight: 600; }
.fedlist { display: flex; flex-direction: column; gap: 8px; }
.fedbtn { text-align: left; width: 100%; border: 1px solid var(--border); background: var(--surface); border-radius: 12px;
  padding: 11px 13px; cursor: pointer; display: block; }
.fedbtn:hover { background: var(--surface-2); }
.fedbtn[aria-pressed="true"] { border-color: var(--accent); box-shadow: inset 3px 0 0 var(--accent); background: var(--accent-soft); }
.fedbtn .name { font-weight: 600; font-size: 15px; overflow-wrap: anywhere; }
.fedbtn .sub { color: var(--muted); font-size: 12.5px; margin-top: 2px; }
.side .block { margin-top: 22px; }
.conn { font-size: 12.5px; color: var(--muted); margin: 0; padding: 0; list-style: none; }
.conn li { padding: 3px 0; overflow-wrap: anywhere; }

.card { background: var(--surface); border: 1px solid var(--border); border-radius: 14px; padding: 16px 18px; box-shadow: var(--shadow); min-width: 0; }
.main { display: flex; flex-direction: column; gap: 16px; min-width: 0; }
.titlerow { display: flex; align-items: baseline; gap: 12px; flex-wrap: wrap; }
.titlerow h1 { font-size: 24px; margin: 0; font-weight: 650; overflow-wrap: anywhere; }
.titlerow .spacer { flex: 1; }
.chip { display: inline-block; background: var(--chip); border-radius: 999px; padding: 2px 9px; font-size: 12px; white-space: nowrap; }
.chip.on { background: var(--accent-soft); color: var(--accent); font-weight: 600; }
.chip.wait { background: transparent; border: 1px dashed var(--axis); }

.tiles { display: grid; grid-template-columns: repeat(4, minmax(0,1fr)); gap: 14px; }
@media (max-width: 1100px) { .tiles { grid-template-columns: repeat(2, minmax(0,1fr)); } }
.tile .label { color: var(--muted); font-size: 12.5px; }
.tile .value { font-size: 30px; font-weight: 650; line-height: 1.15; margin-top: 2px; }
.tile .value small { font-size: 14px; font-weight: 500; color: var(--muted); margin-left: 4px; }
.tile .foot { color: var(--muted); font-size: 12.5px; margin-top: 4px; min-height: 18px; }
.tile svg { display: block; margin-top: 6px; width: 100%; height: 34px; }

.two { display: grid; grid-template-columns: minmax(0,1.1fr) minmax(0,1fr); gap: 16px; }
@media (max-width: 1200px) { .two { grid-template-columns: 1fr; } }
svg text { font-family: var(--sans); fill: var(--ink); }
svg .t-muted { fill: var(--muted); }
.node { cursor: pointer; }
.node circle.body { fill: var(--surface); stroke: var(--axis); stroke-width: 2; }
.node:hover circle.body { stroke: var(--accent); }
.node.sel circle.body { stroke: var(--accent); stroke-width: 3; fill: var(--accent-soft); }
.node:focus-visible { outline: none; }
.node:focus-visible circle.body { stroke: var(--accent); stroke-width: 3; }
.link { stroke: var(--axis); fill: none; }
.link.flow { stroke: var(--series-1); stroke-dasharray: 3 9; stroke-linecap: round; animation: flow 1.2s linear infinite; }
.link.flow.in { animation-direction: reverse; }
@keyframes flow { to { stroke-dashoffset: -24; } }
@media (prefers-reduced-motion: reduce) { .link.flow { animation: none; } }
.hub { fill: var(--hub); }
.hubtext { fill: #ffffff; }

table { border-collapse: collapse; width: 100%; }
th { text-align: left; font-size: 12px; color: var(--muted); font-weight: 600; padding: 6px 10px; border-bottom: 1px solid var(--line); white-space: nowrap; }
td { padding: 8px 10px; border-bottom: 1px solid var(--line); vertical-align: middle; }
th.r, td.r { text-align: right; }
tbody tr { cursor: pointer; }
tbody tr:hover { background: var(--surface-2); }
tbody tr.sel { background: var(--accent-soft); }
tbody tr:last-child td { border-bottom: 0; }
.tablewrap { overflow-x: auto; }
.fname { font-weight: 600; }

.detail .head { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 12px; }
.detail .head h2 { margin: 0; font-size: 19px; font-weight: 650; overflow-wrap: anywhere; }
.detail .head .spacer { flex: 1; }
.kv { display: grid; grid-template-columns: repeat(auto-fill, minmax(150px,1fr)); gap: 12px 18px; margin: 0; }
.kv div { min-width: 0; }
.kv dt { color: var(--muted); font-size: 12px; }
.kv dd { margin: 0; font-size: 15px; font-weight: 550; overflow-wrap: anywhere; }
.legend { display: flex; gap: 16px; font-size: 12.5px; color: var(--muted); margin: 14px 0 2px; flex-wrap: wrap; }
.legend i { display: inline-block; width: 14px; height: 3px; border-radius: 2px; vertical-align: middle; margin-right: 6px; }
.chartbox { position: relative; }
.tip { position: absolute; pointer-events: none; background: var(--ink); color: var(--surface); border-radius: 8px; padding: 6px 9px;
  font-size: 12px; white-space: nowrap; transform: translate(-50%, -110%); z-index: 3; display: none; }
details { border-top: 1px solid var(--line); padding: 9px 0 2px; }
details:first-of-type { margin-top: 14px; }
details summary { cursor: pointer; font-weight: 550; }
details summary span { color: var(--muted); font-weight: 400; margin-left: 6px; }
.classlist { margin: 8px 0 6px; padding: 0; list-style: none; max-height: 220px; overflow: auto; font-size: 12.5px; }
.classlist li { padding: 2px 0; overflow-wrap: anywhere; }

.btn { border: 1px solid var(--border); background: var(--surface); border-radius: 9px; padding: 7px 13px; cursor: pointer; font-weight: 550; }
.btn:hover:not(:disabled) { background: var(--surface-2); }
.btn.danger { color: var(--critical-ink); border-color: var(--critical-ink); }
.btn.danger.solid { background: var(--critical); color: #ffffff; border-color: var(--critical); }
.btn:disabled { opacity: .5; cursor: not-allowed; }
.hint { font-size: 12px; color: var(--muted); }

.bars { display: grid; grid-template-columns: minmax(0,1fr) 120px 44px; gap: 6px 10px; align-items: center; font-size: 13px; }
.bars .bn { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; direction: rtl; text-align: left; }
.bars .bt { height: 10px; background: var(--chip); border-radius: 4px; overflow: hidden; }
.bars .bt i { display: block; height: 100%; background: var(--series-1); border-radius: 0 4px 4px 0; }
.bars .bv { text-align: right; }

.sync { display: flex; flex-direction: column; gap: 10px; }
.sync .row { display: flex; gap: 10px; align-items: baseline; flex-wrap: wrap; }
.events { margin: 0; padding: 0; list-style: none; max-height: 340px; overflow: auto; }
.events li { display: grid; grid-template-columns: 70px 150px minmax(0,1fr); gap: 10px; padding: 6px 0; border-bottom: 1px solid var(--line); font-size: 13px; }
.events li:last-child { border-bottom: 0; }
.events .k { font-weight: 600; }
.events .k.bad { color: var(--critical-ink); }
.empty { color: var(--muted); padding: 18px 4px; text-align: center; }
.bigempty { padding: 70px 20px; text-align: center; color: var(--muted); }
.bigempty b { display: block; color: var(--ink); font-size: 18px; margin-bottom: 6px; }

dialog { border: 1px solid var(--border); border-radius: 14px; padding: 20px 22px; max-width: 440px; background: var(--surface); color: var(--ink); box-shadow: 0 20px 60px rgba(0,0,0,.3); }
dialog::backdrop { background: rgba(0,0,0,.45); }
dialog h2 { margin: 0 0 8px; font-size: 18px; }
dialog .actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 18px; }
#toast { position: fixed; left: 50%; bottom: 24px; transform: translateX(-50%); background: var(--ink); color: var(--surface);
  padding: 10px 16px; border-radius: 10px; display: none; z-index: 20; max-width: 90vw; }
</style>
</head>
<body>
<header class="bar">
  <div class="brand">
    <svg width="26" height="26" viewBox="0 0 26 26" aria-hidden="true"><circle cx="13" cy="13" r="5" fill="var(--hub)"/><g stroke="var(--hub)" stroke-width="1.6" fill="var(--surface)"><line x1="13" y1="13" x2="4" y2="5"/><line x1="13" y1="13" x2="22" y2="6"/><line x1="13" y1="13" x2="20" y2="22"/><line x1="13" y1="13" x2="5" y2="21"/><circle cx="4" cy="5" r="2.6"/><circle cx="22" cy="6" r="2.6"/><circle cx="20" cy="22" r="2.6"/><circle cx="5" cy="21" r="2.6"/></g><circle cx="13" cy="13" r="5" fill="var(--hub)"/></svg>
    <span>Portico RTI</span>
  </div>
  <span class="meta" id="meta"></span>
  <span class="spacer"></span>
  <span class="live" id="live"><i></i><span id="livetext"></span></span>
  <button class="iconbtn" id="theme" type="button"></button>
</header>
<div class="shell">
  <aside class="side">
    <h2 id="h-feds"></h2>
    <div class="fedlist" id="fedlist"></div>
    <div class="block"><h2 id="h-conn"></h2><ul class="conn" id="conn"></ul></div>
  </aside>
  <main class="main" id="main"></main>
</div>
<dialog id="confirm"><h2 id="c-title"></h2><div id="c-text"></div>
  <div class="actions"><button class="btn" id="c-cancel" type="button"></button><button class="btn danger solid" id="c-ok" type="button"></button></div>
</dialog>
<div id="toast" role="status"></div>
<script>
"use strict";
/* Everything that comes from the RTI (federate and federation names, class names...) is put
   into the document as text, never as markup: those names are chosen by whoever connects. */
const FR = (navigator.language || "en").toLowerCase().startsWith("fr");
const T = FR ? {
  feds: "Fédérations", conn: "Connexions du RTI", live: "En direct", down: "RTI injoignable", dark: "Sombre", light: "Clair",
  up: "démarré depuis", nofed: "Aucune fédération", nofedtext: "Le RTI tourne. La première fédération créée par un fédéré apparaîtra ici.",
  federates: "Fédérés", federate: "fédéré", objects: "Objets", object: "objet", throughput: "Débit", persec: "/s",
  fedtime: "Temps de la fédération", lbts: "LBTS", notime: "Aucun fédéré régulateur", topology: "Fédération", time: "Temps logique",
  name: "Nom", type: "Type", host: "Hôte", ltime: "Temps", switches: "Gestion du temps", state: "État", sent: "Émis /s", recv: "Reçus /s", owned: "Objets",
  reg: "Régulateur", con: "Contraint", pending: "en attente", advancing: "Avance demandée", granted: "Accordé", idle: "—",
  eject: "Éjecter", ejectq: "Éjecter ce fédéré ?", ejecttext: "sera retiré de la fédération, ses objets seront supprimés et sa connexion au RTI fermée.",
  cancel: "Annuler", destroy: "Détruire la fédération", destroyq: "Détruire cette fédération ?", destroytext: "n'a plus de fédéré. Elle sera supprimée du RTI.",
  localonly: "Actions réservées au poste du RTI (option --http-actions all pour les ouvrir).",
  handle: "Handle", address: "Connexion", lookahead: "Lookahead", requested: "Temps demandé", async: "Livraison asynchrone", yes: "Oui", no: "Non",
  updSent: "Mises à jour émises", reflRecv: "Réflexions reçues", intSent: "Interactions émises", intRecv: "Interactions reçues",
  objReg: "Objets enregistrés", objDisc: "Objets découverts", objOwned: "Objets possédés",
  rate: "Activité (messages par seconde)", sUpd: "Mises à jour émises", sInt: "Interactions émises",
  pubO: "Classes d'objets publiées", subO: "Classes d'objets souscrites", pubI: "Interactions publiées", subI: "Interactions souscrites",
  byclass: "Objets par classe", sync: "Points de synchronisation", nosync: "Aucun point de synchronisation", events: "Journal",
  noevents: "Aucun événement", synced: "Synchronisé", waiting: "En attente de", achieved: "Atteint par", fom: "Modules FOM",
  select: "Sélectionnez un fédéré dans le graphe ou le tableau pour voir son détail.", noobj: "Aucun objet enregistré",
  nofederates: "Aucun fédéré dans cette fédération", current: "temps courant", req: "temps demandé", others: "autres classes", all: "Tous"
} : {
  feds: "Federations", conn: "RTI connections", live: "Live", down: "RTI unreachable", dark: "Dark", light: "Light",
  up: "up for", nofed: "No federation", nofedtext: "The RTI is running. The first federation a federate creates will show up here.",
  federates: "Federates", federate: "federate", objects: "Objects", object: "object", throughput: "Throughput", persec: "/s",
  fedtime: "Federation time", lbts: "LBTS", notime: "No regulating federate", topology: "Federation", time: "Logical time",
  name: "Name", type: "Type", host: "Host", ltime: "Time", switches: "Time management", state: "State", sent: "Sent /s", recv: "Received /s", owned: "Objects",
  reg: "Regulating", con: "Constrained", pending: "pending", advancing: "Advance requested", granted: "Granted", idle: "—",
  eject: "Eject", ejectq: "Eject this federate?", ejecttext: "will be removed from the federation, its objects deleted and its connection to the RTI closed.",
  cancel: "Cancel", destroy: "Destroy federation", destroyq: "Destroy this federation?", destroytext: "has no federate left. It will be removed from the RTI.",
  localonly: "Actions are limited to the machine the RTI runs on (--http-actions all opens them).",
  handle: "Handle", address: "Connection", lookahead: "Lookahead", requested: "Requested time", async: "Asynchronous delivery", yes: "Yes", no: "No",
  updSent: "Updates sent", reflRecv: "Reflections received", intSent: "Interactions sent", intRecv: "Interactions received",
  objReg: "Objects registered", objDisc: "Objects discovered", objOwned: "Objects owned",
  rate: "Activity (messages per second)", sUpd: "Updates sent", sInt: "Interactions sent",
  pubO: "Published object classes", subO: "Subscribed object classes", pubI: "Published interactions", subI: "Subscribed interactions",
  byclass: "Objects by class", sync: "Synchronization points", nosync: "No synchronization point", events: "Event log",
  noevents: "No event", synced: "Synchronized", waiting: "Waiting for", achieved: "Achieved by", fom: "FOM modules",
  select: "Select a federate in the graph or the table to see its details.", noobj: "No object registered",
  nofederates: "No federate in this federation", current: "current time", req: "requested time", others: "other classes", all: "All"
};

const SVGNS = "http://www.w3.org/2000/svg";
function el( tag, attrs, children ) {
  const node = document.createElement( tag );
  if( attrs ) for( const key in attrs ) {
    const value = attrs[key];
    if( value === null || value === undefined || value === false ) continue;
    if( key === "class" ) node.className = value;
    else if( key === "text" ) node.textContent = value;
    else if( key.startsWith("on") ) node.addEventListener( key.substring(2), value );
    else node.setAttribute( key, value === true ? "" : value );
  }
  if( children ) for( const child of children ) if( child ) node.appendChild( child );
  return node;
}
function svg( tag, attrs, children ) {
  const node = document.createElementNS( SVGNS, tag );
  if( attrs ) for( const key in attrs ) {
    const value = attrs[key];
    if( value === null || value === undefined || value === false ) continue;
    if( key === "text" ) node.textContent = value;
    else if( key.startsWith("on") ) node.addEventListener( key.substring(2), value );
    else node.setAttribute( key, value );
  }
  if( children ) for( const child of children ) if( child ) node.appendChild( child );
  return node;
}
function fmt( value, digits ) {
  if( value === null || value === undefined || Number.isNaN(value) ) return "—";
  const d = digits === undefined ? 3 : digits;
  return Number(value).toLocaleString( undefined, {maximumFractionDigits: d} );
}
function fmtRate( value ) { return value === null || value === undefined ? "—" : fmt( value, value < 10 ? 1 : 0 ); }
function duration( ms ) {
  let s = Math.max( 0, Math.floor(ms/1000) );
  const d = Math.floor(s/86400); s -= d*86400;
  const h = Math.floor(s/3600); s -= h*3600;
  const m = Math.floor(s/60); s -= m*60;
  if( d > 0 ) return d+(FR?" j ":" d ")+h+" h";
  if( h > 0 ) return h+" h "+m+" min";
  if( m > 0 ) return m+" min "+s+" s";
  return s+" s";
}
function shortClass( name ) {
  const parts = String(name).split(".");
  return parts[parts.length-1];
}
function initials( name ) {
  const clean = String(name).replace( /[^A-Za-z0-9]+/g, " " ).trim();
  if( clean.length === 0 ) return "?";
  const words = clean.split(" ");
  if( words.length > 1 ) return (words[0][0]+words[1][0]).toUpperCase();
  const caps = clean.replace( /[^A-Z0-9]/g, "" );
  return (caps.length >= 2 ? caps.substring(0,2) : clean.substring(0,2)).toUpperCase();
}

/* ---- state ---- */
const state = { status: null, federation: null, federate: null, open: new Set(), failed: 0 };
const samplesBy = new Map();   // "federation/handle" -> [{t, upd, int, refl, intr}]
const HISTORY = 90;
function key( federation, federate ) { return federation.name+"/"+federate.handle; }

function record( status ) {
  const seen = new Set();
  for( const federation of status.federations ) for( const federate of federation.federates ) {
    const k = key( federation, federate );
    seen.add( k );
    let samples = samplesBy.get( k );
    if( !samples ) { samples = []; samplesBy.set( k, samples ); }
    samples.push( { t: status.now, upd: federate.updatesSent||0, int: federate.interactionsSent||0,
                    refl: federate.reflectionsReceived||0, intr: federate.interactionsReceived||0 } );
    if( samples.length > HISTORY+1 ) samples.shift();
  }
  for( const k of Array.from(samplesBy.keys()) ) if( !seen.has(k) ) samplesBy.delete( k );
}
/* per-second rates between consecutive samples: [{t, upd, int, out, in}] */
function rates( federation, federate ) {
  const samples = samplesBy.get( key(federation,federate) ) || [];
  const out = [];
  for( let i = 1; i < samples.length; i++ ) {
    const a = samples[i-1], b = samples[i], dt = (b.t-a.t)/1000;
    if( dt <= 0 ) continue;
    const upd = Math.max(0,(b.upd-a.upd)/dt), int = Math.max(0,(b.int-a.int)/dt);
    const refl = Math.max(0,(b.refl-a.refl)/dt), intr = Math.max(0,(b.intr-a.intr)/dt);
    out.push( { t: b.t, upd: upd, int: int, out: upd+int, in: refl+intr } );
  }
  return out;
}
function lastRate( federation, federate ) {
  const r = rates( federation, federate );
  return r.length ? r[r.length-1] : null;
}
function federationRates( federation ) {
  const byTime = new Map();
  for( const federate of federation.federates ) for( const r of rates(federation,federate) )
    byTime.set( r.t, (byTime.get(r.t)||0)+r.out );
  return Array.from( byTime.entries() ).sort( (a,b) => a[0]-b[0] ).map( e => ({t: e[0], v: e[1]}) );
}

/* ---- small pieces ---- */
function timeChips( federate ) {
  const chips = [];
  if( federate.regulating === "ON" ) chips.push( el("span",{class:"chip on",text:T.reg}) );
  else if( federate.regulating === "PENDING" ) chips.push( el("span",{class:"chip wait",text:T.reg+" ("+T.pending+")"}) );
  if( federate.constrained === "ON" ) chips.push( el("span",{class:"chip on",text:T.con}) );
  else if( federate.constrained === "PENDING" ) chips.push( el("span",{class:"chip wait",text:T.con+" ("+T.pending+")"}) );
  if( chips.length === 0 ) chips.push( el("span",{class:"muted",text:"—"}) );
  const box = el( "span", {style:"display:inline-flex;gap:5px;flex-wrap:wrap"}, chips );
  return box;
}
function usesTime( federate ) { return federate.regulating !== "OFF" || federate.constrained !== "OFF"; }

function sparkline( values, width, height ) {
  const node = svg( "svg", {viewBox:"0 0 "+width+" "+height, preserveAspectRatio:"none", "aria-hidden":"true"} );
  if( values.length < 2 ) return node;
  const max = Math.max( 1, ...values );
  const step = width/(HISTORY-1), x0 = width-(values.length-1)*step;
  let d = "";
  values.forEach( (v,i) => { d += (i?"L":"M")+(x0+i*step).toFixed(1)+" "+(height-2-(v/max)*(height-4)).toFixed(1); } );
  node.appendChild( svg("path",{d: d+"L"+width+" "+height+"L"+x0.toFixed(1)+" "+height+"Z", fill:"var(--series-1)", opacity:"0.12"}) );
  node.appendChild( svg("path",{d: d, fill:"none", stroke:"var(--series-1)", "stroke-width":"2", "vector-effect":"non-scaling-stroke"}) );
  return node;
}

/* ---- topology graph ---- */
function topology( federation ) {
  const W = 640, H = 400, cx = W/2, cy = H/2 - 4;
  const node = svg( "svg", {viewBox:"0 0 "+W+" "+H, role:"img", "aria-label":T.topology+" "+federation.name, style:"width:100%;height:auto;display:block"} );
  const n = federation.federates.length;
  const rx = n <= 2 ? 210 : 235, ry = n <= 2 ? 0 : 135;
  const r = n > 10 ? 17 : 23;
  const links = svg( "g" ), nodes = svg( "g" );
  federation.federates.forEach( (federate,i) => {
    const angle = n === 1 ? Math.PI : (n === 2 ? (i ? 0 : Math.PI) : -Math.PI/2 + i*2*Math.PI/n);
    const x = cx + rx*Math.cos(angle), y = cy + ry*Math.sin(angle);
    const rate = lastRate( federation, federate );
    const out = rate ? rate.out : 0, inn = rate ? rate.in : 0;
    const width = 1.5 + Math.min( 5, Math.log10(1+out+inn)*1.6 );
    links.appendChild( svg("line",{class:"link", x1:cx, y1:cy, x2:x, y2:y, "stroke-width":width.toFixed(1), opacity:"0.55"}) );
    if( out > 0 || inn > 0 )
      links.appendChild( svg("line",{class:"link flow"+(out >= inn ? " in" : ""), x1:cx, y1:cy, x2:x, y2:y, "stroke-width":Math.max(2,width-1).toFixed(1)}) );

    const selected = state.federate === federate.handle;
    const pick = () => { state.federate = selected ? null : federate.handle; render(); };
    const g = svg( "g", {class:"node"+(selected?" sel":""), tabindex:"0", role:"button", "aria-label":federate.name,
                         onclick: pick, onkeydown: e => { if( e.key === "Enter" || e.key === " " ) { e.preventDefault(); pick(); } }} );
    g.appendChild( svg("title",{text: federate.name+" — "+fmtRate(out)+" "+T.sent+", "+fmtRate(inn)+" "+T.recv}) );
    g.appendChild( svg("circle",{class:"body", cx:x, cy:y, r:r}) );
    g.appendChild( svg("text",{x:x, y:y+4.5, "text-anchor":"middle", "font-size": r > 20 ? 13 : 11, "font-weight":"650", text: initials(federate.name)}) );
    const below = y >= cy || n <= 2;
    const ly = below ? y+r+16 : y-r-20;
    let label = federate.name; if( label.length > 22 ) label = label.substring(0,21)+"…";
    g.appendChild( svg("text",{x:x, y:ly, "text-anchor":"middle", "font-size":"12.5", "font-weight":"600", text: label}) );
    const flags = (federate.regulating === "ON" ? "R" : "")+(federate.constrained === "ON" ? "C" : "");
    const sub = (usesTime(federate) ? "t = "+fmt(federate.time)+(flags ? "  ·  "+flags : "") : fmtRate(out)+" "+T.persec);
    g.appendChild( svg("text",{class:"t-muted", x:x, y:ly+14, "text-anchor":"middle", "font-size":"11", text: sub}) );
    nodes.appendChild( g );
  });
  node.appendChild( links );
  node.appendChild( svg("circle",{class:"hub", cx:cx, cy:cy, r:46}) );
  let hubName = federation.name; if( hubName.length > 10 ) hubName = hubName.substring(0,9)+"…";
  node.appendChild( svg("text",{class:"hubtext", x:cx, y:cy-1, "text-anchor":"middle", "font-size":"13", "font-weight":"650", text: hubName}) );
  node.appendChild( svg("text",{class:"hubtext", x:cx, y:cy+15, "text-anchor":"middle", "font-size":"11", opacity:"0.85", text: n+" "+T.federate+(n>1?"s":"")}) );
  node.appendChild( nodes );
  return node;
}

/* ---- logical time: one shared axis, one row per federate ---- */
function timePlot( federation ) {
  const feds = federation.federates;
  const values = [];
  for( const f of feds ) { values.push( f.time||0 ); if( f.advancing ) values.push( f.requestedTime||0 ); }
  if( federation.lbts !== null && federation.lbts !== undefined ) values.push( federation.lbts );
  let min = Math.min( ...values ), max = Math.max( ...values );
  if( !isFinite(min) ) { min = 0; max = 1; }
  if( max - min < 1e-9 ) { min = Math.max(0,min-1); max = max+1; }
  const pad = (max-min)*0.08; min = Math.max( 0, min-pad ); max = max+pad;
  const rowH = 30, left = 150, right = 26, top = 30, W = 560;
  const H = top + feds.length*rowH + 34;
  const X = v => left + (v-min)/(max-min)*(W-left-right);
  const node = svg( "svg", {viewBox:"0 0 "+W+" "+H, role:"img", "aria-label":T.time, style:"width:100%;height:auto;display:block"} );
  const ticks = 4;
  for( let i = 0; i <= ticks; i++ ) {
    const v = min + (max-min)*i/ticks, x = X(v);
    node.appendChild( svg("line",{x1:x, y1:top-6, x2:x, y2:H-30, stroke:"var(--line)"}) );
    node.appendChild( svg("text",{class:"t-muted", x:x, y:H-12, "text-anchor":"middle", "font-size":"11", text: fmt(v,2)}) );
  }
  node.appendChild( svg("line",{x1:left, y1:H-30, x2:W-right, y2:H-30, stroke:"var(--axis)"}) );
  if( federation.lbts !== null && federation.lbts !== undefined ) {
    const x = X(federation.lbts);
    node.appendChild( svg("line",{x1:x, y1:top-10, x2:x, y2:H-30, stroke:"var(--ink)", "stroke-width":"1.5", "stroke-dasharray":"4 3"}) );
    node.appendChild( svg("text",{x:x, y:top-14, "text-anchor": x > W-80 ? "end" : "middle", "font-size":"11", "font-weight":"600", text: T.lbts+" "+fmt(federation.lbts,2)}) );
  }
  feds.forEach( (f,i) => {
    const y = top + i*rowH + rowH/2;
    const selected = state.federate === f.handle;
    let label = f.name; if( label.length > 19 ) label = label.substring(0,18)+"…";
    node.appendChild( svg("text",{x:left-12, y:y+4, "text-anchor":"end", "font-size":"12.5", "font-weight": selected ? "700" : "500", text: label}) );
    const x = X(f.time||0);
    const g = svg( "g" );
    g.appendChild( svg("title",{text: f.name+" — "+T.current+" "+fmt(f.time)+(f.advancing ? ", "+T.req+" "+fmt(f.requestedTime) : "")}) );
    if( f.advancing && f.requestedTime > f.time ) {
      const xr = X(f.requestedTime);
      g.appendChild( svg("line",{x1:x, y1:y, x2:xr, y2:y, stroke:"var(--series-1)", "stroke-width":"2", "stroke-dasharray":"2 4"}) );
      g.appendChild( svg("circle",{cx:xr, cy:y, r:5, fill:"var(--surface)", stroke:"var(--series-1)", "stroke-width":"2"}) );
    }
    g.appendChild( svg("circle",{cx:x, cy:y, r:6, fill: usesTime(f) ? "var(--series-1)" : "var(--axis)", stroke:"var(--surface)", "stroke-width":"2"}) );
    g.appendChild( svg("rect",{x:left, y:y-rowH/2, width:W-left-right, height:rowH, fill:"transparent"}) );
    node.appendChild( g );
  });
  const wrap = el( "div" );
  wrap.appendChild( node );
  const legend = el( "div", {class:"legend"} );
  const dot = (fill,stroke) => { const s = svg("svg",{width:14,height:14,style:"vertical-align:middle;margin-right:6px"}); s.appendChild( svg("circle",{cx:7,cy:7,r:5,fill:fill,stroke:stroke,"stroke-width":2}) ); return s; };
  legend.appendChild( el("span",null,[dot("var(--series-1)","var(--surface)"), document.createTextNode(T.current)]) );
  legend.appendChild( el("span",null,[dot("var(--surface)","var(--series-1)"), document.createTextNode(T.req)]) );
  wrap.appendChild( legend );
  return wrap;
}

/* ---- activity chart of one federate: two lines, shared axis, crosshair tooltip ---- */
function rateChart( federation, federate ) {
  const data = rates( federation, federate );
  const W = 720, H = 170, left = 44, right = 12, top = 10, bottom = 24;
  const box = el( "div", {class:"chartbox"} );
  const node = svg( "svg", {viewBox:"0 0 "+W+" "+H, style:"width:100%;height:auto;display:block", role:"img", "aria-label":T.rate} );
  const max = Math.max( 1, ...data.map( d => Math.max(d.upd,d.int) ) );
  const nice = Math.pow( 10, Math.floor(Math.log10(max)) );
  const top_ = Math.ceil( max/nice )*nice;
  const X = i => left + (W-left-right)*(HISTORY-1-(data.length-1-i))/(HISTORY-1);
  const Y = v => top + (H-top-bottom)*(1-v/top_);
  for( let i = 0; i <= 2; i++ ) {
    const v = top_*i/2;
    node.appendChild( svg("line",{x1:left, y1:Y(v), x2:W-right, y2:Y(v), stroke: i ? "var(--line)" : "var(--axis)"}) );
    node.appendChild( svg("text",{class:"t-muted", x:left-8, y:Y(v)+4, "text-anchor":"end", "font-size":"11", text: fmt(v,0)}) );
  }
  node.appendChild( svg("text",{class:"t-muted", x:W-right, y:H-6, "text-anchor":"end", "font-size":"11", text: FR ? "maintenant" : "now"}) );
  node.appendChild( svg("text",{class:"t-muted", x:left, y:H-6, "font-size":"11", text: "− 3 min"}) );
  const line = (field,color) => {
    if( data.length < 2 ) return;
    let d = ""; data.forEach( (p,i) => { d += (i?"L":"M")+X(i).toFixed(1)+" "+Y(p[field]).toFixed(1); } );
    node.appendChild( svg("path",{d:d, fill:"none", stroke:color, "stroke-width":"2", "stroke-linejoin":"round"}) );
  };
  line( "int", "var(--series-2)" ); line( "upd", "var(--series-1)" );
  const cross = svg( "line", {y1:top, y2:H-bottom, stroke:"var(--axis)", "stroke-width":"1", visibility:"hidden"} );
  const d1 = svg( "circle", {r:4, fill:"var(--series-1)", stroke:"var(--surface)", "stroke-width":2, visibility:"hidden"} );
  const d2 = svg( "circle", {r:4, fill:"var(--series-2)", stroke:"var(--surface)", "stroke-width":2, visibility:"hidden"} );
  node.appendChild( cross ); node.appendChild( d2 ); node.appendChild( d1 );
  const tip = el( "div", {class:"tip"} );
  const hide = () => { for( const n of [cross,d1,d2] ) n.setAttribute("visibility","hidden"); tip.style.display = "none"; };
  node.addEventListener( "mouseleave", hide );
  node.addEventListener( "mousemove", e => {
    if( data.length === 0 ) return;
    const rect = node.getBoundingClientRect();
    const x = (e.clientX-rect.left)/rect.width*W;
    let best = 0, dist = Infinity;
    data.forEach( (p,i) => { const dd = Math.abs(X(i)-x); if( dd < dist ) { dist = dd; best = i; } } );
    const p = data[best], px = X(best);
    cross.setAttribute("x1",px); cross.setAttribute("x2",px);
    d1.setAttribute("cx",px); d1.setAttribute("cy",Y(p.upd)); d2.setAttribute("cx",px); d2.setAttribute("cy",Y(p.int));
    for( const n of [cross,d1,d2] ) n.setAttribute("visibility","visible");
    tip.textContent = new Date(p.t).toLocaleTimeString()+"  ·  "+T.sUpd+" "+fmtRate(p.upd)+T.persec+"  ·  "+T.sInt+" "+fmtRate(p.int)+T.persec;
    tip.style.display = "block";
    tip.style.left = Math.min( Math.max(px/W*100,22), 78 )+"%";
    tip.style.top = (Math.min(Y(p.upd),Y(p.int))/H*100)+"%";
  });
  box.appendChild( node ); box.appendChild( tip );
  return box;
}

/* ---- actions ---- */
function toast( text ) {
  const node = document.getElementById( "toast" );
  node.textContent = text; node.style.display = "block";
  clearTimeout( toast.timer ); toast.timer = setTimeout( () => { node.style.display = "none"; }, 5000 );
}
function confirmAction( title, text, okLabel, url ) {
  const dialog = document.getElementById( "confirm" );
  document.getElementById( "c-title" ).textContent = title;
  document.getElementById( "c-text" ).textContent = text;
  const ok = document.getElementById( "c-ok" );
  ok.textContent = okLabel;
  ok.onclick = async () => {
    dialog.close();
    try {
      const response = await fetch( url, {method:"POST", headers:{"X-Portico-Action":"1"}} );
      const body = await response.json();
      toast( body.message || (response.ok ? "OK" : "Error "+response.status) );
    } catch( e ) { toast( String(e) ); }
    poll();
  };
  dialog.showModal();
}
function actionButton( label, enabled, onclick ) {
  const button = el( "button", {class:"btn danger", type:"button", text: label, onclick: onclick} );
  if( !enabled ) { button.disabled = true; button.title = T.localonly; }
  return button;
}

/* ---- sections ---- */
function tile( label, value, unit, foot, extra ) {
  const v = el( "div", {class:"value num", text: value} );
  if( unit ) v.appendChild( el("small",{text: unit}) );
  return el( "div", {class:"card tile"}, [ el("div",{class:"label",text:label}), v, extra || el("div",{class:"foot",text: foot||""}) ] );
}
function classDetails( id, title, names ) {
  const d = el( "details" );
  d.open = state.open.has( id );
  d.addEventListener( "toggle", () => { if( d.open ) state.open.add( id ); else state.open.delete( id ); } );
  const summary = el( "summary", {text: title} );
  summary.appendChild( el("span",{text: String(names.length)}) );
  d.appendChild( summary );
  const list = el( "ul", {class:"classlist mono"} );
  for( const name of names ) list.appendChild( el("li",{text: name}) );
  if( names.length ) d.appendChild( list );
  return d;
}
function detail( federation, federate, mayAct ) {
  const card = el( "div", {class:"card detail"} );
  const head = el( "div", {class:"head"}, [
    el("h2",{text: federate.name}), el("span",{class:"chip",text: federate.type||"—"}), timeChips(federate),
    el("span",{class:"spacer"}),
    actionButton( T.eject, mayAct, () => confirmAction( T.ejectq, federate.name+" "+T.ejecttext, T.eject,
      "/api/eject?federation="+encodeURIComponent(federation.name)+"&federate="+encodeURIComponent(federate.handle) ) )
  ]);
  card.appendChild( head );
  if( !mayAct ) card.appendChild( el("div",{class:"hint",style:"margin:-6px 0 12px;text-align:right",text: T.localonly}) );
  const kv = el( "dl", {class:"kv"} );
  const item = (k,v) => kv.appendChild( el("div",null,[ el("dt",{text:k}), el("dd",{class:"num",text: String(v)}) ]) );
  item( T.handle, federate.handle ); item( T.host, federate.host||"—" ); item( T.address, federate.address||"—" );
  item( T.ltime, fmt(federate.time) ); item( T.lookahead, fmt(federate.lookahead) );
  item( T.state, federate.advancing ? T.advancing+" → "+fmt(federate.requestedTime) : (usesTime(federate) ? T.granted : "—") );
  item( T.async, federate.asynchronousDelivery ? T.yes : T.no );
  item( T.updSent, fmt(federate.updatesSent,0) ); item( T.reflRecv, fmt(federate.reflectionsReceived,0) );
  item( T.intSent, fmt(federate.interactionsSent,0) ); item( T.intRecv, fmt(federate.interactionsReceived,0) );
  item( T.objOwned, fmt(federate.objectsOwned,0) ); item( T.objReg, fmt(federate.objectsRegistered,0) ); item( T.objDisc, fmt(federate.objectsDiscovered,0) );
  card.appendChild( kv );
  const legend = el( "div", {class:"legend"} );
  legend.appendChild( el("span",null,[ el("i",{style:"background:var(--series-1)"}), document.createTextNode(T.sUpd) ]) );
  legend.appendChild( el("span",null,[ el("i",{style:"background:var(--series-2)"}), document.createTextNode(T.sInt) ]) );
  legend.appendChild( el("span",{style:"margin-left:auto",text: T.rate}) );
  card.appendChild( legend );
  card.appendChild( rateChart(federation,federate) );
  const k = federation.name+"/"+federate.handle+"/";
  card.appendChild( classDetails(k+"po", T.pubO, federate.publishedObjectClasses||[]) );
  card.appendChild( classDetails(k+"so", T.subO, federate.subscribedObjectClasses||[]) );
  card.appendChild( classDetails(k+"pi", T.pubI, federate.publishedInteractionClasses||[]) );
  card.appendChild( classDetails(k+"si", T.subI, federate.subscribedInteractionClasses||[]) );
  return card;
}
function federateTable( federation ) {
  const table = el( "table" );
  const head = el( "tr" );
  for( const [text,right] of [[T.name],[T.type],[T.host],[T.switches],[T.ltime,1],[T.state],[T.sent,1],[T.recv,1],[T.owned,1]] )
    head.appendChild( el("th",{class: right ? "r" : null, text: text}) );
  table.appendChild( el("thead",null,[head]) );
  const body = el( "tbody" );
  for( const f of federation.federates ) {
    const rate = lastRate( federation, f );
    const selected = state.federate === f.handle;
    const row = el( "tr", {class: selected ? "sel" : null, tabindex:"0",
      onclick: () => { state.federate = selected ? null : f.handle; render(); },
      onkeydown: e => { if( e.key === "Enter" ) { state.federate = selected ? null : f.handle; render(); } }} );
    row.appendChild( el("td",{class:"fname",text: f.name}) );
    row.appendChild( el("td",{text: f.type||"—"}) );
    row.appendChild( el("td",{class:"muted",text: f.host||"—"}) );
    row.appendChild( el("td",null,[timeChips(f)]) );
    row.appendChild( el("td",{class:"r num",text: usesTime(f) ? fmt(f.time) : "—"}) );
    row.appendChild( el("td",{text: f.advancing ? T.advancing+" → "+fmt(f.requestedTime) : (usesTime(f) ? T.granted : "—")}) );
    row.appendChild( el("td",{class:"r num",text: rate ? fmtRate(rate.out) : "—"}) );
    row.appendChild( el("td",{class:"r num",text: rate ? fmtRate(rate.in) : "—"}) );
    row.appendChild( el("td",{class:"r num",text: fmt(f.objectsOwned,0)}) );
    body.appendChild( row );
  }
  table.appendChild( body );
  return el( "div", {class:"tablewrap"}, [table] );
}
function objectBars( federation ) {
  const classes = (federation.objectsByClass||[]).slice().sort( (a,b) => b.count-a.count );
  if( classes.length === 0 ) return el( "div", {class:"empty",text: T.noobj} );
  const top = classes.slice( 0, 10 ), rest = classes.slice( 10 );
  if( rest.length ) top.push( {name: rest.length+" "+T.others, count: rest.reduce( (s,c) => s+c.count, 0 ), other: true} );
  const max = Math.max( ...top.map( c => c.count ) );
  const box = el( "div", {class:"bars"} );
  for( const c of top ) {
    box.appendChild( el("div",{class:"bn",title: c.name,text: c.other ? c.name : shortClass(c.name)}) );
    box.appendChild( el("div",{class:"bt"},[ el("i",{style:"width:"+(c.count/max*100).toFixed(1)+"%"}) ]) );
    box.appendChild( el("div",{class:"bv num",text: fmt(c.count,0)}) );
  }
  return box;
}
function syncPoints( federation ) {
  const points = federation.syncPoints||[];
  if( points.length === 0 ) return el( "div", {class:"empty",text: T.nosync} );
  const box = el( "div", {class:"sync"} );
  for( const p of points ) {
    const row = el( "div", {class:"row"} );
    row.appendChild( el("b",{text: p.label}) );
    if( p.synchronized ) row.appendChild( el("span",{class:"chip on",text: "✓ "+T.synced}) );
    else row.appendChild( el("span",{class:"chip wait",text: T.waiting+" : "+((p.waiting||[]).join(", ")||"—")}) );
    if( !p.synchronized && (p.achieved||[]).length ) row.appendChild( el("span",{class:"muted",text: T.achieved+" : "+p.achieved.join(", ")}) );
    box.appendChild( row );
  }
  return box;
}
function events( status, federation ) {
  const list = el( "ul", {class:"events"} );
  const items = (status.events||[]).filter( e => !federation || !e.federation || e.federation === federation.name );
  if( items.length === 0 ) return el( "div", {class:"empty",text: T.noevents} );
  for( const e of items.slice(0,80) ) {
    const bad = /lost|ejected/i.test( e.kind||"" );
    list.appendChild( el("li",null,[
      el("span",{class:"muted num",text: new Date(e.time).toLocaleTimeString()}),
      el("span",{class:"k"+(bad?" bad":""),text: (bad ? "▲ " : "")+(e.kind||"")}),
      el("span",{text: e.message||""}) ]) );
  }
  return list;
}

/* ---- page ---- */
function render() {
  const status = state.status;
  if( !status ) return;
  if( document.getElementById("confirm").open ) return;   // don't redraw under an open question

  document.getElementById( "meta" ).textContent = (status.host ? status.host+"  ·  " : "")+"v"+status.rtiVersion+"  ·  "+T.up+" "+duration( status.now-status.startedAt );
  const conn = document.getElementById( "conn" ); conn.replaceChildren();
  for( const c of status.connections||[] ) conn.appendChild( el("li",{text: c}) );

  const federations = status.federations||[];
  if( !federations.some( f => f.name === state.federation ) ) {
    const wanted = decodeURIComponent( location.hash.replace("#","") );
    const match = federations.find( f => f.name === wanted );
    state.federation = match ? match.name : (federations.length ? federations[0].name : null);
    state.federate = null;
  }
  const list = document.getElementById( "fedlist" ); list.replaceChildren();
  for( const f of federations ) {
    const button = el( "button", {class:"fedbtn", type:"button", "aria-pressed": String(f.name === state.federation),
      onclick: () => { state.federation = f.name; state.federate = null; location.hash = encodeURIComponent(f.name); render(); }} );
    button.appendChild( el("div",{class:"name",text: f.name}) );
    button.appendChild( el("div",{class:"sub",text: f.federates.length+" "+T.federate+(f.federates.length>1?"s":"")+"  ·  "+fmt(f.objectCount,0)+" "+T.object+(f.objectCount>1?"s":"")}) );
    list.appendChild( button );
  }
  if( federations.length === 0 ) list.appendChild( el("div",{class:"muted",text: T.nofed}) );

  const main = document.getElementById( "main" );
  const scroll = window.scrollY;
  main.replaceChildren();
  const federation = federations.find( f => f.name === state.federation );
  if( !federation ) {
    main.appendChild( el("div",{class:"card bigempty"},[ el("b",{text: T.nofed}), document.createTextNode(T.nofedtext) ]) );
    main.appendChild( el("div",{class:"card"},[ el("h3",{text: T.events}), events(status,null) ]) );
    return;
  }
  if( !federation.federates.some( f => f.handle === state.federate ) ) state.federate = null;

  const title = el( "div", {class:"titlerow"}, [ el("h1",{text: federation.name}), el("span",{class:"chip",text: federation.hlaVersion}),
    el("span",{class:"chip",text: (federation.fomModules||[]).length+" "+T.fom}), el("span",{class:"spacer"}) ] );
  if( federation.federates.length === 0 )
    title.appendChild( actionButton( T.destroy, status.actions, () => confirmAction( T.destroyq, federation.name+" "+T.destroytext, T.destroy,
      "/api/destroy?federation="+encodeURIComponent(federation.name) ) ) );
  main.appendChild( title );

  const fr = federationRates( federation );
  const now = fr.length ? fr[fr.length-1].v : null;
  const regulating = federation.federates.filter( f => f.regulating === "ON" ).length;
  const constrained = federation.federates.filter( f => f.constrained === "ON" ).length;
  const hasLbts = federation.lbts !== null && federation.lbts !== undefined && regulating > 0;
  const tiles = el( "div", {class:"tiles"}, [
    tile( T.federates, String(federation.federates.length), null, regulating+" "+T.reg.toLowerCase()+(regulating>1?"s":"")+"  ·  "+constrained+" "+T.con.toLowerCase()+(constrained>1?"s":"") ),
    tile( T.objects, fmt(federation.objectCount,0), null, (n => n+(n === 1 ? (FR ? " classe" : " class") : " classes"))((federation.objectsByClass||[]).length) ),
    tile( T.throughput, now === null ? "—" : fmtRate(now), now === null ? null : "msg"+T.persec, null, sparkline( fr.map( p => p.v ), 240, 34 ) ),
    tile( T.fedtime, hasLbts ? fmt(federation.lbts,2) : "—", hasLbts ? T.lbts : null, hasLbts ? "" : T.notime )
  ]);
  main.appendChild( tiles );

  if( federation.federates.length === 0 ) {
    main.appendChild( el("div",{class:"card bigempty"},[ el("b",{text: T.nofederates}) ]) );
  } else {
    main.appendChild( el("div",{class:"two"},[
      el("div",{class:"card"},[ el("h3",{text: T.topology}), topology(federation) ]),
      el("div",{class:"card"},[ el("h3",{text: T.time}), timePlot(federation) ]) ]) );
    main.appendChild( el("div",{class:"card"},[ el("h3",{text: T.federates}), federateTable(federation) ]) );
    const selected = federation.federates.find( f => f.handle === state.federate );
    main.appendChild( selected ? detail( federation, selected, status.actions ) : el("div",{class:"card empty",text: T.select}) );
  }
  main.appendChild( el("div",{class:"two"},[
    el("div",{class:"card"},[ el("h3",{text: T.byclass}), objectBars(federation) ]),
    el("div",{class:"card"},[ el("h3",{text: T.sync}), syncPoints(federation) ]) ]) );
  const fomCard = el( "div", {class:"card"}, [ el("h3",{text: T.events}), events(status,federation) ] );
  main.appendChild( fomCard );
  const foms = classDetails( federation.name+"/fom", T.fom, federation.fomModules||[] );
  fomCard.appendChild( foms );
  window.scrollTo( 0, scroll );
}

async function poll() {
  const live = document.getElementById( "live" );
  try {
    const response = await fetch( "/api/status", {cache:"no-store"} );
    if( !response.ok ) throw new Error( "HTTP "+response.status );
    const status = await response.json();
    state.status = status; state.failed = 0;
    record( status );
    live.className = "live"; document.getElementById( "livetext" ).textContent = T.live;
    render();
  } catch( e ) {
    state.failed++;
    if( state.failed >= 2 ) { live.className = "live down"; document.getElementById( "livetext" ).textContent = "▲ "+T.down; }
  }
}

/* ---- start ---- */
document.documentElement.lang = FR ? "fr" : "en";
document.getElementById( "h-feds" ).textContent = T.feds;
document.getElementById( "h-conn" ).textContent = T.conn;
document.getElementById( "livetext" ).textContent = T.live;
document.getElementById( "c-cancel" ).textContent = T.cancel;
document.getElementById( "c-cancel" ).onclick = () => document.getElementById( "confirm" ).close();
document.getElementById( "confirm" ).addEventListener( "close", render );
const themeButton = document.getElementById( "theme" );
function isDark() {
  const stamp = document.documentElement.getAttribute( "data-theme" );
  return stamp ? stamp === "dark" : window.matchMedia( "(prefers-color-scheme: dark)" ).matches;
}
function paintTheme() { themeButton.textContent = isDark() ? "☀ "+T.light : "☾ "+T.dark; }
try { const saved = localStorage.getItem( "portico-theme" ); if( saved ) document.documentElement.setAttribute( "data-theme", saved ); } catch( e ) {}
themeButton.onclick = () => {
  const next = isDark() ? "light" : "dark";
  document.documentElement.setAttribute( "data-theme", next );
  try { localStorage.setItem( "portico-theme", next ); } catch( e ) {}
  paintTheme();
};
paintTheme();
window.addEventListener( "hashchange", () => {
  const wanted = decodeURIComponent( location.hash.replace("#","") );
  if( state.status && wanted !== state.federation && state.status.federations.some( f => f.name === wanted ) ) { state.federation = wanted; state.federate = null; render(); }
});
poll();
setInterval( poll, 2000 );
</script>
</body>
</html>

""";

	/**
	 * The page. Callers go through this method rather than the constant so that the compiler
	 * does not copy the text into their class, which would leave them serving a stale page
	 * when only this file is rebuilt.
	 */
	static String html()
	{
		return HTML;
	}
}
