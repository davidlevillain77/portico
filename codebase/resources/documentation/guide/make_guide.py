#!/usr/bin/env python3
"""Generates the user guide shipped at the root of the distribution.

    python3 make_guide.py [output.pdf]

Needs reportlab and the DejaVu fonts. The default output is
resources/dist/common/Guide-de-demarrage.pdf, which the build copies
to the root of the sandbox.
"""
import os, sys
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import mm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle,
                                Preformatted, KeepTogether, PageBreak, Image)

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = sys.argv[1] if len(sys.argv) > 1 else \
      os.path.join(HERE, "..", "..", "dist", "common", "Guide-de-demarrage.pdf")

F = "/usr/share/fonts/truetype/dejavu/"
pdfmetrics.registerFont(TTFont("Sans", F + "DejaVuSans.ttf"))
pdfmetrics.registerFont(TTFont("Sans-Bold", F + "DejaVuSans-Bold.ttf"))
pdfmetrics.registerFont(TTFont("Mono", F + "DejaVuSansMono.ttf"))
pdfmetrics.registerFontFamily("Sans", normal="Sans", bold="Sans-Bold")

INK = colors.HexColor("#1f2933")
MUTED = colors.HexColor("#52606d")
ACCENT = colors.HexColor("#0062b1")
RULE = colors.HexColor("#d5dbe1")
CODEBG = colors.HexColor("#f3f5f7")
NOTEBG = colors.HexColor("#e9f2fa")

body = ParagraphStyle("body", fontName="Sans", fontSize=9.5, leading=14, textColor=INK,
                      spaceAfter=6, alignment=TA_LEFT)
small = ParagraphStyle("small", parent=body, fontSize=8.5, leading=12, spaceAfter=0)
h1 = ParagraphStyle("h1", fontName="Sans-Bold", fontSize=15, leading=19, textColor=ACCENT,
                    spaceBefore=14, spaceAfter=7)
h2 = ParagraphStyle("h2", fontName="Sans-Bold", fontSize=11, leading=15, textColor=INK,
                    spaceBefore=9, spaceAfter=4)
title = ParagraphStyle("title", fontName="Sans-Bold", fontSize=24, leading=29, textColor=INK)
subtitle = ParagraphStyle("subtitle", fontName="Sans", fontSize=11.5, leading=16, textColor=MUTED,
                          spaceAfter=10)
bullet = ParagraphStyle("bullet", parent=body, leftIndent=12, bulletIndent=2, spaceAfter=3)
codestyle = ParagraphStyle("code", fontName="Mono", fontSize=8.3, leading=11.5, textColor=INK)
cell = ParagraphStyle("cell", parent=body, fontSize=8.7, leading=12, spaceAfter=0)
cellb = ParagraphStyle("cellb", parent=cell, fontName="Sans-Bold")

WIDTH = A4[0] - 40 * mm
story = []

def P(text): story.append(Paragraph(text, body))
def H1(text): story.append(Paragraph(text, h1))
def H2(text): story.append(Paragraph(text, h2))
def B(*items):
    for i in items:
        story.append(Paragraph(i, bullet, bulletText="\u2022"))
    story.append(Spacer(1, 3))

def box(flowable, bg, pad=6):
    t = Table([[flowable]], colWidths=[WIDTH])
    t.setStyle(TableStyle([("BACKGROUND", (0, 0), (-1, -1), bg),
                           ("LEFTPADDING", (0, 0), (-1, -1), pad + 2),
                           ("RIGHTPADDING", (0, 0), (-1, -1), pad + 2),
                           ("TOPPADDING", (0, 0), (-1, -1), pad),
                           ("BOTTOMPADDING", (0, 0), (-1, -1), pad)]))
    return t

def CODE(text, label=None):
    parts = []
    if label:
        parts.append(Paragraph(label, ParagraphStyle("lbl", parent=small, textColor=MUTED,
                                                     spaceAfter=2)))
    parts.append(box(Preformatted(text.strip("\n"), codestyle), CODEBG))
    parts.append(Spacer(1, 7))
    story.append(KeepTogether(parts))

def NOTE(text):
    story.append(box(Paragraph(text, small), NOTEBG))
    story.append(Spacer(1, 8))

def TABLE(rows, widths, header=True):
    data = []
    for r, row in enumerate(rows):
        data.append([Paragraph(c, cellb if (header and r == 0) else cell) for c in row])
    t = Table(data, colWidths=[w * WIDTH for w in widths], repeatRows=1 if header else 0)
    st = [("VALIGN", (0, 0), (-1, -1), "TOP"),
          ("LINEBELOW", (0, 0), (-1, -1), 0.5, RULE),
          ("LEFTPADDING", (0, 0), (-1, -1), 4), ("RIGHTPADDING", (0, 0), (-1, -1), 6),
          ("TOPPADDING", (0, 0), (-1, -1), 4), ("BOTTOMPADDING", (0, 0), (-1, -1), 5)]
    if header:
        st.append(("LINEBELOW", (0, 0), (-1, 0), 1, INK))
    t.setStyle(TableStyle(st))
    story.append(t)
    story.append(Spacer(1, 9))

def M(s):  # inline monospace
    return '<font face="Mono" size="8.6">%s</font>' % s

# ------------------------------------------------------------------ title
story.append(Spacer(1, 6))
story.append(Image(os.path.join(HERE, "..", "..", "branding", "HLA_Hub_logo_couleur.png"),
                   width=62 * mm, height=62 * mm * 207 / 785, hAlign="LEFT"))
story.append(Spacer(1, 8))
story.append(Paragraph("Guide de démarrage : lancer le RTI et y connecter un fédéré", subtitle))
P("HLA Hub est une infrastructure d'exécution HLA (RTI) conforme à IEEE 1516-2010 "
  "(« HLA Evolved ») et HLA 1.3, bâtie sur le RTI open source Portico. Ce paquet contient le RTI central, les bibliothèques "
  "à lier à vos fédérés (Java et C++) et un environnement Java embarqué : "
  "aucune installation de Java n'est nécessaire.")
P("Le principe : <b>un seul RTI central</b> tourne sur une machine du réseau, et "
  "<b>chaque fédéré s'y connecte en TCP</b>. Ce guide couvre les deux étapes.")

H1("1. Contenu du paquet")
TABLE([
    ["Élément", "Rôle"],
    [M("bin/"), "Scripts de lancement du RTI (" + M("rtiexec.bat") + ", " + M("rtiexec.sh") +
                "). Sous Windows, " + M("bin\\vc14_3\\") + " contient aussi les DLL C++."],
    [M("lib/portico.jar"), "Le RTI et la bibliothèque Java des fédérés (le fichier garde le nom du projet d'origine)."],
    [M("lib/vc14_3/") + " ou " + M("lib/gcc11/"),
     "Bibliothèques C++ à lier : Visual Studio 2022 (Windows) ou GCC 11 (Linux), 64 bits."],
    [M("include/"), "En-têtes C++ " + M("ieee1516e") + " et " + M("hla13") + "."],
    [M("jre/"), "Java embarqué, utilisé par le RTI et par les fédérés C++."],
    [M("RTI.rid"), "Fichier de configuration (RTI et fédérés)."],
    [M("examples/"), "Fédérés d'exemple Java et C++, avec leurs scripts."],
    [M("logs/"), "Journaux, créés au premier lancement."],
], [0.30, 0.70])
NOTE("Un paquet est propre à un système : les bibliothèques C++ et le Java embarqué d'un paquet "
     "Windows ne fonctionnent pas sous Linux, et inversement. Décompressez le paquet dans un "
     "dossier dont le chemin ne contient ni espace ni accent, par exemple " +
     M("C:\\hla-hub") + " ou " + M("/opt/hla-hub") + ".")

H1("2. Lancer le RTI")
P("Ouvrez un terminal <b>à la racine du paquet</b> (là où se trouve " + M("RTI.rid") +
  ") et lancez :")
CODE("bin\\rtiexec.bat", "Windows")
CODE("bin/rtiexec.sh", "Linux")
P("Le RTI écoute alors sur toutes les interfaces réseau de la machine. "
  "Pour l'arrêter : Ctrl+C dans son terminal.")
TABLE([
    ["Port", "Usage", "Réglage"],
    ["52295 / TCP", "Connexion des fédérés.",
     M("RTI.rid") + ", section " + M("&lt;rti&gt;") + " : " +
     M('&lt;tcp-server address="0.0.0.0" port="52295"/&gt;')],
    ["52296 / TCP", "Console web de supervision.", "Option " + M("--http-port")],
], [0.17, 0.33, 0.50])
NOTE("Si des fédérés tournent sur d'autres machines, autorisez le port 52295 en entrée dans le "
     "pare-feu de la machine du RTI (et 52296 si vous voulez consulter la console à distance).")

H2("Options de ligne de commande")
TABLE([
    ["Option", "Effet"],
    [M("--http-port 9000"), "Port de la console web ; " + M("0") + " la désactive. Défaut : 52296."],
    [M("--http-address 127.0.0.1"), "Adresse d'écoute de la console web. Défaut : toutes."],
    [M("--http-actions local|all|off"),
     "Qui peut agir depuis la console (éjecter un fédéré, détruire une fédération vide) : "
     "la machine du RTI seulement (" + M("local") + ", défaut), tout le monde, ou personne."],
    [M("--rid chemin/RTI.rid"), "Utiliser un autre fichier de configuration."],
    [M("--log-level DEBUG"), "Niveau de journalisation (OFF, ERROR, WARN, INFO, DEBUG, TRACE)."],
    [M("--log-dir dossier"), "Dossier des journaux. Défaut : " + M("logs") + "."],
    [M("--help"), "Affiche l'aide."],
], [0.36, 0.64])

H2("Console web")
P("Ouvrez " + M("http://localhost:52296") + " dans un navigateur (ou " +
  M("http://&lt;machine-du-rti&gt;:52296") + " depuis un autre poste). La page liste les "
  "fédérations, leurs fédérés, leur temps logique et leur activité. Depuis la machine du RTI, "
  "elle permet aussi d'éjecter un fédéré bloqué ou de détruire une fédération vide.")

H1("3. Configurer un fédéré")
P("Un fédéré a besoin de trois choses : trouver le paquet HLA Hub, charger ses bibliothèques, "
  "et connaître l'adresse du RTI.")
NOTE("Le RTI et tous les fédérés doivent utiliser <b>la même version de ce paquet</b>. "
     "Si un fédéré tourne sur une autre machine que le RTI, copiez-y le même paquet.")

H2("3.1 Variable RTI_HOME")
P("Définissez la variable d'environnement " + M("RTI_HOME") + " sur la racine du paquet. "
  "Elle est <b>obligatoire pour un fédéré C++</b> : c'est par elle qu'il trouve " +
  M("lib/portico.jar") + " et le Java embarqué.")
CODE("set RTI_HOME=C:\\hla-hub", "Windows")
CODE("export RTI_HOME=/opt/hla-hub", "Linux")

H2("3.2 Fédéré C++ (API IEEE 1516e)")
TABLE([
    ["", "Windows (Visual Studio 2022, x64)", "Linux (GCC 11, x64)"],
    ["En-têtes", M("%RTI_HOME%\\include\\ieee1516e"), M("$RTI_HOME/include/ieee1516e")],
    ["Définition", M("RTI_USES_STD_FSTREAM"), M("RTI_USES_STD_FSTREAM")],
    ["Édition de liens",
     M("%RTI_HOME%\\lib\\vc14_3\\") + "<br/>" + M("librti1516e64.lib") + "<br/>" +
     M("libfedtime1516e64.lib"),
     M("-L$RTI_HOME/lib/gcc11") + "<br/>" + M("-lrti1516e64 -lfedtime1516e64") + "<br/>" +
     M("-L$RTI_HOME/jre/lib/server -ljvm -ljsig")],
    ["À l'exécution", "Dans " + M("PATH") + " :<br/>" + M("%RTI_HOME%\\bin\\vc14_3") + "<br/>" +
     M("%RTI_HOME%\\jre\\bin\\server"),
     "Dans " + M("LD_LIBRARY_PATH") + " :<br/>" + M("$RTI_HOME/lib/gcc11") + "<br/>" +
     M("$RTI_HOME/jre/lib/server")],
], [0.18, 0.41, 0.41])
P("Les bibliothèques suffixées " + M("d") + " (" + M("librti1516e64d") +
  ") sont les versions de débogage : liez-les à un exécutable compilé en Debug.")
CODE("set RTI_HOME=C:\\hla-hub\n"
     "set PATH=%RTI_HOME%\\bin\\vc14_3;%RTI_HOME%\\jre\\bin\\server;%PATH%\n"
     "MonFedere.exe", "Lancer un fédéré C++ sous Windows")
CODE("export RTI_HOME=/opt/hla-hub\n"
     "export LD_LIBRARY_PATH=$RTI_HOME/lib/gcc11:$RTI_HOME/jre/lib/server\n"
     "./mon-federe", "Lancer un fédéré C++ sous Linux")
P("Une application tierce bâtie sur l'API C++ standard (outil de simulation, passerelle...) se "
  "configure de la même façon : " + M("RTI_HOME") + " et les deux dossiers ci-dessus dans " +
  M("PATH") + " avant de la lancer.")

H2("3.3 Fédéré Java")
P("Ajoutez " + M("lib/portico.jar") + " au classpath, à la compilation comme à l'exécution. "
  "Java 21 ou plus récent est requis ; celui du dossier " + M("jre") + " convient.")
CODE('"%RTI_HOME%\\jre\\bin\\java" -cp "mon-federe.jar;%RTI_HOME%\\lib\\portico.jar" MonFedere',
     "Windows (sous Linux, le séparateur du classpath est « : »)")

H2("3.4 Indiquer l'adresse du RTI")
P("Par défaut, un fédéré cherche le RTI <b>sur sa propre machine</b>, port 52295. "
  "Si le RTI est ailleurs, deux possibilités :")
P("<b>a) Dans le code</b>, par le paramètre « local settings designator » de " +
  M("connect()") + " :")
CODE('// C++\n'
     'rtiamb->connect( fedamb, HLA_EVOKED, L"crcAddress=192.168.1.10:52295" );\n\n'
     '// Java\n'
     'rtiamb.connect( fedamb, CallbackModel.HLA_EVOKED, "crcAddress=192.168.1.10:52295" );')
P("Formes acceptées : " + M("crcAddress=hôte[:port]") + ", " + M("crcHost=hôte") + " et " +
  M("crcPort=port") + ", ou " + M("tcp://hôte[:port]") +
  ". Les réglages inconnus sont ignorés, avec un avertissement dans le journal.")
P("<b>b) Dans le fichier</b> " + M("RTI.rid") + " lu par le fédéré, section " +
  M("&lt;lrc&gt;") + " :")
CODE('<lrc>\n  <network>\n    <connection name="lrc" transport="tcp-client" enabled="true">\n'
     '      <tcp-client address="192.168.1.10" port="52295"/>')
P("Le fédéré utilise le premier fichier trouvé dans cet ordre : celui que désigne la variable "
  "d'environnement " + M("HLAHUB_RID_FILE") + " (ou, si elle n'est pas définie, " +
  M("RTI_RID_FILE") + ", nom que d'autres RTI emploient pour leur propre fichier), puis " +
  M("RTI.rid") +
  " dans son dossier de travail, puis " + M("%RTI_HOME%\\RTI.rid") +
  ". L'adresse donnée à " + M("connect()") + " l'emporte sur celle du fichier.")

H2("3.5 Modèle objet (FOM)")
P("Le fédéré qui crée la fédération fournit les modules FOM (fichiers XML 1516e) à " +
  M("createFederationExecution()") + ". Un fédéré qui rejoint peut en fournir d'autres à " +
  M("joinFederationExecution()") + " : ils sont fusionnés dans le modèle de la fédération, "
  "à condition de ne pas contredire ce qui y est déjà défini.")

H1("4. Vérifier l'installation avec l'exemple")
P("Le RTI étant lancé, ouvrez un second terminal :")
CODE("cd examples\\cpp\\ieee1516e\nwin64-vc14_3.bat compile\nwin64-vc14_3.bat execute Alpha",
     "Windows (C++). Le script suppose Visual Studio 2022 Build Tools à son emplacement par "
     "défaut ; adaptez la ligne VsDevCmd si besoin.")
CODE("cd examples/cpp/ieee1516e\n./linux64.sh compile\n./linux64.sh execute Alpha",
     "Linux (C++)")
CODE("cd examples\\java\\ieee1516e\nwindows.bat compile\nwindows.bat execute Alpha",
     "Java (sous Linux : ./linux.sh). La compilation demande un JDK et la variable JAVA_HOME.")
P("Le fédéré s'arrête sur une invite : appuyez sur Entrée pour le faire avancer. Il doit "
  "apparaître dans la console web, dans la fédération " + M("ExampleFederation") + ".")

H1("5. En cas de problème")
TABLE([
    ["Symptôme", "Cause probable et remède"],
    ["Le fédéré ne se connecte pas (" + M("ConnectionFailed") + ", délai dépassé).",
     "Le RTI n'est pas lancé, l'adresse est fausse ou le pare-feu bloque le port 52295. "
     "Vérifiez que la console web répond depuis la machine du fédéré."],
    [M("RTI_HOME not set") + " au démarrage d'un fédéré C++.",
     "Définissez " + M("RTI_HOME") + " dans l'environnement du processus (§3.1)."],
    ["DLL ou bibliothèque introuvable (" + M("librti1516e64") + ", " + M("jvm") + ").",
     "Les deux dossiers du §3.2 manquent dans " + M("PATH") + " / " + M("LD_LIBRARY_PATH") + "."],
    ["Le RTI ne démarre pas : port déjà utilisé.",
     "Un autre RTI tourne déjà. Arrêtez-le, ou changez les ports (§2)."],
    ["Le fédéré se connecte mais ne voit pas les autres.",
     "Il n'est pas sur le même RTI ou pas dans la même fédération : contrôlez dans la console "
     "web. Vérifiez aussi que toutes les machines utilisent la même version du paquet."],
    [M("NameNotFound") + " sur une classe ou une interaction.",
     "Le module FOM qui la définit n'a pas été fourni à la création ou au join (§3.5)."],
    ["Besoin de plus de détails.",
     "Journaux dans " + M("logs/") + " : côté RTI à la racine du paquet, côté fédéré dans son "
     "dossier de travail. Passez en " + M("DEBUG") + " avec " + M("--log-level DEBUG") +
     " (RTI) ou " + M("log.level=DEBUG") + " dans le paramètre de " + M("connect()") + "."],
], [0.36, 0.64])

H1("6. Licence")
P("HLA Hub est bâti sur Portico et distribué sous la même licence, la CDDL 1.0 (Common Development and Distribution License). "
  "Le texte complet est dans le fichier " + M("LICENSE.portico") + ", et " + M("SOURCE_CODE") +
  " indique où obtenir les sources.")

def footer(canvas, doc):
    canvas.saveState()
    canvas.setFont("Sans", 8)
    canvas.setFillColor(MUTED)
    canvas.drawString(20 * mm, 11 * mm, "HLA Hub \u2013 Guide de démarrage")
    canvas.drawRightString(A4[0] - 20 * mm, 11 * mm, "%d" % doc.page)
    canvas.restoreState()

doc = SimpleDocTemplate(OUT, pagesize=A4, leftMargin=20 * mm, rightMargin=20 * mm,
                        topMargin=18 * mm, bottomMargin=20 * mm,
                        title="HLA Hub - Guide de démarrage", author="iDSim")
doc.build(story, onFirstPage=footer, onLaterPages=footer)
print("wrote", os.path.normpath(OUT))
