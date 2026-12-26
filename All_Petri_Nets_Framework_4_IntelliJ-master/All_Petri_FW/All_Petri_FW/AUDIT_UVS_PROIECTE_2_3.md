# Verificare neturi UVS - proiectele 2 si 3

Verificat la 18.11.2026, comparand direct sursele UVS_fuzzy cu imaginile
`DCS_Project Fuzzy 2.png` si `DCS_Project Fuzzy 3.png` din radacina workspace-ului.
Acest audit priveste traficul urban, nu laboratoarele de temperatura HTC/RTC.

## Proiectul 2

Pentru fiecare N=1..4:

`LaneN.P_iN -> t_inN [FLRS Move] -> P_lN -> t_sendN [FLRS Move]
-> P_readyN -> t_outN [SendOverNetwork, numai verde] -> Intersection.P_iN`.

P_TLN este citit de conditia Equal cu constanta Green din ConstantPlaceList.
Nu este consumat de t_outN. La Lane1 exista o activare suplimentara Move din
P_TL1 in el insusi, fara ca P_TL1 sa fie rezervat ca intrare. Frameworkul o ignora;
a fost eliminata pentru a evita o legatura desenata fara efect la executie.
Semnalul verde continua sa fie verificat de conditia tranzitiei.

Intersecția:

- P_i1 + P_i2 -> t1 [FLRS+] -> P_int1.
- P_i3 + P_i4 -> t2 [FLRS+] -> P_int2.
- P_int1 + P_int2 -> t3 [FLRS+] -> P_i.
- P_i -> t_s [patru Prod_Fuzzy] -> P_i_out1..4.
- Coeficientii 0.25, 0.50 si 0.12 sunt constante; iesirile 3 si 4 folosesc 0.12.
- t_out1..4 trimit in Lane1..4.P_o1..4 pe porturile 1084..1087.

Fiecare LaneN contine separat iesirea proprie:
`P_oN -> t_exitN [FLRS Move] -> P_EndN`.
Nu exista clasa comuna ExitLanes si nici reinjectare din P_EndN in P_iN.
Intrarea si iesirea unei benzi sunt doua ramuri in aceeasi clasa/fereastra;
legatura dintre ele trece prin intersecție.

## Proiectul 3

Se pastreaza intersecția si benzile 1/3/4. Lane2 fara argumente construieste:

- AlleyST.P_i -> t_send -> P_out [DataTransfer] -> Lane2.P_st, port 1085.
- Roundabout.P_out3 [DataTransfer] -> Lane2.P_R, port 1085.
- Lane2.P_R + P_st -> t_in2 [FLRS+] -> P_l2.
- P_l2 -> t_send2 [FLRS Move] -> P_ready2 -> t_out2 [verde] -> Intersection.P_i2.
- Intersection.P_exit2 [DataTransfer] -> Lane2.P_o2, port 1085.
- Lane2.P_o2 -> t_exit2 [FLRS Move] -> P_exit2_ready
  -> t_send_exit2 -> P_Ext2 [DataTransfer] -> Roundabout.P_i1, port 1088.

Aleea merge direct in Lane2.P_st, nu in intrarea sensului giratoriu.
Sensul giratoriu primeste prima intrare din Exit Lane 2; P_i2 si P_i3 sunt
celelalte doua fluxuri de intrare.

Roundabout:

- P_i1..3 -> t1..3 [FLRS Move] -> L1..3.
- L1 + L2 -> t4 [FLRS+] -> L1L2.
- L1L2 + L3 -> t4_merge3 [FLRS+] -> L1L2L3.
- L1L2L3 -> t_s [trei Prod_Fuzzy cu constanta 0.33] -> E1..3.
- E1 -> t5 [FLRS Move] -> P_out1 [DataFuzzy].
- E2 -> t6 [FLRS Move] -> P_out2 [DataFuzzy].
- E3 -> t7 [SendOverNetwork] -> P_out3 [DataTransfer] -> Lane2.P_R.

Cele doua adunari sunt explicite deoarece activarea FLRS a frameworkului
suporta una sau doua intrari, nu o singura adunare cu trei intrari.
Place-ul intermediar al iesirii 2 separa FLRS Move de SendOverNetwork:
FLRS produce DataFuzzy; scrierea direct peste DataTransfer ar distruge destinatia.
Acestea sunt adaptari de implementare, nu copii grafice identice ale schemei.

## Verificari efectuate

- Compilarea tuturor surselor Java cu --release 11.
- FuzzyEqualityVerification: egalitate fuzzy, vectori, hashCode si serializare.
- UVSTopologyVerification: arce ale benzilor si iesirilor, reguli FLRS,
  referinte valide, surse rezervate/constante, destinatii reale si porturi unice
  in ambele configuratii de proiect.
- UVSFuzzyVerification: toate cele 25 de reguli FLRS+, blocare rosu/galben,
  trecere verde, transferuri TCP locale, produse si toate cele patru iesiri.
- Project3Verification: alee -> Lane2 -> intersecție -> Exit2 -> sens giratoriu
  -> feedback in P_R, apoi urmatorul lot din alee; verifica si iesirile 1/3/4.

Testele TCP folosesc receptori locali pe porturi libere si activeaza tranzitiile
controlat; configuratia porturilor 1080/1084..1089 este verificata separat.
Nu au fost pornite simultan cele sapte ferestre Swing in acest audit.

## Limite pentru prezentare

- Controllerul si trimiterea catre supervisor sunt marcate "not yet" in scheme.
  Nu exista controller automat sau ciclu de semafor la 5 secunde in aceste clase.
  P_TLN este schimbat manual; toate semafoarele pornesc pe verde.
- Desenul clasic al frameworkului traseaza arcele de consum si de iesire,
  nu toate dependentele citite numai de conditii. De aceea P_TLN poate lipsi
  din desen chiar daca verifica efectiv trecerea pe verde.
- Sunt loturi demonstrative, nu generatoare periodice. Pentru mai multe cicluri
  trebuie alimentate din nou intrarile externe. Adunarile necesita toate
  intrarile; zero numeric este token valid, null inseamna lipsa tokenului.
- Lane2.P_R este initializat cu zero numeric pentru a porni primul lot fara
  blocajul circular Lane2 -> intersecție -> sens giratoriu -> Lane2.
- Place-urile nu sunt cozi; loturile suprapuse pot suprascrie tokenuri neconsumate.
- Coeficientii din imagini insumeaza 0.99: 0.25+0.50+0.12+0.12 si 3*0.33.
  Sunt pastrati exact. FLRS+ foloseste matricea fuzzy, nu o suma aritmetica
  nelimitata; FLRS Move poate aproxima din cauza rotunjirii apartenentelor.

Versiunea curenta a clasei Lane2 foloseste topologia Proiectului 3. Se ruleaza
fara argumente, impreuna cu Roundabout si AlleyST.
