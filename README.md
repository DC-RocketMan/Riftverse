# Riftverse

> **Was als Nächstes kommt:** [Fahrplan](docs/fahrplan.md), alle geplanten Meilensteine und neuen Welten auf einen Blick.

Ein Minecraft-Modpack im Stil von Feed The Beast, inspiriert von Rick and Mortys Portalreisen.
Dieses Repo enthält den Riftverse-Mod für **NeoForge 1.21.1**. Die Anleitung für alles Weitere steht im
Design-Dokument („Riftverse – Design-Dokument“), gebaut wird Meilenstein für Meilenstein.

## Große Landschaften – Steppe und Wüste neu geformt

Die Berge am Horizont sind nicht mehr gemalt. Sie stehen dort, und man kann hingehen.

| Teil | Neu |
|---|---|
| **Größe** | Steppe und Wüste messen 12.288 × 12.288 Blöcke, neunmal so viel Fläche wie die anderen Universen |
| **Steppe** | acht Unterbiome. Etwa 60 % sind Grasland, 18 % Hochland und 22 % Gebirge, das rund um die Welt steht. Tiefland: Jurtenebene, Goldene Ebene, Grasmeer, Goldhügel. Hochland: Kiestal, Felsgrasland, Bergwiesen, Steppengebirge mit Gipfeln bis etwa Y 410. Jede Steppe hat alle acht |
| **Doppelsonnen-Wüste** | Dünenmeer, Rippelsand, Canyonland, Rote Ebene, Trockental und darin selten eine Oase. Rundherum ein Gebirge |
| **Gelände** | Flüsse graben sich in die Berge ein, Hänge rutschen nach, Dünen stehen quer zum Wind mit sanfter und steiler Seite |
| **Weiche Hänge** | Gras, Sand und Schnee enden in Achtelschichten statt in ganzen Blöcken |
| **Fernsicht** | man sieht das ganze Universum bis zum Gebirge am Rand, ohne dass dort Chunks geladen sind |
| **Flugsand** | weht von den Kämmen der Dünen |

**Fernsicht einstellen:** Mods → Riftverse → Konfigurieren, oder `config/riftverse-client.toml`. `AUTO` wählt nach der
Grafikkarte: eingebaute Grafik bekommt `NIEDRIG`, alles andere `HOCH`. `AUS` schaltet sie ab. `dunst` sagt, wie weit man sieht.

**Distant Horizons und Shader:** Ist [Distant Horizons](https://modrinth.com/mod/distanthorizons) installiert, schaltet sich
die eigene Fernsicht ab und Riftverse gibt ihm die fertige Höhenkarte. Es muss dafür keinen einzigen Chunk erzeugen. Mit einem
Shaderpack (Iris) ist das der Weg zur weiten Sicht, denn Shaderpacks kennen nur die Geometrie von Distant Horizons.
Dessen Sichtweite steht anfangs auf 128 Chunks. Für die Berge am Rand der Steppe stell sie auf 384 oder mehr.

Technik: `UniverseType.groesse()` legt fest, wie groß die Universen eines Typs sind. `universe/weite/Landschaft` verteilt die
Orte (0,1 Sekunden) und rechnet die Höhen dann in Stücken von 512 Blöcken, jedes erst bei Bedarf. Die Erosion des Gebirges
läuft einmal, sobald jemand es sieht oder betritt (2 bis 5 Sekunden, im Hintergrund). `WeiteBoden` bestimmt daraus die Blöcke,
`client/fern/Fernsicht` zeichnet dieselbe Karte als Netz, erst grob bis zum Horizont, dann in der Nähe feiner.
`fern/DhGelaende` gibt sie an Distant Horizons. Alle drei fragen dieselben Regeln, deshalb passt die Ferne zur Nähe.

**Alte Spielstände:** Die Steppe ist höher (bis Y 464), und weil beide Welten gewachsen sind, liegen ihre Universen an anderen
Koordinaten. Was man dort schon gebaut hat, ist danach nicht mehr an seinem Platz. Alle anderen Welten bleiben, wie sie sind.

## Meilenstein 14b – Steppe und Doppelsonnen-Wüste

Zwei weite Welten: eine voller Tiere, eine voller Sand. In der zweiten sollte man nicht rennen.

| Teil | Neu |
|---|---|
| **Steppe** | neuer Universumstyp ab Mk I (Gewicht 8): goldgrünes **Windgras**, durch das man den Wind laufen sieht, Flüsse, einzelne Bäume, hohe Wolken und am Horizont echte Schneeberge |
| **Herden** | Wildpferde (8 bis 20, mit Leittier: Wer es zähmt, hat die ganze Herde), Bisons (wer einen schlägt, löst eine Stampede aus), Steppenadler, Murmeltiere, die pfeifen und in ihrem Bau verschwinden |
| **Wölfe** | nachts ein Rudel. Es jagt zuerst die Herden, Fackel oder Laterne in der Hand hält es ab |
| **Jurten** | Lager mit vier bis sieben Jurten. Steppenbewohner (Hirte, Reiter, Schmied, Schamanin) handeln, sitzen abends am Feuer und schlafen nachts. Manche Lager sind verlassen. Dazu Steinkreise |
| **Doppelsonnen-Wüste** | neuer Universumstyp ab Mk I (Gewicht 7): Dünen, gestreifte Tafelberge, Felsbrücken, Canyons, kein Wasser. Zwei Sonnen, zwei Schatten, doppelter Sonnenuntergang (orange, dann violett), längerer Tag |
| **Sandwurm** | gut 50 Blöcke lang, hört Schritte im Sand (Rennen sofort, Gehen nach einer halben Minute, Schleichen nie). Man sieht die Welle kommen, dann bricht er mit offenem Maul heraus und verschluckt einen. Von innen schlagen hilft. Auf Fels ist man sicher, ein Klopfstein lenkt ihn ab |
| **Hitze und Sandsturm** | mittags heizt man sich in der Sonne auf, Schatten, Wasser oder ein Helm helfen. An etwa jedem dritten Tag zieht eine Sandwand heran |
| **Sonnenglas** | entsteht, wo Blitze in den Sand schlagen. Alle Höhlen der Wüste sind Wurmgänge, im Sand liegen Gerippe |
| **Solarpanels** | nach dem Vorbild von IndustrialCraft 2: 4, 32, 256 und 2.048 FE/t. Das Sonnenglas-Panel liefert 16, in der Wüste 32 |

Technik: `universe/weite/WeitePlan` legt Lager, Steinkreise, Bäume, Felsen und Gerippe fest, `SteppenBau` und `WuestenBau` setzen
sie, das Gelände steht in `universe/weite/Landschaft` (siehe oben), die Wurmgänge in `dichte/GenomGelaende` (`wurmgang`). `steppe/SteppenBestand` füllt die Herden auf
und besiedelt die Lager. `wueste/Wurmjagd` hört zu, `wueste/Sandwurm` ist der Kopf, den Körper zeichnet der Client auf dessen Spur.
Die Welle zeichnet `client/weite/SandwurmRenderer`, erst der Sprung reißt mit `wueste/Sand` einen echten Krater in den Sand (nur Sand,
nichts Gebautes, und nur wenn `mobGriefing` an ist). `wueste/Sandsturm` rechnet
Stürme aus der Tageszahl, `SpiegelZeit` macht den Tag der Wüste länger. Daten, Texturen und Modelle: `tools/daten/weite.py`,
`tools/texturen/weite.py`, `tools/modelle/steppe.py`. Zum Ausprobieren: `/riftverse reise steppe`,
`/riftverse reise doppelsonnen_wueste`, `/riftverse steppe tiere|lager|steinkreis` und `/riftverse wueste wurm|sprung|sturm|hitze`.

## Meilenstein 14a – Fremde Himmel und die Weiße Ebene

Jedes Universum hat jetzt seinen eigenen Himmel. Und es gibt einen Ort, an dem gar nichts ist.

| Teil | Neu |
|---|---|
| **Eigener Himmel** | Jedes Zufallsuniversum würfelt Sternbilder, Milchstraße, Sonne, ein bis drei Monde, manchmal einen Planeten mit Ring und kleinen Monden oder ein Polarlicht. Er folgt nur aus dem Universum, sieht also bei jedem Besuch und für jeden gleich aus |
| **Echte Kugeln** | Monde und Planeten haben Tag- und Nachtseite, je nachdem, wo die Sonne steht. Ringe werfen ihren Schatten auf den Planeten und umgekehrt, und die Sonne verschwindet hinter Planeten |
| **Lumora** | Der Gasriese dreht sich, seine Wolkenbänder ziehen, zwei kleine Monde kreisen um ihn |
| **Alte Welten** | zerbrochener Mond (Schrottwelt), Polarlicht am Tag (Kristallwelt), Galaxie (Leere Welt), rasende Monde (Zeitdilatation), riesiger Nachbarplanet (Hochgravitation), alles doppelt (Spiegelwelt), großer Planet mit vielen Monden (Niedriggravitation) |
| **Sternschnuppennacht** | eine von je acht Nächten |
| **Sonnenfinsternis** | an einem von je zwölf Tagen, am Nachmittag, anderthalb Minuten: Es wird dunkel, Sterne und Korona erscheinen |
| **Weiße Ebene** | neuer Universumstyp ab Mk I (Gewicht 2): kein Horizont, kein Geräusch, kein Schatten, keine Kreaturen, keine Gefahr |
| **Fußspuren** | bleiben ein paar Minuten. Ganz selten kreuzt man eine fremde, die plötzlich aufhört |
| **Schwarze Würfel** | vier je Universum. Ab 420 Blöcken hört man den eigenen Herzschlag, näher wird er lauter und schneller. Ein Würfel gibt rund elf Leerfasern |
| **Tarnumhang** | aus sieben Leerfasern: Kreaturen bemerken einen erst aus einem Viertel der Entfernung. Wer hört statt schaut (Gräber, Klopfer), fällt nicht darauf herein |

Technik: `himmel/Himmelsbild` würfelt den Himmel, `himmel/Himmelsereignis` legt die Tage fest (beides rechnen Server und Client
gleich, es wird nichts übertragen). `client/himmel/HimmelMaler` ersetzt den Himmel von Minecraft, `Kugel` zeichnet die Körper.
Neue Welten brauchen nur `"effects": "riftverse:himmel"` im `dimension_type`. `weiss/WeisseEbene` baut die Ebene,
`weiss/WeissesHerz` führt den Herzschlag und `client/weiss` nimmt Farbe, Klang und Schatten weg. Daten: `tools/daten/himmel.py`,
Texturen: `tools/texturen/himmel.py`. Zum Ausprobieren: `/riftverse reise <typ>`, `/riftverse himmel info|finsternis|sternschnuppen`
und in der Ebene `/riftverse weiss wuerfel`. Mit Shaderpacks entscheidet das Pack, wie viel vom eigenen Himmel zu sehen ist.

### Entscheidungen in Meilenstein 14

| Nr. | Vorschlag | Entscheidung |
|---|---|---|
| M14-01, 02 | drei Teile (14a Himmel und Weiße Ebene, 14b Steppe und Wüste, 14c Fremde Heimat), Gewichte 8, 7, 6 und 2 | ja |
| M14-03 bis 07 | Himmelsbaukasten, Lumoras Gasriese, eigener Himmel je Universum, alte Welten, seltene Ereignisse | alle ja |
| M14-08 bis 12 | Weiße Ebene, schwarze Würfel, Herzschlag, Fußspuren, Tarnumhang | alle ja |
| M14-13 bis 20 | Steppe: Gras mit Windwellen, Wildpferde, Bisons, Adler, Murmeltiere, Wölfe, Windgras | alle ja |
| M14-21 | Steinkreise und Jurten | ja, in den Jurten wohnen Steppenbewohner, ähnlich wie Dorfbewohner |
| M14-22 bis 26, 28, 29 | Wüste: Dünen, zwei Sonnen, zwei Schatten, Hitze, Sandsturm, Wurmgänge, Sonnenglas | alle ja |
| M14-27 | Sandwurm | ja, groß: Er verdrängt den Sand und verschluckt den Spieler, wie in „Dune“ |
| M14-30 | Sonnenglas-Solarpanel | ja, dazu normale Solarpanels nach dem Vorbild von IndustrialCraft 2 |
| M14-31, 32, 34 | Fremde Heimat mit neun Abweichungen und Spuren eines Spielers | alle ja |
| M14-33 | vier weitere Abweichungen | ja. Das eigene Haus ist eine echte Kopie mit leeren Kisten, wertvolle Blöcke sind meist Attrappen aus Trugeisen, manche sind echt |
| M14-35 | Trugeisen | ersetzt nichts. Daraus werden Attrappen: Blöcke, die aussehen wie ein anderer und durch die man hindurchgehen kann |
| M14-36 | Bilderrunden, Rauchtests, Handbuch, README | ja |

## Meilenstein 13c – Der Steiger

In Grube Irmgard haben sie etwas angebohrt, das sie nicht hätten anbohren sollen. Seitdem zählt der zwölfte Mann der
Nachtschicht weiter: 3,5 Blöcke groß, dürr, kreideweißes Gesicht, Hände bis unter die Knie.

| Teil | Neu |
|---|---|
| **Bohrloch** | am Ende der tiefsten Sohle von Irmgard: Bohrkammer, Büro mit Tresor, 90 Blöcke Schacht mit Leiter, unten eine glatte schwarze Kugelhöhle aus Hohlstein, in der das Gestänge in etwas Pulsierendem steckt |
| **Die Jagd** | Wer ihn am Bohrloch zum ersten Mal sieht, wird danach überall unter Tage heimgesucht, auch im eigenen Tunnel. Etwa alle 10 bis 20 Minuten, Erz und die Steigerhacke locken ihn früher an, fünf Minuten Ruhe sind sicher. Nur in den Minen, nie an der Oberfläche |
| **Ablauf** | leise verstimmte Spieluhr und Streiche → er steht am Ende des Gangs → die Musik bricht ab und er steht hinter einem → angesehen steht er still, doch bei jedem Flackern der Lampe kommt er näher → er packt zu (Gesicht B, sieben Herzen) und gräbt einen ein. Die ersten zwei Male schaut er nur |
| **Streiche** | Fackeln gehen aus (und später wieder an), Echo, Schritte, Atem, Hände aus der Wand, gegrabene Löcher, ein zugemauerter Gang. Nichts Gebautes geht verloren |
| **Kampf** | 300 Leben, 4,5 Blöcke Reichweite, acht Schaden. Mit schwarzen Augen geht alles durch ihn hindurch und er trifft zuerst. Glimmt ein Punkt in den Augen, ist er verwundbar: nach jedem Hieb und drei Sekunden lang, wenn man eine Grubenlampe neben ihn setzt. Nach Pfeilen gräbt er sich weg und kommt hinter dem Schützen wieder. Dann spielt Kampfmusik |
| **Grubenlampen** | kaufen nur Zeit: Er bleibt im Licht stehen und löscht eine nach der anderen |
| **Gänge mit zwei Blöcken Höhe** | dort geht er gebückt |
| **Belohnung** | Kernstein (nur dort), Steigerhacke (schneller als Netherit, lautlos für Gräber und Klopfer, aber der Steiger hört sie immer), zwölf Messingmarken für den Tresor, Kisten werden mit der Tiefe besser |

Technik: `minen/steiger/Heimsuchung` führt die Jagd (eine auf einmal, der Gräber hat Vorrang), `minen/steiger/Streich` die
Streiche, `minen/wesen/Steiger` Bewegung, Griff und Kampf, `minen/steiger/SteigerStand` speichert, wen er kennt, sein Leben und
die Marken. `universe/minen/Bohrloch` baut die Kammer. Die Musik berechnet `tools/klang/steiger.py`, das Modell
`tools/modelle/steiger.py`. Zum Ausprobieren im Überlebensmodus unter Tage: `/riftverse minen steiger
zeichen|steht|hinter|kampf|ruhe|vergessen`, `/riftverse minen steiger streich <name>` und `/riftverse minen marke <1..12>`.

| Nr. | Vorschlag | Entscheidung |
|---|---|---|
| S-01 bis S-14 | Aussehen, Bohrloch, Spuren, Blickduell, Eingraben, Pausen, Notizen und Marken | ja |
| S-02 | Gesicht | A, beim Packen B. Das erste feine Modell war zu high poly, jetzt gröber |
| S-15 | Gefahr auch in Höhlen und eigenen Tunneln | ja, nicht immer, aber oft |
| P-01, P-04, P-05 | Kernstein, Marken mit Tresor, bessere Kisten in der Tiefe | ja |
| P-02 | Steigerhacke | ja, aber der Steiger hört sie immer |
| P-03 | Bohrloch offen lassen oder verschließen | später |
| K-01 bis K-10 | Jagd, Musik, Streiche, Blickduell, Griff, Kampf, Augen, Lampe, Pfeile, 300 Leben | ja |
| K-02 | Musik | ja, und wenn man ihn schlägt, wird sie intensiv: wie im Horrorfilm, die liebe Melodie wird verbogen, dazu Schläge ohne Takt und ein Abriss in die Stille |
| K-11 | Gebautes und Kisten bleiben heil | ja. Die Grubenlampe als sicherer Ort war zu einfach und kauft jetzt nur Zeit |
| K-12 | Wo er jagt | nur in den Verlassenen Minen |

## Meilenstein 13b – Verlassene Minen, das Leben

In den Minen lebt jetzt etwas. Unten im Schlund ist es der **Gräber**: riesig, bleich, blind. Er hört alles.

| Teil | Neu |
|---|---|
| **Gehör** | Schleichen ist unhörbar, Gehen hört er 16 Blöcke weit, Rennen 28, Abbauen 64, einen Klopfstein 80, Explosionen im ganzen Schlund. Solange man ihn nicht sieht, wandert er im Fels auf die Geräusche zu |
| **Drei Warnstufen** | Lampen flackern (auch die am Helm), der Boden bebt und Staub fällt, dann bricht er aus der Wand. Jede Stufe dauert mindestens drei Sekunden. Wer still wird, wird vergessen |
| **Angriff** | Er schlägt dorthin, wo er das Geräusch zuletzt gehört hat. Ein Klopfstein lockt ihn weg. Nur was seine Tasthaare berühren, findet er auch so. Kommt er nicht heran, gräbt er sich durch |
| **Werte** | 250 Leben, 16 Schaden (acht Herzen ohne Rüstung). Er verlässt den Schlund nie, seine Wunden bleiben gespeichert |
| **Sieg** | gilt für alle Spieler, das Gerippe des ersten bleibt liegen. Nach sieben Minecraft-Tagen kommt ein gleich starker Nachfolger. Er hört alle, die beim Kampf dabei waren, anderthalbmal so weit und bleibt in ihrer Nähe |
| **Klopfer** | blinde Höhlentiere im Schlund, klopfen an den Fels. Beim ersten Geräusch erstarren sie, beim zweiten kreischen sie, und das ruft den Gräber |
| **Rostkäfer** | friedlich, knabbern an rostigen Blöcken (ohne sie zu zerstören) und fressen Eisen vom Boden. Schlägt man einen, wehrt sich die Gruppe |
| **Lampenmotten** | tanzen um brennende Lampen, Blindschirme und die Helmlampe. Fliegen alle weg, kommt der Gräber |
| **Ausrüstung** | Grubenhelm (Lampe macht hell, wohin man schaut), Filzsohlen (unter beliebige Stiefel, Schritte nur noch 40 % so weit zu hören), Klopfstein (Wurfstein mit Lärm) |

Technik: `minen/Laerm` übersetzt die GameEvents von Minecraft in Reichweite und Gewicht. `minen/GraeberTakt` führt den Gräber,
solange er im Fels steckt (Unruhe, Warnstufen, Ausbruch), `minen/wesen/Graeber` übernimmt, sobald er draußen ist, und
`minen/GraeberStand` speichert Leben, Siege und Feinde. Das Helmlicht ist ein unsichtbarer Block, der sich selbst löscht.
`wesen/MinenBestand` hält höchstens 20 Tiere je Spieler. Modelle in `tools/modelle/`. Zum Ausprobieren im Schlund:
`/riftverse minen graeber warnung|rufen|ruhe|nachfolger`. Rauchtest 13b: Gehör mit Schleichen und Filz, Warnstufen mit
Mindestdauer, Angriff auf das Geräusch, Rückzug, Sieg, Nachfolger, Klopfer, Motten, Rostkäfer und Helmlicht.

Die Entscheidungen M13-19 bis M13-32 stehen in der Tabelle von Meilenstein 13a.

## Meilenstein 13a – Verlassene Minen, die Welt

Die zweite eigene Storywelt: fünf riesige Tagebaugruben, verrostete Maschinen und eine leere Siedlung. Sie ist
**einzigartig** (eine Welt, feste Karte), ab der Kanone Mk I erreichbar (Gewicht 4) und reicht von Y −192 bis 256. 13a baut
die Welt und den Strom, 13b bringt den Gräber, die Tiere und ihre Gegenstände.

| Teil | Neu |
|---|---|
| **Gruben** | Barbara in der Mitte (660 Blöcke breit, 200 tief), dazu Frieda, Hermine, Walburga und Irmgard (510 bis 620 breit) und neun kleinere. Stufen alle 8 Blöcke, eine Fahrstraße bis zur Sohle, Rutschungen, farbige Gesteinsbänder von Rost oben bis Blau unten |
| **Vier Ebenen** | Terrassen, drei Stollensohlen mit Gleisen, Kammern und Bunkern, die halb geflutete Sohle, der **Schlund** unter Barbara mit großen Hallen |
| **Gegenden oben** | Grubenrand, Abraumhalden, Stumpfwald, Rostsee, drei Siedlungen |
| **Maschinen** | begehbarer Schaufelradbagger (110 Blöcke) mit Ankunft auf einer Kanzel am Ausleger, Bandbrücken, Turmdrehkräne, Fördertürme mit Schacht, Brecherwerke, Kraftwerke, Muldenkipper, entgleiste Züge, Flutlichtmasten, ein Riesenbohrer im Fels. Stahlseile und Stromleitungen hängen durch |
| **Strom** | Jede große Grube hat ein Kraftwerk. Mit 4 Eisenplatten, 8 Kupferdraht, 1 Keilriemen und 16 Kohle läuft der Generator wieder. Der Strom rollt als Welle durch die Grube, gilt für alle Spieler und bleibt für immer |
| **Was dann geht** | Grubenlampen, Flutlichter mit sichtbaren Kegeln bei Nacht, Förderkörbe, Förderbänder, Grubengleise, Brecher, Bunkertüren und das 21 Blöcke große Schaufelrad. Außerhalb der Minen schaltet Redstone diese Blöcke |
| **Spuren** | zwölf Notizen in Kisten und auf Pulten, Dienstpläne, Zettel, Uhren auf 3:17, Bunker voller Strichlisten und Kratzspuren, ein Gerippe in der größten Halle |
| **Erz in den Wänden** | In den Stollen sind Adern angeschnitten, je tiefer, desto wertvoller. Im Schlund liegen Tiefenerz, Gold, Redstone, Lapis und Diamanten offen in Boden, Decke und Wänden (rund 20 Blöcke je Chunk in der großen Halle) |
| **Tiefenerz** | gibt in der Erzmühle Eisen-, Kupfer- und Zinnstaub auf einmal. Schon in 13a, weil die Welt nur einmal erzeugt wird |

Technik: `universe/minen/MinenGelaende` (Karte und 3D-Dichte), `MinenBau` (Bauwerke planen, Stollen, Schlund), `Bauwerke`
(die Maschinen, Block für Block berechnet, ohne NBT-Dateien) und `Zeichner` (dreht und schneidet sie je Chunk zu). Blöcke in
`registry/ModMinen`, Verhalten in `minen/`: `MinenStrom` speichert fünf Netze, `MinenTakt` schickt die Welle und gleicht
später geladene Chunks an. Zum Ausprobieren: `/riftverse minen strom an|aus` und `/riftverse minen notiz <1..12>`. Daten
erzeugt `tools/daten/minen.py`, Texturen `tools/texturen/minen.py`. Rauchtest 13a: Typ, Karte, Ankunft, Generator, Welle,
Lampen, Flutlicht, Band, Brecher, Förderkorb, Notizen und Tiefenerz.

### Entscheidungen in Meilenstein 13

| Nr. | Vorschlag | Entscheidung |
|---|---|---|
| M13-01 | zwei Teile mit eigenem PR: 13a Welt, 13b Leben | ja |
| M13-02 | eine große Grube, dazu 5–7 kleinere | ja, aber eine große Welt mit mehreren riesigen Gruben: es sind fünf riesige und neun kleinere |
| M13-03 bis 05 | vier Ebenen, fünf Gegenden, Farben von Rost bis Blau | alle ja |
| M13-06 | Ankunft auf dem Ausleger des größten Baggers | ja, auf einer Kanzel neben dem Laufsteg |
| M13-07 | Gewicht 4, ab Mk I, keine Minecraft-Monster | ja |
| M13-08 | begehbarer Schaufelradbagger | ja, mit vielen Iterationen |
| M13-09, 10, 12 | Bandbrücken, Kräne und Fördertürme, Brecherwerk | alle ja |
| M13-11 | Loren und Gleise | ja, mit eigenem Gleisblock |
| M13-13 bis 15 | Siedlung, Bunker mit Kratzspuren, Riesenbohrer vor dem Schlund | alle ja |
| M13-16 | Generator reparieren schaltet den Strom für alle ein | unbedingt: Danach funktioniert vieles wieder, auch die Lichter bei Nacht |
| M13-17, 18 | Dienstpläne, Uhren, zwölf Notizen als Entwurf | ja |
| M13-19 | Gräber: riesig, blind, bleich | ja, er soll sehr creepy sein |
| M13-20 bis 23 | Gehör, drei Warnstufen, greift das Geräusch an, 250 Leben | alle ja |
| M13-24 | Sieg gilt für alle, nach 7 Tagen ein Nachfolger | ja, der Nachfolger will Rache und ist gleich stark |
| M13-25 bis 27 | Klopfer, Rostkäfer, Lampenmotten | alle ja |
| M13-28 | Tiefenerz gibt drei Metalle | ja |
| M13-29 bis 31 | Grubenhelm, Filzsohlen, Klopfstein | alle ja |
| M13-32 | Bilderrunden, Rauchtests, Handbuch, README | ja, viele Runden aus vielen Winkeln |

## Meilenstein 12b – Lumora, das Leben

Lumora bekommt Tiere. 12b kommt in zwei Teilen: **Teil 1** die acht Tiere, **Teil 2** Lumenharz, Gegenstände, Herbarium
und Sporennächte. Die Tiere sind eigene Entwürfe in einem gemeinsamen Stil (`docs/lumora_tiere_stil.md`): wenige klare
Kästen, ein Umriss, den man von weitem erkennt, glatte Haut und eine Leuchtzeichnung, die nachts strahlt.

| Tier | Wo | Verhalten |
|---|---|---|
| **Lumbok** | Blütenlichtungen, Kronenwald | Herden von 4–8; stellt seinen Blättermantel auf. Schlägt man einen, stürmt die ganze Herde. Zucht mit Laternengras |
| **Gleitrochen** | in der Luft zwischen den Bergen | Schwärme von 3–6 in Keilform, der Bauch leuchtet nachts. Geschlagen, peitscht er mit dem Schwanz (7 Schaden) |
| **Nachtpirscher** | Kronenwald, Wurzelkathedrale | nur nachts. Schleicht lautlos, faucht, seine Leuchtlinien erlöschen, dann springt er (13 Schaden). Licht in der Hand oder in der Nähe vertreibt ihn, drei Treffer auch |
| **Schleierqualle** | Sporental, Gischtgärten | schwebt friedlich, nesselt bei Berührung (3 Schaden, zwei Sekunden Schweben) |
| **Sumpflauerer** | Leuchtsumpf | kauert Tag und Nacht im Wasser, nur Moosrücken und Leuchtköder schauen heraus. Richtet sich auf und schnellt aus bis zu 7,5 Blöcken vor (13 Schaden) |
| **Klippenschwinge** | an den schwebenden Bergen | jagt am Tag: kreist, schreit, stößt herab (10 Schaden). Lässt Kletternde in Ruhe, ein Treffer im Sturzflug bricht ihn ab |
| **Stachelroller** | Farnschluchten | friedlich, rollt sich ein und sticht dann bei Berührung (4 Schaden). Wirft ab und zu einen Leuchtstachel ab |
| **Glimmhüpfer** | überall am Boden | harmlos, flieht, Beute von Nachtpirscher und Sumpflauerer |

Rund um den Ankunftspunkt jagt 40 Blöcke weit nichts, und jeder Angriff kündigt sich an. `LumoraBestand` hält rund um
jeden Spieler höchstens 25 Tiere, jede Art mit eigener Obergrenze. Der eigene Regler ersetzt die Minecraft-Listen, weil
die Tiere auf drei Ebenen leben (unter den Bergen, im Wasser, in der Luft). Wer weit weg ist, verschwindet; gefütterte
Lumboks und ihre Kälber bleiben.

**Teil 2: Lumenharz, Herbarium und Sporennächte**

| Teil | Neu |
|---|---|
| **Lumenharz** | Rechtsklick mit einer Axt auf eine Harzader im Lumenholz gibt 1–3 Harz. Die Ader wird dunkel und füllt sich in etwa 20 Minuten wieder, der Baum bleibt stehen |
| **Gegenstände** (Work in Progress) | Lumenlinse (zweites Rezept für die Nachtsicht-Linse), Lumenlampe in Türkis, Violett und Magenta, Lumenfackel (hält Nachtpirscher 12 Blöcke fern, normale Fackeln 7) |
| **Aus Tierbeute** | Lumbok-Haut → Leder oder Leuchtteppich, Leuchtklauen → Klauendolch (nachts 4 Schaden mehr), Leuchtstacheln → Spektralpfeile |
| **Herbarium** | Buch mit 36 Feldern und Fundorten; Pflanze anklicken trägt sie ein. Wer alle findet, bekommt eine goldene Lumenlampe. Die Sammlung steckt im Buch |
| **Sporennacht** | aus je sechs Nächten eine: leuchtende Sporen in der Luft, sprühende Pflanzen, violetter Horizont, doppelt so viele Nachtpirscher |
| **Ausgebessert** | Äste, Wedel und Kronenränder hängen jetzt zusammen (in drei Testgebieten von 3718 auf 98 lose Teile), Seufzerblüten überall in den Farnschluchten, der Fächerfarn ist wieder zwei Blöcke hoch (die obere Hälfte war unsichtbar) |

Bäume und Seufzerblüten ändern sich nur in **neu erzeugten** Chunks. Technik: `lumora/Harzader`, `lumora/ding/`
(Gegenstände, Herbarium), `client/lumora/HerbariumScreen`, `LumoraVerhalten.sporennacht` (rechnet mit der Tageszahl, damit
Server und Spieler dasselbe wissen).

Technik: **GeckoLib 4.9.2** steckt als Jar-in-Jar im Mod; bringt ein Pack eine neuere 4er-Fassung mit, gilt diese. Modelle,
Animationen und Texturen erzeugen die Skripte in `tools/modelle/` (`geo.py` ist das Werkzeug mit eigener Vorschau,
`stil.py` die Farben); die `geo.json` lassen sich in Blockbench öffnen. Verhalten in `lumora/tier/`, Zeichnen in
`client/lumora/`. **Fotostudio:** Der Workflow `Fotos` startet auf GitHub ein echtes Spiel, arbeitet
`tools/fotos/skript.txt` ab und legt die Bilder in den Zweig `fotos` (nicht mergen). Rauchtest 12b: alle Modelldateien,
Biome, Obergrenze, Ruhe an der Ankunft und das Verhalten jedes Tiers gegen einen Gegner.

### Entscheidungen in Meilenstein 12b

| Nr. | Vorschlag | Entscheidung |
|---|---|---|
| M12b-01 | GeckoLib einbetten | ja |
| M12b-02 | echte Spielbilder über GitHub | ja |
| M12b-03 | zuerst der Lumbok, er legt den Stil fest | ja; Stimmung wie in großen Alien-Naturfilmen, aber nicht detaillierter als die Umgebung (51 statt 148 Teile) |
| M12b-04 | zwei Teile mit eigenem PR | ja |
| M12b-05 bis 12 | die acht Tiere | alle ja |
| M12b-13 | Angriffe kündigen sich an, Ruhe um die Ankunft | ja, manche Tiere dürfen sehr gefährlich sein und mehr Schaden machen |
| M12b-14 | höchstens etwa 25 Tiere je Spieler | ja |
| M12b-15 | angepasste Minecraft-Geräusche | ja |
| M12b-16 bis 22 | Lumenharz, Gegenstände, Herbarium, Sporennächte, Ausbessern | alle ja (Teil 2) |
| M12b-18 | Fell → Wolle und Teppiche | geändert: Der Lumbok hat glatte Haut, sie gibt Leder und Leuchtteppiche. Die Leuchtpfeile sind Minecrafts Spektralpfeile |

## Meilenstein 12a – Lumora, die Welt

Lumora ist die erste eigene Storywelt mit 3D-Gelände: schwebende Berge über einem leuchtenden Regenwald. Sie ist
**einzigartig** (eine Welt, feste Karte), schon mit der Kanone Mk I erreichbar (Gewicht 4) und 640 Blöcke hoch. 12a
baut die Welt; Kreaturen, Lumenharz und Story-Orte kommen in 12b.

| Teil | Neu |
|---|---|
| **Berge** | 35 schwebende Berge, davon drei Riesen, auf einer festen Karte. Die Form reicht vom umgedrehten Kegel bis zum Block mit senkrechten Wänden, der oben nicht breiter wird als in der Mitte. Zerklüftete Ränder, senkrechte Grate, unten hängende Felszapfen, Gesteinsbänder, Gesimse in den Wänden, daneben kleine schwebende Brocken. Spitzen bei Y 214 bis 300, Gipfel bei Y 330 bis 460 |
| **Unterseiten** | Wurzeln, Haarwurzeln, Luftknollen und Lichtlianen (meist 6 bis 30, selten bis 80 Blöcke lang, kletterbar, nachts leuchtend) |
| **Wasserfälle** | 28 Fälle: Quellteich auf dem Berg, Rinne zum Rand, eine Säule aus **Fallwasser** bis Y 100, dort eine Wolke aus **Gischt** (Nebel, Tropfen, Rauschen, manchmal ein Regenbogen). Fallwasser fließt nicht und flutet nichts; man fällt darin sanft und schwimmt mit Springen hoch. Rundherum sprühen Tropfen |
| **Boden** | sechs Regionen auf einer Voronoi-Karte: Kronenwald (in der Mitte, etwa 28 %), Farnschluchten (Hochfläche mit engen, tiefen Tälern und Überhängen), Sporental (Mulde mit Kuppen), Blütenlichtungen (offen und sanft), Leuchtsumpf (flach mit Tümpeln), Wurzelkathedrale (bewegte Hügel mit Felsrücken); dazu Flüsse, Seen, Höhlen. Gischtgärten liegen in Ringen unter den großen Fällen, der Berggarten auf allen Bergen |
| **Ankunft** | auf einem Aussichtsfelsen (Y 134) über dem Kronenwald, mit Blick auf einen Riesenberg und seine Wasserfälle. Nach Westen fällt der Felsen senkrecht ab; dort hängt eine Lichtliane bis zum Boden |
| **Pflanzen** | alle 36 Pflanzen aus dem Plan: 10 Bodenpflanzen, 6 hohe, 5 hängende, 6 flache und Wasserpflanzen, dazu Bäume (Lumenbaum mit Harzadern, Schirmriese mit violetter Kronenunterseite, Wurzelturm mit hohlem Stamm und Brettwurzeln, Tränenweide, Spiralpalme, Höhenbirke, Riesenfarn) und Riesenpilze (Riesenschirmling, Sporenturm). Tagsüber normal, nachts leuchtend, beim Durchlaufen aufstrahlend. Grundmix 35 %, Regionsmix 65 %, jede Sorte in eigenen Klumpen, Lichtungen und Dickicht |
| **Besonderheiten** | Dornenlicht sticht, Fächerfarn rollt sich ein, Federbusch bläst Sporen aus, Tauglocke füllt Flaschen, Pulsmoos glüht unter den Füßen nach, Seufzerblüte seufzt, Würgranke wächst am Stamm weiter, Perlenranke trägt Perlenbeeren, Spiegelseerose ist ein begehbares Blatt aus 3 × 3 Blöcken, Wirbelblüte und Atemblatt bewegen sich |
| **Wunderorte** | Mutterbaum (120 Blöcke), Schlucht der tausend Tropfen, Hexenring, Lichtung der Schwebsamen, Spiegelteich, Kathedralenwurzel, Fall der sieben Bögen, Gipfelhain; an jedem tanzen Glühwürmchen |
| **Himmel und Luft** | ein blasser Gasriese mit Ring (bis Meilenstein 14), dunkeltürkiser Nebel, Sporen je Region, nachts Glühwürmchen; keine Minecraft-Monster |

Technik: `universe/lumora/LumoraGelaende` (Karte, Berge, Trabanten, Fälle, Wunderorte, Boden, Biome je Region und
Höhe), `LumoraBau` (Wasserfälle, Unterseiten, Felsliane) und `LumoraPflanzen` (Bäume im festen Raster je Region,
Bodenpflanzen, Wunderorte); jeder Chunk setzt nur seinen Teil. Die Blöcke stehen in `registry/ModLumora`, ihre Klassen
in `lumora/` (`LumoraArt` beschreibt jede Pflanze, `LumoraVerhalten` ihre Besonderheiten). Daten erzeugt
`tools/daten/lumora.py`, Texturen `tools/texturen/lumora.py` (Platzhalter-Pixelkunst, darf ersetzt werden). Der
Gasriese und die Glühwürmchen kommen aus `client/LumoraHimmel`. Die Weltvorschau kennt alle neuen Blöcke (auch die
hohen Pflanzen und die Seerosenteile). Rauchtest 12a: Typ, feste Karte, Biome, Ankunft mit Liane, Fallwasser und
Gischt in echten Chunks, Wald, Pilze, Leuchten und Klettern.

### Entscheidungen in Meilenstein 12

| Nr. | Vorschlag | Entscheidung |
|---|---|---|
| M12-01 | Teilen in 12a Welt und 12b Leben, je eigener PR | ja |
| M12-02 | 640 hoch, Boden Y 64–90, Bergspitzen Y 220–300, Gipfel Y 330–450 | ja |
| M12-03 | 25–35 umgedrehte Kegel plus drei Riesen, feste Karte | ja, aber nicht zu kegelig: auch steile Wände, bei denen es oben nicht breiter wird als in der Mitte |
| M12-04 | Wurzeln und kletterbare Lichtlianen bis 80 Blöcke | ja, die Lianen leuchten nachts |
| M12-05 | Fallwasser-Block bis Y 100, dort Gischt | ja, mit Partikeln rundherum |
| M12-06 | Regenwald, Flüsse, Seen, Farnschluchten, flacher Sumpf | ja |
| M12-07 | Ankunft auf einem Aussichtsfelsen mit Blick auf einen Riesenberg | ja |
| M12-08 | einfacher Gasriese jetzt, M14 ersetzt ihn | ja |
| M12-09 | türkiser Nebel, Sporen, Glühwürmchen, Vanilla-Geräusche | ja |
| M12-10 | keine Vanilla-Monster | ja; Gefahren sind die Raubtiere, manche friedlichen Tiere werden gefährlich, wenn man sie schlägt oder berührt (12b) |
| M12-11 | Gewicht 4, ab Mk I | ja |
| M12-12 | Berggarten auf den Bergen, Gischtgärten unter den Fällen, sechs Bodenregionen, Kronenwald in der Mitte | ja |
| M12-13 | 35 % Grundmix, 65 % Regionsmix, Saum, Klumpen | ja, die Pflanzen interessanter machen |
| M12-14 | ein Wunderort je Region | ja |
| P01–P36 | die 36 Pflanzen wie vorgeschlagen | alle ja |
| M12-15 | Grasfresser Lumbok | ja (12b) |
| M12-16 | Gleitrochen | ja (12b) |
| M12-17 | Nachtpirscher | ja (12b) |
| — | alle Tiere | in Schleifen überarbeiten, bis sie im Spiel gut aussehen (12b) |
| M12-18 | Modelle in Java statt GeckoLib | Tiere sollen super aussehen; Abhängigkeiten nur, wenn sie die Datei nicht zu schwer machen und mit FTB kompatibel sind (12b) |
| M12-19 | Lumenharz aus nachwachsenden Harzadern | ja (12b; die Harzadern stehen schon in den Lumenbäumen) |
| M12-20 | Lumenlinse, Lumenlampe, Nachtsicht-Linse, Lumenfackel | ja, als Work in Progress markiert (12b) |
| M12-21 | Wunderorte als Story-Orte | ja als Platzhalter, Story kommt später (feste Ids in `LumoraGelaende.Wunderort`) |
| M12-22 | Lumora-Karte im Handbuch | nein, man erkundet wie mit einer normalen Karte |
| M12-23 | Sporennächte | ja (12b, mit dem Nachtpirscher) |
| M12-24 | Herbarium mit Belohnung | ja (12b) |
| M12-25 | Weltvorschau-Runden, Rauchtests, Handbuch, README | ja, so oft nötig, auch in mehreren Gängen |

## Meilenstein 11c – Mehr Details in vier Welten

Nach den Bildern von 11b waren Kristallwelt, Niedriggravitation, Spiegelwelt und Toxische Welt zu eintönig. 11c gibt
ihnen Details, die alle an Merkmalen des Genoms hängen, und neun **Sonderbiome**: Regionsarten mit eigenem Biom, eigener
Palette und eigenen Details. Sie tauchen nur auf, wenn ein Universum genug Regionsarten hat. Die Region mit der Ankunft
ist immer das Grundbiom.

| Welt | Neu |
|---|---|
| **alle** | Pflanzen und Typ-Deko stehen in Feldern, lockeren Bereichen und Lichtungen statt gleichmäßig (`GenomGelaende.feld`, `dekoFeld`) |
| **Kristallwelt** | Kristallsäulen in Bündeln (10–40 Blöcke, schräg, sechseckig), im Wasser als kleine Kristallinseln; aufgebrochene Riesengeoden an Hängen (Basalt, Calcit, Kristall, innen mit Clustern); Kristalladern mit Froschlicht-Funken in den Gesteinsschichten; jede Region hat ihre eigene Kristallfarbe (violett, türkis, weiß, rosa, grün); Ufer aus Calcit und Kristall |
| **Niedriggravitation** | drei Inseletagen (Kontinente um Y 95, Inseln um Y 160, kleine Inseln um Y 220), Brockenschwärme dazwischen, Hügel und Mulden auf großen Inseln, manchmal Felsbrücken zwischen Inseln, ab und zu ein Wasserfall ins Nichts. Sonderbiome **Schwebewald** (Bäume, Leuchtbeeren-Ranken), **Felsschollen** (Felsbrocken, Zapfen und Tropfsteine unten), **Kristallschollen** (Amethyst oben und unten) und **Teichinseln** (Teich in der Mitte); unter Wiese und Wald hängen Wurzeln |
| **Spiegelwelt** | die Hälfte jenseits der Spiegelachse ist dunkel (Schwarzstein, Obsidian, getöntes Glas); an der Achse eine Spiegelnaht, eine Kluft mit Glassäulen, hell auf der hellen, getönt auf der dunklen Seite (an der Ankunft bleibt sie zu). Sonderbiome **Prismenfeld** (Gelände zur Hälfte zu Facetten geschliffen, bewusst leicht) und **Glasseen** (Seen mit Glas- und Eisdecke) |
| **Toxische Welt** | Riesenpilze in Gruppen, Giftschlote aus Basalt mit Rauchsäule und Säurepfützen, Säureufer aus Moos und Schlamm, leuchtende Stellen im Säuresee. Sonderbiome **Toter Wald** (dichte tote Bäume, umgestürzte Stämme), **Knochenbecken** (ausgebleichter Boden, halb vergrabene Riesenskelette) und **Schleimgrotten** (Überhänge mit Leuchtbeeren, Leuchtflechten und Schleim) |

Technik: `dichte/Unterart` (Sonderbiome mit Biom und Palette), `dichte/Kristallfarbe`, neue Haken in `Gelaende.Bloecke`
(`vorrang`, `seeboden`, `wasserflaeche`), Gelände-Teile in `GenomGelaende` (Geoden, Inseletagen, Zapfen, Brücken,
Brocken, Spiegelnaht, Prismen), Bauten in `universe/WeltDetails`: Sie liegen in einem festen Raster der Welt, und jeder
Chunk setzt nur seinen Teil, deshalb passen sie über Chunkgrenzen. Die Sonderbiome erzeugt `tools/daten/welten_11c.py`.
Sie stehen hinten in den Biomlisten, damit die Auswahl der Grundbiome gleich bleibt. Das Gelände von 11b bleibt, wo
kein neues Detail liegt, unverändert. Die Weltvorschau kennt die neuen Blöcke, und ihre Prüfung lässt hängende
Pflanzen gelten. Rauchtest 11c: Biome registriert und geliefert, Felder, Geoden, dunkle Seite, Naht, Inseletagen,
Brücken und echte Chunks mit den neuen Bauten in allen vier Welten.

### Entscheidungen in Meilenstein 11c

| Nr. | Vorschlag | Entscheidung |
|---|---|---|
| M11c-01 | Deko und Pflanzen in Feldern statt gleichmäßig (alle Welten) | ja |
| M11c-02 | Kristallwelt: Kristallsäulen in Bündeln | ja |
| M11c-03 | Kristallwelt: aufgebrochene Riesengeoden | ja |
| M11c-04 | Kristallwelt: leuchtende Kristalladern | ja |
| M11c-05 | Kristallwelt: Kristallfarbe je Region | ja |
| M11c-06 | Kristallwelt: Kristallufer und Kristallinseln | ja |
| M11c-07 | Niedriggravitation: Inselgrößen und Etagen | ja |
| M11c-08 | Niedriggravitation: Inselarten | ja |
| M11c-09 | Niedriggravitation: Relief auf großen Inseln | ja |
| M11c-10 | Niedriggravitation: Wurzeln, Ranken, Zapfen | ja, je nach Biom |
| M11c-11 | Niedriggravitation: Brücken zwischen Inseln | ja, nur manchmal |
| M11c-12 | Niedriggravitation: Wasserfälle ins Nichts | ja |
| M11c-13 | Spiegelwelt: Negativ-Seite | ja |
| M11c-14 | Spiegelwelt: Spiegelnaht | ja |
| M11c-15 | Spiegelwelt: Prismenfelsen | ja, leicht und nur in einem Biom; die Geländeform der Spiegelwelt bleibt |
| M11c-16 | Spiegelwelt: Glasseen | ja, nur in einem Biom |
| M11c-17 | Toxische Welt: Riesenpilze | ja |
| M11c-18 | Toxische Welt: Giftschlote | ja |
| M11c-19 | Toxische Welt: Säureufer | ja; Blasen gehen in Säure nicht, dafür leuchtende Stellen am Seeboden |
| M11c-20 | Toxische Welt: tote Wälder | ja, als eigenes Biom |
| M11c-21 | Toxische Welt: Riesenskelette | ja, nur im Knochenbecken |
| M11c-22 | Toxische Welt: hängender Schleim | ja, in den Schleimgrotten |
| M11c-23 | als kleiner Meilenstein 11c vor Lumora | ja |

## Meilenstein 11b – Das Universums-Genom

Kein Zufallsuniversum gleicht mehr dem anderen. Jedes würfelt ein **Genom** aus 15 Merkmalen, jedes von 0 (aus) bis 1
(sehr stark), im Bereich, den die Tabelle „Riftverse – Merkmalsstärken der Welten“ für seinen Typ erlaubt. Alle
Grundformen laufen jetzt über die 3D-Dichte aus Meilenstein 11.

| Bereich | Inhalt |
|---|---|
| **Genom** | `universe/dichte/Merkmal` (15 Merkmale in 6 Gruppen), `GenomBereiche` (die Bereiche aus der Tabelle, auch die der geplanten Welten), `Genom` (gleichverteilt im Bereich, feste Stufen aus dem Bauplan, 1 von 50 Universen mit einer Mutation außerhalb des Bereichs) |
| **Gelände** | `universe/dichte/GenomGelaende`: Hügelland, Tafelberge, Schluchtenland, Nadelfelsen, Seenplatte, Kraterfeld, Müllberge, Schwebeinseln und Plattgedrückte Ebene als 3D-Dichte. Die Merkmale stellen die Bausteine ein: Berghöhe und Weite die Höhe und den Maßstab (hohe Berge bekommen mehr Platz), Schroffheit die Hangneigung und scharfe Kämme, Grate & Nadeln lange Grate und Felsnadeln, Überhänge & Bögen 3D-Rauschen und Felsfenster, Schwebendes eine oder zwei Etagen Inseln, Schluchten & Krater ein Schluchtennetz, Gesteinsschichten farbige Bänder je Typ |
| **Wasser** | der Wasserspiegel wird so gelegt, dass etwa der gewünschte Anteil der Fläche unter Wasser liegt (Quantil der Bodenhöhen); die Seenplatte nimmt mindestens 80 % ihres Höchstwerts, die Schwebeinseln behalten ihr Nichts |
| **Untergrund und Leben** | Höhlen: breitere Gänge, ab „mittel“ Hallen; kleine Felsfetzen zwischen den Gängen werden wie beim Gelände entfernt. Rohstoffe → Erzmenge, Vegetation und Typ-Deko → Faktor auf die Dichte der Pflanzen und der Deko des Typs. In der Leeren Welt (bleibt bei ihren Kernen) bestimmen Weite den Abstand der Kerne, Schwebendes ihre Zahl und Typ-Deko den Anteil der Nullkerne |
| **Regionen** | Regionsvielfalt → 1 bis 6 Regionsarten; Art 0 (die gewürfelte Grundform) nimmt 45 % der Fläche und immer die Ankunft. Jede Art hat eigene Grundform, Gesteinspalette, Pflanzendichte und eigenes Biom (Himmel, Nebel, Wasserfarbe) |
| **Wunder** | Riesenbogen, Riesennadel, schwebender Monolith, Riesenkrater und Naturbrücke; „sehr stark“ = eines je 500 × 500 Blöcke, nie an der Ankunft |
| **Weltenformer** | Seitenleiste neben der GUI: Standard (ein Knopf je Gruppe) oder Erweitert (alle 15 Merkmale), je *zufällig → aus → schwach → mittel → stark → sehr stark*. Jedes festgelegte Merkmal kostet 250 mB Konzentrat mehr. Der Bauplan steht in den Multiversums-Speicherdaten; je Kombination gibt es jetzt 200 statt 50 Universen |
| **Genom-Analysator** | neues Werkzeug (Garagen-Werkbank: Universums-Scanner, Amethyst, Xenitplatten, Basisschaltkreis): zeigt im Universum alle 15 Merkmale als Balken, feste und mutierte Merkmale markiert |
| **Zurücksetzen** | beim ersten Start mit 11b werden alle Zufalls- und gezüchteten Universen gelöscht (Region-, Entity- und POI-Dateien, Einträge, Zuchtzähler); einzigartige Universen bleiben. Wer in einem gelöschten Universum ausgeloggt hat, landet beim nächsten Einloggen an seinem Heimanker |
| **Handbuch** | neue Seite „Das Genom der Universen“, Weltenformer und Universen ergänzt |
| **Rauchtest** | Bereiche und Mutationsrate, feste Stufen, Baupläne in den Speicherdaten, 3D-Gelände für alle Zufallstypen, Story-Welten unverändert, mehrere Biome je Universum, Zurücksetzen, Leistung mit allen Merkmalen auf „sehr stark“ |

Story-Welten (Bridge's Inn, Testwelten) bleiben, wie sie sind. Die Zufallstypen bleiben 384 Blöcke hoch.

### Entscheidungen in Meilenstein 11b

- **Grundform bleibt, Merkmale stellen ein:** Die Grundform gibt die Gestalt, die 15 Merkmale ihre Stärke. Die Gewichte
  der Grundformen können später noch angepasst werden.
- **Alles neu würfeln:** Alte Zufalls- und gezüchtete Universen passen nicht zum neuen Generator und werden einmal
  gelöscht.
- **Zwei Ansichten im Weltenformer:** Gruppen für den schnellen Einstieg, alle Merkmale in der erweiterten Ansicht.
- **Seltene Mutation:** Etwa jedes 50. Zufallsuniversum bricht bei einem Merkmal aus seinem Bereich aus.

## Meilenstein 11 – 3D-Dichte und Regionssystem

Ein Umbau am Weltengenerator, noch ohne neue Welt für Spieler. Bisher war jede Welt eine 2D-Höhenkarte; jetzt kann ein
Gelände eine **3D-Dichte** liefern. Damit gehen Überhänge, Bögen, schwebende Berge und riesige Höhlen, die Lumora, die
Gipfelwelt, das Himmelsreich und alle weiteren neuen Welten brauchen.

| Bereich | Inhalt |
|---|---|
| **3D-Dichte** | `universe/dichte/Gelaende`: Wo `dichte(x, y, z) > 0` ist, liegt Fels. Berechnet im Raster 4 × 8 × 4 (pro Gelände einstellbar), trilinear interpoliert; reine Luft-Zellen werden übersprungen |
| **Oberfläche** | zweiter Durchlauf: Oberflächenblock nur mit Luft darüber, 3 Blöcke Unterschicht, Unterseiten von Überhängen und Inseln aus Gestein |
| **Wasser und Höhlen** | jeder Hohlraum unter dem Wasserspiegel wird geflutet; Höhlen nur tief im Fels, sie bleiben trocken; keine Aquifere |
| **Glättung** | einzelne Luftblöcke im Fels und einzelne schwebende Felsblöcke werden beim Füllen entfernt, ebenso kleine schwebende Felsstücke bis 48 Blöcke, die weder Boden noch Chunkrand berühren (entstehen, wo sich Landschaftsformen mischen) |
| **Portale und Strukturen** | `getBaseHeight` und `getBaseColumn` lesen dieselben Rasterpunkte über einen Zwischenspeicher pro Thread |
| **Weltenhöhe pro Typ** | `UniverseType` trägt `minY` und `height` (Standard −64 / 384, höchstens 1024); `tools/daten/pruefen_hoehen.py` und der Rauchtest prüfen sie gegen den `dimension_type` |
| **Regionskarte** | `universe/dichte/Regionskarte`: Voronoi mit verbogenen Rändern, Größe pro Welt, Übergangssaum von 16 Blöcken mit gestreuter Mischung |
| **Testwelt** | „Dichteprobe“ (`test_dichte`, nur im Entwicklungsmodus), 640 Blöcke hoch. Jede Region hat ihre eigene Landschaftsform, an den Grenzen weich gemischt: Hügelland mit Kliffkanten und Überhängen, Tafelberge mit vorstehenden Gesteinsschichten, geneigte Nadelfelsen, Schluchtennetz mit überhängenden Wänden, Felsbrücken und Fluss, Dünen mit steiler Leeseite, Bogenfeld mit Fenstern. Darüber schwebende Inseln mit hängenden Felszapfen; östlich der Ankunft ein schwebender Testberg mit Gipfeln und fünf Trabanten über einem Tal, westlich ein großer Felsbogen. Ankunft auf einem Aussichtshügel. Jede Region in eigener Betonfarbe mit Kerzen, Schwebstein an den Unterseiten |
| **Befehle** | `/riftverse dichtetest` öffnet ein Rift in die Dichteprobe, `/riftverse dichtetest messen [anzahl]` vergleicht ms pro Chunk mit der Vanilla-Oberwelt (Stufe 2) |
| **F3** | in der Dichteprobe zusätzlich Dichte, Region, Nachbarregion, Abstand zur Grenze und Saumgewicht |
| **Rauchtest** | Lochtest (keine eingeschlossenen Luftblöcke, keine Ein-Block-Fetzen), Testberg mit Luft darunter, Überhänge, Höhenabgleich, geflutete Senken, Regionen und Saum, Leistung gegen Vanilla |

In Meilenstein 11 bauten die bestehenden Universumstypen noch genau wie vorher; seit Meilenstein 11b nutzen sie die
3D-Dichte über das Universums-Genom.

### Ein neues Gelände mit 3D-Dichte

1. Eine Klasse schreiben, die `Gelaende` umsetzt: `spalte(x, z)` bereitet alles vor, was nur von x und z abhängt, und
   gibt eine Funktion `y -> dichte` zurück. Positiv heißt Fels; etwa `(boden - y) / 12.0` ergibt einen normalen Boden.
2. Optional `bloecke(x, z)` für eigene Oberflächen-, Unterschicht- und Unterseiten-Blöcke, `rasterXZ()`/`rasterY()` für
   feinere Formen.
3. In `UniverseProfile` für das Gelände setzen; der Generator nimmt dann automatisch den neuen Weg.

### Entscheidungen in Meilenstein 11

- **Erst Technik, dann Welten:** Bestehende Typen bleiben in M11 Block für Block gleich. Schon erkundete Welten dürfen
  später alle gelöscht werden (gilt für das Zurücksetzen in 11b).
- **Raster wie Vanilla:** 4 × 8 × 4 ist schnell genug; feine Bögen oder Nadeln können 4 × 4 × 4 oder 2 nehmen.
- **Keine Aquifere:** einfacher und schneller; Höhlen bleiben trocken, weil sie nie bis an Seen heranreichen.
- **Testwelt 640 hoch:** gemessen wird gleich unter der Höchstlast der späteren Welten.

## Meilenstein 10 – Bridge's Inn

Das erste einzigartige Storyuniversum: eine kunterbunte, magische Dorfwelt. Schon mit der Mk I erreichbar (Gewicht 4),
ohne Monster, mit normalem Tag und Nacht.

| Bereich | Inhalt |
|---|---|
| **Welt** | Fluss quer durch die Welt, See mit Insel, Aussichtshügel als Ankunft, Blumenwiesen in Farbthemen, Funkel-, Kirsch- und Azaleenbäume |
| **Hauptdorf** | Wirtshaus **Bridge's Inn** auf der Steinbrücke über den Fluss, Marktplatz mit Brunnen, Magierturm, Sternwarte, alle Berufshäuser |
| **Dörfer** | rund 20 kleine Gleeb-Dörfer mit Brunnen, Kopfsteinwegen und Schwebelaternen; 10 Haustypen, prozedural gebaut |
| **Orte in der Natur** | Steinkreis auf der Seeinsel, Feenringe, Großvater-Funkelbaum, alte Brücke |
| **Gleebs** | kleine Magier mit Namen; 5 Berufe handeln fremde Rohstoffe gegen Sternenstaub; Nachtschwärmer zaubern in den Leuchtpflanzen; Besenflieger |
| **Huhn-Strafe** | wer einen Gleeb schlägt, ist 5 Minuten ein Huhn: kein Abbauen, Setzen, Benutzen, Schlagen; alle sehen ein Huhn |
| **Leuchtpflanzen** | 11 Pflanzen in vielen Farben, leuchten nachts und strahlen auf, wenn man hindurchläuft; Lichtranke, Kräuterbündel; Farbstoffe |
| **Deko** | violette Dachziegel (+ Treppe, Stufe), Fachwerk, buntes Kopfsteinpflaster, Sternglas, Funkelholz, Funkellaub, Schwebelaterne, Feenlicht |
| **Tiere** | Glimmhase (Glimmhaar), Pusteling (Flausch, scherbar), Schimmerfalter (Falterstaub) |
| **Nachts** | Sternschnuppen lassen Sternenstaub fallen, Irrlichter führen zu Fässern mit Schätzen |
| **Neue Items** | Sternenstaub, Sternenbrot, Sternen-Chip (ersetzt die Xenit-Spule im Tempo-Chip), Glimmhaar, Flausch, Falterstaub, 4 Spawn-Eier |
| **Story** | Story-Figuren können mit `"aussehen": "gleeb:<beruf>"` wie Gleebs aussehen |
| **Handbuch** | drei Seiten: Bridge's Inn, Gleebs, Leuchtpflanzen und Dorf-Deko |

### Entscheidungen in Meilenstein 10

- **Alles im eigenen Weltengenerator:** Häuser, Wege und Laternen entstehen direkt mit dem Gelände, Kisten, Betten und
  Gleebs im Spawn-Schritt. Kein Strukturen-System nötig, jeder Chunk weiß aus dem Seed, was auf ihm steht.
- **Häuser erst prozedural:** Später ersetzen selbst gebaute Häuser die prozeduralen; Maße und Türseite stehen in
  `HausTyp`.
- **Gleebs nehmen keinen Schaden:** Statt zu sterben, verwandeln sie Angreifer in Hühner.
- **Sternenstaub als Währung:** kommt aus Sternschnuppen, Handel, Irrlicht-Fässern, Falterstaub und dem
  Universums-Destillator.

## Meilenstein 9 – Story-Gerüst

Geschichten für die einzigartigen Universen: als JSON im Datapack geschrieben, ohne Java. Die Anleitung mit allen
Auslösern und Aktionen steht in [`docs/story.md`](docs/story.md), das Beispiel unter
`data/riftverse/riftverse_story/test_einzigartig/kartograf.json`.

| Bereich | Inhalt |
|---|---|
| **Storylines** | Schritte mit Auslösern, Aktionen und Zieltext; Verzweigungen über Flags und Dialog-Antworten; `/reload` lädt neu |
| **Auslöser** | Ankunft, Bereich, Item, Abgeben, Mob besiegt, Reden, Block, Notiz gelesen, Tag/Nacht, Flag, Antwort |
| **Aktionen** | Notiz, Dialog, Titel, Nachricht, Item, XP, Sound, Flag, Figur, Mob, Blöcke, Schritt, Abschluss |
| **Story-Figur** | Spielermodell mit Skin aus der Datei, unverwundbar, läuft auf Wunsch im Radius herum |
| **Dialog** | schwebt über der Figur, nur für den Spieler im Gespräch; Rechtsklick weiter, Antworten mit 1–4 beim Ansehen; Weggehen beendet ihn |
| **Rift-Tagebuch** | neues Item (Buch + Kupferbarren + Feder, beim ersten Story-Ereignis geschenkt): Geschichten, Ziele, Notizen |
| **Ziel-Anzeige** | oben rechts, Taste J blendet sie ein und aus |
| **Stand** | pro Welt (Standard) oder pro Spieler (`"geltung": "spieler"`), einzelne Flags und Notizen können abweichen; liegt beim Universum und wird mit ihm zurückgesetzt |
| **Fortschritt** | pro Storyline über `"fortschritt"` |
| **Befehle** | `/riftverse story status`, `schritt`, `flag`, `zuruecksetzen`; `/riftverse testwelt` |
| **Testwelt** | `entwicklung.testwelten` (Config) lädt den Prüfstein auch im normalen Spiel |
| **Prüfskript** | `tools/story/pruefen.py` in GitHub Actions: Typen, Sprünge, Figuren, Flags, Notizen, Ids |

### Entscheidungen in Meilenstein 9

- **JSON im Datapack:** Minecraft-Standard, `/reload` ohne Neustart, Modpacks können eigene Geschichten dazulegen.
- **Dialog über der Figur statt eigenem Fenster:** Der Spieler bleibt frei und kann jederzeit gehen. Antworten über 1–4
  nur, solange man die Figur ansieht; sonst bleiben die Tasten Hotbar-Tasten.
- **Rift-Tagebuch statt Handbuchseite:** Das Handbuch ist für alle gleich, das Tagebuch zeigt den eigenen Fortschritt.
  Rezept mit Feder, weil Buch + Kupferbarren schon das Handbuch ist.
- **Story-Stand pro Welt, Schalter „spieler“ schon eingebaut:** Der hybride Ansatz kommt später ohne Umbau.
- **Ohne `weiter` geht es zum nächsten Schritt der Liste:** So lösen Bereich-Auslöser nie in Dauerschleife aus.

## Meilenstein 8 – Gewichtete Sprünge und einzigartige Universen

Erster Meilenstein der neuen Universen (Plan im Dokument „Riftverse – Neue Universen“). Er bringt noch keine neue
Welt, sondern die Grundlage, auf der die Story-Welten (Magisches Dorf, Lumora, Verlassene Minen) aufbauen.

| Bereich | Inhalt |
|---|---|
| **Gewichte** | Zufallssprünge sind gewichtet: T1-Welten 8, T2-Welten 6, Hochgravitation und Spiegelwelt 5, Leere Welt 3. Mk I bleibt bei 33 % pro Welt; mit Mk IV fällt die Leere Welt von 11 % auf 5,5 % |
| **Config** | `universen.gewichte` überschreibt jedes Gewicht (0 = nie Zufallsziel), `universen.anfaengerschutz` (standardmäßig aus) schickt die ersten drei Mk-I-Sprünge in die drei T1-Rohstoffwelten |
| **Einzigartige Universen** | Kennzeichen `einzigartig` an `UniverseType`: immer die Zelle 0,0, nie aufgeräumt, festes Profil (Gelände und Palette fest, keine Modifikatoren) |
| **Ankunft** | Die erste Ankunft eines Spielers ist am szenischen Ankunftspunkt, jede weitere an einer zufälligen sicheren Stelle der Welt |
| **Begrüßung** | Beim ersten Besuch Titel in Gold, „Ein einzigartiges Universum“, Text im Chat, tiefer Klang, Erinnerungskarte und Fortschritt „Etwas zieht dich“; bei jeder Rückkehr einer von vier wechselnden Sätzen |
| **Name statt Code** | Scanner („einzigartig – verändert sich nie“), Koordinatenkarte, Kanone und Universumsprobe zeigen den Namen der Welt |
| **Admin-Befehl** | `/riftverse einzigartig zuruecksetzen <welt> [bestaetigen]` und `/riftverse einzigartig abbrechen <welt>` (Stufe 3) |
| **Handbuch** | Neue Seiten „Wohin führt ein Rift?“ (Chancen-Tabelle, live aus den Gewichten) und „Einzigartige Universen“ |
| **Testwelt** | `test_einzigartig` („Prüfstein“) gibt es nur im Rauchtest und in Entwicklungsstarts (Bedingung `riftverse:entwicklung`) |

### Texte selbst schreiben

Alle Texte der einzigartigen Welten stehen in `assets/riftverse/lang/de_de.json` (und `en_us.json`):

- `universe.riftverse.<welt>` – Name der Welt
- `einzigartig.riftverse.<welt>.erster_besuch` – Chat-Text beim ersten Besuch
- `einzigartig.riftverse.<welt>.rueckkehr.1` bis `.4` – Untertitel bei der Rückkehr, sie wechseln sich ab
- `message.riftverse.einzigartig.untertitel` – „Ein einzigartiges Universum“ (für alle Welten gleich)

Text ändern, neu bauen, fertig; am Code muss dafür nichts geändert werden.

### Entscheidungen in Meilenstein 8

- **Gewichte statt Gleichverteilung:** Mit vielen neuen Welten würden die Rohstoffwelten sonst immer seltener.
- **Anfängerschutz aus:** „Zufall ist King“. Wer ihn will, schaltet ihn in der Config ein.
- **Erste Ankunft szenisch, danach Zufall:** Wegpunkte, die man mit besseren Kanonen speichert, kommen später.
- **Erster Besuch pro Spieler, Story pro Welt:** Jeder wird einmal begrüßt; was in der Welt passiert, gilt für alle.
- **Zurücksetzen beim Serverstart:** Die Region-Dateien sind im laufenden Betrieb offen, deshalb merkt der Befehl das
  Zurücksetzen nur vor.

## Handbuch und Garagen-Akku

Riftverse hat jetzt ein Handbuch im Spiel (GuideME) und einen ersten Speicher ganz ohne Xenit.

| Bereich | Inhalt |
|---|---|
| **Handbuch** | 46 Seiten in acht Kapiteln: Willkommen, Ziele und Wege, Grundlagen, Rohstoffe, Bauteile, Strom, Maschinen, Portale und Universen, Gadgets und Rüstung. Jedes Riftverse-Item hat eine Seite |
| **Rezepte im Buch** | Alle Riftverse-Rezepttypen (Werkbank, alle Maschinen, Fluid-Mixer, Raffinerie) werden direkt aus dem Spiel gezeichnet, mit Dauer, FE/t, Stufe, Hammer, Lötzinn und Nebenprodukten – wie in JEI und EMI |
| **3D-Szenen** | Kabel und Leitungen aller Stufen nebeneinander, Raffinerie, Pendel, Parallelzapfer, Rift-Schmiede, Weltenformer und Eindämmungsring zum Drehen |
| **G halten** | In jedem Tooltip springt G zur passenden Seite (GuideME) |
| **Garagen-Akku** | T0-Speicher: 100.000 FE auf Stufe I aus Zinn-, Kupfer- und Eisenplatten, Redstone und Garagen-Gehäuse; behält die Ladung beim Abbauen |

### So nutzt man es

1. Neue Spieler bekommen das **Riftverse-Handbuch** beim ersten Betreten (abschaltbar: `handbuch.beim_start`).
   Verloren? Buch + Kupferbarren in der normalen Werkbank.
2. Rechtsklick öffnet es an der zuletzt gelesenen Seite. Oben rechts gibt es eine Volltextsuche.
3. Über jedem Item im Inventar **G** gedrückt halten öffnet dessen Seite.

### Entscheidungen

- **Nachschlagewerk statt Tutorial:** Die Startseite zeigt Ziele, die Seite „Ziele und Wege“ stellt für Platten,
  Erz, Strom, Xenit, Reisen und seltene Rohstoffe die verschiedenen Wege nebeneinander. Es gibt keinen festen Pfad;
  welche Reihenfolge man wählt, bleibt dem Spieler überlassen.
- **GuideME steckt in der Riftverse-Jar** (Jar-in-Jar), damit Riftverse allein spielbar bleibt. Ist im Pack eine
  neuere GuideME-Version installiert, nimmt NeoForge diese.
- **Seiten auf Deutsch** als Grundsprache des Guides; eine englische Fassung käme nach `_en_us/`.
- **Rezepte aus dem Anzeigemodell von JEI/EMI** (`compat/RezeptAnsicht`): Fluide stehen als passende Kartusche oder
  Eimer im Slot und mit ihrer Menge im Text.
- **Garagen-Akku statt Xenit in der Energiezelle:** Die Energiezelle (Item) bleibt, wie sie war. Davor kommt ein
  vierter Speicherblock aus Erdmetallen und Redstone, damit die Garage schon Strom puffern kann. Zinn liegt in der
  Bilanz damit bei 499 statt 496 Barren.
- **Prüfskript:** `python3 tools/guide/pruefen.py` stellt sicher, dass jedes Item genau eine Seite hat und alle Ids,
  Rezepte und Links stimmen. Es läuft in GitHub Actions vor dem Build.

### Seiten schreiben

Die Seiten liegen unter `src/main/resources/assets/riftverse/guides/riftverse/handbuch/`. Zum Schreiben im laufenden
Spiel den Client mit `-Dguideme.riftverse.handbuch.sources=<Pfad zu diesem Ordner>` starten: GuideME lädt Änderungen
sofort neu. Neue Items brauchen einen Eintrag in `item_ids` einer Seite, sonst schlägt das Prüfskript fehl.

## Stand: Meilenstein 7 – Feinschliff

Mit Meilenstein 7 kommen Rezeptanzeigen für JEI und EMI, Blockinfos für Jade, neue Config-Optionen und ein
durchgerechnetes Balancing dazu. Alle drei Mods sind optional; Riftverse läuft auch ohne sie.

| Bereich | Inhalt |
|---|---|
| **JEI und EMI** | Eine Kategorie pro Maschine (alle 14 Verarbeitungsmaschinen von der Garagenpresse bis zur Rift-Schmiede), dazu Garagen-Werkbank, Fluid-Mixer und Raffinerie; jede mit ihrem Block als Station. Angezeigt werden Dauer, FE/t, Gesamtenergie, Spannungsstufe, Modus der Walzbank, Kurbel-Ticks, Hammer und Lötzinn, Chancen der Nebenprodukte und beim Präzisions-Montierer die Schrittnummer jedes Slots |
| **Infoseiten** | 59 Seiten für alles ohne eigenes Rezeptfenster: Generatoren, Speicher, Multiblöcke, Sondergeräte aus T3 und T4, Erze mit ihrem Fundort, Kanonen, Werkzeuge, alle Gadgets, Rüstung, Module und Chips |
| **Jade** | Spannungsstufe (was die Maschine verträgt bzw. abgibt), FE bei Blöcken ohne FE-Schnittstelle, Hitze des Resonators, Zivilisationsstufe und Zufriedenheit der Mikrokosmos-Zelle, Fortschritt, eingebaute Chips, KI-Krise und der Zustand jedes Multiblocks samt fehlendem Teil; bei Leitungen Stufe, Verlust und ob sie blank sind. Fluide, Items und FE mit Schnittstelle zeigt Jade selbst |
| **Config** | `energie.kabelverlust` und `welt.zinn_dichte`, `welt.xenit_dichte`, `welt.flux_dichte` (siehe unten) |
| **Zinn** | Genau wie Mekanism: 14 kleine Adern (bis 4 Erz, Y −20 bis 94) und 12 große (bis 9 Erz, Y −32 bis 72) pro Chunk |
| **Xenit** | 2–4 statt 1–2 Adern pro Chunk am Krater, damit eine Stunde Strip-Mining nahe am Krater rund 20–40 Erz bringt |
| **Bilanz** | `tools/balance/bilanz.py` rechnet alle Rezepte bis auf Rohstoffe herunter und vergleicht einen Modell-Durchlauf mit der Tabelle aus dem Design-Dokument |

### Materialbilanz

Modell-Durchlauf wie im Design-Dokument (rund 45 Maschinen, alle Generatoren und Speicher je einmal, gut 200
Leitungen, alle Multiblöcke, Kanone Mk I–IV, vier Rüstungsteile bis „perfektioniert“, 8 Gadgets). In Barren, in
Klammern der Wert aus dem Dokument:

| Bereich | Xenit | Eisen | Kupfer | Zinn | Gold |
|---|---|---|---|---|---|
| Vorher (Meilenstein 6) | 523 | 1.265 | 549 | 684 | 408 |
| **Jetzt** | **445** (490) | **1.165** (1.090) | **516** (520) | **496** (400) | **290** (255) |

Alle fünf Metalle liegen jetzt innerhalb von 25 % des Plans. Alien-Schrott fiel von ~590 auf ~260 (Plan ~300).
Zinn bleibt bewusst etwas über dem Plan: Es steckt wie im Dokument vorgesehen vor allem im Mischmetall der
Labor-Gehäuse. Aufruf: `python3 tools/balance/bilanz.py`, einzelne Teile mit `--baum chrono_speicher`.

### Entscheidungen in Meilenstein 7

- **Gemeinsames Anzeigemodell:** JEI und EMI zeichnen dasselbe Layout aus `compat/RezeptAnsicht`. So sehen beide
  gleich aus, und der Rauchtest prüft auf dem Server, dass jedes Rezept in seine Kategorie passt.
- **Keine eigene Rezeptart für Generatoren:** Generatoren, Speicher und Sondergeräte (Klon-Tank, Mikrokosmos-Zelle,
  Weltenformer …) haben keine festen Ein- und Ausgaben. Sie bekommen Infoseiten statt Kategorien.
- **Jade über JSON:** Der Server baut die Zeilen mit denselben Texten wie die GUI und schickt sie als Text-JSON.
  So muss der Client nichts von Maschinenzuständen wissen.
- **Dichte-Faktoren statt fester Zahlen:** Der Platzierungs-Modifier `riftverse:config_menge` steht vorn in der
  Platzierung und vervielfacht die Adern (0 = aus, 2 = doppelt, Bruchteile per Zufall). Die Krater selbst bleiben
  gleich, nur die Zone ändert sich. Gilt nur für neu erzeugte Chunks.
- **Kabelverlust:** Der Config-Faktor wirkt auf alle Leitungen und kommt zu den Universums-Modifikatoren
  (supraleitend, hochohmig) hinzu. Die Grundwerte aus dem Dokument (Kupfer 0,5 · Flux 1 · Gravitit 2 · Null 0,05 FE
  pro Block) waren schon richtig.
- **Xenit-Dichte:** Bezug ist das Eisen-Band aus Vanilla (10 Adern à 9 Erz im selben Höhenbereich, rund 125 Erz pro
  Stunde Strip-Mining). Mit 1–2 Adern kam man am Krater nur auf gut 12 Xenit pro Stunde, mit 2–4 sind es ~25, bei
  50 Blöcken Abstand ~19. Eine ganze Zone hält rund 1.600 Erz, der Durchlauf braucht ~260.
- **Rezeptmengen:**
  - *Speicher:* Die Xenit-Zelle braucht 4 statt 6 Energiezellen, der Chrono-Speicher 2 statt 4 Flux-Zellen (vorher
    kostete ein Chrono-Speicher ~100 Xenit- und ~115 Zinnbarren).
  - *Isolierfolie:* 1 Polymerfetzen → 2 Folien statt 2 → 1. Jede Isolierschicht kostete sonst 2 Alien-Schrott, bei
    ~200 Schichten im Durchlauf mehr Schrott als alles andere zusammen.
  - *Spulen:* Die Flux-Spule ist halb mit Gold-, halb mit Kupferdraht gewickelt, die Gravitit-Spule nimmt zwei
    Xenit-Stangen statt zwei Golddrähten. Gold lag sonst 50 % über dem Plan.
  - *Null-Hülle:* zusätzlich 2 Xenit- und 2 Stahlplatten pro 4 Stück, damit die großen T4-Hüllen Masse kosten.
  - *Rüstung:* Kalibrier-Satz mit 4 Xenit-Barren, Perfektionierung mit 4 Xenit-Platten (vorher fast ohne Xenit).

## Meilenstein 6 – Gadgets und Rüstung

Mit Meilenstein 6 kommen alle Gadgets, die Multiversal-Rüstung mit 18 Modulen, drei Ausbaustufen und Set-Bonus sowie
die fünf Maschinen-Upgrades dazu.

| Bereich | Inhalt |
|---|---|
| **Gadgets T1** | Einzweck-Drohne (5.000 FE: aufsammeln, reichen oder eine Kiste sortieren; fragt im Leerlauf nach ihrem Lebenssinn), Holo-Köder (2.000 FE pro Einsatz, Mobs greifen 10 s lang das Hologramm an) |
| **Gadgets T2** | Schrumpfstrahler (50.000 FE, 2.000 pro Schuss, 1 → 0,5 → 0,25), Anti-Grav-Granate (Mobs im Radius 6 schweben 8 s), Übersetzer-Halsband (10.000 FE, Tier spricht, sammelt, warnt, kommentiert), Erinnerungsphiole (Ort speichern, trinken bringt zurück), Tarn-Detektor (1.000 FE/s), Multiversal-Multitool Mk I |
| **Gadgets T3/T4** | Zeitstopper (200.000 FE, 40.000 pro Einsatz, Radius 12 für 6 s), Mutagen-Spritze (10 % Fehlmutation mit Sonderbeute), Aufgaben-Box (Helfer baut eine Erzader ab, erntet oder kämpft; nach 5 min zerfällt er), Multitool Mk II (500.000 FE) und Mk III (2 Mio. FE) |
| **Maschinen-Upgrades** | Tempo-, Effizienz-, Parallel-, Transformator- und KI-Chip für alle Verarbeitungsmaschinen ab T1 |
| **Multiversal-Rüstung** | Analyse-Visier (3 Slots, 500.000 FE), Kernmantel (4 Slots, 2 Mio. FE, Brusttank 4.000 mB), Exo-Rahmen (3 Slots, 500.000 FE, +10 % Abbautempo), Gravi-Stiefel (2 Slots, 250.000 FE, kein Fallschaden bis 10 Blöcke); jeweils Rohling, Kalibriert, Perfektioniert |
| **Module** | Helm: Analyse-HUD, Nachtsicht-Linse, Atemfilter, Tarn-Detektor, Universal-Übersetzer · Brust: Energieschild, Not-Portal, Kanonen-Integration, Klon-Link, Gadget-Halterung · Hose: Servo-Verstärker, Sprint-Booster, Gravitationsregler, Schrumpf-Modul · Stiefel: Fall-Dämpfer, Sprungfeder, Phasenschritt, Haftsohlen |
| **Set-Bonus** | „Multiversale Resonanz“: alle vier Teile perfektioniert und ein Universums-Kern im Kernmantel – halber Kanonenverbrauch, Phasenschritt ohne Abklingzeit in fremden Universen |

### So spielt sich Meilenstein 6

1. **Gadgets** baut man je nach Stufe an der Garagen-Werkbank, im Präzisions-Montierer, im Quanten-Lithografen oder
   in der Rift-Schmiede. Alle Akkus sind reines FE und laden in jedem Ladegerät und im Akku-Slot jedes Generators.
2. **Upgrade-Chips:** Rechtsklick mit dem Chip auf eine Maschine baut ihn ein (jede Sorte einmal). Der Tooltip des
   Fortschrittspfeils zeigt, was drinsteckt. Ausbauen: Multitool im Schlüssel-Modus, Schleichen + Rechtsklick.
3. **Rüstung:** den **Rohling** im Präzisions-Montierer (6 Schritte: Graphitplatten, Gravitit-Rahmen,
   Rift-Schaltkreise, Flux-Spulen, ein Teil-Bauteil und Wolle für den Labormantel), **Kalibriert** im
   Quanten-Lithografen (Rohling + 2 Quanten-Schaltkreise + Kalibrier-Satz), **Perfektioniert** in der Rift-Schmiede
   (2 Minuten bei 20.000 FE/t: Kalibriert + 4 Nullmaterie + 2 Multiversal-Prozessoren + Multiversum-Legierung +
   3 Story-Fragmente). Module, Ladung und Brusttank wandern bei jeder Ausbaustufe mit.
4. **Module einbauen:** an der Werkbank Rüstungsteil + Modul. Ausbauen: das Teil allein in die Werkbank, das zuletzt
   eingebaute Modul bleibt im Raster liegen.
5. **Brusttank füllen:** mit angelegtem Kernmantel Schleichen + Rechtsklick mit einer vollen Kartusche. Die Kanone
   tankt zuerst aus dem Brusttank nach, dann aus Kartuschen.
6. **Tasten** (änderbar): H Tarn-Detektor, B Kanonen-Integration (Schleichen: nach Hause), Z und X Gadget 1 und 2,
   G Gravitationsregler (aus → 50 % → 100 % → 200 %), N Schrumpf-Modul. Phasenschritt: in der Luft noch einmal springen.

### Gadgets im Einzelnen

- **Einzweck-Drohne:** Schleichen + Rechtsklick in die Luft wechselt die Aufgabe. *Aufsammeln:* Rechtsklick schaltet
  ein, sie holt alles im Umkreis von 8 Blöcken (2 FE/t). *Reichen:* Rechtsklick auf einen Spieler gibt ihm den Stapel
  aus deiner Zweithand, Schleichen + Rechtsklick auf eine Kiste legt ihn hinein. *Sortieren:* Schleichen + Rechtsklick
  auf eine Kiste fasst Stapel zusammen und sortiert sie nach Namen.
- **Übersetzer-Halsband:** auf ein eigenes gezähmtes Tier. Es spricht in Sprechblasen und im Chat, sammelt
  Gegenstände in seiner Nähe für dich ein, warnt vor Feinden in deiner Nähe und kommentiert die Lage (auch passend zum
  Universum). 2 FE pro Sekunde; Schleichen + Rechtsklick mit leerer Hand nimmt das Halsband ab.
- **Multitool:** Bohrer (Spitzhacke, Schaufel, Axt und Hacke in einem; Eisen-, Diamant-, Netherit-Stufe; 50 FE pro
  Block), Schlüssel (dreht Riftverse-Maschinen; Schleichen baut erst die Chips, dann die Maschine mit Inhalt ab),
  Scanner (wie der Universums-Scanner).
- **Aufgaben-Box:** Rechtsklick auf ein Erz – der Helfer baut die ganze zusammenhängende Ader ab (bis 64 Blöcke);
  auf ein Feld – er erntet reife Pflanzen im Umkreis von 8 Blöcken und sät neu; in die Luft – er kämpft gegen Feinde
  in deiner Nähe. Die letzte Viertelminute ist er rot und raucht, dann zerfällt er in einer Explosion ohne Blockschaden.

### Entscheidungen in Meilenstein 6

- **Rüstung ohne Haltbarkeit:** Die Multiversal-Rüstung lebt von FE. Jedes Teil hat einen eigenen Speicher; was
  leer ist, zieht aus dem Kernmantel nach. Laufende Kosten werden einmal pro Sekunde abgebucht.
- **„8 Montageschritte“ sind 6:** Der Präzisions-Montierer hat sechs Eingänge, deshalb hat der Rohling sechs Schritte.
- **Kalibrier-Satz und Multiversum-Legierung:** Der Quanten-Lithograf hat nur drei Eingänge. Das „Material aus drei
  Universumstypen“ (Fluxkristall, Säuregel, Chronoglas) und das Story-Fragment stecken deshalb im Kalibrier-Satz aus
  dem Montierer. Für die Perfektionierung bündelt die Multiversum-Legierung sechs Universumstypen.
- **Universums-Kern** belegt einen Platz im perfektionierten Kernmantel; er braucht Material aus allen Typen samt der
  Leeren Welt.
- **Atemschutz:** Das Atemfilter-Modul schützt ganz vor giftiger Luft. Jeder andere Helm schützt weiterhin, nutzt sich
  dabei aber ab (1 Haltbarkeit pro Sekunde), damit die toxische Welt in T1 spielbar bleibt.
- **Gravitationsregler** ersetzt die Schwerkraft des Universums (samt Fallschaden ab 200 %), statt sie zu verrechnen.
- **Klon-Link:** Der Klon-Tank bringt das Inventar schon immer mit; mit dem Klon-Link bleibt zusätzlich die Erfahrung
  erhalten, statt als Kugeln liegen zu bleiben.
- **Gadget-Halterung:** Die Tasten lösen das erste und zweite Gadget im Inventar aus, als läge es in der Hand.
  Gadgets, die man halten muss (Erinnerungsphiole trinken), gehen so nicht.
- **Universal-Übersetzer und Story-Hinweise** wirken erst, wenn es Alien-NPCs und Story-Arcs gibt; Modul und
  Set-Bonus sind schon da.
- **Tarn-Detektor:** Aufgedeckte Wesen leuchten für alle Spieler, nicht nur für den Träger.
- **Upgrades:** Jede Chip-Sorte passt einmal in eine Maschine. Chips gibt es für alle Verarbeitungsmaschinen ab T1
  (auch die Rift-Schmiede), nicht für die Sondergeräte aus T3 und T4 und nicht für handbetriebene T0-Maschinen.
  Der KI-Chip pausiert im Schnitt alle zwei Minuten Arbeitszeit für 5 Sekunden.
- **Garagen-Raumgleiter** (im Dokument optional) bleibt für später, wenn klar ist, ob Create Aeronautics ins Pack kommt.

## Meilenstein 5 – T4 Weltenformer

Mit dem Weltenformer kommen Stufe IV mit der Null-Leitung, die Rift-Schmiede, der Weltenformer, der Singularitätskern,
die Portal-Kanone Mk IV, die Leere Welt und gezüchtete Universen dazu.

| Bereich | Inhalt |
|---|---|
| **Stufe IV** | Null-Leitung (4 px, sicher ohne Hülle, 0,05 FE Verlust pro Block, unbegrenzte Paketgröße) aus Nullmaterie-Faser |
| **Gehäuse** | Null-Hülle für den Weltenformer-Ring (ohne Nullmaterie), Null-Gehäuse (mit Nullmaterie-Faser), Eindämmungsring |
| **Rift-Schmiede** | Multiblock 5 × 5 × 5, 20.000 FE/t auf Stufe IV, sechs Eingänge: Multiversal-Prozessor, Singularitätslinse, Null-Hülle, alles aus Nullmaterie und die Kanone Mk IV |
| **Weltenformer** | Ring 7 × 7 × 3, 40.000 FE/t + Portalfluid-Konzentrat; macht Weltenformer-Essenz oder züchtet ein Universum nach Wahl |
| **Singularitätskern** | 100.000 FE/t auf Stufe IV, frisst 64 Items pro Sekunde; hungrig wächst er und frisst seine Umgebung; Notabschaltung per Knopf oder Redstone; der Eindämmungsring (5 × 5 × 5) schaltet ihn stattdessen sicher ab |
| **Zwischenprodukte (T4-Leitern)** | Multiversal-Prozessor, Singularitätslinse, Null-Spule, Weltenformer-Essenz, Null-Gehäuse, Null-Leitung; dazu Nullmaterie-Faser und Nullmaterie-Kern |
| **Kanone Mk IV** | Aus der Rift-Schmiede: Mk III, Multiversal-Prozessor, Singularitätslinse, Nullmaterie-Kern, 3 Story-Fragmente; nur Weltenformer-Essenz, 25 mB pro Schuss; erreicht die Leere Welt und gezüchtete Universen |
| **Leere Welt** | Ewige Sternennacht, fast keine Blöcke, schwebende Kerne aus Leerstein; seltene Nullkerne mit Nullmaterie-Erz, bewacht von Plagegeistern; die Leere frisst Licht, Betten explodieren, kein Klon-Tank |
| **Gezüchtete Universen** | Landschaft, Rohstoffe, Schwerkraft (0,3 / 1 / 2,5 g) und Gefahren (an/aus) frei gewählt; erreichbar nur über die Koordinatenkarte des Weltenformers |

### So spielt sich Meilenstein 5

1. Die **Rift-Schmiede** baut man noch aus T3-Teilen: Steuerblock (Werkbank: Quanten-Schaltkreise, Kanonenkern,
   Graphit-Gehäuse, Amboss, Gravitit-Spulen, Chrono-Linse) vorne in der Mitte eines Bodens aus 5 × 5 Graphit-Hülle,
   vier Eckpfosten (3 hoch) und ein Deckelrahmen aus Graphit-Hülle. In der Mitte steht ein Amboss, darüber bleibt Luft.
   Strom bis zur Null-Leitung: ein Parallelzapfer direkt am Steuerblock oder ein Umspanner III ↔ IV davor.
2. In der Schmiede **Multiversal-Prozessoren**, **Singularitätslinsen** und **Null-Hülle** (4 Graphit-Hülle +
   Gravitit + 2 Obsidian → 4) machen.
3. Den **Weltenformer** bauen: Steuerblock vorne in der Mitte eines Rings aus 7 × 7 Null-Hülle, darüber eine Lage mit
   Null-Hülle an den Ecken und Glas an den Seiten, oben wieder ein Ring aus Null-Hülle. Innen bleibt alles frei.
4. Im Modus **Essenz**: leere Kartusche + Inversionssplitter + 2.000 mB Konzentrat → **Weltenformer-Essenz**.
   Mit Essenz springt die **Kanone Mk III** zufällig auch in die **Leere Welt**.
5. In der Leeren Welt die **Nullkerne** suchen (weinender Obsidian auf der Oberseite), die Plagegeister besiegen und das
   **Nullmaterie-Erz** mit einer Diamantspitzhacke abbauen.
6. In der Schmiede Nullmaterie zu **Nullmaterie-Faser** (→ Null-Leitung, Null-Spule, Null-Gehäuse) und zum
   **Nullmaterie-Kern** verarbeiten, dann die **Kanone Mk IV** schmieden.
7. Im Modus **Welt**: zwei Universumsproben (links die Landschaft, rechts die Rohstoffe), Schwerkraft und Gefahren an
   den Knöpfen wählen, Papier einlegen – nach einer Minute kommt die **Koordinatenkarte** eines neuen Universums heraus.
   Mit Karte in der anderen Hand bringt die Mk IV einen dorthin.
8. Den **Singularitätskern** (Null-Spulen, Nullmaterie-Kern, Singularitätslinsen, Null-Gehäuse, Multiversal-Prozessor)
   zünden und füttern – 64 beliebige Items pro Sekunde, am besten über Rohre. Wer sich nicht traut, baut den
   **Eindämmungsring** drumherum.

### T4-Geräte

- **Weltenformer:** Slots von links: Probe Landschaft, Probe Rohstoffe, leere Kartusche oder Papier, Inversionssplitter,
  Ausgang; rechts Konzentrat-Kartusche rein und leere Kartusche raus (Rohre füllen Konzentrat direkt in den Tank,
  16.000 mB). Die Proben bleiben liegen. Proben aus gezüchteten Universen geben deren Wahl weiter; die Leere Welt taugt
  nicht als Vorlage. Im Ring schwebt ein Partikel-Planet in den Farben der Landschaft, plattgedrückt bei 2,5 g.
- **Singularitätskern:** neun Futterslots, Akku-Slot wird geladen. Zu wenig Futter heißt anteilig weniger Strom. Nach
  5 Sekunden Hunger wächst er alle 10 Sekunden eine Stufe (bis 6): Er saugt Gegenstände, Mobs und Spieler an, verletzt
  alles direkt am Kern und frisst Blöcke im Umkreis von 1 + Stufe (keine Maschinen, keine Kisten, nichts
  Unzerstörbares). Gefressenes zählt als Futter. Die Notabschaltung (Knopf oder Redstone-Signal) hält ihn sofort an
  und setzt das Wachstum zurück; danach kühlt er eine Minute ab.
- **Eindämmungsring:** drei Ringe wie bei einem Kreiselkompass, jeder der Rand eines 5 × 5-Quadrats durch den Kern
  (waagerecht, Nord-Süd, Ost-West; 42 Blöcke). Steht der Ring, schaltet der Kern nach 5 Sekunden Hunger sicher ab.

### Entscheidungen in Meilenstein 5

- **Henne-Ei-Problem wie in Meilenstein 3 und 4:** Die Mk IV braucht Nullmaterie aus der Leeren Welt. Deshalb kommen
  Rift-Schmiede und Weltenformer ohne Nullmaterie aus (Graphit-Hülle, Null-Hülle aus Graphit, Gravitit und Obsidian),
  und mit **Weltenformer-Essenz** springt die Mk III zufällig in die Leere Welt.
- **Kanonen-Fluide:** Jede Kanone nimmt ihr Fluid und das nächsthöhere: Mk I roh und stabil, Mk II stabil und Konzentrat,
  Mk III Konzentrat und Essenz, Mk IV nur Essenz.
- **Weltenformer-Essenz gibt es nur in Kartuschen,** nicht als eigenes Fluid in Rohren (sie entsteht direkt in der
  Kartusche).
- **Gezüchtete Universen** liegen in einer eigenen Dimension. Ihre Wahl steckt in der Zellnummer, deshalb braucht der
  Weltengenerator keine Speicherdaten und das Aufräumen funktioniert wie überall. Pro Kombination gibt es 50 Universen;
  danach landet man wieder in einem schon gezüchteten. Zufallssprünge führen nie in ein gezüchtetes Universum.
- **Was eine Landschaft mitbringt:** Gelände, Gestein, Deko, Biom, Nachwachsen (organisch), Kristallknospen und – wenn
  „Gefahr: an“ – Giftluft, Säureregen, Resonanz und Doppelgänger. Nicht übertragen werden die Effekte, die an der
  Dimension hängen: vertauschte Tageszeit der Spiegelwelt, 4× Zufallsticks und Zeitverzerrungen der
  Zeitdilatationswelt. Die Schwerkraft kommt immer vom Knopf, Fallschaden 3× ab 2,5 g.
- **Leere Welt:** Die Leere frisst Licht – was ein Spieler dort an Licht setzt, verschwindet nach 5 Sekunden (Riftverse-
  Maschinen ausgenommen). „Kein Respawn-Anker“ heißt: Betten explodieren und ein Klon-Tank lässt sich dort nicht
  aufstellen. Die Rifts landen auf einem großen Ankunftskern in der Zellmitte.
- **Nullmaterie ist selten:** 4–7 Erz pro Nullkern, ein Erz gibt genau eine Nullmaterie (kein Glück). Wächter sind
  Plagegeister aus einem Spawner in der Kammer des Kerns – sie fliegen und kommen durch Wände. Der
  Universums-Destillator holt aus der Leere nur Leerstein und Obsidian.
- **Rift-Schmiede-Hülle:** Die Schmiede nutzt Graphit-Hülle, damit sie vor der ersten Nullmaterie steht; Null-Schwarz
  bleibt dem Weltenformer.
- **Singularitätskern:** Die Notabschaltung ist sicher, kostet aber eine Minute Abkühlzeit. Gefährlich ist nur ein
  hungriger Kern ohne Ring.

## Meilenstein 4 – T3 Multiversum-Industrie

Mit der Multiversum-Industrie kommen Stufe III, alle T3-Maschinen und -Generatoren, der Chrono-Speicher, die
Portal-Kanone Mk III, zwei neue Universumstypen und ein Ersatz für die Story-Fragmente dazu.

| Bereich | Inhalt |
|---|---|
| **Stufe III** | Gravitit-Leitung blank (6 px, starker Schlag), isoliert (8 px, Schlag) und doppelt isoliert (10 px, sicher); 2 FE Verlust pro Block, verträgt 8.192 FE/t. Umspanner II ↔ III und III ↔ IV |
| **Chrono-Speicher** | 256 Mio. FE, Stufe III; lädt 2.048 FE/t und gibt 8.192 FE/t ab (4× schneller); behält die Ladung beim Abbauen; Speicher, die sich berühren, bilden einen Verbund |
| **Gehäuse** | Graphit-Gehäuse (Graphitplatten und Gravitit-Rahmen um ein Labor-Gehäuse) für alle T3-Geräte, Graphit-Hülle für den Parallelzapfer |
| **T3-Maschinen** | Quanten-Lithograf (1.200 FE/t), Materie-Rekonfigurator (2.000 FE/t + 50 mB Portalfluid), Klon-Tank (1.500 FE/t, 50 FE/t Erhalt), Universums-Destillator (3.500 FE/t), Rift-Kabelknoten (100 FE/t Grundlast, 5 % Verlust, Stufe IV) |
| **T3-Generatoren** | Mikrokosmos-Zelle (2.000–8.000 FE/t, Stufe III), Parallelzapfer (Multiblock 3 × 3 × 3, 10.000 FE/t, **Stufe IV**, 5 mB Portalfluid pro Tick) |
| **Zwischenprodukte** | Quanten-Schaltkreis, Chrono-Linse, Gravitit-Spule, Gravitit-Rahmen, Graphitplatte, Fragment-Replik |
| **Portalfluid-Konzentrat** | Aus der Raffinerie (1.000 mB Roh-Portalfluid + Chronoglas-Scheibe + Flux-Stabilisator → 500 mB), in Konzentrat-Kartuschen |
| **Kanone Mk III** | Montiert in 6 Schritten aus Mk II, 2 Quanten-Schaltkreisen, Gravitit-Rahmen, Inversionssplitter, Chrono-Linse und einem Story-Fragment; nur Konzentrat, 50 mB pro Schuss; merkt sich 8 Ziele, öffnet Kurzstrecken-Portale in derselben Welt |
| **Universen** | Hochgravitationswelt (2,5 g, plattgedrückte Ebenen, kaum Sprünge, Fallschaden 3×, Gravitit-Erz), Spiegelwelt (Tag und Nacht vertauscht, an der Mittelachse gespiegeltes Gelände, Spiegelkristall mit Inversionssplittern, Doppelgänger) |
| **Story-Fragmente** | Rezepte fragen das Tag `riftverse:story_fragmente` ab; bis zum Story-Modus füllt es die **Fragment-Replik** aus dem Quanten-Lithografen |

### So spielt sich Meilenstein 4

1. In der **Raffinerie** Roh-Portalfluid mit Chronoglas-Scheibe und Flux-Stabilisator zu **Portalfluid-Konzentrat**
   verdichten und Konzentrat-Kartuschen füllen.
2. Mit Konzentrat springt die **Kanone Mk II** zufällig auch in die T3-Welten. In der **Hochgravitationswelt**
   Gravitit-Erz mit einer Diamantspitzhacke abbauen, in der **Spiegelwelt** Spiegelkristall (gibt Inversionssplitter).
3. In der **Gravitationspresse** Gravitit zu **Gravitit-Rahmen** und Kohleblöcke zu **Graphitplatten** pressen,
   daraus **Graphit-Gehäuse** bauen.
4. Zuerst den **Quanten-Lithografen** bauen – er kommt mit Rift-Schaltkreisen aus und macht die
   **Quanten-Schaltkreise** (Rift-Schaltkreis + Chronoglas-Scheibe + 2 Golddraht) und **Chrono-Linsen**.
5. **Gravitit-Leitungen** legen und mit einem **Umspanner II ↔ III** an das Labor-Netz hängen.
6. **Fragment-Replik** im Lithografen (2 Inversionssplitter + Chronoglas-Scheibe + Nährserum), dann die
   **Kanone Mk III** im Präzisions-Montierer: Slot 1 Mk II, Slot 2 zwei Quanten-Schaltkreise, Slot 3 Gravitit-Rahmen,
   Slot 4 Inversionssplitter, Slot 5 Chrono-Linse, Slot 6 Fragment-Replik.
7. Mit Koordinatenkarte in der anderen Hand schießen: Die Mk III merkt sich das Ziel. **Taste V** wechselt zwischen
   Zufall, Kurzstrecke und den gespeicherten Zielen, **Schleichen + V** löscht das gewählte Ziel.

### T3-Geräte

- **Materie-Rekonfigurator:** Material in Slot 1, Musterstück in Slot 2 (wird nicht verbraucht), stabile oder
  Konzentrat-Kartusche rechts. Umgebaut wird nur innerhalb einer Wertstufe (`riftverse:wertstufe/*`): Erdmetalle
  (Eisen, Kupfer, Zinn), Rohstoffe der T1-, T2- und T3-Universen.
- **Klon-Tank:** zwei Blöcke hoch; wer ihn aufstellt, dem gehört er (Schleichen + Rechtsklick bindet ihn neu).
  Ein Klon braucht 16 Biomasse-Pulpe und 4 Nährserum und wächst 2 Minuten. Stirbt der Besitzer, wacht er vor dem Tank
  im Klon auf und hat alles dabei, was er bei sich trug; der Tank ist danach leer. Ohne 50 FE/t stirbt der Klon ab.
- **Universums-Destillator:** gefüllte Universumsprobe hinein, heraus kommt die Ressource ihres Typs (Schrott, Fluxkristall,
  Säuregel, Schwebstein, Chronoglas-Sand, Biomasse, Gravitit, Inversionssplitter). Eine Probe hält 16 Durchläufe.
- **Rift-Kabelknoten:** werden paarweise gebaut. Kopplungskarte erst an den sendenden, dann an den empfangenden Knoten
  halten; Rechtsklick zeigt den Zustand, Schleichen + Rechtsklick tauscht die Rollen. Trichter und Rohre füllen den
  Sender (Items, Fluids), Strom kommt über Leitungen. Der Empfänger gibt alles wieder heraus, Strom mit **Stufe IV**.
  Beide Knoten halten ihren Chunk geladen; ein Universum mit Kabelknoten wird nie zurückgesetzt.
- **Mikrokosmos-Zelle:** Die Bewohner essen alle 10 Sekunden so viel Nahrung, wie ihre Stufe hoch ist, und verbauen alle
  20 Sekunden Material (Barren, Platten, Bretter, Ziegel, Glas). Der Knopf „Abzug“ (25–100 %) regelt, wie viel Strom man
  abzweigt. Bei 90 % Zufriedenheit steigt die Zivilisation eine Stufe (bis 4 = 8.000 FE/t), bei 0 % wird gestreikt.
- **Parallelzapfer (3 × 3 × 3):** Boden aus Graphit-Hülle mit dem Steuerblock vorne in der Mitte, darüber vier
  Eckpfosten aus Graphit-Hülle, darauf vier Blitzableiter. Über dem Steuerblock in der Mitte bleibt Luft – dort öffnet
  sich der Riss. Jede Quelle hält 3–5 Stunden, dann „Neu ausrichten“ (1 Minute). Manchmal bemerkt die andere Seite den
  Diebstahl: Wächter kommen durch den Riss, der Zapfer setzt 30 Sekunden aus.

### Entscheidungen in Meilenstein 4

- **Henne-Ei-Problem wie in Meilenstein 3:** Mk III braucht Material aus T3-Welten. Deshalb springt die Mk II mit
  **Portalfluid-Konzentrat** zufällig auch dorthin; gezielt geht es erst mit Mk III. Konzentrat entsteht in der T2-Raffinerie.
- **Kanonen-Fluide:** Mk I nimmt Roh- und stabiles Portalfluid, Mk II stabiles Fluid und Konzentrat, Mk III nur Konzentrat.
  Geladen wird die erste passende Kartusche im Inventar.
- **Kanone Mk III:** Zur Liste aus dem Dokument kommt die **Chrono-Linse** (Linsen-Leiter T3). Kurzstrecken-Portale
  reichen 96 Blöcke weit und kosten einen normalen Schuss. Sind alle 8 Plätze belegt, fliegt das älteste Ziel raus.
- **Story-Fragmente:** Die Fragment-Replik füllt das Tag `riftverse:story_fragmente`, bis Story-Modus und Grindweg kommen.
- **Stufe IV ohne Leitung:** Die Null-Leitung kam erst in Meilenstein 5. Bis dahin sitzt der Parallelzapfer (und der
  empfangende Kabelknoten) direkt an der Front eines Umspanners III ↔ IV; jede Gravitit-Leitung dazwischen schmilzt.
- **Chrono-Speicher als Verbund statt Hülle:** Speicher, die sich berühren, gleichen ihre Ladung jeden Tick aus und
  wirken wie ein großer Speicher (bis 9 × 9 × 9). So zählt jeder Speicher mit, ohne eigene Multiblock-Hülle.
- **Universums-Destillator ist ein Einzelblock** (offene Frage im Dokument).
- **Konzentrat im Tank:** Rekonfigurator und Parallelzapfer nehmen stabiles Portalfluid und Konzentrat; Konzentrat zählt doppelt.
- **Hochgravitation:** Mit 2,5 g springt man nur noch gut einen halben Block hoch. Über einen vollen Block kommt man
  nur mit selbst gesetzten Stufen (halben Blöcken), die man mit der normalen Schritthöhe hochläuft. Das gilt auch für
  Mobs. Das Gelände ist plattgedrückt.
- **Spiegelwelt:** Alle Dimensionen teilen sich die Tageszeit der Overworld. Ein kleiner Mixin verschiebt sie für den
  Dimensionstyp der Spiegelwelt um einen halben Tag (Himmel, Licht und Mob-Spawns passen dazu). Das Gelände ist an der
  Nord-Süd-Achse durch die Mitte des Universums gespiegelt. Doppelgänger sind Wüstenzombies mit einer Kopie deiner
  Ausrüstung, die nichts fallen lassen.
- **Graphitplatte:** Der Graphit fürs T3-Gehäuse entsteht in der Gravitationspresse aus einem Kohleblock (2 Platten).

## Meilenstein 3 – T2 Rift-Labor

Mit dem Rift-Labor kommen Stufe II, die sechs T2-Maschinen, vier neue Generatoren, drei neue Universumstypen
und die Portal-Kanone Mk II mit Koordinatenkarten dazu.

| Bereich | Inhalt |
|---|---|
| **Stufe II** | Flux-Leitung (blank mit Schlag, isoliert, färbbar; 1 FE Verlust pro Block, verträgt 1.024 FE/t), Umspanner I ↔ II (Front = Hochspannung, Redstone schaltet von herunter- auf hochspannen) |
| **Flux-Zelle** | 16 Mio. FE, Stufe II, Füllstand als leuchtendes Kristallband, behält die Ladung beim Abbauen |
| **Gehäuse** | Labor-Gehäuse (Verbundplatten um ein Xenit-Gehäuse) für alle T2-Maschinen, Labor-Hülle für die Multiblöcke |
| **T2-Maschinen** | Präzisions-Montierer (sequenzielle Montage, die Reihenfolge der Slots zählt), Quantenzentrifuge, Gravitationspresse, Dimensions-Scanner, Chrono-Beschleuniger (2× / 4× / 8×), Portalfluid-Raffinerie (Multiblock 3 × 3 × 4) |
| **Generatoren** | Biomasse-Kessel (T1, 80 FE/t, Nährserum als Nebenprodukt), Zeitschleifen-Solarpanel (120 FE/t, Lichtschuld), Fluxkristall-Resonator (wachsendes Raster wie ein IC2-Reaktor, Hitze, Wasserkühlung), Gravitations-Pendel (Multiblock 3 × 5 × 3, 400 FE/t, Gravitation zählt) |
| **Zwischenprodukte** | Verbundplatte, Flux-Spule, Rift-Schaltkreis, Stabilisierte Linse, Kanonenkern, Chronoglas-Griff, Antigrav-Platte, Ätzlösung, Toxinrest, Flux-Stabilisator, Nährserum |
| **Stabilisiertes Portalfluid** | Aus der Raffinerie (Roh-Portalfluid + Säuregel + Fluxstaub), zerfällt nicht mehr, kommt in stabile Kartuschen |
| **Kanone Mk II** | Montiert in 5 Schritten aus Mk I, Kanonenkern, Chronoglas-Griff, 2 Verbundplatten und Flux-Spule; nur stabiles Fluid, 100 mB pro Schuss; Koordinatenkarte in der anderen Hand = gezielter Sprung |
| **Universen** | Niedriggravitationswelt (0,3 g, Schwebeinseln über dem Nichts, Schwebstein), Zeitdilatationswelt (4× Zufallsticks, Chronoglas-Sand fällt in Zeitlupe, Zeitverzerrungen), organische Welt (Biomasse, Blöcke wachsen nach, fressende Flora) |

### So spielt sich Meilenstein 3

1. **Verbundplatten** in der Garagenpresse pressen (Mischmetall + Xenit-Staub + Fluxstaub), daraus **Labor-Gehäuse** bauen.
2. Zuerst **Präzisions-Montierer** und **Quantenzentrifuge** bauen – sie kommen mit Basis-Schaltkreisen aus.
   Die Zentrifuge macht aus Säuregel **Ätzlösung**, der Montierer daraus **Rift-Schaltkreise**
   (Slot 1 Basis-Schaltkreis, Slot 2 zwei Golddrähte, Slot 3 Ätzlösung, Slot 4 Fluxstaub).
3. **Flux-Leitungen** und einen **Umspanner** legen: Stufe-II-Generatoren grillen sonst die T1-Maschinen.
4. Die **Portalfluid-Raffinerie** als Multiblock aufbauen (siehe unten) und mit Roh-Portalfluid aus Kartuschen
   oder per Rohr direkt aus dem Fluid-Mixer füttern. Sie füllt **stabile Kartuschen**.
5. Mit stabilem Fluid springt die **Kanone Mk I** zufällig auch in die drei T2-Welten: dort Schwebstein,
   Chronoglas-Sand und Biomasse holen.
6. **Antigrav-Platten** in der Gravitationspresse, **Chronoglas-Scheiben** in der Xenit-Schmelze,
   **Flux-Stabilisator** in der Zentrifuge, dann **Stabilisierte Linse**, **Kanonenkern** und **Kanone Mk II** im Montierer.
7. **Universumsprobe** in einem Universum füllen, im **Dimensions-Scanner** mit Papier zur **Koordinatenkarte**
   machen und mit der Mk II gezielt zurückspringen.

### Multiblöcke

Der Steuerblock sitzt unten in der Mitte der Vorderseite, der Bau geht 3 Blöcke breit und 3 tief nach hinten.
Ein Rechtsklick auf den Steuerblock nennt das erste fehlende Teil mit Koordinaten.

- **Portalfluid-Raffinerie (3 × 3 × 4):** Boden und Deckel ganz aus Labor-Hülle; in den zwei Lagen dazwischen
  Labor-Hülle an den vier Ecken, Glas an den vier Seitenmitten, die Mitte bleibt frei.
- **Gravitations-Pendel (3 × 5 × 3):** Boden und Deckel aus Labor-Hülle, vier Eckpfosten aus Labor-Hülle
  (3 hoch), in der Mitte auf halber Höhe der Schwebstein-Kern.
- **Fluxkristall-Resonator:** Kern mit 3 Spalten à 3 Plätzen, jede angrenzende Resonator-Kammer (bis 6) gibt eine
  Spalte dazu. Stäbe schwingen mit ihren Nachbarn (20 FE/t pro Puls, 4 Hitze pro Puls), Kühlkörper führen 12 Hitze/t ab,
  Wasser bringt 1,5-fache Leistung. Bei 10.000 Hitze explodiert der Kristall; Redstone schaltet ab.

### Entscheidungen in Meilenstein 3

- **Henne-Ei-Problem gelöst:** Kanone Mk II braucht Material aus T2-Welten, die laut Dokument erst Mk II erreicht.
  Deshalb springt die Mk I mit **stabilisiertem Portalfluid** zufällig auch in die T2-Typen; gezielt geht es erst
  mit Mk II. Die Raffinerie lässt sich komplett aus T1-Material bauen.
- **Stabilisator als Kompat-Tag:** Die Stabilisierte Linse fragt `riftverse:compat/stabilisator` ab. Ohne Pack steht
  dort der Flux-Stabilisator (Quantenzentrifuge: Fluxkristall + Säuregel), im Pack kann KubeJS den Source-Gem eintragen.
- **Umspanner:** spannt herunter bis zu 4 Pakete à 128 FE/t pro Tick, hoch ein Paket à 1.024 FE/t. Die Seiten haben
  im Netz feste Rollen, Strom fließt also nie „rückwärts“ durch.
- **Präzisions-Montierer:** Die Schritte sind die Slots in fester Reihenfolge (oben links beginnend); die GUI zeigt
  den aktuellen Schritt. Verbraucht wird alles am Ende, abgebrochene Montagen verlieren nichts.
- **Chrono-Beschleuniger:** Die Rückseite zeigt zur Maschine, Rechtsklick wechselt die Stufe. Generatoren lassen sich
  nicht beschleunigen, Pflanzen schon. Er hat keine GUI und deshalb keinen Akku-Slot.
- **Labor-Hülle statt Labor-Gehäuse** in den Multiblöcken, weil 25–29 Labor-Gehäuse pro Bau zu teuer wären.
- **Schwebeinseln:** Um jede Zellmitte liegt eine große Heimatinsel, auf der die Rifts landen; der Rest sind
  verstreute Inseln über dem Nichts.
- **Zeitdilatation:** Drei zusätzliche Runden Zufallsticks rund um jeden Spieler (Radius 3 Chunks). Etwa alle
  anderthalb Minuten springen Spieler und Kreaturen in der Nähe auf ihre Position von vor bis zu fünf Sekunden zurück.
- **Organische Welt:** Nur Geländeblöcke (Tag `riftverse:waechst_nach`) wachsen nach 1–2 Minuten nach, die Liste
  übersteht einen Neustart.

## Meilenstein 2 – Spielbarer Prototyp

Ab jetzt lässt sich Riftverse im Überleben von der Garage bis zum ersten Sprung durchspielen.

| Bereich | Inhalt |
|---|---|
| **Meteoritenkrater** | Alle 900–1.100 Blöcke ein Krater in der Overworld (alle Biome außer Flüssen, im Ozean versunken am Meeresgrund): Schüssel mit Auswurfwall, 8–12 sichtbare Xenit-Erze, Meteoritenkern in der Mitte, darunter eine trichterförmige Einschlagsader aus 20–30 Erz |
| **Xenit-Zone** | Xenit-Erz im Eisen-Band (Y −24 bis 56) rund um jeden Krater; Dichte fällt linear von 100 % am Krater auf 0 bei 200 Blöcken |
| **Meteoritenpeiler** | Kompass, dessen Nadel zum nächsten Krater zeigt und in der Xenit-Zone grün wird |
| **Neue Rohstoffe** | Fluxkristall-Erz (Overworld unter Y 0, selten), Alien-Wracks mit Schrotthaufen (Overworld selten), Meteoritenkern |
| **Restliche T1-Maschinen** | Xenit-Schmelze (Xenit-Staub → Barren), Platinen-Ätzer (→ Basis-Schaltkreis), Kristall-Schleifer (Fluxkristall → Fluxlinse + Fluxstaub), Recycler (Alien-Schrott → Polymerfetzen, Drähte, Federn, Mini-Motoren), Fluid-Mixer (Fluxstaub + Wasser → Roh-Portalfluid) |
| **Xenit-Zelle** | Akku mit 1 Mio. FE auf Stufe I; behält ihre Ladung beim Abbauen, lädt und entlädt Items |
| **Portal-Kanone Mk I** | Rein zufällige Sprünge in die drei T1-Universumstypen, 250 mB Roh-Portalfluid pro Schuss aus Fluid-Kartuschen (1.000 mB = 4 Schüsse); Rückkehr zum Heimanker mit Taste R oder Schleichen + Rechtsklick |
| **Roh-Portalfluid** | Zerfällt 10 Minuten nach der Herstellung, im Tank wie in der Kartusche |
| **Universen** | Schrottwelt (Nebel, Müllberge, Wrackfelder mit Xenit, Schrott-Golems), Kristallwelt (immer hell, Fluxkristall-Cluster wachsen nach, Sprinten lässt sie zerspringen), toxische Welt (Gift ohne Helm, Säureseen mit Säuregel, Säureregen frisst Rüstung). Jedes Universum würfelt 1–3 Modifikatoren |
| **Rift-Anker und Aufräumen** | Universen ohne Bauten und ohne Rift-Anker, die 10 Ingame-Tage nicht besucht wurden, werden beim Serverstart zurückgesetzt; der Universums-Scanner zeigt den Zustand |
| **Prototyp** | Quantenerz, alte Rift-Kanone und Quanten-Maschinen sind entfernt. Bosse und Story-Generator bleiben für Phase 3 im Code, starten aber nicht mehr bei der Ankunft |

### So spielt sich Meilenstein 2

1. **Meteoritenpeiler** in der Garagen-Werkbank bauen (Kompass, 4 Kupferplatten, 2 Redstone) und dem
   grünen Zeiger folgen. Am Krater liegt Xenit offen, das meiste steckt im Eisen-Band darunter.
2. **Xenit-Gehäuse** bauen und damit die T1-Maschinen aus Meilenstein 1. Xenit-Erz mit der Erzmühle
   verdoppeln, den Staub in der **Xenit-Schmelze** zu Barren schmelzen.
3. **Alien-Wracks** suchen (rostige Rümpfe mit Schrotthaufen). Alien-Schrott in der Garagenpresse zu
   Schrottplatten pressen, im **Platinen-Ätzer** mit Redstone und Kupferdraht zu **Basis-Schaltkreisen** ätzen.
4. **Fluxkristall-Erz** unter Y 0 abbauen. Der **Kristall-Schleifer** macht daraus eine Fluxlinse und Fluxstaub.
5. Im **Fluid-Mixer** Fluxstaub mit Wasser zu Roh-Portalfluid mischen und **Fluid-Kartuschen** füllen.
   Das Fluid zerfällt nach 10 Minuten – erst füllen, wenn es losgehen soll.
6. **Portal-Kanone Mk I** an der Garagen-Werkbank bauen: Kanonengehäuse, Fluxlinse, 2 Basis-Schaltkreise,
   Fluid-Kartusche. Rechtsklick öffnet ein Rift in ein zufälliges Universum; volle Kartuschen im Inventar
   lädt die Kanone selbst nach. Zurück geht es mit **R** (oder Schleichen + Rechtsklick).
7. Ein **Rift-Anker** (4 Eisenplatten, Xenit-Stange, Fluxlinse) hält ein Universum, das man behalten will.

### Entscheidungen in Meilenstein 2

- **Universen als Raster:** Jeder Universumstyp ist eine Dimension (`riftverse:schrottwelt`, `riftverse:kristallwelt`,
  `riftverse:toxische_welt`), aufgeteilt in Zellen von 4.096 × 4.096 Blöcken mit Leere dazwischen. Jede Zelle ist ein
  Universum mit eigenem Seed, Gelände und Modifikatoren. Eine Zelle umfasst genau 8 × 8 Region-Dateien, deshalb kann
  das Aufräumen ein Universum löschen, ohne die Nachbarn zu berühren.
- **Modifikatoren:** Riesen- oder Mini-Mobs, doppelte Erze, keine Tiere, Dauergewitter (Blitze in der Nähe),
  supraleitend oder hochohmig (Kabelverlust 0 bzw. doppelt) und als Kuriosität hüpfende oder leuchtende Kreaturen.
  „Ewige Nacht“ fehlt noch, weil sich alle Universen eines Typs eine Dimension und damit eine Tageszeit teilen.
- **Atemschutz:** Bis das Atemfilter-Modul (Meilenstein 6) kam, schützte jeder Helm vor der giftigen Luft.
  Säureregen fällt, wenn es in der Overworld regnet.
- **Säuregel:** Glasflasche an einer Säurequelle füllen. Gebraucht wird es ab dem Rift-Labor (Meilenstein 3).
- **Kristall-Schleifer:** 1 Fluxkristall → 1 Fluxlinse + 2 Fluxstaub, damit ein Kristall zwei Kartuschen füllt.
- **Kanone Mk I:** Das Rezept nimmt eine leere oder volle Kartusche; die Kanone startet leer und lädt volle
  Kartuschen aus dem Inventar nach (die leere kommt zurück). Auch der Rücksprung kostet einen Schuss. Ein
  kostenloses Rückportal bei der Ankunft gibt es nicht mehr. Der Heimanker ist der Ort, von dem man zuletzt aus
  der Heimat-Realität gesprungen ist; ohne Anker geht es zum Weltspawn.
- **Schaltkreise in T1:** Die neuen Maschinen brauchen einen Basis-Schaltkreis, außer dem Platinen-Ätzer, der sie
  erst herstellt. Die gelöteten Rezepte aus Meilenstein 1 bleiben, damit niemand festhängt.
- **Isolierfolie:** Polymerfetzen kommen jetzt aus dem Recycler; der Tonnenreaktor wirft keine mehr aus.
- **Als „gebaut“ zählt:** eine Block-Entity oder mehr als 64 dauerhaft platzierte Blöcke (Fackeln, Gerüste und
  Leitern zählen nicht, Tag `riftverse:zaehlt_nicht_als_bau`). Wer einmal über die Schwelle kommt, bleibt bebaut.
- **Xenit-Zelle:** gibt Energie nur an Verbraucher ab, nicht an andere Speicher; so pumpen zwei Zellen keine Energie
  im Kreis.

## Meilenstein 1 – Fundament

| Bereich | Inhalt |
|---|---|
| **Metalle** | Zinnerz (Oberwelt, per Config abschaltbar), Rohes Zinn, Zinnbarren und -block; Staub, Platten, Drähte, Hülsen, Stangen; Bronze, Stahl, Mischmetall; Xenit-Erz, -Barren, -Platte, -Staub, -Stange |
| **T0 Garage** | Garagen-Werkbank mit Werkzeugslots für Hammer, Lötkolben und Lötzinn; Garagenpresse und Kurbel-Dynamo mit der Handkurbel |
| **T1 Maschinen** | Erzmühle (1 Erz → 2 Staub), Walzbank (Walzen, Schneiden, Ziehen), Legierungsofen (Bronze, Stahl), Tonnenreaktor (verbrennt jedes Item) |
| **Energienetz Stufe I** | Eigenes Riftverse-Netz in FE mit IC2-Regeln: Pakete mit Spannungsstufe, Kabelverlust 0,5 FE pro Block, Überspannung (explodieren, durchbrennen oder aus), blanke Kabel geben einen Schlag |
| **Kabel** | Kupferkabel blank (4 px) und isoliert (6 px), isolierte Kabel mit Farbstoff einfärbbar; unterschiedlich gefärbte Kabel verbinden sich nicht |
| **Kompatibilität** | Einspeiser (FE von jedem Mod rein) und Ausspeiser (normales FE raus); Maschinen zeigen ihren Füllstand nur lesbar an |
| **Akku** | Energiezelle (40.000 FE) als reines FE-Item; jede Maschine und jeder Generator hat einen Akku-Slot |
| **Test** | Kreativ-Quelle (nur Kreativmodus): unendliche Quelle, Rechtsklick wechselt Stufe I–IV, um Überspannung zu testen |

### So spielt sich Meilenstein 1

1. **Garagen-Werkbank** in der normalen Werkbank bauen (Eisen, Kupfer, Holzstämme, Werkbank).
2. In der Garagen-Werkbank **Bronzestaub** von Hand mischen (3 Kupfer + 1 Zinn → 2), im Ofen zu Bronze schmelzen.
3. **Garagen-Hammer** bauen und in den Werkzeugslot legen: 2 Barren → 1 Platte.
4. **Garagenpresse**, **Handkurbel** und **Kurbel-Dynamo** bauen. Mit der Handkurbel Rechtsklick gedrückt
   halten: Die Presse macht 1 Barren → 1 Platte, der Dynamo liefert 8 FE/t.
5. **Lötkolben** und **Lötzinn** (Zinnbarren + Hammer) in die Werkzeugslots legen – die T1-Maschinen werden gelötet.
6. T1-Maschinen brauchen das **Xenit-Gehäuse** aus Xenit vom Meteoritenkrater (siehe Meilenstein 2).

Rechtsklick mit leerer Hand auf ein Kabel zeigt das Teilnetz: Quellen, Verbraucher, Leitungen und übertragene FE/t.

### Entscheidungen in Meilenstein 1

Wo das Design-Dokument nichts festlegt oder sich widerspricht, gilt bis auf Weiteres:

- **Bronze in T0:** Der Legierungsofen ist T1, Bronze wird aber schon in T0 gebraucht. Deshalb gibt es eine
  Handmischung in der Garagen-Werkbank mit halber Ausbeute (3 Kupfer + 1 Zinn → 2 Bronzestaub);
  der Legierungsofen macht 3 + 1 → 4.
- **Akku-Slot:** Maschinen ziehen Strom aus der Energiezelle, Generatoren laden sie.
- **Lötzinn:** Zinnbarren + Hammer → 1 Lötzinn, in der Walzbank Zinnplatte → 3 Lötzinn.
- **Tonnenreaktor:** jedes Item brennt 50 Ticks, Schrott 100 Ticks, Brennstoffe die Hälfte ihrer Ofen-Brenndauer;
  Kohle bringt so 32.000 FE.
- **Garagenpresse:** braucht 40 Kurbel-Ticks pro Platte (2 Sekunden Kurbeln). Create-Rotation folgt in Phase 2.
- **Kabel verkleiden** (Rechtsklick mit einem Block) ist noch nicht drin.

## Config

`config/riftverse-common.toml`:

| Option | Standard | Wirkung |
|---|---|---|
| `energie.overvoltage` | `EXPLODE` | `EXPLODE`, `BURNOUT` oder `OFF` |
| `energie.cable_shock` | `true` | Schlag an blanken Kabeln unter Strom |
| `energie.kabelverlust` | `1.0` | Faktor auf den Kabelverlust (0 = verlustfrei, 0–10) |
| `welt.tin_ore` | `true` | Zinnerz generieren (aus, wenn ein anderer Mod Zinn liefert) |
| `welt.zinn_dichte` | `1.0` | Faktor auf die Zinnerz-Adern (0 schaltet ab, bis 8) |
| `welt.xenit_dichte` | `1.0` | Faktor auf die Xenit-Adern rund um die Krater (bis 8) |
| `welt.flux_dichte` | `1.0` | Faktor auf die Fluxkristall-Adern (bis 8) |
| `universen.aufraeumen` | `true` | Unbebaute, lange nicht besuchte Universen beim Serverstart zurücksetzen |
| `universen.tage` | `10` | Ingame-Tage ohne Besuch bis zum Zurücksetzen |
| `universen.bloecke` | `64` | Ab mehr als so vielen platzierten Blöcken gilt ein Universum als bebaut |
| `universen.gewichte` | `[]` | Gewichte der Universumstypen bei Zufallssprüngen überschreiben, z. B. `["leere_welt=1"]`; 0 = nie Zufallsziel |
| `universen.anfaengerschutz` | `false` | Die ersten drei Mk-I-Sprünge führen in Schrott-, Kristall- und Toxische Welt |
| `entwicklung.testwelten` | `false` | Testwelten (Prüfstein mit Beispiel-Storyline) auch im normalen Spiel; `/riftverse testwelt` |
| `story.boss_bei_ankunft` | `false` | Prototyp: Boss kurz nach der Ankunft starten (bis zum Story-Modus aus) |
| `handbuch.beim_start` | `true` | Neue Spieler bekommen beim ersten Betreten das Riftverse-Handbuch |

## Bauen und Starten

Voraussetzung: **JDK 21**, z. B. [Eclipse Temurin 21](https://adoptium.net/).

```
.\gradlew.bat runClient     # Windows: Testclient starten
./gradlew build             # Jar unter build/libs/
```

Bei jedem Push baut GitHub Actions den Mod (`.github/workflows/build.yml`). Ein Meilenstein ist erst fertig,
wenn dieser Check grün ist; das fertige Jar liegt als Artefakt am Workflow-Lauf.

## Projektstruktur

```
src/main/java/dev/riftverse/
  energy/       Riftverse-Netz: Graph, Pakete, Spannungsstufen, Überspannung, Ein-/Ausspeiser, Speicher
  cable/        Kupferkabel blank und isoliert
  tech/         Maschinen, Generatoren, Fluid-Mixer, Speicher, Garagen-Werkbank, T3-Geräte (+ menu/ für die GUIs)
  recipe/       Rezepttypen der Maschinen, des Fluid-Mixers und der Garagen-Werkbank
  universe/     Universumstypen, Modifikatoren, Gelände, Physik und Gefahren, Aufräumen
                (dichte/: 3D-Dichte, Regionskarte, Dichte-Testwelt und ihre Befehle)
  worldgen/     Meteoritenkrater, Xenit-Zone, Alien-Wracks, per Config abschaltbare und skalierbare Erze
  item/         Portal-Kanone, Fluid-Kartusche, Meteoritenpeiler, Universums-Scanner
  block/        Meteoritenkern, Fluxkristalle, Säure, Rift-Anker
  fluid/        Zerfall von Roh-Portalfluid, Säuregel aus der Glasflasche
  portal/       Rift-Portal, Reise, Heimanker
  network/      Rückkehr-Taste, Ziel-Taste der Kanone Mk III
  mixin/        Vertauschte Tageszeit der Spiegelwelt
  entity/       Schrott-Golem
  client/       Screens (ohne Texturdateien gezeichnet), Kabelfarben, Peiler-Nadel, Nebel, Tasten
  compat/       JEI, EMI und Jade (nur geladen, wenn der Mod da ist); RezeptAnsicht, Infoseiten, BlockInfo
  registry/     Registrierung aller Blöcke, Items, Fluids, Rezepttypen …
  boss/, story/ Bosse und Story-Generator aus dem ersten Entwurf (ruhen bis Phase 3)
src/main/resources/
  assets/riftverse/   Texturen, Modelle, Blockstates, Sprachen
  data/riftverse/     Rezepte (pro Maschine ein Ordner), Loot, Worldgen, Dimensionen, Biome, Tags
tools/
  texturen/   Texturgenerator (Python, Pillow + NumPy); meilenstein1.py bis meilenstein4.py ergänzen die neuen Texturen
  daten/      generate.py erzeugt Modelle, Blockstates, Loot, Tags, Rezepte, Worldgen, Dimensionen und Sprachen
  balance/    bilanz.py rechnet den Materialbedarf eines Durchlaufs und die Erzausbeute nach
```

Rezepte ändern: in `tools/daten/generate.py` eintragen und `python3 tools/daten/generate.py` laufen lassen.
Rezepte sind JSON im Datapack, jede Maschine hat ihren eigenen Rezepttyp, z. B.

```json
{
  "type": "riftverse:legierungsofen",
  "ingredients": [
    {"ingredient": {"tag": "c:ingots/copper"}, "count": 3},
    {"ingredient": {"tag": "c:ingots/tin"}}
  ],
  "result": {"id": "riftverse:bronze_ingot", "count": 4},
  "time": 200
}
```

Rezepte der Garagen-Werkbank haben die Typen `riftverse:werkbank_shaped` und `riftverse:werkbank_shapeless`
mit den Zusatzfeldern `hammer` (Haltbarkeit pro Craft) und `loetzinn` (verbrauchtes Lötzinn).

Maschinen mit mehreren Ausgängen lesen `byproducts`, der Fluid-Mixer hat eigene Fluid-Felder:

```json
{
  "type": "riftverse:kristall_schleifer",
  "ingredients": [{"ingredient": {"tag": "c:gems/fluxkristall"}}],
  "result": {"id": "riftverse:fluxlinse"},
  "byproducts": [{"result": {"id": "riftverse:fluxstaub", "count": 2}, "chance": 1.0}],
  "time": 160
}
```

```json
{
  "type": "riftverse:fluid_mixer",
  "ingredients": [{"ingredient": {"tag": "c:dusts/fluxkristall"}}],
  "fluid": {"fluid": "minecraft:water", "amount": 1000},
  "result": {"id": "riftverse:roh_portalfluid", "amount": 1000},
  "time": 200
}
```
## Made By David Chapman

## Lizenz

Dieses Projekt ist unter der [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/) lizenziert.

Sie sind frei und berechtigt:
- Teilen: Das Material in jedwedem Format oder Medium zu vervielfältigen und weiterzuverbreiten.
- Bearbeiten: Das Material zu remixen, zu verändern und darauf aufzubauen.

Unter folgenden Bedingungen:
1. Namensnennung (Attribution): Sie müssen angemessene Urheber- und Rechteangaben machen, einen Link zur Lizenz beifügen und angeben, ob Änderungen vorgenommen wurden.
2. Nicht-kommerziell (Non-Commercial): Sie dürfen das Material nicht für kommerzielle Zwecke nutzen.
3. Weitergabe unter gleichen Bedingungen (ShareAlike): Wenn Sie das Material remixen, verändern oder anderweitig direkt darauf aufbauen, müssen Sie Ihre Beiträge unter derselben Lizenz wie das Original veröffentlichen.
