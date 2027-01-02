"""The texts of Starter's Delight in other languages. English is in generate_resources.py, which writes all of them.

One line per text, in the order of ORDER. tools/check_resources.py looks for missing ones and for lost placeholders.
"""

ORDER = """
item.flour item.starter_bowl item.starter_bowl.named item.dough_blob_spawn_egg entity.dough_blob item.sourdough_slice
item.sourdough_pancakes item.scoring_stencil block.starter_jar block.raw_sourdough_loaf block.sourdough_loaf
effect.frostproof effect.frostproof.description effect.hearty effect.hearty.description
strain.meadow strain.meadow.trait strain.frost strain.frost.trait strain.bog strain.bog.trait strain.ember strain.ember.trait strain.pair
mutation.hardy mutation.hardy.description mutation.lively mutation.lively.description mutation.potent mutation.potent.description
maturity.young maturity.mature maturity.old maturity.heirloom starter.unnamed starter.wild
mood.water mood.batter mood.happy mood.hungry mood.sour
tooltip.jar_hint tooltip.strain tooltip.age tooltip.origin tooltip.origin_by tooltip.gift_from tooltip.parents tooltip.mutation
tooltip.second_trait tooltip.scooped_by tooltip.bowl_hint tooltip.bowl_hint_more tooltip.made_with tooltip.loaf_strain tooltip.half_strength tooltip.risen
tooltip.not_risen tooltip.stencil_blank tooltip.stencil_filled
message.jar_in_use message.needs_water message.already_batter message.needs_batter message.no_starter message.nothing_to_name
message.rescue message.full message.too_hungry_to_share message.too_little_to_share message.too_hungry_to_merge message.nothing_new
message.confirm_merge message.merged message.mutated message.blob_too_wild
message.status.restless message.status.empty message.status.water message.status.batter message.status.happy message.status.hungry
message.status.sour message.status.asleep
message.still_rising message.rising message.ready_to_score message.ready_to_bake message.already_scored message.stencil_blank
message.stencil_copied message.stencil_cleared message.nothing_to_copy
screen.scoring screen.mirror screen.preset screen.clear screen.carve
advancements.merged_starters.title advancements.merged_starters.description
advancements.starter_mutated.title advancements.starter_mutated.description
advancements.caught_dough_blob.title advancements.caught_dough_blob.description
advancements.root.title advancements.root.description
advancements.starter_jar.title advancements.starter_jar.description
advancements.starter_bowl.title advancements.starter_bowl.description
advancements.sourdough_loaf.title advancements.sourdough_loaf.description
advancements.sourdough_pancakes.title advancements.sourdough_pancakes.description
advancements.scoring_stencil.title advancements.scoring_stencil.description
guide.catch guide.feed guide.blob guide.share guide.rise guide.slice guide.stencil
""".split()

GERMAN = """
Mehl
Schüssel mit Sauerteig
Schüssel mit %s
Teigklecks-Spawn-Ei
Teigklecks
Scheibe Sauerteigbrot
Sauerteig-Pfannkuchen
Ritzschablone
Sauerteigglas
Roher Sauerteiglaib
Sauerteigbrot
Frostfest
Pulverschnee kann dich nicht einfrieren.
Herzhaft
Füllt langsam deine Sättigung auf.
Wiese
Macht länger satt
Frost
Schützt vor dem Erfrieren
Moor
Verkürzt schlechte Effekte
Glut
Kurze Feuerresistenz, geht sehr schnell auf
%s-%s
Zäh
hält doppelt so lange ohne Futter durch
Munter
Teig geht doppelt so schnell auf
Kräftig
Broteffekte sind 50 %% stärker
Jung
Reif
Alt
Erbstück
Der Sauerteig
ein wilder Sauerteig (%s)
Mit Wasser gefüllt
Mehl und Wasser. Stell es hin, um wilde Hefe zu fangen
Glücklich und blubbernd
Hungrig
Sauer! Füttere ihn mit 3 Mehl
Gib Wasser hinein, dann Mehl, und warte
Stamm: %s
Alter: Tag %s (%s)
Gefangen in: %s
Gefangen in: %s, von %s
Ein Geschenk von %s
Kind von %s und %s
%s: %s
%s (halb so stark)
Abgeschöpft von %s
Mit Mehl oder Teig verarbeiten oder zu Pfannkuchen backen
In ein neues Glas geben oder in einen anderen Sauerteig rühren
Gemacht mit %s
Sauerteig (%s, %s)
Halb so stark wie Brot
Aufgegangen und bereit zum Backen
Stell ihn hin und lass ihn aufgehen
Auf einen geritzten Laib anwenden, um das Muster zu kopieren
Ritzt einen aufgegangenen Laib ein. Schleichen zum Leeren.
In diesem Glas ist schon etwas
Gib zuerst Wasser hinein
Schon angerührt. Jetzt warte auf wilde Hefe.
Gib zuerst Wasser und Mehl in das Glas
Hier ist noch kein Sauerteig drin
Hier lebt noch nichts, das einen Namen braucht
%s ist sauer geworden und braucht %s Mehl auf einmal
%s: Das Glas ist voll. Schöpfe zuerst etwas mit einer Schüssel ab.
%s ist zu hungrig zum Teilen. Füttere zuerst.
%s ist zu klein zum Teilen. Füttere zuerst.
%s ist zu hungrig, um jemanden kennenzulernen. Füttere zuerst.
%s kann von dieser Portion nichts lernen
%s in %s einrühren? Alter danach: Tag %s. Zum Bestätigen noch mal benutzen.
%s hat jetzt diesen Stamm: %s
Etwas Seltsames ist passiert... %s ist jetzt %s!
%s windet sich aus dem Glas und will noch %s-mal fressen.
%s drückt gegen den Deckel! Gib sofort 3 Mehl! (Tag %s, %s)
Ein leeres Glas. Gib Wasser hinein, dann Mehl.
Wasser. Gib Mehl dazu.
Fängt wilde Hefe... %s%%
%s ist glücklich und blubbert (Tag %s, %s)
%s ist hungrig (Tag %s, %s)
%s ist sauer geworden (Tag %s, %s)
%s schläft auf Eis (Tag %s, %s)
Der Laib muss erst fertig aufgehen
Geht auf... %s%%
Aufgegangen! Ritze ihn mit Messer oder Schere ein, oder back ihn.
Aufgegangen und eingeritzt. Nimm ihn und back ihn.
Dieser Laib ist schon eingeritzt
Die Schablone ist leer. Benutze sie zuerst an einem eingeritzten Laib.
Muster kopiert
Schablone geleert
Dieser Laib hat kein Muster zum Kopieren
Ritze deinen Laib ein
Spiegeln
Vorlage
Leeren
Einritzen
Familientreffen
Rühre eine Portion eines Sauerteigs in einen anderen
Glücklicher Zufall
Erhalte eine Mutation, wenn du zwei Sauerteige mischst
Zurück im Glas
Füttere einen entlaufenen Sauerteig, bis er sich beruhigt, und fang ihn dann mit einem leeren Glas
Starter's Delight
Mahle Weizen zu Mehl
Ein Zuhause für Hefe
Stelle ein Sauerteigglas her und gib dann Wasser und Mehl hinein
Er lebt!
Schöpfe mit einer Schüssel etwas von einem lebenden Sauerteig ab
Das Warten wert
Lass einen Laib aufgehen und back ihn dann
Nichts wird verschwendet
Backe eine übrige Portion Sauerteig zu Pfannkuchen
Persönliche Note
Stelle eine Schablone her, um jeden Laib gleich einzuritzen
Gib Wasser und dann Mehl hinein und lass das Glas stehen. Nach einer Weile zieht wilde Hefe ein. Der Ort bestimmt den Stamm: Frost in verschneiten Biomen, Moor in Sümpfen, Glut im Nether und Wiese überall sonst.
Füttere den Sauerteig mit Mehl, wenn er hungrig ist. Ist er sauer, braucht er 3 Mehl auf einmal. Bekommt er zu lange nichts, klettert er aus dem Glas. Neben Eis schläft er ein und wird nicht hungrig.
Ist er schon weggelaufen? Lass Mehl, Weizen oder Brot fallen. Nach drei Mahlzeiten ist er ruhig, und du kannst ihn mit einem leeren Glas einfangen.
Benutze eine leere Schüssel an einem Glas mit einem glücklichen Sauerteig, um eine Portion abzuschöpfen. Gib sie in ein Glas mit Wasser und Mehl, um eine Kopie zu starten, oder rühre sie in einen anderen Sauerteig, um beide zu mischen.
Stell den Laib hin und lass ihn aufgehen. Neben etwas Heißem geht es schneller, in der Kälte dauert es länger. Danach kannst du ihn mit Schere oder Messer einritzen. Nimm ihn dann und back ihn.
Stell ein Sauerteigbrot hin und benutze eine Schere oder ein Messer daran. Mit Farmer's Delight kannst du auch ein ganzes Brot auf einem Schneidebrett schneiden.
Benutze sie an einem eingeritzten Laib, um das Muster zu kopieren, und dann an anderen aufgegangenen Laiben, um sie genauso einzuritzen. Benutze sie schleichend in der Luft, um sie zu leeren.
"""

SPANISH = """
Harina
Cuenco de masa madre
Cuenco de %s
Huevo generador de masa viva
Masa viva
Rebanada de pan de masa madre
Tortitas de masa madre
Plantilla de greñado
Tarro de masa madre
Hogaza de masa madre cruda
Hogaza de masa madre
A prueba de frío
La nieve polvo no puede congelarte.
Saciante
Recupera poco a poco tu saturación.
Pradera
Sacia durante más tiempo
Escarcha
Protege de la congelación
Ciénaga
Acorta los efectos negativos
Ascua
Breve resistencia al fuego, sube muy rápido
%s-%s
Resistente
aguanta el doble de tiempo sin comida
Vivaz
la masa sube el doble de rápido
Potente
los efectos del pan son un 50 %% más fuertes
Joven
Madura
Vieja
Reliquia
La masa madre
una masa madre silvestre (%s)
Lleno de agua
Harina y agua: colócalo para atrapar levadura silvestre
Feliz y burbujeante
Hambrienta
¡Agria! Dale 3 de harina
Añade agua, luego harina, y espera
Cepa: %s
Edad: día %s (%s)
Atrapada en: %s
Atrapada en: %s, por %s
Un regalo de %s
Hija de %s y %s
%s: %s
%s (la mitad de fuerte)
Servido por %s
Combínalo con harina o masa, u hornéalo para hacer tortitas
Empieza un tarro nuevo o mézclalo con otra masa madre
Hecho con %s
Masa madre (%s, %s)
La mitad de fuerte que el pan
Ha subido y está lista para hornear
Colócala y deja que suba
Úsala en una hogaza decorada para copiar su dibujo
Decora una hogaza que ha subido. Agáchate para borrarla.
Ya hay algo en este tarro
Añade agua primero
Ya está mezclado. Ahora espera a la levadura silvestre.
Llena primero el tarro con agua y harina
Aquí todavía no hay masa madre
Aquí todavía no hay nada vivo que nombrar
%s se ha agriado y necesita %s de harina de una vez
%s: el tarro está lleno. Saca primero un poco con un cuenco.
%s tiene demasiada hambre para compartir. Dale de comer primero.
%s es demasiado pequeña para compartir. Dale de comer primero.
%s tiene demasiada hambre para conocer a nadie. Dale de comer primero.
%s no tiene nada que aprender de esta porción
¿Mezclar %s con %s? Su edad será: día %s. Usa otra vez para confirmar.
%s ahora es de esta cepa: %s
Ha pasado algo raro... ¡%s ahora tiene esta mutación: %s!
%s se escabulle del tarro. Comidas que aún quiere: %s.
¡%s está empujando la tapa! ¡Dale 3 de harina ya! (día %s, %s)
Un tarro vacío. Añade agua, luego harina.
Agua. Añade harina.
Atrapando levadura silvestre... %s%%
%s está feliz y burbujeante (día %s, %s)
%s tiene hambre (día %s, %s)
%s se ha agriado (día %s, %s)
%s duerme sobre hielo (día %s, %s)
Primero tiene que terminar de subir
Subiendo... %s%%
¡Ha subido! Decórala con un cuchillo o unas tijeras, u hornéala.
Ha subido y está decorada. Recógela y hornéala.
Esta hogaza ya está decorada
La plantilla está en blanco. Úsala primero en una hogaza decorada.
Dibujo copiado
Plantilla borrada
Esta hogaza no tiene ningún dibujo que copiar
Decora tu hogaza
Espejo
Diseños
Borrar
Decorar
Reunión familiar
Mezcla una porción de una masa madre con otra
Feliz accidente
Consigue una mutación al mezclar dos masas madre
De vuelta al tarro
Alimenta a una masa madre fugitiva hasta que se calme y atrápala con un tarro vacío
Starter's Delight
Muele trigo para hacer harina
Un hogar para la levadura
Fabrica un tarro de masa madre y añade agua y harina
¡Está viva!
Saca una porción de una masa madre viva con un cuenco
La espera merece la pena
Deja que suba una hogaza y hornéala
Aquí no se tira nada
Hornea una porción sobrante de masa madre para hacer tortitas
Firma de la casa
Fabrica una plantilla para decorar todas las hogazas igual
Añade agua y luego harina, y deja el tarro en su sitio. Al cabo de un tiempo llegará la levadura silvestre. El lugar decide la cepa: Escarcha en biomas nevados, Ciénaga en pantanos, Ascua en el Nether y Pradera en todos los demás.
Dale harina cuando tenga hambre. Si se agria, necesita 3 de harina de una vez. Si pasa demasiado tiempo sin comer, se escapa del tarro. Junto al hielo se duerme y no le entra hambre.
¿Ya se ha escapado? Suelta harina, trigo o pan. Después de tres comidas se calma y puedes atraparla con un tarro vacío.
Usa un cuenco vacío en un tarro con una masa madre feliz para sacar una porción. Échala en un tarro con agua y harina para empezar una copia, o en otra masa madre para mezclarlas.
Colócala y deja que suba. Junto a algo caliente sube más rápido, y con frío tarda más. Cuando haya subido, puedes decorarla con unas tijeras o un cuchillo. Después recógela y hornéala.
Coloca una hogaza de masa madre y usa unas tijeras o un cuchillo en ella. Con Farmer's Delight también puedes cortar una hogaza entera en una tabla de cortar.
Úsala en una hogaza decorada para copiar su dibujo y después en otras que hayan subido para decorarlas igual. Agáchate y úsala en el aire para borrarla.
"""

FRENCH = """
Farine
Bol de levain
Bol de %s
Œuf d'apparition de Pâton vivant
Pâton vivant
Tranche de pain au levain
Pancakes au levain
Pochoir à pain
Bocal à levain
Pain au levain cru
Pain au levain
Antigel
La neige poudreuse ne peut pas vous geler.
Rassasié
Remplit lentement votre saturation.
Prairie
Rassasie plus longtemps
Givre
Protège du gel
Marais
Raccourcit les effets négatifs
Braise
Brève résistance au feu, lève très vite
%s-%s
Robuste
tient deux fois plus longtemps sans nourriture
Vif
la pâte lève deux fois plus vite
Puissant
les effets du pain sont 50 %% plus forts
Jeune
Mûr
Vieux
Ancestral
Le levain
un levain sauvage (%s)
Rempli d'eau
Farine et eau : posez-le pour attraper des levures sauvages
Heureux et pétillant
Affamé
Aigre ! Donnez-lui 3 farines
Ajoutez de l'eau, puis de la farine, et patientez
Souche : %s
Âge : jour %s (%s)
Attrapé ici : %s
Attrapé ici : %s, par %s
Un cadeau de %s
Enfant de %s et %s
%s : %s
%s (deux fois moins fort)
Prélevé par %s
À combiner avec farine ou pâte, ou à cuire en pancakes
À mettre dans un nouveau bocal ou à mélanger à un autre levain
Fait avec %s
Levain (%s, %s)
Deux fois moins fort que le pain
Levé et prêt à cuire
Posez-le et laissez-le lever
Utilisez-le sur un pain gravé pour copier son motif
Grave un pain levé. Utilisez-le accroupi pour l'effacer.
Il y a déjà quelque chose dans ce bocal
Ajoutez d'abord de l'eau
Déjà mélangé. Attendez maintenant les levures sauvages.
Remplissez d'abord le bocal d'eau et de farine
Il n'y a pas encore de levain ici
Il n'y a encore rien de vivant à nommer ici
%s est devenu aigre et a besoin de %s farines d'un coup
%s : le bocal est plein. Prélevez d'abord une portion avec un bol.
%s a trop faim pour partager. Nourrissez-le d'abord.
%s est trop petit pour partager. Nourrissez-le d'abord.
%s a trop faim pour rencontrer quelqu'un. Nourrissez-le d'abord.
%s n'a rien à apprendre de cette portion
Mélanger %s à %s ? Son âge sera : jour %s. Utilisez encore pour confirmer.
%s est maintenant de cette souche : %s
C'est étrange... %s a maintenant cette mutation : %s !
%s se faufile hors du bocal. Repas qu'il veut encore : %s.
%s pousse le couvercle ! Vite, 3 farines ! (jour %s, %s)
Un bocal vide. Ajoutez de l'eau, puis de la farine.
De l'eau. Ajoutez de la farine.
Capture de levures sauvages... %s%%
%s est heureux et pétille (jour %s, %s)
%s a faim (jour %s, %s)
%s est devenu aigre (jour %s, %s)
%s dort sur la glace (jour %s, %s)
Il doit d'abord finir de lever
En train de lever... %s%%
Levé ! Gravez-le avec un couteau ou des cisailles, ou cuisez-le.
Levé et gravé. Ramassez-le pour le cuire.
Ce pain est déjà gravé
Le pochoir est vierge. Utilisez-le d'abord sur un pain gravé.
Motif copié
Pochoir effacé
Ce pain n'a pas de motif à copier
Gravez votre pain
Miroir
Motifs
Effacer
Graver
Réunion de famille
Mélangez une portion d'un levain à un autre
Heureux accident
Obtenez une mutation en mélangeant deux levains
Retour au bocal
Nourrissez un levain en fuite jusqu'à ce qu'il se calme, puis attrapez-le avec un bocal vide
Starter's Delight
Moulez du blé en farine
Un foyer pour les levures
Fabriquez un bocal à levain, puis ajoutez de l'eau et de la farine
Il est vivant !
Prélevez une portion d'un levain vivant avec un bol
Ça valait le coup d'attendre
Laissez lever un pain, puis faites-le cuire
Rien ne se perd
Faites cuire un reste de levain pour en faire des pancakes
Pain signé
Fabriquez un pochoir pour graver tous vos pains de la même façon
Ajoutez de l'eau puis de la farine, et laissez le bocal en place. Des levures sauvages s'y installent au bout d'un moment. Le lieu décide de la souche : Givre dans les biomes enneigés, Marais dans les marais, Braise dans le Nether et Prairie partout ailleurs.
Donnez-lui de la farine quand il a faim. S'il est aigre, il lui faut 3 farines d'un coup. S'il reste trop longtemps sans manger, il s'échappe du bocal. À côté de la glace, il s'endort et n'a pas faim.
Il s'est déjà échappé ? Jetez de la farine, du blé ou du pain. Après trois repas, il est calme et vous pouvez l'attraper avec un bocal vide.
Utilisez un bol vide sur un bocal dont le levain est heureux pour en prélever une portion. Versez-la dans un bocal d'eau et de farine pour commencer une copie, ou dans un autre levain pour les mélanger.
Posez-le et laissez-le lever. À côté d'une source de chaleur, il lève plus vite ; au froid, c'est plus long. Une fois levé, vous pouvez le graver avec des cisailles ou un couteau. Ramassez-le ensuite pour le cuire.
Posez un pain au levain et utilisez des cisailles ou un couteau dessus. Avec Farmer's Delight, vous pouvez aussi trancher un pain entier sur une planche à découper.
Utilisez-le sur un pain gravé pour copier son motif, puis sur d'autres pains levés pour les graver de la même façon. Utilisez-le accroupi dans le vide pour l'effacer.
"""

DUTCH = """
Meel
Kom desem
Kom %s
Spawnei van deegklodder
Deegklodder
Snee desembrood
Desempannenkoeken
Kerfsjabloon
Desempot
Rauw desembrood
Desembrood
Vorstbestendig
Poedersneeuw kan je niet bevriezen.
Stevig gegeten
Vult langzaam je verzadiging aan.
Weide
Houdt je langer vol
Vorst
Beschermt tegen bevriezing
Moeras
Verkort slechte effecten
Gloed
Kort vuurbestendig, rijst heel snel
%s-%s
Taai
houdt het twee keer zo lang vol zonder eten
Levendig
deeg rijst twee keer zo snel
Krachtig
broodeffecten zijn 50%% sterker
Jong
Rijp
Oud
Erfstuk
De desem
een wilde desem (%s)
Gevuld met water
Meel en water, zet hem neer om wilde gist te vangen
Blij en bubbelend
Hongerig
Zuur! Geef hem 3 meel
Doe er water in, dan meel, en wacht
Stam: %s
Leeftijd: dag %s (%s)
Gevangen in: %s
Gevangen in: %s, door %s
Een cadeau van %s
Kind van %s en %s
%s: %s
%s (half zo sterk)
Geschept door %s
Maak er brood van met meel of deeg, of bak er pannenkoeken van
Begin een nieuwe pot of roer het door een andere desem
Gemaakt met %s
Desem (%s, %s)
Half zo sterk als brood
Gerezen en klaar om te bakken
Zet het neer en laat het rijzen
Gebruik op een gekerfd brood om het patroon te kopiëren
Kerft een gerezen brood. Gebruik sluipend om te wissen.
Er zit al iets in deze pot
Doe er eerst water in
Al gemengd. Wacht nu op wilde gist.
Vul de pot eerst met water en meel
Er zit hier nog geen desem in
Er leeft hier nog niets om een naam te geven
%s is zuur geworden en heeft %s meel tegelijk nodig
%s: de pot is vol. Schep er eerst wat uit met een kom.
%s heeft te veel honger om te delen. Geef eerst eten.
%s is te klein om te delen. Geef eerst eten.
%s heeft te veel honger om iemand te ontmoeten. Geef eerst eten.
%s kan niets leren van deze schep
%s door %s roeren? Leeftijd erna: dag %s. Gebruik nog eens om te bevestigen.
%s is nu van deze stam: %s
Er gebeurde iets vreemds... %s is nu %s!
%s kronkelt uit de pot en wil nog %s keer eten.
%s duwt tegen het deksel! Geef nu 3 meel! (dag %s, %s)
Een lege pot. Doe er water in, dan meel.
Water. Voeg meel toe.
Wilde gist vangen... %s%%
%s is blij en bubbelt (dag %s, %s)
%s heeft honger (dag %s, %s)
%s is zuur geworden (dag %s, %s)
%s slaapt op ijs (dag %s, %s)
Het moet eerst klaar zijn met rijzen
Aan het rijzen... %s%%
Gerezen! Kerf het met een mes of schaar, of pak het op en bak het.
Gerezen en gekerfd. Pak het op en bak het.
Dit brood is al gekerfd
Het sjabloon is leeg. Gebruik het eerst op een gekerfd brood.
Patroon gekopieerd
Sjabloon gewist
Dit brood heeft geen patroon om te kopiëren
Kerf je brood
Spiegel
Patronen
Wissen
Kerven
Familiereünie
Roer een schep van de ene desem door een andere
Gelukkig toeval
Krijg een mutatie bij het mengen van twee desems
Terug in de pot
Voer een weggelopen desem tot hij kalmeert en vang hem met een lege pot
Starter's Delight
Maal tarwe tot meel
Een thuis voor gist
Maak een desempot en doe er water en meel in
Het leeft!
Neem met een kom een schep van een levende desem
Het wachten waard
Laat een brood rijzen en bak het
Niets gaat verloren
Bak pannenkoeken van een overgebleven schep desem
Met eigen handtekening
Maak een sjabloon om elk brood hetzelfde te kerven
Doe er water in, dan meel, en laat de pot staan. Na een tijdje trekt er wilde gist in. De plek bepaalt de stam: Vorst in besneeuwde biomen, Moeras in moerassen, Gloed in de Nether en Weide overal elders.
Geef hem meel als hij honger heeft. Een zure desem heeft 3 meel tegelijk nodig. Krijgt hij te lang niets, dan klimt hij uit de pot. Naast ijs valt hij in slaap en krijgt hij geen honger.
Is hij al weggelopen? Laat meel, tarwe of brood vallen. Na drie maaltijden is hij rustig en kun je hem met een lege pot vangen.
Gebruik een lege kom op een pot met een blije desem om er een schep uit te nemen. Doe die in een pot met water en meel om een kopie te beginnen, of roer hem door een andere desem om ze te mengen.
Zet het neer en laat het rijzen. Naast iets heets gaat het sneller, in de kou duurt het langer. Is het gerezen, dan kun je het kerven met een schaar of mes. Pak het daarna op en bak het.
Zet een desembrood neer en gebruik er een schaar of mes op. Met Farmer's Delight kun je ook een heel brood snijden op een snijplank.
Gebruik het op een gekerfd brood om het patroon te kopiëren, en daarna op andere gerezen broden om ze net zo te kerven. Gebruik het sluipend in de lucht om het te wissen.
"""

PORTUGUESE = """
Farinha
Tigela de fermento natural
Tigela de %s
Ovo gerador de massa viva
Massa viva
Fatia de pão de fermentação natural
Panquecas de fermento natural
Molde de corte
Pote de fermento natural
Pão de fermentação natural cru
Pão de fermentação natural
À prova de frio
A neve fofa não pode congelar você.
Bem alimentado
Recupera aos poucos a sua saturação.
Campina
Sacia por mais tempo
Geada
Protege do congelamento
Brejo
Encurta efeitos ruins
Brasa
Breve resistência ao fogo, cresce muito rápido
%s-%s
Resistente
aguenta o dobro do tempo sem comida
Agitado
a massa cresce duas vezes mais rápido
Potente
os efeitos do pão são 50%% mais fortes
Jovem
Maduro
Velho
Relíquia
O fermento
um fermento selvagem (%s)
Cheio de água
Farinha e água: coloque no chão para capturar levedura selvagem
Feliz e borbulhando
Com fome
Azedo! Dê 3 farinhas a ele
Adicione água, depois farinha, e espere
Cepa: %s
Idade: dia %s (%s)
Capturado em: %s
Capturado em: %s, por %s
Um presente de %s
Filho de %s e %s
%s: %s
%s (metade da força)
Servido por %s
Combine com farinha ou massa, ou asse para fazer panquecas
Comece um novo pote ou misture em outro fermento
Feito com %s
Fermento natural (%s, %s)
Metade da força do pão
Crescido e pronto para assar
Coloque no chão e deixe crescer
Use em um pão decorado para copiar o desenho
Use em um pão crescido para decorá-lo. Use agachado para limpar.
Já tem alguma coisa neste pote
Adicione água primeiro
Já está misturado. Agora espere a levedura selvagem.
Encha o pote com água e farinha primeiro
Ainda não há fermento aqui
Ainda não há nada vivo aqui para receber um nome
%s azedou e precisa de %s farinhas de uma vez
%s: o pote está cheio. Retire uma porção com uma tigela primeiro.
%s está com fome demais para dividir. Alimente primeiro.
%s é pequeno demais para dividir. Alimente primeiro.
%s está com fome demais para conhecer alguém. Alimente primeiro.
%s não tem nada a aprender com esta porção
Misturar %s em %s? A idade será: dia %s. Use de novo para confirmar.
%s agora é desta cepa: %s
Algo estranho aconteceu... %s agora é %s!
%s escapa do pote. Refeições que ainda quer: %s.
%s está empurrando a tampa! Dê 3 farinhas agora! (dia %s, %s)
Um pote vazio. Adicione água, depois farinha.
Água. Adicione farinha.
Capturando levedura selvagem... %s%%
%s está feliz e borbulhando (dia %s, %s)
%s está com fome (dia %s, %s)
%s azedou (dia %s, %s)
%s está dormindo no gelo (dia %s, %s)
Precisa terminar de crescer primeiro
Crescendo... %s%%
Cresceu! Decore com uma faca ou tesoura, ou pegue e asse.
Crescido e decorado. Pegue e asse.
Este pão já está decorado
O molde está em branco. Use primeiro em um pão decorado.
Desenho copiado
Molde limpo
Este pão não tem desenho para copiar
Decore seu pão
Espelho
Desenhos
Limpar
Decorar
Reunião de família
Misture uma porção de um fermento em outro
Feliz acidente
Consiga uma mutação ao misturar dois fermentos
De volta ao pote
Alimente um fermento fujão até ele se acalmar e capture-o com um pote vazio
Starter's Delight
Moa trigo para fazer farinha
Um lar para a levedura
Fabrique um pote de fermento natural e adicione água e farinha
Está vivo!
Retire uma porção de um fermento vivo com uma tigela
Valeu a espera
Deixe um pão crescer e depois asse
Nada se perde
Asse uma porção de fermento que sobrou para fazer panquecas
Assinatura da casa
Faça um molde para decorar todos os pães do mesmo jeito
Adicione água, depois farinha, e deixe o pote no lugar. Depois de um tempo, a levedura selvagem aparece. O lugar decide a cepa: Geada em biomas com neve, Brejo em pântanos, Brasa no Nether e Campina em todos os outros.
Dê farinha quando ele estiver com fome. Se azedar, precisa de 3 farinhas de uma vez. Se ficar tempo demais sem comer, ele foge do pote. Ao lado do gelo, ele dorme e não fica com fome.
Ele já fugiu? Jogue farinha, trigo ou pão no chão. Depois de três refeições ele se acalma e você pode capturá-lo com um pote vazio.
Use uma tigela vazia em um pote com um fermento feliz para retirar uma porção. Coloque-a em um pote com água e farinha para começar uma cópia, ou em outro fermento para misturar os dois.
Coloque no chão e deixe crescer. Ao lado de algo quente cresce mais rápido, e no frio demora mais. Depois de crescido, você pode decorá-lo com uma tesoura ou faca. Então pegue e asse.
Coloque um pão de fermentação natural no chão e use uma tesoura ou faca nele. Com Farmer's Delight, você também pode fatiar um pão inteiro em uma tábua de corte.
Use em um pão decorado para copiar o desenho e depois em outros pães crescidos para decorá-los do mesmo jeito. Agache e use no ar para limpar.
"""


def table(text):
    lines = text.strip().splitlines()
    assert len(lines) == len(ORDER), f"{lines[0]}: {len(lines)} texts instead of {len(ORDER)}"
    texts = {"itemGroup.startersdelight": "Starter's Delight"}
    for key, line in zip(ORDER, lines):
        kind, name = key.split(".", 1)
        texts[f"{kind}.startersdelight.{name}"] = line
    return texts


LANGUAGES = {"de_de": table(GERMAN), "es_es": table(SPANISH), "fr_fr": table(FRENCH), "nl_nl": table(DUTCH), "pt_br": table(PORTUGUESE)}
