# Proiectul 2 - iesiri integrate in benzi

Conform cererii profesoarei, clasa UVS_fuzzy.ExitLanes a fost eliminata. Fiecare clasa Lane1..4 contine atat banda de intrare, cat si reteaua propriei iesiri. Controllerul nu este implementat in aceasta etapa de laborator.

## Traseu

In fiecare banda: P_iN -> t_inN (FLRS Move) -> P_lN -> t_sendN (FLRS Move) -> P_readyN -> t_outN (SendOverNetwork) -> Intersection.P_iN.

Intersecția combina fluxurile prin trei tranzitii FLRS+, apoi le imparte cu Prod_Fuzzy folosind 0.25, 0.50, 0.12, 0.12. Acesti coeficienti sunt cei scrisi in imagine; suma este 0.99, desi enuntul noteaza Total=1.

Intoarcerea din intersectie:
- Iesirea 1 -> Lane1, port 1084, P_o1 -> t_exit1 (FLRS Move) -> P_End1.
- Iesirea 2 -> Lane2, port 1085, P_o2 -> t_exit2 (FLRS Move) -> P_End2.
- Iesirea 3 -> Lane3, port 1086, P_o3 -> t_exit3 (FLRS Move) -> P_End3.
- Iesirea 4 -> Lane4, port 1087, P_o4 -> t_exit4 (FLRS Move) -> P_End4.

Asocierea LaneN/ExitN inseamna ca cele doua retele sunt gazduite de aceeasi clasa/fereastra. Intre ele ramane intersecția: fluxurile sunt combinate si redistribuite conform schemei. P_EndN nu este reintrodus automat in P_iN.

## Rulare in IntelliJ

Rularea istorica a Proiectului 2 folosea Intersection si Lane1..4. Pentru versiunea curenta a clasei Lane2, urmeaza instructiunile din [PROIECT_3.md](PROIECT_3.md).

Deschide cele cinci ferestre. Apasa Start in Intersection, asteapta mesajul de ascultare pe 1080, apoi Start in Lane1..4. Toate semafoarele pornesc pe verde. Rezultatele se vad in fiecare fereastra Lane, la P_End1=0.25, P_End2=0.50, P_End3=0.12, P_End4=0.12 pentru lotul demonstrativ.

Pentru urmarire pe etape, porneste Intersection si pune-o pe Pause. Porneste benzile, lasa-le sa trimita loturile, apoi reia Intersection. Listenerul TCP functioneaza si in pauza. Nu apasa Start repetat cand reteaua deja ruleaza; Start reia dupa Pause.

## Semafor si intrari

Nu exista raportare catre supervisor sau dependenta de portul 1083. P_TL1..4 sunt citite de conditia de verde, fara consum. Se pot modifica manual cu GUIs.InputFuzzy pe portul benzii: -1 rosu, 0 verde, +1 galben. Nu exista ciclu automat al culorilor.

Benzile contin cate un lot demonstrativ. Pentru continuare injecteaza alte tokenuri in P_iN. Locurile nu sunt cozi; evita suprascrierea tokenurilor neconsumate. Null inseamna lipsa tokenului, iar tokenul numeric zero inseamna flux zero. FLRS+ foloseste matricea fuzzy cu saturatie.

## Corectii si validare

Corectiile equals din cele patru clase indicate de profesoara si hashCode compatibile sunt pastrate. Prod_Fuzzy construieste vectorul dupa inmultire fara modificarea intrarilor.

Compilarea Maven si testele TCP locale pentru proiectele 2 si 3 au trecut dupa integrarea iesirilor. Testul proiectului 2 verifica inclusiv destinatiile 1084..1087, rezultatele P_End in propriile benzi si absenta reinjectarii in P_i. Testele activeaza tranzitiile controlat; nu verifica simultan ferestrele Swing.
