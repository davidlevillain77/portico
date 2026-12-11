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
<title>Portico RTI status</title>
<style>
:root {
  /* layout: one column, summary strip first, then one panel per federation, history last */
  --bg: #f3f5f7; --panel: #ffffff; --ink: #18222d; --muted: #5d6b79; --line: #d9dfe5;
  --accent: #0b6e8f; --good: #1d7a46; --warn: #9a6300; --bad: #b3261e;
  --good-bg: #e2f3e9; --warn-bg: #fbefd5; --bad-bg: #fbe4e2; --chip: #e9eef2;
  --sans: system-ui, -apple-system, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
  --mono: ui-monospace, "Cascadia Mono", Consolas, "DejaVu Sans Mono", monospace;
}
@media (prefers-color-scheme: dark) {
  :root {
    color-scheme: dark;
    --bg: #11171d; --panel: #19222b; --ink: #e4eaf0; --muted: #94a3b1; --line: #2c3944;
    --accent: #5cc0e0; --good: #6fd39a; --warn: #f0c060; --bad: #ff8a80;
    --good-bg: #173524; --warn-bg: #3a2e10; --bad-bg: #42201d; --chip: #24313c;
  }
}
* { box-sizing: border-box; }
html, body { margin: 0; }
body { background: var(--bg); color: var(--ink); font: 14px/1.45 var(--sans); }
main { max-width: 1200px; margin: 0 auto; padding: 20px 16px 40px; display: flex; flex-direction: column; gap: 16px; }
header { display: flex; flex-wrap: wrap; align-items: baseline; gap: 8px 16px; }
h1 { font-size: 20px; margin: 0; font-weight: 650; letter-spacing: -0.01em; }
h2 { font-size: 16px; margin: 0; font-weight: 650; }
h3 { font-size: 12px; margin: 0 0 6px; font-weight: 600; color: var(--muted); text-transform: uppercase; letter-spacing: 0.05em; }
.muted { color: var(--muted); }
.mono, td.num { font-family: var(--mono); font-variant-numeric: tabular-nums; }
.grow { flex: 1; }
.live { display: inline-flex; align-items: center; gap: 6px; }
.dot { width: 9px; height: 9px; border-radius: 50%; background: var(--good); }
.offline .dot { background: var(--bad); }
.summary { display: flex; flex-wrap: wrap; gap: 8px 24px; }
.summary b { font-size: 18px; font-variant-numeric: tabular-nums; }
.panel { background: var(--panel); border: 1px solid var(--line); border-radius: 8px; padding: 14px 16px; display: flex; flex-direction: column; gap: 14px; }
.panel-head { display: flex; flex-wrap: wrap; align-items: baseline; gap: 6px 14px; }
.scroll { overflow-x: auto; }
table { border-collapse: collapse; width: 100%; }
th, td { text-align: left; padding: 6px 10px 6px 0; border-bottom: 1px solid var(--line); vertical-align: top; white-space: nowrap; }
th { font-size: 12px; font-weight: 600; color: var(--muted); }
td.num, th.num { text-align: right; }
td.wrap { white-space: normal; min-width: 220px; }
tr:last-child td { border-bottom: 0; }
.chip { display: inline-block; padding: 1px 8px; border-radius: 10px; background: var(--chip); font-size: 12px; margin: 0 4px 2px 0; }
.chip.on { background: var(--good-bg); color: var(--good); }
.chip.pending, .chip.waiting { background: var(--warn-bg); color: var(--warn); }
.chip.lost { background: var(--bad-bg); color: var(--bad); }
details summary { cursor: pointer; color: var(--accent); }
details summary:focus-visible { outline: 2px solid var(--accent); outline-offset: 2px; }
details ul { margin: 4px 0 6px; padding-left: 18px; white-space: normal; }
details li { font-family: var(--mono); font-size: 12px; overflow-wrap: anywhere; }
.cols { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 14px 24px; }
.empty { color: var(--muted); padding: 4px 0; }
.banner { background: var(--bad-bg); color: var(--bad); border-radius: 8px; padding: 10px 14px; }
</style>
</head>
<body>
<main>
  <header>
    <h1>Portico RTI</h1>
    <span class="muted" id="version"></span>
    <span class="grow"></span>
    <span class="live" id="live"><span class="dot"></span><span id="liveText">Connecting</span></span>
  </header>
  <div class="banner" id="banner" hidden>The RTI is not answering. The information below is the last that was received.</div>
  <section class="summary" id="summary"></section>
  <div id="federations"></div>
  <section class="panel">
    <h2>Recent events</h2>
    <div class="scroll" id="events"></div>
  </section>
</main>
<script>
(function () {
  'use strict';
  var open = {};   // which details blocks the viewer has opened, so a refresh keeps them open

  function el(tag, cls, text) {
    var node = document.createElement(tag);
    if (cls) node.className = cls;
    if (text !== undefined && text !== null) node.textContent = String(text);
    return node;
  }
  function add(parent) {
    for (var i = 1; i < arguments.length; i++) if (arguments[i]) parent.appendChild(arguments[i]);
    return parent;
  }
  function num(value) {
    if (value === null || value === undefined) return '-';
    return Number(value).toLocaleString('en-US', { maximumFractionDigits: 6 });
  }
  function clock(ms) {
    var d = new Date(ms);
    function two(n) { return (n < 10 ? '0' : '') + n; }
    return two(d.getHours()) + ':' + two(d.getMinutes()) + ':' + two(d.getSeconds());
  }
  function duration(ms) {
    var s = Math.max(0, Math.floor(ms / 1000));
    var h = Math.floor(s / 3600), m = Math.floor((s % 3600) / 60);
    if (h > 0) return h + ' h ' + m + ' min';
    if (m > 0) return m + ' min ' + (s % 60) + ' s';
    return s + ' s';
  }
  function triChip(label, state) {
    if (state === 'ON') return el('span', 'chip on', label);
    if (state === 'PENDING') return el('span', 'chip pending', label + ' pending');
    return null;
  }
  function classList(key, title, names) {
    if (!names || names.length === 0) return null;
    var details = el('details');
    details.open = !!open[key];
    details.addEventListener('toggle', function () { open[key] = details.open; });
    add(details, el('summary', null, title + ' (' + names.length + ')'));
    var list = el('ul');
    names.forEach(function (name) { add(list, el('li', null, name)); });
    return add(details, list);
  }
  function table(headers) {
    var t = el('table'), head = el('tr');
    headers.forEach(function (h) { add(head, el('th', h.num ? 'num' : null, h.text)); });
    add(t, add(el('thead'), head));
    var body = el('tbody');
    add(t, body);
    return { table: t, body: body };
  }

  function federatesTable(federation) {
    var t = table([{text:'Federate'}, {text:'Type'}, {text:'Connected from'}, {text:'Time management'},
                   {text:'Logical time', num:true}, {text:'Lookahead', num:true},
                   {text:'Objects owned', num:true}, {text:'Updates sent', num:true},
                   {text:'Interactions sent', num:true}, {text:'Publishes and subscribes'}]);
    federation.federates.forEach(function (f) {
      var row = el('tr');
      add(row, add(el('td'), el('strong', null, f.name), el('span', 'muted', '  #' + f.handle)));
      add(row, el('td', null, f.type || '-'));
      add(row, el('td', 'mono', f.address || '-'));
      var tm = el('td');
      add(tm, triChip('Regulating', f.regulating), triChip('Constrained', f.constrained));
      if (f.asynchronousDelivery) add(tm, el('span', 'chip', 'Async delivery'));
      if (f.advancing) add(tm, el('span', 'chip waiting', 'Advancing to ' + num(f.requestedTime)));
      if (!tm.firstChild) add(tm, el('span', 'muted', 'Off'));
      add(row, tm);
      add(row, el('td', 'num', num(f.time)), el('td', 'num', num(f.lookahead)));
      add(row, el('td', 'num', num(f.objectsOwned)), el('td', 'num', num(f.updatesSent)),
               el('td', 'num', num(f.interactionsSent)));
      var decl = el('td', 'wrap');
      var key = federation.name + '/' + f.handle + '/';
      add(decl, classList(key + 'po', 'Publishes objects', f.publishedObjectClasses),
                classList(key + 'so', 'Subscribes to objects', f.subscribedObjectClasses),
                classList(key + 'pi', 'Publishes interactions', f.publishedInteractionClasses),
                classList(key + 'si', 'Subscribes to interactions', f.subscribedInteractionClasses));
      if (!decl.firstChild) add(decl, el('span', 'muted', 'Nothing declared'));
      add(row, decl);
      add(t.body, row);
    });
    return add(el('div', 'scroll'), t.table);
  }

  function syncPoints(federation) {
    var box = add(el('div'), el('h3', null, 'Synchronization points'));
    if (federation.syncPoints.length === 0) return add(box, el('div', 'empty', 'None registered'));
    var t = table([{text:'Label'}, {text:'State'}, {text:'Waiting for'}]);
    federation.syncPoints.forEach(function (p) {
      var row = el('tr');
      add(row, el('td', 'mono', p.label));
      add(row, add(el('td'), p.synchronized ? el('span', 'chip on', 'Synchronized')
                                            : el('span', 'chip waiting', 'Announced')));
      var waiting = el('td', 'wrap');
      p.waiting.forEach(function (name) { add(waiting, el('span', 'chip', name)); });
      if (!waiting.firstChild) add(waiting, el('span', 'muted', '-'));
      add(row, waiting);
      add(t.body, row);
    });
    return add(box, add(el('div', 'scroll'), t.table));
  }

  function objects(federation) {
    var box = add(el('div'), el('h3', null, 'Object instances'));
    if (federation.objectsByClass.length === 0) return add(box, el('div', 'empty', 'None registered'));
    var t = table([{text:'Class'}, {text:'Instances', num:true}]);
    federation.objectsByClass.forEach(function (c) {
      add(t.body, add(el('tr'), el('td', 'mono', c.name), el('td', 'num', num(c.count))));
    });
    return add(box, add(el('div', 'scroll'), t.table));
  }

  function render(status) {
    document.getElementById('version').textContent = 'version ' + status.rtiVersion;

    var federates = 0, objectCount = 0;
    status.federations.forEach(function (f) { federates += f.federates.length; objectCount += f.objectCount; });
    var summary = document.getElementById('summary');
    summary.replaceChildren();
    [[status.federations.length, 'federations'], [federates, 'federates connected'],
     [objectCount, 'object instances']].forEach(function (item) {
      add(summary, add(el('span'), el('b', null, num(item[0])), el('span', 'muted', ' ' + item[1])));
    });
    add(summary, el('span', 'muted', 'Up for ' + duration(status.now - status.startedAt)));
    add(summary, el('span', 'muted', 'Listening on ' + (status.connections.join(', ') || 'nothing')));

    var holder = document.getElementById('federations');
    holder.replaceChildren();
    holder.style.display = 'flex'; holder.style.flexDirection = 'column'; holder.style.gap = '16px';
    if (status.federations.length === 0) {
      add(holder, add(el('section', 'panel'), el('div', 'empty',
          'No federation exists yet. One appears here as soon as a federate creates it.')));
    }
    status.federations.forEach(function (federation) {
      var panel = el('section', 'panel');
      var head = el('div', 'panel-head');
      add(head, el('h2', null, federation.name));
      add(head, el('span', 'muted', federation.hlaVersion));
      add(head, el('span', 'muted', federation.federates.length + ' federates'));
      add(head, el('span', 'muted', 'Federation LBTS ' + (federation.lbts === null ? 'unbounded' : num(federation.lbts))));
      add(panel, head);
      if (federation.federates.length === 0) add(panel, el('div', 'empty', 'No federate is joined.'));
      else add(panel, federatesTable(federation));
      add(panel, add(el('div', 'cols'), syncPoints(federation), objects(federation)));
      add(panel, classList(federation.name + '/fom', 'FOM modules', federation.fomModules));
      add(holder, panel);
    });

    var events = document.getElementById('events');
    events.replaceChildren();
    if (status.events.length === 0) {
      add(events, el('div', 'empty', 'Nothing has happened since the RTI started.'));
    } else {
      var t = table([{text:'Time'}, {text:'Event'}, {text:'Federation'}, {text:'Detail'}]);
      status.events.forEach(function (e) {
        var cls = e.kind === 'Federate lost' ? 'chip lost' : (e.kind === 'Federate joined' ? 'chip on' : 'chip');
        add(t.body, add(el('tr'), el('td', 'mono', clock(e.time)), add(el('td'), el('span', cls, e.kind)),
                        el('td', null, e.federation || '-'), el('td', 'wrap', e.message)));
      });
      add(events, t.table);
    }
  }

  function setLive(ok) {
    document.getElementById('live').className = ok ? 'live' : 'live offline';
    document.getElementById('liveText').textContent = ok ? 'Live, refreshed every 2 seconds' : 'No answer from the RTI';
    document.getElementById('banner').hidden = ok;
  }

  function refresh() {
    fetch('api/status', { cache: 'no-store' })
      .then(function (response) { if (!response.ok) throw new Error('HTTP ' + response.status); return response.json(); })
      .then(function (status) { render(status); setLive(true); })
      .catch(function () { setLive(false); })
      .then(function () { setTimeout(refresh, 2000); });
  }
  refresh();
})();
</script>
</body>
</html>
""";
}
