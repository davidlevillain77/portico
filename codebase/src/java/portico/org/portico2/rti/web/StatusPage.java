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
<title>HLA Hub</title>
<style>
:root {
  color-scheme: light;
  --page: #f4f5f7; --surface: #ffffff; --surface-2: #f7f8fa; --ink: #191919; --muted: #666666;
  --line: #e7e7e7; --axis: #c2c2c2; --border: rgba(11,11,11,0.10);
  --series-1: #257de0; --series-2: #f47230;
  --accent: #0062b1; --accent-soft: #e3effa; --hub: #0062b1;
  --good: #0aac23; --good-ink: #006c10; --warning: #fbb315; --critical: #dc3c3d; --critical-ink: #b3261e;
  --chip: #eef0f3; --shadow: 0 1px 2px rgba(11,11,11,0.06), 0 4px 14px rgba(11,11,11,0.05);
  --sans: system-ui, -apple-system, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
  --mono: ui-monospace, SFMono-Regular, Menlo, Consolas, "Liberation Mono", monospace;
}
@media (prefers-color-scheme: dark) {
  :root:where(:not([data-theme="light"])) .logo-light { display: none !important; }
  :root:where(:not([data-theme="light"])) .logo-dark { display: block !important; }
  :root:where(:not([data-theme="light"])) {
    color-scheme: dark;
    --page: #0b0b0b; --surface: #191919; --surface-2: #202020; --ink: #efefef; --muted: #9c9c9c;
    --line: #303030; --axis: #474747; --border: rgba(255,255,255,0.10);
    --series-1: #338ced; --series-2: #e76624;
    --accent: #4cc2ff; --accent-soft: #10293a; --hub: #1f8fd0;
    --good-ink: #53c556; --critical-ink: #eb6263;
    --chip: #262626; --shadow: 0 1px 2px rgba(0,0,0,0.5);
  }
}
:root[data-theme="dark"] .logo-light { display: none !important; }
:root[data-theme="dark"] .logo-dark { display: block !important; }
:root[data-theme="dark"] {
  color-scheme: dark;
  --page: #0b0b0b; --surface: #191919; --surface-2: #202020; --ink: #efefef; --muted: #9c9c9c;
  --line: #303030; --axis: #474747; --border: rgba(255,255,255,0.10);
  --series-1: #338ced; --series-2: #e76624;
  --accent: #4cc2ff; --accent-soft: #10293a; --hub: #1f8fd0;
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
.logo-dark { display: none !important; }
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
  <div class="brand">%LOGO%</div>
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
		return HTML.replace( "%LOGO%", LOGO_LIGHT+LOGO_DARK );
	}

	/** The product logo for light backgrounds (resources/branding) */
	private static final String LOGO_LIGHT = """
<svg class="logo logo-light" height="30" role="img" aria-label="HLA Hub by iDSim" xmlns="http://www.w3.org/2000/svg" viewBox="-6 -6 387.34 102.17" ><defs><clipPath id="hl"><rect x="26.802" y="-13.635" width="73.165" height="95.445"/></clipPath></defs><g transform="translate(7.368,0.000) scale(1.21135)"><path fill="#213065" d="M13.68 0H.55v23.12L13.68 9.99V0zM0 42.898l13.13-13.13 1.09 1.088L1.087 43.987zM0 38.528l13.13-13.131 1.096 1.096-13.13 13.131zM0 34.158l13.13-13.131 1.096 1.096-13.13 13.13zM-.001 29.788L13.13 16.657l1.096 1.096-13.131 13.13zM-.001 25.418L13.13 12.287l1.096 1.096-13.131 13.13z"/><path fill="#d22b27" d="M.55 46.3v9.98h13.13V33.16L.55 46.3z"/></g><path clip-path="url(#hl)" fill="#333333" d="M65.7968023255814 68.175H47.284165526675785V40.382729138166894H25.880386456908344V68.175H7.367749658002736V0.0H25.880386456908344V25.274179206566345H47.284165526675785V0.0H65.7968023255814Z"/><path fill="#333333" d="M80.53230164158687 68.175V0.0H98.95167578659371V53.299606703146374H125.20511285909713V68.175Z M177.9451436388509 68.175 174.58768809849522 55.39801641586867H152.43780779753763L148.98708960328318 68.175H128.74909370725035L150.9922366621067 -0.27978796169631437H175.5669459644323L198.08987688098495 68.175ZM170.7639192886457 40.28946648426812 167.8261456908345 29.097948016415863Q167.35983242134063 27.279326265389876 166.47383720930233 23.898555061559506Q165.58784199726404 20.517783857729135 164.72516244870042 16.903856019151842Q163.8624829001368 13.289928180574549 163.39616963064296 10.958361833105329Q162.9764876880985 13.289928180574549 162.20707079343367 16.717330711354304Q161.43765389876881 20.14473324213406 160.6216056771546 23.502188782489736Q159.80555745554037 26.859644322845412 159.19935020519836 29.097948016415863L156.26157660738716 40.28946648426812Z"/><path fill="#333333" d="M264.3 68.175H254.715V41.707H227.686V68.175H218.061V9.544H227.686V33.526H254.715V9.544H264.3ZM317.516 23.781V68.175H310.097L308.814 62.2H308.293Q306.207 65.649 302.438 67.313Q298.668 68.977 294.337 68.977Q286.798 68.977 282.627 65.127Q278.456 61.277 278.456 52.775V23.781H287.92V51.011Q287.92 61.317 296.583 61.317Q302.999 61.317 305.526 57.347Q308.052 53.377 308.052 45.878V23.781ZM340.415 5.775V20.813Q340.415 23.46 340.275 25.947Q340.134 28.433 340.014 29.837H340.415Q342.22 26.949 345.448 24.964Q348.676 22.979 353.729 22.979Q361.63 22.979 366.442 28.774Q371.254 34.569 371.254 45.918Q371.254 57.227 366.382 63.102Q361.509 68.977 353.489 68.977Q348.396 68.977 345.308 67.132Q342.22 65.288 340.455 62.761H339.774L338.049 68.175H330.991V5.775ZM351.243 30.639Q345.228 30.639 342.861 34.228Q340.495 37.817 340.415 45.116V45.958Q340.415 53.377 342.761 57.307Q345.107 61.237 351.323 61.237Q356.256 61.237 358.903 57.267Q361.549 53.297 361.549 45.798Q361.549 30.639 351.243 30.639Z"/><path transform="translate(301.894,0)" fill="#8A8A86" d="M3.1699726402188784 77.93560191518468V80.88532831737346Q3.1699726402188784 81.39661422708618 3.1424418604651163 81.88823529411764Q3.1149110807113543 82.37985636114911 3.091313269493844 82.65516415868673H3.1699726402188784Q3.523939808481532 82.08881668946648 4.157147742818058 81.69945280437756Q4.790355677154583 81.31008891928865 5.7814637482900135 81.31008891928865Q7.331053351573187 81.31008891928865 8.274965800273598 82.44671682626539Q9.218878248974008 83.58334473324213 9.218878248974008 85.8094049247606Q9.218878248974008 87.28820109439124 8.78625170998632 88.29504103967167Q8.353625170998631 89.30188098495212 7.5709644322845415 89.8170998632011Q6.788303693570452 90.33231874145007 5.734268125854993 90.33231874145007Q4.743160054719562 90.33231874145007 4.133549931600546 89.96655266757865Q3.523939808481532 89.60078659370724 3.1778385772913817 89.11309849521203H3.0441176470588234L2.7058823529411766 90.175H1.3214774281805746V77.93560191518468ZM5.293775649794801 82.8124829001368Q4.5071819425444595 82.8124829001368 4.04702462380301 83.12712038303692Q3.5868673050615594 83.44175786593706 3.3823529411764706 84.0670998632011Q3.1778385772913817 84.69244186046511 3.1699726402188784 85.65208618331053V85.81727086183311Q3.1699726402188784 87.27246922024624 3.630129958960328 88.04333105335158Q4.090287277701778 88.81419288645691 5.309507523939809 88.81419288645691Q6.277017783857729 88.81419288645691 6.796169630642955 88.03153214774281Q7.3153214774281805 87.24887140902872 7.3153214774281805 85.78580711354309Q7.3153214774281805 84.30701094391245 6.800102599179207 83.55974692202463Q6.284883720930233 82.8124829001368 5.293775649794801 82.8124829001368Z M10.836935704514365 81.46740766073871H12.85061559507524L14.636183310533518 86.43867989056088Q14.754172366621068 86.77691518467851 14.85249658002736 87.10335157318741Q14.950820793433653 87.4297879616963 15.025547195622437 87.74442544459644Q15.100273597811219 88.05906292749658 15.14746922024624 88.37370041039671H15.19466484268126Q15.273324213406294 87.96467168262653 15.418844049247607 87.45731874145005Q15.56436388508892 86.94996580027359 15.745280437756499 86.43867989056088L17.460054719562244 81.46740766073871H19.45013679890561L15.713816689466485 91.37062243502052Q15.391313269493846 92.22014363885089 14.923290013679892 92.8218878248974Q14.455266757865939 93.4236320109439 13.818125854993163 93.73433652530778Q13.180984952120385 94.04504103967167 12.362927496580028 94.04504103967167Q11.969630642954858 94.04504103967167 11.678590971272232 94.00177838577291Q11.387551299589605 93.95851573187414 11.183036935704516 93.91132010943912V92.43252393980848Q11.348221614227088 92.471853625171 11.599931600547198 92.50331737346102Q11.851641586867306 92.53478112175102 12.119083447332422 92.53478112175102Q12.614637482900138 92.53478112175102 12.976470588235294 92.33813269493844Q13.338303693570452 92.14148426812585 13.590013679890562 91.78358413132695Q13.841723666210672 91.42568399452804 14.006908344733244 90.96945964432284L14.313679890560877 90.15140218878248Z M28.404787961696307 81.46740766073871V90.175H26.556292749658006V81.46740766073871ZM27.492339261285913 78.13225034199726Q27.917099863201095 78.13225034199726 28.22780437756498 78.36036251709986Q28.538508891928867 78.58847469220245 28.538508891928867 79.1469562243502Q28.538508891928867 79.69757181942543 28.22780437756498 79.92961696306429Q27.917099863201095 80.16166210670315 27.492339261285913 80.16166210670315Q27.05184678522572 80.16166210670315 26.749008207934338 79.92961696306429Q26.446169630642956 79.69757181942543 26.446169630642956 79.1469562243502Q26.446169630642956 78.58847469220245 26.749008207934338 78.36036251709986Q27.05184678522572 78.13225034199726 27.492339261285913 78.13225034199726Z M41.3733926128591 84.31487688098495Q41.3733926128591 86.2577633378933 40.64972640218879 87.5595759233926Q39.926060191518474 88.86138850889192 38.54952120383037 89.51819425444596Q37.17298221614227 90.175 35.230095759233926 90.175H32.03652530779754V78.675H35.57619699042408Q37.36176470588236 78.675 38.65964432284542 79.31607387140903Q39.95752393980848 79.95714774281805 40.665458276333794 81.21176470588235Q41.3733926128591 82.46638166894664 41.3733926128591 84.31487688098495ZM39.406908344733246 84.36993844049248Q39.406908344733246 82.95406976744187 38.962482900136806 82.04162106703146Q38.51805745554036 81.12917236662106 37.65673734610124 80.68474692202463Q36.79541723666211 80.24032147742818 35.53686730506156 80.24032147742818H33.92435020519836V88.59394664842681H35.26155950752394Q37.34603283173735 88.59394664842681 38.37647058823529 87.53204514363884Q39.406908344733246 86.47014363885089 39.406908344733246 84.36993844049248Z M51.28214774281806 87.04435704514364Q51.28214774281806 88.06692886456908 50.78266073871409 88.8063269493844Q50.28317373461012 89.54572503419972 49.35106019151847 89.9390218878249Q48.41894664842682 90.33231874145007 47.128932968536255 90.33231874145007Q46.499658002735984 90.33231874145007 45.92544459644323 90.26152530779754Q45.35123119015048 90.190731874145 44.84387824897401 90.0530779753762Q44.336525307797544 89.91542407660738 43.91963064295486 89.7187756497948V87.94107387140903Q44.61969904240766 88.24784541723666 45.48495212038304 88.49562243502052Q46.35020519835842 88.74339945280437 47.24692202462381 88.74339945280437Q47.978454172366625 88.74339945280437 48.46220930232558 88.55068399452804Q48.94596443228454 88.3579685362517 49.181942544459645 88.0000683994528Q49.41792065663475 87.6421682626539 49.41792065663475 87.1623461012312Q49.41792065663475 86.65106019151847 49.14261285909713 86.29709302325581Q48.86730506155951 85.94312585499316 48.312756497948016 85.64815321477428Q47.758207934336525 85.3531805745554 46.924418604651166 85.01494528043776Q46.35807113543092 84.78683310533515 45.842852257181946 84.49579343365252Q45.32763337893297 84.2047537619699 44.9264705882353 83.81145690834472Q44.52530779753762 83.41816005471956 44.29326265389877 82.87934336525308Q44.06121751025992 82.34052667578659 44.06121751025992 81.60899452804378Q44.06121751025992 80.63361833105336 44.529240766073876 79.94141586867305Q44.99726402188783 79.24921340629274 45.850718194254455 78.87951436388508Q46.70417236662107 78.50981532147742 47.84473324213407 78.50981532147742Q48.74931600547196 78.50981532147742 49.54770861833106 78.6985978112175Q50.346101231190154 78.88738030095759 51.11696306429549 79.23348153214774L50.51915184678523 80.7516073871409Q49.81121751025992 80.46056771545827 49.14654582763338 80.2875170998632Q48.48187414500684 80.11446648426812 47.78967168262654 80.11446648426812Q47.19186046511628 80.11446648426812 46.7749658002736 80.2953830369357Q46.35807113543092 80.47629958960329 46.14175786593707 80.80273597811217Q45.92544459644323 81.12917236662106 45.92544459644323 81.57753077975376Q45.92544459644323 82.08095075239397 46.17322161422709 82.42311901504787Q46.42099863201095 82.76528727770177 46.944083447332424 83.04846101231189Q47.4671682626539 83.33163474692202 48.293091655266764 83.67773597811217Q49.244870041039675 84.07103283173734 49.909541723666216 84.50365937072503Q50.574213406292756 84.93628590971272 50.92818057455541 85.53803009575924Q51.28214774281806 86.13977428180574 51.28214774281806 87.04435704514364Z M55.96005471956225 81.46740766073871V90.175H54.11155950752394V81.46740766073871ZM55.04760601915185 78.13225034199726Q55.47236662106704 78.13225034199726 55.78307113543092 78.36036251709986Q56.09377564979481 78.58847469220245 56.09377564979481 79.1469562243502Q56.09377564979481 79.69757181942543 55.78307113543092 79.92961696306429Q55.47236662106704 80.16166210670315 55.04760601915185 80.16166210670315Q54.607113543091664 80.16166210670315 54.30427496580028 79.92961696306429Q54.0014363885089 79.69757181942543 54.0014363885089 79.1469562243502Q54.0014363885089 78.58847469220245 54.30427496580028 78.36036251709986Q54.607113543091664 78.13225034199726 55.04760601915185 78.13225034199726Z M69.24329685362517 81.30222298221614Q70.7063611491108 81.30222298221614 71.44969220246239 82.05735294117648Q72.19302325581396 82.8124829001368 72.19302325581396 84.48006155950752V90.175H70.34452804377565V84.81043091655266Q70.34452804377565 83.81932284541723 69.95909712722298 83.31590287277702Q69.57366621067031 82.8124829001368 68.78707250341998 82.8124829001368Q67.68584131326949 82.8124829001368 67.20208618331054 83.51648426812585Q66.71833105335158 84.22048563611492 66.71833105335158 85.55769493844049V90.175H64.86983584131328V84.81043091655266Q64.86983584131328 84.14969220246238 64.70071819425445 83.70526675786593Q64.53160054719562 83.2608413132695 64.18549931600548 83.03666210670315Q63.83939808481532 82.8124829001368 63.31238030095759 82.8124829001368Q62.549384404924766 82.8124829001368 62.097093023255816 83.15858413132695Q61.64480164158687 83.5046853625171 61.44815321477428 84.17722298221614Q61.2515047879617 84.84976060191518 61.2515047879617 85.8251367989056V90.175H59.40300957592339V81.46740766073871H60.84247606019152L61.10205198358413 82.63943228454173H61.20430916552668Q61.47175102599179 82.18320793433652 61.868980848153214 81.88823529411764Q62.26621067031464 81.59326265389876 62.75389876880985 81.44774281805745Q63.24158686730506 81.30222298221614 63.76860465116279 81.30222298221614Q64.74398084815321 81.30222298221614 65.41258549931601 81.64439124487004Q66.0811901504788 81.98655950752394 66.41155950752395 82.68662790697674H66.553146374829Q66.96217510259918 81.97869357045144 67.69370725034199 81.64045827633379Q68.42523939808481 81.30222298221614 69.24329685362517 81.30222298221614Z"/></svg>
""";

	/** The product logo for dark backgrounds (resources/branding) */
	private static final String LOGO_DARK = """
<svg class="logo logo-dark" height="30" role="img" aria-label="HLA Hub by iDSim" xmlns="http://www.w3.org/2000/svg" viewBox="-6 -6 387.34 102.17" ><defs><clipPath id="hd"><rect x="26.802" y="-13.635" width="73.165" height="95.445"/></clipPath></defs><g transform="translate(7.368,0.000) scale(1.21135)"><path fill="#4C6BC9" d="M13.68 0H.55v23.12L13.68 9.99V0z"/><path fill="#FFFFFF" d="M0 42.898l13.13-13.13 1.09 1.088L1.087 43.987zM0 38.528l13.13-13.131 1.096 1.096-13.13 13.131zM0 34.158l13.13-13.131 1.096 1.096-13.13 13.13zM-.001 29.788L13.13 16.657l1.096 1.096-13.131 13.13zM-.001 25.418L13.13 12.287l1.096 1.096-13.131 13.13z"/><path fill="#d22b27" d="M.55 46.3v9.98h13.13V33.16L.55 46.3z"/></g><path clip-path="url(#hd)" fill="#FFFFFF" d="M65.7968023255814 68.175H47.284165526675785V40.382729138166894H25.880386456908344V68.175H7.367749658002736V0.0H25.880386456908344V25.274179206566345H47.284165526675785V0.0H65.7968023255814Z"/><path fill="#FFFFFF" d="M80.53230164158687 68.175V0.0H98.95167578659371V53.299606703146374H125.20511285909713V68.175Z M177.9451436388509 68.175 174.58768809849522 55.39801641586867H152.43780779753763L148.98708960328318 68.175H128.74909370725035L150.9922366621067 -0.27978796169631437H175.5669459644323L198.08987688098495 68.175ZM170.7639192886457 40.28946648426812 167.8261456908345 29.097948016415863Q167.35983242134063 27.279326265389876 166.47383720930233 23.898555061559506Q165.58784199726404 20.517783857729135 164.72516244870042 16.903856019151842Q163.8624829001368 13.289928180574549 163.39616963064296 10.958361833105329Q162.9764876880985 13.289928180574549 162.20707079343367 16.717330711354304Q161.43765389876881 20.14473324213406 160.6216056771546 23.502188782489736Q159.80555745554037 26.859644322845412 159.19935020519836 29.097948016415863L156.26157660738716 40.28946648426812Z"/><path fill="#FFFFFF" d="M264.3 68.175H254.715V41.707H227.686V68.175H218.061V9.544H227.686V33.526H254.715V9.544H264.3ZM317.516 23.781V68.175H310.097L308.814 62.2H308.293Q306.207 65.649 302.438 67.313Q298.668 68.977 294.337 68.977Q286.798 68.977 282.627 65.127Q278.456 61.277 278.456 52.775V23.781H287.92V51.011Q287.92 61.317 296.583 61.317Q302.999 61.317 305.526 57.347Q308.052 53.377 308.052 45.878V23.781ZM340.415 5.775V20.813Q340.415 23.46 340.275 25.947Q340.134 28.433 340.014 29.837H340.415Q342.22 26.949 345.448 24.964Q348.676 22.979 353.729 22.979Q361.63 22.979 366.442 28.774Q371.254 34.569 371.254 45.918Q371.254 57.227 366.382 63.102Q361.509 68.977 353.489 68.977Q348.396 68.977 345.308 67.132Q342.22 65.288 340.455 62.761H339.774L338.049 68.175H330.991V5.775ZM351.243 30.639Q345.228 30.639 342.861 34.228Q340.495 37.817 340.415 45.116V45.958Q340.415 53.377 342.761 57.307Q345.107 61.237 351.323 61.237Q356.256 61.237 358.903 57.267Q361.549 53.297 361.549 45.798Q361.549 30.639 351.243 30.639Z"/><path transform="translate(301.894,0)" fill="#B4B2A9" d="M3.1699726402188784 77.93560191518468V80.88532831737346Q3.1699726402188784 81.39661422708618 3.1424418604651163 81.88823529411764Q3.1149110807113543 82.37985636114911 3.091313269493844 82.65516415868673H3.1699726402188784Q3.523939808481532 82.08881668946648 4.157147742818058 81.69945280437756Q4.790355677154583 81.31008891928865 5.7814637482900135 81.31008891928865Q7.331053351573187 81.31008891928865 8.274965800273598 82.44671682626539Q9.218878248974008 83.58334473324213 9.218878248974008 85.8094049247606Q9.218878248974008 87.28820109439124 8.78625170998632 88.29504103967167Q8.353625170998631 89.30188098495212 7.5709644322845415 89.8170998632011Q6.788303693570452 90.33231874145007 5.734268125854993 90.33231874145007Q4.743160054719562 90.33231874145007 4.133549931600546 89.96655266757865Q3.523939808481532 89.60078659370724 3.1778385772913817 89.11309849521203H3.0441176470588234L2.7058823529411766 90.175H1.3214774281805746V77.93560191518468ZM5.293775649794801 82.8124829001368Q4.5071819425444595 82.8124829001368 4.04702462380301 83.12712038303692Q3.5868673050615594 83.44175786593706 3.3823529411764706 84.0670998632011Q3.1778385772913817 84.69244186046511 3.1699726402188784 85.65208618331053V85.81727086183311Q3.1699726402188784 87.27246922024624 3.630129958960328 88.04333105335158Q4.090287277701778 88.81419288645691 5.309507523939809 88.81419288645691Q6.277017783857729 88.81419288645691 6.796169630642955 88.03153214774281Q7.3153214774281805 87.24887140902872 7.3153214774281805 85.78580711354309Q7.3153214774281805 84.30701094391245 6.800102599179207 83.55974692202463Q6.284883720930233 82.8124829001368 5.293775649794801 82.8124829001368Z M10.836935704514365 81.46740766073871H12.85061559507524L14.636183310533518 86.43867989056088Q14.754172366621068 86.77691518467851 14.85249658002736 87.10335157318741Q14.950820793433653 87.4297879616963 15.025547195622437 87.74442544459644Q15.100273597811219 88.05906292749658 15.14746922024624 88.37370041039671H15.19466484268126Q15.273324213406294 87.96467168262653 15.418844049247607 87.45731874145005Q15.56436388508892 86.94996580027359 15.745280437756499 86.43867989056088L17.460054719562244 81.46740766073871H19.45013679890561L15.713816689466485 91.37062243502052Q15.391313269493846 92.22014363885089 14.923290013679892 92.8218878248974Q14.455266757865939 93.4236320109439 13.818125854993163 93.73433652530778Q13.180984952120385 94.04504103967167 12.362927496580028 94.04504103967167Q11.969630642954858 94.04504103967167 11.678590971272232 94.00177838577291Q11.387551299589605 93.95851573187414 11.183036935704516 93.91132010943912V92.43252393980848Q11.348221614227088 92.471853625171 11.599931600547198 92.50331737346102Q11.851641586867306 92.53478112175102 12.119083447332422 92.53478112175102Q12.614637482900138 92.53478112175102 12.976470588235294 92.33813269493844Q13.338303693570452 92.14148426812585 13.590013679890562 91.78358413132695Q13.841723666210672 91.42568399452804 14.006908344733244 90.96945964432284L14.313679890560877 90.15140218878248Z M28.404787961696307 81.46740766073871V90.175H26.556292749658006V81.46740766073871ZM27.492339261285913 78.13225034199726Q27.917099863201095 78.13225034199726 28.22780437756498 78.36036251709986Q28.538508891928867 78.58847469220245 28.538508891928867 79.1469562243502Q28.538508891928867 79.69757181942543 28.22780437756498 79.92961696306429Q27.917099863201095 80.16166210670315 27.492339261285913 80.16166210670315Q27.05184678522572 80.16166210670315 26.749008207934338 79.92961696306429Q26.446169630642956 79.69757181942543 26.446169630642956 79.1469562243502Q26.446169630642956 78.58847469220245 26.749008207934338 78.36036251709986Q27.05184678522572 78.13225034199726 27.492339261285913 78.13225034199726Z M41.3733926128591 84.31487688098495Q41.3733926128591 86.2577633378933 40.64972640218879 87.5595759233926Q39.926060191518474 88.86138850889192 38.54952120383037 89.51819425444596Q37.17298221614227 90.175 35.230095759233926 90.175H32.03652530779754V78.675H35.57619699042408Q37.36176470588236 78.675 38.65964432284542 79.31607387140903Q39.95752393980848 79.95714774281805 40.665458276333794 81.21176470588235Q41.3733926128591 82.46638166894664 41.3733926128591 84.31487688098495ZM39.406908344733246 84.36993844049248Q39.406908344733246 82.95406976744187 38.962482900136806 82.04162106703146Q38.51805745554036 81.12917236662106 37.65673734610124 80.68474692202463Q36.79541723666211 80.24032147742818 35.53686730506156 80.24032147742818H33.92435020519836V88.59394664842681H35.26155950752394Q37.34603283173735 88.59394664842681 38.37647058823529 87.53204514363884Q39.406908344733246 86.47014363885089 39.406908344733246 84.36993844049248Z M51.28214774281806 87.04435704514364Q51.28214774281806 88.06692886456908 50.78266073871409 88.8063269493844Q50.28317373461012 89.54572503419972 49.35106019151847 89.9390218878249Q48.41894664842682 90.33231874145007 47.128932968536255 90.33231874145007Q46.499658002735984 90.33231874145007 45.92544459644323 90.26152530779754Q45.35123119015048 90.190731874145 44.84387824897401 90.0530779753762Q44.336525307797544 89.91542407660738 43.91963064295486 89.7187756497948V87.94107387140903Q44.61969904240766 88.24784541723666 45.48495212038304 88.49562243502052Q46.35020519835842 88.74339945280437 47.24692202462381 88.74339945280437Q47.978454172366625 88.74339945280437 48.46220930232558 88.55068399452804Q48.94596443228454 88.3579685362517 49.181942544459645 88.0000683994528Q49.41792065663475 87.6421682626539 49.41792065663475 87.1623461012312Q49.41792065663475 86.65106019151847 49.14261285909713 86.29709302325581Q48.86730506155951 85.94312585499316 48.312756497948016 85.64815321477428Q47.758207934336525 85.3531805745554 46.924418604651166 85.01494528043776Q46.35807113543092 84.78683310533515 45.842852257181946 84.49579343365252Q45.32763337893297 84.2047537619699 44.9264705882353 83.81145690834472Q44.52530779753762 83.41816005471956 44.29326265389877 82.87934336525308Q44.06121751025992 82.34052667578659 44.06121751025992 81.60899452804378Q44.06121751025992 80.63361833105336 44.529240766073876 79.94141586867305Q44.99726402188783 79.24921340629274 45.850718194254455 78.87951436388508Q46.70417236662107 78.50981532147742 47.84473324213407 78.50981532147742Q48.74931600547196 78.50981532147742 49.54770861833106 78.6985978112175Q50.346101231190154 78.88738030095759 51.11696306429549 79.23348153214774L50.51915184678523 80.7516073871409Q49.81121751025992 80.46056771545827 49.14654582763338 80.2875170998632Q48.48187414500684 80.11446648426812 47.78967168262654 80.11446648426812Q47.19186046511628 80.11446648426812 46.7749658002736 80.2953830369357Q46.35807113543092 80.47629958960329 46.14175786593707 80.80273597811217Q45.92544459644323 81.12917236662106 45.92544459644323 81.57753077975376Q45.92544459644323 82.08095075239397 46.17322161422709 82.42311901504787Q46.42099863201095 82.76528727770177 46.944083447332424 83.04846101231189Q47.4671682626539 83.33163474692202 48.293091655266764 83.67773597811217Q49.244870041039675 84.07103283173734 49.909541723666216 84.50365937072503Q50.574213406292756 84.93628590971272 50.92818057455541 85.53803009575924Q51.28214774281806 86.13977428180574 51.28214774281806 87.04435704514364Z M55.96005471956225 81.46740766073871V90.175H54.11155950752394V81.46740766073871ZM55.04760601915185 78.13225034199726Q55.47236662106704 78.13225034199726 55.78307113543092 78.36036251709986Q56.09377564979481 78.58847469220245 56.09377564979481 79.1469562243502Q56.09377564979481 79.69757181942543 55.78307113543092 79.92961696306429Q55.47236662106704 80.16166210670315 55.04760601915185 80.16166210670315Q54.607113543091664 80.16166210670315 54.30427496580028 79.92961696306429Q54.0014363885089 79.69757181942543 54.0014363885089 79.1469562243502Q54.0014363885089 78.58847469220245 54.30427496580028 78.36036251709986Q54.607113543091664 78.13225034199726 55.04760601915185 78.13225034199726Z M69.24329685362517 81.30222298221614Q70.7063611491108 81.30222298221614 71.44969220246239 82.05735294117648Q72.19302325581396 82.8124829001368 72.19302325581396 84.48006155950752V90.175H70.34452804377565V84.81043091655266Q70.34452804377565 83.81932284541723 69.95909712722298 83.31590287277702Q69.57366621067031 82.8124829001368 68.78707250341998 82.8124829001368Q67.68584131326949 82.8124829001368 67.20208618331054 83.51648426812585Q66.71833105335158 84.22048563611492 66.71833105335158 85.55769493844049V90.175H64.86983584131328V84.81043091655266Q64.86983584131328 84.14969220246238 64.70071819425445 83.70526675786593Q64.53160054719562 83.2608413132695 64.18549931600548 83.03666210670315Q63.83939808481532 82.8124829001368 63.31238030095759 82.8124829001368Q62.549384404924766 82.8124829001368 62.097093023255816 83.15858413132695Q61.64480164158687 83.5046853625171 61.44815321477428 84.17722298221614Q61.2515047879617 84.84976060191518 61.2515047879617 85.8251367989056V90.175H59.40300957592339V81.46740766073871H60.84247606019152L61.10205198358413 82.63943228454173H61.20430916552668Q61.47175102599179 82.18320793433652 61.868980848153214 81.88823529411764Q62.26621067031464 81.59326265389876 62.75389876880985 81.44774281805745Q63.24158686730506 81.30222298221614 63.76860465116279 81.30222298221614Q64.74398084815321 81.30222298221614 65.41258549931601 81.64439124487004Q66.0811901504788 81.98655950752394 66.41155950752395 82.68662790697674H66.553146374829Q66.96217510259918 81.97869357045144 67.69370725034199 81.64045827633379Q68.42523939808481 81.30222298221614 69.24329685362517 81.30222298221614Z"/></svg>
""";
}
