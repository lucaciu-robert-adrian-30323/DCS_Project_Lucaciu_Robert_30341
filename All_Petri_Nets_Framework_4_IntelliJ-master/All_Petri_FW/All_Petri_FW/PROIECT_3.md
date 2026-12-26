# Proiectul 3 - iesiri integrate in Lane1..4

Clasa ExitLanes a fost eliminata. Lane1..4 gazduiesc fiecare si reteaua iesirii proprii. Nu exista controller in aceasta etapa de laborator; toate P_TL pornesc pe verde si pot fi schimbate manual prin InputFuzzy (-1 rosu, 0 verde, +1 galben).

## Structura

- Lane2.createNet(): P_R + P_st -> FLRS+ -> P_l2, apoi FLRS Move in P_ready2 si trimitere catre Intersection.P_i2 pe verde.
- Intersection primeste benzile, combina si redistribuie fluxurile. Fiecare iesire N este trimisa catre LaneN.P_oN, porturile 1084..1087.
- Lane1/3/4: P_oN -> t_exitN (FLRS Move) -> P_EndN.
- Lane2, proiect 3: P_o2 -> t_exit2 (FLRS Move) -> P_exit2_ready -> t_send_exit2 -> P_Ext2 DataTransfer -> Roundabout.P_i1 (1088).
- Roundabout: trei mutari din P_i1..3 in L1..3; doua adunari FLRS+ in L1L2 si L1L2L3; t_s produce E1..3 cu Prod_Fuzzy si constanta c033=0.33. E1/E2 sunt mutate in P_out1/P_out2 DataFuzzy, E3 este trimis prin P_out3 catre Lane2.P_R (1085).
- AlleyST: P_i -> t_send -> P_out DataTransfer -> Lane2.P_st (1085).

## Rulare

Proiectul 3: sapte clase, fara argumente: Intersection, Lane1, Lane2, Lane3, Lane4, Roundabout, AlleyST. Deschide toate ferestrele. Porneste receptorii Roundabout si Intersection; apoi Lane1..4; AlleyST ultima, dupa ce Lane2 asculta pe port. Nu exista proces pe 1082 sau 1083. Rezultatele finale 1/3/4 se vad in propriile ferestre Lane; iesirea 2 continua spre Roundabout.

## Loturi si initializare

Pentru primul lot, trimite prin InputFuzzy un token cu valoarea 0 in Lane2.P_R (port 1085) si un lot demonstrativ de 0.4 in AlleyST.P_i (port 1089). Roundabout porneste cu loturile demonstrative P_i2=0.2 si P_i3=0.3. P_i1 primeste iesirea 2.

Pentru continuare injecteaza prin InputFuzzy in AlleyST.P_i (1089), Roundabout.P_i2/P_i3 (1088) si intrarile benzilor 1/3/4. Adunarile asteapta toate intrarile; foloseste un token numeric zero pentru flux zero. Nu exista generare periodica automata. Evita suprascrierea unui lot neconsumat.

## Precizie si verificari

Ponderile sensului giratoriu sunt exact 0.33 fiecare (total 0.99). FLRS+ aplica matricea fuzzy, nu adunare nelimitata. Frameworkul rotunjeste apartenentele la doua zecimale; FLRS Move poate aproxima 0.2904 la 0.29.

Compilarea si testele TCP locale au trecut. Project3Verification verifica traseul din alee, adunarea benzii 2, semaforul manual, intersecția, iesirea 2 integrata in Lane2, sensul giratoriu, produsele 0.33, feedbackul si urmatorul lot ST. Iesirile 1/3/4 sunt verificate prin destinatiile lor reale din clasele Lane. Ferestrele grafice nu au fost rulate simultan de test.
